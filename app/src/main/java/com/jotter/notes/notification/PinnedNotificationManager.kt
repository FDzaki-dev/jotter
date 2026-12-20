package com.jotter.notes.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.jotter.notes.MainActivity
import com.jotter.notes.data.AppDatabase
import com.jotter.notes.data.Note
import com.jotter.notes.data.NoteType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Pin catatan ke status bar (Slice 2/3). Satu notifikasi ongoing per note, channel sendiri
 * (`jotter_pinned`, IMPORTANCE_LOW = tanpa suara/heads-up) dibuat lazy di sini supaya
 * `MainApplication` (Protected) tidak berubah.
 *
 * Kontrak:
 * - ID notifikasi = `"pin:<noteId>".hashCode()` — sengaja BEDA dari ID reminder (`noteId.hashCode()`).
 * - Note terkunci → teks generik (sama seperti reminder), isi asli TIDAK pernah masuk notifikasi.
 * - Note arsip/sampah tidak pernah punya notifikasi pin.
 * - Aksi "Lepas Pin" → [UnpinActionReceiver] (set `isPinned=false` + cancel).
 * - Android 14+ mengizinkan user menggeser notifikasi ongoing; [restoreMissing] memposting ulang
 *   yang hilang (dipanggil saat app dibuka; BootReceiver memanggilnya saat boot).
 */
object PinnedNotificationManager {
    const val CHANNEL_ID = "jotter_pinned"
    const val EXTRA_NOTE_ID = "noteId"
    private const val MAX_BODY_CHARS = 600
    private const val MAX_CHECKLIST_LINES = 8

    private fun notificationId(noteId: String): Int = "pin:$noteId".hashCode()

    private fun manager(context: Context): NotificationManager =
        context.getSystemService(NotificationManager::class.java)

    /** False bila izin POST_NOTIFICATIONS ditolak / notifikasi app dimatikan user. */
    fun canNotify(context: Context): Boolean = manager(context).areNotificationsEnabled()

    private fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, "Catatan Disematkan", NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Catatan yang disematkan ke status bar"
            setShowBadge(false)
        }
        manager(context).createNotificationChannel(channel)
    }

    /** Pasang/perbarui notifikasi pin untuk [note]. Return true bila notifikasi benar-benar diposting. */
    fun post(context: Context, note: Note): Boolean {
        val ctx = context.applicationContext
        if (!note.isPinned || note.isArchived || note.isDeleted) {
            cancel(ctx, note.id)
            return false
        }
        if (!canNotify(ctx)) return false
        ensureChannel(ctx)

        val id = notificationId(note.id)
        val title: String
        val body: String
        if (note.isLocked) {
            title = "Jotter"
            body = "Catatan terkunci disematkan"
        } else {
            title = note.title.ifBlank { "Jotter" }
            body = if (note.type == NoteType.CHECKLIST) {
                note.checklistItems.take(MAX_CHECKLIST_LINES).joinToString("\n") {
                    (if (it.isChecked) "☑ " else "☐ ") + it.text
                }
            } else {
                note.content.take(MAX_BODY_CHARS)
            }
        }

        val openIntent = Intent(ctx, MainActivity::class.java).apply {
            putExtra("openNoteId", note.id)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            ctx, id, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val unpinIntent = Intent(ctx, UnpinActionReceiver::class.java).apply {
            putExtra(EXTRA_NOTE_ID, note.id)
        }
        val unpinPending = PendingIntent.getBroadcast(
            ctx, id, unpinIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(ctx, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle(title)
            .setContentIntent(openPending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .addAction(0, "Lepas Pin", unpinPending)
        if (body.isNotEmpty()) {
            builder.setContentText(body.lineSequence().first())
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
        }
        manager(ctx).notify(id, builder.build())
        return true
    }

    fun cancel(context: Context, noteId: String) {
        manager(context.applicationContext).cancel(notificationId(noteId))
    }

    /** Set flag `isPinned` di DB lalu pasang/cancel notifikasi. Return false bila notifikasi tidak bisa tampil. */
    suspend fun setPinned(context: Context, noteId: String, value: Boolean): Boolean {
        val ctx = context.applicationContext
        val dao = AppDatabase.getInstance(ctx).noteDao()
        withContext(Dispatchers.IO) { dao.setPinned(noteId, value) }
        if (!value) {
            cancel(ctx, noteId)
            return true
        }
        val note = withContext(Dispatchers.IO) { dao.getById(noteId) } ?: return false
        return post(ctx, note)
    }

    /** Posting ulang notifikasi pin yang hilang (reboot / digeser user). Idempoten. */
    suspend fun restoreMissing(context: Context) {
        val ctx = context.applicationContext
        if (!canNotify(ctx)) return
        withContext(Dispatchers.IO) {
            val active = manager(ctx).activeNotifications.map { it.id }.toSet()
            AppDatabase.getInstance(ctx).noteDao().getAllForBackup()
                .filter { it.isPinned && !it.isArchived && !it.isDeleted && notificationId(it.id) !in active }
                .forEach { post(ctx, it) }
        }
    }
}

/** Aksi "Lepas Pin" pada notifikasi: cancel dulu (responsif), lalu set `isPinned=false` di DB. */
class UnpinActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getStringExtra(PinnedNotificationManager.EXTRA_NOTE_ID) ?: return
        val appContext = context.applicationContext
        PinnedNotificationManager.cancel(appContext, noteId)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // Batas waktu < batas goAsync (~10 dtk) agar receiver selalu di-finish.
                withTimeoutOrNull(UNPIN_TIMEOUT_MS) {
                    PinnedNotificationManager.setPinned(appContext, noteId, false)
                }
            } catch (e: Exception) {
                // Receiver tidak boleh crash; flag akan dikoreksi saat user membuka catatan.
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val UNPIN_TIMEOUT_MS = 8_000L
    }
}

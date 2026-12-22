package com.jotter.notes.notification

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.jotter.notes.MainActivity
import com.jotter.notes.R
import com.jotter.notes.data.AppDatabase
import com.jotter.notes.data.ReminderRepeat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Menampilkan notifikasi pengingat dan menangani aksi "Tunda". Tunda memasang alarm baru (tanpa mengubah data
 * catatan) dengan teks notifikasi yang sama, jadi catatan terkunci tetap tampil generik.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getStringExtra(EXTRA_NOTE_ID)
        if (noteId != null) {
            val title = intent.getStringExtra(EXTRA_TITLE) ?: "Jotter"
            val body = intent.getStringExtra(EXTRA_BODY) ?: ""
            if (intent.action == ACTION_SNOOZE) {
                snooze(context, noteId, title, body, intent.getIntExtra(EXTRA_MINUTES, SNOOZE_SHORT_MINUTES))
            } else {
                show(context, noteId, title, body)
                advanceRepeating(context, noteId)
            }
        }
    }

    private fun show(context: Context, noteId: String, title: String, body: String) {
        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                putExtra("openNoteId", noteId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context, noteId.hashCode(), openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, "jotter_reminders")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .addAction(0, "Tunda 10 mnt", snoozeIntent(context, noteId, title, body, SNOOZE_SHORT_MINUTES))
                .addAction(0, "Tunda 1 jam", snoozeIntent(context, noteId, title, body, SNOOZE_LONG_MINUTES))
                .build()
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(noteId.hashCode(), notification)
        }
    }

    /**
     * Pengingat berulang: setelah berbunyi, geser `reminderAt` ke kemunculan berikutnya dan pasang alarmnya.
     * Dipakai juga setelah alarm Tunda berbunyi (menyambung kembali jadwal berulang yang tergantikan).
     */
    private fun advanceRepeating(context: Context, noteId: String) {
        val appContext = context.applicationContext
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(WORK_TIMEOUT_MS) {
                    val dao = AppDatabase.getInstance(appContext).noteDao()
                    val note = dao.getById(noteId)
                    val repeat = ReminderRepeat.fromCode(note?.reminderRepeat ?: 0)
                    if (note != null && !note.isDeleted && repeat != ReminderRepeat.NONE) {
                        val now = System.currentTimeMillis()
                        val from = note.reminderAt ?: now
                        val updated = note.copy(
                            reminderAt = repeat.next(from, now, ReminderRepeat.anchorDay(note.reminderRepeat)),
                            reminderRepeat = repeat.rolledCode(note.reminderRepeat, from)
                        )
                        dao.update(updated)
                        ReminderScheduler.schedule(appContext, updated)
                    }
                }
            } catch (e: Exception) {
                // Jangan pernah membuat receiver crash; jadwal berulang dipasang ulang saat app dibuka.
            } finally {
                pending.finish()
            }
        }
    }

    private fun snooze(context: Context, noteId: String, title: String, body: String, minutes: Int) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(noteId.hashCode())
        val delay = minutes.coerceIn(SNOOZE_SHORT_MINUTES, MAX_SNOOZE_MINUTES) * MILLIS_PER_MINUTE
        ReminderScheduler.scheduleAt(context, noteId, title, body, System.currentTimeMillis() + delay)
    }

    private fun snoozeIntent(context: Context, noteId: String, title: String, body: String, minutes: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_MINUTES, minutes)
        }
        // Kode permintaan dibedakan per durasi: PendingIntent tak membedakan extras, hanya action/komponen.
        return PendingIntent.getBroadcast(
            context, "$noteId:snooze$minutes".hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val EXTRA_NOTE_ID = "noteId"
        const val EXTRA_TITLE = "title"
        const val EXTRA_BODY = "body"
        private const val ACTION_SNOOZE = "com.jotter.notes.action.SNOOZE_REMINDER"
        private const val EXTRA_MINUTES = "snoozeMinutes"
        private const val SNOOZE_SHORT_MINUTES = 10
        private const val SNOOZE_LONG_MINUTES = 60
        private const val MAX_SNOOZE_MINUTES = 24 * 60
        private const val MILLIS_PER_MINUTE = 60_000L
        private const val WORK_TIMEOUT_MS = 8_000L
    }
}

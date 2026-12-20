package com.jotter.notes

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.jotter.notes.data.AppDatabase
import com.jotter.notes.notification.ReminderScheduler
import com.jotter.notes.ui.navigation.JotterNavGraph
import com.jotter.notes.ui.theme.JotterTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// v2_Batch91: aksi masuk dari luar app (share sheet, shortcut ikon app). Ditahan di [LaunchActions.pending]
// dan baru dikonsumsi `JotterNavGraph` SETELAH gerbang PIN lolos (konten share tidak disimpan sebelum unlock).
sealed interface LaunchAction {
    data class NewNote(val checklist: Boolean) : LaunchAction
    data class Share(val title: String, val text: String) : LaunchAction
    // v2_Batch99: ketuk baris widget / notifikasi pin / notifikasi reminder → buka editor catatan itu.
    data class OpenNote(val noteId: String) : LaunchAction
}

object LaunchActions {
    const val ACTION_NEW_NOTE = "com.jotter.notes.action.NEW_NOTE"
    const val ACTION_NEW_CHECKLIST = "com.jotter.notes.action.NEW_CHECKLIST"
    // Nama extra sama dengan yang sudah dikirim PinnedNotificationManager & ReminderReceiver (sebelumnya tak pernah dibaca).
    const val EXTRA_OPEN_NOTE_ID = "openNoteId"
    private const val MAX_SHARED_CHARS = 200_000

    val pending = MutableStateFlow<LaunchAction?>(null)

    fun from(intent: Intent?): LaunchAction? {
        if (intent == null) return null
        val openId = intent.getStringExtra(EXTRA_OPEN_NOTE_ID)
        if (!openId.isNullOrEmpty()) return LaunchAction.OpenNote(openId)
        return when (intent.action) {
            ACTION_NEW_NOTE -> LaunchAction.NewNote(checklist = false)
            ACTION_NEW_CHECKLIST -> LaunchAction.NewNote(checklist = true)
            Intent.ACTION_SEND -> {
                val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim().orEmpty()
                if (intent.type?.startsWith("text/") == true && text.isNotEmpty()) {
                    LaunchAction.Share(
                        title = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty(),
                        text = text.take(MAX_SHARED_CHARS)
                    )
                } else null
            }
            else -> null
        }
    }
}

// FragmentActivity (not plain ComponentActivity/Activity) is required for BiometricPrompt to
// host correctly - same lesson learned from the Flutter build (FlutterFragmentActivity), still
// applies at the native layer.
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Reschedule-on-app-open: AlarmManager entries are cleared by the OS on every reboot.
        // A true instant-on-boot BroadcastReceiver is a pending follow-up (see PROJECT_STATE.md);
        // this covers the common case (reminders re-arm next time the app is opened).
        lifecycleScope.launch {
            val dao = AppDatabase.getInstance(applicationContext).noteDao()
            val notes = dao.observeWithReminders().first()
            notes.forEach { ReminderScheduler.schedule(applicationContext, it) }
        }

        // Hanya saat peluncuran baru: bila Activity dibuat ulang (rotasi/proses mati) intent lama TIDAK diputar ulang.
        if (savedInstanceState == null) LaunchActions.from(intent)?.let { LaunchActions.pending.value = it }
        lifecycleScope.launch(Dispatchers.Default) { registerShortcuts() }

        setContent {
            JotterTheme {
                JotterNavGraph()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        LaunchActions.from(intent)?.let { LaunchActions.pending.value = it }
    }

    // Shortcut dinamis (tahan ikon app): jalan pintas menulis dalam 1 ketukan.
    private fun registerShortcuts() {
        val icon = IconCompat.createWithResource(this, R.mipmap.ic_launcher)
        fun shortcut(id: String, label: String, action: String) =
            ShortcutInfoCompat.Builder(this, id)
                .setShortLabel(label)
                .setLongLabel(label)
                .setIcon(icon)
                .setIntent(Intent(this, MainActivity::class.java).setAction(action))
                .build()
        runCatching {
            ShortcutManagerCompat.setDynamicShortcuts(
                this,
                listOf(
                    shortcut("new_note", "Catatan baru", LaunchActions.ACTION_NEW_NOTE),
                    shortcut("new_checklist", "Checklist baru", LaunchActions.ACTION_NEW_CHECKLIST)
                )
            )
        }
    }
}

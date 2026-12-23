package com.jotter.notes

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.jotter.notes.data.AppDatabase
import com.jotter.notes.notification.PinnedNotificationManager
import com.jotter.notes.notification.ReminderScheduler
import com.jotter.notes.ui.navigation.JotterNavGraph
import com.jotter.notes.ui.theme.JotterTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// Skala tampilan app: satu-satunya tempat untuk menyetel besar-kecilnya UI.
private const val UI_DENSITY_SCALE = 0.9f
private const val MAX_FONT_SCALE = 1.15f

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
        // Dibuka lagi dari Recents membawa intent lama: aksinya (share, shortcut, buka catatan) tidak diulang.
        if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return null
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

    // Android 13+: izin notifikasi harus diminta saat berjalan; tanpa ini pengingat dan pin tidak pernah tampil.
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) lifecycleScope.launch { runCatching { PinnedNotificationManager.restoreMissing(applicationContext) } }
    }

    // Dipasang di level Context (bukan LocalDensity) agar dialog, sheet, dan menu ikut mengecil.
    override fun attachBaseContext(newBase: Context) {
        val base = newBase.resources.configuration
        val compact = Configuration().apply {
            densityDpi = (base.densityDpi * UI_DENSITY_SCALE).roundToInt()
            fontScale = base.fontScale.coerceAtMost(MAX_FONT_SCALE)
        }
        super.attachBaseContext(newBase.createConfigurationContext(compact))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        keepRemindersArmed()
        keepPinsPosted()
        if (savedInstanceState == null) requestNotificationPermission()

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

    // Alarm dipasang untuk pengingat yang baru muncul/berubah selama app hidup: saat dibuka, dan setelah dipulihkan
    // dari Sampah atau backup. Yang tidak berubah tidak dipasang ulang, supaya alarm "Tunda" tidak tertimpa.
    private fun keepRemindersArmed() {
        lifecycleScope.launch {
            var armed = emptySet<Triple<String, Long?, Int>>()
            AppDatabase.getInstance(applicationContext).noteDao().observeWithReminders().collect { notes ->
                notes.filter { Triple(it.id, it.reminderAt, it.reminderRepeat) !in armed }
                    .forEach { ReminderScheduler.schedule(applicationContext, it) }
                armed = notes.map { Triple(it.id, it.reminderAt, it.reminderRepeat) }.toSet()
            }
        }
    }

    // Pin yang muncul saat app hidup (pulihkan backup, impor) langsung ditampilkan, tidak menunggu app dibuka ulang.
    private fun keepPinsPosted() {
        lifecycleScope.launch {
            AppDatabase.getInstance(applicationContext).noteDao().observe(archived = false, deleted = false)
                .map { notes -> notes.filter { it.isPinned }.map { it.id }.toSet() }
                .distinctUntilChanged()
                .collect { runCatching { PinnedNotificationManager.restoreMissing(applicationContext) } }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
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

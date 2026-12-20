package com.jotter.notes.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jotter.notes.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Re-arm semua reminder setelah reboot: entri AlarmManager dihapus OS tiap reboot.
 * Memakai query yang sudah ada (`observeWithReminders().first()`, sama seperti MainActivity)
 * sehingga kontrak DAO/DB tidak berubah. `ReminderScheduler.schedule` melewati reminder yang
 * sudah lewat dan memakai teks generik untuk note terkunci.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val appContext = context.applicationContext
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // Batas waktu < batas goAsync (~10 dtk) agar receiver selalu di-finish.
                withTimeoutOrNull(BOOT_WORK_TIMEOUT_MS) {
                    val notes = AppDatabase.getInstance(appContext).noteDao()
                        .observeWithReminders().first()
                    notes.forEach { ReminderScheduler.schedule(appContext, it) }
                    // Notifikasi pin hilang tiap reboot: posting ulang semua catatan yang disematkan.
                    PinnedNotificationManager.restoreMissing(appContext)
                }
            } catch (e: Exception) {
                // Jangan pernah membuat proses boot crash; MainActivity tetap re-arm saat app dibuka.
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val BOOT_WORK_TIMEOUT_MS = 8_000L
    }
}

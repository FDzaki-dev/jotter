package com.jotter.notes

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.res.Configuration
import android.util.Log
import com.jotter.notes.data.AppDatabase
import com.jotter.notes.widget.NoteWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        val appVersion = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }
            .getOrNull() ?: "—"
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                CrashLogWriter.writeThrowable(applicationContext, "Jotter", appVersion, throwable, thread.name, "native")
            } catch (e: Exception) {
                // Jangan pernah menghalangi crash asli merambat; cukup catat kegagalan penulisan log.
                Log.e("Jotter", "Gagal menulis crash log", e)
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
        createNotificationChannel()
        observeWidgetRefresh()
    }

    // v2_Batch100: ukuran font / ukuran tampilan / orientasi berubah → hitung ulang jumlah baris widget.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        appScope.launch { NoteWidgetProvider.refresh(applicationContext) }
    }

    // v2_Batch99 (A2): setiap data catatan aktif berubah → widget layar utama disegarkan (di-debounce).
    // Flow Room (bukan polling); NoteWidgetProvider.refresh langsung kembali bila belum ada widget terpasang.
    private fun observeWidgetRefresh() {
        appScope.launch {
            try {
                AppDatabase.getInstance(applicationContext).noteDao()
                    .observe(archived = false, deleted = false)
                    .collectLatest {
                        delay(WIDGET_REFRESH_DEBOUNCE_MS)
                        NoteWidgetProvider.refresh(applicationContext)
                    }
            } catch (e: Exception) {
                Log.e("Jotter", "Pengamat widget berhenti", e)
            }
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            "jotter_reminders", "Pengingat Catatan", NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Notifikasi pengingat untuk catatan Jotter" }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val WIDGET_REFRESH_DEBOUNCE_MS = 400L
    }
}

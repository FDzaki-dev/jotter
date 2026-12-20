package com.jotter.notes

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.util.Log

class MainApplication : Application() {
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
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            "jotter_reminders", "Pengingat Catatan", NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Notifikasi pengingat untuk catatan Jotter" }
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}

package com.jotter.notes.backup

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jotter.notes.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Duration

/**
 * Backup otomatis berkala (retensi B2). Memakai jalur yang SAMA dengan backup manual ([BackupManager.backup]):
 * file JSON ke `Documents/Jotter/backup`, catatan terkunci tanpa isi asli. Beda: nama berawalan
 * [AutoBackupScheduler.FILE_PREFIX] dan hanya [AutoBackupScheduler.KEEP_COUNT] file otomatis terakhir yang disimpan
 * (pemangkasan hanya menyentuh awalan itu — backup manual TIDAK pernah dihapus otomatis).
 * DB kosong → dilewati (tidak membuat file kosong / tidak menggeser file lama lewat pemangkasan).
 */
class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (AppDatabase.getInstance(ctx).noteDao().count() == 0) return Result.success()
        return when (BackupManager.backup(ctx, AutoBackupScheduler.APP_NAME, AutoBackupScheduler.FILE_PREFIX)) {
            is BackupResult.Success -> {
                withContext(Dispatchers.IO) {
                    BackupManager.pruneBackups(
                        ctx, AutoBackupScheduler.APP_NAME, AutoBackupScheduler.FILE_PREFIX, AutoBackupScheduler.KEEP_COUNT
                    )
                }
                Result.success()
            }
            is BackupResult.Error -> if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
    }
}

/** Mengaktifkan/mematikan jadwal. Status aktif = keberadaan pekerjaan unik di WorkManager (tahan reboot/update; tanpa pref). */
object AutoBackupScheduler {
    const val APP_NAME = "Jotter"
    const val FILE_PREFIX = "jotter_autobackup"
    const val KEEP_COUNT = 4
    private const val UNIQUE_NAME = "jotter_auto_backup"
    private const val INTERVAL_DAYS = 7L
    private const val BACKOFF_MINUTES = 30L

    /** Pertama jalan segera setelah diaktifkan (bila syarat terpenuhi), lalu tiap 7 hari. KEEP: panggil ulang tidak mereset jadwal. */
    fun enable(context: Context) {
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(Duration.ofDays(INTERVAL_DAYS))
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, Duration.ofMinutes(BACKOFF_MINUTES))
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun disable(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_NAME)
    }

    fun isEnabledFlow(context: Context): Flow<Boolean> =
        WorkManager.getInstance(context.applicationContext).getWorkInfosForUniqueWorkFlow(UNIQUE_NAME)
            .map { infos -> infos.any { !it.state.isFinished } }
}

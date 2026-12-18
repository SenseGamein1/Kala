package com.kala.lunar.data.backup

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.kala.lunar.data.local.dao.ContextProfileDao
import com.kala.lunar.data.local.dao.CycleDao
import com.kala.lunar.data.local.dao.DailyLogDao
import com.kala.lunar.data.preferences.KalaPreferences
import com.kala.lunar.domain.backup.MarkdownJournalCodec
import com.kala.lunar.domain.model.ContextProfile
import com.kala.lunar.domain.model.KalaBackupPayload
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

@HiltWorker
class BackupSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val cycleDao: CycleDao,
    private val dailyLogDao: DailyLogDao,
    private val profileDao: ContextProfileDao,
    private val preferences: KalaPreferences,
    private val driveClient: GoogleDriveBackupClient
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = preferences.settingsFlow.first()
        if (!settings.driveBackupEnabled) return Result.success()

        val authState = driveClient.requestDriveToken()
        val token = when (authState) {
            is DriveAuthState.Authorized -> authState.accessToken
            is DriveAuthState.NeedsResolution -> {
                preferences.recordBackupResult(0L, "Sign-in approval needed")
                return Result.success()
            }
            is DriveAuthState.Error -> {
                preferences.recordBackupResult(0L, "Auth paused: ${authState.message}")
                return Result.retry()
            }
        }

        val payload = KalaBackupPayload(
            exportedAtEpochMs = System.currentTimeMillis(),
            profile = profileDao.getProfileOnce()?.toDomain() ?: ContextProfile(),
            cycles = cycleDao.getAllOnce().map { it.toDomain() },
            dailyLogs = dailyLogDao.getAllOnce().map { it.toDomain() }
        )
        val markdown = MarkdownJournalCodec.encode(payload)
        val uploadResult = driveClient.uploadMarkdownJournal(token, markdown)

        return if (uploadResult.isSuccess) {
            preferences.recordBackupResult(System.currentTimeMillis(), "Synced to Drive")
            Result.success()
        } else {
            preferences.recordBackupResult(0L, "Retry pending (${uploadResult.exceptionOrNull()?.message})")
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK = "kala_drive_auto_backup"

        fun scheduleDebounced(context: Context, wifiOnly: Boolean, immediate: Boolean = false) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .build()

            val builder = OneTimeWorkRequestBuilder<BackupSyncWorker>()
                .setConstraints(constraints)
            if (!immediate) {
                builder.setInitialDelay(12, TimeUnit.SECONDS)
            }
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK,
                ExistingWorkPolicy.REPLACE,
                builder.build()
            )
        }
    }
}

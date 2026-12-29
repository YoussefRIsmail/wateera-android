package com.wateera.app.core.push

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.wateera.app.core.auth.WateeraAuthManager
import com.wateera.app.core.database.AnnouncementDao
import com.wateera.app.core.preferences.PreferencesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Checks GitHub `announcements.json` on the fastest Android-allowed cadence:
 * - Every 15 minutes in the background via WorkManager (when connected).
 * - Immediately on app foreground (ON_RESUME) with 60s debounce.
 */
@HiltWorker
class AnnouncementCheckWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val announcementDao: AnnouncementDao,
    private val preferencesRepository: PreferencesRepository,
    private val authManager: WateeraAuthManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val force = inputData.getBoolean(KEY_FORCE, false)
        val account = authManager.loadPersistedAccount()
        val result = GitHubAnnouncementManager.checkAndDisplay(
            context = applicationContext,
            announcementDao = announcementDao,
            preferencesRepository = preferencesRepository,
            signedInEmail = account?.email,
            isEmailVerified = account?.isEmailVerified == true,
            force = force
        )
        return if (result.errorMessage != null && !force && runAttemptCount < 2) {
            Result.retry()
        } else {
            Result.success()
        }
    }

    companion object {
        const val PERIODIC_WORK_NAME = "wateera_announcements_periodic"
        const val IMMEDIATE_WORK_NAME = "wateera_announcements_immediate"
        const val KEY_FORCE = "force"

        private val networkConstraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<AnnouncementCheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(networkConstraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun enqueueImmediate(context: Context, force: Boolean = false) {
            val request = OneTimeWorkRequestBuilder<AnnouncementCheckWorker>()
                .setConstraints(networkConstraints)
                .setInputData(workDataOf(KEY_FORCE to force))
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}

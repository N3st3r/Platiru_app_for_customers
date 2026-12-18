package com.example.platiappforcustomers.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.example.platiappforcustomers.core.notifications.SaleNotificationHelper
import com.example.platiappforcustomers.domain.model.AppSettings
import com.example.platiappforcustomers.domain.model.SyncInterval
import com.example.platiappforcustomers.domain.repository.AuthRepository
import com.example.platiappforcustomers.domain.repository.SyncRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class SalesSyncWorker @AssistedInject constructor(@Assisted appContext: Context, @Assisted workerParams: WorkerParameters, private val authRepository: AuthRepository, private val syncRepository: SyncRepository, private val notificationHelper: SaleNotificationHelper): CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        if (!authRepository.hasSavedCredentials()) {
            return Result.success()
        }

        return syncRepository.syncAll(fullResync = false).fold(
            onSuccess = { syncedCount ->
                if (syncedCount > 0) {
                    notificationHelper.showNewSalesNotification(syncedCount)
                }
                Result.success()
            },
            onFailure = {
                Result.retry()
            }
        )
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "plati_periodic_sales_sync"

        fun schedule(context: Context, interval: SyncInterval = SyncInterval.MIN_30) {

            val workManager = WorkManager.getInstance(context)
            if (interval == SyncInterval.OFF) {
                workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
                return
            }

            val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

            val request = PeriodicWorkRequestBuilder<SalesSyncWorker>(interval.minutes, TimeUnit.MINUTES).setConstraints(constraints).build()

            workManager.enqueueUniquePeriodicWork(UNIQUE_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)

        }
    }
}


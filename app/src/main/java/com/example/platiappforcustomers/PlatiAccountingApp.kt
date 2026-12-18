package com.example.platiappforcustomers

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class PlatiAccountingApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).setWorkerInitializationExceptionHandler {
            info -> android.util.Log.e("SalesSyncWorker", "Worker init error", info.throwable)
        }.build()

}
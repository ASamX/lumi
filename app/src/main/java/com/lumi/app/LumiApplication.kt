package com.lumi.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class LumiApplication : Application(), Configuration.Provider {

    override fun onCreate() {
        super.onCreate()
        // Before anything else: the next crash leaves a trace instead of a rumour.
        CrashLog.install(this)
    }

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}

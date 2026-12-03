package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.di.AppContainer
import com.example.worker.NotificationHelper
import com.example.worker.WorkScheduler

class MRDevilPoetryApp : Application(), Configuration.Provider {
    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
        runCatching {
            WorkScheduler.schedulePeriodicSync(this)
        }
    }
}

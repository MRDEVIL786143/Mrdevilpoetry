package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.di.AppContainer
import com.example.worker.NotificationHelper
import com.example.worker.WorkScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MRDevilPoetryApp : Application(), Configuration.Provider {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationHelper.ensureChannels(this)
        runCatching {
            WorkScheduler.schedulePeriodicSync(this)
        }
        appScope.launch {
            runCatching {
                val prefs = container.preferencesManager.getPreferencesOnce()
                if (prefs.autoGrowEnabled) {
                    WorkScheduler.scheduleAutoGrow(this@MRDevilPoetryApp, true)
                }
            }
        }
    }
}

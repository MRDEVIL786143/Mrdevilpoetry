package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MRDevilPoetryApp
import com.example.domain.model.SyncState

class PoetrySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as MRDevilPoetryApp).container
        container.repository.ensureSeeded()
        val prefs = container.preferencesManager.getPreferencesOnce()
        val state = container.repository.syncFromRemote()

        if (state is SyncState.Success && state.addedCount > 0 && prefs.syncNotificationEnabled) {
            NotificationHelper.showNewPoetrySyncedNotification(applicationContext, state.addedCount)
        }
        return Result.success()
    }
}

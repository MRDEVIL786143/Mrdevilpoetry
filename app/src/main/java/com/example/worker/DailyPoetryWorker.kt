package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MRDevilPoetryApp

class DailyPoetryWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as MRDevilPoetryApp).container
        container.repository.ensureSeeded()
        val prefs = container.preferencesManager.getPreferencesOnce()

        if (prefs.dailyNotificationEnabled) {
            val poem = container.repository.getPoemOfTheDay()
            if (poem != null) {
                NotificationHelper.showDailyPoetryNotification(
                    context = applicationContext,
                    poemId = poem.id,
                    category = poem.category,
                    previewText = poem.urdu
                )
            }
            WorkScheduler.scheduleDailyPoetry(
                context = applicationContext,
                hour = prefs.notificationHour,
                minute = prefs.notificationMinute
            )
        }
        return Result.success()
    }
}

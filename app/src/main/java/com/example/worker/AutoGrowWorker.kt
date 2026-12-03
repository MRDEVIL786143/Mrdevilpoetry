package com.example.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MRDevilPoetryApp
import com.example.domain.model.GeminiErrorType
import com.example.domain.model.GeminiResult
import com.example.domain.model.PoemCategories
import kotlinx.coroutines.delay

class AutoGrowWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as MRDevilPoetryApp).container
        val prefs = container.preferencesManager.getPreferencesOnce()
        if (!prefs.autoGrowEnabled) return Result.success()
        if (container.secureKeyStorage.getApiKey().isNullOrBlank()) return Result.success()

        container.repository.ensureSeeded()
        val countPerCategory = prefs.autoGrowCountPerCategory.coerceIn(5, 20)
        var totalAdded = 0

        for (category in PoemCategories.all) {
            if (isStopped) break
            var remaining = countPerCategory
            var rateLimitAttempts = 0

            while (remaining > 0 && !isStopped) {
                val batchSize = remaining.coerceAtMost(10)
                when (val res = container.geminiApiClient.generateShayariBatch(category = category, count = batchSize)) {
                    is GeminiResult.Success -> {
                        val (added, _) = container.repository.insertGeneratedShersDeduplicated(res.shers)
                        totalAdded += added
                        remaining -= res.shers.size.coerceAtLeast(1)
                        delay(4000L)
                    }
                    is GeminiResult.Error -> {
                        if (res.type == GeminiErrorType.RATE_LIMIT && rateLimitAttempts < 2) {
                            rateLimitAttempts++
                            delay(8000L * rateLimitAttempts)
                        } else if (res.type == GeminiErrorType.MISSING_KEY || res.type == GeminiErrorType.INVALID_KEY) {
                            return Result.failure()
                        } else {
                            break
                        }
                    }
                }
            }
        }

        if (totalAdded > 0 && prefs.syncNotificationEnabled) {
            NotificationHelper.showNewPoetrySyncedNotification(applicationContext, totalAdded)
        }
        return Result.success()
    }
}

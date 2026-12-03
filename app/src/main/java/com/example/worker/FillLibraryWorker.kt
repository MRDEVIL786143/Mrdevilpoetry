package com.example.worker

import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.example.MRDevilPoetryApp
import com.example.R
import com.example.domain.model.GeminiErrorType
import com.example.domain.model.GeminiResult
import com.example.domain.model.PoemCategories
import kotlinx.coroutines.delay

class FillLibraryWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as MRDevilPoetryApp
        val container = app.container
        val controller = container.fillLibraryController
        val categories = inputData.getStringArray(KEY_CATEGORIES)?.toList()?.takeIf { it.isNotEmpty() }
            ?: listOf(PoemCategories.all.first())
        val targetTotal = inputData.getInt(KEY_TOTAL_COUNT, 10).coerceIn(10, 100)

        controller.resetFlags()
        NotificationHelper.ensureChannels(applicationContext)
        runCatching {
            setForeground(createForegroundInfo(0, targetTotal, "Preparing Gemini batch..."))
        }

        var completed = 0
        var totalAdded = 0
        var totalSkipped = 0
        var catIndex = 0
        var consecutiveErrors = 0

        while (completed < targetTotal && !controller.isStopped && !isStopped) {
            while (controller.isPaused && !controller.isStopped && !isStopped) {
                runCatching {
                    setForeground(createForegroundInfo(completed, targetTotal, "Paused ($completed / $targetTotal)"))
                }
                delay(500L)
            }
            if (controller.isStopped || isStopped) break

            val category = categories[catIndex % categories.size]
            catIndex++
            val batchSize = (targetTotal - completed).coerceAtMost(10)

            controller.updateProgress {
                it.copy(
                    isRunning = true,
                    currentCategory = category,
                    statusMessage = "Generating $batchSize shers for $category ($completed / $targetTotal)...",
                    errorMessage = null
                )
            }
            runCatching {
                setForeground(
                    createForegroundInfo(completed, targetTotal, "Composing $category ($completed / $targetTotal)")
                )
            }

            when (val res = container.geminiApiClient.generateShayariBatch(category = category, count = batchSize)) {
                is GeminiResult.Success -> {
                    consecutiveErrors = 0
                    val (added, skipped) = container.repository.insertGeneratedShersDeduplicated(
                        shers = res.shers,
                        author = "MR DEVIL"
                    )
                    completed += res.shers.size.coerceAtLeast(1)
                    totalAdded += added
                    totalSkipped += skipped

                    controller.updateProgress {
                        it.copy(
                            completedCount = completed.coerceAtMost(targetTotal),
                            addedCount = totalAdded,
                            skippedDuplicates = totalSkipped,
                            statusMessage = "Saved $totalAdded unique poems ($completed / $targetTotal)"
                        )
                    }
                    runCatching {
                        setForeground(
                            createForegroundInfo(
                                completed.coerceAtMost(targetTotal),
                                targetTotal,
                                "Saved $totalAdded unique poems"
                            )
                        )
                    }
                }
                is GeminiResult.Error -> {
                    if (res.type == GeminiErrorType.MISSING_KEY || res.type == GeminiErrorType.INVALID_KEY) {
                        controller.updateProgress {
                            it.copy(
                                isRunning = false,
                                isPaused = false,
                                errorMessage = res.message,
                                statusMessage = "Stopped due to API key issue."
                            )
                        }
                        return Result.failure()
                    }
                    if (res.type == GeminiErrorType.RATE_LIMIT) {
                        consecutiveErrors++
                        val backoffMs = (8000L * (1 shl (consecutiveErrors - 1).coerceAtMost(2)))
                        controller.updateProgress {
                            it.copy(
                                statusMessage = "Rate limit (429): waiting ${backoffMs / 1000}s before retry..."
                            )
                        }
                        delay(backoffMs)
                        if (consecutiveErrors >= 4) {
                            controller.updateProgress {
                                it.copy(
                                    isRunning = false,
                                    errorMessage = res.message,
                                    statusMessage = "Stopped after repeated rate limits."
                                )
                            }
                            return Result.retry()
                        }
                        continue
                    } else {
                        consecutiveErrors++
                        if (consecutiveErrors >= 3) {
                            controller.updateProgress {
                                it.copy(
                                    isRunning = false,
                                    errorMessage = res.message,
                                    statusMessage = "Stopped: ${res.message}"
                                )
                            }
                            return Result.failure()
                        }
                    }
                }
            }

            if (completed < targetTotal && !controller.isStopped && !isStopped) {
                delay(4000L)
            }
        }

        val finalMessage = if (controller.isStopped || isStopped) {
            "Stopped early • $totalAdded poems added."
        } else {
            "Completed! Added $totalAdded unique poems ($totalSkipped duplicates skipped)."
        }

        controller.updateProgress {
            it.copy(
                isRunning = false,
                isPaused = false,
                completedCount = completed.coerceAtMost(targetTotal),
                addedCount = totalAdded,
                skippedDuplicates = totalSkipped,
                statusMessage = finalMessage
            )
        }
        return Result.success()
    }

    private fun createForegroundInfo(progress: Int, max: Int, text: String): ForegroundInfo {
        val notification: Notification = NotificationCompat.Builder(
            applicationContext,
            NotificationHelper.CHANNEL_FILL_LIBRARY
        )
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Filling Poetry Library")
            .setContentText(text)
            .setProgress(max, progress, max <= 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                FOREGROUND_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(FOREGROUND_NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val KEY_CATEGORIES = "fill_categories"
        const val KEY_TOTAL_COUNT = "fill_total_count"
        private const val FOREGROUND_NOTIFICATION_ID = 3003
    }
}

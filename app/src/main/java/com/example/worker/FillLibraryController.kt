package com.example.worker

import android.content.Context
import com.example.domain.model.FillLibraryProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

class FillLibraryController(private val context: Context) {

    private val _progress = MutableStateFlow(FillLibraryProgress())
    val progress: StateFlow<FillLibraryProgress> = _progress.asStateFlow()

    private val pausedFlag = AtomicBoolean(false)
    private val stoppedFlag = AtomicBoolean(false)

    val isPaused: Boolean
        get() = pausedFlag.get()

    val isStopped: Boolean
        get() = stoppedFlag.get()

    fun start(categories: List<String>, totalCount: Int) {
        if (categories.isEmpty() || totalCount <= 0) return
        pausedFlag.set(false)
        stoppedFlag.set(false)
        _progress.value = FillLibraryProgress(
            isRunning = true,
            isPaused = false,
            completedCount = 0,
            targetCount = totalCount,
            addedCount = 0,
            skippedDuplicates = 0,
            currentCategory = categories.first(),
            statusMessage = "Starting background Gemini library fill...",
            errorMessage = null
        )
        WorkScheduler.enqueueFillLibrary(context, categories, totalCount)
    }

    fun pause() {
        if (!_progress.value.isRunning) return
        pausedFlag.set(true)
        _progress.update {
            it.copy(isPaused = true, statusMessage = "Paused at ${it.completedCount} / ${it.targetCount}")
        }
    }

    fun resume() {
        if (!_progress.value.isRunning) return
        pausedFlag.set(false)
        _progress.update {
            it.copy(isPaused = false, statusMessage = "Resuming ${it.currentCategory}...")
        }
    }

    fun stop() {
        stoppedFlag.set(true)
        pausedFlag.set(false)
        WorkScheduler.cancelFillLibrary(context)
        _progress.update {
            it.copy(
                isRunning = false,
                isPaused = false,
                statusMessage = "Stopped (${it.addedCount} poems saved)."
            )
        }
    }

    internal fun updateProgress(transform: (FillLibraryProgress) -> FillLibraryProgress) {
        _progress.update(transform)
    }

    internal fun resetFlags() {
        pausedFlag.set(false)
        stoppedFlag.set(false)
    }
}

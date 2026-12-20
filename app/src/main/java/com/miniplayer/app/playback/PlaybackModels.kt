package com.miniplayer.app.playback

import androidx.media3.common.PlaybackException
import java.io.FileNotFoundException
import java.io.IOException

enum class SleepTimerMode {
    OFF,
    MINUTES,
    END_OF_SONG,
}

const val SLEEP_TIMER_COMMAND = "com.miniplayer.app.SLEEP_TIMER"
const val SLEEP_TIMER_MODE = "mode"
const val SLEEP_TIMER_DURATION_MS = "duration_ms"
const val SLEEP_TIMER_DEADLINE_MS = "deadline_ms"
const val SLEEP_TIMER_ENTRY_ID = "entry_id"

const val PREVIOUS_RESTART_THRESHOLD_MS = 3_000L

enum class PreviousAction {
    RESTART_CURRENT,
    SKIP_PREVIOUS,
    NONE,
}

fun resolvePreviousAction(
    positionMs: Long,
    hasPrevious: Boolean,
    isRecoveringFromError: Boolean,
    thresholdMs: Long = PREVIOUS_RESTART_THRESHOLD_MS,
): PreviousAction = when {
    isRecoveringFromError -> if (hasPrevious) PreviousAction.SKIP_PREVIOUS else PreviousAction.NONE
    positionMs >= thresholdMs -> PreviousAction.RESTART_CURRENT
    hasPrevious -> PreviousAction.SKIP_PREVIOUS
    else -> PreviousAction.NONE
}

enum class PlaybackPhase {
    CONNECTING,
    IDLE,
    BUFFERING,
    READY,
    ENDED,
    ERROR,
}

enum class PlaybackErrorCategory {
    MISSING_FILE,
    PERMISSION,
    DECODER,
    IO,
    UNKNOWN,
}

data class PlaybackFailure(
    val category: PlaybackErrorCategory,
    val errorCode: Int,
)

object PlaybackErrorClassifier {
    fun classify(error: PlaybackException): PlaybackFailure = classify(error.errorCode, error.cause)

    fun classify(errorCode: Int, cause: Throwable? = null): PlaybackFailure {
        val causes = generateSequence(cause) { it.cause }.toList()
        val category = when {
            errorCode == PlaybackException.ERROR_CODE_IO_NO_PERMISSION ||
                causes.any { it is SecurityException } -> PlaybackErrorCategory.PERMISSION
            errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ||
                causes.any { it is FileNotFoundException } -> PlaybackErrorCategory.MISSING_FILE
            errorCode in 3000..4999 -> PlaybackErrorCategory.DECODER
            errorCode in 2000..2999 || causes.any { it is IOException } -> PlaybackErrorCategory.IO
            else -> PlaybackErrorCategory.UNKNOWN
        }
        return PlaybackFailure(category = category, errorCode = errorCode)
    }
}

class PlaybackErrorRecoveryPolicy(private val maxAutomaticSkips: Int = 3) {
    private var automaticSkipCount = 0
    private val failedIndices = mutableSetOf<Int>()

    fun shouldAutomaticallySkip(
        category: PlaybackErrorCategory,
        currentIndex: Int,
        nextIndex: Int,
    ): Boolean {
        failedIndices += currentIndex
        val canRecover = category == PlaybackErrorCategory.MISSING_FILE ||
            category == PlaybackErrorCategory.DECODER ||
            category == PlaybackErrorCategory.IO
        if (!canRecover || automaticSkipCount >= maxAutomaticSkips) return false
        if (nextIndex < 0 || nextIndex == currentIndex || nextIndex in failedIndices) return false
        automaticSkipCount++
        return true
    }

    fun reset() {
        automaticSkipCount = 0
        failedIndices.clear()
    }
}

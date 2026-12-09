package com.studio.sundial.service

import com.studio.sundial.data.local.SessionType
import com.studio.sundial.data.local.TaskPriority
import com.studio.sundial.data.local.TimerMode

enum class TimerRunStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED
}

enum class FocusPhase(val label: String, val sessionType: SessionType) {
    FOCUS("Focus", SessionType.FOCUS),
    SHORT_BREAK("Short Break", SessionType.SHORT_BREAK),
    LONG_BREAK("Long Break", SessionType.LONG_BREAK)
}

/**
 * Immutable snapshot of the active Pomodoro focus session emitted by [FocusTimerEngine]
 * and observed by [FocusTimerService], FocusViewModel, FullscreenFlipClockScreen, and the
 * floating mini-timer pill.
 */
data class FocusTimerSnapshot(
    val phase: FocusPhase = FocusPhase.FOCUS,
    val status: TimerRunStatus = TimerRunStatus.IDLE,
    val timerMode: TimerMode = TimerMode.COUNTDOWN,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val completedFocusCyclesInStreak: Int = 0,
    val sessionStartWallMillis: Long = 0L,
    val activeTaskId: Long? = null,
    val activeProjectId: Long? = null,
    val activeTaskTitle: String? = null,
    val activeTaskPriority: TaskPriority = TaskPriority.NONE,
    val activeTaskCompletedPomodoros: Int = 0,
    val activeTaskEstimatedPomodoros: Int = 1,
    val activeProjectName: String? = null,
    val isFaceDownDetected: Boolean = false,
    val strictBlockedPackageAlert: String? = null,
    val preEndWarningFired: Boolean = false,
    val lastCompletedPhase: FocusPhase? = null,
    val lastCompletedDurationSeconds: Int = 0
) {
    val isRunning: Boolean
        get() = status == TimerRunStatus.RUNNING

    val isPaused: Boolean
        get() = status == TimerRunStatus.PAUSED

    val isIdle: Boolean
        get() = status == TimerRunStatus.IDLE

    val isCompleted: Boolean
        get() = status == TimerRunStatus.COMPLETED

    val isSessionActive: Boolean
        get() = status == TimerRunStatus.RUNNING || status == TimerRunStatus.PAUSED

    val displaySeconds: Int
        get() = if (timerMode == TimerMode.COUNTUP && phase == FocusPhase.FOCUS) {
            elapsedSeconds.coerceAtLeast(0)
        } else {
            remainingSeconds.coerceAtLeast(0)
        }

    val formattedTime: String
        get() {
            val sec = displaySeconds
            val mins = sec / 60
            val rem = sec % 60
            return "%02d:%02d".format(mins, rem)
        }

    val minutesPart: String
        get() = "%02d".format((displaySeconds / 60).coerceAtMost(99))

    val secondsPart: String
        get() = "%02d".format(displaySeconds % 60)

    val progress: Float
        get() = when {
            timerMode == TimerMode.COUNTUP && phase == FocusPhase.FOCUS -> {
                ((elapsedSeconds % 3600).toFloat() / 3600f).coerceIn(0f, 1f)
            }
            totalSeconds <= 0 -> 0f
            else -> ((totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        }
}

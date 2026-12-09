package com.studio.sundial.service

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat
import com.studio.sundial.data.local.SessionType
import com.studio.sundial.data.local.TaskPriority
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.data.local.TimerMode
import com.studio.sundial.data.preferences.UserPreferences
import com.studio.sundial.data.preferences.UserPreferencesRepository
import com.studio.sundial.data.repository.SessionTelemetryRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Drift-free Pomodoro focus timer engine backed by [SystemClock.elapsedRealtime].
 * Shared as a singleton across [FocusTimerService], FocusViewModel, FullscreenFlipClockScreen,
 * and the floating mini-timer pill so session state never drifts or resets on rotation/backgrounding.
 */
@Singleton
class FocusTimerEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val sessionTelemetryRepository: SessionTelemetryRepository,
    private val strictModeEnforcer: StrictModeEnforcer
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(FocusTimerSnapshot())
    val state: StateFlow<FocusTimerSnapshot> = _state.asStateFlow()

    @Volatile
    private var latestPrefs: UserPreferences = UserPreferences()

    private var tickJob: Job? = null
    private var runningAnchorRealtimeMs: Long = 0L
    private var runningAnchorRemainingSec: Int = 25 * 60
    private var runningAnchorElapsedSec: Int = 0
    private var lastStrictCheckRealtimeMs: Long = 0L
    private var recordedDurationForCurrentSegment: Int = 0

    init {
        scope.launch {
            preferencesRepository.userPreferencesFlow.collectLatest { prefs ->
                latestPrefs = prefs
                syncIdleConfiguration(prefs)
            }
        }
        scope.launch {
            strictModeEnforcer.isFaceDown.collectLatest { faceDown ->
                _state.update { it.copy(isFaceDownDetected = faceDown) }
            }
        }
    }

    private fun syncIdleConfiguration(prefs: UserPreferences) {
        val current = _state.value
        if (current.status == TimerRunStatus.IDLE) {
            val targetSec = durationForPhase(current.phase, prefs)
            _state.update {
                it.copy(
                    timerMode = prefs.timerMode,
                    totalSeconds = targetSec,
                    remainingSeconds = targetSec,
                    elapsedSeconds = 0
                )
            }
        } else {
            _state.update { it.copy(timerMode = prefs.timerMode) }
        }
    }

    fun selectPhase(phase: FocusPhase) {
        stopTickerInternal()
        stopServiceSafe()
        val secs = durationForPhase(phase, latestPrefs)
        recordedDurationForCurrentSegment = 0
        _state.update {
            it.copy(
                phase = phase,
                status = TimerRunStatus.IDLE,
                totalSeconds = secs,
                remainingSeconds = secs,
                elapsedSeconds = 0,
                sessionStartWallMillis = 0L,
                preEndWarningFired = false,
                strictBlockedPackageAlert = null
            )
        }
    }

    fun selectSprintMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceIn(5, 180)
        scope.launch {
            preferencesRepository.updateTimerCycles(pomodoroMinutes = safeMinutes)
        }
        if (_state.value.status == TimerRunStatus.IDLE) {
            val secs = safeMinutes * 60
            _state.update {
                it.copy(
                    phase = FocusPhase.FOCUS,
                    totalSeconds = secs,
                    remainingSeconds = secs,
                    elapsedSeconds = 0
                )
            }
        }
    }

    fun setTimerMode(mode: TimerMode) {
        scope.launch {
            preferencesRepository.updateTimerCycles(timerMode = mode)
        }
        _state.update { it.copy(timerMode = mode) }
    }

    fun bindTask(taskWithDetails: TaskWithDetails) {
        _state.update {
            it.copy(
                activeTaskId = taskWithDetails.task.id,
                activeProjectId = taskWithDetails.task.projectId,
                activeTaskTitle = taskWithDetails.task.title,
                activeTaskPriority = taskWithDetails.task.priority,
                activeTaskCompletedPomodoros = taskWithDetails.task.completedPomodoros,
                activeTaskEstimatedPomodoros = taskWithDetails.task.estimatedPomodoros.coerceAtLeast(1),
                activeProjectName = taskWithDetails.project?.name ?: "Inbox"
            )
        }
    }

    fun unbindTask() {
        _state.update {
            it.copy(
                activeTaskId = null,
                activeProjectId = null,
                activeTaskTitle = null,
                activeTaskPriority = TaskPriority.NONE,
                activeTaskCompletedPomodoros = 0,
                activeTaskEstimatedPomodoros = 1,
                activeProjectName = null
            )
        }
    }

    fun startOrResume() {
        val current = _state.value
        if (current.status == TimerRunStatus.RUNNING) return

        val nowWall = System.currentTimeMillis()
        val startWall = if (current.status == TimerRunStatus.PAUSED && current.sessionStartWallMillis > 0L) {
            current.sessionStartWallMillis
        } else {
            nowWall
        }

        val initialTotal = if (current.status == TimerRunStatus.COMPLETED || current.remainingSeconds <= 0) {
            durationForPhase(current.phase, latestPrefs)
        } else {
            current.totalSeconds
        }
        val initialRemaining = if (current.status == TimerRunStatus.PAUSED && current.remainingSeconds > 0) {
            current.remainingSeconds
        } else {
            initialTotal
        }
        val initialElapsed = if (current.status == TimerRunStatus.PAUSED) current.elapsedSeconds else 0

        runningAnchorRealtimeMs = SystemClock.elapsedRealtime()
        runningAnchorRemainingSec = initialRemaining
        runningAnchorElapsedSec = initialElapsed
        if (current.status != TimerRunStatus.PAUSED) {
            recordedDurationForCurrentSegment = 0
        }

        _state.update {
            it.copy(
                status = TimerRunStatus.RUNNING,
                totalSeconds = initialTotal,
                remainingSeconds = initialRemaining,
                elapsedSeconds = initialElapsed,
                sessionStartWallMillis = startWall,
                preEndWarningFired = if (current.status == TimerRunStatus.PAUSED) it.preEndWarningFired else false,
                strictBlockedPackageAlert = null
            )
        }

        startServiceSafe()
        startTickerInternal()
    }

    fun pause() {
        val current = _state.value
        if (current.status != TimerRunStatus.RUNNING) return
        recomputeFromRealtimeClock()
        stopTickerInternal()
        _state.update { it.copy(status = TimerRunStatus.PAUSED) }
    }

    fun togglePlayPause() {
        if (_state.value.isRunning) pause() else startOrResume()
    }

    /**
     * Stops the current session. In COUNTUP mode, logs accumulated focus time if >= 60s.
     */
    fun stopAndReset() {
        val current = _state.value
        if (current.isRunning) {
            recomputeFromRealtimeClock()
        }
        val latest = _state.value
        stopTickerInternal()
        stopServiceSafe()

        if (latest.timerMode == TimerMode.COUNTUP &&
            latest.phase == FocusPhase.FOCUS &&
            latest.elapsedSeconds >= 60
        ) {
            val endWall = System.currentTimeMillis()
            val deltaSeconds = (latest.elapsedSeconds - recordedDurationForCurrentSegment).coerceAtLeast(0)
            if (deltaSeconds >= 60) {
                recordedDurationForCurrentSegment = latest.elapsedSeconds
                persistCompletedSession(latest, deltaSeconds, endWall)
            }
        }

        val resetSec = durationForPhase(latest.phase, latestPrefs)
        recordedDurationForCurrentSegment = 0
        _state.update {
            it.copy(
                status = TimerRunStatus.IDLE,
                totalSeconds = resetSec,
                remainingSeconds = resetSec,
                elapsedSeconds = 0,
                sessionStartWallMillis = 0L,
                preEndWarningFired = false,
                strictBlockedPackageAlert = null
            )
        }
    }

    /**
     * Extends an active, paused, or just-completed focus session by [extraMinutes] (+5m / +10m).
     * When invoked from the Session Complete banner, immediately resumes Focus and credits bonus minutes
     * when the extension concludes.
     */
    fun extendSession(extraMinutes: Int) {
        val extraSeconds = extraMinutes.coerceIn(1, 60) * 60
        val current = _state.value

        when (current.status) {
            TimerRunStatus.RUNNING -> {
                recomputeFromRealtimeClock()
                val updated = _state.value
                runningAnchorRealtimeMs = SystemClock.elapsedRealtime()
                runningAnchorRemainingSec = updated.remainingSeconds + extraSeconds
                runningAnchorElapsedSec = updated.elapsedSeconds
                _state.update {
                    it.copy(
                        totalSeconds = it.totalSeconds + extraSeconds,
                        remainingSeconds = runningAnchorRemainingSec,
                        preEndWarningFired = false
                    )
                }
            }
            TimerRunStatus.PAUSED -> {
                _state.update {
                    it.copy(
                        totalSeconds = it.totalSeconds + extraSeconds,
                        remainingSeconds = it.remainingSeconds + extraSeconds,
                        preEndWarningFired = false
                    )
                }
            }
            TimerRunStatus.COMPLETED -> {
                // Immediately resume focus for the bonus extension window
                val nowWall = System.currentTimeMillis()
                runningAnchorRealtimeMs = SystemClock.elapsedRealtime()
                runningAnchorRemainingSec = extraSeconds
                runningAnchorElapsedSec = 0
                recordedDurationForCurrentSegment = 0
                _state.update {
                    it.copy(
                        phase = FocusPhase.FOCUS,
                        status = TimerRunStatus.RUNNING,
                        totalSeconds = extraSeconds,
                        remainingSeconds = extraSeconds,
                        elapsedSeconds = 0,
                        sessionStartWallMillis = nowWall,
                        preEndWarningFired = false,
                        strictBlockedPackageAlert = null
                    )
                }
                startServiceSafe()
                startTickerInternal()
            }
            TimerRunStatus.IDLE -> {
                _state.update {
                    it.copy(
                        totalSeconds = it.totalSeconds + extraSeconds,
                        remainingSeconds = it.remainingSeconds + extraSeconds
                    )
                }
            }
        }
    }

    fun startRecommendedBreak() {
        val nextBreakPhase = recommendedBreakPhase()
        selectPhase(nextBreakPhase)
        startOrResume()
    }

    fun skipBreakAndReturnToFocus() {
        selectPhase(FocusPhase.FOCUS)
    }

    fun recommendedBreakPhase(): FocusPhase {
        val cycles = _state.value.completedFocusCyclesInStreak
        val interval = latestPrefs.longBreakInterval.coerceAtLeast(2)
        return if (cycles > 0 && cycles % interval == 0) {
            FocusPhase.LONG_BREAK
        } else {
            FocusPhase.SHORT_BREAK
        }
    }

    private fun startTickerInternal() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive && _state.value.status == TimerRunStatus.RUNNING) {
                recomputeFromRealtimeClock()
                checkStrictModeTransitions()
                delay(250L)
            }
        }
    }

    private fun stopTickerInternal() {
        tickJob?.cancel()
        tickJob = null
    }

    /**
     * Core drift-free tick calculation using [SystemClock.elapsedRealtime].
     */
    internal fun recomputeFromRealtimeClock(nowRealtimeMs: Long = SystemClock.elapsedRealtime()) {
        val current = _state.value
        if (current.status != TimerRunStatus.RUNNING) return

        val deltaSeconds = ((nowRealtimeMs - runningAnchorRealtimeMs) / 1000L).toInt().coerceAtLeast(0)
        val newElapsed = runningAnchorElapsedSec + deltaSeconds

        if (current.timerMode == TimerMode.COUNTUP && current.phase == FocusPhase.FOCUS) {
            if (newElapsed != current.elapsedSeconds) {
                _state.update { it.copy(elapsedSeconds = newElapsed) }
            }
            return
        }

        val newRemaining = (runningAnchorRemainingSec - deltaSeconds).coerceAtLeast(0)

        // Optional 5-minute pre-end alert
        if (latestPrefs.endingSoonWarningEnabled &&
            !current.preEndWarningFired &&
            current.totalSeconds > 300 &&
            newRemaining in 1..300
        ) {
            _state.update { it.copy(preEndWarningFired = true) }
            triggerPreEndAlert()
        }

        if (newRemaining <= 0) {
            handleSessionFinished()
        } else if (newRemaining != current.remainingSeconds || newElapsed != current.elapsedSeconds) {
            _state.update {
                it.copy(
                    remainingSeconds = newRemaining,
                    elapsedSeconds = newElapsed
                )
            }
        }
    }

    private fun handleSessionFinished() {
        val finished = _state.value
        stopTickerInternal()
        val endWall = System.currentTimeMillis()
        val loggedDuration = finished.totalSeconds.coerceAtLeast(60)
        val nextCycles = if (finished.phase == FocusPhase.FOCUS) {
            finished.completedFocusCyclesInStreak + 1
        } else {
            finished.completedFocusCyclesInStreak
        }

        triggerCompletionAlerts(finished.phase)
        persistCompletedSession(finished, loggedDuration, endWall)

        _state.update {
            it.copy(
                status = TimerRunStatus.COMPLETED,
                remainingSeconds = 0,
                elapsedSeconds = finished.totalSeconds,
                completedFocusCyclesInStreak = nextCycles,
                activeTaskCompletedPomodoros = if (finished.phase == FocusPhase.FOCUS && finished.activeTaskId != null) {
                    it.activeTaskCompletedPomodoros + 1
                } else {
                    it.activeTaskCompletedPomodoros
                },
                lastCompletedPhase = finished.phase,
                lastCompletedDurationSeconds = loggedDuration
            )
        }

        val prefs = latestPrefs
        when {
            finished.phase == FocusPhase.FOCUS && !prefs.disableBreaks && prefs.autoStartBreak -> {
                startRecommendedBreak()
            }
            finished.phase != FocusPhase.FOCUS && prefs.autoStartNextPomodoro -> {
                selectPhase(FocusPhase.FOCUS)
                startOrResume()
            }
            finished.phase == FocusPhase.FOCUS && prefs.disableBreaks && prefs.autoStartNextPomodoro -> {
                selectPhase(FocusPhase.FOCUS)
                startOrResume()
            }
            else -> {
                stopServiceSafe()
            }
        }
    }

    private fun persistCompletedSession(
        snapshot: FocusTimerSnapshot,
        durationSeconds: Int,
        endWallMillis: Long
    ) {
        val startWall = snapshot.sessionStartWallMillis.takeIf { it > 0L }
            ?: (endWallMillis - durationSeconds * 1000L)
        scope.launch {
            sessionTelemetryRepository.recordSession(
                taskId = snapshot.activeTaskId,
                projectId = snapshot.activeProjectId,
                startTimeMillis = startWall,
                endTimeMillis = endWallMillis,
                durationSeconds = durationSeconds,
                sessionType = snapshot.phase.sessionType,
                timerMode = snapshot.timerMode
            )
            com.studio.sundial.widget.SundialWidgetUpdater.refreshAll(context)
        }
    }

    private fun checkStrictModeTransitions() {
        val prefs = latestPrefs
        if (!prefs.strictModeEnabled || !prefs.strictBlockApps) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastStrictCheckRealtimeMs < 2_500L) return
        lastStrictCheckRealtimeMs = now

        val blockedPkg = strictModeEnforcer.detectBlockedForegroundPackage(prefs.blockedAppPackages)
        if (blockedPkg != _state.value.strictBlockedPackageAlert) {
            _state.update { it.copy(strictBlockedPackageAlert = blockedPkg) }
        }
    }

    private fun triggerPreEndAlert() {
        runCatching {
            val vol = (latestPrefs.alertVolume * 80).toInt().coerceIn(10, 100)
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, vol)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 220)
            scope.launch {
                delay(400L)
                runCatching { tone.release() }
            }
        }
    }

    private fun triggerCompletionAlerts(phase: FocusPhase) {
        val prefs = latestPrefs
        // Sound cue
        if (prefs.alertVolume > 0.01f) {
            runCatching {
                val vol = (prefs.alertVolume * 100).toInt().coerceIn(10, 100)
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, vol)
                val toneType = if (phase == FocusPhase.FOCUS) {
                    ToneGenerator.TONE_PROP_BEEP2
                } else {
                    ToneGenerator.TONE_PROP_ACK
                }
                tone.startTone(toneType, 650)
                scope.launch {
                    delay(850L)
                    runCatching { tone.release() }
                }
            }
        }

        // Configurable vibration pattern (1s / 3s / 5s)
        val vibSec = prefs.vibrationDurationSec
        if (vibSec > 0) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Vibrator::class.java)
                }
                if (vibrator?.hasVibrator() == true) {
                    val pattern = when (vibSec) {
                        3 -> longArrayOf(0L, 600L, 250L, 600L, 250L, 1300L)
                        5 -> longArrayOf(0L, 800L, 250L, 800L, 250L, 800L, 250L, 1850L)
                        else -> longArrayOf(0L, 1000L)
                    }
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
                }
            }
        }
    }

    private fun durationForPhase(phase: FocusPhase, prefs: UserPreferences): Int = when (phase) {
        FocusPhase.FOCUS -> prefs.pomodoroMinutes * 60
        FocusPhase.SHORT_BREAK -> prefs.shortBreakMinutes * 60
        FocusPhase.LONG_BREAK -> prefs.longBreakMinutes * 60
    }

    private fun startServiceSafe() {
        runCatching {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = FocusTimerService.ACTION_START_OR_SYNC
            }
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private fun stopServiceSafe() {
        runCatching {
            context.stopService(Intent(context, FocusTimerService::class.java))
        }
    }
}

package com.studio.sundial.ui.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.data.local.TimerMode
import com.studio.sundial.data.preferences.AmbientTrack
import com.studio.sundial.data.preferences.CircadianMode
import com.studio.sundial.data.preferences.UserPreferences
import com.studio.sundial.data.preferences.UserPreferencesRepository
import com.studio.sundial.data.repository.SessionTelemetryRepository
import com.studio.sundial.data.repository.TaskRepository
import com.studio.sundial.data.repository.TelemetrySummary
import com.studio.sundial.domain.audio.ProceduralAmbientAudioEngine
import com.studio.sundial.service.FocusPhase
import com.studio.sundial.service.FocusTimerEngine
import com.studio.sundial.service.FocusTimerSnapshot
import com.studio.sundial.service.InstalledAppItem
import com.studio.sundial.service.StrictModeEnforcer
import com.studio.sundial.service.StrictPermissionReadiness
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StrictModeDraft(
    val strictModeEnabled: Boolean = false,
    val strictLockPhone: Boolean = false,
    val strictBlockApps: Boolean = false,
    val blockedAppPackages: Set<String> = emptySet(),
    val strictFlipPhone: Boolean = false,
    val strictProhibitExit: Boolean = false,
    val strictBlockNotifications: Boolean = false,
    val blockedNotificationPackages: Set<String> = emptySet()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FocusViewModel @Inject constructor(
    private val timerEngine: FocusTimerEngine,
    private val preferencesRepository: UserPreferencesRepository,
    private val taskRepository: TaskRepository,
    private val sessionTelemetryRepository: SessionTelemetryRepository,
    private val ambientAudioEngine: ProceduralAmbientAudioEngine,
    private val strictModeEnforcer: StrictModeEnforcer
) : ViewModel() {

    val timerState: StateFlow<FocusTimerSnapshot> = timerEngine.state

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val activeTasks: StateFlow<List<TaskWithDetails>> = taskRepository.allTasks
        .map { list -> list.filter { !it.task.isCompleted } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val boundTaskDetails: StateFlow<TaskWithDetails?> = combine(
        timerState.map { it.activeTaskId },
        taskRepository.allTasks
    ) { activeId, all ->
        activeId?.let { id -> all.firstOrNull { it.task.id == id } }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val telemetry: StateFlow<TelemetrySummary> = preferences
        .map { it.dailyFocusGoalMinutes }
        .flatMapLatest { goal -> sessionTelemetryRepository.observeTelemetrySummary(goal) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TelemetrySummary()
        )

    val isAmbientPlaying: StateFlow<Boolean> = ambientAudioEngine.isPlaying

    private val _permissionReadiness = MutableStateFlow(strictModeEnforcer.checkPermissionReadiness())
    val permissionReadiness: StateFlow<StrictPermissionReadiness> = _permissionReadiness.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = strictModeEnforcer.queryLaunchableApps()
        }
    }

    fun refreshPermissionReadiness() {
        _permissionReadiness.value = strictModeEnforcer.checkPermissionReadiness()
    }

    fun startOrResume() = timerEngine.startOrResume()

    fun pause() = timerEngine.pause()

    fun togglePlayPause() = timerEngine.togglePlayPause()

    fun stopAndReset() = timerEngine.stopAndReset()

    fun extendSession(minutes: Int) = timerEngine.extendSession(minutes)

    fun startBreak() = timerEngine.startRecommendedBreak()

    fun skipBreak() = timerEngine.skipBreakAndReturnToFocus()

    fun selectPhase(phase: FocusPhase) = timerEngine.selectPhase(phase)

    fun selectSprintMinutes(minutes: Int) = timerEngine.selectSprintMinutes(minutes)

    fun bindTask(taskWithDetails: TaskWithDetails) = timerEngine.bindTask(taskWithDetails)

    fun unbindTask() = timerEngine.unbindTask()

    fun completeBoundTask() {
        val current = boundTaskDetails.value ?: return
        viewModelScope.launch {
            taskRepository.toggleTaskCompleted(current.task)
            timerEngine.unbindTask()
        }
    }

    fun toggleTaskCompleted(taskWithDetails: TaskWithDetails) {
        viewModelScope.launch {
            taskRepository.toggleTaskCompleted(taskWithDetails.task)
        }
    }

    fun setTimerMode(mode: TimerMode) = timerEngine.setTimerMode(mode)

    fun setCircadianMode(mode: CircadianMode) {
        viewModelScope.launch { preferencesRepository.setCircadianMode(mode) }
    }

    fun toggleStealthMode() {
        val next = !preferences.value.stealthRedactionMode
        viewModelScope.launch { preferencesRepository.setStealthRedactionMode(next) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.updateTimerCycles(keepScreenOn = enabled) }
    }

    fun applyStrictModeDraft(draft: StrictModeDraft) {
        viewModelScope.launch {
            val anyRuleOn = draft.strictLockPhone ||
                draft.strictBlockApps ||
                draft.strictFlipPhone ||
                draft.strictProhibitExit ||
                draft.strictBlockNotifications
            val enabled = draft.strictModeEnabled && anyRuleOn
            preferencesRepository.updateStrictMode(
                strictModeEnabled = enabled,
                strictLockPhone = if (enabled) draft.strictLockPhone else false,
                strictBlockApps = if (enabled) draft.strictBlockApps else false,
                blockedAppPackages = draft.blockedAppPackages,
                strictFlipPhone = if (enabled) draft.strictFlipPhone else false,
                strictProhibitExit = if (enabled) draft.strictProhibitExit else false,
                strictBlockNotifications = if (enabled) draft.strictBlockNotifications else false,
                blockedNotificationPackages = draft.blockedNotificationPackages
            )
        }
    }

    fun setAmbientTrackVolume(track: AmbientTrack, volume: Float) {
        viewModelScope.launch {
            preferencesRepository.setAmbientTrackVolume(track, volume)
            val updated = preferences.value.activeSoundVolumes.toMutableMap().apply {
                if (track == AmbientTrack.NONE) {
                    AmbientTrack.entries.forEach { this[it] = 0f }
                } else {
                    this[track] = volume.coerceIn(0f, 1f)
                }
            }
            ambientAudioEngine.updateMix(updated, preferences.value.masterAmbientVolume)
        }
    }

    fun toggleAmbientTrack(track: AmbientTrack, enabled: Boolean) {
        if (track == AmbientTrack.NONE) {
            stopAmbientAudio()
            return
        }
        val currentVol = preferences.value.activeSoundVolumes[track] ?: 0f
        val nextVol = if (enabled) {
            if (currentVol > 0.05f) currentVol else 0.55f
        } else {
            0f
        }
        setAmbientTrackVolume(track, nextVol)
    }

    fun setMasterAmbientVolume(volume: Float) {
        viewModelScope.launch {
            preferencesRepository.setMasterAmbientVolume(volume)
            ambientAudioEngine.updateMix(preferences.value.activeSoundVolumes, volume)
        }
    }

    fun stopAmbientAudio() {
        ambientAudioEngine.stop()
        viewModelScope.launch { preferencesRepository.clearAllAmbientTracks() }
    }

    fun toggleAmbientMute() {
        if (ambientAudioEngine.isPlaying.value) {
            ambientAudioEngine.stop()
        } else {
            val vols = preferences.value.activeSoundVolumes
            if (vols.any { (k, v) -> k != AmbientTrack.NONE && v > 0.01f }) {
                ambientAudioEngine.updateMix(vols, preferences.value.masterAmbientVolume, autoStartWhenActive = true)
            } else {
                setAmbientTrackVolume(AmbientTrack.RAIN, 0.55f)
            }
        }
    }
}

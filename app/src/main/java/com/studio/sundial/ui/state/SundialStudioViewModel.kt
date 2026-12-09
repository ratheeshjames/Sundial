package com.studio.sundial.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.sundial.data.local.BotanicalLogEntity
import com.studio.sundial.data.local.BotanicalStateEntity
import com.studio.sundial.data.local.FocusGroupEntity
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.data.preferences.CircadianMode
import com.studio.sundial.data.preferences.ThemeMode
import com.studio.sundial.data.preferences.UserPreferences
import com.studio.sundial.data.preferences.UserPreferencesRepository
import com.studio.sundial.data.repository.BotanicalRepository
import com.studio.sundial.data.repository.SessionTelemetryRepository
import com.studio.sundial.data.repository.TaskRepository
import com.studio.sundial.data.repository.TelemetrySummary
import com.studio.sundial.domain.audio.ProceduralAmbientAudioEngine
import com.studio.sundial.domain.portability.DataPortabilityManager
import com.studio.sundial.service.FocusTimerEngine
import com.studio.sundial.service.FocusTimerSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Activity-scoped Studio ViewModel backing Insights, Grove, Settings, Timer Calibration,
 * App Lock/Stealth toggles, and the persistent Floating Mini-Timer Pill.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SundialStudioViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val taskRepository: TaskRepository,
    private val sessionTelemetryRepository: SessionTelemetryRepository,
    private val botanicalRepository: BotanicalRepository,
    private val ambientAudioEngine: ProceduralAmbientAudioEngine,
    private val dataPortabilityManager: DataPortabilityManager,
    private val timerEngine: FocusTimerEngine
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    val timerState: StateFlow<FocusTimerSnapshot> = timerEngine.state

    val tasks: StateFlow<List<TaskWithDetails>> = taskRepository.allTasks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val telemetry: StateFlow<TelemetrySummary> = preferences
        .map { it.dailyFocusGoalMinutes }
        .flatMapLatest { goalMin ->
            sessionTelemetryRepository.observeTelemetrySummary(dailyGoalMinutes = goalMin)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TelemetrySummary()
        )

    val botanicalState: StateFlow<BotanicalStateEntity> = botanicalRepository.botanicalState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BotanicalStateEntity()
        )

    val activeOrbs = botanicalRepository.observeActiveOrbs()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val botanicalLogs: StateFlow<List<BotanicalLogEntity>> = botanicalRepository.observeRecentLogs(12)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val focusGroups: StateFlow<List<FocusGroupEntity>> = botanicalRepository.allGroups
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch {
            botanicalRepository.ensureInitializedAndRecordDailyLogin()
        }
    }

    fun toggleTimer() = timerEngine.togglePlayPause()

    fun toggleStealthMode() {
        val next = !preferences.value.stealthRedactionMode
        viewModelScope.launch { preferencesRepository.setStealthRedactionMode(next) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseDynamicColor(enabled) }
    }

    fun setOledPitchBlackMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setOledPitchBlack(enabled) }
    }

    fun setCircadianMode(mode: CircadianMode) {
        viewModelScope.launch { preferencesRepository.setCircadianMode(mode) }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setBiometricLockEnabled(enabled) }
    }

    fun updateTimerDurations(focusMinutes: Int, shortBreakMinutes: Int, longBreakMinutes: Int) {
        viewModelScope.launch {
            preferencesRepository.updateTimerCycles(
                pomodoroMinutes = focusMinutes,
                shortBreakMinutes = shortBreakMinutes,
                longBreakMinutes = longBreakMinutes
            )
        }
    }

    fun harvestSunlightOrb(orbId: Long) {
        viewModelScope.launch { botanicalRepository.harvestOrb(orbId) }
    }

    fun toggleGroupMembership(group: FocusGroupEntity) {
        viewModelScope.launch { botanicalRepository.toggleGroupMembership(group.id, !group.isJoined) }
    }

    fun handleWidgetLaunch(taskId: Long?, autoStartFocus: Boolean) {
        viewModelScope.launch {
            if (taskId != null && taskId > 0L) {
                val match = tasks.value.firstOrNull { it.task.id == taskId }
                if (match != null) {
                    timerEngine.bindTask(match)
                }
            }
            if (autoStartFocus && !timerEngine.state.value.isRunning) {
                timerEngine.startOrResume()
            }
        }
    }

    suspend fun exportJsonSnapshot(): String = dataPortabilityManager.exportJsonSnapshot()

    override fun onCleared() {
        ambientAudioEngine.release()
        super.onCleared()
    }
}

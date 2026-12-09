package com.studio.sundial.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.sundial.data.preferences.CircadianMode
import com.studio.sundial.data.preferences.ThemeMode
import com.studio.sundial.data.preferences.UserPreferences
import com.studio.sundial.data.preferences.UserPreferencesRepository
import com.studio.sundial.domain.portability.DataPortabilityManager
import com.studio.sundial.domain.portability.ImportSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val dataPortabilityManager: DataPortabilityManager
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    fun setDailyFocusGoalMinutes(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setDailyFocusGoalMinutes(minutes) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseDynamicColor(enabled) }
    }

    fun setOledPitchBlack(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setOledPitchBlack(enabled) }
    }

    fun setCircadianCanvasEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setCircadianCanvasEnabled(enabled) }
    }

    fun setCircadianMode(mode: CircadianMode) {
        viewModelScope.launch { preferencesRepository.setCircadianMode(mode) }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setBiometricLockEnabled(enabled) }
    }

    fun setStealthRedactionMode(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setStealthRedactionMode(enabled) }
    }

    fun updateTimerCycles(
        pomodoroMinutes: Int? = null,
        shortBreakMinutes: Int? = null,
        longBreakMinutes: Int? = null,
        longBreakInterval: Int? = null,
        autoStartNextPomodoro: Boolean? = null,
        autoStartBreak: Boolean? = null,
        disableBreaks: Boolean? = null,
        keepScreenOn: Boolean? = null
    ) {
        viewModelScope.launch {
            preferencesRepository.updateTimerCycles(
                pomodoroMinutes = pomodoroMinutes,
                shortBreakMinutes = shortBreakMinutes,
                longBreakMinutes = longBreakMinutes,
                longBreakInterval = longBreakInterval,
                autoStartNextPomodoro = autoStartNextPomodoro,
                autoStartBreak = autoStartBreak,
                disableBreaks = disableBreaks,
                keepScreenOn = keepScreenOn
            )
        }
    }

    fun updateAlertsAndOverlay(
        alertVolume: Float? = null,
        pomodoroEndSound: String? = null,
        breakEndSound: String? = null,
        vibrationDurationSec: Int? = null,
        scheduledTimeAnnouncements: Boolean? = null,
        endingSoonWarningEnabled: Boolean? = null,
        floatingTimerOverlayEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            preferencesRepository.updateAlertsAndOverlay(
                alertVolume = alertVolume,
                pomodoroEndSound = pomodoroEndSound,
                breakEndSound = breakEndSound,
                vibrationDurationSec = vibrationDurationSec,
                scheduledTimeAnnouncements = scheduledTimeAnnouncements,
                endingSoonWarningEnabled = endingSoonWarningEnabled,
                floatingTimerOverlayEnabled = floatingTimerOverlayEnabled
            )
        }
    }

    suspend fun writeJsonBackupToUri(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = dataPortabilityManager.exportJsonSnapshot()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open destination file")
            payload.length
        }
    }

    suspend fun restoreJsonBackupFromUri(context: Context, uri: Uri): Result<ImportSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to read selected backup file")
                dataPortabilityManager.importJsonSnapshot(raw)
            }
        }

    suspend fun writeTelemetryCsvToUri(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val csv = dataPortabilityManager.exportTelemetryCsv()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to write CSV file")
            csv.lines().count { it.isNotBlank() }.coerceAtLeast(1) - 1
        }
    }

    suspend fun writeScheduleIcsToUri(context: Context, uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val ics = dataPortabilityManager.exportCalendarIcs()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(ics.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to write ICS file")
            ics.split("BEGIN:VEVENT").size - 1
        }
    }
}

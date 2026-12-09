package com.studio.sundial.data.preferences

import com.studio.sundial.data.local.TaskSortOrder
import com.studio.sundial.data.local.TimerMode
import com.studio.sundial.ui.theme.CircadianPhase

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class CircadianMode(val label: String) {
    AUTO("Auto Solar"),
    DAWN_AMBER("Dawn Amber"),
    MIDDAY_CRISP_SKY("Midday Sky"),
    DUSK_INDIGO("Dusk Indigo"),
    STARLIT_NIGHT("Starlit Night");

    fun resolvePhase(): CircadianPhase = when (this) {
        AUTO -> CircadianPhase.fromCurrentHour()
        DAWN_AMBER -> CircadianPhase.DAWN_AMBER
        MIDDAY_CRISP_SKY -> CircadianPhase.MIDDAY_CRISP_SKY
        DUSK_INDIGO -> CircadianPhase.DUSK_INDIGO
        STARLIT_NIGHT -> CircadianPhase.STARLIT_NIGHT
    }
}

/**
 * All 13 offline procedural ambient soundscapes supported by ProceduralAmbientAudioEngine.
 */
enum class AmbientTrack(val displayName: String, val category: String) {
    NONE("None", "Silence"),
    TIC_TAC("Tic-tac", "Rhythm"),
    COUNTDOWN("Countdown", "Rhythm"),
    WIND_WITH_CRICKETS("Wind With Crickets", "Nature"),
    CLASS_ROOM("Class Room", "Spaces"),
    WILDERNESS("Wilderness", "Nature"),
    STREAM("Stream", "Water"),
    OCEAN_SHORE("Ocean Shore", "Water"),
    RAIN("Rain", "Water"),
    CAFE("Cafe", "Spaces"),
    BONFIRE("Bonfire", "Warmth"),
    LIBRARY("Library", "Spaces"),
    WIND("Wind", "Nature");

    companion object {
        val defaultVolumes: Map<AmbientTrack, Float> = entries.associateWith { 0f }
    }
}

data class UserPreferences(
    // Timer Cycles
    val pomodoroMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val longBreakInterval: Int = 4,
    val timerMode: TimerMode = TimerMode.COUNTDOWN,
    val autoStartNextPomodoro: Boolean = false,
    val autoStartBreak: Boolean = false,
    val disableBreaks: Boolean = false,
    val keepScreenOn: Boolean = false,

    // Alerts & Overlay
    val alertVolume: Float = 0.8f,
    val pomodoroEndSound: String = "Terracotta Bell",
    val breakEndSound: String = "Soft Chime",
    val vibrationDurationSec: Int = 1,
    val scheduledTimeAnnouncements: Boolean = false,
    val endingSoonWarningEnabled: Boolean = true,
    val floatingTimerOverlayEnabled: Boolean = false,

    // Strict Mode Rules
    val strictModeEnabled: Boolean = false,
    val strictLockPhone: Boolean = false,
    val strictBlockApps: Boolean = false,
    val blockedAppPackages: Set<String> = emptySet(),
    val strictFlipPhone: Boolean = false,
    val strictProhibitExit: Boolean = false,
    val strictBlockNotifications: Boolean = false,
    val blockedNotificationPackages: Set<String> = emptySet(),

    // Ambient Mixer
    val activeSoundVolumes: Map<AmbientTrack, Float> = AmbientTrack.defaultVolumes,
    val masterAmbientVolume: Float = 0.7f,

    // Goals, Theme & Privacy
    val dailyFocusGoalMinutes: Int = 180,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val oledPitchBlack: Boolean = false,
    val circadianCanvasEnabled: Boolean = true,
    val circadianMode: CircadianMode = CircadianMode.AUTO,
    val biometricLockEnabled: Boolean = false,
    val stealthRedactionMode: Boolean = false,
    val taskSortOrder: TaskSortOrder = TaskSortOrder.MANUAL
)

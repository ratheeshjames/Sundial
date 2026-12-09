package com.studio.sundial.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.studio.sundial.data.local.TaskSortOrder
import com.studio.sundial.data.local.TimerMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sundial_user_preferences"
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json
) {
    private object Keys {
        // Timer Cycles
        val POMODORO_MINUTES = intPreferencesKey("pomodoro_minutes")
        val SHORT_BREAK_MINUTES = intPreferencesKey("short_break_minutes")
        val LONG_BREAK_MINUTES = intPreferencesKey("long_break_minutes")
        val LONG_BREAK_INTERVAL = intPreferencesKey("long_break_interval")
        val TIMER_MODE = stringPreferencesKey("timer_mode")
        val AUTO_START_NEXT_POMODORO = booleanPreferencesKey("auto_start_next_pomodoro")
        val AUTO_START_BREAK = booleanPreferencesKey("auto_start_break")
        val DISABLE_BREAKS = booleanPreferencesKey("disable_breaks")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")

        // Alerts & Overlay
        val ALERT_VOLUME = floatPreferencesKey("alert_volume")
        val POMODORO_END_SOUND = stringPreferencesKey("pomodoro_end_sound")
        val BREAK_END_SOUND = stringPreferencesKey("break_end_sound")
        val VIBRATION_DURATION_SEC = intPreferencesKey("vibration_duration_sec")
        val SCHEDULED_TIME_ANNOUNCEMENTS = booleanPreferencesKey("scheduled_time_announcements")
        val ENDING_SOON_WARNING_ENABLED = booleanPreferencesKey("ending_soon_warning_enabled")
        val FLOATING_TIMER_OVERLAY_ENABLED = booleanPreferencesKey("floating_timer_overlay_enabled")

        // Strict Mode Rules
        val STRICT_MODE_ENABLED = booleanPreferencesKey("strict_mode_enabled")
        val STRICT_LOCK_PHONE = booleanPreferencesKey("strict_lock_phone")
        val STRICT_BLOCK_APPS = booleanPreferencesKey("strict_block_apps")
        val BLOCKED_APP_PACKAGES = stringSetPreferencesKey("blocked_app_packages")
        val STRICT_FLIP_PHONE = booleanPreferencesKey("strict_flip_phone")
        val STRICT_PROHIBIT_EXIT = booleanPreferencesKey("strict_prohibit_exit")
        val STRICT_BLOCK_NOTIFICATIONS = booleanPreferencesKey("strict_block_notifications")
        val BLOCKED_NOTIFICATION_PACKAGES = stringSetPreferencesKey("blocked_notification_packages")

        // Ambient Mixer
        val ACTIVE_SOUND_VOLUMES_JSON = stringPreferencesKey("active_sound_volumes_json")
        val MASTER_AMBIENT_VOLUME = floatPreferencesKey("master_ambient_volume")

        // Goals, Theme & Privacy
        val DAILY_FOCUS_GOAL_MINUTES = intPreferencesKey("daily_focus_goal_minutes")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val OLED_PITCH_BLACK = booleanPreferencesKey("oled_pitch_black")
        val CIRCADIAN_CANVAS_ENABLED = booleanPreferencesKey("circadian_canvas_enabled")
        val CIRCADIAN_MODE = stringPreferencesKey("circadian_mode")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val STEALTH_REDACTION_MODE = booleanPreferencesKey("stealth_redaction_mode")
        val TASK_SORT_ORDER = stringPreferencesKey("task_sort_order")
    }

    val userPreferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            pomodoroMinutes = prefs[Keys.POMODORO_MINUTES] ?: 25,
            shortBreakMinutes = prefs[Keys.SHORT_BREAK_MINUTES] ?: 5,
            longBreakMinutes = prefs[Keys.LONG_BREAK_MINUTES] ?: 15,
            longBreakInterval = prefs[Keys.LONG_BREAK_INTERVAL] ?: 4,
            timerMode = prefs[Keys.TIMER_MODE]?.let { enumValueOrNull<TimerMode>(it) } ?: TimerMode.COUNTDOWN,
            autoStartNextPomodoro = prefs[Keys.AUTO_START_NEXT_POMODORO] ?: false,
            autoStartBreak = prefs[Keys.AUTO_START_BREAK] ?: false,
            disableBreaks = prefs[Keys.DISABLE_BREAKS] ?: false,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,

            alertVolume = (prefs[Keys.ALERT_VOLUME] ?: 0.8f).coerceIn(0f, 1f),
            pomodoroEndSound = prefs[Keys.POMODORO_END_SOUND] ?: "Terracotta Bell",
            breakEndSound = prefs[Keys.BREAK_END_SOUND] ?: "Soft Chime",
            vibrationDurationSec = prefs[Keys.VIBRATION_DURATION_SEC] ?: 1,
            scheduledTimeAnnouncements = prefs[Keys.SCHEDULED_TIME_ANNOUNCEMENTS] ?: false,
            endingSoonWarningEnabled = prefs[Keys.ENDING_SOON_WARNING_ENABLED] ?: true,
            floatingTimerOverlayEnabled = prefs[Keys.FLOATING_TIMER_OVERLAY_ENABLED] ?: false,

            strictModeEnabled = prefs[Keys.STRICT_MODE_ENABLED] ?: false,
            strictLockPhone = prefs[Keys.STRICT_LOCK_PHONE] ?: false,
            strictBlockApps = prefs[Keys.STRICT_BLOCK_APPS] ?: false,
            blockedAppPackages = prefs[Keys.BLOCKED_APP_PACKAGES] ?: emptySet(),
            strictFlipPhone = prefs[Keys.STRICT_FLIP_PHONE] ?: false,
            strictProhibitExit = prefs[Keys.STRICT_PROHIBIT_EXIT] ?: false,
            strictBlockNotifications = prefs[Keys.STRICT_BLOCK_NOTIFICATIONS] ?: false,
            blockedNotificationPackages = prefs[Keys.BLOCKED_NOTIFICATION_PACKAGES] ?: emptySet(),

            activeSoundVolumes = decodeSoundVolumes(prefs[Keys.ACTIVE_SOUND_VOLUMES_JSON]),
            masterAmbientVolume = (prefs[Keys.MASTER_AMBIENT_VOLUME] ?: 0.7f).coerceIn(0f, 1f),

            dailyFocusGoalMinutes = prefs[Keys.DAILY_FOCUS_GOAL_MINUTES] ?: 180,
            themeMode = prefs[Keys.THEME_MODE]?.let { enumValueOrNull<ThemeMode>(it) } ?: ThemeMode.SYSTEM,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            oledPitchBlack = prefs[Keys.OLED_PITCH_BLACK] ?: false,
            circadianCanvasEnabled = prefs[Keys.CIRCADIAN_CANVAS_ENABLED] ?: true,
            circadianMode = prefs[Keys.CIRCADIAN_MODE]?.let { enumValueOrNull<CircadianMode>(it) }
                ?: CircadianMode.AUTO,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false,
            stealthRedactionMode = prefs[Keys.STEALTH_REDACTION_MODE] ?: false,
            taskSortOrder = prefs[Keys.TASK_SORT_ORDER]?.let { enumValueOrNull<TaskSortOrder>(it) }
                ?: TaskSortOrder.MANUAL
        )
    }

    // Timer Cycles setters
    suspend fun updateTimerCycles(
        pomodoroMinutes: Int? = null,
        shortBreakMinutes: Int? = null,
        longBreakMinutes: Int? = null,
        longBreakInterval: Int? = null,
        timerMode: TimerMode? = null,
        autoStartNextPomodoro: Boolean? = null,
        autoStartBreak: Boolean? = null,
        disableBreaks: Boolean? = null,
        keepScreenOn: Boolean? = null
    ) {
        context.userPreferencesDataStore.edit { prefs ->
            pomodoroMinutes?.let { prefs[Keys.POMODORO_MINUTES] = it.coerceIn(5, 180) }
            shortBreakMinutes?.let { prefs[Keys.SHORT_BREAK_MINUTES] = it.coerceIn(1, 30) }
            longBreakMinutes?.let { prefs[Keys.LONG_BREAK_MINUTES] = it.coerceIn(5, 60) }
            longBreakInterval?.let { prefs[Keys.LONG_BREAK_INTERVAL] = it.coerceIn(2, 12) }
            timerMode?.let { prefs[Keys.TIMER_MODE] = it.name }
            autoStartNextPomodoro?.let { prefs[Keys.AUTO_START_NEXT_POMODORO] = it }
            autoStartBreak?.let { prefs[Keys.AUTO_START_BREAK] = it }
            disableBreaks?.let { prefs[Keys.DISABLE_BREAKS] = it }
            keepScreenOn?.let { prefs[Keys.KEEP_SCREEN_ON] = it }
        }
    }

    // Alerts & Overlay setters
    suspend fun updateAlertsAndOverlay(
        alertVolume: Float? = null,
        pomodoroEndSound: String? = null,
        breakEndSound: String? = null,
        vibrationDurationSec: Int? = null,
        scheduledTimeAnnouncements: Boolean? = null,
        endingSoonWarningEnabled: Boolean? = null,
        floatingTimerOverlayEnabled: Boolean? = null
    ) {
        context.userPreferencesDataStore.edit { prefs ->
            alertVolume?.let { prefs[Keys.ALERT_VOLUME] = it.coerceIn(0f, 1f) }
            pomodoroEndSound?.let { prefs[Keys.POMODORO_END_SOUND] = it }
            breakEndSound?.let { prefs[Keys.BREAK_END_SOUND] = it }
            vibrationDurationSec?.let {
                val allowed = setOf(0, 1, 3, 5)
                prefs[Keys.VIBRATION_DURATION_SEC] = if (it in allowed) it else 1
            }
            scheduledTimeAnnouncements?.let { prefs[Keys.SCHEDULED_TIME_ANNOUNCEMENTS] = it }
            endingSoonWarningEnabled?.let { prefs[Keys.ENDING_SOON_WARNING_ENABLED] = it }
            floatingTimerOverlayEnabled?.let { prefs[Keys.FLOATING_TIMER_OVERLAY_ENABLED] = it }
        }
    }

    // Strict Mode setters
    suspend fun updateStrictMode(
        strictModeEnabled: Boolean? = null,
        strictLockPhone: Boolean? = null,
        strictBlockApps: Boolean? = null,
        blockedAppPackages: Set<String>? = null,
        strictFlipPhone: Boolean? = null,
        strictProhibitExit: Boolean? = null,
        strictBlockNotifications: Boolean? = null,
        blockedNotificationPackages: Set<String>? = null
    ) {
        context.userPreferencesDataStore.edit { prefs ->
            strictModeEnabled?.let { prefs[Keys.STRICT_MODE_ENABLED] = it }
            strictLockPhone?.let { prefs[Keys.STRICT_LOCK_PHONE] = it }
            strictBlockApps?.let { prefs[Keys.STRICT_BLOCK_APPS] = it }
            blockedAppPackages?.let { prefs[Keys.BLOCKED_APP_PACKAGES] = it }
            strictFlipPhone?.let { prefs[Keys.STRICT_FLIP_PHONE] = it }
            strictProhibitExit?.let { prefs[Keys.STRICT_PROHIBIT_EXIT] = it }
            strictBlockNotifications?.let { prefs[Keys.STRICT_BLOCK_NOTIFICATIONS] = it }
            blockedNotificationPackages?.let { prefs[Keys.BLOCKED_NOTIFICATION_PACKAGES] = it }
        }
    }

    // Ambient Mixer setters
    suspend fun setAmbientTrackVolume(track: AmbientTrack, volume: Float) {
        context.userPreferencesDataStore.edit { prefs ->
            val current = decodeSoundVolumes(prefs[Keys.ACTIVE_SOUND_VOLUMES_JSON]).toMutableMap()
            if (track == AmbientTrack.NONE) {
                AmbientTrack.entries.forEach { current[it] = 0f }
            } else {
                current[track] = volume.coerceIn(0f, 1f)
            }
            prefs[Keys.ACTIVE_SOUND_VOLUMES_JSON] = encodeSoundVolumes(current)
        }
    }

    suspend fun clearAllAmbientTracks() {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_SOUND_VOLUMES_JSON] = encodeSoundVolumes(AmbientTrack.defaultVolumes)
        }
    }

    suspend fun setMasterAmbientVolume(volume: Float) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.MASTER_AMBIENT_VOLUME] = volume.coerceIn(0f, 1f)
        }
    }

    // Goals, Theme & Privacy setters
    suspend fun setDailyFocusGoalMinutes(minutes: Int) {
        context.userPreferencesDataStore.edit { it[Keys.DAILY_FOCUS_GOAL_MINUTES] = minutes.coerceIn(15, 720) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setOledPitchBlack(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.OLED_PITCH_BLACK] = enabled }
    }

    suspend fun setCircadianCanvasEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.CIRCADIAN_CANVAS_ENABLED] = enabled }
    }

    suspend fun setCircadianMode(mode: CircadianMode) {
        context.userPreferencesDataStore.edit { it[Keys.CIRCADIAN_MODE] = mode.name }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.BIOMETRIC_LOCK_ENABLED] = enabled }
    }

    suspend fun setStealthRedactionMode(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.STEALTH_REDACTION_MODE] = enabled }
    }

    suspend fun setTaskSortOrder(order: TaskSortOrder) {
        context.userPreferencesDataStore.edit { it[Keys.TASK_SORT_ORDER] = order.name }
    }

    private fun encodeSoundVolumes(volumes: Map<AmbientTrack, Float>): String {
        val raw = volumes.entries.associate { (track, vol) -> track.name to vol.coerceIn(0f, 1f) }
        return json.encodeToString(raw)
    }

    private fun decodeSoundVolumes(rawJson: String?): Map<AmbientTrack, Float> {
        val defaults = AmbientTrack.defaultVolumes.toMutableMap()
        if (rawJson.isNullOrBlank()) return defaults
        val parsed = runCatching { json.decodeFromString<Map<String, Float>>(rawJson) }.getOrNull()
            ?: return defaults
        parsed.forEach { (key, value) ->
            enumValueOrNull<AmbientTrack>(key)?.let { track ->
                defaults[track] = value.coerceIn(0f, 1f)
            }
        }
        return defaults
    }

    private inline fun <reified T : Enum<T>> enumValueOrNull(name: String): T? =
        runCatching { enumValueOf<T>(name) }.getOrNull()
}

package com.studio.sundial.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.studio.sundial.ui.components.LocalSundialPermissions
import com.studio.sundial.ui.components.SundialSecondaryAppBar
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import kotlin.math.roundToInt

private val POMODORO_END_SOUNDS = listOf(
    "Terracotta Bell",
    "Singing Bowl",
    "Studio Gong",
    "Woodblock Chime",
    "Warm Harp",
    "Silent"
)

private val BREAK_END_SOUNDS = listOf(
    "Soft Chime",
    "Raindrop Bell",
    "Bamboo Flute",
    "Gentle Pulse",
    "Silent"
)

private val VIBRATION_OPTIONS = listOf(
    0 to "Off",
    1 to "1s",
    3 to "3s",
    5 to "5s"
)

@Composable
fun TimerSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val permissions = LocalSundialPermissions.current

    var pickingPomodoroSound by remember { mutableStateOf(false) }
    var pickingBreakSound by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            SundialSecondaryAppBar(
                title = stringResource(R.string.timer_settings_title),
                onNavigateBack = onNavigateBack
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Group 1: Pomodoro & Break Durations
                item(key = "card_durations") {
                    SettingsGroupCard(title = "Cycle Durations") {
                        DurationSliderRow(
                            label = "Pomodoro Length",
                            valueText = "${prefs.pomodoroMinutes} min",
                            value = prefs.pomodoroMinutes.toFloat(),
                            range = 5f..120f,
                            step = 5,
                            onValueChange = { viewModel.updateTimerCycles(pomodoroMinutes = it) },
                            testTag = "slider_pomodoro_length"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DurationSliderRow(
                            label = "Short Break Length",
                            valueText = "${prefs.shortBreakMinutes} min",
                            value = prefs.shortBreakMinutes.toFloat(),
                            range = 1f..30f,
                            step = 1,
                            onValueChange = { viewModel.updateTimerCycles(shortBreakMinutes = it) },
                            testTag = "slider_short_break_length"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DurationSliderRow(
                            label = "Long Break Length",
                            valueText = "${prefs.longBreakMinutes} min",
                            value = prefs.longBreakMinutes.toFloat(),
                            range = 5f..60f,
                            step = 5,
                            onValueChange = { viewModel.updateTimerCycles(longBreakMinutes = it) },
                            testTag = "slider_long_break_length"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        DurationSliderRow(
                            label = "Long Break Interval",
                            valueText = "Every ${prefs.longBreakInterval} sessions",
                            value = prefs.longBreakInterval.toFloat(),
                            range = 2f..10f,
                            step = 1,
                            onValueChange = { viewModel.updateTimerCycles(longBreakInterval = it) },
                            testTag = "slider_long_break_interval"
                        )
                    }
                }

                // Group 2: Automation & Flow Cadence
                item(key = "card_automation") {
                    SettingsGroupCard(title = "Session Transitions") {
                        SettingsSwitchRow(
                            title = "Auto-start Next Pomodoro",
                            subtitle = "Begin next focus sprint automatically after break ends",
                            checked = prefs.autoStartNextPomodoro,
                            onCheckedChange = { viewModel.updateTimerCycles(autoStartNextPomodoro = it) },
                            testTag = "toggle_autostart_next_pomo"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            title = "Auto-start Break",
                            subtitle = "Transition directly into short or long break on completion",
                            checked = prefs.autoStartBreak,
                            onCheckedChange = { viewModel.updateTimerCycles(autoStartBreak = it) },
                            testTag = "toggle_autostart_break"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            title = "Disable Breaks",
                            subtitle = "Run uninterrupted back-to-back deep work cycles",
                            checked = prefs.disableBreaks,
                            onCheckedChange = { viewModel.updateTimerCycles(disableBreaks = it) },
                            testTag = "toggle_disable_breaks"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            title = "Keep Screen Awake",
                            subtitle = "Prevent display sleep while the timer studio is open",
                            checked = prefs.keepScreenOn,
                            onCheckedChange = { viewModel.updateTimerCycles(keepScreenOn = it) },
                            icon = { Icon(Icons.Filled.ScreenLockPortrait, contentDescription = null) },
                            testTag = "toggle_keep_screen_on"
                        )
                    }
                }

                // Group 3: Sounds, Volume & Haptic Alerts
                item(key = "card_alerts") {
                    SettingsGroupCard(title = "Alerts, Sound & Vibration") {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.VolumeUp, contentDescription = null)
                                    Text("Alert Volume", style = MaterialTheme.typography.titleSmall)
                                }
                                Text(
                                    text = "${(prefs.alertVolume * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = prefs.alertVolume,
                                onValueChange = { viewModel.updateAlertsAndOverlay(alertVolume = it) },
                                valueRange = 0f..1f,
                                modifier = Modifier.testTag("slider_alert_volume")
                            )
                        }

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text("Pomodoro End Sound") },
                            supportingContent = { Text(prefs.pomodoroEndSound) },
                            leadingContent = { Icon(Icons.Filled.MusicNote, contentDescription = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .clickable { pickingPomodoroSound = true }
                                .testTag("pick_pomodoro_sound_row")
                        )

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text("Break End Sound") },
                            supportingContent = { Text(prefs.breakEndSound) },
                            leadingContent = { Icon(Icons.Filled.Timer, contentDescription = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .clickable { pickingBreakSound = true }
                                .testTag("pick_break_sound_row")
                        )

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.Vibration, contentDescription = null)
                                Text("Vibration Reminder", style = MaterialTheme.typography.titleSmall)
                            }
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vibration_duration_selector")
                            ) {
                                VIBRATION_OPTIONS.forEachIndexed { idx, (sec, label) ->
                                    SegmentedButton(
                                        selected = prefs.vibrationDurationSec == sec,
                                        onClick = { viewModel.updateAlertsAndOverlay(vibrationDurationSec = sec) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = VIBRATION_OPTIONS.size
                                        )
                                    ) {
                                        Text(label)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            title = "Scheduled Time Announcements",
                            subtitle = "Speak remaining milestone intervals during long sprints",
                            checked = prefs.scheduledTimeAnnouncements,
                            onCheckedChange = {
                                viewModel.updateAlertsAndOverlay(scheduledTimeAnnouncements = it)
                            },
                            icon = { Icon(Icons.Filled.RecordVoiceOver, contentDescription = null) },
                            testTag = "toggle_time_announcements"
                        )

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            title = "Timer Ending Soon Notification",
                            subtitle = "Gentle alert 5 minutes before a focus session completes",
                            checked = prefs.endingSoonWarningEnabled,
                            onCheckedChange = {
                                viewModel.updateAlertsAndOverlay(endingSoonWarningEnabled = it)
                            },
                            icon = { Icon(Icons.Filled.NotificationsActive, contentDescription = null) },
                            testTag = "toggle_ending_soon_warning"
                        )
                    }
                }

                // Group 4: Floating Overlay
                item(key = "card_overlay") {
                    SettingsGroupCard(title = "Floating Timer Overlay") {
                        SettingsSwitchRow(
                            title = "Floating Pomodoro Timer",
                            subtitle = if (permissions.overlayGranted) {
                                "Overlay permission active · show compact countdown bubble over other apps"
                            } else {
                                "Requires Android Display Over Other Apps permission"
                            },
                            checked = prefs.floatingTimerOverlayEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled && !permissions.overlayGranted) {
                                    permissions.openOverlaySettings()
                                }
                                viewModel.updateAlertsAndOverlay(floatingTimerOverlayEnabled = enabled)
                            },
                            icon = { Icon(Icons.Filled.PictureInPictureAlt, contentDescription = null) },
                            testTag = "toggle_floating_timer_overlay"
                        )
                    }
                }
            }
        }
    }

    if (pickingPomodoroSound) {
        SoundSelectionDialog(
            title = "Pomodoro End Sound",
            options = POMODORO_END_SOUNDS,
            selected = prefs.pomodoroEndSound,
            onSelect = {
                viewModel.updateAlertsAndOverlay(pomodoroEndSound = it)
                pickingPomodoroSound = false
            },
            onDismiss = { pickingPomodoroSound = false }
        )
    }

    if (pickingBreakSound) {
        SoundSelectionDialog(
            title = "Break End Sound",
            options = BREAK_END_SOUNDS,
            selected = prefs.breakEndSound,
            onSelect = {
                viewModel.updateAlertsAndOverlay(breakEndSound = it)
                pickingBreakSound = false
            },
            onDismiss = { pickingBreakSound = false }
        )
    }
}

@Composable
internal fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Surface(
            shape = SundialExpressiveShapes.card,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    icon: (@Composable () -> Unit)? = null
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        leadingContent = icon,
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(testTag)
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable { onCheckedChange(!checked) }
    )
}

@Composable
private fun DurationSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Int,
    onValueChange: (Int) -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.titleSmall)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = { raw ->
                val snapped = ((raw / step).roundToInt() * step)
                    .coerceIn(range.start.toInt(), range.endInclusive.toInt())
                onValueChange(snapped)
            },
            valueRange = range,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SoundSelectionDialog(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { sound ->
                    ListItem(
                        headlineContent = { Text(sound) },
                        trailingContent = {
                            if (sound == selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onSelect(sound) }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

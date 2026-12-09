package com.studio.sundial.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.studio.sundial.data.preferences.CircadianMode
import com.studio.sundial.data.preferences.ThemeMode
import com.studio.sundial.ui.components.SundialSecondaryAppBar
import com.studio.sundial.ui.components.formatDurationCompact
import com.studio.sundial.ui.theme.SundialTabularStyles
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onOpenTimerSettings: () -> Unit,
    onOpenBatteryReliability: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDailyGoalDialog by remember { mutableStateOf(false) }

    // SAF Document Launchers for JSON Backup, JSON Restore, CSV Telemetry, and ICS Schedule
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = viewModel.writeJsonBackupToUri(context, uri)
                snackbarHostState.showSnackbar(
                    if (res.isSuccess) "Snapshot exported (${res.getOrDefault(0)} bytes)"
                    else "Backup failed: ${res.exceptionOrNull()?.localizedMessage}"
                )
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = viewModel.restoreJsonBackupFromUri(context, uri)
                snackbarHostState.showSnackbar(
                    res.fold(
                        onSuccess = { s ->
                            "Restored ${s.tasksCount} tasks, ${s.sessionsCount} sessions, ${s.projectsCount} projects"
                        },
                        onFailure = { "Restore failed: ${it.localizedMessage}" }
                    )
                )
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = viewModel.writeTelemetryCsvToUri(context, uri)
                snackbarHostState.showSnackbar(
                    if (res.isSuccess) "Exported ${res.getOrDefault(0)} sessions to CSV"
                    else "CSV export failed: ${res.exceptionOrNull()?.localizedMessage}"
                )
            }
        }
    }

    val exportIcsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = viewModel.writeScheduleIcsToUri(context, uri)
                snackbarHostState.showSnackbar(
                    if (res.isSuccess) "Exported ${res.getOrDefault(0)} events to .ics calendar"
                    else "ICS export failed: ${res.exceptionOrNull()?.localizedMessage}"
                )
            }
        }
    }

    Scaffold(
        topBar = {
            SundialSecondaryAppBar(
                title = stringResource(R.string.settings_title),
                onNavigateBack = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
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
                // Section 1: Timer, Goals & Reliability
                item(key = "section_timer_reliability") {
                    SettingsGroupCard(title = "Focus Engine & Reliability") {
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.timer_settings_title)) },
                            supportingContent = {
                                Text("${prefs.pomodoroMinutes}m Focus · ${prefs.shortBreakMinutes}m / ${prefs.longBreakMinutes}m Breaks · Alerts")
                            },
                            leadingContent = { Icon(Icons.Filled.Timer, contentDescription = null) },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .clickable(onClick = onOpenTimerSettings)
                                .testTag("settings_open_timer_settings")
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text("Daily Focus Goal") },
                            supportingContent = {
                                Text("Target: ${formatDurationCompact(prefs.dailyFocusGoalMinutes)} per day")
                            },
                            leadingContent = { Icon(Icons.Filled.Flag, contentDescription = null) },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .clickable { showDailyGoalDialog = true }
                                .testTag("settings_daily_goal_row")
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.battery_reliability_title)) },
                            supportingContent = {
                                Text("OEM background survival guide, auto-startup & power settings")
                            },
                            leadingContent = { Icon(Icons.Filled.BatteryChargingFull, contentDescription = null) },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .clickable(onClick = onOpenBatteryReliability)
                                .testTag("settings_open_battery_guide")
                        )
                    }
                }

                // Section 2: Theme & Display
                item(key = "section_theme_display") {
                    SettingsGroupCard(title = "Theme & Display") {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Theme Mode", style = MaterialTheme.typography.titleSmall)
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_theme_mode_row")
                            ) {
                                ThemeMode.entries.forEachIndexed { idx, mode ->
                                    SegmentedButton(
                                        selected = prefs.themeMode == mode,
                                        onClick = { viewModel.setThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = ThemeMode.entries.size
                                        )
                                    ) {
                                        Text(mode.label)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_dynamic_color),
                            subtitle = stringResource(R.string.settings_dynamic_color_desc),
                            checked = prefs.useDynamicColor,
                            onCheckedChange = viewModel::setUseDynamicColor,
                            icon = { Icon(Icons.Filled.ColorLens, contentDescription = null) },
                            testTag = "settings_dynamic_color_toggle"
                        )

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            title = "Circadian Timer Canvas",
                            subtitle = "Shift focus dial lighting through Dawn, Midday, Dusk & Midnight",
                            checked = prefs.circadianCanvasEnabled,
                            onCheckedChange = viewModel::setCircadianCanvasEnabled,
                            icon = { Icon(Icons.Filled.WbTwilight, contentDescription = null) },
                            testTag = "settings_circadian_canvas_toggle"
                        )

                        if (prefs.circadianCanvasEnabled) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CircadianMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = prefs.circadianMode == mode,
                                        onClick = { viewModel.setCircadianMode(mode) },
                                        label = { Text(mode.label) }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_oled_black),
                            subtitle = stringResource(R.string.settings_oled_black_desc),
                            checked = prefs.oledPitchBlack,
                            onCheckedChange = viewModel::setOledPitchBlack,
                            icon = { Icon(Icons.Filled.DarkMode, contentDescription = null) },
                            testTag = "settings_oled_toggle"
                        )
                    }
                }

                // Section 3: Privacy & Security
                item(key = "section_privacy") {
                    SettingsGroupCard(title = stringResource(R.string.settings_privacy_section)) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_app_lock),
                            subtitle = stringResource(R.string.settings_app_lock_desc),
                            checked = prefs.biometricLockEnabled,
                            onCheckedChange = viewModel::setBiometricLockEnabled,
                            icon = { Icon(Icons.Filled.Fingerprint, contentDescription = null) },
                            testTag = "settings_biometric_lock_toggle"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_stealth_default),
                            subtitle = stringResource(R.string.settings_stealth_default_desc),
                            checked = prefs.stealthRedactionMode,
                            onCheckedChange = viewModel::setStealthRedactionMode,
                            icon = { Icon(Icons.Filled.VisibilityOff, contentDescription = null) },
                            testTag = "settings_stealth_mode_toggle"
                        )
                    }
                }

                // Section 4: Data Portability (Offline-First JSON, CSV, ICS)
                item(key = "section_portability") {
                    SettingsGroupCard(title = "Data Portability (100% Offline)") {
                        ListItem(
                            headlineContent = { Text("Backup Snapshot to JSON") },
                            supportingContent = { Text("Save all tasks, projects, sessions, schedule & botanical state") },
                            leadingContent = { Icon(Icons.Filled.Backup, contentDescription = null) },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .clickable { exportJsonLauncher.launch("sundial_backup.json") }
                                .testTag("settings_export_json")
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text("Restore from JSON") },
                            supportingContent = { Text("Import a previously exported Sundial studio snapshot") },
                            leadingContent = { Icon(Icons.Filled.Restore, contentDescription = null) },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .clickable { restoreJsonLauncher.launch(arrayOf("application/json", "*/*")) }
                                .testTag("settings_import_json")
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text("Export Telemetry CSV") },
                            supportingContent = { Text("Spreadsheet-ready log of every completed focus session") },
                            leadingContent = { Icon(Icons.Filled.FileDownload, contentDescription = null) },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .clickable { exportCsvLauncher.launch("sundial_telemetry.csv") }
                                .testTag("settings_export_csv")
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        ListItem(
                            headlineContent = { Text("Export Schedule (.ics)") },
                            supportingContent = { Text("RFC-5545 calendar file compatible with external calendars") },
                            leadingContent = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                            trailingContent = {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .clickable { exportIcsLauncher.launch("sundial_schedule.ics") }
                                .testTag("settings_export_ics")
                        )
                    }
                }
            }
        }
    }

    if (showDailyGoalDialog) {
        var sliderVal by remember { mutableFloatStateOf(prefs.dailyFocusGoalMinutes.coerceIn(30, 600).toFloat()) }
        AlertDialog(
            onDismissRequest = { showDailyGoalDialog = false },
            title = { Text("Daily Focus Goal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = formatDurationCompact(sliderVal.roundToInt()),
                        style = SundialTabularStyles.kpiMetric,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = sliderVal,
                        onValueChange = { sliderVal = (it / 15f).roundToInt() * 15f },
                        valueRange = 30f..600f
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setDailyFocusGoalMinutes(sliderVal.roundToInt())
                        showDailyGoalDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDailyGoalDialog = false }) { Text("Cancel") }
            }
        )
    }
}

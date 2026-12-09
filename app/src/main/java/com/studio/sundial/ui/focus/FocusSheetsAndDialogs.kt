package com.studio.sundial.ui.focus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhonelinkLock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.data.local.TimerMode
import com.studio.sundial.data.preferences.AmbientTrack
import com.studio.sundial.data.preferences.UserPreferences
import com.studio.sundial.service.InstalledAppItem
import com.studio.sundial.service.StrictPermissionReadiness
import com.studio.sundial.ui.components.LocalSundialPermissions
import com.studio.sundial.ui.components.composeColor
import com.studio.sundial.ui.components.redactIfStealth
import com.studio.sundial.ui.theme.SundialExpressiveShapes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrictModeBottomSheet(
    preferences: UserPreferences,
    readiness: StrictPermissionReadiness,
    installedApps: List<InstalledAppItem>,
    onDismiss: () -> Unit,
    onConfirm: (StrictModeDraft) -> Unit
) {
    val permissions = LocalSundialPermissions.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var draft by remember(preferences) {
        mutableStateOf(
            StrictModeDraft(
                strictModeEnabled = preferences.strictModeEnabled,
                strictLockPhone = preferences.strictLockPhone,
                strictBlockApps = preferences.strictBlockApps,
                blockedAppPackages = preferences.blockedAppPackages,
                strictFlipPhone = preferences.strictFlipPhone,
                strictProhibitExit = preferences.strictProhibitExit,
                strictBlockNotifications = preferences.strictBlockNotifications,
                blockedNotificationPackages = preferences.blockedNotificationPackages
            )
        )
    }

    var pickerTarget by remember { mutableStateOf<AppPickerTarget?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = SundialExpressiveShapes.asymmetricSheetTop,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = stringResource(R.string.focus_strict_mode),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Protect deep focus cycles from phone interruptions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Off active-check row
            Surface(
                onClick = {
                    draft = draft.copy(
                        strictModeEnabled = false,
                        strictLockPhone = false,
                        strictBlockApps = false,
                        strictFlipPhone = false,
                        strictProhibitExit = false,
                        strictBlockNotifications = false
                    )
                },
                shape = SundialExpressiveShapes.cardCompact,
                color = if (!draft.strictModeEnabled) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("strict_mode_off_row")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Off",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (!draft.strictModeEnabled) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                    if (!draft.strictModeEnabled) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Strict mode off",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    StrictModeRuleCard(
                        icon = Icons.Filled.PhonelinkLock,
                        title = "Lock Phone",
                        subtitle = "Keep focus screen pinned and guard against accidental unlocking",
                        checked = draft.strictModeEnabled && draft.strictLockPhone,
                        onCheckedChange = { on ->
                            draft = draft.copy(
                                strictModeEnabled = if (on) true else draft.strictModeEnabled,
                                strictLockPhone = on
                            )
                        },
                        permissionBadge = "Permissions (${readiness.lockPhoneReadyCount}/2)",
                        permissionSatisfied = readiness.lockPhoneReadyCount == 2,
                        onPermissionClick = {
                            if (!readiness.notificationsGranted) {
                                permissions.requestNotifications()
                            } else {
                                permissions.openOverlaySettings()
                            }
                        },
                        testTag = "strict_rule_lock_phone"
                    )
                }

                item {
                    StrictModeRuleCard(
                        icon = Icons.Filled.Apps,
                        title = "Block Apps",
                        subtitle = if (draft.blockedAppPackages.isEmpty()) {
                            "Detect and flag distraction apps via Usage Access"
                        } else {
                            "${draft.blockedAppPackages.size} apps selected in block list"
                        },
                        checked = draft.strictModeEnabled && draft.strictBlockApps,
                        onCheckedChange = { on ->
                            draft = draft.copy(
                                strictModeEnabled = if (on) true else draft.strictModeEnabled,
                                strictBlockApps = on
                            )
                        },
                        permissionBadge = "Permissions (${readiness.blockAppsReadyCount}/3)",
                        permissionSatisfied = readiness.blockAppsReadyCount == 3,
                        onPermissionClick = {
                            when {
                                !readiness.usageAccessGranted -> permissions.openUsageAccessSettings()
                                !readiness.overlayGranted -> permissions.openOverlaySettings()
                                else -> permissions.openNotificationListenerSettings()
                            }
                        },
                        secondaryActionLabel = "APP LIST (${draft.blockedAppPackages.size})",
                        onSecondaryActionClick = { pickerTarget = AppPickerTarget.BLOCK_APPS },
                        testTag = "strict_rule_block_apps"
                    )
                }

                item {
                    StrictModeRuleCard(
                        icon = Icons.Filled.ScreenRotation,
                        title = "Flip Phone",
                        subtitle = "Track face-down orientation via accelerometer during focus",
                        checked = draft.strictModeEnabled && draft.strictFlipPhone,
                        onCheckedChange = { on ->
                            draft = draft.copy(
                                strictModeEnabled = if (on) true else draft.strictModeEnabled,
                                strictFlipPhone = on
                            )
                        },
                        testTag = "strict_rule_flip_phone"
                    )
                }

                item {
                    StrictModeRuleCard(
                        icon = Icons.Filled.ExitToApp,
                        title = "Prohibit to Exit",
                        subtitle = "Disable Stop button while a focus sprint is actively running",
                        checked = draft.strictModeEnabled && draft.strictProhibitExit,
                        onCheckedChange = { on ->
                            draft = draft.copy(
                                strictModeEnabled = if (on) true else draft.strictModeEnabled,
                                strictProhibitExit = on
                            )
                        },
                        testTag = "strict_rule_prohibit_exit"
                    )
                }

                item {
                    StrictModeRuleCard(
                        icon = Icons.Filled.NotificationsOff,
                        title = "Block Notifications",
                        subtitle = if (draft.blockedNotificationPackages.isEmpty()) {
                            "Silence distracting app banners during active Pomodoros"
                        } else {
                            "${draft.blockedNotificationPackages.size} notification sources silenced"
                        },
                        checked = draft.strictModeEnabled && draft.strictBlockNotifications,
                        onCheckedChange = { on ->
                            draft = draft.copy(
                                strictModeEnabled = if (on) true else draft.strictModeEnabled,
                                strictBlockNotifications = on
                            )
                        },
                        secondaryActionLabel = "APP LIST (${draft.blockedNotificationPackages.size})",
                        onSecondaryActionClick = { pickerTarget = AppPickerTarget.BLOCK_NOTIFICATIONS },
                        testTag = "strict_rule_block_notifications"
                    )
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = SundialExpressiveShapes.pill,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("strict_mode_cancel_button")
                ) {
                    Text(stringResource(R.string.focus_cancel))
                }
                Button(
                    onClick = { onConfirm(draft) },
                    shape = SundialExpressiveShapes.pill,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("strict_mode_confirm_button")
                ) {
                    Text(stringResource(R.string.focus_confirm))
                }
            }
        }
    }

    pickerTarget?.let { target ->
        val initialSet = when (target) {
            AppPickerTarget.BLOCK_APPS -> draft.blockedAppPackages
            AppPickerTarget.BLOCK_NOTIFICATIONS -> draft.blockedNotificationPackages
        }
        AppMultiSelectDialog(
            title = if (target == AppPickerTarget.BLOCK_APPS) {
                "Select Apps to Block"
            } else {
                "Select Notification Sources"
            },
            apps = installedApps,
            selectedPackages = initialSet,
            onDismiss = { pickerTarget = null },
            onConfirm = { updated ->
                draft = when (target) {
                    AppPickerTarget.BLOCK_APPS -> draft.copy(
                        blockedAppPackages = updated,
                        strictBlockApps = updated.isNotEmpty() || draft.strictBlockApps,
                        strictModeEnabled = updated.isNotEmpty() || draft.strictModeEnabled
                    )
                    AppPickerTarget.BLOCK_NOTIFICATIONS -> draft.copy(
                        blockedNotificationPackages = updated,
                        strictBlockNotifications = updated.isNotEmpty() || draft.strictBlockNotifications,
                        strictModeEnabled = updated.isNotEmpty() || draft.strictModeEnabled
                    )
                }
                pickerTarget = null
            }
        )
    }
}

private enum class AppPickerTarget { BLOCK_APPS, BLOCK_NOTIFICATIONS }

@Composable
private fun StrictModeRuleCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    permissionBadge: String? = null,
    permissionSatisfied: Boolean = false,
    onPermissionClick: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryActionClick: (() -> Unit)? = null
) {
    Surface(
        shape = SundialExpressiveShapes.cardCompact,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(testTag)
                )
            }
            if (permissionBadge != null || secondaryActionLabel != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (permissionBadge != null && onPermissionClick != null) {
                        Surface(
                            onClick = onPermissionClick,
                            shape = SundialExpressiveShapes.pill,
                            color = if (permissionSatisfied) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            }
                        ) {
                            Text(
                                text = permissionBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (permissionSatisfied) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (secondaryActionLabel != null && onSecondaryActionClick != null) {
                        FilledTonalButton(
                            onClick = onSecondaryActionClick,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            shape = SundialExpressiveShapes.pill,
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(
                                text = secondaryActionLabel,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppMultiSelectDialog(
    title: String,
    apps: List<InstalledAppItem>,
    selectedPackages: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit
) {
    var working by remember(selectedPackages) { mutableStateOf(selectedPackages) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    val isChecked = app.packageName in working
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                working = if (isChecked) working - app.packageName else working + app.packageName
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                working = if (checked) working + app.packageName else working - app.packageName
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.label, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.focus_cancel))
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(working) }) {
                Text(stringResource(R.string.focus_confirm))
            }
        }
    )
}

@Composable
fun TimerModeAlertDialog(
    currentMode: TimerMode,
    pomodoroMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (TimerMode) -> Unit
) {
    var selected by remember(currentMode) { mutableStateOf(currentMode) }
    val formattedStart = "%02d:00".format(pomodoroMinutes)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Timer, contentDescription = null) },
        title = { Text(stringResource(R.string.focus_timer_mode)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TimerModeRadioRow(
                    title = "$formattedStart → 00:00",
                    subtitle = "Count down from configured Pomodoro length",
                    selected = selected == TimerMode.COUNTDOWN,
                    onClick = { selected = TimerMode.COUNTDOWN },
                    testTag = "timer_mode_countdown_option"
                )
                TimerModeRadioRow(
                    title = "00:00 → ∞",
                    subtitle = "Count up continuously until stopped manually",
                    selected = selected == TimerMode.COUNTUP,
                    onClick = { selected = TimerMode.COUNTUP },
                    testTag = "timer_mode_countup_option"
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("timer_mode_cancel_button")
            ) {
                Text(stringResource(R.string.focus_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected) },
                modifier = Modifier.testTag("timer_mode_confirm_button")
            ) {
                Text(stringResource(R.string.focus_confirm))
            }
        }
    )
}

@Composable
private fun TimerModeRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = SundialExpressiveShapes.cardCompact,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmbientMixerBottomSheet(
    preferences: UserPreferences,
    isAmbientPlaying: Boolean,
    onSetMasterVolume: (Float) -> Unit,
    onToggleTrack: (AmbientTrack, Boolean) -> Unit,
    onSetTrackVolume: (AmbientTrack, Float) -> Unit,
    onStopAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeTracksCount = preferences.activeSoundVolumes.count { (t, v) ->
        t != AmbientTrack.NONE && v > 0.01f
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = SundialExpressiveShapes.asymmetricSheetTop,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.focus_ambient_sheet_title),
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (isAmbientPlaying) {
                            "$activeTracksCount live procedural layer${if (activeTracksCount == 1) "" else "s"} playing"
                        } else {
                            "Toggle one or layer multiple offline soundscapes"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onStopAll,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ambient_mute_all_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.VolumeOff,
                        contentDescription = "Silence all ambient tracks"
                    )
                }
            }

            // Master volume slider
            Surface(
                shape = SundialExpressiveShapes.cardCompact,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Master Volume", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "${(preferences.masterAmbientVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = preferences.masterAmbientVolume,
                        onValueChange = onSetMasterVolume,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ambient_master_slider")
                    )
                }
            }

            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(AmbientTrack.entries, key = { it.name }) { track ->
                    val level = if (track == AmbientTrack.NONE) {
                        0f
                    } else {
                        preferences.activeSoundVolumes[track] ?: 0f
                    }
                    val isSelected = if (track == AmbientTrack.NONE) {
                        activeTracksCount == 0
                    } else {
                        level > 0.01f
                    }

                    Surface(
                        shape = SundialExpressiveShapes.cardCompact,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = if (isSelected) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                        } else {
                            null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ambient_track_${track.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                    contentColor = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = ambientTrackIcon(track),
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.displayName,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (track == AmbientTrack.NONE) {
                                            "Mute all active layers"
                                        } else {
                                            "${track.category} · ${(level * 100).toInt()}%"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Switch(
                                    checked = isSelected,
                                    onCheckedChange = { enabled ->
                                        onToggleTrack(track, enabled)
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }

                            if (track != AmbientTrack.NONE && isSelected) {
                                Slider(
                                    value = level,
                                    onValueChange = { onSetTrackVolume(track, it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun ambientTrackIcon(track: AmbientTrack): ImageVector = when (track) {
    AmbientTrack.NONE -> Icons.Filled.VolumeOff
    AmbientTrack.TIC_TAC -> Icons.Filled.Timer
    AmbientTrack.COUNTDOWN -> Icons.Filled.AccessAlarm
    AmbientTrack.WIND_WITH_CRICKETS -> Icons.Filled.NightsStay
    AmbientTrack.CLASS_ROOM -> Icons.Filled.School
    AmbientTrack.WILDERNESS -> Icons.Filled.Forest
    AmbientTrack.STREAM -> Icons.Filled.Water
    AmbientTrack.OCEAN_SHORE -> Icons.Filled.Waves
    AmbientTrack.RAIN -> Icons.Filled.WaterDrop
    AmbientTrack.CAFE -> Icons.Filled.LocalCafe
    AmbientTrack.BONFIRE -> Icons.Filled.LocalFireDepartment
    AmbientTrack.LIBRARY -> Icons.Filled.MenuBook
    AmbientTrack.WIND -> Icons.Filled.Air
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskPickerBottomSheet(
    tasks: List<TaskWithDetails>,
    activeTaskId: Long?,
    stealthModeEnabled: Boolean,
    onSelectTask: (TaskWithDetails) -> Unit,
    onClearTask: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        shape = SundialExpressiveShapes.asymmetricSheetTop,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bind Focus Task",
                    style = MaterialTheme.typography.headlineSmall
                )
                if (activeTaskId != null) {
                    TextButton(onClick = {
                        onClearTask()
                        onDismiss()
                    }) {
                        Text("Unbind")
                    }
                }
            }

            if (tasks.isEmpty()) {
                Surface(
                    shape = SundialExpressiveShapes.cardCompact,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No incomplete tasks yet. Capture tasks in the Tasks tab to bind them to a Pomodoro sprint.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tasks, key = { it.task.id }) { item ->
                        val isSelected = item.task.id == activeTaskId
                        val priorityColor = item.task.priority.composeColor(MaterialTheme.colorScheme.outline)
                        Surface(
                            onClick = {
                                onSelectTask(item)
                                onDismiss()
                            },
                            shape = SundialExpressiveShapes.cardCompact,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("focus_task_pick_${item.task.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) {
                                        Icons.Filled.CheckCircle
                                    } else {
                                        Icons.Filled.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = priorityColor
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = redactIfStealth(item.task.title, stealthModeEnabled),
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${
                                            redactIfStealth(
                                                item.project?.name ?: "Inbox",
                                                stealthModeEnabled,
                                                isProject = true
                                            )
                                        } · ${item.task.completedPomodoros}/${item.task.estimatedPomodoros} 🍅",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

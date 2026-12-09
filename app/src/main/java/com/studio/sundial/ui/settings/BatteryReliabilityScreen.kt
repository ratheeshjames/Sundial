package com.studio.sundial.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayForWork
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.studio.sundial.ui.components.LocalSundialPermissions
import com.studio.sundial.ui.components.SundialSecondaryAppBar
import com.studio.sundial.ui.theme.SundialExpressiveShapes

@Composable
fun BatteryReliabilityScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val permissions = LocalSundialPermissions.current
    val powerManager = remember(context) { context.getSystemService(PowerManager::class.java) }
    val isPowerSaveActive = powerManager?.isPowerSaveMode == true
    val deviceBrand = remember { "${Build.MANUFACTURER} ${Build.MODEL}".trim() }

    val openAppDetails: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
        }
    }

    val openBatterySaverSettings: () -> Unit = {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
        }.onFailure {
            openAppDetails()
        }
    }

    Scaffold(
        topBar = {
            SundialSecondaryAppBar(
                title = stringResource(R.string.battery_reliability_title),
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "oem_header_banner") {
                    Surface(
                        shape = SundialExpressiveShapes.asymmetricHero,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Keep Sundial Alive in Background",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Device detected: $deviceBrand. Complete the 4 OEM reliability steps below so Android never terminates your Pomodoro countdown or completion chimes.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // OEM Survival Card 1: Allow Background Activity
                item(key = "oem_card_background") {
                    OemSurvivalCard(
                        stepNumber = "1",
                        title = "Allow Background Activity",
                        description = "Set Sundial battery usage to Unrestricted so the drift-free foreground service stays accurate while the screen is locked.",
                        icon = Icons.Filled.BatteryChargingFull,
                        statusText = if (permissions.batteryUnrestricted) "Unrestricted" else "Action Recommended",
                        isResolved = permissions.batteryUnrestricted,
                        actionLabel = "Open Battery Settings",
                        onAction = { permissions.openBatteryOptimizationSettings() },
                        testTag = "oem_allow_background_btn"
                    )
                }

                // OEM Survival Card 2: Allow Auto-Startup
                item(key = "oem_card_autostart") {
                    OemSurvivalCard(
                        stepNumber = "2",
                        title = "Allow Auto-Startup",
                        description = "On Xiaomi, OnePlus, Oppo, Vivo, and Samsung devices, enable Auto-Start / Background Launch inside App Info so scheduled reminders fire after reboot.",
                        icon = Icons.Filled.RocketLaunch,
                        statusText = "OEM Setting",
                        isResolved = false,
                        actionLabel = "Open App Info",
                        onAction = openAppDetails,
                        testTag = "oem_allow_autostart_btn"
                    )
                }

                // OEM Survival Card 3: Lock App in Recents
                item(key = "oem_card_lock_recents") {
                    OemSurvivalCard(
                        stepNumber = "3",
                        title = "Lock App in Recents",
                        description = "Open the Android Overview (Recents) switcher, tap the Sundial app icon at the top of its preview card, and choose Lock / Keep Open so Clear All will not kill an active session.",
                        icon = Icons.Filled.Lock,
                        statusText = "Manual Gesture",
                        isResolved = false,
                        actionLabel = "Verify App Info",
                        onAction = openAppDetails,
                        testTag = "oem_lock_recents_btn"
                    )
                }

                // OEM Survival Card 4: Turn off Power Saving Mode
                item(key = "oem_card_power_saving") {
                    OemSurvivalCard(
                        stepNumber = "4",
                        title = "Turn off Power Saving Mode",
                        description = "Extreme Battery Saver throttles background timers, ambient audio synthesis, and exact task alarms. Keep Power Saving off during deep-work sessions.",
                        icon = Icons.Filled.BatteryAlert,
                        statusText = if (isPowerSaveActive) "Battery Saver ON" else "Normal Power",
                        isResolved = !isPowerSaveActive,
                        actionLabel = "Battery Saver Settings",
                        onAction = openBatterySaverSettings,
                        testTag = "oem_power_saving_btn"
                    )
                }

                // System Permissions Readiness Checklist
                item(key = "system_readiness_checklist") {
                    SettingsGroupCard(title = "Android System Permissions") {
                        PermissionStatusRow(
                            title = stringResource(R.string.permission_notifications_label),
                            granted = permissions.notificationsGranted,
                            onConfigure = permissions.requestNotifications
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        PermissionStatusRow(
                            title = stringResource(R.string.permission_exact_alarm_label),
                            granted = permissions.exactAlarmsGranted,
                            onConfigure = permissions.openExactAlarmSettings
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        PermissionStatusRow(
                            title = stringResource(R.string.permission_overlay_label),
                            granted = permissions.overlayGranted,
                            onConfigure = permissions.openOverlaySettings
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        PermissionStatusRow(
                            title = "Usage Access (Strict App Blocker)",
                            granted = permissions.usageAccessGranted,
                            onConfigure = permissions.openUsageAccessSettings
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OemSurvivalCard(
    stepNumber: String,
    title: String,
    description: String,
    icon: ImageVector,
    statusText: String,
    isResolved: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    testTag: String
) {
    Surface(
        shape = SundialExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = SundialExpressiveShapes.pill,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Step $stepNumber", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                }

                Surface(
                    shape = SundialExpressiveShapes.pill,
                    color = if (isResolved) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = if (isResolved) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (isResolved) {
                    FilledTonalButton(
                        onClick = onAction,
                        shape = SundialExpressiveShapes.pill,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(testTag)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(actionLabel)
                    }
                } else {
                    Button(
                        onClick = onAction,
                        shape = SundialExpressiveShapes.pill,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(testTag)
                    ) {
                        Icon(Icons.Filled.PlayForWork, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(actionLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    granted: Boolean,
    onConfigure: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = {
            Text(if (granted) stringResource(R.string.permission_granted) else "Tap to configure")
        },
        trailingContent = {
            FilledTonalButton(
                onClick = onConfigure,
                shape = SundialExpressiveShapes.pill
            ) {
                Text(if (granted) stringResource(R.string.permission_granted) else stringResource(R.string.permission_grant))
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

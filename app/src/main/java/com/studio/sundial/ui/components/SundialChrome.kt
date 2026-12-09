package com.studio.sundial.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.studio.sundial.service.FocusTimerSnapshot
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import com.studio.sundial.ui.theme.SundialTabularStyles
import com.studio.sundial.ui.theme.SundialTheme

@Immutable
data class SundialPermissionController(
    val notificationsGranted: Boolean = false,
    val exactAlarmsGranted: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val overlayGranted: Boolean = false,
    val usageAccessGranted: Boolean = false,
    val notificationListenerGranted: Boolean = false,
    val requestNotifications: () -> Unit = {},
    val openExactAlarmSettings: () -> Unit = {},
    val openBatteryOptimizationSettings: () -> Unit = {},
    val openOverlaySettings: () -> Unit = {},
    val openUsageAccessSettings: () -> Unit = {},
    val openNotificationListenerSettings: () -> Unit = {},
    val refreshPermissions: () -> Unit = {}
)

val LocalSundialPermissions = staticCompositionLocalOf { SundialPermissionController() }

/**
 * Redacts sensitive task or project names on demand when Stealth Mode is active.
 */
@Composable
fun redactIfStealth(
    originalText: String,
    stealthModeEnabled: Boolean,
    isProject: Boolean = false
): String {
    if (!stealthModeEnabled) return originalText
    return if (isProject) {
        stringResource(R.string.stealth_redacted_project)
    } else {
        stringResource(R.string.stealth_redacted_task)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SundialTopLevelAppBar(
    title: String,
    stealthModeEnabled: Boolean,
    appLockEnabled: Boolean,
    onToggleStealthMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onLockNow: () -> Unit,
    modifier: Modifier = Modifier,
    extraAction: (@Composable () -> Unit)? = null
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedVisibility(visible = stealthModeEnabled) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = SundialExpressiveShapes.pill
                    ) {
                        Text(
                            text = stringResource(R.string.stealth_badge),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        },
        actions = {
            if (extraAction != null) {
                extraAction()
            }
            FilledTonalIconToggleButton(
                checked = stealthModeEnabled,
                onCheckedChange = { onToggleStealthMode() },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("stealth_mode_toggle"),
                colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(
                    imageVector = if (stealthModeEnabled) {
                        Icons.Filled.VisibilityOff
                    } else {
                        Icons.Outlined.Visibility
                    },
                    contentDescription = if (stealthModeEnabled) {
                        stringResource(R.string.action_stealth_on)
                    } else {
                        stringResource(R.string.action_stealth_off)
                    }
                )
            }
            if (appLockEnabled) {
                IconButton(
                    onClick = onLockNow,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("lock_app_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = stringResource(R.string.action_lock_app)
                    )
                }
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("open_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.action_settings)
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SundialSecondaryAppBar(
    title: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {}
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("navigate_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back)
                )
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
}

/**
 * Floating Mini-Timer Pill overlay visible when navigating away from FocusRoute
 * while a session is active.
 */
@Composable
fun FloatingMiniTimerPill(
    visible: Boolean,
    timerState: FocusTimerSnapshot,
    stealthModeEnabled: Boolean,
    onReturnToFocus: () -> Unit,
    onTogglePauseResume: () -> Unit,
    modifier: Modifier = Modifier
) {
    val circadian = SundialTheme.circadianPalette
    val returnDescription = stringResource(R.string.focus_mini_timer_return)
    val label = redactIfStealth(
        originalText = timerState.activeTaskTitle ?: timerState.phase.label,
        stealthModeEnabled = stealthModeEnabled
    )

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically { it / 2 } + fadeIn() + scaleIn(initialScale = 0.92f),
        exit = slideOutVertically { it / 2 } + fadeOut() + scaleOut(targetScale = 0.92f)
    ) {
        Surface(
            onClick = onReturnToFocus,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, circadian.dialAccent.copy(alpha = 0.45f)),
            modifier = Modifier
                .defaultMinSize(minHeight = 52.dp)
                .semantics { contentDescription = returnDescription }
                .testTag("floating_mini_timer_pill")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
            ) {
                Surface(
                    color = circadian.dialAccent,
                    shape = CircleShape,
                    modifier = Modifier.size(10.dp)
                ) { Box(Modifier.size(10.dp)) }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = timerState.formattedTime,
                    style = SundialTabularStyles.miniTimerReadout,
                    color = circadian.dialAccent
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 8.dp)
                )
                FilledTonalIconButton(
                    onClick = onTogglePauseResume,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_timer_toggle_button"),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                ) {
                    Icon(
                        imageVector = if (timerState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (timerState.isRunning) {
                            stringResource(R.string.action_pause_session)
                        } else {
                            stringResource(R.string.action_resume_session)
                        }
                    )
                }
            }
        }
    }
}

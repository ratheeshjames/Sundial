package com.studio.sundial.ui.focus

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass
import com.example.R
import com.studio.sundial.data.local.TaskPriority
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.data.local.TimerMode
import com.studio.sundial.data.preferences.UserPreferences
import com.studio.sundial.service.FocusPhase
import com.studio.sundial.service.FocusTimerSnapshot
import com.studio.sundial.service.TimerRunStatus
import com.studio.sundial.ui.components.SundialTopLevelAppBar
import com.studio.sundial.ui.components.composeColor
import com.studio.sundial.ui.components.redactIfStealth
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import com.studio.sundial.ui.theme.SundialTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FocusScreen(
    onOpenSettings: () -> Unit,
    onLockNow: () -> Unit,
    onOpenFullscreenFlipClock: () -> Unit,
    viewModel: FocusViewModel = hiltViewModel()
) {
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val activeTasks by viewModel.activeTasks.collectAsStateWithLifecycle()
    val boundTask by viewModel.boundTaskDetails.collectAsStateWithLifecycle()
    val isAmbientPlaying by viewModel.isAmbientPlaying.collectAsStateWithLifecycle()
    val readiness by viewModel.permissionReadiness.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()

    var showStrictModeSheet by remember { mutableStateOf(false) }
    var showTimerModeDialog by remember { mutableStateOf(false) }
    var showAmbientMixerSheet by remember { mutableStateOf(false) }
    var showTaskPickerSheet by remember { mutableStateOf(false) }

    val adaptiveInfo = currentWindowAdaptiveInfo()
    val isExpandedWidth = adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND
    )

    LaunchedEffect(showStrictModeSheet) {
        if (showStrictModeSheet) {
            viewModel.refreshPermissionReadiness()
        }
    }

    Scaffold(
        topBar = {
            SundialTopLevelAppBar(
                title = stringResource(R.string.focus_studio_title),
                stealthModeEnabled = preferences.stealthRedactionMode,
                appLockEnabled = preferences.biometricLockEnabled,
                onToggleStealthMode = viewModel::toggleStealthMode,
                onOpenSettings = onOpenSettings,
                onLockNow = onLockNow
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isExpandedWidth) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    // Left Pane: Active Task Queue on Expanded / Tablet screens
                    ExpandedTaskQueuePane(
                        tasks = activeTasks,
                        activeTaskId = timerState.activeTaskId,
                        stealthModeEnabled = preferences.stealthRedactionMode,
                        onSelectTask = viewModel::bindTask,
                        onToggleComplete = viewModel::toggleTaskCompleted,
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                            .padding(top = 8.dp, bottom = 24.dp)
                    )

                    // Right Pane: Immersive Focus Timer Studio
                    Box(
                        modifier = Modifier
                            .weight(0.58f)
                            .fillMaxHeight()
                    ) {
                        FocusStudioContent(
                            timerState = timerState,
                            preferences = preferences,
                            boundTask = boundTask,
                            onOpenTaskPicker = { showTaskPickerSheet = true },
                            onClearTask = viewModel::unbindTask,
                            onCompleteBoundTask = viewModel::completeBoundTask,
                            onSelectSprintMinutes = viewModel::selectSprintMinutes,
                            onStartOrResume = viewModel::startOrResume,
                            onPause = viewModel::pause,
                            onStop = viewModel::stopAndReset,
                            onStartBreak = viewModel::startBreak,
                            onSkipBreak = viewModel::skipBreak,
                            onExtendMinutes = viewModel::extendSession,
                            modifier = Modifier.fillMaxSize()
                        )
                        FocusFloatingActionBar(
                            strictModeEnabled = preferences.strictModeEnabled,
                            timerMode = timerState.timerMode,
                            isAmbientPlaying = isAmbientPlaying,
                            onOpenStrictMode = { showStrictModeSheet = true },
                            onOpenTimerMode = { showTimerModeDialog = true },
                            onOpenFlipClock = onOpenFullscreenFlipClock,
                            onOpenAmbientMixer = { showAmbientMixerSheet = true },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp)
                        )
                    }
                }
            } else {
                // Compact / Medium full-height immersive timer studio
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    FocusStudioContent(
                        timerState = timerState,
                        preferences = preferences,
                        boundTask = boundTask,
                        onOpenTaskPicker = { showTaskPickerSheet = true },
                        onClearTask = viewModel::unbindTask,
                        onCompleteBoundTask = viewModel::completeBoundTask,
                        onSelectSprintMinutes = viewModel::selectSprintMinutes,
                        onStartOrResume = viewModel::startOrResume,
                        onPause = viewModel::pause,
                        onStop = viewModel::stopAndReset,
                        onStartBreak = viewModel::startBreak,
                        onSkipBreak = viewModel::skipBreak,
                        onExtendMinutes = viewModel::extendSession,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 580.dp)
                    )
                    FocusFloatingActionBar(
                        strictModeEnabled = preferences.strictModeEnabled,
                        timerMode = timerState.timerMode,
                        isAmbientPlaying = isAmbientPlaying,
                        onOpenStrictMode = { showStrictModeSheet = true },
                        onOpenTimerMode = { showTimerModeDialog = true },
                        onOpenFlipClock = onOpenFullscreenFlipClock,
                        onOpenAmbientMixer = { showAmbientMixerSheet = true },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    )
                }
            }
        }
    }

    if (showStrictModeSheet) {
        StrictModeBottomSheet(
            preferences = preferences,
            readiness = readiness,
            installedApps = installedApps,
            onDismiss = { showStrictModeSheet = false },
            onConfirm = { draft ->
                viewModel.applyStrictModeDraft(draft)
                showStrictModeSheet = false
            }
        )
    }

    if (showTimerModeDialog) {
        TimerModeAlertDialog(
            currentMode = preferences.timerMode,
            pomodoroMinutes = preferences.pomodoroMinutes,
            onDismiss = { showTimerModeDialog = false },
            onConfirm = { mode ->
                viewModel.setTimerMode(mode)
                showTimerModeDialog = false
            }
        )
    }

    if (showAmbientMixerSheet) {
        AmbientMixerBottomSheet(
            preferences = preferences,
            isAmbientPlaying = isAmbientPlaying,
            onSetMasterVolume = viewModel::setMasterAmbientVolume,
            onToggleTrack = viewModel::toggleAmbientTrack,
            onSetTrackVolume = viewModel::setAmbientTrackVolume,
            onStopAll = viewModel::stopAmbientAudio,
            onDismiss = { showAmbientMixerSheet = false }
        )
    }

    if (showTaskPickerSheet) {
        TaskPickerBottomSheet(
            tasks = activeTasks,
            activeTaskId = timerState.activeTaskId,
            stealthModeEnabled = preferences.stealthRedactionMode,
            onSelectTask = viewModel::bindTask,
            onClearTask = viewModel::unbindTask,
            onDismiss = { showTaskPickerSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FocusStudioContent(
    timerState: FocusTimerSnapshot,
    preferences: UserPreferences,
    boundTask: TaskWithDetails?,
    onOpenTaskPicker: () -> Unit,
    onClearTask: () -> Unit,
    onCompleteBoundTask: () -> Unit,
    onSelectSprintMinutes: (Int) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onStartBreak: () -> Unit,
    onSkipBreak: () -> Unit,
    onExtendMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val circadian = SundialTheme.circadianPalette
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp)
            .padding(top = 8.dp, bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Top Active Task Pill or "Select a task..." picker chip
        ActiveTaskPill(
            timerState = timerState,
            boundTask = boundTask,
            stealthModeEnabled = preferences.stealthRedactionMode,
            onOpenPicker = onOpenTaskPicker,
            onCompleteTask = onCompleteBoundTask,
            onClearTask = onClearTask
        )

        // 2. Quick Sprint Duration Chips (15m, 25m, 45m, 60m) when idle
        AnimatedVisibility(
            visible = timerState.isIdle && timerState.phase == FocusPhase.FOCUS,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val presets = listOf(15, 25, 45, 60)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                presets.forEachIndexed { idx, mins ->
                    val shapes = when (idx) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = preferences.pomodoroMinutes == mins,
                        onCheckedChange = { onSelectSprintMinutes(mins) },
                        shapes = shapes,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("focus_sprint_${mins}m")
                    ) {
                        Text(
                            text = "${mins}m",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // 3. 60-Tick Radial Countdown Dial Card
        Surface(
            shape = SundialExpressiveShapes.asymmetricHero,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, circadian.dialAccent.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(circadian.horizonStart, circadian.horizonEnd)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Phase badge & live telemetry indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = SundialExpressiveShapes.pill,
                        color = circadian.dialAccent.copy(alpha = 0.16f),
                        contentColor = circadian.studioInk
                    ) {
                        Text(
                            text = timerState.phase.label,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .testTag("focus_phase_badge")
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (timerState.timerMode == TimerMode.COUNTUP) {
                            Surface(
                                shape = SundialExpressiveShapes.pill,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = "00:00 → ∞",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (preferences.strictModeEnabled) {
                            Surface(
                                shape = SundialExpressiveShapes.pill,
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = if (timerState.isFaceDownDetected) "Strict · Face Down" else "Strict",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // 60-Tick Radial Countdown Dial with animated crimson sweep needle
                SixtyTickRadialDial(
                    timerState = timerState,
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .widthIn(max = 296.dp)
                        .aspectRatio(1f)
                )

                // Strict Mode Distraction Alert Banner (if triggered via UsageStatsManager)
                AnimatedVisibility(visible = timerState.strictBlockedPackageAlert != null) {
                    Surface(
                        shape = SundialExpressiveShapes.cardCompact,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Distraction app detected (${timerState.strictBlockedPackageAlert}). Return to focus.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                // 4. Thumb-Zone Primary Controls & Session Complete Banner
                ThumbZoneControls(
                    timerState = timerState,
                    prohibitExit = preferences.strictModeEnabled && preferences.strictProhibitExit,
                    onStartOrResume = onStartOrResume,
                    onPause = onPause,
                    onStop = onStop,
                    onStartBreak = onStartBreak,
                    onSkipBreak = onSkipBreak,
                    onExtendMinutes = onExtendMinutes
                )
            }
        }
    }
}

@Composable
private fun ActiveTaskPill(
    timerState: FocusTimerSnapshot,
    boundTask: TaskWithDetails?,
    stealthModeEnabled: Boolean,
    onOpenPicker: () -> Unit,
    onCompleteTask: () -> Unit,
    onClearTask: () -> Unit
) {
    val taskTitle = boundTask?.task?.title ?: timerState.activeTaskTitle
    if (taskTitle == null) {
        Surface(
            onClick = onOpenPicker,
            shape = SundialExpressiveShapes.pill,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("focus_select_task_chip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.focus_select_task_placeholder),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    } else {
        val priority = boundTask?.task?.priority ?: timerState.activeTaskPriority
        val completed = boundTask?.task?.completedPomodoros ?: timerState.activeTaskCompletedPomodoros
        val estimated = (boundTask?.task?.estimatedPomodoros ?: timerState.activeTaskEstimatedPomodoros).coerceAtLeast(1)
        val priorityColor = priority.composeColor(MaterialTheme.colorScheme.primary)
        val redactedTitle = redactIfStealth(taskTitle, stealthModeEnabled)

        Surface(
            onClick = onOpenPicker,
            shape = SundialExpressiveShapes.pill,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, priorityColor.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("focus_active_task_pill")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onCompleteTask,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("focus_complete_bound_task_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RadioButtonUnchecked,
                        contentDescription = "Complete bound task",
                        tint = priorityColor
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = redactedTitle,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Filled / outline Pomodoro progress dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val dots = estimated.coerceAtMost(8)
                        repeat(dots) { idx ->
                            val isFilled = idx < completed
                            Surface(
                                shape = CircleShape,
                                color = if (isFilled) priorityColor else Color.Transparent,
                                border = BorderStroke(1.5.dp, priorityColor),
                                modifier = Modifier.size(8.dp)
                            ) {}
                        }
                        if (estimated > 8) {
                            Text(
                                text = "$completed/$estimated",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onClearTask,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("focus_clear_task_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.focus_clear_task)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SixtyTickRadialDial(
    timerState: FocusTimerSnapshot,
    modifier: Modifier = Modifier
) {
    val circadian = SundialTheme.circadianPalette
    val crimsonNeedle = MaterialTheme.colorScheme.error
    val trackColor = circadian.dialTrack
    val tickBaseColor = circadian.studioInk

    val animatedProgress by animateFloatAsState(
        targetValue = timerState.progress,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "sixty_tick_sweep"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension / 2f - 4.dp.toPx()
            val arcStroke = 10.dp.toPx()
            val arcRadius = outerRadius - 20.dp.toPx()
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            // 60 perimeter tick marks (every 6 degrees; major ticks every 5)
            for (tick in 0 until 60) {
                val angleDeg = (tick * 6.0) - 90.0
                val angleRad = angleDeg * (PI / 180.0)
                val isMajor = tick % 5 == 0
                val tickFraction = tick / 60f
                val isPassed = tickFraction <= animatedProgress && animatedProgress > 0f
                val len = if (isMajor) 12.dp.toPx() else 6.dp.toPx()
                val innerR = outerRadius - len

                val tickColor = when {
                    isPassed -> crimsonNeedle
                    isMajor -> tickBaseColor.copy(alpha = 0.55f)
                    else -> tickBaseColor.copy(alpha = 0.24f)
                }

                drawLine(
                    color = tickColor,
                    start = Offset(
                        x = center.x + (innerR * cos(angleRad)).toFloat(),
                        y = center.y + (innerR * sin(angleRad)).toFloat()
                    ),
                    end = Offset(
                        x = center.x + (outerRadius * cos(angleRad)).toFloat(),
                        y = center.y + (outerRadius * sin(angleRad)).toFloat()
                    ),
                    strokeWidth = if (isMajor) 2.4.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Inner track ring
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
            )

            // Sweep arc
            val sweepAngle = (360f * animatedProgress).coerceAtLeast(if (timerState.isRunning) 2f else 0f)
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(crimsonNeedle, circadian.dialAccent, crimsonNeedle)
                ),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
            )

            // Animated crimson sweep needle on perimeter
            val needleAngleRad = ((animatedProgress * 360.0) - 90.0) * (PI / 180.0)
            val needleInner = arcRadius - 8.dp.toPx()
            val needleOuter = outerRadius + 2.dp.toPx()
            drawLine(
                color = crimsonNeedle,
                start = Offset(
                    x = center.x + (needleInner * cos(needleAngleRad)).toFloat(),
                    y = center.y + (needleInner * sin(needleAngleRad)).toFloat()
                ),
                end = Offset(
                    x = center.x + (needleOuter * cos(needleAngleRad)).toFloat(),
                    y = center.y + (needleOuter * sin(needleAngleRad)).toFloat()
                ),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = crimsonNeedle,
                radius = 5.dp.toPx(),
                center = Offset(
                    x = center.x + (arcRadius * cos(needleAngleRad)).toFloat(),
                    y = center.y + (arcRadius * sin(needleAngleRad)).toFloat()
                )
            )
        }

        // Center tabular displayLarge readout
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = timerState.formattedTime,
                style = MaterialTheme.typography.displayLarge,
                color = circadian.studioInk,
                modifier = Modifier.testTag("focus_timer_readout")
            )
            Text(
                text = when (timerState.status) {
                    TimerRunStatus.IDLE -> "Ready"
                    TimerRunStatus.RUNNING -> if (timerState.timerMode == TimerMode.COUNTUP) "Counting up" else "In flow"
                    TimerRunStatus.PAUSED -> "Paused"
                    TimerRunStatus.COMPLETED -> "Complete"
                },
                style = MaterialTheme.typography.labelMedium,
                color = circadian.studioSubtleInk
            )
        }
    }
}

@Composable
private fun ThumbZoneControls(
    timerState: FocusTimerSnapshot,
    prohibitExit: Boolean,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onStartBreak: () -> Unit,
    onSkipBreak: () -> Unit,
    onExtendMinutes: (Int) -> Unit
) {
    AnimatedContent(
        targetState = timerState.status,
        label = "focus_thumb_controls"
    ) { status ->
        when (status) {
            TimerRunStatus.IDLE -> {
                Button(
                    onClick = onStartOrResume,
                    shape = SundialExpressiveShapes.pill,
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .minimumInteractiveComponentSize()
                        .testTag("focus_start_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (timerState.phase == FocusPhase.FOCUS) {
                            stringResource(R.string.action_start_session)
                        } else {
                            "Start ${timerState.phase.label}"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            TimerRunStatus.RUNNING -> {
                OutlinedButton(
                    onClick = onPause,
                    shape = SundialExpressiveShapes.pill,
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .minimumInteractiveComponentSize()
                        .testTag("focus_pause_button")
                ) {
                    Icon(Icons.Filled.Pause, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_pause_session),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            TimerRunStatus.PAUSED -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onStartOrResume,
                        shape = SundialExpressiveShapes.pill,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("focus_continue_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.focus_continue_session))
                    }
                    OutlinedButton(
                        onClick = onStop,
                        enabled = !prohibitExit,
                        shape = SundialExpressiveShapes.pill,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("focus_stop_button")
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (prohibitExit) "Locked" else stringResource(R.string.focus_stop_session)
                        )
                    }
                }
            }

            TimerRunStatus.COMPLETED -> {
                Surface(
                    shape = SundialExpressiveShapes.cardCompact,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("focus_complete_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.focus_session_complete),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onStartBreak,
                                shape = SundialExpressiveShapes.pill,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("focus_start_break_button")
                            ) {
                                Text(stringResource(R.string.focus_start_break))
                            }
                            OutlinedButton(
                                onClick = onSkipBreak,
                                shape = SundialExpressiveShapes.pill,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("focus_skip_break_button")
                            ) {
                                Icon(Icons.Filled.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.focus_skip_break))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onExtendMinutes(5) },
                                shape = SundialExpressiveShapes.pill,
                                colors = ButtonDefaults.filledTonalButtonColors(),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("focus_extend_5m_button")
                            ) {
                                Text("${stringResource(R.string.focus_extend_5m)} Focus")
                            }
                            FilledTonalButton(
                                onClick = { onExtendMinutes(10) },
                                shape = SundialExpressiveShapes.pill,
                                colors = ButtonDefaults.filledTonalButtonColors(),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("focus_extend_10m_button")
                            ) {
                                Text("${stringResource(R.string.focus_extend_10m)} Focus")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FocusFloatingActionBar(
    strictModeEnabled: Boolean,
    timerMode: TimerMode,
    isAmbientPlaying: Boolean,
    onOpenStrictMode: () -> Unit,
    onOpenTimerMode: () -> Unit,
    onOpenFlipClock: () -> Unit,
    onOpenAmbientMixer: () -> Unit,
    modifier: Modifier = Modifier
) {
    HorizontalFloatingToolbar(
        expanded = true,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        modifier = modifier.testTag("focus_floating_toolbar")
    ) {
        IconButton(
            onClick = onOpenStrictMode,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("toolbar_strict_mode_button")
        ) {
            Icon(
                imageVector = if (strictModeEnabled) Icons.Filled.Shield else Icons.Outlined.Shield,
                contentDescription = stringResource(R.string.focus_strict_mode),
                tint = if (strictModeEnabled) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
        }
        IconButton(
            onClick = onOpenTimerMode,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("toolbar_timer_mode_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Timer,
                contentDescription = stringResource(R.string.focus_timer_mode),
                tint = if (timerMode == TimerMode.COUNTUP) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
        }
        IconButton(
            onClick = onOpenFlipClock,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("toolbar_flip_clock_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Fullscreen,
                contentDescription = stringResource(R.string.action_fullscreen_clock)
            )
        }
        IconButton(
            onClick = onOpenAmbientMixer,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("open_ambient_mixer_button")
        ) {
            Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = stringResource(R.string.action_ambient_mixer),
                tint = if (isAmbientPlaying) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
        }
    }
}

@Composable
private fun ExpandedTaskQueuePane(
    tasks: List<TaskWithDetails>,
    activeTaskId: Long?,
    stealthModeEnabled: Boolean,
    onSelectTask: (TaskWithDetails) -> Unit,
    onToggleComplete: (TaskWithDetails) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = SundialExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Active Task Queue (${tasks.size})",
                style = MaterialTheme.typography.titleMedium
            )
            HorizontalDivider()
            if (tasks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All clear! Add tasks in the Tasks tab to queue sprints.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(tasks, key = { it.task.id }) { item ->
                        val isBound = item.task.id == activeTaskId
                        val priorityColor = item.task.priority.composeColor(MaterialTheme.colorScheme.outline)
                        Surface(
                            onClick = { onSelectTask(item) },
                            shape = SundialExpressiveShapes.cardCompact,
                            color = if (isBound) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = { onToggleComplete(item) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.task.isCompleted) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Filled.RadioButtonUnchecked
                                        },
                                        contentDescription = "Complete task",
                                        tint = priorityColor
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = redactIfStealth(item.task.title, stealthModeEnabled),
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.task.completedPomodoros}/${item.task.estimatedPomodoros} Pomodoros",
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

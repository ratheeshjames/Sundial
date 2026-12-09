package com.studio.sundial.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.R
import com.studio.sundial.ui.calendar.CalendarScheduleScreen
import com.studio.sundial.ui.components.FloatingMiniTimerPill
import com.studio.sundial.ui.focus.FocusScreen
import com.studio.sundial.ui.focus.FullscreenFlipClockScreen
import com.studio.sundial.ui.grove.GroveScreen
import com.studio.sundial.ui.insights.InsightsScreen
import com.studio.sundial.ui.settings.BatteryReliabilityScreen
import com.studio.sundial.ui.settings.SettingsScreen
import com.studio.sundial.ui.settings.TimerSettingsScreen
import com.studio.sundial.ui.state.SundialStudioViewModel
import com.studio.sundial.ui.tasks.TaskDetailScreen
import com.studio.sundial.ui.tasks.TasksScreen
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import com.studio.sundial.widget.SundialWidgetIntents

@Composable
fun SundialAppShell(
    viewModel: SundialStudioViewModel,
    onLockNow: () -> Unit,
    pendingWidgetDestination: String? = null,
    onConsumeWidgetDestination: () -> Unit = {}
) {
    val navController = rememberNavController()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val isOnFocus = currentDestination?.hierarchy?.any { it.hasRoute<FocusRoute>() } == true
    val isOnFlipClock = currentDestination?.hierarchy?.any { it.hasRoute<FullscreenFlipClockRoute>() } == true
    val isTopLevel = currentDestination == null || TopLevelDestination.entries.any { dest ->
        currentDestination.hierarchy.any { it.hasRoute(dest.route::class) }
    }

    val adaptiveInfo = currentWindowAdaptiveInfo()
    val computedLayoutType = NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(adaptiveInfo)
    val layoutType = if (isTopLevel) computedLayoutType else NavigationSuiteType.None

    val navigateToTopLevel: (TopLevelDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingWidgetDestination) {
        when (pendingWidgetDestination) {
            SundialWidgetIntents.DEST_FOCUS -> {
                navigateToTopLevel(TopLevelDestination.FOCUS)
                onConsumeWidgetDestination()
            }
            SundialWidgetIntents.DEST_TASKS, SundialWidgetIntents.DEST_TASKS_COMPOSE -> {
                navigateToTopLevel(TopLevelDestination.TASKS)
                onConsumeWidgetDestination()
            }
            SundialWidgetIntents.DEST_INSIGHTS -> {
                navigateToTopLevel(TopLevelDestination.INSIGHTS)
                onConsumeWidgetDestination()
            }
        }
    }

    NavigationSuiteScaffold(
        layoutType = layoutType,
        navigationSuiteColors = NavigationSuiteDefaults.colors(
            navigationBarContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            navigationRailContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            navigationDrawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { destination ->
                val selected = currentDestination?.hierarchy?.any {
                    it.hasRoute(destination.route::class)
                } == true
                item(
                    selected = selected,
                    onClick = { navigateToTopLevel(destination) },
                    icon = {
                        Icon(
                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                            contentDescription = stringResource(destination.labelRes)
                        )
                    },
                    label = { Text(stringResource(destination.labelRes)) },
                    modifier = Modifier.testTag(destination.testTag)
                )
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = FocusRoute,
                modifier = Modifier.fillMaxSize()
            ) {
                composable<FocusRoute> {
                    FocusScreen(
                        onOpenSettings = { navController.navigate(SettingsRoute) },
                        onLockNow = onLockNow,
                        onOpenFullscreenFlipClock = { navController.navigate(FullscreenFlipClockRoute) }
                    )
                }

                composable<TasksRoute> {
                    TasksScreen(
                        onOpenSettings = { navController.navigate(SettingsRoute) },
                        onOpenCalendarSchedule = { navController.navigate(CalendarScheduleRoute) },
                        onOpenTaskDetail = { taskId -> navController.navigate(TaskDetailRoute(taskId)) },
                        onStartFocusSession = { navigateToTopLevel(TopLevelDestination.FOCUS) }
                    )
                }

                composable<InsightsRoute> {
                    InsightsScreen(
                        onOpenSettings = { navController.navigate(SettingsRoute) },
                        onLockNow = onLockNow
                    )
                }

                composable<GroveRoute> {
                    GroveScreen(
                        onOpenSettings = { navController.navigate(SettingsRoute) },
                        onLockNow = onLockNow
                    )
                }

                composable<TaskDetailRoute> { backStackEntry ->
                    val route = backStackEntry.toRoute<TaskDetailRoute>()
                    TaskDetailScreen(
                        taskId = route.taskId,
                        onNavigateBack = { navController.popBackStack() },
                        onStartFocusSession = { navigateToTopLevel(TopLevelDestination.FOCUS) }
                    )
                }

                composable<CalendarScheduleRoute> {
                    CalendarScheduleScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onOpenTaskDetail = { taskId -> navController.navigate(TaskDetailRoute(taskId)) },
                        onStartFocusSession = { navigateToTopLevel(TopLevelDestination.FOCUS) }
                    )
                }

                composable<SettingsRoute> {
                    SettingsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onOpenTimerSettings = { navController.navigate(TimerSettingsRoute) },
                        onOpenBatteryReliability = { navController.navigate(BatteryReliabilityRoute) }
                    )
                }

                composable<TimerSettingsRoute> {
                    TimerSettingsScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable<BatteryReliabilityRoute> {
                    BatteryReliabilityScreen(
                        onNavigateBack = { navController.popBackStack() }
                    )
                }

                composable<FullscreenFlipClockRoute> {
                    FullscreenFlipClockScreen(
                        onExit = { navController.popBackStack() }
                    )
                }
            }

            // Floating Mini-Timer Pill Overlay when away from FocusRoute during an active session
            FloatingMiniTimerPill(
                visible = timerState.isSessionActive && !isOnFocus && !isOnFlipClock,
                timerState = timerState,
                stealthModeEnabled = preferences.stealthRedactionMode,
                onReturnToFocus = { navigateToTopLevel(TopLevelDestination.FOCUS) },
                onTogglePauseResume = viewModel::toggleTimer,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }
    }
}

/**
 * Full-screen Biometric / Device-Credential Privacy Gate rendered when App Lock is enabled.
 */
@Composable
fun SundialPrivacyLockScreen(
    statusMessage: String?,
    canFallbackUnlock: Boolean,
    onRequestAuthenticate: () -> Unit,
    onFallbackUnlock: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = SundialExpressiveShapes.asymmetricHero,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = SundialExpressiveShapes.pill,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.lock_screen_title),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = statusMessage ?: stringResource(R.string.lock_screen_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = onRequestAuthenticate,
                        shape = SundialExpressiveShapes.pill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("unlock_app_button")
                    ) {
                        Icon(Icons.Filled.Fingerprint, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_unlock_app))
                    }

                    if (canFallbackUnlock) {
                        TextButton(
                            onClick = onFallbackUnlock,
                            modifier = Modifier.testTag("fallback_unlock_button")
                        ) {
                            Text("Continue Without Device Lock")
                        }
                    }
                }
            }
        }
    }
}

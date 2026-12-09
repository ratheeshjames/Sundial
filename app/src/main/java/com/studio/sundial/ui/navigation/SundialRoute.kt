package com.studio.sundial.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R
import kotlinx.serialization.Serializable

/**
 * Type-safe Navigation Compose 2.9.0 routes for Sundial.
 */
@Serializable
data object FocusRoute

@Serializable
data object TasksRoute

@Serializable
data object InsightsRoute

@Serializable
data object GroveRoute

@Serializable
data class TaskDetailRoute(val taskId: Long)

@Serializable
data object CalendarScheduleRoute

@Serializable
data object SettingsRoute

@Serializable
data object TimerSettingsRoute

@Serializable
data object BatteryReliabilityRoute

@Serializable
data object FullscreenFlipClockRoute

enum class TopLevelDestination(
    val route: Any,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    FOCUS(
        route = FocusRoute,
        labelRes = R.string.nav_focus,
        selectedIcon = Icons.Filled.Timer,
        unselectedIcon = Icons.Outlined.Timer,
        testTag = "nav_tab_focus"
    ),
    TASKS(
        route = TasksRoute,
        labelRes = R.string.nav_tasks,
        selectedIcon = Icons.Filled.CheckCircle,
        unselectedIcon = Icons.Outlined.CheckCircle,
        testTag = "nav_tab_tasks"
    ),
    INSIGHTS(
        route = InsightsRoute,
        labelRes = R.string.nav_insights,
        selectedIcon = Icons.Filled.Insights,
        unselectedIcon = Icons.Outlined.Insights,
        testTag = "nav_tab_insights"
    ),
    GROVE(
        route = GroveRoute,
        labelRes = R.string.nav_grove,
        selectedIcon = Icons.Filled.Eco,
        unselectedIcon = Icons.Outlined.Eco,
        testTag = "nav_tab_grove"
    )
}

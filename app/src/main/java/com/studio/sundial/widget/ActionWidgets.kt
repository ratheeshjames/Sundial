package com.studio.sundial.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import java.time.LocalDate

/**
 * Widget 1: QuickCaptureWidget (4x1)
 * "+ Add a task..." pill launching inline task composer + circular Pomodoro quick-start button.
 */
class QuickCaptureWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            SundialGlanceTheme {
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .cornerRadius(24.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .height(46.dp)
                            .background(GlanceTheme.colors.surfaceVariant)
                            .cornerRadius(23.dp)
                            .clickable(
                                SundialWidgetIntents.launchActivityAction(
                                    context = context,
                                    destination = SundialWidgetIntents.DEST_TASKS_COMPOSE
                                )
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "+  Add a task…",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = GlanceModifier.width(10.dp))

                    Box(
                        modifier = GlanceModifier
                            .size(46.dp)
                            .background(GlanceTheme.colors.primary)
                            .cornerRadius(23.dp)
                            .clickable(
                                SundialWidgetIntents.launchActivityAction(
                                    context = context,
                                    destination = SundialWidgetIntents.DEST_FOCUS,
                                    autoStartFocus = true
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "▶",
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

class QuickCaptureWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuickCaptureWidget()
}

/**
 * Widget 2: ActiveTimerWidget (3x1 / 4x1)
 * Active task title, large tabular countdown ("25:00"), and circular Play/Pause action button.
 */
class ActiveTimerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = SundialWidgetDataLoader.load(context)
        provideContent {
            SundialGlanceTheme {
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .cornerRadius(24.dp)
                        .clickable(
                            SundialWidgetIntents.launchActivityAction(
                                context = context,
                                destination = SundialWidgetIntents.DEST_FOCUS
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = snapshot.activeTaskTitle,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Text(
                            text = snapshot.timerFormatted,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = GlanceModifier.width(12.dp))

                    Box(
                        modifier = GlanceModifier
                            .size(48.dp)
                            .background(GlanceTheme.colors.primary)
                            .cornerRadius(24.dp)
                            .clickable(actionRunCallback<ToggleTimerActionCallback>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (snapshot.isTimerRunning) "❚❚" else "▶",
                            style = TextStyle(
                                color = GlanceTheme.colors.onPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

class ActiveTimerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ActiveTimerWidget()
}

/**
 * Widget 3: TaskChecklistWidget (4x3 / 4x4)
 * Scrollable task list with "Today" smart-list switcher, circular "+" quick-add trigger,
 * interactive completion radios, recurring badges, Pomodoro progress dots, and per-row Play buttons.
 */
class TaskChecklistWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = SundialWidgetDataLoader.load(context)
        provideContent {
            val prefs = currentState<Preferences>()
            val scope = prefs[WidgetActionKeys.CHECKLIST_SCOPE_PREF] ?: "Today"
            val today = LocalDate.now()

            val visibleTasks = when (scope) {
                "Today" -> snapshot.tasks.filter { !it.isCompleted && (it.dueDate == null || !it.dueDate.isAfter(today)) }
                "Planned" -> snapshot.tasks.filter { !it.isCompleted && it.dueDate != null }
                else -> snapshot.tasks.filter { !it.isCompleted }
            }.take(12)

            SundialGlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .cornerRadius(24.dp)
                        .padding(14.dp)
                ) {
                    // Header: Smart-list switcher chip + circular "+" quick-add trigger
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .background(GlanceTheme.colors.primaryContainer)
                                .cornerRadius(16.dp)
                                .clickable(actionRunCallback<SwitchChecklistScopeActionCallback>())
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "$scope (${visibleTasks.size}) ▾",
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimaryContainer,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        Box(
                            modifier = GlanceModifier
                                .size(36.dp)
                                .background(GlanceTheme.colors.primary)
                                .cornerRadius(18.dp)
                                .clickable(
                                    SundialWidgetIntents.launchActivityAction(
                                        context = context,
                                        destination = SundialWidgetIntents.DEST_TASKS_COMPOSE
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+",
                                style = TextStyle(
                                    color = GlanceTheme.colors.onPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Spacer(modifier = GlanceModifier.height(10.dp))

                    if (visibleTasks.isEmpty()) {
                        Box(
                            modifier = GlanceModifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "All clear for $scope",
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                            )
                        }
                    } else {
                        LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                            items(visibleTasks, itemId = { it.id }) { task ->
                                ChecklistWidgetRow(context = context, task = task)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistWidgetRow(context: Context, task: WidgetTaskRow) {
    val filledDots = task.completedPomodoros.coerceIn(0, 6)
    val totalDots = task.estimatedPomodoros.coerceIn(1, 6)
    val dotsText = buildString {
        repeat(filledDots) { append("●") }
        repeat((totalDots - filledDots).coerceAtLeast(0)) { append("○") }
        if (task.isRecurring) append("  ↻")
    }

    Column(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.surfaceVariant)
                .cornerRadius(14.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Interactive completion radio
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .background(GlanceTheme.colors.surface)
                    .cornerRadius(14.dp)
                    .clickable(
                        actionRunCallback<ToggleTaskCompleteActionCallback>(
                            actionParametersOf(WidgetActionKeys.TASK_ID to task.id)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (task.isCompleted) "✓" else "○",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }

            Spacer(modifier = GlanceModifier.width(10.dp))

            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = task.title,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Text(
                    text = dotsText,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            // Per-row Play focus button
            Box(
                modifier = GlanceModifier
                    .size(30.dp)
                    .background(GlanceTheme.colors.primaryContainer)
                    .cornerRadius(15.dp)
                    .clickable(
                        SundialWidgetIntents.launchActivityAction(
                            context = context,
                            destination = SundialWidgetIntents.DEST_FOCUS,
                            bindTaskId = task.id,
                            autoStartFocus = true
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "▶",
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

class TaskChecklistWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TaskChecklistWidget()
}

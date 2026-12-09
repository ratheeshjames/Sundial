package com.studio.sundial.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.material3.ColorProviders
import com.studio.sundial.MainActivity
import com.studio.sundial.data.local.RecurrenceRule
import com.studio.sundial.data.local.SessionType
import com.studio.sundial.data.local.SundialColorPalette
import com.studio.sundial.data.local.SundialDatabase
import com.studio.sundial.data.preferences.UserPreferencesRepository
import com.studio.sundial.data.repository.TaskRepository
import com.studio.sundial.service.FocusTimerEngine
import com.studio.sundial.ui.theme.SundialDarkColorScheme
import com.studio.sundial.ui.theme.SundialLightColorScheme
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@EntryPoint
@InstallIn(SingletonComponent::class)
interface SundialWidgetEntryPoint {
    fun database(): SundialDatabase
    fun preferencesRepository(): UserPreferencesRepository
    fun taskRepository(): TaskRepository
    fun focusTimerEngine(): FocusTimerEngine
}

object SundialWidgetIntents {
    const val EXTRA_LAUNCH_DESTINATION = "sundial_launch_destination"
    const val EXTRA_BIND_TASK_ID = "sundial_bind_task_id"
    const val EXTRA_AUTO_START_FOCUS = "sundial_auto_start_focus"

    const val DEST_FOCUS = "focus"
    const val DEST_TASKS = "tasks"
    const val DEST_TASKS_COMPOSE = "tasks_compose"
    const val DEST_INSIGHTS = "insights"

    fun launchActivityAction(
        context: Context,
        destination: String,
        bindTaskId: Long? = null,
        autoStartFocus: Boolean = false
    ): Action {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_LAUNCH_DESTINATION, destination)
            if (bindTaskId != null) putExtra(EXTRA_BIND_TASK_ID, bindTaskId)
            putExtra(EXTRA_AUTO_START_FOCUS, autoStartFocus)
        }
        return actionStartActivity(intent)
    }
}

@Composable
fun SundialGlanceTheme(content: @Composable () -> Unit) {
    GlanceTheme(
        colors = ColorProviders(
            light = SundialLightColorScheme,
            dark = SundialDarkColorScheme
        ),
        content = content
    )
}

data class WidgetTaskRow(
    val id: Long,
    val title: String,
    val isCompleted: Boolean,
    val isRecurring: Boolean,
    val completedPomodoros: Int,
    val estimatedPomodoros: Int,
    val projectColorHex: String,
    val dueDate: LocalDate?
)

data class WeeklyStackedSegment(
    val colorHex: String,
    val minutes: Int
)

data class WeeklyStackedDay(
    val shortLabel: String,
    val segments: List<WeeklyStackedSegment>,
    val totalMinutes: Int
)

data class TodayTopTaskItem(
    val title: String,
    val projectColorHex: String,
    val minutes: Int
)

data class SundialWidgetSnapshot(
    val activeTaskTitle: String,
    val timerFormatted: String,
    val isTimerRunning: Boolean,
    val todayFocusMinutes: Int,
    val monthTitle: String,
    val monthTotalMinutes: Int,
    val monthDailyMinutes: List<Int>,
    val weekTotalMinutes: Int,
    val weekStackedDays: List<WeeklyStackedDay>,
    val todayHourlyMinutes: List<Int>,
    val todayTopTasks: List<TodayTopTaskItem>,
    val tasks: List<WidgetTaskRow>,
    val stealthMode: Boolean
)

object SundialWidgetDataLoader {

    suspend fun load(context: Context): SundialWidgetSnapshot {
        val ep = EntryPointAccessors.fromApplication(
            context.applicationContext,
            SundialWidgetEntryPoint::class.java
        )
        val db = ep.database()
        val prefs = ep.preferencesRepository().userPreferencesFlow.first()
        val timer = ep.focusTimerEngine().state.value

        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val currentMonth = YearMonth.from(today)
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        val allSessions = db.sessionDao().getAllSnapshot()
            .filter { it.sessionType == SessionType.FOCUS }
        val allProjects = db.projectDao().getAllSnapshot().associateBy { it.id }
        val allTasks = db.taskDao().getAllSnapshot()
        val tasksById = allTasks.associateBy { it.id }

        // Today focus total + hourly + top tasks
        val todaySessions = allSessions.filter { s ->
            Instant.ofEpochMilli(s.startTimeMillis).atZone(zoneId).toLocalDate() == today
        }
        val todayMinutes = (todaySessions.sumOf { it.durationSeconds.toLong() } / 60L).toInt()
        val hourly = IntArray(24)
        todaySessions.forEach { s ->
            val h = Instant.ofEpochMilli(s.startTimeMillis).atZone(zoneId).hour.coerceIn(0, 23)
            hourly[h] += (s.durationSeconds / 60).coerceAtLeast(1)
        }
        val topTasks = todaySessions
            .groupBy { it.taskId }
            .entries
            .map { (tid, list) ->
                val task = tid?.let { tasksById[it] }
                val proj = (task?.projectId ?: list.firstOrNull()?.projectId)?.let { allProjects[it] }
                val mins = (list.sumOf { it.durationSeconds.toLong() } / 60L).toInt().coerceAtLeast(1)
                TodayTopTaskItem(
                    title = if (prefs.stealthRedactionMode) "Private Block" else (task?.title ?: proj?.name ?: "Focus Sprint"),
                    projectColorHex = proj?.colorHex ?: SundialColorPalette.colorAt(0),
                    minutes = mins
                )
            }
            .sortedByDescending { it.minutes }
            .take(4)

        // Monthly 31-day bars
        val daysInMonth = currentMonth.lengthOfMonth()
        val monthDays = IntArray(daysInMonth)
        allSessions.forEach { s ->
            val d = Instant.ofEpochMilli(s.startTimeMillis).atZone(zoneId).toLocalDate()
            if (YearMonth.from(d) == currentMonth) {
                monthDays[d.dayOfMonth - 1] += (s.durationSeconds / 60).coerceAtLeast(1)
            }
        }
        val monthTotal = monthDays.sum()

        // Weekly 7-day stacked project bars (Mo..Su)
        val weekDays = (0..6).map { offset ->
            val d = weekStart.plusDays(offset.toLong())
            val daySessions = allSessions.filter { s ->
                Instant.ofEpochMilli(s.startTimeMillis).atZone(zoneId).toLocalDate() == d
            }
            val segments = daySessions.groupBy { it.projectId }
                .entries
                .map { (pid, list) ->
                    val proj = pid?.let { allProjects[it] }
                    WeeklyStackedSegment(
                        colorHex = proj?.colorHex ?: SundialColorPalette.colorAt(0),
                        minutes = (list.sumOf { it.durationSeconds.toLong() } / 60L).toInt().coerceAtLeast(1)
                    )
                }
                .sortedByDescending { it.minutes }
            WeeklyStackedDay(
                shortLabel = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                segments = segments,
                totalMinutes = segments.sumOf { it.minutes }
            )
        }
        val weekTotal = weekDays.sumOf { it.totalMinutes }

        val taskRows = allTasks
            .sortedWith(compareBy({ it.isCompleted }, { it.sortOrder }, { -it.createdAtMillis }))
            .map { t ->
                val proj = t.projectId?.let { allProjects[it] }
                WidgetTaskRow(
                    id = t.id,
                    title = if (prefs.stealthRedactionMode) "Private Focus Block" else t.title,
                    isCompleted = t.isCompleted,
                    isRecurring = t.recurrenceRule != RecurrenceRule.NONE,
                    completedPomodoros = t.completedPomodoros,
                    estimatedPomodoros = t.estimatedPomodoros.coerceAtLeast(1),
                    projectColorHex = proj?.colorHex ?: SundialColorPalette.colorAt(0),
                    dueDate = t.dueDate
                )
            }

        val activeTitle = when {
            prefs.stealthRedactionMode && timer.activeTaskTitle != null -> "Private Focus Block"
            timer.activeTaskTitle != null -> timer.activeTaskTitle
            else -> timer.phase.label
        }

        return SundialWidgetSnapshot(
            activeTaskTitle = activeTitle,
            timerFormatted = timer.formattedTime,
            isTimerRunning = timer.isRunning,
            todayFocusMinutes = todayMinutes,
            monthTitle = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
            monthTotalMinutes = monthTotal,
            monthDailyMinutes = monthDays.toList(),
            weekTotalMinutes = weekTotal,
            weekStackedDays = weekDays,
            todayHourlyMinutes = hourly.toList(),
            todayTopTasks = topTasks,
            tasks = taskRows,
            stealthMode = prefs.stealthRedactionMode
        )
    }
}

object WidgetActionKeys {
    val TASK_ID = ActionParameters.Key<Long>("task_id")
    val CHECKLIST_SCOPE_PREF = stringPreferencesKey("widget_checklist_scope")
}

class ToggleTimerActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val ep = EntryPointAccessors.fromApplication(
            context.applicationContext,
            SundialWidgetEntryPoint::class.java
        )
        ep.focusTimerEngine().togglePlayPause()
        ActiveTimerWidget().update(context, glanceId)
    }
}

class ToggleTaskCompleteActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[WidgetActionKeys.TASK_ID] ?: return
        val ep = EntryPointAccessors.fromApplication(
            context.applicationContext,
            SundialWidgetEntryPoint::class.java
        )
        val task = ep.database().taskDao().getById(taskId) ?: return
        ep.taskRepository().toggleTaskCompleted(task)
        SundialWidgetUpdater.refreshAll(context)
    }
}

class SwitchChecklistScopeActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[WidgetActionKeys.CHECKLIST_SCOPE_PREF] ?: "Today"
            prefs[WidgetActionKeys.CHECKLIST_SCOPE_PREF] = when (current) {
                "Today" -> "Planned"
                "Planned" -> "All"
                else -> "Today"
            }
        }
        TaskChecklistWidget().update(context, glanceId)
    }
}

object SundialWidgetUpdater {
    suspend fun refreshAll(context: Context) {
        val appCtx = context.applicationContext
        runCatching { QuickCaptureWidget().updateAll(appCtx) }
        runCatching { ActiveTimerWidget().updateAll(appCtx) }
        runCatching { TaskChecklistWidget().updateAll(appCtx) }
        runCatching { DailyFocusSummaryWidget().updateAll(appCtx) }
        runCatching { MonthlyBarChartWidget().updateAll(appCtx) }
        runCatching { WeeklyStackedProjectWidget().updateAll(appCtx) }
        runCatching { TodayCircadianBreakdownWidget().updateAll(appCtx) }
    }
}

package com.studio.sundial.ui.insights

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.sundial.data.local.PomodoroSessionEntity
import com.studio.sundial.data.local.ProjectEntity
import com.studio.sundial.data.local.SessionType
import com.studio.sundial.data.local.SundialColorPalette
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.data.preferences.UserPreferences
import com.studio.sundial.data.preferences.UserPreferencesRepository
import com.studio.sundial.data.repository.SessionTelemetryRepository
import com.studio.sundial.data.repository.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject
import kotlin.math.roundToInt

enum class InsightsTopMode(val label: String) {
    STATISTICS("Statistics"),
    REPORTS("Reports")
}

enum class StatisticsSubTab(val label: String) {
    POMODORO("Pomodoro"),
    TASK("Task")
}

enum class ChartGranularity(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class ReportPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    TOTAL("Total")
}

data class GanttDayRow(
    val date: LocalDate,
    val dayLabel: String,
    val blocks: List<GanttSessionBar>
)

data class GanttSessionBar(
    val startMinuteOfDay: Int,
    val durationMinutes: Int,
    val projectName: String,
    val colorHex: String
)

data class MonthlyCalendarDayCell(
    val date: LocalDate,
    val focusedMinutes: Int,
    val progressFraction: Float,
    val goalMet: Boolean
)

data class MonthlyGoalCalendarState(
    val month: YearMonth,
    val monthTitle: String,
    val goalMinutes: Int,
    val focusDays: Int,
    val goalMetDays: Int,
    val completionRatePercent: Int,
    val leadingBlankCells: Int,
    val days: List<MonthlyCalendarDayCell>
)

data class HistoricalBarPoint(
    val label: String,
    val value: Float,
    val isCurrent: Boolean = false
)

data class HistoricalBarSeries(
    val granularity: ChartGranularity,
    val points: List<HistoricalBarPoint>,
    val highestValue: Float,
    val averageValue: Float,
    val unitSuffix: String
)

data class BreakdownBarItem(
    val id: String,
    val label: String,
    val subtitle: String?,
    val colorHex: String,
    val minutes: Int,
    val shareFraction: Float,
    val isProject: Boolean
)

data class DonutSlice(
    val label: String,
    val colorHex: String,
    val minutes: Int,
    val percentage: Int,
    val fraction: Float
)

data class WeeklyGoalRingItem(
    val date: LocalDate,
    val shortDay: String,
    val focusedMinutes: Int,
    val progressFraction: Float,
    val goalMet: Boolean
)

data class ReportSnapshot(
    val period: ReportPeriod,
    val periodHeadline: String,
    val focusMinutes: Int,
    val previousFocusMinutes: Int,
    val focusDeltaLabel: String,
    val focusDeltaPositive: Boolean,
    val completedTasks: Int,
    val previousCompletedTasks: Int,
    val tasksDeltaLabel: String,
    val tasksDeltaPositive: Boolean,
    val hourlyFocusMinutes: List<Int>,
    val distributionItems: List<BreakdownBarItem>,
    val dailyGoalMinutes: Int,
    val dailyGoalProgress: Float,
    val weeklyGoalRings: List<WeeklyGoalRingItem>,
    val lifetimeFocusMinutes: Int,
    val lifetimeCompletedTasks: Int,
    val lifetimePomodoros: Int,
    val lifetimeFocusDays: Int
)

data class InsightsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val topMode: InsightsTopMode = InsightsTopMode.STATISTICS,
    val statsTab: StatisticsSubTab = StatisticsSubTab.POMODORO,
    // Pomodoro Tab
    val totalFocusHours: Float = 0f,
    val weekFocusHours: Float = 0f,
    val todayFocusHours: Float = 0f,
    val ganttDays: List<GanttDayRow> = emptyList(),
    val monthlyCalendar: MonthlyGoalCalendarState = MonthlyGoalCalendarState(
        month = YearMonth.now(),
        monthTitle = YearMonth.now().format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())),
        goalMinutes = 180,
        focusDays = 0,
        goalMetDays = 0,
        completionRatePercent = 0,
        leadingBlankCells = 0,
        days = emptyList()
    ),
    val focusHistory: HistoricalBarSeries = HistoricalBarSeries(
        granularity = ChartGranularity.DAILY,
        points = emptyList(),
        highestValue = 0f,
        averageValue = 0f,
        unitSuffix = "h"
    ),
    // Task Tab
    val totalCompletedTasks: Int = 0,
    val weekCompletedTasks: Int = 0,
    val todayCompletedTasks: Int = 0,
    val breakdownGranularity: ChartGranularity = ChartGranularity.DAILY,
    val breakdownDateLabel: String = "Today",
    val breakdownShowTasks: Boolean = false,
    val breakdownItems: List<BreakdownBarItem> = emptyList(),
    val donutSlices: List<DonutSlice> = emptyList(),
    val donutTotalMinutes: Int = 0,
    val tasksHistory: HistoricalBarSeries = HistoricalBarSeries(
        granularity = ChartGranularity.DAILY,
        points = emptyList(),
        highestValue = 0f,
        averageValue = 0f,
        unitSuffix = ""
    ),
    // Reports Mode
    val reportPeriod: ReportPeriod = ReportPeriod.DAILY,
    val reportPrivacyMasked: Boolean = false,
    val report: ReportSnapshot = ReportSnapshot(
        period = ReportPeriod.DAILY,
        periodHeadline = "Today",
        focusMinutes = 0,
        previousFocusMinutes = 0,
        focusDeltaLabel = "Steady",
        focusDeltaPositive = true,
        completedTasks = 0,
        previousCompletedTasks = 0,
        tasksDeltaLabel = "Steady",
        tasksDeltaPositive = true,
        hourlyFocusMinutes = List(24) { 0 },
        distributionItems = emptyList(),
        dailyGoalMinutes = 180,
        dailyGoalProgress = 0f,
        weeklyGoalRings = emptyList(),
        lifetimeFocusMinutes = 0,
        lifetimeCompletedTasks = 0,
        lifetimePomodoros = 0,
        lifetimeFocusDays = 0
    )
)

private data class InsightsControlsState(
    val topMode: InsightsTopMode = InsightsTopMode.STATISTICS,
    val statsTab: StatisticsSubTab = StatisticsSubTab.POMODORO,
    val selectedMonth: YearMonth = YearMonth.now(),
    val focusBarGranularity: ChartGranularity = ChartGranularity.DAILY,
    val breakdownGranularity: ChartGranularity = ChartGranularity.DAILY,
    val breakdownOffset: Int = 0,
    val breakdownShowTasks: Boolean = false,
    val taskBarGranularity: ChartGranularity = ChartGranularity.DAILY,
    val reportPeriod: ReportPeriod = ReportPeriod.DAILY,
    val reportOffset: Int = 0,
    val reportPrivacyMasked: Boolean = false
)

@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val sessionTelemetryRepository: SessionTelemetryRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val controls = MutableStateFlow(InsightsControlsState())
    private val zoneId: ZoneId = ZoneId.systemDefault()

    val uiState: StateFlow<InsightsUiState> = combine(
        preferencesRepository.userPreferencesFlow,
        sessionTelemetryRepository.allSessions,
        taskRepository.allTasks,
        taskRepository.allProjects,
        controls
    ) { prefs, allSessions, allTasks, allProjects, ctrl ->
        val focusSessions = allSessions.filter { it.sessionType == SessionType.FOCUS }
        buildUiState(prefs, focusSessions, allTasks, allProjects, ctrl)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InsightsUiState()
    )

    fun setTopMode(mode: InsightsTopMode) = controls.update { it.copy(topMode = mode) }

    fun setStatsTab(tab: StatisticsSubTab) = controls.update { it.copy(statsTab = tab) }

    fun shiftCalendarMonth(deltaMonths: Long) = controls.update {
        it.copy(selectedMonth = it.selectedMonth.plusMonths(deltaMonths))
    }

    fun setFocusBarGranularity(granularity: ChartGranularity) =
        controls.update { it.copy(focusBarGranularity = granularity) }

    fun setBreakdownGranularity(granularity: ChartGranularity) =
        controls.update { it.copy(breakdownGranularity = granularity, breakdownOffset = 0) }

    fun shiftBreakdownPeriod(delta: Int) =
        controls.update { it.copy(breakdownOffset = (it.breakdownOffset + delta).coerceAtMost(0)) }

    fun setBreakdownShowTasks(showTasks: Boolean) =
        controls.update { it.copy(breakdownShowTasks = showTasks) }

    fun setTaskBarGranularity(granularity: ChartGranularity) =
        controls.update { it.copy(taskBarGranularity = granularity) }

    fun setReportPeriod(period: ReportPeriod) =
        controls.update { it.copy(reportPeriod = period, reportOffset = 0) }

    fun shiftReportPeriod(delta: Int) =
        controls.update { it.copy(reportOffset = (it.reportOffset + delta).coerceAtMost(0)) }

    fun toggleReportPrivacyMask() =
        controls.update { it.copy(reportPrivacyMasked = !it.reportPrivacyMasked) }

    fun toggleStealthMode() {
        val next = !uiState.value.preferences.stealthRedactionMode
        viewModelScope.launch { preferencesRepository.setStealthRedactionMode(next) }
    }

    fun updateDailyFocusGoalMinutes(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setDailyFocusGoalMinutes(minutes) }
    }

    suspend fun saveReportPng(context: Context): Result<Uri> = withContext(Dispatchers.IO) {
        val state = uiState.value
        val masked = state.reportPrivacyMasked || state.preferences.stealthRedactionMode
        ReportPosterRenderer.saveReportPosterToMediaStore(context, state.report, masked)
    }

    suspend fun createShareReportUri(context: Context): Result<Uri> = withContext(Dispatchers.IO) {
        val state = uiState.value
        val masked = state.reportPrivacyMasked || state.preferences.stealthRedactionMode
        ReportPosterRenderer.createShareableReportUri(context, state.report, masked)
    }

    private fun buildUiState(
        prefs: UserPreferences,
        focusSessions: List<PomodoroSessionEntity>,
        allTasks: List<TaskWithDetails>,
        allProjects: List<ProjectEntity>,
        ctrl: InsightsControlsState
    ): InsightsUiState {
        val today = LocalDate.now(zoneId)
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val projectsById = allProjects.associateBy { it.id }
        val tasksById = allTasks.associateBy { it.task.id }

        // Group sessions by LocalDate
        val sessionsByDate = focusSessions.groupBy { session ->
            Instant.ofEpochMilli(session.startTimeMillis).atZone(zoneId).toLocalDate()
        }
        val focusMinutesByDate = sessionsByDate.mapValues { (_, list) ->
            (list.sumOf { it.durationSeconds.toLong() } / 60L).toInt()
        }

        // 1. Pomodoro KPIs
        val totalFocusSec = focusSessions.sumOf { it.durationSeconds.toLong() }
        val weekFocusSec = focusSessions
            .filter { s ->
                val d = Instant.ofEpochMilli(s.startTimeMillis).atZone(zoneId).toLocalDate()
                !d.isBefore(weekStart) && !d.isAfter(today)
            }
            .sumOf { it.durationSeconds.toLong() }
        val todayFocusSec = sessionsByDate[today]?.sumOf { it.durationSeconds.toLong() } ?: 0L

        // 2. Pomodoro 24-Hour Gantt Chart (last 7 days)
        val dayFmt = DateTimeFormatter.ofPattern("EEE d", Locale.getDefault())
        val ganttDays = (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val bars = sessionsByDate[d].orEmpty()
                .sortedBy { it.startTimeMillis }
                .map { s ->
                    val zoned = Instant.ofEpochMilli(s.startTimeMillis).atZone(zoneId)
                    val project = s.projectId?.let { projectsById[it] }
                    GanttSessionBar(
                        startMinuteOfDay = zoned.hour * 60 + zoned.minute,
                        durationMinutes = (s.durationSeconds / 60).coerceAtLeast(5),
                        projectName = project?.name ?: "Unassigned",
                        colorHex = project?.colorHex ?: SundialColorPalette.colorAt(0)
                    )
                }
            GanttDayRow(
                date = d,
                dayLabel = if (d == today) "Today" else d.format(dayFmt),
                blocks = bars
            )
        }

        // 3. Monthly Focus Goal Ring Calendar
        val monthlyCalendar = buildMonthlyCalendar(
            month = ctrl.selectedMonth,
            goalMinutes = prefs.dailyFocusGoalMinutes.coerceAtLeast(15),
            focusMinutesByDate = focusMinutesByDate
        )

        // 4. Focus Time Historical Bar Chart (hours)
        val focusHistory = buildFocusHistorySeries(
            granularity = ctrl.focusBarGranularity,
            focusMinutesByDate = focusMinutesByDate,
            today = today
        )

        // 5. Task KPIs
        val completedTasksList = allTasks.filter { it.task.isCompleted }
        val completedTasksByDate = completedTasksList.groupBy { tw ->
            val ts = tw.task.completedAtMillis ?: tw.task.createdAtMillis
            Instant.ofEpochMilli(ts).atZone(zoneId).toLocalDate()
        }
        val totalCompleted = completedTasksList.size
        val weekCompleted = completedTasksList.count { tw ->
            val ts = tw.task.completedAtMillis ?: tw.task.createdAtMillis
            val d = Instant.ofEpochMilli(ts).atZone(zoneId).toLocalDate()
            !d.isBefore(weekStart) && !d.isAfter(today)
        }
        val todayCompleted = completedTasksByDate[today]?.size ?: 0

        // 6. Focus Time Breakdown Card
        val (breakdownStart, breakdownEnd, breakdownLabel) = resolvePeriodWindow(
            granularity = ctrl.breakdownGranularity,
            offset = ctrl.breakdownOffset,
            today = today
        )
        val breakdownSessions = focusSessions.filter { s ->
            val d = Instant.ofEpochMilli(s.startTimeMillis).atZone(zoneId).toLocalDate()
            !d.isBefore(breakdownStart) && !d.isAfter(breakdownEnd)
        }
        val breakdownItems = computeBreakdownItems(
            sessions = breakdownSessions,
            showTasks = ctrl.breakdownShowTasks,
            projectsById = projectsById,
            tasksById = tasksById
        )

        // 7. Project Time Distribution Donut Chart (all focus sessions in breakdown window, or all-time if empty)
        val donutSource = breakdownSessions.ifEmpty { focusSessions }
        val donutProjectItems = computeBreakdownItems(
            sessions = donutSource,
            showTasks = false,
            projectsById = projectsById,
            tasksById = tasksById
        )
        val donutTotalMinutes = donutProjectItems.sumOf { it.minutes }
        val donutSlices = donutProjectItems.map { item ->
            DonutSlice(
                label = item.label,
                colorHex = item.colorHex,
                minutes = item.minutes,
                percentage = (item.shareFraction * 100f).roundToInt(),
                fraction = item.shareFraction
            )
        }

        // 8. Completed Tasks Historical Bar Chart
        val tasksHistory = buildTasksHistorySeries(
            granularity = ctrl.taskBarGranularity,
            completedTasksByDate = completedTasksByDate,
            today = today
        )

        // 9. Report Snapshot
        val report = buildReportSnapshot(
            period = ctrl.reportPeriod,
            offset = ctrl.reportOffset,
            today = today,
            dailyGoalMinutes = prefs.dailyFocusGoalMinutes.coerceAtLeast(15),
            focusSessions = focusSessions,
            focusMinutesByDate = focusMinutesByDate,
            completedTasksByDate = completedTasksByDate,
            projectsById = projectsById,
            tasksById = tasksById,
            totalCompletedAllTime = totalCompleted
        )

        return InsightsUiState(
            preferences = prefs,
            topMode = ctrl.topMode,
            statsTab = ctrl.statsTab,
            totalFocusHours = totalFocusSec / 3600f,
            weekFocusHours = weekFocusSec / 3600f,
            todayFocusHours = todayFocusSec / 3600f,
            ganttDays = ganttDays,
            monthlyCalendar = monthlyCalendar,
            focusHistory = focusHistory,
            totalCompletedTasks = totalCompleted,
            weekCompletedTasks = weekCompleted,
            todayCompletedTasks = todayCompleted,
            breakdownGranularity = ctrl.breakdownGranularity,
            breakdownDateLabel = breakdownLabel,
            breakdownShowTasks = ctrl.breakdownShowTasks,
            breakdownItems = breakdownItems,
            donutSlices = donutSlices,
            donutTotalMinutes = donutTotalMinutes,
            tasksHistory = tasksHistory,
            reportPeriod = ctrl.reportPeriod,
            reportPrivacyMasked = ctrl.reportPrivacyMasked,
            report = report
        )
    }

    private fun buildMonthlyCalendar(
        month: YearMonth,
        goalMinutes: Int,
        focusMinutesByDate: Map<LocalDate, Int>
    ): MonthlyGoalCalendarState {
        val firstDay = month.atDay(1)
        val leadingBlanks = (firstDay.dayOfWeek.value - 1).coerceIn(0, 6) // Mon = 0 .. Sun = 6
        val days = (1..month.lengthOfMonth()).map { dayNum ->
            val date = month.atDay(dayNum)
            val mins = focusMinutesByDate[date] ?: 0
            val progress = (mins.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)
            MonthlyCalendarDayCell(
                date = date,
                focusedMinutes = mins,
                progressFraction = progress,
                goalMet = mins >= goalMinutes
            )
        }
        val focusDays = days.count { it.focusedMinutes > 0 }
        val goalMetDays = days.count { it.goalMet }
        val completionRate = if (focusDays > 0) {
            ((goalMetDays.toFloat() / focusDays.toFloat()) * 100f).roundToInt()
        } else {
            0
        }
        return MonthlyGoalCalendarState(
            month = month,
            monthTitle = month.format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault())),
            goalMinutes = goalMinutes,
            focusDays = focusDays,
            goalMetDays = goalMetDays,
            completionRatePercent = completionRate,
            leadingBlankCells = leadingBlanks,
            days = days
        )
    }

    private fun buildFocusHistorySeries(
        granularity: ChartGranularity,
        focusMinutesByDate: Map<LocalDate, Int>,
        today: LocalDate
    ): HistoricalBarSeries {
        val points = when (granularity) {
            ChartGranularity.DAILY -> (6 downTo 0).map { i ->
                val d = today.minusDays(i.toLong())
                val hours = (focusMinutesByDate[d] ?: 0) / 60f
                HistoricalBarPoint(
                    label = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                    value = hours,
                    isCurrent = i == 0
                )
            }
            ChartGranularity.WEEKLY -> (5 downTo 0).map { i ->
                val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .minusWeeks(i.toLong())
                val end = start.plusDays(6)
                val mins = focusMinutesByDate.entries
                    .filter { !it.key.isBefore(start) && !it.key.isAfter(end) }
                    .sumOf { it.value }
                HistoricalBarPoint(
                    label = start.format(DateTimeFormatter.ofPattern("M/d")),
                    value = mins / 60f,
                    isCurrent = i == 0
                )
            }
            ChartGranularity.MONTHLY -> (5 downTo 0).map { i ->
                val ym = YearMonth.from(today).minusMonths(i.toLong())
                val mins = focusMinutesByDate.entries
                    .filter { YearMonth.from(it.key) == ym }
                    .sumOf { it.value }
                HistoricalBarPoint(
                    label = ym.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    value = mins / 60f,
                    isCurrent = i == 0
                )
            }
            ChartGranularity.YEARLY -> (3 downTo 0).map { i ->
                val year = today.year - i
                val mins = focusMinutesByDate.entries
                    .filter { it.key.year == year }
                    .sumOf { it.value }
                HistoricalBarPoint(
                    label = year.toString(),
                    value = mins / 60f,
                    isCurrent = i == 0
                )
            }
        }
        val highest = points.maxOfOrNull { it.value } ?: 0f
        val average = if (points.isNotEmpty()) points.map { it.value }.average().toFloat() else 0f
        return HistoricalBarSeries(
            granularity = granularity,
            points = points,
            highestValue = highest,
            averageValue = average,
            unitSuffix = "h"
        )
    }

    private fun buildTasksHistorySeries(
        granularity: ChartGranularity,
        completedTasksByDate: Map<LocalDate, List<TaskWithDetails>>,
        today: LocalDate
    ): HistoricalBarSeries {
        val points = when (granularity) {
            ChartGranularity.DAILY -> (6 downTo 0).map { i ->
                val d = today.minusDays(i.toLong())
                val count = completedTasksByDate[d]?.size?.toFloat() ?: 0f
                HistoricalBarPoint(
                    label = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                    value = count,
                    isCurrent = i == 0
                )
            }
            ChartGranularity.WEEKLY -> (5 downTo 0).map { i ->
                val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .minusWeeks(i.toLong())
                val end = start.plusDays(6)
                val count = completedTasksByDate.entries
                    .filter { !it.key.isBefore(start) && !it.key.isAfter(end) }
                    .sumOf { it.value.size }
                HistoricalBarPoint(
                    label = start.format(DateTimeFormatter.ofPattern("M/d")),
                    value = count.toFloat(),
                    isCurrent = i == 0
                )
            }
            ChartGranularity.MONTHLY -> (5 downTo 0).map { i ->
                val ym = YearMonth.from(today).minusMonths(i.toLong())
                val count = completedTasksByDate.entries
                    .filter { YearMonth.from(it.key) == ym }
                    .sumOf { it.value.size }
                HistoricalBarPoint(
                    label = ym.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    value = count.toFloat(),
                    isCurrent = i == 0
                )
            }
            ChartGranularity.YEARLY -> (3 downTo 0).map { i ->
                val year = today.year - i
                val count = completedTasksByDate.entries
                    .filter { it.key.year == year }
                    .sumOf { it.value.size }
                HistoricalBarPoint(
                    label = year.toString(),
                    value = count.toFloat(),
                    isCurrent = i == 0
                )
            }
        }
        val highest = points.maxOfOrNull { it.value } ?: 0f
        val average = if (points.isNotEmpty()) points.map { it.value }.average().toFloat() else 0f
        return HistoricalBarSeries(
            granularity = granularity,
            points = points,
            highestValue = highest,
            averageValue = average,
            unitSuffix = ""
        )
    }

    private fun resolvePeriodWindow(
        granularity: ChartGranularity,
        offset: Int,
        today: LocalDate
    ): Triple<LocalDate, LocalDate, String> {
        val dateFmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
        return when (granularity) {
            ChartGranularity.DAILY -> {
                val target = today.plusDays(offset.toLong())
                val label = when (offset) {
                    0 -> "Today"
                    -1 -> "Yesterday · ${target.format(dateFmt)}"
                    else -> target.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
                }
                Triple(target, target, label)
            }
            ChartGranularity.WEEKLY -> {
                val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .plusWeeks(offset.toLong())
                val end = start.plusDays(6)
                val label = if (offset == 0) {
                    "This Week"
                } else {
                    "${start.format(dateFmt)} – ${end.format(dateFmt)}"
                }
                Triple(start, end, label)
            }
            ChartGranularity.MONTHLY -> {
                val ym = YearMonth.from(today).plusMonths(offset.toLong())
                val label = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
                Triple(ym.atDay(1), ym.atEndOfMonth(), label)
            }
            ChartGranularity.YEARLY -> {
                val year = today.year + offset
                Triple(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31), year.toString())
            }
        }
    }

    private fun computeBreakdownItems(
        sessions: List<PomodoroSessionEntity>,
        showTasks: Boolean,
        projectsById: Map<Long, ProjectEntity>,
        tasksById: Map<Long, TaskWithDetails>
    ): List<BreakdownBarItem> {
        if (sessions.isEmpty()) return emptyList()
        val totalSeconds = sessions.sumOf { it.durationSeconds.toLong() }.coerceAtLeast(1L)

        return if (!showTasks) {
            sessions.groupBy { it.projectId }
                .entries
                .map { (projId, list) ->
                    val secs = list.sumOf { it.durationSeconds.toLong() }
                    val project = projId?.let { projectsById[it] }
                    BreakdownBarItem(
                        id = "project_${projId ?: "none"}",
                        label = project?.name ?: "Unassigned",
                        subtitle = "${list.size} sessions",
                        colorHex = project?.colorHex ?: SundialColorPalette.colorAt(19),
                        minutes = (secs / 60L).toInt().coerceAtLeast(1),
                        shareFraction = secs.toFloat() / totalSeconds.toFloat(),
                        isProject = true
                    )
                }
                .sortedByDescending { it.minutes }
        } else {
            sessions.groupBy { it.taskId }
                .entries
                .map { (taskId, list) ->
                    val secs = list.sumOf { it.durationSeconds.toLong() }
                    val taskDetails = taskId?.let { tasksById[it] }
                    val project = taskDetails?.project
                        ?: list.firstOrNull()?.projectId?.let { projectsById[it] }
                    BreakdownBarItem(
                        id = "task_${taskId ?: "unlinked"}",
                        label = taskDetails?.task?.title ?: "Unbound Focus Sprint",
                        subtitle = project?.name ?: "Inbox",
                        colorHex = project?.colorHex ?: SundialColorPalette.colorAt(0),
                        minutes = (secs / 60L).toInt().coerceAtLeast(1),
                        shareFraction = secs.toFloat() / totalSeconds.toFloat(),
                        isProject = false
                    )
                }
                .sortedByDescending { it.minutes }
        }
    }

    private fun buildReportSnapshot(
        period: ReportPeriod,
        offset: Int,
        today: LocalDate,
        dailyGoalMinutes: Int,
        focusSessions: List<PomodoroSessionEntity>,
        focusMinutesByDate: Map<LocalDate, Int>,
        completedTasksByDate: Map<LocalDate, List<TaskWithDetails>>,
        projectsById: Map<Long, ProjectEntity>,
        tasksById: Map<Long, TaskWithDetails>,
        totalCompletedAllTime: Int
    ): ReportSnapshot {
        val dateFmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
        val (start, end, prevStart, prevEnd, headline) = when (period) {
            ReportPeriod.DAILY -> {
                val target = today.plusDays(offset.toLong())
                val prev = target.minusDays(1)
                val label = when (offset) {
                    0 -> "Today · ${target.format(dateFmt)}"
                    -1 -> "Yesterday · ${target.format(dateFmt)}"
                    else -> target.format(DateTimeFormatter.ofPattern("EEE · d MMM", Locale.getDefault()))
                }
                ReportWindow(target, target, prev, prev, label)
            }
            ReportPeriod.WEEKLY -> {
                val s = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .plusWeeks(offset.toLong())
                val e = s.plusDays(6)
                val ps = s.minusWeeks(1)
                val pe = e.minusWeeks(1)
                val label = if (offset == 0) {
                    "This Week · ${s.format(dateFmt)} – ${e.format(dateFmt)}"
                } else {
                    "${s.format(dateFmt)} – ${e.format(dateFmt)}"
                }
                ReportWindow(s, e, ps, pe, label)
            }
            ReportPeriod.MONTHLY -> {
                val ym = YearMonth.from(today).plusMonths(offset.toLong())
                val prevYm = ym.minusMonths(1)
                val label = ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
                ReportWindow(ym.atDay(1), ym.atEndOfMonth(), prevYm.atDay(1), prevYm.atEndOfMonth(), label)
            }
            ReportPeriod.TOTAL -> {
                ReportWindow(
                    LocalDate.of(2000, 1, 1),
                    today.plusYears(1),
                    LocalDate.of(1999, 1, 1),
                    LocalDate.of(1999, 1, 1),
                    "All-Time Studio Archive"
                )
            }
        }

        val currentSessions = if (period == ReportPeriod.TOTAL) {
            focusSessions
        } else {
            focusSessions.filter { s ->
                val d = Instant.ofEpochMilli(s.startTimeMillis).atZone(zoneId).toLocalDate()
                !d.isBefore(start) && !d.isAfter(end)
            }
        }
        val prevSessions = if (period == ReportPeriod.TOTAL) {
            emptyList()
        } else {
            focusSessions.filter { s ->
                val d = Instant.ofEpochMilli(s.startTimeMillis).atZone(zoneId).toLocalDate()
                !d.isBefore(prevStart) && !d.isAfter(prevEnd)
            }
        }

        val focusMinutes = (currentSessions.sumOf { it.durationSeconds.toLong() } / 60L).toInt()
        val prevFocusMinutes = (prevSessions.sumOf { it.durationSeconds.toLong() } / 60L).toInt()

        val completedTasks = if (period == ReportPeriod.TOTAL) {
            totalCompletedAllTime
        } else {
            completedTasksByDate.entries
                .filter { !it.key.isBefore(start) && !it.key.isAfter(end) }
                .sumOf { it.value.size }
        }
        val prevCompletedTasks = if (period == ReportPeriod.TOTAL) {
            0
        } else {
            completedTasksByDate.entries
                .filter { !it.key.isBefore(prevStart) && !it.key.isAfter(prevEnd) }
                .sumOf { it.value.size }
        }

        val focusDelta = focusMinutes - prevFocusMinutes
        val focusDeltaLabel = when {
            period == ReportPeriod.TOTAL -> "${currentSessions.size} sessions"
            focusDelta > 0 -> "Up ${formatCompactDeltaMinutes(focusDelta)}"
            focusDelta < 0 -> "Down ${formatCompactDeltaMinutes(-focusDelta)}"
            else -> "Steady"
        }

        val taskDelta = completedTasks - prevCompletedTasks
        val tasksDeltaLabel = when {
            period == ReportPeriod.TOTAL -> "Lifetime total"
            taskDelta > 0 -> "Up $taskDelta"
            taskDelta < 0 -> "Down ${-taskDelta}"
            else -> "Steady"
        }

        // 24-hour circadian distribution
        val hourly = IntArray(24)
        currentSessions.forEach { s ->
            val hour = Instant.ofEpochMilli(s.startTimeMillis).atZone(zoneId).hour.coerceIn(0, 23)
            hourly[hour] += (s.durationSeconds / 60).coerceAtLeast(1)
        }

        // Distribution items
        val distribution = computeBreakdownItems(
            sessions = currentSessions,
            showTasks = false,
            projectsById = projectsById,
            tasksById = tasksById
        )

        // Goal progress & weekly day-by-day rings
        val weekAnchor = if (period == ReportPeriod.WEEKLY) {
            start
        } else {
            end.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        }
        val weeklyRings = (0..6).map { dayOffset ->
            val d = weekAnchor.plusDays(dayOffset.toLong())
            val mins = focusMinutesByDate[d] ?: 0
            WeeklyGoalRingItem(
                date = d,
                shortDay = d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                focusedMinutes = mins,
                progressFraction = (mins.toFloat() / dailyGoalMinutes.toFloat()).coerceIn(0f, 1f),
                goalMet = mins >= dailyGoalMinutes
            )
        }
        val dailyTargetMinutes = when (period) {
            ReportPeriod.DAILY -> dailyGoalMinutes
            ReportPeriod.WEEKLY -> dailyGoalMinutes * 7
            ReportPeriod.MONTHLY -> dailyGoalMinutes * YearMonth.from(start).lengthOfMonth()
            ReportPeriod.TOTAL -> dailyGoalMinutes * focusMinutesByDate.keys.size.coerceAtLeast(1)
        }
        val dailyGoalProgress = (focusMinutes.toFloat() / dailyTargetMinutes.coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)

        val lifetimeFocusMinutes = (focusSessions.sumOf { it.durationSeconds.toLong() } / 60L).toInt()
        val lifetimeFocusDays = focusMinutesByDate.count { it.value > 0 }

        return ReportSnapshot(
            period = period,
            periodHeadline = headline,
            focusMinutes = focusMinutes,
            previousFocusMinutes = prevFocusMinutes,
            focusDeltaLabel = focusDeltaLabel,
            focusDeltaPositive = focusDelta >= 0,
            completedTasks = completedTasks,
            previousCompletedTasks = prevCompletedTasks,
            tasksDeltaLabel = tasksDeltaLabel,
            tasksDeltaPositive = taskDelta >= 0,
            hourlyFocusMinutes = hourly.toList(),
            distributionItems = distribution,
            dailyGoalMinutes = dailyGoalMinutes,
            dailyGoalProgress = dailyGoalProgress,
            weeklyGoalRings = weeklyRings,
            lifetimeFocusMinutes = lifetimeFocusMinutes,
            lifetimeCompletedTasks = totalCompletedAllTime,
            lifetimePomodoros = focusSessions.size,
            lifetimeFocusDays = lifetimeFocusDays
        )
    }

    private fun formatCompactDeltaMinutes(mins: Int): String {
        val h = mins / 60
        val m = mins % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    private data class ReportWindow(
        val start: LocalDate,
        val end: LocalDate,
        val prevStart: LocalDate,
        val prevEnd: LocalDate,
        val headline: String
    )
}

package com.studio.sundial.data.repository

import androidx.room.withTransaction
import com.studio.sundial.data.local.PomodoroSessionEntity
import com.studio.sundial.data.local.ProjectDao
import com.studio.sundial.data.local.ProjectEntity
import com.studio.sundial.data.local.ScheduleBlockEntity
import com.studio.sundial.data.local.ScheduleDao
import com.studio.sundial.data.local.SessionDao
import com.studio.sundial.data.local.SessionType
import com.studio.sundial.data.local.SundialColorPalette
import com.studio.sundial.data.local.SundialDatabase
import com.studio.sundial.data.local.TaskDao
import com.studio.sundial.data.local.TimerMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton

data class ProjectTimeBreakdown(
    val projectId: Long?,
    val projectName: String,
    val colorHex: String,
    val totalSeconds: Long,
    val sessionCount: Int,
    val shareFraction: Float
)

data class GanttTimelineBlock(
    val sessionId: Long,
    val date: LocalDate,
    val startMinuteOfDay: Int,
    val durationMinutes: Int,
    val projectId: Long?,
    val projectName: String,
    val colorHex: String
)

data class PeakFocusDay(
    val date: LocalDate,
    val focusedMinutes: Int
)

data class TelemetrySummary(
    val totalFocusSecondsAllTime: Long = 0L,
    val todayFocusSeconds: Long = 0L,
    val todayFocusSessionCount: Int = 0,
    val weekFocusSeconds: Long = 0L,
    val monthFocusSeconds: Long = 0L,
    val yearFocusSeconds: Long = 0L,
    /** 24 hourly buckets (index 0 = 00:00..00:59 through index 23 = 23:00..23:59) in minutes. */
    val circadianHourlyMinutes: List<Int> = List(24) { 0 },
    val ganttBlocks: List<GanttTimelineBlock> = emptyList(),
    val projectBreakdowns: List<ProjectTimeBreakdown> = emptyList(),
    val peakFocusDay: PeakFocusDay? = null,
    val currentGoalStreakDays: Int = 0,
    val bestGoalStreakDays: Int = 0
)

data class DailyDualColumnSchedule(
    val date: LocalDate,
    val scheduledBlocks: List<ScheduleBlockEntity>,
    val completedSessions: List<PomodoroSessionEntity>
)

@Singleton
class SessionTelemetryRepository @Inject constructor(
    private val database: SundialDatabase,
    private val sessionDao: SessionDao,
    private val projectDao: ProjectDao,
    private val taskDao: TaskDao,
    private val botanicalRepository: BotanicalRepository
) {
    val allSessions: Flow<List<PomodoroSessionEntity>> = sessionDao.observeAll()

    val totalFocusSeconds: Flow<Long> = sessionDao.observeTotalFocusSeconds()

    suspend fun recordSession(
        taskId: Long?,
        projectId: Long?,
        startTimeMillis: Long,
        endTimeMillis: Long,
        durationSeconds: Int,
        sessionType: SessionType,
        timerMode: TimerMode
    ): Long {
        val safeDuration = durationSeconds.coerceAtLeast(1)
        val sunlightGrams = if (sessionType == SessionType.FOCUS) {
            (safeDuration / 60).coerceAtLeast(1)
        } else {
            0
        }

        val id = database.withTransaction {
            val insertedId = sessionDao.insert(
                PomodoroSessionEntity(
                    taskId = taskId,
                    projectId = projectId,
                    startTimeMillis = startTimeMillis,
                    endTimeMillis = endTimeMillis,
                    durationSeconds = safeDuration,
                    sessionType = sessionType,
                    timerMode = timerMode,
                    sunlightEarnedGrams = sunlightGrams
                )
            )
            if (sessionType == SessionType.FOCUS && taskId != null) {
                taskDao.incrementCompletedPomodoros(taskId)
            }
            insertedId
        }

        if (sessionType == SessionType.FOCUS && sunlightGrams > 0) {
            botanicalRepository.awardFocusSessionSunlight(
                durationMinutes = (safeDuration / 60).coerceAtLeast(1),
                nowMillis = endTimeMillis
            )
        }

        return id
    }

    fun observeTelemetrySummary(
        dailyGoalMinutes: Int,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Flow<TelemetrySummary> {
        return combine(
            sessionDao.observeFocusSessions(),
            projectDao.observeAll()
        ) { sessions, projects ->
            computeTelemetrySummary(
                focusSessions = sessions,
                projects = projects,
                dailyGoalMinutes = dailyGoalMinutes,
                today = today,
                zoneId = zoneId
            )
        }
    }

    internal fun computeTelemetrySummary(
        focusSessions: List<PomodoroSessionEntity>,
        projects: List<ProjectEntity>,
        dailyGoalMinutes: Int,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TelemetrySummary {
        if (focusSessions.isEmpty()) return TelemetrySummary()

        val projectsById = projects.associateBy { it.id }
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val monthStart = today.withDayOfMonth(1)
        val yearStart = today.withDayOfYear(1)

        var totalAll = 0L
        var todaySec = 0L
        var todayCount = 0
        var weekSec = 0L
        var monthSec = 0L
        var yearSec = 0L

        val hourlySeconds = LongArray(24)
        val secondsByDay = mutableMapOf<LocalDate, Long>()
        val secondsByProject = mutableMapOf<Long?, Pair<Long, Int>>()
        val ganttBlocks = mutableListOf<GanttTimelineBlock>()

        focusSessions.forEach { session ->
            val dur = session.durationSeconds.toLong().coerceAtLeast(0L)
            totalAll += dur

            val zonedStart = Instant.ofEpochMilli(session.startTimeMillis).atZone(zoneId)
            val date = zonedStart.toLocalDate()
            val hour = zonedStart.hour.coerceIn(0, 23)
            hourlySeconds[hour] += dur

            secondsByDay[date] = (secondsByDay[date] ?: 0L) + dur

            if (date == today) {
                todaySec += dur
                todayCount++
            }
            if (!date.isBefore(weekStart) && !date.isAfter(today)) {
                weekSec += dur
            }
            if (!date.isBefore(monthStart) && !date.isAfter(today)) {
                monthSec += dur
            }
            if (!date.isBefore(yearStart) && !date.isAfter(today)) {
                yearSec += dur
            }

            val prev = secondsByProject[session.projectId] ?: (0L to 0)
            secondsByProject[session.projectId] = (prev.first + dur) to (prev.second + 1)

            val project = session.projectId?.let { projectsById[it] }
            ganttBlocks.add(
                GanttTimelineBlock(
                    sessionId = session.id,
                    date = date,
                    startMinuteOfDay = zonedStart.hour * 60 + zonedStart.minute,
                    durationMinutes = (session.durationSeconds / 60).coerceAtLeast(1),
                    projectId = session.projectId,
                    projectName = project?.name ?: "Unassigned",
                    colorHex = project?.colorHex ?: SundialColorPalette.colorAt(19)
                )
            )
        }

        val breakdowns = secondsByProject.entries
            .sortedByDescending { it.value.first }
            .map { (projId, stats) ->
                val project = projId?.let { projectsById[it] }
                ProjectTimeBreakdown(
                    projectId = projId,
                    projectName = project?.name ?: "Unassigned",
                    colorHex = project?.colorHex ?: SundialColorPalette.colorAt(19),
                    totalSeconds = stats.first,
                    sessionCount = stats.second,
                    shareFraction = if (totalAll > 0L) stats.first.toFloat() / totalAll.toFloat() else 0f
                )
            }

        val peakEntry = secondsByDay.maxByOrNull { it.value }
        val peakFocusDay = peakEntry?.let {
            PeakFocusDay(date = it.key, focusedMinutes = (it.value / 60L).toInt())
        }

        val goalSeconds = dailyGoalMinutes.coerceAtLeast(1) * 60L
        val goalDates = secondsByDay.filterValues { it >= goalSeconds }.keys.sorted()

        var bestStreak = 0
        var run = 0
        var prevDate: LocalDate? = null
        goalDates.forEach { d ->
            run = if (prevDate != null && prevDate!!.plusDays(1) == d) run + 1 else 1
            if (run > bestStreak) bestStreak = run
            prevDate = d
        }

        var currentStreak = 0
        var cursor = if (today in goalDates) today else today.minusDays(1)
        val goalSet = goalDates.toHashSet()
        while (cursor in goalSet) {
            currentStreak++
            cursor = cursor.minusDays(1)
        }

        return TelemetrySummary(
            totalFocusSecondsAllTime = totalAll,
            todayFocusSeconds = todaySec,
            todayFocusSessionCount = todayCount,
            weekFocusSeconds = weekSec,
            monthFocusSeconds = monthSec,
            yearFocusSeconds = yearSec,
            circadianHourlyMinutes = hourlySeconds.map { (it / 60L).toInt() },
            ganttBlocks = ganttBlocks.sortedWith(compareBy({ it.date }, { it.startMinuteOfDay })),
            projectBreakdowns = breakdowns,
            peakFocusDay = peakFocusDay,
            currentGoalStreakDays = currentStreak,
            bestGoalStreakDays = bestStreak
        )
    }
}

@Singleton
class ScheduleRepository @Inject constructor(
    private val scheduleDao: ScheduleDao,
    private val sessionDao: SessionDao
) {
    fun observeDualColumnDay(
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Flow<DailyDualColumnSchedule> {
        val startMillis = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMillis = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return combine(
            scheduleDao.observeByDate(date),
            sessionDao.observeInRange(startMillis, endMillis)
        ) { blocks, sessions ->
            DailyDualColumnSchedule(
                date = date,
                scheduledBlocks = blocks,
                completedSessions = sessions.filter { it.sessionType == SessionType.FOCUS }
            )
        }
    }

    fun observeBlocksInRange(fromDate: LocalDate, toDate: LocalDate): Flow<List<ScheduleBlockEntity>> =
        scheduleDao.observeInDateRange(fromDate, toDate)

    suspend fun scheduleBlock(
        taskId: Long,
        date: LocalDate,
        startMinuteOfDay: Int,
        durationMinutes: Int
    ): Long = scheduleDao.upsert(
        ScheduleBlockEntity(
            taskId = taskId,
            date = date,
            startMinuteOfDay = startMinuteOfDay.coerceIn(0, 1439),
            durationMinutes = durationMinutes.coerceIn(5, 480)
        )
    )

    suspend fun removeBlock(blockId: Long) = scheduleDao.deleteById(blockId)
}

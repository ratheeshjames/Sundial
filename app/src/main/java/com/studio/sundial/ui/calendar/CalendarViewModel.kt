package com.studio.sundial.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.data.preferences.UserPreferences
import com.studio.sundial.data.preferences.UserPreferencesRepository
import com.studio.sundial.data.repository.DailyDualColumnSchedule
import com.studio.sundial.data.repository.ScheduleRepository
import com.studio.sundial.data.repository.TaskRepository
import com.studio.sundial.domain.portability.DataPortabilityManager
import com.studio.sundial.service.FocusTimerEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

enum class CalendarDrawerFilter(val label: String) {
    TODAY("Today"),
    TOMORROW("Tomorrow"),
    PLANNED("Planned"),
    ALL("All Active")
}

data class CalendarUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val isMonthExpanded: Boolean = false,
    val isUnscheduledDrawerOpen: Boolean = false,
    val drawerFilter: CalendarDrawerFilter = CalendarDrawerFilter.TODAY,
    val schedule: DailyDualColumnSchedule = DailyDualColumnSchedule(LocalDate.now(), emptyList(), emptyList()),
    val datesWithBlocksInMonth: Set<LocalDate> = emptySet(),
    val allTasksById: Map<Long, TaskWithDetails> = emptyMap(),
    val unscheduledDrawerTasks: List<TaskWithDetails> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val taskRepository: TaskRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val portabilityManager: DataPortabilityManager,
    private val timerEngine: FocusTimerEngine
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    private val _isMonthExpanded = MutableStateFlow(false)
    private val _isDrawerOpen = MutableStateFlow(false)
    private val _drawerFilter = MutableStateFlow(CalendarDrawerFilter.TODAY)

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    private val dailyScheduleFlow = _selectedDate.flatMapLatest { date ->
        scheduleRepository.observeDualColumnDay(date)
    }

    private val monthBlockDatesFlow = _selectedDate
        .map { YearMonth.from(it) }
        .flatMapLatest { ym ->
            scheduleRepository.observeBlocksInRange(ym.atDay(1), ym.atEndOfMonth())
                .map { blocks -> blocks.map { it.date }.toSet() }
        }

    private val headerControlsFlow = combine(
        _selectedDate,
        _isMonthExpanded,
        _isDrawerOpen,
        _drawerFilter
    ) { date, expanded, drawerOpen, filter ->
        HeaderControls(date, expanded, drawerOpen, filter)
    }

    val uiState: StateFlow<CalendarUiState> = combine(
        headerControlsFlow,
        dailyScheduleFlow,
        monthBlockDatesFlow,
        taskRepository.allTasks
    ) { controls, schedule, monthDates, allTasks ->
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val scheduledTaskIds = schedule.scheduledBlocks.map { it.taskId }.toSet()
        val unscheduled = allTasks.filter { item ->
            val t = item.task
            if (t.isCompleted || t.id in scheduledTaskIds) return@filter false
            when (controls.drawerFilter) {
                CalendarDrawerFilter.TODAY -> t.dueDate == null || !t.dueDate.isAfter(today)
                CalendarDrawerFilter.TOMORROW -> t.dueDate == tomorrow
                CalendarDrawerFilter.PLANNED -> t.dueDate != null
                CalendarDrawerFilter.ALL -> true
            }
        }
        CalendarUiState(
            selectedDate = controls.selectedDate,
            isMonthExpanded = controls.isMonthExpanded,
            isUnscheduledDrawerOpen = controls.isDrawerOpen,
            drawerFilter = controls.drawerFilter,
            schedule = schedule,
            datesWithBlocksInMonth = monthDates,
            allTasksById = allTasks.associateBy { it.task.id },
            unscheduledDrawerTasks = unscheduled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CalendarUiState()
    )

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun shiftMonth(monthsDelta: Long) {
        _selectedDate.update { it.plusMonths(monthsDelta) }
    }

    fun toggleMonthExpanded() {
        _isMonthExpanded.update { !it }
    }

    fun toggleUnscheduledDrawer() {
        _isDrawerOpen.update { !it }
    }

    fun setUnscheduledDrawerOpen(open: Boolean) {
        _isDrawerOpen.value = open
    }

    fun setDrawerFilter(filter: CalendarDrawerFilter) {
        _drawerFilter.value = filter
    }

    fun scheduleTaskBlock(
        taskId: Long,
        startMinuteOfDay: Int,
        durationMinutes: Int? = null
    ) {
        val date = _selectedDate.value
        val task = uiState.value.allTasksById[taskId]?.task
        val pomoMin = preferences.value.pomodoroMinutes.coerceAtLeast(15)
        val computedDuration = durationMinutes ?: ((task?.estimatedPomodoros ?: 1) * pomoMin).coerceIn(25, 180)

        viewModelScope.launch {
            scheduleRepository.scheduleBlock(
                taskId = taskId,
                date = date,
                startMinuteOfDay = startMinuteOfDay,
                durationMinutes = computedDuration
            )
        }
    }

    fun removeBlock(blockId: Long) {
        viewModelScope.launch {
            scheduleRepository.removeBlock(blockId)
        }
    }

    fun startFocusForTask(taskWithDetails: TaskWithDetails) {
        timerEngine.bindTask(taskWithDetails)
    }

    suspend fun exportCalendarIcs(): String = portabilityManager.exportCalendarIcs()

    private data class HeaderControls(
        val selectedDate: LocalDate,
        val isMonthExpanded: Boolean,
        val isDrawerOpen: Boolean,
        val drawerFilter: CalendarDrawerFilter
    )
}

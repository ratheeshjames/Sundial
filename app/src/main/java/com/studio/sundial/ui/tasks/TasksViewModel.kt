package com.studio.sundial.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.sundial.data.local.FolderEntity
import com.studio.sundial.data.local.ProjectEntity
import com.studio.sundial.data.local.RecurrenceRule
import com.studio.sundial.data.local.SubtaskEntity
import com.studio.sundial.data.local.TagEntity
import com.studio.sundial.data.local.TaskPriority
import com.studio.sundial.data.local.TaskSortOrder
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.data.preferences.UserPreferences
import com.studio.sundial.data.preferences.UserPreferencesRepository
import com.studio.sundial.data.repository.TaskRepository
import com.studio.sundial.domain.parser.NaturalLanguageTaskParser
import com.studio.sundial.domain.parser.ParsedTaskInput
import com.studio.sundial.service.FocusTimerEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

sealed interface TaskListScope {
    val label: String

    data object Today : TaskListScope {
        override val label: String = "Today"
    }

    data object Tomorrow : TaskListScope {
        override val label: String = "Tomorrow"
    }

    data object Planned : TaskListScope {
        override val label: String = "Planned"
    }

    data object Someday : TaskListScope {
        override val label: String = "Someday"
    }

    data object AllTasks : TaskListScope {
        override val label: String = "All Tasks"
    }

    data class ByProject(val projectId: Long, val projectName: String) : TaskListScope {
        override val label: String = projectName
    }

    data class ByTag(val tagId: Long, val tagName: String) : TaskListScope {
        override val label: String = "#$tagName"
    }
}

enum class TaskQuickFilter(val label: String) {
    OVERDUE("Overdue"),
    HIGH_PRIORITY("High Priority"),
    UNESTIMATED("Unestimated"),
    RECURRING("Recurring"),
    HAS_NOTES("Has Notes")
}

data class TaskKpiMetrics(
    val estimatedMinutes: Int = 0,
    val incompleteCount: Int = 0,
    val spentMinutes: Int = 0,
    val completedCount: Int = 0
)

data class TaskGroupSection(
    val key: String,
    val title: String,
    val accentHex: String? = null,
    val rolledUpMinutes: Int,
    val tasks: List<TaskWithDetails>
)

data class SmartListCounts(
    val today: Int = 0,
    val tomorrow: Int = 0,
    val planned: Int = 0,
    val someday: Int = 0,
    val all: Int = 0
)

data class TasksUiState(
    val scope: TaskListScope = TaskListScope.AllTasks,
    val searchQuery: String = "",
    val activeFilters: Set<TaskQuickFilter> = emptySet(),
    val sortOrder: TaskSortOrder = TaskSortOrder.MANUAL,
    val kpi: TaskKpiMetrics = TaskKpiMetrics(),
    val groupedIncomplete: List<TaskGroupSection> = emptyList(),
    val completedTasks: List<TaskWithDetails> = emptyList(),
    val folders: List<FolderEntity> = emptyList(),
    val projects: List<ProjectEntity> = emptyList(),
    val tags: List<TagEntity> = emptyList(),
    val smartListCounts: SmartListCounts = SmartListCounts(),
    val isSelectionMode: Boolean = false,
    val selectedTaskIds: Set<Long> = emptySet(),
    val showCompletedSection: Boolean = false
)

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val parser: NaturalLanguageTaskParser,
    private val timerEngine: FocusTimerEngine
) : ViewModel() {

    private val _scope = MutableStateFlow<TaskListScope>(TaskListScope.AllTasks)
    private val _searchQuery = MutableStateFlow("")
    private val _activeFilters = MutableStateFlow<Set<TaskQuickFilter>>(emptySet())
    private val _isSelectionMode = MutableStateFlow(false)
    private val _selectedTaskIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _showCompleted = MutableStateFlow(false)

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    private val filterControlsFlow = combine(
        _scope,
        _searchQuery,
        _activeFilters,
        _isSelectionMode,
        _selectedTaskIds
    ) { scope, query, filters, selMode, selIds ->
        FilterControls(scope, query, filters, selMode, selIds)
    }

    private val organizationFlow = combine(
        taskRepository.folders,
        taskRepository.activeProjects,
        taskRepository.tags,
        taskRepository.allTasks
    ) { folders, projects, tags, allTasks ->
        OrganizationSnapshot(folders, projects, tags, allTasks)
    }

    val uiState: StateFlow<TasksUiState> = combine(
        filterControlsFlow,
        organizationFlow,
        preferences,
        _showCompleted
    ) { controls, org, prefs, showCompleted ->
        buildUiState(controls, org, prefs, showCompleted)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState()
    )

    fun parsePreview(rawInput: String): ParsedTaskInput = parser.parse(rawInput)

    fun selectScope(scope: TaskListScope) {
        _scope.value = scope
        exitSelectionMode()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleQuickFilter(filter: TaskQuickFilter) {
        _activeFilters.update { set ->
            if (filter in set) set - filter else set + filter
        }
    }

    fun clearFilters() {
        _activeFilters.value = emptySet()
        _searchQuery.value = ""
    }

    fun setSortOrder(order: TaskSortOrder) {
        viewModelScope.launch { preferencesRepository.setTaskSortOrder(order) }
    }

    fun toggleShowCompleted() {
        _showCompleted.update { !it }
    }

    fun toggleStealthMode() {
        val next = !preferences.value.stealthRedactionMode
        viewModelScope.launch { preferencesRepository.setStealthRedactionMode(next) }
    }

    fun enterSelectionMode(initialTaskId: Long? = null) {
        _isSelectionMode.value = true
        if (initialTaskId != null) {
            _selectedTaskIds.update { it + initialTaskId }
        }
    }

    fun exitSelectionMode() {
        _isSelectionMode.value = false
        _selectedTaskIds.value = emptySet()
    }

    fun toggleTaskSelection(taskId: Long) {
        _selectedTaskIds.update { ids ->
            if (taskId in ids) ids - taskId else ids + taskId
        }
    }

    fun addInlineTask(
        rawInput: String,
        estimatedPomodoros: Int,
        priority: TaskPriority,
        dueDate: LocalDate?,
        projectId: Long?,
        tagIds: Set<Long>
    ) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return
        val currentScope = _scope.value
        val resolvedProjectId = projectId ?: (currentScope as? TaskListScope.ByProject)?.projectId
        val resolvedDueDate = dueDate ?: when (currentScope) {
            TaskListScope.Today -> LocalDate.now()
            TaskListScope.Tomorrow -> LocalDate.now().plusDays(1)
            else -> null
        }
        val resolvedTags = buildSet {
            addAll(tagIds)
            if (currentScope is TaskListScope.ByTag) add(currentScope.tagId)
        }
        viewModelScope.launch {
            taskRepository.quickCaptureTask(
                rawInput = trimmed,
                projectIdOrNull = resolvedProjectId,
                explicitPomodoros = estimatedPomodoros,
                explicitPriority = priority,
                explicitDueDate = resolvedDueDate,
                explicitTagIds = resolvedTags,
                isSomeday = currentScope is TaskListScope.Someday
            )
        }
    }

    fun toggleTaskCompleted(taskWithDetails: TaskWithDetails) {
        viewModelScope.launch {
            taskRepository.toggleTaskCompleted(taskWithDetails.task)
        }
    }

    fun undoTaskCompletion(taskId: Long, wasCompleted: Boolean) {
        viewModelScope.launch {
            taskRepository.setTaskCompleted(taskId, wasCompleted)
        }
    }

    fun scheduleTaskToday(taskWithDetails: TaskWithDetails) {
        viewModelScope.launch {
            taskRepository.upsertTask(
                taskWithDetails.task.copy(dueDate = LocalDate.now(), isSomeday = false)
            )
        }
    }

    fun cycleTaskPriority(taskWithDetails: TaskWithDetails) {
        val next = when (taskWithDetails.task.priority) {
            TaskPriority.NONE -> TaskPriority.LOW
            TaskPriority.LOW -> TaskPriority.MEDIUM
            TaskPriority.MEDIUM -> TaskPriority.HIGH
            TaskPriority.HIGH -> TaskPriority.NONE
        }
        viewModelScope.launch {
            taskRepository.upsertTask(taskWithDetails.task.copy(priority = next))
        }
    }

    fun deleteTask(taskWithDetails: TaskWithDetails) {
        viewModelScope.launch {
            taskRepository.deleteTask(taskWithDetails.task.id)
        }
    }

    fun restoreDeletedTask(snapshot: TaskWithDetails) {
        viewModelScope.launch {
            taskRepository.restoreTaskWithDetails(snapshot)
        }
    }

    fun toggleSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch {
            taskRepository.toggleSubtask(subtask)
        }
    }

    fun startFocusOnTask(taskWithDetails: TaskWithDetails, subtaskTitle: String? = null) {
        val bound = if (!subtaskTitle.isNullOrBlank()) {
            taskWithDetails.copy(
                task = taskWithDetails.task.copy(title = "${taskWithDetails.task.title} · $subtaskTitle")
            )
        } else {
            taskWithDetails
        }
        timerEngine.bindTask(bound)
    }

    fun createFolder(name: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch { taskRepository.createFolder(name, colorHex) }
    }

    fun toggleFolderExpanded(folder: FolderEntity) {
        viewModelScope.launch { taskRepository.toggleFolderExpanded(folder.id, !folder.isExpanded) }
    }

    fun createProject(name: String, colorHex: String, folderId: Long? = null) {
        if (name.isBlank()) return
        viewModelScope.launch { taskRepository.createProject(name, colorHex, folderId) }
    }

    fun createTag(name: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch { taskRepository.getOrCreateTag(name, colorHex) }
    }

    // Batch actions
    fun batchAddTag(tagId: Long) {
        val ids = _selectedTaskIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            taskRepository.batchAddTag(ids, tagId)
            exitSelectionMode()
        }
    }

    fun batchRemoveTag(tagId: Long) {
        val ids = _selectedTaskIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            taskRepository.batchRemoveTag(ids, tagId)
            exitSelectionMode()
        }
    }

    fun batchShiftDueDates(daysDelta: Long) {
        val ids = _selectedTaskIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            taskRepository.batchShiftDueDates(ids, daysDelta)
            exitSelectionMode()
        }
    }

    fun batchSetEstimatedPomodoros(count: Int) {
        val ids = _selectedTaskIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            taskRepository.batchUpdateEstimatedPomodoros(ids, count)
            exitSelectionMode()
        }
    }

    fun batchMoveProject(projectId: Long?) {
        val ids = _selectedTaskIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            taskRepository.batchReassignProject(ids, projectId)
            exitSelectionMode()
        }
    }

    fun batchDeleteSelected() {
        val ids = _selectedTaskIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            taskRepository.batchDelete(ids)
            exitSelectionMode()
        }
    }

    private fun buildUiState(
        controls: FilterControls,
        org: OrganizationSnapshot,
        prefs: UserPreferences,
        showCompleted: Boolean
    ): TasksUiState {
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val pomoMin = prefs.pomodoroMinutes.coerceAtLeast(1)

        val incompleteAll = org.allTasks.filter { !it.task.isCompleted }
        val counts = SmartListCounts(
            today = incompleteAll.count { !it.task.isSomeday && it.task.dueDate != null && !it.task.dueDate.isAfter(today) },
            tomorrow = incompleteAll.count { it.task.dueDate == tomorrow },
            planned = incompleteAll.count { it.task.dueDate != null && !it.task.dueDate.isBefore(today) },
            someday = incompleteAll.count { it.task.isSomeday },
            all = incompleteAll.size
        )

        val scoped = org.allTasks.filter { item ->
            val t = item.task
            when (val s = controls.scope) {
                TaskListScope.Today -> !t.isSomeday && t.dueDate != null && !t.dueDate.isAfter(today)
                TaskListScope.Tomorrow -> t.dueDate == tomorrow
                TaskListScope.Planned -> t.dueDate != null && !t.dueDate.isBefore(today)
                TaskListScope.Someday -> t.isSomeday
                TaskListScope.AllTasks -> true
                is TaskListScope.ByProject -> t.projectId == s.projectId
                is TaskListScope.ByTag -> item.tags.any { it.id == s.tagId }
            }
        }

        val query = controls.searchQuery.trim().lowercase()
        val filtered = scoped.filter { item ->
            val t = item.task
            val matchesQuery = query.isEmpty() ||
                t.title.lowercase().contains(query) ||
                t.note.lowercase().contains(query) ||
                (item.project?.name?.lowercase()?.contains(query) == true) ||
                item.tags.any { "#${it.name}".lowercase().contains(query) || it.name.lowercase().contains(query) } ||
                item.subtasks.any { it.title.lowercase().contains(query) }

            val matchesQuickFilters = controls.activeFilters.all { f ->
                when (f) {
                    TaskQuickFilter.OVERDUE -> !t.isCompleted && t.dueDate != null && t.dueDate.isBefore(today)
                    TaskQuickFilter.HIGH_PRIORITY -> t.priority == TaskPriority.HIGH
                    TaskQuickFilter.UNESTIMATED -> t.estimatedPomodoros <= 1 && t.completedPomodoros == 0
                    TaskQuickFilter.RECURRING -> t.recurrenceRule != RecurrenceRule.NONE
                    TaskQuickFilter.HAS_NOTES -> t.note.isNotBlank()
                }
            }
            matchesQuery && matchesQuickFilters
        }

        val incomplete = sortTasks(filtered.filter { !it.task.isCompleted }, prefs.taskSortOrder)
        val completed = filtered.filter { it.task.isCompleted }
            .sortedByDescending { it.task.completedAtMillis ?: it.task.createdAtMillis }

        val kpi = TaskKpiMetrics(
            estimatedMinutes = incomplete.sumOf {
                (it.task.estimatedPomodoros - it.task.completedPomodoros).coerceAtLeast(0) * pomoMin
            },
            incompleteCount = incomplete.size,
            spentMinutes = filtered.sumOf { it.task.completedPomodoros * pomoMin },
            completedCount = completed.size
        )

        val grouped = if (controls.scope is TaskListScope.Planned) {
            incomplete.groupBy { it.task.dueDate?.toString() ?: "Unscheduled" }
                .map { (dateKey, list) ->
                    val rolledMinutes = list.sumOf { it.task.estimatedPomodoros * pomoMin }
                    val label = when (dateKey) {
                        today.toString() -> "Today"
                        tomorrow.toString() -> "Tomorrow"
                        else -> dateKey
                    }
                    TaskGroupSection(
                        key = "date_$dateKey",
                        title = label,
                        rolledUpMinutes = rolledMinutes,
                        tasks = list
                    )
                }
        } else {
            incomplete.groupBy { it.project?.id ?: -1L }
                .map { (projId, list) ->
                    val proj = list.firstOrNull()?.project
                    val rolledMinutes = list.sumOf { it.task.estimatedPomodoros * pomoMin }
                    TaskGroupSection(
                        key = "proj_$projId",
                        title = proj?.name ?: "Inbox",
                        accentHex = proj?.colorHex,
                        rolledUpMinutes = rolledMinutes,
                        tasks = list
                    )
                }
        }

        return TasksUiState(
            scope = controls.scope,
            searchQuery = controls.searchQuery,
            activeFilters = controls.activeFilters,
            sortOrder = prefs.taskSortOrder,
            kpi = kpi,
            groupedIncomplete = grouped,
            completedTasks = completed,
            folders = org.folders,
            projects = org.projects,
            tags = org.tags,
            smartListCounts = counts,
            isSelectionMode = controls.isSelectionMode,
            selectedTaskIds = controls.selectedTaskIds,
            showCompletedSection = showCompleted
        )
    }

    private fun sortTasks(list: List<TaskWithDetails>, order: TaskSortOrder): List<TaskWithDetails> = when (order) {
        TaskSortOrder.MANUAL -> list.sortedWith(compareBy({ it.task.sortOrder }, { -it.task.createdAtMillis }))
        TaskSortOrder.DUE_DATE -> list.sortedWith(compareBy(nullsLast()) { it.task.dueDate })
        TaskSortOrder.PRIORITY -> list.sortedByDescending { it.task.priority.level }
        TaskSortOrder.ESTIMATED_TIME -> list.sortedByDescending { it.task.estimatedPomodoros }
        TaskSortOrder.ALPHABETICAL -> list.sortedBy { it.task.title.lowercase() }
    }

    private data class FilterControls(
        val scope: TaskListScope,
        val searchQuery: String,
        val activeFilters: Set<TaskQuickFilter>,
        val isSelectionMode: Boolean,
        val selectedTaskIds: Set<Long>
    )

    private data class OrganizationSnapshot(
        val folders: List<FolderEntity>,
        val projects: List<ProjectEntity>,
        val tags: List<TagEntity>,
        val allTasks: List<TaskWithDetails>
    )
}

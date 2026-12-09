package com.studio.sundial.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.sundial.data.local.ProjectEntity
import com.studio.sundial.data.local.RecurrenceRule
import com.studio.sundial.data.local.SubtaskEntity
import com.studio.sundial.data.local.TagEntity
import com.studio.sundial.data.local.TaskPriority
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.data.preferences.UserPreferences
import com.studio.sundial.data.preferences.UserPreferencesRepository
import com.studio.sundial.data.repository.TaskRepository
import com.studio.sundial.service.FocusTimerEngine
import com.studio.sundial.service.TaskReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TaskDetailViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: TaskReminderScheduler,
    private val timerEngine: FocusTimerEngine
) : ViewModel() {

    private val taskIdFlow = MutableStateFlow<Long?>(null)

    val taskWithDetails: StateFlow<TaskWithDetails?> = taskIdFlow
        .filterNotNull()
        .flatMapLatest { id -> taskRepository.observeTask(id) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val projects: StateFlow<List<ProjectEntity>> = taskRepository.activeProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val tags: StateFlow<List<TagEntity>> = taskRepository.tags
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserPreferences()
        )

    fun loadTask(taskId: Long) {
        if (taskIdFlow.value != taskId) {
            taskIdFlow.value = taskId
        }
    }

    fun updateTitle(title: String) {
        val current = taskWithDetails.value?.task ?: return
        val clean = title.trim()
        if (clean.isEmpty() || clean == current.title) return
        viewModelScope.launch {
            taskRepository.upsertTask(current.copy(title = clean))
        }
    }

    fun updateNote(note: String) {
        val current = taskWithDetails.value?.task ?: return
        if (note == current.note) return
        viewModelScope.launch {
            taskRepository.upsertTask(current.copy(note = note))
        }
    }

    fun toggleCompleted() {
        val current = taskWithDetails.value?.task ?: return
        viewModelScope.launch {
            taskRepository.toggleTaskCompleted(current)
        }
    }

    fun setPriority(priority: TaskPriority) {
        val current = taskWithDetails.value?.task ?: return
        viewModelScope.launch {
            taskRepository.upsertTask(current.copy(priority = priority))
        }
    }

    fun setEstimatedPomodoros(count: Int) {
        val current = taskWithDetails.value?.task ?: return
        val clamped = count.coerceIn(1, 20)
        viewModelScope.launch {
            taskRepository.upsertTask(current.copy(estimatedPomodoros = clamped))
        }
    }

    fun setDueDate(dueDate: LocalDate?) {
        val current = taskWithDetails.value?.task ?: return
        viewModelScope.launch {
            taskRepository.upsertTask(
                current.copy(
                    dueDate = dueDate,
                    isSomeday = if (dueDate != null) false else current.isSomeday
                )
            )
        }
    }

    fun setProject(projectId: Long?) {
        val current = taskWithDetails.value?.task ?: return
        viewModelScope.launch {
            taskRepository.upsertTask(current.copy(projectId = projectId))
        }
    }

    fun toggleTag(tagId: Long) {
        val details = taskWithDetails.value ?: return
        val hasTag = details.tags.any { it.id == tagId }
        viewModelScope.launch {
            if (hasTag) {
                taskRepository.detachTag(details.task.id, tagId)
            } else {
                taskRepository.attachTag(details.task.id, tagId)
            }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        val current = taskWithDetails.value?.task ?: return
        val targetDate = current.dueDate ?: LocalDate.now()
        var targetMillis = targetDate
            .atTime(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        if (targetMillis <= System.currentTimeMillis()) {
            targetMillis = targetDate.plusDays(1)
                .atTime(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)))
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }
        viewModelScope.launch {
            taskRepository.upsertTask(current.copy(reminderTimeMillis = targetMillis))
            reminderScheduler.scheduleReminder(current.id, current.title, targetMillis)
        }
    }

    fun clearReminder() {
        val current = taskWithDetails.value?.task ?: return
        viewModelScope.launch {
            taskRepository.upsertTask(current.copy(reminderTimeMillis = null))
            reminderScheduler.cancelReminder(current.id)
        }
    }

    fun setRecurrence(rule: RecurrenceRule, interval: Int = 1, daysMask: Int = 0) {
        val current = taskWithDetails.value?.task ?: return
        viewModelScope.launch {
            taskRepository.upsertTask(
                current.copy(
                    recurrenceRule = rule,
                    recurrenceInterval = interval.coerceIn(1, 30),
                    recurrenceDaysMask = daysMask
                )
            )
        }
    }

    fun addSubtask(title: String) {
        val currentId = taskWithDetails.value?.task?.id ?: return
        if (title.isBlank()) return
        viewModelScope.launch {
            taskRepository.addSubtask(currentId, title)
        }
    }

    fun toggleSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch {
            taskRepository.toggleSubtask(subtask)
        }
    }

    fun deleteSubtask(subtask: SubtaskEntity) {
        viewModelScope.launch {
            taskRepository.deleteSubtask(subtask)
        }
    }

    fun startFocusOnTask(subtaskTitle: String? = null) {
        val details = taskWithDetails.value ?: return
        val bound = if (!subtaskTitle.isNullOrBlank()) {
            details.copy(task = details.task.copy(title = "${details.task.title} · $subtaskTitle"))
        } else {
            details
        }
        timerEngine.bindTask(bound)
    }

    fun deleteTask(): TaskWithDetails? {
        val snapshot = taskWithDetails.value ?: return null
        viewModelScope.launch {
            reminderScheduler.cancelReminder(snapshot.task.id)
            taskRepository.deleteTask(snapshot.task.id)
        }
        return snapshot
    }

    fun restoreDeletedTask(snapshot: TaskWithDetails) {
        viewModelScope.launch {
            taskRepository.restoreTaskWithDetails(snapshot)
            snapshot.task.reminderTimeMillis?.let { millis ->
                reminderScheduler.scheduleReminder(snapshot.task.id, snapshot.task.title, millis)
            }
        }
    }
}

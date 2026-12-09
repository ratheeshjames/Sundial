package com.studio.sundial.data.repository

import androidx.room.withTransaction
import com.studio.sundial.data.local.FolderDao
import com.studio.sundial.data.local.FolderEntity
import com.studio.sundial.data.local.ProjectDao
import com.studio.sundial.data.local.ProjectEntity
import com.studio.sundial.data.local.SubtaskDao
import com.studio.sundial.data.local.SubtaskEntity
import com.studio.sundial.data.local.SundialColorPalette
import com.studio.sundial.data.local.SundialDatabase
import com.studio.sundial.data.local.TagDao
import com.studio.sundial.data.local.TagEntity
import com.studio.sundial.data.local.TaskDao
import com.studio.sundial.data.local.TaskEntity
import com.studio.sundial.data.local.TaskPriority
import com.studio.sundial.data.local.TaskTagCrossRef
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.domain.parser.NaturalLanguageTaskParser
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    private val database: SundialDatabase,
    private val folderDao: FolderDao,
    private val projectDao: ProjectDao,
    private val tagDao: TagDao,
    private val taskDao: TaskDao,
    private val subtaskDao: SubtaskDao,
    private val parser: NaturalLanguageTaskParser,
    private val botanicalRepository: BotanicalRepository
) {
    val folders: Flow<List<FolderEntity>> = folderDao.observeAll()
    val activeProjects: Flow<List<ProjectEntity>> = projectDao.observeActive()
    val allProjects: Flow<List<ProjectEntity>> = projectDao.observeAll()
    val tags: Flow<List<TagEntity>> = tagDao.observeAll()
    val allTasks: Flow<List<TaskWithDetails>> = taskDao.observeAllTasksWithDetails()

    fun observeTask(taskId: Long): Flow<TaskWithDetails?> = taskDao.observeTaskWithDetails(taskId)

    fun observeToday(today: LocalDate = LocalDate.now()): Flow<List<TaskWithDetails>> =
        taskDao.observeTodayTasks(today)

    fun observeTomorrow(today: LocalDate = LocalDate.now()): Flow<List<TaskWithDetails>> =
        taskDao.observeTomorrowTasks(today.plusDays(1))

    fun observePlanned(today: LocalDate = LocalDate.now()): Flow<List<TaskWithDetails>> =
        taskDao.observePlannedTasks(today)

    fun observeSomeday(): Flow<List<TaskWithDetails>> = taskDao.observeSomedayTasks()

    fun observeByProject(projectId: Long): Flow<List<TaskWithDetails>> =
        taskDao.observeTasksByProject(projectId)

    fun observeByTag(tagId: Long): Flow<List<TaskWithDetails>> =
        taskDao.observeTasksByTag(tagId)

    fun searchTasks(query: String): Flow<List<TaskWithDetails>> = taskDao.searchTasks(query)

    /**
     * Parses natural-language input (!high, #tag, ~3, tomorrow 9am), auto-creates/links tags,
     * and persists the structured TaskEntity atomically.
     */
    suspend fun quickCaptureTask(
        rawInput: String,
        projectNameOrNull: String? = null,
        projectIdOrNull: Long? = null,
        explicitPomodoros: Int? = null,
        explicitPriority: TaskPriority? = null,
        explicitDueDate: LocalDate? = null,
        explicitTagIds: Set<Long> = emptySet(),
        note: String = "",
        isSomeday: Boolean = false
    ): Long {
        val parsed = parser.parse(rawInput)
        if (parsed.title.isBlank()) return -1L

        return database.withTransaction {
            val resolvedProjectId = projectIdOrNull ?: projectNameOrNull
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { name ->
                    projectDao.getByName(name)?.id ?: projectDao.upsert(
                        ProjectEntity(
                            name = name,
                            colorHex = SundialColorPalette.colorAt(name.hashCode())
                        )
                    )
                }

            val resolvedPriority = if (parsed.priority != TaskPriority.NONE) {
                parsed.priority
            } else {
                explicitPriority ?: TaskPriority.NONE
            }
            val resolvedDueDate = parsed.dueDate ?: explicitDueDate
            val resolvedPomodoros = (parsed.estimatedPomodoros ?: explicitPomodoros ?: 1).coerceIn(1, 20)

            val taskId = taskDao.upsert(
                TaskEntity(
                    title = parsed.title,
                    note = note.trim(),
                    projectId = resolvedProjectId,
                    priority = resolvedPriority,
                    estimatedPomodoros = resolvedPomodoros,
                    dueDate = resolvedDueDate,
                    reminderTimeMillis = parsed.reminderTimeMillis,
                    isSomeday = isSomeday && resolvedDueDate == null
                )
            )

            parsed.tags.forEach { tagName ->
                val tagId = getOrCreateTagInternal(tagName)
                if (tagId > 0L) {
                    taskDao.insertTaskTagCrossRef(TaskTagCrossRef(taskId = taskId, tagId = tagId))
                }
            }
            explicitTagIds.forEach { tagId ->
                taskDao.insertTaskTagCrossRef(TaskTagCrossRef(taskId = taskId, tagId = tagId))
            }

            taskId
        }
    }

    suspend fun upsertTask(task: TaskEntity, tagNames: List<String>? = null): Long {
        return database.withTransaction {
            val id = taskDao.upsert(task)
            tagNames?.forEach { name ->
                val tagId = getOrCreateTagInternal(name)
                if (tagId > 0L) {
                    taskDao.insertTaskTagCrossRef(TaskTagCrossRef(taskId = id, tagId = tagId))
                }
            }
            id
        }
    }

    suspend fun deleteTask(taskId: Long) {
        taskDao.batchDelete(listOf(taskId))
    }

    suspend fun restoreTaskWithDetails(snapshot: TaskWithDetails) {
        database.withTransaction {
            val restoredId = taskDao.upsert(snapshot.task)
            if (snapshot.subtasks.isNotEmpty()) {
                subtaskDao.upsertAll(snapshot.subtasks.map { it.copy(taskId = restoredId) })
            }
            if (snapshot.tags.isNotEmpty()) {
                taskDao.insertTaskTagCrossRefs(
                    snapshot.tags.map { TaskTagCrossRef(taskId = restoredId, tagId = it.id) }
                )
            }
        }
    }

    suspend fun attachTag(taskId: Long, tagId: Long) {
        taskDao.insertTaskTagCrossRef(TaskTagCrossRef(taskId = taskId, tagId = tagId))
    }

    suspend fun detachTag(taskId: Long, tagId: Long) {
        taskDao.deleteTaskTagCrossRef(taskId, tagId)
    }

    suspend fun toggleTaskCompleted(task: TaskEntity) {
        val nextCompleted = !task.isCompleted
        val completedAt = if (nextCompleted) System.currentTimeMillis() else null
        taskDao.setCompleted(task.id, nextCompleted, completedAt)
        if (nextCompleted) {
            botanicalRepository.awardTaskCompletionSunlight()
        }
    }

    suspend fun setTaskCompleted(taskId: Long, completed: Boolean) {
        val completedAt = if (completed) System.currentTimeMillis() else null
        taskDao.setCompleted(taskId, completed, completedAt)
    }

    suspend fun addSubtask(taskId: Long, title: String): Long {
        val clean = title.trim()
        if (clean.isEmpty()) return -1L
        return subtaskDao.upsert(SubtaskEntity(taskId = taskId, title = clean))
    }

    suspend fun toggleSubtask(subtask: SubtaskEntity) {
        subtaskDao.setCompleted(subtask.id, !subtask.isCompleted)
    }

    suspend fun deleteSubtask(subtask: SubtaskEntity) {
        subtaskDao.delete(subtask)
    }

    suspend fun createFolder(name: String, colorHex: String): Long =
        folderDao.upsert(FolderEntity(name = name.trim(), colorHex = colorHex))

    suspend fun toggleFolderExpanded(folderId: Long, expanded: Boolean) =
        folderDao.setExpanded(folderId, expanded)

    suspend fun createProject(name: String, colorHex: String, folderId: Long? = null): Long =
        projectDao.upsert(ProjectEntity(name = name.trim(), colorHex = colorHex, folderId = folderId))

    suspend fun getOrCreateTag(name: String, colorHex: String? = null): Long =
        database.withTransaction { getOrCreateTagInternal(name, colorHex) }

    // Transaction-safe batch operations
    suspend fun batchAddTag(taskIds: List<Long>, tagId: Long) {
        taskDao.batchAddTag(taskIds, tagId)
    }

    suspend fun batchRemoveTag(taskIds: List<Long>, tagId: Long) {
        if (taskIds.isEmpty()) return
        taskDao.removeTagFromTasks(taskIds, tagId)
    }

    suspend fun batchShiftDueDates(taskIds: List<Long>, daysDelta: Long) {
        taskDao.batchShiftDueDates(taskIds, daysDelta, LocalDate.now())
    }

    suspend fun batchSetDueDate(taskIds: List<Long>, dueDate: LocalDate?) {
        if (taskIds.isEmpty()) return
        taskDao.batchSetDueDate(taskIds, dueDate)
    }

    suspend fun batchUpdateEstimatedPomodoros(taskIds: List<Long>, estimatedPomodoros: Int) {
        if (taskIds.isEmpty()) return
        taskDao.batchUpdateEstimatedPomodoros(taskIds, estimatedPomodoros.coerceIn(1, 20))
    }

    suspend fun batchReassignProject(taskIds: List<Long>, projectId: Long?) {
        if (taskIds.isEmpty()) return
        taskDao.batchReassignProject(taskIds, projectId)
    }

    suspend fun batchSetCompleted(taskIds: List<Long>, completed: Boolean) {
        if (taskIds.isEmpty()) return
        val completedAt = if (completed) System.currentTimeMillis() else null
        database.withTransaction {
            taskDao.batchSetCompleted(taskIds, completed, completedAt)
        }
        if (completed) {
            botanicalRepository.creditSunlightDirectly(
                grams = taskIds.size * BotanicalRepository.TASK_COMPLETE_GRAMS,
                activityLabel = "Completed ${taskIds.size} tasks"
            )
        }
    }

    suspend fun batchDelete(taskIds: List<Long>) {
        if (taskIds.isEmpty()) return
        taskDao.batchDelete(taskIds)
    }

    private suspend fun getOrCreateTagInternal(name: String, colorHex: String? = null): Long {
        val clean = name.trim()
        val existing = tagDao.getByName(clean)
        if (existing != null) return existing.id
        val inserted = tagDao.insertIgnore(
            TagEntity(
                name = clean,
                colorHex = colorHex ?: SundialColorPalette.colorAt(clean.hashCode())
            )
        )
        return if (inserted > 0L) inserted else tagDao.getByName(clean)?.id ?: -1L
    }
}

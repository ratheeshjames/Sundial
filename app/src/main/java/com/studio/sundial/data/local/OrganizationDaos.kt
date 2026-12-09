package com.studio.sundial.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllSnapshot(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: FolderEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(folders: List<FolderEntity>)

    @Query("UPDATE folders SET isExpanded = :expanded WHERE id = :folderId")
    suspend fun setExpanded(folderId: Long, expanded: Boolean)

    @Delete
    suspend fun delete(folder: FolderEntity)

    @Query("DELETE FROM folders")
    suspend fun deleteAll()
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE isArchived = 0 ORDER BY sortOrder ASC, name ASC")
    fun observeActive(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllSnapshot(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :projectId LIMIT 1")
    suspend fun getById(projectId: Long): ProjectEntity?

    @Query("SELECT * FROM projects WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getByName(name: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(projects: List<ProjectEntity>)

    @Query("UPDATE projects SET isArchived = :archived WHERE id = :projectId")
    suspend fun setArchived(projectId: Long, archived: Boolean)

    @Delete
    suspend fun delete(project: ProjectEntity)

    @Query("DELETE FROM projects")
    suspend fun deleteAll()
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY name ASC")
    suspend fun getAllSnapshot(): List<TagEntity>

    @Query("SELECT * FROM tags WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getByName(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tags: List<TagEntity>)

    @Delete
    suspend fun delete(tag: TagEntity)

    @Query("DELETE FROM tags")
    suspend fun deleteAll()
}

@Dao
interface SubtaskDao {
    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY sortOrder ASC, id ASC")
    fun observeByTaskId(taskId: Long): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks ORDER BY taskId ASC, sortOrder ASC")
    suspend fun getAllSnapshot(): List<SubtaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subtask: SubtaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(subtasks: List<SubtaskEntity>)

    @Query("UPDATE subtasks SET isCompleted = :completed WHERE id = :subtaskId")
    suspend fun setCompleted(subtaskId: Long, completed: Boolean)

    @Delete
    suspend fun delete(subtask: SubtaskEntity)

    @Query("DELETE FROM subtasks")
    suspend fun deleteAll()
}

@Dao
interface TaskDao {
    @Transaction
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, sortOrder ASC, createdAtMillis DESC")
    fun observeAllTasksWithDetails(): Flow<List<TaskWithDetails>>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    fun observeTaskWithDetails(taskId: Long): Flow<TaskWithDetails?>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE isCompleted = 0 AND isSomeday = 0 AND dueDate IS NOT NULL AND dueDate <= :today
        ORDER BY dueDate ASC, sortOrder ASC, createdAtMillis DESC
        """
    )
    fun observeTodayTasks(today: LocalDate): Flow<List<TaskWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE isCompleted = 0 AND dueDate = :tomorrow
        ORDER BY sortOrder ASC, createdAtMillis DESC
        """
    )
    fun observeTomorrowTasks(tomorrow: LocalDate): Flow<List<TaskWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE isCompleted = 0 AND dueDate IS NOT NULL AND dueDate >= :fromDate
        ORDER BY dueDate ASC, sortOrder ASC
        """
    )
    fun observePlannedTasks(fromDate: LocalDate): Flow<List<TaskWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE isCompleted = 0 AND isSomeday = 1
        ORDER BY sortOrder ASC, createdAtMillis DESC
        """
    )
    fun observeSomedayTasks(): Flow<List<TaskWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE projectId = :projectId
        ORDER BY isCompleted ASC, sortOrder ASC, createdAtMillis DESC
        """
    )
    fun observeTasksByProject(projectId: Long): Flow<List<TaskWithDetails>>

    @Transaction
    @Query(
        """
        SELECT tasks.* FROM tasks
        INNER JOIN task_tag_cross_ref ON tasks.id = task_tag_cross_ref.taskId
        WHERE task_tag_cross_ref.tagId = :tagId
        ORDER BY tasks.isCompleted ASC, tasks.sortOrder ASC, tasks.createdAtMillis DESC
        """
    )
    fun observeTasksByTag(tagId: Long): Flow<List<TaskWithDetails>>

    @Transaction
    @Query(
        """
        SELECT * FROM tasks
        WHERE title LIKE '%' || :query || '%' OR note LIKE '%' || :query || '%'
        ORDER BY isCompleted ASC, sortOrder ASC, createdAtMillis DESC
        """
    )
    fun searchTasks(query: String): Flow<List<TaskWithDetails>>

    @Query("SELECT * FROM tasks ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getById(taskId: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE id IN (:taskIds)")
    suspend fun getByIds(taskIds: List<Long>): List<TaskEntity>

    @Query("SELECT * FROM task_tag_cross_ref")
    suspend fun getAllCrossRefsSnapshot(): List<TaskTagCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Update
    suspend fun updateAll(tasks: List<TaskEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTaskTagCrossRef(crossRef: TaskTagCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTaskTagCrossRefs(crossRefs: List<TaskTagCrossRef>)

    @Query("DELETE FROM task_tag_cross_ref WHERE taskId = :taskId AND tagId = :tagId")
    suspend fun deleteTaskTagCrossRef(taskId: Long, tagId: Long)

    @Query("DELETE FROM task_tag_cross_ref WHERE taskId IN (:taskIds) AND tagId = :tagId")
    suspend fun removeTagFromTasks(taskIds: List<Long>, tagId: Long)

    @Query("DELETE FROM task_tag_cross_ref")
    suspend fun deleteAllCrossRefs()

    @Query("UPDATE tasks SET isCompleted = :completed, completedAtMillis = :completedAtMillis WHERE id = :taskId")
    suspend fun setCompleted(taskId: Long, completed: Boolean, completedAtMillis: Long?)

    @Query("UPDATE tasks SET completedPomodoros = completedPomodoros + 1 WHERE id = :taskId")
    suspend fun incrementCompletedPomodoros(taskId: Long)

    @Query("UPDATE tasks SET isCompleted = :completed, completedAtMillis = :completedAtMillis WHERE id IN (:taskIds)")
    suspend fun batchSetCompleted(taskIds: List<Long>, completed: Boolean, completedAtMillis: Long?)

    @Query("UPDATE tasks SET projectId = :projectId WHERE id IN (:taskIds)")
    suspend fun batchReassignProject(taskIds: List<Long>, projectId: Long?)

    @Query("UPDATE tasks SET estimatedPomodoros = :estimatedPomodoros WHERE id IN (:taskIds)")
    suspend fun batchUpdateEstimatedPomodoros(taskIds: List<Long>, estimatedPomodoros: Int)

    @Query("UPDATE tasks SET dueDate = :dueDate, isSomeday = 0 WHERE id IN (:taskIds)")
    suspend fun batchSetDueDate(taskIds: List<Long>, dueDate: LocalDate?)

    @Query("DELETE FROM tasks WHERE id IN (:taskIds)")
    suspend fun batchDelete(taskIds: List<Long>)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()

    @Transaction
    suspend fun batchAddTag(taskIds: List<Long>, tagId: Long) {
        if (taskIds.isEmpty()) return
        insertTaskTagCrossRefs(taskIds.map { TaskTagCrossRef(taskId = it, tagId = tagId) })
    }

    @Transaction
    suspend fun batchShiftDueDates(taskIds: List<Long>, daysDelta: Long, fallbackBaseDate: LocalDate) {
        if (taskIds.isEmpty()) return
        val existing = getByIds(taskIds)
        val updated = existing.map { task ->
            val base = task.dueDate ?: fallbackBaseDate
            task.copy(dueDate = base.plusDays(daysDelta), isSomeday = false)
        }
        updateAll(updated)
    }
}

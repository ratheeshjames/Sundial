package com.studio.sundial.domain.portability

import androidx.room.withTransaction
import com.studio.sundial.data.local.BotanicalLogEntity
import com.studio.sundial.data.local.BotanicalStateEntity
import com.studio.sundial.data.local.FocusGroupEntity
import com.studio.sundial.data.local.FolderEntity
import com.studio.sundial.data.local.PomodoroSessionEntity
import com.studio.sundial.data.local.ProjectEntity
import com.studio.sundial.data.local.RecurrenceRule
import com.studio.sundial.data.local.ScheduleBlockEntity
import com.studio.sundial.data.local.SessionType
import com.studio.sundial.data.local.SubtaskEntity
import com.studio.sundial.data.local.SundialDatabase
import com.studio.sundial.data.local.SunlightOrbEntity
import com.studio.sundial.data.local.TagEntity
import com.studio.sundial.data.local.TaskEntity
import com.studio.sundial.data.local.TaskPriority
import com.studio.sundial.data.local.TaskTagCrossRef
import com.studio.sundial.data.local.TimerMode
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class SundialBackupSnapshot(
    val schemaVersion: Int = 2,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val folders: List<FolderBackupDto> = emptyList(),
    val projects: List<ProjectBackupDto> = emptyList(),
    val tags: List<TagBackupDto> = emptyList(),
    val tasks: List<TaskBackupDto> = emptyList(),
    val subtasks: List<SubtaskBackupDto> = emptyList(),
    val taskTagCrossRefs: List<TaskTagCrossRefDto> = emptyList(),
    val sessions: List<SessionBackupDto> = emptyList(),
    val scheduleBlocks: List<ScheduleBlockBackupDto> = emptyList(),
    val botanicalState: BotanicalStateBackupDto? = null,
    val sunlightOrbs: List<SunlightOrbBackupDto> = emptyList(),
    val botanicalLogs: List<BotanicalLogBackupDto> = emptyList(),
    val focusGroups: List<FocusGroupBackupDto> = emptyList()
)

@Serializable
data class FolderBackupDto(
    val id: Long,
    val name: String,
    val colorHex: String,
    val sortOrder: Int,
    val isExpanded: Boolean
)

@Serializable
data class ProjectBackupDto(
    val id: Long,
    val folderId: Long?,
    val name: String,
    val colorHex: String,
    val isArchived: Boolean,
    val sortOrder: Int
)

@Serializable
data class TagBackupDto(
    val id: Long,
    val name: String,
    val colorHex: String
)

@Serializable
data class TaskBackupDto(
    val id: Long,
    val title: String,
    val note: String,
    val projectId: Long?,
    val priority: String,
    val estimatedPomodoros: Int,
    val completedPomodoros: Int,
    val dueDateIso: String?,
    val reminderTimeMillis: Long?,
    val recurrenceRule: String,
    val recurrenceInterval: Int,
    val recurrenceDaysMask: Int,
    val isCompleted: Boolean,
    val completedAtMillis: Long?,
    val isSomeday: Boolean,
    val sortOrder: Int,
    val createdAtMillis: Long
)

@Serializable
data class SubtaskBackupDto(
    val id: Long,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean,
    val sortOrder: Int
)

@Serializable
data class TaskTagCrossRefDto(
    val taskId: Long,
    val tagId: Long
)

@Serializable
data class SessionBackupDto(
    val id: Long,
    val taskId: Long?,
    val projectId: Long?,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Int,
    val sessionType: String,
    val timerMode: String,
    val sunlightEarnedGrams: Int
)

@Serializable
data class ScheduleBlockBackupDto(
    val id: Long,
    val taskId: Long,
    val dateIso: String,
    val startMinuteOfDay: Int,
    val durationMinutes: Int
)

@Serializable
data class BotanicalStateBackupDto(
    val level: Int,
    val currentSunlightGrams: Int,
    val nextLevelThresholdGrams: Int,
    val activeSpeciesId: String,
    val loginStreakDays: Int,
    val lastLoginDateIso: String?
)

@Serializable
data class SunlightOrbBackupDto(
    val id: Long,
    val grams: Int,
    val sourceLabel: String,
    val expiresAtMillis: Long,
    val isHarvested: Boolean
)

@Serializable
data class BotanicalLogBackupDto(
    val id: Long,
    val activityLabel: String,
    val gramsDelta: Int,
    val timestampMillis: Long
)

@Serializable
data class FocusGroupBackupDto(
    val id: Long,
    val name: String,
    val tagline: String,
    val memberCount: Int,
    val totalFocusHours: Int,
    val isJoined: Boolean,
    val avatarSeedColor: String
)

data class ImportSummary(
    val foldersCount: Int,
    val projectsCount: Int,
    val tasksCount: Int,
    val sessionsCount: Int,
    val scheduleBlocksCount: Int
)

@Singleton
class DataPortabilityManager @Inject constructor(
    private val database: SundialDatabase,
    private val json: Json
) {
    private val icsUtcFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

    suspend fun exportJsonSnapshot(): String {
        val snapshot = SundialBackupSnapshot(
            exportedAtMillis = System.currentTimeMillis(),
            folders = database.folderDao().getAllSnapshot().map {
                FolderBackupDto(it.id, it.name, it.colorHex, it.sortOrder, it.isExpanded)
            },
            projects = database.projectDao().getAllSnapshot().map {
                ProjectBackupDto(it.id, it.folderId, it.name, it.colorHex, it.isArchived, it.sortOrder)
            },
            tags = database.tagDao().getAllSnapshot().map {
                TagBackupDto(it.id, it.name, it.colorHex)
            },
            tasks = database.taskDao().getAllSnapshot().map {
                TaskBackupDto(
                    id = it.id,
                    title = it.title,
                    note = it.note,
                    projectId = it.projectId,
                    priority = it.priority.name,
                    estimatedPomodoros = it.estimatedPomodoros,
                    completedPomodoros = it.completedPomodoros,
                    dueDateIso = it.dueDate?.toString(),
                    reminderTimeMillis = it.reminderTimeMillis,
                    recurrenceRule = it.recurrenceRule.name,
                    recurrenceInterval = it.recurrenceInterval,
                    recurrenceDaysMask = it.recurrenceDaysMask,
                    isCompleted = it.isCompleted,
                    completedAtMillis = it.completedAtMillis,
                    isSomeday = it.isSomeday,
                    sortOrder = it.sortOrder,
                    createdAtMillis = it.createdAtMillis
                )
            },
            subtasks = database.subtaskDao().getAllSnapshot().map {
                SubtaskBackupDto(it.id, it.taskId, it.title, it.isCompleted, it.sortOrder)
            },
            taskTagCrossRefs = database.taskDao().getAllCrossRefsSnapshot().map {
                TaskTagCrossRefDto(it.taskId, it.tagId)
            },
            sessions = database.sessionDao().getAllSnapshot().map {
                SessionBackupDto(
                    id = it.id,
                    taskId = it.taskId,
                    projectId = it.projectId,
                    startTimeMillis = it.startTimeMillis,
                    endTimeMillis = it.endTimeMillis,
                    durationSeconds = it.durationSeconds,
                    sessionType = it.sessionType.name,
                    timerMode = it.timerMode.name,
                    sunlightEarnedGrams = it.sunlightEarnedGrams
                )
            },
            scheduleBlocks = database.scheduleDao().getAllSnapshot().map {
                ScheduleBlockBackupDto(it.id, it.taskId, it.date.toString(), it.startMinuteOfDay, it.durationMinutes)
            },
            botanicalState = database.botanicalDao().getStateSnapshot()?.let {
                BotanicalStateBackupDto(
                    level = it.level,
                    currentSunlightGrams = it.currentSunlightGrams,
                    nextLevelThresholdGrams = it.nextLevelThresholdGrams,
                    activeSpeciesId = it.activeSpeciesId,
                    loginStreakDays = it.loginStreakDays,
                    lastLoginDateIso = it.lastLoginDate?.toString()
                )
            },
            sunlightOrbs = database.botanicalDao().getAllOrbsSnapshot().map {
                SunlightOrbBackupDto(it.id, it.grams, it.sourceLabel, it.expiresAtMillis, it.isHarvested)
            },
            botanicalLogs = database.botanicalDao().getAllLogsSnapshot().map {
                BotanicalLogBackupDto(it.id, it.activityLabel, it.gramsDelta, it.timestampMillis)
            },
            focusGroups = database.groupDao().getAllSnapshot().map {
                FocusGroupBackupDto(
                    id = it.id,
                    name = it.name,
                    tagline = it.tagline,
                    memberCount = it.memberCount,
                    totalFocusHours = it.totalFocusHours,
                    isJoined = it.isJoined,
                    avatarSeedColor = it.avatarSeedColor
                )
            }
        )
        return json.encodeToString(snapshot)
    }

    suspend fun importJsonSnapshot(rawJson: String): ImportSummary {
        val snapshot = json.decodeFromString<SundialBackupSnapshot>(rawJson)
        database.withTransaction {
            // Clear child tables first to satisfy foreign key constraints cleanly
            database.scheduleDao().deleteAll()
            database.sessionDao().deleteAll()
            database.taskDao().deleteAllCrossRefs()
            database.subtaskDao().deleteAll()
            database.taskDao().deleteAll()
            database.tagDao().deleteAll()
            database.projectDao().deleteAll()
            database.folderDao().deleteAll()
            database.botanicalDao().deleteAllOrbs()
            database.botanicalDao().deleteAllLogs()
            database.groupDao().deleteAll()

            // Restore parent-to-child order
            database.folderDao().upsertAll(
                snapshot.folders.map {
                    FolderEntity(it.id, it.name, it.colorHex, it.sortOrder, it.isExpanded)
                }
            )
            database.projectDao().upsertAll(
                snapshot.projects.map {
                    ProjectEntity(it.id, it.folderId, it.name, it.colorHex, it.isArchived, it.sortOrder)
                }
            )
            database.tagDao().upsertAll(
                snapshot.tags.map { TagEntity(it.id, it.name, it.colorHex) }
            )
            database.taskDao().upsertAll(
                snapshot.tasks.map {
                    TaskEntity(
                        id = it.id,
                        title = it.title,
                        note = it.note,
                        projectId = it.projectId,
                        priority = runCatching { TaskPriority.valueOf(it.priority) }.getOrDefault(TaskPriority.NONE),
                        estimatedPomodoros = it.estimatedPomodoros,
                        completedPomodoros = it.completedPomodoros,
                        dueDate = it.dueDateIso?.let { iso -> LocalDate.parse(iso) },
                        reminderTimeMillis = it.reminderTimeMillis,
                        recurrenceRule = runCatching { RecurrenceRule.valueOf(it.recurrenceRule) }
                            .getOrDefault(RecurrenceRule.NONE),
                        recurrenceInterval = it.recurrenceInterval,
                        recurrenceDaysMask = it.recurrenceDaysMask,
                        isCompleted = it.isCompleted,
                        completedAtMillis = it.completedAtMillis,
                        isSomeday = it.isSomeday,
                        sortOrder = it.sortOrder,
                        createdAtMillis = it.createdAtMillis
                    )
                }
            )
            database.subtaskDao().upsertAll(
                snapshot.subtasks.map {
                    SubtaskEntity(it.id, it.taskId, it.title, it.isCompleted, it.sortOrder)
                }
            )
            database.taskDao().insertTaskTagCrossRefs(
                snapshot.taskTagCrossRefs.map { TaskTagCrossRef(it.taskId, it.tagId) }
            )
            database.sessionDao().upsertAll(
                snapshot.sessions.map {
                    PomodoroSessionEntity(
                        id = it.id,
                        taskId = it.taskId,
                        projectId = it.projectId,
                        startTimeMillis = it.startTimeMillis,
                        endTimeMillis = it.endTimeMillis,
                        durationSeconds = it.durationSeconds,
                        sessionType = runCatching { SessionType.valueOf(it.sessionType) }
                            .getOrDefault(SessionType.FOCUS),
                        timerMode = runCatching { TimerMode.valueOf(it.timerMode) }
                            .getOrDefault(TimerMode.COUNTDOWN),
                        sunlightEarnedGrams = it.sunlightEarnedGrams
                    )
                }
            )
            database.scheduleDao().upsertAll(
                snapshot.scheduleBlocks.map {
                    ScheduleBlockEntity(
                        id = it.id,
                        taskId = it.taskId,
                        date = LocalDate.parse(it.dateIso),
                        startMinuteOfDay = it.startMinuteOfDay,
                        durationMinutes = it.durationMinutes
                    )
                }
            )
            snapshot.botanicalState?.let { b ->
                database.botanicalDao().upsertState(
                    BotanicalStateEntity(
                        id = BotanicalStateEntity.SINGLETON_ID,
                        level = b.level,
                        currentSunlightGrams = b.currentSunlightGrams,
                        nextLevelThresholdGrams = b.nextLevelThresholdGrams,
                        activeSpeciesId = b.activeSpeciesId,
                        loginStreakDays = b.loginStreakDays,
                        lastLoginDate = b.lastLoginDateIso?.let { iso -> LocalDate.parse(iso) }
                    )
                )
            }
            database.botanicalDao().upsertAllOrbs(
                snapshot.sunlightOrbs.map {
                    SunlightOrbEntity(it.id, it.grams, it.sourceLabel, it.expiresAtMillis, it.isHarvested)
                }
            )
            database.botanicalDao().upsertAllLogs(
                snapshot.botanicalLogs.map {
                    BotanicalLogEntity(it.id, it.activityLabel, it.gramsDelta, it.timestampMillis)
                }
            )
            database.groupDao().upsertAll(
                snapshot.focusGroups.map {
                    FocusGroupEntity(
                        id = it.id,
                        name = it.name,
                        tagline = it.tagline,
                        memberCount = it.memberCount,
                        totalFocusHours = it.totalFocusHours,
                        isJoined = it.isJoined,
                        avatarSeedColor = it.avatarSeedColor
                    )
                }
            )
        }

        return ImportSummary(
            foldersCount = snapshot.folders.size,
            projectsCount = snapshot.projects.size,
            tasksCount = snapshot.tasks.size,
            sessionsCount = snapshot.sessions.size,
            scheduleBlocksCount = snapshot.scheduleBlocks.size
        )
    }

    suspend fun exportTelemetryCsv(zoneId: ZoneId = ZoneId.systemDefault()): String {
        val sessions = database.sessionDao().getAllSnapshot()
        val tasksById = database.taskDao().getAllSnapshot().associateBy { it.id }
        val projectsById = database.projectDao().getAllSnapshot().associateBy { it.id }
        return buildTelemetryCsv(sessions, tasksById, projectsById, zoneId)
    }

    suspend fun exportCalendarIcs(zoneId: ZoneId = ZoneId.systemDefault()): String {
        val blocks = database.scheduleDao().getAllSnapshot()
        val tasks = database.taskDao().getAllSnapshot()
        return buildCalendarIcs(blocks, tasks, zoneId)
    }

    internal fun buildTelemetryCsv(
        sessions: List<PomodoroSessionEntity>,
        tasksById: Map<Long, TaskEntity>,
        projectsById: Map<Long, ProjectEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder()
        sb.appendLine("session_id,date,start_iso,end_iso,duration_seconds,session_type,timer_mode,project_name,task_title,sunlight_grams")
        sessions.forEach { s ->
            val startInstant = Instant.ofEpochMilli(s.startTimeMillis)
            val endInstant = Instant.ofEpochMilli(s.endTimeMillis)
            val localDate = startInstant.atZone(zoneId).toLocalDate()
            val projectName = s.projectId?.let { projectsById[it]?.name }.orEmpty()
            val taskTitle = s.taskId?.let { tasksById[it]?.title }.orEmpty()
            sb.append(s.id).append(',')
                .append(localDate).append(',')
                .append(csvEscape(startInstant.toString())).append(',')
                .append(csvEscape(endInstant.toString())).append(',')
                .append(s.durationSeconds).append(',')
                .append(s.sessionType.name).append(',')
                .append(s.timerMode.name).append(',')
                .append(csvEscape(projectName)).append(',')
                .append(csvEscape(taskTitle)).append(',')
                .append(s.sunlightEarnedGrams)
                .append('\n')
        }
        return sb.toString()
    }

    internal fun buildCalendarIcs(
        blocks: List<ScheduleBlockEntity>,
        tasks: List<TaskEntity>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowInstant: Instant = Instant.now()
    ): String {
        val tasksById = tasks.associateBy { it.id }
        val dtStamp = icsUtcFormatter.format(nowInstant)
        val sb = StringBuilder()
        sb.append("BEGIN:VCALENDAR\r\n")
        sb.append("VERSION:2.0\r\n")
        sb.append("PRODID:-//Sundial Studio//Offline Planner//EN\r\n")
        sb.append("CALSCALE:GREGORIAN\r\n")

        blocks.forEach { block ->
            val task = tasksById[block.taskId]
            val startTime = LocalTime.of(
                (block.startMinuteOfDay / 60).coerceIn(0, 23),
                (block.startMinuteOfDay % 60).coerceIn(0, 59)
            )
            val startInstant = block.date.atTime(startTime).atZone(zoneId).toInstant()
            val endInstant = startInstant.plusSeconds(block.durationMinutes.coerceAtLeast(1) * 60L)
            sb.append("BEGIN:VEVENT\r\n")
            sb.append("UID:sundial-block-${block.id}@com.studio.sundial\r\n")
            sb.append("DTSTAMP:$dtStamp\r\n")
            sb.append("DTSTART:${icsUtcFormatter.format(startInstant)}\r\n")
            sb.append("DTEND:${icsUtcFormatter.format(endInstant)}\r\n")
            sb.append("SUMMARY:${icsEscape(task?.title ?: "Sundial Focus Block")}\r\n")
            if (!task?.note.isNullOrBlank()) {
                sb.append("DESCRIPTION:${icsEscape(task!!.note)}\r\n")
            }
            sb.append("END:VEVENT\r\n")
        }

        val scheduledTaskIds = blocks.map { it.taskId }.toSet()
        tasks.filter { it.dueDate != null && it.id !in scheduledTaskIds }.forEach { task ->
            val due = task.dueDate!!
            val dateTag = due.format(DateTimeFormatter.BASIC_ISO_DATE)
            val nextDateTag = due.plusDays(1).format(DateTimeFormatter.BASIC_ISO_DATE)
            sb.append("BEGIN:VEVENT\r\n")
            sb.append("UID:sundial-task-${task.id}@com.studio.sundial\r\n")
            sb.append("DTSTAMP:$dtStamp\r\n")
            sb.append("DTSTART;VALUE=DATE:$dateTag\r\n")
            sb.append("DTEND;VALUE=DATE:$nextDateTag\r\n")
            sb.append("SUMMARY:${icsEscape(task.title)}\r\n")
            if (task.note.isNotBlank()) {
                sb.append("DESCRIPTION:${icsEscape(task.note)}\r\n")
            }
            sb.append("END:VEVENT\r\n")
        }

        sb.append("END:VCALENDAR\r\n")
        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        return if (raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')) {
            "\"${raw.replace("\"", "\"\"")}\""
        } else {
            raw
        }
    }

    private fun icsEscape(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")
}

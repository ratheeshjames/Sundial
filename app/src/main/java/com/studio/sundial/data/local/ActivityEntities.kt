package com.studio.sundial.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(
    tableName = "pomodoro_sessions",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["taskId"]),
        Index(value = ["projectId"]),
        Index(value = ["startTimeMillis"]),
        Index(value = ["sessionType"])
    ]
)
data class PomodoroSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long? = null,
    val projectId: Long? = null,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Int,
    val sessionType: SessionType = SessionType.FOCUS,
    val timerMode: TimerMode = TimerMode.COUNTDOWN,
    val sunlightEarnedGrams: Int = 0
)

@Entity(
    tableName = "schedule_blocks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["taskId"]),
        Index(value = ["date"])
    ]
)
data class ScheduleBlockEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val date: LocalDate,
    val startMinuteOfDay: Int,
    val durationMinutes: Int
)

@Entity(tableName = "botanical_state")
data class BotanicalStateEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val level: Int = 1,
    val currentSunlightGrams: Int = 0,
    val nextLevelThresholdGrams: Int = INITIAL_THRESHOLD_GRAMS,
    val activeSpeciesId: String = "olive_sapling",
    val loginStreakDays: Int = 1,
    val lastLoginDate: LocalDate? = null
) {
    companion object {
        const val SINGLETON_ID = 1
        const val INITIAL_THRESHOLD_GRAMS = 600
    }
}

@Entity(
    tableName = "sunlight_orbs",
    indices = [
        Index(value = ["isHarvested"]),
        Index(value = ["expiresAtMillis"])
    ]
)
data class SunlightOrbEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val grams: Int,
    val sourceLabel: String,
    val expiresAtMillis: Long,
    val isHarvested: Boolean = false
)

@Entity(
    tableName = "botanical_logs",
    indices = [Index(value = ["timestampMillis"])]
)
data class BotanicalLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val activityLabel: String,
    val gramsDelta: Int,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_groups")
data class FocusGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val tagline: String,
    val memberCount: Int = 1,
    val totalFocusHours: Int = 0,
    val isJoined: Boolean = false,
    val avatarSeedColor: String = SundialColorPalette.colorAt(0)
)

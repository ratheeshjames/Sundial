package com.studio.sundial.data.local

import androidx.room.TypeConverter
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class TaskPriority(
    val level: Int,
    val label: String,
    val colorHex: String
) {
    NONE(0, "None", "#85746B"),
    LOW(1, "Low", "#476359"),
    MEDIUM(2, "Medium", "#C9831B"),
    HIGH(3, "High", "#C84B28")
}

enum class RecurrenceRule(val label: String) {
    NONE("One-time"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    CUSTOM_DAYS("Custom Days")
}

enum class SessionType(val label: String) {
    FOCUS("Focus"),
    SHORT_BREAK("Short Break"),
    LONG_BREAK("Long Break")
}

enum class TimerMode(val label: String) {
    COUNTDOWN("Countdown"),
    COUNTUP("Count-up")
}

enum class TaskSortOrder(val label: String) {
    MANUAL("Manual"),
    DUE_DATE("Due Date"),
    PRIORITY("Priority"),
    ESTIMATED_TIME("Estimated Time"),
    ALPHABETICAL("Alphabetical")
}

/**
 * Curated 20-color editorial palette for folders, projects, tags, and accountability circles.
 */
object SundialColorPalette {
    val swatches: List<String> = listOf(
        "#B54924", // Terracotta
        "#D96B43", // Kiln Clay
        "#E08E45", // Dawn Amber
        "#C89D3C", // Sunlit Ochre
        "#9C842F", // Olive Gold
        "#6D8247", // Moss Grove
        "#476359", // Slate Sage
        "#2F7A6D", // Eucalyptus Teal
        "#2B6E82", // Midday Cerulean
        "#3A5F8A", // Aegean Slate
        "#4C4996", // Dusk Indigo
        "#6B5194", // Twilight Plum
        "#944D79", // Fig Berry
        "#B84A5E", // Pomegranate Rose
        "#A3523C", // Sienna Earth
        "#7D5C43", // Cedar Bark
        "#5C6B73", // River Stone
        "#4A5568", // Iron Slate
        "#3B4252", // Starlit Charcoal
        "#85746B"  // Warm Taupe
    )

    fun colorAt(index: Int): String = swatches[Math.floorMod(index, swatches.size)]
}

class SundialTypeConverters {

    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it) }

    @TypeConverter
    fun fromLocalTime(value: LocalTime?): String? = value?.toString()

    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? = value?.let { LocalTime.parse(it) }

    @TypeConverter
    fun fromLocalDateTime(value: LocalDateTime?): String? = value?.toString()

    @TypeConverter
    fun toLocalDateTime(value: String?): LocalDateTime? = value?.let { LocalDateTime.parse(it) }

    @TypeConverter
    fun fromStringList(value: List<String>?): String? = value?.let { json.encodeToString(it) }

    @TypeConverter
    fun toStringList(value: String?): List<String>? = value?.let {
        runCatching { json.decodeFromString<List<String>>(it) }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromTaskPriority(value: TaskPriority): String = value.name

    @TypeConverter
    fun toTaskPriority(value: String): TaskPriority =
        runCatching { TaskPriority.valueOf(value) }.getOrDefault(TaskPriority.NONE)

    @TypeConverter
    fun fromRecurrenceRule(value: RecurrenceRule): String = value.name

    @TypeConverter
    fun toRecurrenceRule(value: String): RecurrenceRule =
        runCatching { RecurrenceRule.valueOf(value) }.getOrDefault(RecurrenceRule.NONE)

    @TypeConverter
    fun fromSessionType(value: SessionType): String = value.name

    @TypeConverter
    fun toSessionType(value: String): SessionType =
        runCatching { SessionType.valueOf(value) }.getOrDefault(SessionType.FOCUS)

    @TypeConverter
    fun fromTimerMode(value: TimerMode): String = value.name

    @TypeConverter
    fun toTimerMode(value: String): TimerMode =
        runCatching { TimerMode.valueOf(value) }.getOrDefault(TimerMode.COUNTDOWN)
}

package com.studio.sundial.domain.parser

import com.studio.sundial.data.local.TaskPriority
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton

data class ParsedTaskInput(
    val title: String,
    val priority: TaskPriority = TaskPriority.NONE,
    val tags: List<String> = emptyList(),
    val estimatedPomodoros: Int? = null,
    val dueDate: LocalDate? = null,
    val reminderTime: LocalTime? = null,
    val reminderTimeMillis: Long? = null
)

/**
 * Pure offline natural-language quick-capture parser for Sundial tasks.
 * Extracts priority (!high/!3, !med/!2, !low/!1), tags (#word), estimated Pomodoros (~1..~20),
 * due dates (today, tomorrow, next week, weekday names), and optional reminder times (9am, 14:30),
 * while cleanly stripping matched tokens from the resulting title.
 */
@Singleton
class NaturalLanguageTaskParser @Inject constructor() {

    private val priorityRegex = Regex(
        pattern = """(?<!\S)!(high|med|medium|low|[1-3])\b""",
        option = RegexOption.IGNORE_CASE
    )
    private val tagRegex = Regex(pattern = """(?<!\S)#([A-Za-z0-9][A-Za-z0-9_-]*)""")
    private val pomodoroRegex = Regex(pattern = """(?<!\S)~(\d{1,2})\b""")
    private val nextWeekRegex = Regex(pattern = """\bnext\s+week\b""", option = RegexOption.IGNORE_CASE)
    private val relativeDayRegex = Regex(
        pattern = """\b(today|tomorrow|tom)\b""",
        option = RegexOption.IGNORE_CASE
    )
    private val weekdayRegex = Regex(
        pattern = """\b(?:(next)\s+)?(monday|mon|tuesday|tues|tue|wednesday|wed|thursday|thurs|thu|friday|fri|saturday|sat|sunday|sun)\b""",
        option = RegexOption.IGNORE_CASE
    )
    private val time12HourRegex = Regex(
        pattern = """\b(?:at\s+)?(1[0-2]|0?[1-9])(?::([0-5]\d))?\s*(am|pm)\b""",
        option = RegexOption.IGNORE_CASE
    )
    private val time24HourRegex = Regex(
        pattern = """\b(?:at\s+)?([01]?\d|2[0-3]):([0-5]\d)\b""",
        option = RegexOption.IGNORE_CASE
    )
    private val extraSpacesRegex = Regex("""\s{2,}""")

    fun parse(
        rawInput: String,
        referenceDate: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ParsedTaskInput {
        var working = rawInput.trim()
        if (working.isEmpty()) return ParsedTaskInput(title = "")

        // 1. Priority (!high / !3, !med / !2, !low / !1)
        var priority = TaskPriority.NONE
        priorityRegex.findAll(working).lastOrNull()?.let { match ->
            priority = when (match.groupValues[1].lowercase()) {
                "high", "3" -> TaskPriority.HIGH
                "med", "medium", "2" -> TaskPriority.MEDIUM
                "low", "1" -> TaskPriority.LOW
                else -> TaskPriority.NONE
            }
        }
        working = priorityRegex.replace(working, " ")

        // 2. Tags (#word)
        val tags = linkedSetOf<String>()
        tagRegex.findAll(working).forEach { match ->
            val tagName = match.groupValues[1].trim()
            if (tagName.isNotEmpty()) tags.add(tagName)
        }
        working = tagRegex.replace(working, " ")

        // 3. Estimated Pomodoros (~1..~20)
        var estimatedPomodoros: Int? = null
        pomodoroRegex.findAll(working).forEach { match ->
            val count = match.groupValues[1].toIntOrNull()
            if (count != null && count in 1..20) {
                estimatedPomodoros = count
            }
        }
        working = pomodoroRegex.replace(working) { match ->
            val count = match.groupValues[1].toIntOrNull()
            if (count != null && count in 1..20) " " else match.value
        }

        // 4. Due Date (next week -> today/tomorrow -> weekday)
        var dueDate: LocalDate? = null
        if (nextWeekRegex.containsMatchIn(working)) {
            dueDate = referenceDate.plusWeeks(1)
            working = nextWeekRegex.replace(working, " ")
        }
        if (dueDate == null) {
            relativeDayRegex.find(working)?.let { match ->
                dueDate = when (match.groupValues[1].lowercase()) {
                    "today" -> referenceDate
                    "tomorrow", "tom" -> referenceDate.plusDays(1)
                    else -> null
                }
                working = working.removeRange(match.range)
            }
        }
        if (dueDate == null) {
            weekdayRegex.find(working)?.let { match ->
                val hasNextPrefix = match.groupValues[1].equals("next", ignoreCase = true)
                val targetDay = parseDayOfWeek(match.groupValues[2])
                if (targetDay != null) {
                    dueDate = if (hasNextPrefix) {
                        val upcoming = referenceDate.with(TemporalAdjusters.next(targetDay))
                        if (upcoming.isBefore(referenceDate.plusDays(7))) {
                            upcoming.plusWeeks(1)
                        } else {
                            upcoming
                        }
                    } else {
                        referenceDate.with(TemporalAdjusters.nextOrSame(targetDay))
                    }
                    working = working.removeRange(match.range)
                }
            }
        }

        // 5. Reminder Time (9am, 9:30pm, 14:30)
        var reminderTime: LocalTime? = null
        time12HourRegex.find(working)?.let { match ->
            val rawHour = match.groupValues[1].toInt()
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            val meridiem = match.groupValues[3].lowercase()
            val hour24 = when {
                meridiem == "am" && rawHour == 12 -> 0
                meridiem == "pm" && rawHour != 12 -> rawHour + 12
                else -> rawHour
            }
            reminderTime = LocalTime.of(hour24, minute)
            working = working.removeRange(match.range)
        }
        if (reminderTime == null) {
            time24HourRegex.find(working)?.let { match ->
                val hour = match.groupValues[1].toInt()
                val minute = match.groupValues[2].toInt()
                reminderTime = LocalTime.of(hour, minute)
                working = working.removeRange(match.range)
            }
        }

        val effectiveDateForReminder = dueDate ?: if (reminderTime != null) referenceDate else null
        val reminderMillis = if (effectiveDateForReminder != null && reminderTime != null) {
            effectiveDateForReminder.atTime(reminderTime).atZone(zoneId).toInstant().toEpochMilli()
        } else {
            null
        }

        val cleanedTitle = working
            .replace(extraSpacesRegex, " ")
            .trim()
            .trim(',', ';', '-')
            .trim()

        return ParsedTaskInput(
            title = cleanedTitle.ifEmpty { rawInput.trim() },
            priority = priority,
            tags = tags.toList(),
            estimatedPomodoros = estimatedPomodoros,
            dueDate = dueDate,
            reminderTime = reminderTime,
            reminderTimeMillis = reminderMillis
        )
    }

    private fun parseDayOfWeek(token: String): DayOfWeek? = when (token.lowercase()) {
        "monday", "mon" -> DayOfWeek.MONDAY
        "tuesday", "tues", "tue" -> DayOfWeek.TUESDAY
        "wednesday", "wed" -> DayOfWeek.WEDNESDAY
        "thursday", "thurs", "thu" -> DayOfWeek.THURSDAY
        "friday", "fri" -> DayOfWeek.FRIDAY
        "saturday", "sat" -> DayOfWeek.SATURDAY
        "sunday", "sun" -> DayOfWeek.SUNDAY
        else -> null
    }
}

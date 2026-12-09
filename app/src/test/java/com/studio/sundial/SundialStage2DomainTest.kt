package com.studio.sundial

import com.studio.sundial.data.local.PomodoroSessionEntity
import com.studio.sundial.data.local.ProjectEntity
import com.studio.sundial.data.local.ScheduleBlockEntity
import com.studio.sundial.data.local.SessionType
import com.studio.sundial.data.local.SundialTypeConverters
import com.studio.sundial.data.local.TaskEntity
import com.studio.sundial.data.local.TaskPriority
import com.studio.sundial.data.local.TimerMode
import com.studio.sundial.data.preferences.AmbientTrack
import com.studio.sundial.domain.audio.ProceduralAmbientAudioEngine
import com.studio.sundial.domain.parser.NaturalLanguageTaskParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

class SundialStage2DomainTest {

    private val parser = NaturalLanguageTaskParser()

    @Test
    fun `natural language parser extracts priority tags pomodoros date and 12h time`() {
        val refDate = LocalDate.of(2026, 12, 8) // Tuesday
        val parsed = parser.parse(
            rawInput = "Draft offline architecture !high #android #room ~4 tomorrow 9:30am",
            referenceDate = refDate,
            zoneId = ZoneOffset.UTC
        )

        assertEquals("Draft offline architecture", parsed.title)
        assertEquals(TaskPriority.HIGH, parsed.priority)
        assertEquals(listOf("android", "room"), parsed.tags)
        assertEquals(4, parsed.estimatedPomodoros)
        assertEquals(LocalDate.of(2026, 12, 9), parsed.dueDate)
        assertEquals(LocalTime.of(9, 30), parsed.reminderTime)
        assertNotNull(parsed.reminderTimeMillis)
    }

    @Test
    fun `natural language parser handles numeric priority weekday and 24h time`() {
        val refDate = LocalDate.of(2026, 12, 8) // Tuesday
        val parsed = parser.parse(
            rawInput = "Review telemetry !2 #metrics ~12 friday 14:30",
            referenceDate = refDate,
            zoneId = ZoneOffset.UTC
        )

        assertEquals("Review telemetry", parsed.title)
        assertEquals(TaskPriority.MEDIUM, parsed.priority)
        assertEquals(listOf("metrics"), parsed.tags)
        assertEquals(12, parsed.estimatedPomodoros)
        assertEquals(LocalDate.of(2026, 12, 11), parsed.dueDate)
        assertEquals(LocalTime.of(14, 30), parsed.reminderTime)
    }

    @Test
    fun `procedural ambient audio synth produces bounded pcm across all active tracks`() {
        val engine = ProceduralAmbientAudioEngine()
        val state = ProceduralAmbientAudioEngine.SynthState()
        val output = ShortArray(2048)

        // Verify silence when all tracks are 0
        engine.renderChunk(output, FloatArray(AmbientTrack.entries.size), 0.8f, state)
        assertTrue(output.all { it.toInt() == 0 })

        // Verify every playable track renders audible non-zero PCM energy
        AmbientTrack.entries.filter { it != AmbientTrack.NONE }.forEach { track ->
            val trackState = ProceduralAmbientAudioEngine.SynthState()
            val volumes = FloatArray(AmbientTrack.entries.size).apply { this[track.ordinal] = 0.8f }
            val buf = ShortArray(4096)
            engine.renderChunk(buf, volumes, 0.9f, trackState)
            val peak = buf.maxOf { kotlin.math.abs(it.toInt()) }
            assertTrue("Expected audible PCM energy for ${track.name}", peak > 5)
        }
    }

    @Test
    fun `room type converters round trip java time and string list`() {
        val converters = SundialTypeConverters()
        val date = LocalDate.of(2026, 12, 8)
        val time = LocalTime.of(16, 45)
        val dateTime = LocalDateTime.of(date, time)
        val list = listOf("dawn", "terracotta", "olive")

        assertEquals(date, converters.toLocalDate(converters.fromLocalDate(date)))
        assertEquals(time, converters.toLocalTime(converters.fromLocalTime(time)))
        assertEquals(dateTime, converters.toLocalDateTime(converters.fromLocalDateTime(dateTime)))
        assertEquals(list, converters.toStringList(converters.fromStringList(list)))
        assertEquals(TaskPriority.HIGH, converters.toTaskPriority(converters.fromTaskPriority(TaskPriority.HIGH)))
        assertEquals(SessionType.FOCUS, converters.toSessionType(converters.fromSessionType(SessionType.FOCUS)))
        assertEquals(TimerMode.COUNTUP, converters.toTimerMode(converters.fromTimerMode(TimerMode.COUNTUP)))
    }
}

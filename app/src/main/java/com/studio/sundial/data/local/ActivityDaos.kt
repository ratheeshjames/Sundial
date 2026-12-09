package com.studio.sundial.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class ProjectDurationRow(
    val projectId: Long?,
    val totalSeconds: Long,
    val sessionCount: Int
)

@Dao
interface SessionDao {
    @Query("SELECT * FROM pomodoro_sessions ORDER BY startTimeMillis DESC")
    fun observeAll(): Flow<List<PomodoroSessionEntity>>

    @Query("SELECT * FROM pomodoro_sessions WHERE sessionType = 'FOCUS' ORDER BY startTimeMillis DESC")
    fun observeFocusSessions(): Flow<List<PomodoroSessionEntity>>

    @Query(
        """
        SELECT * FROM pomodoro_sessions
        WHERE startTimeMillis >= :fromMillis AND startTimeMillis < :toMillis
        ORDER BY startTimeMillis ASC
        """
    )
    fun observeInRange(fromMillis: Long, toMillis: Long): Flow<List<PomodoroSessionEntity>>

    @Query("SELECT COALESCE(SUM(durationSeconds), 0) FROM pomodoro_sessions WHERE sessionType = 'FOCUS'")
    fun observeTotalFocusSeconds(): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(durationSeconds), 0) FROM pomodoro_sessions
        WHERE sessionType = 'FOCUS' AND startTimeMillis >= :fromMillis AND startTimeMillis < :toMillis
        """
    )
    fun observeFocusSecondsInRange(fromMillis: Long, toMillis: Long): Flow<Long>

    @Query(
        """
        SELECT projectId, COALESCE(SUM(durationSeconds), 0) AS totalSeconds, COUNT(*) AS sessionCount
        FROM pomodoro_sessions
        WHERE sessionType = 'FOCUS' AND startTimeMillis >= :fromMillis AND startTimeMillis < :toMillis
        GROUP BY projectId
        ORDER BY totalSeconds DESC
        """
    )
    fun observeProjectBreakdownInRange(fromMillis: Long, toMillis: Long): Flow<List<ProjectDurationRow>>

    @Query("SELECT * FROM pomodoro_sessions ORDER BY startTimeMillis ASC")
    suspend fun getAllSnapshot(): List<PomodoroSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: PomodoroSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sessions: List<PomodoroSessionEntity>)

    @Delete
    suspend fun delete(session: PomodoroSessionEntity)

    @Query("DELETE FROM pomodoro_sessions")
    suspend fun deleteAll()
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedule_blocks WHERE date = :date ORDER BY startMinuteOfDay ASC")
    fun observeByDate(date: LocalDate): Flow<List<ScheduleBlockEntity>>

    @Query(
        """
        SELECT * FROM schedule_blocks
        WHERE date >= :fromDate AND date <= :toDate
        ORDER BY date ASC, startMinuteOfDay ASC
        """
    )
    fun observeInDateRange(fromDate: LocalDate, toDate: LocalDate): Flow<List<ScheduleBlockEntity>>

    @Query("SELECT * FROM schedule_blocks ORDER BY date ASC, startMinuteOfDay ASC")
    suspend fun getAllSnapshot(): List<ScheduleBlockEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(block: ScheduleBlockEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(blocks: List<ScheduleBlockEntity>)

    @Query("DELETE FROM schedule_blocks WHERE id = :blockId")
    suspend fun deleteById(blockId: Long)

    @Query("DELETE FROM schedule_blocks")
    suspend fun deleteAll()
}

@Dao
interface BotanicalDao {
    @Query("SELECT * FROM botanical_state WHERE id = 1 LIMIT 1")
    fun observeState(): Flow<BotanicalStateEntity?>

    @Query("SELECT * FROM botanical_state WHERE id = 1 LIMIT 1")
    suspend fun getStateSnapshot(): BotanicalStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(state: BotanicalStateEntity)

    @Query(
        """
        SELECT * FROM sunlight_orbs
        WHERE isHarvested = 0 AND expiresAtMillis > :nowMillis
        ORDER BY expiresAtMillis ASC
        """
    )
    fun observeActiveOrbs(nowMillis: Long): Flow<List<SunlightOrbEntity>>

    @Query("SELECT * FROM sunlight_orbs ORDER BY id ASC")
    suspend fun getAllOrbsSnapshot(): List<SunlightOrbEntity>

    @Query("SELECT * FROM sunlight_orbs WHERE id = :orbId LIMIT 1")
    suspend fun getOrbById(orbId: Long): SunlightOrbEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrb(orb: SunlightOrbEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllOrbs(orbs: List<SunlightOrbEntity>)

    @Query("UPDATE sunlight_orbs SET isHarvested = 1 WHERE id = :orbId")
    suspend fun markOrbHarvested(orbId: Long)

    @Query("DELETE FROM sunlight_orbs")
    suspend fun deleteAllOrbs()

    @Query("SELECT * FROM botanical_logs ORDER BY timestampMillis DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 30): Flow<List<BotanicalLogEntity>>

    @Query("SELECT * FROM botanical_logs ORDER BY timestampMillis ASC")
    suspend fun getAllLogsSnapshot(): List<BotanicalLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: BotanicalLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllLogs(logs: List<BotanicalLogEntity>)

    @Query("DELETE FROM botanical_logs")
    suspend fun deleteAllLogs()
}

@Dao
interface GroupDao {
    @Query("SELECT * FROM focus_groups ORDER BY isJoined DESC, totalFocusHours DESC, name ASC")
    fun observeAll(): Flow<List<FocusGroupEntity>>

    @Query("SELECT * FROM focus_groups WHERE isJoined = 1 ORDER BY totalFocusHours DESC")
    fun observeJoined(): Flow<List<FocusGroupEntity>>

    @Query(
        """
        SELECT * FROM focus_groups
        WHERE name LIKE '%' || :query || '%' OR tagline LIKE '%' || :query || '%'
        ORDER BY isJoined DESC, memberCount DESC
        """
    )
    fun searchGroups(query: String): Flow<List<FocusGroupEntity>>

    @Query("SELECT * FROM focus_groups WHERE isJoined = 0 ORDER BY RANDOM() LIMIT :limit")
    suspend fun discoverShuffled(limit: Int = 6): List<FocusGroupEntity>

    @Query("SELECT COUNT(*) FROM focus_groups")
    suspend fun count(): Int

    @Query("SELECT * FROM focus_groups ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<FocusGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(group: FocusGroupEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(groups: List<FocusGroupEntity>)

    @Query(
        """
        UPDATE focus_groups
        SET isJoined = :joined,
            memberCount = CASE WHEN :joined = 1 THEN memberCount + 1 ELSE MAX(1, memberCount - 1) END
        WHERE id = :groupId
        """
    )
    suspend fun setJoined(groupId: Long, joined: Boolean)

    @Query("DELETE FROM focus_groups")
    suspend fun deleteAll()
}

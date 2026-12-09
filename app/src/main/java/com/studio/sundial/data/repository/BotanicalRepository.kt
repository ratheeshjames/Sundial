package com.studio.sundial.data.repository

import androidx.room.withTransaction
import com.studio.sundial.data.local.BotanicalDao
import com.studio.sundial.data.local.BotanicalLogEntity
import com.studio.sundial.data.local.BotanicalStateEntity
import com.studio.sundial.data.local.FocusGroupEntity
import com.studio.sundial.data.local.GroupDao
import com.studio.sundial.data.local.SundialColorPalette
import com.studio.sundial.data.local.SundialDatabase
import com.studio.sundial.data.local.SunlightOrbEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BotanicalRepository @Inject constructor(
    private val database: SundialDatabase,
    private val botanicalDao: BotanicalDao,
    private val groupDao: GroupDao
) {
    val botanicalState: Flow<BotanicalStateEntity> = botanicalDao.observeState()
        .map { it ?: BotanicalStateEntity() }

    fun observeActiveOrbs(nowMillis: Long = System.currentTimeMillis()): Flow<List<SunlightOrbEntity>> =
        botanicalDao.observeActiveOrbs(nowMillis)

    fun observeRecentLogs(limit: Int = 30): Flow<List<BotanicalLogEntity>> =
        botanicalDao.observeRecentLogs(limit)

    val allGroups: Flow<List<FocusGroupEntity>> = groupDao.observeAll()

    val joinedGroups: Flow<List<FocusGroupEntity>> = groupDao.observeJoined()

    fun searchGroups(query: String): Flow<List<FocusGroupEntity>> = groupDao.searchGroups(query)

    suspend fun discoverShuffledGroups(limit: Int = 6): List<FocusGroupEntity> =
        groupDao.discoverShuffled(limit)

    suspend fun ensureInitializedAndRecordDailyLogin(
        today: LocalDate = LocalDate.now(),
        nowMillis: Long = System.currentTimeMillis()
    ) {
        database.withTransaction {
            val current = botanicalDao.getStateSnapshot()
            if (current == null) {
                botanicalDao.upsertState(
                    BotanicalStateEntity(
                        id = BotanicalStateEntity.SINGLETON_ID,
                        level = 1,
                        currentSunlightGrams = 0,
                        nextLevelThresholdGrams = BotanicalStateEntity.INITIAL_THRESHOLD_GRAMS,
                        activeSpeciesId = "olive_sapling",
                        loginStreakDays = 1,
                        lastLoginDate = today
                    )
                )
                spawnOrbInternal(
                    grams = DAILY_LOGIN_GRAMS,
                    sourceLabel = "Daily Login",
                    nowMillis = nowMillis
                )
                spawnOrbInternal(
                    grams = STREAK_DAILY_GRAMS,
                    sourceLabel = "Login Streak (Day 1)",
                    nowMillis = nowMillis
                )
            } else if (current.lastLoginDate != today) {
                val nextStreak = if (current.lastLoginDate == today.minusDays(1)) {
                    current.loginStreakDays + 1
                } else {
                    1
                }
                botanicalDao.upsertState(
                    current.copy(
                        loginStreakDays = nextStreak,
                        lastLoginDate = today
                    )
                )
                spawnOrbInternal(
                    grams = DAILY_LOGIN_GRAMS,
                    sourceLabel = "Daily Login",
                    nowMillis = nowMillis
                )
                spawnOrbInternal(
                    grams = STREAK_DAILY_GRAMS * nextStreak.coerceAtMost(14),
                    sourceLabel = "Login Streak (Day $nextStreak)",
                    nowMillis = nowMillis
                )
            }

            if (groupDao.count() == 0) {
                groupDao.upsertAll(seededOfflineGroups())
            }
        }
    }

    suspend fun awardTaskCompletionSunlight(nowMillis: Long = System.currentTimeMillis()) {
        creditSunlightDirectly(
            grams = TASK_COMPLETE_GRAMS,
            activityLabel = "Complete a task",
            nowMillis = nowMillis
        )
    }

    suspend fun awardFocusSessionSunlight(
        durationMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        val grams = (durationMinutes * FOCUS_GRAMS_PER_MINUTE).coerceAtLeast(1)
        creditSunlightDirectly(
            grams = grams,
            activityLabel = "Focus Session (${durationMinutes}m)",
            nowMillis = nowMillis
        )
        return grams
    }

    suspend fun harvestOrb(orbId: Long, nowMillis: Long = System.currentTimeMillis()): Int {
        return database.withTransaction {
            val orb = botanicalDao.getOrbById(orbId) ?: return@withTransaction 0
            if (orb.isHarvested) return@withTransaction 0
            botanicalDao.markOrbHarvested(orbId)
            applySunlightDeltaInternal(
                grams = orb.grams,
                activityLabel = orb.sourceLabel,
                nowMillis = nowMillis
            )
            orb.grams
        }
    }

    suspend fun creditSunlightDirectly(
        grams: Int,
        activityLabel: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (grams <= 0) return
        database.withTransaction {
            applySunlightDeltaInternal(grams, activityLabel, nowMillis)
        }
    }

    suspend fun setActiveSpecies(speciesId: String) {
        database.withTransaction {
            val current = botanicalDao.getStateSnapshot() ?: BotanicalStateEntity()
            botanicalDao.upsertState(current.copy(activeSpeciesId = speciesId))
        }
    }

    suspend fun createFocusGroup(name: String, tagline: String, colorHex: String): Long {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return -1L
        return groupDao.upsert(
            FocusGroupEntity(
                name = cleanName,
                tagline = tagline.trim().ifEmpty { "Quiet daily deep-work cadence." },
                memberCount = 1,
                totalFocusHours = 0,
                isJoined = true,
                avatarSeedColor = colorHex
            )
        )
    }

    suspend fun toggleGroupMembership(groupId: Long, join: Boolean) {
        groupDao.setJoined(groupId, join)
    }

    private suspend fun spawnOrbInternal(grams: Int, sourceLabel: String, nowMillis: Long) {
        botanicalDao.insertOrb(
            SunlightOrbEntity(
                grams = grams,
                sourceLabel = sourceLabel,
                expiresAtMillis = nowMillis + ORB_LIFETIME_MILLIS,
                isHarvested = false
            )
        )
    }

    private suspend fun applySunlightDeltaInternal(
        grams: Int,
        activityLabel: String,
        nowMillis: Long
    ) {
        val current = botanicalDao.getStateSnapshot() ?: BotanicalStateEntity()
        var level = current.level
        var remaining = current.currentSunlightGrams + grams
        var threshold = current.nextLevelThresholdGrams.coerceAtLeast(BotanicalStateEntity.INITIAL_THRESHOLD_GRAMS)

        while (remaining >= threshold) {
            remaining -= threshold
            level += 1
            threshold = BotanicalStateEntity.INITIAL_THRESHOLD_GRAMS + (level - 1) * LEVEL_STEP_GRAMS
        }

        botanicalDao.upsertState(
            current.copy(
                level = level,
                currentSunlightGrams = remaining,
                nextLevelThresholdGrams = threshold
            )
        )
        botanicalDao.insertLog(
            BotanicalLogEntity(
                activityLabel = activityLabel,
                gramsDelta = grams,
                timestampMillis = nowMillis
            )
        )
    }

    private fun seededOfflineGroups(): List<FocusGroupEntity> = listOf(
        FocusGroupEntity(
            name = "Dawn Architects",
            tagline = "05:30–08:30 silent engineering & writing blocks before the world wakes.",
            memberCount = 148,
            totalFocusHours = 4_290,
            isJoined = true,
            avatarSeedColor = SundialColorPalette.colorAt(0)
        ),
        FocusGroupEntity(
            name = "Botanical Reading Room",
            tagline = "Long-form research, thesis drafting, and calm library soundscapes.",
            memberCount = 92,
            totalFocusHours = 2_815,
            isJoined = false,
            avatarSeedColor = SundialColorPalette.colorAt(6)
        ),
        FocusGroupEntity(
            name = "90-Min Ultradian Guild",
            tagline = "High-output 50/10 and 90/20 deep focus cycles with zero phone checks.",
            memberCount = 214,
            totalFocusHours = 6_740,
            isJoined = false,
            avatarSeedColor = SundialColorPalette.colorAt(10)
        ),
        FocusGroupEntity(
            name = "Terracotta Studio Makers",
            tagline = "Designers, illustrators, and indie builders shipping one crisp milestone daily.",
            memberCount = 119,
            totalFocusHours = 3_410,
            isJoined = false,
            avatarSeedColor = SundialColorPalette.colorAt(2)
        ),
        FocusGroupEntity(
            name = "Nocturnal OLED Owls",
            tagline = "Pitch-black late-night study sprints with gentle bonfire ambience.",
            memberCount = 76,
            totalFocusHours = 1_980,
            isJoined = false,
            avatarSeedColor = SundialColorPalette.colorAt(18)
        ),
        FocusGroupEntity(
            name = "Exam & Med Cohort",
            tagline = "Structured Pomodoro review blocks and flashcard recall accountability.",
            memberCount = 183,
            totalFocusHours = 5_520,
            isJoined = false,
            avatarSeedColor = SundialColorPalette.colorAt(8)
        )
    )

    companion object {
        const val TASK_COMPLETE_GRAMS = 5
        const val DAILY_LOGIN_GRAMS = 30
        const val STREAK_DAILY_GRAMS = 6
        const val FOCUS_GRAMS_PER_MINUTE = 1
        private const val LEVEL_STEP_GRAMS = 250
        private const val ORB_LIFETIME_MILLIS = 24L * 60L * 60L * 1000L
    }
}

package com.studio.sundial.ui.grove

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studio.sundial.data.local.BotanicalLogEntity
import com.studio.sundial.data.local.BotanicalStateEntity
import com.studio.sundial.data.local.FocusGroupEntity
import com.studio.sundial.data.local.SessionType
import com.studio.sundial.data.local.SundialColorPalette
import com.studio.sundial.data.preferences.UserPreferences
import com.studio.sundial.data.preferences.UserPreferencesRepository
import com.studio.sundial.data.repository.BotanicalRepository
import com.studio.sundial.data.repository.SessionTelemetryRepository
import com.studio.sundial.data.repository.TaskRepository
import com.studio.sundial.data.local.SunlightOrbEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

enum class GroveMode(val label: String) {
    FOREST("Forest"),
    GROUPS("Groups")
}

data class BotanicalSpeciesInfo(
    val id: String,
    val name: String,
    val scientificName: String,
    val requiredLevel: Int,
    val accentHex: String,
    val canopyHex: String,
    val description: String
)

data class SunlightQuestItem(
    val id: String,
    val title: String,
    val description: String,
    val rewardGrams: Int,
    val isReady: Boolean,
    val isClaimed: Boolean
)

data class LeaderboardMember(
    val rank: Int,
    val name: String,
    val speciesName: String,
    val level: Int,
    val totalGrams: Int,
    val isCurrentUser: Boolean,
    val colorHex: String
)

data class GroveUiState(
    val preferences: UserPreferences = UserPreferences(),
    val mode: GroveMode = GroveMode.FOREST,
    val botanicalState: BotanicalStateEntity = BotanicalStateEntity(),
    val activeOrbs: List<SunlightOrbEntity> = emptyList(),
    val recentLogs: List<BotanicalLogEntity> = emptyList(),
    val quests: List<SunlightQuestItem> = emptyList(),
    val speciesAlmanac: List<BotanicalSpeciesInfo> = BotanicalCatalog.species,
    val leaderboard: List<LeaderboardMember> = emptyList(),
    val groupSearchQuery: String = "",
    val myGroups: List<FocusGroupEntity> = emptyList(),
    val moreGroups: List<FocusGroupEntity> = emptyList()
)

object BotanicalCatalog {
    val species: List<BotanicalSpeciesInfo> = listOf(
        BotanicalSpeciesInfo(
            id = "olive_sapling",
            name = "Olive Sapling",
            scientificName = "Olea europaea",
            requiredLevel = 1,
            accentHex = "#6D8247",
            canopyHex = "#476359",
            description = "Sun-baked silver-green foliage thriving in steady daily focus intervals."
        ),
        BotanicalSpeciesInfo(
            id = "terracotta_fig",
            name = "Terracotta Fig",
            scientificName = "Ficus carica",
            requiredLevel = 2,
            accentHex = "#B54924",
            canopyHex = "#5A7247",
            description = "Broad sculptural leaves rooted in warm kiln-fired clay."
        ),
        BotanicalSpeciesInfo(
            id = "golden_ginkgo",
            name = "Golden Ginkgo",
            scientificName = "Ginkgo biloba",
            requiredLevel = 3,
            accentHex = "#C89D3C",
            canopyHex = "#D9A938",
            description = "Fan-shaped amber canopy symbolizing calm intellectual longevity."
        ),
        BotanicalSpeciesInfo(
            id = "japanese_maple",
            name = "Crimson Maple",
            scientificName = "Acer palmatum",
            requiredLevel = 4,
            accentHex = "#B84A5E",
            canopyHex = "#B54924",
            description = "Delicate autumn silhouette earned through multi-day deep work streaks."
        ),
        BotanicalSpeciesInfo(
            id = "cypress_spire",
            name = "Tuscan Cypress",
            scientificName = "Cupressus sempervirens",
            requiredLevel = 5,
            accentHex = "#2F7A6D",
            canopyHex = "#2B594E",
            description = "Tall architectural evergreen marking sustained weekly focus milestones."
        ),
        BotanicalSpeciesInfo(
            id = "starlit_cedar",
            name = "Starlit Cedar",
            scientificName = "Cedrus libani",
            requiredLevel = 6,
            accentHex = "#4C4996",
            canopyHex = "#3A5F8A",
            description = "Ancient twilight canopy unlocked by dedicated nocturnal and dawn scholars."
        )
    )

    fun byId(id: String): BotanicalSpeciesInfo =
        species.firstOrNull { it.id == id } ?: species.first()
}

private data class GroveLocalControls(
    val mode: GroveMode = GroveMode.FOREST,
    val groupSearchQuery: String = "",
    val shuffledIdsOrder: List<Long> = emptyList(),
    val claimedQuestIds: Set<String> = emptySet()
)

@HiltViewModel
class GroveViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val botanicalRepository: BotanicalRepository,
    private val sessionTelemetryRepository: SessionTelemetryRepository,
    private val taskRepository: TaskRepository
) : ViewModel() {

    private val controls = MutableStateFlow(GroveLocalControls())
    private val zoneId = ZoneId.systemDefault()

    private val groveCoreFlow = combine(
        botanicalRepository.botanicalState,
        botanicalRepository.observeActiveOrbs(),
        botanicalRepository.observeRecentLogs(30),
        botanicalRepository.allGroups
    ) { state, orbs, logs, groups ->
        GroveCoreBundle(state, orbs, logs, groups)
    }

    val uiState: StateFlow<GroveUiState> = combine(
        preferencesRepository.userPreferencesFlow,
        groveCoreFlow,
        sessionTelemetryRepository.allSessions,
        taskRepository.allTasks,
        controls
    ) { prefs, core, sessions, tasks, ctrl ->
        val today = LocalDate.now(zoneId)
        val todayFocusCount = sessions.count { s ->
            s.sessionType == SessionType.FOCUS &&
                Instant.ofEpochMilli(s.startTimeMillis).atZone(zoneId).toLocalDate() == today
        }
        val todayCompletedTasks = tasks.count { tw ->
            tw.task.isCompleted &&
                Instant.ofEpochMilli(tw.task.completedAtMillis ?: tw.task.createdAtMillis)
                    .atZone(zoneId).toLocalDate() == today
        }

        // Daily claimable quests
        val logLabelsToday = core.logs
            .filter { Instant.ofEpochMilli(it.timestampMillis).atZone(zoneId).toLocalDate() == today }
            .map { it.activityLabel }
            .toSet()

        val quests = listOf(
            SunlightQuestItem(
                id = "quest_daily_login",
                title = "Morning Check-In",
                description = "Visit your botanical sanctuary today",
                rewardGrams = 30,
                isReady = true,
                isClaimed = "quest_daily_login" in ctrl.claimedQuestIds ||
                    logLabelsToday.any { it.contains("Quest: Morning Check-In", ignoreCase = true) }
            ),
            SunlightQuestItem(
                id = "quest_streak_bonus",
                title = "Keep the Streak Alive",
                description = "Maintain a ${core.state.loginStreakDays}-day focus cadence",
                rewardGrams = 6 * core.state.loginStreakDays.coerceIn(1, 10),
                isReady = core.state.loginStreakDays >= 1,
                isClaimed = "quest_streak_bonus" in ctrl.claimedQuestIds ||
                    logLabelsToday.any { it.contains("Quest: Streak Bonus", ignoreCase = true) }
            ),
            SunlightQuestItem(
                id = "quest_focus_sprint",
                title = "Complete 1 Focus Sprint",
                description = "Finish a Pomodoro session today ($todayFocusCount/1)",
                rewardGrams = 45,
                isReady = todayFocusCount >= 1,
                isClaimed = "quest_focus_sprint" in ctrl.claimedQuestIds ||
                    logLabelsToday.any { it.contains("Quest: First Sprint", ignoreCase = true) }
            ),
            SunlightQuestItem(
                id = "quest_task_finish",
                title = "Finish 2 Planned Tasks",
                description = "Mark tasks complete today ($todayCompletedTasks/2)",
                rewardGrams = 35,
                isReady = todayCompletedTasks >= 2,
                isClaimed = "quest_task_finish" in ctrl.claimedQuestIds ||
                    logLabelsToday.any { it.contains("Quest: Task Harvest", ignoreCase = true) }
            )
        )

        // Cumulative user sunlight estimate for Leaderboard ranking
        val totalUserGrams = ((core.state.level - 1).coerceAtLeast(0) * 600) + core.state.currentSunlightGrams
        val userSpecies = BotanicalCatalog.byId(core.state.activeSpeciesId).name
        val rawMembers = listOf(
            LeaderboardMember(0, "You", userSpecies, core.state.level, totalUserGrams, true, SundialColorPalette.colorAt(0)),
            LeaderboardMember(0, "Clara V.", "Golden Ginkgo", 4, 2_140, false, SundialColorPalette.colorAt(3)),
            LeaderboardMember(0, "Kenji M.", "Terracotta Fig", 3, 1_480, false, SundialColorPalette.colorAt(6)),
            LeaderboardMember(0, "Soraia R.", "Olive Sapling", 2, 920, false, SundialColorPalette.colorAt(9)),
            LeaderboardMember(0, "Mateo L.", "Crimson Maple", 2, 690, false, SundialColorPalette.colorAt(12)),
            LeaderboardMember(0, "Nadia P.", "Olive Sapling", 1, 310, false, SundialColorPalette.colorAt(15))
        ).sortedByDescending { it.totalGrams }
            .mapIndexed { idx, m -> m.copy(rank = idx + 1) }

        // Groups filtering & shuffle
        val query = ctrl.groupSearchQuery.trim()
        val filtered = if (query.isEmpty()) {
            core.groups
        } else {
            core.groups.filter {
                it.name.contains(query, ignoreCase = true) || it.tagline.contains(query, ignoreCase = true)
            }
        }
        val myGroups = filtered.filter { it.isJoined }
        val unjoined = filtered.filter { !it.isJoined }
        val orderedUnjoined = if (ctrl.shuffledIdsOrder.isEmpty()) {
            unjoined
        } else {
            val rankMap = ctrl.shuffledIdsOrder.withIndex().associate { it.value to it.index }
            unjoined.sortedBy { rankMap[it.id] ?: Int.MAX_VALUE }
        }

        GroveUiState(
            preferences = prefs,
            mode = ctrl.mode,
            botanicalState = core.state,
            activeOrbs = core.orbs,
            recentLogs = core.logs,
            quests = quests,
            speciesAlmanac = BotanicalCatalog.species,
            leaderboard = rawMembers,
            groupSearchQuery = ctrl.groupSearchQuery,
            myGroups = myGroups,
            moreGroups = orderedUnjoined
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GroveUiState()
    )

    init {
        viewModelScope.launch {
            botanicalRepository.ensureInitializedAndRecordDailyLogin()
        }
    }

    fun setMode(mode: GroveMode) = controls.update { it.copy(mode = mode) }

    fun toggleStealthMode() {
        val next = !uiState.value.preferences.stealthRedactionMode
        viewModelScope.launch { preferencesRepository.setStealthRedactionMode(next) }
    }

    fun harvestOrb(orbId: Long) {
        viewModelScope.launch { botanicalRepository.harvestOrb(orbId) }
    }

    fun claimQuest(quest: SunlightQuestItem) {
        if (!quest.isReady || quest.isClaimed) return
        controls.update { it.copy(claimedQuestIds = it.claimedQuestIds + quest.id) }
        val label = when (quest.id) {
            "quest_daily_login" -> "Quest: Morning Check-In"
            "quest_streak_bonus" -> "Quest: Streak Bonus"
            "quest_focus_sprint" -> "Quest: First Sprint"
            else -> "Quest: Task Harvest"
        }
        viewModelScope.launch {
            botanicalRepository.creditSunlightDirectly(
                grams = quest.rewardGrams,
                activityLabel = label
            )
        }
    }

    fun selectSpecies(species: BotanicalSpeciesInfo) {
        if (uiState.value.botanicalState.level < species.requiredLevel) return
        viewModelScope.launch { botanicalRepository.setActiveSpecies(species.id) }
    }

    fun updateGroupSearchQuery(query: String) {
        controls.update { it.copy(groupSearchQuery = query) }
    }

    fun shuffleMoreGroups() {
        viewModelScope.launch {
            val shuffled = botanicalRepository.discoverShuffledGroups(limit = 20)
            controls.update { it.copy(shuffledIdsOrder = shuffled.map { g -> g.id }) }
        }
    }

    fun toggleGroupMembership(group: FocusGroupEntity) {
        viewModelScope.launch {
            botanicalRepository.toggleGroupMembership(group.id, !group.isJoined)
        }
    }

    fun createGroup(name: String, tagline: String, colorHex: String) {
        viewModelScope.launch {
            botanicalRepository.createFocusGroup(name = name, tagline = tagline, colorHex = colorHex)
        }
    }

    private data class GroveCoreBundle(
        val state: BotanicalStateEntity,
        val orbs: List<SunlightOrbEntity>,
        val logs: List<BotanicalLogEntity>,
        val groups: List<FocusGroupEntity>
    )
}

package com.studio.sundial.ui.grove

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.studio.sundial.data.local.BotanicalLogEntity
import com.studio.sundial.data.local.FocusGroupEntity
import com.studio.sundial.data.local.SundialColorPalette
import com.studio.sundial.ui.components.SundialTopLevelAppBar
import com.studio.sundial.ui.components.parseHexColor
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroveScreen(
    onOpenSettings: () -> Unit,
    onLockNow: () -> Unit,
    viewModel: GroveViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var showLeaderboard by remember { mutableStateOf(false) }
    var showQuests by remember { mutableStateOf(false) }
    var showAlmanac by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            SundialTopLevelAppBar(
                title = stringResource(R.string.grove_title),
                stealthModeEnabled = state.preferences.stealthRedactionMode,
                appLockEnabled = state.preferences.biometricLockEnabled,
                onToggleStealthMode = viewModel::toggleStealthMode,
                onOpenSettings = onOpenSettings,
                onLockNow = onLockNow
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 112.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top segmented switcher: Forest vs Groups
                item(key = "grove_mode_switcher") {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grove_mode_switcher")
                    ) {
                        GroveMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = state.mode == mode,
                                onClick = { viewModel.setMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = idx,
                                    count = GroveMode.entries.size
                                ),
                                modifier = Modifier.testTag("grove_mode_${mode.name.lowercase()}")
                            ) {
                                Text(mode.label)
                            }
                        }
                    }
                }

                if (state.mode == GroveMode.FOREST) {
                    item(key = "garden_canvas") {
                        BotanicalGardenCanvasCard(
                            botanicalState = state.botanicalState,
                            activeOrbs = state.activeOrbs,
                            onHarvestOrb = viewModel::harvestOrb,
                            onOpenLeaderboard = { showLeaderboard = true },
                            onOpenQuests = { showQuests = true },
                            onOpenAlmanac = { showAlmanac = true }
                        )
                    }

                    // Active Streak & Ready Orbs Banner
                    item(key = "grove_status_row") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = SundialExpressiveShapes.card,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "${state.botanicalState.loginStreakDays} Days",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Login streak",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                shape = SundialExpressiveShapes.card,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "${state.activeOrbs.size} Ready",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Text(
                                        text = "Harvestable orbs",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Recent Activity Feed
                    item(key = "activity_feed_header") {
                        Text(
                            text = "Recent Sunlight Activity",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    if (state.recentLogs.isEmpty()) {
                        item(key = "activity_empty") {
                            Surface(
                                shape = SundialExpressiveShapes.card,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Tap a floating sunlight orb, complete a task, or finish a Pomodoro sprint to nourish your grove.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        }
                    } else {
                        items(state.recentLogs.take(15), key = { it.id }) { log ->
                            BotanicalActivityRow(log = log)
                        }
                    }
                } else {
                    // ACCOUNTABILITY CIRCLES (GROUPS)
                    item(key = "groups_search_and_create") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = state.groupSearchQuery,
                                onValueChange = viewModel::updateGroupSearchQuery,
                                placeholder = { Text("Search circles…") },
                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                singleLine = true,
                                shape = SundialExpressiveShapes.pill,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("groups_search_input")
                            )
                            FilledTonalIconButton(
                                onClick = { showCreateGroupDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("create_group_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Create accountability group")
                            }
                        }
                    }

                    // My Groups Section
                    item(key = "my_groups_header") {
                        Text(
                            text = "My Groups",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    if (state.myGroups.isEmpty()) {
                        item(key = "my_groups_empty") {
                            Surface(
                                shape = SundialExpressiveShapes.card,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Create or join a group",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Build quiet focus accountability with a circle that matches your daily rhythm.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FilledTonalButton(
                                        onClick = { showCreateGroupDialog = true },
                                        shape = SundialExpressiveShapes.pill
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Create Circle")
                                    }
                                }
                            }
                        }
                    } else {
                        items(state.myGroups, key = { "my_${it.id}" }) { group ->
                            FocusGroupCard(
                                group = group,
                                onToggleMembership = { viewModel.toggleGroupMembership(group) }
                            )
                        }
                    }

                    // More Groups Discovery Section with "Show Others" shuffle pill
                    item(key = "more_groups_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "More Groups",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Surface(
                                onClick = viewModel::shuffleMoreGroups,
                                shape = SundialExpressiveShapes.pill,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.testTag("groups_show_others_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shuffle,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text("Show Others", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    items(state.moreGroups, key = { "more_${it.id}" }) { group ->
                        FocusGroupCard(
                            group = group,
                            onToggleMembership = { viewModel.toggleGroupMembership(group) }
                        )
                    }
                }
            }
        }
    }

    if (showLeaderboard) {
        GroveLeaderboardSheet(
            members = state.leaderboard,
            onDismiss = { showLeaderboard = false }
        )
    }

    if (showQuests) {
        DailySunlightQuestsSheet(
            quests = state.quests,
            onClaimQuest = viewModel::claimQuest,
            onDismiss = { showQuests = false }
        )
    }

    if (showAlmanac) {
        PlantSpeciesAlmanacSheet(
            speciesList = state.speciesAlmanac,
            activeSpeciesId = state.botanicalState.activeSpeciesId,
            currentLevel = state.botanicalState.level,
            onSelectSpecies = { species ->
                viewModel.selectSpecies(species)
                showAlmanac = false
            },
            onDismiss = { showAlmanac = false }
        )
    }

    if (showCreateGroupDialog) {
        CreateFocusGroupDialog(
            onDismiss = { showCreateGroupDialog = false },
            onConfirm = { name, tagline, colorHex ->
                viewModel.createGroup(name, tagline, colorHex)
                showCreateGroupDialog = false
            }
        )
    }
}

@Composable
private fun BotanicalActivityRow(log: BotanicalLogEntity) {
    val timeText = remember(log.timestampMillis) {
        Instant.ofEpochMilli(log.timestampMillis)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM · HH:mm", Locale.getDefault()))
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.WbSunny,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${log.activityLabel} — Generated ${log.gramsDelta}g",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = SundialExpressiveShapes.pill,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            ) {
                Text(
                    text = "+${log.gramsDelta}g",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun FocusGroupCard(
    group: FocusGroupEntity,
    onToggleMembership: () -> Unit
) {
    val seedColor = parseHexColor(group.avatarSeedColor)
    Surface(
        shape = SundialExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(seedColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = group.name.take(2).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = group.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = SundialExpressiveShapes.pill,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${group.memberCount}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    Surface(
                        shape = SundialExpressiveShapes.pill,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${group.totalFocusHours}h",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                if (group.isJoined) {
                    OutlinedButton(
                        onClick = onToggleMembership,
                        shape = SundialExpressiveShapes.pill,
                        modifier = Modifier.testTag("leave_group_${group.id}")
                    ) {
                        Text("Leave")
                    }
                } else {
                    Button(
                        onClick = onToggleMembership,
                        shape = SundialExpressiveShapes.pill,
                        modifier = Modifier.testTag("join_group_${group.id}")
                    ) {
                        Text("Join")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateFocusGroupDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, tagline: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(SundialColorPalette.swatches.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Accountability Circle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Circle name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { tagline = it },
                    label = { Text("Cadence or motto") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Accent color", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SundialColorPalette.swatches.take(10).forEach { hex ->
                        val isSelected = hex == selectedHex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .then(
                                    if (isSelected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedHex = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, tagline, selectedHex) },
                enabled = name.isNotBlank()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

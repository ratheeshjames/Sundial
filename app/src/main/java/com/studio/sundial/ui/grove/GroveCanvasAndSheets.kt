package com.studio.sundial.ui.grove

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.studio.sundial.data.local.BotanicalStateEntity
import com.studio.sundial.data.local.SunlightOrbEntity
import com.studio.sundial.ui.components.parseHexColor
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import com.studio.sundial.ui.theme.SundialTheme
import kotlinx.coroutines.delay

/**
 * Illustrated circadian sky-and-hill Compose Canvas showing the user's evolving botanical stage,
 * top-right Level & Progress pill, floating interactive sunlight orbs with live countdowns,
 * and 3 circular sub-view triggers (Leaderboard, Daily Quests, Plant Almanac).
 */
@Composable
fun BotanicalGardenCanvasCard(
    botanicalState: BotanicalStateEntity,
    activeOrbs: List<SunlightOrbEntity>,
    onHarvestOrb: (Long) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenQuests: () -> Unit,
    onOpenAlmanac: () -> Unit,
    modifier: Modifier = Modifier
) {
    val circadian = SundialTheme.circadianPalette
    val species = remember(botanicalState.activeSpeciesId) {
        BotanicalCatalog.byId(botanicalState.activeSpeciesId)
    }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var levelPulseTrigger by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val pulseScale by animateFloatAsState(
        targetValue = if (levelPulseTrigger) 1.08f else 1f,
        animationSpec = tween(220),
        label = "level_pill_pulse"
    )
    LaunchedEffect(levelPulseTrigger) {
        if (levelPulseTrigger) {
            delay(260L)
            levelPulseTrigger = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "orb_bob")
    val orbBobOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_bob_y"
    )

    val levelProgress = (botanicalState.currentSunlightGrams.toFloat() /
        botanicalState.nextLevelThresholdGrams.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val canopyColor = parseHexColor(species.canopyHex, Color(0xFF476359))
    val accentColor = parseHexColor(species.accentHex, Color(0xFFB54924))

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(340.dp),
        shape = SundialExpressiveShapes.asymmetricHero,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Illustrated Circadian Sky, Rolling Hills, Terracotta Planter & Evolving Tree
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Circadian Sky Gradient
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            circadian.horizonStart,
                            circadian.horizonEnd,
                            Color(0xFFF6EFE7)
                        )
                    )
                )

                // Sun / Moon disc
                val sunCenter = Offset(w * 0.22f, h * 0.24f)
                drawCircle(
                    color = circadian.dialAccent.copy(alpha = 0.22f),
                    radius = 48.dp.toPx(),
                    center = sunCenter
                )
                drawCircle(
                    color = Color(0xFFFFE5A5),
                    radius = 24.dp.toPx(),
                    center = sunCenter
                )

                // Back hill
                val backHill = Path().apply {
                    moveTo(0f, h * 0.72f)
                    cubicTo(w * 0.28f, h * 0.56f, w * 0.64f, h * 0.62f, w, h * 0.70f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(backHill, color = Color(0xFF7B9475).copy(alpha = 0.55f))

                // Foreground meadow hill
                val frontHill = Path().apply {
                    moveTo(0f, h * 0.78f)
                    cubicTo(w * 0.32f, h * 0.68f, w * 0.72f, h * 0.74f, w, h * 0.80f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(frontHill, color = Color(0xFF56735B))

                // Terracotta planter
                val cx = w * 0.5f
                val potTopY = h * 0.74f
                val potW = 78.dp.toPx()
                val potH = 44.dp.toPx()
                val potPath = Path().apply {
                    moveTo(cx - potW * 0.5f, potTopY)
                    lineTo(cx + potW * 0.5f, potTopY)
                    lineTo(cx + potW * 0.36f, potTopY + potH)
                    lineTo(cx - potW * 0.36f, potTopY + potH)
                    close()
                }
                drawPath(potPath, color = Color(0xFFB54924))
                drawRoundRect(
                    color = Color(0xFFC95B34),
                    topLeft = Offset(cx - potW * 0.56f, potTopY - 8.dp.toPx()),
                    size = Size(potW * 1.12f, 12.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Evolving plant trunk & canopy based on level (1..6+)
                val stage = botanicalState.level.coerceIn(1, 6)
                val trunkHeight = (46f + stage * 16f).dp.toPx()
                val trunkTopY = potTopY - trunkHeight
                drawLine(
                    color = Color(0xFF6B4C35),
                    start = Offset(cx, potTopY - 4.dp.toPx()),
                    end = Offset(cx, trunkTopY),
                    strokeWidth = (5f + stage * 1.6f).dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Secondary branches for stage >= 2
                if (stage >= 2) {
                    drawLine(
                        color = Color(0xFF6B4C35),
                        start = Offset(cx, trunkTopY + trunkHeight * 0.42f),
                        end = Offset(cx - 28.dp.toPx(), trunkTopY + trunkHeight * 0.16f),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF6B4C35),
                        start = Offset(cx, trunkTopY + trunkHeight * 0.34f),
                        end = Offset(cx + 28.dp.toPx(), trunkTopY + trunkHeight * 0.12f),
                        strokeWidth = 4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Layered foliage clusters
                val mainRadius = (24f + stage * 7.5f).dp.toPx()
                drawCircle(
                    color = canopyColor,
                    radius = mainRadius,
                    center = Offset(cx, trunkTopY - 4.dp.toPx())
                )
                if (stage >= 2) {
                    drawCircle(
                        color = canopyColor.copy(alpha = 0.92f),
                        radius = mainRadius * 0.72f,
                        center = Offset(cx - mainRadius * 0.68f, trunkTopY + 12.dp.toPx())
                    )
                    drawCircle(
                        color = canopyColor.copy(alpha = 0.92f),
                        radius = mainRadius * 0.72f,
                        center = Offset(cx + mainRadius * 0.68f, trunkTopY + 10.dp.toPx())
                    )
                }
                if (stage >= 3) {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.85f),
                        radius = mainRadius * 0.56f,
                        center = Offset(cx, trunkTopY - mainRadius * 0.46f)
                    )
                }
                // Sunlight blossom dots on mature trees
                if (stage >= 4) {
                    listOf(
                        Offset(cx - 22.dp.toPx(), trunkTopY - 12.dp.toPx()),
                        Offset(cx + 18.dp.toPx(), trunkTopY - 18.dp.toPx()),
                        Offset(cx + 4.dp.toPx(), trunkTopY + 8.dp.toPx())
                    ).forEach { dot ->
                        drawCircle(
                            color = Color(0xFFFFE59E),
                            radius = 4.5.dp.toPx(),
                            center = dot
                        )
                    }
                }
            }

            // Top-left active species pill
            Surface(
                shape = SundialExpressiveShapes.pill,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFlorist,
                        contentDescription = null,
                        tint = canopyColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = species.name,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            // Top-right Level & Progress pill (LV.X • Yg/Zg)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .scale(pulseScale)
                    .testTag("grove_level_pill")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "LV.${botanicalState.level} • ${botanicalState.currentSunlightGrams}g/${botanicalState.nextLevelThresholdGrams}g",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { levelProgress },
                        modifier = Modifier
                            .width(118.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }

            // Floating interactive sunlight orbs with live countdowns
            val orbAnchors = listOf(
                Alignment.CenterStart to Pair(26.dp, (-34).dp),
                Alignment.CenterEnd to Pair((-76).dp, (-24).dp),
                Alignment.CenterStart to Pair(64.dp, 26.dp),
                Alignment.CenterEnd to Pair((-104).dp, 34.dp)
            )
            activeOrbs.take(4).forEachIndexed { idx, orb ->
                val (align, xy) = orbAnchors[idx % orbAnchors.size]
                var harvesting by remember(orb.id) { mutableStateOf(false) }
                val remainingSec = ((orb.expiresAtMillis - nowMillis) / 1000L).coerceAtLeast(0L)
                val hours = remainingSec / 3600L
                val mins = (remainingSec % 3600L) / 60L
                val countdown = "%02d:%02d".format(hours, mins)

                AnimatedVisibility(
                    visible = !harvesting,
                    exit = slideOutVertically { -it } + fadeOut() + scaleOut(targetScale = 0.35f),
                    modifier = Modifier
                        .align(align)
                        .offset(
                            x = xy.first,
                            y = xy.second + (if (idx % 2 == 0) orbBobOffset.dp else (-orbBobOffset).dp)
                        )
                ) {
                    Surface(
                        onClick = {
                            harvesting = true
                            levelPulseTrigger = true
                            onHarvestOrb(orb.id)
                        },
                        shape = CircleShape,
                        color = Color(0xFFFFE08A),
                        contentColor = Color(0xFF4A2B00),
                        shadowElevation = 6.dp,
                        border = BorderStroke(2.dp, Color(0xFFFFF4CC)),
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("sunlight_orb_${orb.id}")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${orb.grams}g",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = countdown,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF6E4706)
                            )
                        }
                    }
                }
            }

            // 3 Floating Circular Sub-View Triggers (Leaderboard, Quests, Almanac)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalIconButton(
                    onClick = onOpenLeaderboard,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("grove_leaderboard_btn")
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = "Open Grove Leaderboard")
                }
                FilledTonalIconButton(
                    onClick = onOpenQuests,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.tertiary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("grove_quests_btn")
                ) {
                    Icon(Icons.Filled.WbSunny, contentDescription = "Open Daily Sunlight Quests")
                }
                FilledTonalIconButton(
                    onClick = onOpenAlmanac,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("grove_almanac_btn")
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = "Open Plant Species Almanac")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroveLeaderboardSheet(
    members: List<LeaderboardMember>,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Sunlight Grove Leaderboard", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Cumulative harvested sunlight across your local accountability studio.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(320.dp)
            ) {
                items(members, key = { it.name }) { member ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (member.isCurrentUser) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "#${member.rank}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(32.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(member.colorHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = member.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (member.isCurrentUser) FontWeight.Bold else FontWeight.Medium
                                )
                                Text(
                                    text = "${member.speciesName} · LV.${member.level}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${member.totalGrams}g",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailySunlightQuestsSheet(
    quests: List<SunlightQuestItem>,
    onClaimQuest: (SunlightQuestItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Daily Sunlight Quests", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Claim bonus sunlight grams for consistent check-ins, sprints, and finished tasks.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            quests.forEach { quest ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = quest.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = quest.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (quest.isClaimed) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Claimed",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Claimed",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        } else {
                            Button(
                                onClick = { onClaimQuest(quest) },
                                enabled = quest.isReady,
                                shape = SundialExpressiveShapes.pill,
                                modifier = Modifier.testTag("claim_${quest.id}")
                            ) {
                                Text("+${quest.rewardGrams}g")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantSpeciesAlmanacSheet(
    speciesList: List<BotanicalSpeciesInfo>,
    activeSpeciesId: String,
    currentLevel: Int,
    onSelectSpecies: (BotanicalSpeciesInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "Plant Species Almanac", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Grow your botanical level to unlock and cultivate rare studio flora.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(360.dp)
            ) {
                items(speciesList, key = { it.id }) { species ->
                    val unlocked = currentLevel >= species.requiredLevel
                    val isEquipped = species.id == activeSpeciesId
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isEquipped) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = unlocked) { onSelectSpecies(species) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(species.canopyHex).copy(alpha = if (unlocked) 1f else 0.35f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Filled.LocalFlorist else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = species.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = species.scientificName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = species.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            }
                            Surface(
                                shape = SundialExpressiveShapes.pill,
                                color = when {
                                    isEquipped -> MaterialTheme.colorScheme.primary
                                    unlocked -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                contentColor = when {
                                    isEquipped -> MaterialTheme.colorScheme.onPrimary
                                    unlocked -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            ) {
                                Text(
                                    text = when {
                                        isEquipped -> "Planted"
                                        unlocked -> "Plant"
                                        else -> "LV.${species.requiredLevel}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

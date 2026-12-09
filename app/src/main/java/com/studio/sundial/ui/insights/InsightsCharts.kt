package com.studio.sundial.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.studio.sundial.ui.components.formatDurationCompact
import com.studio.sundial.ui.components.parseHexColor
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import com.studio.sundial.ui.theme.SundialTabularStyles
import java.time.LocalDate
import kotlin.math.max

/**
 * 24-Hour Pomodoro Records Multi-Day Gantt Chart (0:00 -> 20:00+).
 */
@Composable
fun PomodoroGanttChartCard(
    rows: List<GanttDayRow>,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SundialExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pomodoro Records · 24h Gantt",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Last 7 days",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Hour header markers 0:00 .. 20:00
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 58.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("0:00", "5:00", "10:00", "15:00", "20:00").forEach { marker ->
                    Text(
                        text = marker,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            rows.forEach { dayRow ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = dayRow.dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (dayRow.date == LocalDate.now()) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (dayRow.date == LocalDate.now()) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.width(50.dp),
                        maxLines = 1
                    )
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(20.dp)
                            .clip(RoundedCornerShape(6.dp))
                    ) {
                        drawRoundRect(
                            color = trackColor,
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        // Subtle vertical grid lines every 4 hours
                        for (h in 4..20 step 4) {
                            val x = size.width * (h / 24f)
                            drawLine(
                                color = gridColor,
                                start = Offset(x, 0f),
                                end = Offset(x, size.height),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                        dayRow.blocks.forEach { block ->
                            val startX = (block.startMinuteOfDay / 1440f).coerceIn(0f, 0.98f) * size.width
                            val blockW = max(
                                5.dp.toPx(),
                                (block.durationMinutes / 1440f) * size.width
                            ).coerceAtMost(size.width - startX)
                            drawRoundRect(
                                color = parseHexColor(block.colorHex),
                                topLeft = Offset(startX, 2.dp.toPx()),
                                size = Size(blockW, size.height - 4.dp.toPx()),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }
            }

            if (rows.all { it.blocks.isEmpty() }) {
                Text(
                    text = "Completed focus blocks will appear across your 24-hour timeline by project color.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Monthly Focus Goal Ring Calendar with editable Goal pill and per-day progress rings.
 */
@Composable
fun MonthlyGoalRingCalendarCard(
    state: MonthlyGoalCalendarState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onEditGoalClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ringTrack = MaterialTheme.colorScheme.surfaceContainerHighest
    val ringActive = MaterialTheme.colorScheme.primary
    val ringMet = MaterialTheme.colorScheme.tertiary

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SundialExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row: Month nav + editable Goal pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPreviousMonth,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_prev_month_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = state.monthTitle,
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_next_month_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }

                Surface(
                    onClick = onEditGoalClick,
                    shape = SundialExpressiveShapes.pill,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag("edit_daily_goal_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Goal: ${formatDurationCompact(state.goalMinutes)}",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit daily focus goal",
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // Summary metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CalendarStatPill("Focus days", state.focusDays.toString())
                CalendarStatPill("Goal-met days", state.goalMetDays.toString())
                CalendarStatPill("Completion", "${state.completionRatePercent}%")
            }

            // Weekday labels
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 7-column grid of day rings
            val totalSlots = state.leadingBlankCells + state.days.size
            val rowCount = (totalSlots + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (rowIdx in 0 until rowCount) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (colIdx in 0 until 7) {
                            val slot = rowIdx * 7 + colIdx
                            val dayIdx = slot - state.leadingBlankCells
                            if (dayIdx in state.days.indices) {
                                val cell = state.days[dayIdx]
                                val isToday = cell.date == LocalDate.now()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.matchParentSize()) {
                                        val strokeWidth = 3.2.dp.toPx()
                                        val inset = strokeWidth / 2f + 2.dp.toPx()
                                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                                        drawArc(
                                            color = ringTrack,
                                            startAngle = -90f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = arcSize,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                        )
                                        if (cell.progressFraction > 0f) {
                                            drawArc(
                                                color = if (cell.goalMet) ringMet else ringActive,
                                                startAngle = -90f,
                                                sweepAngle = 360f * cell.progressFraction,
                                                useCenter = false,
                                                topLeft = Offset(inset, inset),
                                                size = arcSize,
                                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                            )
                                        }
                                    }
                                    Text(
                                        text = cell.date.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isToday || cell.goalMet) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isToday) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarStatPill(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = SundialTabularStyles.kpiMetric,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Reusable Historical Bar Chart Card with per-card Daily / Weekly / Monthly / Yearly selector,
 * Highest & Average telemetry badges.
 */
@Composable
fun HistoricalBarChartCard(
    title: String,
    series: HistoricalBarSeries,
    barColor: Color,
    onSelectGranularity: (ChartGranularity) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val maxVal = max(1f, series.points.maxOfOrNull { it.value } ?: 1f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SundialExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)

            // Granularity chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChartGranularity.entries.forEach { gran ->
                    FilterChip(
                        selected = series.granularity == gran,
                        onClick = { onSelectGranularity(gran) },
                        label = { Text(gran.label, maxLines = 1, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_${gran.name.lowercase()}")
                    )
                }
            }

            // Highest & Average badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val highFmt = if (series.unitSuffix == "h") {
                    "%.1fh".format(series.highestValue)
                } else {
                    series.highestValue.toInt().toString()
                }
                val avgFmt = if (series.unitSuffix == "h") {
                    "%.1fh".format(series.averageValue)
                } else {
                    "%.1f".format(series.averageValue)
                }
                Surface(
                    shape = SundialExpressiveShapes.pill,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "Highest: $highFmt",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = SundialExpressiveShapes.pill,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = "Average: $avgFmt",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Bar canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
            ) {
                val count = series.points.size.coerceAtLeast(1)
                val slotW = size.width / count
                val barW = (slotW * 0.46f).coerceAtLeast(10.dp.toPx())
                val maxBarH = size.height - 8.dp.toPx()

                series.points.forEachIndexed { idx, pt ->
                    val left = idx * slotW + (slotW - barW) / 2f
                    // Background track
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 4.dp.toPx()),
                        size = Size(barW, maxBarH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    val h = ((pt.value / maxVal) * maxBarH).coerceAtLeast(if (pt.value > 0f) 6.dp.toPx() else 0f)
                    if (h > 0f) {
                        drawRoundRect(
                            color = if (pt.isCurrent) barColor else barColor.copy(alpha = 0.72f),
                            topLeft = Offset(left, size.height - 4.dp.toPx() - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }
            }

            // X-axis labels
            Row(modifier = Modifier.fillMaxWidth()) {
                series.points.forEach { pt ->
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pt.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Interactive M3 Project Time Distribution Donut Chart with center total hours and legend.
 */
@Composable
fun ProjectDonutChartCard(
    slices: List<DonutSlice>,
    totalMinutes: Int,
    stealthModeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(slices) { mutableIntStateOf(-1) }
    val emptyRingColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SundialExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Project Time Distribution",
                style = MaterialTheme.typography.titleMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(156.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val stroke = 24.dp.toPx()
                        val inset = stroke / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                        if (slices.isEmpty()) {
                            drawArc(
                                color = emptyRingColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke)
                            )
                        } else {
                            var startAngle = -90f
                            slices.forEachIndexed { idx, slice ->
                                val sweep = (slice.fraction * 360f).coerceAtLeast(3f)
                                val isSelected = idx == selectedIndex
                                drawArc(
                                    color = parseHexColor(slice.colorHex),
                                    startAngle = startAngle,
                                    sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(
                                        width = if (isSelected) stroke + 5.dp.toPx() else stroke,
                                        cap = StrokeCap.Butt
                                    )
                                )
                                startAngle += sweep
                            }
                        }
                    }

                    val activeSlice = slices.getOrNull(selectedIndex)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (activeSlice != null) {
                                "${activeSlice.percentage}%"
                            } else {
                                formatDurationCompact(totalMinutes)
                            },
                            style = SundialTabularStyles.kpiMetric,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (activeSlice != null) {
                                if (stealthModeEnabled) "Private" else activeSlice.label.take(12)
                            } else {
                                "Total"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (slices.isEmpty()) {
                        Text(
                            text = "No project focus recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        slices.take(5).forEachIndexed { idx, slice ->
                            val isSelected = idx == selectedIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                    .clickable {
                                        selectedIndex = if (selectedIndex == idx) -1 else idx
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(slice.colorHex))
                                )
                                Text(
                                    text = if (stealthModeEnabled) "Studio #${idx + 1}" else slice.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${slice.percentage}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 24-Hour Circadian Focus Periods Strip with daytime Sun (08:00-18:00) & nighttime Moon (20:00-04:00).
 */
@Composable
fun CircadianFocusStripCard(
    hourlyMinutes: List<Int>,
    modifier: Modifier = Modifier
) {
    val maxMins = max(1, hourlyMinutes.maxOrNull() ?: 1)
    val sunColor = MaterialTheme.colorScheme.primary
    val dawnColor = MaterialTheme.colorScheme.tertiary
    val moonColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SundialExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Circadian Focus Periods",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WbSunny,
                            contentDescription = "Daytime focus hours",
                            tint = sunColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "08–18h",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NightsStay,
                            contentDescription = "Nighttime focus hours",
                            tint = moonColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "20–04h",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
            ) {
                val slotW = size.width / 24f
                val barW = (slotW * 0.62f).coerceAtLeast(3.dp.toPx())
                val maxH = size.height - 6.dp.toPx()
                for (h in 0 until 24) {
                    val mins = hourlyMinutes.getOrElse(h) { 0 }
                    val left = h * slotW + (slotW - barW) / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 2.dp.toPx()),
                        size = Size(barW, maxH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    if (mins > 0) {
                        val barH = ((mins.toFloat() / maxMins.toFloat()) * maxH).coerceAtLeast(6.dp.toPx())
                        val color = when (h) {
                            in 8..17 -> sunColor
                            in 5..7, 18, 19 -> dawnColor
                            else -> moonColor
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(left, size.height - 4.dp.toPx() - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("00:00", "04:00", "08:00", "12:00", "16:00", "20:00", "24:00").forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

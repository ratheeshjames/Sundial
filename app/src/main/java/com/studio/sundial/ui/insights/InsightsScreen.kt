package com.studio.sundial.ui.insights

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.studio.sundial.ui.components.SundialTopLevelAppBar
import com.studio.sundial.ui.components.formatDurationCompact
import com.studio.sundial.ui.components.parseHexColor
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import com.studio.sundial.ui.theme.SundialTabularStyles
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    onOpenSettings: () -> Unit,
    onLockNow: () -> Unit,
    viewModel: InsightsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showGoalDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            SundialTopLevelAppBar(
                title = stringResource(R.string.insights_title),
                stealthModeEnabled = state.preferences.stealthRedactionMode,
                appLockEnabled = state.preferences.biometricLockEnabled,
                onToggleStealthMode = viewModel::toggleStealthMode,
                onOpenSettings = onOpenSettings,
                onLockNow = onLockNow
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (state.topMode == InsightsTopMode.REPORTS) {
                ReportsExportBottomBar(
                    onSave = {
                        scope.launch {
                            val result = viewModel.saveReportPng(context)
                            snackbarHostState.showSnackbar(
                                if (result.isSuccess) {
                                    "Saved report poster to Pictures/Sundial"
                                } else {
                                    "Could not save poster: ${result.exceptionOrNull()?.localizedMessage}"
                                }
                            )
                        }
                    },
                    onShare = {
                        scope.launch {
                            val result = viewModel.createShareReportUri(context)
                            result.onSuccess { uri ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    putExtra(
                                        Intent.EXTRA_SUBJECT,
                                        "Sundial ${state.report.period.label} Focus Report"
                                    )
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Focus Report"))
                            }.onFailure { err ->
                                snackbarHostState.showSnackbar("Share failed: ${err.localizedMessage}")
                            }
                        }
                    }
                )
            }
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
                    bottom = 104.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top segmented mode switcher: Statistics vs Reports
                item(key = "top_mode_switcher") {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("insights_mode_switcher")
                    ) {
                        InsightsTopMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = state.topMode == mode,
                                onClick = { viewModel.setTopMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = InsightsTopMode.entries.size
                                ),
                                modifier = Modifier.testTag("insights_mode_${mode.name.lowercase()}")
                            ) {
                                Text(mode.label)
                            }
                        }
                    }
                }

                if (state.topMode == InsightsTopMode.STATISTICS) {
                    // Dual Tabs: Pomodoro & Task
                    item(key = "statistics_tabs") {
                        PrimaryTabRow(
                            selectedTabIndex = state.statsTab.ordinal,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            StatisticsSubTab.entries.forEach { tab ->
                                Tab(
                                    selected = state.statsTab == tab,
                                    onClick = { viewModel.setStatsTab(tab) },
                                    text = { Text(tab.label) },
                                    modifier = Modifier.testTag("insights_stats_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (state.statsTab == StatisticsSubTab.POMODORO) {
                        item(key = "pomo_kpi") {
                            ThreeMetricKpiCard(
                                metrics = listOf(
                                    "Total Focus" to "%.1fh".format(state.totalFocusHours),
                                    "This Week" to "%.1fh".format(state.weekFocusHours),
                                    "Today" to "%.1fh".format(state.todayFocusHours)
                                )
                            )
                        }
                        item(key = "pomo_gantt") {
                            PomodoroGanttChartCard(rows = state.ganttDays)
                        }
                        item(key = "pomo_monthly_calendar") {
                            MonthlyGoalRingCalendarCard(
                                state = state.monthlyCalendar,
                                onPreviousMonth = { viewModel.shiftCalendarMonth(-1) },
                                onNextMonth = { viewModel.shiftCalendarMonth(1) },
                                onEditGoalClick = { showGoalDialog = true }
                            )
                        }
                        item(key = "pomo_history") {
                            HistoricalBarChartCard(
                                title = "Focus Time History",
                                series = state.focusHistory,
                                barColor = MaterialTheme.colorScheme.primary,
                                onSelectGranularity = viewModel::setFocusBarGranularity,
                                testTagPrefix = "focus_history"
                            )
                        }
                    } else {
                        item(key = "task_kpi") {
                            ThreeMetricKpiCard(
                                metrics = listOf(
                                    "Total Done" to state.totalCompletedTasks.toString(),
                                    "This Week" to state.weekCompletedTasks.toString(),
                                    "Today" to state.todayCompletedTasks.toString()
                                )
                            )
                        }
                        item(key = "task_breakdown") {
                            FocusTimeBreakdownCard(
                                granularity = state.breakdownGranularity,
                                dateLabel = state.breakdownDateLabel,
                                showTasks = state.breakdownShowTasks,
                                items = state.breakdownItems,
                                stealthModeEnabled = state.preferences.stealthRedactionMode,
                                onSelectGranularity = viewModel::setBreakdownGranularity,
                                onPrevPeriod = { viewModel.shiftBreakdownPeriod(-1) },
                                onNextPeriod = { viewModel.shiftBreakdownPeriod(1) },
                                onToggleShowTasks = viewModel::setBreakdownShowTasks
                            )
                        }
                        item(key = "task_donut") {
                            ProjectDonutChartCard(
                                slices = state.donutSlices,
                                totalMinutes = state.donutTotalMinutes,
                                stealthModeEnabled = state.preferences.stealthRedactionMode
                            )
                        }
                        item(key = "task_history") {
                            HistoricalBarChartCard(
                                title = "Completed Tasks History",
                                series = state.tasksHistory,
                                barColor = MaterialTheme.colorScheme.tertiary,
                                onSelectGranularity = viewModel::setTaskBarGranularity,
                                testTagPrefix = "tasks_history"
                            )
                        }
                    }
                } else {
                    // REPORTS MODE
                    item(key = "report_period_selector") {
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("report_period_selector")
                        ) {
                            ReportPeriod.entries.forEachIndexed { idx, period ->
                                SegmentedButton(
                                    selected = state.reportPeriod == period,
                                    onClick = { viewModel.setReportPeriod(period) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = ReportPeriod.entries.size
                                    ),
                                    modifier = Modifier.testTag("report_period_${period.name.lowercase()}")
                                ) {
                                    Text(period.label, maxLines = 1)
                                }
                            }
                        }
                    }

                    if (state.reportPeriod != ReportPeriod.TOTAL) {
                        item(key = "report_date_nav") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { viewModel.shiftReportPeriod(-1) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("report_prev_period_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous period")
                                }
                                Text(
                                    text = state.report.periodHeadline,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                IconButton(
                                    onClick = { viewModel.shiftReportPeriod(1) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("report_next_period_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next period")
                                }
                            }
                        }
                    }

                    // Period-over-period KPI cards
                    item(key = "report_kpis") {
                        val masked = state.reportPrivacyMasked || state.preferences.stealthRedactionMode
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ReportDeltaKpiCard(
                                title = "Focus Time",
                                value = if (masked) "••h ••m" else formatDurationCompact(state.report.focusMinutes),
                                deltaLabel = state.report.focusDeltaLabel,
                                positive = state.report.focusDeltaPositive,
                                modifier = Modifier.weight(1f)
                            )
                            ReportDeltaKpiCard(
                                title = "Completed Tasks",
                                value = if (masked) "••" else state.report.completedTasks.toString(),
                                deltaLabel = state.report.tasksDeltaLabel,
                                positive = state.report.tasksDeltaPositive,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Circadian Focus Periods Strip
                    item(key = "report_circadian") {
                        CircadianFocusStripCard(hourlyMinutes = state.report.hourlyFocusMinutes)
                    }

                    // Focus Time Distribution Card with Privacy Eye Toggle
                    item(key = "report_distribution") {
                        ReportDistributionCard(
                            items = state.report.distributionItems,
                            privacyMasked = state.reportPrivacyMasked || state.preferences.stealthRedactionMode,
                            onTogglePrivacy = viewModel::toggleReportPrivacyMask
                        )
                    }

                    // Goal Achievement Card
                    item(key = "report_goal_achievement") {
                        GoalAchievementReportCard(
                            report = state.report,
                            onEditGoal = { showGoalDialog = true }
                        )
                    }

                    // Total Lifetime Achievement Poster Card
                    item(key = "report_lifetime_poster") {
                        LifetimeAchievementPosterCard(
                            report = state.report,
                            masked = state.reportPrivacyMasked || state.preferences.stealthRedactionMode
                        )
                    }
                }
            }
        }
    }

    if (showGoalDialog) {
        EditDailyGoalDialog(
            currentMinutes = state.preferences.dailyFocusGoalMinutes,
            onDismiss = { showGoalDialog = false },
            onConfirm = { newMinutes ->
                viewModel.updateDailyFocusGoalMinutes(newMinutes)
                showGoalDialog = false
            }
        )
    }
}

@Composable
private fun ThreeMetricKpiCard(metrics: List<Pair<String, String>>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SundialExpressiveShapes.asymmetricHero,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            metrics.forEach { (label, value) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = value,
                        style = SundialTabularStyles.kpiMetric,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusTimeBreakdownCard(
    granularity: ChartGranularity,
    dateLabel: String,
    showTasks: Boolean,
    items: List<BreakdownBarItem>,
    stealthModeEnabled: Boolean,
    onSelectGranularity: (ChartGranularity) -> Unit,
    onPrevPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onToggleShowTasks: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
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
                    text = "Focus Time Breakdown",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Show Tasks",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = showTasks,
                        onCheckedChange = onToggleShowTasks,
                        modifier = Modifier.testTag("breakdown_show_tasks_toggle")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ChartGranularity.entries.forEach { gran ->
                    FilterChip(
                        selected = granularity == gran,
                        onClick = { onSelectGranularity(gran) },
                        label = { Text(gran.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("breakdown_gran_${gran.name.lowercase()}")
                    )
                }
            }

            // Date navigator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevPeriod,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous range")
                }
                Text(text = dateLabel, style = MaterialTheme.typography.titleSmall)
                IconButton(
                    onClick = onNextPeriod,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next range")
                }
            }

            if (items.isEmpty()) {
                Text(
                    text = "No focus sessions recorded for this period.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.take(8).forEachIndexed { idx, item ->
                    val displayName = if (stealthModeEnabled) {
                        if (item.isProject) "Private Project #${idx + 1}" else "Private Task #${idx + 1}"
                    } else {
                        item.label
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(item.colorHex))
                                )
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = formatDurationCompact(item.minutes),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { item.shareFraction.coerceIn(0.02f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = parseHexColor(item.colorHex),
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportDeltaKpiCard(
    title: String,
    value: String,
    deltaLabel: String,
    positive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = SundialExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = SundialTabularStyles.kpiMetric,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = SundialExpressiveShapes.pill,
                color = if (positive) {
                    MaterialTheme.colorScheme.tertiaryContainer
                } else {
                    MaterialTheme.colorScheme.errorContainer
                },
                contentColor = if (positive) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onErrorContainer
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (positive) Icons.Filled.TrendingUp else Icons.Filled.TrendingDown,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(text = deltaLabel, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ReportDistributionCard(
    items: List<BreakdownBarItem>,
    privacyMasked: Boolean,
    onTogglePrivacy: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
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
                    text = "Focus Time Distribution",
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(
                    onClick = onTogglePrivacy,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("report_privacy_eye_toggle")
                ) {
                    Icon(
                        imageVector = if (privacyMasked) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (privacyMasked) "Reveal project values" else "Mask project values"
                    )
                }
            }

            if (items.isEmpty()) {
                Text(
                    text = "No focus blocks recorded in this period.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.take(6).forEachIndexed { idx, item ->
                    val label = if (privacyMasked) "Confidential Studio #${idx + 1}" else item.label
                    val value = if (privacyMasked) {
                        "••m (••%)"
                    } else {
                        "${formatDurationCompact(item.minutes)} (${(item.shareFraction * 100f).roundToInt()}%)"
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = value,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { item.shareFraction.coerceIn(0.03f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = parseHexColor(item.colorHex),
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalAchievementReportCard(
    report: ReportSnapshot,
    onEditGoal: () -> Unit
) {
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val activeColor = MaterialTheme.colorScheme.primary
    val metColor = MaterialTheme.colorScheme.tertiary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SundialExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Goal Achievement", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onEditGoal) {
                    Text("Daily Target: ${formatDurationCompact(report.dailyGoalMinutes)}")
                }
            }

            if (report.period == ReportPeriod.DAILY || report.period == ReportPeriod.TOTAL) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Box(
                        modifier = Modifier.size(96.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val stroke = 10.dp.toPx()
                            val inset = stroke / 2f
                            val sz = Size(size.width - stroke, size.height - stroke)
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = sz,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = if (report.dailyGoalProgress >= 1f) metColor else activeColor,
                                startAngle = -90f,
                                sweepAngle = 360f * report.dailyGoalProgress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = sz,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = "${(report.dailyGoalProgress * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${formatDurationCompact(report.focusMinutes)} focused",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (report.dailyGoalProgress >= 1f) {
                                "Daily focus rhythm reached."
                            } else {
                                "Stay steady toward your ${formatDurationCompact(report.dailyGoalMinutes)} daily target."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    report.weeklyGoalRings.forEach { day ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val stroke = 4.dp.toPx()
                                    val inset = stroke / 2f
                                    val sz = Size(size.width - stroke, size.height - stroke)
                                    drawArc(
                                        color = trackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = sz,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    if (day.progressFraction > 0f) {
                                        drawArc(
                                            color = if (day.goalMet) metColor else activeColor,
                                            startAngle = -90f,
                                            sweepAngle = 360f * day.progressFraction,
                                            useCenter = false,
                                            topLeft = Offset(inset, inset),
                                            size = sz,
                                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                                        )
                                    }
                                }
                                Text(
                                    text = "${(day.progressFraction * 100).toInt()}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Text(
                                text = day.shortDay,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LifetimeAchievementPosterCard(
    report: ReportSnapshot,
    masked: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = SundialExpressiveShapes.asymmetricHero,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Lifetime Studio Achievements",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PosterStatCell(
                    label = "Focus Time",
                    value = if (masked) "••h" else formatDurationCompact(report.lifetimeFocusMinutes),
                    modifier = Modifier.weight(1f)
                )
                PosterStatCell(
                    label = "Completed Tasks",
                    value = if (masked) "••" else report.lifetimeCompletedTasks.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PosterStatCell(
                    label = "Pomodoros",
                    value = if (masked) "••" else report.lifetimePomodoros.toString(),
                    modifier = Modifier.weight(1f)
                )
                PosterStatCell(
                    label = "Days Focused",
                    value = if (masked) "••" else report.lifetimeFocusDays.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PosterStatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = SundialTabularStyles.kpiMetric,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReportsExportBottomBar(
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    Surface(
        tonalElevation = 4.dp,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onSave,
                shape = SundialExpressiveShapes.pill,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("report_save_png_button")
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save")
            }
            Button(
                onClick = onShare,
                shape = SundialExpressiveShapes.pill,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("report_share_png_button")
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share")
            }
        }
    }
}

@Composable
private fun EditDailyGoalDialog(
    currentMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var sliderMinutes by remember { mutableFloatStateOf(currentMinutes.coerceIn(30, 600).toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Focus Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = formatDurationCompact(sliderMinutes.roundToInt()),
                    style = SundialTabularStyles.kpiMetric,
                    color = MaterialTheme.colorScheme.primary
                )
                Slider(
                    value = sliderMinutes,
                    onValueChange = { sliderMinutes = (it / 15f).roundToInt() * 15f },
                    valueRange = 30f..600f,
                    steps = 37
                )
                Text(
                    text = "Used across your monthly ring calendar, daily reports, and home-screen widgets.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(sliderMinutes.roundToInt()) }) {
                Text("Save Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

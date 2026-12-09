package com.studio.sundial.ui.calendar

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.studio.sundial.data.local.PomodoroSessionEntity
import com.studio.sundial.data.local.ScheduleBlockEntity
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.ui.components.composeColor
import com.studio.sundial.ui.components.redactIfStealth
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import com.studio.sundial.ui.theme.SundialTabularStyles
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

private val HOUR_SLOT_HEIGHT = 64.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScheduleScreen(
    onNavigateBack: () -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onStartFocusSession: () -> Unit,
    viewModel: CalendarViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val timelineScroll = rememberScrollState()

    var showQuickScheduleDialog by remember { mutableStateOf(false) }
    var quickScheduleHour by remember { mutableIntStateOf(9) }

    // Drag-and-drop state for unscheduled tasks -> hourly slots in Scheduled column
    var draggingTask by remember { mutableStateOf<TaskWithDetails?>(null) }
    var dragFingerRootOffset by remember { mutableStateOf(Offset.Zero) }
    var timelineRootTopY by remember { mutableStateOf(0f) }
    var rootBoxOrigin by remember { mutableStateOf(Offset.Zero) }

    val hourHeightPx = with(density) { HOUR_SLOT_HEIGHT.toPx() }
    val hoveredHour: Int? = if (draggingTask != null && hourHeightPx > 0f) {
        val relativeY = (dragFingerRootOffset.y - timelineRootTopY) + timelineScroll.value
        (relativeY / hourHeightPx).toInt().coerceIn(0, 23)
    } else {
        null
    }

    // Auto-scroll timeline near 08:00 on initial entry
    LaunchedEffect(Unit) {
        val targetPx = with(density) { (HOUR_SLOT_HEIGHT * 8).roundToPx() }
        timelineScroll.scrollTo(targetPx)
    }

    val monthTitle = remember(uiState.selectedDate) {
        uiState.selectedDate.format(DateTimeFormatter.ofPattern("MMM yyyy"))
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                title = {
                    Row(
                        modifier = Modifier
                            .clip(SundialExpressiveShapes.pill)
                            .clickable(onClick = viewModel::toggleMonthExpanded)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("calendar_month_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Icon(
                            imageVector = if (uiState.isMonthExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle full month view"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = viewModel::toggleUnscheduledDrawer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_unscheduled_drawer_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ViewSidebar,
                            contentDescription = stringResource(R.string.calendar_unscheduled_drawer),
                            tint = if (uiState.isUnscheduledDrawerOpen) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                val icsText = viewModel.exportCalendarIcs()
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/calendar"
                                    putExtra(Intent.EXTRA_SUBJECT, "Sundial Schedule ($monthTitle)")
                                    putExtra(Intent.EXTRA_TEXT, icsText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Sundial .ics Calendar"))
                                }.onFailure {
                                    snackbarHostState.showSnackbar("ICS calendar generated (${icsText.length} bytes)")
                                }
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_export_ics_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.IosShare,
                            contentDescription = stringResource(R.string.calendar_export_ics)
                        )
                    }
                    IconButton(
                        onClick = {
                            quickScheduleHour = LocalTime.now().hour.coerceIn(7, 21)
                            showQuickScheduleDialog = true
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("calendar_quick_schedule_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.calendar_quick_schedule)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .onGloballyPositioned { coords ->
                    rootBoxOrigin = coords.positionInRoot()
                }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Collapsible Week-to-Full-Month Calendar Header
                CollapsibleCalendarHeader(
                    selectedDate = uiState.selectedDate,
                    isMonthExpanded = uiState.isMonthExpanded,
                    datesWithBlocks = uiState.datesWithBlocksInMonth,
                    onSelectDate = viewModel::selectDate,
                    onShiftMonth = viewModel::shiftMonth
                )

                HorizontalDivider()

                // Column Labels (Scheduled vs Completed)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(Modifier.width(54.dp))
                    Text(
                        text = "${stringResource(R.string.calendar_scheduled_col)} (${uiState.schedule.scheduledBlocks.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${stringResource(R.string.calendar_completed_col)} (${uiState.schedule.completedSessions.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider()

                // 2. Dual-Column 00:00–24:00 Hourly Timeline
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            timelineRootTopY = coords.positionInRoot().y
                        }
                ) {
                    DualColumnHourlyTimeline(
                        selectedDate = uiState.selectedDate,
                        scheduledBlocks = uiState.schedule.scheduledBlocks,
                        completedSessions = uiState.schedule.completedSessions,
                        tasksById = uiState.allTasksById,
                        stealthModeEnabled = preferences.stealthRedactionMode,
                        scrollState = timelineScroll,
                        hoveredDropHour = hoveredHour,
                        onTapEmptyHour = { hour ->
                            quickScheduleHour = hour
                            showQuickScheduleDialog = true
                        },
                        onTapBlock = { taskId -> onOpenTaskDetail(taskId) },
                        onPlayTask = { task ->
                            viewModel.startFocusForTask(task)
                            onStartFocusSession()
                        },
                        onRemoveBlock = viewModel::removeBlock
                    )
                }
            }

            // 3. Collapsible Slide-Out Unscheduled Task Drawer (Long-press & Drag onto hourly slots)
            AnimatedVisibility(
                visible = uiState.isUnscheduledDrawerOpen,
                enter = slideInHorizontally { it },
                exit = slideOutHorizontally { it },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(268.dp)
            ) {
                UnscheduledTasksSlideDrawer(
                    tasks = uiState.unscheduledDrawerTasks,
                    filter = uiState.drawerFilter,
                    stealthModeEnabled = preferences.stealthRedactionMode,
                    onSelectFilter = viewModel::setDrawerFilter,
                    onClose = { viewModel.setUnscheduledDrawerOpen(false) },
                    onQuickTapSchedule = { task ->
                        viewModel.scheduleTaskBlock(task.task.id, LocalTime.now().hour.coerceIn(7, 21) * 60)
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Scheduled \"${task.task.title}\"")
                        }
                    },
                    onDragStart = { task, startRoot ->
                        draggingTask = task
                        dragFingerRootOffset = startRoot
                    },
                    onDragDelta = { delta ->
                        dragFingerRootOffset += delta
                    },
                    onDragEnd = {
                        val droppedTask = draggingTask
                        val targetHour = hoveredHour
                        draggingTask = null
                        if (droppedTask != null && targetHour != null) {
                            viewModel.scheduleTaskBlock(droppedTask.task.id, targetHour * 60)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    "Scheduled \"${droppedTask.task.title}\" at %02d:00".format(targetHour)
                                )
                            }
                        }
                    },
                    onDragCancel = { draggingTask = null }
                )
            }

            // Floating drag ghost while long-press dragging an unscheduled task
            draggingTask?.let { dragged ->
                val localOffset = dragFingerRootOffset - rootBoxOrigin
                Surface(
                    shape = SundialExpressiveShapes.cardCompact,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    tonalElevation = 8.dp,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (localOffset.x - 100f).roundToInt(),
                                y = (localOffset.y - 36f).roundToInt()
                            )
                        }
                        .width(200.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = hoveredHour?.let { "Drop at %02d:00".format(it) } ?: "Drag onto timeline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = redactIfStealth(dragged.task.title, preferences.stealthRedactionMode),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showQuickScheduleDialog) {
        QuickScheduleDialog(
            initialHour = quickScheduleHour,
            tasks = uiState.allTasksById.values.filter { !it.task.isCompleted },
            stealthModeEnabled = preferences.stealthRedactionMode,
            onDismiss = { showQuickScheduleDialog = false },
            onSchedule = { taskId, hour, durationMin ->
                viewModel.scheduleTaskBlock(taskId, hour * 60, durationMin)
                showQuickScheduleDialog = false
            }
        )
    }
}

@Composable
private fun CollapsibleCalendarHeader(
    selectedDate: LocalDate,
    isMonthExpanded: Boolean,
    datesWithBlocks: Set<LocalDate>,
    onSelectDate: (LocalDate) -> Unit,
    onShiftMonth: (Long) -> Unit
) {
    val weekdayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")
    val today = LocalDate.now()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isMonthExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onShiftMonth(-1) }) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        style = MaterialTheme.typography.titleSmall
                    )
                    IconButton(onClick = { onShiftMonth(1) }) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayHeaders.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            AnimatedContent(
                targetState = isMonthExpanded,
                label = "calendar_week_month_switch"
            ) { expanded ->
                if (!expanded) {
                    val monday = selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        (0L..6L).forEach { offset ->
                            val day = monday.plusDays(offset)
                            CalendarDayCell(
                                date = day,
                                isSelected = day == selectedDate,
                                isToday = day == today,
                                hasBlocks = day in datesWithBlocks,
                                isCurrentMonth = true,
                                onClick = { onSelectDate(day) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    val ym = YearMonth.from(selectedDate)
                    val firstDay = ym.atDay(1)
                    val leadingEmpty = firstDay.dayOfWeek.value - 1
                    val daysInMonth = ym.lengthOfMonth()
                    val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7
                    val weeks = totalCells / 7

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(weeks) { weekIdx ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                repeat(7) { dowIdx ->
                                    val cellIndex = weekIdx * 7 + dowIdx
                                    val dayOfMonth = cellIndex - leadingEmpty + 1
                                    if (dayOfMonth in 1..daysInMonth) {
                                        val date = ym.atDay(dayOfMonth)
                                        CalendarDayCell(
                                            date = date,
                                            isSelected = date == selectedDate,
                                            isToday = date == today,
                                            hasBlocks = date in datesWithBlocks,
                                            isCurrentMonth = true,
                                            onClick = { onSelectDate(date) },
                                            modifier = Modifier.weight(1f)
                                        )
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
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    hasBlocks: Boolean,
    isCurrentMonth: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(SundialExpressiveShapes.cardCompact)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = when {
                isSelected -> MaterialTheme.colorScheme.primary
                isToday -> MaterialTheme.colorScheme.primaryContainer
                else -> Color.Transparent
            },
            contentColor = when {
                isSelected -> MaterialTheme.colorScheme.onPrimary
                isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                isCurrentMonth -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "${date.dayOfMonth}",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (hasBlocks) MaterialTheme.colorScheme.primary else Color.Transparent)
        )
    }
}

@Composable
private fun DualColumnHourlyTimeline(
    selectedDate: LocalDate,
    scheduledBlocks: List<ScheduleBlockEntity>,
    completedSessions: List<PomodoroSessionEntity>,
    tasksById: Map<Long, TaskWithDetails>,
    stealthModeEnabled: Boolean,
    scrollState: androidx.compose.foundation.ScrollState,
    hoveredDropHour: Int?,
    onTapEmptyHour: (Int) -> Unit,
    onTapBlock: (Long) -> Unit,
    onPlayTask: (TaskWithDetails) -> Unit,
    onRemoveBlock: (Long) -> Unit
) {
    val totalHeight = HOUR_SLOT_HEIGHT * 24
    val isToday = selectedDate == LocalDate.now()
    val nowTime = remember(selectedDate) { LocalTime.now() }
    val nowOffsetDp = HOUR_SLOT_HEIGHT * ((nowTime.hour * 60 + nowTime.minute) / 60f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
        ) {
            // Background 24 hourly grid rows
            Column(modifier = Modifier.fillMaxSize()) {
                for (hour in 0 until 24) {
                    val isDropTarget = hoveredDropHour == hour
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(HOUR_SLOT_HEIGHT)
                            .background(
                                if (isDropTarget) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                } else {
                                    Color.Transparent
                                }
                            )
                    ) {
                        Text(
                            text = "%02d:00".format(hour),
                            style = SundialTabularStyles.chartAxisLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .width(54.dp)
                                .padding(top = 4.dp, start = 8.dp)
                        )
                        // Left Scheduled column empty slot tap target
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable { onTapEmptyHour(hour) }
                        )
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        // Right Completed column cell
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
            }

            // Overlay dual columns for Scheduled (left) and Completed (right) blocks
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 54.dp)
            ) {
                // Left Column: Scheduled Blocks
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    scheduledBlocks.forEach { block ->
                        val taskDetails = tasksById[block.taskId]
                        val topOffset = HOUR_SLOT_HEIGHT * (block.startMinuteOfDay / 60f)
                        val blockHeight = (HOUR_SLOT_HEIGHT * (block.durationMinutes / 60f)).coerceAtLeast(46.dp)
                        val priorityColor = (taskDetails?.task?.priority)
                            ?.composeColor(MaterialTheme.colorScheme.primary)
                            ?: MaterialTheme.colorScheme.primary

                        Surface(
                            onClick = { onTapBlock(block.taskId) },
                            shape = SundialExpressiveShapes.cardCompact,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, priorityColor.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .offset(y = topOffset)
                                .height(blockHeight)
                                .testTag("calendar_scheduled_block_${block.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Priority color stripe
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .fillMaxHeight()
                                        .background(priorityColor)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = redactIfStealth(
                                            taskDetails?.task?.title ?: "Scheduled Focus",
                                            stealthModeEnabled
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "%02d:%02d · %dm".format(
                                            block.startMinuteOfDay / 60,
                                            block.startMinuteOfDay % 60,
                                            block.durationMinutes
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (taskDetails != null) {
                                    IconButton(
                                        onClick = { onPlayTask(taskDetails) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Start focus on scheduled block",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onRemoveBlock(block.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove block",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Right Column: Completed Focus Sessions
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val zone = ZoneId.systemDefault()
                    completedSessions.forEach { session ->
                        val startTime = Instant.ofEpochMilli(session.startTimeMillis).atZone(zone).toLocalTime()
                        val startMin = startTime.hour * 60 + startTime.minute
                        val durMin = (session.durationSeconds / 60).coerceAtLeast(15)
                        val topOffset = HOUR_SLOT_HEIGHT * (startMin / 60f)
                        val blockHeight = (HOUR_SLOT_HEIGHT * (durMin / 60f)).coerceAtLeast(44.dp)
                        val title = session.taskId?.let { tasksById[it]?.task?.title } ?: "Focus Session"

                        Surface(
                            shape = SundialExpressiveShapes.cardCompact,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .offset(y = topOffset)
                                .height(blockHeight)
                                .testTag("calendar_completed_session_${session.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = redactIfStealth(title, stealthModeEnabled),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${durMin}m · +${session.sunlightEarnedGrams}g",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            // Current-time hairline indicator when viewing Today
            if (isToday) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.error,
                    thickness = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = nowOffsetDp)
                )
            }
        }
    }
}

@Composable
private fun UnscheduledTasksSlideDrawer(
    tasks: List<TaskWithDetails>,
    filter: CalendarDrawerFilter,
    stealthModeEnabled: Boolean,
    onSelectFilter: (CalendarDrawerFilter) -> Unit,
    onClose: () -> Unit,
    onQuickTapSchedule: (TaskWithDetails) -> Unit,
    onDragStart: (TaskWithDetails, Offset) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    var filterMenuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxSize()
            .testTag("calendar_unscheduled_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Surface(
                        onClick = { filterMenuExpanded = true },
                        shape = SundialExpressiveShapes.pill,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(filter.label, style = MaterialTheme.typography.labelLarge)
                            Icon(Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                    DropdownMenu(
                        expanded = filterMenuExpanded,
                        onDismissRequest = { filterMenuExpanded = false }
                    ) {
                        CalendarDrawerFilter.entries.forEach { f ->
                            DropdownMenuItem(
                                text = { Text(f.label) },
                                onClick = {
                                    onSelectFilter(f)
                                    filterMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close unscheduled drawer")
                }
            }

            Text(
                text = "Long-press & drag onto any hour slot",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            if (tasks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No unscheduled tasks in ${filter.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(tasks, key = { it.task.id }) { item ->
                        var itemOrigin by remember { mutableStateOf(Offset.Zero) }
                        val priorityColor = item.task.priority.composeColor(MaterialTheme.colorScheme.primary)
                        Surface(
                            shape = SundialExpressiveShapes.cardCompact,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, priorityColor.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    itemOrigin = coords.positionInRoot()
                                }
                                .pointerInput(item.task.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { startLocal ->
                                            onDragStart(item, itemOrigin + startLocal)
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            onDragDelta(dragAmount)
                                        },
                                        onDragEnd = { onDragEnd() },
                                        onDragCancel = { onDragCancel() }
                                    )
                                }
                                .testTag("drawer_drag_task_${item.task.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.DragIndicator,
                                    contentDescription = "Drag to schedule",
                                    tint = priorityColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = redactIfStealth(item.task.title, stealthModeEnabled),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.task.estimatedPomodoros} 🍅",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = { onQuickTapSchedule(item) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = "Quick schedule task",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickScheduleDialog(
    initialHour: Int,
    tasks: List<TaskWithDetails>,
    stealthModeEnabled: Boolean,
    onDismiss: () -> Unit,
    onSchedule: (taskId: Long, hour: Int, durationMinutes: Int) -> Unit
) {
    var selectedTaskId by remember(tasks) { mutableStateOf(tasks.firstOrNull()?.task?.id) }
    var hour by remember(initialHour) { mutableIntStateOf(initialHour.coerceIn(0, 23)) }
    var duration by remember { mutableIntStateOf(50) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick Schedule Block") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Start Hour", style = MaterialTheme.typography.titleSmall)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (hour > 0) hour-- }) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "Earlier hour")
                        }
                        Text("%02d:00".format(hour), style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { if (hour < 23) hour++ }) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Later hour")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(25, 50, 75, 90).forEach { mins ->
                        Surface(
                            onClick = { duration = mins },
                            shape = SundialExpressiveShapes.pill,
                            color = if (duration == mins) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "${mins}m",
                                style = MaterialTheme.typography.labelMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                HorizontalDivider()

                if (tasks.isEmpty()) {
                    Text(
                        text = "Add a task in the Tasks tab first to schedule time blocks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(tasks, key = { it.task.id }) { item ->
                            val picked = item.task.id == selectedTaskId
                            Surface(
                                onClick = { selectedTaskId = item.task.id },
                                shape = SundialExpressiveShapes.cardCompact,
                                color = if (picked) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = redactIfStealth(item.task.title, stealthModeEnabled),
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = { selectedTaskId?.let { onSchedule(it, hour, duration) } },
                enabled = selectedTaskId != null
            ) {
                Text("Schedule")
            }
        }
    )
}

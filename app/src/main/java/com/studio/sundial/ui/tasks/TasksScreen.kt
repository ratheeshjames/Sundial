package com.studio.sundial.ui.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.studio.sundial.data.local.RecurrenceRule
import com.studio.sundial.data.local.SubtaskEntity
import com.studio.sundial.data.local.TaskSortOrder
import com.studio.sundial.data.local.TaskWithDetails
import com.studio.sundial.ui.components.composeColor
import com.studio.sundial.ui.components.formatDurationCompact
import com.studio.sundial.ui.components.formatMinutesAsHhMm
import com.studio.sundial.ui.components.parseHexColor
import com.studio.sundial.ui.components.redactIfStealth
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import com.studio.sundial.ui.theme.SundialTabularStyles
import kotlinx.coroutines.launch

private enum class CategoryDialogMode { FOLDER, PROJECT, TAG }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    onOpenSettings: () -> Unit,
    onOpenCalendarSchedule: () -> Unit,
    onOpenTaskDetail: (Long) -> Unit,
    onStartFocusSession: () -> Unit,
    viewModel: TasksViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var showInlineComposer by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSortSubmenu by remember { mutableStateOf(false) }
    var categoryDialogMode by remember { mutableStateOf<CategoryDialogMode?>(null) }
    var projectDialogFolderId by remember { mutableStateOf<Long?>(null) }
    val expandedTaskIds = remember { mutableStateMapOf<Long, Boolean>() }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            TasksNavigationDrawerSheet(
                uiState = uiState,
                onSelectScope = { scope ->
                    viewModel.selectScope(scope)
                    coroutineScope.launch { drawerState.close() }
                },
                onToggleFolderExpanded = viewModel::toggleFolderExpanded,
                onRequestCreateFolder = {
                    categoryDialogMode = CategoryDialogMode.FOLDER
                },
                onRequestCreateProject = { folderId ->
                    projectDialogFolderId = folderId
                    categoryDialogMode = CategoryDialogMode.PROJECT
                },
                onRequestCreateTag = {
                    categoryDialogMode = CategoryDialogMode.TAG
                },
                onOpenCalendar = {
                    coroutineScope.launch { drawerState.close() }
                    onOpenCalendarSchedule()
                },
                onOpenSettings = {
                    coroutineScope.launch { drawerState.close() }
                    onOpenSettings()
                }
            )
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = uiState.scope.label,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { coroutineScope.launch { drawerState.open() } },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tasks_drawer_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = stringResource(R.string.tasks_menu_open)
                            )
                        }
                    },
                    actions = {
                        FilledTonalIconToggleButton(
                            checked = preferences.stealthRedactionMode,
                            onCheckedChange = { viewModel.toggleStealthMode() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tasks_stealth_toggle")
                        ) {
                            Icon(
                                imageVector = if (preferences.stealthRedactionMode) {
                                    Icons.Filled.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = "Toggle stealth mode"
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("tasks_overflow_menu_button")
                            ) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Task options")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = {
                                    showOverflowMenu = false
                                    showSortSubmenu = false
                                }
                            ) {
                                if (!showSortSubmenu) {
                                    DropdownMenuItem(
                                        text = { Text("${stringResource(R.string.tasks_sort_by)} (${uiState.sortOrder.label})") },
                                        leadingIcon = { Icon(Icons.Filled.Sort, contentDescription = null) },
                                        onClick = { showSortSubmenu = true }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (uiState.isSelectionMode) "Exit Batch Edit"
                                                else stringResource(R.string.tasks_batch_edit)
                                            )
                                        },
                                        leadingIcon = { Icon(Icons.Filled.Checklist, contentDescription = null) },
                                        onClick = {
                                            showOverflowMenu = false
                                            if (uiState.isSelectionMode) viewModel.exitSelectionMode()
                                            else viewModel.enterSelectionMode()
                                        }
                                    )
                                } else {
                                    TaskSortOrder.entries.forEach { order ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (order == uiState.sortOrder) "✓ ${order.label}" else order.label
                                                )
                                            },
                                            onClick = {
                                                viewModel.setSortOrder(order)
                                                showSortSubmenu = false
                                                showOverflowMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                when {
                    uiState.isSelectionMode -> {
                        BatchEditBottomBar(
                            selectedCount = uiState.selectedTaskIds.size,
                            tags = uiState.tags,
                            projects = uiState.projects,
                            onAddTag = viewModel::batchAddTag,
                            onRemoveTag = viewModel::batchRemoveTag,
                            onShiftDueDays = viewModel::batchShiftDueDates,
                            onSetPomodoros = viewModel::batchSetEstimatedPomodoros,
                            onMoveProject = viewModel::batchMoveProject,
                            onDeleteSelected = viewModel::batchDeleteSelected,
                            onCancelSelection = viewModel::exitSelectionMode
                        )
                    }
                    showInlineComposer -> {
                        InlineTaskComposerSurface(
                            projects = uiState.projects,
                            tags = uiState.tags,
                            parsePreview = viewModel::parsePreview,
                            onSubmit = viewModel::addInlineTask,
                            onDismiss = { showInlineComposer = false }
                        )
                    }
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
                        top = 6.dp,
                        bottom = 112.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Global Command SearchBar + Combinable Filter Chips
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = SundialExpressiveShapes.pill,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SearchBarDefaults.InputField(
                                    query = uiState.searchQuery,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onSearch = {},
                                    expanded = false,
                                    onExpandedChange = {},
                                    placeholder = { Text(stringResource(R.string.tasks_search_placeholder)) },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (uiState.searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("tasks_search_input")
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(TaskQuickFilter.entries, key = { it.name }) { filter ->
                                    FilterChip(
                                        selected = filter in uiState.activeFilters,
                                        onClick = { viewModel.toggleQuickFilter(filter) },
                                        label = { Text(filter.label) },
                                        modifier = Modifier.testTag("tasks_filter_${filter.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    // 2. 4-Metric KPI Header Card
                    item {
                        TasksKpiHeaderCard(kpi = uiState.kpi)
                    }

                    // 3. Inline "+ Add a task..." trigger bar
                    item {
                        Surface(
                            onClick = { showInlineComposer = true },
                            shape = SundialExpressiveShapes.cardCompact,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("tasks_add_inline_trigger")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.tasks_add_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 4. Grouped Incomplete Task Cards
                    if (uiState.groupedIncomplete.isEmpty()) {
                        item {
                            Surface(
                                shape = SundialExpressiveShapes.card,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text("No matching active tasks", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Tap '+ Add a task…' above with natural language like !high #study ~3 tomorrow 9am.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        uiState.groupedIncomplete.forEach { section ->
                            item(key = "header_${section.key}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        section.accentHex?.let { hex ->
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(parseHexColor(hex), CircleShape)
                                            )
                                        }
                                        Text(
                                            text = "${
                                                redactIfStealth(
                                                    section.title,
                                                    preferences.stealthRedactionMode,
                                                    isProject = true
                                                )
                                            } • ${formatDurationCompact(section.rolledUpMinutes)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = "${section.tasks.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            items(section.tasks, key = { it.task.id }) { item ->
                                val isExpanded = expandedTaskIds[item.task.id] == true
                                SwipeableTaskCard(
                                    taskWithDetails = item,
                                    stealthModeEnabled = preferences.stealthRedactionMode,
                                    isSelectionMode = uiState.isSelectionMode,
                                    isSelected = item.task.id in uiState.selectedTaskIds,
                                    isSubtasksExpanded = isExpanded,
                                    onToggleSubtasksExpanded = {
                                        expandedTaskIds[item.task.id] = !isExpanded
                                    },
                                    onToggleSelection = { viewModel.toggleTaskSelection(item.task.id) },
                                    onOpenDetail = { onOpenTaskDetail(item.task.id) },
                                    onToggleComplete = {
                                        val previous = item.task.isCompleted
                                        viewModel.toggleTaskCompleted(item)
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            val result = snackbarHostState.showSnackbar(
                                                message = if (!previous) "Completed \"${item.task.title}\"" else "Marked incomplete",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                viewModel.undoTaskCompletion(item.task.id, previous)
                                            }
                                        }
                                    },
                                    onStartFocus = { subtaskTitle ->
                                        viewModel.startFocusOnTask(item, subtaskTitle)
                                        onStartFocusSession()
                                    },
                                    onToggleSubtask = viewModel::toggleSubtask,
                                    onScheduleToday = {
                                        viewModel.scheduleTaskToday(item)
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Scheduled for Today")
                                        }
                                    },
                                    onCyclePriority = { viewModel.cycleTaskPriority(item) },
                                    onDelete = {
                                        viewModel.deleteTask(item)
                                        coroutineScope.launch {
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            val result = snackbarHostState.showSnackbar(
                                                message = "Deleted \"${item.task.title}\"",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                viewModel.restoreDeletedTask(item)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // 5. Collapsible Show / Hide Completed Tasks Accordion
                    if (uiState.completedTasks.isNotEmpty()) {
                        item {
                            Surface(
                                onClick = viewModel::toggleShowCompleted,
                                shape = SundialExpressiveShapes.pill,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .testTag("tasks_toggle_completed_accordion")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (uiState.showCompletedSection) {
                                            "${stringResource(R.string.tasks_hide_completed)} (${uiState.completedTasks.size})"
                                        } else {
                                            "${stringResource(R.string.tasks_show_completed)} (${uiState.completedTasks.size})"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Icon(
                                        imageVector = if (uiState.showCompletedSection) {
                                            Icons.Filled.ExpandLess
                                        } else {
                                            Icons.Filled.ExpandMore
                                        },
                                        contentDescription = null
                                    )
                                }
                            }
                        }

                        if (uiState.showCompletedSection) {
                            items(uiState.completedTasks, key = { "done_${it.task.id}" }) { item ->
                                CompletedTaskRow(
                                    taskWithDetails = item,
                                    stealthModeEnabled = preferences.stealthRedactionMode,
                                    onOpenDetail = { onOpenTaskDetail(item.task.id) },
                                    onToggleComplete = { viewModel.toggleTaskCompleted(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    categoryDialogMode?.let { mode ->
        val (title, placeholder) = when (mode) {
            CategoryDialogMode.FOLDER -> "New Folder" to "e.g. Deep Craft"
            CategoryDialogMode.PROJECT -> "New Project" to "e.g. Sundial v2"
            CategoryDialogMode.TAG -> "New Tag" to "e.g. research"
        }
        CreateCategoryWithPaletteDialog(
            title = title,
            placeholder = placeholder,
            onDismiss = { categoryDialogMode = null },
            onConfirm = { name, hex ->
                when (mode) {
                    CategoryDialogMode.FOLDER -> viewModel.createFolder(name, hex)
                    CategoryDialogMode.PROJECT -> viewModel.createProject(name, hex, projectDialogFolderId)
                    CategoryDialogMode.TAG -> viewModel.createTag(name, hex)
                }
                categoryDialogMode = null
            }
        )
    }
}

@Composable
private fun TasksKpiHeaderCard(kpi: TaskKpiMetrics) {
    Surface(
        shape = SundialExpressiveShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tasks_kpi_header")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            KpiStatCell(
                value = formatMinutesAsHhMm(kpi.estimatedMinutes),
                label = "Estimated",
                accent = MaterialTheme.colorScheme.primary
            )
            KpiStatCell(
                value = "${kpi.incompleteCount}",
                label = "Incomplete",
                accent = MaterialTheme.colorScheme.onSurface
            )
            KpiStatCell(
                value = formatMinutesAsHhMm(kpi.spentMinutes),
                label = "Spent",
                accent = MaterialTheme.colorScheme.secondary
            )
            KpiStatCell(
                value = "${kpi.completedCount}",
                label = "Completed",
                accent = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

@Composable
private fun KpiStatCell(value: String, label: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = SundialTabularStyles.kpiMetric,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SwipeableTaskCard(
    taskWithDetails: TaskWithDetails,
    stealthModeEnabled: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    isSubtasksExpanded: Boolean,
    onToggleSubtasksExpanded: () -> Unit,
    onToggleSelection: () -> Unit,
    onOpenDetail: () -> Unit,
    onToggleComplete: () -> Unit,
    onStartFocus: (subtaskTitle: String?) -> Unit,
    onToggleSubtask: (SubtaskEntity) -> Unit,
    onScheduleToday: () -> Unit,
    onCyclePriority: () -> Unit,
    onDelete: () -> Unit
) {
    var showSwipeActions by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                showSwipeActions = !showSwipeActions
            }
            false // Keep card visible while revealing quick actions
        }
    )

    val task = taskWithDetails.task
    val priorityColor = task.priority.composeColor(MaterialTheme.colorScheme.outline)
    val completedSubtasks = taskWithDetails.subtasks.count { it.isCompleted }
    val totalSubtasks = taskWithDetails.subtasks.size

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = !isSelectionMode,
        backgroundContent = {
            Surface(
                shape = SundialExpressiveShapes.cardCompact,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(end = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Swipe for quick actions",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    ) {
        Surface(
            onClick = { if (isSelectionMode) onToggleSelection() else onOpenDetail() },
            shape = SundialExpressiveShapes.cardCompact,
            color = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("task_card_${task.id}")
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isSelectionMode) {
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = { onToggleSelection() }
                        )
                    } else {
                        IconButton(
                            onClick = onToggleComplete,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("task_complete_btn_${task.id}")
                        ) {
                            Icon(
                                imageVector = if (task.isCompleted) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.RadioButtonUnchecked
                                },
                                contentDescription = "Toggle task completion",
                                tint = priorityColor
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = redactIfStealth(task.title, stealthModeEnabled),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Metadata indicators: Pomodoro dots, due date, recurring, reminder, note, subtasks (0/2)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Pomodoro dots
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                val dots = task.estimatedPomodoros.coerceIn(1, 6)
                                repeat(dots) { idx ->
                                    val filled = idx < task.completedPomodoros
                                    Surface(
                                        shape = CircleShape,
                                        color = if (filled) priorityColor else Color.Transparent,
                                        border = BorderStroke(1.2.dp, priorityColor),
                                        modifier = Modifier.size(7.dp)
                                    ) {}
                                }
                                Text(
                                    text = "${task.completedPomodoros}/${task.estimatedPomodoros}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            task.dueDate?.let { due ->
                                val overdue = due.isBefore(java.time.LocalDate.now())
                                Text(
                                    text = due.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (overdue) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.secondary
                                    }
                                )
                            }

                            if (task.recurrenceRule != RecurrenceRule.NONE) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.Repeat,
                                        contentDescription = "Recurring",
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                    Text(
                                        text = task.recurrenceRule.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }

                            if (task.reminderTimeMillis != null) {
                                Icon(
                                    Icons.Filled.Alarm,
                                    contentDescription = "Has reminder",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (task.note.isNotBlank()) {
                                Icon(
                                    Icons.Filled.Description,
                                    contentDescription = "Has note",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (totalSubtasks > 0) {
                                Surface(
                                    onClick = onToggleSubtasksExpanded,
                                    shape = SundialExpressiveShapes.pill,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "$completedSubtasks/$totalSubtasks",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Icon(
                                            imageVector = if (isSubtasksExpanded) {
                                                Icons.Filled.ExpandLess
                                            } else {
                                                Icons.Filled.ExpandMore
                                            },
                                            contentDescription = "Expand subtasks",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // #tag pills
                        if (taskWithDetails.tags.isNotEmpty() && !stealthModeEnabled) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                taskWithDetails.tags.forEach { tag ->
                                    val tagColor = parseHexColor(tag.colorHex)
                                    Surface(
                                        shape = SundialExpressiveShapes.pill,
                                        color = tagColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "#${tag.name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tagColor,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isSelectionMode) {
                        FilledTonalIconButton(
                            onClick = { onStartFocus(null) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("task_play_focus_${task.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Focus on task"
                            )
                        }
                    }
                }

                // Swipe-revealed quick action bar (Schedule Today, Priority, Delete)
                AnimatedVisibility(visible = showSwipeActions && !isSelectionMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                onScheduleToday()
                                showSwipeActions = false
                            },
                            shape = SundialExpressiveShapes.pill,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Today", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Surface(
                            onClick = {
                                onCyclePriority()
                                showSwipeActions = false
                            },
                            shape = SundialExpressiveShapes.pill,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Priority", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        Surface(
                            onClick = {
                                showSwipeActions = false
                                onDelete()
                            },
                            shape = SundialExpressiveShapes.pill,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Delete",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                // Expandable subtask accordion with individual Play focus triggers
                AnimatedVisibility(visible = isSubtasksExpanded && totalSubtasks > 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 34.dp, top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HorizontalDivider()
                        taskWithDetails.subtasks.forEach { subtask ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = subtask.isCompleted,
                                    onCheckedChange = { onToggleSubtask(subtask) },
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = redactIfStealth(subtask.title, stealthModeEnabled),
                                    style = MaterialTheme.typography.bodySmall,
                                    textDecoration = if (subtask.isCompleted) TextDecoration.LineThrough else null,
                                    color = if (subtask.isCompleted) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onStartFocus(subtask.title) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Focus on subtask",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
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
private fun CompletedTaskRow(
    taskWithDetails: TaskWithDetails,
    stealthModeEnabled: Boolean,
    onOpenDetail: () -> Unit,
    onToggleComplete: () -> Unit
) {
    Surface(
        onClick = onOpenDetail,
        shape = SundialExpressiveShapes.cardCompact,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onToggleComplete,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Restore task",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = redactIfStealth(taskWithDetails.task.title, stealthModeEnabled),
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = TextDecoration.LineThrough,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

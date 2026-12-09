package com.studio.sundial.ui.tasks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInbox
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Upcoming
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.studio.sundial.data.local.FolderEntity
import com.studio.sundial.data.local.ProjectEntity
import com.studio.sundial.data.local.SundialColorPalette
import com.studio.sundial.data.local.TagEntity
import com.studio.sundial.data.local.TaskPriority
import com.studio.sundial.domain.parser.ParsedTaskInput
import com.studio.sundial.ui.components.composeColor
import com.studio.sundial.ui.components.parseHexColor
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import java.time.LocalDate

@Composable
fun TasksNavigationDrawerSheet(
    uiState: TasksUiState,
    onSelectScope: (TaskListScope) -> Unit,
    onToggleFolderExpanded: (FolderEntity) -> Unit,
    onRequestCreateFolder: () -> Unit,
    onRequestCreateProject: (folderId: Long?) -> Unit,
    onRequestCreateTag: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSettings: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            item {
                Text(
                    text = "Smart Lists",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            item {
                NavigationDrawerItem(
                    label = { Text("Today") },
                    selected = uiState.scope is TaskListScope.Today,
                    onClick = { onSelectScope(TaskListScope.Today) },
                    icon = { Icon(Icons.Filled.Today, contentDescription = null) },
                    badge = { Text("${uiState.smartListCounts.today}") },
                    modifier = Modifier.testTag("drawer_smart_today")
                )
            }
            item {
                NavigationDrawerItem(
                    label = { Text("Tomorrow") },
                    selected = uiState.scope is TaskListScope.Tomorrow,
                    onClick = { onSelectScope(TaskListScope.Tomorrow) },
                    icon = { Icon(Icons.Filled.WbSunny, contentDescription = null) },
                    badge = { Text("${uiState.smartListCounts.tomorrow}") },
                    modifier = Modifier.testTag("drawer_smart_tomorrow")
                )
            }
            item {
                NavigationDrawerItem(
                    label = { Text("Planned") },
                    selected = uiState.scope is TaskListScope.Planned,
                    onClick = { onSelectScope(TaskListScope.Planned) },
                    icon = { Icon(Icons.Filled.Upcoming, contentDescription = null) },
                    badge = { Text("${uiState.smartListCounts.planned}") },
                    modifier = Modifier.testTag("drawer_smart_planned")
                )
            }
            item {
                NavigationDrawerItem(
                    label = { Text("Someday") },
                    selected = uiState.scope is TaskListScope.Someday,
                    onClick = { onSelectScope(TaskListScope.Someday) },
                    icon = { Icon(Icons.Filled.Schedule, contentDescription = null) },
                    badge = { Text("${uiState.smartListCounts.someday}") },
                    modifier = Modifier.testTag("drawer_smart_someday")
                )
            }
            item {
                NavigationDrawerItem(
                    label = { Text("All Tasks") },
                    selected = uiState.scope is TaskListScope.AllTasks,
                    onClick = { onSelectScope(TaskListScope.AllTasks) },
                    icon = { Icon(Icons.Filled.AllInbox, contentDescription = null) },
                    badge = { Text("${uiState.smartListCounts.all}") },
                    modifier = Modifier.testTag("drawer_smart_all")
                )
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp)) }

            // Folders with inline + Create Project
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Folders",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = onRequestCreateFolder,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("drawer_add_folder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CreateNewFolder,
                            contentDescription = "Create folder",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            uiState.folders.forEach { folder ->
                item(key = "folder_${folder.id}") {
                    val folderProjects = uiState.projects.filter { it.folderId == folder.id }
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SundialExpressiveShapes.pill)
                                .clickable { onToggleFolderExpanded(folder) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (folder.isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (folder.isExpanded) "Collapse folder" else "Expand folder",
                                modifier = Modifier.size(18.dp)
                            )
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = parseHexColor(folder.colorHex, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = folder.name,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = { onRequestCreateProject(folder.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Create project in ${folder.name}",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (folder.isExpanded) {
                            folderProjects.forEach { project ->
                                val selected = (uiState.scope as? TaskListScope.ByProject)?.projectId == project.id
                                NavigationDrawerItem(
                                    label = { Text(project.name) },
                                    selected = selected,
                                    onClick = { onSelectScope(TaskListScope.ByProject(project.id, project.name)) },
                                    icon = {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(project.colorHex))
                                        )
                                    },
                                    modifier = Modifier.padding(start = 20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Standalone Projects
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Projects",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = { onRequestCreateProject(null) },
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("drawer_add_project_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Create project",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            uiState.projects.filter { it.folderId == null }.forEach { project ->
                item(key = "proj_${project.id}") {
                    val selected = (uiState.scope as? TaskListScope.ByProject)?.projectId == project.id
                    NavigationDrawerItem(
                        label = { Text(project.name) },
                        selected = selected,
                        onClick = { onSelectScope(TaskListScope.ByProject(project.id, project.name)) },
                        icon = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(project.colorHex))
                            )
                        }
                    )
                }
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp)) }

            // Tags
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tags",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = onRequestCreateTag,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("drawer_add_tag_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Create tag",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            uiState.tags.forEach { tag ->
                item(key = "tag_${tag.id}") {
                    val selected = (uiState.scope as? TaskListScope.ByTag)?.tagId == tag.id
                    NavigationDrawerItem(
                        label = { Text("#${tag.name}") },
                        selected = selected,
                        onClick = { onSelectScope(TaskListScope.ByTag(tag.id, tag.name)) },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Label,
                                contentDescription = null,
                                tint = parseHexColor(tag.colorHex),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }

            item { HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp)) }

            item {
                NavigationDrawerItem(
                    label = { Text("Time-Blocking Calendar") },
                    selected = false,
                    onClick = onOpenCalendar,
                    icon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                    modifier = Modifier.testTag("drawer_open_calendar")
                )
            }
            item {
                NavigationDrawerItem(
                    label = { Text("Studio Settings") },
                    selected = false,
                    onClick = onOpenSettings,
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    modifier = Modifier.testTag("drawer_open_settings")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCategoryWithPaletteDialog(
    title: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, colorHex: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedHex by remember { mutableStateOf(SundialColorPalette.swatches.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(placeholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "20-Color Studio Palette",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SundialColorPalette.swatches.forEach { hex ->
                        val isPicked = hex == selectedHex
                        val swatchColor = parseHexColor(hex)
                        Surface(
                            onClick = { selectedHex = hex },
                            shape = CircleShape,
                            color = swatchColor,
                            border = if (isPicked) {
                                BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface)
                            } else {
                                null
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            if (isPicked) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected color",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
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
                onClick = { onConfirm(name.trim(), selectedHex) },
                enabled = name.isNotBlank()
            ) {
                Text("Create")
            }
        }
    )
}

/**
 * Keyboard-docked 2-row M3 Expressive inline composer supporting live natural-language parsing
 * (!high #study ~4 tomorrow 9am), 5 tappable Pomodoro estimator icons + custom stepper,
 * and Due Date / Priority / Tag / Project / Done controls.
 */
@Composable
fun InlineTaskComposerSurface(
    projects: List<ProjectEntity>,
    tags: List<TagEntity>,
    parsePreview: (String) -> ParsedTaskInput,
    onSubmit: (
        rawInput: String,
        estimatedPomodoros: Int,
        priority: TaskPriority,
        dueDate: LocalDate?,
        projectId: Long?,
        tagIds: Set<Long>
    ) -> Unit,
    onDismiss: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var estimatedPomodoros by remember { mutableIntStateOf(1) }
    var priority by remember { mutableStateOf(TaskPriority.NONE) }
    var dueDate by remember { mutableStateOf<LocalDate?>(null) }
    var selectedProjectId by remember { mutableStateOf<Long?>(null) }
    var selectedTagIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    var showDueMenu by remember { mutableStateOf(false) }
    var showPriorityMenu by remember { mutableStateOf(false) }
    var showProjectMenu by remember { mutableStateOf(false) }
    var showTagMenu by remember { mutableStateOf(false) }

    val parsed = remember(inputText) { parsePreview(inputText) }

    val commitTask: () -> Unit = {
        if (inputText.isNotBlank()) {
            onSubmit(
                inputText,
                estimatedPomodoros,
                priority,
                dueDate,
                selectedProjectId,
                selectedTagIds
            )
            inputText = ""
            estimatedPomodoros = 1
            priority = TaskPriority.NONE
            dueDate = null
            selectedTagIds = emptySet()
            onDismiss()
        }
    }

    Surface(
        shape = SundialExpressiveShapes.asymmetricSheetTop,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .testTag("inline_task_composer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Add a task… e.g. Ship parser !high #dev ~3 tomorrow 9am") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commitTask() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_composer_input")
            )

            // Live Natural-Language parsed feedback chips
            if (parsed.priority != TaskPriority.NONE ||
                parsed.dueDate != null ||
                parsed.estimatedPomodoros != null ||
                parsed.tags.isNotEmpty()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (parsed.priority != TaskPriority.NONE) {
                        ParsedTokenBadge("NL: ${parsed.priority.label}")
                    }
                    parsed.estimatedPomodoros?.let { ParsedTokenBadge("NL: ~${it}🍅") }
                    parsed.dueDate?.let { ParsedTokenBadge("NL: $it") }
                    parsed.tags.forEach { ParsedTokenBadge("#$it") }
                }
            }

            // Row 1: 5 tappable Pomodoro estimator timer icons (1-5) + custom count stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (1..5).forEach { count ->
                        val active = count <= estimatedPomodoros
                        IconButton(
                            onClick = { estimatedPomodoros = count },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("composer_pomo_$count")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Timer,
                                contentDescription = "$count Pomodoros",
                                tint = if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        }
                    }
                }

                // Custom stepper (1..20)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { if (estimatedPomodoros > 1) estimatedPomodoros-- },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease Pomodoros", modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = "${estimatedPomodoros}🍅",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(
                        onClick = { if (estimatedPomodoros < 20) estimatedPomodoros++ },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase Pomodoros", modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Row 2: Due Date, Priority Flag, Tag, Project, and Done
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box {
                        AssistChip(
                            onClick = { showDueMenu = true },
                            label = { Text(dueDate?.toString() ?: "Due") },
                            leadingIcon = { Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        DropdownMenu(expanded = showDueMenu, onDismissRequest = { showDueMenu = false }) {
                            DropdownMenuItem(text = { Text("Today") }, onClick = {
                                dueDate = LocalDate.now()
                                showDueMenu = false
                            })
                            DropdownMenuItem(text = { Text("Tomorrow") }, onClick = {
                                dueDate = LocalDate.now().plusDays(1)
                                showDueMenu = false
                            })
                            DropdownMenuItem(text = { Text("Next Week") }, onClick = {
                                dueDate = LocalDate.now().plusWeeks(1)
                                showDueMenu = false
                            })
                            DropdownMenuItem(text = { Text("Clear Date") }, onClick = {
                                dueDate = null
                                showDueMenu = false
                            })
                        }
                    }

                    Box {
                        AssistChip(
                            onClick = { showPriorityMenu = true },
                            label = { Text(if (priority == TaskPriority.NONE) "Priority" else priority.label) },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Flag,
                                    contentDescription = null,
                                    tint = priority.composeColor(MaterialTheme.colorScheme.onSurfaceVariant),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                        DropdownMenu(expanded = showPriorityMenu, onDismissRequest = { showPriorityMenu = false }) {
                            TaskPriority.entries.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p.label) },
                                    onClick = {
                                        priority = p
                                        showPriorityMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        AssistChip(
                            onClick = { showTagMenu = true },
                            label = { Text(if (selectedTagIds.isEmpty()) "Tag" else "${selectedTagIds.size} tags") },
                            leadingIcon = { Icon(Icons.Filled.Label, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        DropdownMenu(expanded = showTagMenu, onDismissRequest = { showTagMenu = false }) {
                            if (tags.isEmpty()) {
                                DropdownMenuItem(text = { Text("Type #tag inline") }, onClick = { showTagMenu = false })
                            } else {
                                tags.forEach { t ->
                                    val checked = t.id in selectedTagIds
                                    DropdownMenuItem(
                                        text = { Text(if (checked) "✓ #${t.name}" else "#${t.name}") },
                                        onClick = {
                                            selectedTagIds = if (checked) selectedTagIds - t.id else selectedTagIds + t.id
                                            showTagMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Box {
                        val projName = projects.firstOrNull { it.id == selectedProjectId }?.name
                        AssistChip(
                            onClick = { showProjectMenu = true },
                            label = { Text(projName ?: "Project") },
                            leadingIcon = { Icon(Icons.Filled.Folder, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                        DropdownMenu(expanded = showProjectMenu, onDismissRequest = { showProjectMenu = false }) {
                            DropdownMenuItem(text = { Text("Inbox") }, onClick = {
                                selectedProjectId = null
                                showProjectMenu = false
                            })
                            projects.forEach { proj ->
                                DropdownMenuItem(
                                    text = { Text(proj.name) },
                                    onClick = {
                                        selectedProjectId = proj.id
                                        showProjectMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                Button(
                    onClick = commitTask,
                    enabled = inputText.isNotBlank(),
                    shape = SundialExpressiveShapes.pill,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("inline_composer_done_button")
                ) {
                    Text(stringResource(R.string.action_dismiss))
                }
            }
        }
    }
}

@Composable
private fun ParsedTokenBadge(label: String) {
    Surface(
        shape = SundialExpressiveShapes.pill,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun BatchEditBottomBar(
    selectedCount: Int,
    tags: List<TagEntity>,
    projects: List<ProjectEntity>,
    onAddTag: (Long) -> Unit,
    onRemoveTag: (Long) -> Unit,
    onShiftDueDays: (Long) -> Unit,
    onSetPomodoros: (Int) -> Unit,
    onMoveProject: (Long?) -> Unit,
    onDeleteSelected: () -> Unit,
    onCancelSelection: () -> Unit
) {
    var showTagMenu by remember { mutableStateOf(false) }
    var showDateMenu by remember { mutableStateOf(false) }
    var showPomoMenu by remember { mutableStateOf(false) }
    var showProjectMenu by remember { mutableStateOf(false) }

    Surface(
        shape = SundialExpressiveShapes.asymmetricSheetTop,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("batch_edit_bottom_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$selectedCount selected",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(onClick = onCancelSelection) { Text("Done") }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    IconButton(onClick = { showTagMenu = true }, enabled = selectedCount > 0) {
                        Icon(Icons.Filled.Label, contentDescription = "Bulk tags")
                    }
                    DropdownMenu(expanded = showTagMenu, onDismissRequest = { showTagMenu = false }) {
                        tags.forEach { tag ->
                            DropdownMenuItem(
                                text = { Text("+ Add #${tag.name}") },
                                onClick = {
                                    showTagMenu = false
                                    onAddTag(tag.id)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("− Remove #${tag.name}") },
                                onClick = {
                                    showTagMenu = false
                                    onRemoveTag(tag.id)
                                }
                            )
                        }
                    }
                }

                Box {
                    IconButton(onClick = { showDateMenu = true }, enabled = selectedCount > 0) {
                        Icon(Icons.Filled.Event, contentDescription = "Shift due date")
                    }
                    DropdownMenu(expanded = showDateMenu, onDismissRequest = { showDateMenu = false }) {
                        DropdownMenuItem(text = { Text("+1 Day") }, onClick = {
                            showDateMenu = false
                            onShiftDueDays(1)
                        })
                        DropdownMenuItem(text = { Text("+7 Days") }, onClick = {
                            showDateMenu = false
                            onShiftDueDays(7)
                        })
                        DropdownMenuItem(text = { Text("-1 Day") }, onClick = {
                            showDateMenu = false
                            onShiftDueDays(-1)
                        })
                    }
                }

                Box {
                    IconButton(onClick = { showPomoMenu = true }, enabled = selectedCount > 0) {
                        Icon(Icons.Filled.Timer, contentDescription = "Set Pomodoro estimate")
                    }
                    DropdownMenu(expanded = showPomoMenu, onDismissRequest = { showPomoMenu = false }) {
                        listOf(1, 2, 3, 4, 6, 8).forEach { count ->
                            DropdownMenuItem(
                                text = { Text("Set $count Pomodoros") },
                                onClick = {
                                    showPomoMenu = false
                                    onSetPomodoros(count)
                                }
                            )
                        }
                    }
                }

                Box {
                    IconButton(onClick = { showProjectMenu = true }, enabled = selectedCount > 0) {
                        Icon(Icons.Filled.DriveFileMove, contentDescription = "Move project")
                    }
                    DropdownMenu(expanded = showProjectMenu, onDismissRequest = { showProjectMenu = false }) {
                        DropdownMenuItem(text = { Text("Move to Inbox") }, onClick = {
                            showProjectMenu = false
                            onMoveProject(null)
                        })
                        projects.forEach { proj ->
                            DropdownMenuItem(
                                text = { Text("Move to ${proj.name}") },
                                onClick = {
                                    showProjectMenu = false
                                    onMoveProject(proj.id)
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDeleteSelected,
                    enabled = selectedCount > 0,
                    modifier = Modifier.testTag("batch_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete selected tasks",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

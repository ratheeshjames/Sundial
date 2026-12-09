package com.studio.sundial.ui.tasks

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.studio.sundial.data.local.RecurrenceRule
import com.studio.sundial.data.local.TaskPriority
import com.studio.sundial.ui.components.SundialSecondaryAppBar
import com.studio.sundial.ui.components.composeColor
import com.studio.sundial.ui.components.redactIfStealth
import com.studio.sundial.ui.theme.SundialExpressiveShapes
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskDetailScreen(
    taskId: Long,
    onNavigateBack: () -> Unit,
    onStartFocusSession: () -> Unit,
    viewModel: TaskDetailViewModel = hiltViewModel()
) {
    LaunchedEffect(taskId) {
        viewModel.loadTask(taskId)
    }

    val details by viewModel.taskWithDetails.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var titleDraft by remember(details?.task?.id, details?.task?.title) {
        mutableStateOf(details?.task?.title.orEmpty())
    }
    var noteDraft by remember(details?.task?.id, details?.task?.note) {
        mutableStateOf(details?.task?.note.orEmpty())
    }
    var newSubtaskTitle by remember { mutableStateOf("") }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showProjectMenu by remember { mutableStateOf(false) }
    var showRecurrenceDialog by remember { mutableStateOf(false) }

    val task = details?.task
    val stealth = preferences.stealthRedactionMode
    val dateTimeFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy · HH:mm") }
    val createdFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy") }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            SundialSecondaryAppBar(
                title = stringResource(R.string.tasks_detail_title),
                onNavigateBack = {
                    viewModel.updateTitle(titleDraft)
                    viewModel.updateNote(noteDraft)
                    onNavigateBack()
                },
                actions = {
                    if (task != null) {
                        IconButton(
                            onClick = {
                                val deletedSnapshot = viewModel.deleteTask()
                                if (deletedSnapshot != null) {
                                    coroutineScope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Task deleted",
                                            actionLabel = "Undo",
                                            duration = SnackbarDuration.Short
                                        )
                                        if (result == SnackbarResult.ActionPerformed) {
                                            viewModel.restoreDeletedTask(deletedSnapshot)
                                        } else {
                                            onNavigateBack()
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("task_detail_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete task",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (task == null || details == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Task record unavailable or deleted.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        val priorityColor = task.priority.composeColor(MaterialTheme.colorScheme.outline)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Completion Toggle + Editable Title + Focus Trigger
                item {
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
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = viewModel::toggleCompleted,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("task_detail_complete_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (task.isCompleted) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Filled.RadioButtonUnchecked
                                        },
                                        contentDescription = "Toggle completion",
                                        tint = priorityColor
                                    )
                                }
                                OutlinedTextField(
                                    value = if (stealth) redactIfStealth(titleDraft, true) else titleDraft,
                                    onValueChange = {
                                        if (!stealth) {
                                            titleDraft = it
                                        }
                                    },
                                    enabled = !stealth,
                                    label = { Text("Task Title") },
                                    singleLine = false,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { viewModel.updateTitle(titleDraft) }),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("task_detail_title_input")
                                )
                            }

                            Button(
                                onClick = {
                                    viewModel.updateTitle(titleDraft)
                                    viewModel.updateNote(noteDraft)
                                    viewModel.startFocusOnTask()
                                    onStartFocusSession()
                                },
                                shape = SundialExpressiveShapes.pill,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("task_detail_focus_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Focus on This Task")
                            }
                        }
                    }
                }

                // 2. 4-Level Priority Flag & Pomodoro Quantity Stepper
                item {
                    Surface(
                        shape = SundialExpressiveShapes.card,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text("Priority Flag", style = MaterialTheme.typography.titleSmall)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TaskPriority.entries.forEach { p ->
                                    val pColor = p.composeColor(MaterialTheme.colorScheme.onSurfaceVariant)
                                    FilterChip(
                                        selected = task.priority == p,
                                        onClick = { viewModel.setPriority(p) },
                                        label = { Text(p.label) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Filled.Flag,
                                                contentDescription = null,
                                                tint = pColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("detail_priority_${p.name.lowercase()}")
                                    )
                                }
                            }

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Pomodoro Quantity", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${task.completedPomodoros} completed of ${task.estimatedPomodoros} estimated",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { viewModel.setEstimatedPomodoros(task.estimatedPomodoros - 1) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Decrease estimate")
                                    }
                                    Text(
                                        text = "${task.estimatedPomodoros}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    IconButton(
                                        onClick = { viewModel.setEstimatedPomodoros(task.estimatedPomodoros + 1) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Increase estimate")
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Schedule & Organization (Due Date, Project, Reminder, Repeat)
                item {
                    Surface(
                        shape = SundialExpressiveShapes.card,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Due Date row
                            InspectorActionRow(
                                icon = Icons.Filled.Event,
                                label = "Due Date",
                                value = task.dueDate?.toString() ?: "No due date",
                                onClick = { showDatePicker = true },
                                trailingClear = if (task.dueDate != null) {
                                    { viewModel.setDueDate(null) }
                                } else null,
                                testTag = "detail_due_date_row"
                            )

                            HorizontalDivider()

                            // Project row
                            Box {
                                InspectorActionRow(
                                    icon = Icons.Filled.Folder,
                                    label = "Project",
                                    value = redactIfStealth(
                                        details?.project?.name ?: "Inbox",
                                        stealth,
                                        isProject = true
                                    ),
                                    onClick = { showProjectMenu = true },
                                    testTag = "detail_project_row"
                                )
                                DropdownMenu(
                                    expanded = showProjectMenu,
                                    onDismissRequest = { showProjectMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Inbox") },
                                        onClick = {
                                            viewModel.setProject(null)
                                            showProjectMenu = false
                                        }
                                    )
                                    projects.forEach { proj ->
                                        DropdownMenuItem(
                                            text = { Text(proj.name) },
                                            onClick = {
                                                viewModel.setProject(proj.id)
                                                showProjectMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            HorizontalDivider()

                            // Reminder exact alarm row
                            val reminderLabel = task.reminderTimeMillis?.let { millis ->
                                Instant.ofEpochMilli(millis)
                                    .atZone(ZoneId.systemDefault())
                                    .format(dateTimeFormatter)
                            } ?: "No reminder"
                            InspectorActionRow(
                                icon = Icons.Filled.Alarm,
                                label = "Reminder (Exact Alarm)",
                                value = reminderLabel,
                                onClick = { showTimePicker = true },
                                trailingClear = if (task.reminderTimeMillis != null) {
                                    { viewModel.clearReminder() }
                                } else null,
                                testTag = "detail_reminder_row"
                            )

                            HorizontalDivider()

                            // Repeat recurrence rule builder
                            val repeatSummary = when (task.recurrenceRule) {
                                RecurrenceRule.NONE -> "One-time"
                                RecurrenceRule.CUSTOM_DAYS -> "Every ${task.recurrenceInterval}w · Custom days"
                                else -> "${task.recurrenceRule.label} (every ${task.recurrenceInterval})"
                            }
                            InspectorActionRow(
                                icon = Icons.Filled.Repeat,
                                label = "Repeat",
                                value = repeatSummary,
                                onClick = { showRecurrenceDialog = true },
                                testTag = "detail_repeat_row"
                            )

                            if (tags.isNotEmpty() && !stealth) {
                                HorizontalDivider()
                                Text("Tags", style = MaterialTheme.typography.titleSmall)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    tags.forEach { tag ->
                                        val selected = details?.tags?.any { it.id == tag.id } == true
                                        FilterChip(
                                            selected = selected,
                                            onClick = { viewModel.toggleTag(tag.id) },
                                            label = { Text("#${tag.name}") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Inline "+ Add a subtask..." list
                item {
                    Surface(
                        shape = SundialExpressiveShapes.card,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Subtasks (${details?.subtasks?.count { it.isCompleted } ?: 0}/${details?.subtasks?.size ?: 0})",
                                style = MaterialTheme.typography.titleSmall
                            )
                            details?.subtasks?.forEach { sub ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Checkbox(
                                        checked = sub.isCompleted,
                                        onCheckedChange = { viewModel.toggleSubtask(sub) }
                                    )
                                    Text(
                                        text = redactIfStealth(sub.title, stealth),
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else null,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            viewModel.startFocusOnTask(sub.title)
                                            onStartFocusSession()
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.PlayArrow,
                                            contentDescription = "Focus on subtask",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteSubtask(sub) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = "Remove subtask",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newSubtaskTitle,
                                    onValueChange = { newSubtaskTitle = it },
                                    placeholder = { Text("+ Add a subtask…") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = {
                                        if (newSubtaskTitle.isNotBlank()) {
                                            viewModel.addSubtask(newSubtaskTitle)
                                            newSubtaskTitle = ""
                                        }
                                    }),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("detail_add_subtask_input")
                                )
                                IconButton(
                                    onClick = {
                                        if (newSubtaskTitle.isNotBlank()) {
                                            viewModel.addSubtask(newSubtaskTitle)
                                            newSubtaskTitle = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("detail_add_subtask_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Add subtask")
                                }
                            }
                        }
                    }
                }

                // 5. Add a note... editor
                item {
                    Surface(
                        shape = SundialExpressiveShapes.card,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Notes", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(
                                value = if (stealth) "Redacted in Stealth Mode" else noteDraft,
                                onValueChange = {
                                    if (!stealth) {
                                        noteDraft = it
                                    }
                                },
                                enabled = !stealth,
                                placeholder = { Text("Add a note…") },
                                minLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("detail_note_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.updateTitle(titleDraft)
                                        viewModel.updateNote(noteDraft)
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar("Changes saved")
                                        }
                                    },
                                    shape = SundialExpressiveShapes.pill,
                                    modifier = Modifier.testTag("detail_save_notes_button")
                                ) {
                                    Text("Save Changes")
                                }
                            }
                        }
                    }
                }

                // 6. Creation date footer
                item {
                    val createdDate = Instant.ofEpochMilli(task.createdAtMillis)
                        .atZone(ZoneId.systemDefault())
                        .format(createdFormatter)
                    Text(
                        text = "Created on $createdDate · Task #${task.id}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showDatePicker) {
        val initialMillis = task?.dueDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val selected = datePickerState.selectedDateMillis?.let { millis ->
                        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    viewModel.setDueDate(selected)
                    showDatePicker = false
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(initialHour = 9, initialMinute = 0)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Schedule Exact Reminder") },
            text = { TimePicker(state = timePickerState) },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.setReminderTime(timePickerState.hour, timePickerState.minute)
                    showTimePicker = false
                }) {
                    Text("Set Alarm")
                }
            }
        )
    }

    if (showRecurrenceDialog && task != null) {
        RecurrenceRuleBuilderDialog(
            initialRule = task.recurrenceRule,
            initialInterval = task.recurrenceInterval,
            initialDaysMask = task.recurrenceDaysMask,
            onDismiss = { showRecurrenceDialog = false },
            onConfirm = { rule, interval, mask ->
                viewModel.setRecurrence(rule, interval, mask)
                showRecurrenceDialog = false
            }
        )
    }
}

@Composable
private fun InspectorActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    testTag: String,
    trailingClear: (() -> Unit)? = null
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleSmall)
            }
            if (trailingClear != null) {
                IconButton(onClick = trailingClear, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear $label", modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecurrenceRuleBuilderDialog(
    initialRule: RecurrenceRule,
    initialInterval: Int,
    initialDaysMask: Int,
    onDismiss: () -> Unit,
    onConfirm: (RecurrenceRule, Int, Int) -> Unit
) {
    var selectedRule by remember { mutableStateOf(initialRule) }
    var interval by remember { mutableIntStateOf(initialInterval.coerceAtLeast(1)) }
    var daysMask by remember { mutableIntStateOf(initialDaysMask) }
    val weekdayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Repeat Rule Builder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecurrenceRule.entries.forEach { rule ->
                        FilterChip(
                            selected = selectedRule == rule,
                            onClick = { selectedRule = rule },
                            label = { Text(rule.label) }
                        )
                    }
                }

                if (selectedRule != RecurrenceRule.NONE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Interval", style = MaterialTheme.typography.titleSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (interval > 1) interval-- }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease interval")
                            }
                            Text("$interval", style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { if (interval < 30) interval++ }) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase interval")
                            }
                        }
                    }
                }

                if (selectedRule == RecurrenceRule.CUSTOM_DAYS) {
                    Text("Select Weekdays", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        weekdayLabels.forEachIndexed { idx, label ->
                            val bit = 1 shl idx
                            val isOn = (daysMask and bit) != 0
                            FilterChip(
                                selected = isOn,
                                onClick = { daysMask = daysMask xor bit },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedRule, interval, daysMask) }) {
                Text("Apply")
            }
        }
    )
}

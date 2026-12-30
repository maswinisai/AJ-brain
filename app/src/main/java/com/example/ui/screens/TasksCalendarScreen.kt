package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ai.ExtractedTask
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.Workspace
import com.example.ui.components.BrainCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.WorkspaceBadge
import com.example.ui.state.AiTaskState
import com.example.ui.state.BulletinAnalysisResult
import com.example.ui.theme.BrainTheme
import com.example.utils.DateUtils
import java.util.Calendar

@Composable
fun TasksCalendarScreen(
    tasks: List<TaskEntity>,
    bulletinState: AiTaskState<BulletinAnalysisResult>,
    onSaveTask: (Long, String, String, Workspace, String, TaskPriority, Boolean, String?, String?) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onAnalyseBulletin: (String, Workspace) -> Unit,
    onResetBulletin: () -> Unit,
    onApproveExtractedTasks: (List<ExtractedTask>) -> Unit
) {
    val context = LocalContext.current
    val accents = BrainTheme.accents
    var viewMode by remember { mutableIntStateOf(0) } // 0 = Tasks, 1 = Calendar
    var filterWs by remember { mutableStateOf("ALL") }
    var showCompleted by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showAiExtract by remember { mutableStateOf(false) }

    val nowCal = remember { Calendar.getInstance() }
    var calYear by remember { mutableIntStateOf(nowCal.get(Calendar.YEAR)) }
    var calMonth by remember { mutableIntStateOf(nowCal.get(Calendar.MONTH)) }
    var selectedDateIso by remember { mutableStateOf(DateUtils.todayIso()) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Notification preference handled smoothly */ }

    val requestNotifIfNeeded = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val filteredTasks = remember(tasks, filterWs, showCompleted, viewMode, selectedDateIso) {
        tasks.filter { task ->
            val wsOk = filterWs == "ALL" || task.workspace == filterWs
            val doneOk = showCompleted || !task.isCompleted
            val dateOk = if (viewMode == 1) task.dueDateIso == selectedDateIso else true
            wsOk && doneOk && dateOk
        }.sortedWith(
            compareBy<TaskEntity> { it.isCompleted }
                .thenByDescending { TaskPriority.entries.firstOrNull { p -> p.name == it.priority }?.rank ?: 1 }
                .thenBy { it.dueDateIso ?: "9999-12-31" }
        )
    }

    val datesWithTasks = remember(tasks) {
        tasks.filter { !it.isCompleted && !it.dueDateIso.isNullOrBlank() }.mapNotNull { it.dueDateIso }.toSet()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Tasks & Calendar", style = MaterialTheme.typography.headlineSmall)
                            Text(
                                "${tasks.count { !it.isCompleted }} pending • ${tasks.count { it.isCompleted }} done",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { showAiExtract = true },
                            modifier = Modifier.testTag("tasks_ai_extract_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = accents.aiAccent)
                            Spacer(Modifier.width(4.dp))
                            Text("AI Extract", color = accents.aiAccent)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = viewMode == 0,
                            onClick = { viewMode = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            icon = { Icon(Icons.Rounded.TaskAlt, null, modifier = Modifier.size(16.dp)) }
                        ) { Text("Task Centre") }
                        SegmentedButton(
                            selected = viewMode == 1,
                            onClick = { viewMode = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            icon = { Icon(Icons.Rounded.CalendarMonth, null, modifier = Modifier.size(16.dp)) }
                        ) { Text("Smart Calendar") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ALL" to "All", "WORK" to "Work", "PERSONAL" to "Personal").forEach { (key, label) ->
                            FilterChip(
                                selected = filterWs == key,
                                onClick = { filterWs = key },
                                label = { Text(label) }
                            )
                        }
                        FilterChip(
                            selected = showCompleted,
                            onClick = { showCompleted = !showCompleted },
                            label = { Text("Show Done") }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (viewMode == 1) {
                        item {
                            CalendarMonthCard(
                                year = calYear,
                                monthZeroBased = calMonth,
                                selectedIso = selectedDateIso,
                                datesWithTasks = datesWithTasks,
                                onPrevMonth = {
                                    if (calMonth == 0) {
                                        calMonth = 11; calYear--
                                    } else calMonth--
                                },
                                onNextMonth = {
                                    if (calMonth == 11) {
                                        calMonth = 0; calYear++
                                    } else calMonth++
                                },
                                onSelectDate = { selectedDateIso = it }
                            )
                        }
                        item {
                            Text(
                                text = "Scheduled for ${DateUtils.formatShortDate(selectedDateIso)} ($selectedDateIso)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    if (filteredTasks.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = if (viewMode == 1) Icons.Rounded.CalendarMonth else Icons.Rounded.TaskAlt,
                                title = if (viewMode == 1) "No items on ${DateUtils.formatShortDate(selectedDateIso)}" else "All clear!",
                                subtitle = "Add a task with due date & reminder, or tap AI Extract to turn any bulletin or message into a checklist.",
                                actionLabel = "New Task",
                                onAction = {
                                    editingTask = null
                                    showEditor = true
                                }
                            )
                        }
                    } else {
                        items(filteredTasks, key = { it.id }) { task ->
                            BrainCard(onClick = {
                                editingTask = task
                                showEditor = true
                            }) {
                                Row(verticalAlignment = Alignment.Top) {
                                    IconButton(
                                        onClick = { onToggleTask(task) },
                                        modifier = Modifier.testTag("task_toggle_${task.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (task.isCompleted) "Completed" else "Complete task",
                                            tint = if (task.isCompleted) accents.vaultAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        if (task.description.isNotBlank()) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = task.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            WorkspaceBadge(task.workspace)
                                            PriorityBadge(task.priority)
                                            if (!task.dueDateIso.isNullOrBlank()) {
                                                Text(
                                                    text = buildString {
                                                        append(DateUtils.formatShortDate(task.dueDateIso))
                                                        if (!task.dueTime.isNullOrBlank()) append(" • ${task.dueTime}")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accents.aiAccent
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
        }

        FloatingActionButton(
            onClick = {
                editingTask = null
                showEditor = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("tasks_add_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Task")
        }
    }

    if (showEditor) {
        TaskEditorSheet(
            existing = editingTask,
            defaultDateIso = if (viewMode == 1) selectedDateIso else DateUtils.todayIso(),
            onDismiss = { showEditor = false },
            onSave = { id, title, desc, ws, cat, prio, done, dueIso, dueTime ->
                if (!dueIso.isNullOrBlank()) requestNotifIfNeeded()
                onSaveTask(id, title, desc, ws, cat, prio, done, dueIso, dueTime)
                showEditor = false
            },
            onDelete = { task ->
                onDeleteTask(task)
                showEditor = false
            }
        )
    }

    if (showAiExtract) {
        BulletinAnalyzerSheet(
            state = bulletinState,
            onDismiss = {
                onResetBulletin()
                showAiExtract = false
            },
            onAnalyse = onAnalyseBulletin,
            onApproveTasks = { list ->
                onApproveExtractedTasks(list)
                onResetBulletin()
                showAiExtract = false
            }
        )
    }
}

@Composable
private fun CalendarMonthCard(
    year: Int,
    monthZeroBased: Int,
    selectedIso: String,
    datesWithTasks: Set<String>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit
) {
    val accents = BrainTheme.accents
    val today = remember { DateUtils.todayIso() }
    val days = remember(year, monthZeroBased) { DateUtils.daysInMonth(year, monthZeroBased) }
    val dayHeaders = listOf("M", "T", "W", "T", "F", "S", "S")

    BrainCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrevMonth) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(DateUtils.monthLabel(year, monthZeroBased), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onNextMonth) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            dayHeaders.forEach { d ->
                Text(
                    text = d,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        days.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                    val cell = week.getOrNull(i)
                    if (cell == null || !cell.inMonth) {
                        Spacer(modifier = Modifier.weight(1f).height(44.dp))
                    } else {
                        val isSelected = cell.iso == selectedIso
                        val isToday = cell.iso == today
                        val hasDot = cell.iso in datesWithTasks
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> accents.aiContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                )
                                .clickable { onSelectDate(cell.iso) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = cell.day.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.onPrimary
                                        isToday -> accents.aiAccent
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                )
                                if (hasDot) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else accents.aiAccent)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorSheet(
    existing: TaskEntity?,
    defaultDateIso: String,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, Workspace, String, TaskPriority, Boolean, String?, String?) -> Unit,
    onDelete: (TaskEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accents = BrainTheme.accents
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var desc by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var workspace by remember(existing) {
        mutableStateOf(if (existing?.workspace == Workspace.WORK.name) Workspace.WORK else Workspace.PERSONAL)
    }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "General") }
    var priority by remember(existing) {
        mutableStateOf(TaskPriority.entries.firstOrNull { it.name == existing?.priority } ?: TaskPriority.NORMAL)
    }
    var dueDateIso by remember(existing) { mutableStateOf(existing?.dueDateIso ?: defaultDateIso) }
    var dueTime by remember(existing) { mutableStateOf(existing?.dueTime ?: "09:00") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (existing == null) "New Task" else "Edit Task", style = MaterialTheme.typography.titleLarge)
                Row {
                    if (existing != null) {
                        IconButton(onClick = { onDelete(existing) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task", tint = accents.urgentAccent)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input"),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("Details (optional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text("Workspace", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Workspace.entries.forEach { ws ->
                    FilterChip(
                        selected = workspace == ws,
                        onClick = { workspace = ws },
                        label = { Text(ws.label) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Priority", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.label) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dueDateIso,
                    onValueChange = { dueDateIso = it },
                    label = { Text("Due (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = dueTime,
                    onValueChange = { dueTime = it },
                    label = { Text("Time (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.weight(0.75f),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { dueDateIso = DateUtils.todayIso() }) { Text("Today") }
                TextButton(onClick = { dueDateIso = DateUtils.tomorrowIso() }) { Text("Tomorrow") }
                TextButton(onClick = { dueDateIso = "" }) { Text("No date") }
            }
            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Category") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onSave(
                        existing?.id ?: 0L,
                        title,
                        desc,
                        workspace,
                        category,
                        priority,
                        existing?.isCompleted ?: false,
                        dueDateIso.takeIf { it.isNotBlank() },
                        dueTime.takeIf { it.isNotBlank() }
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("task_save_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Task & Schedule Reminder")
            }
        }
    }
}

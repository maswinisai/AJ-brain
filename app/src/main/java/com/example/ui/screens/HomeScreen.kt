package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.NoteEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.UserSettings
import com.example.data.local.Workspace
import com.example.ui.components.BrainCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.WorkspaceBadge
import com.example.ui.state.AiTaskState
import com.example.ui.theme.BrainTheme
import com.example.utils.DateUtils

@Composable
fun HomeScreen(
    settings: UserSettings,
    notes: List<NoteEntity>,
    tasks: List<TaskEntity>,
    projects: List<ProjectEntity>,
    vaultCount: Int,
    dailyPulseState: AiTaskState<String>,
    onGenerateDailyPulse: () -> Unit,
    onOpenQuickCapture: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onNavigateToRoute: (String) -> Unit
) {
    val accents = BrainTheme.accents
    val pendingTasks = tasks.filter { !it.isCompleted }
        .sortedByDescending { TaskPriority.entries.firstOrNull { p -> p.name == it.priority }?.rank ?: 1 }
    val workPending = pendingTasks.count { it.workspace == Workspace.WORK.name }
    val personalPending = pendingTasks.count { it.workspace == Workspace.PERSONAL.name }
    val workNotes = notes.count { it.workspace == Workspace.WORK.name }
    val personalNotes = notes.count { it.workspace == Workspace.PERSONAL.name }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_brain)
    } else null

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Editorial Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_brain,
                        contentDescription = "AJ Brain neural background",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE80B1220),
                                        Color(0xB80B1220),
                                        Color(0x450B1220)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text(
                                    text = "AJ BRAIN • ${DateUtils.formatGreetingHeader().uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF99F6E4),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            IconButton(
                                onClick = { onNavigateToRoute("settings") },
                                modifier = Modifier.testTag("home_settings_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                    tint = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = DateUtils.formatGreetingSalutation(settings.userName),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (pendingTasks.isEmpty()) {
                                    "Your second brain is clear and ready to capture."
                                } else {
                                    "${pendingTasks.size} pending task${if (pendingTasks.size > 1) "s" else ""} • ${notes.size} smart notes • offline-first"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                    }
                }
            }

            // Quick Capture Pill
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("home_quick_capture_bar")
                        .clickable { onOpenQuickCapture() },
                    shape = RoundedCornerShape(16.dp),
                    color = accents.cardElevated,
                    border = BorderStroke(1.dp, accents.aiAccent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accents.aiContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = accents.aiAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quick Capture with AI",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Speak or type in English, தமிழ், or Tanglish",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.Rounded.Mic,
                            contentDescription = "Voice capture",
                            tint = accents.aiAccent
                        )
                    }
                }
            }

            // AI Daily Pulse Card
            item {
                BrainCard(
                    containerColor = accents.aiContainer.copy(alpha = 0.35f),
                    borderColor = accents.aiAccent.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = accents.aiAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "AI Daily Pulse",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(
                            onClick = onGenerateDailyPulse,
                            enabled = dailyPulseState !is AiTaskState.Loading,
                            modifier = Modifier.testTag("home_daily_pulse_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (dailyPulseState is AiTaskState.Idle) "Generate" else "Refresh")
                        }
                    }
                    AnimatedVisibility(visible = true) {
                        when (dailyPulseState) {
                            is AiTaskState.Idle -> Text(
                                text = "Tap Generate for a personalised briefing across your Work and Personal priorities in ${settings.aiLanguage.label}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            is AiTaskState.Loading -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = accents.aiAccent
                                )
                                Text("Synthesising your day...", style = MaterialTheme.typography.bodyMedium)
                            }
                            is AiTaskState.Streaming -> Text(
                                text = dailyPulseState.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            is AiTaskState.Success -> Text(
                                text = dailyPulseState.data,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            is AiTaskState.Error -> Text(
                                text = dailyPulseState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = accents.urgentAccent
                            )
                        }
                    }
                }
            }

            // Dual Workspace Switcher: Work Brain & Personal Brain
            item {
                SectionHeader(title = "Workspaces")
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WorkspaceCard(
                        title = "Work Brain",
                        subtitle = "$workPending tasks • $workNotes notes",
                        icon = Icons.Rounded.Work,
                        accent = accents.workAccent,
                        container = accents.workContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_work_brain_card"),
                        onClick = { onNavigateToRoute("work_brain") }
                    )
                    WorkspaceCard(
                        title = "Personal Brain",
                        subtitle = "$personalPending tasks • $personalNotes notes",
                        icon = Icons.Rounded.Person,
                        accent = accents.personalAccent,
                        container = accents.personalContainer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_personal_brain_card"),
                        onClick = { onNavigateToRoute("personal_brain") }
                    )
                }
            }

            // Key Metrics Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPill("Tasks", pendingTasks.size.toString(), accents.workAccent, Modifier.weight(1f)) {
                        onNavigateToRoute("tasks")
                    }
                    MetricPill("Notes", notes.size.toString(), accents.aiAccent, Modifier.weight(1f)) {
                        onNavigateToRoute("notes")
                    }
                    MetricPill("Projects", projects.size.toString(), accents.projectAccent, Modifier.weight(1f)) {
                        onNavigateToRoute("projects")
                    }
                    MetricPill("Vault", vaultCount.toString(), accents.vaultAccent, Modifier.weight(1f)) {
                        onNavigateToRoute("vault")
                    }
                }
            }

            // Today's Focus Tasks
            item {
                SectionHeader(
                    title = "Priority Focus",
                    actionLabel = "All Tasks",
                    onAction = { onNavigateToRoute("tasks") }
                )
            }

            if (pendingTasks.isEmpty()) {
                item {
                    BrainCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.TaskAlt,
                                contentDescription = null,
                                tint = accents.vaultAccent,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Nothing pending", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Use Quick Capture or paste a work bulletin in AI Brain to extract tasks.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                items(pendingTasks.take(4), key = { it.id }) { task ->
                    BrainCard(
                        onClick = { onNavigateToRoute("tasks") }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onToggleTask(task) },
                                modifier = Modifier.testTag("home_task_toggle_${task.id}")
                            ) {
                                Icon(
                                    imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (task.isCompleted) "Completed" else "Mark complete",
                                    tint = if (task.isCompleted) accents.vaultAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    WorkspaceBadge(task.workspace)
                                    PriorityBadge(task.priority)
                                    if (!task.dueDateIso.isNullOrBlank()) {
                                        Text(
                                            text = DateUtils.formatShortDate(task.dueDateIso),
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

            // Ecosystem Quick Access Grid
            item {
                SectionHeader(title = "Brain Modules")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ModuleTile("Project Hub", Icons.Rounded.RocketLaunch, accents.projectAccent, Modifier.weight(1f)) {
                            onNavigateToRoute("projects")
                        }
                        ModuleTile("Smart Calendar", Icons.Rounded.CalendarMonth, accents.workAccent, Modifier.weight(1f)) {
                            onNavigateToRoute("tasks")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ModuleTile("File Hub", Icons.Rounded.FolderOpen, accents.aiAccent, Modifier.weight(1f)) {
                            onNavigateToRoute("files")
                        }
                        ModuleTile("Clipboard", Icons.Rounded.ContentPaste, accents.personalAccent, Modifier.weight(1f)) {
                            onNavigateToRoute("clipboard")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        ModuleTile("Private Vault", Icons.Rounded.Lock, accents.vaultAccent, Modifier.weight(1f)) {
                            onNavigateToRoute("vault")
                        }
                        ModuleTile("AI Assistant", Icons.Rounded.Description, accents.aiAccent, Modifier.weight(1f)) {
                            onNavigateToRoute("ai")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = BrainTheme.accents.cardElevated,
        border = BorderStroke(1.dp, BrainTheme.accents.hairlineBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = BrainTheme.accents.cardElevated,
        border = BorderStroke(1.dp, BrainTheme.accents.hairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ModuleTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(58.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = BrainTheme.accents.cardElevated,
        border = BorderStroke(1.dp, BrainTheme.accents.hairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

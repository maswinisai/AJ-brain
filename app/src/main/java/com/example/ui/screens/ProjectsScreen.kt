package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ProjectEntity
import com.example.data.local.Workspace
import com.example.ui.components.BrainCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.WorkspaceBadge
import com.example.ui.theme.BrainTheme
import com.example.utils.DateUtils

@Composable
fun ProjectsScreen(
    projects: List<ProjectEntity>,
    onBack: () -> Unit,
    onSaveProject: (ProjectEntity) -> Unit,
    onDeleteProject: (ProjectEntity) -> Unit
) {
    val accents = BrainTheme.accents
    var editing by remember { mutableStateOf<ProjectEntity?>(null) }
    var showSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("Project Hub", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${projects.count { it.status == "Active" }} active projects",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (projects.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.RocketLaunch,
                                title = "Launch your first project",
                                subtitle = "Track personal goals, home renovations, or business rollouts with progress percentages and target dates.",
                                accentColor = accents.projectAccent,
                                actionLabel = "New Project",
                                onAction = {
                                    editing = null
                                    showSheet = true
                                }
                            )
                        }
                    } else {
                        items(projects, key = { it.id }) { proj ->
                            BrainCard(onClick = {
                                editing = proj
                                showSheet = true
                            }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        WorkspaceBadge(proj.workspace)
                                        Surface(
                                            color = accents.projectContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                proj.status,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accents.projectAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        "${proj.progressPercent}%",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = accents.projectAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(proj.name, style = MaterialTheme.typography.titleMedium)
                                if (proj.description.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        proj.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                LinearProgressIndicator(
                                    progress = { (proj.progressPercent / 100f).coerceIn(0f, 1f) },
                                    color = accents.projectAccent,
                                    trackColor = accents.projectContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                if (!proj.targetDateIso.isNullOrBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Target: ${DateUtils.formatShortDate(proj.targetDateIso)} (${proj.targetDateIso})",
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

        FloatingActionButton(
            onClick = {
                editing = null
                showSheet = true
            },
            containerColor = accents.projectAccent,
            contentColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add project")
        }
    }

    if (showSheet) {
        ProjectEditorSheet(
            existing = editing,
            onDismiss = { showSheet = false },
            onSave = {
                onSaveProject(it)
                showSheet = false
            },
            onDelete = {
                onDeleteProject(it)
                showSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProjectEditorSheet(
    existing: ProjectEntity?,
    onDismiss: () -> Unit,
    onSave: (ProjectEntity) -> Unit,
    onDelete: (ProjectEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var desc by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var workspace by remember(existing) {
        mutableStateOf(if (existing?.workspace == Workspace.PERSONAL.name) Workspace.PERSONAL else Workspace.WORK)
    }
    var status by remember(existing) { mutableStateOf(existing?.status ?: "Active") }
    var progress by remember(existing) { mutableFloatStateOf((existing?.progressPercent ?: 0).toFloat()) }
    var targetDate by remember(existing) { mutableStateOf(existing?.targetDateIso ?: "") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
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
                Text(if (existing == null) "New Project" else "Edit Project", style = MaterialTheme.typography.titleLarge)
                Row {
                    if (existing != null) {
                        IconButton(onClick = { onDelete(existing) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = BrainTheme.accents.urgentAccent)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Project name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("Description & milestones") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Workspace.entries.forEach { ws ->
                    FilterChip(selected = workspace == ws, onClick = { workspace = ws }, label = { Text(ws.label) })
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Active", "On Hold", "Completed").forEach { s ->
                    FilterChip(selected = status == s, onClick = {
                        status = s
                        if (s == "Completed") progress = 100f
                    }, label = { Text(s) })
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Progress: ${progress.toInt()}%", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = progress,
                onValueChange = { progress = it },
                valueRange = 0f..100f
            )
            OutlinedTextField(
                value = targetDate,
                onValueChange = { targetDate = it },
                label = { Text("Target Date (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onSave(
                        ProjectEntity(
                            id = existing?.id ?: 0L,
                            name = name.trim(),
                            description = desc.trim(),
                            workspace = workspace.name,
                            status = status,
                            progressPercent = progress.toInt(),
                            targetDateIso = targetDate.trim().takeIf { it.isNotBlank() }
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Project")
            }
        }
    }
}

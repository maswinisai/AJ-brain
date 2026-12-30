package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.ai.ExtractedTask
import com.example.data.local.OpsItemEntity
import com.example.data.local.Workspace
import com.example.ui.components.BrainCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.state.AiTaskState
import com.example.ui.state.BulletinAnalysisResult
import com.example.ui.theme.BrainTheme
import com.example.utils.DateUtils

private val WORK_SECTIONS = listOf("All", "Checklist", "Stock & Expiry", "Shifts", "Maintenance", "Sales", "Inspection")
private val PERSONAL_SECTIONS = listOf("All", "Family", "Finances", "Property", "Visa & Legal", "Shopping", "Goals")

@Composable
fun WorkspaceOpsScreen(
    workspace: Workspace,
    items: List<OpsItemEntity>,
    bulletinState: AiTaskState<BulletinAnalysisResult>,
    onBack: () -> Unit,
    onSaveItem: (OpsItemEntity) -> Unit,
    onToggleDone: (OpsItemEntity) -> Unit,
    onDeleteItem: (OpsItemEntity) -> Unit,
    onAnalyseBulletin: (String, Workspace) -> Unit,
    onResetBulletin: () -> Unit,
    onApproveExtractedTasks: (List<ExtractedTask>) -> Unit
) {
    val isWork = workspace == Workspace.WORK
    val accents = BrainTheme.accents
    val accentColor = if (isWork) accents.workAccent else accents.personalAccent
    val containerColor = if (isWork) accents.workContainer else accents.personalContainer
    val sections = if (isWork) WORK_SECTIONS else PERSONAL_SECTIONS

    var selectedSection by remember { mutableStateOf("All") }
    var editingItem by remember { mutableStateOf<OpsItemEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showBulletinSheet by remember { mutableStateOf(false) }

    val wsItems = remember(items, workspace, selectedSection) {
        items.filter { it.workspace == workspace.name }
            .filter { selectedSection == "All" || it.section == selectedSection }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ops_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(containerColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isWork) Icons.Rounded.Work else Icons.Rounded.Person,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isWork) "Work Brain" else "Personal Brain", style = MaterialTheme.typography.titleLarge)
                        Text(
                            if (isWork) "Daily business operations & checklists" else "Private life, family & deadlines",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isWork) {
                        TextButton(onClick = { showBulletinSheet = true }) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = accents.aiAccent)
                            Spacer(Modifier.width(4.dp))
                            Text("Bulletin", color = accents.aiAccent)
                        }
                    }
                }

                // Section Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sections.forEach { sec ->
                        FilterChip(
                            selected = selectedSection == sec,
                            onClick = { selectedSection = sec },
                            label = { Text(sec) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isWork) {
                        item {
                            BrainCard(
                                containerColor = accents.workContainer.copy(alpha = 0.35f),
                                borderColor = accents.workAccent.copy(alpha = 0.3f)
                            ) {
                                Text("Offline Operations Hub", style = MaterialTheme.typography.titleSmall, color = accents.workAccent)
                                Text(
                                    "Track staff shifts, stock expiries, inspection prep, sales totals, and maintenance logs locally. Authorised external systems like Napier V5 can be connected in a future phase.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (wsItems.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = if (isWork) Icons.Rounded.Work else Icons.Rounded.Person,
                                title = "No ${if (selectedSection == "All") "" else "$selectedSection "}entries yet",
                                subtitle = if (isWork) {
                                    "Add operational checklists, stock expiry reminders, shift notes, or analyse a weekly bulletin."
                                } else {
                                    "Keep family plans, visa deadlines, mortgage reminders, and shopping lists separated from work."
                                },
                                accentColor = accentColor,
                                actionLabel = "Add Entry",
                                onAction = {
                                    editingItem = null
                                    showEditor = true
                                }
                            )
                        }
                    } else {
                        items(wsItems, key = { it.id }) { item ->
                            BrainCard(onClick = {
                                editingItem = item
                                showEditor = true
                            }) {
                                Row(verticalAlignment = Alignment.Top) {
                                    IconButton(onClick = { onToggleDone(item) }) {
                                        Icon(
                                            if (item.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (item.isDone) "Completed" else "Mark done",
                                            tint = if (item.isDone) accents.vaultAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(color = containerColor, shape = RoundedCornerShape(6.dp)) {
                                                Text(
                                                    item.section,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accentColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            if (item.metricValue.isNotBlank()) {
                                                Text(
                                                    item.metricValue,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accentColor
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        if (item.detail.isNotBlank()) {
                                            Text(
                                                item.detail,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2
                                            )
                                        }
                                        if (!item.metaDateIso.isNullOrBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                "Date: ${DateUtils.formatShortDate(item.metaDateIso)} (${item.metaDateIso})",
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
            }
        }

        FloatingActionButton(
            onClick = {
                editingItem = null
                showEditor = true
            },
            containerColor = accentColor,
            contentColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("ops_add_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add item")
        }
    }

    if (showEditor) {
        OpsItemEditorSheet(
            workspace = workspace,
            sections = sections.filter { it != "All" },
            defaultSection = if (selectedSection != "All") selectedSection else sections[1],
            existing = editingItem,
            onDismiss = { showEditor = false },
            onSave = { entity ->
                onSaveItem(entity)
                showEditor = false
            },
            onDelete = { entity ->
                onDeleteItem(entity)
                showEditor = false
            }
        )
    }

    if (showBulletinSheet) {
        BulletinAnalyzerSheet(
            state = bulletinState,
            onDismiss = {
                onResetBulletin()
                showBulletinSheet = false
            },
            onAnalyse = onAnalyseBulletin,
            onApproveTasks = { list ->
                onApproveExtractedTasks(list)
                onResetBulletin()
                showBulletinSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpsItemEditorSheet(
    workspace: Workspace,
    sections: List<String>,
    defaultSection: String,
    existing: OpsItemEntity?,
    onDismiss: () -> Unit,
    onSave: (OpsItemEntity) -> Unit,
    onDelete: (OpsItemEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accents = BrainTheme.accents
    var section by remember(existing) { mutableStateOf(existing?.section ?: defaultSection) }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var detail by remember(existing) { mutableStateOf(existing?.detail ?: "") }
    var metaDateIso by remember(existing) { mutableStateOf(existing?.metaDateIso ?: "") }
    var metricValue by remember(existing) { mutableStateOf(existing?.metricValue ?: "") }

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
                Text(if (existing == null) "New ${workspace.label} Entry" else "Edit Entry", style = MaterialTheme.typography.titleLarge)
                Row {
                    if (existing != null) {
                        IconButton(onClick = { onDelete(existing) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = accents.urgentAccent)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sections.forEach { sec ->
                    FilterChip(
                        selected = section == sec,
                        onClick = { section = sec },
                        label = { Text(sec) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = detail,
                onValueChange = { detail = it },
                label = { Text("Notes / Details") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = metaDateIso,
                    onValueChange = { metaDateIso = it },
                    label = { Text("Date / Expiry (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = metricValue,
                    onValueChange = { metricValue = it },
                    label = { Text("Qty / £ / Time") },
                    singleLine = true,
                    modifier = Modifier.weight(0.75f),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    onSave(
                        OpsItemEntity(
                            id = existing?.id ?: 0L,
                            workspace = workspace.name,
                            section = section,
                            title = title.trim(),
                            detail = detail.trim(),
                            metaDateIso = metaDateIso.trim().takeIf { it.isNotBlank() },
                            metricValue = metricValue.trim(),
                            isDone = existing?.isDone ?: false
                        )
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Entry")
            }
        }
    }
}

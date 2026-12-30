package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.ExtractedTask
import com.example.data.ai.NoteAnalysisResult
import com.example.data.local.NoteEntity
import com.example.data.local.Workspace
import com.example.ui.components.BrainCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.WorkspaceBadge
import com.example.ui.components.shareText
import com.example.ui.state.AiTaskState
import com.example.ui.theme.BrainTheme
import com.example.utils.DateUtils

@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    noteAnalysisState: AiTaskState<NoteAnalysisResult>,
    onSaveNote: (Long, String, String, Workspace, String, String, Boolean) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onAnalyseNote: (String, String) -> Unit,
    onResetNoteAnalysis: () -> Unit,
    onAddExtractedTasks: (List<ExtractedTask>) -> Unit
) {
    val context = LocalContext.current
    val accents = BrainTheme.accents
    var searchQuery by remember { mutableStateOf("") }
    var filterWorkspace by remember { mutableStateOf<String>("ALL") }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val filteredNotes = remember(notes, searchQuery, filterWorkspace) {
        notes.filter { note ->
            val matchesWs = filterWorkspace == "ALL" || note.workspace == filterWorkspace
            val matchesQuery = searchQuery.isBlank() ||
                note.title.contains(searchQuery, ignoreCase = true) ||
                note.content.contains(searchQuery, ignoreCase = true) ||
                note.tags.contains(searchQuery, ignoreCase = true) ||
                note.category.contains(searchQuery, ignoreCase = true)
            matchesWs && matchesQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp)
            ) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                    Text("Smart Notes", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "${notes.size} stored offline in your private knowledge base",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notes_search_input"),
                        placeholder = { Text("Search notes, categories, or tags...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ALL" to "All", "WORK" to "Work Brain", "PERSONAL" to "Personal Brain").forEach { (key, label) ->
                            FilterChip(
                                selected = filterWorkspace == key,
                                onClick = { filterWorkspace = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredNotes.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.Description,
                                title = if (notes.isEmpty()) "Capture your first Smart Note" else "No matching notes",
                                subtitle = "Store ideas, meeting summaries, checklists, or policies. Tap AI Polish inside any note to auto-tag and extract tasks.",
                                actionLabel = "New Smart Note",
                                onAction = {
                                    editingNote = null
                                    showEditor = true
                                }
                            )
                        }
                    } else {
                        items(filteredNotes, key = { it.id }) { note ->
                            BrainCard(onClick = {
                                editingNote = note
                                showEditor = true
                            }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        WorkspaceBadge(note.workspace)
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                note.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(onClick = { onTogglePin(note) }) {
                                            Icon(
                                                Icons.Rounded.PushPin,
                                                contentDescription = if (note.isPinned) "Unpin note" else "Pin note",
                                                tint = if (note.isPinned) accents.aiAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = { shareText(context, note.title, note.content) }) {
                                            Icon(
                                                Icons.Rounded.Share,
                                                contentDescription = "Share note",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (note.content.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (note.tags.isNotBlank()) "#${note.tags.replace(",", " #").replace("  ", " ")}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accents.aiAccent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = DateUtils.formatTimestamp(note.updatedAt),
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
                editingNote = null
                showEditor = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("notes_add_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add Smart Note")
        }
    }

    if (showEditor) {
        NoteEditorSheet(
            existing = editingNote,
            analysisState = noteAnalysisState,
            onDismiss = {
                onResetNoteAnalysis()
                showEditor = false
            },
            onSave = { id, title, content, ws, cat, tags, pinned ->
                onSaveNote(id, title, content, ws, cat, tags, pinned)
                onResetNoteAnalysis()
                showEditor = false
            },
            onDelete = { note ->
                onDeleteNote(note)
                onResetNoteAnalysis()
                showEditor = false
            },
            onAiPolish = onAnalyseNote,
            onAddTasks = onAddExtractedTasks
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteEditorSheet(
    existing: NoteEntity?,
    analysisState: AiTaskState<NoteAnalysisResult>,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, Workspace, String, String, Boolean) -> Unit,
    onDelete: (NoteEntity) -> Unit,
    onAiPolish: (String, String) -> Unit,
    onAddTasks: (List<ExtractedTask>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accents = BrainTheme.accents
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var content by remember(existing) { mutableStateOf(existing?.content ?: "") }
    var workspace by remember(existing) {
        mutableStateOf(
            if (existing?.workspace == Workspace.WORK.name) Workspace.WORK else Workspace.PERSONAL
        )
    }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "General") }
    var tags by remember(existing) { mutableStateOf(existing?.tags ?: "") }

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
                Text(if (existing == null) "New Smart Note" else "Edit Note", style = MaterialTheme.typography.titleLarge)
                Row {
                    if (existing != null) {
                        IconButton(onClick = { onDelete(existing) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", tint = accents.urgentAccent)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Workspace.entries.forEach { ws ->
                    FilterChip(
                        selected = workspace == ws,
                        onClick = { workspace = ws },
                        label = { Text(ws.label) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_title_input"),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Note content") },
                minLines = 5,
                maxLines = 12,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_body_input"),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (comma)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            Spacer(Modifier.height(12.dp))

            // AI Polish & Categorise Button
            Button(
                onClick = { onAiPolish(title, content) },
                enabled = (title.isNotBlank() || content.isNotBlank()) && analysisState !is AiTaskState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_ai_polish_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accents.aiAccent)
            ) {
                if (analysisState is AiTaskState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.surface)
                    Spacer(Modifier.width(8.dp))
                    Text("Analysing & Polishing...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("AI Polish, Auto-Tag & Extract Tasks")
                }
            }

            if (analysisState is AiTaskState.Error) {
                Spacer(Modifier.height(8.dp))
                Text(analysisState.message, style = MaterialTheme.typography.bodySmall, color = accents.urgentAccent)
            }

            if (analysisState is AiTaskState.Success) {
                val res = analysisState.data
                Spacer(Modifier.height(10.dp))
                BrainCard(
                    containerColor = accents.aiContainer.copy(alpha = 0.4f),
                    borderColor = accents.aiAccent.copy(alpha = 0.4f)
                ) {
                    Text("AI Suggestion: ${res.workspace.label} • ${res.category}", style = MaterialTheme.typography.labelMedium, color = accents.aiAccent)
                    Spacer(Modifier.height(4.dp))
                    Text(res.summary, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                title = res.suggestedTitle
                                content = res.polishedContent
                                workspace = res.workspace
                                category = res.category
                                tags = res.tags.joinToString(", ")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Apply Changes")
                        }
                        if (res.extractedTasks.isNotEmpty()) {
                            Button(
                                onClick = { onAddTasks(res.extractedTasks) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accents.workAccent)
                            ) {
                                Text("Add ${res.extractedTasks.size} Tasks")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onSave(existing?.id ?: 0L, title, content, workspace, category, tags, existing?.isPinned ?: false) },
                enabled = title.isNotBlank() || content.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("note_save_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Note")
            }
        }
    }
}

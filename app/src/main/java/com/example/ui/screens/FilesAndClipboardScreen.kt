package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClipboardEntity
import com.example.data.local.FileItemEntity
import com.example.data.local.Workspace
import com.example.ui.components.BrainCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.WorkspaceBadge
import com.example.ui.components.copyToSystemClipboard
import com.example.ui.components.readFromSystemClipboard
import com.example.ui.components.shareText
import com.example.ui.theme.BrainTheme
import com.example.utils.DateUtils

@Composable
fun FileHubScreen(
    files: List<FileItemEntity>,
    onBack: () -> Unit,
    onAddFile: (FileItemEntity) -> Unit,
    onDeleteFile: (FileItemEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val accents = BrainTheme.accents
    var selectedWs by remember { mutableStateOf(Workspace.WORK) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var name = "Document"
            var size = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            onAddFile(
                FileItemEntity(
                    displayName = name,
                    uriString = uri.toString(),
                    mimeType = mime,
                    workspace = selectedWs.name,
                    sizeBytes = size
                )
            )
        }
    }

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
                        .padding(start = 6.dp, end = 16.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("File Hub", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Zero-permission document index & quick sharing",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Workspace.entries.forEach { ws ->
                        FilterChip(
                            selected = selectedWs == ws,
                            onClick = { selectedWs = ws },
                            label = { Text("Add to ${ws.label}") }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (files.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.FolderOpen,
                                title = "Organise key documents",
                                subtitle = "Pin PDFs, policies, receipts, or spreadsheets via Android's private file picker—no broad storage permissions required.",
                                actionLabel = "Attach Document",
                                onAction = { openDocLauncher.launch(arrayOf("*/*")) }
                            )
                        }
                    } else {
                        items(files, key = { it.id }) { file ->
                            BrainCard(onClick = {
                                runCatching {
                                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(file.uriString), file.mimeType)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(viewIntent)
                                }.onFailure {
                                    onMessage("No app available to preview this file.")
                                }
                            }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Description,
                                        contentDescription = null,
                                        tint = accents.aiAccent,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            file.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            WorkspaceBadge(file.workspace)
                                            Text(
                                                "${formatFileSize(file.sizeBytes)} • ${DateUtils.formatTimestamp(file.addedAt)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        runCatching {
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = file.mimeType
                                                putExtra(Intent.EXTRA_STREAM, Uri.parse(file.uriString))
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(send, "Share file"))
                                        }.onFailure { onMessage("Unable to share file.") }
                                    }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share file", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteFile(file) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = accents.urgentAccent, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { openDocLauncher.launch(arrayOf("*/*")) },
            containerColor = accents.aiAccent,
            contentColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Attach document")
        }
    }
}

@Composable
fun ClipboardScreen(
    items: List<ClipboardEntity>,
    onBack: () -> Unit,
    onSaveItem: (ClipboardEntity) -> Unit,
    onTogglePin: (ClipboardEntity) -> Unit,
    onDeleteItem: (ClipboardEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val accents = BrainTheme.accents
    var showAddSheet by remember { mutableStateOf(false) }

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
                        .padding(start = 6.dp, end = 16.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Universal Clipboard", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Reusable snippets, replies & templates",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedButton(
                            onClick = {
                                val clipped = readFromSystemClipboard(context)
                                if (clipped != null) {
                                    onSaveItem(
                                        ClipboardEntity(
                                            label = clipped.lineSequence().firstOrNull()?.take(32) ?: "Clipped Text",
                                            content = clipped
                                        )
                                    )
                                } else {
                                    onMessage("System clipboard is currently empty.")
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.ContentPaste, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Paste & Save from Device Clipboard")
                        }
                    }

                    if (items.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.ContentPaste,
                                title = "No saved snippets yet",
                                subtitle = "Pin addresses, staff message templates, links, or quick replies for instant one-tap copying and sharing.",
                                accentColor = accents.personalAccent,
                                actionLabel = "Add Snippet",
                                onAction = { showAddSheet = true }
                            )
                        }
                    } else {
                        items(items, key = { it.id }) { clip ->
                            BrainCard {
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
                                        Text(clip.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        WorkspaceBadge(clip.workspace)
                                    }
                                    Row {
                                        IconButton(onClick = { onTogglePin(clip) }) {
                                            Icon(
                                                Icons.Rounded.PushPin,
                                                contentDescription = "Pin",
                                                tint = if (clip.isPinned) accents.aiAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(onClick = {
                                            copyToSystemClipboard(context, clip.label, clip.content)
                                            onMessage("Copied '${clip.label}'")
                                        }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { shareText(context, clip.label, clip.content) }) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(onClick = { onDeleteItem(clip) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = accents.urgentAccent, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Text(
                                    clip.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddSheet = true },
            containerColor = accents.personalAccent,
            contentColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add snippet")
        }
    }

    if (showAddSheet) {
        ClipboardEditorSheet(
            onDismiss = { showAddSheet = false },
            onSave = {
                onSaveItem(it)
                showAddSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClipboardEditorSheet(
    onDismiss: () -> Unit,
    onSave: (ClipboardEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var workspace by remember { mutableStateOf(Workspace.PERSONAL) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New Snippet", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close") }
            }
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Text content") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Workspace.entries.forEach { ws ->
                    FilterChip(selected = workspace == ws, onClick = { workspace = ws }, label = { Text(ws.label) })
                }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    onSave(
                        ClipboardEntity(
                            label = label.trim().ifBlank { content.take(28) },
                            content = content.trim(),
                            workspace = workspace.name
                        )
                    )
                },
                enabled = content.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Snippet")
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes <= 0L -> "Local"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024} KB"
    else -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
}

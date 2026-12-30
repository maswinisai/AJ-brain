package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ai.QuickCaptureClassification
import com.example.data.local.AiLanguage
import com.example.data.local.ClipboardEntity
import com.example.data.local.TaskPriority
import com.example.data.local.Workspace
import com.example.ui.state.AiTaskState
import com.example.ui.theme.BrainTheme

@Composable
fun BrainCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = BrainTheme.accents.cardElevated,
    borderColor: Color = BrainTheme.accents.hairlineBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun WorkspaceBadge(workspace: String, modifier: Modifier = Modifier) {
    val isWork = workspace.equals(Workspace.WORK.name, ignoreCase = true)
    val accents = BrainTheme.accents
    val bg = if (isWork) accents.workContainer else accents.personalContainer
    val fg = if (isWork) accents.workAccent else accents.personalAccent
    val icon = if (isWork) Icons.Rounded.Work else Icons.Rounded.Person
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
            Text(
                text = if (isWork) "Work" else "Personal",
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}

@Composable
fun PriorityBadge(priority: String, modifier: Modifier = Modifier) {
    val accents = BrainTheme.accents
    val (label, bg, fg) = when (priority.uppercase()) {
        TaskPriority.URGENT.name -> Triple("Urgent", accents.urgentContainer, accents.urgentAccent)
        TaskPriority.HIGH.name -> Triple("High", accents.personalContainer, accents.personalAccent)
        else -> Triple("Normal", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    accentColor: Color = BrainTheme.accents.aiAccent,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    BrainCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun rememberVoiceInputLauncher(
    language: AiLanguage,
    onTextRecognized: (String) -> Unit,
    onMessage: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = matches?.firstOrNull()
            if (!text.isNullOrBlank()) {
                onTextRecognized(text)
            }
        }
    }

    val startIntent = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechTag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to AJ Brain (${language.label})...")
        }
        runCatching { speechLauncher.launch(intent) }.onFailure {
            onMessage("Voice recognition is not available on this device.")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startIntent()
        else onMessage("Microphone permission is needed for voice input.")
    }

    return {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) startIntent() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
}

fun copyToSystemClipboard(context: Context, label: String, text: String) {
    val mgr = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    mgr.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun readFromSystemClipboard(context: Context): String? {
    val mgr = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = mgr.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()?.takeIf { it.isNotBlank() }
}

fun shareText(context: Context, title: String, content: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, content)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share via"))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCaptureBottomSheet(
    initialText: String = "",
    language: AiLanguage,
    aiState: AiTaskState<QuickCaptureClassification>,
    onDismiss: () -> Unit,
    onAskAiSort: (String) -> Unit,
    onSaveTask: (String, String, Workspace, String, TaskPriority, String?) -> Unit,
    onSaveNote: (String, String, Workspace, String) -> Unit,
    onSaveClipboard: (ClipboardEntity) -> Unit,
    onMessage: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rawText by remember(initialText) { mutableStateOf(initialText) }
    var manualWorkspace by remember { mutableStateOf(Workspace.PERSONAL) }
    val launchVoice = rememberVoiceInputLauncher(
        language = language,
        onTextRecognized = { spoken -> rawText = if (rawText.isBlank()) spoken else "$rawText $spoken" },
        onMessage = onMessage
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = BrainTheme.accents.aiAccent
                    )
                    Text("Quick Capture", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
            Text(
                text = "Type or speak in English, தமிழ், or Tanglish. AI can route it to Notes, Tasks, or Clipboard automatically.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_capture_input"),
                placeholder = { Text("e.g., Check fridge temperature logs tomorrow 8am") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    IconButton(onClick = launchVoice) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Voice input", tint = BrainTheme.accents.aiAccent)
                    }
                }
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Workspace.entries.forEach { ws ->
                    FilterChip(
                        selected = manualWorkspace == ws,
                        onClick = { manualWorkspace = ws },
                        label = { Text(ws.label) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            when (aiState) {
                is AiTaskState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Understanding & organising...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is AiTaskState.Error -> {
                    Surface(
                        color = BrainTheme.accents.urgentContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = BrainTheme.accents.urgentAccent,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                is AiTaskState.Success -> {
                    val c = aiState.data
                    BrainCard(
                        containerColor = BrainTheme.accents.aiContainer.copy(alpha = 0.45f),
                        borderColor = BrainTheme.accents.aiAccent.copy(alpha = 0.4f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = BrainTheme.accents.aiAccent, modifier = Modifier.size(18.dp))
                            Text(
                                "AI suggests: ${c.destination} • ${c.workspace.label} • ${c.category}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(c.title, style = MaterialTheme.typography.titleSmall)
                        if (c.content.isNotBlank() && c.content != c.title) {
                            Text(
                                c.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!c.dueDateIso.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("Due: ${c.dueDateIso}", style = MaterialTheme.typography.labelSmall, color = BrainTheme.accents.aiAccent)
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                when (c.destination.uppercase()) {
                                    "TASK" -> onSaveTask(c.title, c.content, c.workspace, c.category, c.priority, c.dueDateIso)
                                    "CLIPBOARD" -> onSaveClipboard(
                                        ClipboardEntity(label = c.title, content = c.content, workspace = c.workspace.name)
                                    )
                                    else -> onSaveNote(c.title, c.content, c.workspace, c.category)
                                }
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrainTheme.accents.aiAccent)
                        ) {
                            Text("Approve & Save to ${c.destination.lowercase().replaceFirstChar { it.uppercase() }}")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
                else -> Unit
            }

            Button(
                onClick = { onAskAiSort(rawText) },
                enabled = rawText.isNotBlank() && aiState !is AiTaskState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("quick_capture_ai_sort_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("AI Auto-Organise")
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (rawText.isNotBlank()) {
                            onSaveTask(rawText.take(80), rawText, manualWorkspace, "General", TaskPriority.NORMAL, null)
                            onDismiss()
                        }
                    },
                    enabled = rawText.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.TaskAlt, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Task")
                }
                OutlinedButton(
                    onClick = {
                        if (rawText.isNotBlank()) {
                            onSaveNote(rawText.take(40), rawText, manualWorkspace, "Quick Note")
                            onDismiss()
                        }
                    },
                    enabled = rawText.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Description, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Note")
                }
                OutlinedButton(
                    onClick = {
                        if (rawText.isNotBlank()) {
                            onSaveClipboard(
                                ClipboardEntity(
                                    label = rawText.take(28),
                                    content = rawText,
                                    workspace = manualWorkspace.name
                                )
                            )
                            onDismiss()
                        }
                    },
                    enabled = rawText.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clip")
                }
            }
        }
    }
}

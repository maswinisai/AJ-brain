package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ai.ExtractedTask
import com.example.data.local.AiLanguage
import com.example.data.local.ChatMessageEntity
import com.example.data.local.UserSettings
import com.example.data.local.Workspace
import com.example.ui.components.BrainCard
import com.example.ui.components.PriorityBadge
import com.example.ui.components.WorkspaceBadge
import com.example.ui.components.copyToSystemClipboard
import com.example.ui.components.rememberVoiceInputLauncher
import com.example.ui.state.AiTaskState
import com.example.ui.state.BulletinAnalysisResult
import com.example.ui.theme.BrainTheme
import com.example.utils.DateUtils

@Composable
fun AiBrainScreen(
    settings: UserSettings,
    messages: List<ChatMessageEntity>,
    chatAiState: AiTaskState<String>,
    bulletinState: AiTaskState<BulletinAnalysisResult>,
    onLanguageChange: (AiLanguage) -> Unit,
    onSendMessage: (String, Bitmap?) -> Unit,
    onClearChat: () -> Unit,
    onAnalyseBulletin: (String, Workspace) -> Unit,
    onResetBulletin: () -> Unit,
    onApproveExtractedTasks: (List<ExtractedTask>) -> Unit,
    onSaveReplyAsNote: (String, String, Workspace, String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val accents = BrainTheme.accents
    var inputText by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showBulletinSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val raw = BitmapFactory.decodeStream(stream)
                    if (raw != null) {
                        val maxSide = 1280
                        val scale = minOf(maxSide.toFloat() / raw.width, maxSide.toFloat() / raw.height, 1f)
                        attachedBitmap = if (scale < 1f) {
                            Bitmap.createScaledBitmap(raw, (raw.width * scale).toInt(), (raw.height * scale).toInt(), true)
                        } else raw
                    }
                }
            }.onFailure {
                onMessage("Could not load selected image.")
            }
        }
    }

    val launchVoice = rememberVoiceInputLauncher(
        language = settings.aiLanguage,
        onTextRecognized = { spoken ->
            inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
        },
        onMessage = onMessage
    )

    LaunchedEffect(messages.size, chatAiState) {
        val total = messages.size + if (chatAiState is AiTaskState.Streaming || chatAiState is AiTaskState.Loading) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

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
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accents.aiContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = accents.aiAccent)
                    }
                    Column {
                        Text("AI Brain", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = if (settings.shareContextWithAi) "Context-aware • Private" else "Private mode (context off)",
                            style = MaterialTheme.typography.labelSmall,
                            color = accents.aiAccent
                        )
                    }
                }
                if (messages.isNotEmpty()) {
                    IconButton(onClick = onClearChat, modifier = Modifier.testTag("ai_clear_chat_button")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear conversation")
                    }
                }
            }

            // Language & Quick Action Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = settings.aiLanguage == lang,
                        onClick = { onLanguageChange(lang) },
                        label = { Text(lang.label) },
                        modifier = Modifier.testTag("ai_lang_${lang.name.lowercase()}")
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = { showBulletinSheet = true },
                    label = { Text("Analyse Bulletin") },
                    leadingIcon = { Icon(Icons.Rounded.Summarize, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("ai_bulletin_chip")
                )
            }

            // Conversation list
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty() && chatAiState is AiTaskState.Idle) {
                    item {
                        BrainCard(
                            containerColor = accents.aiContainer.copy(alpha = 0.35f),
                            borderColor = accents.aiAccent.copy(alpha = 0.3f)
                        ) {
                            Text(
                                "Ask anything in ${settings.aiLanguage.label}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Plan shifts, analyse store bulletins, summarise pending tasks, attach a photo of a document, or draft professional messages.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(14.dp))
                            val prompts = listOf(
                                "Summarise my pending tasks and prioritise today",
                                "Draft a polite WhatsApp reminder for staff shift handover",
                                "Help me plan my week across work and personal goals"
                            )
                            prompts.forEach { p ->
                                Surface(
                                    onClick = { onSendMessage(p, null) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = accents.cardElevated,
                                    border = BorderStroke(1.dp, accents.hairlineBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = p,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { showBulletinSheet = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Description, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Paste Bulletin → Extract Tasks")
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onCopy = {
                            copyToSystemClipboard(context, "AJ Brain Reply", msg.content)
                            onMessage("Copied to clipboard")
                        },
                        onSaveNote = {
                            onSaveReplyAsNote(
                                msg.content.lineSequence().firstOrNull()?.take(42) ?: "AI Note",
                                msg.content,
                                Workspace.WORK,
                                "AI Insight"
                            )
                        }
                    )
                }

                if (chatAiState is AiTaskState.Loading) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = accents.cardElevated,
                            border = BorderStroke(1.dp, accents.hairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = accents.aiAccent
                                )
                                Text("Thinking...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                if (chatAiState is AiTaskState.Streaming) {
                    item {
                        ChatBubble(
                            message = ChatMessageEntity(
                                role = "model",
                                content = chatAiState.text
                            ),
                            isStreaming = true,
                            onCopy = {},
                            onSaveNote = {}
                        )
                    }
                }

                if (chatAiState is AiTaskState.Error) {
                    item {
                        Surface(
                            color = accents.urgentContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = chatAiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = accents.urgentAccent,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }

            // Attached image preview
            if (attachedBitmap != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Image(
                            bitmap = attachedBitmap!!.asImageBitmap(),
                            contentDescription = "Attached photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        IconButton(
                            onClick = { attachedBitmap = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove image",
                                tint = MaterialTheme.colorScheme.onError,
                                modifier = Modifier
                                    .size(18.dp)
                                    .background(MaterialTheme.colorScheme.error, CircleShape)
                                    .padding(2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Image attached for multimodal analysis",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Composer bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("ai_attach_image_button")
                    ) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = "Attach image",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_prompt_input"),
                        placeholder = {
                            Text(
                                "Ask in ${settings.aiLanguage.label}...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(20.dp),
                        trailingIcon = {
                            IconButton(onClick = launchVoice) {
                                Icon(
                                    Icons.Rounded.Mic,
                                    contentDescription = "Voice input",
                                    tint = accents.aiAccent
                                )
                            }
                        }
                    )
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            val text = inputText
                            val img = attachedBitmap
                            inputText = ""
                            attachedBitmap = null
                            onSendMessage(text, img)
                        },
                        enabled = (inputText.isNotBlank() || attachedBitmap != null) &&
                            chatAiState !is AiTaskState.Loading && chatAiState !is AiTaskState.Streaming,
                        modifier = Modifier
                            .testTag("ai_send_button")
                            .background(
                                color = if (inputText.isNotBlank() || attachedBitmap != null) accents.aiAccent else MaterialTheme.colorScheme.surfaceVariant,
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send",
                            tint = if (inputText.isNotBlank() || attachedBitmap != null) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showBulletinSheet) {
        BulletinAnalyzerSheet(
            state = bulletinState,
            onDismiss = {
                onResetBulletin()
                showBulletinSheet = false
            },
            onAnalyse = onAnalyseBulletin,
            onApproveTasks = { selected ->
                onApproveExtractedTasks(selected)
                onResetBulletin()
                showBulletinSheet = false
            }
        )
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageEntity,
    isStreaming: Boolean = false,
    onCopy: () -> Unit,
    onSaveNote: () -> Unit
) {
    val isUser = message.role == "user"
    val accents = BrainTheme.accents
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = if (isUser) MaterialTheme.colorScheme.primary else accents.cardElevated,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            border = if (isUser) null else BorderStroke(1.dp, accents.hairlineBorder),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (message.hasAttachment) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (isUser) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else accents.aiAccent
                        )
                        Text(
                            "Image attached",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else accents.aiAccent
                        )
                    }
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
            }
        }
        if (!isUser && !isStreaming) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCopy) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "Copy reply",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onSaveNote) {
                    Icon(
                        Icons.Rounded.NoteAdd,
                        contentDescription = "Save reply as note",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = DateUtils.formatTimestamp(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulletinAnalyzerSheet(
    state: AiTaskState<BulletinAnalysisResult>,
    onDismiss: () -> Unit,
    onAnalyse: (String, Workspace) -> Unit,
    onApproveTasks: (List<ExtractedTask>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accents = BrainTheme.accents
    var rawText by remember { mutableStateOf("") }
    var defaultWorkspace by remember { mutableStateOf(Workspace.WORK) }
    val selectedIndices = remember { mutableStateListOf<Int>() }

    LaunchedEffect(state) {
        if (state is AiTaskState.Success) {
            selectedIndices.clear()
            state.data.tasks.indices.forEach { selectedIndices.add(it) }
        }
    }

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
                Text("AI Bulletin & Text Analyser", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }
            Text(
                "Paste a weekly work bulletin, email, or WhatsApp message. Gemini will summarise it and extract actionable tasks with deadlines for your approval.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Workspace.entries.forEach { ws ->
                    FilterChip(
                        selected = defaultWorkspace == ws,
                        onClick = { defaultWorkspace = ws },
                        label = { Text(ws.label) }
                    )
                }
                TextButton(onClick = {
                    rawText = "Weekly Store Bulletin: 1) Complete chiller temperature audit before Friday. 2) Check dairy & bakery expiry dates every morning at 7:30 AM. 3) Submit staff rota update for next week by Wednesday evening. 4) Report faulty backroom freezer door seal to maintenance urgently."
                }) {
                    Text("Fill example")
                }
            }
            OutlinedTextField(
                value = rawText,
                onValueChange = { rawText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bulletin_input"),
                placeholder = { Text("Paste bulletin or message text here...") },
                minLines = 4,
                maxLines = 8,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onAnalyse(rawText, defaultWorkspace) },
                enabled = rawText.isNotBlank() && state !is AiTaskState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("bulletin_analyse_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (state is AiTaskState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Analysing document...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Extract Tasks & Deadlines")
                }
            }
            Spacer(Modifier.height(14.dp))

            when (state) {
                is AiTaskState.Error -> Surface(
                    color = accents.urgentContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = accents.urgentAccent,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                is AiTaskState.Success -> {
                    BrainCard(
                        containerColor = accents.aiContainer.copy(alpha = 0.35f),
                        borderColor = accents.aiAccent.copy(alpha = 0.4f)
                    ) {
                        Text("Summary", style = MaterialTheme.typography.titleSmall, color = accents.aiAccent)
                        Spacer(Modifier.height(4.dp))
                        Text(state.data.summary, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Extracted Tasks (${selectedIndices.size}/${state.data.tasks.size} selected)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    state.data.tasks.forEachIndexed { idx, t ->
                        val checked = idx in selectedIndices
                        BrainCard(
                            modifier = Modifier.padding(vertical = 4.dp),
                            onClick = {
                                if (checked) selectedIndices.remove(idx) else selectedIndices.add(idx)
                            }
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) selectedIndices.add(idx) else selectedIndices.remove(idx)
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.titleSmall)
                                    if (t.description.isNotBlank()) {
                                        Text(
                                            t.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        WorkspaceBadge(t.workspace.name)
                                        PriorityBadge(t.priority.name)
                                        if (!t.dueDateIso.isNullOrBlank()) {
                                            Text(
                                                DateUtils.formatShortDate(t.dueDateIso),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = accents.aiAccent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val chosen = state.data.tasks.filterIndexed { i, _ -> i in selectedIndices }
                            onApproveTasks(chosen)
                        },
                        enabled = selectedIndices.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("bulletin_approve_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accents.aiAccent)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Approve & Add ${selectedIndices.size} Tasks")
                    }
                }
                else -> Unit
            }
        }
    }
}

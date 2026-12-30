package com.example.ui.state

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AjBrainAiService
import com.example.data.ai.ExtractedTask
import com.example.data.ai.NoteAnalysisResult
import com.example.data.ai.QuickCaptureClassification
import com.example.data.local.AiLanguage
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ClipboardEntity
import com.example.data.local.FileItemEntity
import com.example.data.local.NoteEntity
import com.example.data.local.OpsItemEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.local.UserSettings
import com.example.data.local.VaultCrypto
import com.example.data.local.VaultEntryEntity
import com.example.data.local.Workspace
import com.example.data.repository.BrainRepository
import com.example.ui.theme.ThemeMode
import com.example.utils.DateUtils
import com.example.utils.ReminderHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "BrainViewModel"

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data object Loading : AiTaskState<Nothing>
    data class Streaming(val text: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

data class BulletinAnalysisResult(
    val summary: String,
    val tasks: List<ExtractedTask>
)

class BrainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val repository = BrainRepository.create(appContext)
    private val aiService = AjBrainAiService()

    val settings: StateFlow<UserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val projects: StateFlow<List<ProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val files: StateFlow<List<FileItemEntity>> = repository.files
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val clipboardItems: StateFlow<List<ClipboardEntity>> = repository.clipboardItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vaultEntries: StateFlow<List<VaultEntryEntity>> = repository.vaultEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOpsItems: StateFlow<List<OpsItemEntity>> = repository.allOpsItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    // Shared text received via Android Share Menu (ACTION_SEND)
    private val _incomingSharedText = MutableStateFlow<String?>(null)
    val incomingSharedText: StateFlow<String?> = _incomingSharedText.asStateFlow()

    // AI States
    private val _chatAiState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val chatAiState: StateFlow<AiTaskState<String>> = _chatAiState.asStateFlow()

    private val _dailyPulseState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val dailyPulseState: StateFlow<AiTaskState<String>> = _dailyPulseState.asStateFlow()

    private val _bulletinState = MutableStateFlow<AiTaskState<BulletinAnalysisResult>>(AiTaskState.Idle)
    val bulletinState: StateFlow<AiTaskState<BulletinAnalysisResult>> = _bulletinState.asStateFlow()

    private val _noteAnalysisState = MutableStateFlow<AiTaskState<NoteAnalysisResult>>(AiTaskState.Idle)
    val noteAnalysisState: StateFlow<AiTaskState<NoteAnalysisResult>> = _noteAnalysisState.asStateFlow()

    private val _quickCaptureState = MutableStateFlow<AiTaskState<QuickCaptureClassification>>(AiTaskState.Idle)
    val quickCaptureState: StateFlow<AiTaskState<QuickCaptureClassification>> = _quickCaptureState.asStateFlow()

    // Vault lock state
    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _vaultError = MutableStateFlow<String?>(null)
    val vaultError: StateFlow<String?> = _vaultError.asStateFlow()

    fun setIncomingSharedText(text: String?) {
        _incomingSharedText.value = text?.takeIf { it.isNotBlank() }
    }

    fun consumeIncomingSharedText() {
        _incomingSharedText.value = null
    }

    fun notify(message: String) {
        _toastMessage.tryEmit(message)
    }

    // --- Notes ---
    fun saveNote(
        id: Long = 0L,
        title: String,
        content: String,
        workspace: Workspace,
        category: String,
        tags: String,
        isPinned: Boolean = false
    ) {
        viewModelScope.launch {
            repository.saveNote(
                NoteEntity(
                    id = id,
                    title = title.trim().ifBlank { "Untitled Note" },
                    content = content.trim(),
                    workspace = workspace.name,
                    category = category.trim().ifBlank { "General" },
                    tags = tags.trim(),
                    isPinned = isPinned,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _toastMessage.tryEmit(if (id == 0L) "Note saved" else "Note updated")
        }
    }

    fun togglePinNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.saveNote(note.copy(isPinned = !note.isPinned))
        }
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.deleteNote(note)
            _toastMessage.tryEmit("Note deleted")
        }
    }

    // --- Tasks ---
    fun saveTask(
        id: Long = 0L,
        title: String,
        description: String = "",
        workspace: Workspace = Workspace.PERSONAL,
        category: String = "General",
        priority: TaskPriority = TaskPriority.NORMAL,
        isCompleted: Boolean = false,
        dueDateIso: String? = null,
        dueTime: String? = null
    ) {
        viewModelScope.launch {
            val reminderAt = if (!isCompleted && settings.value.remindersEnabled) {
                DateUtils.parseDateToMillis(dueDateIso, dueTime)
            } else null

            val savedId = repository.saveTask(
                TaskEntity(
                    id = id,
                    title = title.trim(),
                    description = description.trim(),
                    workspace = workspace.name,
                    category = category.trim().ifBlank { "General" },
                    priority = priority.name,
                    isCompleted = isCompleted,
                    dueDateIso = dueDateIso?.takeIf { it.isNotBlank() },
                    dueTime = dueTime?.takeIf { it.isNotBlank() },
                    reminderAtMillis = reminderAt
                )
            )
            if (reminderAt != null && reminderAt > System.currentTimeMillis()) {
                ReminderHelper.scheduleReminder(
                    context = appContext,
                    taskId = savedId,
                    title = "${workspace.label} Task Due",
                    body = title.trim(),
                    triggerAtMillis = reminderAt
                )
            } else if (isCompleted) {
                ReminderHelper.cancelReminder(appContext, savedId)
            }
            _toastMessage.tryEmit(if (id == 0L) "Task added" else "Task updated")
        }
    }

    fun toggleTaskComplete(task: TaskEntity) {
        viewModelScope.launch {
            val nextDone = !task.isCompleted
            repository.saveTask(task.copy(isCompleted = nextDone))
            if (nextDone) ReminderHelper.cancelReminder(appContext, task.id)
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            ReminderHelper.cancelReminder(appContext, task.id)
            repository.deleteTask(task)
            _toastMessage.tryEmit("Task deleted")
        }
    }

    fun addExtractedTasks(tasks: List<ExtractedTask>) {
        if (tasks.isEmpty()) return
        viewModelScope.launch {
            tasks.forEach { t ->
                val reminderAt = if (settings.value.remindersEnabled) {
                    DateUtils.parseDateToMillis(t.dueDateIso, "09:00")
                } else null
                val savedId = repository.saveTask(
                    TaskEntity(
                        title = t.title.trim(),
                        description = t.description.trim(),
                        workspace = t.workspace.name,
                        category = t.category.trim().ifBlank { "General" },
                        priority = t.priority.name,
                        dueDateIso = t.dueDateIso,
                        reminderAtMillis = reminderAt
                    )
                )
                if (reminderAt != null && reminderAt > System.currentTimeMillis()) {
                    ReminderHelper.scheduleReminder(
                        appContext,
                        savedId,
                        "${t.workspace.label} Task Due",
                        t.title.trim(),
                        reminderAt
                    )
                }
            }
            _toastMessage.tryEmit("Added ${tasks.size} task${if (tasks.size > 1) "s" else ""}")
        }
    }

    // --- Projects ---
    fun saveProject(project: ProjectEntity) {
        viewModelScope.launch {
            repository.saveProject(project)
            _toastMessage.tryEmit(if (project.id == 0L) "Project created" else "Project updated")
        }
    }

    fun deleteProject(project: ProjectEntity) {
        viewModelScope.launch {
            repository.deleteProject(project)
            _toastMessage.tryEmit("Project removed")
        }
    }

    // --- File Hub ---
    fun addFileItem(file: FileItemEntity) {
        viewModelScope.launch {
            repository.addFile(file)
            _toastMessage.tryEmit("Added to File Hub")
        }
    }

    fun deleteFileItem(file: FileItemEntity) {
        viewModelScope.launch {
            repository.deleteFile(file)
            _toastMessage.tryEmit("File removed from Hub")
        }
    }

    // --- Clipboard ---
    fun saveClipboardItem(item: ClipboardEntity) {
        viewModelScope.launch {
            repository.saveClipboardItem(item)
            _toastMessage.tryEmit(if (item.id == 0L) "Saved to Universal Clipboard" else "Updated snippet")
        }
    }

    fun togglePinClipboard(item: ClipboardEntity) {
        viewModelScope.launch {
            repository.saveClipboardItem(item.copy(isPinned = !item.isPinned))
        }
    }

    fun deleteClipboardItem(item: ClipboardEntity) {
        viewModelScope.launch {
            repository.deleteClipboardItem(item)
            _toastMessage.tryEmit("Snippet deleted")
        }
    }

    // --- Work & Personal Ops Items ---
    fun saveOpsItem(item: OpsItemEntity) {
        viewModelScope.launch {
            repository.saveOpsItem(item)
            _toastMessage.tryEmit(if (item.id == 0L) "Saved" else "Updated")
        }
    }

    fun toggleOpsItemDone(item: OpsItemEntity) {
        viewModelScope.launch {
            repository.saveOpsItem(item.copy(isDone = !item.isDone))
        }
    }

    fun deleteOpsItem(item: OpsItemEntity) {
        viewModelScope.launch {
            repository.deleteOpsItem(item)
            _toastMessage.tryEmit("Item removed")
        }
    }

    // --- Private Vault ---
    fun setupVaultPin(pin: String) {
        if (pin.length < 4) {
            _vaultError.value = "PIN must be at least 4 digits."
            return
        }
        viewModelScope.launch {
            repository.setupVaultPin(pin)
            _vaultError.value = null
            _isVaultUnlocked.value = true
            _toastMessage.tryEmit("Private Vault PIN configured")
        }
    }

    fun unlockVault(pin: String) {
        val current = settings.value
        val hash = current.vaultPinHash
        val salt = current.vaultPinSalt
        if (hash == null || salt == null) {
            setupVaultPin(pin)
            return
        }
        if (VaultCrypto.verifyPin(pin, hash, salt)) {
            _vaultError.value = null
            _isVaultUnlocked.value = true
        } else {
            _vaultError.value = "Incorrect PIN. Please try again."
        }
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
        _vaultError.value = null
    }

    fun clearVaultError() {
        _vaultError.value = null
    }

    fun saveVaultEntry(
        id: Long = 0L,
        title: String,
        category: String,
        usernameHint: String,
        plainSecret: String
    ) {
        viewModelScope.launch {
            runCatching {
                repository.saveVaultSecret(id, title.trim(), category, usernameHint.trim(), plainSecret)
            }.onSuccess {
                _toastMessage.tryEmit("Encrypted & saved in Vault")
            }.onFailure { e ->
                Log.e(TAG, "Vault encryption failed", e)
                _toastMessage.tryEmit("Encryption failed: ${e.localizedMessage ?: "unknown error"}")
            }
        }
    }

    fun decryptVaultEntry(entry: VaultEntryEntity): String =
        repository.decryptVaultSecret(entry)

    fun deleteVaultEntry(entry: VaultEntryEntity) {
        viewModelScope.launch {
            repository.deleteVaultEntry(entry)
            _toastMessage.tryEmit("Vault entry deleted")
        }
    }

    // --- Settings ---
    fun setUserName(name: String) {
        viewModelScope.launch { repository.setUserName(name) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setAiLanguage(lang: AiLanguage) {
        viewModelScope.launch { repository.setAiLanguage(lang) }
    }

    fun setShareContextWithAi(enabled: Boolean) {
        viewModelScope.launch { repository.setShareContextWithAi(enabled) }
    }

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setRemindersEnabled(enabled) }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            _chatAiState.value = AiTaskState.Idle
            _toastMessage.tryEmit("AI conversation cleared")
        }
    }

    // --- Backup Export / Import ---
    fun exportBackupJson(onResult: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.exportBackupJson() }
                .onSuccess { onResult(it) }
                .onFailure { e ->
                    Log.e(TAG, "Export failed", e)
                    _toastMessage.tryEmit("Backup failed: ${e.localizedMessage}")
                }
        }
    }

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            runCatching { repository.importBackupJson(json) }
                .onSuccess { count -> _toastMessage.tryEmit("Restored $count items from backup") }
                .onFailure { e ->
                    Log.e(TAG, "Import failed", e)
                    _toastMessage.tryEmit("Invalid backup JSON: ${e.localizedMessage}")
                }
        }
    }

    // --- Real Firebase AI Logic (Gemini) Actions ---
    fun sendChatMessage(prompt: String, image: Bitmap? = null) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty() && image == null) return

        viewModelScope.launch {
            val currentSettings = repository.settings.first()
            val priorHistory = repository.chatMessages.stateIn(this).value

            val displayPrompt = cleaned.ifEmpty { "Analyse attached image" }
            repository.addChatMessage(
                ChatMessageEntity(
                    role = "user",
                    content = displayPrompt,
                    hasAttachment = image != null,
                    language = currentSettings.aiLanguage.name
                )
            )

            _chatAiState.value = AiTaskState.Loading
            try {
                val localContext = if (currentSettings.shareContextWithAi) {
                    repository.buildLocalAiContextSummary()
                } else null

                val reply = aiService.streamChatReply(
                    history = priorHistory,
                    userPrompt = displayPrompt,
                    attachedImage = image,
                    language = currentSettings.aiLanguage,
                    userName = currentSettings.userName,
                    localContext = localContext,
                    onChunk = { partial ->
                        _chatAiState.value = AiTaskState.Streaming(partial)
                    }
                )
                repository.addChatMessage(
                    ChatMessageEntity(
                        role = "model",
                        content = reply,
                        language = currentSettings.aiLanguage.name
                    )
                )
                _chatAiState.value = AiTaskState.Success(reply)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatAiState.value = AiTaskState.Error("AI request timed out. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                _chatAiState.value = AiTaskState.Error(e.localizedMessage ?: "Could not reach AJ Brain AI.")
            }
        }
    }

    fun generateDailyPulse() {
        viewModelScope.launch {
            val currentSettings = settings.value
            _dailyPulseState.value = AiTaskState.Loading
            try {
                val ctx = if (currentSettings.shareContextWithAi) {
                    repository.buildLocalAiContextSummary()
                } else {
                    "Context sharing is disabled by user privacy setting."
                }
                val result = aiService.generateDailyBriefing(
                    language = currentSettings.aiLanguage,
                    userName = currentSettings.userName,
                    localContext = ctx,
                    onChunk = { partial ->
                        _dailyPulseState.value = AiTaskState.Streaming(partial)
                    }
                )
                _dailyPulseState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily pulse timed out", e)
                _dailyPulseState.value = AiTaskState.Error("Briefing timed out. Tap to retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily pulse failed", e)
                _dailyPulseState.value = AiTaskState.Error(e.localizedMessage ?: "Unable to generate briefing.")
            }
        }
    }

    fun analyseBulletin(rawText: String, defaultWorkspace: Workspace = Workspace.WORK) {
        if (rawText.isBlank()) {
            _bulletinState.value = AiTaskState.Error("Please paste a bulletin, email, or message first.")
            return
        }
        viewModelScope.launch {
            _bulletinState.value = AiTaskState.Loading
            try {
                val (summary, extracted) = aiService.extractTasksFromText(rawText, defaultWorkspace)
                _bulletinState.value = AiTaskState.Success(BulletinAnalysisResult(summary, extracted))
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Bulletin analysis timed out", e)
                _bulletinState.value = AiTaskState.Error("Analysis timed out. Please try a shorter excerpt or retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Bulletin analysis failed", e)
                _bulletinState.value = AiTaskState.Error(e.localizedMessage ?: "Analysis failed.")
            }
        }
    }

    fun resetBulletinState() {
        _bulletinState.value = AiTaskState.Idle
    }

    fun analyseNote(title: String, body: String) {
        if (body.isBlank() && title.isBlank()) {
            _noteAnalysisState.value = AiTaskState.Error("Write something in your note first.")
            return
        }
        viewModelScope.launch {
            _noteAnalysisState.value = AiTaskState.Loading
            try {
                val result = aiService.analyseAndPolishNote(title, body)
                _noteAnalysisState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Note analysis timed out", e)
                _noteAnalysisState.value = AiTaskState.Error("Analysis timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Note analysis failed", e)
                _noteAnalysisState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to analyse note.")
            }
        }
    }

    fun resetNoteAnalysisState() {
        _noteAnalysisState.value = AiTaskState.Idle
    }

    fun classifyAndSaveQuickCapture(rawInput: String) {
        if (rawInput.isBlank()) return
        viewModelScope.launch {
            _quickCaptureState.value = AiTaskState.Loading
            try {
                val result = aiService.classifyQuickCapture(rawInput)
                _quickCaptureState.value = AiTaskState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quick capture timed out", e)
                _quickCaptureState.value = AiTaskState.Error("AI sorting timed out. You can still save manually below.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quick capture failed", e)
                _quickCaptureState.value = AiTaskState.Error(e.localizedMessage ?: "AI sorting failed.")
            }
        }
    }

    fun resetQuickCaptureState() {
        _quickCaptureState.value = AiTaskState.Idle
    }
}

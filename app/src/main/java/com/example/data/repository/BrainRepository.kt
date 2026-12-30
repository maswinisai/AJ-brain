package com.example.data.repository

import android.content.Context
import com.example.data.local.AJBrainDatabase
import com.example.data.local.AiLanguage
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ClipboardEntity
import com.example.data.local.FileItemEntity
import com.example.data.local.NoteEntity
import com.example.data.local.OpsItemEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TaskEntity
import com.example.data.local.UserPreferences
import com.example.data.local.UserSettings
import com.example.data.local.VaultCrypto
import com.example.data.local.VaultEntryEntity
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class BrainRepository(
    private val db: AJBrainDatabase,
    private val prefs: UserPreferences
) {
    val settings: Flow<UserSettings> = prefs.settingsFlow
    val notes: Flow<List<NoteEntity>> = db.noteDao().getAllNotes()
    val tasks: Flow<List<TaskEntity>> = db.taskDao().getAllTasks()
    val projects: Flow<List<ProjectEntity>> = db.projectDao().getAllProjects()
    val files: Flow<List<FileItemEntity>> = db.fileHubDao().getAllFiles()
    val clipboardItems: Flow<List<ClipboardEntity>> = db.clipboardDao().getAllItems()
    val vaultEntries: Flow<List<VaultEntryEntity>> = db.vaultDao().getAllEntries()
    val chatMessages: Flow<List<ChatMessageEntity>> = db.chatDao().getAllMessages()
    val allOpsItems: Flow<List<OpsItemEntity>> = db.opsItemDao().getAllItems()

    // Notes
    suspend fun saveNote(note: NoteEntity): Long =
        if (note.id == 0L) db.noteDao().insert(note)
        else {
            db.noteDao().update(note.copy(updatedAt = System.currentTimeMillis()))
            note.id
        }

    suspend fun deleteNote(note: NoteEntity) = db.noteDao().delete(note)

    // Tasks
    suspend fun saveTask(task: TaskEntity): Long =
        if (task.id == 0L) db.taskDao().insert(task)
        else {
            db.taskDao().update(task)
            task.id
        }

    suspend fun deleteTask(task: TaskEntity) = db.taskDao().delete(task)

    // Projects
    suspend fun saveProject(project: ProjectEntity): Long =
        if (project.id == 0L) db.projectDao().insert(project)
        else {
            db.projectDao().update(project)
            project.id
        }

    suspend fun deleteProject(project: ProjectEntity) = db.projectDao().delete(project)

    // Files Hub
    suspend fun addFile(item: FileItemEntity): Long = db.fileHubDao().insert(item)
    suspend fun deleteFile(item: FileItemEntity) = db.fileHubDao().delete(item)

    // Clipboard
    suspend fun saveClipboardItem(item: ClipboardEntity): Long =
        if (item.id == 0L) db.clipboardDao().insert(item)
        else {
            db.clipboardDao().update(item)
            item.id
        }

    suspend fun deleteClipboardItem(item: ClipboardEntity) = db.clipboardDao().delete(item)

    // Vault (encrypts secret with Android Keystore AES-256-GCM)
    suspend fun saveVaultSecret(
        id: Long = 0L,
        title: String,
        category: String,
        usernameHint: String,
        plainSecret: String
    ): Long {
        val encrypted = VaultCrypto.encrypt(plainSecret)
        val entity = VaultEntryEntity(
            id = id,
            title = title,
            category = category,
            usernameHint = usernameHint,
            encryptedPayload = encrypted,
            updatedAt = System.currentTimeMillis()
        )
        return if (id == 0L) db.vaultDao().insert(entity)
        else {
            db.vaultDao().update(entity)
            id
        }
    }

    fun decryptVaultSecret(entry: VaultEntryEntity): String =
        runCatching { VaultCrypto.decrypt(entry.encryptedPayload) }.getOrElse { "Unable to decrypt entry" }

    suspend fun deleteVaultEntry(entry: VaultEntryEntity) = db.vaultDao().delete(entry)

    // Chat History
    suspend fun addChatMessage(message: ChatMessageEntity): Long = db.chatDao().insert(message)
    suspend fun clearChatHistory() = db.chatDao().clearAll()

    // Work / Personal Operations Items
    suspend fun saveOpsItem(item: OpsItemEntity): Long =
        if (item.id == 0L) db.opsItemDao().insert(item)
        else {
            db.opsItemDao().update(item)
            item.id
        }

    suspend fun deleteOpsItem(item: OpsItemEntity) = db.opsItemDao().delete(item)

    // Preferences
    suspend fun setUserName(name: String) = prefs.setUserName(name)
    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setAiLanguage(lang: AiLanguage) = prefs.setAiLanguage(lang)
    suspend fun setShareContextWithAi(enabled: Boolean) = prefs.setShareContextWithAi(enabled)
    suspend fun setRemindersEnabled(enabled: Boolean) = prefs.setRemindersEnabled(enabled)

    suspend fun setupVaultPin(pin: String) {
        val salt = VaultCrypto.generateSalt()
        val hash = VaultCrypto.hashPin(pin, salt)
        prefs.setVaultPin(hash, salt)
    }

    suspend fun clearVaultPin() = prefs.clearVaultPin()

    // Privacy-first local context builder for AI (only called when user permits)
    suspend fun buildLocalAiContextSummary(): String {
        val pendingTasks = db.taskDao().getAllTasksSnapshot().filter { !it.isCompleted }.take(15)
        val recentNotes = db.noteDao().getAllNotesSnapshot().take(8)
        val activeProjects = db.projectDao().getAllProjectsSnapshot().filter { it.status == "Active" }.take(6)
        val opsItems = db.opsItemDao().getAllItemsSnapshot().filter { !it.isDone }.take(10)

        return buildString {
            if (pendingTasks.isNotEmpty()) {
                appendLine("Pending Tasks (${pendingTasks.size}):")
                pendingTasks.forEach { t ->
                    appendLine("- [${t.workspace}/${t.priority}] ${t.title}${t.dueDateIso?.let { " (due $it)" } ?: ""}")
                }
            }
            if (activeProjects.isNotEmpty()) {
                appendLine("Active Projects:")
                activeProjects.forEach { p ->
                    appendLine("- [${p.workspace}] ${p.name} (${p.progressPercent}%)")
                }
            }
            if (opsItems.isNotEmpty()) {
                appendLine("Open Operational/Personal Items:")
                opsItems.forEach { o ->
                    appendLine("- [${o.workspace}/${o.section}] ${o.title}${o.metaDateIso?.let { " ($it)" } ?: ""}")
                }
            }
            if (recentNotes.isNotEmpty()) {
                appendLine("Recent Notes:")
                recentNotes.forEach { n ->
                    appendLine("- [${n.workspace}/${n.category}] ${n.title}: ${n.content.take(100).replace("\n", " ")}")
                }
            }
        }.trim()
    }

    // Export non-encrypted workspace data as JSON backup (Private Vault intentionally excluded from plaintext export!)
    suspend fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "AJ Brain")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val notesArr = JSONArray()
        db.noteDao().getAllNotesSnapshot().forEach { n ->
            notesArr.put(JSONObject().apply {
                put("title", n.title)
                put("content", n.content)
                put("workspace", n.workspace)
                put("category", n.category)
                put("tags", n.tags)
                put("isPinned", n.isPinned)
                put("createdAt", n.createdAt)
                put("updatedAt", n.updatedAt)
            })
        }
        root.put("notes", notesArr)

        val tasksArr = JSONArray()
        db.taskDao().getAllTasksSnapshot().forEach { t ->
            tasksArr.put(JSONObject().apply {
                put("title", t.title)
                put("description", t.description)
                put("workspace", t.workspace)
                put("category", t.category)
                put("priority", t.priority)
                put("isCompleted", t.isCompleted)
                put("dueDateIso", t.dueDateIso ?: JSONObject.NULL)
                put("dueTime", t.dueTime ?: JSONObject.NULL)
                put("createdAt", t.createdAt)
            })
        }
        root.put("tasks", tasksArr)

        val projectsArr = JSONArray()
        db.projectDao().getAllProjectsSnapshot().forEach { p ->
            projectsArr.put(JSONObject().apply {
                put("name", p.name)
                put("description", p.description)
                put("workspace", p.workspace)
                put("status", p.status)
                put("progressPercent", p.progressPercent)
                put("targetDateIso", p.targetDateIso ?: JSONObject.NULL)
                put("createdAt", p.createdAt)
            })
        }
        root.put("projects", projectsArr)

        val clipArr = JSONArray()
        db.clipboardDao().getAllItemsSnapshot().forEach { c ->
            clipArr.put(JSONObject().apply {
                put("label", c.label)
                put("content", c.content)
                put("isPinned", c.isPinned)
                put("workspace", c.workspace)
                put("createdAt", c.createdAt)
            })
        }
        root.put("clipboard", clipArr)

        val opsArr = JSONArray()
        db.opsItemDao().getAllItemsSnapshot().forEach { o ->
            opsArr.put(JSONObject().apply {
                put("workspace", o.workspace)
                put("section", o.section)
                put("title", o.title)
                put("detail", o.detail)
                put("metaDateIso", o.metaDateIso ?: JSONObject.NULL)
                put("metricValue", o.metricValue)
                put("isDone", o.isDone)
                put("createdAt", o.createdAt)
            })
        }
        root.put("opsItems", opsArr)

        return root.toString(2)
    }

    suspend fun importBackupJson(jsonString: String): Int {
        val root = JSONObject(jsonString)
        var importedCount = 0

        root.optJSONArray("notes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.noteDao().insert(
                    NoteEntity(
                        title = o.optString("title", "Note"),
                        content = o.optString("content", ""),
                        workspace = o.optString("workspace", "PERSONAL"),
                        category = o.optString("category", "General"),
                        tags = o.optString("tags", ""),
                        isPinned = o.optBoolean("isPinned", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }
        }

        root.optJSONArray("tasks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.taskDao().insert(
                    TaskEntity(
                        title = o.optString("title", "Task"),
                        description = o.optString("description", ""),
                        workspace = o.optString("workspace", "PERSONAL"),
                        category = o.optString("category", "General"),
                        priority = o.optString("priority", "NORMAL"),
                        isCompleted = o.optBoolean("isCompleted", false),
                        dueDateIso = o.optString("dueDateIso").takeIf { it.isNotBlank() && it != "null" },
                        dueTime = o.optString("dueTime").takeIf { it.isNotBlank() && it != "null" },
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }
        }

        root.optJSONArray("projects")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.projectDao().insert(
                    ProjectEntity(
                        name = o.optString("name", "Project"),
                        description = o.optString("description", ""),
                        workspace = o.optString("workspace", "WORK"),
                        status = o.optString("status", "Active"),
                        progressPercent = o.optInt("progressPercent", 0),
                        targetDateIso = o.optString("targetDateIso").takeIf { it.isNotBlank() && it != "null" },
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }
        }

        root.optJSONArray("clipboard")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.clipboardDao().insert(
                    ClipboardEntity(
                        label = o.optString("label", "Snippet"),
                        content = o.optString("content", ""),
                        isPinned = o.optBoolean("isPinned", false),
                        workspace = o.optString("workspace", "PERSONAL"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }
        }

        root.optJSONArray("opsItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                db.opsItemDao().insert(
                    OpsItemEntity(
                        workspace = o.optString("workspace", "WORK"),
                        section = o.optString("section", "Checklist"),
                        title = o.optString("title", "Item"),
                        detail = o.optString("detail", ""),
                        metaDateIso = o.optString("metaDateIso").takeIf { it.isNotBlank() && it != "null" },
                        metricValue = o.optString("metricValue", ""),
                        isDone = o.optBoolean("isDone", false),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                importedCount++
            }
        }

        return importedCount
    }

    companion object {
        fun create(context: Context): BrainRepository {
            return BrainRepository(
                db = AJBrainDatabase.getInstance(context),
                prefs = UserPreferences(context)
            )
        }
    }
}

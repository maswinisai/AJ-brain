package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Workspace(val label: String) {
    WORK("Work"),
    PERSONAL("Personal")
}

enum class TaskPriority(val label: String, val rank: Int) {
    URGENT("Urgent", 3),
    HIGH("High", 2),
    NORMAL("Normal", 1)
}

enum class AiLanguage(val label: String, val speechTag: String, val promptHint: String) {
    ENGLISH(
        label = "English",
        speechTag = "en-GB",
        promptHint = "Respond clearly and concisely in natural English."
    ),
    TAMIL(
        label = "தமிழ்",
        speechTag = "ta-IN",
        promptHint = "Respond naturally and politely in clear Tamil script (தமிழ்). Keep technical terms or app labels easy to understand."
    ),
    TANGLISH(
        label = "Tanglish",
        speechTag = "en-IN",
        promptHint = "Respond in warm, natural Tanglish (conversational Tamil written in the English alphabet, blending common English work/productivity terms smoothly)."
    )
}

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val workspace: String = Workspace.PERSONAL.name,
    val category: String = "General",
    val tags: String = "", // comma-separated
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val workspace: String = Workspace.PERSONAL.name,
    val category: String = "General",
    val priority: String = TaskPriority.NORMAL.name,
    val isCompleted: Boolean = false,
    val dueDateIso: String? = null, // yyyy-MM-dd
    val dueTime: String? = null,    // HH:mm
    val reminderAtMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val workspace: String = Workspace.WORK.name,
    val status: String = "Active", // Active, On Hold, Completed
    val progressPercent: Int = 0,  // 0..100
    val targetDateIso: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "files_hub")
data class FileItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val uriString: String,
    val mimeType: String = "application/octet-stream",
    val workspace: String = Workspace.WORK.name,
    val notes: String = "",
    val sizeBytes: Long = 0L,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "clipboard_items")
data class ClipboardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val content: String,
    val isPinned: Boolean = false,
    val workspace: String = Workspace.PERSONAL.name,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Credential", // Credential, ID, Finance, Secure Note, Immigration
    val usernameHint: String = "",
    val encryptedPayload: String, // Base64 AES-256-GCM (IV + ciphertext)
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" or "model"
    val content: String,
    val hasAttachment: Boolean = false,
    val language: String = AiLanguage.ENGLISH.name,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ops_items")
data class OpsItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workspace: String = Workspace.WORK.name, // WORK or PERSONAL
    val section: String, // Work: Checklist, Stock, Shift, Maintenance, Sales, Inspection | Personal: Family, Finance, Property, Visa, Shopping, Goals
    val title: String,
    val detail: String = "",
    val metaDateIso: String? = null, // e.g., expiry date, visa deadline, shift date
    val metricValue: String = "",    // e.g., quantity, amount, shift time
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

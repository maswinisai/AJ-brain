package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.AiLanguage
import com.example.data.local.ChatMessageEntity
import com.example.data.local.TaskPriority
import com.example.data.local.Workspace
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import com.example.utils.DateUtils
import org.json.JSONObject

private const val TAG = "AjBrainAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ExtractedTask(
    val title: String,
    val description: String,
    val workspace: Workspace,
    val category: String,
    val priority: TaskPriority,
    val dueDateIso: String?
)

data class NoteAnalysisResult(
    val suggestedTitle: String,
    val workspace: Workspace,
    val category: String,
    val tags: List<String>,
    val summary: String,
    val polishedContent: String,
    val extractedTasks: List<ExtractedTask>
)

data class QuickCaptureClassification(
    val destination: String, // "TASK", "NOTE", "CLIPBOARD"
    val title: String,
    val content: String,
    val workspace: Workspace,
    val category: String,
    val priority: TaskPriority,
    val dueDateIso: String?
)

class AjBrainAiService {

    private val extractedTaskSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise action-oriented task title"),
            "description" to Schema.string(description = "Brief context or details"),
            "workspace" to Schema.enumeration(listOf("WORK", "PERSONAL")),
            "category" to Schema.string(description = "Short category like Stock, Shift, Maintenance, Inspection, Visa, Finance, Family, Shopping, General"),
            "priority" to Schema.enumeration(listOf("URGENT", "HIGH", "NORMAL")),
            "dueDateIso" to Schema.string(description = "Optional YYYY-MM-DD due date relative to today", nullable = true)
        ),
        optionalProperties = listOf("dueDateIso")
    )

    private val taskListSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Short 2-3 line summary of the bulletin or text"),
            "tasks" to Schema.array(items = extractedTaskSchema, description = "Actionable tasks identified")
        )
    )

    private val noteAnalysisSchema = Schema.obj(
        properties = mapOf(
            "suggestedTitle" to Schema.string(),
            "workspace" to Schema.enumeration(listOf("WORK", "PERSONAL")),
            "category" to Schema.string(),
            "tags" to Schema.array(items = Schema.string()),
            "summary" to Schema.string(),
            "polishedContent" to Schema.string(description = "Cleaner, better structured version of the note"),
            "tasks" to Schema.array(items = extractedTaskSchema)
        )
    )

    private val quickCaptureSchema = Schema.obj(
        properties = mapOf(
            "destination" to Schema.enumeration(listOf("TASK", "NOTE", "CLIPBOARD")),
            "title" to Schema.string(),
            "content" to Schema.string(),
            "workspace" to Schema.enumeration(listOf("WORK", "PERSONAL")),
            "category" to Schema.string(),
            "priority" to Schema.enumeration(listOf("URGENT", "HIGH", "NORMAL")),
            "dueDateIso" to Schema.string(nullable = true)
        ),
        optionalProperties = listOf("dueDateIso")
    )

    private fun baseModel(modelName: String, level: ThinkingLevel, systemText: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemText) }
        )

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema, maxTokens: Int = 4096): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryQuickCaptureModel by lazy {
        jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, quickCaptureSchema, 2048)
    }
    private val fallbackQuickCaptureModel by lazy {
        jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quickCaptureSchema, 2048)
    }

    private val primaryTaskExtractModel by lazy {
        jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, taskListSchema, 8192)
    }
    private val fallbackTaskExtractModel by lazy {
        jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, taskListSchema, 8192)
    }

    private val primaryNoteAnalysisModel by lazy {
        jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, noteAnalysisSchema, 8192)
    }
    private val fallbackNoteAnalysisModel by lazy {
        jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, noteAnalysisSchema, 8192)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun buildSystemPrompt(language: AiLanguage, userName: String, localContext: String?): String {
        val today = DateUtils.todayIso()
        val contextSection = if (!localContext.isNullOrBlank()) {
            "\n\nRelevant local workspace context shared with user permission:\n$localContext"
        } else {
            "\n\nLocal workspace context sharing is OFF. Do not pretend to see private notes or tasks."
        }
        return """
            You are AJ Brain, a private, calm, highly intelligent personal & work productivity second brain created for $userName.
            Today's date is $today.
            Core mission: Capture -> Understand -> Organise -> Remind -> Act.
            You help with both Work Brain (retail/business operations, staff management, shifts, checklists, stock/expiry, inspections, maintenance, bulletins, communication drafts) and Personal Brain (family, finances, property, visa/immigration deadlines, goals, shopping, career).
            ${language.promptHint}
            Be structured, practical, concise, and avoid fluff. Use short bullets when listing actions.$contextSection
        """.trimIndent()
    }

    suspend fun streamChatReply(
        history: List<ChatMessageEntity>,
        userPrompt: String,
        attachedImage: Bitmap?,
        language: AiLanguage,
        userName: String,
        localContext: String?,
        onChunk: (String) -> Unit
    ): String {
        val systemText = buildSystemPrompt(language, userName, localContext)
        val primary = baseModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemText)
        val fallback = baseModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemText)

        // Keep recent turns to maintain snappy latency
        val recentHistory = history.takeLast(12).map { msg ->
            content(if (msg.role == "user") "user" else "model") {
                text(msg.content)
            }
        }

        val messageContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(userPrompt.ifBlank { "Please analyse this image and highlight key details or action items." })
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = recentHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(messageContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            val result = buffer.toString()
            if (result.isBlank()) throw IllegalStateException("Model returned an empty response.")
            result
        }
    }

    suspend fun generateDailyBriefing(
        language: AiLanguage,
        userName: String,
        localContext: String,
        onChunk: (String) -> Unit
    ): String {
        val systemText = buildSystemPrompt(language, userName, localContext)
        val primary = baseModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemText)
        val fallback = baseModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemText)
        val prompt = """
            Give $userName a crisp, energizing Daily Pulse briefing (max 130 words) based on their current Work and Personal workspace snapshot.
            Highlight:
            1. Top priority focus today
            2. Pending reminders / risks (if any)
            3. One smart productivity suggestion
            If their workspace is empty, warmly welcome them and suggest 2-3 high-value ways to start capturing.
        """.trimIndent()

        return runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            val result = buffer.toString()
            if (result.isBlank()) throw IllegalStateException("Empty briefing returned.")
            result
        }
    }

    suspend fun extractTasksFromText(
        rawText: String,
        defaultWorkspace: Workspace = Workspace.WORK
    ): Pair<String, List<ExtractedTask>> {
        val today = DateUtils.todayIso()
        val prompt = """
            Today is $today. Analyse the following document, message, or work bulletin and extract all concrete actionable tasks.
            Default workspace if unclear: ${defaultWorkspace.name}.
            Assign realistic priorities (URGENT, HIGH, NORMAL) and YYYY-MM-DD due dates when mentioned or clearly implied; otherwise null.
            
            TEXT:
            $rawText
        """.trimIndent()

        val jsonStr = runWithFallback(primaryTaskExtractModel, fallbackTaskExtractModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val root = JSONObject(jsonStr)
        val summary = root.optString("summary", "Analysis complete.")
        val tasksArr = root.optJSONArray("tasks")
        val tasks = buildList {
            if (tasksArr != null) {
                for (i in 0 until tasksArr.length()) {
                    val obj = tasksArr.getJSONObject(i)
                    add(parseExtractedTask(obj, defaultWorkspace))
                }
            }
        }
        return summary to tasks
    }

    suspend fun analyseAndPolishNote(
        title: String,
        body: String
    ): NoteAnalysisResult {
        val today = DateUtils.todayIso()
        val prompt = """
            Today is $today. Polish, categorise, tag, and summarise this note. Also extract any actionable tasks embedded inside it.
            Title: $title
            Content:
            $body
        """.trimIndent()

        val jsonStr = runWithFallback(primaryNoteAnalysisModel, fallbackNoteAnalysisModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val root = JSONObject(jsonStr)
        val tagsArr = root.optJSONArray("tags")
        val tags = buildList {
            if (tagsArr != null) {
                for (i in 0 until tagsArr.length()) {
                    add(tagsArr.getString(i))
                }
            }
        }
        val ws = parseWorkspace(root.optString("workspace", "PERSONAL"))
        val tasksArr = root.optJSONArray("tasks")
        val tasks = buildList {
            if (tasksArr != null) {
                for (i in 0 until tasksArr.length()) {
                    add(parseExtractedTask(tasksArr.getJSONObject(i), ws))
                }
            }
        }

        return NoteAnalysisResult(
            suggestedTitle = root.optString("suggestedTitle", title.ifBlank { "Smart Note" }),
            workspace = ws,
            category = root.optString("category", "General"),
            tags = tags,
            summary = root.optString("summary", ""),
            polishedContent = root.optString("polishedContent", body),
            extractedTasks = tasks
        )
    }

    suspend fun classifyQuickCapture(rawInput: String): QuickCaptureClassification {
        val today = DateUtils.todayIso()
        val prompt = """
            Today is $today. Classify this quick capture (which may be English, Tamil, or Tanglish) into the right module:
            - "TASK" if it's an action, reminder, follow-up, shopping item, deadline, or to-do.
            - "CLIPBOARD" if it's a short code, template, address, link, phone number, or reusable snippet.
            - "NOTE" if it's knowledge, an idea, meeting note, observation, or reference info.
            Keep the title concise and translate/normalise clearly while respecting the user's intent.
            
            INPUT:
            $rawInput
        """.trimIndent()

        val jsonStr = runWithFallback(primaryQuickCaptureModel, fallbackQuickCaptureModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val root = JSONObject(jsonStr)
        val dueRaw = root.optString("dueDateIso", "")
        return QuickCaptureClassification(
            destination = root.optString("destination", "NOTE"),
            title = root.optString("title", rawInput.take(40)),
            content = root.optString("content", rawInput),
            workspace = parseWorkspace(root.optString("workspace", "PERSONAL")),
            category = root.optString("category", "General"),
            priority = parsePriority(root.optString("priority", "NORMAL")),
            dueDateIso = dueRaw.takeIf { it.isNotBlank() && it != "null" }
        )
    }

    private fun parseExtractedTask(obj: JSONObject, fallbackWs: Workspace): ExtractedTask {
        val dueRaw = obj.optString("dueDateIso", "")
        return ExtractedTask(
            title = obj.optString("title", "New Task"),
            description = obj.optString("description", ""),
            workspace = parseWorkspace(obj.optString("workspace", fallbackWs.name)),
            category = obj.optString("category", "General"),
            priority = parsePriority(obj.optString("priority", "NORMAL")),
            dueDateIso = dueRaw.takeIf { it.isNotBlank() && it != "null" }
        )
    }

    private fun parseWorkspace(value: String): Workspace =
        if (value.equals("WORK", ignoreCase = true)) Workspace.WORK else Workspace.PERSONAL

    private fun parsePriority(value: String): TaskPriority =
        TaskPriority.entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: TaskPriority.NORMAL
}

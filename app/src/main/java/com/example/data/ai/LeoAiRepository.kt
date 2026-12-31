package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.LeoPersona
import com.example.data.local.MemoryCategory
import com.example.data.local.MemoryNoteEntity
import com.example.data.local.MessageEntity
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import org.json.JSONObject

private const val TAG = "LeoAiRepository"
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
    "deadline exceeded"
)

class LeoAiRepository {

    private val videoPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy production title"),
            "hook" to Schema.string(description = "Attention-grabbing opening line for the first 3 seconds"),
            "musicMood" to Schema.string(description = "Suggested background music mood and tempo"),
            "caption" to Schema.string(description = "Social media caption"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "3 to 6 relevant hashtags without spaces"
            ),
            "directorPrompt" to Schema.string(
                description = "A single detailed visual generation prompt capturing subject, lighting, lens, movement, and style"
            ),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "1-based scene index"),
                        "durationSeconds" to Schema.integer(description = "Shot length in seconds"),
                        "visualDirection" to Schema.string(description = "Detailed description of what appears on screen"),
                        "cameraMovement" to Schema.string(description = "Camera framing and movement, e.g. slow dolly-in"),
                        "voiceoverLine" to Schema.string(description = "Natural spoken narration or dialogue line"),
                        "audioCue" to Schema.string(description = "Sound effect or music transition cue")
                    )
                ),
                description = "Ordered list of 4 to 6 storyboard scenes summing close to the requested duration"
            )
        )
    )

    private fun videoConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = videoPlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryVideoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = videoConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackVideoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = videoConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun buildSystemPrompt(
        userName: String,
        persona: LeoPersona,
        language: String,
        vaultMemories: List<MemoryNoteEntity>,
        useVaultContext: Boolean,
        isLiveVoice: Boolean = false
    ): String = buildString {
        appendLine("You are Leo AI, a warm, intelligent personal assistant.")
        appendLine("Tone & style: ${persona.directive}")
        if (userName.isNotBlank()) {
            appendLine("The user prefers to be addressed as: $userName.")
        }
        if (language.isNotBlank() && !language.equals("Auto", ignoreCase = true)) {
            appendLine("Respond in $language unless the user explicitly asks for another language.")
        }
        if (useVaultContext && vaultMemories.isNotEmpty()) {
            appendLine()
            appendLine("Helpful background context about the user (use naturally when relevant):")
            vaultMemories.take(25).forEach { note ->
                val cat = MemoryCategory.fromStored(note.category).label
                appendLine("- [$cat] ${note.title}: ${note.content}")
            }
        }
        appendLine()
        if (isLiveVoice) {
            appendLine("This is a live spoken voice call. Reply naturally in 1 to 3 concise conversational sentences without markdown symbols, bullet points, or code blocks.")
        } else {
            appendLine("Formatting: Use clean, readable Markdown (short headings, bullet points, bold emphasis, fenced code blocks when sharing code).")
        }
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemInstruction
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun streamReply(
        historyMessages: List<MessageEntity>,
        userPrompt: String,
        attachedBitmap: Bitmap?,
        userName: String,
        persona: LeoPersona,
        language: String,
        vaultMemories: List<MemoryNoteEntity>,
        useVaultContext: Boolean,
        isLiveVoice: Boolean = false,
        onPartialText: (String) -> Unit
    ): String {
        val systemText = buildSystemPrompt(
            userName = userName,
            persona = persona,
            language = language,
            vaultMemories = vaultMemories,
            useVaultContext = useVaultContext,
            isLiveVoice = isLiveVoice
        )
        val systemInstruction = content("system") { text(systemText) }

        val chatHistory = historyMessages
            .filter { it.role == "user" || it.role == "model" }
            .takeLast(24)
            .map { msg -> content(msg.role) { text(msg.content) } }

        val outgoingContent = content("user") {
            if (attachedBitmap != null) {
                image(attachedBitmap)
            }
            text(userPrompt.ifBlank { "Please analyze the attached image." })
        }

        val primary by lazy {
            createModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemInstruction)
        }
        val fallback by lazy {
            createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemInstruction)
        }

        return runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(outgoingContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun generateVideoPlan(
        idea: String,
        style: String,
        aspectRatio: String,
        durationSeconds: Int
    ): VideoProductionPlan {
        val prompt = """
            Create a complete, production-ready video plan and scene-by-scene storyboard.
            Concept: $idea
            Visual style: $style
            Aspect ratio: $aspectRatio
            Target total duration: $durationSeconds seconds
            Make scene durations sum close to $durationSeconds seconds, keep voiceover lines natural and punchy, and include specific camera movement and lighting details.
        """.trimIndent()

        val jsonText = runWithFallback(primaryVideoModel, fallbackVideoModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonText)
        val hashtagsArr = json.optJSONArray("hashtags")
        val hashtags = if (hashtagsArr != null) {
            (0 until hashtagsArr.length()).map { hashtagsArr.getString(it) }
        } else {
            emptyList()
        }
        val scenesArr = json.getJSONArray("scenes")
        val scenes = (0 until scenesArr.length()).map { idx ->
            val obj = scenesArr.getJSONObject(idx)
            VideoScene(
                sceneNumber = obj.optInt("sceneNumber", idx + 1),
                durationSeconds = obj.optInt("durationSeconds", 5).coerceAtLeast(1),
                visualDirection = obj.optString("visualDirection"),
                cameraMovement = obj.optString("cameraMovement"),
                voiceoverLine = obj.optString("voiceoverLine"),
                audioCue = obj.optString("audioCue")
            )
        }

        return VideoProductionPlan(
            title = json.optString("title", "Untitled Video"),
            hook = json.optString("hook"),
            style = style,
            aspectRatio = aspectRatio,
            totalDurationSeconds = scenes.sumOf { it.durationSeconds }.coerceAtLeast(durationSeconds),
            musicMood = json.optString("musicMood"),
            caption = json.optString("caption"),
            hashtags = hashtags,
            scenes = scenes,
            directorPrompt = json.optString("directorPrompt")
        )
    }

    suspend fun generateWebsiteHtml(
        description: String,
        style: String,
        language: String
    ): String {
        val systemText = buildString {
            appendLine("You are an expert web designer and front-end developer.")
            appendLine("Return ONLY a complete, self-contained, single-file HTML5 document starting with <!DOCTYPE html> and ending with </html>.")
            appendLine("Do NOT wrap the output in markdown code fences or add explanations.")
            appendLine("Embed all CSS inside <style> and optional lightweight interactivity inside <script>.")
            appendLine("Ensure the website is mobile-responsive, modern, accessible, high-contrast, and visually polished with clean typography and CSS gradients/shapes (do not reference external image URLs that may break).")
            if (language.isNotBlank() && !language.equals("Auto", ignoreCase = true)) {
                appendLine("Write all visible website text in $language.")
            }
        }
        val sysContent = content("system") { text(systemText) }
        val primary by lazy { createModel(PRIMARY_MODEL, ThinkingLevel.LOW, sysContent) }
        val fallback by lazy { createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysContent) }

        val userPrompt = """
            Build a complete responsive website with visual style: $style.
            Website request: $description
            Include a sticky header/navbar, compelling hero section with clear call-to-action buttons, well-structured feature/content sections, and a clean footer.
        """.trimIndent()

        val raw = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(userPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return cleanHtmlResponse(raw)
    }

    private fun cleanHtmlResponse(raw: String): String {
        val trimmed = raw.trim()
        val withoutFence = if (trimmed.startsWith("```")) {
            val firstNewline = trimmed.indexOf('\n')
            val lastFence = trimmed.lastIndexOf("```")
            if (firstNewline != -1 && lastFence > firstNewline) {
                trimmed.substring(firstNewline + 1, lastFence).trim()
            } else {
                trimmed
            }
        } else {
            trimmed
        }
        val docStart = withoutFence.indexOf("<!DOCTYPE", ignoreCase = true)
            .takeIf { it >= 0 }
            ?: withoutFence.indexOf("<html", ignoreCase = true)
        return if (docStart > 0) withoutFence.substring(docStart).trim() else withoutFence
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}

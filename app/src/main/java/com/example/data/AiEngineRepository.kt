package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.core.AppLanguage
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

private const val TAG = "AiEngineRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

class AiEngineRepository {

    private val autoEditSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Catchy short project title (3-6 words)"),
            "effectPreset" to Schema.enumeration(
                values = EffectPreset.entries.map { it.id },
                description = "Best matching visual color-grade preset"
            ),
            "brightness" to Schema.double(description = "Brightness offset between -40 and 40"),
            "contrast" to Schema.double(description = "Contrast multiplier between 0.75 and 1.6"),
            "saturation" to Schema.double(description = "Saturation multiplier between 0.0 and 1.7"),
            "vignette" to Schema.double(description = "Vignette intensity between 0.0 and 0.75"),
            "caption" to Schema.string(description = "Engaging social media caption in requested language"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "8 to 12 trending relevant hashtags starting with #"
            ),
            "musicTrackName" to Schema.enumeration(
                values = TRENDING_TRACKS.map { it.title },
                description = "Best matching background music track"
            ),
            "musicVibe" to Schema.string(description = "Music vibe description with BPM"),
            "voiceoverScript" to Schema.string(description = "Punchy 10-15 second voiceover script in requested language"),
            "aiSummary" to Schema.string(description = "Concise editing rationale and pacing recommendation (1-2 sentences)")
        )
    )

    private fun autoEditConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = autoEditSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val autoEditSystemInstruction: Content = content {
        text(
            "You are ReelNova's expert AI video & photo director. Analyze the supplied image or video keyframe " +
                "and craft an automatic editing plan with optimal color grading, trending audio match, engaging caption, " +
                "hashtags, and a crisp voiceover script. Always write title, caption, voiceoverScript, and aiSummary in " +
                "the exact language requested by the user."
        )
    }

    private val chatSystemInstruction: Content = content {
        text(
            "You are Nova AI, the smart built-in creative director inside the ReelNova Android app. " +
                "You help creators edit videos and photos, write viral hooks, captions, hashtags, voiceover scripts, " +
                "recommend trending music moods, lighting fixes, and posting strategies for Instagram Reels, TikTok, " +
                "Facebook Reels, and YouTube Shorts. Keep answers sharp, practical, friendly, and formatted cleanly " +
                "without cluttered walls of text. Reply in the user's selected or written language (English, Bengali, or Hindi)."
        )
    }

    private val primaryAutoEditModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = autoEditConfig(ThinkingLevel.LOW),
            systemInstruction = autoEditSystemInstruction
        )
    }

    private val fallbackAutoEditModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = autoEditConfig(ThinkingLevel.MINIMAL),
            systemInstruction = autoEditSystemInstruction
        )
    }

    private val primaryChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = chatSystemInstruction
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = chatSystemInstruction
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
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
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateAutoEditPlan(
        previewBitmap: Bitmap?,
        mediaType: String,
        goalPrompt: String,
        language: AppLanguage,
        onStatusUpdate: (String) -> Unit = {}
    ): AiAutoEditPlan {
        val promptText = buildString {
            appendLine("Media type: $mediaType")
            appendLine("Output language: ${language.englishName} (${language.code})")
            if (goalPrompt.isNotBlank()) {
                appendLine("Creator goal/style: $goalPrompt")
            } else {
                appendLine("Creator goal/style: Viral, polished, high-retention social media edit")
            }
            appendLine(
                "Return the exact JSON object matching the schema. Pick the single best effectPreset from: " +
                    EffectPreset.entries.joinToString(", ") { it.id } +
                    ". Pick the best musicTrackName from: " +
                    TRENDING_TRACKS.joinToString(", ") { it.title }
            )
        }

        val inputContent = content {
            if (previewBitmap != null) {
                image(previewBitmap)
            }
            text(promptText)
        }

        onStatusUpdate("Analyzing composition & lighting…")

        val jsonText = runWithFallback(primaryAutoEditModel, fallbackAutoEditModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onStatusUpdate("Crafting grade, caption & script…")
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty editing plan. Please try again.")
        }

        val json = JSONObject(jsonText)
        val preset = EffectPreset.fromId(json.optString("effectPreset", "CYBER_NEON"))
        val hashtagsArr = json.optJSONArray("hashtags")
        val tags = buildList {
            if (hashtagsArr != null) {
                for (i in 0 until hashtagsArr.length()) {
                    val raw = hashtagsArr.optString(i).trim()
                    if (raw.isNotEmpty()) {
                        add(if (raw.startsWith("#")) raw else "#$raw")
                    }
                }
            }
        }.distinct().take(15)

        val chosenTrackName = json.optString("musicTrackName", TRENDING_TRACKS.first().title)
        val matchedTrack = TRENDING_TRACKS.firstOrNull {
            it.title.equals(chosenTrackName, ignoreCase = true)
        } ?: TRENDING_TRACKS.first()

        return AiAutoEditPlan(
            title = json.optString("title", "AI Viral Edit").trim().ifBlank { "AI Viral Edit" }.take(120),
            effectPreset = preset,
            brightness = json.optDouble("brightness", preset.defaultBrightness.toDouble()).toFloat().coerceIn(-60f, 60f),
            contrast = json.optDouble("contrast", preset.defaultContrast.toDouble()).toFloat().coerceIn(0.6f, 1.9f),
            saturation = json.optDouble("saturation", preset.defaultSaturation.toDouble()).toFloat().coerceIn(0f, 2.0f),
            vignette = json.optDouble("vignette", preset.defaultVignette.toDouble()).toFloat().coerceIn(0f, 0.9f),
            caption = json.optString("caption", "").trim().take(1000),
            hashtags = tags,
            musicTrackName = matchedTrack.title,
            musicVibe = json.optString("musicVibe", matchedTrack.vibe).trim().ifBlank { matchedTrack.vibe }.take(60),
            voiceoverScript = json.optString("voiceoverScript", "").trim().take(1200),
            aiSummary = json.optString("aiSummary", "").trim().take(600)
        )
    }

    suspend fun streamAssistantReply(
        historyMessages: List<AssistantMessage>,
        userMessage: String,
        language: AppLanguage,
        onChunk: (String) -> Unit
    ): String {
        val chatHistory = historyMessages.takeLast(14).map { msg ->
            content(role = if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }

        val promptWithLang = "[Reply in ${language.englishName}] $userMessage"

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(promptWithLang).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            buffer.toString().trim()
        }
    }
}

package com.example.media

import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.speech.RecognizerIntent
import android.content.Context
import com.example.core.AppLanguage
import com.example.data.CanvasOverlay
import com.example.data.CaptionStylePreset
import com.example.data.OverlayAnimation
import com.example.data.OverlayType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * On-device helpers for CapCut-style Auto-Captions (via Android Speech Recognition)
 * and Freeze Frame extraction from video clips. Zero API keys or cloud services required.
 */
object SpeechCaptionHelper {

    fun buildSpeechIntent(language: AppLanguage): Intent {
        val localeTag = when (language) {
            AppLanguage.BENGALI -> "bn-IN"
            AppLanguage.HINDI -> "hi-IN"
            AppLanguage.ENGLISH -> "en-IN"
        }
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                when (language) {
                    AppLanguage.BENGALI -> "আপনার ক্যাপশন বলুন…"
                    AppLanguage.HINDI -> "अपना कैप्शन बोलें…"
                    AppLanguage.ENGLISH -> "Speak your auto-captions…"
                }
            )
        }
    }

    /**
     * Splits a spoken transcript into crisp, evenly-timed subtitle overlays across the timeline.
     */
    fun buildTimedCaptionOverlays(
        spokenText: String,
        style: CaptionStylePreset,
        wordsPerChunk: Int = 4
    ): List<CanvasOverlay> {
        val words = spokenText.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val chunks = words.chunked(wordsPerChunk).map { it.joinToString(" ") }
        val step = 1f / chunks.size.toFloat()
        return chunks.mapIndexed { idx, line ->
            CanvasOverlay(
                id = UUID.randomUUID().toString(),
                type = OverlayType.TEXT,
                text = line,
                colorArgb = 0xFFFFFFFF.toInt(),
                captionStyle = style,
                animation = OverlayAnimation.POP_IN,
                posX = 0.5f,
                posY = 0.78f,
                scale = 1.0f,
                opacity = 1.0f,
                startFraction = (idx * step).coerceIn(0f, 0.95f),
                endFraction = ((idx + 1) * step).coerceIn(0.05f, 1f)
            )
        }
    }

    suspend fun extractFreezeFrame(
        context: Context,
        uri: Uri,
        positionMs: Long
    ): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val timeUs = (positionMs.coerceAtLeast(0L) * 1_000L)
            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
}

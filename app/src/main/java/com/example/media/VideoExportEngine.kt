package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.AspectRatioPreset
import com.example.data.CanvasOverlay
import com.example.data.CaptionStylePreset
import com.example.data.ClipTransition
import com.example.data.EffectPreset
import com.example.data.MotionEffect
import com.example.data.OverlayType
import com.example.data.TimelineClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

private const val VIDEO_EXPORT_TAG = "VideoExportEngine"

/**
 * Real multi-clip MP4 video export engine built on Jetpack Media3 Transformer.
 * Supports unlimited batched clips, per-clip video speed export (0.5x–2.0x),
 * clip-to-clip transitions (Fade Black, White Flash, Zoom Punch, Slide Left),
 * unlimited timed multi-layer overlays (Text, Stickers, Photo PiP),
 * aspect-ratio framing, filters, motion FX, letterbox, mute, and custom audio mixing.
 */
@OptIn(UnstableApi::class)
object VideoExportEngine {

    private var activeTransformer: Transformer? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var progressRunnable: Runnable? = null

    suspend fun readVideoDurationMs(context: Context, uri: Uri): Long = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val raw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            raw?.toLongOrNull()?.coerceAtLeast(1_000L) ?: 5_000L
        } catch (e: Exception) {
            Log.w(VIDEO_EXPORT_TAG, "Could not read video duration for $uri: ${e.message}")
            5_000L
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun exportMultiClipMp4(
        context: Context,
        clips: List<TimelineClip>,
        overlays: List<CanvasOverlay> = emptyList(),
        aspectRatio: AspectRatioPreset,
        motionEffect: MotionEffect,
        globalBrightness: Float,
        globalContrast: Float,
        globalSaturation: Float,
        globalCaption: String,
        captionStyle: CaptionStylePreset,
        letterboxEnabled: Boolean,
        quality: String,
        title: String,
        customAudioUri: Uri?,
        bpm: Int,
        onProgress: (Int) -> Unit,
        onSuccess: (Uri) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (clips.isEmpty()) {
            onError("Add at least one photo or video clip first.")
            return
        }

        val prepared = withContext(Dispatchers.IO) {
            clips.mapNotNull { clip ->
                val resolved = when {
                    clip.uri != null -> clip.uri
                    clip.templateResId != null -> writeDrawableToCacheFile(context, clip.templateResId, clip.id)
                    clip.thumbnail != null -> writeBitmapToCacheFile(context, clip.thumbnail, clip.id)
                    else -> null
                }
                resolved?.let { clip to it }
            }
        }

        if (prepared.isEmpty()) {
            onError("Could not read clip media files.")
            return
        }

        val (outW, outH) = resolveEvenResolution(aspectRatio, quality)

        val safeBase = title
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "reelnova_reel" }
            .take(32)
        val fileName = "${safeBase}_${System.currentTimeMillis()}.mp4"
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outputFile = File(exportDir, fileName)
        if (outputFile.exists()) outputFile.delete()

        val totalTimelineMs = prepared.sumOf { it.first.trimmedDurationMs }.coerceAtLeast(1_000L)
        val ownedOverlaysToClean = mutableListOf<TimedMultiLayerOverlay>()
        var cumulativeStartMs = 0L

        val editedItems = prepared.mapIndexed { index, (clip, uri) ->
            val clipStartOffsetMs = cumulativeStartMs
            val clipDurationMs = clip.trimmedDurationMs.coerceAtLeast(500L)
            cumulativeStartMs += clipDurationMs

            val mediaItemBuilder = MediaItem.Builder().setUri(uri)
            if (clip.isVideo) {
                val startMs = (clip.durationMs * clip.trimStartFraction.coerceIn(0f, 0.9f)).toLong()
                val endMs = (clip.durationMs * clip.trimEndFraction.coerceIn(clip.trimStartFraction + 0.05f, 1f)).toLong()
                if (startMs > 50L || endMs < clip.durationMs - 50L) {
                    mediaItemBuilder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(startMs)
                            .setEndPositionMs(endMs.coerceAtLeast(startMs + 500L))
                            .build()
                    )
                }
            } else {
                val photoDuration = (clip.durationMs / clip.speed.coerceIn(0.5f, 2.0f)).toLong().coerceIn(800L, 12_000L)
                mediaItemBuilder.setImageDurationMs(photoDuration)
            }

            val videoEffects = mutableListOf<Effect>()

            // 1. Scale / Flip / Rotate
            val rotateScaleBuilder = ScaleAndRotateTransformation.Builder()
            if (clip.rotationDegrees % 360f != 0f) {
                rotateScaleBuilder.setRotationDegrees(-clip.rotationDegrees)
            }
            if (clip.flipHorizontal) {
                rotateScaleBuilder.setScale(-1f, 1f)
            }
            if (clip.rotationDegrees % 360f != 0f || clip.flipHorizontal) {
                videoEffects.add(rotateScaleBuilder.build())
            }

            // 2. Center-crop framing to exact even H.264 dimensions
            videoEffects.add(
                Presentation.createForWidthAndHeight(
                    outW,
                    outH,
                    Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                )
            )

            // 3. Per-clip filter preset + global sliders
            val preset = clip.effectPreset
            val r = (preset.tintRed + (globalBrightness / 200f)).coerceIn(0.2f, 2.0f)
            val g = (preset.tintGreen + (globalBrightness / 200f)).coerceIn(0.2f, 2.0f)
            val b = (preset.tintBlue + (globalBrightness / 200f)).coerceIn(0.2f, 2.0f)
            if (abs(r - 1f) > 0.02f || abs(g - 1f) > 0.02f || abs(b - 1f) > 0.02f) {
                videoEffects.add(
                    RgbAdjustment.Builder()
                        .setRedScale(r)
                        .setGreenScale(g)
                        .setBlueScale(b)
                        .build()
                )
            }

            val combinedContrast = (globalContrast - 1f).coerceIn(-0.8f, 0.8f)
            if (abs(combinedContrast) > 0.03f) {
                videoEffects.add(Contrast(combinedContrast))
            }

            val satDelta = ((globalSaturation - 1f) * 65f).coerceIn(-100f, 100f)
            if (abs(satDelta) > 3f || preset == EffectPreset.FILM_NOIR) {
                val finalSat = if (preset == EffectPreset.FILM_NOIR) -100f else satDelta
                videoEffects.add(
                    HslAdjustment.Builder()
                        .adjustSaturation(finalSat)
                        .build()
                )
            }

            // 4. Real Motion FX + Clip Entrance/Exit Transitions (Zoom Punch, Slide Left)
            val transDurSec = (clip.transitionDurationMs.coerceIn(150L, 1200L) / 1000f)
            val clipDurSec = clipDurationMs / 1000f
            val needsMatrix = motionEffect != MotionEffect.NONE ||
                clip.transition == ClipTransition.ZOOM_PUNCH ||
                clip.transition == ClipTransition.SLIDE_LEFT

            if (needsMatrix) {
                val beatFreq = (bpm / 60f) * clip.speed.coerceIn(0.6f, 1.8f)
                videoEffects.add(
                    MatrixTransformation { presentationTimeUs ->
                        val sec = presentationTimeUs / 1_000_000f
                        val m = Matrix()
                        var sx = 1f
                        var sy = 1f
                        var tx = 0f
                        var ty = 0f

                        when (motionEffect) {
                            MotionEffect.ZOOM_BEAT -> {
                                val phase = (sec * beatFreq) % 1f
                                val pulse = (1f - phase).coerceIn(0f, 1f).pow(3)
                                val scale = 1.0f + pulse * 0.12f
                                sx *= scale; sy *= scale
                            }
                            MotionEffect.KEN_BURNS -> {
                                val scale = 1.0f + (sec * 0.04f).coerceAtMost(0.22f)
                                sx *= scale; sy *= scale
                            }
                            MotionEffect.SHAKE -> {
                                val phase = (sec * beatFreq) % 1f
                                val pulse = (1f - phase).coerceIn(0f, 1f).pow(3)
                                tx += sin(sec * 38.0).toFloat() * pulse * 0.028f
                                ty += sin(sec * 47.0).toFloat() * pulse * 0.018f
                                sx *= 1.07f; sy *= 1.07f
                            }
                            MotionEffect.CINEMA_FADE -> {
                                val scale = 1.02f + sin(sec * 0.9).toFloat() * 0.03f
                                sx *= scale; sy *= scale
                            }
                            MotionEffect.FLASH_CUT, MotionEffect.RGB_GLITCH -> {
                                val phase = (sec * beatFreq) % 1f
                                val scale = if (phase < 0.16f) 1.06f else 1.0f
                                sx *= scale; sy *= scale
                            }
                            MotionEffect.NONE -> Unit
                        }

                        // Real clip-to-clip geometric transitions
                        if (index > 0 && sec < transDurSec) {
                            val p = (sec / transDurSec).coerceIn(0f, 1f)
                            when (clip.transition) {
                                ClipTransition.ZOOM_PUNCH -> {
                                    val z = 1.0f + (1f - p) * 0.45f
                                    sx *= z; sy *= z
                                }
                                ClipTransition.SLIDE_LEFT -> {
                                    tx += (1f - p) * 1.4f
                                }
                                else -> Unit
                            }
                        }

                        m.postScale(sx, sy)
                        if (tx != 0f || ty != 0f) m.postTranslate(tx, ty)
                        m
                    }
                )
            }

            // 5. Timed Multi-Layer Overlay Compositor (Text, Stickers, Photo PiP, Caption, Letterbox, Fade/Flash transition)
            val needsOverlay = overlays.isNotEmpty() ||
                globalCaption.isNotBlank() ||
                letterboxEnabled ||
                (index > 0 && (clip.transition == ClipTransition.FADE_BLACK || clip.transition == ClipTransition.FLASH_WHITE)) ||
                (index < prepared.lastIndex && prepared[index + 1].first.transition == ClipTransition.FADE_BLACK)

            if (needsOverlay) {
                val nextTransition = prepared.getOrNull(index + 1)?.first?.transition ?: ClipTransition.NONE
                val overlay = TimedMultiLayerOverlay(
                    outW = outW,
                    outH = outH,
                    clipStartOffsetMs = clipStartOffsetMs,
                    clipDurationMs = clipDurationMs,
                    totalTimelineMs = totalTimelineMs,
                    overlays = overlays,
                    globalCaption = globalCaption,
                    captionStyle = captionStyle,
                    letterboxEnabled = letterboxEnabled,
                    enterTransition = if (index > 0) clip.transition else ClipTransition.NONE,
                    exitTransition = nextTransition,
                    transitionDurationMs = clip.transitionDurationMs.coerceIn(150L, 1200L)
                )
                ownedOverlaysToClean.add(overlay)
                videoEffects.add(OverlayEffect(listOf(overlay)))
            }

            // 6. Real per-clip speed export via Media3 SpeedProvider (0.5x – 2.0x)
            val itemBuilder = EditedMediaItem.Builder(mediaItemBuilder.build())
                .setRemoveAudio(!clip.isVideo || clip.muteAudio || customAudioUri != null)
                .setEffects(Effects(emptyList(), videoEffects))

            if (clip.isVideo && abs(clip.speed - 1.0f) > 0.04f) {
                val fixedSpeed = clip.speed.coerceIn(0.5f, 2.0f)
                itemBuilder.setSpeed(object : SpeedProvider {
                    override fun getSpeed(timeUs: Long): Float = fixedSpeed
                    override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = androidx.media3.common.C.TIME_UNSET
                })
            }

            if (!clip.isVideo) {
                itemBuilder.setFrameRate(30)
            }

            itemBuilder.build()
        }

        val sequences = mutableListOf(
            EditedMediaItemSequence.Builder(editedItems).build()
        )

        if (customAudioUri != null) {
            val audioMediaItem = MediaItem.Builder()
                .setUri(customAudioUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(0L)
                        .setEndPositionMs(totalTimelineMs)
                        .build()
                )
                .build()
            val audioEdited = EditedMediaItem.Builder(audioMediaItem)
                .setRemoveVideo(true)
                .build()
            sequences.add(
                EditedMediaItemSequence.Builder(listOf(audioEdited)).build()
            )
        }

        val composition = Composition.Builder(sequences).build()

        mainHandler.post {
            cancelActiveExport()
            onProgress(1)

            val transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, result: ExportResult) {
                        stopProgressPolling()
                        activeTransformer = null
                        ownedOverlaysToClean.forEach { it.releaseBuffers() }
                        onProgress(100)

                        Thread {
                            copyMp4ToGallery(context, outputFile, fileName)
                            val shareUri = runCatching {
                                FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.fileprovider",
                                    outputFile
                                )
                            }.getOrNull()
                            mainHandler.post {
                                if (shareUri != null) {
                                    onSuccess(shareUri)
                                } else {
                                    onError("Export finished, but could not share output file.")
                                }
                            }
                        }.start()
                    }

                    override fun onError(
                        composition: Composition,
                        result: ExportResult,
                        exception: ExportException
                    ) {
                        stopProgressPolling()
                        activeTransformer = null
                        ownedOverlaysToClean.forEach { it.releaseBuffers() }
                        Log.e(VIDEO_EXPORT_TAG, "Media3 export failed", exception)
                        onError(exception.localizedMessage ?: "Video export failed on this device.")
                    }
                })
                .build()

            activeTransformer = transformer
            runCatching {
                transformer.start(composition, outputFile.absolutePath)
                startProgressPolling(transformer, onProgress)
            }.onFailure { err ->
                stopProgressPolling()
                activeTransformer = null
                ownedOverlaysToClean.forEach { it.releaseBuffers() }
                Log.e(VIDEO_EXPORT_TAG, "Failed to start Media3 transformer", err)
                onError(err.localizedMessage ?: "Could not start video export.")
            }
        }
    }

    fun cancelActiveExport() {
        stopProgressPolling()
        runCatching { activeTransformer?.cancel() }
        activeTransformer = null
    }

    private fun startProgressPolling(transformer: Transformer, onProgress: (Int) -> Unit) {
        val holder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                val active = activeTransformer ?: return
                val state = active.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(holder.progress.coerceIn(1, 99))
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 250L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 250L)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    private fun resolveEvenResolution(ratio: AspectRatioPreset, quality: String): Pair<Int, Int> {
        val longEdge = if (quality == "4K") 1280 else 1080
        val rawW: Int
        val rawH: Int
        if (ratio.ratio >= 1f) {
            rawW = longEdge
            rawH = (longEdge / ratio.ratio).toInt()
        } else {
            rawH = longEdge
            rawW = (longEdge * ratio.ratio).toInt()
        }
        val evenW = max(256, rawW - (rawW % 2))
        val evenH = max(256, rawH - (rawH % 2))
        return evenW to evenH
    }

    private suspend fun writeDrawableToCacheFile(context: Context, resId: Int, id: String): Uri? {
        return runCatching {
            val bmp = MediaProcessor.loadDrawableBitmap(context, resId, 1080) ?: return null
            writeBitmapToCacheFile(context, bmp, id)
        }.getOrNull()
    }

    private fun writeBitmapToCacheFile(context: Context, bitmap: Bitmap, id: String): Uri? {
        return runCatching {
            val dir = File(context.cacheDir, "clip_cache").apply { mkdirs() }
            val file = File(dir, "clip_${id.replace(Regex("[^a-zA-Z0-9_]"), "_")}.jpg")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            Uri.fromFile(file)
        }.getOrNull()
    }

    private fun copyMp4ToGallery(context: Context, sourceFile: File, fileName: String) {
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/ReelNova")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }
            val galleryUri = context.contentResolver.insert(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                values
            ) ?: return
            context.contentResolver.openOutputStream(galleryUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                context.contentResolver.update(galleryUri, values, null, null)
            }
        }.onFailure { e ->
            Log.w(VIDEO_EXPORT_TAG, "Gallery MP4 write skipped/failed: ${e.message}")
        }
    }
}

/**
 * Double-buffered timed Media3 BitmapOverlay that renders:
 * - Unlimited active Text, Sticker & Photo PiP overlays at exact positions/scales/opacity/timing
 * - Global caption & cinema letterbox bars
 * - Smooth clip-to-clip Fade Black / White Flash transition curtains
 */
@OptIn(UnstableApi::class)
private class TimedMultiLayerOverlay(
    private val outW: Int,
    private val outH: Int,
    private val clipStartOffsetMs: Long,
    private val clipDurationMs: Long,
    private val totalTimelineMs: Long,
    private val overlays: List<CanvasOverlay>,
    private val globalCaption: String,
    private val captionStyle: CaptionStylePreset,
    private val letterboxEnabled: Boolean,
    private val enterTransition: ClipTransition,
    private val exitTransition: ClipTransition,
    private val transitionDurationMs: Long,
) : BitmapOverlay() {

    private var bufferA: Bitmap? = null
    private var bufferB: Bitmap? = null
    private var useA = true
    private var lastFrameKey: String? = null
    private val processedPipCache = mutableMapOf<String, Bitmap>()
    private val ownedPipBitmaps = mutableListOf<Bitmap>()

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val localMs = (presentationTimeUs / 1_000L).coerceAtLeast(0L)
        val globalMs = (clipStartOffsetMs + localMs).coerceAtMost(totalTimelineMs)
        val globalFraction = (globalMs.toFloat() / totalTimelineMs.toFloat()).coerceIn(0f, 1f)

        val activeOverlays = overlays.filter {
            globalFraction >= it.startFraction && globalFraction <= it.endFraction
        }

        // Calculate enter/exit transition curtain alpha (quantized to 20 steps for crisp caching)
        val enterFadeAlpha = when {
            enterTransition == ClipTransition.FADE_BLACK && localMs < transitionDurationMs ->
                (1f - localMs.toFloat() / transitionDurationMs).coerceIn(0f, 1f)
            enterTransition == ClipTransition.FLASH_WHITE && localMs < transitionDurationMs ->
                (1f - localMs.toFloat() / transitionDurationMs).coerceIn(0f, 1f)
            else -> 0f
        }
        val exitBlackAlpha = if (exitTransition == ClipTransition.FADE_BLACK && (clipDurationMs - localMs) < transitionDurationMs) {
            (1f - (clipDurationMs - localMs).coerceAtLeast(0L).toFloat() / transitionDurationMs).coerceIn(0f, 1f)
        } else 0f

        val quantEnter = (enterFadeAlpha * 20).toInt()
        val quantExit = (exitBlackAlpha * 20).toInt()
        val animBucket = if (activeOverlays.any { it.animation != com.example.data.OverlayAnimation.NONE }) {
            (globalMs / 65L).toInt()
        } else 0
        val frameKey = "${activeOverlays.joinToString(",") { it.id }}|$quantEnter|$quantExit|$animBucket"

        if (frameKey == lastFrameKey) {
            val existing = if (useA) bufferA else bufferB
            if (existing != null && !existing.isRecycled) return existing
        }
        lastFrameKey = frameKey
        useA = !useA

        val target = if (useA) {
            if (bufferA == null || bufferA?.isRecycled == true) {
                bufferA = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            }
            bufferA!!
        } else {
            if (bufferB == null || bufferB?.isRecycled == true) {
                bufferB = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            }
            bufferB!!
        }

        val canvas = Canvas(target)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        // 1. Cinema letterbox bars
        if (letterboxEnabled) {
            val barH = outH * 0.085f
            val barPaint = Paint().apply { color = Color.BLACK }
            canvas.drawRect(0f, 0f, outW.toFloat(), barH, barPaint)
            canvas.drawRect(0f, outH - barH, outW.toFloat(), outH.toFloat(), barPaint)
        }

        // 2. Render every active multi-layer overlay with keyframe animation
        for (layer in activeOverlays) {
            val span = (layer.endFraction - layer.startFraction).coerceAtLeast(0.05f)
            val localProg = ((globalFraction - layer.startFraction) / span).coerceIn(0f, 1f)
            val animScale: Float
            val animAlpha: Float
            val animYOffsetPx: Float

            when (layer.animation) {
                com.example.data.OverlayAnimation.NONE -> {
                    animScale = 1f; animAlpha = 1f; animYOffsetPx = 0f
                }
                com.example.data.OverlayAnimation.POP_IN -> {
                    val t = (localProg / 0.18f).coerceIn(0f, 1f)
                    animScale = if (t < 0.7f) (t / 0.7f) * 1.15f else 1.15f - ((t - 0.7f) / 0.3f) * 0.15f
                    animAlpha = (localProg / 0.12f).coerceIn(0f, 1f)
                    animYOffsetPx = 0f
                }
                com.example.data.OverlayAnimation.FADE_IN_OUT -> {
                    val fadeIn = (localProg / 0.2f).coerceIn(0f, 1f)
                    val fadeOut = ((1f - localProg) / 0.2f).coerceIn(0f, 1f)
                    animScale = 1f
                    animAlpha = kotlin.math.min(fadeIn, fadeOut)
                    animYOffsetPx = 0f
                }
                com.example.data.OverlayAnimation.SLIDE_UP -> {
                    val t = (localProg / 0.22f).coerceIn(0f, 1f)
                    animScale = 1f
                    animAlpha = t
                    animYOffsetPx = (1f - t) * (outH * 0.08f)
                }
                com.example.data.OverlayAnimation.PULSE -> {
                    animScale = 1f + sin(globalMs / 220.0).toFloat() * 0.08f
                    animAlpha = 1f
                    animYOffsetPx = 0f
                }
                com.example.data.OverlayAnimation.BOUNCE -> {
                    animScale = 1f
                    animAlpha = 1f
                    animYOffsetPx = -abs(sin(globalMs / 280.0)).toFloat() * (outH * 0.03f)
                }
            }

            val cx = layer.posX.coerceIn(0.05f, 0.95f) * outW
            val cy = (layer.posY.coerceIn(0.05f, 0.95f) * outH) + animYOffsetPx
            val effectiveScale = (layer.scale * animScale).coerceIn(0.2f, 3.0f)
            val alphaInt = (layer.opacity.coerceIn(0.05f, 1f) * animAlpha * 255).toInt().coerceIn(0, 255)

            when (layer.type) {
                OverlayType.PHOTO_PIP -> {
                    val pipSource = layer.bitmap ?: continue
                    val cacheKey = "${layer.id}|${layer.chromaKey.id}|${(layer.chromaStrength * 100).toInt()}|${layer.maskShape.id}"
                    val pipBmp = processedPipCache.getOrPut(cacheKey) {
                        val processed = ChromaKeyHelper.processPipBitmap(
                            source = pipSource,
                            chromaKey = layer.chromaKey,
                            strength = layer.chromaStrength,
                            maskShape = layer.maskShape
                        )
                        if (processed !== pipSource) {
                            ownedPipBitmaps.add(processed)
                        }
                        processed
                    }
                    val targetW = (outW * 0.28f * effectiveScale).coerceAtLeast(36f)
                    val ratio = pipBmp.height.toFloat() / pipBmp.width.coerceAtLeast(1).toFloat()
                    val targetH = targetW * ratio
                    val rect = RectF(cx - targetW / 2f, cy - targetH / 2f, cx + targetW / 2f, cy + targetH / 2f)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { alpha = alphaInt }
                    canvas.drawBitmap(pipBmp, null, rect, paint)
                }
                OverlayType.STICKER -> {
                    val text = layer.text.ifBlank { "✨" }
                    val isWordBadge = text.length > 2 && text.all { it.code < 128 }
                    val sizePx = (outW * (if (isWordBadge) 0.052f else 0.11f) * effectiveScale)
                        .coerceIn(24f, 180f)
                    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = sizePx
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                        color = if (isWordBadge) Color.WHITE else Color.argb(alphaInt, 255, 255, 255)
                        alpha = alphaInt
                    }
                    if (isWordBadge) {
                        val w = textPaint.measureText(text)
                        val padX = sizePx * 0.55f
                        val padY = sizePx * 0.35f
                        val rect = RectF(cx - w / 2f - padX, cy - sizePx * 0.72f - padY, cx + w / 2f + padX, cy + padY)
                        canvas.drawRoundRect(
                            rect,
                            sizePx * 0.4f,
                            sizePx * 0.4f,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = Color.argb(alphaInt, 0, 184, 204)
                            }
                        )
                    }
                    canvas.drawText(text, cx, cy, textPaint)
                }
                OverlayType.TEXT -> {
                    if (layer.text.isBlank()) continue
                    drawStyledCaptionText(
                        canvas = canvas,
                        outW = outW,
                        text = layer.text.take(60),
                        cx = cx,
                        baselineY = cy,
                        textSize = (outW * 0.058f * effectiveScale).coerceIn(22f, 110f),
                        style = layer.captionStyle,
                        baseColorArgb = layer.colorArgb,
                        alphaInt = alphaInt
                    )
                }
            }
        }

        // 3. Global caption
        if (globalCaption.isNotBlank()) {
            val textSize = (outW * 0.06f).coerceIn(24f, 64f)
            val baselineY = if (letterboxEnabled) outH * 0.80f else outH - textSize * 2.2f
            drawStyledCaptionText(
                canvas = canvas,
                outW = outW,
                text = globalCaption.trim().take(60),
                cx = outW / 2f,
                baselineY = baselineY,
                textSize = textSize,
                style = captionStyle,
                baseColorArgb = Color.WHITE,
                alphaInt = 255
            )
        }

        // 4. Transition fade / flash curtain
        val combinedBlackAlpha = max(
            if (enterTransition == ClipTransition.FADE_BLACK) enterFadeAlpha else 0f,
            exitBlackAlpha
        )
        if (combinedBlackAlpha > 0.02f) {
            canvas.drawColor(Color.argb((combinedBlackAlpha * 255).toInt(), 0, 0, 0))
        }
        if (enterTransition == ClipTransition.FLASH_WHITE && enterFadeAlpha > 0.02f) {
            canvas.drawColor(Color.argb((enterFadeAlpha * 235).toInt(), 255, 255, 255))
        }

        return target
    }

    private fun drawStyledCaptionText(
        canvas: Canvas,
        outW: Int,
        text: String,
        cx: Float,
        baselineY: Float,
        textSize: Float,
        style: CaptionStylePreset,
        baseColorArgb: Int,
        alphaInt: Int
    ) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val rgb = baseColorArgb and 0x00FFFFFF
        val finalColor = (alphaInt shl 24) or rgb

        when (style) {
            CaptionStylePreset.BOLD_POP -> {
                val strokePaint = Paint(textPaint).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = textSize * 0.14f
                    color = Color.argb(alphaInt, 0, 0, 0)
                    strokeJoin = Paint.Join.ROUND
                }
                textPaint.color = finalColor
                canvas.drawText(text, cx, baselineY, strokePaint)
                canvas.drawText(text, cx, baselineY, textPaint)
            }
            CaptionStylePreset.NEON_GLOW -> {
                textPaint.color = Color.argb(alphaInt, 23, 212, 229)
                textPaint.setShadowLayer(20f, 0f, 0f, Color.argb(alphaInt, 23, 212, 229))
                canvas.drawText(text, cx, baselineY, textPaint)
                textPaint.color = finalColor
                textPaint.setShadowLayer(6f, 0f, 0f, Color.argb(alphaInt, 124, 92, 255))
                canvas.drawText(text, cx, baselineY, textPaint)
            }
            CaptionStylePreset.CINEMATIC_BOX -> {
                val measuredW = textPaint.measureText(text).coerceAtMost(outW * 0.88f)
                val padX = textSize * 0.6f
                val padY = textSize * 0.4f
                val rectF = RectF(
                    cx - measuredW / 2f - padX,
                    baselineY - textSize - padY * 0.3f,
                    cx + measuredW / 2f + padX,
                    baselineY + padY
                )
                canvas.drawRoundRect(
                    rectF,
                    textSize * 0.35f,
                    textSize * 0.35f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb((alphaInt * 0.78f).toInt(), 14, 16, 22) }
                )
                textPaint.color = finalColor
                canvas.drawText(text, cx, baselineY, textPaint)
            }
            CaptionStylePreset.MINIMAL_OUTLINE -> {
                textPaint.color = finalColor
                textPaint.setShadowLayer(10f, 0f, 3f, Color.argb((alphaInt * 0.85f).toInt(), 0, 0, 0))
                canvas.drawText(text, cx, baselineY, textPaint)
            }
        }
    }

    fun releaseBuffers() {
        runCatching { bufferA?.recycle() }
        runCatching { bufferB?.recycle() }
        bufferA = null
        bufferB = null
        ownedPipBitmaps.forEach { runCatching { it.recycle() } }
        ownedPipBitmaps.clear()
        processedPipCache.clear()
    }
}

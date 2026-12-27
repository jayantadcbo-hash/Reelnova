package com.example.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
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
import com.example.data.CaptionStylePreset
import com.example.data.EffectPreset
import com.example.data.MotionEffect
import com.example.data.TimelineClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

private const val VIDEO_EXPORT_TAG = "VideoExportEngine"

/**
 * Real multi-clip MP4 video export engine built on Jetpack Media3 Transformer.
 * Supports concatenating video and photo clips, trimming, rotation, horizontal flip,
 * aspect-ratio framing, color presets, animated motion FX, styled captions,
 * per-clip mute, and optional custom background audio mixing.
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

        // Prepare any bundled drawable assets as temp JPEG files on IO thread
        val preparedUris = withContext(Dispatchers.IO) {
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

        if (preparedUris.isEmpty()) {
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

        val captionBitmap = if (globalCaption.isNotBlank()) {
            renderOverlayBitmap(outW, outH, globalCaption, captionStyle, letterboxEnabled)
        } else if (letterboxEnabled) {
            renderLetterboxOnlyBitmap(outW, outH)
        } else {
            null
        }

        val editedItems = preparedUris.map { (clip, uri) ->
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

            // 1. Scale/flip/rotate per clip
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

            // 2. Center-crop framing to exact even H.264 output resolution
            videoEffects.add(
                Presentation.createForWidthAndHeight(
                    outW,
                    outH,
                    Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                )
            )

            // 3. Per-clip color grading preset + global sliders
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

            // 4. Real animated Motion FX baked directly into MP4 frames
            if (motionEffect != MotionEffect.NONE) {
                val beatFreq = (bpm / 60f) * clip.speed.coerceIn(0.6f, 1.8f)
                videoEffects.add(
                    MatrixTransformation { presentationTimeUs ->
                        val sec = presentationTimeUs / 1_000_000f
                        val m = Matrix()
                        when (motionEffect) {
                            MotionEffect.ZOOM_BEAT -> {
                                val phase = (sec * beatFreq) % 1f
                                val pulse = (1f - phase).coerceIn(0f, 1f).pow(3)
                                val scale = 1.0f + pulse * 0.12f
                                m.postScale(scale, scale)
                            }
                            MotionEffect.KEN_BURNS -> {
                                val scale = 1.0f + (sec * 0.04f).coerceAtMost(0.22f)
                                m.postScale(scale, scale)
                            }
                            MotionEffect.SHAKE -> {
                                val phase = (sec * beatFreq) % 1f
                                val pulse = (1f - phase).coerceIn(0f, 1f).pow(3)
                                val tx = sin(sec * 38.0).toFloat() * pulse * 0.028f
                                val ty = sin(sec * 47.0).toFloat() * pulse * 0.018f
                                m.postScale(1.07f, 1.07f)
                                m.postTranslate(tx, ty)
                            }
                            MotionEffect.CINEMA_FADE -> {
                                val scale = 1.02f + sin(sec * 0.9).toFloat() * 0.03f
                                m.postScale(scale, scale)
                            }
                            MotionEffect.FLASH_CUT, MotionEffect.RGB_GLITCH -> {
                                val phase = (sec * beatFreq) % 1f
                                val scale = if (phase < 0.16f) 1.06f else 1.0f
                                m.postScale(scale, scale)
                            }
                            MotionEffect.NONE -> Unit
                        }
                        m
                    }
                )
            }

            // 5. Caption & letterbox overlay baked onto frames
            if (captionBitmap != null) {
                val staticOverlay = BitmapOverlay.createStaticBitmapOverlay(captionBitmap)
                videoEffects.add(OverlayEffect(listOf(staticOverlay)))
            }

            val itemBuilder = EditedMediaItem.Builder(mediaItemBuilder.build())
                .setRemoveAudio(!clip.isVideo || clip.muteAudio || customAudioUri != null)
                .setEffects(Effects(emptyList(), videoEffects))

            if (!clip.isVideo) {
                itemBuilder.setFrameRate(30)
            }

            itemBuilder.build()
        }

        val sequences = mutableListOf(
            EditedMediaItemSequence.Builder(editedItems).build()
        )

        if (customAudioUri != null) {
            val totalVideoMs = clips.sumOf { it.trimmedDurationMs }.coerceAtLeast(1_500L)
            val audioMediaItem = MediaItem.Builder()
                .setUri(customAudioUri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(0L)
                        .setEndPositionMs(totalVideoMs)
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
                        captionBitmap?.recycle()
                        onProgress(100)

                        // Save MP4 copy to Gallery Movies/ReelNova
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
                        captionBitmap?.recycle()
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
                captionBitmap?.recycle()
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
        // Use hardware-safe H.264 dimensions (720p/1080p) so all Android phones export reliably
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

    private fun renderLetterboxOnlyBitmap(outW: Int, outH: Int): Bitmap {
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val barH = outH * 0.085f
        val paint = Paint().apply { color = Color.BLACK }
        canvas.drawRect(0f, 0f, outW.toFloat(), barH, paint)
        canvas.drawRect(0f, outH - barH, outW.toFloat(), outH.toFloat(), paint)
        return bmp
    }

    private fun renderOverlayBitmap(
        outW: Int,
        outH: Int,
        caption: String,
        style: CaptionStylePreset,
        letterboxEnabled: Boolean
    ): Bitmap {
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        if (letterboxEnabled) {
            val barH = outH * 0.085f
            val barPaint = Paint().apply { color = Color.BLACK }
            canvas.drawRect(0f, 0f, outW.toFloat(), barH, barPaint)
            canvas.drawRect(0f, outH - barH, outW.toFloat(), outH.toFloat(), barPaint)
        }

        val text = caption.trim().take(60)
        val textSize = (outW * 0.062f).coerceIn(24f, 64f)
        val centerY = if (letterboxEnabled) outH * 0.80f else outH - textSize * 2.2f
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        when (style) {
            CaptionStylePreset.BOLD_POP -> {
                val strokePaint = Paint(textPaint).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = textSize * 0.14f
                    color = Color.BLACK
                    strokeJoin = Paint.Join.ROUND
                }
                textPaint.color = Color.WHITE
                canvas.drawText(text, outW / 2f, centerY, strokePaint)
                canvas.drawText(text, outW / 2f, centerY, textPaint)
            }
            CaptionStylePreset.NEON_GLOW -> {
                textPaint.color = Color.rgb(23, 212, 229)
                textPaint.setShadowLayer(20f, 0f, 0f, Color.rgb(23, 212, 229))
                canvas.drawText(text, outW / 2f, centerY, textPaint)
                textPaint.color = Color.WHITE
                textPaint.setShadowLayer(6f, 0f, 0f, Color.rgb(124, 92, 255))
                canvas.drawText(text, outW / 2f, centerY, textPaint)
            }
            CaptionStylePreset.CINEMATIC_BOX -> {
                val measuredW = textPaint.measureText(text).coerceAtMost(outW * 0.88f)
                val padX = textSize * 0.6f
                val padY = textSize * 0.4f
                val rectF = RectF(
                    outW / 2f - measuredW / 2f - padX,
                    centerY - textSize - padY * 0.3f,
                    outW / 2f + measuredW / 2f + padX,
                    centerY + padY
                )
                canvas.drawRoundRect(
                    rectF,
                    textSize * 0.35f,
                    textSize * 0.35f,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 14, 16, 22) }
                )
                textPaint.color = Color.WHITE
                canvas.drawText(text, outW / 2f, centerY, textPaint)
            }
            CaptionStylePreset.MINIMAL_OUTLINE -> {
                textPaint.color = Color.WHITE
                textPaint.setShadowLayer(10f, 0f, 3f, Color.argb(210, 0, 0, 0))
                canvas.drawText(text, outW / 2f, centerY, textPaint)
            }
        }
        return bmp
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

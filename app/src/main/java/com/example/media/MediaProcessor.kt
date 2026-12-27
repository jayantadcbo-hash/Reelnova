package com.example.media

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import com.example.data.AspectRatioPreset
import com.example.data.CaptionStylePreset
import com.example.data.EffectPreset
import com.example.data.MotionEffect
import com.example.data.SocialPlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

private const val TAG = "MediaProcessor"

object MediaProcessor {

    fun buildAndroidColorMatrix(
        preset: EffectPreset,
        brightness: Float,
        contrast: Float,
        saturation: Float
    ): ColorMatrix {
        val result = ColorMatrix()

        // Saturation
        val satMatrix = ColorMatrix().apply { setSaturation(saturation.coerceIn(0f, 3f)) }
        result.postConcat(satMatrix)

        // Contrast + preset RGB tint + brightness offset
        val c = contrast.coerceIn(0.2f, 3f)
        val t = (1f - c) * 128f
        val b = brightness * 2.1f
        val scaleMatrix = ColorMatrix(
            floatArrayOf(
                c * preset.tintRed, 0f, 0f, 0f, t + b,
                0f, c * preset.tintGreen, 0f, 0f, t + b,
                0f, 0f, c * preset.tintBlue, 0f, t + b,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(scaleMatrix)
        return result
    }

    suspend fun loadPreviewBitmap(
        context: Context,
        uri: Uri,
        isVideo: Boolean,
        maxDimension: Int = 1280
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            if (isVideo) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val frame = retriever.getFrameAtTime(
                        500_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                    ) ?: retriever.frameAtTime
                    frame?.let { scaleDown(it, maxDimension) }
                } finally {
                    runCatching { retriever.release() }
                }
            } else {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, maxDimension)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
                decoded?.let { scaleDown(it, maxDimension) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load preview bitmap for $uri", e)
            null
        }
    }

    suspend fun loadDrawableBitmap(
        context: Context,
        resId: Int,
        maxDimension: Int = 1280
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, opts)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, maxDimension)
            }
            val bitmap = BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
            bitmap?.let { scaleDown(it, maxDimension) }
        }.getOrNull()
    }

    fun prepareForAi(source: Bitmap, maxDim: Int = 768): Bitmap = scaleDown(source, maxDim)

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = max(1, (bitmap.width * ratio).toInt())
        val newH = max(1, (bitmap.height * ratio).toInt())
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while (max(width / inSampleSize, height / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    suspend fun renderAndSaveEditedImage(
        context: Context,
        source: Bitmap,
        preset: EffectPreset,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        vignette: Float,
        overlayCaption: String,
        quality: String,
        title: String,
        aspectRatio: AspectRatioPreset = AspectRatioPreset.REEL_9_16,
        rotationDegrees: Float = 0f,
        flipHorizontal: Boolean = false,
        filmGrain: Float = 0f,
        letterboxEnabled: Boolean = false,
        motionEffect: MotionEffect = MotionEffect.NONE,
        captionStyle: CaptionStylePreset = CaptionStylePreset.BOLD_POP
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            // 1. Apply rotation & horizontal flip
            val geomMatrix = Matrix().apply {
                if (flipHorizontal) postScale(-1f, 1f)
                if (rotationDegrees % 360f != 0f) postRotate(rotationDegrees)
            }
            val transformed = if (!geomMatrix.isIdentity) {
                Bitmap.createBitmap(source, 0, 0, source.width, source.height, geomMatrix, true)
            } else {
                source
            }

            // 2. Center-crop to selected CapCut aspect ratio
            val targetRatio = aspectRatio.ratio
            val srcRatio = transformed.width.toFloat() / transformed.height.toFloat()
            val cropRect = if (srcRatio > targetRatio) {
                val cropW = (transformed.height * targetRatio).toInt().coerceAtLeast(1)
                val left = (transformed.width - cropW) / 2
                android.graphics.Rect(left, 0, left + cropW, transformed.height)
            } else {
                val cropH = (transformed.width / targetRatio).toInt().coerceAtLeast(1)
                val top = (transformed.height - cropH) / 2
                android.graphics.Rect(0, top, transformed.width, top + cropH)
            }

            val longEdgeTarget = if (quality == "4K") 2160 else 1080
            val outW: Int
            val outH: Int
            if (targetRatio >= 1f) {
                outW = longEdgeTarget
                outH = max(1, (longEdgeTarget / targetRatio).toInt())
            } else {
                outH = longEdgeTarget
                outW = max(1, (longEdgeTarget * targetRatio).toInt())
            }

            val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val destRect = android.graphics.Rect(0, 0, outW, outH)

            val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(
                    buildAndroidColorMatrix(preset, brightness, contrast, saturation)
                )
            }
            canvas.drawBitmap(transformed, cropRect, destRect, imagePaint)

            // Subtle chromatic split when RGB Glitch effect is active
            if (motionEffect == MotionEffect.RGB_GLITCH) {
                val offset = (outW * 0.012f)
                val glitchPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = 72
                    colorFilter = ColorMatrixColorFilter(
                        floatArrayOf(
                            0f, 0f, 0f, 0f, 255f,
                            0f, 0f, 0f, 0f, 60f,
                            0f, 0f, 0f, 0f, 120f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                }
                val shiftRect = android.graphics.Rect(offset.toInt(), 0, outW + offset.toInt(), outH)
                canvas.drawBitmap(transformed, cropRect, shiftRect, glitchPaint)
            }

            if (transformed !== source) {
                transformed.recycle()
            }

            // Vignette
            if (vignette > 0.02f) {
                val radius = max(outW, outH) * 0.72f
                val alpha = (vignette.coerceIn(0f, 1f) * 205).toInt()
                val grad = RadialGradient(
                    outW / 2f,
                    outH / 2f,
                    radius,
                    intArrayOf(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.argb(alpha / 3, 0, 0, 0),
                        android.graphics.Color.argb(alpha, 5, 5, 10)
                    ),
                    floatArrayOf(0.42f, 0.76f, 1.0f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, outW.toFloat(), outH.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = grad })
            }

            // Analog 35mm film grain speckles
            if (filmGrain > 0.02f) {
                val dotCount = (filmGrain.coerceIn(0f, 1f) * 1800).toInt()
                val grainPaint = Paint().apply {
                    color = android.graphics.Color.argb((filmGrain * 75).toInt().coerceIn(8, 65), 255, 255, 255)
                }
                val rng = java.util.Random(42L)
                for (i in 0 until dotCount) {
                    val x = rng.nextFloat() * outW
                    val y = rng.nextFloat() * outH
                    canvas.drawRect(x, y, x + 2.2f, y + 2.2f, grainPaint)
                }
            }

            // Cinema letterbox bars
            if (letterboxEnabled) {
                val barH = outH * 0.085f
                val barPaint = Paint().apply { color = android.graphics.Color.BLACK }
                canvas.drawRect(0f, 0f, outW.toFloat(), barH, barPaint)
                canvas.drawRect(0f, outH - barH, outW.toFloat(), outH.toFloat(), barPaint)
            }

            // Styled CapCut caption overlay
            if (overlayCaption.isNotBlank()) {
                val text = overlayCaption.trim().take(72)
                val textSize = (outW * 0.056f).coerceIn(32f, 88f)
                val centerY = if (letterboxEnabled) outH * 0.80f else outH - textSize * 2.4f
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.textSize = textSize
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }

                when (captionStyle) {
                    CaptionStylePreset.BOLD_POP -> {
                        val strokePaint = Paint(textPaint).apply {
                            style = Paint.Style.STROKE
                            strokeWidth = textSize * 0.14f
                            color = android.graphics.Color.BLACK
                            strokeJoin = Paint.Join.ROUND
                        }
                        textPaint.color = android.graphics.Color.WHITE
                        canvas.drawText(text, outW / 2f, centerY, strokePaint)
                        canvas.drawText(text, outW / 2f, centerY, textPaint)
                    }
                    CaptionStylePreset.NEON_GLOW -> {
                        textPaint.color = android.graphics.Color.rgb(255, 77, 121)
                        textPaint.setShadowLayer(24f, 0f, 0f, android.graphics.Color.rgb(255, 77, 121))
                        canvas.drawText(text, outW / 2f, centerY, textPaint)
                        textPaint.color = android.graphics.Color.WHITE
                        textPaint.setShadowLayer(6f, 0f, 0f, android.graphics.Color.rgb(124, 92, 255))
                        canvas.drawText(text, outW / 2f, centerY, textPaint)
                    }
                    CaptionStylePreset.CINEMATIC_BOX -> {
                        val measuredW = textPaint.measureText(text).coerceAtMost(outW * 0.86f)
                        val padX = textSize * 0.65f
                        val padY = textSize * 0.42f
                        val rectF = RectF(
                            outW / 2f - measuredW / 2f - padX,
                            centerY - textSize - padY * 0.35f,
                            outW / 2f + measuredW / 2f + padX,
                            centerY + padY
                        )
                        canvas.drawRoundRect(
                            rectF,
                            textSize * 0.35f,
                            textSize * 0.35f,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.argb(185, 11, 11, 16) }
                        )
                        textPaint.color = android.graphics.Color.WHITE
                        canvas.drawText(text, outW / 2f, centerY, textPaint)
                    }
                    CaptionStylePreset.MINIMAL_OUTLINE -> {
                        textPaint.color = android.graphics.Color.WHITE
                        textPaint.setShadowLayer(12f, 0f, 3f, android.graphics.Color.argb(210, 0, 0, 0))
                        canvas.drawText(text, outW / 2f, centerY, textPaint)
                    }
                }
            }

            val safeFileBase = title
                .lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "reelnova_edit" }
                .take(36)
            val fileName = "${safeFileBase}_${System.currentTimeMillis()}.jpg"

            // 1. Save a shareable copy in cache for FileProvider
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val shareFile = File(exportDir, fileName)
            FileOutputStream(shareFile).use { fos ->
                output.compress(Bitmap.CompressFormat.JPEG, 95, fos)
            }
            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                shareFile
            )

            // 2. Also save to MediaStore Gallery (zero permission required on API 29+)
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ReelNova")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val galleryUri = context.contentResolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                )
                if (galleryUri != null) {
                    context.contentResolver.openOutputStream(galleryUri)?.use { out ->
                        output.compress(Bitmap.CompressFormat.JPEG, 95, out)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        values.clear()
                        values.put(MediaStore.Images.Media.IS_PENDING, 0)
                        context.contentResolver.update(galleryUri, values, null, null)
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "Gallery MediaStore write skipped/failed: ${e.message}")
            }

            output.recycle()
            Result.success(shareUri)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to render/save edited image", e)
            Result.failure(e)
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareToPlatform(
        context: Context,
        platform: SocialPlatform?,
        mediaUri: Uri?,
        mimeType: String,
        captionAndHashtags: String
    ): Boolean {
        if (captionAndHashtags.isNotBlank()) {
            copyToClipboard(context, "ReelNova Caption", captionAndHashtags)
        }
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = if (mediaUri != null) mimeType else "text/plain"
            if (mediaUri != null) {
                putExtra(Intent.EXTRA_STREAM, mediaUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (captionAndHashtags.isNotBlank()) {
                putExtra(Intent.EXTRA_TEXT, captionAndHashtags)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (platform != null) {
            val pm = context.packageManager
            val targetPkg = platform.packageNames.firstOrNull { pkg ->
                runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
            }
            if (targetPkg != null) {
                val directIntent = Intent(baseIntent).apply { setPackage(targetPkg) }
                if (directIntent.resolveActivity(pm) != null) {
                    return runCatching {
                        context.startActivity(directIntent)
                        true
                    }.getOrDefault(false)
                }
            }
        }

        return runCatching {
            val chooser = Intent.createChooser(baseIntent, "Share via ReelNova").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}

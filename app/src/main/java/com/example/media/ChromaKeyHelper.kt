package com.example.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import com.example.data.ChromaKeyColor
import com.example.data.PipMaskShape
import kotlin.math.sqrt

/**
 * Real on-device Chroma Key background remover (green/blue/black/white screen)
 * with soft edge feathering and shape masking for Photo PiP overlays.
 */
object ChromaKeyHelper {

    fun processPipBitmap(
        source: Bitmap,
        chromaKey: ChromaKeyColor,
        strength: Float,
        maskShape: PipMaskShape
    ): Bitmap {
        if (chromaKey == ChromaKeyColor.NONE && maskShape == PipMaskShape.RECT) {
            return source
        }

        // Work on a compact copy so real-time preview and MP4 export stay fast
        val maxDim = 512
        val work = if (maxOf(source.width, source.height) > maxDim) {
            val scale = maxDim.toFloat() / maxOf(source.width, source.height).toFloat()
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).toInt().coerceAtLeast(1),
                (source.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        val mutable = if (work.isMutable && work.config == Bitmap.Config.ARGB_8888) {
            work
        } else {
            work.copy(Bitmap.Config.ARGB_8888, true)
        }

        if (chromaKey != ChromaKeyColor.NONE) {
            applyChromaKeyInPlace(mutable, chromaKey, strength.coerceIn(0.05f, 0.95f))
        }

        return if (maskShape != PipMaskShape.RECT) {
            applyMaskShape(mutable, maskShape)
        } else {
            mutable
        }
    }

    private fun applyChromaKeyInPlace(bitmap: Bitmap, key: ChromaKeyColor, strength: Float) {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        val kr = Color.red(key.colorArgb).toFloat()
        val kg = Color.green(key.colorArgb).toFloat()
        val kb = Color.blue(key.colorArgb).toFloat()

        // Max Euclidean RGB distance is ~441
        val innerThreshold = 45f + strength * 175f
        val featherWidth = 42f

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c)
            if (a == 0) continue

            val r = Color.red(c).toFloat()
            val g = Color.green(c).toFloat()
            val b = Color.blue(c).toFloat()

            val dist = sqrt((r - kr) * (r - kr) + (g - kg) * (g - kg) + (b - kb) * (b - kb))
            val greenDominanceMatch = key == ChromaKeyColor.GREEN && (g > r + 24f && g > b + 24f && g > 75f)
            val blueDominanceMatch = key == ChromaKeyColor.BLUE && (b > r + 24f && b > g + 24f && b > 75f)

            val newAlpha = when {
                dist < innerThreshold || (greenDominanceMatch && strength > 0.25f) || (blueDominanceMatch && strength > 0.25f) -> 0
                dist < innerThreshold + featherWidth -> {
                    val f = (dist - innerThreshold) / featherWidth
                    (a * f).toInt().coerceIn(0, 255)
                }
                else -> a
            }
            if (newAlpha != a) {
                pixels[i] = Color.argb(newAlpha, r.toInt(), g.toInt(), b.toInt())
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun applyMaskShape(source: Bitmap, maskShape: PipMaskShape): Bitmap {
        val w = source.width
        val h = source.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())

        when (maskShape) {
            PipMaskShape.CIRCLE -> {
                val radius = minOf(w, h) / 2f
                canvas.drawCircle(w / 2f, h / 2f, radius, paint)
            }
            PipMaskShape.OVAL -> {
                canvas.drawOval(rect, paint)
            }
            PipMaskShape.ROUNDED -> {
                val corner = minOf(w, h) * 0.16f
                canvas.drawRoundRect(rect, corner, corner, paint)
            }
            PipMaskShape.DIAMOND -> {
                val path = Path().apply {
                    moveTo(w / 2f, 0f)
                    lineTo(w.toFloat(), h / 2f)
                    lineTo(w / 2f, h.toFloat())
                    lineTo(0f, h / 2f)
                    close()
                }
                canvas.drawPath(path, paint)
            }
            PipMaskShape.RECT -> {
                canvas.drawRect(rect, paint)
            }
        }

        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }
}

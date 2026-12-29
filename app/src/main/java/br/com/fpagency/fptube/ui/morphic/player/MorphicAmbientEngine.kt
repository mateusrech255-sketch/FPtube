package br.com.fpagency.fptube.ui.morphic.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight deterministic ambient color extractor using cached thumbnails.
 *
 * Strictly complies with hardware and privacy rules:
 * - Zero GPU frame readbacks from video playback surfaces.
 * - Zero AI/NPU usage for color averaging.
 * - Downsamples thumbnails to 24x24 software bitmaps before sampling.
 * - Cached in a bounded LruCache (32 entries).
 */
object MorphicAmbientEngine {

    private val colorCache = LruCache<String, Color>(32)

    suspend fun extractAmbientColor(
        context: Context,
        imageLoader: ImageLoader,
        thumbnailModel: String?,
        fallbackColor: Color
    ): Color {
        if (thumbnailModel.isNullOrBlank()) return fallbackColor
        colorCache.get(thumbnailModel)?.let { return it }

        return withContext(Dispatchers.Default) {
            val extracted = runCatching {
                val request = ImageRequest.Builder(context.applicationContext)
                    .data(thumbnailModel)
                    .size(24, 24)
                    .allowHardware(false)
                    .build()
                val result = imageLoader.execute(request) as? SuccessResult ?: return@runCatching null
                val bitmap = (result.drawable as? BitmapDrawable)?.bitmap ?: return@runCatching null
                computeDominantColor(bitmap)
            }.getOrNull()

            if (extracted != null) {
                colorCache.put(thumbnailModel, extracted)
                extracted
            } else {
                fallbackColor
            }
        }
    }

    internal fun computeDominantColor(bitmap: Bitmap): Color? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null

        var sumR = 0.0
        var sumG = 0.0
        var sumB = 0.0
        var weightSum = 0.0

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        for (px in pixels) {
            val a = (px ushr 24) and 0xFF
            if (a < 128) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF

            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            val saturation = if (maxC == 0) 0.0 else (maxC - minC).toDouble() / maxC.toDouble()
            val luminance = (0.2126 * r + 0.7152 * g + 0.0722 * b) / 255.0

            // Favor mid-luminance saturated hues; discard near-black/near-white borders
            if (luminance < 0.08 || luminance > 0.94) continue
            val weight = 0.25 + (saturation * 1.75)

            sumR += r * weight
            sumG += g * weight
            sumB += b * weight
            weightSum += weight
        }

        if (weightSum <= 0.0) return null
        val avgR = (sumR / weightSum).toFloat() / 255f
        val avgG = (sumG / weightSum).toFloat() / 255f
        val avgB = (sumB / weightSum).toFloat() / 255f
        return Color(
            red = avgR.coerceIn(0f, 1f),
            green = avgG.coerceIn(0f, 1f),
            blue = avgB.coerceIn(0f, 1f),
            alpha = 1f
        )
    }
}

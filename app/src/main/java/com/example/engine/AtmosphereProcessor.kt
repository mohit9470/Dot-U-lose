package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.model.PresetCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compact downscaled source image sampled on demand by [DotRenderer] for Atmosphere
 * dot-matrix glass filtering without allocating bitmaps on every frame.
 */
data class AtmosphereSourceBitmap(
    val key: String,
    val width: Int,
    val height: Int,
    val pixels: IntArray,
) {
    fun sampleCoverRgb(u: Float, v: Float, targetAspect: Float): Int {
        val srcAspect = width.toFloat() / height.toFloat().coerceAtLeast(1f)
        val cropU: Float
        val cropV: Float
        if (srcAspect > targetAspect) {
            val scale = targetAspect / srcAspect
            cropU = ((u - 0.5f) * scale + 0.5f).coerceIn(0f, 1f)
            cropV = v.coerceIn(0f, 1f)
        } else {
            val scale = srcAspect / targetAspect.coerceAtLeast(0.01f)
            cropU = u.coerceIn(0f, 1f)
            cropV = ((v - 0.5f) * scale + 0.5f).coerceIn(0f, 1f)
        }
        val px = (cropU * (width - 1)).roundToInt().coerceIn(0, width - 1)
        val py = (cropV * (height - 1)).roundToInt().coerceIn(0, height - 1)
        return pixels[py * width + px]
    }

    override fun equals(other: Any?): Boolean = other is AtmosphereSourceBitmap && other.key == key
    override fun hashCode(): Int = key.hashCode()
}

object AtmosphereProcessor {
    private val cache = ConcurrentHashMap<String, AtmosphereSourceBitmap>()
    private const val MAX_SAMPLE_DIM = 160

    fun keyFor(sourceId: String, customUri: String?): String =
        if (!customUri.isNullOrBlank()) "uri:$customUri" else "res:$sourceId"

    fun getCached(sourceId: String, customUri: String?): AtmosphereSourceBitmap? =
        cache[keyFor(sourceId, customUri)]

    suspend fun load(
        context: Context,
        sourceId: String,
        customUri: String? = null,
    ): AtmosphereSourceBitmap? = withContext(Dispatchers.IO) {
        val key = keyFor(sourceId, customUri)
        cache[key]?.let { return@withContext it }

        val decoded = if (!customUri.isNullOrBlank()) {
            decodeFromUri(context, Uri.parse(customUri))
        } else {
            val resId = PresetCatalog.atmosphereSourceById(sourceId).resId
            decodeFromRes(context, resId)
        } ?: return@withContext null

        val scaled = scaleDown(decoded, MAX_SAMPLE_DIM)
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()

        val result = AtmosphereSourceBitmap(key = key, width = w, height = h, pixels = pixels)
        if (cache.size > 12) {
            cache.clear()
        }
        cache[key] = result
        result
    }

    fun loadBlockingForService(
        context: Context,
        sourceId: String,
        customUri: String? = null,
    ): AtmosphereSourceBitmap? {
        val key = keyFor(sourceId, customUri)
        cache[key]?.let { return it }
        val decoded = if (!customUri.isNullOrBlank()) {
            decodeFromUri(context, Uri.parse(customUri))
        } else {
            val resId = PresetCatalog.atmosphereSourceById(sourceId).resId
            decodeFromRes(context, resId)
        } ?: return null

        val scaled = scaleDown(decoded, MAX_SAMPLE_DIM)
        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        return AtmosphereSourceBitmap(key = key, width = w, height = h, pixels = pixels).also {
            cache[key] = it
        }
    }

    private fun decodeFromRes(context: Context, resId: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 320)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeResource(context.resources, resId, opts)
    }.getOrNull()

    private fun decodeFromUri(context: Context, uri: Uri): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 360)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }.getOrNull()

    private fun calculateInSampleSize(w: Int, h: Int, reqMax: Int): Int {
        var sample = 1
        val maxDim = max(w, h)
        while (maxDim / sample > reqMax * 2) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDown(src: Bitmap, maxDim: Int): Bitmap {
        val longest = max(src.width, src.height)
        if (longest <= maxDim) return src
        val ratio = maxDim.toFloat() / longest.toFloat()
        val w = (src.width * ratio).roundToInt().coerceAtLeast(16)
        val h = (src.height * ratio).roundToInt().coerceAtLeast(16)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }
}

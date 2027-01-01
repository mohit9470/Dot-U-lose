package com.example.engine

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.model.PresetCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compact downscaled source image sampled on demand by [DotRenderer] for Atmosphere
 * dot-matrix glass filtering without allocating bitmaps on every frame.
 *
 * Only raw RGB pixels are retained in memory; source EXIF/GPS metadata is discarded.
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
        val py = (cropV * (height - 1)).roundToInt().coerceAtLeast(0).coerceAtMost(height - 1)
        return pixels[py * width + px]
    }

    override fun equals(other: Any?): Boolean = other is AtmosphereSourceBitmap && other.key == key
    override fun hashCode(): Int = key.hashCode()
}

object AtmosphereProcessor {
    private val cache = ConcurrentHashMap<String, AtmosphereSourceBitmap>()
    private const val MAX_SAMPLE_DIM = 160
    private const val MAX_CACHE_ENTRIES = 12

    const val MAX_CUSTOM_URI_LENGTH = 2048
    const val MAX_IMAGE_BYTES = 25L * 1024L * 1024L
    const val MAX_IMAGE_DIMENSION = 16_384
    const val MAX_TOTAL_PIXELS = 100_000_000L

    val ALLOWED_IMAGE_MIME_TYPES: Set<String> = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
        "image/gif",
        "image/heic",
        "image/heif",
        "image/bmp",
        "image/avif",
    )

    fun isValidContentUriSyntax(raw: String?): Boolean {
        if (raw.isNullOrBlank() || raw.length > MAX_CUSTOM_URI_LENGTH) return false
        if (raw.any { it.code < 0x20 || it.code == 0x7F }) return false
        return runCatching {
            val uri = Uri.parse(raw)
            uri.scheme.equals(ContentResolver.SCHEME_CONTENT, ignoreCase = true)
        }.getOrDefault(false)
    }

    fun isAllowedMimeType(mimeType: String?): Boolean {
        if (mimeType.isNullOrBlank()) return false
        return mimeType.trim().lowercase(Locale.US) in ALLOWED_IMAGE_MIME_TYPES
    }

    fun isAllowedImageUri(context: Context, uri: Uri): Boolean {
        if (!isValidContentUriSyntax(uri.toString())) return false
        val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        return isAllowedMimeType(mimeType)
    }

    fun isSafeDimensions(width: Int, height: Int): Boolean {
        if (width <= 0 || height <= 0) return false
        if (width > MAX_IMAGE_DIMENSION || height > MAX_IMAGE_DIMENSION) return false
        return width.toLong() * height.toLong() <= MAX_TOTAL_PIXELS
    }

    fun keyFor(sourceId: String, customUri: String?): String =
        if (!customUri.isNullOrBlank()) "uri:$customUri" else "res:$sourceId"

    fun getCached(sourceId: String, customUri: String?): AtmosphereSourceBitmap? =
        cache[keyFor(sourceId, customUri)]

    suspend fun load(
        context: Context,
        sourceId: String,
        customUri: String? = null,
    ): AtmosphereSourceBitmap? = withContext(Dispatchers.IO) {
        loadInternal(context, sourceId, customUri)
    }

    fun loadBlockingForService(
        context: Context,
        sourceId: String,
        customUri: String? = null,
    ): AtmosphereSourceBitmap? = loadInternal(context, sourceId, customUri)

    private fun loadInternal(
        context: Context,
        sourceId: String,
        customUri: String?,
    ): AtmosphereSourceBitmap? {
        val key = keyFor(sourceId, customUri)
        cache[key]?.let { return it }

        val decoded = if (!customUri.isNullOrBlank()) {
            if (!isValidContentUriSyntax(customUri)) return null
            decodeFromUri(context, Uri.parse(customUri))
        } else {
            val resId = PresetCatalog.atmosphereSourceById(sourceId).resId
            decodeFromRes(context, resId)
        } ?: return null

        val result = try {
            val scaled = scaleDown(decoded, MAX_SAMPLE_DIM)
            try {
                val w = scaled.width
                val h = scaled.height
                if (w <= 0 || h <= 0) return null
                val pixels = IntArray(w * h)
                scaled.getPixels(pixels, 0, w, 0, 0, w, h)
                AtmosphereSourceBitmap(key = key, width = w, height = h, pixels = pixels)
            } finally {
                if (scaled !== decoded && !scaled.isRecycled) scaled.recycle()
            }
        } catch (_: Throwable) {
            null
        } finally {
            if (!decoded.isRecycled) decoded.recycle()
        } ?: return null

        if (cache.size >= MAX_CACHE_ENTRIES) {
            cache.clear()
        }
        cache[key] = result
        return result
    }

    private fun decodeFromRes(context: Context, resId: Int): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        if (!isSafeDimensions(bounds.outWidth, bounds.outHeight)) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 320)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeResource(context.resources, resId, opts)
    } catch (_: Throwable) {
        null
    }

    private fun decodeFromUri(context: Context, uri: Uri): Bitmap? = try {
        if (!isAllowedImageUri(context, uri)) return null

        val resolver = context.contentResolver
        // Reject oversized files when the provider exposes a known byte length.
        val declaredSize = runCatching {
            resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        }.getOrDefault(-1L)
        if (declaredSize > MAX_IMAGE_BYTES) return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val bytes = resolver.openInputStream(uri)?.use { stream ->
            readBoundedBytes(stream, MAX_IMAGE_BYTES.toInt())
        } ?: return null

        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (!isSafeDimensions(bounds.outWidth, bounds.outHeight)) return null

        val opts = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 360)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Throwable) {
        null
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Int): ByteArray? {
        val buffer = ByteArray(16 * 1024)
        val out = ByteArrayOutputStream()
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        if (total == 0L) return null
        return out.toByteArray()
    }

    internal fun calculateInSampleSize(w: Int, h: Int, reqMax: Int): Int {
        if (w <= 0 || h <= 0 || reqMax <= 0) return 1
        var sample = 1
        val maxDim = max(w, h)
        while (maxDim / sample > reqMax * 2 && sample < 1024) {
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

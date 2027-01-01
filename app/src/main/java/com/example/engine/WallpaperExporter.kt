package com.example.engine

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.DotConfig
import com.example.model.DotStyle
import com.example.wallpaper.DotMatrixWallpaperService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class WallpaperTarget(val label: String) {
    HOME("Home Screen"),
    LOCK("Lock Screen"),
    BOTH("Home & Lock"),
}

sealed interface ExportResult {
    data class Success(val message: String) : ExportResult
    data class Failure(val message: String) : ExportResult
}

object WallpaperExporter {
    suspend fun renderHighResBitmap(
        context: Context,
        config: DotConfig,
    ): Bitmap = withContext(Dispatchers.Default) {
        val metrics = context.resources.displayMetrics
        val width = metrics.widthPixels.coerceIn(720, 1440)
        val height = metrics.heightPixels.coerceIn(1280, 3200)
        val density = metrics.density.coerceAtLeast(1f)

        val atmosphere = if (config.style == DotStyle.ATMOSPHERE_PHOTO) {
            AtmosphereProcessor.load(context, config.atmosphereSourceId, config.atmosphereCustomUri)
        } else {
            null
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val renderer = DotRenderer()
        renderer.draw(
            canvas = canvas,
            width = width.toFloat(),
            height = height.toFloat(),
            density = density,
            config = config,
            atmosphereBitmap = atmosphere,
            liveState = LiveFrameState(timeSec = 1.2f, tiltX = 0.08f, tiltY = -0.06f),
        )
        bitmap
    }

    suspend fun applyStaticWallpaper(
        context: Context,
        config: DotConfig,
        target: WallpaperTarget,
    ): ExportResult = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderHighResBitmap(context, config)
            try {
                val manager = WallpaperManager.getInstance(context)
                val flag = when (target) {
                    WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                    WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                    WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                manager.setBitmap(bitmap, null, true, flag)
            } finally {
                bitmap.recycle()
            }
            ExportResult.Success("Applied to ${target.label}")
        }.getOrElse {
            ExportResult.Failure("Could not apply wallpaper")
        }
    }

    internal fun sanitizeExportLabel(label: String): String =
        label.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
            .trim('_')
            .ifEmpty { "matrix" }

    suspend fun savePngToGallery(
        context: Context,
        config: DotConfig,
        label: String,
    ): ExportResult = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = renderHighResBitmap(context, config)
            val safeName = sanitizeExportLabel(label)
            val filename = "dotmatrix_${safeName}_${System.currentTimeMillis()}.png"
            val resolver = context.contentResolver
            var insertedUri: android.net.Uri? = null
            var committed = false
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/DotMatrix")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching ExportResult.Failure("Unable to create image entry")
                insertedUri = uri

                val wrote = resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: false

                if (!wrote) {
                    return@runCatching ExportResult.Failure("Could not write PNG image")
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                committed = true
            } finally {
                if (!committed && insertedUri != null) {
                    runCatching { resolver.delete(insertedUri, null, null) }
                }
                if (!bitmap.isRecycled) bitmap.recycle()
            }
            ExportResult.Success("Saved PNG to Pictures/DotMatrix")
        }.getOrElse {
            ExportResult.Failure("Could not save PNG")
        }
    }

    fun launchLiveWallpaperPicker(context: Context): ExportResult = runCatching {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(context, DotMatrixWallpaperService::class.java),
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        ExportResult.Success("Opened live wallpaper preview")
    }.getOrElse {
        runCatching {
            val fallback = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
            ExportResult.Success("Select DotMatrix Live Grid")
        }.getOrElse {
            ExportResult.Failure("Live wallpaper picker unavailable on this device")
        }
    }
}

package com.example.data

import android.content.Context
import com.example.model.MemoryPoint
import com.example.model.MemoryTrailConfig

/**
 * Local SharedPreferences persistence for Memory Trail configuration and retained touch patterns.
 * Provides fast synchronous access for both the Compose studio and the Live WallpaperService
 * with zero cloud dependency or extra database migration risk.
 */
object MemoryTrailStore {
    const val PREFS_NAME = "dotmatrix_memory_trail"
    const val KEY_CONFIG_JSON = "memory_trail_config_json"
    const val KEY_POINTS_JSON = "memory_trail_points_json"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveConfig(context: Context, config: MemoryTrailConfig) {
        prefs(context)
            .edit()
            .putString(KEY_CONFIG_JSON, config.toJson())
            .apply()
    }

    fun loadConfig(context: Context): MemoryTrailConfig {
        val raw = prefs(context).getString(KEY_CONFIG_JSON, null)
        return MemoryTrailConfig.fromJson(raw)
    }

    fun savePoints(context: Context, points: List<MemoryPoint>, maxPatterns: Int? = null) {
        val capped = if (maxPatterns != null && points.size > maxPatterns) {
            points.takeLast(maxPatterns.coerceIn(4, 64))
        } else {
            points
        }
        prefs(context)
            .edit()
            .putString(KEY_POINTS_JSON, MemoryPoint.listToJson(capped))
            .apply()
    }

    fun loadPoints(context: Context): List<MemoryPoint> {
        val raw = prefs(context).getString(KEY_POINTS_JSON, null)
        return MemoryPoint.listFromJson(raw)
    }

    fun appendPoint(context: Context, point: MemoryPoint, maxPatterns: Int): List<MemoryPoint> {
        val current = loadPoints(context).toMutableList()
        current.add(point)
        val cap = maxPatterns.coerceIn(4, 64)
        while (current.size > cap) {
            current.removeAt(0)
        }
        savePoints(context, current)
        return current
    }

    fun removePoint(context: Context, pointId: Long): List<MemoryPoint> {
        val updated = loadPoints(context).filterNot { it.id == pointId }
        savePoints(context, updated)
        return updated
    }

    fun clearPoints(context: Context) {
        prefs(context)
            .edit()
            .putString(KEY_POINTS_JSON, "[]")
            .apply()
    }
}

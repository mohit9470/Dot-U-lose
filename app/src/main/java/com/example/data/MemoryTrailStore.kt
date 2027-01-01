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

    private val lock = Any()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveConfig(context: Context, config: MemoryTrailConfig) = synchronized(lock) {
        prefs(context)
            .edit()
            .putString(KEY_CONFIG_JSON, config.toJson())
            .apply()
    }

    fun loadConfig(context: Context): MemoryTrailConfig = synchronized(lock) {
        val raw = prefs(context).getString(KEY_CONFIG_JSON, null)
        MemoryTrailConfig.fromJson(raw)
    }

    fun savePoints(context: Context, points: List<MemoryPoint>, maxPatterns: Int? = null) = synchronized(lock) {
        val cap = (maxPatterns ?: MemoryPoint.MAX_RETAINED_POINTS).coerceIn(
            MemoryPoint.MIN_RETAINED_POINTS,
            MemoryPoint.MAX_RETAINED_POINTS,
        )
        val capped = if (points.size > cap) points.takeLast(cap) else points
        prefs(context)
            .edit()
            .putString(KEY_POINTS_JSON, MemoryPoint.listToJson(capped))
            .apply()
    }

    fun loadPoints(context: Context): List<MemoryPoint> = synchronized(lock) {
        val raw = prefs(context).getString(KEY_POINTS_JSON, null)
        MemoryPoint.listFromJson(raw)
    }

    fun appendPoint(context: Context, point: MemoryPoint, maxPatterns: Int): List<MemoryPoint> = synchronized(lock) {
        val current = loadPoints(context).toMutableList()
        current.add(point)
        val cap = maxPatterns.coerceIn(
            MemoryPoint.MIN_RETAINED_POINTS,
            MemoryPoint.MAX_RETAINED_POINTS,
        )
        while (current.size > cap) {
            current.removeAt(0)
        }
        savePoints(context, current, cap)
        current
    }

    fun removePoint(context: Context, pointId: Long): List<MemoryPoint> = synchronized(lock) {
        val updated = loadPoints(context).filterNot { it.id == pointId }
        savePoints(context, updated)
        updated
    }

    fun clearPoints(context: Context) = synchronized(lock) {
        prefs(context)
            .edit()
            .putString(KEY_POINTS_JSON, "[]")
            .apply()
    }
}

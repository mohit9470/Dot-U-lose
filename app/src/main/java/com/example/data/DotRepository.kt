package com.example.data

import android.content.Context
import com.example.model.DotConfig
import kotlinx.coroutines.flow.Flow

object ActiveWallpaperStore {
    const val PREFS_NAME = "dotmatrix_active_wallpaper"
    const val KEY_CONFIG_JSON = "active_config_json"

    fun save(context: Context, config: DotConfig) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONFIG_JSON, config.toJson())
            .apply()
    }

    fun load(context: Context): DotConfig {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CONFIG_JSON, null)
        return if (raw.isNullOrBlank()) DotConfig() else DotConfig.fromJson(raw)
    }
}

sealed interface SavePresetOutcome {
    data class Saved(val id: Long) : SavePresetOutcome
    data class AlreadyExists(val existing: DotPresetEntity) : SavePresetOutcome
}

class DotRepository(
    private val context: Context,
    private val dao: DotPresetDao,
) {
    val savedPresets: Flow<List<DotPresetEntity>> = dao.observeAll()

    fun loadActiveConfig(): DotConfig = ActiveWallpaperStore.load(context)

    fun persistActiveConfig(config: DotConfig) {
        ActiveWallpaperStore.save(context, config)
    }

    suspend fun savePreset(name: String, config: DotConfig): SavePresetOutcome {
        val normalized = normalizeConfig(config)
        val json = normalized.toJson()
        val existing = dao.findByConfigJson(json)
        if (existing != null) {
            return SavePresetOutcome.AlreadyExists(existing)
        }
        val cleanName = sanitizePresetName(name, "${normalized.style.label} Matrix")
        val id = dao.insert(
            DotPresetEntity(
                name = cleanName,
                styleName = normalized.style.name,
                configJson = json,
            ),
        )
        return SavePresetOutcome.Saved(id)
    }

    suspend fun toggleFavorite(id: Long, current: Boolean) {
        dao.setFavorite(id, !current)
    }

    suspend fun deletePreset(id: Long) {
        dao.deleteById(id)
    }

    suspend fun duplicatePreset(entity: DotPresetEntity): Long {
        val copyName = sanitizePresetName("${entity.name} Copy", "Preset Copy")
        return dao.insert(
            entity.copy(
                id = 0L,
                name = copyName,
                isFavorite = false,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun isCustomUriReferenced(uri: String): Boolean =
        dao.getAllConfigJsons().any { raw -> DotConfig.fromJson(raw).atmosphereCustomUri == uri }

    private fun normalizeConfig(config: DotConfig): DotConfig {
        val cap = config.memoryTrailConfig.maxPatterns.coerceIn(
            com.example.model.MemoryPoint.MIN_RETAINED_POINTS,
            com.example.model.MemoryPoint.MAX_RETAINED_POINTS,
        )
        return config.copy(
            atmosphereCustomUri = DotConfig.sanitizeCustomUri(config.atmosphereCustomUri),
            memoryPoints = if (config.memoryPoints.size > cap) config.memoryPoints.takeLast(cap) else config.memoryPoints,
        )
    }

    companion object {
        const val MAX_PRESET_NAME_LENGTH = 48

        fun sanitizePresetName(raw: String, fallback: String): String {
            val cleaned = raw
                .map { ch -> if (ch.code < 0x20 || ch.code == 0x7F) ' ' else ch }
                .joinToString("")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(MAX_PRESET_NAME_LENGTH)
                .trim()
            return cleaned.ifEmpty { fallback.take(MAX_PRESET_NAME_LENGTH) }
        }
    }
}

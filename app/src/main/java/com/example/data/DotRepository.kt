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
        val json = config.toJson()
        val existing = dao.findByConfigJson(json)
        if (existing != null) {
            return SavePresetOutcome.AlreadyExists(existing)
        }
        val id = dao.insert(
            DotPresetEntity(
                name = name.trim().ifEmpty { "${config.style.label} Matrix" },
                styleName = config.style.name,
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

    suspend fun duplicatePreset(entity: DotPresetEntity): Long = dao.insert(
        entity.copy(
            id = 0L,
            name = "${entity.name} Copy",
            isFavorite = false,
            createdAt = System.currentTimeMillis(),
        ),
    )
}

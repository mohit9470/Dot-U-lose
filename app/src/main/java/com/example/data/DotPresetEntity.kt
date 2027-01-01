package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.DotConfig

@Entity(tableName = "saved_presets")
data class DotPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val styleName: String,
    val configJson: String,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toConfig(): DotConfig = DotConfig.fromJson(configJson)
}

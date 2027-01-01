package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DotPresetDao {
    @Query("SELECT * FROM saved_presets ORDER BY isFavorite DESC, createdAt DESC")
    fun observeAll(): Flow<List<DotPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: DotPresetEntity): Long

    @Update
    suspend fun update(preset: DotPresetEntity)

    @Query("UPDATE saved_presets SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("SELECT * FROM saved_presets WHERE configJson = :configJson LIMIT 1")
    suspend fun findByConfigJson(configJson: String): DotPresetEntity?

    @Query("SELECT configJson FROM saved_presets")
    suspend fun getAllConfigJsons(): List<String>

    @Query("DELETE FROM saved_presets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

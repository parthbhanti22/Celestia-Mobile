package com.example.physics.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SimulationPresetDao {
    @Query("SELECT * FROM simulation_presets ORDER BY timestamp DESC")
    fun getAllPresets(): Flow<List<SimulationPreset>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: SimulationPreset)

    @Query("DELETE FROM simulation_presets WHERE id = :id")
    suspend fun deletePresetById(id: Long)
}

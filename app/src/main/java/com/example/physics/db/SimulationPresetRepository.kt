package com.example.physics.db

import kotlinx.coroutines.flow.Flow

class SimulationPresetRepository(private val dao: SimulationPresetDao) {
    val allPresets: Flow<List<SimulationPreset>> = dao.getAllPresets()

    suspend fun insertPreset(preset: SimulationPreset) {
        dao.insertPreset(preset)
    }

    suspend fun deletePreset(id: Long) {
        dao.deletePresetById(id)
    }
}

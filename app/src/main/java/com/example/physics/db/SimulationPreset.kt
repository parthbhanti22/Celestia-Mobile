package com.example.physics.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "simulation_presets")
data class SimulationPreset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val timestamp: Long = System.currentTimeMillis(),
    val bodiesJson: String // Serialized list of bodies state
)

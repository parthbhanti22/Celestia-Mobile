package com.example.physics.db

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SerializedBody(
    val id: Long,
    val x: Double,
    val y: Double,
    val vx: Double,
    val vy: Double,
    val mass: Double,
    val isStatic: Boolean
)

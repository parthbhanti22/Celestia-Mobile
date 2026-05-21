package com.example.physics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.StarBlue
import com.example.ui.theme.StarCyan
import com.example.ui.theme.StarGold
import com.example.ui.theme.StarMagenta

data class Body(
    val id: Long,
    var x: Double,
    var y: Double,
    var vx: Double,
    var vy: Double,
    val mass: Double,
    val radius: Float,
    val color: Color,
    val name: String,
    val isStatic: Boolean = false,
    val trail: MutableList<Offset> = mutableListOf()
) {
    companion object {
        fun createPresetBody(
            id: Long,
            x: Double,
            y: Double,
            vx: Double,
            vy: Double,
            mass: Double,
            isStatic: Boolean = false
        ): Body {
            val (radius, color, name) = resolveBodyProperties(mass)
            return Body(
                id = id,
                x = x,
                y = y,
                vx = vx,
                vy = vy,
                mass = mass,
                radius = radius,
                color = color,
                name = name,
                isStatic = isStatic
            )
        }

        fun resolveBodyProperties(mass: Double): Triple<Float, Color, String> {
            return when {
                mass >= 50000.0 -> Triple(28f, Color.White, "Singularity 🕳️")
                mass >= 15000.0 -> Triple(22f, StarMagenta, "Neutron Star ⚛️")
                mass >= 5000.0 -> Triple(18f, StarGold, "Supergiant Sun ☀️")
                mass >= 1000.0 -> Triple(14f, StarBlue, "Dwarf Sun 🟡")
                mass >= 100.0 -> Triple(10f, StarCyan, "Gas Giant 🪐")
                mass >= 10.0 -> Triple(7f, Color(0xFF00AAFF), "Rocky Planet 🌍")
                else -> Triple(4f, Color(0xFF9E9E9E), "Asteroid ☄️")
            }
        }
    }
}

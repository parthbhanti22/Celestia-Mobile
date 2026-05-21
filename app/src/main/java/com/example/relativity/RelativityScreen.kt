package com.example.relativity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun RelativityScreen(
    modifier: Modifier = Modifier
) {
    // 1. Special Relativity - Kinematic dilation state: velocity v as a fraction of c (0.0c to 0.9999c)
    var velocityPercent by remember { mutableStateOf(0.70f) } // default v = 0.70c

    // 2. General Relativity - Gravitational dilation state: mass M (0 to 1000 solar masses) and r from singularity
    var blackHoleMass by remember { mutableStateOf(500f) } // in Solar Masses
    var radiusDistance by remember { mutableStateOf(4.5f) } // in Schwarzschild Radii (rs)

    // Clocks simulation time increments
    var observerTime by remember { mutableStateOf(0.0) }
    var travelerKinematicTime by remember { mutableStateOf(0.0) }
    var travelerGravitationalTime by remember { mutableStateOf(0.0) }

    // Math outputs
    val velocityRatio = velocityPercent.toDouble()
    // Lorentz contraction factor (gamma): gamma = 1 / sqrt(1 - v^2/c^2)
    val gammaFactor = remember(velocityRatio) {
        val denom = 1.0 - (velocityRatio * velocityRatio)
        if (denom > 1e-5) 1.0 / Math.sqrt(denom) else 999.0
    }

    // Schwarzschild radius check: rs = 2GM/c^2. Since we are normalizing,
    // let's say rs is proportional to mass: rs = M * 0.005 pixels or units.
    // Dilation factor eta = sqrt(1 - rs / r)
    // Here radiusDistance is already in units of rs (e.g. distance = factor * rs),
    // so rs / r = rs / (factor * rs) = 1 / factor!
    // Gravity dilation eta = sqrt(1 - 1 / factor)
    val gravityDilationFactor = remember(radiusDistance) {
        if (radiusDistance > 1.0f) {
            Math.sqrt(1.0 - (1.0 / radiusDistance.toDouble()))
        } else {
            0.0
        }
    }

    // Active tick clock updating simulations
    LaunchedEffect(velocityPercent, blackHoleMass, radiusDistance) {
        var prevTime = System.currentTimeMillis()
        while (true) {
            val now = System.currentTimeMillis()
            val dtSec = (now - prevTime) / 1000.0
            prevTime = now

            if (dtSec > 0.0) {
                // Observer clock increases at standard rate
                observerTime += dtSec

                // Special relativity: d t' = dt * sqrt(1 - v^2/c^2) = dt / gamma
                travelerKinematicTime += dtSec / gammaFactor

                // General relativity: d t' = dt * sqrt(1 - rs / r) = dt * gravityDilationFactor
                travelerGravitationalTime += dtSec * gravityDilationFactor
            }
            delay(16L) // dynamic animations tick at 60fps
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SpaceObsidian)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // SCREEN TITLE HUDS
        Column {
            Text(
                text = "Relativistic Dilation",
                color = StarBlue,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.SansSerif
            )
            Text(
                text = "Observe the divergence of the flow of Einsteinian spacetime",
                color = Color.Gray,
                fontSize = 12.sp
            )
        }

        // --- SECTION A: SPECIAL RELATIVITY (KINEMATIC LORENTZ) ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = GlassBgDark),
            border = BorderStroke(1.dp, GlassBorderSoft),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "I. Kinematic Time Dilation (Special)",
                    color = StarBlue,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "As physical velocity matches high fractions of the cosmic constant 'c', local coordinate time slows down.",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Clocks Visualizer row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    DualRelativisticClock(
                        title = "Observer Clock (t)",
                        timeSec = observerTime,
                        subText = "Stationary",
                        color = Color.White
                    )
                    DualRelativisticClock(
                        title = "Starship Clock (t')",
                        timeSec = travelerKinematicTime,
                        subText = String.format("γ = %.3f", gammaFactor),
                        color = StarCyan
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Lorentz Space contraction demonstration animation
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .background(Color(0xFF030307))
                        .border(1.dp, GlassBorderSoft, RoundedCornerShape(16.dp))
                ) {
                    val contractionPercent = 1.0 / gammaFactor
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val centerY = size.height / 2f
                        val gridLength = size.width
                        
                        // Draw warped coordinate space contraction lines
                        drawLine(
                            color = Color.DarkGray.copy(alpha = 0.5f),
                            start = Offset(0f, centerY),
                            end = Offset(gridLength, centerY),
                            strokeWidth = 2f
                        )

                        // Beautiful animated contracting/flying relativistic rocket hull representation
                        val rocketLengthBase = 120f
                        val contractedLength = (rocketLengthBase * contractionPercent).toFloat()
                        val animatedX = ((System.currentTimeMillis() / 20) % (size.width + 200f)) - 100f
                        
                        // Drawn rocket bounds contracting depending on speed
                        drawRoundRect(
                            brush = Brush.linearGradient(listOf(StarCyan, StarBlue)),
                            topLeft = Offset(animatedX, centerY - 12f),
                            size = Size(contractedLength, 24f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                        )
                        // Cabin glow
                        drawCircle(
                            color = Color.White,
                            radius = 4f,
                            center = Offset(animatedX + contractedLength - 16f, centerY)
                        )
                    }

                    Text(
                        text = String.format("Length Contracted: %.1f%%", contractionPercent * 100),
                        color = StarCyan,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Dynamic velocity slider controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = StarBlue, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = String.format("System Velocity: %.4fc", velocityPercent),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Slider(
                            value = velocityPercent,
                            onValueChange = { velocityPercent = it },
                            valueRange = 0.0f..0.999f,
                            colors = SliderDefaults.colors(
                                thumbColor = StarBlue,
                                activeTrackColor = StarBlue,
                                inactiveTrackColor = Color.DarkGray
                            ),
                            modifier = Modifier.testTag("velocity_slider")
                        )
                    }
                }

                // LaTeX Theory update readouts inside Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassBgLight, RoundedCornerShape(16.dp))
                        .border(1.dp, GlassBorderSoft, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "LORENTZ TRANSFORMS (LIVE RESULTS):",
                            color = Color.Gray,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format("Δt\' = Δt * √ (1 - v²/c²)"),
                            color = StarCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = String.format("Δt\' = %.2f s  |  Δt = %.2f s", travelerKinematicTime % 60.0, observerTime % 60.0),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // --- SECTION B: GENERAL RELATIVITY (GRAVITATIONAL SCHWARZSCHILD) ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = GlassBgDark),
            border = BorderStroke(1.dp, GlassBorderSoft),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "II. Gravitational Time Dilation (General)",
                    color = StarGold,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Mass curves geometry. Near high densities (like neutron stars or black holes), gravity itself slows down coordinate clocks.",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Clocks display
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    DualRelativisticClock(
                        title = "Weak Gravity (t)",
                        timeSec = observerTime,
                        subText = "Flat Spacetime",
                        color = Color.White
                    )
                    DualRelativisticClock(
                        title = "Near Event Horizon (t')",
                        timeSec = travelerGravitationalTime,
                        subText = String.format("η = %.3f", gravityDilationFactor),
                        color = StarGold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Spacetime Grid Warping custom animation
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .background(Color(0xFF030307))
                        .border(1.dp, GlassBorderSoft, RoundedCornerShape(16.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height
                        val cx = width / 2f
                        val cy = height / 2f

                        // Draw warped grid lines to represent General Relativity Einstein field curvatures
                        val gridSpace = 15f
                        val rows = (height / gridSpace).toInt()
                        val cols = (width / gridSpace).toInt()

                        // Calculate visual warping factor near singularity center
                        val warpAmplitude = blackHoleMass / 3f // scales gravity warping visuals

                        for (r in 0..rows) {
                            val yVal = r * gridSpace
                            val path = androidx.compose.ui.graphics.Path()
                            path.moveTo(0f, yVal)
                            
                            for (c in 0..cols) {
                                val xVal = c * gridSpace
                                val dx = xVal - cx
                                val dy = yVal - cy
                                val dist = Math.sqrt((dx * dx + dy * dy).toDouble()) + 10.0
                                val warp = warpAmplitude * (1.0 / (dist / 40.0 + 1.0))
                                val angle = Math.atan2(dy.toDouble(), dx.toDouble())
                                
                                val warpedX = xVal - (warp * Math.cos(angle)).toFloat()
                                val warpedY = yVal - (warp * Math.sin(angle)).toFloat()
                                path.lineTo(warpedX, warpedY)
                            }
                            drawPath(
                                path = path,
                                color = Color.DarkGray.copy(alpha = 0.25f),
                                style = Stroke(width = 1f)
                            )
                        }

                        // Central gravitational singularity rendering
                        drawCircle(
                            color = Color.Black,
                            radius = (blackHoleMass / 15f).coerceAtLeast(10f).coerceAtMost(35f),
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = StarGold.copy(alpha = 0.6f),
                            radius = (blackHoleMass / 15f + 4f).coerceAtLeast(14f).coerceAtMost(39f),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2f)
                        )

                        // Traveler orb circling the warped coordinates
                        val orbSec = System.currentTimeMillis() / 1500.0
                        val orbitRadiusPixels = radiusDistance * 10f + 35f
                        val ox = cx + orbitRadiusPixels * Math.cos(orbSec).toFloat()
                        val oy = cy + orbitRadiusPixels * Math.sin(orbSec).toFloat()
                        drawCircle(
                            color = StarGold,
                            radius = 4f,
                            center = Offset(ox, oy)
                        )
                    }
                    Text(
                        text = "Singularity Mass Curve",
                        color = StarGold,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Adjustment sliders for mass (M) and distance (r)
                Text(
                    text = String.format("Event Horizon Proximity (Distance): r = %.1frs", radiusDistance),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
                Slider(
                    value = radiusDistance,
                    onValueChange = { radiusDistance = it.coerceAtLeast(1.1f) }, // Cannot cross actual rs singularity horizon
                    valueRange = 1.1f..10.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = StarGold,
                        activeTrackColor = StarGold,
                        inactiveTrackColor = Color.DarkGray
                    ),
                    modifier = Modifier.testTag("distance_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = String.format("Black Hole Mass: %d M☉", blackHoleMass.toInt()),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Slider(
                        value = blackHoleMass,
                        onValueChange = { blackHoleMass = it },
                        valueRange = 50f..1200f,
                        colors = SliderDefaults.colors(
                            thumbColor = StarMagenta,
                            activeTrackColor = StarMagenta,
                            inactiveTrackColor = Color.DarkGray
                        ),
                        modifier = Modifier
                            .width(160.dp)
                            .testTag("mass_slider")
                    )
                }

                // Schwarzschild Metric summary container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlassBgLight, RoundedCornerShape(16.dp))
                        .border(1.dp, GlassBorderSoft, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "SCHWARZSCHILD EQUATIVE STATE DILATION:",
                            color = Color.Gray,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "t\' = t * √(1 - rs/r)",
                            color = StarGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = String.format("Dilated speed: %.1f%% of normal tick rate", gravityDilationFactor * 100),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DualRelativisticClock(
    title: String,
    timeSec: Double,
    subText: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(130.dp)
    ) {
        Text(title, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        
        Spacer(modifier = Modifier.height(4.dp))

        // Vector Clock Face Drawing
        Box(
            modifier = Modifier
                .size(76.dp)
                .background(GlassBgLight, RoundedCornerShape(38.dp))
                .border(1.5.dp, color.copy(alpha = 0.35f), RoundedCornerShape(38.dp))
                .padding(4.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radius = size.width / 2f

                // Draw minute mark hashes
                for (angleDeg in 0 until 360 step 30) {
                    val rad = Math.toRadians(angleDeg.toDouble())
                    val startX = cx + (radius - 5f) * Math.cos(rad).toFloat()
                    val startY = cy + (radius - 5f) * Math.sin(rad).toFloat()
                    val endX = cx + radius * Math.cos(rad).toFloat()
                    val endY = cy + radius * Math.sin(rad).toFloat()
                    drawLine(color = color.copy(alpha = 0.4f), start = Offset(startX, startY), end = Offset(endX, endY), strokeWidth = 1.dp.toPx())
                }

                // Rotating Dial hand representing simulated passing seconds
                val pointerRatio = timeSec % 60.0
                val pointerAngleDeg = (pointerRatio / 60.0) * 360.0 - 90.0
                val pointerAngleRad = Math.toRadians(pointerAngleDeg)
                val handLen = radius - 8f
                
                drawLine(
                    color = color,
                    start = Offset(cx, cy),
                    end = Offset(
                        cx + handLen * Math.cos(pointerAngleRad).toFloat(),
                        cy + handLen * Math.sin(pointerAngleRad).toFloat()
                    ),
                    strokeWidth = 2.dp.toPx()
                )

                // Central node pin
                drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(cx, cy))
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = String.format("%02d:%02d.%02d", (timeSec / 60).toInt() % 60, timeSec.toInt() % 60, ((timeSec - timeSec.toInt()) * 100).toInt()),
            color = Color.White,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp
        )
        Text(
            text = subText,
            color = Color.Gray,
            fontSize = 10.sp
        )
    }
}

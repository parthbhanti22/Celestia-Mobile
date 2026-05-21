package com.example.physics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.api.ApiBody
import kotlinx.coroutines.delay

enum class SandboxTool { ZOOM_PAN, SPAWN }

@Composable
fun GravitySandboxScreen(
    viewModel: SandboxViewModel,
    modifier: Modifier = Modifier
) {
    val bodies by viewModel.bodies.collectAsState()
    val isPaused by viewModel.isPaused.collectAsState()
    val timeScale by viewModel.timeScale.collectAsState()
    val selectedBodyId by viewModel.selectedBodyId.collectAsState()
    val gConstant by viewModel.gConstant.collectAsState()
    val spawnPreviewStart by viewModel.spawnPreviewStart.collectAsState()
    val spawnPreviewCurrent by viewModel.spawnPreviewCurrent.collectAsState()
    val spawnMassSelected by viewModel.spawnMassSelected.collectAsState()

    var showPresetMenu by remember { mutableStateOf(false) }
    var measuredWidth by remember { mutableStateOf(0f) }
    var measuredHeight by remember { mutableStateOf(0f) }

    // Navigation and tool states
    var scale by remember { mutableStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var currentTool by remember { mutableStateOf(SandboxTool.SPAWN) }

    // Dialog & overlay controls
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var showLiveBodiesDialog by remember { mutableStateOf(false) }

    val userPresets by viewModel.userPresets.collectAsState()
    val realBodies by viewModel.realCelestialBodies.collectAsState()
    val isFetchingApi by viewModel.isFetchingData.collectAsState()

    val resetCamera = {
        scale = 1.0f
        panOffset = Offset.Zero
    }

    // Auto-align preset solar system centered when measured the first time
    LaunchedEffect(measuredWidth, measuredHeight) {
        if (measuredWidth > 0 && measuredHeight > 0 && bodies.isEmpty()) {
            viewModel.loadSolarSystemPreset(measuredWidth / 2f, measuredHeight / 2f)
        }
    }

    // High performance frame ticking logic at 60FPS using a LaunchedEffect-Coroutine loop
    LaunchedEffect(isPaused) {
        var lastTime = System.currentTimeMillis()
        while (true) {
            val now = System.currentTimeMillis()
            val elapsed = now - lastTime
            lastTime = now
            if (!isPaused && elapsed > 0) {
                val simulatedElapsed = elapsed.coerceAtMost(33L)
                viewModel.runPhysicsStep(simulatedElapsed.toFloat())
            }
            delay(16L) // target 60fps redrawing speed
        }
    }

    val selectedBody = remember(bodies, selectedBodyId) {
        bodies.find { it.id == selectedBodyId }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SpaceObsidian)
            .onGloballyPositioned { layoutCoordinates ->
                measuredWidth = layoutCoordinates.size.width.toFloat()
                measuredHeight = layoutCoordinates.size.height.toFloat()
            }
    ) {
        // Core Physics Draw Canvas Custom View
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("gravity_sandbox_canvas")
                .pointerInput(currentTool, scale, panOffset) {
                    if (currentTool == SandboxTool.ZOOM_PAN) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(0.12f, 10.0f)
                            panOffset += pan
                        }
                    }
                }
                .pointerInput(currentTool, scale, panOffset, bodies) {
                    if (currentTool == SandboxTool.SPAWN) {
                        detectTapGestures(
                            onTap = { tapOffset ->
                                val viewCenter = Offset(size.width / 2f, size.height / 2f)
                                val simTapX = (tapOffset.x - panOffset.x - viewCenter.x) / scale + viewCenter.x
                                val simTapY = (tapOffset.y - panOffset.y - viewCenter.y) / scale + viewCenter.y

                                var bodyHit: Body? = null
                                for (body in bodies) {
                                    val dx = body.x - simTapX
                                    val dy = body.y - simTapY
                                    val dist = Math.sqrt(dx * dx + dy * dy)
                                    val hitRadiusThreshold = (body.radius + 24.dp.toPx() / scale)
                                    if (dist <= hitRadiusThreshold) {
                                        bodyHit = body
                                        break
                                    }
                                }
                                viewModel.selectBody(bodyHit?.id)
                            }
                        )
                    }
                }
                .pointerInput(currentTool, spawnMassSelected, scale, panOffset) {
                    if (currentTool == SandboxTool.SPAWN) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { startOffset ->
                                viewModel.spawnPreviewStart.value = startOffset
                                viewModel.spawnPreviewCurrent.value = startOffset
                            },
                            onDragEnd = {
                                val start = viewModel.spawnPreviewStart.value
                                val current = viewModel.spawnPreviewCurrent.value
                                if (start != null && current != null) {
                                    val viewCenter = Offset(size.width / 2f, size.height / 2f)
                                    val simStartX = (start.x - panOffset.x - viewCenter.x) / scale + viewCenter.x
                                    val simStartY = (start.y - panOffset.y - viewCenter.y) / scale + viewCenter.y
                                    val simCurrentX = (current.x - panOffset.x - viewCenter.x) / scale + viewCenter.x
                                    val simCurrentY = (current.y - panOffset.y - viewCenter.y) / scale + viewCenter.y

                                    val vx = (simCurrentX - simStartX) / 3.0
                                    val vy = (simCurrentY - simStartY) / 3.0
                                    viewModel.spawnBody(
                                        x = simStartX.toDouble(),
                                        y = simStartY.toDouble(),
                                        vx = vx,
                                        vy = vy,
                                        mass = spawnMassSelected
                                    )
                                }
                                viewModel.spawnPreviewStart.value = null
                                viewModel.spawnPreviewCurrent.value = null
                            },
                            onDragCancel = {
                                viewModel.spawnPreviewStart.value = null
                                viewModel.spawnPreviewCurrent.value = null
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val cur = viewModel.spawnPreviewCurrent.value
                                if (cur != null) {
                                    viewModel.spawnPreviewCurrent.value = cur + dragAmount
                                }
                            }
                        )
                    }
                }
        ) {
            val viewCenter = Offset(size.width / 2f, size.height / 2f)

            withTransform({
                translate(panOffset.x, panOffset.y)
                scale(scale, scale, pivot = viewCenter)
            }) {
                // 0. Draw Starry Grid (Sophisticated dynamic background stars)
                val gridStep = 45.dp.toPx()
                if (gridStep > 0f) {
                    var x = -size.width
                    while (x < size.width * 2) {
                        var y = -size.height
                        while (y < size.height * 2) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.12f),
                                radius = 1.dp.toPx(),
                                center = Offset(x, y)
                            )
                            y += gridStep
                        }
                        x += gridStep
                    }
                }

                // 1. Draw Orbits / Trails (thin glowing neon lines)
                for (body in bodies) {
                    if (body.trail.size > 1) {
                        val path = Path().apply {
                            val first = body.trail.first()
                            moveTo(first.x, first.y)
                            for (i in 1 until body.trail.size) {
                                val p = body.trail[i]
                                lineTo(p.x, p.y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = body.color.copy(alpha = 0.45f),
                            style = Stroke(width = (2.dp / scale).coerceAtLeast(1.dp).toPx())
                        )
                    }
                }

                // 2. Draw Celestial Bodies
                for (body in bodies) {
                    if (body.mass >= 5000.0) {
                        drawCircle(
                            color = body.color.copy(alpha = 0.08f),
                            radius = (body.radius * 3.2f).dp.toPx(),
                            center = Offset(body.x.toFloat(), body.y.toFloat())
                        )
                        drawCircle(
                            color = body.color.copy(alpha = 0.16f),
                            radius = (body.radius * 1.8f).dp.toPx(),
                            center = Offset(body.x.toFloat(), body.y.toFloat())
                        )
                    }

                    drawCircle(
                        color = body.color,
                        radius = body.radius.dp.toPx(),
                        center = Offset(body.x.toFloat(), body.y.toFloat())
                    )

                    if (body.mass >= 5000.0) {
                        drawCircle(
                            color = body.color,
                            radius = (body.radius + 6f).dp.toPx(),
                            center = Offset(body.x.toFloat(), body.y.toFloat()),
                            style = Stroke(width = (1.3.dp / scale).coerceAtLeast(0.8.dp).toPx(), miter = 4f)
                        )
                    }
                    if (body.id == selectedBodyId) {
                        drawCircle(
                            color = Color.White,
                            radius = (body.radius + 5f).dp.toPx(),
                            center = Offset(body.x.toFloat(), body.y.toFloat()),
                            style = Stroke(width = (2.2.dp / scale).coerceAtLeast(1.2.dp).toPx())
                        )
                    }
                }

                // 3. Draw Active Vector Line preview while spawning
                val start = spawnPreviewStart
                val current = spawnPreviewCurrent
                if (start != null && current != null) {
                    val simStartX = (start.x - panOffset.x - viewCenter.x) / scale + viewCenter.x
                    val simStartY = (start.y - panOffset.y - viewCenter.y) / scale + viewCenter.y
                    val simCurrentX = (current.x - panOffset.x - viewCenter.x) / scale + viewCenter.x
                    val simCurrentY = (current.y - panOffset.y - viewCenter.y) / scale + viewCenter.y

                    val (tempRadius, tempColor, _) = Body.resolveBodyProperties(spawnMassSelected)
                    drawCircle(
                        color = tempColor.copy(alpha = 0.5f),
                        radius = tempRadius.dp.toPx(),
                        center = Offset(simStartX, simStartY)
                    )
                    drawVectorArrow(Offset(simStartX, simStartY), Offset(simCurrentX, simCurrentY), StarCyan)
                }
            }
        }

        // --- GLASS TRANSLUCENT HUD PANEL ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header Action Buttons Overlay
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GlassBgDark, RoundedCornerShape(24.dp))
                    .border(androidx.compose.foundation.BorderStroke(1.dp, GlassBorderSoft), RoundedCornerShape(24.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.togglePause() },
                        modifier = Modifier.testTag("hud_pause_btn")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = "Pause",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = { viewModel.clearScreen() },
                        modifier = Modifier.testTag("hud_clear_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = "Clear",
                            tint = Color.White
                        )
                    }

                    // Preset Menu Button
                    Box {
                        Button(
                            onClick = { showPresetMenu = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Presets", color = StarBlue, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = StarBlue)
                        }
                        DropdownMenu(
                            expanded = showPresetMenu,
                            onDismissRequest = { showPresetMenu = false },
                            modifier = Modifier
                                .background(GlassBgDark)
                                .border(androidx.compose.foundation.BorderStroke(1.dp, GlassBorderMedium), RoundedCornerShape(12.dp))
                        ) {
                            DropdownMenuItem(
                                text = { Text("Solar System", color = Color.White) },
                                onClick = {
                                    viewModel.loadSolarSystemPreset(measuredWidth / 2f, measuredHeight / 2f)
                                    resetCamera()
                                    showPresetMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Binary Star Choreography", color = Color.White) },
                                onClick = {
                                    viewModel.loadBinaryStarPreset(measuredWidth / 2f, measuredHeight / 2f)
                                    resetCamera()
                                    showPresetMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Figure-Eight Three-Body Solution", color = Color.White) },
                                onClick = {
                                    viewModel.loadThreeBodyFigureEight(measuredWidth / 2f, measuredHeight / 2f)
                                    resetCamera()
                                    showPresetMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Lagrangian Resonant", color = Color.White) },
                                onClick = {
                                    viewModel.loadLagrangePreset(measuredWidth / 2f, measuredHeight / 2f)
                                    resetCamera()
                                    showPresetMenu = false
                                }
                            )

                            // Render user custom presets securely from DB
                            if (userPresets.isNotEmpty()) {
                                HorizontalDivider(color = GlassBorderSoft, modifier = Modifier.padding(vertical = 4.dp))
                                DropdownMenuItem(
                                    text = { Text("YOUR PRESETS", color = StarCyan, fontWeight = FontWeight.Bold, fontSize = 10.sp) },
                                    onClick = {},
                                    enabled = false
                                )
                                userPresets.forEach { preset ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(preset.name, color = Color.White, fontSize = 13.sp)
                                                IconButton(
                                                    onClick = { viewModel.deleteCustomPreset(preset.id) },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Delete Preset",
                                                        tint = Color.Red.copy(alpha = 0.8f),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            viewModel.loadCustomPreset(preset)
                                            resetCamera()
                                            showPresetMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Time compression controls
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Time:", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.padding(end = 4.dp))
                    listOf(0.2f, 1.0f, 3.0f).forEach { scaleVal ->
                        val active = timeScale == scaleVal
                        TextButton(
                            onClick = { viewModel.setTimeScale(scaleVal) },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Text(
                                text = "${scaleVal.toInt()}x",
                                color = if (active) StarGold else Color.Gray,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // TOOL SELECTOR & HELPERS CAPUSE ROW
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GlassBgDark, RoundedCornerShape(20.dp))
                    .border(androidx.compose.foundation.BorderStroke(1.dp, GlassBorderSoft), RoundedCornerShape(20.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Interactive tool toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = { currentTool = SandboxTool.SPAWN },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentTool == SandboxTool.SPAWN) StarCyan.copy(alpha = 0.25f) else Color.Transparent
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.AddCircle, contentDescription = "Spawn", tint = if (currentTool == SandboxTool.SPAWN) StarCyan else Color.Gray, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Spawn", color = if (currentTool == SandboxTool.SPAWN) Color.White else Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { currentTool = SandboxTool.ZOOM_PAN },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentTool == SandboxTool.ZOOM_PAN) StarCyan.copy(alpha = 0.25f) else Color.Transparent
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Icon(Icons.Default.PanTool, contentDescription = "Cam", tint = if (currentTool == SandboxTool.ZOOM_PAN) StarCyan else Color.Gray, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Explore", color = if (currentTool == SandboxTool.ZOOM_PAN) Color.White else Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Dynamic actions: Save setup, reset camera, fetch JPL API planetary coordinates
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { showLiveBodiesDialog = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Public, contentDescription = "Real Astronomical Bodies", tint = StarCyan, modifier = Modifier.size(18.dp))
                    }

                    IconButton(
                        onClick = { showSavePresetDialog = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = "Save Preset", tint = StarGold, modifier = Modifier.size(18.dp))
                    }

                    if (scale != 1.0f || panOffset != Offset.Zero) {
                        IconButton(
                            onClick = { resetCamera() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.FilterCenterFocus, contentDescription = "Center", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Subtitle contextual hints
            Text(
                text = when(currentTool) {
                    SandboxTool.SPAWN -> "Spawn mode active: Long-press and drag vector to launch. Tap to select."
                    SandboxTool.ZOOM_PAN -> "Explore mode active: Single-finger drag pans; pinch multi-touch zooms. (Zoom: ${String.format("%.1fx", scale)})"
                },
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 10.sp,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        // --- RIGHT QUICK SPAWN SELECTION HUD ---
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp)
                .background(GlassBgDark, RoundedCornerShape(24.dp))
                .border(androidx.compose.foundation.BorderStroke(1.dp, GlassBorderSoft), RoundedCornerShape(24.dp))
                .padding(horizontal = 10.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("MASS", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)

            listOf(
                Triple(0.5, "Asteroid", Color(0xFF9E9E9E)),
                Triple(15.0, "Rocky", Color(0xFF00AAFF)),
                Triple(250.0, "Giant", StarCyan),
                Triple(10000.0, "Sun", StarGold),
                Triple(75000.0, "BlackHole", StarMagenta)
            ).forEach { (mass, label, color) ->
                val isSelected = spawnMassSelected == mass
                IconButton(
                    onClick = { viewModel.changeSpawnMass(mass) },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) color.copy(alpha = 0.28f) else Color.Transparent)
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) color else GlassBorderSoft.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp)
                        )
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = when(mass) {
                                0.5 -> Icons.Default.Adjust
                                15.0 -> Icons.Default.Public
                                250.0 -> Icons.Default.RadioButtonChecked
                                10000.0 -> Icons.Default.WbSunny
                                else -> Icons.Default.Cyclone
                            },
                            contentDescription = label,
                            tint = color,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = label,
                            color = if (isSelected) Color.White else Color.Gray,
                            fontSize = 8.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        // --- BOTTOM TELEMETRY SCREEN (MINIMAL HUD) ---
        AnimatedVisibility(
            visible = selectedBody != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            selectedBody?.let { body ->
                Column(
                    modifier = Modifier
                        .background(GlassBgDark, RoundedCornerShape(24.dp))
                        .border(androidx.compose.foundation.BorderStroke(1.dp, GlassBorderMedium), RoundedCornerShape(24.dp))
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = body.name,
                            color = body.color,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        IconButton(
                            onClick = { viewModel.selectBody(null) },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.Gray)
                        }
                    }

                    HorizontalDivider(color = GlassBorderSoft, thickness = 1.dp, modifier = Modifier.padding(vertical = 10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            TelemetryRow("Mass Units", String.format("%.2f M⊕", body.mass))
                            TelemetryRow("Coordinates", String.format("X: %.1f, Y: %.1f", body.x, body.y))
                        }
                        Column {
                            val velocityTotal = Math.sqrt(body.vx * body.vx + body.vy * body.vy)
                            TelemetryRow("Orbital Vel", String.format("%.1f km/s", velocityTotal))
                            TelemetryRow("Vectors", String.format("vx: %.1f, vy: %.1f", body.vx, body.vy))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = if (body.isStatic) "Fixed Anchor Star" else "Dynamic Keplerian Body",
                            color = if (body.isStatic) StarGold else StarBlue,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // Floating Physics Adjustment Slider
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 20.dp)
                .background(GlassBgDark, RoundedCornerShape(20.dp))
                .border(androidx.compose.foundation.BorderStroke(1.dp, GlassBorderSoft), RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("G:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = gConstant.toFloat(),
                    onValueChange = { viewModel.setGConstant(it.toDouble()) },
                    valueRange = 0.1f..10.0f,
                    modifier = Modifier.width(100.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = StarCyan,
                        activeTrackColor = StarCyan.copy(alpha = 0.7f),
                        inactiveTrackColor = Color.Gray
                    )
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(String.format("%.1f", gConstant), color = StarCyan, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
            }
        }
    }

    // Dialog 1: Save User Preset Dialog
    if (showSavePresetDialog) {
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text("Save Current Simulation", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Provide a descriptive name to persist this gravity state:", color = Color.LightGray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it },
                        placeholder = { Text("e.g. Elegant Triple Waltz", color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth().testTag("preset_name_input"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = StarCyan,
                            unfocusedBorderColor = GlassBorderSoft
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (presetNameInput.isNotBlank()) {
                            viewModel.saveCurrentSimulation(presetNameInput.trim())
                            presetNameInput = ""
                            showSavePresetDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StarCyan)
                ) {
                    Text("Save Preset", color = SpaceObsidian, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) {
                    Text("Cancel", color = Color.LightGray)
                }
            },
            containerColor = Color(0xFF101018),
            shape = RoundedCornerShape(24.dp)
        )
    }

    // Dialog 2: Live Solar System Bodies Spawner (Fetched Real-time)
    if (showLiveBodiesDialog) {
        AlertDialog(
            onDismissRequest = { showLiveBodiesDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Public, contentDescription = null, tint = StarCyan, modifier = Modifier.padding(end = 8.dp))
                    Text("Live Solar System Bodies", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
            },
            text = {
                Box(modifier = Modifier.height(320.dp).fillMaxWidth()) {
                    if (isFetchingApi && realBodies.isEmpty()) {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = StarCyan)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Querying JPL Systems...", color = Color.Gray, fontSize = 12.sp)
                        }
                    } else if (realBodies.isEmpty()) {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No real ephemeris datasets found.", color = Color.Gray, fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.fetchRealAstronomicalData() },
                                colors = ButtonDefaults.buttonColors(containerColor = StarCyan)
                            ) {
                                Text("Retry Fetch", color = SpaceObsidian)
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(realBodies.size) { index ->
                                val apiBody = realBodies[index]
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = GlassBgLight),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderSoft),
                                    onClick = {
                                        viewModel.spawnRealCalculatedBody(apiBody, measuredWidth / 2f, measuredHeight / 2f)
                                        showLiveBodiesDialog = false
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(apiBody.englishName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            Text(
                                                text = String.format("Radius: %,.0f km | Gravity: %.1f m/s²", apiBody.meanRadius ?: 0.0, apiBody.gravity ?: 0.0),
                                                color = Color.LightGray,
                                                fontSize = 11.sp
                                            )
                                            apiBody.mass?.let { m ->
                                                Text(
                                                    text = String.format("Mass: %.2f × 10^%d kg", m.massValue, m.massExponent),
                                                    color = StarGold,
                                                    fontSize = 10.sp,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }
                                        }
                                        Icon(Icons.Default.Add, contentDescription = "Spawn", tint = StarCyan)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showLiveBodiesDialog = false }) {
                    Text("Close", color = Color.LightGray)
                }
            },
            containerColor = Color(0xFF101018),
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
fun TelemetryRow(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(text = "$label: ", color = Color.Gray, fontSize = 12.sp)
        Text(text = value, color = Color.White, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
    }
}

private fun DrawScope.drawVectorArrow(start: Offset, end: Offset, color: Color) {
    if (start == end) return
    drawLine(color = color, start = start, end = end, strokeWidth = 2.dp.toPx())
    val angle = Math.atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
    val arrowLen = 14.dp.toPx()
    val arrowAngle = Math.toRadians(25.0)

    val x1 = end.x - arrowLen * Math.cos(angle - arrowAngle).toFloat()
    val y1 = end.y - arrowLen * Math.sin(angle - arrowAngle).toFloat()
    val x2 = end.x - arrowLen * Math.cos(angle + arrowAngle).toFloat()
    val y2 = end.y - arrowLen * Math.sin(angle + arrowAngle).toFloat()

    drawLine(color = color, start = end, end = Offset(x1, y1), strokeWidth = 2.dp.toPx())
    drawLine(color = color, start = end, end = Offset(x2, y2), strokeWidth = 2.dp.toPx())
}

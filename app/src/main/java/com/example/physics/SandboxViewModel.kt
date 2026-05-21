package com.example.physics

import android.app.Application
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.physics.db.SimulationPreset
import com.example.physics.db.AppDatabase
import com.example.physics.db.SerializedBody
import com.example.physics.db.SimulationPresetRepository
import com.example.api.AstronomyApi
import com.example.api.ApiBody
import com.squareup.moshi.Moshi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SandboxViewModel(application: Application) : AndroidViewModel(application) {
    private val _bodies = MutableStateFlow<List<Body>>(emptyList())
    val bodies: StateFlow<List<Body>> = _bodies.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _timeScale = MutableStateFlow(1.0f)
    val timeScale: StateFlow<Float> = _timeScale.asStateFlow()

    private val _selectedBodyId = MutableStateFlow<Long?>(null)
    val selectedBodyId: StateFlow<Long?> = _selectedBodyId.asStateFlow()

    private val _gConstant = MutableStateFlow(1.5)
    val gConstant: StateFlow<Double> = _gConstant.asStateFlow()

    private var nextBodyId = 1L

    // For keeping track of user drags to set velocity vector
    val spawnPreviewStart = MutableStateFlow<Offset?>(null)
    val spawnPreviewCurrent = MutableStateFlow<Offset?>(null)
    val spawnMassSelected = MutableStateFlow(120.0) // default planetary size mass

    // Real-world astronomical REST data flows
    private val _realCelestialBodies = MutableStateFlow<List<ApiBody>>(emptyList())
    val realCelestialBodies: StateFlow<List<ApiBody>> = _realCelestialBodies.asStateFlow()

    private val _isFetchingData = MutableStateFlow(false)
    val isFetchingData: StateFlow<Boolean> = _isFetchingData.asStateFlow()

    // Room persistence layers
    private val database = AppDatabase.getDatabase(application)
    private val repository = SimulationPresetRepository(database.simulationPresetDao())
    val userPresets = repository.allPresets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val moshi = Moshi.Builder().build()
    private val bodyAdapter = moshi.adapter<List<SerializedBody>>(
        com.squareup.moshi.Types.newParameterizedType(List::class.java, SerializedBody::class.java)
    )

    init {
        // Load default Orbit stable solar system
        loadSolarSystemPreset(500f, 800f) // Fallback default screen coordinates estimate
        // Proactively prepare live planetary databases
        fetchRealAstronomicalData()
    }

    fun fetchRealAstronomicalData() {
        viewModelScope.launch {
            _isFetchingData.value = true
            try {
                val response = AstronomyApi.service.getBodies()
                val sorted = response.bodies
                    .filter { it.isPlanet == true || it.englishName in listOf("Moon", "Sun") }
                    .sortedByDescending { it.mass?.massValue ?: 0.0 }
                _realCelestialBodies.value = sorted
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isFetchingData.value = false
            }
        }
    }

    fun spawnRealCalculatedBody(apiBody: ApiBody, cx: Float, cy: Float) {
        val massFactor = when {
            apiBody.englishName.equals("Sun", ignoreCase = true) -> 10000.0
            apiBody.isPlanet == true && (apiBody.semimajorAxis ?: 0.0) > 3.0 * 10.0 -> 250.0 // Gas giant
            apiBody.isPlanet == true -> 15.0 // Rocky
            else -> 0.5 // Asteroid / small body
        }

        val scaledRadius = 80.0 + (apiBody.semimajorAxis ?: 100000000.0) / 3000000.0
        val gConstantValue = _gConstant.value
        val vSpeed = Math.sqrt((gConstantValue * 10000.0) / scaledRadius)

        val angle = Math.random() * 2 * Math.PI
        val x = cx + scaledRadius * Math.cos(angle)
        val y = cy + scaledRadius * Math.sin(angle)
        
        val vx = -vSpeed * Math.sin(angle)
        val vy = vSpeed * Math.cos(angle)

        viewModelScope.launch {
            val list = _bodies.value.toMutableList()
            val nextId = nextBodyId++
            val (radius, color, _) = Body.resolveBodyProperties(massFactor)
            val newBody = Body(
                id = nextId,
                x = x,
                y = y,
                vx = vx,
                vy = vy,
                mass = massFactor,
                radius = radius,
                color = color,
                name = apiBody.englishName,
                isStatic = apiBody.englishName.equals("Sun", ignoreCase = true)
            )
            list.add(newBody)
            _bodies.value = list
            _selectedBodyId.value = nextId
        }
    }

    fun saveCurrentSimulation(presetName: String) {
        viewModelScope.launch {
            val currentBodies = _bodies.value
            val serializedList = currentBodies.map {
                SerializedBody(
                    id = it.id,
                    x = it.x,
                    y = it.y,
                    vx = it.vx,
                    vy = it.vy,
                    mass = it.mass,
                    isStatic = it.isStatic
                )
            }
            val json = bodyAdapter.toJson(serializedList) ?: "[]"
            val newPreset = SimulationPreset(
                name = presetName,
                bodiesJson = json
            )
            repository.insertPreset(newPreset)
        }
    }

    fun loadCustomPreset(preset: SimulationPreset) {
        viewModelScope.launch {
            try {
                val list = bodyAdapter.fromJson(preset.bodiesJson) ?: return@launch
                _selectedBodyId.value = null
                nextBodyId = (list.maxOfOrNull { it.id } ?: 0L) + 1L
                val loadedBodies = list.map {
                    val (radius, color, name) = Body.resolveBodyProperties(it.mass)
                    Body(
                        id = it.id,
                        x = it.x,
                        y = it.y,
                        vx = it.vx,
                        vy = it.vy,
                        mass = it.mass,
                        radius = radius,
                        color = color,
                        name = name,
                        isStatic = it.isStatic
                    )
                }
                _bodies.value = loadedBodies
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun deleteCustomPreset(presetId: Long) {
        viewModelScope.launch {
            repository.deletePreset(presetId)
        }
    }

    fun togglePause() {
        _isPaused.value = !_isPaused.value
    }

    fun setTimeScale(scale: Float) {
        _timeScale.value = scale
    }

    fun setGConstant(value: Double) {
        _gConstant.value = value
    }

    fun selectBody(id: Long?) {
        _selectedBodyId.value = id
    }

    fun clearScreen() {
        _bodies.value = emptyList()
        _selectedBodyId.value = null
    }

    fun changeSpawnMass(mass: Double) {
        spawnMassSelected.value = mass
    }

    fun spawnBody(x: Double, y: Double, vx: Double, vy: Double, mass: Double, isStatic: Boolean = false) {
        viewModelScope.launch {
            val list = _bodies.value.toMutableList()
            val newBody = Body.createPresetBody(
                id = nextBodyId++,
                x = x,
                y = y,
                vx = vx,
                vy = vy,
                mass = mass,
                isStatic = isStatic
            )
            list.add(newBody)
            _bodies.value = list
            _selectedBodyId.value = newBody.id // auto-select newly spawned body
        }
    }

    // Run custom physics tick step
    fun runPhysicsStep(dtMills: Float) {
        if (_isPaused.value) return
        
        val currentG = _gConstant.value
        val scale = _timeScale.value
        val dt = (dtMills / 1000.0) * scale // base scale dt around frame rate
        
        val list = _bodies.value.map { it.copy(trail = it.trail.toMutableList()) }.toMutableList()
        val n = list.size
        if (n == 0) return

        val ax = DoubleArray(n)
        val ay = DoubleArray(n)
        val softeningSq = 225.0 // Softens singularity attraction within 15px

        // Determine gravitational accelerations using Newton's Law
        for (i in 0 until n) {
            val b1 = list[i]
            if (b1.isStatic) continue
            for (j in 0 until n) {
                if (i == j) continue
                val b2 = list[j]
                val dx = b2.x - b1.x
                val dy = b2.y - b1.y
                val distSq = dx * dx + dy * dy
                val dist = Math.sqrt(distSq)
                
                // Newtonian Attraction Vector calculation
                if (distSq > 10.0) {
                    val forceMag = (currentG * b2.mass) / (distSq + softeningSq)
                    val accel = forceMag / (dist + 0.1)
                    ax[i] += accel * dx
                    ay[i] += accel * dy
                }
            }
        }

        // Apply physical integration (Leapfrog / Symplectic Euler approximation)
        for (i in 0 until n) {
            val b = list[i]
            if (b.isStatic) continue
            b.vx += ax[i] * dt
            b.vy += ay[i] * dt
            b.x += b.vx * dt
            b.y += b.vy * dt

            // Record trail
            b.trail.add(Offset(b.x.toFloat(), b.y.toFloat()))
            if (b.trail.size > 80) {
                b.trail.removeAt(0)
            }
        }

        // Inelastic collision handling - bodies merging on contact
        val merged = BooleanArray(n) { false }
        for (i in 0 until n) {
            if (merged[i]) continue
            val b1 = list[i]
            for (j in i + 1 until n) {
                if (merged[j]) continue
                val b2 = list[j]
                val dx = b2.x - b1.x
                val dy = b2.y - b1.y
                val dist = Math.sqrt(dx * dx + dy * dy)
                val collisionThreshold = (b1.radius + b2.radius) * 0.95f // overlapping slightly counts as contact
                
                if (dist < collisionThreshold) {
                    // Momentum-conserving merge
                    val totalMass = b1.mass + b2.mass
                    val newX = (b1.x * b1.mass + b2.x * b2.mass) / totalMass
                    val newY = (b1.y * b1.mass + b2.y * b2.mass) / totalMass
                    val newVx = (b1.vx * b1.mass + b2.vx * b2.mass) / totalMass
                    val newVy = (b1.vy * b1.mass + b2.vy * b2.mass) / totalMass
                    
                    val (newRadius, newColor, newName) = Body.resolveBodyProperties(totalMass)
                    
                    val mergedTrail = if (b1.mass >= b2.mass) b1.trail else b2.trail
                    
                    list[i] = Body(
                        id = b1.id,
                        x = newX,
                        y = newY,
                        vx = newVx,
                        vy = newVy,
                        mass = totalMass,
                        radius = newRadius,
                        color = newColor,
                        name = newName,
                        isStatic = b1.isStatic || b2.isStatic,
                        trail = mergedTrail
                    )
                    merged[j] = true
                    
                    // Adjust selections if deleted body was selected
                    if (_selectedBodyId.value == b2.id) {
                        _selectedBodyId.value = b1.id
                    }
                }
            }
        }

        val survivedBodies = list.filterIndexed { index, _ -> !merged[index] }
        _bodies.value = survivedBodies
    }

    // PRESET LOADING UTILS: Uses parameters to dynamically adapt to screen size
    fun loadSolarSystemPreset(cx: Float, cy: Float) {
        viewModelScope.launch {
            _selectedBodyId.value = null
            nextBodyId = 1L
            val initial = mutableListOf<Body>()
            
            // Central Star
            val sun = Body.createPresetBody(nextBodyId++, cx.toDouble(), cy.toDouble(), 0.0, 0.0, 10000.0, isStatic = true)
            initial.add(sun)

            // Rocky Planet (Inner circular orbit: direct speed formula v_orbit = sqrt(G*M/r))
            val r1 = 160.0
            val v1 = Math.sqrt((_gConstant.value * 10000.0) / r1)
            initial.add(Body.createPresetBody(nextBodyId++, cx.toDouble(), cy.toDouble() - r1, v1, 0.0, 15.0))

            // Gas Giant (Outer circular orbit)
            val r2 = 300.0
            val v2 = Math.sqrt((_gConstant.value * 10000.0) / r2)
            val p2 = Body.createPresetBody(nextBodyId++, cx.toDouble(), cy.toDouble() + r2, -v2, 0.0, 250.0)
            initial.add(p2)

            // Planetary Moon orbiting Giant
            val rMoon = 32.0
            val vMoon = Math.sqrt((_gConstant.value * 250.0) / rMoon) // orbits Giant
            initial.add(Body.createPresetBody(nextBodyId++, cx.toDouble(), cy.toDouble() + r2 + rMoon, -v2 - vMoon, 0.0, 0.5))

            _bodies.value = initial
        }
    }

    fun loadBinaryStarPreset(cx: Float, cy: Float) {
        viewModelScope.launch {
            _selectedBodyId.value = null
            nextBodyId = 1L
            val initial = mutableListOf<Body>()

            val distance = 140.0
            // Orbital Speed for mutual central rotation point
            val vSpeed = Math.sqrt((_gConstant.value * 6000.0) / (2 * distance))

            initial.add(Body.createPresetBody(nextBodyId++, cx.toDouble() - distance, cy.toDouble(), 0.0, vSpeed, 6000.0))
            initial.add(Body.createPresetBody(nextBodyId++, cx.toDouble() + distance, cy.toDouble(), 0.0, -vSpeed, 6000.0))

            _bodies.value = initial
        }
    }

    fun loadThreeBodyFigureEight(cx: Float, cy: Float) {
        viewModelScope.launch {
            _selectedBodyId.value = null
            nextBodyId = 1L
            
            // Standard normalized coordinates solved numerically for three-body figure eight system
            val mass = 3000.0
            val gVal = _gConstant.value
            
            val scaleX = 220.0
            val scaleY = 100.0
            
            // Derived initial conditions for periodic dance
            val x1 = -0.97000436 * scaleX + cx
            val y1 = 0.24308753 * scaleY + cy
            val vx1 = 0.46620531 * 104.0
            val vy1 = 0.43236573 * 104.0

            val x2 = 0.97000436 * scaleX + cx
            val y2 = -0.24308753 * scaleY + cy
            val vx2 = 0.46620531 * 104.0
            val vy2 = 0.43236573 * 104.0

            val x3 = cx.toDouble()
            val y3 = cy.toDouble()
            val vx3 = -2.0 * vx1
            val vy3 = -2.0 * vy1

            _bodies.value = listOf(
                Body.createPresetBody(nextBodyId++, x1, y1, vx1, vy1, mass),
                Body.createPresetBody(nextBodyId++, x2, y2, vx2, vy2, mass),
                Body.createPresetBody(nextBodyId++, x3, y3, vx3, vy3, mass)
            )
        }
    }

    fun loadLagrangePreset(cx: Float, cy: Float) {
        viewModelScope.launch {
            _selectedBodyId.value = null
            nextBodyId = 1L
            val initial = mutableListOf<Body>()

            val sunMass = 12000.0
            val jupiterMass = 600.0
            val gVal = _gConstant.value
            val r = 260.0

            // Circular velocity for Jupiter
            val vJup = Math.sqrt((gVal * sunMass) / r)

            // Sun
            initial.add(Body.createPresetBody(nextBodyId++, cx.toDouble(), cy.toDouble(), 0.0, 0.0, sunMass, isStatic = true))
            
            // Jupiter
            initial.add(Body.createPresetBody(nextBodyId++, cx.toDouble() + r, cy.toDouble(), 0.0, vJup, jupiterMass))

            // L4 Lagrange point (located 60 degrees ahead of Jupiter along its orbit path)
            val angleL4 = Math.toRadians(60.0)
            val l4x = cx + r * Math.cos(angleL4)
            val l4y = cy + r * Math.sin(angleL4)
            val l4vx = -vJup * Math.sin(angleL4)
            val l4vy = vJup * Math.cos(angleL4)

            initial.add(Body.createPresetBody(nextBodyId++, l4x, l4y, l4vx, l4vy, 0.1)) // Tiny mass representing asteroid Trojan

            _bodies.value = initial
        }
    }
}

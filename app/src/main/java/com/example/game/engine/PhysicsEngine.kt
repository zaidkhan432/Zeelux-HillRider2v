package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.model.ComputedVehicleStats
import com.example.game.model.GameMode
import com.example.game.model.LevelSpec
import com.example.game.model.RunResult
import com.example.game.model.VehicleCategory
import com.example.game.model.VehicleSpec
import com.example.game.model.WorldSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleKind {
    DUST,
    EXHAUST,
    SPARK,
    COIN_BURST,
    FUEL_BURST,
    DEBRIS
}

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var color: Color,
    var life: Float,
    var maxLife: Float,
    var kind: ParticleKind
)

data class FloatingPopup(
    var x: Float,
    var y: Float,
    var vy: Float,
    val text: String,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

data class InputState(
    val gas: Boolean = false,
    val brake: Boolean = false,
    val airLeft: Boolean = false,
    val airRight: Boolean = false,
    val tiltAxis: Float = 0f // -1..1 from phone accelerometer
)

enum class GameEvent {
    COIN_COLLECTED,
    FUEL_COLLECTED,
    JUMP,
    HARD_LAND,
    STUNT_FLIP,
    CRASH,
    VICTORY
}

class PhysicsEngine(
    val vehicle: VehicleSpec,
    val stats: ComputedVehicleStats,
    val world: WorldSpec,
    val level: LevelSpec,
    val mode: GameMode,
    val terrain: TerrainGenerator,
    private val bestDistanceBefore: Int
) {
    // Vehicle chassis world state
    var x = 0f
    var y = -120f
    var vx = 0f
    var vy = 0f
    var angle = 0f        // radians; 0 = upright facing right, negative = nose up
    var angularVel = 0f

    // Wheel visual & suspension telemetry
    var rearWheelRot = 0f
    var frontWheelRot = 0f
    var rearCompression = 0f  // 0..suspensionRestLength
    var frontCompression = 0f
    var rearGrounded = false
    var frontGrounded = false
    var rearWheelX = 0f
    var rearWheelY = 0f
    var frontWheelX = 0f
    var frontWheelY = 0f

    // Gameplay counters
    var fuel = stats.fuelCapacity
    val maxFuel = stats.fuelCapacity
    var distanceMeters = 0
    var coinsCollected = 0
    var stuntScore = 0
    var flipsCount = 0
    var elapsedTimeSec = 0f
    var timeRemainingSec = level.timeLimitSeconds.toFloat()
    var speedKmh = 0f
    var rpm = 0.12f

    // Airborne / stunt tracking
    private var wasAirborne = false
    private var airTimeSec = 0f
    var maxAirTimeSec = 0f
    private var airAccumAngle = 0f
    private var wheelieTimer = 0f
    private var invertedTimer = 0f
    private var outOfFuelCoastTimer = 0f
    private var pendingEndReason: String? = null

    // End state
    var isFinished = false
    var isVictory = false
    var endReason = ""

    // Camera FX
    var shakeIntensity = 0f
    var cameraX = 160f
    var cameraY = -60f

    // Particles & popups
    val particles = ArrayList<Particle>(180)
    val popups = ArrayList<FloatingPopup>(24)
    private val rng = Random(System.currentTimeMillis())
    private var dustEmitTimer = 0f
    private var exhaustEmitTimer = 0f
    private val events = ArrayList<GameEvent>(8)

    private val isBike = vehicle.category == VehicleCategory.MOTORBIKE
    private val isMonster = vehicle.category == VehicleCategory.MONSTER_TRUCK

    init {
        val ground = terrain.sampleAt(0f).y
        y = ground - vehicle.suspensionRestLength - vehicle.wheelRadius - 8f
        updateWheelWorldPositions()
        cameraX = x + 160f
        cameraY = y - 40f
    }

    fun drainEvents(): List<GameEvent> {
        if (events.isEmpty()) return emptyList()
        val copy = ArrayList(events)
        events.clear()
        return copy
    }

    fun step(rawDt: Float, input: InputState) {
        if (isFinished) {
            updateParticlesAndPopups(rawDt.coerceIn(0f, 0.05f))
            shakeIntensity = (shakeIntensity - rawDt * 22f).coerceAtLeast(0f)
            return
        }

        val dt = rawDt.coerceIn(0f, 0.05f)
        elapsedTimeSec += dt
        if (mode == GameMode.TIME_CHALLENGE) {
            timeRemainingSec -= dt
            if (timeRemainingSec <= 0f) {
                timeRemainingSec = 0f
                finishRun(false, "Time's Up!")
                return
            }
        }

        // Keep endless terrain streamed smoothly ahead
        if (terrain.isEndless) {
            terrain.ensureGeneratedUntil(x + 3600f)
        }

        // Fixed timestep sub-stepping for rock-solid suspension stability
        val subStep = 1f / 120f
        var remaining = dt
        var iterations = 0
        while (remaining > 0f && iterations < 8) {
            val h = min(remaining, subStep)
            stepPhysics(h, input)
            remaining -= h
            iterations++
            if (isFinished) break
        }

        // Distance tracking
        val metersNow = (x / PIXELS_PER_METER).toInt().coerceAtLeast(0)
        if (metersNow > distanceMeters) {
            distanceMeters = metersNow
        }

        // Engine RPM estimation for audio + exhaust
        val speedNorm = (abs(vx) / stats.maxSpeed).coerceIn(0f, 1.3f)
        val throttle = if (fuel > 0f && input.gas) 1f else if (fuel > 0f && input.brake) 0.55f else 0.12f
        val targetRpm = (0.12f + speedNorm * 0.65f + throttle * 0.25f).coerceIn(0.1f, 1.15f)
        rpm += (targetRpm - rpm) * (dt * 9f).coerceAtMost(1f)
        speedKmh = abs(vx) * 0.19f

        // Smooth look-ahead camera
        val lookAheadX = 165f + (vx * 0.28f).coerceIn(-60f, 220f)
        val targetCamX = x + lookAheadX
        val targetCamY = y - 48f + (vy * 0.08f).coerceIn(-60f, 55f)
        cameraX += (targetCamX - cameraX) * (dt * 7.5f).coerceAtMost(1f)
        cameraY += (targetCamY - cameraY) * (dt * 5.5f).coerceAtMost(1f)
        shakeIntensity = (shakeIntensity - dt * 24f).coerceAtLeast(0f)

        emitParticles(dt, input)
        updateParticlesAndPopups(dt)
        checkCollectibles()
        checkFinishAndEndStates(dt)
    }

    private fun stepPhysics(dt: Float, input: InputState) {
        val gravity = 690f * world.gravityScale
        val cosA = cos(angle)
        val sinA = sin(angle)

        // Unit vectors in chassis local frame (screen y points DOWN)
        // Right vector along chassis forward: (cosA, sinA)
        // Down vector toward wheels: (-sinA, cosA)
        val halfWB = vehicle.wheelBase * 0.5f
        val restLen = vehicle.suspensionRestLength
        val wheelR = vehicle.wheelRadius

        // Suspension mount anchors on chassis
        val rearAnchorX = x - cosA * halfWB
        val rearAnchorY = y - sinA * halfWB
        val frontAnchorX = x + cosA * halfWB
        val frontAnchorY = y + sinA * halfWB

        val hasFuel = fuel > 0f
        val gasActive = input.gas && hasFuel
        val brakeActive = input.brake && hasFuel

        // Fuel drain
        val drainRate = when {
            gasActive -> 1.0f
            brakeActive -> 0.55f
            else -> 0.22f
        } * (if (mode == GameMode.ENDLESS) 0.92f else 0.85f)
        fuel = (fuel - drainRate * dt).coerceAtLeast(0f)

        // Apply gravity
        vy += gravity * dt

        // Slight aerodynamic drag + world surface sand drag
        vx *= (1f - (0.045f + world.surfaceDrag * 0.3f) * dt)
        vy *= (1f - 0.02f * dt)

        // Solve spring-damper forces for both axles
        var totalForceX = 0f
        var totalForceY = 0f
        var totalTorque = 0f
        var maxImpactSpeed = 0f

        val invMass = 1f / vehicle.mass
        val inertia = vehicle.mass * (if (isBike) 2200f else if (isMonster) 4100f else 3100f)
        val invInertia = 1f / inertia

        val solveWheel = { isRear: Boolean ->
            val anchorX = if (isRear) rearAnchorX else frontAnchorX
            val anchorY = if (isRear) rearAnchorY else frontAnchorY
            val rX = anchorX - x
            val rY = anchorY - y

            // Point velocity of mount anchor
            val pvx = vx - angularVel * rY
            val pvy = vy + angularVel * rX

            // Full-extension wheel bottom point
            val probeX = anchorX - sinA * (restLen + wheelR)
            val sample = terrain.sampleAt(probeX, anchorY)

            // Vertical distance from anchor to terrain minus wheel radius
            val wheelCenterBottomX = anchorX - sinA * restLen
            val terrainY = sample.y
            val verticalClearance = (terrainY - wheelR) - anchorY

            val compression = (restLen - verticalClearance).coerceIn(-12f, restLen + 14f)
            if (verticalClearance <= restLen && sample.surface != SurfaceKind.GAP) {
                val effectiveComp = (restLen - verticalClearance).coerceAtLeast(0f)
                val springK = stats.suspensionStiffness * 2.25f * vehicle.mass
                val dampC = stats.suspensionDamping * 1.45f * vehicle.mass

                // Velocity along terrain normal (normalY < 0 points UP)
                val velAlongNormal = pvx * sample.normalX + pvy * sample.normalY
                val normalForce = (springK * effectiveComp - dampC * velAlongNormal).coerceAtLeast(0f)
                maxImpactSpeed = max(maxImpactSpeed, -velAlongNormal)

                totalForceX += sample.normalX * normalForce
                totalForceY += sample.normalY * normalForce
                totalTorque += (rX * (sample.normalY * normalForce) - rY * (sample.normalX * normalForce))

                // Soft bottom-out clamp so vehicle never sinks through terrain on extreme landings
                if (verticalClearance < -4f) {
                    val pen = (-4f - verticalClearance)
                    y -= pen * 0.42f
                    if (vy > 0f) vy *= 0.65f
                }

                // Drive tangent vector pointing forward uphill/downhill along slope
                val tx = -sample.normalY
                val ty = sample.normalX
                val velAlongTangent = pvx * tx + pvy * ty

                val traction = stats.grip * sample.gripMult * (if (isRear) 1.08f else 0.92f)
                val driveForce = when {
                    gasActive && velAlongTangent < stats.maxSpeed -> {
                        val speedRatio = (velAlongTangent / stats.maxSpeed).coerceIn(-0.4f, 1f)
                        val curve = (1f - speedRatio * 0.58f).coerceAtLeast(0.25f)
                        stats.enginePower * curve * traction * (if (isBike && isRear) 1.35f else 1.0f)
                    }
                    brakeActive -> {
                        if (velAlongTangent > 35f) {
                            -stats.brakePower * traction * 1.35f
                        } else if (velAlongTangent > -stats.maxSpeed * 0.45f) {
                            -stats.enginePower * 0.68f * traction
                        } else {
                            0f
                        }
                    }
                    else -> {
                        // Rolling resistance
                        -velAlongTangent * (1.25f + world.surfaceDrag * 2.4f) * vehicle.mass
                    }
                }

                totalForceX += tx * driveForce
                totalForceY += ty * driveForce

                // Wheelie torque on hard gas / nose-dive torque on hard brake (gives hill-climber feel!)
                if (gasActive) {
                    totalTorque -= stats.enginePower * (if (isBike) 2.25f else if (isMonster) 1.25f else 0.72f)
                } else if (brakeActive) {
                    totalTorque += stats.brakePower * (if (isBike) 1.9f else 0.85f)
                }

                // Spin wheel visually according to tangential velocity
                val rotDelta = (velAlongTangent / wheelR) * dt
                if (isRear) {
                    rearWheelRot += rotDelta
                    rearCompression = effectiveComp.coerceIn(0f, restLen)
                    rearGrounded = true
                } else {
                    frontWheelRot += rotDelta
                    frontCompression = effectiveComp.coerceIn(0f, restLen)
                    frontGrounded = true
                }
            } else {
                // Airborne wheel gently relaxes and spins with throttle
                val spinAdjust = when {
                    gasActive -> 16f * dt
                    brakeActive -> -12f * dt
                    else -> 0f
                }
                if (isRear) {
                    rearWheelRot += spinAdjust
                    rearCompression += (0f - rearCompression) * (dt * 12f).coerceAtMost(1f)
                    rearGrounded = false
                } else {
                    frontWheelRot += spinAdjust
                    frontCompression += (0f - frontCompression) * (dt * 12f).coerceAtMost(1f)
                    frontGrounded = false
                }
            }
            // Keep wheel X clean
            if (isRear) rearWheelX = wheelCenterBottomX
        }

        solveWheel(true)
        solveWheel(false)

        val anyGrounded = rearGrounded || frontGrounded

        // Mid-air rotation controls (gas leans back, brake leans forward, plus explicit air buttons & tilt sensor!)
        var airInput = input.tiltAxis * 1.1f
        if (input.airLeft) airInput -= 1.0f
        if (input.airRight) airInput += 1.0f
        if (!anyGrounded) {
            if (input.gas) airInput -= 0.88f
            if (input.brake) airInput += 0.88f
        } else {
            // Grounded air-tilt buttons still give gentle pitch control for climbing steep crests
            airInput *= 0.45f
        }
        val torqueMult = if (!anyGrounded) 1.0f else 0.35f
        angularVel += airInput.coerceIn(-1.2f, 1.2f) * stats.airTorque * 3.1f * torqueMult * dt

        // Apply integrated linear & angular velocities
        vx += totalForceX * invMass * dt
        vy += totalForceY * invMass * dt
        angularVel += totalTorque * invInertia * dt

        // Gentle angular damping keeps handling responsive and never jittery
        val angDamp = if (anyGrounded) 5.2f else 1.85f
        angularVel *= (1f - angDamp * dt).coerceAtLeast(0f)
        angularVel = angularVel.coerceIn(-7.2f, 7.2f)

        // Subtle upright helper only on very mild grounded tilts for cars (bikes stay thrillingly balanced!)
        if (anyGrounded && !isBike && abs(angle) < 0.7f) {
            angularVel -= angle * 0.65f * dt
        }

        x += vx * dt
        y += vy * dt
        angle += angularVel * dt

        // Prevent reversing behind starting barrier
        if (x < -90f) {
            x = -90f
            if (vx < 0f) vx = 0f
        }

        updateWheelWorldPositions()

        // Collide with moving obstacles
        for (i in terrain.movingObstacles.indices) {
            val obs = terrain.movingObstacles[i]
            val oy = obs.currentY(elapsedTimeSec)
            val dx = abs(x - obs.baseX)
            val dy = abs(y - oy)
            if (dx < obs.width * 0.5f + vehicle.chassisWidth * 0.36f &&
                dy < obs.height * 0.5f + vehicle.chassisHeight * 0.48f
            ) {
                if (obs.isCrusher && y > oy) {
                    // Overhead crusher smashed the roof!
                    shakeIntensity = 18f
                    spawnBurst(x, y - 24f, Color(0xFFFF5722), 18, ParticleKind.DEBRIS)
                    finishRun(false, "Crushed by Obstacle!")
                    return
                } else {
                    // Bounce off bumper/platform
                    if (vy > 0f && y < oy) {
                        y = oy - obs.height * 0.5f - vehicle.chassisHeight * 0.5f
                        vy = -vy * 0.35f
                    } else {
                        vx = -vx * 0.4f - 85f
                        vy -= 130f
                        shakeIntensity = max(shakeIntensity, 8f)
                    }
                }
            }
        }

        // Track airtime & flips
        if (!anyGrounded) {
            if (!wasAirborne) {
                wasAirborne = true
                airTimeSec = 0f
                airAccumAngle = 0f
                if (vy < -150f) {
                    events.add(GameEvent.JUMP)
                }
            }
            airTimeSec += dt
            airAccumAngle += angularVel * dt
            if (airTimeSec > maxAirTimeSec) maxAirTimeSec = airTimeSec

            // Complete full 360 flip (generous 5.3 rad threshold for satisfying arcade feel)
            while (airAccumAngle <= -5.3f) {
                airAccumAngle += (2f * PI).toFloat()
                registerFlip("BACK FLIP!", 250, Color(0xFF00D4FF))
            }
            while (airAccumAngle >= 5.3f) {
                airAccumAngle -= (2f * PI).toFloat()
                registerFlip("FRONT FLIP!", 275, Color(0xFFFFC928))
            }
        } else {
            if (wasAirborne) {
                wasAirborne = false
                if (airTimeSec >= 1.25f) {
                    val bonus = if (airTimeSec >= 2.2f) 300 else 150
                    val label = if (airTimeSec >= 2.2f) "SUPER AIR! +$bonus" else "BIG AIR! +$bonus"
                    stuntScore += bonus
                    coinsCollected += (bonus / 2)
                    popups.add(FloatingPopup(x, y - 82f, -60f, label, Color(0xFF4ADE80), 1.3f, 1.3f))
                    events.add(GameEvent.STUNT_FLIP)
                }
                if (maxImpactSpeed > 320f) {
                    shakeIntensity = max(shakeIntensity, ((maxImpactSpeed - 280f) / 38f).coerceAtMost(12f))
                    spawnBurst(x, y + 20f, world.terrainCap, 10, ParticleKind.DUST)
                    events.add(GameEvent.HARD_LAND)
                }
                airTimeSec = 0f
                airAccumAngle = 0f
            }

            // Wheelie bonus!
            if (rearGrounded && !frontGrounded && vx > 130f) {
                wheelieTimer += dt
                if (wheelieTimer >= 1.4f) {
                    wheelieTimer = 0f
                    stuntScore += 100
                    coinsCollected += 40
                    popups.add(FloatingPopup(x, y - 76f, -52f, "WHEELIE! +100", Color(0xFFA855F7), 1.15f, 1.15f))
                }
            } else {
                wheelieTimer = (wheelieTimer - dt * 1.5f).coerceAtLeast(0f)
            }
        }

        // Driver head / roof crash detection
        val headX = x + sinA * vehicle.driverOffsetY
        val headY = y - cosA * vehicle.driverOffsetY
        val headGround = terrain.sampleAt(headX, headY)
        val normalizedAngle = normalizeAngle(angle)
        val isUpsideDown = abs(normalizedAngle) > 1.85f

        if (headGround.surface != SurfaceKind.GAP && headY > headGround.y - 10f && isUpsideDown) {
            invertedTimer += dt
            if (invertedTimer > 0.08f || vy > 180f) {
                shakeIntensity = 20f
                spawnBurst(headX, headY, Color(0xFFFF5A1F), 20, ParticleKind.DEBRIS)
                spawnBurst(headX, headY, Color(0xFFFFC928), 14, ParticleKind.SPARK)
                events.add(GameEvent.CRASH)
                finishRun(false, "Driver Crashed!")
                return
            }
        } else {
            invertedTimer = 0f
        }

        // Pit / Gap fall check
        if (y > terrain.rawHeightAt(x) + 460f) {
            events.add(GameEvent.CRASH)
            finishRun(false, "Fell Into the Abyss!")
        }
    }

    private fun registerFlip(name: String, points: Int, color: Color) {
        flipsCount++
        stuntScore += points
        coinsCollected += (points / 2)
        popups.add(FloatingPopup(x, y - 92f, -68f, "$name +$points", color, 1.35f, 1.35f))
        spawnBurst(x, y, color, 12, ParticleKind.COIN_BURST)
        events.add(GameEvent.STUNT_FLIP)
    }

    private fun updateWheelWorldPositions() {
        val cosA = cos(angle)
        val sinA = sin(angle)
        val halfWB = vehicle.wheelBase * 0.5f
        val rExt = vehicle.suspensionRestLength - rearCompression
        val fExt = vehicle.suspensionRestLength - frontCompression

        rearWheelX = (x - cosA * halfWB) - sinA * rExt
        rearWheelY = (y - sinA * halfWB) + cosA * rExt
        frontWheelX = (x + cosA * halfWB) - sinA * fExt
        frontWheelY = (y + sinA * halfWB) + cosA * fExt
    }

    private fun checkCollectibles() {
        val collectRadius = max(vehicle.chassisWidth, vehicle.chassisHeight) * 0.62f + 24f
        val r2 = collectRadius * collectRadius

        // Coins
        for (i in terrain.coins.indices) {
            val c = terrain.coins[i]
            if (c.collected) continue
            val dx = c.x - x
            if (abs(dx) > 150f) continue
            val dy = c.y - y
            if (dx * dx + dy * dy <= r2) {
                c.collected = true
                val gain = (c.value * world.coinMultiplier).toInt().coerceAtLeast(c.value)
                coinsCollected += gain
                popups.add(FloatingPopup(c.x, c.y - 14f, -48f, "+$gain", Color(0xFFFFD54F), 0.72f, 0.72f))
                spawnBurst(c.x, c.y, Color(0xFFFFD54F), 6, ParticleKind.COIN_BURST)
                events.add(GameEvent.COIN_COLLECTED)
            }
        }

        // Fuel canisters
        for (i in terrain.fuels.indices) {
            val f = terrain.fuels[i]
            if (f.collected) continue
            val dx = f.x - x
            if (abs(dx) > 150f) continue
            val dy = f.y - y
            if (dx * dx + dy * dy <= r2) {
                f.collected = true
                fuel = maxFuel
                outOfFuelCoastTimer = 0f
                popups.add(FloatingPopup(f.x, f.y - 24f, -55f, "FUEL FULL!", Color(0xFF4ADE80), 1.05f, 1.05f))
                spawnBurst(f.x, f.y, Color(0xFFEF4444), 10, ParticleKind.FUEL_BURST)
                events.add(GameEvent.FUEL_COLLECTED)
            }
        }
    }

    private fun checkFinishAndEndStates(dt: Float) {
        // Adventure / Time Challenge / Stunt Challenge finish line check
        if (!terrain.isEndless && x >= terrain.finishX) {
            val victory = when (mode) {
                GameMode.STUNT_CHALLENGE -> stuntScore >= level.targetStuntScore || true // reaching finish completes with 1-3 stars based on stunt score
                else -> true
            }
            val reason = when (mode) {
                GameMode.TIME_CHALLENGE -> "Finish Reached in Time!"
                GameMode.STUNT_CHALLENGE -> "Stunt Track Cleared!"
                else -> "Track Conquered!"
            }
            events.add(GameEvent.VICTORY)
            finishRun(victory, reason)
            return
        }

        // Out of fuel coasting grace period
        if (fuel <= 0f) {
            if (abs(vx) < 28f || outOfFuelCoastTimer > 2.8f) {
                pendingEndReason = "Out of Fuel!"
                finishRun(false, pendingEndReason!!)
            } else {
                outOfFuelCoastTimer += dt
            }
        }
    }

    private fun finishRun(victory: Boolean, reason: String) {
        if (isFinished) return
        isFinished = true
        isVictory = victory
        endReason = reason
    }

    private fun emitParticles(dt: Float, input: InputState) {
        // Exhaust puffs
        exhaustEmitTimer -= dt
        if (exhaustEmitTimer <= 0f && fuel > 0f) {
            exhaustEmitTimer = if (input.gas) 0.045f else 0.14f
            val cosA = cos(angle)
            val sinA = sin(angle)
            val ex = x - cosA * (vehicle.chassisWidth * 0.48f)
            val ey = y - sinA * (vehicle.chassisWidth * 0.48f) - 4f
            particles.add(
                Particle(
                    x = ex,
                    y = ey,
                    vx = -cosA * (70f + rng.nextFloat() * 50f) + vx * 0.2f,
                    vy = -sinA * 40f - 28f + rng.nextFloat() * 20f,
                    radius = if (input.gas) 6.5f else 4f,
                    color = if (input.gas && isMonster) Color(0xFFFF9800) else Color(0xFFD6DCE5),
                    life = 0.42f,
                    maxLife = 0.42f,
                    kind = ParticleKind.EXHAUST
                )
            )
        }

        // Tire dust / snow / sand / sparks
        dustEmitTimer -= dt
        if (dustEmitTimer <= 0f && (rearGrounded || frontGrounded) && abs(vx) > 65f) {
            dustEmitTimer = 0.055f
            val wx = if (rearGrounded) rearWheelX else frontWheelX
            val wy = (if (rearGrounded) rearWheelY else frontWheelY) + vehicle.wheelRadius * 0.8f
            val dustColor = when (world.theme) {
                com.example.game.model.WorldTheme.SNOW_MOUNTAIN -> Color(0xFFE2F1FF)
                com.example.game.model.WorldTheme.DESERT_STORM -> Color(0xFFF6C453)
                com.example.game.model.WorldTheme.VOLCANO_VALLEY -> Color(0xFFFF7043)
                com.example.game.model.WorldTheme.SKY_TRACKS -> Color(0xFF93C5FD)
                else -> Color(0xFFA88B6A)
            }
            particles.add(
                Particle(
                    x = wx,
                    y = wy,
                    vx = -vx * 0.22f + (rng.nextFloat() - 0.5f) * 45f,
                    vy = -45f - rng.nextFloat() * 55f,
                    radius = 5f + rng.nextFloat() * 4.5f,
                    color = dustColor,
                    life = 0.45f,
                    maxLife = 0.45f,
                    kind = ParticleKind.DUST
                )
            )
        }

        // Trim particle buffer cleanly
        if (particles.size > 160) {
            particles.subList(0, particles.size - 160).clear()
        }
    }

    private fun spawnBurst(bx: Float, by: Float, color: Color, count: Int, kind: ParticleKind) {
        for (i in 0 until count) {
            val a = rng.nextFloat() * (2f * PI).toFloat()
            val spd = 70f + rng.nextFloat() * 190f
            particles.add(
                Particle(
                    x = bx,
                    y = by,
                    vx = cos(a) * spd,
                    vy = sin(a) * spd - 60f,
                    radius = 3.5f + rng.nextFloat() * 4.5f,
                    color = color,
                    life = 0.55f + rng.nextFloat() * 0.25f,
                    maxLife = 0.8f,
                    kind = kind
                )
            )
        }
    }

    private fun updateParticlesAndPopups(dt: Float) {
        var i = particles.size - 1
        while (i >= 0) {
            val p = particles[i]
            p.life -= dt
            if (p.life <= 0f) {
                particles.removeAt(i)
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                if (p.kind == ParticleKind.DEBRIS || p.kind == ParticleKind.SPARK || p.kind == ParticleKind.DUST) {
                    p.vy += 320f * dt
                } else if (p.kind == ParticleKind.EXHAUST) {
                    p.radius += 11f * dt
                    p.vy -= 22f * dt
                }
            }
            i--
        }

        var j = popups.size - 1
        while (j >= 0) {
            val pop = popups[j]
            pop.life -= dt
            if (pop.life <= 0f) {
                popups.removeAt(j)
            } else {
                pop.y += pop.vy * dt
                pop.vy *= (1f - 2.2f * dt).coerceAtLeast(0f)
            }
            j--
        }
    }

    fun buildRunResult(nextLevelId: String?, newlyUnlockedWorldName: String?): RunResult {
        val distanceBonus = (distanceMeters * 0.55f * world.coinMultiplier).toInt()
        val stuntBonus = (stuntScore * 0.4f).toInt()
        val levelBonus = if (isVictory) level.rewardCoins else 0
        val stars = when {
            !isVictory -> 0
            mode == GameMode.STUNT_CHALLENGE -> when {
                stuntScore >= level.targetStuntScore * 1.5f -> 3
                stuntScore >= level.targetStuntScore -> 2
                else -> 1
            }
            mode == GameMode.TIME_CHALLENGE -> when {
                timeRemainingSec >= level.timeLimitSeconds * 0.30f -> 3
                timeRemainingSec >= level.timeLimitSeconds * 0.14f -> 2
                else -> 1
            }
            else -> when {
                flipsCount >= 2 || coinsCollected >= 220 -> 3
                flipsCount >= 1 || coinsCollected >= 100 -> 2
                else -> 1
            }
        }
        return RunResult(
            victory = isVictory,
            endReason = endReason,
            starsEarned = stars,
            distanceMeters = distanceMeters,
            bestDistanceBefore = bestDistanceBefore,
            isNewRecord = distanceMeters > bestDistanceBefore && distanceMeters >= 20,
            coinsCollected = coinsCollected,
            distanceBonus = distanceBonus,
            stuntBonus = stuntBonus,
            levelBonus = levelBonus,
            totalCoinsEarned = coinsCollected + distanceBonus + stuntBonus + levelBonus,
            flipsCount = flipsCount,
            maxAirTimeSec = maxAirTimeSec,
            stuntScore = stuntScore,
            timeElapsedSec = elapsedTimeSec,
            nextLevelId = if (isVictory) nextLevelId else null,
            newlyUnlockedWorldName = newlyUnlockedWorldName
        )
    }

    private fun normalizeAngle(a: Float): Float {
        var r = a % (2f * PI.toFloat())
        if (r > PI) r -= (2f * PI.toFloat())
        if (r < -PI) r += (2f * PI.toFloat())
        return r
    }
}

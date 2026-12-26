package com.example.game.engine

import com.example.game.model.GameMode
import com.example.game.model.LevelSpec
import com.example.game.model.WorldSpec
import com.example.game.model.WorldTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

const val PIXELS_PER_METER = 22f

enum class SurfaceKind {
    NORMAL,
    BRIDGE,
    RAMP,
    GAP
}

data class TerrainSample(
    val y: Float,
    val normalX: Float,
    val normalY: Float,
    val surface: SurfaceKind,
    val gripMult: Float
)

data class BridgeSegment(
    val startX: Float,
    val endX: Float,
    val startY: Float,
    val endY: Float,
    val sag: Float
) {
    fun yAt(x: Float): Float {
        val t = ((x - startX) / (endX - startX)).coerceIn(0f, 1f)
        val base = startY + (endY - startY) * t
        return base + sin(t * PI).toFloat() * sag
    }
}

data class GapSegment(
    val startX: Float,
    val endX: Float,
    val floorY: Float
)

data class RampSegment(
    val startX: Float,
    val endX: Float,
    val baseY: Float,
    val liftHeight: Float
) {
    fun yAt(x: Float): Float {
        val t = ((x - startX) / (endX - startX)).coerceIn(0f, 1f)
        // Smooth concave ski-jump launch curve
        return baseY - (t * t) * liftHeight
    }
}

data class MovingObstacle(
    val id: Int,
    val baseX: Float,
    val baseY: Float,
    val width: Float,
    val height: Float,
    val rangeY: Float,
    val speed: Float,
    val phase: Float,
    val isCrusher: Boolean
) {
    fun currentY(timeSec: Float): Float =
        baseY + sin(timeSec * speed + phase) * rangeY
}

data class RockProp(
    val x: Float,
    val y: Float,
    val radius: Float,
    val squash: Float
)

enum class DecoKind {
    PINE,
    BUSH,
    CACTUS,
    SNOW_PINE,
    SIGN_ARROW,
    VOLCANO_CRYSTAL,
    CLOUD_PILLAR,
    BOULDER_DECO
}

data class DecoProp(
    val x: Float,
    val y: Float,
    val scale: Float,
    val kind: DecoKind,
    val flip: Boolean
)

data class CoinItem(
    val id: Int,
    val x: Float,
    val y: Float,
    val value: Int,
    var collected: Boolean = false
)

data class FuelItem(
    val id: Int,
    val x: Float,
    val y: Float,
    var collected: Boolean = false
)

class TerrainGenerator(
    val world: WorldSpec,
    val level: LevelSpec,
    val mode: GameMode
) {
    val segmentStep = 24f
    val isEndless = mode == GameMode.ENDLESS
    val finishX = if (isEndless) Float.MAX_VALUE else level.distanceMeters * PIXELS_PER_METER

    val bridges = ArrayList<BridgeSegment>()
    val gaps = ArrayList<GapSegment>()
    val ramps = ArrayList<RampSegment>()
    val movingObstacles = ArrayList<MovingObstacle>()
    val rocks = ArrayList<RockProp>()
    val decos = ArrayList<DecoProp>()
    val coins = ArrayList<CoinItem>()
    val fuels = ArrayList<FuelItem>()

    private val generatedUntilX: Float
        get() = lastGeneratedX

    private var lastGeneratedX = -600f
    private var lastFuelX = 120f
    private var nextCoinId = 0
    private var nextFuelId = 0
    private var nextObstacleId = 0
    private val rng = Random(level.seed + mode.ordinal * 771)

    // Pre-sampled base height cache for ultra-fast lookup
    private val cacheStep = 24f
    private val minIndex = -30 // -720f
    private val heights = ArrayList<Float>(1024)

    init {
        val initialLimit = if (isEndless) 6000f else (finishX + 2600f)
        ensureGeneratedUntil(initialLimit)
    }

    fun resetCollectibles() {
        for (i in coins.indices) coins[i].collected = false
        for (i in fuels.indices) fuels[i].collected = false
    }

    private fun baseWaveHeight(x: Float): Float {
        if (x <= 180f) return 0f
        val d = x - 180f
        val prog = (d / 16000f).coerceIn(0f, 1.8f)
        val env = ((d / 950f).coerceIn(0f, 1f))
        val amp = (1f + prog * 0.42f) * level.hillAmplitude
        val freq = level.steepness

        val s = level.seed * 0.017f
        val h1 = sin(d * 0.0021f * freq + s) * 115f * amp
        val h2 = sin(d * 0.0052f * freq + s * 1.9f) * 58f * amp
        val h3 = sin(d * 0.0114f + s * 0.7f) * 24f * amp
        val h4 = cos(d * 0.00095f + s * 2.3f) * 85f * amp

        // Gentle overall uphill trend (negative y = higher) with occasional sweeping descents
        val climbTrend = when (world.theme) {
            WorldTheme.GREEN_HILLS -> -d * 0.018f
            WorldTheme.DESERT_STORM -> sin(d * 0.0007f) * 140f - d * 0.012f
            WorldTheme.SNOW_MOUNTAIN -> -d * 0.030f
            WorldTheme.ROCKY_CANYON -> -d * 0.025f + sin(d * 0.0014f) * 110f
            WorldTheme.VOLCANO_VALLEY -> -d * 0.034f
            WorldTheme.SKY_TRACKS -> sin(d * 0.0011f) * 90f - d * 0.015f
        }

        // Flatten gently right around finish gate
        val finishFlatten = if (!isEndless && x > finishX - 240f) {
            val f = ((x - (finishX - 240f)) / 240f).coerceIn(0f, 1f)
            1f - f * 0.85f
        } else {
            1f
        }

        return (h1 + h2 + h3 + h4 + climbTrend) * env * finishFlatten
    }

    fun ensureGeneratedUntil(targetX: Float) {
        if (targetX <= lastGeneratedX) return
        val startFill = lastGeneratedX
        val endFill = targetX + 1800f

        var curIndex = minIndex + heights.size
        while (curIndex * cacheStep <= endFill) {
            val wx = curIndex * cacheStep
            heights.add(baseWaveHeight(wx))
            curIndex++
        }

        // Populate features in chunks of ~900 world units
        var fx = (startFill.coerceAtLeast(360f))
        while (fx < endFill) {
            val chunkEnd = fx + 920f
            val canPlaceMajor = isEndless || chunkEnd < finishX - 380f
            if (canPlaceMajor) {
                populateChunk(fx, chunkEnd)
            } else if (fx < finishX - 80f) {
                spawnCoinArc(fx + 120f, 5, 52f, 38f)
            }

            // Guarantee fuel canister spacing (~1650 to 2050 px => ~75m - 93m)
            val fuelGap = if (mode == GameMode.ENDLESS) 1720f else 1850f
            if (fx - lastFuelX >= fuelGap) {
                val fuelX = fx + 180f + rng.nextFloat() * 140f
                if (isEndless || fuelX < finishX - 180f) {
                    val fy = rawHeightAt(fuelX) - 34f
                    fuels.add(FuelItem(nextFuelId++, fuelX, fy))
                    lastFuelX = fuelX
                }
            }

            fx = chunkEnd
        }

        // Ensure there's always at least one early inviting fuel & coin trail right out of the gate!
        if (coins.isEmpty()) {
            spawnCoinArc(260f, 7, 48f, 32f)
        }
        if (fuels.isEmpty()) {
            val firstFuelX = 1150f
            fuels.add(FuelItem(nextFuelId++, firstFuelX, rawHeightAt(firstFuelX) - 34f))
            lastFuelX = firstFuelX
        }

        lastGeneratedX = endFill
    }

    private fun populateChunk(startX: Float, endX: Float) {
        val midX = (startX + endX) * 0.5f
        val roll = rng.nextFloat()

        // Ramps
        val rampChance = if (mode == GameMode.STUNT_CHALLENGE) 0.56f else 0.34f
        if (roll < rampChance) {
            val rx = startX + 120f + rng.nextFloat() * 140f
            val rWidth = 170f + rng.nextFloat() * 60f
            val lift = if (world.theme == WorldTheme.SKY_TRACKS || mode == GameMode.STUNT_CHALLENGE) 96f else 68f
            ramps.add(RampSegment(rx, rx + rWidth, rawHeightAt(rx), lift))
            // High coin arc above ramp launch!
            spawnCoinArc(rx + rWidth + 40f, 6, 62f, 155f)
            // Optional gap after ramp in Sky Tracks or tougher Canyon/Volcano stages
            val gapAllowed = world.theme == WorldTheme.SKY_TRACKS || (level.gapCount > 0 && world.index >= 3)
            if (gapAllowed && rng.nextFloat() < if (world.theme == WorldTheme.SKY_TRACKS) 0.65f else 0.32f) {
                val gx = rx + rWidth + 24f
                val gWidth = (if (world.theme == WorldTheme.SKY_TRACKS) 220f else 175f) + rng.nextFloat() * 65f
                gaps.add(GapSegment(gx, gx + gWidth, rawHeightAt(gx) + 520f))
            }
        } else if (roll < rampChance + 0.24f && (level.bridgeCount > 0 || isEndless)) {
            // Wooden bridge spanning a dip
            val bx = startX + 90f
            val bw = 270f + rng.nextFloat() * 120f
            bridges.add(BridgeSegment(bx, bx + bw, rawHeightAt(bx) - 6f, rawHeightAt(bx + bw) - 6f, 22f))
            spawnCoinArc(bx + 25f, 5, 50f, 44f)
        } else {
            // Standard rolling hill coin line
            spawnCoinArc(startX + 150f, 6, 54f, 36f + rng.nextFloat() * 32f)
        }

        // Bumpy rocks (not on bridges or ramps)
        val rockProb = if (world.theme == WorldTheme.ROCKY_CANYON || world.theme == WorldTheme.VOLCANO_VALLEY) 0.65f else 0.38f
        if (rng.nextFloat() < rockProb) {
            val rx = midX + 100f + rng.nextFloat() * 180f
            if (!isInsideSpecial(rx, 80f)) {
                val ry = rawHeightAt(rx)
                rocks.add(RockProp(rx, ry + 5f, 16f + rng.nextFloat() * 14f, 0.58f + rng.nextFloat() * 0.22f))
            }
        }

        // Moving obstacle (elevating bumper or hovering crusher)
        if ((level.movingObstacleCount > 0 || isEndless && startX > 2200f) && rng.nextFloat() < 0.35f) {
            val ox = midX + 140f
            if (!isInsideSpecial(ox, 110f)) {
                val groundY = rawHeightAt(ox)
                val isCrusher = world.theme == WorldTheme.VOLCANO_VALLEY || world.theme == WorldTheme.ROCKY_CANYON
                movingObstacles.add(
                    MovingObstacle(
                        id = nextObstacleId++,
                        baseX = ox,
                        baseY = groundY - (if (isCrusher) 128f else 78f),
                        width = if (isCrusher) 62f else 90f,
                        height = if (isCrusher) 38f else 22f,
                        rangeY = if (isCrusher) 72f else 48f,
                        speed = 1.6f + world.index * 0.2f + rng.nextFloat() * 0.5f,
                        phase = rng.nextFloat() * (PI * 2f).toFloat(),
                        isCrusher = isCrusher
                    )
                )
            }
        }

        // Environmental decorative props
        val decoCount = 2 + rng.nextInt(3)
        for (i in 0 until decoCount) {
            val dx = startX + rng.nextFloat() * (endX - startX)
            if (!isInGap(dx)) {
                val dy = rawHeightAt(dx)
                val kind = when (world.theme) {
                    WorldTheme.GREEN_HILLS -> if (rng.nextFloat() < 0.55f) DecoKind.PINE else DecoKind.BUSH
                    WorldTheme.DESERT_STORM -> if (rng.nextFloat() < 0.65f) DecoKind.CACTUS else DecoKind.BOULDER_DECO
                    WorldTheme.SNOW_MOUNTAIN -> if (rng.nextFloat() < 0.65f) DecoKind.SNOW_PINE else DecoKind.BOULDER_DECO
                    WorldTheme.ROCKY_CANYON -> if (rng.nextFloat() < 0.5f) DecoKind.BOULDER_DECO else DecoKind.SIGN_ARROW
                    WorldTheme.VOLCANO_VALLEY -> if (rng.nextFloat() < 0.6f) DecoKind.VOLCANO_CRYSTAL else DecoKind.BOULDER_DECO
                    WorldTheme.SKY_TRACKS -> if (rng.nextFloat() < 0.5f) DecoKind.CLOUD_PILLAR else DecoKind.SIGN_ARROW
                }
                decos.add(DecoProp(dx, dy, 0.8f + rng.nextFloat() * 0.55f, kind, rng.nextBoolean()))
            }
        }
    }

    private fun isInsideSpecial(x: Float, pad: Float): Boolean {
        if (bridges.any { x >= it.startX - pad && x <= it.endX + pad }) return true
        if (ramps.any { x >= it.startX - pad && x <= it.endX + pad }) return true
        if (gaps.any { x >= it.startX - pad && x <= it.endX + pad }) return true
        return false
    }

    private fun isInGap(x: Float): Boolean = gaps.any { x >= it.startX && x <= it.endX }

    private fun spawnCoinArc(startX: Float, count: Int, spacing: Float, arcLift: Float) {
        for (i in 0 until count) {
            val cx = startX + i * spacing
            if (!isEndless && cx > finishX - 100f) break
            val t = if (count <= 1) 0.5f else i.toFloat() / (count - 1)
            val lift = 34f + sin(t * PI).toFloat() * arcLift
            val ground = if (isInGap(cx)) rawHeightAt(startX) else rawHeightAt(cx)
            val distMeters = (cx / PIXELS_PER_METER).toInt()
            val value = when {
                i == count / 2 && distMeters > 600 -> 100
                i == count / 2 && distMeters > 250 -> 25
                distMeters > 400 && i % 3 == 0 -> 25
                else -> 5
            }
            coins.add(CoinItem(nextCoinId++, cx, ground - lift, value))
        }
    }

    fun rawHeightAt(x: Float): Float {
        val fIdx = x / cacheStep - minIndex
        val i0 = fIdx.toInt()
        if (i0 < 0) return 0f
        if (i0 >= heights.size - 1) {
            return baseWaveHeight(x)
        }
        val t = fIdx - i0
        return heights[i0] + (heights[i0 + 1] - heights[i0]) * t
    }

    fun sampleAt(x: Float, queryY: Float = Float.NaN): TerrainSample {
        // Check bridges first (bridges sit slightly over valleys)
        for (i in bridges.indices) {
            val b = bridges[i]
            if (x >= b.startX && x <= b.endX) {
                val y = b.yAt(x)
                val eps = 8f
                val slope = (b.yAt((x + eps).coerceAtMost(b.endX)) - b.yAt((x - eps).coerceAtLeast(b.startX))) / (eps * 2f)
                val len = sqrt(slope * slope + 1f)
                return TerrainSample(y, slope / len, -1f / len, SurfaceKind.BRIDGE, 1.05f)
            }
        }

        // Check ramps
        for (i in ramps.indices) {
            val r = ramps[i]
            if (x >= r.startX && x <= r.endX) {
                val y = r.yAt(x)
                val eps = 8f
                val slope = (r.yAt((x + eps).coerceAtMost(r.endX)) - r.yAt((x - eps).coerceAtLeast(r.startX))) / (eps * 2f)
                val len = sqrt(slope * slope + 1f)
                return TerrainSample(y, slope / len, -1f / len, SurfaceKind.RAMP, 1.15f)
            }
        }

        // Check gaps
        for (i in gaps.indices) {
            val g = gaps[i]
            if (x > g.startX && x < g.endX) {
                return TerrainSample(g.floorY, 0f, -1f, SurfaceKind.GAP, 1.0f)
            }
        }

        var y = rawHeightAt(x)
        val eps = 6f
        val yL = rawHeightAt(x - eps)
        val yR = rawHeightAt(x + eps)

        // Subtle rock bump collision on ground
        for (i in rocks.indices) {
            val rock = rocks[i]
            val dx = x - rock.x
            if (abs(dx) < rock.radius) {
                val bump = sqrt((rock.radius * rock.radius - dx * dx).coerceAtLeast(0f)) * rock.squash * 0.72f
                y -= bump
            }
        }

        val slope = (yR - yL) / (eps * 2f)
        val len = sqrt(slope * slope + 1f)
        return TerrainSample(
            y = y,
            normalX = slope / len,
            normalY = -1f / len,
            surface = SurfaceKind.NORMAL,
            gripMult = world.surfaceGrip
        )
    }

    fun visibleRange(minX: Float, maxX: Float): Pair<Int, Int> {
        val i0 = (minX / cacheStep - minIndex).toInt().coerceIn(0, (heights.size - 1).coerceAtLeast(0))
        val i1 = (maxX / cacheStep - minIndex).toInt().coerceIn(0, (heights.size - 1).coerceAtLeast(0))
        return i0 to i1
    }

    fun worldXForIndex(index: Int): Float = (index + minIndex) * cacheStep
    fun heightForIndex(index: Int): Float = heights[index]
}

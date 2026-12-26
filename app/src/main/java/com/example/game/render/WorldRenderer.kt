package com.example.game.render

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.engine.DecoKind
import com.example.game.engine.PIXELS_PER_METER
import com.example.game.engine.PhysicsEngine
import com.example.game.engine.TerrainGenerator
import com.example.game.model.WorldSpec
import com.example.game.model.WorldTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private val coinTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.rgb(66, 32, 6)
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    textSize = 13f
}

private val popupTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    textSize = 26f
    setShadowLayer(6f, 0f, 3f, android.graphics.Color.argb(180, 0, 0, 0))
}

private val distancePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = android.graphics.Color.WHITE
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    textSize = 16f
}

fun DrawScope.drawWorldScene(
    physics: PhysicsEngine,
    zoom: Float,
    timeSec: Float
) {
    val world = physics.world
    val terrain = physics.terrain

    // 1. Vibrant Sky Gradient Backdrop
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(world.skyTop, world.skyBottom),
            startY = 0f,
            endY = size.height
        ),
        size = size
    )

    // 2. Parallax Sun / Glow / Clouds / Mountains
    drawParallaxBackground(world, physics.cameraX, timeSec)

    // 3. World-Space Camera Transform
    val shakeX = if (physics.shakeIntensity > 0.2f) sin(timeSec * 63f) * physics.shakeIntensity else 0f
    val shakeY = if (physics.shakeIntensity > 0.2f) cos(timeSec * 57f) * physics.shakeIntensity * 0.7f else 0f

    val viewCenterX = size.width * 0.5f
    val viewCenterY = size.height * 0.56f
    val minVisX = physics.cameraX - (viewCenterX / zoom) - 180f
    val maxVisX = physics.cameraX + (viewCenterX / zoom) + 180f
    val bottomWorldY = physics.cameraY + ((size.height - viewCenterY) / zoom) + 280f

    withTransform({
        translate(left = viewCenterX + shakeX, top = viewCenterY + shakeY)
        scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
        translate(left = -physics.cameraX, top = -physics.cameraY)
    }) {
        // Behind-terrain decorations
        drawDecorations(terrain, minVisX, maxVisX, world)

        // Distance markers every 100m
        drawDistanceMarkers(terrain, minVisX, maxVisX)

        // Finish Gate (non-Endless modes)
        if (!terrain.isEndless && terrain.finishX in minVisX..maxVisX) {
            val fy = terrain.rawHeightAt(terrain.finishX)
            drawFinishGate(terrain.finishX, fy)
        }

        // Continuous textured terrain polygon + bold top cap
        drawTerrainPolygon(terrain, minVisX, maxVisX, bottomWorldY, world)

        // Wooden Bridges
        drawBridges(terrain, minVisX, maxVisX)

        // Launch Ramps
        drawRamps(terrain, minVisX, maxVisX)

        // Bumpy Rocks
        drawRocks(terrain, minVisX, maxVisX, world)

        // Moving Obstacles / Crushers
        drawMovingObstacles(terrain, minVisX, maxVisX, timeSec)

        // Collectibles: Coins & Fuel Jerrycans
        drawCoins(terrain, minVisX, maxVisX, timeSec)
        drawFuels(terrain, minVisX, maxVisX, timeSec)

        // The Player's Vehicle!
        drawVehicleEntity(
            spec = physics.vehicle,
            chassisX = physics.x,
            chassisY = physics.y,
            chassisAngleRad = physics.angle,
            rearWheelX = physics.rearWheelX,
            rearWheelY = physics.rearWheelY,
            frontWheelX = physics.frontWheelX,
            frontWheelY = physics.frontWheelY,
            rearWheelRotRad = physics.rearWheelRot,
            frontWheelRotRad = physics.frontWheelRot
        )

        // Particles
        for (i in physics.particles.indices) {
            val p = physics.particles[i]
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            drawCircle(
                color = p.color.copy(alpha = alpha * p.color.alpha),
                radius = p.radius.coerceAtLeast(1f),
                center = Offset(p.x, p.y)
            )
        }

        // Floating Stunt / Coin Popups
        for (i in physics.popups.indices) {
            val pop = physics.popups[i]
            val alpha = ((pop.life / pop.maxLife) * 1.3f).coerceIn(0f, 1f)
            popupTextPaint.color = android.graphics.Color.argb(
                (alpha * 255).toInt(),
                (pop.color.red * 255).toInt(),
                (pop.color.green * 255).toInt(),
                (pop.color.blue * 255).toInt()
            )
            drawContext.canvas.nativeCanvas.drawText(pop.text, pop.x, pop.y, popupTextPaint)
        }
    }

    // 4. Atmospheric foreground overlays (Snowfall / Volcanic Embers / Desert Wind streaks)
    drawWeatherOverlay(world, timeSec)
}

fun DrawScope.drawWorldThumbnail(world: WorldSpec, seed: Int) {
    drawRect(
        brush = Brush.verticalGradient(listOf(world.skyTop, world.skyBottom)),
        size = size
    )
    // Sun / moon
    drawCircle(
        color = if (world.theme == WorldTheme.VOLCANO_VALLEY) Color(0xFFFF6D00) else Color(0xBBFFF59D),
        radius = size.height * 0.22f,
        center = Offset(size.width * 0.78f, size.height * 0.28f)
    )
    // Far ridge
    val farPath = Path().apply {
        moveTo(0f, size.height)
        for (x in 0..8) {
            val px = x / 8f * size.width
            val py = size.height * (0.48f + sin(x * 0.9f + seed) * 0.14f)
            lineTo(px, py)
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(farPath, world.hillFar)

    // Foreground rolling track
    val fgPath = Path().apply {
        moveTo(0f, size.height)
        for (x in 0..10) {
            val px = x / 10f * size.width
            val py = size.height * (0.68f + sin(x * 0.8f + seed * 1.7f) * 0.12f)
            lineTo(px, py)
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(fgPath, world.terrainFillTop)
    val capPath = Path().apply {
        for (x in 0..10) {
            val px = x / 10f * size.width
            val py = size.height * (0.68f + sin(x * 0.8f + seed * 1.7f) * 0.12f)
            if (x == 0) moveTo(px, py) else lineTo(px, py)
        }
    }
    drawPath(capPath, world.terrainCap, style = Stroke(width = 6f, cap = StrokeCap.Round))
}

private fun DrawScope.drawParallaxBackground(world: WorldSpec, camX: Float, timeSec: Float) {
    val w = size.width
    val h = size.height

    // Celestial orb
    val sunColor = when (world.theme) {
        WorldTheme.VOLCANO_VALLEY -> Color(0xFFFF5722)
        WorldTheme.DESERT_STORM -> Color(0xFFFFE082)
        WorldTheme.SNOW_MOUNTAIN -> Color(0xFFF0F9FF)
        else -> Color(0xFFFFF59D)
    }
    val sunX = w * 0.78f
    val sunY = h * 0.22f
    drawCircle(sunColor.copy(alpha = 0.22f), radius = h * 0.24f, center = Offset(sunX, sunY))
    drawCircle(sunColor.copy(alpha = 0.90f), radius = h * 0.10f, center = Offset(sunX, sunY))

    // Fluffy stylized clouds
    val cloudColor = when (world.theme) {
        WorldTheme.VOLCANO_VALLEY -> Color(0x553B1D1D)
        WorldTheme.DESERT_STORM -> Color(0x66FFE8B6)
        else -> Color(0xBBFFFFFF)
    }
    for (i in 0..5) {
        val speedOffset = (camX * 0.045f + timeSec * 8f)
        val cx = ((i * 310f - speedOffset) % (w + 340f) + (w + 340f)) % (w + 340f) - 170f
        val cy = h * (0.14f + (i % 3) * 0.09f)
        val cw = 90f + (i % 3) * 32f
        drawRoundRect(cloudColor, Offset(cx, cy), Size(cw, 26f), CornerRadius(18f, 18f))
        drawCircle(cloudColor, radius = 22f, center = Offset(cx + cw * 0.3f, cy))
        drawCircle(cloudColor, radius = 17f, center = Offset(cx + cw * 0.65f, cy + 2f))
    }

    // Far parallax mountains
    drawParallaxRidge(world.hillFar, camX * 0.08f, h * 0.62f, 95f, 0.0042f, 1.1f)
    // Mid parallax hills
    drawParallaxRidge(world.hillMid, camX * 0.18f, h * 0.74f, 68f, 0.0068f, 2.7f)
}

private fun DrawScope.drawParallaxRidge(
    color: Color,
    offsetX: Float,
    baseY: Float,
    amp: Float,
    freq: Float,
    phase: Float
) {
    val path = Path()
    path.moveTo(0f, size.height)
    val step = 36f
    var x = 0f
    while (x <= size.width + step) {
        val wx = x + offsetX
        val y = baseY + sin(wx * freq + phase) * amp + cos(wx * freq * 2.1f) * (amp * 0.32f)
        path.lineTo(x, y)
        x += step
    }
    path.lineTo(size.width, size.height)
    path.close()
    drawPath(path, color)
}

private fun DrawScope.drawTerrainPolygon(
    terrain: TerrainGenerator,
    minX: Float,
    maxX: Float,
    bottomY: Float,
    world: WorldSpec
) {
    val (i0, i1) = terrain.visibleRange(minX, maxX)
    if (i1 <= i0) return

    val fillPath = Path()
    val capPath = Path()
    val firstX = terrain.worldXForIndex(i0)
    fillPath.moveTo(firstX, bottomY)
    for (i in i0..i1) {
        val px = terrain.worldXForIndex(i)
        val py = terrain.heightForIndex(i)
        fillPath.lineTo(px, py)
        if (i == i0) capPath.moveTo(px, py) else capPath.lineTo(px, py)
    }
    val lastX = terrain.worldXForIndex(i1)
    fillPath.lineTo(lastX, bottomY)
    fillPath.close()

    drawPath(
        path = fillPath,
        brush = Brush.verticalGradient(
            colors = listOf(world.terrainFillTop, world.terrainFillBottom),
            startY = -200f,
            endY = 480f
        )
    )

    // Bold shaded topsoil / grass / snow / magma crust cap
    drawPath(capPath, Color(0x55000000), style = Stroke(width = 24f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(capPath, world.terrainCap, style = Stroke(width = 16f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(capPath, Color(0x44FFFFFF), style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Draw gaps visually as dark abyss / sky void cuts
    for (g in terrain.gaps) {
        if (g.endX < minX || g.startX > maxX) continue
        val topY = terrain.rawHeightAt(g.startX) - 22f
        val gapBrush = Brush.verticalGradient(
            colors = listOf(world.skyBottom.copy(alpha = 0.92f), Color(0xFF0A1424)),
            startY = topY,
            endY = g.floorY
        )
        drawRect(gapBrush, topLeft = Offset(g.startX, topY), size = Size(g.endX - g.startX, g.floorY - topY + 260f))
    }
}

private fun DrawScope.drawBridges(terrain: TerrainGenerator, minX: Float, maxX: Float) {
    for (b in terrain.bridges) {
        if (b.endX < minX || b.startX > maxX) continue
        // Suspension cables
        val postTop = 58f
        drawLine(Color(0xFF5C3A21), Offset(b.startX, b.startY), Offset(b.startX, b.startY - postTop), strokeWidth = 10f)
        drawLine(Color(0xFF5C3A21), Offset(b.endX, b.endY), Offset(b.endX, b.endY - postTop), strokeWidth = 10f)
        val cablePath = Path().apply {
            moveTo(b.startX, b.startY - postTop + 6f)
            val steps = 10
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val cx = b.startX + (b.endX - b.startX) * t
                val cy = b.yAt(cx) - (postTop - 6f) * (1f - sin(t * PI).toFloat() * 0.65f)
                lineTo(cx, cy)
            }
        }
        drawPath(cablePath, Color(0xFF3E2723), style = Stroke(width = 4f))

        // Wooden planks
        val plankStep = 26f
        var x = b.startX
        while (x < b.endX) {
            val y = b.yAt(x)
            drawRoundRect(
                color = Color(0xFFB46927),
                topLeft = Offset(x, y - 3f),
                size = Size(22f, 13f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawLine(Color(0xFF6B3810), Offset(x, y + 6f), Offset(x + 22f, y + 6f), strokeWidth = 2f)
            x += plankStep
        }
    }
}

private fun DrawScope.drawRamps(terrain: TerrainGenerator, minX: Float, maxX: Float) {
    for (r in terrain.ramps) {
        if (r.endX < minX || r.startX > maxX) continue
        val path = Path().apply {
            moveTo(r.startX, r.baseY + 14f)
            val segs = 12
            for (i in 0..segs) {
                val t = i.toFloat() / segs
                val px = r.startX + (r.endX - r.startX) * t
                lineTo(px, r.yAt(px))
            }
            lineTo(r.endX, r.baseY + 38f)
            close()
        }
        drawPath(path, Color(0xFF9A3412))
        val deck = Path().apply {
            for (i in 0..12) {
                val t = i.toFloat() / 12
                val px = r.startX + (r.endX - r.startX) * t
                if (i == 0) moveTo(px, r.yAt(px)) else lineTo(px, r.yAt(px))
            }
        }
        drawPath(deck, Color(0xFFFFC928), style = Stroke(width = 8f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawRocks(terrain: TerrainGenerator, minX: Float, maxX: Float, world: WorldSpec) {
    val rockBase = if (world.theme == WorldTheme.VOLCANO_VALLEY) Color(0xFF3F2B2B) else Color(0xFF64748B)
    val rockHi = if (world.theme == WorldTheme.VOLCANO_VALLEY) Color(0xFF7C2D12) else Color(0xFF94A3B8)
    for (rock in terrain.rocks) {
        if (rock.x < minX - 40f || rock.x > maxX + 40f) continue
        drawOval(
            color = rockBase,
            topLeft = Offset(rock.x - rock.radius, rock.y - rock.radius * rock.squash),
            size = Size(rock.radius * 2f, rock.radius * 1.4f * rock.squash)
        )
        drawOval(
            color = rockHi,
            topLeft = Offset(rock.x - rock.radius * 0.65f, rock.y - rock.radius * rock.squash * 0.8f),
            size = Size(rock.radius * 0.9f, rock.radius * 0.55f * rock.squash)
        )
    }
}

private fun DrawScope.drawMovingObstacles(terrain: TerrainGenerator, minX: Float, maxX: Float, timeSec: Float) {
    for (obs in terrain.movingObstacles) {
        if (obs.baseX < minX - 100f || obs.baseX > maxX + 100f) continue
        val oy = obs.currentY(timeSec)
        // Guide rail pole
        drawLine(Color(0x88334155), Offset(obs.baseX, obs.baseY - obs.rangeY - 40f), Offset(obs.baseX, obs.baseY + obs.rangeY + 40f), strokeWidth = 6f)
        // Moving block
        val bodyCol = if (obs.isCrusher) Color(0xFFDC2626) else Color(0xFFF59E0B)
        drawRoundRect(
            color = Color(0xFF0F172A),
            topLeft = Offset(obs.baseX - obs.width * 0.5f - 3f, oy - obs.height * 0.5f - 3f),
            size = Size(obs.width + 6f, obs.height + 6f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = bodyCol,
            topLeft = Offset(obs.baseX - obs.width * 0.5f, oy - obs.height * 0.5f),
            size = Size(obs.width, obs.height),
            cornerRadius = CornerRadius(8f, 8f)
        )
        // Hazard stripes
        drawLine(Color(0xFFFFF59D), Offset(obs.baseX - obs.width * 0.35f, oy), Offset(obs.baseX + obs.width * 0.35f, oy), strokeWidth = 5f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawDecorations(terrain: TerrainGenerator, minX: Float, maxX: Float, world: WorldSpec) {
    for (d in terrain.decos) {
        if (d.x < minX - 60f || d.x > maxX + 60f) continue
        val s = d.scale
        when (d.kind) {
            DecoKind.PINE, DecoKind.SNOW_PINE -> {
                drawRect(Color(0xFF5D4037), Offset(d.x - 5f * s, d.y - 26f * s), Size(10f * s, 30f * s))
                val leaf = if (d.kind == DecoKind.SNOW_PINE) Color(0xFF1E5F74) else Color(0xFF1E6E3A)
                val tri = Path().apply {
                    moveTo(d.x, d.y - 84f * s)
                    lineTo(d.x - 28f * s, d.y - 24f * s)
                    lineTo(d.x + 28f * s, d.y - 24f * s)
                    close()
                }
                drawPath(tri, leaf)
                if (d.kind == DecoKind.SNOW_PINE) {
                    val cap = Path().apply {
                        moveTo(d.x, d.y - 84f * s)
                        lineTo(d.x - 14f * s, d.y - 54f * s)
                        lineTo(d.x + 14f * s, d.y - 54f * s)
                        close()
                    }
                    drawPath(cap, Color(0xFFF1F5F9))
                }
            }
            DecoKind.BUSH -> {
                drawCircle(Color(0xFF2E7D32), 18f * s, Offset(d.x, d.y - 10f * s))
                drawCircle(Color(0xFF4CAF50), 13f * s, Offset(d.x - 12f * s, d.y - 6f * s))
                drawCircle(Color(0xFF4CAF50), 12f * s, Offset(d.x + 12f * s, d.y - 6f * s))
            }
            DecoKind.CACTUS -> {
                drawRoundRect(Color(0xFF2E7D32), Offset(d.x - 7f * s, d.y - 58f * s), Size(14f * s, 60f * s), CornerRadius(7f * s, 7f * s))
                drawRoundRect(Color(0xFF388E3C), Offset(d.x - 22f * s, d.y - 40f * s), Size(18f * s, 10f * s), CornerRadius(5f * s, 5f * s))
                drawRoundRect(Color(0xFF388E3C), Offset(d.x + 4f * s, d.y - 34f * s), Size(18f * s, 10f * s), CornerRadius(5f * s, 5f * s))
            }
            DecoKind.VOLCANO_CRYSTAL -> {
                val p = Path().apply {
                    moveTo(d.x, d.y - 46f * s)
                    lineTo(d.x - 14f * s, d.y)
                    lineTo(d.x + 14f * s, d.y)
                    close()
                }
                drawPath(p, Color(0xFFFF6D00))
                drawPath(p, Color(0xFFFFD54F), style = Stroke(width = 2.5f))
            }
            DecoKind.SIGN_ARROW -> {
                drawRect(Color(0xFF475569), Offset(d.x - 3f, d.y - 46f), Size(6f, 48f))
                drawRoundRect(Color(0xFFFACC15), Offset(d.x - 22f, d.y - 58f), Size(44f, 22f), CornerRadius(4f, 4f))
                drawLine(Color(0xFF0F172A), Offset(d.x - 12f, d.y - 47f), Offset(d.x + 12f, d.y - 47f), strokeWidth = 4f, cap = StrokeCap.Round)
            }
            DecoKind.CLOUD_PILLAR -> {
                drawCircle(Color(0xCCFFFFFF), 24f * s, Offset(d.x, d.y + 8f))
                drawCircle(Color(0xAAFFFFFF), 18f * s, Offset(d.x + 18f * s, d.y + 12f))
            }
            DecoKind.BOULDER_DECO -> {
                drawCircle(world.hillMid, 16f * s, Offset(d.x, d.y - 4f))
            }
        }
    }
}

private fun DrawScope.drawDistanceMarkers(terrain: TerrainGenerator, minX: Float, maxX: Float) {
    val startM = ((minX / PIXELS_PER_METER) / 100f).toInt().coerceAtLeast(1) * 100
    val endM = ((maxX / PIXELS_PER_METER) / 100f).toInt() * 100
    var m = startM
    while (m <= endM) {
        val mx = m * PIXELS_PER_METER
        val my = terrain.rawHeightAt(mx)
        drawRect(Color(0xFF475569), Offset(mx - 3f, my - 56f), Size(6f, 58f))
        drawRoundRect(Color(0xFF0F172A), Offset(mx - 28f, my - 78f), Size(56f, 24f), CornerRadius(6f, 6f))
        drawRoundRect(Color(0xFF00D4FF), Offset(mx - 28f, my - 78f), Size(56f, 24f), CornerRadius(6f, 6f), style = Stroke(width = 2.5f))
        drawContext.canvas.nativeCanvas.drawText("${m}m", mx, my - 61f, distancePaint)
        m += 100
    }
}

private fun DrawScope.drawFinishGate(fx: Float, fy: Float) {
    val gateH = 156f
    // Twin towers
    drawRect(Color(0xFFF8FAFC), Offset(fx - 8f, fy - gateH), Size(16f, gateH + 10f))
    // Checkered banner across top
    for (i in 0 until 6) {
        val col = if (i % 2 == 0) Color(0xFF0F172A) else Color(0xFFF8FAFC)
        drawRect(col, Offset(fx - 34f + i * 11.5f, fy - gateH - 22f), Size(11.5f, 22f))
    }
    drawRoundRect(Color(0xFFFFC928), Offset(fx - 36f, fy - gateH - 24f), Size(72f, 26f), CornerRadius(4f, 4f), style = Stroke(width = 3.5f))
}

private fun DrawScope.drawCoins(terrain: TerrainGenerator, minX: Float, maxX: Float, timeSec: Float) {
    for (c in terrain.coins) {
        if (c.collected || c.x < minX - 24f || c.x > maxX + 24f) continue
        val bob = sin(timeSec * 4.5f + c.x * 0.04f) * 3.5f
        val r = when {
            c.value >= 100 -> 17f
            c.value >= 25 -> 15.5f
            else -> 14f
        }
        val color = when {
            c.value >= 100 -> Color(0xFFF97316)
            c.value >= 25 -> Color(0xFFFFEB3B)
            else -> Color(0xFFFFC107)
        }
        val spinX = (0.76f + 0.24f * cos(timeSec * 3.8f + c.id * 0.6f))
        withTransform({
            translate(c.x, c.y + bob)
            scale(scaleX = spinX, scaleY = 1f, pivot = Offset.Zero)
        }) {
            drawCircle(Color(0xFFB45309), radius = r, center = Offset.Zero)
            drawCircle(color, radius = r * 0.84f, center = Offset.Zero)
            drawCircle(Color(0x55FFFFFF), radius = r * 0.45f, center = Offset(-r * 0.22f, -r * 0.24f))
            drawContext.canvas.nativeCanvas.drawText("${c.value}", 0f, 4.5f, coinTextPaint)
        }
    }
}

private fun DrawScope.drawFuels(terrain: TerrainGenerator, minX: Float, maxX: Float, timeSec: Float) {
    for (f in terrain.fuels) {
        if (f.collected || f.x < minX - 30f || f.x > maxX + 30f) continue
        val bob = sin(timeSec * 5f + f.id) * 5f
        val pulse = 1f + sin(timeSec * 6.5f) * 0.08f
        withTransform({
            translate(f.x, f.y + bob)
            scale(pulse, pulse, pivot = Offset.Zero)
        }) {
            // Glow aura
            drawCircle(Color(0x44EF4444), radius = 26f, center = Offset.Zero)
            // Jerrycan body
            drawRoundRect(Color(0xFF7F1D1D), Offset(-14f, -15f), Size(28f, 32f), CornerRadius(5f, 5f))
            drawRoundRect(Color(0xFFEF4444), Offset(-12f, -13f), Size(24f, 28f), CornerRadius(4f, 4f))
            // Handle & spout
            drawRoundRect(Color(0xFF991B1B), Offset(-9f, -20f), Size(12f, 6f), CornerRadius(2f, 2f))
            drawRoundRect(Color(0xFFFACC15), Offset(5f, -20f), Size(7f, 8f), CornerRadius(2f, 2f))
            // White lightning / fuel cross emblem
            drawLine(Color.White, Offset(-6f, -4f), Offset(6f, 8f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(6f, -4f), Offset(-6f, 8f), strokeWidth = 3f, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawWeatherOverlay(world: WorldSpec, timeSec: Float) {
    val w = size.width
    val h = size.height
    when (world.theme) {
        WorldTheme.SNOW_MOUNTAIN -> {
            for (i in 0..22) {
                val sx = ((i * 97f - timeSec * (28f + i % 4 * 12f)) % w + w) % w
                val sy = ((i * 63f + timeSec * (62f + i % 5 * 14f)) % h + h) % h
                drawCircle(Color(0xAAFFFFFF), radius = 2.2f + (i % 3) * 1.1f, center = Offset(sx, sy))
            }
        }
        WorldTheme.VOLCANO_VALLEY -> {
            for (i in 0..18) {
                val sx = ((i * 113f + sin(timeSec + i) * 28f) % w + w) % w
                val sy = ((h - (timeSec * (54f + i % 4 * 18f) + i * 71f) % h) + h) % h
                drawCircle(Color(0xCCFF8F00), radius = 2.0f + (i % 3), center = Offset(sx, sy))
            }
        }
        WorldTheme.DESERT_STORM -> {
            for (i in 0..8) {
                val sx = ((w - (timeSec * (260f + i * 45f) + i * 190f) % (w + 180f)) + (w + 180f)) % (w + 180f) - 90f
                val sy = (floor(i * 0.13f * h) + 30f) % h
                drawLine(Color(0x33FFE082), Offset(sx, sy), Offset(sx + 68f, sy + 6f), strokeWidth = 2.5f, cap = StrokeCap.Round)
            }
        }
        else -> Unit
    }
}

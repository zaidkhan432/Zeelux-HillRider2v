package com.example.game.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.model.VehicleBodyStyle
import com.example.game.model.VehicleCategory
import com.example.game.model.VehicleSpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawVehicleEntity(
    spec: VehicleSpec,
    chassisX: Float,
    chassisY: Float,
    chassisAngleRad: Float,
    rearWheelX: Float,
    rearWheelY: Float,
    frontWheelX: Float,
    frontWheelY: Float,
    rearWheelRotRad: Float,
    frontWheelRotRad: Float,
    headBob: Float = 0f,
    revPulse: Float = 0f
) {
    val cosA = cos(chassisAngleRad)
    val sinA = sin(chassisAngleRad)
    val halfWB = spec.wheelBase * 0.5f

    val rearMountX = chassisX - cosA * halfWB
    val rearMountY = chassisY - sinA * halfWB + 6f
    val frontMountX = chassisX + cosA * halfWB
    val frontMountY = chassisY + sinA * halfWB + 6f

    // 1. Suspension struts & coil springs (drawn behind chassis & wheels)
    drawSuspensionStrut(
        start = Offset(rearMountX, rearMountY),
        end = Offset(rearWheelX, rearWheelY),
        color = spec.accentColor,
        isMonster = spec.category == VehicleCategory.MONSTER_TRUCK
    )
    drawSuspensionStrut(
        start = Offset(frontMountX, frontMountY),
        end = Offset(frontWheelX, frontWheelY),
        color = spec.accentColor,
        isMonster = spec.category == VehicleCategory.MONSTER_TRUCK
    )

    // 2. Chassis + driver rendered in rotated local chassis space
    val angleDeg = Math.toDegrees(chassisAngleRad.toDouble()).toFloat()
    withTransform({
        translate(left = chassisX, top = chassisY + revPulse * 1.4f)
        rotate(degrees = angleDeg, pivot = Offset.Zero)
    }) {
        when (spec.category) {
            VehicleCategory.MOTORBIKE -> drawMotorbikeBody(spec, headBob)
            VehicleCategory.CAR -> drawCarBody(spec, headBob)
            VehicleCategory.MONSTER_TRUCK -> drawMonsterTruckBody(spec, headBob)
        }
    }

    // 3. Wheels drawn on top so knobby treads pop cleanly!
    val isMonster = spec.category == VehicleCategory.MONSTER_TRUCK
    val isBike = spec.category == VehicleCategory.MOTORBIKE
    drawWheel(
        center = Offset(rearWheelX, rearWheelY),
        radius = spec.wheelRadius,
        rotRad = rearWheelRotRad,
        rimColor = spec.rimColor,
        accentColor = spec.accentColor,
        treadCount = if (isMonster) 14 else if (isBike) 10 else 12,
        thickTire = isMonster
    )
    drawWheel(
        center = Offset(frontWheelX, frontWheelY),
        radius = spec.wheelRadius,
        rotRad = frontWheelRotRad,
        rimColor = spec.rimColor,
        accentColor = spec.accentColor,
        treadCount = if (isMonster) 14 else if (isBike) 10 else 12,
        thickTire = isMonster
    )
}

fun DrawScope.drawVehiclePreview(
    spec: VehicleSpec,
    centerX: Float,
    groundY: Float,
    scale: Float,
    idleTimeSec: Float,
    revAmount: Float = 0f
) {
    val bounce = sin(idleTimeSec * (3.2f + revAmount * 14f)) * (2.2f + revAmount * 3.5f)
    val wheelR = spec.wheelRadius
    val rideH = spec.suspensionRestLength * 0.85f
    val chassisYLocal = -(wheelR + rideH) + bounce
    val halfWB = spec.wheelBase * 0.5f
    val wheelRot = idleTimeSec * revAmount * 16f

    // Subtle soft shadow oval on garage floor
    drawOval(
        color = Color(0x66000000),
        topLeft = Offset(centerX - spec.chassisWidth * 0.62f * scale, groundY - 9f * scale),
        size = Size(spec.chassisWidth * 1.24f * scale, 18f * scale)
    )

    withTransform({
        translate(left = centerX, top = groundY)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        drawVehicleEntity(
            spec = spec,
            chassisX = 0f,
            chassisY = chassisYLocal,
            chassisAngleRad = -revAmount * 0.09f + sin(idleTimeSec * 2.1f) * 0.015f,
            rearWheelX = -halfWB,
            rearWheelY = -wheelR,
            frontWheelX = halfWB,
            frontWheelY = -wheelR,
            rearWheelRotRad = wheelRot,
            frontWheelRotRad = wheelRot,
            headBob = sin(idleTimeSec * 5f) * 1.5f,
            revPulse = sin(idleTimeSec * 28f) * revAmount
        )
    }
}

private fun DrawScope.drawSuspensionStrut(
    start: Offset,
    end: Offset,
    color: Color,
    isMonster: Boolean
) {
    val strokeW = if (isMonster) 6.5f else 4.2f
    // Outer metal shock body
    drawLine(Color(0xFF1E293B), start, end, strokeWidth = strokeW + 3f, cap = StrokeCap.Round)
    drawLine(Color(0xFFCBD5E1), start, end, strokeWidth = strokeW * 0.65f, cap = StrokeCap.Round)

    // Zig-zag coil spring around midpoint
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val nx = -dy / len
    val ny = dx / len
    val springPath = Path()
    val coils = if (isMonster) 5 else 4
    springPath.moveTo(start.x, start.y)
    for (i in 1..coils * 2) {
        val t = 0.14f + (i.toFloat() / (coils * 2)) * 0.68f
        val side = if (i % 2 == 0) 1f else -1f
        val amp = if (isMonster) 7.5f else 4.8f
        springPath.lineTo(start.x + dx * t + nx * side * amp, start.y + dy * t + ny * side * amp)
    }
    springPath.lineTo(end.x, end.y)
    drawPath(springPath, color = color, style = Stroke(width = if (isMonster) 3.6f else 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.drawWheel(
    center: Offset,
    radius: Float,
    rotRad: Float,
    rimColor: Color,
    accentColor: Color,
    treadCount: Int,
    thickTire: Boolean
) {
    val angleDeg = Math.toDegrees(rotRad.toDouble()).toFloat()
    rotate(degrees = angleDeg, pivot = center) {
        // Outer tire rubber
        drawCircle(Color(0xFF0F172A), radius = radius, center = center)
        drawCircle(Color(0xFF1F2937), radius = radius * 0.90f, center = center)

        // Knobby tread teeth around circumference
        val knobR = radius * (if (thickTire) 0.15f else 0.11f)
        for (i in 0 until treadCount) {
            val a = (i * 2f * PI / treadCount).toFloat()
            val tx = center.x + cos(a) * (radius - knobR * 0.25f)
            val ty = center.y + sin(a) * (radius - knobR * 0.25f)
            drawCircle(Color(0xFF0B111C), radius = knobR, center = Offset(tx, ty))
        }

        // Rim outer ring
        val rimR = radius * (if (thickTire) 0.48f else 0.56f)
        drawCircle(rimColor, radius = rimR, center = center)
        drawCircle(Color(0xFF1E293B), radius = rimR * 0.80f, center = center)

        // Alloy spokes (5)
        for (i in 0 until 5) {
            val a = (i * 2f * PI / 5f).toFloat()
            drawLine(
                color = rimColor,
                start = center,
                end = Offset(center.x + cos(a) * rimR * 0.84f, center.y + sin(a) * rimR * 0.84f),
                strokeWidth = radius * 0.14f,
                cap = StrokeCap.Round
            )
        }

        // Glowing center lug cap
        drawCircle(accentColor, radius = rimR * 0.28f, center = center)
        drawCircle(Color(0xFF0F172A), radius = rimR * 0.12f, center = center)
    }
}

private fun DrawScope.drawDriver(
    headX: Float,
    headY: Float,
    helmetColor: Color,
    visorColor: Color,
    suitColor: Color,
    leanForward: Boolean = false
) {
    // Scarf streaming behind helmet
    val scarf = Path().apply {
        moveTo(headX - 8f, headY + 12f)
        quadraticTo(headX - 24f, headY + 14f, headX - 36f, headY + 8f)
        lineTo(headX - 32f, headY + 18f)
        quadraticTo(headX - 20f, headY + 21f, headX - 6f, headY + 17f)
        close()
    }
    drawPath(scarf, Color(0xFFFF5A1F))

    // Torso
    val torsoShift = if (leanForward) 6f else 0f
    drawLine(
        color = suitColor,
        start = Offset(headX - torsoShift, headY + 28f),
        end = Offset(headX, headY + 11f),
        strokeWidth = 11f,
        cap = StrokeCap.Round
    )
    // Helmet
    drawCircle(Color(0xFF0F172A), radius = 12.8f, center = Offset(headX, headY))
    drawCircle(helmetColor, radius = 11f, center = Offset(headX, headY))
    // Visor goggles
    drawRoundRect(
        color = visorColor,
        topLeft = Offset(headX + 1f, headY - 5f),
        size = Size(10.5f, 7f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    // Gloss shine
    drawCircle(Color(0x66FFFFFF), radius = 2.8f, center = Offset(headX - 4f, headY - 5f))
}

private fun DrawScope.drawMotorbikeBody(spec: VehicleSpec, headBob: Float) {
    val isSports = spec.bodyStyle == VehicleBodyStyle.SPORTS_BIKE || spec.bodyStyle == VehicleBodyStyle.SUPER_BIKE
    val isHeavy = spec.bodyStyle == VehicleBodyStyle.HEAVY_BIKE

    // Rider on bike
    drawDriver(
        headX = if (isSports) 2f else -6f,
        headY = -44f + headBob,
        helmetColor = spec.accentColor,
        visorColor = Color(0xFF0EA5E9),
        suitColor = spec.secondaryColor,
        leanForward = isSports
    )

    // Exhaust pipe
    drawLine(
        color = Color(0xFF64748B),
        start = Offset(-4f, 6f),
        end = Offset(-42f, -4f),
        strokeWidth = if (isHeavy) 9f else 6.5f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFFCBD5E1),
        start = Offset(-20f, 2f),
        end = Offset(-42f, -4f),
        strokeWidth = 2.5f,
        cap = StrokeCap.Round
    )

    // Frame tube
    drawLine(Color(0xFF0F172A), Offset(-34f, 6f), Offset(32f, -12f), strokeWidth = 10f, cap = StrokeCap.Round)
    drawLine(spec.secondaryColor, Offset(-34f, 6f), Offset(32f, -12f), strokeWidth = 6f, cap = StrokeCap.Round)

    // Sculpted fairing / fuel tank
    val tankPath = Path().apply {
        moveTo(-36f, -12f)
        lineTo(-8f, -14f)
        lineTo(14f, -24f)
        lineTo(if (isSports) 44f else 36f, -16f)
        lineTo(30f, -2f)
        lineTo(-22f, 2f)
        close()
    }
    drawPath(tankPath, spec.primaryColor)
    drawPath(tankPath, Color(0xFF0F172A), style = Stroke(width = 2.5f, join = StrokeJoin.Round))

    // Accent racing stripe
    drawLine(spec.accentColor, Offset(-12f, -10f), Offset(28f, -15f), strokeWidth = 4.2f, cap = StrokeCap.Round)

    // Seat
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(-26f, -17f),
        size = Size(24f, 8f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Handlebar
    drawLine(Color(0xFFCBD5E1), Offset(20f, -16f), Offset(12f, -30f), strokeWidth = 4.5f, cap = StrokeCap.Round)

    // Headlight glow
    drawCircle(Color(0xFFFFF59D), radius = 5.5f, center = Offset(if (isSports) 43f else 35f, -14f))
}

private fun DrawScope.drawCarBody(spec: VehicleSpec, headBob: Float) {
    val hw = spec.chassisWidth * 0.5f
    val hh = spec.chassisHeight * 0.5f
    val isSports = spec.bodyStyle == VehicleBodyStyle.SPORTS_CAR
    val isRally = spec.bodyStyle == VehicleBodyStyle.RALLY_CAR
    val isJeep = spec.bodyStyle == VehicleBodyStyle.JEEP

    // Driver visible inside cabin
    drawDriver(
        headX = -6f,
        headY = -hh - (if (isSports) 10f else 18f) + headBob * 0.6f,
        helmetColor = Color(0xFFF8FAFC),
        visorColor = Color(0xFF0F172A),
        suitColor = spec.accentColor
    )

    // Roll cage or roof depending on car type
    if (isJeep) {
        val cage = Path().apply {
            moveTo(-hw * 0.68f, -hh + 4f)
            lineTo(-hw * 0.55f, -hh - 28f)
            lineTo(hw * 0.16f, -hh - 28f)
            lineTo(hw * 0.34f, -hh + 4f)
        }
        drawPath(cage, Color(0xFF1E293B), style = Stroke(width = 5.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    } else {
        val roof = Path().apply {
            moveTo(-hw * 0.72f, -hh + 4f)
            lineTo(-hw * 0.44f, -hh - (if (isSports) 18f else 24f))
            lineTo(hw * 0.22f, -hh - (if (isSports) 18f else 24f))
            lineTo(hw * 0.48f, -hh + 4f)
            close()
        }
        drawPath(roof, spec.primaryColor)
        drawPath(roof, Color(0xFF0F172A), style = Stroke(width = 2.6f, join = StrokeJoin.Round))
        // Tinted side window
        val win = Path().apply {
            moveTo(-hw * 0.54f, -hh + 1f)
            lineTo(-hw * 0.36f, -hh - (if (isSports) 13f else 18f))
            lineTo(hw * 0.14f, -hh - (if (isSports) 13f else 18f))
            lineTo(hw * 0.34f, -hh + 1f)
            close()
        }
        drawPath(win, Color(0xAA0EA5E9))
    }

    // Rear spoiler on Rally & Sports cars
    if (isRally || isSports) {
        drawLine(Color(0xFF0F172A), Offset(-hw * 0.85f, -hh + 2f), Offset(-hw * 0.96f, -hh - 22f), strokeWidth = 4.5f)
        drawRoundRect(
            color = spec.accentColor,
            topLeft = Offset(-hw * 1.12f, -hh - 26f),
            size = Size(24f, 6.5f),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }

    // Main sculpted lower body
    val bodyPath = Path().apply {
        moveTo(-hw, hh * 0.75f)
        lineTo(-hw, -hh * 0.55f)
        lineTo(-hw * 0.72f, -hh)
        lineTo(hw * 0.70f, -hh * (if (isSports) 0.72f else 0.92f))
        lineTo(hw, -hh * 0.25f)
        lineTo(hw, hh * 0.75f)
        close()
    }
    drawPath(bodyPath, spec.primaryColor)
    drawPath(bodyPath, Color(0xFF0F172A), style = Stroke(width = 3f, join = StrokeJoin.Round))

    // Racing stripe
    drawRoundRect(
        color = spec.accentColor,
        topLeft = Offset(-hw * 0.82f, -4f),
        size = Size(spec.chassisWidth * 0.80f, 7.5f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Skid plate / bottom trim
    drawRoundRect(
        color = spec.secondaryColor,
        topLeft = Offset(-hw + 4f, hh * 0.42f),
        size = Size(spec.chassisWidth - 8f, 9f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Spare wheel / exhaust
    if (isJeep || spec.bodyStyle == VehicleBodyStyle.SUV_4X4) {
        drawCircle(Color(0xFF0F172A), radius = 12f, center = Offset(-hw - 3f, -2f))
        drawCircle(spec.rimColor, radius = 6f, center = Offset(-hw - 3f, -2f))
    }

    // Headlight & tail light
    drawRoundRect(Color(0xFFFFF59D), Offset(hw - 9f, -hh * 0.55f), Size(8f, 9f), CornerRadius(3f, 3f))
    drawRoundRect(Color(0xFFFF3B4E), Offset(-hw + 1f, -hh * 0.55f), Size(7f, 9f), CornerRadius(3f, 3f))
}

private fun DrawScope.drawMonsterTruckBody(spec: VehicleSpec, headBob: Float) {
    val hw = spec.chassisWidth * 0.5f
    val hh = spec.chassisHeight * 0.5f

    // Heavy steel lift frame rails
    drawRoundRect(
        color = Color(0xFF1E293B),
        topLeft = Offset(-hw * 0.86f, hh * 0.45f),
        size = Size(spec.chassisWidth * 0.86f, 15f),
        cornerRadius = CornerRadius(5f, 5f)
    )

    // Twin vertical chrome exhaust stacks behind cab
    drawRoundRect(Color(0xFFCBD5E1), Offset(-24f, -hh - 36f), Size(7f, 38f), CornerRadius(3f, 3f))
    drawRoundRect(Color(0xFF94A3B8), Offset(-14f, -hh - 32f), Size(7f, 34f), CornerRadius(3f, 3f))

    // Cab & driver
    val cab = Path().apply {
        moveTo(-hw * 0.40f, -hh + 2f)
        lineTo(-hw * 0.30f, -hh - 28f)
        lineTo(hw * 0.25f, -hh - 28f)
        lineTo(hw * 0.46f, -hh + 2f)
        close()
    }
    drawPath(cab, spec.primaryColor)
    drawPath(cab, Color(0xFF0F172A), style = Stroke(width = 3f, join = StrokeJoin.Round))

    // Cab roof spotlights
    drawCircle(Color(0xFFFFF59D), radius = 5.5f, center = Offset(hw * 0.14f, -hh - 31f))
    drawCircle(Color(0xFFFFF59D), radius = 5.5f, center = Offset(-hw * 0.06f, -hh - 31f))

    // Window
    val win = Path().apply {
        moveTo(-hw * 0.28f, -hh)
        lineTo(-hw * 0.20f, -hh - 21f)
        lineTo(hw * 0.18f, -hh - 21f)
        lineTo(hw * 0.34f, -hh)
        close()
    }
    drawPath(win, Color(0xCC38BDF8))
    drawDriver(headX = 2f, headY = -hh - 12f + headBob * 0.4f, helmetColor = spec.accentColor, visorColor = Color(0xFF0F172A), suitColor = spec.secondaryColor)

    // Oversized muscular pickup body
    val truckBody = Path().apply {
        moveTo(-hw, hh * 0.55f)
        lineTo(-hw, -hh * 0.85f)
        lineTo(-hw * 0.34f, -hh * 0.85f)
        lineTo(hw * 0.46f, -hh)
        lineTo(hw, -hh * 0.65f)
        lineTo(hw, hh * 0.55f)
        close()
    }
    drawPath(truckBody, spec.primaryColor)
    drawPath(truckBody, Color(0xFF0F172A), style = Stroke(width = 3.2f, join = StrokeJoin.Round))

    // Bold flame/lightning stripe
    val stripe = Path().apply {
        moveTo(-hw * 0.88f, -2f)
        lineTo(hw * 0.88f, -10f)
        lineTo(hw * 0.80f, 3f)
        lineTo(-hw * 0.88f, 9f)
        close()
    }
    drawPath(stripe, spec.accentColor)

    // Massive front bullbar bumper
    drawRoundRect(
        color = Color(0xFFE2E8F0),
        topLeft = Offset(hw - 4f, -8f),
        size = Size(14f, hh * 0.9f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // Headlight
    drawCircle(Color(0xFFFFF59D), radius = 6.5f, center = Offset(hw - 6f, -12f))
}

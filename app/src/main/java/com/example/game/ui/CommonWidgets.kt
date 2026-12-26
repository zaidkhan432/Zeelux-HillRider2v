package com.example.game.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingOrangeDark
import com.example.ui.theme.RussoOneFamily
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TurboGold
import com.example.ui.theme.TurboGoldDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ZeeLuxLogoEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.52f
        val r = minOf(w, h) * 0.42f

        // Outer badge shield glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(ElectricCyan.copy(alpha = 0.35f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.4f
            ),
            radius = r * 1.4f,
            center = Offset(cx, cy)
        )

        // Racing wheel ring
        drawCircle(DeepNavy, radius = r, center = Offset(cx, cy))
        drawCircle(TurboGold, radius = r * 0.92f, center = Offset(cx, cy), style = Stroke(width = r * 0.14f))

        // Tire notches
        for (i in 0 until 12) {
            val a = (i * 2 * PI / 12).toFloat()
            drawCircle(
                color = RacingOrange,
                radius = r * 0.085f,
                center = Offset(cx + cos(a) * r * 0.92f, cy + sin(a) * r * 0.92f)
            )
        }

        // Bold twin mountain peaks inside emblem
        val peak = Path().apply {
            moveTo(cx - r * 0.68f, cy + r * 0.48f)
            lineTo(cx - r * 0.24f, cy - r * 0.38f)
            lineTo(cx + r * 0.02f, cy + r * 0.02f)
            lineTo(cx + r * 0.26f, cy - r * 0.50f)
            lineTo(cx + r * 0.68f, cy + r * 0.48f)
            close()
        }
        drawPath(peak, Brush.verticalGradient(listOf(Color(0xFF34D399), Color(0xFF047857))))

        // Snow caps
        val snow = Path().apply {
            moveTo(cx + r * 0.26f, cy - r * 0.50f)
            lineTo(cx + r * 0.08f, cy - r * 0.18f)
            lineTo(cx + r * 0.24f, cy - r * 0.24f)
            lineTo(cx + r * 0.40f, cy - r * 0.16f)
            close()
        }
        drawPath(snow, Color.White)
    }
}

@Composable
fun ArcadeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    topColor: Color = RacingOrange,
    bottomColor: Color = RacingOrangeDark,
    contentColor: Color = CrispWhite,
    icon: ImageVector? = null,
    height: Dp = 50.dp,
    enabled: Boolean = true,
    testTag: String = ""
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.95f else 1f, label = "btnScale")

    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .scale(scale)
            .heightIn(min = 48.dp)
            .height(height)
            .shadow(elevation = if (pressed) 2.dp else 8.dp, shape = shape)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = if (enabled) listOf(topColor, bottomColor)
                    else listOf(Color(0xFF475569), Color(0xFF334155))
                )
            )
            .border(
                width = 2.dp,
                color = if (enabled) CrispWhite.copy(alpha = 0.42f) else Color(0x44FFFFFF),
                shape = shape
            )
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else Color(0x99FFFFFF),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = if (enabled) contentColor else Color(0xAAFFFFFF),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = RussoOneFamily,
                    fontSize = 16.sp,
                    letterSpacing = 0.8.sp
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CoinPill(
    coins: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xCC0B1C2E))
            .border(1.5.dp, TurboGold.copy(alpha = 0.85f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.MonetizationOn,
            contentDescription = null,
            tint = TurboGold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "%,d".format(coins),
            style = MaterialTheme.typography.labelLarge.copy(
                color = TurboGold,
                fontSize = 14.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
fun StarPill(
    stars: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xCC0B1C2E))
            .border(1.5.dp, ElectricCyan.copy(alpha = 0.75f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            tint = TurboGold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = "$stars",
            style = MaterialTheme.typography.labelLarge.copy(color = CrispWhite, fontSize = 14.sp),
            maxLines = 1
        )
    }
}

@Composable
fun StarRatingRow(
    stars: Int,
    maxStars: Int = 3,
    starSize: Dp = 18.dp
) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        for (i in 1..maxStars) {
            Icon(
                imageVector = if (i <= stars) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (i <= stars) TurboGold else SoftIce.copy(alpha = 0.45f),
                modifier = Modifier.size(starSize)
            )
        }
    }
}

@Composable
fun ScreenHeaderBar(
    title: String,
    coins: Int,
    totalStars: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .testTag("back_button")
                .clip(CircleShape)
                .background(Color(0xCC0B1C2E))
                .border(1.5.dp, BorderGlow, CircleShape)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.desc_back),
                tint = CrispWhite,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge.copy(color = CrispWhite),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.weight(1f))
        StarPill(stars = totalStars)
        Spacer(Modifier.width(8.dp))
        CoinPill(coins = coins)
    }
}

@Composable
fun StatComparisonBar(
    label: String,
    currentValue: Float,
    previewValue: Float = currentValue,
    barColor: Color = ElectricCyan,
    previewColor: Color = TurboGold
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(color = SoftIce, fontSize = 11.sp),
                maxLines = 1
            )
            val pct = (currentValue * 100).toInt()
            val pPct = (previewValue * 100).toInt()
            Text(
                text = if (pPct > pct) "$pct → $pPct" else "$pct",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (pPct > pct) TurboGold else CrispWhite,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MidnightNavy)
        ) {
            if (previewValue > currentValue) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(previewValue.coerceIn(0f, 1f))
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(previewColor.copy(alpha = 0.85f))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(currentValue.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
        }
    }
}

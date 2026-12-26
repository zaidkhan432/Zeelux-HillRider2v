package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ZeeLuxColorScheme = darkColorScheme(
    primary = RacingOrange,
    onPrimary = CrispWhite,
    primaryContainer = RacingOrangeDark,
    onPrimaryContainer = CrispWhite,
    secondary = TurboGold,
    onSecondary = DeepNavy,
    secondaryContainer = TurboGoldDark,
    onSecondaryContainer = DeepNavy,
    tertiary = ElectricCyan,
    onTertiary = DeepNavy,
    background = DeepNavy,
    onBackground = CrispWhite,
    surface = MidnightNavy,
    onSurface = CrispWhite,
    surfaceVariant = SlateBlue,
    onSurfaceVariant = SoftIce,
    outline = BorderGlow,
    error = CrimsonAlert,
    onError = CrispWhite
)

private val ZeeLuxShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ZeeLuxColorScheme,
        typography = Typography,
        shapes = ZeeLuxShapes,
        content = content
    )
}

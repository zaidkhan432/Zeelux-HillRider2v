package com.example.game.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.model.GameMode
import com.example.game.model.GameSaveData
import com.example.game.model.VehicleCatalog
import com.example.game.model.WorldCatalog
import com.example.game.render.drawVehiclePreview
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDark
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.EmeraldBoostDark
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PurpleStunt
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingOrangeDark
import com.example.ui.theme.SoftIce
import com.example.ui.theme.TurboGold
import com.example.ui.theme.TurboGoldDark
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    val pulse by rememberInfiniteTransition(label = "splashPulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    LaunchedEffect(Unit) {
        val steps = 32
        for (i in 1..steps) {
            delay(42)
            progress = i.toFloat() / steps
        }
        delay(120)
        onFinished()
    }

    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_menu) else null
    Box(modifier = Modifier.fillMaxSize().background(DeepNavy)) {
        AsyncImage(
            model = R.drawable.img_hero_menu,
            contentDescription = stringResource(R.string.desc_hero_bg),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x88081828),
                            Color(0xBB0A1C2F),
                            Color(0xE6081422)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier.align(Alignment.Center).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ZeeLuxLogoEmblem(modifier = Modifier.size(96.dp).scale(pulse))
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.brand_name),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = ElectricCyan,
                    letterSpacing = 5.sp,
                    fontSize = 14.sp
                )
            )
            Text(
                text = "HILLRIDER",
                style = MaterialTheme.typography.displayLarge.copy(
                    color = TurboGold,
                    fontSize = 48.sp,
                    letterSpacing = 3.sp
                )
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.titleMedium.copy(color = CrispWhite.copy(alpha = 0.92f)),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .width(240.dp)
                    .height(9.dp)
                    .clip(RoundedCornerShape(50)),
                color = RacingOrange,
                trackColor = MidnightNavy.copy(alpha = 0.85f)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Tuning engines...",
                style = MaterialTheme.typography.labelMedium.copy(color = SoftIce)
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    save: GameSaveData,
    selectedMode: GameMode,
    selectedWorldId: String,
    onSelectMode: (GameMode) -> Unit,
    onPlay: () -> Unit,
    onGarage: () -> Unit,
    onWorlds: () -> Unit,
    onUpgrades: () -> Unit,
    onSettings: () -> Unit
) {
    val activeVehicle = VehicleCatalog.byId(save.selectedVehicleId)
    val activeWorld = WorldCatalog.worldById(selectedWorldId)
    val idleTime by rememberInfiniteTransition(label = "menuIdle").animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(4200), RepeatMode.Restart),
        label = "idlePhase"
    )

    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hero_menu) else null
    Box(modifier = Modifier.fillMaxSize().background(DeepNavy)) {
        AsyncImage(
            model = R.drawable.img_hero_menu,
            contentDescription = stringResource(R.string.desc_hero_bg),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xC8071726),
                            Color(0x78071726),
                            Color(0xB8071726)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top HUD bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ZeeLuxLogoEmblem(modifier = Modifier.size(44.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.brand_name),
                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan, letterSpacing = 3.sp)
                    )
                    Text(
                        text = "HILLRIDER",
                        style = MaterialTheme.typography.headlineLarge.copy(color = TurboGold, fontSize = 22.sp)
                    )
                }
                Spacer(Modifier.weight(1f))
                StarPill(stars = save.totalStars())
                Spacer(Modifier.width(8.dp))
                CoinPill(coins = save.coins)
            }

            // Main asymmetric split body
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // LEFT: Active ride showcase + Mode selector chips
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .padding(end = 16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = activeWorld.name.uppercase(),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = activeWorld.accentColor,
                                letterSpacing = 2.sp
                            )
                        )
                        Text(
                            text = activeVehicle.name,
                            style = MaterialTheme.typography.displayMedium.copy(
                                color = CrispWhite,
                                fontSize = 28.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.tagline),
                            style = MaterialTheme.typography.bodyMedium.copy(color = SoftIce)
                        )
                    }

                    // Live idling vehicle preview right on the menu!
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp)
                    ) {
                        drawVehiclePreview(
                            spec = activeVehicle,
                            centerX = size.width * 0.42f,
                            groundY = size.height * 0.88f,
                            scale = (size.height / 118f).coerceIn(0.85f, 1.32f),
                            idleTimeSec = idleTime
                        )
                    }

                    // Game Mode Selector Chips (4 playable modes)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GameMode.entries.forEach { mode ->
                            val selected = mode == selectedMode
                            val chipColor = when (mode) {
                                GameMode.ADVENTURE -> EmeraldBoost
                                GameMode.ENDLESS -> ElectricCyan
                                GameMode.TIME_CHALLENGE -> TurboGold
                                GameMode.STUNT_CHALLENGE -> PurpleStunt
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mode_${mode.name.lowercase()}")
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) chipColor.copy(alpha = 0.25f) else Color(0xAA0B1C2E))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) chipColor else BorderGlow.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onSelectMode(mode) }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) chipColor else SoftIce,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // RIGHT: Primary Action Stack (PLAY, GARAGE, WORLDS, UPGRADES, SETTINGS)
                Column(
                    modifier = Modifier
                        .widthIn(min = 215.dp, max = 250.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.End
                ) {
                    ArcadeButton(
                        text = stringResource(R.string.menu_play),
                        onClick = onPlay,
                        topColor = EmeraldBoost,
                        bottomColor = EmeraldBoostDark,
                        icon = Icons.Filled.PlayArrow,
                        height = 54.dp,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "play_button"
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ArcadeButton(
                            text = stringResource(R.string.menu_garage),
                            onClick = onGarage,
                            topColor = ElectricCyan,
                            bottomColor = ElectricCyanDark,
                            contentColor = DeepNavy,
                            icon = Icons.Filled.DirectionsCar,
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                            testTag = "garage_button"
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ArcadeButton(
                            text = stringResource(R.string.menu_worlds),
                            onClick = onWorlds,
                            topColor = TurboGold,
                            bottomColor = TurboGoldDark,
                            contentColor = DeepNavy,
                            icon = Icons.Filled.Public,
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                            testTag = "worlds_button"
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ArcadeButton(
                            text = stringResource(R.string.menu_upgrades),
                            onClick = onUpgrades,
                            topColor = RacingOrange,
                            bottomColor = RacingOrangeDark,
                            icon = Icons.Filled.Build,
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                            testTag = "upgrades_button"
                        )
                        ArcadeButton(
                            text = "",
                            onClick = onSettings,
                            topColor = Color(0xFF335B82),
                            bottomColor = Color(0xFF1A3552),
                            icon = Icons.Filled.Settings,
                            height = 48.dp,
                            modifier = Modifier.width(60.dp),
                            testTag = "settings_button"
                        )
                    }
                }
            }
        }
    }
}

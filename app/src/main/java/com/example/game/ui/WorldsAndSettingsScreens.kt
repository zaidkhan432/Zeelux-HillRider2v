package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.GameMode
import com.example.game.model.GameSaveData
import com.example.game.model.WorldCatalog
import com.example.game.model.WorldSpec
import com.example.game.render.drawWorldThumbnail
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDark
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.EmeraldBoostDark
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.PurpleStunt
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.SlateBlue
import com.example.ui.theme.SoftIce
import com.example.ui.theme.SurfaceOverlay
import com.example.ui.theme.TurboGold
import com.example.ui.theme.TurboGoldDark

@Composable
fun WorldSelectScreen(
    save: GameSaveData,
    selectedMode: GameMode,
    onSelectWorld: (WorldSpec) -> Unit,
    onUnlockWorld: (WorldSpec) -> Boolean,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepNavy, MidnightNavy, Color(0xFF0A1F33))))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeaderBar(
                title = stringResource(R.string.label_worlds),
                coins = save.coins,
                totalStars = save.totalStars(),
                onBack = onBack
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(WorldCatalog.all, key = { it.id }) { world ->
                    val unlocked = save.isWorldUnlocked(world)
                    val stars = save.starsForWorld(world.id)
                    val bestDist = save.bestDistances[world.id] ?: 0
                    Box(
                        modifier = Modifier
                            .testTag("world_${world.id}")
                            .height(148.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = if (unlocked) 2.dp else 1.5.dp,
                                color = if (unlocked) world.accentColor.copy(0.85f) else BorderGlow,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                if (unlocked) onSelectWorld(world)
                            }
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawWorldThumbnail(world, world.index * 7 + 3)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0x44000000),
                                            Color(0x77071726),
                                            Color(0xE0071726)
                                        )
                                    )
                                )
                        )

                        // Top badges
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(world.accentColor.copy(alpha = 0.88f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = world.difficultyLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = DeepNavy,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            if (unlocked) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Star, null, tint = TurboGold, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "$stars/18",
                                        style = MaterialTheme.typography.labelSmall.copy(color = CrispWhite)
                                    )
                                }
                            } else {
                                Icon(Icons.Filled.Lock, null, tint = TurboGold, modifier = Modifier.size(18.dp))
                            }
                        }

                        // Bottom info / unlock button
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = world.name,
                                style = MaterialTheme.typography.titleLarge.copy(color = CrispWhite, fontSize = 16.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (unlocked) {
                                Text(
                                    text = if (bestDist > 0) "Best: ${bestDist}m • ${selectedMode.title}" else "${world.coinMultiplier}x Coins",
                                    style = MaterialTheme.typography.labelSmall.copy(color = SoftIce),
                                    maxLines = 1
                                )
                            } else {
                                Spacer(Modifier.height(4.dp))
                                ArcadeButton(
                                    text = "%,d".format(world.unlockCoinPrice),
                                    onClick = { onUnlockWorld(world) },
                                    enabled = save.coins >= world.unlockCoinPrice,
                                    topColor = TurboGold,
                                    bottomColor = TurboGoldDark,
                                    contentColor = DeepNavy,
                                    icon = Icons.Filled.MonetizationOn,
                                    height = 48.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "unlock_world_${world.id}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LevelSelectScreen(
    save: GameSaveData,
    worldId: String,
    initialMode: GameMode,
    onLaunchLevel: (String, String, GameMode) -> Unit,
    onBack: () -> Unit
) {
    val world = WorldCatalog.worldById(worldId)
    val levels = remember(worldId) { WorldCatalog.levelsForWorld(worldId) }
    var activeMode by remember(initialMode) { mutableStateOf(initialMode) }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawWorldThumbnail(world, world.index * 11 + 2)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xB8081424), Color(0xCC081424), Color(0xE8081424))))
        )

        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeaderBar(
                title = world.name.uppercase(),
                coins = save.coins,
                totalStars = save.totalStars(),
                onBack = onBack
            )

            // Game mode tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameMode.entries.forEach { mode ->
                    val selected = mode == activeMode
                    val modeColor = when (mode) {
                        GameMode.ADVENTURE -> EmeraldBoost
                        GameMode.ENDLESS -> ElectricCyan
                        GameMode.TIME_CHALLENGE -> TurboGold
                        GameMode.STUNT_CHALLENGE -> PurpleStunt
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) modeColor.copy(0.28f) else SurfaceOverlay)
                            .border(if (selected) 2.dp else 1.dp, if (selected) modeColor else BorderGlow, RoundedCornerShape(12.dp))
                            .clickable { activeMode = mode }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (selected) modeColor else SoftIce,
                                fontSize = 12.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            // 6 Levels grid for this world
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(levels, key = { it.id }) { level ->
                    val stars = save.completedLevels[level.id] ?: 0
                    val targetLine = when (activeMode) {
                        GameMode.ADVENTURE -> "${level.distanceMeters}m Track"
                        GameMode.ENDLESS -> "Endless Hills"
                        GameMode.TIME_CHALLENGE -> "${level.distanceMeters}m in ${level.timeLimitSeconds}s"
                        GameMode.STUNT_CHALLENGE -> "Target: ${level.targetStuntScore} pts"
                    }
                    Column(
                        modifier = Modifier
                            .testTag("level_${level.id}")
                            .height(118.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(SurfaceOverlay)
                            .border(1.5.dp, if (stars > 0) TurboGold.copy(0.8f) else BorderGlow, RoundedCornerShape(16.dp))
                            .clickable { onLaunchLevel(worldId, level.id, activeMode) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(world.accentColor)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "LV ${level.number}",
                                    style = MaterialTheme.typography.labelMedium.copy(color = DeepNavy, fontWeight = FontWeight.Bold)
                                )
                            }
                            StarRatingRow(stars = stars, starSize = 16.dp)
                        }
                        Column {
                            Text(
                                text = level.name,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = CrispWhite,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = targetLine,
                                style = MaterialTheme.typography.labelSmall.copy(color = SoftIce)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "+${level.rewardCoins} coins",
                                style = MaterialTheme.typography.labelSmall.copy(color = TurboGold)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("RACE", style = MaterialTheme.typography.labelMedium.copy(color = EmeraldBoost))
                                Icon(Icons.Filled.PlayArrow, null, tint = EmeraldBoost, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    save: GameSaveData,
    hasAccelerometer: Boolean,
    onMusicVolume: (Float) -> Unit,
    onSfxVolume: (Float) -> Unit,
    onTiltToggle: (Boolean) -> Unit,
    onTiltSensitivity: (Float) -> Unit,
    onCalibrateTilt: () -> Unit,
    onAirButtonsToggle: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DeepNavy, MidnightNavy)))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeaderBar(
                title = stringResource(R.string.label_settings),
                coins = save.coins,
                totalStars = save.totalStars(),
                onBack = onBack
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // LEFT: Audio Settings Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceOverlay)
                        .border(1.5.dp, BorderGlow, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "AUDIO",
                        style = MaterialTheme.typography.titleLarge.copy(color = ElectricCyan)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.MusicNote, null, tint = TurboGold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Music Volume", style = MaterialTheme.typography.titleMedium.copy(color = CrispWhite), modifier = Modifier.weight(1f))
                        Text("${(save.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.copy(color = TurboGold))
                    }
                    Slider(
                        value = save.musicVolume,
                        onValueChange = onMusicVolume,
                        colors = SliderDefaults.colors(thumbColor = TurboGold, activeTrackColor = TurboGold, inactiveTrackColor = SlateBlue)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VolumeUp, null, tint = EmeraldBoost, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Sound Effects", style = MaterialTheme.typography.titleMedium.copy(color = CrispWhite), modifier = Modifier.weight(1f))
                        Text("${(save.sfxVolume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge.copy(color = EmeraldBoost))
                    }
                    Slider(
                        value = save.sfxVolume,
                        onValueChange = onSfxVolume,
                        colors = SliderDefaults.colors(thumbColor = EmeraldBoost, activeTrackColor = EmeraldBoost, inactiveTrackColor = SlateBlue)
                    )
                }

                // RIGHT: Controls & Data Card
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceOverlay)
                        .border(1.5.dp, BorderGlow, RoundedCornerShape(18.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "CONTROLS & DATA",
                        style = MaterialTheme.typography.titleLarge.copy(color = RacingOrange)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Air Rotation Buttons", style = MaterialTheme.typography.titleMedium.copy(color = CrispWhite))
                            Text("Dedicated flip lean buttons", style = MaterialTheme.typography.bodyMedium.copy(color = MutedSteel, fontSize = 11.sp))
                        }
                        Switch(
                            checked = save.showAirButtons,
                            onCheckedChange = onAirButtonsToggle,
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepNavy, checkedTrackColor = ElectricCyan)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.ScreenRotation, null, tint = TurboGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tilt Controls", style = MaterialTheme.typography.titleMedium.copy(color = CrispWhite))
                            }
                            Text(
                                if (hasAccelerometer) "Lean phone to rotate in mid-air" else "No motion sensor detected",
                                style = MaterialTheme.typography.bodyMedium.copy(color = MutedSteel, fontSize = 11.sp)
                            )
                        }
                        Switch(
                            checked = save.tiltControlsEnabled && hasAccelerometer,
                            onCheckedChange = onTiltToggle,
                            enabled = hasAccelerometer,
                            colors = SwitchDefaults.colors(checkedThumbColor = DeepNavy, checkedTrackColor = TurboGold)
                        )
                    }

                    if (save.tiltControlsEnabled && hasAccelerometer) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Sensitivity", style = MaterialTheme.typography.labelMedium.copy(color = SoftIce))
                            Slider(
                                value = save.tiltSensitivity,
                                onValueChange = onTiltSensitivity,
                                valueRange = 0.4f..1.8f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = TurboGold, activeTrackColor = TurboGold)
                            )
                            ArcadeButton(
                                text = "CALIBRATE",
                                onClick = onCalibrateTilt,
                                topColor = ElectricCyan,
                                bottomColor = ElectricCyanDark,
                                contentColor = DeepNavy,
                                height = 48.dp
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    ArcadeButton(
                        text = stringResource(R.string.label_reset_progress),
                        onClick = { showResetDialog = true },
                        topColor = CrimsonAlert,
                        bottomColor = CrimsonDark,
                        icon = Icons.Filled.DeleteForever,
                        height = 48.dp,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "reset_progress_btn"
                    )
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MidnightNavy,
            title = { Text(stringResource(R.string.label_reset_confirm_title), color = CrispWhite) },
            text = { Text(stringResource(R.string.label_reset_confirm_body), color = SoftIce) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert)
                ) {
                    Text(stringResource(R.string.label_confirm), color = CrispWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.label_cancel), color = ElectricCyan)
                }
            }
        )
    }
}

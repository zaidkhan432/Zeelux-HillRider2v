package com.example.game.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.GameViewModel
import com.example.game.engine.GameEvent
import com.example.game.engine.InputState
import com.example.game.engine.PhysicsEngine
import com.example.game.engine.TerrainGenerator
import com.example.game.model.GameMode
import com.example.game.model.GameSaveData
import com.example.game.model.RunResult
import com.example.game.model.VehicleCatalog
import com.example.game.model.WorldCatalog
import com.example.game.render.drawWorldScene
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
import com.example.ui.theme.PurpleStunt
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingOrangeDark
import com.example.ui.theme.SoftIce
import com.example.ui.theme.SurfaceOverlay
import com.example.ui.theme.TurboGold
import com.example.ui.theme.TurboGoldDark
import kotlin.math.roundToInt

@Composable
fun GameplayScreen(
    viewModel: GameViewModel,
    save: GameSaveData,
    worldId: String,
    levelId: String,
    mode: GameMode,
    tiltAxis: Float,
    onExitToMenu: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenUpgrades: () -> Unit,
    onLaunchNext: (String) -> Unit
) {
    val world = remember(worldId) { WorldCatalog.worldById(worldId) }
    val level = remember(levelId) { WorldCatalog.levelById(levelId) }
    val vehicle = remember(save.selectedVehicleId) { VehicleCatalog.byId(save.selectedVehicleId) }
    val stats = remember(vehicle.id, save.upgrades) {
        VehicleCatalog.computeStats(vehicle, save.upgradesFor(vehicle.id))
    }

    var runKey by remember { mutableIntStateOf(0) }
    val physics = remember(worldId, levelId, mode, vehicle.id, runKey) {
        val terrain = TerrainGenerator(world, level, mode)
        PhysicsEngine(
            vehicle = vehicle,
            stats = stats,
            world = world,
            level = level,
            mode = mode,
            terrain = terrain,
            bestDistanceBefore = save.bestDistances[worldId] ?: 0
        )
    }

    var isPaused by remember { mutableStateOf(false) }
    var runResult by remember(runKey) { mutableStateOf<RunResult?>(null) }

    // Input states (simultaneous multi-touch safe!)
    var gasPressed by remember { mutableStateOf(false) }
    var brakePressed by remember { mutableStateOf(false) }
    var airLeftPressed by remember { mutableStateOf(false) }
    var airRightPressed by remember { mutableStateOf(false) }

    // Smooth camera pinch-to-zoom state
    var targetZoom by remember { mutableFloatStateOf(0.86f) }
    val zoom by animateFloatAsState(targetZoom, label = "camZoom")

    // Frame render ticker + HUD snapshot state
    var frameTick by remember { mutableIntStateOf(0) }
    var hudTimeSec by remember { mutableFloatStateOf(0f) }

    // Sensor lifecycle during active gameplay
    DisposableEffect(save.tiltControlsEnabled) {
        viewModel.startSensorListening()
        onDispose {
            viewModel.stopSensorListening()
            viewModel.audio.setEngineState(false, 0.1f, vehicle.category)
        }
    }

    // Dedicated 60 FPS game physics loop synced to display refresh!
    LaunchedEffect(physics, isPaused) {
        if (isPaused) {
            viewModel.audio.setEngineState(false, 0.1f, vehicle.category)
            return@LaunchedEffect
        }
        var lastNanos = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (lastNanos == 0L) {
                lastNanos = now
                continue
            }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            hudTimeSec += dt

            val input = InputState(
                gas = gasPressed,
                brake = brakePressed,
                airLeft = airLeftPressed,
                airRight = airRightPressed,
                tiltAxis = if (save.tiltControlsEnabled) tiltAxis else 0f
            )
            physics.step(dt, input)

            // Dispatch crisp synthesized audio events
            val evs = physics.drainEvents()
            for (ev in evs) {
                when (ev) {
                    GameEvent.COIN_COLLECTED -> viewModel.audio.playCoin()
                    GameEvent.FUEL_COLLECTED -> viewModel.audio.playFuel()
                    GameEvent.JUMP -> viewModel.audio.playJump()
                    GameEvent.HARD_LAND -> viewModel.audio.playLand()
                    GameEvent.STUNT_FLIP -> viewModel.audio.playFlip()
                    GameEvent.CRASH -> viewModel.audio.playCrash()
                    GameEvent.VICTORY -> viewModel.audio.playVictory()
                }
            }

            // Dynamic engine hum
            viewModel.audio.setEngineState(
                active = !physics.isFinished && physics.fuel > 0f,
                rpm = physics.rpm,
                category = vehicle.category
            )

            // Detect run finish once and persist rewards
            if (physics.isFinished && runResult == null) {
                val levelsInWorld = WorldCatalog.levelsForWorld(worldId)
                val nextLvl = levelsInWorld.firstOrNull { it.number == level.number + 1 }?.id
                val prelimResult = physics.buildRunResult(nextLvl, null)
                val unlockedWorld = viewModel.recordRunCompletion(worldId, levelId, mode, prelimResult)
                runResult = prelimResult.copy(newlyUnlockedWorldName = unlockedWorld)
                viewModel.audio.setEngineState(false, 0.1f, vehicle.category)
            }

            frameTick++
        }
    }

    val lowFuelPulse by rememberInfiniteTransition(label = "lowFuel").animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "lowFuelAlpha"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Live 60 FPS Game Canvas with Pinch-to-Zoom gesture
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, gestureZoom, _ ->
                        if (gestureZoom != 1f) {
                            targetZoom = (targetZoom * gestureZoom).coerceIn(0.55f, 1.45f)
                        }
                    }
                }
        ) {
            // Reading frameTick forces Canvas redraw cleanly every frame
            @Suppress("UNUSED_EXPRESSION") frameTick
            drawWorldScene(physics = physics, zoom = zoom, timeSec = hudTimeSec)
        }

        // 2. Top Arcade HUD Bar
        val fuelPct = (physics.fuel / physics.maxFuel).coerceIn(0f, 1f)
        val isLowFuel = fuelPct < 0.25f

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.displayCutout)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Fuel Gauge
            Row(
                modifier = Modifier
                    .width(158.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC0B1C2E))
                    .border(
                        1.5.dp,
                        if (isLowFuel) CrimsonAlert.copy(alpha = lowFuelPulse) else BorderGlow,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalGasStation,
                    contentDescription = null,
                    tint = if (isLowFuel) CrimsonAlert else RacingOrange,
                    modifier = Modifier.size(18.dp).alpha(if (isLowFuel) lowFuelPulse else 1f)
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MidnightNavy)
                ) {
                    val fuelCol = when {
                        fuelPct < 0.25f -> CrimsonAlert
                        fuelPct < 0.55f -> TurboGold
                        else -> EmeraldBoost
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fuelPct)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(fuelCol)
                    )
                }
            }

            // Live Coins Collected
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC0B1C2E))
                    .border(1.5.dp, TurboGold.copy(0.75f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.MonetizationOn, null, tint = TurboGold, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "${physics.coinsCollected}",
                    style = MaterialTheme.typography.labelLarge.copy(color = TurboGold, fontSize = 14.sp)
                )
            }

            // Center Track Progress / Mode Telemetry
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC0B1C2E))
                    .border(1.5.dp, BorderGlow, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                when (mode) {
                    GameMode.ENDLESS -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${physics.distanceMeters} m", style = MaterialTheme.typography.labelLarge.copy(color = ElectricCyan))
                            Text("BEST ${maxOf(save.bestDistances[worldId] ?: 0, physics.distanceMeters)} m", style = MaterialTheme.typography.labelSmall.copy(color = SoftIce))
                        }
                    }
                    GameMode.TIME_CHALLENGE -> {
                        val secs = physics.timeRemainingSec.coerceAtLeast(0f)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${physics.distanceMeters}/${level.distanceMeters}m", style = MaterialTheme.typography.labelMedium.copy(color = CrispWhite))
                            Text(
                                text = "%.1fs".format(secs),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (secs < 10f) CrimsonAlert else TurboGold
                                )
                            )
                        }
                    }
                    GameMode.STUNT_CHALLENGE -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("STUNTS ${physics.stuntScore}/${level.targetStuntScore}", style = MaterialTheme.typography.labelMedium.copy(color = PurpleStunt))
                            Text("${physics.flipsCount} Flips", style = MaterialTheme.typography.labelSmall.copy(color = TurboGold))
                        }
                    }
                    GameMode.ADVENTURE -> {
                        val prog = (physics.distanceMeters.toFloat() / level.distanceMeters).coerceIn(0f, 1f)
                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${physics.distanceMeters}m", style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan))
                                Text("${level.distanceMeters}m", style = MaterialTheme.typography.labelSmall.copy(color = SoftIce))
                            }
                            Spacer(Modifier.height(2.dp))
                            Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(MidnightNavy)) {
                                Box(modifier = Modifier.fillMaxWidth(prog).height(6.dp).clip(RoundedCornerShape(3.dp)).background(EmeraldBoost))
                            }
                        }
                    }
                }
            }

            // Speedometer Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC0B1C2E))
                    .border(1.5.dp, ElectricCyan.copy(0.65f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${physics.speedKmh.roundToInt()} km/h",
                    style = MaterialTheme.typography.labelMedium.copy(color = CrispWhite)
                )
            }

            // Zoom buttons
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xAA0B1C2E))
                    .border(1.dp, BorderGlow, RoundedCornerShape(12.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { targetZoom = (targetZoom - 0.14f).coerceIn(0.55f, 1.45f) }) {
                    Icon(Icons.Filled.ZoomOut, stringResource(R.string.desc_zoom_out), tint = SoftIce, modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = { targetZoom = (targetZoom + 0.14f).coerceIn(0.55f, 1.45f) }) {
                    Icon(Icons.Filled.ZoomIn, stringResource(R.string.desc_zoom_in), tint = SoftIce, modifier = Modifier.size(18.dp))
                }
            }

            // Pause button
            IconButton(
                onClick = { if (runResult == null) isPaused = true },
                modifier = Modifier
                    .testTag("pause_button")
                    .clip(CircleShape)
                    .background(Color(0xCC0B1C2E))
                    .border(1.5.dp, TurboGold, CircleShape)
            ) {
                Icon(Icons.Filled.Pause, stringResource(R.string.desc_pause), tint = CrispWhite, modifier = Modifier.size(22.dp))
            }
        }

        // 3. Bottom Touch Pedals + Optional Air Rotation Buttons
        if (!isPaused && runResult == null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                // LEFT SIDE: Brake/Reverse + Tilt Back
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    HoldPedalButton(
                        label = stringResource(R.string.label_brake),
                        pressed = brakePressed,
                        baseColor = CrimsonAlert,
                        darkColor = CrimsonDark,
                        widthDp = 122,
                        heightDp = 88,
                        testTag = "brake_pedal",
                        onPressChange = { brakePressed = it }
                    )
                    if (save.showAirButtons) {
                        HoldIconControl(
                            icon = Icons.AutoMirrored.Filled.RotateLeft,
                            contentDesc = stringResource(R.string.desc_tilt_left),
                            pressed = airLeftPressed,
                            accent = ElectricCyan,
                            testTag = "tilt_left_btn",
                            onPressChange = { airLeftPressed = it }
                        )
                    }
                }

                // RIGHT SIDE: Tilt Forward + Gas/Accelerate
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    if (save.showAirButtons) {
                        HoldIconControl(
                            icon = Icons.AutoMirrored.Filled.RotateRight,
                            contentDesc = stringResource(R.string.desc_tilt_right),
                            pressed = airRightPressed,
                            accent = TurboGold,
                            testTag = "tilt_right_btn",
                            onPressChange = { airRightPressed = it }
                        )
                    }
                    HoldPedalButton(
                        label = stringResource(R.string.label_gas),
                        pressed = gasPressed,
                        baseColor = EmeraldBoost,
                        darkColor = EmeraldBoostDark,
                        widthDp = 132,
                        heightDp = 96,
                        testTag = "gas_pedal",
                        onPressChange = { gasPressed = it }
                    )
                }
            }
        }

        // 4. Pause Menu Overlay
        if (isPaused && runResult == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xBB071321)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(300.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceOverlay)
                        .border(2.dp, ElectricCyan, RoundedCornerShape(24.dp))
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.label_paused), style = MaterialTheme.typography.displayMedium.copy(color = TurboGold))
                    Text("${world.name} • ${level.name}", style = MaterialTheme.typography.bodyMedium.copy(color = SoftIce))
                    Spacer(Modifier.height(4.dp))
                    ArcadeButton(
                        text = stringResource(R.string.label_resume),
                        onClick = { isPaused = false },
                        topColor = EmeraldBoost,
                        bottomColor = EmeraldBoostDark,
                        icon = Icons.Filled.PlayArrow,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "resume_button"
                    )
                    ArcadeButton(
                        text = stringResource(R.string.label_restart),
                        onClick = {
                            isPaused = false
                            gasPressed = false
                            brakePressed = false
                            airLeftPressed = false
                            airRightPressed = false
                            runResult = null
                            runKey++
                        },
                        topColor = ElectricCyan,
                        bottomColor = ElectricCyanDark,
                        contentColor = DeepNavy,
                        icon = Icons.Filled.Refresh,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "restart_button"
                    )
                    ArcadeButton(
                        text = stringResource(R.string.label_main_menu),
                        onClick = onExitToMenu,
                        topColor = Color(0xFF335B82),
                        bottomColor = Color(0xFF1A3552),
                        icon = Icons.Filled.Home,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "pause_menu_button"
                    )
                }
            }
        }

        // 5. Game Over & Level Complete Overlay
        val result = runResult
        if (result != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xC8071321)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(460.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceOverlay)
                        .border(2.dp, if (result.victory) TurboGold else CrimsonAlert, RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (result.victory) stringResource(R.string.label_level_complete) else stringResource(R.string.label_game_over),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            color = if (result.victory) TurboGold else RacingOrange,
                            fontSize = 26.sp
                        )
                    )
                    Text(result.endReason, style = MaterialTheme.typography.titleMedium.copy(color = SoftIce))

                    if (result.victory) {
                        StarRatingRow(stars = result.starsEarned, starSize = 34.dp)
                    }

                    if (result.newlyUnlockedWorldName != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldBoost.copy(0.25f))
                                .border(1.5.dp, EmeraldBoost, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "NEW WORLD UNLOCKED: ${result.newlyUnlockedWorldName.uppercase()}!",
                                style = MaterialTheme.typography.labelMedium.copy(color = EmeraldBoost)
                            )
                        }
                    }

                    // Stats & Rewards breakdown
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(DeepNavy.copy(0.7f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        SummaryStat("DISTANCE", "${result.distanceMeters}m", if (result.isNewRecord) TurboGold else ElectricCyan)
                        SummaryStat("FLIPS", "${result.flipsCount}", PurpleStunt)
                        SummaryStat("COINS", "+${result.totalCoinsEarned}", TurboGold)
                        SummaryStat("STUNTS", "${result.stuntScore}", EmeraldBoost)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ArcadeButton(
                            text = stringResource(R.string.label_restart),
                            onClick = {
                                gasPressed = false
                                brakePressed = false
                                airLeftPressed = false
                                airRightPressed = false
                                runResult = null
                                runKey++
                            },
                            topColor = ElectricCyan,
                            bottomColor = ElectricCyanDark,
                            contentColor = DeepNavy,
                            icon = Icons.Filled.Refresh,
                            height = 48.dp,
                            modifier = Modifier.weight(1f),
                            testTag = "gameover_restart_btn"
                        )
                        if (result.victory && result.nextLevelId != null) {
                            ArcadeButton(
                                text = stringResource(R.string.label_next_level),
                                onClick = { onLaunchNext(result.nextLevelId) },
                                topColor = EmeraldBoost,
                                bottomColor = EmeraldBoostDark,
                                icon = Icons.Filled.PlayArrow,
                                height = 48.dp,
                                modifier = Modifier.weight(1.1f),
                                testTag = "next_level_btn"
                            )
                        } else {
                            ArcadeButton(
                                text = "TUNE",
                                onClick = onOpenUpgrades,
                                topColor = RacingOrange,
                                bottomColor = RacingOrangeDark,
                                icon = Icons.Filled.Build,
                                height = 48.dp,
                                modifier = Modifier.weight(1f),
                                testTag = "gameover_upgrades_btn"
                            )
                        }
                        ArcadeButton(
                            text = "",
                            onClick = onOpenGarage,
                            topColor = TurboGold,
                            bottomColor = TurboGoldDark,
                            contentColor = DeepNavy,
                            icon = Icons.Filled.DirectionsCar,
                            height = 48.dp,
                            modifier = Modifier.width(56.dp),
                            testTag = "gameover_garage_btn"
                        )
                        ArcadeButton(
                            text = "",
                            onClick = onExitToMenu,
                            topColor = Color(0xFF335B82),
                            bottomColor = Color(0xFF1A3552),
                            icon = Icons.Filled.Home,
                            height = 48.dp,
                            modifier = Modifier.width(56.dp),
                            testTag = "gameover_menu_btn"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(color = valueColor, fontSize = 18.sp))
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = SoftIce))
    }
}

@Composable
private fun HoldPedalButton(
    label: String,
    pressed: Boolean,
    baseColor: Color,
    darkColor: Color,
    widthDp: Int,
    heightDp: Int,
    testTag: String,
    onPressChange: (Boolean) -> Unit
) {
    val scale by animateFloatAsState(if (pressed) 0.91f else 1f, label = "pedalScale")
    Box(
        modifier = Modifier
            .testTag(testTag)
            .scale(scale)
            .width(widthDp.dp)
            .height(heightDp.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        baseColor.copy(alpha = if (pressed) 0.90f else 0.62f),
                        darkColor.copy(alpha = if (pressed) 0.94f else 0.72f)
                    )
                )
            )
            .border(
                width = if (pressed) 3.dp else 2.dp,
                color = CrispWhite.copy(alpha = if (pressed) 0.9f else 0.55f),
                shape = RoundedCornerShape(18.dp)
            )
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Press, PointerEventType.Move -> {
                                onPressChange(event.changes.any { it.pressed })
                            }
                            PointerEventType.Release, PointerEventType.Exit -> {
                                onPressChange(false)
                            }
                            else -> Unit
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = CrispWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .width(42.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(CrispWhite.copy(alpha = if (pressed) 0.95f else 0.5f))
            )
        }
    }
}

@Composable
private fun HoldIconControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    pressed: Boolean,
    accent: Color,
    testTag: String,
    onPressChange: (Boolean) -> Unit
) {
    val scale by animateFloatAsState(if (pressed) 0.90f else 1f, label = "tiltScale")
    Box(
        modifier = Modifier
            .testTag(testTag)
            .scale(scale)
            .size(64.dp)
            .clip(CircleShape)
            .background(if (pressed) accent.copy(0.85f) else Color(0x990B1C2E))
            .border(2.dp, accent.copy(alpha = 0.9f), CircleShape)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Press, PointerEventType.Move -> {
                                onPressChange(event.changes.any { it.pressed })
                            }
                            PointerEventType.Release, PointerEventType.Exit -> {
                                onPressChange(false)
                            }
                            else -> Unit
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = if (pressed) DeepNavy else CrispWhite,
            modifier = Modifier.size(30.dp)
        )
    }
}

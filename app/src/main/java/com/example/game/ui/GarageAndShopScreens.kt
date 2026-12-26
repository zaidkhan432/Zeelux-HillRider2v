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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.model.GameSaveData
import com.example.game.model.UpgradeType
import com.example.game.model.VehicleCatalog
import com.example.game.model.VehicleCategory
import com.example.game.model.VehicleSpec
import com.example.game.render.drawVehiclePreview
import com.example.ui.theme.BorderGlow
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDark
import com.example.ui.theme.EmeraldBoost
import com.example.ui.theme.EmeraldBoostDark
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.RacingOrangeDark
import com.example.ui.theme.SoftIce
import com.example.ui.theme.SurfaceOverlay
import com.example.ui.theme.TurboGold
import com.example.ui.theme.TurboGoldDark
import kotlinx.coroutines.delay

@Composable
fun GarageScreen(
    save: GameSaveData,
    onSelectVehicle: (String) -> Unit,
    onBuyVehicle: (VehicleSpec) -> Boolean,
    onOpenUpgrades: () -> Unit,
    onBack: () -> Unit
) {
    var activeCategory by remember {
        mutableStateOf(VehicleCatalog.byId(save.selectedVehicleId).category)
    }
    var focusedVehicleId by remember { mutableStateOf(save.selectedVehicleId) }
    var revTarget by remember { mutableFloatStateOf(0f) }
    val revSmooth by animateFloatAsState(revTarget, label = "garageRev")
    val idleTime by rememberInfiniteTransition(label = "garageIdle").animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(4500), RepeatMode.Restart),
        label = "garageIdlePhase"
    )
    LaunchedEffect(revTarget) {
        if (revTarget > 0f) {
            delay(500)
            revTarget = 0f
        }
    }

    val vehiclesInCategory = remember(activeCategory) {
        VehicleCatalog.all.filter { it.category == activeCategory }
    }
    val focusedVehicle = VehicleCatalog.byId(focusedVehicleId)
    val isUnlocked = save.unlockedVehicles.contains(focusedVehicle.id)
    val isSelected = save.selectedVehicleId == focusedVehicle.id
    val stats = VehicleCatalog.computeStats(focusedVehicle, save.upgradesFor(focusedVehicle.id))
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_garage_bay) else null

    Box(modifier = Modifier.fillMaxSize().background(DeepNavy)) {
        AsyncImage(
            model = R.drawable.img_garage_bay,
            contentDescription = stringResource(R.string.desc_garage_bg),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0x99081424), Color(0x44081424), Color(0xD8081424))))
        )

        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeaderBar(
                title = stringResource(R.string.label_garage),
                coins = save.coins,
                totalStars = save.totalStars(),
                onBack = onBack
            )

            // Main Split Area: Left live spotlight preview + Right stats & actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1.25f).fillMaxHeight()) {
                    // Category Tabs
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VehicleCategory.entries.forEach { cat ->
                            val selected = cat == activeCategory
                            Box(
                                modifier = Modifier
                                    .testTag("cat_${cat.name.lowercase()}")
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) RacingOrange else Color(0xBB0B1C2E))
                                    .border(
                                        1.5.dp,
                                        if (selected) CrispWhite.copy(0.6f) else BorderGlow,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        activeCategory = cat
                                        val first = VehicleCatalog.all.first { it.category == cat }
                                        focusedVehicleId = first.id
                                    }
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (selected) CrispWhite else SoftIce
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Interactive Vehicle Stage (tap to rev!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clickable { revTarget = 1f },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawVehiclePreview(
                                spec = focusedVehicle,
                                centerX = size.width * 0.5f,
                                groundY = size.height * 0.80f,
                                scale = (minOf(size.width / 260f, size.height / 145f)).coerceIn(0.85f, 1.5f),
                                idleTimeSec = idleTime,
                                revAmount = revSmooth
                            )
                        }
                        if (!isUnlocked) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(top = 8.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xCC0B1C2E))
                                    .border(1.5.dp, TurboGold, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Lock, null, tint = TurboGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("LOCKED", style = MaterialTheme.typography.labelMedium.copy(color = TurboGold))
                            }
                        }
                    }
                }

                Spacer(Modifier.width(14.dp))

                // Right Panel: Vehicle Stats & CTA
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceOverlay)
                        .border(1.5.dp, BorderGlow, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = focusedVehicle.name,
                        style = MaterialTheme.typography.headlineLarge.copy(color = TurboGold, fontSize = 22.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = focusedVehicle.description,
                        style = MaterialTheme.typography.bodyMedium.copy(color = SoftIce, fontSize = 12.sp),
                        maxLines = 2
                    )
                    StatComparisonBar("POWER", stats.powerRating, barColor = RacingOrange)
                    StatComparisonBar("SPEED", stats.speedRating, barColor = ElectricCyan)
                    StatComparisonBar("GRIP", stats.gripRating, barColor = EmeraldBoost)
                    StatComparisonBar("SUSPENSION", stats.stabilityRating, barColor = TurboGold)
                    StatComparisonBar("FUEL", stats.fuelRating, barColor = Color(0xFFFB7185))

                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        when {
                            isSelected -> {
                                ArcadeButton(
                                    text = "SELECTED",
                                    onClick = {},
                                    topColor = EmeraldBoost,
                                    bottomColor = EmeraldBoostDark,
                                    icon = Icons.Filled.CheckCircle,
                                    height = 48.dp,
                                    modifier = Modifier.weight(1f),
                                    testTag = "vehicle_selected_btn"
                                )
                            }
                            isUnlocked -> {
                                ArcadeButton(
                                    text = "SELECT",
                                    onClick = { onSelectVehicle(focusedVehicle.id) },
                                    topColor = ElectricCyan,
                                    bottomColor = ElectricCyanDark,
                                    contentColor = DeepNavy,
                                    height = 48.dp,
                                    modifier = Modifier.weight(1f),
                                    testTag = "select_vehicle_btn"
                                )
                            }
                            else -> {
                                ArcadeButton(
                                    text = "%,d".format(focusedVehicle.unlockPrice),
                                    onClick = {
                                        if (onBuyVehicle(focusedVehicle)) revTarget = 1f
                                    },
                                    enabled = save.coins >= focusedVehicle.unlockPrice,
                                    topColor = TurboGold,
                                    bottomColor = TurboGoldDark,
                                    contentColor = DeepNavy,
                                    icon = Icons.Filled.MonetizationOn,
                                    height = 48.dp,
                                    modifier = Modifier.weight(1f),
                                    testTag = "unlock_vehicle_btn"
                                )
                            }
                        }
                        if (isUnlocked) {
                            ArcadeButton(
                                text = "TUNE",
                                onClick = {
                                    if (!isSelected) onSelectVehicle(focusedVehicle.id)
                                    onOpenUpgrades()
                                },
                                topColor = RacingOrange,
                                bottomColor = RacingOrangeDark,
                                icon = Icons.Filled.Build,
                                height = 48.dp,
                                modifier = Modifier.width(108.dp),
                                testTag = "tune_vehicle_btn"
                            )
                        }
                    }
                }
            }

            // Bottom Horizontal Vehicle Selector Carousel
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(vehiclesInCategory, key = { it.id }) { v ->
                    val unlocked = save.unlockedVehicles.contains(v.id)
                    val focused = v.id == focusedVehicleId
                    val selected = v.id == save.selectedVehicleId
                    Box(
                        modifier = Modifier
                            .testTag("veh_card_${v.id}")
                            .width(136.dp)
                            .height(66.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (focused) Color(0xDD1E4970) else Color(0xBB0B1C2E))
                            .border(
                                width = if (focused) 2.5.dp else 1.dp,
                                color = if (selected) EmeraldBoost else if (focused) TurboGold else BorderGlow,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                focusedVehicleId = v.id
                                revTarget = 0.65f
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = v.name,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = CrispWhite,
                                        fontSize = 12.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Icon(Icons.Filled.CheckCircle, null, tint = EmeraldBoost, modifier = Modifier.size(14.dp))
                                } else if (!unlocked) {
                                    Icon(Icons.Filled.Lock, null, tint = TurboGold, modifier = Modifier.size(14.dp))
                                }
                            }
                            Text(
                                text = if (unlocked) "OWNED" else "%,d coins".format(v.unlockPrice),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (unlocked) EmeraldBoost else TurboGold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UpgradeShopScreen(
    save: GameSaveData,
    onBuyUpgrade: (String, UpgradeType) -> Boolean,
    onSelectVehicle: (String) -> Unit,
    onBack: () -> Unit
) {
    val ownedVehicles = remember(save.unlockedVehicles) {
        VehicleCatalog.all.filter { save.unlockedVehicles.contains(it.id) }
    }
    val activeVehicle = VehicleCatalog.byId(save.selectedVehicleId)
    val currentUpgrades = save.upgradesFor(activeVehicle.id)
    val currentStats = VehicleCatalog.computeStats(activeVehicle, currentUpgrades)
    val idleTime by rememberInfiniteTransition(label = "shopIdle").animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(4200), RepeatMode.Restart),
        label = "shopIdlePhase"
    )
    var revPulse by remember { mutableFloatStateOf(0f) }
    val revSmooth by animateFloatAsState(revPulse, label = "shopRev")
    LaunchedEffect(revPulse) {
        if (revPulse > 0f) {
            delay(450)
            revPulse = 0f
        }
    }

    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_garage_bay) else null
    Box(modifier = Modifier.fillMaxSize().background(DeepNavy)) {
        AsyncImage(
            model = R.drawable.img_garage_bay,
            contentDescription = stringResource(R.string.desc_garage_bg),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(Color(0x99081424), Color(0xBB081424), Color(0xE6081424))))
        )

        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeaderBar(
                title = stringResource(R.string.label_upgrades),
                coins = save.coins,
                totalStars = save.totalStars(),
                onBack = onBack
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // LEFT: Live Vehicle Preview + Quick Owned Vehicle Switcher
                Column(modifier = Modifier.weight(0.9f).fillMaxHeight()) {
                    Text(
                        text = activeVehicle.name,
                        style = MaterialTheme.typography.headlineLarge.copy(color = TurboGold, fontSize = 22.sp)
                    )
                    Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        drawVehiclePreview(
                            spec = activeVehicle,
                            centerX = size.width * 0.5f,
                            groundY = size.height * 0.80f,
                            scale = (minOf(size.width / 230f, size.height / 130f)).coerceIn(0.8f, 1.35f),
                            idleTimeSec = idleTime,
                            revAmount = revSmooth
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ownedVehicles, key = { it.id }) { v ->
                            val sel = v.id == activeVehicle.id
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) RacingOrange else Color(0xBB0B1C2E))
                                    .border(1.5.dp, if (sel) CrispWhite.copy(0.6f) else BorderGlow, RoundedCornerShape(10.dp))
                                    .clickable { onSelectVehicle(v.id) }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = v.name,
                                    style = MaterialTheme.typography.labelMedium.copy(color = CrispWhite),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                // RIGHT: 6 Individual Upgrades with BEFORE -> AFTER stat preview
                LazyColumn(
                    modifier = Modifier.weight(1.25f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(UpgradeType.entries, key = { it.name }) { type ->
                        val curLvl = currentUpgrades[type] ?: 0
                        val maxed = curLvl >= VehicleCatalog.MAX_UPGRADE_LEVEL
                        val cost = VehicleCatalog.upgradeCost(activeVehicle, curLvl)
                        val canAfford = save.coins >= cost && !maxed

                        val nextMap = currentUpgrades.toMutableMap().apply { put(type, (curLvl + 1).coerceAtMost(5)) }
                        val nextStats = VehicleCatalog.computeStats(activeVehicle, nextMap)

                        val (curVal, nextVal) = when (type) {
                            UpgradeType.ENGINE -> currentStats.powerRating to nextStats.powerRating
                            UpgradeType.TIRES -> currentStats.gripRating to nextStats.gripRating
                            UpgradeType.SUSPENSION -> currentStats.stabilityRating to nextStats.stabilityRating
                            UpgradeType.FUEL_TANK -> currentStats.fuelRating to nextStats.fuelRating
                            UpgradeType.BRAKES -> currentStats.brakeRating to nextStats.brakeRating
                            UpgradeType.BALANCE -> currentStats.balanceRating to nextStats.balanceRating
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceOverlay)
                                .border(1.5.dp, BorderGlow, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = type.displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = CrispWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "LV $curLvl/${VehicleCatalog.MAX_UPGRADE_LEVEL}",
                                        style = MaterialTheme.typography.labelSmall.copy(color = ElectricCyan)
                                    )
                                }
                                Text(
                                    text = type.shortDesc,
                                    style = MaterialTheme.typography.bodyMedium.copy(color = MutedSteel, fontSize = 11.sp)
                                )
                                Spacer(Modifier.height(4.dp))
                                StatComparisonBar(
                                    label = type.statAffected,
                                    currentValue = curVal,
                                    previewValue = if (maxed) curVal else nextVal,
                                    barColor = ElectricCyan,
                                    previewColor = TurboGold
                                )
                                Spacer(Modifier.height(5.dp))
                                // Level pips
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    for (i in 1..VehicleCatalog.MAX_UPGRADE_LEVEL) {
                                        Box(
                                            modifier = Modifier
                                                .width(22.dp)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (i <= curLvl) EmeraldBoost else MidnightNavy)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            ArcadeButton(
                                text = if (maxed) "MAX" else "%,d".format(cost),
                                onClick = {
                                    if (onBuyUpgrade(activeVehicle.id, type)) revPulse = 1f
                                },
                                enabled = canAfford,
                                topColor = if (maxed) EmeraldBoost else TurboGold,
                                bottomColor = if (maxed) EmeraldBoostDark else TurboGoldDark,
                                contentColor = DeepNavy,
                                icon = if (maxed) Icons.Filled.CheckCircle else Icons.Filled.MonetizationOn,
                                height = 48.dp,
                                modifier = Modifier.width(114.dp),
                                testTag = "upgrade_${type.name.lowercase()}"
                            )
                        }
                    }
                    item { Spacer(Modifier.height(10.dp)) }
                }
            }
        }
    }
}

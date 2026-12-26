package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.data.GameViewModel
import com.example.game.model.GameScreen
import com.example.game.ui.GarageScreen
import com.example.game.ui.GameplayScreen
import com.example.game.ui.LevelSelectScreen
import com.example.game.ui.MainMenuScreen
import com.example.game.ui.SettingsScreen
import com.example.game.ui.SplashScreen
import com.example.game.ui.UpgradeShopScreen
import com.example.game.ui.WorldSelectScreen
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Immersive full-screen game display hiding system bars during play
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            MyApplicationTheme {
                ZeeLuxHillRiderApp()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
fun ZeeLuxHillRiderApp(vm: GameViewModel = viewModel()) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val save by vm.saveData.collectAsStateWithLifecycle()
    val selectedMode by vm.selectedMode.collectAsStateWithLifecycle()
    val selectedWorldId by vm.selectedWorldId.collectAsStateWithLifecycle()
    val tiltAxis by vm.tiltAxis.collectAsStateWithLifecycle()

    BackHandler(enabled = screen != GameScreen.MainMenu && screen != GameScreen.Splash) {
        vm.navigateBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepNavy)
    ) {
        Crossfade(
            targetState = screen,
            animationSpec = tween(220),
            label = "screenFade"
        ) { current ->
            when (current) {
                GameScreen.Splash -> {
                    SplashScreen(onFinished = vm::finishSplash)
                }

                GameScreen.MainMenu -> {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        MainMenuScreen(
                            save = save,
                            selectedMode = selectedMode,
                            selectedWorldId = selectedWorldId,
                            onSelectMode = vm::selectMode,
                            onPlay = vm::playQuickLaunch,
                            onGarage = { vm.navigateTo(GameScreen.Garage) },
                            onWorlds = { vm.navigateTo(GameScreen.WorldSelect) },
                            onUpgrades = { vm.navigateTo(GameScreen.UpgradeShop) },
                            onSettings = { vm.navigateTo(GameScreen.Settings) }
                        )
                    }
                }

                GameScreen.Garage -> {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        GarageScreen(
                            save = save,
                            onSelectVehicle = vm::selectVehicle,
                            onBuyVehicle = vm::purchaseVehicle,
                            onOpenUpgrades = { vm.navigateTo(GameScreen.UpgradeShop) },
                            onBack = { vm.navigateTo(GameScreen.MainMenu) }
                        )
                    }
                }

                GameScreen.WorldSelect -> {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        WorldSelectScreen(
                            save = save,
                            selectedMode = selectedMode,
                            onSelectWorld = { world ->
                                vm.selectWorldForMenu(world.id)
                                vm.navigateTo(GameScreen.LevelSelect(world.id, selectedMode))
                            },
                            onUnlockWorld = vm::unlockWorldWithCoins,
                            onBack = { vm.navigateTo(GameScreen.MainMenu) }
                        )
                    }
                }

                is GameScreen.LevelSelect -> {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        LevelSelectScreen(
                            save = save,
                            worldId = current.worldId,
                            initialMode = current.mode,
                            onLaunchLevel = vm::launchLevel,
                            onBack = { vm.navigateTo(GameScreen.WorldSelect) }
                        )
                    }
                }

                GameScreen.UpgradeShop -> {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        UpgradeShopScreen(
                            save = save,
                            onBuyUpgrade = vm::purchaseUpgrade,
                            onSelectVehicle = vm::selectVehicle,
                            onBack = { vm.navigateTo(GameScreen.MainMenu) }
                        )
                    }
                }

                GameScreen.Settings -> {
                    Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                        SettingsScreen(
                            save = save,
                            hasAccelerometer = vm.hasAccelerometer,
                            onMusicVolume = vm::setMusicVolume,
                            onSfxVolume = vm::setSfxVolume,
                            onTiltToggle = vm::setTiltControls,
                            onTiltSensitivity = vm::setTiltSensitivity,
                            onCalibrateTilt = vm::calibrateTilt,
                            onAirButtonsToggle = vm::setShowAirButtons,
                            onResetProgress = vm::resetProgress,
                            onBack = { vm.navigateTo(GameScreen.MainMenu) }
                        )
                    }
                }

                is GameScreen.Gameplay -> {
                    GameplayScreen(
                        viewModel = vm,
                        save = save,
                        worldId = current.worldId,
                        levelId = current.levelId,
                        mode = current.mode,
                        tiltAxis = tiltAxis,
                        onExitToMenu = { vm.navigateTo(GameScreen.MainMenu) },
                        onOpenGarage = { vm.navigateTo(GameScreen.Garage) },
                        onOpenUpgrades = { vm.navigateTo(GameScreen.UpgradeShop) },
                        onLaunchNext = { nextLevelId ->
                            vm.launchLevel(current.worldId, nextLevelId, current.mode)
                        }
                    )
                }
            }
        }
    }
}

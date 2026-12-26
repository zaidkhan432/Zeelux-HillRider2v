package com.example.game.data

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.lifecycle.AndroidViewModel
import com.example.game.engine.AudioEngine
import com.example.game.model.GameMode
import com.example.game.model.GameSaveData
import com.example.game.model.GameScreen
import com.example.game.model.RunResult
import com.example.game.model.UpgradeType
import com.example.game.model.VehicleCatalog
import com.example.game.model.VehicleSpec
import com.example.game.model.WorldCatalog
import com.example.game.model.WorldSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

class GameViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {
    private val saveRepo = SaveRepository(application)
    val audio = AudioEngine()

    private val _saveData = MutableStateFlow(saveRepo.load())
    val saveData: StateFlow<GameSaveData> = _saveData.asStateFlow()

    private val _screen = MutableStateFlow<GameScreen>(GameScreen.Splash)
    val screen: StateFlow<GameScreen> = _screen.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameMode.ADVENTURE)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _selectedWorldId = MutableStateFlow("green_hills")
    val selectedWorldId: StateFlow<String> = _selectedWorldId.asStateFlow()

    // Live sensor tilt value (-1..1) for optional accelerometer air control
    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private var tiltBaseline = 0f
    private var rawTilt = 0f
    private val _tiltAxis = MutableStateFlow(0f)
    val tiltAxis: StateFlow<Float> = _tiltAxis.asStateFlow()

    val hasAccelerometer: Boolean
        get() = accelerometer != null

    init {
        val saved = _saveData.value
        audio.musicVolume = saved.musicVolume
        audio.sfxVolume = saved.sfxVolume
        audio.startLoop()
    }

    fun startSensorListening() {
        if (_saveData.value.tiltControlsEnabled && accelerometer != null) {
            sensorManager?.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    fun stopSensorListening() {
        sensorManager?.unregisterListener(this)
        _tiltAxis.value = 0f
    }

    fun calibrateTilt() {
        tiltBaseline = rawTilt
        audio.playButton()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val dm = getApplication<Application>().getSystemService(DisplayManager::class.java)
        val rotation = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        // Remap accelerometer axis according to current landscape display rotation
        val alongScreen = when (rotation) {
            Surface.ROTATION_90 -> event.values[1]
            Surface.ROTATION_270 -> -event.values[1]
            Surface.ROTATION_180 -> -event.values[0]
            else -> event.values[0]
        }
        rawTilt = alongScreen
        val delta = (rawTilt - tiltBaseline) * _saveData.value.tiltSensitivity * 0.22f
        val deadZone = if (abs(delta) < 0.08f) 0f else delta
        _tiltAxis.value = deadZone.coerceIn(-1f, 1f)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun navigateTo(target: GameScreen) {
        if (target != GameScreen.Splash) audio.playButton()
        _screen.value = target
    }

    fun finishSplash() {
        if (_screen.value == GameScreen.Splash) {
            _screen.value = GameScreen.MainMenu
        }
    }

    fun selectMode(mode: GameMode) {
        audio.playButton()
        _selectedMode.value = mode
    }

    fun selectWorldForMenu(worldId: String) {
        _selectedWorldId.value = worldId
    }

    fun playQuickLaunch() {
        val save = _saveData.value
        val worldId = _selectedWorldId.value.takeIf { id ->
            save.isWorldUnlocked(WorldCatalog.worldById(id))
        } ?: "green_hills"
        val levels = WorldCatalog.levelsForWorld(worldId)
        val nextUncompleted = levels.firstOrNull { (save.completedLevels[it.id] ?: 0) == 0 } ?: levels.first()
        audio.playButton()
        _screen.value = GameScreen.Gameplay(worldId, nextUncompleted.id, _selectedMode.value)
    }

    fun launchLevel(worldId: String, levelId: String, mode: GameMode) {
        _selectedWorldId.value = worldId
        _selectedMode.value = mode
        audio.playButton()
        _screen.value = GameScreen.Gameplay(worldId, levelId, mode)
    }

    fun navigateBack(): Boolean {
        return when (val cur = _screen.value) {
            GameScreen.Splash -> false
            GameScreen.MainMenu -> false
            GameScreen.Garage,
            GameScreen.WorldSelect,
            GameScreen.UpgradeShop,
            GameScreen.Settings -> {
                navigateTo(GameScreen.MainMenu)
                true
            }
            is GameScreen.LevelSelect -> {
                navigateTo(GameScreen.WorldSelect)
                true
            }
            is GameScreen.Gameplay -> {
                navigateTo(GameScreen.LevelSelect(cur.worldId, cur.mode))
                true
            }
        }
    }

    fun selectVehicle(vehicleId: String) {
        val save = _saveData.value
        if (!save.unlockedVehicles.contains(vehicleId)) return
        audio.playButton()
        updateSave { it.copy(selectedVehicleId = vehicleId) }
    }

    fun purchaseVehicle(spec: VehicleSpec): Boolean {
        val save = _saveData.value
        if (save.unlockedVehicles.contains(spec.id)) {
            selectVehicle(spec.id)
            return true
        }
        if (save.coins < spec.unlockPrice) return false
        audio.playUpgrade()
        updateSave {
            it.copy(
                coins = it.coins - spec.unlockPrice,
                unlockedVehicles = it.unlockedVehicles + spec.id,
                selectedVehicleId = spec.id
            )
        }
        return true
    }

    fun purchaseUpgrade(vehicleId: String, type: UpgradeType): Boolean {
        val save = _saveData.value
        val spec = VehicleCatalog.byId(vehicleId)
        val currentLevel = save.upgradeLevel(vehicleId, type)
        if (currentLevel >= VehicleCatalog.MAX_UPGRADE_LEVEL) return false
        val cost = VehicleCatalog.upgradeCost(spec, currentLevel)
        if (save.coins < cost) return false
        audio.playUpgrade()
        updateSave { cur ->
            val vMap = cur.upgradesFor(vehicleId).toMutableMap()
            vMap[type] = currentLevel + 1
            val allUp = cur.upgrades.toMutableMap()
            allUp[vehicleId] = vMap
            cur.copy(coins = cur.coins - cost, upgrades = allUp)
        }
        return true
    }

    fun unlockWorldWithCoins(world: WorldSpec): Boolean {
        val save = _saveData.value
        if (save.isWorldUnlocked(world)) return true
        if (save.coins < world.unlockCoinPrice) return false
        audio.playVictory()
        updateSave {
            it.copy(
                coins = it.coins - world.unlockCoinPrice,
                unlockedWorldIds = it.unlockedWorldIds + world.id
            )
        }
        return true
    }

    fun recordRunCompletion(
        worldId: String,
        levelId: String,
        mode: GameMode,
        result: RunResult
    ): String? {
        var newlyUnlockedWorld: String? = null
        updateSave { cur ->
            val prevStars = cur.completedLevels[levelId] ?: 0
            val newCompleted = cur.completedLevels.toMutableMap()
            if (result.victory && result.starsEarned > prevStars) {
                newCompleted[levelId] = result.starsEarned
            }
            val prevDist = cur.bestDistances[worldId] ?: 0
            val newBestDist = cur.bestDistances.toMutableMap()
            if (result.distanceMeters > prevDist) {
                newBestDist[worldId] = result.distanceMeters
            }
            val scoreKey = "${worldId}_${mode.name}"
            val prevScore = cur.highScores[scoreKey] ?: 0
            val runScore = result.distanceMeters + result.stuntScore
            val newHighScores = cur.highScores.toMutableMap()
            if (runScore > prevScore) {
                newHighScores[scoreKey] = runScore
            }

            val totalStarsAfter = newCompleted.values.sum()
            val newUnlockedWorlds = cur.unlockedWorldIds.toMutableSet()
            WorldCatalog.all.forEach { w ->
                if (!newUnlockedWorlds.contains(w.id) && totalStarsAfter >= w.unlockStarsRequired) {
                    newUnlockedWorlds.add(w.id)
                    newlyUnlockedWorld = w.name
                }
            }

            cur.copy(
                coins = cur.coins + result.totalCoinsEarned,
                completedLevels = newCompleted,
                bestDistances = newBestDist,
                highScores = newHighScores,
                unlockedWorldIds = newUnlockedWorlds
            )
        }
        return newlyUnlockedWorld
    }

    fun setMusicVolume(v: Float) {
        val clamped = v.coerceIn(0f, 1f)
        audio.musicVolume = clamped
        updateSave { it.copy(musicVolume = clamped) }
    }

    fun setSfxVolume(v: Float) {
        val clamped = v.coerceIn(0f, 1f)
        audio.sfxVolume = clamped
        updateSave { it.copy(sfxVolume = clamped) }
    }

    fun setTiltControls(enabled: Boolean) {
        audio.playButton()
        updateSave { it.copy(tiltControlsEnabled = enabled) }
        if (enabled) startSensorListening() else stopSensorListening()
    }

    fun setTiltSensitivity(sens: Float) {
        updateSave { it.copy(tiltSensitivity = sens.coerceIn(0.4f, 1.8f)) }
    }

    fun setShowAirButtons(show: Boolean) {
        audio.playButton()
        updateSave { it.copy(showAirButtons = show) }
    }

    fun resetProgress() {
        audio.playButton()
        val fresh = saveRepo.reset()
        audio.musicVolume = fresh.musicVolume
        audio.sfxVolume = fresh.sfxVolume
        _saveData.value = fresh
        _selectedWorldId.value = "green_hills"
        _selectedMode.value = GameMode.ADVENTURE
    }

    private fun updateSave(transform: (GameSaveData) -> GameSaveData) {
        _saveData.update { old ->
            val updated = transform(old)
            saveRepo.save(updated)
            updated
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopSensorListening()
        audio.release()
    }
}

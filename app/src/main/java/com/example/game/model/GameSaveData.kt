package com.example.game.model

data class GameSaveData(
    val coins: Int = 1200,
    val unlockedVehicles: Set<String> = setOf("dirt_bike", "offroad_jeep"),
    val selectedVehicleId: String = "offroad_jeep",
    val upgrades: Map<String, Map<UpgradeType, Int>> = emptyMap(),
    val completedLevels: Map<String, Int> = emptyMap(), // levelId -> stars (1..3)
    val bestDistances: Map<String, Int> = emptyMap(),   // worldId -> meters
    val highScores: Map<String, Int> = emptyMap(),      // key ("worldId_mode") -> score
    val unlockedWorldIds: Set<String> = setOf("green_hills"),
    val musicVolume: Float = 0.45f,
    val sfxVolume: Float = 0.85f,
    val tiltControlsEnabled: Boolean = false,
    val tiltSensitivity: Float = 1.0f,
    val showAirButtons: Boolean = true
) {
    fun totalStars(): Int = completedLevels.values.sum()

    fun upgradesFor(vehicleId: String): Map<UpgradeType, Int> =
        upgrades[vehicleId] ?: emptyMap()

    fun upgradeLevel(vehicleId: String, type: UpgradeType): Int =
        upgrades[vehicleId]?.get(type) ?: 0

    fun starsForWorld(worldId: String): Int =
        WorldCatalog.levelsForWorld(worldId).sumOf { completedLevels[it.id] ?: 0 }

    fun isWorldUnlocked(world: WorldSpec): Boolean =
        world.index == 0 || unlockedWorldIds.contains(world.id) || totalStars() >= world.unlockStarsRequired
}

sealed class GameScreen {
    data object Splash : GameScreen()
    data object MainMenu : GameScreen()
    data object Garage : GameScreen()
    data object WorldSelect : GameScreen()
    data class LevelSelect(val worldId: String, val mode: GameMode) : GameScreen()
    data object UpgradeShop : GameScreen()
    data object Settings : GameScreen()
    data class Gameplay(val worldId: String, val levelId: String, val mode: GameMode) : GameScreen()
}

data class RunResult(
    val victory: Boolean,
    val endReason: String,
    val starsEarned: Int,
    val distanceMeters: Int,
    val bestDistanceBefore: Int,
    val isNewRecord: Boolean,
    val coinsCollected: Int,
    val distanceBonus: Int,
    val stuntBonus: Int,
    val levelBonus: Int,
    val totalCoinsEarned: Int,
    val flipsCount: Int,
    val maxAirTimeSec: Float,
    val stuntScore: Int,
    val timeElapsedSec: Float,
    val nextLevelId: String?,
    val newlyUnlockedWorldName: String?
)

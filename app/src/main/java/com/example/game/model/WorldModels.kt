package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class GameMode(val title: String, val subtitle: String) {
    ADVENTURE("ADVENTURE", "Reach the finish line & earn stars"),
    ENDLESS("ENDLESS", "Drive as far as you can"),
    TIME_CHALLENGE("TIME ATTACK", "Beat the clock to the gate"),
    STUNT_CHALLENGE("STUNT PRO", "Land flips & big air combos")
}

enum class WorldTheme {
    GREEN_HILLS,
    DESERT_STORM,
    SNOW_MOUNTAIN,
    ROCKY_CANYON,
    VOLCANO_VALLEY,
    SKY_TRACKS
}

data class WorldSpec(
    val id: String,
    val index: Int,
    val name: String,
    val theme: WorldTheme,
    val skyTop: Color,
    val skyBottom: Color,
    val hillFar: Color,
    val hillMid: Color,
    val terrainFillTop: Color,
    val terrainFillBottom: Color,
    val terrainCap: Color,
    val accentColor: Color,
    val surfaceGrip: Float,
    val surfaceDrag: Float,
    val gravityScale: Float,
    val coinMultiplier: Float,
    val unlockStarsRequired: Int,
    val unlockCoinPrice: Int,
    val description: String,
    val difficultyLabel: String
)

data class LevelSpec(
    val id: String,
    val worldId: String,
    val number: Int, // 1..6 per world => 36 total levels
    val name: String,
    val distanceMeters: Int,
    val timeLimitSeconds: Int,
    val targetStuntScore: Int,
    val seed: Int,
    val hillAmplitude: Float,
    val steepness: Float,
    val bridgeCount: Int,
    val rockCount: Int,
    val rampCount: Int,
    val movingObstacleCount: Int,
    val gapCount: Int,
    val rewardCoins: Int,
    val difficultyStars: Int // 1..5
)

object WorldCatalog {
    val all: List<WorldSpec> = listOf(
        WorldSpec(
            id = "green_hills",
            index = 0,
            name = "Green Hills",
            theme = WorldTheme.GREEN_HILLS,
            skyTop = Color(0xFF1995D9),
            skyBottom = Color(0xFFB5F0FF),
            hillFar = Color(0xFF5FA87D),
            hillMid = Color(0xFF3E8E58),
            terrainFillTop = Color(0xFF8D5524),
            terrainFillBottom = Color(0xFF4A2C11),
            terrainCap = Color(0xFF4ADE44),
            accentColor = Color(0xFF22C55E),
            surfaceGrip = 1.0f,
            surfaceDrag = 0.0f,
            gravityScale = 1.0f,
            coinMultiplier = 1.0f,
            unlockStarsRequired = 0,
            unlockCoinPrice = 0,
            description = "Lush sunny meadows, wooden bridges, and smooth starter jumps.",
            difficultyLabel = "EASY"
        ),
        WorldSpec(
            id = "desert_storm",
            index = 1,
            name = "Desert Storm",
            theme = WorldTheme.DESERT_STORM,
            skyTop = Color(0xFFD96A1E),
            skyBottom = Color(0xFFFFE29A),
            hillFar = Color(0xFFC97B3A),
            hillMid = Color(0xFFAA5E24),
            terrainFillTop = Color(0xFFD9953B),
            terrainFillBottom = Color(0xFF7D4415),
            terrainCap = Color(0xFFF6C453),
            accentColor = Color(0xFFF59E0B),
            surfaceGrip = 0.88f,
            surfaceDrag = 0.06f,
            gravityScale = 1.0f,
            coinMultiplier = 1.25f,
            unlockStarsRequired = 4,
            unlockCoinPrice = 1500,
            description = "Sweeping golden dunes, dusty winds, and long air ramps.",
            difficultyLabel = "MEDIUM"
        ),
        WorldSpec(
            id = "snow_mountain",
            index = 2,
            name = "Snow Mountain",
            theme = WorldTheme.SNOW_MOUNTAIN,
            skyTop = Color(0xFF1D4E89),
            skyBottom = Color(0xFFD2ECFA),
            hillFar = Color(0xFF7DA3C6),
            hillMid = Color(0xFF537EA6),
            terrainFillTop = Color(0xFF46627F),
            terrainFillBottom = Color(0xFF1E2F42),
            terrainCap = Color(0xFFF1F5F9),
            accentColor = Color(0xFF38BDF8),
            surfaceGrip = 0.72f,
            surfaceDrag = 0.0f,
            gravityScale = 1.0f,
            coinMultiplier = 1.5f,
            unlockStarsRequired = 9,
            unlockCoinPrice = 3200,
            description = "Slippery alpine ice sheets demand feather-touch throttle control.",
            difficultyLabel = "CHALLENGING"
        ),
        WorldSpec(
            id = "rocky_canyon",
            index = 3,
            name = "Rocky Canyon",
            theme = WorldTheme.ROCKY_CANYON,
            skyTop = Color(0xFF5B3B6B),
            skyBottom = Color(0xFFF5A97F),
            hillFar = Color(0xFF8C4E43),
            hillMid = Color(0xFF6B362E),
            terrainFillTop = Color(0xFF7C3F2C),
            terrainFillBottom = Color(0xFF3B1B14),
            terrainCap = Color(0xFFD97757),
            accentColor = Color(0xFFFB7185),
            surfaceGrip = 1.12f,
            surfaceDrag = 0.02f,
            gravityScale = 1.02f,
            coinMultiplier = 1.75f,
            unlockStarsRequired = 15,
            unlockCoinPrice = 5500,
            description = "Jagged boulders, rickety gorge bridges, and steep ledges.",
            difficultyLabel = "HARD"
        ),
        WorldSpec(
            id = "volcano_valley",
            index = 4,
            name = "Volcano Valley",
            theme = WorldTheme.VOLCANO_VALLEY,
            skyTop = Color(0xFF2B0E14),
            skyBottom = Color(0xFFCF3C17),
            hillFar = Color(0xFF4A1B1A),
            hillMid = Color(0xFF321213),
            terrainFillTop = Color(0xFF2E2323),
            terrainFillBottom = Color(0xFF120B0B),
            terrainCap = Color(0xFFFF6D00),
            accentColor = Color(0xFFFF3D00),
            surfaceGrip = 1.08f,
            surfaceDrag = 0.03f,
            gravityScale = 1.05f,
            coinMultiplier = 2.1f,
            unlockStarsRequired = 22,
            unlockCoinPrice = 8500,
            description = "Scorching basalt ridges, drifting embers, and moving crushers.",
            difficultyLabel = "EXPERT"
        ),
        WorldSpec(
            id = "sky_tracks",
            index = 5,
            name = "Sky Tracks",
            theme = WorldTheme.SKY_TRACKS,
            skyTop = Color(0xFF0E2960),
            skyBottom = Color(0xFF70D6FF),
            hillFar = Color(0xFF93C5FD),
            hillMid = Color(0xFF60A5FA),
            terrainFillTop = Color(0xFF334155),
            terrainFillBottom = Color(0xFF0F172A),
            terrainCap = Color(0xFF38BDF8),
            accentColor = Color(0xFFA855F7),
            surfaceGrip = 1.06f,
            surfaceDrag = 0.0f,
            gravityScale = 0.78f,
            coinMultiplier = 2.5f,
            unlockStarsRequired = 30,
            unlockCoinPrice = 12500,
            description = "Floating cloud islands, low gravity, mega jumps, and chasms!",
            difficultyLabel = "EXTREME"
        )
    )

    private val levelNames: Map<String, List<String>> = mapOf(
        "green_hills" to listOf("Sunny Meadow", "Pine Ridge", "Bridge Run", "Bumpy Orchard", "Emerald Valley", "Summit Sprint"),
        "desert_storm" to listOf("Warm Sands", "Cactus Pass", "Dune Wave", "Mirage Jump", "Sandstorm Climb", "Pyramid Peak"),
        "snow_mountain" to listOf("Frosty Trail", "Ice Switch", "Glacier Drop", "Timber Freeze", "Blizzard Run", "Avalanche Top"),
        "rocky_canyon" to listOf("Red Mesa", "Boulder Hop", "Gorge Bridge", "Canyon Wall", "Rattlesnake Run", "Eagle Crest"),
        "volcano_valley" to listOf("Ash Approach", "Ember Jump", "Lava Ledge", "Crater Climb", "Magma Bridge", "Inferno Peak"),
        "sky_tracks" to listOf("Cloud Deck", "Wind Leap", "Aero Bridge", "Starlight Gap", "Skyline Boost", "Zenith Track")
    )

    // 36 playable handcrafted-progression levels (6 per world)
    val levels: List<LevelSpec> = all.flatMap { world ->
        val names = levelNames[world.id].orEmpty()
        (1..6).map { num ->
            val dFactor = world.index * 0.22f + (num - 1) * 0.09f
            val distance = 520 + world.index * 160 + (num - 1) * 140
            val baseTime = (distance / (11.5f - world.index * 0.35f)).toInt() + 18
            val targetStunt = 400 + world.index * 220 + (num - 1) * 180
            val reward = ((300 + world.index * 240 + (num - 1) * 130) * world.coinMultiplier * 0.65f).toInt()
            LevelSpec(
                id = "${world.id}_$num",
                worldId = world.id,
                number = num,
                name = names.getOrElse(num - 1) { "Stage $num" },
                distanceMeters = distance,
                timeLimitSeconds = baseTime,
                targetStuntScore = targetStunt,
                seed = (world.index + 1) * 1009 + num * 137,
                hillAmplitude = 1.0f + dFactor * 0.65f,
                steepness = 1.0f + dFactor * 0.72f,
                bridgeCount = if (world.theme == WorldTheme.DESERT_STORM) num / 2 else 1 + num / 2,
                rockCount = (if (world.theme == WorldTheme.ROCKY_CANYON || world.theme == WorldTheme.VOLCANO_VALLEY) 3 else 1) + num,
                rampCount = 2 + num / 2,
                movingObstacleCount = if (world.index >= 2 || num >= 4) (num - 1) / 2 + (if (world.index >= 4) 1 else 0) else 0,
                gapCount = if (world.theme == WorldTheme.SKY_TRACKS) 2 + num else if (world.index >= 3 && num >= 3) num / 2 else 0,
                rewardCoins = reward,
                difficultyStars = (1 + world.index / 2 + num / 3).coerceIn(1, 5)
            )
        }
    }

    fun worldById(id: String): WorldSpec = all.firstOrNull { it.id == id } ?: all.first()

    fun levelsForWorld(worldId: String): List<LevelSpec> = levels.filter { it.worldId == worldId }

    fun levelById(id: String): LevelSpec = levels.firstOrNull { it.id == id } ?: levels.first()
}

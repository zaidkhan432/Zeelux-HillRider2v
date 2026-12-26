package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class VehicleCategory(val label: String) {
    MOTORBIKE("BIKES"),
    CAR("CARS"),
    MONSTER_TRUCK("TRUCKS")
}

enum class UpgradeType(
    val displayName: String,
    val shortDesc: String,
    val statAffected: String
) {
    ENGINE("Engine", "Power & acceleration", "POWER"),
    TIRES("Tires", "Slope grip & traction", "GRIP"),
    SUSPENSION("Suspension", "Smooth landings", "STABILITY"),
    FUEL_TANK("Fuel Tank", "Larger fuel reserve", "FUEL"),
    BRAKES("Brakes", "Stronger stopping", "BRAKE"),
    BALANCE("Balance", "Snappier air control", "AIR CTRL")
}

enum class VehicleBodyStyle {
    DIRT_BIKE,
    SPORTS_BIKE,
    HEAVY_BIKE,
    SUPER_BIKE,
    JEEP,
    RALLY_CAR,
    SPORTS_CAR,
    SUV_4X4,
    MONSTER_CLASSIC,
    MONSTER_HEAVY,
    MONSTER_EXTREME
}

data class VehicleSpec(
    val id: String,
    val name: String,
    val category: VehicleCategory,
    val bodyStyle: VehicleBodyStyle,
    val unlockPrice: Int,
    val wheelBase: Float,        // world units between rear and front axle
    val wheelRadius: Float,      // visual + collision radius
    val chassisWidth: Float,
    val chassisHeight: Float,
    val mass: Float,             // higher = heavier feel
    val enginePower: Float,      // drive force scale
    val maxSpeed: Float,         // target linear max speed (units/s)
    val suspensionStiffness: Float,
    val suspensionDamping: Float,
    val suspensionRestLength: Float,
    val grip: Float,             // base friction multiplier
    val brakePower: Float,
    val airTorque: Float,        // flip speed in mid-air
    val fuelCapacity: Float,     // seconds of full-throttle driving equivalent
    val driverOffsetY: Float,    // height of driver's head above chassis center
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
    val rimColor: Color,
    val description: String,
    val baseUpgradeCost: Int
)

data class ComputedVehicleStats(
    val enginePower: Float,
    val maxSpeed: Float,
    val grip: Float,
    val suspensionStiffness: Float,
    val suspensionDamping: Float,
    val fuelCapacity: Float,
    val brakePower: Float,
    val airTorque: Float,
    // Normalized 0..1 ratings for UI bars
    val powerRating: Float,
    val speedRating: Float,
    val gripRating: Float,
    val stabilityRating: Float,
    val fuelRating: Float,
    val brakeRating: Float,
    val balanceRating: Float
)

object VehicleCatalog {
    const val MAX_UPGRADE_LEVEL = 5

    val all: List<VehicleSpec> = listOf(
        // === MOTORBIKES (2-wheel nimble balance physics) ===
        VehicleSpec(
            id = "dirt_bike",
            name = "Dirt Bike",
            category = VehicleCategory.MOTORBIKE,
            bodyStyle = VehicleBodyStyle.DIRT_BIKE,
            unlockPrice = 0,
            wheelBase = 76f,
            wheelRadius = 21f,
            chassisWidth = 74f,
            chassisHeight = 28f,
            mass = 1.0f,
            enginePower = 540f,
            maxSpeed = 610f,
            suspensionStiffness = 22f,
            suspensionDamping = 4.6f,
            suspensionRestLength = 27f,
            grip = 1.05f,
            brakePower = 480f,
            airTorque = 4.8f,
            fuelCapacity = 38f,
            driverOffsetY = 48f,
            primaryColor = Color(0xFFFF6D00),
            secondaryColor = Color(0xFF1F2937),
            accentColor = Color(0xFFFFEA00),
            rimColor = Color(0xFFCBD5E1),
            description = "Agile starter trail bike. Pops easy wheelies and loves flips.",
            baseUpgradeCost = 200
        ),
        VehicleSpec(
            id = "sports_bike",
            name = "Sports Bike",
            category = VehicleCategory.MOTORBIKE,
            bodyStyle = VehicleBodyStyle.SPORTS_BIKE,
            unlockPrice = 2400,
            wheelBase = 80f,
            wheelRadius = 20f,
            chassisWidth = 82f,
            chassisHeight = 26f,
            mass = 1.08f,
            enginePower = 660f,
            maxSpeed = 760f,
            suspensionStiffness = 26f,
            suspensionDamping = 5.4f,
            suspensionRestLength = 24f,
            grip = 1.18f,
            brakePower = 580f,
            airTorque = 5.3f,
            fuelCapacity = 42f,
            driverOffsetY = 44f,
            primaryColor = Color(0xFF00B8D4),
            secondaryColor = Color(0xFF0F172A),
            accentColor = Color(0xFF76FF03),
            rimColor = Color(0xFF00E5FF),
            description = "Razor-fast street rocket built for massive canyon launches.",
            baseUpgradeCost = 320
        ),
        VehicleSpec(
            id = "heavy_bike",
            name = "Heavy Bike",
            category = VehicleCategory.MOTORBIKE,
            bodyStyle = VehicleBodyStyle.HEAVY_BIKE,
            unlockPrice = 5200,
            wheelBase = 88f,
            wheelRadius = 23f,
            chassisWidth = 88f,
            chassisHeight = 30f,
            mass = 1.38f,
            enginePower = 760f,
            maxSpeed = 720f,
            suspensionStiffness = 29f,
            suspensionDamping = 6.1f,
            suspensionRestLength = 27f,
            grip = 1.25f,
            brakePower = 640f,
            airTorque = 4.2f,
            fuelCapacity = 50f,
            driverOffsetY = 47f,
            primaryColor = Color(0xFFDC2626),
            secondaryColor = Color(0xFF334155),
            accentColor = Color(0xFFF59E0B),
            rimColor = Color(0xFFE2E8F0),
            description = "Planted cruiser torque that powers straight up rocky walls.",
            baseUpgradeCost = 420
        ),
        VehicleSpec(
            id = "super_bike",
            name = "Super Bike",
            category = VehicleCategory.MOTORBIKE,
            bodyStyle = VehicleBodyStyle.SUPER_BIKE,
            unlockPrice = 11500,
            wheelBase = 84f,
            wheelRadius = 22f,
            chassisWidth = 88f,
            chassisHeight = 28f,
            mass = 1.15f,
            enginePower = 910f,
            maxSpeed = 900f,
            suspensionStiffness = 32f,
            suspensionDamping = 6.5f,
            suspensionRestLength = 26f,
            grip = 1.36f,
            brakePower = 740f,
            airTorque = 5.9f,
            fuelCapacity = 56f,
            driverOffsetY = 45f,
            primaryColor = Color(0xFF9333EA),
            secondaryColor = Color(0xFF090D16),
            accentColor = Color(0xFF22D3EE),
            rimColor = Color(0xFFFACC15),
            description = "Apex stunt machine with blistering speed and crisp flips.",
            baseUpgradeCost = 580
        ),

        // === CARS (4-wheel independent suspension feel) ===
        VehicleSpec(
            id = "offroad_jeep",
            name = "Off-Road Jeep",
            category = VehicleCategory.CAR,
            bodyStyle = VehicleBodyStyle.JEEP,
            unlockPrice = 0,
            wheelBase = 92f,
            wheelRadius = 22f,
            chassisWidth = 118f,
            chassisHeight = 36f,
            mass = 1.55f,
            enginePower = 610f,
            maxSpeed = 590f,
            suspensionStiffness = 28f,
            suspensionDamping = 5.8f,
            suspensionRestLength = 26f,
            grip = 1.22f,
            brakePower = 540f,
            airTorque = 3.4f,
            fuelCapacity = 46f,
            driverOffsetY = 44f,
            primaryColor = Color(0xFFE53935),
            secondaryColor = Color(0xFF263238),
            accentColor = Color(0xFFFFD54F),
            rimColor = Color(0xFFE2E8F0),
            description = "Trusty 4x4 hill climber. Stable, forgiving, and ready for any slope.",
            baseUpgradeCost = 220
        ),
        VehicleSpec(
            id = "rally_car",
            name = "Rally Car",
            category = VehicleCategory.CAR,
            bodyStyle = VehicleBodyStyle.RALLY_CAR,
            unlockPrice = 3200,
            wheelBase = 98f,
            wheelRadius = 21f,
            chassisWidth = 128f,
            chassisHeight = 32f,
            mass = 1.48f,
            enginePower = 740f,
            maxSpeed = 760f,
            suspensionStiffness = 34f,
            suspensionDamping = 6.8f,
            suspensionRestLength = 24f,
            grip = 1.32f,
            brakePower = 660f,
            airTorque = 3.9f,
            fuelCapacity = 49f,
            driverOffsetY = 38f,
            primaryColor = Color(0xFF2563EB),
            secondaryColor = Color(0xFFF8FAFC),
            accentColor = Color(0xFFFACC15),
            rimColor = Color(0xFFFFC107),
            description = "Low-slung gravel sprayer with wicked grip and fast corner crests.",
            baseUpgradeCost = 340
        ),
        VehicleSpec(
            id = "sports_car",
            name = "Sports Car",
            category = VehicleCategory.CAR,
            bodyStyle = VehicleBodyStyle.SPORTS_CAR,
            unlockPrice = 6800,
            wheelBase = 104f,
            wheelRadius = 20f,
            chassisWidth = 136f,
            chassisHeight = 28f,
            mass = 1.42f,
            enginePower = 850f,
            maxSpeed = 880f,
            suspensionStiffness = 38f,
            suspensionDamping = 7.4f,
            suspensionRestLength = 22f,
            grip = 1.28f,
            brakePower = 740f,
            airTorque = 4.2f,
            fuelCapacity = 52f,
            driverOffsetY = 34f,
            primaryColor = Color(0xFFFFB300),
            secondaryColor = Color(0xFF111827),
            accentColor = Color(0xFFFF3D00),
            rimColor = Color(0xFF334155),
            description = "Aerodynamic turbo coupe engineered to demolish Time Challenges.",
            baseUpgradeCost = 460
        ),
        VehicleSpec(
            id = "suv_4x4",
            name = "4x4 SUV",
            category = VehicleCategory.CAR,
            bodyStyle = VehicleBodyStyle.SUV_4X4,
            unlockPrice = 9200,
            wheelBase = 106f,
            wheelRadius = 26f,
            chassisWidth = 140f,
            chassisHeight = 40f,
            mass = 1.92f,
            enginePower = 920f,
            maxSpeed = 740f,
            suspensionStiffness = 36f,
            suspensionDamping = 7.2f,
            suspensionRestLength = 30f,
            grip = 1.44f,
            brakePower = 720f,
            airTorque = 3.5f,
            fuelCapacity = 66f,
            driverOffsetY = 48f,
            primaryColor = Color(0xFF16A34A),
            secondaryColor = Color(0xFF1E293B),
            accentColor = Color(0xFF4ADE80),
            rimColor = Color(0xFF94A3B8),
            description = "Expedition tank with huge fuel range and unstoppable traction.",
            baseUpgradeCost = 520
        ),

        // === MONSTER TRUCKS (oversized wheels & massive suspension) ===
        VehicleSpec(
            id = "classic_monster",
            name = "Classic Monster",
            category = VehicleCategory.MONSTER_TRUCK,
            bodyStyle = VehicleBodyStyle.MONSTER_CLASSIC,
            unlockPrice = 4500,
            wheelBase = 108f,
            wheelRadius = 34f,
            chassisWidth = 142f,
            chassisHeight = 38f,
            mass = 2.2f,
            enginePower = 880f,
            maxSpeed = 680f,
            suspensionStiffness = 33f,
            suspensionDamping = 6.2f,
            suspensionRestLength = 36f,
            grip = 1.42f,
            brakePower = 680f,
            airTorque = 3.3f,
            fuelCapacity = 58f,
            driverOffsetY = 52f,
            primaryColor = Color(0xFFF97316),
            secondaryColor = Color(0xFF1E293B),
            accentColor = Color(0xFF38BDF8),
            rimColor = Color(0xFFFACC15),
            description = "Sky-high chrome beast that swallows boulders without flinching.",
            baseUpgradeCost = 400
        ),
        VehicleSpec(
            id = "heavy_monster",
            name = "Heavy Monster",
            category = VehicleCategory.MONSTER_TRUCK,
            bodyStyle = VehicleBodyStyle.MONSTER_HEAVY,
            unlockPrice = 10200,
            wheelBase = 114f,
            wheelRadius = 37f,
            chassisWidth = 152f,
            chassisHeight = 42f,
            mass = 2.55f,
            enginePower = 1050f,
            maxSpeed = 740f,
            suspensionStiffness = 38f,
            suspensionDamping = 7.0f,
            suspensionRestLength = 39f,
            grip = 1.52f,
            brakePower = 780f,
            airTorque = 3.1f,
            fuelCapacity = 66f,
            driverOffsetY = 56f,
            primaryColor = Color(0xFF14B8A6),
            secondaryColor = Color(0xFF0F172A),
            accentColor = Color(0xFFF43F5E),
            rimColor = Color(0xFF2DD4BF),
            description = "Heavy-duty crawler built to crush Volcano Valley cliffs.",
            baseUpgradeCost = 540
        ),
        VehicleSpec(
            id = "extreme_monster",
            name = "Extreme Monster",
            category = VehicleCategory.MONSTER_TRUCK,
            bodyStyle = VehicleBodyStyle.MONSTER_EXTREME,
            unlockPrice = 16500,
            wheelBase = 120f,
            wheelRadius = 40f,
            chassisWidth = 158f,
            chassisHeight = 44f,
            mass = 2.4f,
            enginePower = 1260f,
            maxSpeed = 870f,
            suspensionStiffness = 44f,
            suspensionDamping = 7.8f,
            suspensionRestLength = 42f,
            grip = 1.66f,
            brakePower = 880f,
            airTorque = 4.1f,
            fuelCapacity = 74f,
            driverOffsetY = 58f,
            primaryColor = Color(0xFFE11D48),
            secondaryColor = Color(0xFF090D16),
            accentColor = Color(0xFFFBBF24),
            rimColor = Color(0xFFFF5A1F),
            description = "Ultimate twin-turbo juggernaut. Dominates every world on earth.",
            baseUpgradeCost = 700
        )
    )

    fun byId(id: String): VehicleSpec = all.firstOrNull { it.id == id } ?: all.first()

    fun upgradeCost(spec: VehicleSpec, currentLevel: Int): Int {
        if (currentLevel >= MAX_UPGRADE_LEVEL) return 0
        val mult = when (currentLevel) {
            0 -> 1.0f
            1 -> 1.75f
            2 -> 2.8f
            3 -> 4.3f
            else -> 6.4f
        }
        return ((spec.baseUpgradeCost * mult) / 10f).toInt() * 10
    }

    fun computeStats(spec: VehicleSpec, levels: Map<UpgradeType, Int>): ComputedVehicleStats {
        val eng = levels[UpgradeType.ENGINE] ?: 0
        val tire = levels[UpgradeType.TIRES] ?: 0
        val susp = levels[UpgradeType.SUSPENSION] ?: 0
        val fuel = levels[UpgradeType.FUEL_TANK] ?: 0
        val brk = levels[UpgradeType.BRAKES] ?: 0
        val bal = levels[UpgradeType.BALANCE] ?: 0

        val power = spec.enginePower * (1f + eng * 0.11f)
        val speed = spec.maxSpeed * (1f + eng * 0.065f)
        val grip = spec.grip * (1f + tire * 0.10f)
        val stiffness = spec.suspensionStiffness * (1f + susp * 0.09f)
        val damping = spec.suspensionDamping * (1f + susp * 0.10f)
        val fuelCap = spec.fuelCapacity * (1f + fuel * 0.14f)
        val brake = spec.brakePower * (1f + brk * 0.12f)
        val air = spec.airTorque * (1f + bal * 0.12f)

        return ComputedVehicleStats(
            enginePower = power,
            maxSpeed = speed,
            grip = grip,
            suspensionStiffness = stiffness,
            suspensionDamping = damping,
            fuelCapacity = fuelCap,
            brakePower = brake,
            airTorque = air,
            powerRating = (power / 1950f).coerceIn(0.15f, 1f),
            speedRating = (speed / 1200f).coerceIn(0.15f, 1f),
            gripRating = (grip / 2.5f).coerceIn(0.15f, 1f),
            stabilityRating = (stiffness / 65f).coerceIn(0.15f, 1f),
            fuelRating = (fuelCap / 125f).coerceIn(0.15f, 1f),
            brakeRating = (brake / 1400f).coerceIn(0.15f, 1f),
            balanceRating = (air / 9.5f).coerceIn(0.15f, 1f)
        )
    }
}

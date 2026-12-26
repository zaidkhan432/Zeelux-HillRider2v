package com.example

import com.example.game.engine.InputState
import com.example.game.engine.PhysicsEngine
import com.example.game.engine.TerrainGenerator
import com.example.game.model.GameMode
import com.example.game.model.UpgradeType
import com.example.game.model.VehicleCatalog
import com.example.game.model.WorldCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HillRiderPhysicsTest {

    @Test
    fun catalogHasAllRequiredVehiclesWorldsAndLevels() {
        assertEquals(11, VehicleCatalog.all.size)
        assertEquals(6, WorldCatalog.all.size)
        assertEquals(36, WorldCatalog.levels.size)
        assertEquals(4, GameMode.entries.size)
        assertEquals(6, UpgradeType.entries.size)
    }

    @Test
    fun upgradesIncreaseVehiclePerformanceStats() {
        val jeep = VehicleCatalog.byId("offroad_jeep")
        val baseStats = VehicleCatalog.computeStats(jeep, emptyMap())
        val upgradedStats = VehicleCatalog.computeStats(
            jeep,
            mapOf(
                UpgradeType.ENGINE to 3,
                UpgradeType.TIRES to 3,
                UpgradeType.SUSPENSION to 3,
                UpgradeType.FUEL_TANK to 3,
                UpgradeType.BRAKES to 3,
                UpgradeType.BALANCE to 3
            )
        )
        assertTrue(upgradedStats.enginePower > baseStats.enginePower)
        assertTrue(upgradedStats.maxSpeed > baseStats.maxSpeed)
        assertTrue(upgradedStats.grip > baseStats.grip)
        assertTrue(upgradedStats.suspensionStiffness > baseStats.suspensionStiffness)
        assertTrue(upgradedStats.fuelCapacity > baseStats.fuelCapacity)
        assertTrue(upgradedStats.brakePower > baseStats.brakePower)
        assertTrue(upgradedStats.airTorque > baseStats.airTorque)
    }

    @Test
    fun allVehiclesDriveForwardAndConsumeFuel() {
        val world = WorldCatalog.all.first()
        val level = WorldCatalog.levelsForWorld(world.id).first()
        for (vehicle in VehicleCatalog.all) {
            val terrain = TerrainGenerator(world, level, GameMode.ADVENTURE)
            val stats = VehicleCatalog.computeStats(vehicle, emptyMap())
            val physics = PhysicsEngine(vehicle, stats, world, level, GameMode.ADVENTURE, terrain, 0)
            val startX = physics.x
            val startFuel = physics.fuel
            repeat(120) {
                physics.step(1f / 60f, InputState(gas = true))
            }
            assertTrue("${vehicle.name} should move forward", physics.x > startX + 80f)
            assertTrue("${vehicle.name} should consume fuel", physics.fuel < startFuel)
            assertTrue("${vehicle.name} position must stay finite", physics.x.isFinite() && physics.y.isFinite())
        }
    }
}

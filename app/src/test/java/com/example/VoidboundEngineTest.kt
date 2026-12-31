package com.example

import com.example.game.engine.AudioEngine
import com.example.game.engine.GameEngine
import com.example.game.engine.LightingEngine
import com.example.game.model.LevelHazard
import com.example.game.model.PetType
import com.example.game.model.PlanetId
import com.example.game.model.SpellType
import com.example.game.model.TileType
import com.example.game.model.WallSegment
import com.example.game.model.WeaponType
import com.example.game.world.TileMapHelpers
import com.example.game.world.WorldBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.hypot

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VoidboundEngineTest {

    @Test
    fun worldBuilder_createsTenWorldsTwoSectorsEachAndTenSecretRooms() {
        val builder = WorldBuilder()
        // 10 worlds * (2 sectors + 1 secret vault room) = 30 areas
        assertEquals(10, PlanetId.entries.size)
        assertEquals(30, builder.getAllAreas().size)
        assertEquals(PlanetId.FOREST, PlanetId.fromId("forgotten_frontier"))

        var mimicCount = 0
        val hazardTypes = mutableSetOf<LevelHazard>()

        for (planet in PlanetId.entries) {
            for (sector in 1..2) {
                val area = builder.getPlanetSector(planet, sector)
                assertFalse("Sector $sector should not be flagged as room on ${planet.displayName}", area.isRoom)
                assertTrue("Area ${area.id} must have occlusion segments", area.segments.isNotEmpty())
                assertTrue("Area ${area.id} must have doors", area.doors.isNotEmpty())
                assertTrue("Area ${area.id} must have portals", area.portals.isNotEmpty())
                val sx = (area.spawnX / area.tileSize).toInt()
                val sy = (area.spawnY / area.tileSize).toInt()
                assertFalse(
                    "Spawn must be walkable on ${area.id}",
                    TileType.isSolid(area.tiles[sy * area.width + sx]),
                )
                hazardTypes.add(area.hazard)
            }
        }

        // Check every door destination resolves cleanly and mimics exist across worlds
        for (area in builder.getAllAreas()) {
            mimicCount += area.treasures.count { it.isMimicTrap }
            for (door in area.doors) {
                val dest = builder.getArea(door.targetAreaId)
                assertEquals(door.targetAreaId, dest.id)
            }
        }
        assertTrue("Expected mimic loot box traps across worlds", mimicCount > 0)
        assertTrue("Expected multiple dynamic level hazards across worlds", hazardTypes.size >= 3)
    }

    @Test
    fun lightingEngine_raycastIsBlockedByWallSegment() {
        val lighting = LightingEngine()
        val outX = FloatArray(216)
        val outY = FloatArray(216)
        val wall = listOf(WallSegment(50f, -200f, 50f, 200f))
        val count = lighting.computeVisibilityPolygon(0f, 0f, 300f, wall, highPrecision = true, outX = outX, outY = outY)
        assertTrue(count > 0)
        val rightRayDist = hypot(outX[0], outY[0])
        assertTrue("Expected ray to be occluded near wall (got $rightRayDist)", rightRayDist < 80f)
        val leftIdx = count / 2
        val leftRayDist = hypot(outX[leftIdx], outY[leftIdx])
        assertTrue("Expected unoccluded ray to reach near radius (got $leftRayDist)", leftRayDist > 290f)
    }

    @Test
    fun tileMapCollision_preventsWalkingIntoWall() {
        val w = 5
        val h = 5
        val ts = 64f
        val tiles = IntArray(w * h) { TileType.FLOOR }
        tiles[2 * w + 3] = TileType.WALL
        val out = FloatArray(2)
        TileMapHelpers.resolveCircleCollision(tiles, w, h, ts, 3 * ts - 4f, 2.5f * ts, 18f, out)
        assertTrue("Circle should be pushed left outside wall tile x=${out[0]}", out[0] <= 3 * ts - 18f + 0.5f)
    }

    @Test
    fun gameEngine_saveRestoreArsenalAndSectorTravel() {
        val builder = WorldBuilder()
        val audio = AudioEngine()
        val engine = GameEngine(
            worldBuilder = builder,
            audioEngine = audio,
            onAutoSave = {},
            onHaptic = {},
            onOpenShrineUpgrades = {},
            onOpenPortalPicker = {},
        )
        engine.startNewGame()
        // Initial coins=40, crystals=6 -> cannot afford radius Lv1 or Plasma Blaster yet
        assertFalse(engine.buyUpgrade("radius"))
        assertFalse(engine.equipOrBuyWeapon(WeaponType.PLASMA_BLASTER))

        val save = engine.buildSaveData().copy(
            coins = 600,
            crystals = 60,
            starShards = 2,
            keys = 1,
            collectedTreasureIds = setOf("t_f_coins_1", "t_ro_key"),
            openedDoorIds = setOf("door_frontier_vault"),
            unlockedPortalIds = setOf("portal_frontier_to_depths"),
        )
        engine.loadFromSave(save)
        assertEquals(600, engine.coins)
        assertEquals(2, engine.starShards)
        assertTrue(engine.collectedTreasureIds.contains("t_ro_key"))
        assertTrue(engine.unlockedPortalIds.contains("portal_frontier_to_depths"))

        // Upgrade lamp and buy/equip weapon, spell, and companion pet
        assertTrue(engine.buyUpgrade("radius"))
        assertEquals(2, engine.upgrades.radiusLevel)

        assertTrue(engine.equipOrBuyWeapon(WeaponType.PLASMA_BLASTER))
        assertEquals(WeaponType.PLASMA_BLASTER, engine.equippedWeapon)

        assertTrue(engine.equipOrBuySpell(SpellType.CHAIN_LIGHTNING))
        assertEquals(SpellType.CHAIN_LIGHTNING, engine.equippedSpell)

        assertTrue(engine.equipOrBuyPet(PetType.MECH_DRONE))
        assertEquals(PetType.MECH_DRONE, engine.equippedPet)

        // Round-trip save retains arsenal unlocks
        val persisted = engine.buildSaveData()
        assertTrue(persisted.unlockedWeapons.contains(WeaponType.PLASMA_BLASTER.id))
        assertTrue(persisted.unlockedSpells.contains(SpellType.CHAIN_LIGHTNING.id))
        assertTrue(persisted.unlockedPets.contains(PetType.MECH_DRONE.id))
        assertEquals(WeaponType.PLASMA_BLASTER, persisted.equippedWeapon)

        // Travel to Sci-Fi Lab Sector 2 and verify Helix Overmind boss, merchant, quest & crafting
        engine.travelToPlanet(PlanetId.SCIFI_LAB, sectorIndex = 2)
        repeat(40) { engine.update(0.03f) }
        assertEquals(PlanetId.SCIFI_LAB, engine.currentArea.planetId)
        assertEquals(2, engine.currentArea.sectorIndex)
        assertTrue("Expected merchant NPC in sector", engine.currentArea.merchants.isNotEmpty())
        assertTrue("Expected Helix Overmind boss", engine.enemies.any { it.type == com.example.game.model.EnemyType.LAB_OVERMIND })
        assertNotNull("Expected active sector quest", engine.activeQuest)

        // Verify crafting potions & key sigil
        assertTrue(engine.craftSpeedPotion())
        assertTrue(engine.craftOilPotion())
        assertTrue(engine.craftKeySigil())
        assertTrue(engine.keys >= 2)

        // Verify Vampire Lord boss exists in Crimson Keep Sector 2
        val castleS2 = builder.getPlanetSector(PlanetId.VAMPIRE_CASTLE, 2)
        assertTrue(castleS2.enemySpawns.any { it.type == com.example.game.model.EnemyType.VAMPIRE_LORD })

        assertNotNull(engine.buildHudSnapshot(false))
    }
}

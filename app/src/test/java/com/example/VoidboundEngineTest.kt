package com.example

import com.example.game.engine.AudioEngine
import com.example.game.engine.GameEngine
import com.example.game.engine.LightingEngine
import com.example.game.model.PlanetId
import com.example.game.model.TileType
import com.example.game.model.WallSegment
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
    fun worldBuilder_createsAllFourPlanetsAndEightIndependentRooms() {
        val builder = WorldBuilder()
        // 4 planets + 8 rooms = 12 areas
        assertEquals(12, builder.getAllAreas().size)
        for (planet in PlanetId.entries) {
            val overworld = builder.getPlanetOverworld(planet)
            assertFalse("Overworld should not be flagged as room", overworld.isRoom)
            assertTrue("Overworld must have occlusion segments", overworld.segments.isNotEmpty())
            assertTrue("Overworld must have doors", overworld.doors.isNotEmpty())
            assertTrue("Overworld must have portals", overworld.portals.isNotEmpty())
            // Spawn tile must be walkable
            val sx = (overworld.spawnX / overworld.tileSize).toInt()
            val sy = (overworld.spawnY / overworld.tileSize).toInt()
            assertFalse("Spawn must be walkable on ${planet.displayName}", TileType.isSolid(overworld.tiles[sy * overworld.width + sx]))
        }
        // Check door destinations all resolve cleanly
        for (area in builder.getAllAreas()) {
            for (door in area.doors) {
                val dest = builder.getArea(door.targetAreaId)
                assertEquals(door.targetAreaId, dest.id)
            }
        }
    }

    @Test
    fun lightingEngine_raycastIsBlockedByWallSegment() {
        val lighting = LightingEngine()
        val outX = FloatArray(216)
        val outY = FloatArray(216)
        val wall = listOf(WallSegment(50f, -200f, 50f, 200f))
        val count = lighting.computeVisibilityPolygon(0f, 0f, 300f, wall, highPrecision = true, outX = outX, outY = outY)
        assertTrue(count > 0)
        // Rays pointing right (+X) must terminate near x = 50 + wallRimBias(14) = 64, well short of 300!
        val rightRayDist = hypot(outX[0], outY[0])
        assertTrue("Expected ray to be occluded near wall (got $rightRayDist)", rightRayDist < 80f)
        // Rays pointing left (-X) must reach full radius (300)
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
        tiles[2 * w + 3] = TileType.WALL // Wall directly east of center (2,2)
        val out = FloatArray(2)
        TileMapHelpers.resolveCircleCollision(tiles, w, h, ts, 3 * ts - 4f, 2.5f * ts, 18f, out)
        assertTrue("Circle should be pushed left outside wall tile x=${out[0]}", out[0] <= 3 * ts - 18f + 0.5f)
    }

    @Test
    fun gameEngine_saveAndRestorePreservesProgress() {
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
        val upgraded = engine.buyUpgrade("radius")
        // Initial coins=25, crystals=4, radius Lv1 cost is 45c/6cr -> cannot buy yet
        assertFalse(upgraded)

        val save = engine.buildSaveData().copy(
            coins = 200,
            crystals = 30,
            starShards = 1,
            keys = 1,
            collectedTreasureIds = setOf("t_f_coins_1", "t_ro_key"),
            openedDoorIds = setOf("door_frontier_vault"),
            unlockedPortalIds = setOf("portal_frontier_to_depths"),
        )
        engine.loadFromSave(save)
        assertEquals(200, engine.coins)
        assertEquals(1, engine.starShards)
        assertTrue(engine.collectedTreasureIds.contains("t_ro_key"))
        assertTrue(engine.unlockedPortalIds.contains("portal_frontier_to_depths"))
        assertTrue("Should afford radius upgrade after restore", engine.buyUpgrade("radius"))
        assertEquals(2, engine.upgrades.radiusLevel)
        assertNotNull(engine.buildHudSnapshot(false))
    }
}

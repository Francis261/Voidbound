package com.example.game.world

import android.graphics.Color
import com.example.game.model.DoorDef
import com.example.game.model.EnemySpawnDef
import com.example.game.model.EnemyType
import com.example.game.model.LightKind
import com.example.game.model.LightSourceDef
import com.example.game.model.PlanetId
import com.example.game.model.PortalDef
import com.example.game.model.PropDef
import com.example.game.model.PropKind
import com.example.game.model.ShrineDef
import com.example.game.model.TileType
import com.example.game.model.TreasureDef
import com.example.game.model.TreasureKind
import com.example.game.model.TreasureRarity
import com.example.game.model.WorldArea
import kotlin.random.Random

/**
 * Constructs the complete interconnected VOIDBOUND universe:
 * 4 planets (overworlds moving generally upward with branching routes and secret alcoves)
 * + 8 independent explorable rooms (2 per planet, each with distinct lighting and encounters).
 */
class WorldBuilder {

    val tileSize: Float = 64f
    private val areas = LinkedHashMap<String, WorldArea>()
    private val allTreasuresList = ArrayList<TreasureDef>()

    init {
        buildForgottenFrontier()
        buildHollowDepths()
        buildLostCivilization()
        buildDemonicRealm()
    }

    fun getArea(id: String): WorldArea = areas[id] ?: areas.getValue(PlanetId.FORGOTTEN_FRONTIER.id)

    fun getPlanetOverworld(planetId: PlanetId): WorldArea = getArea(planetId.id)

    fun getAllAreas(): Collection<WorldArea> = areas.values

    fun getAllTreasures(): List<TreasureDef> = allTreasuresList

    fun totalTreasureCount(): Int = allTreasuresList.size

    private fun register(area: WorldArea) {
        areas[area.id] = area
        allTreasuresList.addAll(area.treasures)
    }

    private fun tx(tileX: Int): Float = (tileX + 0.5f) * tileSize
    private fun ty(tileY: Int): Float = (tileY + 0.5f) * tileSize

    private class Grid(val w: Int, val h: Int, fillTile: Int = TileType.WALL) {
        val data = IntArray(w * h) { fillTile }

        fun set(x: Int, y: Int, tile: Int) {
            if (x in 0 until w && y in 0 until h) {
                data[y * w + x] = tile
            }
        }

        fun get(x: Int, y: Int): Int {
            if (x !in 0 until w || y !in 0 until h) return TileType.WALL
            return data[y * w + x]
        }

        fun fillRect(x1: Int, y1: Int, x2: Int, y2: Int, tile: Int) {
            for (y in y1..y2) {
                for (x in x1..x2) set(x, y, tile)
            }
        }

        fun borderWalls() {
            for (x in 0 until w) {
                set(x, 0, TileType.WALL)
                set(x, h - 1, TileType.WALL)
            }
            for (y in 0 until h) {
                set(0, y, TileType.WALL)
                set(w - 1, y, TileType.WALL)
            }
        }

        fun corridorV(cx: Int, y1: Int, y2: Int, halfWidth: Int = 1, tile: Int = TileType.PATH) {
            val lo = minOf(y1, y2)
            val hi = maxOf(y1, y2)
            for (y in lo..hi) {
                for (x in (cx - halfWidth)..(cx + halfWidth)) set(x, y, tile)
            }
        }

        fun corridorH(cy: Int, x1: Int, x2: Int, halfHeight: Int = 1, tile: Int = TileType.PATH) {
            val lo = minOf(x1, x2)
            val hi = maxOf(x1, x2)
            for (x in lo..hi) {
                for (y in (cy - halfHeight)..(cy + halfHeight)) set(x, y, tile)
            }
        }

        fun organicClearing(cx: Int, cy: Int, rx: Int, ry: Int, tile: Int, rng: Random) {
            for (y in (cy - ry)..(cy + ry)) {
                for (x in (cx - rx)..(cx + rx)) {
                    val nx = (x - cx).toFloat() / rx.coerceAtLeast(1)
                    val ny = (y - cy).toFloat() / ry.coerceAtLeast(1)
                    val jitter = (rng.nextFloat() - 0.5f) * 0.22f
                    if (nx * nx + ny * ny <= 1.0f + jitter) {
                        set(x, y, tile)
                    }
                }
            }
        }
    }

    private fun finalizeArea(
        id: String,
        name: String,
        subtitle: String,
        planetId: PlanetId,
        isRoom: Boolean,
        grid: Grid,
        spawnTileX: Int,
        spawnTileY: Int,
        ambientDarknessColor: Int,
        ambientIntensity: Float,
        lights: List<LightSourceDef>,
        props: List<PropDef>,
        doors: List<DoorDef>,
        portals: List<PortalDef>,
        treasures: List<TreasureDef>,
        enemySpawns: List<EnemySpawnDef>,
        shrines: List<ShrineDef> = emptyList(),
    ): WorldArea {
        grid.borderWalls()
        val segments = TileMapHelpers.buildOcclusionSegments(grid.data, grid.w, grid.h, tileSize)
        val walkable = TileMapHelpers.countWalkableTiles(grid.data)
        return WorldArea(
            id = id,
            name = name,
            subtitle = subtitle,
            planetId = planetId,
            isRoom = isRoom,
            width = grid.w,
            height = grid.h,
            tileSize = tileSize,
            tiles = grid.data,
            spawnX = tx(spawnTileX),
            spawnY = ty(spawnTileY),
            ambientDarknessColor = ambientDarknessColor,
            ambientIntensity = ambientIntensity,
            lights = lights,
            props = props,
            doors = doors,
            portals = portals,
            treasures = treasures,
            enemySpawns = enemySpawns,
            shrines = shrines,
            segments = segments,
            totalWalkableTiles = walkable,
        )
    }

    // -------------------------------------------------------------------------
    // PLANET 1: THE FORGOTTEN FRONTIER (Core Vertical Slice + Branching World)
    // -------------------------------------------------------------------------
    private fun buildForgottenFrontier() {
        val rng = Random(101)
        val p = PlanetId.FORGOTTEN_FRONTIER
        val g = Grid(36, 56, TileType.WALL)

        // Starting landing clearing (bottom center, player moves upward!)
        g.organicClearing(18, 49, 6, 4, TileType.FLOOR, rng)
        g.fillRect(16, 46, 20, 51, TileType.PATH)

        // Central ascending ridge path
        g.corridorV(18, 36, 48, 2, TileType.PATH)

        // Crossroads Hub (dramatic multi-path intersection!)
        g.organicClearing(18, 34, 6, 4, TileType.MOSS_FLOOR, rng)
        g.fillRect(15, 32, 21, 36, TileType.PATH)
        // Shadow-casting ancient pillars at crossroads
        g.set(14, 32, TileType.PILLAR)
        g.set(22, 32, TileType.PILLAR)
        g.set(14, 36, TileType.PILLAR)
        g.set(22, 36, TileType.PILLAR)

        // WEST BRANCH -> Abandoned Outpost (unlocked door!)
        g.corridorH(34, 7, 15, 2, TileType.PATH)
        g.corridorV(7, 24, 35, 2, TileType.MOSS_FLOOR)
        g.fillRect(4, 19, 10, 25, TileType.FLOOR)
        // Outpost facade wall with doorway recess
        g.fillRect(4, 18, 10, 18, TileType.WALL)
        g.set(7, 18, TileType.METAL_FLOOR)
        g.set(7, 19, TileType.METAL_FLOOR)

        // EAST BRANCH -> Secret Dark Cave Alcove (coins + rare crystal + Shadow Stalker!)
        g.corridorH(34, 21, 29, 1, TileType.MOSS_FLOOR)
        g.corridorV(29, 25, 34, 2, TileType.FLOOR)
        g.organicClearing(29, 24, 4, 3, TileType.MOSS_FLOOR, rng)
        g.set(27, 25, TileType.PILLAR)
        g.set(31, 23, TileType.PILLAR)

        // Upper bridge linking West & Central & East
        g.corridorH(24, 9, 27, 1, TileType.PATH)

        // Central Northern Ruin Hall (pillars create incredible raycast shadows!)
        g.corridorV(18, 15, 31, 2, TileType.PATH)
        g.fillRect(13, 16, 23, 25, TileType.FLOOR)
        g.set(15, 19, TileType.PILLAR)
        g.set(21, 19, TileType.PILLAR)
        g.set(15, 23, TileType.PILLAR)
        g.set(21, 23, TileType.PILLAR)

        // EAST-NORTH LOCKED CRYPT (requires Key Sigil found in Abandoned Outpost!)
        g.corridorH(18, 22, 29, 1, TileType.RUNE_FLOOR)
        g.fillRect(27, 14, 32, 19, TileType.FLOOR)
        g.set(29, 14, TileType.RUNE_FLOOR)

        // Northern Portal Sanctuary (twin ancient obelisks at the summit!)
        g.corridorV(18, 8, 16, 2, TileType.RUNE_FLOOR)
        g.organicClearing(18, 7, 7, 4, TileType.RUNE_FLOOR, rng)
        g.set(13, 5, TileType.PILLAR)
        g.set(23, 5, TileType.PILLAR)
        g.set(14, 9, TileType.PILLAR)
        g.set(22, 9, TileType.PILLAR)

        val lights = listOf(
            // Starting crashed beacon (gentle warm-cyan guide light)
            LightSourceDef(tx(18), ty(49), 210f, Color.rgb(112, 235, 210), 0.72f, 2.2f, 0.08f, true, LightKind.BEACON),
            // Distant brazier near crossroads to tease upward exploration
            LightSourceDef(tx(18), ty(35), 145f, Color.rgb(255, 178, 88), 0.62f, 4.0f, 0.14f, true, LightKind.BRAZIER),
            // Faint emergency light outside Abandoned Outpost door
            LightSourceDef(tx(7), ty(19), 150f, Color.rgb(255, 162, 74), 0.6f, 5.2f, 0.18f, false, LightKind.EMERGENCY_STRIP),
            // Subtle bioluminescent mushroom glow in eastern cavern
            LightSourceDef(tx(30), ty(23), 130f, Color.rgb(86, 214, 158), 0.5f, 1.8f, 0.09f, false, LightKind.CRYSTAL),
            // Faint rune shimmer near locked vault door
            LightSourceDef(tx(29), ty(15), 120f, Color.rgb(168, 118, 255), 0.52f, 2.5f, 0.10f, false, LightKind.ALTAR),
            // Sanctuary braziers flanking the ancient portal
            LightSourceDef(tx(14), ty(7), 165f, Color.rgb(246, 184, 92), 0.68f, 3.3f, 0.12f, true, LightKind.BRAZIER),
            LightSourceDef(tx(22), ty(7), 165f, Color.rgb(246, 184, 92), 0.68f, 3.6f, 0.12f, true, LightKind.BRAZIER),
        )

        val props = buildList {
            add(PropDef(tx(15), ty(48), PropKind.TERMINAL_CONSOLE, 1.0f, 1))
            add(PropDef(tx(21), ty(47), PropKind.RUIN_CRATE, 1.0f, 2))
            add(PropDef(tx(14), ty(42), PropKind.ALIEN_FERN, 1.2f, 3))
            add(PropDef(tx(22), ty(41), PropKind.DEAD_TREE, 1.15f, 4))
            add(PropDef(tx(18), ty(35), PropKind.BRAZIER_STAND, 1.0f, 5))
            add(PropDef(tx(12), ty(34), PropKind.CARVED_OBELISK, 1.0f, 6))
            add(PropDef(tx(5), ty(22), PropKind.RUIN_CRATE, 1.0f, 7))
            add(PropDef(tx(9), ty(21), PropKind.BANNER_POLE, 1.1f, 8))
            add(PropDef(tx(30), ty(23), PropKind.CRYSTAL_CLUSTER, 1.1f, 9))
            add(PropDef(tx(28), ty(27), PropKind.BONE_PILE, 0.95f, 10))
            add(PropDef(tx(14), ty(21), PropKind.RUBBLE, 1.0f, 11))
            add(PropDef(tx(22), ty(20), PropKind.FLOOR_SKELETON, 1.0f, 12))
            add(PropDef(tx(14), ty(7), PropKind.BRAZIER_STAND, 1.0f, 13))
            add(PropDef(tx(22), ty(7), PropKind.BRAZIER_STAND, 1.0f, 14))
            add(PropDef(tx(25), ty(34), PropKind.ALIEN_FERN, 1.0f, 15))
            add(PropDef(tx(11), ty(33), PropKind.DEAD_TREE, 1.1f, 16))
        }

        val doors = listOf(
            DoorDef(
                id = "door_frontier_outpost",
                label = "Abandoned Outpost",
                x = tx(7),
                y = ty(18),
                targetAreaId = "room_frontier_outpost",
                targetSpawnX = tx(6),
                targetSpawnY = ty(10),
                isLocked = false,
            ),
            DoorDef(
                id = "door_frontier_vault",
                label = "Overgrown Vault",
                x = tx(29),
                y = ty(14),
                targetAreaId = "room_frontier_vault",
                targetSpawnX = tx(6),
                targetSpawnY = ty(10),
                isLocked = true,
            ),
        )

        val portals = listOf(
            PortalDef(
                id = "portal_frontier_to_depths",
                label = "Depths Gate",
                x = tx(18),
                y = ty(6),
                defaultTargetPlanet = PlanetId.HOLLOW_DEPTHS,
                shardsRequired = 1,
            )
        )

        val treasures = listOf(
            TreasureDef("t_f_coins_1", "Ancient Star-Coins", "Weathered coins left by an early surveyor.", TreasureKind.COINS, TreasureRarity.COMMON, tx(20), ty(43), coinValue = 30, planetId = p),
            TreasureDef("t_f_crys_1", "Verdant Shard", "Faintly humming crystal hidden behind vines.", TreasureKind.CRYSTAL, TreasureRarity.COMMON, tx(13), ty(34), crystalValue = 5, coinValue = 15, planetId = p),
            TreasureDef("t_f_coins_2", "Surveyor's Cache", "A rusted satchel tucked near the eastern cliff.", TreasureKind.COINS, TreasureRarity.COMMON, tx(31), ty(22), coinValue = 45, crystalValue = 3, planetId = p),
            TreasureDef("t_f_relic_1", "Whispering Idol", "Carved stone figurine that warms in lantern light.", TreasureKind.RELIC, TreasureRarity.RARE, tx(29), ty(25), coinValue = 65, crystalValue = 6, planetId = p),
            TreasureDef("t_f_med_1", "Field Medkit", "Sealed medical patch kit.", TreasureKind.MEDKIT, TreasureRarity.COMMON, tx(14), ty(17), planetId = p),
            TreasureDef("t_f_tech_1", "Starlight Compass", "Lost navigation relic pointing toward hidden vaults.", TreasureKind.LOST_TECH, TreasureRarity.RARE, tx(22), ty(17), coinValue = 70, crystalValue = 5, planetId = p),
        )

        val enemies = listOf(
            EnemySpawnDef("e_f_scout_1", EnemyType.VOIDLING_SCOUT, tx(19), ty(40)),
            EnemySpawnDef("e_f_stalker_1", EnemyType.SHADOW_STALKER, tx(29), ty(26)),
            EnemySpawnDef("e_f_scout_2", EnemyType.VOIDLING_SCOUT, tx(9), ty(29)),
            EnemySpawnDef("e_f_mimic_1", EnemyType.UMBRAL_MIMIC, tx(16), ty(21)),
            EnemySpawnDef("e_f_wraith_1", EnemyType.LAMP_WRAITH, tx(19), ty(12)),
        )

        val shrines = listOf(
            ShrineDef("shrine_frontier", "Sanctuary Brazier", tx(16), ty(34))
        )

        register(
            finalizeArea(
                id = p.id,
                name = p.displayName,
                subtitle = p.subtitle,
                planetId = p,
                isRoom = false,
                grid = g,
                spawnTileX = 18,
                spawnTileY = 49,
                ambientDarknessColor = p.ambientDarknessColor,
                ambientIntensity = 0.96f,
                lights = lights,
                props = props,
                doors = doors,
                portals = portals,
                treasures = treasures,
                enemySpawns = enemies,
                shrines = shrines,
            )
        )

        // Independent Room 1A: Abandoned Outpost (Naturally warm emergency lighting!)
        val ro = Grid(13, 13, TileType.WALL)
        ro.fillRect(2, 2, 10, 10, TileType.METAL_FLOOR)
        ro.set(4, 5, TileType.PILLAR)
        ro.set(8, 5, TileType.PILLAR)
        register(
            finalizeArea(
                id = "room_frontier_outpost",
                name = "Abandoned Outpost",
                subtitle = "Station 04 · Emergency Power",
                planetId = p,
                isRoom = true,
                grid = ro,
                spawnTileX = 6,
                spawnTileY = 10,
                ambientDarknessColor = Color.rgb(18, 22, 28),
                ambientIntensity = 0.42f, // Distinctly warmer, partially lit interior!
                lights = listOf(
                    LightSourceDef(tx(6), ty(3), 260f, Color.rgb(255, 198, 128), 0.92f, 6.5f, 0.08f, true, LightKind.EMERGENCY_STRIP),
                    LightSourceDef(tx(3), ty(8), 180f, Color.rgb(92, 210, 232), 0.72f, 1.8f, 0.04f, false, LightKind.EMERGENCY_STRIP),
                ),
                props = listOf(
                    PropDef(tx(3), ty(3), PropKind.TERMINAL_CONSOLE, 1.0f, 1),
                    PropDef(tx(9), ty(3), PropKind.RUIN_CRATE, 1.0f, 2),
                    PropDef(tx(9), ty(8), PropKind.RUIN_CRATE, 0.95f, 3),
                ),
                doors = listOf(
                    DoorDef("exit_frontier_outpost", "Frontier Exterior", tx(6), ty(11), p.id, tx(7), ty(20), isExit = true)
                ),
                portals = emptyList(),
                treasures = listOf(
                    TreasureDef("t_ro_key", "Frontier Key Sigil", "Unlocks the Overgrown Vault to the northeast.", TreasureKind.KEY_SIGIL, TreasureRarity.EPIC, tx(6), ty(3), coinValue = 40, planetId = p),
                    TreasureDef("t_ro_coins", "Outpost Credits", "Intact alloy coins beneath the console.", TreasureKind.COINS, TreasureRarity.COMMON, tx(3), ty(4), coinValue = 50, planetId = p),
                    TreasureDef("t_ro_med", "Emergency Medkit", "Reserve medical pack.", TreasureKind.MEDKIT, TreasureRarity.COMMON, tx(9), ty(4), planetId = p),
                ),
                enemySpawns = listOf(
                    EnemySpawnDef("e_ro_mimic", EnemyType.UMBRAL_MIMIC, tx(8), ty(7)),
                ),
            )
        )

        // Independent Room 1B: Overgrown Vault (Pitch black! Holds Frontier Star-Shard!)
        val rv = Grid(13, 13, TileType.WALL)
        rv.fillRect(2, 2, 10, 10, TileType.RUNE_FLOOR)
        rv.set(4, 4, TileType.PILLAR)
        rv.set(8, 4, TileType.PILLAR)
        rv.set(4, 8, TileType.PILLAR)
        rv.set(8, 8, TileType.PILLAR)
        register(
            finalizeArea(
                id = "room_frontier_vault",
                name = "Overgrown Vault",
                subtitle = "Sealed Chamber · Pitch Dark",
                planetId = p,
                isRoom = true,
                grid = rv,
                spawnTileX = 6,
                spawnTileY = 10,
                ambientDarknessColor = Color.rgb(3, 5, 10),
                ambientIntensity = 0.99f, // Pitch black! Totally relies on player's lamp!
                lights = listOf(
                    LightSourceDef(tx(6), ty(4), 105f, Color.rgb(71, 224, 255), 0.7f, 2.2f, 0.14f, true, LightKind.ALTAR),
                ),
                props = listOf(
                    PropDef(tx(3), ty(3), PropKind.CARVED_OBELISK, 0.95f, 1),
                    PropDef(tx(9), ty(3), PropKind.CARVED_OBELISK, 0.95f, 2),
                    PropDef(tx(6), ty(6), PropKind.BONE_PILE, 1.0f, 3),
                ),
                doors = listOf(
                    DoorDef("exit_frontier_vault", "Frontier Exterior", tx(6), ty(11), p.id, tx(29), ty(16), isExit = true)
                ),
                portals = emptyList(),
                treasures = listOf(
                    TreasureDef("t_rv_shard", "Frontier Star-Shard", "Awakens ancient interplanetary portals.", TreasureKind.STAR_SHARD, TreasureRarity.MYTHIC, tx(6), ty(3), coinValue = 100, crystalValue = 12, planetId = p),
                    TreasureDef("t_rv_weapon", "Astral Lantern-Edge", "Forged blade-prism boosting strike power.", TreasureKind.ANCIENT_WEAPON, TreasureRarity.EPIC, tx(3), ty(6), coinValue = 80, crystalValue = 8, planetId = p),
                ),
                enemySpawns = listOf(
                    EnemySpawnDef("e_rv_stalker", EnemyType.SHADOW_STALKER, tx(8), ty(6)),
                ),
            )
        )
    }

    // -------------------------------------------------------------------------
    // PLANET 2: THE HOLLOW DEPTHS (Underground Crystal Caves)
    // -------------------------------------------------------------------------
    private fun buildHollowDepths() {
        val rng = Random(202)
        val p = PlanetId.HOLLOW_DEPTHS
        val g = Grid(38, 56, TileType.WALL)

        // Entry chasm landing
        g.organicClearing(19, 49, 5, 4, TileType.FLOOR, rng)
        g.corridorV(19, 36, 48, 2, TileType.FLOOR)

        // Narrow winding crystal gallery
        g.corridorH(38, 9, 29, 1, TileType.PATH)
        g.corridorV(9, 20, 38, 2, TileType.FLOOR)
        g.corridorV(29, 19, 38, 2, TileType.FLOOR)

        // Central cavernous dome with underground lake edges
        g.organicClearing(19, 30, 6, 5, TileType.FLOOR, rng)
        g.set(14, 28, TileType.WATER_OR_FISSURE)
        g.set(14, 29, TileType.WATER_OR_FISSURE)
        g.set(24, 28, TileType.WATER_OR_FISSURE)
        g.set(24, 29, TileType.WATER_OR_FISSURE)
        g.set(17, 30, TileType.PILLAR)
        g.set(21, 30, TileType.PILLAR)

        // West Geode Door
        g.fillRect(6, 17, 12, 21, TileType.FLOOR)
        g.set(9, 17, TileType.RUNE_FLOOR)

        // East Archive Door (Locked)
        g.fillRect(26, 16, 32, 20, TileType.FLOOR)
        g.set(29, 16, TileType.RUNE_FLOOR)

        // Upper convergence hall
        g.corridorH(21, 10, 28, 1, TileType.PATH)
        g.corridorV(19, 10, 26, 2, TileType.PATH)
        g.organicClearing(19, 8, 7, 4, TileType.RUNE_FLOOR, rng)
        g.set(15, 6, TileType.PILLAR)
        g.set(23, 6, TileType.PILLAR)

        val lights = listOf(
            LightSourceDef(tx(19), ty(49), 180f, Color.rgb(71, 197, 245), 0.7f, 2.0f, 0.06f, false, LightKind.BEACON),
            LightSourceDef(tx(10), ty(35), 140f, Color.rgb(71, 215, 255), 0.58f, 1.9f, 0.07f, true, LightKind.CRYSTAL),
            LightSourceDef(tx(28), ty(32), 140f, Color.rgb(92, 168, 255), 0.58f, 2.1f, 0.07f, true, LightKind.CRYSTAL),
            LightSourceDef(tx(19), ty(30), 175f, Color.rgb(71, 197, 245), 0.65f, 2.4f, 0.1f, true, LightKind.CRYSTAL),
            LightSourceDef(tx(16), ty(8), 160f, Color.rgb(120, 210, 255), 0.65f, 3.0f, 0.1f, true, LightKind.BRAZIER),
            LightSourceDef(tx(22), ty(8), 160f, Color.rgb(120, 210, 255), 0.65f, 3.2f, 0.1f, true, LightKind.BRAZIER),
        )

        val props = listOf(
            PropDef(tx(15), ty(48), PropKind.CRYSTAL_CLUSTER, 1.2f, 1),
            PropDef(tx(23), ty(47), PropKind.BONE_PILE, 1.0f, 2),
            PropDef(tx(10), ty(35), PropKind.CRYSTAL_CLUSTER, 1.15f, 3),
            PropDef(tx(28), ty(32), PropKind.CRYSTAL_CLUSTER, 1.15f, 4),
            PropDef(tx(19), ty(33), PropKind.CARVED_OBELISK, 1.0f, 5),
            PropDef(tx(8), ty(23), PropKind.FLOOR_SKELETON, 1.0f, 6),
            PropDef(tx(30), ty(24), PropKind.RUBBLE, 1.0f, 7),
        )

        register(
            finalizeArea(
                id = p.id,
                name = p.displayName,
                subtitle = p.subtitle,
                planetId = p,
                isRoom = false,
                grid = g,
                spawnTileX = 19,
                spawnTileY = 49,
                ambientDarknessColor = p.ambientDarknessColor,
                ambientIntensity = 0.97f,
                lights = lights,
                props = props,
                doors = listOf(
                    DoorDef("door_depths_geode", "Crystal Geode", tx(9), ty(17), "room_depths_geode", tx(6), ty(10)),
                    DoorDef("door_depths_archive", "Sunken Archive", tx(29), ty(16), "room_depths_archive", tx(6), ty(10), isLocked = true),
                ),
                portals = listOf(
                    PortalDef("portal_depths_to_civ", "Sanctuary Gate", tx(19), ty(7), PlanetId.LOST_CIVILIZATION, shardsRequired = 2)
                ),
                treasures = listOf(
                    TreasureDef("t_d_crys_1", "Abyssal Quartz", "Pure subterranean light crystal.", TreasureKind.CRYSTAL, TreasureRarity.RARE, tx(19), ty(32), coinValue = 40, crystalValue = 10, planetId = p),
                    TreasureDef("t_d_coins_1", "Miner's Hoard", "Ancient coins trapped in mineral veins.", TreasureKind.COINS, TreasureRarity.COMMON, tx(9), ty(26), coinValue = 65, planetId = p),
                    TreasureDef("t_d_relic_1", "Echoing Shell", "Fossilized relic humming softly.", TreasureKind.RELIC, TreasureRarity.EPIC, tx(29), ty(26), coinValue = 90, crystalValue = 8, planetId = p),
                    TreasureDef("t_d_med_1", "Survey Medkit", "Emergency recovery pack.", TreasureKind.MEDKIT, TreasureRarity.COMMON, tx(19), ty(19), planetId = p),
                ),
                enemySpawns = listOf(
                    EnemySpawnDef("e_d_stalker_1", EnemyType.SHADOW_STALKER, tx(19), ty(41)),
                    EnemySpawnDef("e_d_wraith_1", EnemyType.LAMP_WRAITH, tx(9), ty(31)),
                    EnemySpawnDef("e_d_scout_1", EnemyType.VOIDLING_SCOUT, tx(29), ty(30)),
                    EnemySpawnDef("e_d_sentinel_1", EnemyType.OBSIDIAN_SENTINEL, tx(19), ty(15), isBossOrUnique = true),
                ),
                shrines = listOf(ShrineDef("shrine_depths", "Geode Shrine", tx(17), ty(28))),
            )
        )

        // Room 2A: Crystal Geode Chamber (Naturally glowing cyan sanctuary!)
        val rg = Grid(13, 13, TileType.WALL)
        rg.organicClearing(6, 6, 4, 4, TileType.FLOOR, rng)
        rg.fillRect(4, 3, 8, 10, TileType.FLOOR)
        register(
            finalizeArea(
                id = "room_depths_geode",
                name = "Crystal Geode",
                subtitle = "Bioluminescent Cavern",
                planetId = p,
                isRoom = true,
                grid = rg,
                spawnTileX = 6,
                spawnTileY = 10,
                ambientDarknessColor = Color.rgb(12, 32, 54),
                ambientIntensity = 0.25f, // Naturally luminous cavern!
                lights = listOf(
                    LightSourceDef(tx(6), ty(5), 320f, Color.rgb(71, 224, 255), 0.96f, 1.5f, 0.05f, false, LightKind.CRYSTAL),
                ),
                props = listOf(
                    PropDef(tx(3), ty(5), PropKind.CRYSTAL_CLUSTER, 1.3f, 1),
                    PropDef(tx(9), ty(5), PropKind.CRYSTAL_CLUSTER, 1.3f, 2),
                ),
                doors = listOf(DoorDef("exit_depths_geode", "Hollow Depths", tx(6), ty(11), p.id, tx(9), ty(19), isExit = true)),
                portals = emptyList(),
                treasures = listOf(
                    TreasureDef("t_rg_key", "Depths Key Sigil", "Unlocks the Sunken Archive.", TreasureKind.KEY_SIGIL, TreasureRarity.EPIC, tx(6), ty(3), coinValue = 60, planetId = p),
                    TreasureDef("t_rg_crys", "Prism Cluster", "High-grade resonant crystals.", TreasureKind.CRYSTAL, TreasureRarity.RARE, tx(4), ty(6), crystalValue = 12, coinValue = 40, planetId = p),
                ),
                enemySpawns = listOf(EnemySpawnDef("e_rg_mimic", EnemyType.UMBRAL_MIMIC, tx(8), ty(6))),
            )
        )

        // Room 2B: Sunken Archive (Deep darkness + Star-Shard #2!)
        val ra = Grid(13, 13, TileType.WALL)
        ra.fillRect(2, 2, 10, 10, TileType.RUNE_FLOOR)
        ra.set(4, 5, TileType.PILLAR)
        ra.set(8, 5, TileType.PILLAR)
        register(
            finalizeArea(
                id = "room_depths_archive",
                name = "Sunken Archive",
                subtitle = "Forgotten Vault · Darkness",
                planetId = p,
                isRoom = true,
                grid = ra,
                spawnTileX = 6,
                spawnTileY = 10,
                ambientDarknessColor = Color.rgb(3, 6, 14),
                ambientIntensity = 0.99f,
                lights = listOf(
                    LightSourceDef(tx(6), ty(3), 115f, Color.rgb(255, 204, 96), 0.7f, 2.2f, 0.14f, true, LightKind.ALTAR),
                ),
                props = listOf(
                    PropDef(tx(3), ty(3), PropKind.TERMINAL_CONSOLE, 1.0f, 1),
                    PropDef(tx(9), ty(3), PropKind.TERMINAL_CONSOLE, 1.0f, 2),
                ),
                doors = listOf(DoorDef("exit_depths_archive", "Hollow Depths", tx(6), ty(11), p.id, tx(29), ty(18), isExit = true)),
                portals = emptyList(),
                treasures = listOf(
                    TreasureDef("t_ra_shard", "Depths Star-Shard", "Second key fragment for the cosmic portals.", TreasureKind.STAR_SHARD, TreasureRarity.MYTHIC, tx(6), ty(3), coinValue = 130, crystalValue = 16, planetId = p),
                    TreasureDef("t_ra_tech", "Subterranean Core", "Ancient power cell humming with energy.", TreasureKind.LOST_TECH, TreasureRarity.EPIC, tx(9), ty(7), coinValue = 110, crystalValue = 10, planetId = p),
                ),
                enemySpawns = listOf(
                    EnemySpawnDef("e_ra_wraith", EnemyType.LAMP_WRAITH, tx(6), ty(6)),
                ),
            )
        )
    }

    // -------------------------------------------------------------------------
    // PLANET 3: THE LOST CIVILIZATION (Ancient Colonnade Temples)
    // -------------------------------------------------------------------------
    private fun buildLostCivilization() {
        val rng = Random(303)
        val p = PlanetId.LOST_CIVILIZATION
        val g = Grid(40, 56, TileType.WALL)

        // Grand stepped plaza
        g.fillRect(15, 45, 25, 52, TileType.RUNE_FLOOR)
        // Dramatic rhythmic colonnade creating moving shadow slats as the player walks!
        g.corridorV(20, 12, 46, 4, TileType.PATH)
        for (row in listOf(42, 37, 32, 27, 22, 17)) {
            g.set(17, row, TileType.PILLAR)
            g.set(23, row, TileType.PILLAR)
        }

        // West flanking wing -> Sanctum of Echoes
        g.corridorH(34, 7, 16, 2, TileType.RUNE_FLOOR)
        g.corridorV(7, 18, 36, 2, TileType.FLOOR)
        g.fillRect(4, 15, 10, 20, TileType.RUNE_FLOOR)
        g.set(7, 15, TileType.RUNE_FLOOR)

        // East flanking wing -> Vault of Automata (Locked)
        g.corridorH(34, 24, 33, 2, TileType.RUNE_FLOOR)
        g.corridorV(33, 18, 36, 2, TileType.FLOOR)
        g.fillRect(30, 15, 36, 20, TileType.RUNE_FLOOR)
        g.set(33, 15, TileType.RUNE_FLOOR)

        // Northern Solar Crown Portal Plaza
        g.organicClearing(20, 8, 8, 4, TileType.RUNE_FLOOR, rng)
        g.set(15, 6, TileType.PILLAR)
        g.set(25, 6, TileType.PILLAR)

        val lights = listOf(
            LightSourceDef(tx(20), ty(49), 210f, Color.rgb(255, 208, 118), 0.78f, 2.0f, 0.06f, true, LightKind.BEACON),
            LightSourceDef(tx(16), ty(34), 150f, Color.rgb(255, 190, 88), 0.65f, 3.0f, 0.1f, true, LightKind.BRAZIER),
            LightSourceDef(tx(24), ty(34), 150f, Color.rgb(255, 190, 88), 0.65f, 3.4f, 0.1f, true, LightKind.BRAZIER),
            LightSourceDef(tx(16), ty(8), 180f, Color.rgb(255, 210, 110), 0.74f, 2.8f, 0.09f, true, LightKind.BRAZIER),
            LightSourceDef(tx(24), ty(8), 180f, Color.rgb(255, 210, 110), 0.74f, 2.6f, 0.09f, true, LightKind.BRAZIER),
        )

        val props = listOf(
            PropDef(tx(16), ty(48), PropKind.CARVED_OBELISK, 1.15f, 1),
            PropDef(tx(24), ty(48), PropKind.CARVED_OBELISK, 1.15f, 2),
            PropDef(tx(16), ty(34), PropKind.BRAZIER_STAND, 1.0f, 3),
            PropDef(tx(24), ty(34), PropKind.BRAZIER_STAND, 1.0f, 4),
            PropDef(tx(7), ty(27), PropKind.BANNER_POLE, 1.1f, 5),
            PropDef(tx(33), ty(27), PropKind.BANNER_POLE, 1.1f, 6),
            PropDef(tx(16), ty(8), PropKind.BRAZIER_STAND, 1.0f, 7),
            PropDef(tx(24), ty(8), PropKind.BRAZIER_STAND, 1.0f, 8),
        )

        register(
            finalizeArea(
                id = p.id,
                name = p.displayName,
                subtitle = p.subtitle,
                planetId = p,
                isRoom = false,
                grid = g,
                spawnTileX = 20,
                spawnTileY = 49,
                ambientDarknessColor = p.ambientDarknessColor,
                ambientIntensity = 0.90f,
                lights = lights,
                props = props,
                doors = listOf(
                    DoorDef("door_civ_echo", "Sanctum of Echoes", tx(7), ty(15), "room_civ_echo", tx(6), ty(10)),
                    DoorDef("door_civ_vault", "Vault of Automata", tx(33), ty(15), "room_civ_vault", tx(6), ty(10), isLocked = true),
                ),
                portals = listOf(
                    PortalDef("portal_civ_to_demonic", "Abyssal Gate", tx(20), ty(7), PlanetId.DEMONIC_REALM, shardsRequired = 3)
                ),
                treasures = listOf(
                    TreasureDef("t_c_relic_1", "Sun-Dial Disc", "Golden astrolabe etched with star charts.", TreasureKind.RELIC, TreasureRarity.EPIC, tx(20), ty(29), coinValue = 110, crystalValue = 10, planetId = p),
                    TreasureDef("t_c_coins_1", "Imperial Seals", "Ceremonial gold medallions.", TreasureKind.COINS, TreasureRarity.RARE, tx(7), ty(24), coinValue = 95, planetId = p),
                    TreasureDef("t_c_tech_1", "Echo Capacitor", "Hums softly in proximity to portals.", TreasureKind.LOST_TECH, TreasureRarity.RARE, tx(33), ty(24), coinValue = 95, crystalValue = 10, planetId = p),
                ),
                enemySpawns = listOf(
                    EnemySpawnDef("e_c_sentinel_1", EnemyType.OBSIDIAN_SENTINEL, tx(20), ty(24)),
                    EnemySpawnDef("e_c_wraith_1", EnemyType.LAMP_WRAITH, tx(7), ty(29)),
                    EnemySpawnDef("e_c_stalker_1", EnemyType.SHADOW_STALKER, tx(33), ty(29)),
                    EnemySpawnDef("e_c_mimic_1", EnemyType.UMBRAL_MIMIC, tx(20), ty(14)),
                ),
                shrines = listOf(ShrineDef("shrine_civ", "Solar Altar", tx(20), ty(45))),
            )
        )

        // Room 3A: Sanctum of Echoes (Golden Skylight shaft!)
        val re = Grid(13, 13, TileType.WALL)
        re.fillRect(2, 2, 10, 10, TileType.RUNE_FLOOR)
        re.set(4, 4, TileType.PILLAR)
        re.set(8, 4, TileType.PILLAR)
        register(
            finalizeArea(
                id = "room_civ_echo",
                name = "Sanctum of Echoes",
                subtitle = "Sunlit Skylight Chamber",
                planetId = p,
                isRoom = true,
                grid = re,
                spawnTileX = 6,
                spawnTileY = 10,
                ambientDarknessColor = Color.rgb(38, 28, 16),
                ambientIntensity = 0.22f,
                lights = listOf(
                    LightSourceDef(tx(6), ty(5), 340f, Color.rgb(255, 224, 148), 1.0f, 0.8f, 0.03f, true, LightKind.SKYLIGHT),
                ),
                props = listOf(PropDef(tx(6), ty(5), PropKind.CARVED_OBELISK, 1.2f, 1)),
                doors = listOf(DoorDef("exit_civ_echo", "Lost Civilization", tx(6), ty(11), p.id, tx(7), ty(17), isExit = true)),
                portals = emptyList(),
                treasures = listOf(
                    TreasureDef("t_re_key", "Solar Key Sigil", "Unlocks the Vault of Automata.", TreasureKind.KEY_SIGIL, TreasureRarity.EPIC, tx(6), ty(3), coinValue = 80, planetId = p),
                    TreasureDef("t_re_med", "Sanctum Medkit", "Preserved restorative vial.", TreasureKind.MEDKIT, TreasureRarity.COMMON, tx(9), ty(6), planetId = p),
                ),
                enemySpawns = listOf(EnemySpawnDef("e_re_sentinel", EnemyType.OBSIDIAN_SENTINEL, tx(6), ty(6))),
            )
        )

        // Room 3B: Vault of Automata (Pitch black + Star-Shard #3!)
        val rv = Grid(13, 13, TileType.WALL)
        rv.fillRect(2, 2, 10, 10, TileType.METAL_FLOOR)
        rv.set(4, 6, TileType.PILLAR)
        rv.set(8, 6, TileType.PILLAR)
        register(
            finalizeArea(
                id = "room_civ_vault",
                name = "Vault of Automata",
                subtitle = "Dormant Core · Pitch Dark",
                planetId = p,
                isRoom = true,
                grid = rv,
                spawnTileX = 6,
                spawnTileY = 10,
                ambientDarknessColor = Color.rgb(6, 5, 10),
                ambientIntensity = 0.99f,
                lights = listOf(LightSourceDef(tx(6), ty(3), 120f, Color.rgb(255, 198, 86), 0.72f, 2.0f, 0.1f, true, LightKind.ALTAR)),
                props = listOf(PropDef(tx(3), ty(4), PropKind.TERMINAL_CONSOLE, 1.0f, 1), PropDef(tx(9), ty(4), PropKind.TERMINAL_CONSOLE, 1.0f, 2)),
                doors = listOf(DoorDef("exit_civ_vault", "Lost Civilization", tx(6), ty(11), p.id, tx(33), ty(17), isExit = true)),
                portals = emptyList(),
                treasures = listOf(
                    TreasureDef("t_rcv_shard", "Solar Star-Shard", "Third relic awakening the Abyssal Gate.", TreasureKind.STAR_SHARD, TreasureRarity.MYTHIC, tx(6), ty(3), coinValue = 160, crystalValue = 20, planetId = p),
                    TreasureDef("t_rcv_weapon", "Crown of Embers", "Ancient star-forged resonance edge.", TreasureKind.ANCIENT_WEAPON, TreasureRarity.MYTHIC, tx(3), ty(6), coinValue = 120, crystalValue = 14, planetId = p),
                ),
                enemySpawns = listOf(EnemySpawnDef("e_rcv_wraith", EnemyType.LAMP_WRAITH, tx(6), ty(5))),
            )
        )
    }

    // -------------------------------------------------------------------------
    // PLANET 4: THE DEMONIC REALM (Supernatural Citadel + Boss Arena)
    // -------------------------------------------------------------------------
    private fun buildDemonicRealm() {
        val rng = Random(404)
        val p = PlanetId.DEMONIC_REALM
        val g = Grid(38, 56, TileType.WALL)

        g.organicClearing(19, 49, 5, 4, TileType.FLOOR, rng)
        g.corridorV(19, 10, 48, 3, TileType.PATH)

        // Lava/fissure edges lining the crimson avenue
        for (y in listOf(40, 39, 30, 29, 20, 19)) {
            g.set(14, y, TileType.WATER_OR_FISSURE)
            g.set(24, y, TileType.WATER_OR_FISSURE)
        }

        // West Blood Altar wing
        g.corridorH(34, 8, 16, 2, TileType.RUNE_FLOOR)
        g.fillRect(5, 22, 11, 36, TileType.FLOOR)
        g.set(8, 22, TileType.RUNE_FLOOR)

        // East Inner Sanctum (Boss Door, unlocked once Blood Key acquired!)
        g.corridorH(34, 22, 30, 2, TileType.RUNE_FLOOR)
        g.fillRect(27, 22, 33, 36, TileType.FLOOR)
        g.set(30, 22, TileType.RUNE_FLOOR)

        // Final Ascension Portal Crown
        g.organicClearing(19, 8, 8, 4, TileType.RUNE_FLOOR, rng)
        g.set(14, 6, TileType.PILLAR)
        g.set(24, 6, TileType.PILLAR)

        val lights = listOf(
            LightSourceDef(tx(19), ty(49), 185f, Color.rgb(255, 112, 78), 0.72f, 2.5f, 0.12f, true, LightKind.BRAZIER),
            LightSourceDef(tx(14), ty(39), 130f, Color.rgb(235, 68, 62), 0.65f, 4.0f, 0.16f, false, LightKind.ALTAR),
            LightSourceDef(tx(24), ty(39), 130f, Color.rgb(235, 68, 62), 0.65f, 3.6f, 0.16f, false, LightKind.ALTAR),
            LightSourceDef(tx(15), ty(8), 190f, Color.rgb(255, 148, 72), 0.8f, 2.8f, 0.12f, true, LightKind.BRAZIER),
            LightSourceDef(tx(23), ty(8), 190f, Color.rgb(255, 148, 72), 0.8f, 2.6f, 0.12f, true, LightKind.BRAZIER),
        )

        val props = listOf(
            PropDef(tx(15), ty(48), PropKind.CARVED_OBELISK, 1.2f, 1),
            PropDef(tx(23), ty(48), PropKind.CARVED_OBELISK, 1.2f, 2),
            PropDef(tx(15), ty(8), PropKind.BRAZIER_STAND, 1.1f, 3),
            PropDef(tx(23), ty(8), PropKind.BRAZIER_STAND, 1.1f, 4),
            PropDef(tx(8), ty(29), PropKind.BONE_PILE, 1.1f, 5),
            PropDef(tx(30), ty(29), PropKind.BONE_PILE, 1.1f, 6),
        )

        register(
            finalizeArea(
                id = p.id,
                name = p.displayName,
                subtitle = p.subtitle,
                planetId = p,
                isRoom = false,
                grid = g,
                spawnTileX = 19,
                spawnTileY = 49,
                ambientDarknessColor = p.ambientDarknessColor,
                ambientIntensity = 0.94f,
                lights = lights,
                props = props,
                doors = listOf(
                    DoorDef("door_demon_altar", "Blood Altar", tx(8), ty(22), "room_demon_altar", tx(6), ty(10)),
                    DoorDef("door_demon_sanctum", "Archon Sanctum", tx(30), ty(22), "room_demon_sanctum", tx(8), ty(13), isLocked = true),
                ),
                portals = listOf(
                    PortalDef("portal_final_ascension", "Ascension Gate", tx(19), ty(7), PlanetId.FORGOTTEN_FRONTIER, shardsRequired = 4, isFinalAscension = true)
                ),
                treasures = listOf(
                    TreasureDef("t_dm_coins_1", "Cinder Sovereign", "Scorched crown coin from the citadel.", TreasureKind.COINS, TreasureRarity.EPIC, tx(19), ty(35), coinValue = 140, crystalValue = 12, planetId = p),
                    TreasureDef("t_dm_med_1", "Abyssal Medkit", "Vitality draught.", TreasureKind.MEDKIT, TreasureRarity.RARE, tx(19), ty(18), planetId = p),
                ),
                enemySpawns = listOf(
                    EnemySpawnDef("e_dm_stalker_1", EnemyType.SHADOW_STALKER, tx(19), ty(42)),
                    EnemySpawnDef("e_dm_wraith_1", EnemyType.LAMP_WRAITH, tx(8), ty(27)),
                    EnemySpawnDef("e_dm_sentinel_1", EnemyType.OBSIDIAN_SENTINEL, tx(30), ty(27)),
                    EnemySpawnDef("e_dm_stalker_2", EnemyType.SHADOW_STALKER, tx(19), ty(15)),
                ),
                shrines = listOf(ShrineDef("shrine_demon", "Ember Shrine", tx(19), ty(45))),
            )
        )

        // Room 4A: Blood Altar (Crimson ritual lighting)
        val rba = Grid(13, 13, TileType.WALL)
        rba.fillRect(2, 2, 10, 10, TileType.RUNE_FLOOR)
        register(
            finalizeArea(
                id = "room_demon_altar",
                name = "Blood Altar",
                subtitle = "Ritual Chamber",
                planetId = p,
                isRoom = true,
                grid = rba,
                spawnTileX = 6,
                spawnTileY = 10,
                ambientDarknessColor = Color.rgb(42, 8, 16),
                ambientIntensity = 0.45f,
                lights = listOf(LightSourceDef(tx(6), ty(4), 250f, Color.rgb(255, 78, 92), 0.9f, 3.8f, 0.14f, true, LightKind.ALTAR)),
                props = listOf(PropDef(tx(6), ty(5), PropKind.BONE_PILE, 1.1f, 1)),
                doors = listOf(DoorDef("exit_demon_altar", "Demonic Realm", tx(6), ty(11), p.id, tx(8), ty(24), isExit = true)),
                portals = emptyList(),
                treasures = listOf(
                    TreasureDef("t_rba_key", "Abyssal Key Sigil", "Unseals the Archon Sanctum.", TreasureKind.KEY_SIGIL, TreasureRarity.MYTHIC, tx(6), ty(3), coinValue = 120, planetId = p),
                ),
                enemySpawns = listOf(EnemySpawnDef("e_rba_stalker", EnemyType.SHADOW_STALKER, tx(6), ty(6))),
            )
        )

        // Room 4B: Archon Sanctum (Final Boss Arena!)
        val rbs = Grid(17, 16, TileType.WALL)
        rbs.fillRect(2, 2, 14, 13, TileType.RUNE_FLOOR)
        rbs.set(5, 5, TileType.PILLAR)
        rbs.set(11, 5, TileType.PILLAR)
        rbs.set(5, 10, TileType.PILLAR)
        rbs.set(11, 10, TileType.PILLAR)
        register(
            finalizeArea(
                id = "room_demon_sanctum",
                name = "Archon Sanctum",
                subtitle = "Heart of the Darkness",
                planetId = p,
                isRoom = true,
                grid = rbs,
                spawnTileX = 8,
                spawnTileY = 13,
                ambientDarknessColor = Color.rgb(18, 4, 8),
                ambientIntensity = 0.88f,
                lights = listOf(
                    LightSourceDef(tx(8), ty(4), 190f, Color.rgb(255, 88, 92), 0.78f, 3.0f, 0.14f, true, LightKind.ALTAR),
                ),
                props = listOf(
                    PropDef(tx(3), ty(3), PropKind.BRAZIER_STAND, 1.1f, 1),
                    PropDef(tx(13), ty(3), PropKind.BRAZIER_STAND, 1.1f, 2),
                ),
                doors = listOf(DoorDef("exit_demon_sanctum", "Demonic Realm", tx(8), ty(14), p.id, tx(30), ty(24), isExit = true)),
                portals = emptyList(),
                treasures = listOf(
                    TreasureDef("t_rbs_shard", "Abyssal Star-Shard", "The final shard to ignite the Ascension Gate.", TreasureKind.STAR_SHARD, TreasureRarity.MYTHIC, tx(8), ty(3), coinValue = 250, crystalValue = 30, planetId = p),
                ),
                enemySpawns = listOf(
                    EnemySpawnDef("boss_voidbound_archon", EnemyType.VOIDBOUND_ARCHON, tx(8), ty(7), isBossOrUnique = true),
                ),
            )
        )
    }
}

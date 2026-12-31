package com.example.game.world

import android.graphics.Color
import com.example.game.model.BiomeStyle
import com.example.game.model.DoorDef
import com.example.game.model.EnemySpawnDef
import com.example.game.model.EnemyType
import com.example.game.model.LevelHazard
import com.example.game.model.LightKind
import com.example.game.model.LightSourceDef
import com.example.game.model.LootBoxStyle
import com.example.game.model.MerchantDef
import com.example.game.model.PetType
import com.example.game.model.PlanetId
import com.example.game.model.PortalDef
import com.example.game.model.PropDef
import com.example.game.model.PropKind
import com.example.game.model.ShrineDef
import com.example.game.model.SpellType
import com.example.game.model.TileType
import com.example.game.model.TreasureDef
import com.example.game.model.TreasureKind
import com.example.game.model.TreasureRarity
import com.example.game.model.WeaponType
import com.example.game.model.WorldArea
import kotlin.random.Random

/**
 * Generates 10 distinct VOIDBOUND worlds, each with 2 unique playable sectors
 * (different architectures, enemy rosters, hazards, tricky mimic loot boxes, and treasures)
 * plus 10 signature mysterious interior rooms = 30 interconnected areas.
 */
class WorldBuilder {

    val tileSize: Float = 64f
    private val areas = LinkedHashMap<String, WorldArea>()
    private val allTreasuresList = ArrayList<TreasureDef>()
    private val planetSectors = LinkedHashMap<PlanetId, List<String>>()

    init {
        for (planet in PlanetId.entries) {
            val s1Id = planet.id
            val s2Id = "${planet.id}_s2"
            val roomId = "${planet.id}_vault"

            val sector1 = buildSector(planet, sectorIndex = 1, areaId = s1Id, roomId = roomId)
            val sector2 = buildSector(planet, sectorIndex = 2, areaId = s2Id, roomId = roomId)
            val vaultRoom = buildMysteryRoom(planet, roomId = roomId, returnAreaId = s1Id)

            register(sector1)
            register(sector2)
            register(vaultRoom)
            planetSectors[planet] = listOf(s1Id, s2Id)
        }
    }

    fun getArea(id: String): WorldArea {
        areas[id]?.let { return it }
        if (id == "forgotten_frontier") return areas.getValue(PlanetId.FOREST.id)
        return areas.getValue(PlanetId.FOREST.id)
    }

    fun getPlanetOverworld(planetId: PlanetId): WorldArea = getArea(planetId.id)

    fun getPlanetSector(planetId: PlanetId, sectorIndex: Int): WorldArea {
        val list = planetSectors[planetId] ?: return getPlanetOverworld(planetId)
        val idx = (sectorIndex - 1).coerceIn(0, list.lastIndex)
        return getArea(list[idx])
    }

    fun getSectorIds(planetId: PlanetId): List<String> = planetSectors[planetId] ?: listOf(planetId.id)

    fun getAllAreas(): Collection<WorldArea> = areas.values

    fun getAllTreasures(): List<TreasureDef> = allTreasuresList

    fun totalTreasureCount(): Int = allTreasuresList.size

    private fun register(area: WorldArea) {
        areas[area.id] = area
        allTreasuresList.addAll(area.treasures)
    }

    private fun tx(x: Int): Float = (x + 0.5f) * tileSize
    private fun ty(y: Int): Float = (y + 0.5f) * tileSize

    private class Grid(val w: Int, val h: Int, fillTile: Int = TileType.WALL) {
        val data = IntArray(w * h) { fillTile }

        fun set(x: Int, y: Int, tile: Int) {
            if (x in 0 until w && y in 0 until h) data[y * w + x] = tile
        }

        fun get(x: Int, y: Int): Int =
            if (x !in 0 until w || y !in 0 until h) TileType.WALL else data[y * w + x]

        fun fillRect(x1: Int, y1: Int, x2: Int, y2: Int, tile: Int) {
            for (y in minOf(y1, y2)..maxOf(y1, y2)) {
                for (x in minOf(x1, x2)..maxOf(x1, x2)) set(x, y, tile)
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

        fun corridorV(cx: Int, y1: Int, y2: Int, halfW: Int = 1, tile: Int = TileType.PATH) {
            for (y in minOf(y1, y2)..maxOf(y1, y2)) {
                for (x in (cx - halfW)..(cx + halfW)) set(x, y, tile)
            }
        }

        fun corridorH(cy: Int, x1: Int, x2: Int, halfH: Int = 1, tile: Int = TileType.PATH) {
            for (x in minOf(x1, x2)..maxOf(x1, x2)) {
                for (y in (cy - halfH)..(cy + halfH)) set(x, y, tile)
            }
        }

        fun ellipse(cx: Int, cy: Int, rx: Int, ry: Int, tile: Int, rng: Random, jitterAmt: Float = 0.2f) {
            for (y in (cy - ry)..(cy + ry)) {
                for (x in (cx - rx)..(cx + rx)) {
                    val nx = (x - cx).toFloat() / rx.coerceAtLeast(1)
                    val ny = (y - cy).toFloat() / ry.coerceAtLeast(1)
                    val jit = (rng.nextFloat() - 0.5f) * jitterAmt
                    if (nx * nx + ny * ny <= 1f + jit) set(x, y, tile)
                }
            }
        }

        fun ringPillars(x1: Int, y1: Int, x2: Int, y2: Int, step: Int = 3) {
            var y = y1
            while (y <= y2) {
                set(x1, y, TileType.PILLAR)
                set(x2, y, TileType.PILLAR)
                y += step
            }
        }

        fun findOpenTileNear(prefX: Int, prefY: Int): Pair<Int, Int> {
            val px = prefX.coerceIn(2, w - 3)
            val py = prefY.coerceIn(2, h - 3)
            if (!TileType.isSolid(get(px, py))) return px to py
            for (r in 1..8) {
                for (dy in -r..r) {
                    for (dx in -r..r) {
                        val nx = px + dx
                        val ny = py + dy
                        if (nx in 2 until w - 2 && ny in 2 until h - 2 && !TileType.isSolid(get(nx, ny))) {
                            return nx to ny
                        }
                    }
                }
            }
            return (w / 2) to (h / 2)
        }
    }

    private fun buildSector(
        planet: PlanetId,
        sectorIndex: Int,
        areaId: String,
        roomId: String,
    ): WorldArea {
        val seed = planet.order * 101 + sectorIndex * 37 + 17
        val rng = Random(seed)
        val w = 30
        val h = 42
        val grid = Grid(w, h, TileType.WALL)

        // Build truly distinct spatial architecture per biome!
        when (planet.biome) {
            BiomeStyle.FOREST -> buildForestLayout(grid, sectorIndex, rng)
            BiomeStyle.UNDERGROUND -> buildCaveLayout(grid, sectorIndex, rng)
            BiomeStyle.DUNGEON -> buildDungeonLayout(grid, sectorIndex)
            BiomeStyle.SCIFI_LAB -> buildSciFiLabLayout(grid, sectorIndex)
            BiomeStyle.VAMPIRE_CASTLE -> buildCastleLayout(grid, sectorIndex)
            BiomeStyle.ANCIENT_RUINS -> buildRuinsLayout(grid, sectorIndex)
            BiomeStyle.SPACE_STATION -> buildStationLayout(grid, sectorIndex)
            BiomeStyle.ALIEN_HIVE -> buildHiveLayout(grid, sectorIndex, rng)
            BiomeStyle.MAGMA_CORE -> buildMagmaLayout(grid, sectorIndex, rng)
            BiomeStyle.DEMONIC_CITADEL -> buildCitadelLayout(grid, sectorIndex)
        }
        grid.borderWalls()

        val (spawnTx, spawnTy) = grid.findOpenTileNear(w / 2, h - 6)
        val (portalTx, portalTy) = grid.findOpenTileNear(w / 2, 5)
        val (doorTx, doorTy) = grid.findOpenTileNear(if (sectorIndex == 1) 7 else w - 8, h / 2 - 4)
        val (shrineTx, shrineTy) = grid.findOpenTileNear(w / 2, h - 10)
        val nextSectorId = if (sectorIndex == 1) "${planet.id}_s2" else planet.id
        val (sectorDoorTx, sectorDoorTy) = grid.findOpenTileNear(if (sectorIndex == 1) w - 7 else 7, h / 2 + 5)

        val hazard = pickHazardFor(planet, sectorIndex)
        val hazardParam = when (hazard) {
            LevelHazard.COLLAPSE_TIMER -> if (sectorIndex == 2) 105f else 135f
            LevelHazard.RISING_LAVA -> if (sectorIndex == 2) 18f else 13f
            LevelHazard.TOXIC_FOG -> 1f
            LevelHazard.LIGHT_STORM -> 1f
            LevelHazard.GRAVITY_RIFT -> 1f
            LevelHazard.NONE -> 0f
        }

        val props = populateProps(grid, planet, rng)
        val lights = populateLights(grid, planet, spawnTx, spawnTy, portalTx, portalTy, shrineTx, shrineTy, rng)
        val enemies = populateEnemies(grid, planet, sectorIndex, areaId, spawnTx, spawnTy, portalTx, portalTy, rng)
        val treasures = populateTreasures(grid, planet, sectorIndex, areaId, spawnTx, spawnTy, rng)

        val nextPlanet = PlanetId.entries[(planet.order + 1).coerceAtMost(PlanetId.entries.lastIndex)]
        val doors = listOf(
            DoorDef(
                id = "${areaId}_to_vault",
                label = if (sectorIndex == 1) "SECRET VAULT" else "DEEP SANCTUM",
                x = tx(doorTx),
                y = ty(doorTy),
                targetAreaId = roomId,
                targetSpawnX = tx(9),
                targetSpawnY = ty(13),
                isLocked = sectorIndex == 2,
            ),
            DoorDef(
                id = "${areaId}_to_other_sector",
                label = if (sectorIndex == 1) "SECTOR II" else "SECTOR I",
                x = tx(sectorDoorTx),
                y = ty(sectorDoorTy),
                targetAreaId = nextSectorId,
                targetSpawnX = tx(w / 2),
                targetSpawnY = ty(h - 7),
                isLocked = false,
            ),
        )

        val portals = listOf(
            PortalDef(
                id = "portal_${areaId}",
                label = if (planet == PlanetId.DEMONIC_REALM && sectorIndex == 2) "ASCENSION GATE" else "WARP TO ${nextPlanet.displayName.uppercase()}",
                x = tx(portalTx),
                y = ty(portalTy),
                defaultTargetPlanet = nextPlanet,
                shardsRequired = if (planet == PlanetId.DEMONIC_REALM && sectorIndex == 2) 3 else 1,
                isFinalAscension = planet == PlanetId.DEMONIC_REALM && sectorIndex == 2,
            )
        )

        val shrines = listOf(
            ShrineDef(
                id = "shrine_${areaId}",
                label = "LAMP SHRINE",
                x = tx(shrineTx),
                y = ty(shrineTy),
            )
        )

        val (merchTx, merchTy) = grid.findOpenTileNear((spawnTx + 3).coerceAtMost(w - 4), (spawnTy - 2).coerceAtLeast(4))
        val merchantName = when (planet.biome) {
            BiomeStyle.SCIFI_LAB -> "Dr. Kael (Lab Tech)"
            BiomeStyle.SPACE_STATION -> "Quartermaster Vex"
            BiomeStyle.VAMPIRE_CASTLE -> "Hunter Isolde"
            BiomeStyle.MAGMA_CORE -> "Forge-Keeper Dren"
            else -> "Wandering Merchant"
        }
        val merchants = listOf(
            MerchantDef(
                id = "merchant_${areaId}",
                name = merchantName,
                x = tx(merchTx),
                y = ty(merchTy),
            )
        )

        val sectorLabel = if (sectorIndex == 1) "Sector I" else "Sector II"
        val areaName = when (planet.biome) {
            BiomeStyle.SCIFI_LAB -> if (sectorIndex == 1) "Helix Bio-Lab I" else "Reactor Breach II"
            BiomeStyle.DUNGEON -> if (sectorIndex == 1) "Ironbound Cells I" else "Warden's Torture Pit"
            BiomeStyle.UNDERGROUND -> if (sectorIndex == 1) "Crystal Caverns" else "Sunken Mine Shaft"
            BiomeStyle.FOREST -> if (sectorIndex == 1) "Whispering Woods" else "Cursed Graveyard Grove"
            BiomeStyle.VAMPIRE_CASTLE -> if (sectorIndex == 1) "Crimson Foyer" else "Blood Cathedral"
            BiomeStyle.SPACE_STATION -> if (sectorIndex == 1) "Station Airlock X-9" else "Nebula Bridge Deck"
            BiomeStyle.MAGMA_CORE -> if (sectorIndex == 1) "Basalt Caldera" else "Molten Escape Trench"
            BiomeStyle.ANCIENT_RUINS -> if (sectorIndex == 1) "Sun Courtyard" else "Obelisk Labyrinth"
            BiomeStyle.ALIEN_HIVE -> if (sectorIndex == 1) "Spore Tunnels" else "Queen's Egg Chamber"
            BiomeStyle.DEMONIC_CITADEL -> if (sectorIndex == 1) "Ashen Causeway" else "Archon's Throne"
        }

        val ambientIntensity = when (planet.biome) {
            BiomeStyle.SCIFI_LAB, BiomeStyle.SPACE_STATION -> if (sectorIndex == 1) 0.78f else 0.88f
            BiomeStyle.MAGMA_CORE -> 0.74f
            BiomeStyle.DEMONIC_CITADEL -> 0.86f
            else -> 0.88f
        }

        return WorldArea(
            id = areaId,
            name = areaName,
            subtitle = "$sectorLabel · ${planet.subtitle}",
            planetId = planet,
            sectorIndex = sectorIndex,
            isRoom = false,
            width = w,
            height = h,
            tileSize = tileSize,
            tiles = grid.data,
            spawnX = tx(spawnTx),
            spawnY = ty(spawnTy),
            ambientDarknessColor = planet.ambientDarknessColor,
            ambientIntensity = ambientIntensity,
            lights = lights,
            props = props,
            doors = doors,
            portals = portals,
            treasures = treasures,
            enemySpawns = enemies,
            shrines = shrines,
            merchants = merchants,
            segments = TileMapHelpers.buildOcclusionSegments(grid.data, w, h, tileSize),
            totalWalkableTiles = TileMapHelpers.countWalkableTiles(grid.data),
            hazard = hazard,
            hazardParam = hazardParam,
        )
    }

    private fun pickHazardFor(planet: PlanetId, sectorIndex: Int): LevelHazard = when (planet) {
        PlanetId.MAGMA_CORE -> LevelHazard.RISING_LAVA
        PlanetId.SCIFI_LAB -> if (sectorIndex == 2) LevelHazard.COLLAPSE_TIMER else LevelHazard.TOXIC_FOG
        PlanetId.SPACE_STATION -> if (sectorIndex == 2) LevelHazard.COLLAPSE_TIMER else LevelHazard.GRAVITY_RIFT
        PlanetId.ALIEN_HIVE -> if (sectorIndex == 2) LevelHazard.TOXIC_FOG else LevelHazard.NONE
        PlanetId.VAMPIRE_CASTLE -> if (sectorIndex == 2) LevelHazard.LIGHT_STORM else LevelHazard.NONE
        PlanetId.DUNGEON -> if (sectorIndex == 2) LevelHazard.LIGHT_STORM else LevelHazard.NONE
        PlanetId.DEMONIC_REALM -> if (sectorIndex == 2) LevelHazard.COLLAPSE_TIMER else LevelHazard.RISING_LAVA
        PlanetId.UNDERGROUND -> if (sectorIndex == 2) LevelHazard.COLLAPSE_TIMER else LevelHazard.NONE
        PlanetId.LOST_CIVILIZATION -> if (sectorIndex == 2) LevelHazard.GRAVITY_RIFT else LevelHazard.NONE
        PlanetId.FOREST -> if (sectorIndex == 2) LevelHazard.LIGHT_STORM else LevelHazard.NONE
    }

    // ---------- 10 DISTINCT ARCHITECTURAL LAYOUT GENERATORS ----------

    private fun buildForestLayout(g: Grid, sector: Int, rng: Random) {
        // Organic glades linked by curving dirt paths with tree clusters
        g.ellipse(15, 36, 7, 4, TileType.MOSS_FLOOR, rng, 0.35f)
        g.ellipse(if (sector == 1) 8 else 22, 27, 6, 5, TileType.FLOOR, rng, 0.32f)
        g.ellipse(if (sector == 1) 21 else 8, 22, 6, 5, TileType.MOSS_FLOOR, rng, 0.34f)
        g.ellipse(14, 15, 8, 5, TileType.FLOOR, rng, 0.3f)
        g.ellipse(15, 5, 7, 4, TileType.RUNE_FLOOR, rng, 0.25f)
        g.corridorV(15, 29, 34, 1, TileType.PATH)
        g.corridorH(28, 9, 16, 1, TileType.PATH)
        g.corridorV(if (sector == 1) 8 else 22, 16, 28, 1, TileType.PATH)
        g.corridorH(22, 8, 21, 1, TileType.PATH)
        g.corridorV(if (sector == 1) 21 else 8, 15, 23, 1, TileType.PATH)
        g.corridorV(15, 6, 15, 2, TileType.PATH)
        // Small forest stream pond
        g.ellipse(if (sector == 1) 23 else 7, 34, 3, 2, TileType.WATER_OR_FISSURE, rng, 0.15f)
        // Scattered tree pillars
        g.set(11, 14, TileType.PILLAR)
        g.set(19, 16, TileType.PILLAR)
        g.set(15, 20, TileType.PILLAR)
    }

    private fun buildCaveLayout(g: Grid, sector: Int, rng: Random) {
        // Serpentine narrow mining shafts + cavernous pockets + underground lake
        g.ellipse(15, 35, 6, 4, TileType.FLOOR, rng, 0.4f)
        g.corridorV(15, 24, 33, 1, TileType.FLOOR)
        g.ellipse(7, 24, 5, 4, TileType.RUNE_FLOOR, rng, 0.4f)
        g.ellipse(23, 24, 5, 4, TileType.FLOOR, rng, 0.4f)
        g.corridorH(24, 7, 23, 1, TileType.FLOOR)
        g.corridorV(7, 13, 24, 1, TileType.FLOOR)
        g.corridorV(23, 13, 24, 1, TileType.FLOOR)
        // Central subterranean cavern lake with stone bridge
        g.ellipse(15, 16, 6, 4, TileType.WATER_OR_FISSURE, rng, 0.2f)
        g.corridorV(15, 11, 21, 1, TileType.PATH)
        g.corridorH(14, 7, 23, 1, TileType.FLOOR)
        g.ellipse(15, 6, 8, 4, TileType.RUNE_FLOOR, rng, 0.35f)
        if (sector == 2) {
            g.corridorV(11, 18, 30, 0, TileType.PATH)
            g.ellipse(19, 31, 4, 3, TileType.METAL_FLOOR, rng, 0.1f)
        }
        g.set(10, 24, TileType.PILLAR)
        g.set(20, 24, TileType.PILLAR)
    }

    private fun buildDungeonLayout(g: Grid, sector: Int) {
        // Structured prison cell blocks flanking a warden corridor
        g.fillRect(10, 32, 20, 39, TileType.FLOOR)
        g.corridorV(15, 4, 38, 2, TileType.PATH)
        // Left & right prison cells
        val cellYs = listOf(10, 17, 24)
        for (cy in cellYs) {
            g.fillRect(3, cy, 9, cy + 4, TileType.FLOOR)
            g.corridorH(cy + 2, 9, 14, 0, TileType.FLOOR)
            g.fillRect(21, cy, 27, cy + 4, TileType.FLOOR)
            g.corridorH(cy + 2, 16, 21, 0, TileType.FLOOR)
            // Cell bars / pillars
            g.set(10, cy + 1, TileType.PILLAR)
            g.set(20, cy + 1, TileType.PILLAR)
        }
        g.fillRect(8, 3, 22, 8, TileType.RUNE_FLOOR)
        if (sector == 2) {
            g.fillRect(12, 16, 18, 22, TileType.WATER_OR_FISSURE)
            g.corridorV(11, 15, 24, 0, TileType.PATH)
            g.corridorV(19, 15, 24, 0, TileType.PATH)
        }
    }

    private fun buildSciFiLabLayout(g: Grid, sector: Int) {
        // Modular gridded research bays with hazard blast strips & containment core
        g.fillRect(9, 32, 21, 38, TileType.METAL_FLOOR)
        g.corridorV(15, 5, 36, 1, TileType.METAL_FLOOR)
        g.corridorH(34, 6, 24, 1, TileType.HAZARD_STRIP)

        // Symmetrical lab rooms
        val bays = listOf(
            Triple(3, 23, 11),
            Triple(19, 23, 27),
            Triple(3, 12, 11),
            Triple(19, 12, 27),
        )
        for ((x1, y1, x2) in bays) {
            g.fillRect(x1, y1, x2, y1 + 6, TileType.METAL_FLOOR)
            g.corridorH(y1 + 3, x1, 15, 1, TileType.HAZARD_STRIP)
            g.corridorH(y1 + 3, 15, x2, 1, TileType.HAZARD_STRIP)
        }
        // Central cryo/reactor ring
        g.fillRect(11, 16, 19, 22, TileType.METAL_FLOOR)
        g.fillRect(14, 18, 16, 20, if (sector == 2) TileType.WATER_OR_FISSURE else TileType.RUNE_FLOOR)
        // North command deck
        g.fillRect(7, 3, 23, 8, TileType.METAL_FLOOR)
        g.corridorH(7, 9, 21, 0, TileType.HAZARD_STRIP)
        g.set(10, 5, TileType.PILLAR)
        g.set(20, 5, TileType.PILLAR)
    }

    private fun buildCastleLayout(g: Grid, sector: Int) {
        // Grand cathedral hall with crimson velvet carpet, twin colonnades & side crypts
        g.fillRect(8, 30, 22, 39, TileType.FLOOR)
        g.fillRect(14, 4, 16, 38, TileType.CARPET)
        g.fillRect(9, 12, 21, 30, TileType.FLOOR)
        g.fillRect(14, 12, 16, 30, TileType.CARPET)
        // Colonnade pillars along the nave
        g.ringPillars(11, 14, 19, 28, step = 4)
        // West & East crypt wings
        g.fillRect(2, 16, 7, 25, TileType.RUNE_FLOOR)
        g.fillRect(23, 16, 28, 25, TileType.RUNE_FLOOR)
        g.corridorH(20, 7, 10, 1, TileType.CARPET)
        g.corridorH(20, 20, 23, 1, TileType.CARPET)
        // Altar dais at top
        g.fillRect(7, 3, 23, 9, TileType.RUNE_FLOOR)
        g.fillRect(14, 3, 16, 9, TileType.CARPET)
        if (sector == 2) {
            g.fillRect(4, 19, 5, 22, TileType.WATER_OR_FISSURE)
            g.fillRect(25, 19, 26, 22, TileType.WATER_OR_FISSURE)
        }
    }

    private fun buildRuinsLayout(g: Grid, sector: Int) {
        // Stepped sandstone courtyards, sunken pools & geometric obelisk avenues
        g.fillRect(10, 32, 20, 38, TileType.FLOOR)
        g.fillRect(6, 19, 24, 29, TileType.PATH)
        // Twin sunken mosaic pools
        g.fillRect(8, 21, 11, 26, TileType.WATER_OR_FISSURE)
        g.fillRect(19, 21, 22, 26, TileType.WATER_OR_FISSURE)
        g.corridorV(15, 3, 38, 1, TileType.RUNE_FLOOR)
        // Upper stepped plaza
        g.fillRect(8, 10, 22, 16, TileType.FLOOR)
        g.ringPillars(10, 11, 20, 15, step = 2)
        g.fillRect(10, 3, 20, 8, TileType.RUNE_FLOOR)
        if (sector == 2) {
            g.corridorH(13, 3, 27, 1, TileType.PATH)
            g.fillRect(2, 10, 5, 16, TileType.RUNE_FLOOR)
            g.fillRect(25, 10, 28, 16, TileType.RUNE_FLOOR)
        }
    }

    private fun buildStationLayout(g: Grid, sector: Int) {
        // Hub-and-spoke orbital station with GLASS_SPACE viewport floors showing drifting stars!
        g.fillRect(11, 33, 19, 39, TileType.METAL_FLOOR)
        g.fillRect(13, 34, 17, 36, TileType.GLASS_SPACE)
        g.corridorV(15, 4, 34, 1, TileType.METAL_FLOOR)
        // Central observation ring with starfield floor
        g.fillRect(8, 16, 22, 26, TileType.METAL_FLOOR)
        g.fillRect(10, 18, 20, 24, TileType.GLASS_SPACE)
        g.corridorV(15, 16, 26, 1, TileType.METAL_FLOOR)
        g.corridorH(21, 8, 22, 1, TileType.METAL_FLOOR)
        // Left & right solar wing pods
        g.fillRect(2, 19, 6, 23, TileType.GLASS_SPACE)
        g.fillRect(24, 19, 28, 23, TileType.GLASS_SPACE)
        g.corridorH(21, 5, 25, 0, TileType.HAZARD_STRIP)
        // North bridge deck
        g.fillRect(6, 3, 24, 9, TileType.GLASS_SPACE)
        g.fillRect(11, 4, 19, 8, TileType.METAL_FLOOR)
        if (sector == 2) {
            g.set(12, 19, TileType.PILLAR)
            g.set(18, 19, TileType.PILLAR)
            g.set(12, 23, TileType.PILLAR)
            g.set(18, 23, TileType.PILLAR)
        }
    }

    private fun buildHiveLayout(g: Grid, sector: Int, rng: Random) {
        // Pulsing organic alien egg chambers & curved rib tunnels
        g.ellipse(15, 35, 6, 4, TileType.BIO_FLOOR, rng, 0.3f)
        g.ellipse(9, 26, 5, 5, TileType.BIO_FLOOR, rng, 0.35f)
        g.ellipse(21, 26, 5, 5, TileType.BIO_FLOOR, rng, 0.35f)
        g.ellipse(15, 17, 7, 5, TileType.BIO_FLOOR, rng, 0.35f)
        g.ellipse(7, 12, 4, 4, TileType.BIO_FLOOR, rng, 0.3f)
        g.ellipse(23, 12, 4, 4, TileType.BIO_FLOOR, rng, 0.3f)
        g.ellipse(15, 5, 7, 4, TileType.RUNE_FLOOR, rng, 0.3f)
        g.corridorV(15, 6, 35, 1, TileType.BIO_FLOOR)
        g.corridorH(26, 9, 21, 1, TileType.BIO_FLOOR)
        g.corridorH(17, 7, 23, 1, TileType.BIO_FLOOR)
        g.corridorV(7, 12, 26, 1, TileType.BIO_FLOOR)
        g.corridorV(23, 12, 26, 1, TileType.BIO_FLOOR)
        if (sector == 2) {
            g.ellipse(15, 17, 2, 2, TileType.WATER_OR_FISSURE, rng, 0.2f)
        }
    }

    private fun buildMagmaLayout(g: Grid, sector: Int, rng: Random) {
        // Volcanic basalt islands bridged over glowing magma rivers (paired with RISING_LAVA!)
        g.fillRect(2, 2, 28, 40, TileType.WATER_OR_FISSURE)
        // Islands progressing upward
        g.ellipse(15, 36, 6, 4, TileType.FLOOR, rng, 0.25f)
        g.ellipse(8, 28, 5, 4, TileType.FLOOR, rng, 0.25f)
        g.ellipse(22, 27, 5, 4, TileType.FLOOR, rng, 0.25f)
        g.ellipse(15, 19, 7, 4, TileType.PATH, rng, 0.25f)
        g.ellipse(if (sector == 1) 7 else 23, 12, 5, 4, TileType.FLOOR, rng, 0.25f)
        g.ellipse(15, 5, 8, 4, TileType.RUNE_FLOOR, rng, 0.2f)
        // Narrow stone bridges
        g.corridorV(15, 21, 34, 1, TileType.PATH)
        g.corridorH(28, 8, 22, 1, TileType.PATH)
        g.corridorV(8, 12, 28, 1, TileType.PATH)
        g.corridorV(22, 12, 27, 1, TileType.PATH)
        g.corridorH(12, 7, 23, 1, TileType.PATH)
        g.corridorV(15, 6, 19, 1, TileType.PATH)
        g.set(13, 19, TileType.PILLAR)
        g.set(17, 19, TileType.PILLAR)
    }

    private fun buildCitadelLayout(g: Grid, sector: Int) {
        // Obsidian causeway over abyssal soul chasms ascending to the Archon throne!
        g.fillRect(2, 2, 28, 40, TileType.WATER_OR_FISSURE)
        g.fillRect(10, 32, 20, 39, TileType.RUNE_FLOOR)
        g.corridorV(15, 10, 34, 2, TileType.PATH)
        g.fillRect(4, 21, 26, 26, TileType.FLOOR)
        g.corridorV(6, 12, 24, 1, TileType.PATH)
        g.corridorV(24, 12, 24, 1, TileType.PATH)
        // Grand Boss Arena at top
        g.fillRect(6, 2, 24, 12, TileType.RUNE_FLOOR)
        g.ringPillars(8, 4, 22, 10, step = 3)
        if (sector == 2) {
            g.fillRect(13, 18, 17, 22, TileType.CARPET)
            g.fillRect(13, 3, 17, 11, TileType.CARPET)
        }
    }

    private fun buildMysteryRoom(planet: PlanetId, roomId: String, returnAreaId: String): WorldArea {
        val w = 18
        val h = 16
        val g = Grid(w, h, TileType.WALL)
        val floorTile = when (planet.biome) {
            BiomeStyle.SCIFI_LAB, BiomeStyle.SPACE_STATION -> TileType.METAL_FLOOR
            BiomeStyle.VAMPIRE_CASTLE -> TileType.CARPET
            BiomeStyle.ALIEN_HIVE -> TileType.BIO_FLOOR
            BiomeStyle.ANCIENT_RUINS, BiomeStyle.DEMONIC_CITADEL -> TileType.RUNE_FLOOR
            else -> TileType.FLOOR
        }
        g.fillRect(3, 3, w - 4, h - 4, floorTile)
        g.set(6, 6, TileType.PILLAR)
        g.set(w - 7, 6, TileType.PILLAR)
        g.set(6, h - 6, TileType.PILLAR)
        g.set(w - 7, h - 6, TileType.PILLAR)
        g.borderWalls()

        val rng = Random(planet.order * 77 + 5)
        val props = populateProps(g, planet, rng).take(10)
        val lights = listOf(
            LightSourceDef(tx(9), ty(8), 260f, planet.accentGlowColor, 0.9f, 2f, 0.06f, false, LightKind.ALTAR),
            LightSourceDef(tx(4), ty(4), 170f, planet.lampColorMid, 0.72f, 4f, 0.08f, false, LightKind.BRAZIER),
            LightSourceDef(tx(13), ty(4), 170f, planet.lampColorMid, 0.72f, 4f, 0.08f, false, LightKind.BRAZIER),
        )
        val dominant = dominantEnemiesFor(planet)
        val enemies = listOf(
            EnemySpawnDef("${roomId}_e1", dominant[0], tx(6), ty(9)),
            EnemySpawnDef("${roomId}_e2", dominant[1], tx(12), ty(9)),
            EnemySpawnDef("${roomId}_mimic", EnemyType.UMBRAL_MIMIC, tx(12), ty(5), boxStyle = boxStyleFor(planet)),
        )
        val treasures = listOf(
            TreasureDef(
                id = "${roomId}_key",
                name = "${planet.displayName} Sigil Key",
                description = "Unlocks sealed deep chambers",
                kind = TreasureKind.KEY_SIGIL,
                rarity = TreasureRarity.RARE,
                x = tx(5),
                y = ty(5),
                coinValue = 45,
                crystalValue = 5,
                planetId = planet,
            ),
            TreasureDef(
                id = "${roomId}_shard",
                name = "${planet.displayName} Star-Shard",
                description = "Powers portals to new galaxies & worlds",
                kind = TreasureKind.STAR_SHARD,
                rarity = TreasureRarity.MYTHIC,
                x = tx(9),
                y = ty(5),
                coinValue = 90,
                crystalValue = 10,
                planetId = planet,
            ),
            TreasureDef(
                id = "${roomId}_box",
                name = "Sealed Mystery Chest",
                description = "Rich treasure — or a hungry trap",
                kind = TreasureKind.LOOT_BOX,
                rarity = TreasureRarity.EPIC,
                x = tx(9),
                y = ty(8),
                coinValue = 75,
                crystalValue = 8,
                planetId = planet,
                isMimicTrap = planet.order % 2 == 1,
                boxStyle = boxStyleFor(planet),
            ),
        )

        return WorldArea(
            id = roomId,
            name = "${planet.displayName} Vault",
            subtitle = "Hidden Interior Chamber",
            planetId = planet,
            sectorIndex = 0,
            isRoom = true,
            width = w,
            height = h,
            tileSize = tileSize,
            tiles = g.data,
            spawnX = tx(9),
            spawnY = ty(12),
            ambientDarknessColor = planet.ambientDarknessColor,
            ambientIntensity = 0.62f,
            lights = lights,
            props = props,
            doors = listOf(
                DoorDef(
                    id = "${roomId}_exit",
                    label = "RETURN",
                    x = tx(9),
                    y = ty(h - 3),
                    targetAreaId = returnAreaId,
                    targetSpawnX = tx(8),
                    targetSpawnY = ty(18),
                    isExit = true,
                )
            ),
            portals = emptyList(),
            treasures = treasures,
            enemySpawns = enemies,
            shrines = emptyList(),
            segments = TileMapHelpers.buildOcclusionSegments(g.data, w, h, tileSize),
            totalWalkableTiles = TileMapHelpers.countWalkableTiles(g.data),
        )
    }

    private fun dominantEnemiesFor(planet: PlanetId): List<EnemyType> = when (planet.biome) {
        BiomeStyle.SCIFI_LAB -> listOf(EnemyType.LAB_MUTANT, EnemyType.ALIEN_DRONE, EnemyType.VOIDLING_SCOUT)
        BiomeStyle.DUNGEON -> listOf(EnemyType.ZOMBIE, EnemyType.SOUL_REAPER, EnemyType.SHADOW_STALKER)
        BiomeStyle.UNDERGROUND -> listOf(EnemyType.MONSTER, EnemyType.SHADOW_STALKER, EnemyType.LAMP_WRAITH)
        BiomeStyle.FOREST -> listOf(EnemyType.ZOMBIE, EnemyType.SHADOW_STALKER, EnemyType.VOIDLING_SCOUT)
        BiomeStyle.VAMPIRE_CASTLE -> listOf(EnemyType.VAMPIRE, EnemyType.SOUL_REAPER, EnemyType.LAMP_WRAITH)
        BiomeStyle.ANCIENT_RUINS -> listOf(EnemyType.LAMP_WRAITH, EnemyType.OBSIDIAN_SENTINEL, EnemyType.MONSTER)
        BiomeStyle.SPACE_STATION -> listOf(EnemyType.ALIEN_DRONE, EnemyType.VOIDLING_SCOUT, EnemyType.LAMP_WRAITH)
        BiomeStyle.ALIEN_HIVE -> listOf(EnemyType.VOIDLING_SCOUT, EnemyType.ALIEN_DRONE, EnemyType.LAB_MUTANT)
        BiomeStyle.MAGMA_CORE -> listOf(EnemyType.DEMON, EnemyType.MONSTER, EnemyType.OBSIDIAN_SENTINEL)
        BiomeStyle.DEMONIC_CITADEL -> listOf(EnemyType.DEMON, EnemyType.SOUL_REAPER, EnemyType.VAMPIRE)
    }

    private fun boxStyleFor(planet: PlanetId): LootBoxStyle = when (planet.biome) {
        BiomeStyle.SCIFI_LAB, BiomeStyle.SPACE_STATION -> LootBoxStyle.TECH_POD
        BiomeStyle.VAMPIRE_CASTLE, BiomeStyle.DUNGEON, BiomeStyle.DEMONIC_CITADEL -> LootBoxStyle.CURSED_COFFIN
        BiomeStyle.FOREST, BiomeStyle.UNDERGROUND -> LootBoxStyle.WOODEN_CRATE
        else -> LootBoxStyle.GOLD_CHEST
    }

    private fun populateProps(g: Grid, planet: PlanetId, rng: Random): List<PropDef> {
        val kinds = when (planet.biome) {
            BiomeStyle.SCIFI_LAB -> listOf(PropKind.CRYO_POD, PropKind.SERVER_RACK, PropKind.TERMINAL_CONSOLE)
            BiomeStyle.DUNGEON -> listOf(PropKind.IRON_CAGE, PropKind.FLOOR_SKELETON, PropKind.BRAZIER_STAND, PropKind.BONE_PILE)
            BiomeStyle.UNDERGROUND -> listOf(PropKind.CRYSTAL_CLUSTER, PropKind.RUBBLE, PropKind.BONE_PILE)
            BiomeStyle.FOREST -> listOf(PropKind.DEAD_TREE, PropKind.MUSHROOM_RING, PropKind.GRAVESTONE, PropKind.ALIEN_FERN)
            BiomeStyle.VAMPIRE_CASTLE -> listOf(PropKind.SARCOPHAGUS, PropKind.BLOOD_FOUNTAIN, PropKind.BANNER_POLE, PropKind.BRAZIER_STAND)
            BiomeStyle.ANCIENT_RUINS -> listOf(PropKind.CARVED_OBELISK, PropKind.BRAZIER_STAND, PropKind.RUBBLE, PropKind.BANNER_POLE)
            BiomeStyle.SPACE_STATION -> listOf(PropKind.SOLAR_PANEL, PropKind.TERMINAL_CONSOLE, PropKind.SERVER_RACK)
            BiomeStyle.ALIEN_HIVE -> listOf(PropKind.ALIEN_EGG, PropKind.ALIEN_FERN, PropKind.CRYSTAL_CLUSTER)
            BiomeStyle.MAGMA_CORE -> listOf(PropKind.LAVA_VENT, PropKind.RUBBLE, PropKind.BONE_PILE)
            BiomeStyle.DEMONIC_CITADEL -> listOf(PropKind.LAVA_VENT, PropKind.BANNER_POLE, PropKind.FLOOR_SKELETON, PropKind.BRAZIER_STAND)
        }
        val out = ArrayList<PropDef>(28)
        var tries = 0
        while (out.size < 24 && tries < 220) {
            tries++
            val x = rng.nextInt(3, g.w - 3)
            val y = rng.nextInt(5, g.h - 4)
            if (TileType.isSolid(g.get(x, y))) continue
            // Keep props near edges or open alcoves to avoid clogging spawn path
            val nearWall = TileType.isSolid(g.get(x - 1, y)) || TileType.isSolid(g.get(x + 1, y)) ||
                TileType.isSolid(g.get(x, y - 1)) || TileType.isSolid(g.get(x, y + 1))
            if (!nearWall && rng.nextFloat() < 0.72f) continue
            out.add(PropDef(tx(x), ty(y), kinds[rng.nextInt(kinds.size)], 0.9f + rng.nextFloat() * 0.25f, rng.nextInt(1000)))
        }
        return out
    }

    private fun populateLights(
        g: Grid,
        planet: PlanetId,
        spawnTx: Int,
        spawnTy: Int,
        portalTx: Int,
        portalTy: Int,
        shrineTx: Int,
        shrineTy: Int,
        rng: Random,
    ): List<LightSourceDef> {
        val kind = when (planet.biome) {
            BiomeStyle.SCIFI_LAB, BiomeStyle.SPACE_STATION -> LightKind.EMERGENCY_STRIP
            BiomeStyle.UNDERGROUND, BiomeStyle.ALIEN_HIVE -> LightKind.CRYSTAL
            else -> LightKind.BRAZIER
        }
        val lights = mutableListOf(
            LightSourceDef(tx(spawnTx), ty(spawnTy), 240f, planet.lampColorCore, 0.85f, 1.5f, 0.04f, false, LightKind.BEACON),
            LightSourceDef(tx(portalTx), ty(portalTy), 260f, planet.accentGlowColor, 0.88f, 2.2f, 0.08f, false, LightKind.ALTAR),
            LightSourceDef(tx(shrineTx), ty(shrineTy), 210f, Color.rgb(255, 214, 118), 0.78f, 3.0f, 0.06f, false, LightKind.BRAZIER),
        )
        for (i in 0 until 6) {
            val y = 8 + i * 5
            val x = if (i % 2 == 0) g.w / 2 - 4 else g.w / 2 + 4
            val (ox, oy) = g.findOpenTileNear(x, y)
            lights.add(
                LightSourceDef(
                    tx(ox), ty(oy),
                    175f + rng.nextFloat() * 55f,
                    if (i % 2 == 0) planet.accentGlowColor else planet.lampColorMid,
                    0.68f,
                    2.5f + rng.nextFloat() * 2f,
                    0.10f,
                    false,
                    kind,
                )
            )
        }
        return lights
    }

    private fun populateEnemies(
        g: Grid,
        planet: PlanetId,
        sectorIndex: Int,
        areaId: String,
        spawnTx: Int,
        spawnTy: Int,
        portalTx: Int,
        portalTy: Int,
        rng: Random,
    ): List<EnemySpawnDef> {
        val roster = dominantEnemiesFor(planet)
        val out = ArrayList<EnemySpawnDef>()
        val count = if (sectorIndex == 1) 7 else 9
        for (i in 0 until count) {
            val targetY = 9 + ((i * (g.h - 16)) / count)
            val targetX = 5 + rng.nextInt(g.w - 10)
            val (ex, ey) = g.findOpenTileNear(targetX, targetY)
            if (kotlin.math.hypot((ex - spawnTx).toDouble(), (ey - spawnTy).toDouble()) < 5.0) continue
            val type = roster[i % roster.size]
            out.add(EnemySpawnDef("${areaId}_e$i", type, tx(ex), ty(ey)))
        }

        // Disguised mimic chest enemy guarding mid-level!
        val (mx, my) = g.findOpenTileNear(if (sectorIndex == 1) 18 else 11, 20)
        out.add(EnemySpawnDef("${areaId}_mimic", EnemyType.UMBRAL_MIMIC, tx(mx), ty(my), boxStyle = boxStyleFor(planet)))

        // Signature multi-phase world bosses in Sector II arenas!
        if (sectorIndex == 2) {
            val bossType = when (planet) {
                PlanetId.DEMONIC_REALM -> EnemyType.VOIDBOUND_ARCHON
                PlanetId.VAMPIRE_CASTLE -> EnemyType.VAMPIRE_LORD
                PlanetId.SCIFI_LAB -> EnemyType.LAB_OVERMIND
                else -> EnemyType.OBSIDIAN_SENTINEL
            }
            out.add(EnemySpawnDef("${areaId}_boss_${bossType.name.lowercase()}", bossType, tx(portalTx), ty(portalTy + 3), isBossOrUnique = true))
        }
        return out
    }

    private fun populateTreasures(
        g: Grid,
        planet: PlanetId,
        sectorIndex: Int,
        areaId: String,
        spawnTx: Int,
        spawnTy: Int,
        rng: Random,
    ): List<TreasureDef> {
        val list = ArrayList<TreasureDef>()
        val boxStyle = boxStyleFor(planet)

        fun spot(prefX: Int, prefY: Int): Pair<Float, Float> {
            val (x, y) = g.findOpenTileNear(prefX, prefY)
            return tx(x) to ty(y)
        }

        // 1. Coins & Crystals
        val (cx1, cy1) = spot(spawnTx - 3, spawnTy - 3)
        list.add(TreasureDef("${areaId}_coins1", "Ancient Cache", "Currency for lamp & weapons", TreasureKind.COINS, TreasureRarity.COMMON, cx1, cy1, coinValue = 40 + planet.order * 10, crystalValue = 3, planetId = planet))

        // 2. Guaranteed Key Sigil in Sector I
        val (kx, ky) = spot(if (sectorIndex == 1) 8 else 22, 16)
        list.add(TreasureDef("${areaId}_key", "${planet.displayName} Key", "Opens sealed deep vaults", TreasureKind.KEY_SIGIL, TreasureRarity.RARE, kx, ky, coinValue = 30, crystalValue = 4, planetId = planet))

        // 3. Mystery Loot Box (50% chance real chest, 50% tricky Mimic trap!)
        val (bx, by) = spot(if (sectorIndex == 1) 21 else 9, 25)
        val isTrap = (planet.order + sectorIndex) % 2 == 0
        list.add(
            TreasureDef(
                id = "${areaId}_lootbox",
                name = if (boxStyle == LootBoxStyle.TECH_POD) "Supply Pod" else "Mystery Treasure Box",
                description = "Contains rare loot — beware mimics!",
                kind = TreasureKind.LOOT_BOX,
                rarity = TreasureRarity.EPIC,
                x = bx,
                y = by,
                coinValue = 85 + planet.order * 15,
                crystalValue = 9,
                planetId = planet,
                isMimicTrap = isTrap,
                boxStyle = boxStyle,
            )
        )

        // 4. Potion pickup (Speed Elixir or Lamp Oil)
        val (px, py) = spot(15, 22 + rng.nextInt(-3, 4))
        val speedPot = sectorIndex == 1
        list.add(
            TreasureDef(
                id = "${areaId}_potion",
                name = if (speedPot) "Quicksilver Elixir" else "Solar Lamp Oil",
                description = if (speedPot) "Temporary speed & rapid-fire surge" else "Refills lamp to 100% & widens beam",
                kind = if (speedPot) TreasureKind.POTION_SPEED else TreasureKind.POTION_OIL,
                rarity = TreasureRarity.RARE,
                x = px,
                y = py,
                planetId = planet,
            )
        )

        // 5. Star-Shard in upper section
        val (sx, sy) = spot(if (sectorIndex == 1) 12 else 18, 9)
        list.add(TreasureDef("${areaId}_shard", "${planet.displayName} Shard", "Unlocks new worlds on the Galactic Map", TreasureKind.STAR_SHARD, TreasureRarity.MYTHIC, sx, sy, coinValue = 65, crystalValue = 8, planetId = planet))

        // 6. Signature discoverable Weapons, Spells & Pets placed across worlds!
        val special = when {
            planet == PlanetId.SCIFI_LAB && sectorIndex == 1 -> TreasureDef("${areaId}_wpn", "Plasma Blaster", "Unlocked sci-fi pulse pistol!", TreasureKind.WEAPON_DROP, TreasureRarity.EPIC, spot(23, 15).first, spot(23, 15).second, planetId = planet, weaponUnlockId = WeaponType.PLASMA_BLASTER.id)
            planet == PlanetId.VAMPIRE_CASTLE && sectorIndex == 1 -> TreasureDef("${areaId}_wpn", "Silver Crossbow", "Piercing anti-vampire hunter bow!", TreasureKind.WEAPON_DROP, TreasureRarity.EPIC, spot(5, 20).first, spot(5, 20).second, planetId = planet, weaponUnlockId = WeaponType.SILVER_CROSSBOW.id)
            planet == PlanetId.UNDERGROUND && sectorIndex == 1 -> TreasureDef("${areaId}_wpn", "Frost Wand", "Arcane staff that chills enemies!", TreasureKind.WEAPON_DROP, TreasureRarity.EPIC, spot(8, 24).first, spot(8, 24).second, planetId = planet, weaponUnlockId = WeaponType.FROST_WAND.id)
            planet == PlanetId.DUNGEON && sectorIndex == 1 -> TreasureDef("${areaId}_spl", "Chain Lightning Scroll", "Unlocked lightning arc spell!", TreasureKind.MAGIC_SCROLL, TreasureRarity.EPIC, spot(23, 18).first, spot(23, 18).second, planetId = planet, spellUnlockId = SpellType.CHAIN_LIGHTNING.id)
            planet == PlanetId.SPACE_STATION && sectorIndex == 1 -> TreasureDef("${areaId}_pet", "Helix Mech Drone", "Companion turret bot joins you!", TreasureKind.PET_EGG, TreasureRarity.MYTHIC, spot(26, 21).first, spot(26, 21).second, planetId = planet, petUnlockId = PetType.MECH_DRONE.id)
            planet == PlanetId.FOREST && sectorIndex == 2 -> TreasureDef("${areaId}_pet", "Astral Wolf Cub", "Phantom wolf helper joins you!", TreasureKind.PET_EGG, TreasureRarity.MYTHIC, spot(9, 13).first, spot(9, 13).second, planetId = planet, petUnlockId = PetType.SHADOW_WOLF.id)
            planet == PlanetId.LOST_CIVILIZATION && sectorIndex == 1 -> TreasureDef("${areaId}_wpn", "Solar Scythe", "Mythic blazing sweeping weapon!", TreasureKind.WEAPON_DROP, TreasureRarity.MYTHIC, spot(15, 13).first, spot(15, 13).second, planetId = planet, weaponUnlockId = WeaponType.SOLAR_SCYTHE.id)
            planet == PlanetId.MAGMA_CORE && sectorIndex == 1 -> TreasureDef("${areaId}_pet", "Ember Phoenix Egg", "Mythic fire bird helper hatches!", TreasureKind.PET_EGG, TreasureRarity.MYTHIC, spot(22, 27).first, spot(22, 27).second, planetId = planet, petUnlockId = PetType.EMBER_PHOENIX.id)
            else -> null
        }
        if (special != null) list.add(special)

        return list
    }
}

package com.example.game.model

import android.graphics.Color

enum class BiomeStyle {
    SCIFI_LAB,
    DUNGEON,
    UNDERGROUND,
    FOREST,
    VAMPIRE_CASTLE,
    SPACE_STATION,
    MAGMA_CORE,
    ANCIENT_RUINS,
    ALIEN_HIVE,
    DEMONIC_CITADEL,
}

enum class LevelHazard(
    val label: String,
    val badgeColorInt: Int,
) {
    NONE("Exploration", Color.rgb(86, 214, 158)),
    COLLAPSE_TIMER("Collapse Countdown", Color.rgb(255, 118, 72)),
    RISING_LAVA("Rising Magma", Color.rgb(255, 86, 48)),
    TOXIC_FOG("Toxic Containment", Color.rgb(122, 238, 92)),
    LIGHT_STORM("Blackout Storm", Color.rgb(154, 128, 255)),
    GRAVITY_RIFT("Gravity Anomaly", Color.rgb(71, 208, 255)),
}

enum class PlanetId(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val dominantEnemies: String,
    val biome: BiomeStyle,
    val order: Int,
    val ambientDarknessColor: Int,
    val lampColorCore: Int,
    val lampColorMid: Int,
    val groundBaseColor: Int,
    val groundAltColor: Int,
    val wallTopColor: Int,
    val wallFaceColor: Int,
    val accentGlowColor: Int,
    val particleColor: Int,
    val fogTintColor: Int,
    val requiredShardsToUnlock: Int,
    val mapX: Float, // Normalized 0..1 on Galactic World Map
    val mapY: Float, // Normalized 0..1 on Galactic World Map
) {
    FOREST(
        id = "whispering_forest",
        displayName = "Whispering Forest",
        subtitle = "Haunted Withered Canopy",
        dominantEnemies = "Zombies & Shadow Stalkers",
        biome = BiomeStyle.FOREST,
        order = 0,
        ambientDarknessColor = Color.rgb(6, 13, 14),
        lampColorCore = Color.rgb(255, 240, 194),
        lampColorMid = Color.rgb(240, 174, 72),
        groundBaseColor = Color.rgb(26, 42, 30),
        groundAltColor = Color.rgb(46, 38, 26),
        wallTopColor = Color.rgb(34, 58, 36),
        wallFaceColor = Color.rgb(20, 28, 20),
        accentGlowColor = Color.rgb(92, 224, 148),
        particleColor = Color.rgb(164, 248, 152),
        fogTintColor = Color.argb(46, 18, 44, 34),
        requiredShardsToUnlock = 0,
        mapX = 0.24f,
        mapY = 0.88f,
    ),
    UNDERGROUND(
        id = "hollow_depths",
        displayName = "Hollow Depths",
        subtitle = "Crystal Subterranean Caverns",
        dominantEnemies = "Stone Monsters & Mimics",
        biome = BiomeStyle.UNDERGROUND,
        order = 1,
        ambientDarknessColor = Color.rgb(4, 9, 20),
        lampColorCore = Color.rgb(228, 248, 255),
        lampColorMid = Color.rgb(138, 198, 232),
        groundBaseColor = Color.rgb(28, 32, 46),
        groundAltColor = Color.rgb(38, 44, 62),
        wallTopColor = Color.rgb(52, 60, 82),
        wallFaceColor = Color.rgb(22, 26, 38),
        accentGlowColor = Color.rgb(71, 204, 255),
        particleColor = Color.rgb(112, 224, 255),
        fogTintColor = Color.argb(42, 12, 30, 56),
        requiredShardsToUnlock = 0,
        mapX = 0.72f,
        mapY = 0.80f,
    ),
    DUNGEON(
        id = "ironbound_dungeon",
        displayName = "Ironbound Dungeon",
        subtitle = "Forgotten Prison Catacombs",
        dominantEnemies = "Zombies & Soul Reapers",
        biome = BiomeStyle.DUNGEON,
        order = 2,
        ambientDarknessColor = Color.rgb(8, 8, 14),
        lampColorCore = Color.rgb(255, 224, 174),
        lampColorMid = Color.rgb(218, 134, 64),
        groundBaseColor = Color.rgb(40, 40, 46),
        groundAltColor = Color.rgb(52, 50, 56),
        wallTopColor = Color.rgb(66, 66, 74),
        wallFaceColor = Color.rgb(30, 30, 36),
        accentGlowColor = Color.rgb(255, 168, 72),
        particleColor = Color.rgb(214, 198, 172),
        fogTintColor = Color.argb(42, 24, 24, 34),
        requiredShardsToUnlock = 0,
        mapX = 0.28f,
        mapY = 0.69f,
    ),
    SCIFI_LAB(
        id = "helix_lab",
        displayName = "Helix Sci-Fi Lab",
        subtitle = "Breached Bio-Research Facility",
        dominantEnemies = "Lab Mutants & Alien Drones",
        biome = BiomeStyle.SCIFI_LAB,
        order = 3,
        ambientDarknessColor = Color.rgb(4, 12, 18),
        lampColorCore = Color.rgb(216, 252, 255),
        lampColorMid = Color.rgb(68, 208, 224),
        groundBaseColor = Color.rgb(38, 48, 56),
        groundAltColor = Color.rgb(52, 66, 76),
        wallTopColor = Color.rgb(74, 88, 102),
        wallFaceColor = Color.rgb(32, 42, 52),
        accentGlowColor = Color.rgb(54, 236, 212),
        particleColor = Color.rgb(104, 255, 178),
        fogTintColor = Color.argb(36, 12, 52, 56),
        requiredShardsToUnlock = 1,
        mapX = 0.74f,
        mapY = 0.61f,
    ),
    VAMPIRE_CASTLE(
        id = "crimson_keep",
        displayName = "Crimson Keep",
        subtitle = "Cursed Vampire Citadel",
        dominantEnemies = "Vampires & Soul Reapers",
        biome = BiomeStyle.VAMPIRE_CASTLE,
        order = 4,
        ambientDarknessColor = Color.rgb(16, 5, 12),
        lampColorCore = Color.rgb(255, 222, 198),
        lampColorMid = Color.rgb(220, 92, 108),
        groundBaseColor = Color.rgb(44, 34, 42),
        groundAltColor = Color.rgb(92, 24, 36),
        wallTopColor = Color.rgb(68, 54, 64),
        wallFaceColor = Color.rgb(32, 22, 30),
        accentGlowColor = Color.rgb(236, 68, 98),
        particleColor = Color.rgb(255, 112, 138),
        fogTintColor = Color.argb(46, 52, 12, 26),
        requiredShardsToUnlock = 1,
        mapX = 0.25f,
        mapY = 0.50f,
    ),
    LOST_CIVILIZATION(
        id = "lost_civilization",
        displayName = "Lost Civilization",
        subtitle = "Sun-Forged Ancient Sanctuary",
        dominantEnemies = "Lamp Wraiths & Sentinels",
        biome = BiomeStyle.ANCIENT_RUINS,
        order = 5,
        ambientDarknessColor = Color.rgb(16, 12, 8),
        lampColorCore = Color.rgb(255, 240, 190),
        lampColorMid = Color.rgb(244, 184, 72),
        groundBaseColor = Color.rgb(72, 58, 42),
        groundAltColor = Color.rgb(88, 70, 48),
        wallTopColor = Color.rgb(112, 90, 62),
        wallFaceColor = Color.rgb(54, 42, 28),
        accentGlowColor = Color.rgb(255, 206, 84),
        particleColor = Color.rgb(255, 224, 136),
        fogTintColor = Color.argb(38, 60, 44, 18),
        requiredShardsToUnlock = 1,
        mapX = 0.72f,
        mapY = 0.42f,
    ),
    SPACE_STATION(
        id = "orbital_station",
        displayName = "Orbital Station X-9",
        subtitle = "Drifting Galaxy Outpost",
        dominantEnemies = "Alien Drones & Voidlings",
        biome = BiomeStyle.SPACE_STATION,
        order = 6,
        ambientDarknessColor = Color.rgb(4, 6, 16),
        lampColorCore = Color.rgb(224, 238, 255),
        lampColorMid = Color.rgb(92, 148, 255),
        groundBaseColor = Color.rgb(34, 40, 58),
        groundAltColor = Color.rgb(18, 24, 44),
        wallTopColor = Color.rgb(66, 78, 108),
        wallFaceColor = Color.rgb(26, 32, 48),
        accentGlowColor = Color.rgb(96, 178, 255),
        particleColor = Color.rgb(168, 212, 255),
        fogTintColor = Color.argb(36, 14, 24, 58),
        requiredShardsToUnlock = 2,
        mapX = 0.28f,
        mapY = 0.31f,
    ),
    ALIEN_HIVE(
        id = "xenon_hive",
        displayName = "Xenon Bio-Hive",
        subtitle = "Living Alien Galaxy Nest",
        dominantEnemies = "Aliens & Parasite Swarms",
        biome = BiomeStyle.ALIEN_HIVE,
        order = 7,
        ambientDarknessColor = Color.rgb(10, 4, 18),
        lampColorCore = Color.rgb(232, 255, 224),
        lampColorMid = Color.rgb(142, 232, 92),
        groundBaseColor = Color.rgb(36, 28, 48),
        groundAltColor = Color.rgb(52, 34, 68),
        wallTopColor = Color.rgb(68, 42, 86),
        wallFaceColor = Color.rgb(30, 18, 40),
        accentGlowColor = Color.rgb(164, 255, 86),
        particleColor = Color.rgb(198, 132, 255),
        fogTintColor = Color.argb(46, 38, 16, 56),
        requiredShardsToUnlock = 2,
        mapX = 0.74f,
        mapY = 0.24f,
    ),
    MAGMA_CORE(
        id = "magma_core",
        displayName = "Magma Core",
        subtitle = "Collapsing Inferno Caldera",
        dominantEnemies = "Demons & Lava Monsters",
        biome = BiomeStyle.MAGMA_CORE,
        order = 8,
        ambientDarknessColor = Color.rgb(22, 8, 4),
        lampColorCore = Color.rgb(255, 236, 204),
        lampColorMid = Color.rgb(255, 132, 52),
        groundBaseColor = Color.rgb(44, 30, 26),
        groundAltColor = Color.rgb(62, 36, 26),
        wallTopColor = Color.rgb(64, 42, 36),
        wallFaceColor = Color.rgb(32, 18, 16),
        accentGlowColor = Color.rgb(255, 118, 42),
        particleColor = Color.rgb(255, 158, 62),
        fogTintColor = Color.argb(48, 72, 22, 8),
        requiredShardsToUnlock = 2,
        mapX = 0.30f,
        mapY = 0.14f,
    ),
    DEMONIC_REALM(
        id = "demonic_realm",
        displayName = "Demonic Realm",
        subtitle = "Obsidian Soul Citadel",
        dominantEnemies = "Soul Reapers, Demons & Archon",
        biome = BiomeStyle.DEMONIC_CITADEL,
        order = 9,
        ambientDarknessColor = Color.rgb(20, 4, 10),
        lampColorCore = Color.rgb(255, 222, 198),
        lampColorMid = Color.rgb(235, 96, 82),
        groundBaseColor = Color.rgb(38, 22, 28),
        groundAltColor = Color.rgb(54, 24, 34),
        wallTopColor = Color.rgb(68, 32, 42),
        wallFaceColor = Color.rgb(26, 12, 18),
        accentGlowColor = Color.rgb(242, 62, 92),
        particleColor = Color.rgb(255, 98, 72),
        fogTintColor = Color.argb(50, 68, 10, 22),
        requiredShardsToUnlock = 3,
        mapX = 0.64f,
        mapY = 0.08f,
    );

    companion object {
        fun fromId(id: String): PlanetId = when (id) {
            "forgotten_frontier" -> FOREST
            else -> entries.firstOrNull { it.id == id } ?: FOREST
        }
    }
}

object TileType {
    const val VOID = 0
    const val FLOOR = 1
    const val WALL = 2
    const val PILLAR = 3
    const val PATH = 4
    const val WATER_OR_FISSURE = 5
    const val RUNE_FLOOR = 6
    const val MOSS_FLOOR = 7
    const val METAL_FLOOR = 8
    const val CARPET = 9
    const val GLASS_SPACE = 10
    const val HAZARD_STRIP = 11
    const val BIO_FLOOR = 12
    const val LAVA_ACTIVE = 13

    fun isSolid(tile: Int): Boolean =
        tile == VOID || tile == WALL || tile == PILLAR || tile == WATER_OR_FISSURE

    fun blocksLight(tile: Int): Boolean =
        tile == WALL || tile == PILLAR
}

enum class WeaponType(
    val id: String,
    val displayName: String,
    val description: String,
    val isRanged: Boolean,
    val damage: Float,
    val cooldown: Float,
    val range: Float,
    val projectileSpeed: Float,
    val projectileCount: Int,
    val spreadRad: Float,
    val colorInt: Int,
    val unlockCoinCost: Int,
    val unlockCrystalCost: Int,
) {
    LANTERN_BLADE(
        id = "lantern_blade",
        displayName = "Lantern Blade",
        description = "Wide melee arc fueled by warm lamp fire",
        isRanged = false,
        damage = 28f,
        cooldown = 0.40f,
        range = 98f,
        projectileSpeed = 0f,
        projectileCount = 1,
        spreadRad = 0f,
        colorInt = Color.rgb(255, 218, 128),
        unlockCoinCost = 0,
        unlockCrystalCost = 0,
    ),
    PLASMA_BLASTER(
        id = "plasma_blaster",
        displayName = "Plasma Blaster",
        description = "Sci-fi pulse pistol firing rapid cyan bolts",
        isRanged = true,
        damage = 24f,
        cooldown = 0.28f,
        range = 480f,
        projectileSpeed = 580f,
        projectileCount = 1,
        spreadRad = 0f,
        colorInt = Color.rgb(71, 240, 255),
        unlockCoinCost = 90,
        unlockCrystalCost = 8,
    ),
    SILVER_CROSSBOW(
        id = "silver_crossbow",
        displayName = "Silver Crossbow",
        description = "Piercing silver bolts, bonus vs undead & vampires",
        isRanged = true,
        damage = 42f,
        cooldown = 0.48f,
        range = 520f,
        projectileSpeed = 660f,
        projectileCount = 1,
        spreadRad = 0f,
        colorInt = Color.rgb(220, 232, 255),
        unlockCoinCost = 130,
        unlockCrystalCost = 12,
    ),
    FROST_WAND(
        id = "frost_wand",
        displayName = "Frost Wand",
        description = "Arcane staff shooting chilling orbs that slow foes",
        isRanged = true,
        damage = 30f,
        cooldown = 0.38f,
        range = 460f,
        projectileSpeed = 480f,
        projectileCount = 1,
        spreadRad = 0f,
        colorInt = Color.rgb(142, 218, 255),
        unlockCoinCost = 160,
        unlockCrystalCost = 15,
    ),
    SCATTER_SHOTGUN(
        id = "scatter_shotgun",
        displayName = "Void Shotgun",
        description = "Fires a lethal 3-pellet burst at close range",
        isRanged = true,
        damage = 22f,
        cooldown = 0.62f,
        range = 320f,
        projectileSpeed = 540f,
        projectileCount = 3,
        spreadRad = 0.36f,
        colorInt = Color.rgb(255, 168, 72),
        unlockCoinCost = 200,
        unlockCrystalCost = 18,
    ),
    SOLAR_SCYTHE(
        id = "solar_scythe",
        displayName = "Solar Scythe",
        description = "Mythic sweeping blade dealing blazing area damage",
        isRanged = false,
        damage = 54f,
        cooldown = 0.46f,
        range = 128f,
        projectileSpeed = 0f,
        projectileCount = 1,
        spreadRad = 0f,
        colorInt = Color.rgb(255, 198, 64),
        unlockCoinCost = 280,
        unlockCrystalCost = 28,
    );

    companion object {
        fun fromId(id: String): WeaponType = entries.firstOrNull { it.id == id } ?: LANTERN_BLADE
    }
}

enum class SpellType(
    val id: String,
    val displayName: String,
    val description: String,
    val cooldown: Float,
    val colorInt: Int,
    val unlockCoinCost: Int,
    val unlockCrystalCost: Int,
) {
    ASTRAL_NOVA(
        id = "astral_nova",
        displayName = "Astral Nova",
        description = "Blasts back & stuns all enemies around you",
        cooldown = 5.5f,
        colorInt = Color.rgb(184, 128, 255),
        unlockCoinCost = 0,
        unlockCrystalCost = 0,
    ),
    CHAIN_LIGHTNING(
        id = "chain_lightning",
        displayName = "Chain Lightning",
        description = "Arcs lethal bolts across up to 3 nearby foes",
        cooldown = 4.6f,
        colorInt = Color.rgb(92, 232, 255),
        unlockCoinCost = 120,
        unlockCrystalCost = 12,
    ),
    SHADOW_BLINK(
        id = "shadow_blink",
        displayName = "Shadow Blink",
        description = "Teleports forward leaving a damaging shockwave",
        cooldown = 3.8f,
        colorInt = Color.rgb(255, 128, 210),
        unlockCoinCost = 150,
        unlockCrystalCost = 14,
    );

    companion object {
        fun fromId(id: String): SpellType = entries.firstOrNull { it.id == id } ?: ASTRAL_NOVA
    }
}

enum class PetType(
    val id: String,
    val displayName: String,
    val description: String,
    val fireRate: Float,
    val damage: Float,
    val colorInt: Int,
    val extraLightRadius: Float,
    val unlockCoinCost: Int,
    val unlockCrystalCost: Int,
) {
    NONE("none", "No Companion", "Travel the dark alone", 99f, 0f, Color.GRAY, 0f, 0, 0),
    LUMEN_WISP(
        id = "lumen_wisp",
        displayName = "Lumen Wisp",
        description = "Glowing helper orb that widens your light & zaps foes",
        fireRate = 1.6f,
        damage = 14f,
        colorInt = Color.rgb(255, 224, 118),
        extraLightRadius = 56f,
        unlockCoinCost = 80,
        unlockCrystalCost = 6,
    ),
    MECH_DRONE(
        id = "mech_drone",
        displayName = "Helix Mech Drone",
        description = "Autonomous sci-fi turret firing laser darts",
        fireRate = 0.85f,
        damage = 18f,
        colorInt = Color.rgb(71, 228, 255),
        extraLightRadius = 32f,
        unlockCoinCost = 140,
        unlockCrystalCost = 14,
    ),
    SHADOW_WOLF(
        id = "shadow_wolf",
        displayName = "Astral Wolf",
        description = "Loyal phantom hound that bites approaching threats",
        fireRate = 1.1f,
        damage = 28f,
        colorInt = Color.rgb(184, 124, 255),
        extraLightRadius = 24f,
        unlockCoinCost = 190,
        unlockCrystalCost = 18,
    ),
    EMBER_PHOENIX(
        id = "ember_phoenix",
        displayName = "Ember Phoenix",
        description = "Mythic spirit bird hurling blazing fireballs",
        fireRate = 1.25f,
        damage = 34f,
        colorInt = Color.rgb(255, 112, 48),
        extraLightRadius = 72f,
        unlockCoinCost = 260,
        unlockCrystalCost = 26,
    );

    companion object {
        fun fromId(id: String): PetType = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class EnemySoundKind {
    ALIEN,
    ZOMBIE,
    VAMPIRE,
    REAPER,
    DEMON,
    MONSTER,
    WRAITH,
    MIMIC,
}

enum class EnemyType(
    val displayName: String,
    val baseHp: Float,
    val baseSpeed: Float,
    val damage: Float,
    val radius: Float,
    val coinDrop: Int,
    val crystalDrop: Int,
    val detectionRange: Float,
    val eyeColor: Int,
    val bodyColor: Int,
    val accentColor: Int,
    val soundKind: EnemySoundKind,
    val isRanged: Boolean = false,
    val isUndeadOrVamp: Boolean = false,
    val attackCooldownSec: Float = 1.25f,
    val isBoss: Boolean = false,
) {
    VOIDLING_SCOUT(
        displayName = "Voidling Scout",
        baseHp = 50f,
        baseSpeed = 114f,
        damage = 10f,
        radius = 18f,
        coinDrop = 16,
        crystalDrop = 2,
        detectionRange = 300f,
        eyeColor = Color.rgb(142, 255, 112),
        bodyColor = Color.rgb(34, 48, 38),
        accentColor = Color.rgb(122, 232, 92),
        soundKind = EnemySoundKind.ALIEN,
    ),
    ALIEN_DRONE(
        displayName = "Xenon Drone",
        baseHp = 68f,
        baseSpeed = 98f,
        damage = 13f,
        radius = 20f,
        coinDrop = 26,
        crystalDrop = 5,
        detectionRange = 390f,
        eyeColor = Color.rgb(71, 240, 255),
        bodyColor = Color.rgb(36, 52, 68),
        accentColor = Color.rgb(92, 230, 255),
        soundKind = EnemySoundKind.ALIEN,
        isRanged = true,
        attackCooldownSec = 2.0f,
    ),
    LAB_MUTANT(
        displayName = "Lab Mutant",
        baseHp = 110f,
        baseSpeed = 92f,
        damage = 18f,
        radius = 24f,
        coinDrop = 34,
        crystalDrop = 6,
        detectionRange = 310f,
        eyeColor = Color.rgb(138, 255, 86),
        bodyColor = Color.rgb(54, 68, 52),
        accentColor = Color.rgb(112, 245, 98),
        soundKind = EnemySoundKind.MONSTER,
        attackCooldownSec = 1.4f,
    ),
    ZOMBIE(
        displayName = "Crypt Zombie",
        baseHp = 62f,
        baseSpeed = 76f,
        damage = 14f,
        radius = 19f,
        coinDrop = 20,
        crystalDrop = 3,
        detectionRange = 320f,
        eyeColor = Color.rgb(198, 255, 112),
        bodyColor = Color.rgb(56, 72, 54),
        accentColor = Color.rgb(118, 148, 92),
        soundKind = EnemySoundKind.ZOMBIE,
        isUndeadOrVamp = true,
        attackCooldownSec = 1.35f,
    ),
    VAMPIRE(
        displayName = "Vampire Noble",
        baseHp = 104f,
        baseSpeed = 132f,
        damage = 17f,
        radius = 21f,
        coinDrop = 44,
        crystalDrop = 8,
        detectionRange = 380f,
        eyeColor = Color.rgb(255, 56, 86),
        bodyColor = Color.rgb(42, 16, 28),
        accentColor = Color.rgb(220, 44, 72),
        soundKind = EnemySoundKind.VAMPIRE,
        isUndeadOrVamp = true,
        attackCooldownSec = 1.15f,
    ),
    SOUL_REAPER(
        displayName = "Soul Reaper",
        baseHp = 136f,
        baseSpeed = 96f,
        damage = 22f,
        radius = 25f,
        coinDrop = 58,
        crystalDrop = 11,
        detectionRange = 410f,
        eyeColor = Color.rgb(112, 238, 255),
        bodyColor = Color.rgb(16, 18, 28),
        accentColor = Color.rgb(122, 198, 255),
        soundKind = EnemySoundKind.REAPER,
        isUndeadOrVamp = true,
        isRanged = true,
        attackCooldownSec = 2.2f,
    ),
    DEMON(
        displayName = "Inferno Demon",
        baseHp = 148f,
        baseSpeed = 92f,
        damage = 23f,
        radius = 26f,
        coinDrop = 62,
        crystalDrop = 12,
        detectionRange = 400f,
        eyeColor = Color.rgb(255, 198, 52),
        bodyColor = Color.rgb(68, 20, 18),
        accentColor = Color.rgb(255, 98, 44),
        soundKind = EnemySoundKind.DEMON,
        isRanged = true,
        attackCooldownSec = 2.1f,
    ),
    MONSTER(
        displayName = "Stone Golem",
        baseHp = 175f,
        baseSpeed = 68f,
        damage = 25f,
        radius = 28f,
        coinDrop = 54,
        crystalDrop = 10,
        detectionRange = 290f,
        eyeColor = Color.rgb(255, 178, 72),
        bodyColor = Color.rgb(58, 56, 66),
        accentColor = Color.rgb(92, 198, 255),
        soundKind = EnemySoundKind.MONSTER,
        attackCooldownSec = 1.65f,
    ),
    SHADOW_STALKER(
        displayName = "Shadow Stalker",
        baseHp = 72f,
        baseSpeed = 128f,
        damage = 16f,
        radius = 20f,
        coinDrop = 26,
        crystalDrop = 4,
        detectionRange = 360f,
        eyeColor = Color.rgb(255, 76, 98),
        bodyColor = Color.rgb(18, 12, 24),
        accentColor = Color.rgb(190, 48, 72),
        soundKind = EnemySoundKind.VAMPIRE,
    ),
    UMBRAL_MIMIC(
        displayName = "Mimic Loot Box",
        baseHp = 92f,
        baseSpeed = 102f,
        damage = 18f,
        radius = 22f,
        coinDrop = 55,
        crystalDrop = 9,
        detectionRange = 190f,
        eyeColor = Color.rgb(255, 208, 78),
        bodyColor = Color.rgb(78, 48, 30),
        accentColor = Color.rgb(218, 92, 118),
        soundKind = EnemySoundKind.MIMIC,
    ),
    LAMP_WRAITH(
        displayName = "Lamp Wraith",
        baseHp = 78f,
        baseSpeed = 90f,
        damage = 14f,
        radius = 21f,
        coinDrop = 34,
        crystalDrop = 7,
        detectionRange = 380f,
        eyeColor = Color.rgb(192, 132, 255),
        bodyColor = Color.rgb(34, 22, 58),
        accentColor = Color.rgb(154, 102, 255),
        soundKind = EnemySoundKind.WRAITH,
        isUndeadOrVamp = true,
    ),
    OBSIDIAN_SENTINEL(
        displayName = "Obsidian Sentinel",
        baseHp = 180f,
        baseSpeed = 74f,
        damage = 22f,
        radius = 28f,
        coinDrop = 70,
        crystalDrop = 15,
        detectionRange = 320f,
        eyeColor = Color.rgb(255, 198, 74),
        bodyColor = Color.rgb(48, 42, 46),
        accentColor = Color.rgb(255, 146, 56),
        soundKind = EnemySoundKind.MONSTER,
    ),
    VOIDBOUND_ARCHON(
        displayName = "Voidbound Archon",
        baseHp = 480f,
        baseSpeed = 88f,
        damage = 26f,
        radius = 38f,
        coinDrop = 280,
        crystalDrop = 52,
        detectionRange = 490f,
        eyeColor = Color.rgb(255, 64, 96),
        bodyColor = Color.rgb(38, 12, 22),
        accentColor = Color.rgb(255, 108, 68),
        soundKind = EnemySoundKind.DEMON,
        isRanged = true,
        attackCooldownSec = 1.65f,
        isBoss = true,
    ),
    VAMPIRE_LORD(
        displayName = "Lord Carmilla",
        baseHp = 340f,
        baseSpeed = 122f,
        damage = 22f,
        radius = 32f,
        coinDrop = 210,
        crystalDrop = 34,
        detectionRange = 460f,
        eyeColor = Color.rgb(255, 42, 78),
        bodyColor = Color.rgb(46, 10, 22),
        accentColor = Color.rgb(255, 68, 108),
        soundKind = EnemySoundKind.VAMPIRE,
        isRanged = true,
        isUndeadOrVamp = true,
        attackCooldownSec = 1.55f,
        isBoss = true,
    ),
    LAB_OVERMIND(
        displayName = "Helix Overmind",
        baseHp = 360f,
        baseSpeed = 78f,
        damage = 21f,
        radius = 34f,
        coinDrop = 220,
        crystalDrop = 38,
        detectionRange = 480f,
        eyeColor = Color.rgb(92, 255, 198),
        bodyColor = Color.rgb(24, 52, 62),
        accentColor = Color.rgb(71, 240, 212),
        soundKind = EnemySoundKind.ALIEN,
        isRanged = true,
        attackCooldownSec = 1.50f,
        isBoss = true,
    ),
}

enum class TreasureRarity(val label: String, val colorInt: Int) {
    COMMON("Common", Color.rgb(182, 194, 214)),
    RARE("Rare", Color.rgb(71, 197, 245)),
    EPIC("Epic", Color.rgb(184, 123, 255)),
    MYTHIC("Mythic", Color.rgb(255, 200, 87)),
}

enum class TreasureKind {
    COINS,
    CRYSTAL,
    RELIC,
    KEY_SIGIL,
    STAR_SHARD,
    MEDKIT,
    LOST_TECH,
    ANCIENT_WEAPON,
    LOOT_BOX,
    POTION_SPEED,
    POTION_OIL,
    WEAPON_DROP,
    PET_EGG,
    MAGIC_SCROLL,
}

enum class LootBoxStyle {
    WOODEN_CRATE,
    TECH_POD,
    GOLD_CHEST,
    CURSED_COFFIN,
}

data class TreasureDef(
    val id: String,
    val name: String,
    val description: String,
    val kind: TreasureKind,
    val rarity: TreasureRarity,
    val x: Float,
    val y: Float,
    val coinValue: Int = 0,
    val crystalValue: Int = 0,
    val planetId: PlanetId = PlanetId.FOREST,
    val isMimicTrap: Boolean = false,
    val boxStyle: LootBoxStyle = LootBoxStyle.GOLD_CHEST,
    val weaponUnlockId: String? = null,
    val petUnlockId: String? = null,
    val spellUnlockId: String? = null,
)

data class DoorDef(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val targetAreaId: String,
    val targetSpawnX: Float,
    val targetSpawnY: Float,
    val isLocked: Boolean = false,
    val isExit: Boolean = false,
)

data class PortalDef(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val defaultTargetPlanet: PlanetId,
    val shardsRequired: Int = 1,
    val isFinalAscension: Boolean = false,
)

data class ShrineDef(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
)

data class MerchantDef(
    val id: String,
    val name: String,
    val x: Float,
    val y: Float,
)

enum class QuestKind {
    DEFEAT_ENEMIES,
    COLLECT_RELICS,
    SLAY_BOSS,
}

data class SectorQuest(
    val id: String,
    val title: String,
    val kind: QuestKind,
    val target: Int,
    var progress: Int = 0,
    var completed: Boolean = false,
    val rewardCoins: Int = 60,
    val rewardCrystals: Int = 10,
)

data class LightSourceDef(
    val x: Float,
    val y: Float,
    val radius: Float,
    val colorInt: Int,
    val intensity: Float = 0.85f,
    val flickerSpeed: Float = 2.5f,
    val flickerAmount: Float = 0.08f,
    val castsShadows: Boolean = false,
    val kind: LightKind = LightKind.BRAZIER,
)

enum class LightKind {
    BRAZIER,
    CRYSTAL,
    SKYLIGHT,
    EMERGENCY_STRIP,
    BEACON,
    ALTAR,
}

enum class PropKind {
    ALIEN_FERN,
    RUIN_CRATE,
    BONE_PILE,
    CRYSTAL_CLUSTER,
    DEAD_TREE,
    CARVED_OBELISK,
    TERMINAL_CONSOLE,
    BRAZIER_STAND,
    RUBBLE,
    FLOOR_SKELETON,
    BANNER_POLE,
    CRYO_POD,
    SERVER_RACK,
    IRON_CAGE,
    SARCOPHAGUS,
    MUSHROOM_RING,
    GRAVESTONE,
    ALIEN_EGG,
    SOLAR_PANEL,
    LAVA_VENT,
    BLOOD_FOUNTAIN,
}

data class PropDef(
    val x: Float,
    val y: Float,
    val kind: PropKind,
    val scale: Float = 1f,
    val seed: Int = 0,
)

data class EnemySpawnDef(
    val id: String,
    val type: EnemyType,
    val x: Float,
    val y: Float,
    val isBossOrUnique: Boolean = false,
    val boxStyle: LootBoxStyle = LootBoxStyle.GOLD_CHEST,
)

data class EnemyEntity(
    val id: String,
    val type: EnemyType,
    var x: Float,
    var y: Float,
    val homeX: Float,
    val homeY: Float,
    var hp: Float,
    val maxHp: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facingAngle: Float = 0f,
    var state: EnemyState = EnemyState.IDLE,
    var animTime: Float = 0f,
    var hitFlash: Float = 0f,
    var attackCooldown: Float = 0f,
    var stunTimer: Float = 0f,
    var slowTimer: Float = 0f,
    var revealed: Boolean = false,
    var isBossOrUnique: Boolean = false,
    var lastSoundTimer: Float = 0f,
    var patrolAngle: Float = 0f,
    var dead: Boolean = false,
    var fadeAlpha: Float = 1f,
    var lightExposure: Float = 0f,
    var boxStyle: LootBoxStyle = LootBoxStyle.GOLD_CHEST,
    var grabActive: Boolean = false,
    var grabTimer: Float = 0f,
    var bossPhase: Int = 1,
    var bossTelegraphTimer: Float = 0f,
    var bossTelegraphX: Float = 0f,
    var bossTelegraphY: Float = 0f,
    var bossTelegraphRadius: Float = 110f,
    var bossPendingAttack: Int = 0, // 0=none, 1=slam, 2=volley, 3=dash
)

enum class EnemyState {
    IDLE,
    DISGUISED,
    STALK,
    CHASE,
    FLEE_LIGHT,
    ATTACK_WINDUP,
    STUNNED,
    GRABBING,
}

data class Projectile(
    var active: Boolean = false,
    var fromPlayer: Boolean = true,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var damage: Float = 10f,
    var life: Float = 0f,
    var maxLife: Float = 1f,
    var radius: Float = 6f,
    var color: Int = Color.CYAN,
    var slowsTarget: Boolean = false,
    var bonusVsUndead: Boolean = false,
    var hitIds: Int = 0,
)

data class WallSegment(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
)

data class WorldArea(
    val id: String,
    val name: String,
    val subtitle: String,
    val planetId: PlanetId,
    val sectorIndex: Int = 1,
    val isRoom: Boolean,
    val width: Int,
    val height: Int,
    val tileSize: Float,
    val tiles: IntArray,
    val spawnX: Float,
    val spawnY: Float,
    val ambientDarknessColor: Int,
    val ambientIntensity: Float, // 0 = bright room, 1 = pitch black
    val lights: List<LightSourceDef>,
    val props: List<PropDef>,
    val doors: List<DoorDef>,
    val portals: List<PortalDef>,
    val treasures: List<TreasureDef>,
    val enemySpawns: List<EnemySpawnDef>,
    val shrines: List<ShrineDef> = emptyList(),
    val merchants: List<MerchantDef> = emptyList(),
    val segments: List<WallSegment> = emptyList(),
    val totalWalkableTiles: Int = 1,
    val hazard: LevelHazard = LevelHazard.NONE,
    val hazardParam: Float = 0f, // seconds for countdown, px/sec for rising lava, etc.
)

data class LampUpgrades(
    val radiusLevel: Int = 1,
    val brightnessLevel: Int = 1,
    val stabilityLevel: Int = 1,
    val creatureSenseLevel: Int = 0,
    val treasureSenseLevel: Int = 0,
    val weaponLevel: Int = 1,
) {
    val maxLevel: Int = 5

    fun radiusMultiplier(): Float = 1f + (radiusLevel - 1) * 0.22f
    fun baseRadiusPx(): Float = 275f * radiusMultiplier()
    fun brightnessAlpha(): Float = 0.80f + (brightnessLevel - 1) * 0.055f
    fun stabilityFlickerFactor(): Float = (1f - (stabilityLevel - 1) * 0.2f).coerceAtLeast(0.18f)
    fun creatureDetectRange(): Float = if (creatureSenseLevel <= 0) 0f else 280f + creatureSenseLevel * 120f
    fun treasureDetectRange(): Float = if (treasureSenseLevel <= 0) 0f else 260f + treasureSenseLevel * 130f
    fun weaponDamageBonus(): Float = (weaponLevel - 1) * 12f
    fun strikeDamage(): Float = 28f + weaponDamageBonus()

    fun coinCostFor(currentLevel: Int): Int = when (currentLevel) {
        0 -> 30
        1 -> 45
        2 -> 80
        3 -> 130
        4 -> 200
        else -> 999
    }

    fun crystalCostFor(currentLevel: Int): Int = when (currentLevel) {
        0 -> 4
        1 -> 6
        2 -> 12
        3 -> 20
        4 -> 32
        else -> 999
    }
}

sealed interface InteractTarget {
    val label: String
    val subLabel: String

    data class Door(val door: DoorDef, val locked: Boolean) : InteractTarget {
        override val label: String = if (locked) "UNLOCK ${door.label}" else if (door.isExit) "EXIT" else "ENTER"
        override val subLabel: String = if (locked) "Requires Key Sigil" else door.label
    }

    data class Portal(val portal: PortalDef, val activated: Boolean, val canActivate: Boolean) : InteractTarget {
        override val label: String = when {
            portal.isFinalAscension && activated -> "ASCEND"
            activated -> "WORLD MAP"
            canActivate -> "ACTIVATE"
            else -> "DORMANT"
        }
        override val subLabel: String = when {
            activated -> portal.label
            canActivate -> "Use Star-Shard to ignite"
            else -> "Needs ${portal.shardsRequired} Star-Shard(s)"
        }
    }

    data class Shrine(val shrine: ShrineDef) : InteractTarget {
        override val label: String = "LAMP SHRINE"
        override val subLabel: String = "Restore & Upgrade"
    }

    data class Merchant(val merchant: MerchantDef) : InteractTarget {
        override val label: String = merchant.name.uppercase()
        override val subLabel: String = "Trade & Craft Gear"
    }
}

data class TreasureToast(
    val name: String,
    val subtitle: String,
    val rarity: TreasureRarity,
    val id: Long = System.nanoTime(),
)

data class Particle(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 1f,
    var size: Float = 2f,
    var color: Int = Color.WHITE,
    var isEmissive: Boolean = false,
)

data class FloatingText(
    var active: Boolean = false,
    var text: String = "",
    var x: Float = 0f,
    var y: Float = 0f,
    var vy: Float = -42f,
    var life: Float = 0f,
    var maxLife: Float = 0.85f,
    var color: Int = Color.WHITE,
    var scale: Float = 1f,
)

data class CollectedRelicInfo(
    val id: String,
    val name: String,
    val description: String,
    val rarity: TreasureRarity,
    val kind: TreasureKind,
    val planetName: String,
)

data class GameSettings(
    val ambienceEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val leftHandedControls: Boolean = false,
    val highPrecisionLighting: Boolean = true,
    val joystickSensitivity: Float = 1.0f, // 0.75..1.35
    val musicVolume: Float = 1.0f,         // 0..1
    val sfxVolume: Float = 1.0f,           // 0..1
    val performanceMode: Boolean = false,  // Lower particles & ray count for budget phones
)

data class SaveSummary(
    val exists: Boolean = false,
    val planetName: String = "",
    val areaName: String = "",
    val explorationPercent: Int = 0,
    val treasuresFound: Int = 0,
    val totalTreasures: Int = 0,
    val starShards: Int = 0,
    val coins: Int = 0,
    val updatedAt: Long = 0L,
)

data class SaveData(
    val planetId: PlanetId = PlanetId.FOREST,
    val areaId: String = PlanetId.FOREST.id,
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val lampCharge: Float = 100f,
    val coins: Int = 40,
    val crystals: Int = 6,
    val keys: Int = 0,
    val starShards: Int = 0,
    val medkits: Int = 2,
    val speedPotions: Int = 1,
    val oilPotions: Int = 1,
    val equippedWeapon: WeaponType = WeaponType.LANTERN_BLADE,
    val unlockedWeapons: Set<String> = setOf(WeaponType.LANTERN_BLADE.id),
    val equippedSpell: SpellType = SpellType.ASTRAL_NOVA,
    val unlockedSpells: Set<String> = setOf(SpellType.ASTRAL_NOVA.id),
    val equippedPet: PetType = PetType.LUMEN_WISP,
    val unlockedPets: Set<String> = setOf(PetType.NONE.id, PetType.LUMEN_WISP.id),
    val collectedTreasureIds: Set<String> = emptySet(),
    val openedDoorIds: Set<String> = emptySet(),
    val unlockedPortalIds: Set<String> = emptySet(),
    val defeatedUniqueIds: Set<String> = emptySet(),
    val discoveredPlanetIds: Set<String> = setOf(
        PlanetId.FOREST.id,
        PlanetId.UNDERGROUND.id,
        PlanetId.DUNGEON.id,
    ),
    val exploredBitsets: Map<String, ByteArray> = emptyMap(),
    val upgrades: LampUpgrades = LampUpgrades(),
    val playTimeSeconds: Long = 0L,
    val victoryAchieved: Boolean = false,
)

data class HudSnapshot(
    val planetId: PlanetId = PlanetId.FOREST,
    val planetName: String = PlanetId.FOREST.displayName,
    val areaId: String = PlanetId.FOREST.id,
    val areaName: String = PlanetId.FOREST.displayName,
    val areaSubtitle: String = PlanetId.FOREST.subtitle,
    val isInRoom: Boolean = false,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val stamina: Float = 100f,
    val lampCharge: Float = 100f,
    val lampStability: Float = 1f,
    val lampInterference: Boolean = false,
    val coins: Int = 40,
    val crystals: Int = 6,
    val keys: Int = 0,
    val starShards: Int = 0,
    val medkits: Int = 2,
    val speedPotions: Int = 1,
    val oilPotions: Int = 1,
    val speedBoostActive: Boolean = false,
    val oilBoostActive: Boolean = false,
    val equippedWeapon: WeaponType = WeaponType.LANTERN_BLADE,
    val unlockedWeapons: Set<String> = setOf(WeaponType.LANTERN_BLADE.id),
    val equippedSpell: SpellType = SpellType.ASTRAL_NOVA,
    val unlockedSpells: Set<String> = setOf(SpellType.ASTRAL_NOVA.id),
    val equippedPet: PetType = PetType.LUMEN_WISP,
    val unlockedPets: Set<String> = setOf(PetType.NONE.id, PetType.LUMEN_WISP.id),
    val explorationPercent: Int = 0,
    val treasuresFound: Int = 0,
    val totalTreasures: Int = 1,
    val flareCooldownFrac: Float = 0f,
    val strikeCooldownFrac: Float = 0f,
    val spellCooldownFrac: Float = 0f,
    val interactTarget: InteractTarget? = null,
    val toast: TreasureToast? = null,
    val upgrades: LampUpgrades = LampUpgrades(),
    val collectedRelics: List<CollectedRelicInfo> = emptyList(),
    val unlockedPlanetIds: Set<String> = setOf(PlanetId.FOREST.id, PlanetId.UNDERGROUND.id, PlanetId.DUNGEON.id),
    val nearbyEnemyWarning: Boolean = false,
    val isGrabbedByMimic: Boolean = false,
    val isDead: Boolean = false,
    val isVictory: Boolean = false,
    val deathReason: String = "Your lamp faded into the abyss.",
    val activeBossName: String? = null,
    val activeBossHpFrac: Float = 0f,
    val activeBossPhase: Int = 1,
    val bossBannerTitle: String? = null,
    val bossBannerSubtitle: String? = null,
    val questTitle: String? = null,
    val questProgressText: String? = null,
    val questCompleted: Boolean = false,
    val activeHazard: LevelHazard = LevelHazard.NONE,
    val hazardTimeRemainingSec: Float = 0f,
    val hazardProgressFrac: Float = 0f,
    val playTimeSeconds: Long = 0L,
    val portalPickerOpen: Boolean = false,
    val upgradeHintAvailable: Boolean = false,
)

enum class AppScreen {
    MENU,
    WORLD_MAP,
    PLAYING,
}

package com.example.game.model

import android.graphics.Color

enum class PlanetId(
    val id: String,
    val displayName: String,
    val subtitle: String,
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
) {
    FORGOTTEN_FRONTIER(
        id = "forgotten_frontier",
        displayName = "Forgotten Frontier",
        subtitle = "Dark Alien Wilderness",
        order = 0,
        ambientDarknessColor = Color.rgb(6, 10, 22),
        lampColorCore = Color.rgb(255, 240, 198),
        lampColorMid = Color.rgb(245, 174, 72),
        groundBaseColor = Color.rgb(28, 38, 44),
        groundAltColor = Color.rgb(36, 48, 52),
        wallTopColor = Color.rgb(52, 64, 70),
        wallFaceColor = Color.rgb(24, 32, 38),
        accentGlowColor = Color.rgb(86, 214, 158),
        particleColor = Color.rgb(120, 235, 185),
        fogTintColor = Color.argb(40, 20, 48, 58),
        requiredShardsToUnlock = 0,
    ),
    HOLLOW_DEPTHS(
        id = "hollow_depths",
        displayName = "Hollow Depths",
        subtitle = "Subterranean Caverns",
        order = 1,
        ambientDarknessColor = Color.rgb(4, 9, 20),
        lampColorCore = Color.rgb(230, 248, 255),
        lampColorMid = Color.rgb(180, 196, 220),
        groundBaseColor = Color.rgb(26, 30, 42),
        groundAltColor = Color.rgb(34, 40, 56),
        wallTopColor = Color.rgb(48, 56, 76),
        wallFaceColor = Color.rgb(20, 24, 36),
        accentGlowColor = Color.rgb(71, 197, 245),
        particleColor = Color.rgb(110, 215, 255),
        fogTintColor = Color.argb(45, 12, 30, 55),
        requiredShardsToUnlock = 1,
    ),
    LOST_CIVILIZATION(
        id = "lost_civilization",
        displayName = "Lost Civilization",
        subtitle = "Ancient Sanctuary",
        order = 2,
        ambientDarknessColor = Color.rgb(16, 12, 8),
        lampColorCore = Color.rgb(255, 238, 190),
        lampColorMid = Color.rgb(242, 180, 74),
        groundBaseColor = Color.rgb(54, 44, 34),
        groundAltColor = Color.rgb(66, 54, 40),
        wallTopColor = Color.rgb(88, 72, 52),
        wallFaceColor = Color.rgb(44, 34, 24),
        accentGlowColor = Color.rgb(255, 200, 87),
        particleColor = Color.rgb(255, 216, 120),
        fogTintColor = Color.argb(40, 54, 38, 16),
        requiredShardsToUnlock = 2,
    ),
    DEMONIC_REALM(
        id = "demonic_realm",
        displayName = "Demonic Realm",
        subtitle = "Obsidian Citadel",
        order = 3,
        ambientDarknessColor = Color.rgb(20, 5, 10),
        lampColorCore = Color.rgb(255, 224, 196),
        lampColorMid = Color.rgb(235, 128, 76),
        groundBaseColor = Color.rgb(40, 24, 28),
        groundAltColor = Color.rgb(52, 28, 32),
        wallTopColor = Color.rgb(68, 36, 42),
        wallFaceColor = Color.rgb(28, 14, 18),
        accentGlowColor = Color.rgb(224, 76, 94),
        particleColor = Color.rgb(255, 118, 72),
        fogTintColor = Color.argb(45, 62, 14, 22),
        requiredShardsToUnlock = 3,
    );

    companion object {
        fun fromId(id: String): PlanetId = entries.firstOrNull { it.id == id } ?: FORGOTTEN_FRONTIER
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

    fun isSolid(tile: Int): Boolean =
        tile == VOID || tile == WALL || tile == PILLAR || tile == WATER_OR_FISSURE

    fun blocksLight(tile: Int): Boolean =
        tile == WALL || tile == PILLAR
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
) {
    VOIDLING_SCOUT(
        displayName = "Voidling Scout",
        baseHp = 48f,
        baseSpeed = 108f,
        damage = 11f,
        radius = 18f,
        coinDrop = 16,
        crystalDrop = 2,
        detectionRange = 280f,
        eyeColor = Color.rgb(112, 255, 192),
        bodyColor = Color.rgb(28, 48, 52),
        accentColor = Color.rgb(86, 214, 158),
    ),
    SHADOW_STALKER(
        displayName = "Shadow Stalker",
        baseHp = 65f,
        baseSpeed = 126f,
        damage = 16f,
        radius = 20f,
        coinDrop = 24,
        crystalDrop = 4,
        detectionRange = 360f,
        eyeColor = Color.rgb(255, 76, 98),
        bodyColor = Color.rgb(18, 12, 24),
        accentColor = Color.rgb(190, 48, 72),
    ),
    UMBRAL_MIMIC(
        displayName = "Umbral Mimic",
        baseHp = 78f,
        baseSpeed = 95f,
        damage = 18f,
        radius = 21f,
        coinDrop = 35,
        crystalDrop = 6,
        detectionRange = 175f,
        eyeColor = Color.rgb(255, 210, 88),
        bodyColor = Color.rgb(66, 48, 36),
        accentColor = Color.rgb(176, 116, 255),
    ),
    LAMP_WRAITH(
        displayName = "Lamp Wraith",
        baseHp = 72f,
        baseSpeed = 88f,
        damage = 13f,
        radius = 21f,
        coinDrop = 32,
        crystalDrop = 7,
        detectionRange = 380f,
        eyeColor = Color.rgb(184, 124, 255),
        bodyColor = Color.rgb(34, 22, 58),
        accentColor = Color.rgb(154, 102, 255),
    ),
    OBSIDIAN_SENTINEL(
        displayName = "Obsidian Sentinel",
        baseHp = 160f,
        baseSpeed = 72f,
        damage = 22f,
        radius = 28f,
        coinDrop = 65,
        crystalDrop = 14,
        detectionRange = 300f,
        eyeColor = Color.rgb(255, 198, 74),
        bodyColor = Color.rgb(48, 42, 46),
        accentColor = Color.rgb(255, 146, 56),
    ),
    VOIDBOUND_ARCHON(
        displayName = "Voidbound Archon",
        baseHp = 340f,
        baseSpeed = 82f,
        damage = 26f,
        radius = 38f,
        coinDrop = 200,
        crystalDrop = 40,
        detectionRange = 460f,
        eyeColor = Color.rgb(255, 64, 96),
        bodyColor = Color.rgb(38, 12, 22),
        accentColor = Color.rgb(255, 108, 68),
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
    val planetId: PlanetId = PlanetId.FORGOTTEN_FRONTIER,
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
    var revealed: Boolean = false,
    var isBossOrUnique: Boolean = false,
    var lastSoundTimer: Float = 0f,
    var patrolAngle: Float = 0f,
    var dead: Boolean = false,
    var fadeAlpha: Float = 1f,
    var lightExposure: Float = 0f,
)

enum class EnemyState {
    IDLE,
    DISGUISED,
    STALK,
    CHASE,
    FLEE_LIGHT,
    ATTACK_WINDUP,
    STUNNED,
}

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
    val segments: List<WallSegment> = emptyList(),
    val totalWalkableTiles: Int = 1,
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
    fun baseRadiusPx(): Float = 270f * radiusMultiplier()
    fun brightnessAlpha(): Float = 0.78f + (brightnessLevel - 1) * 0.055f
    fun stabilityFlickerFactor(): Float = (1f - (stabilityLevel - 1) * 0.2f).coerceAtLeast(0.18f)
    fun creatureDetectRange(): Float = if (creatureSenseLevel <= 0) 0f else 280f + creatureSenseLevel * 120f
    fun treasureDetectRange(): Float = if (treasureSenseLevel <= 0) 0f else 240f + treasureSenseLevel * 130f
    fun strikeDamage(): Float = 24f + (weaponLevel - 1) * 14f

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
            activated -> "PORTAL"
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
        override val subLabel: String = "Upgrade & Restore"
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
    val planetId: PlanetId = PlanetId.FORGOTTEN_FRONTIER,
    val areaId: String = PlanetId.FORGOTTEN_FRONTIER.id,
    val playerX: Float = 0f,
    val playerY: Float = 0f,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val lampCharge: Float = 100f,
    val coins: Int = 25,
    val crystals: Int = 4,
    val keys: Int = 0,
    val starShards: Int = 0,
    val medkits: Int = 1,
    val collectedTreasureIds: Set<String> = emptySet(),
    val openedDoorIds: Set<String> = emptySet(),
    val unlockedPortalIds: Set<String> = emptySet(),
    val defeatedUniqueIds: Set<String> = emptySet(),
    val discoveredPlanetIds: Set<String> = setOf(PlanetId.FORGOTTEN_FRONTIER.id),
    val exploredBitsets: Map<String, ByteArray> = emptyMap(),
    val upgrades: LampUpgrades = LampUpgrades(),
    val playTimeSeconds: Long = 0L,
    val victoryAchieved: Boolean = false,
)

data class HudSnapshot(
    val planetId: PlanetId = PlanetId.FORGOTTEN_FRONTIER,
    val planetName: String = PlanetId.FORGOTTEN_FRONTIER.displayName,
    val areaName: String = PlanetId.FORGOTTEN_FRONTIER.displayName,
    val areaSubtitle: String = PlanetId.FORGOTTEN_FRONTIER.subtitle,
    val isInRoom: Boolean = false,
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val stamina: Float = 100f,
    val lampCharge: Float = 100f,
    val lampStability: Float = 1f,
    val lampInterference: Boolean = false,
    val coins: Int = 25,
    val crystals: Int = 4,
    val keys: Int = 0,
    val starShards: Int = 0,
    val medkits: Int = 1,
    val explorationPercent: Int = 0,
    val treasuresFound: Int = 0,
    val totalTreasures: Int = 1,
    val flareCooldownFrac: Float = 0f,
    val strikeCooldownFrac: Float = 0f,
    val interactTarget: InteractTarget? = null,
    val toast: TreasureToast? = null,
    val upgrades: LampUpgrades = LampUpgrades(),
    val collectedRelics: List<CollectedRelicInfo> = emptyList(),
    val unlockedPlanetIds: Set<String> = setOf(PlanetId.FORGOTTEN_FRONTIER.id),
    val nearbyEnemyWarning: Boolean = false,
    val isDead: Boolean = false,
    val isVictory: Boolean = false,
    val activeBossName: String? = null,
    val activeBossHpFrac: Float = 0f,
    val playTimeSeconds: Long = 0L,
    val portalPickerOpen: Boolean = false,
    val upgradeHintAvailable: Boolean = false,
)

enum class AppScreen {
    MENU,
    PLAYING,
}

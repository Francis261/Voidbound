package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "save_state")
data class SaveStateEntity(
    @PrimaryKey val id: Int = 1,
    val planetId: String,
    val areaId: String,
    val playerX: Float,
    val playerY: Float,
    val hp: Float,
    val maxHp: Float,
    val lampCharge: Float,
    val coins: Int,
    val crystals: Int,
    val keys: Int,
    val starShards: Int,
    val medkits: Int,
    val speedPotions: Int = 1,
    val oilPotions: Int = 1,
    val equippedWeapon: String = "lantern_blade",
    val unlockedWeapons: String = "lantern_blade",
    val equippedSpell: String = "astral_nova",
    val unlockedSpells: String = "astral_nova",
    val equippedPet: String = "lumen_wisp",
    val unlockedPets: String = "none|lumen_wisp",
    val collectedTreasureIds: String,
    val openedDoorIds: String,
    val unlockedPortalIds: String,
    val defeatedUniqueIds: String,
    val discoveredPlanetIds: String,
    val exploredBitsetsEncoded: String,
    val radiusLevel: Int,
    val brightnessLevel: Int,
    val stabilityLevel: Int,
    val creatureSenseLevel: Int,
    val treasureSenseLevel: Int,
    val weaponLevel: Int,
    val playTimeSeconds: Long,
    val victoryAchieved: Boolean,
    val updatedAt: Long,
)

@Entity(tableName = "game_settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val ambienceEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val leftHandedControls: Boolean = false,
    val highPrecisionLighting: Boolean = true,
    val joystickSensitivity: Float = 1.0f,
    val musicVolume: Float = 1.0f,
    val sfxVolume: Float = 1.0f,
    val performanceMode: Boolean = false,
)

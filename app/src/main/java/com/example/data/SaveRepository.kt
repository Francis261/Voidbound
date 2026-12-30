package com.example.data

import android.util.Base64
import com.example.game.model.GameSettings
import com.example.game.model.LampUpgrades
import com.example.game.model.PlanetId
import com.example.game.model.SaveData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SaveRepository(private val dao: SaveDao) {

    val saveStateFlow: Flow<SaveData?> = dao.observeSaveState().map { it?.toDomain() }

    val settingsFlow: Flow<GameSettings> = dao.observeSettings().map { entity ->
        if (entity == null) {
            GameSettings()
        } else {
            GameSettings(
                ambienceEnabled = entity.ambienceEnabled,
                sfxEnabled = entity.sfxEnabled,
                hapticsEnabled = entity.hapticsEnabled,
                leftHandedControls = entity.leftHandedControls,
                highPrecisionLighting = entity.highPrecisionLighting,
            )
        }
    }

    suspend fun loadSave(): SaveData? = dao.getSaveState()?.toDomain()

    suspend fun saveGame(data: SaveData) {
        dao.upsertSaveState(data.toEntity())
    }

    suspend fun clearSave() {
        dao.clearSaveState()
    }

    suspend fun loadSettings(): GameSettings {
        val e = dao.getSettings() ?: return GameSettings()
        return GameSettings(
            ambienceEnabled = e.ambienceEnabled,
            sfxEnabled = e.sfxEnabled,
            hapticsEnabled = e.hapticsEnabled,
            leftHandedControls = e.leftHandedControls,
            highPrecisionLighting = e.highPrecisionLighting,
        )
    }

    suspend fun saveSettings(settings: GameSettings) {
        dao.upsertSettings(
            SettingsEntity(
                id = 1,
                ambienceEnabled = settings.ambienceEnabled,
                sfxEnabled = settings.sfxEnabled,
                hapticsEnabled = settings.hapticsEnabled,
                leftHandedControls = settings.leftHandedControls,
                highPrecisionLighting = settings.highPrecisionLighting,
            )
        )
    }

    private fun SaveData.toEntity(): SaveStateEntity = SaveStateEntity(
        id = 1,
        planetId = planetId.id,
        areaId = areaId,
        playerX = playerX,
        playerY = playerY,
        hp = hp,
        maxHp = maxHp,
        lampCharge = lampCharge,
        coins = coins,
        crystals = crystals,
        keys = keys,
        starShards = starShards,
        medkits = medkits,
        collectedTreasureIds = collectedTreasureIds.joinToString("|"),
        openedDoorIds = openedDoorIds.joinToString("|"),
        unlockedPortalIds = unlockedPortalIds.joinToString("|"),
        defeatedUniqueIds = defeatedUniqueIds.joinToString("|"),
        discoveredPlanetIds = discoveredPlanetIds.joinToString("|"),
        exploredBitsetsEncoded = encodeBitsets(exploredBitsets),
        radiusLevel = upgrades.radiusLevel,
        brightnessLevel = upgrades.brightnessLevel,
        stabilityLevel = upgrades.stabilityLevel,
        creatureSenseLevel = upgrades.creatureSenseLevel,
        treasureSenseLevel = upgrades.treasureSenseLevel,
        weaponLevel = upgrades.weaponLevel,
        playTimeSeconds = playTimeSeconds,
        victoryAchieved = victoryAchieved,
        updatedAt = System.currentTimeMillis(),
    )

    private fun SaveStateEntity.toDomain(): SaveData = SaveData(
        planetId = PlanetId.fromId(planetId),
        areaId = areaId,
        playerX = playerX,
        playerY = playerY,
        hp = hp,
        maxHp = maxHp,
        lampCharge = lampCharge,
        coins = coins,
        crystals = crystals,
        keys = keys,
        starShards = starShards,
        medkits = medkits,
        collectedTreasureIds = splitSet(collectedTreasureIds),
        openedDoorIds = splitSet(openedDoorIds),
        unlockedPortalIds = splitSet(unlockedPortalIds),
        defeatedUniqueIds = splitSet(defeatedUniqueIds),
        discoveredPlanetIds = splitSet(discoveredPlanetIds).ifEmpty { setOf(PlanetId.FORGOTTEN_FRONTIER.id) },
        exploredBitsets = decodeBitsets(exploredBitsetsEncoded),
        upgrades = LampUpgrades(
            radiusLevel = radiusLevel,
            brightnessLevel = brightnessLevel,
            stabilityLevel = stabilityLevel,
            creatureSenseLevel = creatureSenseLevel,
            treasureSenseLevel = treasureSenseLevel,
            weaponLevel = weaponLevel,
        ),
        playTimeSeconds = playTimeSeconds,
        victoryAchieved = victoryAchieved,
    )

    private fun splitSet(raw: String): Set<String> =
        if (raw.isBlank()) emptySet() else raw.split("|").filter { it.isNotBlank() }.toSet()

    private fun encodeBitsets(map: Map<String, ByteArray>): String =
        map.entries.joinToString(";") { (id, bytes) ->
            "$id:${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
        }

    private fun decodeBitsets(raw: String): Map<String, ByteArray> {
        if (raw.isBlank()) return emptyMap()
        val out = LinkedHashMap<String, ByteArray>()
        raw.split(";").forEach { entry ->
            val idx = entry.indexOf(':')
            if (idx > 0 && idx < entry.length - 1) {
                val key = entry.substring(0, idx)
                val enc = entry.substring(idx + 1)
                try {
                    out[key] = Base64.decode(enc, Base64.NO_WRAP)
                } catch (_: Throwable) {
                }
            }
        }
        return out
    }
}

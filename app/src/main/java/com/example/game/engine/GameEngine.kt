package com.example.game.engine

import android.graphics.Color
import com.example.game.model.CollectedRelicInfo
import com.example.game.model.DoorDef
import com.example.game.model.EnemyEntity
import com.example.game.model.EnemySoundKind
import com.example.game.model.EnemyState
import com.example.game.model.EnemyType
import com.example.game.model.FloatingText
import com.example.game.model.GameSettings
import com.example.game.model.HudSnapshot
import com.example.game.model.InteractTarget
import com.example.game.model.LampUpgrades
import com.example.game.model.LevelHazard
import com.example.game.model.Particle
import com.example.game.model.PetType
import com.example.game.model.PlanetId
import com.example.game.model.PortalDef
import com.example.game.model.Projectile
import com.example.game.model.QuestKind
import com.example.game.model.SaveData
import com.example.game.model.SectorQuest
import com.example.game.model.SpellType
import com.example.game.model.TileType
import com.example.game.model.TreasureDef
import com.example.game.model.TreasureKind
import com.example.game.model.TreasureRarity
import com.example.game.model.TreasureToast
import com.example.game.model.WeaponType
import com.example.game.model.WorldArea
import com.example.game.world.TileMapHelpers
import com.example.game.world.WorldBuilder
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Core gameplay simulation engine for VOIDBOUND.
 * Handles 10 distinct worlds, projectiles/guns, magic spells, companion pets, potions,
 * tricky mimic loot boxes that drag/bite the player, and dynamic world hazards
 * (collapse countdown, rising lava, toxic fog, blackout storms, gravity rifts).
 */
class GameEngine(
    val worldBuilder: WorldBuilder,
    private val audioEngine: AudioEngine,
    private val onAutoSave: (SaveData) -> Unit,
    private val onHaptic: (Boolean) -> Unit,
    private val onOpenShrineUpgrades: () -> Unit,
    private val onOpenPortalPicker: () -> Unit,
    private val onOpenMerchantCamp: () -> Unit = {},
) {
    var currentArea: WorldArea = worldBuilder.getPlanetOverworld(PlanetId.FOREST)
        private set
    var currentPlanet: PlanetId = PlanetId.FOREST
        private set

    // Player state
    var playerX: Float = currentArea.spawnX
        private set
    var playerY: Float = currentArea.spawnY
        private set
    val playerRadius: Float = 18f
    var facingAngle: Float = -PI.toFloat() / 2f
        private set
    var playerSpeed: Float = 205f
        private set
    var isMoving: Boolean = false
        private set
    var walkAnimPhase: Float = 0f
        private set
    var hp: Float = 100f
        private set
    var maxHp: Float = 100f
        private set
    var stamina: Float = 100f
        private set
    var lampCharge: Float = 100f
        private set
    var lampStability: Float = 1f
        private set
    var lampInterference: Boolean = false
        private set
    var damageFlash: Float = 0f
        private set
    var invulnTimer: Float = 0f
        private set
    var attackAnimTimer: Float = 0f
        private set
    var attackAngle: Float = -PI.toFloat() / 2f
        private set
    var flareTimer: Float = 0f
        private set
    var flareCooldown: Float = 0f
        private set
    var strikeCooldown: Float = 0f
        private set
    var spellCooldown: Float = 0f
        private set
    var spellNovaTimer: Float = 0f
        private set
    var isDead: Boolean = false
        private set
    var isVictory: Boolean = false
        private set
    var victoryAchieved: Boolean = false
        private set
    var deathReason: String = "Your lamp faded into the abyss."
        private set

    // Buff timers
    var speedBoostTimer: Float = 0f
        private set
    var oilBoostTimer: Float = 0f
        private set

    // Companion pet state
    var petX: Float = playerX + 36f
        private set
    var petY: Float = playerY + 12f
        private set
    var petFireTimer: Float = 0.8f
        private set

    // Dynamic hazards state
    var hazardTimeRemainingSec: Float = 0f
        private set
    var lavaLineY: Float = 99999f
        private set
    var toxicPulseTimer: Float = 0f
        private set
    var stormFlashTimer: Float = 0f
        private set
    var stormBlackoutTimer: Float = 0f
        private set
    var gravityRiftTimer: Float = 0f
        private set
    private var lastCountdownTickSec: Int = -1

    // Mimic grab tether state
    var grabbingMimic: EnemyEntity? = null
        private set

    // Chain lightning visual arcs (x1, y1, x2, y2)
    val lightningArcs = ArrayList<FloatArray>(4)
    var lightningArcTimer: Float = 0f
        private set

    // Lamp dynamic rendering outputs
    var lampWorldX: Float = playerX
        private set
    var lampWorldY: Float = playerY
        private set
    var effectiveLampRadius: Float = 275f
        private set
    var effectiveLampIntensity: Float = 0.85f
        private set
    var effectiveLampCoreColor: Int = PlanetId.FOREST.lampColorCore
        private set
    var effectiveLampMidColor: Int = PlanetId.FOREST.lampColorMid
        private set

    // Economy, Arsenal & Progression
    var coins: Int = 40
        private set
    var crystals: Int = 6
        private set
    var keys: Int = 0
        private set
    var starShards: Int = 0
        private set
    var medkits: Int = 2
        private set
    var speedPotions: Int = 1
        private set
    var oilPotions: Int = 1
        private set
    var equippedWeapon: WeaponType = WeaponType.LANTERN_BLADE
        private set
    val unlockedWeapons = LinkedHashSet<String>().apply { add(WeaponType.LANTERN_BLADE.id) }
    var equippedSpell: SpellType = SpellType.ASTRAL_NOVA
        private set
    val unlockedSpells = LinkedHashSet<String>().apply { add(SpellType.ASTRAL_NOVA.id) }
    var equippedPet: PetType = PetType.LUMEN_WISP
        private set
    val unlockedPets = LinkedHashSet<String>().apply {
        add(PetType.NONE.id)
        add(PetType.LUMEN_WISP.id)
    }
    var upgrades: LampUpgrades = LampUpgrades()
        private set

    val collectedTreasureIds = LinkedHashSet<String>()
    val openedDoorIds = LinkedHashSet<String>()
    val unlockedPortalIds = LinkedHashSet<String>()
    val defeatedUniqueIds = LinkedHashSet<String>()
    val discoveredPlanetIds = LinkedHashSet<String>().apply {
        add(PlanetId.FOREST.id)
        add(PlanetId.UNDERGROUND.id)
        add(PlanetId.DUNGEON.id)
    }
    val exploredBitsets = LinkedHashMap<String, ByteArray>()

    // Active entities & pooled VFX
    val enemies = ArrayList<EnemyEntity>()
    val projectiles = Array(64) { Projectile() }
    val particles = Array(200) { Particle() }
    val floatingTexts = Array(28) { FloatingText() }
    private var nextProjectileIdx = 0
    private var nextParticleIdx = 0
    private var nextTextIdx = 0

    // Camera state
    var camX: Float = playerX
        private set
    var camY: Float = playerY
        private set
    var viewZoom: Float = 1f
        private set
    var screenWidth: Int = 1080
        private set
    var screenHeight: Int = 1920
        private set
    var shakeMag: Float = 0f
        private set

    // Transition animation
    var transitionAlpha: Float = 0f
        private set
    private var transitionPhase: Int = 0
    private var pendingTransition: (() -> Unit)? = null
    var portalWarpPulse: Float = 0f
        private set

    // Inputs
    var joyX: Float = 0f
    var joyY: Float = 0f
    var paused: Boolean = false
    var settings: GameSettings = GameSettings()

    // Timers
    var elapsedTime: Float = 0f
        private set
    private var playTimeAccum: Float = 0f
    private var totalPlaySeconds: Long = 0L
    private var autoSaveAccum: Float = 0f
    private var footstepAccum: Float = 0f
    private var ambientParticleAccum: Float = 0f
    private var toastTimer: Float = 0f
    private var activeToast: TreasureToast? = null
    private var bossBannerTimer: Float = 0f
    private var bossBannerTitle: String? = null
    private var bossBannerSubtitle: String? = null
    private val seenBossIds = LinkedHashSet<String>()
    var activeQuest: SectorQuest? = null
        private set
    var activeInteractTarget: InteractTarget? = null
        private set

    private val posOut = FloatArray(2)

    init {
        loadArea(worldBuilder.getPlanetOverworld(PlanetId.FOREST), null, null, snapCamera = true)
    }

    fun updateViewport(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        screenWidth = w
        screenHeight = h
        viewZoom = (w.toFloat() / 620f).coerceIn(0.8f, 2.4f)
        snapCameraToPlayer()
    }

    fun startNewGame() {
        coins = 40
        crystals = 6
        keys = 0
        starShards = 0
        medkits = 2
        speedPotions = 1
        oilPotions = 1
        hp = 100f
        maxHp = 100f
        stamina = 100f
        lampCharge = 100f
        isDead = false
        isVictory = false
        victoryAchieved = false
        deathReason = "Your lamp faded into the abyss."
        speedBoostTimer = 0f
        oilBoostTimer = 0f
        upgrades = LampUpgrades()
        equippedWeapon = WeaponType.LANTERN_BLADE
        unlockedWeapons.clear(); unlockedWeapons.add(WeaponType.LANTERN_BLADE.id)
        equippedSpell = SpellType.ASTRAL_NOVA
        unlockedSpells.clear(); unlockedSpells.add(SpellType.ASTRAL_NOVA.id)
        equippedPet = PetType.LUMEN_WISP
        unlockedPets.clear(); unlockedPets.add(PetType.NONE.id); unlockedPets.add(PetType.LUMEN_WISP.id)
        collectedTreasureIds.clear()
        openedDoorIds.clear()
        unlockedPortalIds.clear()
        defeatedUniqueIds.clear()
        discoveredPlanetIds.clear()
        discoveredPlanetIds.add(PlanetId.FOREST.id)
        discoveredPlanetIds.add(PlanetId.UNDERGROUND.id)
        discoveredPlanetIds.add(PlanetId.DUNGEON.id)
        exploredBitsets.clear()
        totalPlaySeconds = 0L
        activeToast = null
        toastTimer = 0f
        flareCooldown = 0f
        strikeCooldown = 0f
        spellCooldown = 0f
        paused = false

        val startArea = worldBuilder.getPlanetOverworld(PlanetId.FOREST)
        loadArea(startArea, startArea.spawnX, startArea.spawnY, snapCamera = true)
        spawnBurst(playerX, playerY, startArea.planetId.accentGlowColor, 18, true)
        triggerSave()
    }

    fun loadFromSave(save: SaveData) {
        currentPlanet = save.planetId
        coins = save.coins
        crystals = save.crystals
        keys = save.keys
        starShards = save.starShards
        medkits = save.medkits
        speedPotions = save.speedPotions
        oilPotions = save.oilPotions
        maxHp = save.maxHp.coerceAtLeast(100f)
        hp = save.hp.coerceIn(1f, maxHp)
        lampCharge = save.lampCharge.coerceIn(25f, 100f)
        upgrades = save.upgrades
        equippedWeapon = save.equippedWeapon
        unlockedWeapons.clear(); unlockedWeapons.addAll(save.unlockedWeapons); unlockedWeapons.add(WeaponType.LANTERN_BLADE.id)
        equippedSpell = save.equippedSpell
        unlockedSpells.clear(); unlockedSpells.addAll(save.unlockedSpells); unlockedSpells.add(SpellType.ASTRAL_NOVA.id)
        equippedPet = save.equippedPet
        unlockedPets.clear(); unlockedPets.addAll(save.unlockedPets); unlockedPets.add(PetType.NONE.id)
        totalPlaySeconds = save.playTimeSeconds
        victoryAchieved = save.victoryAchieved
        isDead = false
        isVictory = false

        collectedTreasureIds.clear(); collectedTreasureIds.addAll(save.collectedTreasureIds)
        openedDoorIds.clear(); openedDoorIds.addAll(save.openedDoorIds)
        unlockedPortalIds.clear(); unlockedPortalIds.addAll(save.unlockedPortalIds)
        defeatedUniqueIds.clear(); defeatedUniqueIds.addAll(save.defeatedUniqueIds)
        discoveredPlanetIds.clear(); discoveredPlanetIds.addAll(save.discoveredPlanetIds)
        discoveredPlanetIds.add(PlanetId.FOREST.id)
        discoveredPlanetIds.add(PlanetId.UNDERGROUND.id)
        discoveredPlanetIds.add(PlanetId.DUNGEON.id)
        exploredBitsets.clear()
        save.exploredBitsets.forEach { (k, v) -> exploredBitsets[k] = v.copyOf() }

        val targetArea = worldBuilder.getArea(save.areaId)
        val sx = if (save.playerX > 1f) save.playerX else targetArea.spawnX
        val sy = if (save.playerY > 1f) save.playerY else targetArea.spawnY
        loadArea(targetArea, sx, sy, snapCamera = true)
        paused = false
    }

    fun buildSaveData(): SaveData = SaveData(
        planetId = currentPlanet,
        areaId = currentArea.id,
        playerX = playerX,
        playerY = playerY,
        hp = hp.coerceAtLeast(1f),
        maxHp = maxHp,
        lampCharge = lampCharge,
        coins = coins,
        crystals = crystals,
        keys = keys,
        starShards = starShards,
        medkits = medkits,
        speedPotions = speedPotions,
        oilPotions = oilPotions,
        equippedWeapon = equippedWeapon,
        unlockedWeapons = unlockedWeapons.toSet(),
        equippedSpell = equippedSpell,
        unlockedSpells = unlockedSpells.toSet(),
        equippedPet = equippedPet,
        unlockedPets = unlockedPets.toSet(),
        collectedTreasureIds = collectedTreasureIds.toSet(),
        openedDoorIds = openedDoorIds.toSet(),
        unlockedPortalIds = unlockedPortalIds.toSet(),
        defeatedUniqueIds = defeatedUniqueIds.toSet(),
        discoveredPlanetIds = discoveredPlanetIds.toSet(),
        exploredBitsets = exploredBitsets.mapValues { it.value.copyOf() },
        upgrades = upgrades,
        playTimeSeconds = totalPlaySeconds,
        victoryAchieved = victoryAchieved,
    )

    fun triggerSave() = onAutoSave(buildSaveData())

    private fun loadArea(area: WorldArea, spawnX: Float?, spawnY: Float?, snapCamera: Boolean) {
        currentArea = area
        currentPlanet = area.planetId
        discoveredPlanetIds.add(area.planetId.id)
        audioEngine.setEnvironment(area.planetId, area.isRoom)

        val tx = spawnX ?: area.spawnX
        val ty = spawnY ?: area.spawnY
        TileMapHelpers.resolveCircleCollision(area.tiles, area.width, area.height, area.tileSize, tx, ty, playerRadius, posOut)
        playerX = posOut[0]
        playerY = posOut[1]
        petX = playerX + 34f
        petY = playerY + 14f
        facingAngle = -PI.toFloat() / 2f
        grabbingMimic = null
        updateLampPosition()

        // Initialize area hazard state
        hazardTimeRemainingSec = if (area.hazard == LevelHazard.COLLAPSE_TIMER) area.hazardParam else 0f
        lavaLineY = if (area.hazard == LevelHazard.RISING_LAVA) (area.height + 1.5f) * area.tileSize else 99999f
        toxicPulseTimer = 4.0f
        stormFlashTimer = 0f
        stormBlackoutTimer = 0f
        gravityRiftTimer = 5.0f
        lastCountdownTickSec = -1

        exploredBitsets.getOrPut(area.id) { ByteArray((area.width * area.height + 7) / 8) }

        enemies.clear()
        for (def in area.enemySpawns) {
            if (def.isBossOrUnique && defeatedUniqueIds.contains(def.id)) continue
            enemies.add(
                EnemyEntity(
                    id = def.id,
                    type = def.type,
                    x = def.x,
                    y = def.y,
                    homeX = def.x,
                    homeY = def.y,
                    hp = def.type.baseHp,
                    maxHp = def.type.baseHp,
                    state = if (def.type == EnemyType.UMBRAL_MIMIC) EnemyState.DISGUISED else EnemyState.IDLE,
                    isBossOrUnique = def.isBossOrUnique,
                    patrolAngle = Random.nextFloat() * 6.28f,
                    lastSoundTimer = 1.4f + Random.nextFloat() * 3.0f,
                    boxStyle = def.boxStyle,
                )
            )
        }

        for (p in projectiles) p.active = false
        for (p in particles) p.active = false
        for (t in floatingTexts) t.active = false
        lightningArcs.clear()
        markExploredAround(playerX, playerY, 240f)

        // Generate dynamic sector quest
        val bossInArea = enemies.firstOrNull { it.type.isBoss }
        activeQuest = when {
            bossInArea != null -> SectorQuest(
                id = "q_${area.id}_boss",
                title = "Slay ${bossInArea.type.displayName}",
                kind = QuestKind.SLAY_BOSS,
                target = 1,
                rewardCoins = 120,
                rewardCrystals = 20,
            )
            area.sectorIndex == 1 && !area.isRoom -> SectorQuest(
                id = "q_${area.id}_hunt",
                title = "Purge 4 Hostiles",
                kind = QuestKind.DEFEAT_ENEMIES,
                target = 4,
                rewardCoins = 65,
                rewardCrystals = 10,
            )
            area.treasures.isNotEmpty() -> SectorQuest(
                id = "q_${area.id}_relics",
                title = "Collect 2 Treasures",
                kind = QuestKind.COLLECT_RELICS,
                target = 2.coerceAtMost(area.treasures.size),
                rewardCoins = 55,
                rewardCrystals = 9,
            )
            else -> null
        }

        bossBannerTimer = 0f
        bossBannerTitle = null
        bossBannerSubtitle = null

        if (area.hazard != LevelHazard.NONE) {
            activeToast = TreasureToast(area.hazard.label.uppercase(), "Stay alert — world hazard active!", TreasureRarity.RARE)
            toastTimer = 3.2f
        }
        if (snapCamera) snapCameraToPlayer()
    }

    private fun snapCameraToPlayer() {
        val vw = screenWidth / viewZoom
        val vh = screenHeight / viewZoom
        camX = playerX - vw * 0.5f
        camY = playerY - vh * 0.62f
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        elapsedTime += dt
        if (paused) return

        if (transitionPhase == 1) {
            transitionAlpha = (transitionAlpha + dt * 2.8f).coerceAtMost(1f)
            if (transitionAlpha >= 1f) {
                pendingTransition?.invoke()
                pendingTransition = null
                transitionPhase = 2
            }
            return
        } else if (transitionPhase == 2) {
            transitionAlpha = (transitionAlpha - dt * 2.4f).coerceAtLeast(0f)
            if (transitionAlpha <= 0f) transitionPhase = 0
        }

        if (portalWarpPulse > 0f) portalWarpPulse = (portalWarpPulse - dt * 1.4f).coerceAtLeast(0f)
        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) activeToast = null
        }
        if (bossBannerTimer > 0f) {
            bossBannerTimer -= dt
            if (bossBannerTimer <= 0f) {
                bossBannerTitle = null
                bossBannerSubtitle = null
            }
        }

        if (damageFlash > 0f) damageFlash = (damageFlash - dt * 2.6f).coerceAtLeast(0f)
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (attackAnimTimer > 0f) attackAnimTimer = (attackAnimTimer - dt).coerceAtLeast(0f)
        if (flareTimer > 0f) flareTimer = (flareTimer - dt * 1.35f).coerceAtLeast(0f)
        if (flareCooldown > 0f) flareCooldown = (flareCooldown - dt).coerceAtLeast(0f)
        if (strikeCooldown > 0f) strikeCooldown = (strikeCooldown - dt).coerceAtLeast(0f)
        if (spellCooldown > 0f) spellCooldown = (spellCooldown - dt).coerceAtLeast(0f)
        if (spellNovaTimer > 0f) spellNovaTimer = (spellNovaTimer - dt * 1.8f).coerceAtLeast(0f)
        if (speedBoostTimer > 0f) speedBoostTimer = (speedBoostTimer - dt).coerceAtLeast(0f)
        if (oilBoostTimer > 0f) oilBoostTimer = (oilBoostTimer - dt).coerceAtLeast(0f)
        if (shakeMag > 0f) shakeMag = (shakeMag - dt * 28f).coerceAtLeast(0f)
        if (lightningArcTimer > 0f) {
            lightningArcTimer -= dt
            if (lightningArcTimer <= 0f) lightningArcs.clear()
        }

        if (!isDead && !isVictory) {
            playTimeAccum += dt
            if (playTimeAccum >= 1f) {
                totalPlaySeconds += playTimeAccum.toLong()
                playTimeAccum -= playTimeAccum.toLong()
            }
            autoSaveAccum += dt
            if (autoSaveAccum >= 15f) {
                autoSaveAccum = 0f
                triggerSave()
            }

            updateHazards(dt)
            updatePlayer(dt)
            updatePet(dt)
            updateEnemies(dt)
            updateProjectiles(dt)
            checkTreasures()
            updateInteractTarget()
        }

        updateLampState(dt)
        updateParticles(dt)
        updateFloatingTexts(dt)
        updateCamera(dt)
    }

    private fun updateHazards(dt: Float) {
        when (currentArea.hazard) {
            LevelHazard.COLLAPSE_TIMER -> {
                hazardTimeRemainingSec = (hazardTimeRemainingSec - dt).coerceAtLeast(0f)
                val sec = hazardTimeRemainingSec.toInt()
                if (sec in 1..15 && sec != lastCountdownTickSec) {
                    lastCountdownTickSec = sec
                    audioEngine.playCountdownTick()
                    shakeMag = maxOf(shakeMag, 4.5f)
                }
                if (hazardTimeRemainingSec <= 0f) {
                    deathReason = "The world collapsed before you escaped."
                    isDead = true
                    audioEngine.playDeath()
                    shakeMag = 24f
                }
            }

            LevelHazard.RISING_LAVA -> {
                lavaLineY -= currentArea.hazardParam * dt
                // Keep magma glowing & bubbling upward
                if (Random.nextFloat() < 0.35f) {
                    val vw = screenWidth / viewZoom
                    spawnParticle(
                        camX + Random.nextFloat() * vw,
                        lavaLineY + Random.nextFloat() * 16f,
                        (Random.nextFloat() - 0.5f) * 28f,
                        -55f - Random.nextFloat() * 55f,
                        0.9f,
                        3.5f + Random.nextFloat() * 3f,
                        Color.rgb(255, 132, 42),
                        true,
                    )
                }
                if (playerY + playerRadius > lavaLineY) {
                    hurtPlayer(16f, 0f, -1f, "Consumed by rising magma!")
                }
            }

            LevelHazard.TOXIC_FOG -> {
                toxicPulseTimer -= dt
                if (toxicPulseTimer <= 0f) {
                    toxicPulseTimer = 3.8f
                    val nearShrine = currentArea.shrines.any { hypot(it.x - playerX, it.y - playerY) < 165f }
                    if (!nearShrine) {
                        hurtPlayer(5f, 0f, 0f, "Overcome by toxic bio-fog!")
                    }
                }
            }

            LevelHazard.LIGHT_STORM -> {
                if (stormFlashTimer > 0f) stormFlashTimer = (stormFlashTimer - dt * 3f).coerceAtLeast(0f)
                if (stormBlackoutTimer > 0f) {
                    stormBlackoutTimer -= dt
                } else if (Random.nextFloat() < dt * 0.10f) {
                    stormFlashTimer = 1f
                    stormBlackoutTimer = 1.8f
                    shakeMag = maxOf(shakeMag, 6f)
                    spawnFloatingText("BLACKOUT!", playerX, playerY - 40f, Color.rgb(192, 162, 255), 0.95f)
                }
            }

            LevelHazard.GRAVITY_RIFT -> {
                gravityRiftTimer -= dt
                if (gravityRiftTimer <= 0f) {
                    gravityRiftTimer = 5.5f
                    val ang = Random.nextFloat() * 6.283f
                    val px = cos(ang) * 28f
                    val py = sin(ang) * 28f
                    TileMapHelpers.resolveCircleCollision(
                        currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize,
                        playerX + px, playerY + py, playerRadius, posOut
                    )
                    playerX = posOut[0]
                    playerY = posOut[1]
                    shakeMag = maxOf(shakeMag, 5f)
                    spawnBurst(playerX, playerY, Color.rgb(92, 212, 255), 14, true)
                }
            }

            LevelHazard.NONE -> Unit
        }
    }

    private fun updatePlayer(dt: Float) {
        // Mimic tentacle drag pull when grabbed!
        val mimic = grabbingMimic
        if (mimic != null && !mimic.dead) {
            val dx = mimic.x - playerX
            val dy = mimic.y - playerY
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val pull = 128f * dt
            val nx = playerX + (dx / dist) * pull
            val ny = playerY + (dy / dist) * pull
            TileMapHelpers.resolveCircleCollision(currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize, nx, ny, playerRadius, posOut)
            playerX = posOut[0]
            playerY = posOut[1]

            mimic.grabTimer += dt
            if (mimic.grabTimer >= 0.95f) {
                mimic.grabTimer = 0f
                hurtPlayer(12f, 0f, 0f, "Devoured by a Mimic Loot Box!")
            }
            if (dist > 175f) {
                grabbingMimic = null
                mimic.grabActive = false
            }
        } else if (mimic != null) {
            grabbingMimic = null
        }

        val len = hypot(joyX, joyY)
        if (len > 0.08f) {
            val sens = settings.joystickSensitivity.coerceIn(0.7f, 1.4f)
            val mag = (len * sens).coerceAtMost(1f)
            val nx = joyX / len
            val ny = joyY / len
            val boostMult = if (speedBoostTimer > 0f) 1.38f else 1f
            val grabSlow = if (grabbingMimic != null) 0.58f else 1f
            val sprintMult = if (mag > 0.85f && stamina > 5f) 1.15f else 1f
            val speed = playerSpeed * sprintMult * boostMult * grabSlow * mag

            TileMapHelpers.resolveCircleCollision(
                currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize,
                playerX + nx * speed * dt, playerY + ny * speed * dt, playerRadius, posOut
            )
            playerX = posOut[0]
            playerY = posOut[1]

            val desired = atan2(ny, nx)
            facingAngle = lerpAngle(facingAngle, desired, (dt * 12f).coerceAtMost(1f))
            isMoving = true
            walkAnimPhase += dt * (7.5f + mag * 5f) * boostMult

            stamina = if (sprintMult > 1f) (stamina - dt * 9f).coerceAtLeast(0f) else (stamina + dt * 15f).coerceAtMost(100f)

            footstepAccum += dt * mag * boostMult
            if (footstepAccum >= 0.32f) {
                footstepAccum = 0f
                val tx = (playerX / currentArea.tileSize).toInt().coerceIn(0, currentArea.width - 1)
                val ty = (playerY / currentArea.tileSize).toInt().coerceIn(0, currentArea.height - 1)
                val tile = currentArea.tiles[ty * currentArea.width + tx]
                val surface = when (tile) {
                    TileType.METAL_FLOOR, TileType.HAZARD_STRIP, TileType.GLASS_SPACE -> AudioEngine.FootstepSurface.METAL_GRATE
                    TileType.BIO_FLOOR -> AudioEngine.FootstepSurface.BIO_HIVE
                    TileType.MOSS_FLOOR, TileType.PATH -> if (currentPlanet == PlanetId.FOREST) AudioEngine.FootstepSurface.FOREST_DIRT else AudioEngine.FootstepSurface.STONE
                    else -> AudioEngine.FootstepSurface.STONE
                }
                audioEngine.playFootstep(surface)
            }

            markExploredAround(playerX, playerY, effectiveLampRadius * 0.78f)
        } else {
            isMoving = false
            walkAnimPhase += dt * 1.4f
            stamina = (stamina + dt * 22f).coerceAtMost(100f)
        }

        lampCharge = (lampCharge + dt * (if (lampInterference) -2.6f else if (oilBoostTimer > 0f) 10f else 3.2f)).coerceIn(22f, 100f)
    }

    private fun updatePet(dt: Float) {
        if (equippedPet == PetType.NONE) return
        val orbitAng = elapsedTime * 1.7f + 1.2f
        val targetX = playerX + cos(orbitAng) * 44f
        val targetY = playerY + sin(orbitAng) * 38f - 10f
        petX += (targetX - petX) * (dt * 6f).coerceAtMost(1f)
        petY += (targetY - petY) * (dt * 6f).coerceAtMost(1f)

        petFireTimer -= dt
        if (petFireTimer <= 0f) {
            val nearest = enemies
                .filter { !it.dead && it.state != EnemyState.DISGUISED }
                .minByOrNull { hypot(it.x - petX, it.y - petY) }
            if (nearest != null) {
                val dx = nearest.x - petX
                val dy = nearest.y - petY
                val d = hypot(dx, dy)
                if (d < 340f) {
                    petFireTimer = equippedPet.fireRate
                    val spd = 460f
                    spawnProjectile(
                        fromPlayer = true,
                        x = petX,
                        y = petY,
                        vx = (dx / d) * spd,
                        vy = (dy / d) * spd,
                        damage = equippedPet.damage,
                        life = 0.85f,
                        radius = 5.5f,
                        color = equippedPet.colorInt,
                        slowsTarget = equippedPet == PetType.SHADOW_WOLF,
                        bonusVsUndead = equippedPet == PetType.EMBER_PHOENIX,
                    )
                }
            }
        }
    }

    private fun updateLampPosition() {
        val bob = sin(walkAnimPhase * 2f) * if (isMoving) 3.2f else 1.2f
        val sideAngle = facingAngle + 0.55f
        lampWorldX = playerX + cos(sideAngle) * 20f
        lampWorldY = playerY + sin(sideAngle) * 18f + bob
    }

    private fun updateLampState(dt: Float) {
        updateLampPosition()

        var maxInterference = 0f
        var closestThreat = 0f
        for (e in enemies) {
            if (e.dead) continue
            val d = hypot(e.x - playerX, e.y - playerY)
            if (d < 460f) closestThreat = maxOf(closestThreat, 1f - d / 460f)
            if ((e.type == EnemyType.LAMP_WRAITH || e.type == EnemyType.SOUL_REAPER || e.type == EnemyType.VOIDBOUND_ARCHON) && d < 320f) {
                maxInterference = maxOf(maxInterference, (1f - d / 320f).coerceIn(0f, 1f))
            }
        }
        audioEngine.setThreatIntensity(closestThreat)
        lampInterference = maxInterference > 0.15f || stormBlackoutTimer > 0f

        val stabFactor = upgrades.stabilityFlickerFactor()
        val flickerWave = sin(elapsedTime * 11.3f) * 0.032f + sin(elapsedTime * 23.7f) * 0.018f + cos(elapsedTime * 5.2f) * 0.025f
        val interferenceJitter = if (lampInterference) (sin(elapsedTime * 37.0f) * 0.14f + sin(elapsedTime * 53.0f) * 0.10f) * maxOf(maxInterference, 0.5f) else 0f

        val targetStability = (1f - maxInterference * 0.52f * stabFactor).coerceIn(0.35f, 1f)
        lampStability += (targetStability - lampStability) * (dt * 6f).coerceAtMost(1f)

        val chargeScale = 0.62f + (lampCharge / 100f) * 0.38f
        val oilBonus = if (oilBoostTimer > 0f) 90f else 0f
        val stormScale = if (stormBlackoutTimer > 0f) 0.52f else 1f
        val petBonus = equippedPet.extraLightRadius
        val radiusMod = (1f + flickerWave * stabFactor + interferenceJitter) * chargeScale * lampStability.coerceAtLeast(0.7f) * stormScale
        effectiveLampRadius = (upgrades.baseRadiusPx() + oilBonus + petBonus) * radiusMod.coerceIn(0.45f, 1.4f)
        effectiveLampIntensity = (upgrades.brightnessAlpha() + flickerWave * 0.5f * stabFactor + interferenceJitter * 0.65f).coerceIn(0.32f, 1.25f)

        val shift = (maxInterference * 0.72f).coerceIn(0f, 0.72f)
        effectiveLampCoreColor = blendColor(currentPlanet.lampColorCore, Color.rgb(214, 168, 255), shift)
        effectiveLampMidColor = blendColor(currentPlanet.lampColorMid, Color.rgb(122, 68, 210), shift)
    }

    private fun updateEnemies(dt: Float) {
        for (i in enemies.size - 1 downTo 0) {
            val e = enemies[i]
            if (e.dead) {
                e.fadeAlpha -= dt * 2.2f
                if (e.fadeAlpha <= 0f) {
                    if (grabbingMimic === e) grabbingMimic = null
                    enemies.removeAt(i)
                }
                continue
            }

            e.animTime += dt
            if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt * 4f).coerceAtLeast(0f)
            if (e.attackCooldown > 0f) e.attackCooldown = (e.attackCooldown - dt).coerceAtLeast(0f)
            if (e.slowTimer > 0f) e.slowTimer = (e.slowTimer - dt).coerceAtLeast(0f)

            val dx = playerX - e.x
            val dy = playerY - e.y
            val dist = hypot(dx, dy).coerceAtLeast(0.01f)
            val dirX = dx / dist
            val dirY = dy / dist

            val inLampRange = dist < effectiveLampRadius + flareTimer * 240f
            val hasLos = if (inLampRange) {
                TileMapHelpers.hasLineOfSight(currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize, lampWorldX, lampWorldY, e.x, e.y)
            } else false

            val targetExposure = if (inLampRange && hasLos) {
                ((1f - dist / (effectiveLampRadius + flareTimer * 240f)).coerceIn(0f, 1f) + flareTimer * 0.8f).coerceAtMost(1.5f)
            } else 0f
            e.lightExposure += (targetExposure - e.lightExposure) * (dt * 7f).coerceAtMost(1f)
            if (e.lightExposure > 0.25f) e.revealed = true

            // Unique positional stereo creature sounds!
            e.lastSoundTimer -= dt
            if (e.lastSoundTimer <= 0f && dist < 520f && dist > 60f && e.state != EnemyState.DISGUISED) {
                val pan = ((e.x - playerX) / 360f).coerceIn(-1f, 1f)
                audioEngine.playEnemySound(e.type.soundKind, pan)
                e.lastSoundTimer = 2.8f + Random.nextFloat() * 3.4f
            }

            if (e.stunTimer > 0f) {
                e.stunTimer -= dt
                e.state = EnemyState.STUNNED
                e.vx *= 0.85f
                e.vy *= 0.85f
                continue
            }

            var moveX = 0f
            var moveY = 0f
            val slowMult = if (e.slowTimer > 0f) 0.52f else 1f
            val speed = e.type.baseSpeed * slowMult

            when (e.type) {
                EnemyType.UMBRAL_MIMIC -> {
                    if (e.state == EnemyState.DISGUISED) {
                        if (dist < 105f) {
                            e.state = EnemyState.GRABBING
                            e.grabActive = true
                            e.grabTimer = 0.2f
                            grabbingMimic = e
                            e.revealed = true
                            audioEngine.playMimicSnap()
                            onHaptic(true)
                            spawnFloatingText("TRAP! MIMIC!", e.x, e.y - 32f, Color.rgb(255, 108, 128), 1.2f)
                            spawnBurst(e.x, e.y, e.type.accentColor, 18, true)
                        }
                    } else if (dist < e.type.detectionRange + 150f) {
                        moveX = dirX * speed
                        moveY = dirY * speed
                        if (dist < 135f && grabbingMimic == null) {
                            grabbingMimic = e
                            e.grabActive = true
                            e.state = EnemyState.GRABBING
                        }
                    }
                }

                EnemyType.SHADOW_STALKER -> {
                    if (flareTimer > 0.1f && dist < 340f) {
                        e.state = EnemyState.FLEE_LIGHT
                        moveX = -dirX * speed * 1.45f
                        moveY = -dirY * speed * 1.45f
                    } else if (e.lightExposure > 0.58f && dist < 210f) {
                        e.state = EnemyState.FLEE_LIGHT
                        val perpX = -dirY * if (e.id.hashCode() % 2 == 0) 1f else -1f
                        val perpY = dirX * if (e.id.hashCode() % 2 == 0) 1f else -1f
                        moveX = (-dirX * 0.6f + perpX * 0.8f) * speed * 1.05f
                        moveY = (-dirY * 0.6f + perpY * 0.8f) * speed * 1.05f
                    } else if (dist < e.type.detectionRange) {
                        e.state = EnemyState.STALK
                        moveX = dirX * speed * (if (e.lightExposure < 0.25f) 1.08f else 0.72f)
                        moveY = dirY * speed * (if (e.lightExposure < 0.25f) 1.08f else 0.72f)
                    }
                }

                EnemyType.VAMPIRE -> {
                    if (dist < e.type.detectionRange) {
                        e.state = EnemyState.CHASE
                        val strafe = sin(e.animTime * 4.5f) * 0.45f
                        moveX = (dirX - dirY * strafe) * speed * 1.12f
                        moveY = (dirY + dirX * strafe) * speed * 1.12f
                    }
                }

                EnemyType.ALIEN_DRONE, EnemyType.SOUL_REAPER, EnemyType.DEMON -> {
                    if (dist < e.type.detectionRange) {
                        e.state = EnemyState.CHASE
                        val prefDist = if (e.type == EnemyType.DEMON) 180f else 220f
                        val approach = when {
                            dist > prefDist + 30f -> 0.85f
                            dist < prefDist - 40f -> -0.35f
                            else -> 0.1f
                        }
                        moveX = (dirX * approach - dirY * 0.55f) * speed
                        moveY = (dirY * approach + dirX * 0.55f) * speed

                        if (e.attackCooldown <= 0f && hasLos) {
                            e.attackCooldown = e.type.attackCooldownSec
                            val bSpd = if (e.type == EnemyType.ALIEN_DRONE) 320f else 260f
                            spawnProjectile(
                                fromPlayer = false,
                                x = e.x, y = e.y,
                                vx = dirX * bSpd, vy = dirY * bSpd,
                                damage = e.type.damage * 0.75f,
                                life = 1.9f,
                                radius = if (e.type == EnemyType.DEMON) 8f else 6.5f,
                                color = e.type.accentColor,
                            )
                        }
                    }
                }

                EnemyType.VOIDBOUND_ARCHON, EnemyType.VAMPIRE_LORD, EnemyType.LAB_OVERMIND -> {
                    if (dist < e.type.detectionRange) {
                        e.state = EnemyState.CHASE
                        // Dramatic first-sight boss encounter banner
                        if (seenBossIds.add(e.id)) {
                            bossBannerTitle = e.type.displayName.uppercase()
                            bossBannerSubtitle = when (e.type) {
                                EnemyType.VAMPIRE_LORD -> "Sovereign of the Crimson Keep"
                                EnemyType.LAB_OVERMIND -> "Rogue Helix Bio-Intelligence"
                                else -> "Lord of the Obsidian Rift"
                            }
                            bossBannerTimer = 3.8f
                            shakeMag = 7f
                            audioEngine.playEnemySound(e.type.soundKind, 0f)
                        }

                        // Phase 2 transition under 60% HP!
                        if (e.bossPhase == 1 && e.hp < e.maxHp * 0.60f) {
                            e.bossPhase = 2
                            bossBannerTitle = "${e.type.displayName.uppercase()} — ENRAGED"
                            bossBannerSubtitle = "PHASE II · WATCH THE WARNING RINGS!"
                            bossBannerTimer = 2.8f
                            shakeMag = 9f
                            spawnBurst(e.x, e.y, e.type.accentColor, 28, true)
                            audioEngine.playEnemySound(e.type.soundKind, 0f)
                            // Summon 1-2 minions once (cap total enemies for performance)
                            if (enemies.size < 18) {
                                val minionType = when (e.type) {
                                    EnemyType.VAMPIRE_LORD -> EnemyType.VAMPIRE
                                    EnemyType.LAB_OVERMIND -> EnemyType.ALIEN_DRONE
                                    else -> EnemyType.DEMON
                                }
                                repeat(2) { mIdx ->
                                    val ang = mIdx * PI.toFloat()
                                    val mx = e.x + cos(ang) * 78f
                                    val my = e.y + sin(ang) * 78f
                                    TileMapHelpers.resolveCircleCollision(currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize, mx, my, minionType.radius, posOut)
                                    enemies.add(
                                        EnemyEntity(
                                            id = "${e.id}_m${mIdx}_${elapsedTime.toInt()}",
                                            type = minionType,
                                            x = posOut[0], y = posOut[1], homeX = posOut[0], homeY = posOut[1],
                                            hp = minionType.baseHp * 0.65f, maxHp = minionType.baseHp * 0.65f,
                                            state = EnemyState.CHASE,
                                        )
                                    )
                                }
                            }
                        }

                        // Handle active telegraphed ground slam attack
                        if (e.bossTelegraphTimer > 0f) {
                            e.bossTelegraphTimer -= dt
                            moveX = 0f; moveY = 0f
                            if (e.bossTelegraphTimer <= 0f) {
                                val dToRing = hypot(playerX - e.bossTelegraphX, playerY - e.bossTelegraphY)
                                spawnBurst(e.bossTelegraphX, e.bossTelegraphY, e.type.accentColor, 24, true)
                                shakeMag = 7f
                                audioEngine.playStrike()
                                if (dToRing <= e.bossTelegraphRadius) {
                                    hurtPlayer(if (e.bossPhase == 2) 26f else 20f, dirX, dirY, "Crushed by ${e.type.displayName}!")
                                }
                                // Radial shock volley on phase 2 slam
                                if (e.bossPhase == 2) {
                                    val count = 8
                                    for (k in 0 until count) {
                                        val a = (k.toFloat() / count) * (2f * PI.toFloat())
                                        spawnProjectile(false, e.x, e.y, cos(a) * 245f, sin(a) * 245f, 16f, 2.3f, 7.5f, e.type.accentColor)
                                    }
                                }
                                e.bossPendingAttack = 0
                            }
                        } else {
                            val phaseMult = if (e.bossPhase == 2) 1.24f else 1.0f
                            val strafe = sin(e.animTime * 2.4f) * 0.35f
                            moveX = (dirX - dirY * strafe) * speed * phaseMult
                            moveY = (dirY + dirX * strafe) * speed * phaseMult

                            if (e.attackCooldown <= 0f) {
                                e.attackCooldown = if (e.bossPhase == 2) e.type.attackCooldownSec * 0.78f else e.type.attackCooldownSec
                                val roll = Random.nextFloat()
                                if (roll < 0.42f && dist < 300f) {
                                    // Telegraphed ground slam centered near player!
                                    e.bossPendingAttack = 1
                                    e.bossTelegraphTimer = if (e.bossPhase == 2) 0.95f else 1.2f
                                    e.bossTelegraphX = playerX
                                    e.bossTelegraphY = playerY
                                    e.bossTelegraphRadius = if (e.bossPhase == 2) 118f else 98f
                                } else {
                                    // Signature ranged volley
                                    val baseAng = atan2(dirY, dirX)
                                    val spread = if (e.bossPhase == 2) -3..3 else -2..2
                                    val bSpd = if (e.type == EnemyType.LAB_OVERMIND) 295f else 260f
                                    for (k in spread) {
                                        val a = baseAng + k * 0.24f
                                        spawnProjectile(false, e.x, e.y, cos(a) * bSpd, sin(a) * bSpd, 17f, 2.2f, 8.5f, e.type.accentColor)
                                    }
                                    audioEngine.playEnemySound(e.type.soundKind, 0f)
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (dist < e.type.detectionRange) {
                        e.state = EnemyState.CHASE
                        moveX = dirX * speed
                        moveY = dirY * speed
                    } else {
                        e.patrolAngle += dt * 0.7f
                        moveX = cos(e.patrolAngle) * speed * 0.26f
                        moveY = sin(e.patrolAngle) * speed * 0.26f
                    }
                }
            }

            e.vx += (moveX - e.vx) * (dt * 6f).coerceAtMost(1f)
            e.vy += (moveY - e.vy) * (dt * 6f).coerceAtMost(1f)
            if (hypot(e.vx, e.vy) > 4f) {
                e.facingAngle = atan2(e.vy, e.vx)
                TileMapHelpers.resolveCircleCollision(currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize, e.x + e.vx * dt, e.y + e.vy * dt, e.type.radius, posOut)
                e.x = posOut[0]
                e.y = posOut[1]
            }

            val hitDist = playerRadius + e.type.radius + 8f
            if (e.state != EnemyState.DISGUISED && e.state != EnemyState.FLEE_LIGHT && dist < hitDist && e.attackCooldown <= 0f) {
                e.attackCooldown = e.type.attackCooldownSec
                val reason = if (e.type == EnemyType.UMBRAL_MIMIC) "Devoured by a Mimic!" else "Defeated by ${e.type.displayName}."
                hurtPlayer(e.type.damage, dirX, dirY, reason)
                if (e.type == EnemyType.VAMPIRE) {
                    e.hp = (e.hp + 12f).coerceAtMost(e.maxHp)
                }
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        for (p in projectiles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt

            val tx = (p.x / currentArea.tileSize).toInt()
            val ty = (p.y / currentArea.tileSize).toInt()
            if (tx !in 0 until currentArea.width || ty !in 0 until currentArea.height || TileType.blocksLight(currentArea.tiles[ty * currentArea.width + tx])) {
                spawnBurst(p.x, p.y, p.color, 5, true)
                p.active = false
                continue
            }

            if (p.fromPlayer) {
                for (e in enemies) {
                    if (e.dead || e.state == EnemyState.DISGUISED) continue
                    if (hypot(e.x - p.x, e.y - p.y) < e.type.radius + p.radius + 4f) {
                        val mult = if (p.bonusVsUndead && e.type.isUndeadOrVamp) 1.55f else 1f
                        if (p.slowsTarget) e.slowTimer = 2.8f
                        val len = hypot(p.vx, p.vy).coerceAtLeast(1f)
                        hitEnemy(e, p.damage * mult, p.vx / len, p.vy / len)
                        p.active = false
                        break
                    }
                }
            } else {
                if (hypot(playerX - p.x, playerY - p.y) < playerRadius + p.radius) {
                    val len = hypot(p.vx, p.vy).coerceAtLeast(1f)
                    hurtPlayer(p.damage, p.vx / len, p.vy / len, "Struck down in the dark.")
                    p.active = false
                }
            }
        }
    }

    private fun spawnProjectile(
        fromPlayer: Boolean,
        x: Float, y: Float,
        vx: Float, vy: Float,
        damage: Float,
        life: Float,
        radius: Float,
        color: Int,
        slowsTarget: Boolean = false,
        bonusVsUndead: Boolean = false,
    ) {
        val p = projectiles[nextProjectileIdx]
        nextProjectileIdx = (nextProjectileIdx + 1) % projectiles.size
        p.active = true
        p.fromPlayer = fromPlayer
        p.x = x; p.y = y; p.vx = vx; p.vy = vy
        p.damage = damage; p.life = life; p.maxLife = life
        p.radius = radius; p.color = color
        p.slowsTarget = slowsTarget; p.bonusVsUndead = bonusVsUndead
    }

    private fun hurtPlayer(dmg: Float, pushX: Float, pushY: Float, reason: String = "Your lamp faded into the abyss.") {
        if (invulnTimer > 0f || isDead) return
        hp = (hp - dmg).coerceAtLeast(0f)
        damageFlash = 1f
        invulnTimer = 0.58f
        shakeMag = maxOf(shakeMag, 12f)
        audioEngine.playHit(playerHurt = true)
        onHaptic(true)
        spawnFloatingText("-${dmg.toInt()}", playerX, playerY - 32f, Color.rgb(255, 92, 108), 1.15f)
        spawnBurst(playerX, playerY, Color.rgb(255, 72, 92), 10, true)

        if (pushX != 0f || pushY != 0f) {
            TileMapHelpers.resolveCircleCollision(currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize, playerX + pushX * 22f, playerY + pushY * 22f, playerRadius, posOut)
            playerX = posOut[0]
            playerY = posOut[1]
        }

        if (hp <= 0f) {
            isDead = true
            deathReason = reason
            audioEngine.playDeath()
            triggerSave()
        }
    }

    fun triggerStrike() {
        if (isDead || isVictory || paused || strikeCooldown > 0f) return
        val rateMult = if (speedBoostTimer > 0f) 0.68f else 1f
        val w = equippedWeapon
        strikeCooldown = w.cooldown * rateMult
        attackAnimTimer = 0.24f
        attackAngle = facingAngle

        // Striking helps break free from a Mimic trap!
        grabbingMimic?.let {
            hitEnemy(it, w.damage + upgrades.weaponDamageBonus(), 0f, 0f)
            it.grabActive = false
            grabbingMimic = null
        }

        if (w.isRanged) {
            when (w) {
                WeaponType.PLASMA_BLASTER -> audioEngine.playGunPlasma()
                WeaponType.SCATTER_SHOTGUN -> audioEngine.playShotgun()
                WeaponType.SILVER_CROSSBOW -> audioEngine.playCrossbow()
                else -> audioEngine.playMagicCast()
            }
            val dmg = w.damage + upgrades.weaponDamageBonus()
            val n = w.projectileCount
            for (i in 0 until n) {
                val offset = if (n == 1) 0f else (i - (n - 1) * 0.5f) * (w.spreadRad / (n - 1).coerceAtLeast(1))
                val a = facingAngle + offset
                spawnProjectile(
                    fromPlayer = true,
                    x = playerX + cos(a) * 18f,
                    y = playerY + sin(a) * 18f,
                    vx = cos(a) * w.projectileSpeed,
                    vy = sin(a) * w.projectileSpeed,
                    damage = dmg,
                    life = w.range / w.projectileSpeed,
                    radius = if (w == WeaponType.FROST_WAND) 8f else 6f,
                    color = w.colorInt,
                    slowsTarget = w == WeaponType.FROST_WAND,
                    bonusVsUndead = w == WeaponType.SILVER_CROSSBOW,
                )
            }
            onHaptic(false)
            return
        }

        // Melee weapon arc (Lantern Blade / Solar Scythe)
        audioEngine.playStrike()
        val strikeRange = w.range + (upgrades.weaponLevel - 1) * 9f
        val dmg = w.damage + upgrades.weaponDamageBonus()
        var hitAny = false
        for (e in enemies) {
            if (e.dead) continue
            val dx = e.x - playerX
            val dy = e.y - playerY
            val dist = hypot(dx, dy)
            if (dist > strikeRange + e.type.radius) continue
            val ang = atan2(dy, dx)
            val diff = kotlin.math.abs(wrapAngle(ang - attackAngle))
            if (diff < 1.35f || dist < 48f) {
                hitEnemy(e, dmg, dx / dist.coerceAtLeast(1f), dy / dist.coerceAtLeast(1f))
                hitAny = true
            }
        }
        if (hitAny) {
            shakeMag = maxOf(shakeMag, 6f)
            onHaptic(false)
        }
    }

    fun triggerSpell() {
        if (isDead || isVictory || paused || spellCooldown > 0f) return
        val s = equippedSpell
        spellCooldown = s.cooldown
        audioEngine.playMagicCast()
        onHaptic(true)

        // Break free from mimics
        grabbingMimic?.let { it.grabActive = false; grabbingMimic = null }

        when (s) {
            SpellType.ASTRAL_NOVA -> {
                spellNovaTimer = 1f
                shakeMag = maxOf(shakeMag, 12f)
                spawnBurst(playerX, playerY, s.colorInt, 30, true)
                for (e in enemies) {
                    if (e.dead) continue
                    val dx = e.x - playerX
                    val dy = e.y - playerY
                    val d = hypot(dx, dy).coerceAtLeast(1f)
                    if (d < 220f) {
                        hitEnemy(e, 34f + upgrades.weaponDamageBonus(), dx / d, dy / d)
                        e.stunTimer = 2.1f
                    }
                }
            }
            SpellType.CHAIN_LIGHTNING -> {
                lightningArcs.clear()
                val targets = enemies
                    .filter { !it.dead && hypot(it.x - playerX, it.y - playerY) < 380f }
                    .sortedBy { hypot(it.x - playerX, it.y - playerY) }
                    .take(3)
                var prevX = playerX
                var prevY = playerY
                for (e in targets) {
                    lightningArcs.add(floatArrayOf(prevX, prevY, e.x, e.y))
                    hitEnemy(e, 46f + upgrades.weaponDamageBonus(), 0f, 0f)
                    e.stunTimer = 1.0f
                    prevX = e.x
                    prevY = e.y
                }
                lightningArcTimer = 0.35f
            }
            SpellType.SHADOW_BLINK -> {
                spawnBurst(playerX, playerY, s.colorInt, 20, true)
                val destX = playerX + cos(facingAngle) * 165f
                val destY = playerY + sin(facingAngle) * 165f
                TileMapHelpers.resolveCircleCollision(currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize, destX, destY, playerRadius, posOut)
                playerX = posOut[0]
                playerY = posOut[1]
                invulnTimer = 0.7f
                spawnBurst(playerX, playerY, s.colorInt, 22, true)
                markExploredAround(playerX, playerY, effectiveLampRadius * 0.78f)
            }
        }
    }

    fun triggerFlare() {
        if (isDead || isVictory || paused || flareCooldown > 0f || lampCharge < 20f) return
        flareTimer = 1.0f
        flareCooldown = 3.8f
        lampCharge = (lampCharge - 20f).coerceAtLeast(15f)
        shakeMag = maxOf(shakeMag, 8f)
        audioEngine.playFlare()
        onHaptic(false)
        spawnBurst(lampWorldX, lampWorldY, effectiveLampCoreColor, 26, true)

        grabbingMimic?.let { it.stunTimer = 2.0f; it.grabActive = false; grabbingMimic = null }

        for (e in enemies) {
            if (e.dead) continue
            val dx = e.x - playerX
            val dy = e.y - playerY
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            if (dist > 340f) continue
            if (!TileMapHelpers.hasLineOfSight(currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize, lampWorldX, lampWorldY, e.x, e.y)) continue

            e.revealed = true
            if (e.type == EnemyType.UMBRAL_MIMIC && e.state == EnemyState.DISGUISED) {
                e.state = EnemyState.STUNNED
                e.stunTimer = 2.2f
                spawnFloatingText("MIMIC EXPOSED!", e.x, e.y - 30f, Color.rgb(255, 214, 102), 1.1f)
            } else if (e.type == EnemyType.SHADOW_STALKER || e.type == EnemyType.LAMP_WRAITH || e.type == EnemyType.VAMPIRE) {
                hitEnemy(e, 28f + upgrades.brightnessLevel * 6f, dx / dist, dy / dist)
                e.stunTimer = 1.6f
            } else {
                e.stunTimer = 0.85f
            }
        }
    }

    private fun hitEnemy(e: EnemyEntity, dmg: Float, pushX: Float, pushY: Float) {
        e.hp -= dmg
        e.hitFlash = 1f
        e.revealed = true
        if (e.state == EnemyState.DISGUISED) e.state = EnemyState.CHASE
        audioEngine.playHit(playerHurt = false)
        spawnFloatingText("${dmg.toInt()}", e.x, e.y - e.type.radius - 10f, Color.rgb(255, 228, 148), 1f)
        spawnBurst(e.x, e.y, e.type.accentColor, 10, true)

        if (pushX != 0f || pushY != 0f) {
            TileMapHelpers.resolveCircleCollision(currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize, e.x + pushX * 20f, e.y + pushY * 20f, e.type.radius, posOut)
            e.x = posOut[0]
            e.y = posOut[1]
        }

        if (e.hp <= 0f) {
            e.dead = true
            if (grabbingMimic === e) grabbingMimic = null
            coins += e.type.coinDrop
            crystals += e.type.crystalDrop
            if (e.isBossOrUnique) defeatedUniqueIds.add(e.id)
            spawnBurst(e.x, e.y, e.type.accentColor, 26, true)
            spawnFloatingText("+${e.type.coinDrop}c", e.x, e.y - 26f, Color.rgb(255, 216, 108), 1.05f)
            advanceQuest(QuestKind.DEFEAT_ENEMIES)
            if (e.type.isBoss) {
                advanceQuest(QuestKind.SLAY_BOSS)
                // Guaranteed rare drop: Star-Shard + bonus weapon/spell/pet unlock!
                starShards++
                val unlockedGear = WeaponType.entries.firstOrNull { !unlockedWeapons.contains(it.id) }?.also {
                    unlockedWeapons.add(it.id); equippedWeapon = it
                }?.displayName ?: SpellType.entries.firstOrNull { !unlockedSpells.contains(it.id) }?.also {
                    unlockedSpells.add(it.id); equippedSpell = it
                }?.displayName ?: PetType.entries.firstOrNull { !unlockedPets.contains(it.id) }?.also {
                    unlockedPets.add(it.id); equippedPet = it
                }?.displayName
                val sub = if (unlockedGear != null) "+1 Star-Shard & Unlocked $unlockedGear!" else "+1 Star-Shard claimed!"
                activeToast = TreasureToast("${e.type.displayName} Vanquished!", sub, TreasureRarity.MYTHIC)
                toastTimer = 4.5f
                audioEngine.playTreasure(TreasureRarity.MYTHIC)
                triggerSave()
            }
        }
    }

    fun useMedkit() {
        if (isDead || medkits <= 0 || hp >= maxHp) return
        medkits--
        val heal = maxHp * 0.55f
        hp = (hp + heal).coerceAtMost(maxHp)
        audioEngine.playHeal()
        spawnBurst(playerX, playerY, Color.rgb(86, 214, 158), 16, true)
        spawnFloatingText("+${heal.toInt()} HP", playerX, playerY - 30f, Color.rgb(98, 245, 178), 1.1f)
        triggerSave()
    }

    fun useSpeedPotion() {
        if (isDead || speedPotions <= 0) return
        speedPotions--
        speedBoostTimer = 14f
        audioEngine.playPotion()
        spawnBurst(playerX, playerY, Color.rgb(71, 224, 255), 18, true)
        spawnFloatingText("HASTE!", playerX, playerY - 32f, Color.rgb(112, 238, 255), 1.15f)
        triggerSave()
    }

    fun useOilPotion() {
        if (isDead || oilPotions <= 0) return
        oilPotions--
        lampCharge = 100f
        oilBoostTimer = 18f
        audioEngine.playPotion()
        spawnBurst(lampWorldX, lampWorldY, Color.rgb(255, 214, 98), 20, true)
        spawnFloatingText("RADIANCE!", lampWorldX, lampWorldY - 32f, Color.rgb(255, 228, 128), 1.15f)
        triggerSave()
    }

    fun equipOrBuyWeapon(weapon: WeaponType): Boolean {
        if (unlockedWeapons.contains(weapon.id)) {
            equippedWeapon = weapon
            audioEngine.playUpgrade()
            triggerSave()
            return true
        }
        if (coins < weapon.unlockCoinCost || crystals < weapon.unlockCrystalCost) return false
        coins -= weapon.unlockCoinCost
        crystals -= weapon.unlockCrystalCost
        unlockedWeapons.add(weapon.id)
        equippedWeapon = weapon
        audioEngine.playTreasure(TreasureRarity.EPIC)
        triggerSave()
        return true
    }

    fun equipOrBuySpell(spell: SpellType): Boolean {
        if (unlockedSpells.contains(spell.id)) {
            equippedSpell = spell
            audioEngine.playUpgrade()
            triggerSave()
            return true
        }
        if (coins < spell.unlockCoinCost || crystals < spell.unlockCrystalCost) return false
        coins -= spell.unlockCoinCost
        crystals -= spell.unlockCrystalCost
        unlockedSpells.add(spell.id)
        equippedSpell = spell
        audioEngine.playTreasure(TreasureRarity.EPIC)
        triggerSave()
        return true
    }

    fun equipOrBuyPet(pet: PetType): Boolean {
        if (unlockedPets.contains(pet.id)) {
            equippedPet = pet
            audioEngine.playUpgrade()
            triggerSave()
            return true
        }
        if (coins < pet.unlockCoinCost || crystals < pet.unlockCrystalCost) return false
        coins -= pet.unlockCoinCost
        crystals -= pet.unlockCrystalCost
        unlockedPets.add(pet.id)
        equippedPet = pet
        audioEngine.playTreasure(TreasureRarity.MYTHIC)
        triggerSave()
        return true
    }

    fun craftMedkit(): Boolean {
        if (coins < 35 || crystals < 2) return false
        coins -= 35; crystals -= 2; medkits++
        audioEngine.playUpgrade()
        triggerSave()
        return true
    }

    fun craftSpeedPotion(): Boolean {
        if (coins < 25 || crystals < 4) return false
        coins -= 25; crystals -= 4; speedPotions++
        audioEngine.playPotion()
        triggerSave()
        return true
    }

    fun craftOilPotion(): Boolean {
        if (coins < 30 || crystals < 5) return false
        coins -= 30; crystals -= 5; oilPotions++
        audioEngine.playPotion()
        triggerSave()
        return true
    }

    fun craftKeySigil(): Boolean {
        if (coins < 65 || crystals < 10) return false
        coins -= 65; crystals -= 10; keys++
        audioEngine.playTreasure(TreasureRarity.RARE)
        triggerSave()
        return true
    }

    fun buyFuelRefill(): Boolean {
        if (coins < 15 || (lampCharge >= 99f && hp >= maxHp)) return false
        coins -= 15; lampCharge = 100f; hp = maxHp
        audioEngine.playHeal()
        triggerSave()
        return true
    }

    fun buyStarShardFragment(): Boolean {
        if (coins < 220 || crystals < 25) return false
        coins -= 220; crystals -= 25; starShards++
        audioEngine.playTreasure(TreasureRarity.MYTHIC)
        triggerSave()
        return true
    }

    private fun advanceQuest(kind: QuestKind) {
        val q = activeQuest ?: return
        if (q.completed || q.kind != kind) return
        q.progress = (q.progress + 1).coerceAtMost(q.target)
        if (q.progress >= q.target) {
            q.completed = true
            coins += q.rewardCoins
            crystals += q.rewardCrystals
            audioEngine.playTreasure(TreasureRarity.EPIC)
            activeToast = TreasureToast("Quest Complete!", "${q.title} (+${q.rewardCoins}c, +${q.rewardCrystals}cr)", TreasureRarity.EPIC)
            toastTimer = 3.6f
            triggerSave()
        }
    }

    fun buyUpgrade(kind: String): Boolean {
        val current = when (kind) {
            "radius" -> upgrades.radiusLevel
            "brightness" -> upgrades.brightnessLevel
            "stability" -> upgrades.stabilityLevel
            "creature" -> upgrades.creatureSenseLevel
            "treasure" -> upgrades.treasureSenseLevel
            "weapon" -> upgrades.weaponLevel
            else -> return false
        }
        if (current >= upgrades.maxLevel) return false
        val cc = upgrades.coinCostFor(current)
        val cr = upgrades.crystalCostFor(current)
        if (coins < cc || crystals < cr) return false

        coins -= cc; crystals -= cr
        upgrades = when (kind) {
            "radius" -> upgrades.copy(radiusLevel = current + 1)
            "brightness" -> upgrades.copy(brightnessLevel = current + 1)
            "stability" -> upgrades.copy(stabilityLevel = current + 1)
            "creature" -> upgrades.copy(creatureSenseLevel = current + 1)
            "treasure" -> upgrades.copy(treasureSenseLevel = current + 1)
            "weapon" -> upgrades.copy(weaponLevel = current + 1)
            else -> upgrades
        }
        lampCharge = 100f
        audioEngine.playUpgrade()
        spawnBurst(lampWorldX, lampWorldY, Color.rgb(255, 224, 128), 22, true)
        triggerSave()
        return true
    }

    private fun checkTreasures() {
        for (t in currentArea.treasures) {
            if (collectedTreasureIds.contains(t.id)) continue
            if (hypot(t.x - playerX, t.y - playerY) < 46f) {
                collectTreasure(t)
            }
        }
    }

    private fun collectTreasure(t: TreasureDef) {
        collectedTreasureIds.add(t.id)

        // Tricky Loot Box Mimic Trap! Spawns a snapping Mimic right on top of the player and DRAGS them in!
        if (t.isMimicTrap) {
            val mimic = EnemyEntity(
                id = "trap_${t.id}",
                type = EnemyType.UMBRAL_MIMIC,
                x = t.x,
                y = t.y,
                homeX = t.x,
                homeY = t.y,
                hp = EnemyType.UMBRAL_MIMIC.baseHp,
                maxHp = EnemyType.UMBRAL_MIMIC.baseHp,
                state = EnemyState.GRABBING,
                revealed = true,
                boxStyle = t.boxStyle,
                grabActive = true,
                grabTimer = 0.25f,
            )
            enemies.add(mimic)
            grabbingMimic = mimic
            audioEngine.playMimicSnap()
            shakeMag = 16f
            onHaptic(true)
            spawnBurst(t.x, t.y, Color.rgb(255, 86, 108), 24, true)
            spawnFloatingText("IT'S A TRAP!", t.x, t.y - 34f, Color.rgb(255, 92, 118), 1.25f)
            activeToast = TreasureToast("Mimic Ambush!", "Strike or Flare to escape its jaws!", TreasureRarity.EPIC)
            toastTimer = 3.2f
            return
        }

        coins += t.coinValue
        crystals += t.crystalValue
        when (t.kind) {
            TreasureKind.KEY_SIGIL -> keys++
            TreasureKind.STAR_SHARD -> starShards++
            TreasureKind.MEDKIT -> medkits++
            TreasureKind.POTION_SPEED -> speedPotions++
            TreasureKind.POTION_OIL -> oilPotions++
            TreasureKind.WEAPON_DROP -> t.weaponUnlockId?.let { id ->
                unlockedWeapons.add(id)
                equippedWeapon = WeaponType.fromId(id)
            }
            TreasureKind.MAGIC_SCROLL -> t.spellUnlockId?.let { id ->
                unlockedSpells.add(id)
                equippedSpell = SpellType.fromId(id)
            }
            TreasureKind.PET_EGG -> t.petUnlockId?.let { id ->
                unlockedPets.add(id)
                equippedPet = PetType.fromId(id)
            }
            TreasureKind.ANCIENT_WEAPON -> {
                if (upgrades.weaponLevel < upgrades.maxLevel) upgrades = upgrades.copy(weaponLevel = upgrades.weaponLevel + 1)
            }
            else -> Unit
        }
        audioEngine.playTreasure(t.rarity)
        onHaptic(false)
        spawnBurst(t.x, t.y, t.rarity.colorInt, 22, true)
        spawnFloatingText(if (t.coinValue > 0) "+${t.coinValue}c" else t.name, t.x, t.y - 28f, t.rarity.colorInt, 1.1f)
        activeToast = TreasureToast(t.name, t.description, t.rarity)
        toastTimer = 3.4f
        advanceQuest(QuestKind.COLLECT_RELICS)
        triggerSave()
    }

    private fun updateInteractTarget() {
        var best: InteractTarget? = null
        var bestDist = 92f

        for (door in currentArea.doors) {
            val d = hypot(door.x - playerX, door.y - playerY)
            if (d < bestDist) {
                bestDist = d
                best = InteractTarget.Door(door, door.isLocked && !openedDoorIds.contains(door.id))
            }
        }
        for (portal in currentArea.portals) {
            val d = hypot(portal.x - playerX, portal.y - playerY)
            if (d < 108f && d < bestDist + 20f) {
                bestDist = d
                best = InteractTarget.Portal(portal, unlockedPortalIds.contains(portal.id), starShards >= portal.shardsRequired)
            }
        }
        for (shrine in currentArea.shrines) {
            val d = hypot(shrine.x - playerX, shrine.y - playerY)
            if (d < 92f && d < bestDist) {
                bestDist = d
                best = InteractTarget.Shrine(shrine)
            }
        }
        for (merchant in currentArea.merchants) {
            val d = hypot(merchant.x - playerX, merchant.y - playerY)
            if (d < 92f && d < bestDist) {
                bestDist = d
                best = InteractTarget.Merchant(merchant)
            }
        }
        activeInteractTarget = best
    }

    fun triggerInteract() {
        if (isDead || isVictory || paused || transitionPhase != 0) return
        when (val target = activeInteractTarget) {
            is InteractTarget.Door -> handleDoorInteract(target.door, target.locked)
            is InteractTarget.Portal -> handlePortalInteract(target.portal, target.activated, target.canActivate)
            is InteractTarget.Shrine -> {
                hp = maxHp; lampCharge = 100f
                audioEngine.playHeal()
                spawnBurst(target.shrine.x, target.shrine.y, currentPlanet.accentGlowColor, 20, true)
                onOpenShrineUpgrades()
            }
            is InteractTarget.Merchant -> {
                audioEngine.playUpgrade()
                onOpenMerchantCamp()
            }
            null -> Unit
        }
    }

    private fun handleDoorInteract(door: DoorDef, locked: Boolean) {
        if (locked) {
            if (keys > 0) {
                keys--; openedDoorIds.add(door.id)
                audioEngine.playDoor(); onHaptic(false)
                spawnFloatingText("UNLOCKED!", door.x, door.y - 30f, Color.rgb(255, 214, 102), 1.15f)
                startTransition { loadArea(worldBuilder.getArea(door.targetAreaId), door.targetSpawnX, door.targetSpawnY, true); triggerSave() }
            } else {
                shakeMag = 4f
                spawnFloatingText("KEY SIGIL REQUIRED", door.x, door.y - 30f, Color.rgb(255, 118, 128), 0.95f)
            }
            return
        }
        audioEngine.playDoor()
        startTransition { loadArea(worldBuilder.getArea(door.targetAreaId), door.targetSpawnX, door.targetSpawnY, true); triggerSave() }
    }

    private fun handlePortalInteract(portal: PortalDef, activated: Boolean, canActivate: Boolean) {
        if (!activated) {
            if (canActivate) {
                unlockedPortalIds.add(portal.id)
                discoveredPlanetIds.add(portal.defaultTargetPlanet.id)
                portalWarpPulse = 1f; shakeMag = 16f
                audioEngine.playPortalActivate(); onHaptic(true)
                spawnBurst(portal.x, portal.y, Color.rgb(71, 224, 255), 34, true)
                if (portal.isFinalAscension) {
                    victoryAchieved = true; isVictory = true; triggerSave()
                } else {
                    activeToast = TreasureToast("Portal Awakened", "${portal.label} ready!", TreasureRarity.MYTHIC)
                    toastTimer = 3.5f; triggerSave()
                }
            } else {
                spawnFloatingText("NEEDS ${portal.shardsRequired} STAR-SHARD(S)", portal.x, portal.y - 44f, Color.rgb(184, 148, 255), 0.95f)
            }
            return
        }
        if (portal.isFinalAscension) {
            victoryAchieved = true; isVictory = true; audioEngine.playPortalActivate(); triggerSave()
        } else {
            onOpenPortalPicker()
        }
    }

    fun travelToPlanet(planetId: PlanetId, sectorIndex: Int = 1) {
        if (transitionPhase != 0) return
        val unlocked = discoveredPlanetIds.contains(planetId.id) || starShards >= planetId.requiredShardsToUnlock
        if (!unlocked) return
        discoveredPlanetIds.add(planetId.id)
        audioEngine.playPortalWarp()
        portalWarpPulse = 1f
        startTransition {
            val dest = worldBuilder.getPlanetSector(planetId, sectorIndex)
            loadArea(dest, dest.spawnX, dest.spawnY, snapCamera = true)
            hp = maxHp; lampCharge = 100f
            triggerSave()
        }
    }

    fun respawnAtBeacon() {
        isDead = false; hp = maxHp; stamina = 100f; lampCharge = 100f; invulnTimer = 1.5f
        grabbingMimic = null
        val area = currentArea
        startTransition { loadArea(area, area.spawnX, area.spawnY, snapCamera = true); triggerSave() }
    }

    fun continueAfterVictory() { isVictory = false; paused = false }

    private fun startTransition(onMidpoint: () -> Unit) {
        transitionPhase = 1
        pendingTransition = onMidpoint
    }

    private fun updateCamera(dt: Float) {
        val vw = screenWidth / viewZoom
        val vh = screenHeight / viewZoom
        val targetX = playerX + cos(facingAngle) * 30f - vw * 0.5f
        val targetY = playerY + sin(facingAngle) * 48f - vh * 0.62f
        val smooth = (dt * 6.5f).coerceAtMost(1f)
        camX += (targetX - camX) * smooth
        camY += (targetY - camY) * smooth
    }

    private fun updateParticles(dt: Float) {
        ambientParticleAccum += dt
        val interval = if (settings.performanceMode) 0.19f else 0.085f
        if (ambientParticleAccum >= interval) {
            ambientParticleAccum = 0f
            val vw = screenWidth / viewZoom
            val vh = screenHeight / viewZoom
            val isEmber = currentPlanet == PlanetId.MAGMA_CORE || currentPlanet == PlanetId.DEMONIC_REALM
            spawnParticle(
                camX + Random.nextFloat() * vw,
                camY + Random.nextFloat() * vh,
                (Random.nextFloat() - 0.5f) * 18f,
                if (isEmber) -30f - Random.nextFloat() * 25f else (Random.nextFloat() - 0.5f) * 12f,
                2.2f + Random.nextFloat() * 2f,
                1.8f + Random.nextFloat() * 2.4f,
                currentPlanet.particleColor,
                true,
            )
        }
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) { p.active = false; continue }
            p.x += p.vx * dt; p.y += p.vy * dt; p.vx *= 0.985f; p.vy *= 0.985f
        }
    }

    private fun spawnParticle(x: Float, y: Float, vx: Float, vy: Float, life: Float, size: Float, color: Int, isEmissive: Boolean) {
        val p = particles[nextParticleIdx]
        nextParticleIdx = (nextParticleIdx + 1) % particles.size
        p.active = true; p.x = x; p.y = y; p.vx = vx; p.vy = vy
        p.life = life; p.maxLife = life; p.size = size; p.color = color; p.isEmissive = isEmissive
    }

    fun spawnBurst(x: Float, y: Float, color: Int, count: Int, emissive: Boolean) {
        val actual = if (settings.performanceMode) (count / 2).coerceAtLeast(3) else count
        for (i in 0 until actual) {
            val a = Random.nextFloat() * 6.283f
            val s = 40f + Random.nextFloat() * 145f
            spawnParticle(x, y, cos(a) * s, sin(a) * s, 0.4f + Random.nextFloat() * 0.55f, 2.2f + Random.nextFloat() * 3.0f, color, emissive)
        }
    }

    private fun spawnFloatingText(text: String, x: Float, y: Float, color: Int, scale: Float) {
        val ft = floatingTexts[nextTextIdx]
        nextTextIdx = (nextTextIdx + 1) % floatingTexts.size
        ft.active = true; ft.text = text; ft.x = x; ft.y = y; ft.vy = -44f
        ft.life = 0.95f; ft.maxLife = 0.95f; ft.color = color; ft.scale = scale
    }

    private fun updateFloatingTexts(dt: Float) {
        for (t in floatingTexts) {
            if (!t.active) continue
            t.life -= dt
            if (t.life <= 0f) { t.active = false; continue }
            t.y += t.vy * dt; t.vy *= 0.94f
        }
    }

    private fun markExploredAround(wx: Float, wy: Float, radius: Float) {
        val bits = exploredBitsets.getOrPut(currentArea.id) { ByteArray((currentArea.width * currentArea.height + 7) / 8) }
        val ts = currentArea.tileSize
        val rTiles = (radius / ts).toInt().coerceAtLeast(1)
        val cx = (wx / ts).toInt(); val cy = (wy / ts).toInt(); val rSq = rTiles * rTiles
        for (ty in (cy - rTiles)..(cy + rTiles)) {
            if (ty !in 0 until currentArea.height) continue
            for (tx in (cx - rTiles)..(cx + rTiles)) {
                if (tx !in 0 until currentArea.width) continue
                val dx = tx - cx; val dy = ty - cy
                if (dx * dx + dy * dy <= rSq) {
                    val idx = ty * currentArea.width + tx
                    bits[idx ushr 3] = (bits[idx ushr 3].toInt() or (1 shl (idx and 7))).toByte()
                }
            }
        }
    }

    fun computeExplorationPercent(area: WorldArea = currentArea): Int {
        val bits = exploredBitsets[area.id] ?: return 0
        var seen = 0
        for (y in 0 until area.height) {
            for (x in 0 until area.width) {
                val idx = y * area.width + x
                if (TileType.isSolid(area.tiles[idx])) continue
                if ((bits[idx ushr 3].toInt() and (1 shl (idx and 7))) != 0) seen++
            }
        }
        return ((seen * 100f) / area.totalWalkableTiles).toInt().coerceIn(0, 100)
    }

    fun buildHudSnapshot(portalPickerOpen: Boolean): HudSnapshot {
        val activeBoss = enemies.firstOrNull {
            !it.dead && (it.type.isBoss || (it.type == EnemyType.OBSIDIAN_SENTINEL && it.isBossOrUnique && hypot(it.x - playerX, it.y - playerY) < 420f))
        }
        val relics = worldBuilder.getAllTreasures()
            .filter { collectedTreasureIds.contains(it.id) }
            .map { CollectedRelicInfo(it.id, it.name, it.description, it.rarity, it.kind, it.planetId.displayName) }

        val canUpgradeAny = (upgrades.radiusLevel < upgrades.maxLevel && coins >= upgrades.coinCostFor(upgrades.radiusLevel) && crystals >= upgrades.crystalCostFor(upgrades.radiusLevel)) ||
            (upgrades.brightnessLevel < upgrades.maxLevel && coins >= upgrades.coinCostFor(upgrades.brightnessLevel) && crystals >= upgrades.crystalCostFor(upgrades.brightnessLevel))

        val lavaProg = if (currentArea.hazard == LevelHazard.RISING_LAVA) {
            val total = (currentArea.height + 1.5f) * currentArea.tileSize
            (1f - (lavaLineY / total)).coerceIn(0f, 1f)
        } else 0f

        val q = activeQuest
        return HudSnapshot(
            planetId = currentPlanet,
            planetName = currentPlanet.displayName,
            areaId = currentArea.id,
            areaName = currentArea.name,
            areaSubtitle = currentArea.subtitle,
            isInRoom = currentArea.isRoom,
            hp = hp, maxHp = maxHp, stamina = stamina,
            lampCharge = lampCharge, lampStability = lampStability, lampInterference = lampInterference,
            coins = coins, crystals = crystals, keys = keys, starShards = starShards,
            medkits = medkits, speedPotions = speedPotions, oilPotions = oilPotions,
            speedBoostActive = speedBoostTimer > 0f, oilBoostActive = oilBoostTimer > 0f,
            equippedWeapon = equippedWeapon, unlockedWeapons = unlockedWeapons.toSet(),
            equippedSpell = equippedSpell, unlockedSpells = unlockedSpells.toSet(),
            equippedPet = equippedPet, unlockedPets = unlockedPets.toSet(),
            explorationPercent = computeExplorationPercent(),
            treasuresFound = collectedTreasureIds.size,
            totalTreasures = worldBuilder.totalTreasureCount(),
            flareCooldownFrac = (flareCooldown / 3.8f).coerceIn(0f, 1f),
            strikeCooldownFrac = (strikeCooldown / equippedWeapon.cooldown.coerceAtLeast(0.1f)).coerceIn(0f, 1f),
            spellCooldownFrac = (spellCooldown / equippedSpell.cooldown.coerceAtLeast(0.1f)).coerceIn(0f, 1f),
            interactTarget = activeInteractTarget,
            toast = activeToast,
            upgrades = upgrades,
            collectedRelics = relics,
            unlockedPlanetIds = discoveredPlanetIds.toSet(),
            nearbyEnemyWarning = enemies.any { !it.dead && it.state != EnemyState.DISGUISED && hypot(it.x - playerX, it.y - playerY) < 280f },
            isGrabbedByMimic = grabbingMimic != null,
            isDead = isDead,
            isVictory = isVictory,
            deathReason = deathReason,
            activeBossName = activeBoss?.type?.displayName,
            activeBossHpFrac = if (activeBoss != null) (activeBoss.hp / activeBoss.maxHp).coerceIn(0f, 1f) else 0f,
            activeBossPhase = activeBoss?.bossPhase ?: 1,
            bossBannerTitle = bossBannerTitle,
            bossBannerSubtitle = bossBannerSubtitle,
            questTitle = q?.title,
            questProgressText = if (q != null) "${q.progress}/${q.target}" else null,
            questCompleted = q?.completed ?: false,
            activeHazard = currentArea.hazard,
            hazardTimeRemainingSec = hazardTimeRemainingSec,
            hazardProgressFrac = lavaProg,
            playTimeSeconds = totalPlaySeconds,
            portalPickerOpen = portalPickerOpen,
            upgradeHintAvailable = canUpgradeAny,
        )
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float = a + wrapAngle(b - a) * t

    private fun wrapAngle(angle: Float): Float {
        var r = angle
        while (r > PI) r -= (2 * PI).toFloat()
        while (r < -PI) r += (2 * PI).toFloat()
        return r
    }

    private fun blendColor(c1: Int, c2: Int, t: Float): Int = Color.rgb(
        (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * t).toInt().coerceIn(0, 255),
        (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * t).toInt().coerceIn(0, 255),
        (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * t).toInt().coerceIn(0, 255),
    )
}

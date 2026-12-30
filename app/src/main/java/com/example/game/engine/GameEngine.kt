package com.example.game.engine

import android.graphics.Color
import com.example.game.model.CollectedRelicInfo
import com.example.game.model.DoorDef
import com.example.game.model.EnemyEntity
import com.example.game.model.EnemyState
import com.example.game.model.EnemyType
import com.example.game.model.FloatingText
import com.example.game.model.GameSettings
import com.example.game.model.HudSnapshot
import com.example.game.model.InteractTarget
import com.example.game.model.LampUpgrades
import com.example.game.model.Particle
import com.example.game.model.PlanetId
import com.example.game.model.PortalDef
import com.example.game.model.SaveData
import com.example.game.model.TileType
import com.example.game.model.TreasureDef
import com.example.game.model.TreasureKind
import com.example.game.model.TreasureRarity
import com.example.game.model.TreasureToast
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
 * Pure gameplay simulation engine separated cleanly from rendering.
 * Drives player physics, camera tracking, enemy AI with distinct light reactions,
 * doors/rooms, portals, treasures, lamp interference, particles, and persistence hooks.
 */
class GameEngine(
    val worldBuilder: WorldBuilder,
    private val audioEngine: AudioEngine,
    private val onAutoSave: (SaveData) -> Unit,
    private val onHaptic: (Boolean) -> Unit,
    private val onOpenShrineUpgrades: () -> Unit,
    private val onOpenPortalPicker: () -> Unit,
) {
    // Current world & area
    var currentArea: WorldArea = worldBuilder.getPlanetOverworld(PlanetId.FORGOTTEN_FRONTIER)
        private set
    var currentPlanet: PlanetId = PlanetId.FORGOTTEN_FRONTIER
        private set

    // Player state
    var playerX: Float = currentArea.spawnX
        private set
    var playerY: Float = currentArea.spawnY
        private set
    val playerRadius: Float = 18f
    var facingAngle: Float = -PI.toFloat() / 2f // Face upward initially!
        private set
    var playerSpeed: Float = 195f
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
    var isDead: Boolean = false
        private set
    var isVictory: Boolean = false
        private set
    var victoryAchieved: Boolean = false
        private set

    // Lamp dynamic rendering outputs
    var lampWorldX: Float = playerX
        private set
    var lampWorldY: Float = playerY
        private set
    var effectiveLampRadius: Float = 270f
        private set
    var effectiveLampIntensity: Float = 0.85f
        private set
    var effectiveLampCoreColor: Int = PlanetId.FORGOTTEN_FRONTIER.lampColorCore
        private set
    var effectiveLampMidColor: Int = PlanetId.FORGOTTEN_FRONTIER.lampColorMid
        private set

    // Economy, progression & persistence sets
    var coins: Int = 25
        private set
    var crystals: Int = 4
        private set
    var keys: Int = 0
        private set
    var starShards: Int = 0
        private set
    var medkits: Int = 1
        private set
    var upgrades: LampUpgrades = LampUpgrades()
        private set

    val collectedTreasureIds = LinkedHashSet<String>()
    val openedDoorIds = LinkedHashSet<String>()
    val unlockedPortalIds = LinkedHashSet<String>()
    val defeatedUniqueIds = LinkedHashSet<String>()
    val discoveredPlanetIds = LinkedHashSet<String>().apply { add(PlanetId.FORGOTTEN_FRONTIER.id) }
    val exploredBitsets = LinkedHashMap<String, ByteArray>()

    // Active entities & pooled VFX
    val enemies = ArrayList<EnemyEntity>()
    val particles = Array(180) { Particle() }
    val floatingTexts = Array(28) { FloatingText() }
    private var nextParticleIdx = 0
    private var nextTextIdx = 0

    // Camera state (world coords of top-left viewport)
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

    // Transition animation (room doors / portal warps)
    var transitionAlpha: Float = 0f
        private set
    private var transitionPhase: Int = 0 // 0 none, 1 fading out, 2 fading in
    private var pendingTransition: (() -> Unit)? = null
    var portalWarpPulse: Float = 0f
        private set

    // Input state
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
    var activeInteractTarget: InteractTarget? = null
        private set

    // Scratch buffers (zero per-frame alloc)
    private val posOut = FloatArray(2)
    private val exploredDirty = BooleanArray(1)

    init {
        loadArea(worldBuilder.getPlanetOverworld(PlanetId.FORGOTTEN_FRONTIER), spawnX = null, spawnY = null, snapCamera = true)
    }

    fun updateViewport(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        screenWidth = w
        screenHeight = h
        // Keep consistent visible horizontal world (~9.5 tiles across on portrait phone)
        viewZoom = (w.toFloat() / 620f).coerceIn(0.8f, 2.4f)
        snapCameraToPlayer()
    }

    fun startNewGame() {
        coins = 25
        crystals = 4
        keys = 0
        starShards = 0
        medkits = 1
        hp = 100f
        maxHp = 100f
        stamina = 100f
        lampCharge = 100f
        isDead = false
        isVictory = false
        victoryAchieved = false
        upgrades = LampUpgrades()
        collectedTreasureIds.clear()
        openedDoorIds.clear()
        unlockedPortalIds.clear()
        defeatedUniqueIds.clear()
        discoveredPlanetIds.clear()
        discoveredPlanetIds.add(PlanetId.FORGOTTEN_FRONTIER.id)
        exploredBitsets.clear()
        totalPlaySeconds = 0L
        activeToast = null
        toastTimer = 0f
        flareCooldown = 0f
        strikeCooldown = 0f
        paused = false

        val startArea = worldBuilder.getPlanetOverworld(PlanetId.FORGOTTEN_FRONTIER)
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
        maxHp = save.maxHp.coerceAtLeast(100f)
        hp = save.hp.coerceIn(1f, maxHp)
        lampCharge = save.lampCharge.coerceIn(20f, 100f)
        upgrades = save.upgrades
        totalPlaySeconds = save.playTimeSeconds
        victoryAchieved = save.victoryAchieved
        isDead = false
        isVictory = false

        collectedTreasureIds.clear()
        collectedTreasureIds.addAll(save.collectedTreasureIds)
        openedDoorIds.clear()
        openedDoorIds.addAll(save.openedDoorIds)
        unlockedPortalIds.clear()
        unlockedPortalIds.addAll(save.unlockedPortalIds)
        defeatedUniqueIds.clear()
        defeatedUniqueIds.addAll(save.defeatedUniqueIds)
        discoveredPlanetIds.clear()
        discoveredPlanetIds.addAll(save.discoveredPlanetIds)
        discoveredPlanetIds.add(PlanetId.FORGOTTEN_FRONTIER.id)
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

    fun triggerSave() {
        onAutoSave(buildSaveData())
    }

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
        facingAngle = -PI.toFloat() / 2f
        updateLampPosition()

        // Ensure explored bitset exists
        exploredBitsets.getOrPut(area.id) { ByteArray((area.width * area.height + 7) / 8) }

        // Spawn living enemies for this area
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
                    lastSoundTimer = 1.5f + Random.nextFloat() * 3.5f,
                )
            )
        }

        // Clear transient particles
        for (p in particles) p.active = false
        for (t in floatingTexts) t.active = false
        markExploredAround(playerX, playerY, 220f)

        if (snapCamera) snapCameraToPlayer()
    }

    private fun snapCameraToPlayer() {
        val vw = screenWidth / viewZoom
        val vh = screenHeight / viewZoom
        camX = playerX - vw * 0.5f
        // Place player lower-middle (~62% down screen) so the player sees ahead upward!
        camY = playerY - vh * 0.62f
    }

    fun update(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        elapsedTime += dt

        if (paused) return

        // Update screen transition fade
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
            if (transitionAlpha <= 0f) {
                transitionPhase = 0
            }
        }

        if (portalWarpPulse > 0f) {
            portalWarpPulse = (portalWarpPulse - dt * 1.4f).coerceAtLeast(0f)
        }

        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) activeToast = null
        }

        // Timers
        if (damageFlash > 0f) damageFlash = (damageFlash - dt * 2.6f).coerceAtLeast(0f)
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (attackAnimTimer > 0f) attackAnimTimer = (attackAnimTimer - dt).coerceAtLeast(0f)
        if (flareTimer > 0f) flareTimer = (flareTimer - dt * 1.35f).coerceAtLeast(0f)
        if (flareCooldown > 0f) flareCooldown = (flareCooldown - dt).coerceAtLeast(0f)
        if (strikeCooldown > 0f) strikeCooldown = (strikeCooldown - dt).coerceAtLeast(0f)
        if (shakeMag > 0f) shakeMag = (shakeMag - dt * 28f).coerceAtLeast(0f)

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

            updatePlayer(dt)
            updateEnemies(dt)
            checkTreasures()
            updateInteractTarget()
        }

        updateLampState(dt)
        updateParticles(dt)
        updateFloatingTexts(dt)
        updateCamera(dt)
    }

    private fun updatePlayer(dt: Float) {
        val len = hypot(joyX, joyY)
        if (len > 0.08f) {
            val mag = len.coerceAtMost(1f)
            val nx = joyX / len
            val ny = joyY / len
            val speedBoost = if (mag > 0.85f && stamina > 5f) 1.15f else 1f
            val speed = playerSpeed * speedBoost * mag

            val targetX = playerX + nx * speed * dt
            val targetY = playerY + ny * speed * dt
            TileMapHelpers.resolveCircleCollision(
                currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize,
                targetX, targetY, playerRadius, posOut
            )
            playerX = posOut[0]
            playerY = posOut[1]

            // Smooth facing angle
            val desired = atan2(ny, nx)
            facingAngle = lerpAngle(facingAngle, desired, (dt * 12f).coerceAtMost(1f))
            isMoving = true
            walkAnimPhase += dt * (7.5f + mag * 5f)

            if (speedBoost > 1f) {
                stamina = (stamina - dt * 10f).coerceAtLeast(0f)
            } else {
                stamina = (stamina + dt * 14f).coerceAtMost(100f)
            }

            footstepAccum += dt * mag
            if (footstepAccum >= 0.34f) {
                footstepAccum = 0f
                val tx = (playerX / currentArea.tileSize).toInt().coerceIn(0, currentArea.width - 1)
                val ty = (playerY / currentArea.tileSize).toInt().coerceIn(0, currentArea.height - 1)
                val tile = currentArea.tiles[ty * currentArea.width + tx]
                val hard = tile == TileType.METAL_FLOOR || tile == TileType.RUNE_FLOOR || tile == TileType.PATH
                audioEngine.playFootstep(hard)
            }

            markExploredAround(playerX, playerY, effectiveLampRadius * 0.78f)
        } else {
            isMoving = false
            walkAnimPhase += dt * 1.4f
            stamina = (stamina + dt * 22f).coerceAtMost(100f)
        }

        // Lamp slowly regenerates in lit rooms/sanctuaries or gently stabilizes normally
        lampCharge = (lampCharge + dt * (if (lampInterference) -2.8f else 3.2f)).coerceIn(22f, 100f)
    }

    private fun updateLampPosition() {
        val bob = sin(walkAnimPhase * 2f) * if (isMoving) 3.2f else 1.2f
        val sideAngle = facingAngle + 0.55f
        lampWorldX = playerX + cos(sideAngle) * 20f
        lampWorldY = playerY + sin(sideAngle) * 18f + bob
    }

    private fun updateLampState(dt: Float) {
        updateLampPosition()

        // Supernatural interference from nearby Lamp Wraiths or Archon!
        var maxInterference = 0f
        var closestThreat = 0f
        for (e in enemies) {
            if (e.dead) continue
            val d = hypot(e.x - playerX, e.y - playerY)
            if (d < 460f) {
                closestThreat = maxOf(closestThreat, (1f - d / 460f))
            }
            if ((e.type == EnemyType.LAMP_WRAITH || e.type == EnemyType.VOIDBOUND_ARCHON) && d < 320f) {
                val factor = (1f - d / 320f).coerceIn(0f, 1f)
                maxInterference = maxOf(maxInterference, factor)
            }
        }
        audioEngine.setThreatIntensity(closestThreat)
        lampInterference = maxInterference > 0.15f

        val stabFactor = upgrades.stabilityFlickerFactor()
        val flickerWave = sin(elapsedTime * 11.3f) * 0.032f +
            sin(elapsedTime * 23.7f) * 0.018f +
            cos(elapsedTime * 5.2f) * 0.025f
        val interferenceJitter = if (lampInterference) {
            (sin(elapsedTime * 37.0f) * 0.14f + sin(elapsedTime * 53.0f) * 0.10f) * maxInterference
        } else 0f

        val targetStability = (1f - maxInterference * 0.55f * stabFactor).coerceIn(0.32f, 1f)
        lampStability += (targetStability - lampStability) * (dt * 6f).coerceAtMost(1f)

        val chargeScale = (0.58f + (lampCharge / 100f) * 0.42f)
        val radiusMod = (1f + flickerWave * stabFactor + interferenceJitter) * chargeScale * lampStability.coerceAtLeast(0.68f)
        effectiveLampRadius = upgrades.baseRadiusPx() * radiusMod.coerceIn(0.55f, 1.35f)
        effectiveLampIntensity = (upgrades.brightnessAlpha() + flickerWave * 0.5f * stabFactor + interferenceJitter * 0.7f)
            .coerceIn(0.35f, 1.25f)

        // Color shift toward cold supernatural violet when a Wraith draws near!
        val shift = (maxInterference * 0.72f).coerceIn(0f, 0.72f)
        effectiveLampCoreColor = blendColor(currentPlanet.lampColorCore, Color.rgb(214, 168, 255), shift)
        effectiveLampMidColor = blendColor(currentPlanet.lampColorMid, Color.rgb(122, 68, 210), shift)
    }

    private fun updateEnemies(dt: Float) {
        for (i in enemies.size - 1 downTo 0) {
            val e = enemies[i]
            if (e.dead) {
                e.fadeAlpha -= dt * 2.2f
                if (e.fadeAlpha <= 0f) enemies.removeAt(i)
                continue
            }

            e.animTime += dt
            if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt * 4f).coerceAtLeast(0f)
            if (e.attackCooldown > 0f) e.attackCooldown = (e.attackCooldown - dt).coerceAtLeast(0f)

            val dx = playerX - e.x
            val dy = playerY - e.y
            val dist = hypot(dx, dy).coerceAtLeast(0.01f)
            val dirX = dx / dist
            val dirY = dy / dist

            // Compute whether enemy is directly exposed to player's lamp light
            val inLampRange = dist < effectiveLampRadius + flareTimer * 240f
            val hasLos = if (inLampRange) {
                TileMapHelpers.hasLineOfSight(
                    currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize,
                    lampWorldX, lampWorldY, e.x, e.y
                )
            } else false

            val targetExposure = if (inLampRange && hasLos) {
                ((1f - dist / (effectiveLampRadius + flareTimer * 240f)).coerceIn(0f, 1f) + flareTimer * 0.8f).coerceAtMost(1.5f)
            } else 0f
            e.lightExposure += (targetExposure - e.lightExposure) * (dt * 7f).coerceAtMost(1f)
            if (e.lightExposure > 0.25f) e.revealed = true

            // Positional stereo audio cue — hear creatures lurking in darkness BEFORE seeing them!
            e.lastSoundTimer -= dt
            if (e.lastSoundTimer <= 0f && dist < 520f && dist > 60f) {
                val pan = ((e.x - playerX) / 360f).coerceIn(-1f, 1f)
                if (e.type == EnemyType.LAMP_WRAITH) {
                    audioEngine.playWraithHum(pan)
                    e.lastSoundTimer = 3.2f + Random.nextFloat() * 2.5f
                } else {
                    val deep = e.type == EnemyType.OBSIDIAN_SENTINEL || e.type == EnemyType.VOIDBOUND_ARCHON || e.type == EnemyType.SHADOW_STALKER
                    audioEngine.playCreatureCue(pan, deep)
                    e.lastSoundTimer = 2.6f + Random.nextFloat() * 3.8f
                }
            }

            if (e.stunTimer > 0f) {
                e.stunTimer -= dt
                e.state = EnemyState.STUNNED
                e.vx *= 0.85f
                e.vy *= 0.85f
                continue
            }

            // Distinct per-category AI behaviors!
            var moveX = 0f
            var moveY = 0f
            val speed = e.type.baseSpeed

            when (e.type) {
                EnemyType.UMBRAL_MIMIC -> {
                    if (e.state == EnemyState.DISGUISED) {
                        if (dist < 135f && e.lightExposure > 0.2f) {
                            e.state = EnemyState.CHASE
                            e.revealed = true
                            audioEngine.playCreatureCue(((e.x - playerX) / 300f).coerceIn(-1f, 1f), false)
                            spawnFloatingText("MIMIC!", e.x, e.y - 28f, Color.rgb(255, 198, 92), 1.1f)
                            spawnBurst(e.x, e.y, e.type.accentColor, 12, true)
                        }
                    } else if (dist < e.type.detectionRange + 140f) {
                        moveX = dirX * speed
                        moveY = dirY * speed
                    } else {
                        e.state = EnemyState.DISGUISED
                    }
                }

                EnemyType.SHADOW_STALKER -> {
                    // Shadow Stalker FEARS bright direct lamp light or Flare!
                    if (flareTimer > 0.1f && dist < 340f) {
                        e.state = EnemyState.FLEE_LIGHT
                        moveX = -dirX * speed * 1.45f
                        moveY = -dirY * speed * 1.45f
                    } else if (e.lightExposure > 0.58f && dist < 210f) {
                        // Strafe/retreat sideways from blinding core beam
                        e.state = EnemyState.FLEE_LIGHT
                        val perpX = -dirY * if (e.id.hashCode() % 2 == 0) 1f else -1f
                        val perpY = dirX * if (e.id.hashCode() % 2 == 0) 1f else -1f
                        moveX = (-dirX * 0.65f + perpX * 0.75f) * speed * 1.05f
                        moveY = (-dirY * 0.65f + perpY * 0.75f) * speed * 1.05f
                    } else if (dist < e.type.detectionRange) {
                        // Stalk closer from the darkness!
                        e.state = EnemyState.STALK
                        moveX = dirX * speed * (if (e.lightExposure < 0.25f) 1.08f else 0.72f)
                        moveY = dirY * speed * (if (e.lightExposure < 0.25f) 1.08f else 0.72f)
                    } else {
                        e.state = EnemyState.IDLE
                    }
                }

                EnemyType.VOIDLING_SCOUT -> {
                    // Attracted to lamp light! Lunges boldly into the glow!
                    val attractRange = e.type.detectionRange + if (e.lightExposure > 0.1f) 90f else 0f
                    if (dist < attractRange) {
                        e.state = EnemyState.CHASE
                        val wobble = sin(e.animTime * 6f) * 0.35f
                        moveX = (dirX - dirY * wobble) * speed
                        moveY = (dirY + dirX * wobble) * speed
                    } else {
                        e.patrolAngle += dt * 0.9f
                        moveX = cos(e.patrolAngle) * speed * 0.28f
                        moveY = sin(e.patrolAngle) * speed * 0.28f
                    }
                }

                EnemyType.LAMP_WRAITH -> {
                    // Circles eerily at mid-range draining lamp stability, closes in slowly
                    if (dist < e.type.detectionRange) {
                        e.state = EnemyState.STALK
                        val orbit = if (dist < 130f) -0.25f else 0.52f
                        moveX = (dirX * orbit - dirY * 0.72f) * speed
                        moveY = (dirY * orbit + dirX * 0.72f) * speed
                    } else {
                        e.patrolAngle += dt * 0.6f
                        moveX = cos(e.patrolAngle) * speed * 0.25f
                        moveY = sin(e.patrolAngle) * speed * 0.25f
                    }
                }

                EnemyType.OBSIDIAN_SENTINEL, EnemyType.VOIDBOUND_ARCHON -> {
                    if (dist < e.type.detectionRange) {
                        e.state = EnemyState.CHASE
                        moveX = dirX * speed
                        moveY = dirY * speed
                    } else {
                        e.state = EnemyState.IDLE
                    }
                }
            }

            // Apply velocity smoothly with sliding wall collision
            e.vx += (moveX - e.vx) * (dt * 6f).coerceAtMost(1f)
            e.vy += (moveY - e.vy) * (dt * 6f).coerceAtMost(1f)

            if (hypot(e.vx, e.vy) > 4f) {
                e.facingAngle = atan2(e.vy, e.vx)
                TileMapHelpers.resolveCircleCollision(
                    currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize,
                    e.x + e.vx * dt, e.y + e.vy * dt, e.type.radius, posOut
                )
                e.x = posOut[0]
                e.y = posOut[1]
            }

            // Contact attack check
            val hitDist = playerRadius + e.type.radius + 8f
            if (e.state != EnemyState.DISGUISED && e.state != EnemyState.FLEE_LIGHT && dist < hitDist && e.attackCooldown <= 0f) {
                e.attackCooldown = if (e.type == EnemyType.VOIDBOUND_ARCHON) 1.05f else 1.25f
                hurtPlayer(e.type.damage, dirX, dirY)
            }
        }
    }

    private fun hurtPlayer(dmg: Float, pushX: Float, pushY: Float) {
        if (invulnTimer > 0f || isDead) return
        hp = (hp - dmg).coerceAtLeast(0f)
        damageFlash = 1f
        invulnTimer = 0.65f
        shakeMag = 14f
        audioEngine.playHit(playerHurt = true)
        onHaptic(true)
        spawnFloatingText("-${dmg.toInt()}", playerX, playerY - 32f, Color.rgb(255, 92, 108), 1.15f)
        spawnBurst(playerX, playerY, Color.rgb(255, 72, 92), 12, true)

        // Knockback
        TileMapHelpers.resolveCircleCollision(
            currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize,
            playerX + pushX * 26f, playerY + pushY * 26f, playerRadius, posOut
        )
        playerX = posOut[0]
        playerY = posOut[1]

        if (hp <= 0f) {
            isDead = true
            audioEngine.playDeath()
            triggerSave()
        }
    }

    fun triggerStrike() {
        if (isDead || isVictory || paused || strikeCooldown > 0f) return
        strikeCooldown = 0.42f
        attackAnimTimer = 0.24f
        attackAngle = facingAngle
        audioEngine.playStrike()

        val strikeRange = 92f + (upgrades.weaponLevel - 1) * 10f
        val dmg = upgrades.strikeDamage()
        var hitAny = false

        for (e in enemies) {
            if (e.dead) continue
            val dx = e.x - playerX
            val dy = e.y - playerY
            val dist = hypot(dx, dy)
            if (dist > strikeRange + e.type.radius) continue

            val ang = atan2(dy, dx)
            val diff = kotlin.math.abs(wrapAngle(ang - attackAngle))
            if (diff < 1.25f || dist < 44f) {
                hitEnemy(e, dmg, dx / dist.coerceAtLeast(1f), dy / dist.coerceAtLeast(1f))
                hitAny = true
            }
        }
        if (hitAny) {
            shakeMag = maxOf(shakeMag, 6f)
            onHaptic(false)
        }
    }

    fun triggerFlare() {
        if (isDead || isVictory || paused || flareCooldown > 0f || lampCharge < 20f) return
        flareTimer = 1.0f
        flareCooldown = 3.8f
        lampCharge = (lampCharge - 22f).coerceAtLeast(15f)
        shakeMag = maxOf(shakeMag, 8f)
        audioEngine.playFlare()
        onHaptic(false)
        spawnBurst(lampWorldX, lampWorldY, effectiveLampCoreColor, 26, true)

        // Blinding flare burns & stuns shadow demons and unmasks disguised mimics!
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
                e.stunTimer = 2.0f
                spawnFloatingText("EXPOSED!", e.x, e.y - 30f, Color.rgb(255, 214, 102), 1.05f)
            } else if (e.type == EnemyType.SHADOW_STALKER || e.type == EnemyType.LAMP_WRAITH) {
                hitEnemy(e, 26f + upgrades.brightnessLevel * 6f, dx / dist, dy / dist)
                e.stunTimer = 1.6f
            } else {
                e.stunTimer = 0.8f
            }
        }
    }

    private fun hitEnemy(e: EnemyEntity, dmg: Float, pushX: Float, pushY: Float) {
        e.hp -= dmg
        e.hitFlash = 1f
        e.revealed = true
        e.state = EnemyState.CHASE
        audioEngine.playHit(playerHurt = false)
        spawnFloatingText("${dmg.toInt()}", e.x, e.y - e.type.radius - 10f, Color.rgb(255, 228, 148), 1f)
        spawnBurst(e.x, e.y, e.type.accentColor, 10, true)

        TileMapHelpers.resolveCircleCollision(
            currentArea.tiles, currentArea.width, currentArea.height, currentArea.tileSize,
            e.x + pushX * 22f, e.y + pushY * 22f, e.type.radius, posOut
        )
        e.x = posOut[0]
        e.y = posOut[1]

        if (e.hp <= 0f) {
            e.dead = true
            coins += e.type.coinDrop
            crystals += e.type.crystalDrop
            if (e.isBossOrUnique) defeatedUniqueIds.add(e.id)
            spawnBurst(e.x, e.y, e.type.accentColor, 24, true)
            spawnFloatingText("+${e.type.coinDrop}c", e.x, e.y - 26f, Color.rgb(255, 216, 108), 1.05f)
            if (e.type == EnemyType.VOIDBOUND_ARCHON) {
                activeToast = TreasureToast("Archon Vanquished", "Claim the Abyssal Star-Shard!", TreasureRarity.MYTHIC)
                toastTimer = 4f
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

    fun craftMedkit(): Boolean {
        val coinCost = 35
        val crystalCost = 2
        if (coins < coinCost || crystals < crystalCost) return false
        coins -= coinCost
        crystals -= crystalCost
        medkits++
        audioEngine.playUpgrade()
        triggerSave()
        return true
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

        coins -= cc
        crystals -= cr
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
            val d = hypot(t.x - playerX, t.y - playerY)
            if (d < 46f) {
                collectTreasure(t)
            }
        }
    }

    private fun collectTreasure(t: TreasureDef) {
        collectedTreasureIds.add(t.id)
        coins += t.coinValue
        crystals += t.crystalValue
        when (t.kind) {
            TreasureKind.KEY_SIGIL -> keys++
            TreasureKind.STAR_SHARD -> starShards++
            TreasureKind.MEDKIT -> medkits++
            TreasureKind.ANCIENT_WEAPON -> {
                if (upgrades.weaponLevel < upgrades.maxLevel) {
                    upgrades = upgrades.copy(weaponLevel = upgrades.weaponLevel + 1)
                }
            }
            else -> Unit
        }
        audioEngine.playTreasure(t.rarity)
        onHaptic(false)
        spawnBurst(t.x, t.y, t.rarity.colorInt, 22, true)
        val bonusText = when (t.kind) {
            TreasureKind.STAR_SHARD -> "STAR-SHARD ACQUIRED!"
            TreasureKind.KEY_SIGIL -> "KEY SIGIL FOUND!"
            TreasureKind.MEDKIT -> "+1 MEDKIT"
            TreasureKind.ANCIENT_WEAPON -> "STRIKE +1"
            else -> if (t.coinValue > 0) "+${t.coinValue}c" else t.name
        }
        spawnFloatingText(bonusText, t.x, t.y - 28f, t.rarity.colorInt, 1.1f)
        activeToast = TreasureToast(t.name, t.description, t.rarity)
        toastTimer = 3.4f
        triggerSave()
    }

    private fun updateInteractTarget() {
        var best: InteractTarget? = null
        var bestDist = 92f

        for (door in currentArea.doors) {
            val d = hypot(door.x - playerX, door.y - playerY)
            if (d < bestDist) {
                bestDist = d
                val locked = door.isLocked && !openedDoorIds.contains(door.id)
                best = InteractTarget.Door(door, locked)
            }
        }

        for (portal in currentArea.portals) {
            val d = hypot(portal.x - playerX, portal.y - playerY)
            if (d < 108f && d < bestDist + 20f) {
                bestDist = d
                val activated = unlockedPortalIds.contains(portal.id)
                val canActivate = starShards >= portal.shardsRequired
                best = InteractTarget.Portal(portal, activated, canActivate)
            }
        }

        for (shrine in currentArea.shrines) {
            val d = hypot(shrine.x - playerX, shrine.y - playerY)
            if (d < 92f && d < bestDist) {
                bestDist = d
                best = InteractTarget.Shrine(shrine)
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
                hp = maxHp
                lampCharge = 100f
                audioEngine.playHeal()
                spawnBurst(target.shrine.x, target.shrine.y, currentPlanet.accentGlowColor, 20, true)
                onOpenShrineUpgrades()
            }
            null -> Unit
        }
    }

    private fun handleDoorInteract(door: DoorDef, locked: Boolean) {
        if (locked) {
            if (keys > 0) {
                keys--
                openedDoorIds.add(door.id)
                audioEngine.playDoor()
                onHaptic(false)
                spawnFloatingText("UNLOCKED!", door.x, door.y - 30f, Color.rgb(255, 214, 102), 1.15f)
                startTransition {
                    val dest = worldBuilder.getArea(door.targetAreaId)
                    loadArea(dest, door.targetSpawnX, door.targetSpawnY, snapCamera = true)
                    triggerSave()
                }
            } else {
                shakeMag = 4f
                spawnFloatingText("KEY SIGIL REQUIRED", door.x, door.y - 30f, Color.rgb(255, 118, 128), 0.95f)
            }
            return
        }

        audioEngine.playDoor()
        startTransition {
            val dest = worldBuilder.getArea(door.targetAreaId)
            loadArea(dest, door.targetSpawnX, door.targetSpawnY, snapCamera = true)
            triggerSave()
        }
    }

    private fun handlePortalInteract(portal: PortalDef, activated: Boolean, canActivate: Boolean) {
        if (!activated) {
            if (canActivate) {
                unlockedPortalIds.add(portal.id)
                discoveredPlanetIds.add(portal.defaultTargetPlanet.id)
                portalWarpPulse = 1f
                shakeMag = 16f
                audioEngine.playPortalActivate()
                onHaptic(true)
                spawnBurst(portal.x, portal.y, Color.rgb(71, 224, 255), 34, true)
                if (portal.isFinalAscension) {
                    victoryAchieved = true
                    isVictory = true
                    triggerSave()
                } else {
                    activeToast = TreasureToast("Portal Awakened", "${portal.label} is now open!", TreasureRarity.MYTHIC)
                    toastTimer = 3.5f
                    triggerSave()
                }
            } else {
                spawnFloatingText("NEEDS ${portal.shardsRequired} STAR-SHARD(S)", portal.x, portal.y - 44f, Color.rgb(184, 148, 255), 0.95f)
            }
            return
        }

        if (portal.isFinalAscension) {
            victoryAchieved = true
            isVictory = true
            audioEngine.playPortalActivate()
            triggerSave()
        } else {
            onOpenPortalPicker()
        }
    }

    fun travelToPlanet(planetId: PlanetId) {
        if (transitionPhase != 0) return
        if (!discoveredPlanetIds.contains(planetId.id)) return
        audioEngine.playPortalWarp()
        portalWarpPulse = 1f
        startTransition {
            val dest = worldBuilder.getPlanetOverworld(planetId)
            loadArea(dest, dest.spawnX, dest.spawnY, snapCamera = true)
            hp = maxHp
            lampCharge = 100f
            triggerSave()
        }
    }

    fun respawnAtBeacon() {
        isDead = false
        hp = maxHp
        stamina = 100f
        lampCharge = 100f
        invulnTimer = 1.5f
        val area = worldBuilder.getPlanetOverworld(currentPlanet)
        startTransition {
            loadArea(area, area.spawnX, area.spawnY, snapCamera = true)
            triggerSave()
        }
    }

    fun continueAfterVictory() {
        isVictory = false
        paused = false
    }

    private fun startTransition(onMidpoint: () -> Unit) {
        transitionPhase = 1
        pendingTransition = onMidpoint
    }

    private fun updateCamera(dt: Float) {
        val vw = screenWidth / viewZoom
        val vh = screenHeight / viewZoom
        val lookAheadX = cos(facingAngle) * 32f
        val lookAheadY = sin(facingAngle) * 52f
        val targetX = playerX + lookAheadX - vw * 0.5f
        val targetY = playerY + lookAheadY - vh * 0.62f

        val smooth = (dt * 6.5f).coerceAtMost(1f)
        camX += (targetX - camX) * smooth
        camY += (targetY - camY) * smooth
    }

    private fun updateParticles(dt: Float) {
        // Spawn subtle atmospheric dust / spores / embers around camera
        ambientParticleAccum += dt
        if (ambientParticleAccum >= 0.085f) {
            ambientParticleAccum = 0f
            val vw = screenWidth / viewZoom
            val vh = screenHeight / viewZoom
            val px = camX + Random.nextFloat() * vw
            val py = camY + Random.nextFloat() * vh
            val isEmber = currentPlanet == PlanetId.DEMONIC_REALM
            spawnParticle(
                x = px,
                y = py,
                vx = (Random.nextFloat() - 0.5f) * 18f,
                vy = if (isEmber) -30f - Random.nextFloat() * 25f else (Random.nextFloat() - 0.5f) * 12f,
                life = 2.4f + Random.nextFloat() * 2.2f,
                size = 1.8f + Random.nextFloat() * 2.4f,
                color = currentPlanet.particleColor,
                isEmissive = true,
            )
        }

        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.985f
            p.vy *= 0.985f
        }
    }

    private fun spawnParticle(x: Float, y: Float, vx: Float, vy: Float, life: Float, size: Float, color: Int, isEmissive: Boolean) {
        val p = particles[nextParticleIdx]
        nextParticleIdx = (nextParticleIdx + 1) % particles.size
        p.active = true
        p.x = x
        p.y = y
        p.vx = vx
        p.vy = vy
        p.life = life
        p.maxLife = life
        p.size = size
        p.color = color
        p.isEmissive = isEmissive
    }

    fun spawnBurst(x: Float, y: Float, color: Int, count: Int, emissive: Boolean) {
        for (i in 0 until count) {
            val a = Random.nextFloat() * 6.283f
            val s = 40f + Random.nextFloat() * 145f
            spawnParticle(
                x = x, y = y,
                vx = cos(a) * s, vy = sin(a) * s,
                life = 0.4f + Random.nextFloat() * 0.55f,
                size = 2.2f + Random.nextFloat() * 3.0f,
                color = color,
                isEmissive = emissive,
            )
        }
    }

    private fun spawnFloatingText(text: String, x: Float, y: Float, color: Int, scale: Float) {
        val ft = floatingTexts[nextTextIdx]
        nextTextIdx = (nextTextIdx + 1) % floatingTexts.size
        ft.active = true
        ft.text = text
        ft.x = x
        ft.y = y
        ft.vy = -44f
        ft.life = 0.95f
        ft.maxLife = 0.95f
        ft.color = color
        ft.scale = scale
    }

    private fun updateFloatingTexts(dt: Float) {
        for (t in floatingTexts) {
            if (!t.active) continue
            t.life -= dt
            if (t.life <= 0f) {
                t.active = false
                continue
            }
            t.y += t.vy * dt
            t.vy *= 0.94f
        }
    }

    private fun markExploredAround(wx: Float, wy: Float, radius: Float) {
        val bits = exploredBitsets.getOrPut(currentArea.id) {
            ByteArray((currentArea.width * currentArea.height + 7) / 8)
        }
        val ts = currentArea.tileSize
        val rTiles = (radius / ts).toInt().coerceAtLeast(1)
        val cx = (wx / ts).toInt()
        val cy = (wy / ts).toInt()
        val rSq = rTiles * rTiles
        for (ty in (cy - rTiles)..(cy + rTiles)) {
            if (ty !in 0 until currentArea.height) continue
            for (tx in (cx - rTiles)..(cx + rTiles)) {
                if (tx !in 0 until currentArea.width) continue
                val dx = tx - cx
                val dy = ty - cy
                if (dx * dx + dy * dy <= rSq) {
                    val idx = ty * currentArea.width + tx
                    bits[idx ushr 3] = (bits[idx ushr 3].toInt() or (1 shl (idx and 7))).toByte()
                }
            }
        }
        exploredDirty[0] = true
    }

    fun computeExplorationPercent(area: WorldArea = currentArea): Int {
        val bits = exploredBitsets[area.id] ?: return 0
        var seen = 0
        for (y in 0 until area.height) {
            for (x in 0 until area.width) {
                val idx = y * area.width + x
                if (TileType.isSolid(area.tiles[idx])) continue
                val b = bits[idx ushr 3].toInt()
                if ((b and (1 shl (idx and 7))) != 0) seen++
            }
        }
        return ((seen * 100f) / area.totalWalkableTiles).toInt().coerceIn(0, 100)
    }

    fun isTileExplored(tx: Int, ty: Int): Boolean {
        val bits = exploredBitsets[currentArea.id] ?: return false
        if (tx !in 0 until currentArea.width || ty !in 0 until currentArea.height) return false
        val idx = ty * currentArea.width + tx
        return (bits[idx ushr 3].toInt() and (1 shl (idx and 7))) != 0
    }

    fun buildHudSnapshot(portalPickerOpen: Boolean): HudSnapshot {
        val activeBoss = enemies.firstOrNull {
            !it.dead && (it.type == EnemyType.VOIDBOUND_ARCHON || (it.type == EnemyType.OBSIDIAN_SENTINEL && it.isBossOrUnique && hypot(it.x - playerX, it.y - playerY) < 420f))
        }
        val relics = worldBuilder.getAllTreasures()
            .filter { collectedTreasureIds.contains(it.id) }
            .map {
                CollectedRelicInfo(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    rarity = it.rarity,
                    kind = it.kind,
                    planetName = it.planetId.displayName,
                )
            }

        val canUpgradeAny = (upgrades.radiusLevel < upgrades.maxLevel && coins >= upgrades.coinCostFor(upgrades.radiusLevel) && crystals >= upgrades.crystalCostFor(upgrades.radiusLevel)) ||
            (upgrades.brightnessLevel < upgrades.maxLevel && coins >= upgrades.coinCostFor(upgrades.brightnessLevel) && crystals >= upgrades.crystalCostFor(upgrades.brightnessLevel))

        val enemyWarn = enemies.any { !it.dead && it.state != EnemyState.DISGUISED && hypot(it.x - playerX, it.y - playerY) < 280f }

        return HudSnapshot(
            planetId = currentPlanet,
            planetName = currentPlanet.displayName,
            areaName = currentArea.name,
            areaSubtitle = currentArea.subtitle,
            isInRoom = currentArea.isRoom,
            hp = hp,
            maxHp = maxHp,
            stamina = stamina,
            lampCharge = lampCharge,
            lampStability = lampStability,
            lampInterference = lampInterference,
            coins = coins,
            crystals = crystals,
            keys = keys,
            starShards = starShards,
            medkits = medkits,
            explorationPercent = computeExplorationPercent(),
            treasuresFound = collectedTreasureIds.size,
            totalTreasures = worldBuilder.totalTreasureCount(),
            flareCooldownFrac = (flareCooldown / 3.8f).coerceIn(0f, 1f),
            strikeCooldownFrac = (strikeCooldown / 0.42f).coerceIn(0f, 1f),
            interactTarget = activeInteractTarget,
            toast = activeToast,
            upgrades = upgrades,
            collectedRelics = relics,
            unlockedPlanetIds = discoveredPlanetIds.toSet(),
            nearbyEnemyWarning = enemyWarn,
            isDead = isDead,
            isVictory = isVictory,
            activeBossName = activeBoss?.type?.displayName,
            activeBossHpFrac = if (activeBoss != null) (activeBoss.hp / activeBoss.maxHp).coerceIn(0f, 1f) else 0f,
            playTimeSeconds = totalPlaySeconds,
            portalPickerOpen = portalPickerOpen,
            upgradeHintAvailable = canUpgradeAny,
        )
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        val diff = wrapAngle(b - a)
        return a + diff * t
    }

    private fun wrapAngle(angle: Float): Float {
        var r = angle
        while (r > PI) r -= (2 * PI).toFloat()
        while (r < -PI) r += (2 * PI).toFloat()
        return r
    }

    private fun blendColor(c1: Int, c2: Int, t: Float): Int {
        val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * t).toInt().coerceIn(0, 255)
        val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * t).toInt().coerceIn(0, 255)
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * t).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}

package com.example.game.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.model.BiomeStyle
import com.example.game.model.EnemySoundKind
import com.example.game.model.GameSettings
import com.example.game.model.PlanetId
import com.example.game.model.TreasureRarity
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural stereo audio engine for VOIDBOUND.
 * - MENU_MUSIC mode: real-time dark action / mystery / adventure soundtrack
 *   (pulsing D-minor bass, cinematic taiko percussion, haunting arpeggio lead, choir pad)
 * - GAMEPLAY mode: biome-specific ambience, realistic multi-surface footsteps,
 *   unique per-enemy stereo cues, guns, magic spells, potions, mimic jaw snaps, countdown ticks.
 */
class AudioEngine {

    enum class AudioMode {
        MENU_MUSIC,
        GAMEPLAY,
    }

    enum class FootstepSurface {
        FOREST_DIRT,
        STONE,
        METAL_GRATE,
        BIO_HIVE,
    }

    private val sampleRate = 22050
    private var thread: Thread? = null
    @Volatile private var running = false
    @Volatile private var paused = false

    @Volatile private var mode: AudioMode = AudioMode.MENU_MUSIC
    @Volatile private var ambienceEnabled = true
    @Volatile private var sfxEnabled = true
    @Volatile private var musicVolume = 1.0f
    @Volatile private var sfxVolume = 1.0f
    @Volatile private var currentPlanet: PlanetId = PlanetId.FOREST
    @Volatile private var inRoom: Boolean = false
    @Volatile private var threatIntensity: Float = 0f

    private class Voice(
        var kind: VoiceKind = VoiceKind.STEP_STONE,
        var age: Float = 0f,
        var duration: Float = 0.2f,
        var pan: Float = 0f,
        var freq: Float = 220f,
        var gain: Float = 0.3f,
        var phase: Double = 0.0,
    )

    private enum class VoiceKind {
        STEP_STONE,
        STEP_DIRT,
        STEP_METAL,
        STEP_BIO,
        FLARE,
        STRIKE,
        GUN_PLASMA,
        GUN_SHOTGUN,
        CROSSBOW,
        MAGIC_CAST,
        POTION,
        HIT,
        DOOR,
        PORTAL_ACTIVATE,
        PORTAL_WARP,
        TREASURE,
        ENEMY_ALIEN,
        ENEMY_ZOMBIE,
        ENEMY_VAMPIRE,
        ENEMY_REAPER,
        ENEMY_DEMON,
        ENEMY_MONSTER,
        ENEMY_WRAITH,
        ENEMY_MIMIC,
        HEAL,
        DEATH,
        UPGRADE,
        TICK,
    }

    private val pendingVoices = ArrayDeque<Voice>(24)
    private val voiceLock = Any()

    fun updateSettings(settings: GameSettings) {
        ambienceEnabled = settings.ambienceEnabled
        sfxEnabled = settings.sfxEnabled
        musicVolume = settings.musicVolume.coerceIn(0f, 1f)
        sfxVolume = settings.sfxVolume.coerceIn(0f, 1f)
    }

    fun setMode(audioMode: AudioMode) {
        mode = audioMode
    }

    fun setEnvironment(planet: PlanetId, isRoom: Boolean) {
        currentPlanet = planet
        inRoom = isRoom
    }

    fun setThreatIntensity(value: Float) {
        threatIntensity = value.coerceIn(0f, 1f)
    }

    fun start() {
        if (running) {
            paused = false
            return
        }
        running = true
        paused = false
        thread = Thread({ runAudioLoop() }, "VoidboundAudio").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY
            start()
        }
    }

    fun pause() {
        paused = true
    }

    fun resume() {
        if (!running) start() else paused = false
    }

    fun stop() {
        running = false
        try {
            thread?.join(250)
        } catch (_: InterruptedException) {
        }
        thread = null
    }

    private fun enqueue(kind: VoiceKind, duration: Float, pan: Float, freq: Float, gain: Float) {
        if (!sfxEnabled || paused) return
        synchronized(voiceLock) {
            if (pendingVoices.size >= 18) pendingVoices.removeFirst()
            pendingVoices.addLast(
                Voice(kind = kind, duration = duration, pan = pan.coerceIn(-1f, 1f), freq = freq, gain = gain)
            )
        }
    }

    fun playFootstep(surface: FootstepSurface) {
        val jitter = Random.nextFloat() * 0.18f + 0.91f
        val pan = (Random.nextFloat() - 0.5f) * 0.22f
        when (surface) {
            FootstepSurface.METAL_GRATE -> enqueue(VoiceKind.STEP_METAL, 0.12f, pan, 290f * jitter, 0.20f)
            FootstepSurface.FOREST_DIRT -> enqueue(VoiceKind.STEP_DIRT, 0.13f, pan, 118f * jitter, 0.19f)
            FootstepSurface.BIO_HIVE -> enqueue(VoiceKind.STEP_BIO, 0.14f, pan, 92f * jitter, 0.20f)
            FootstepSurface.STONE -> enqueue(VoiceKind.STEP_STONE, 0.10f, pan, 165f * jitter, 0.20f)
        }
    }

    fun playEnemySound(kind: EnemySoundKind, pan: Float) {
        when (kind) {
            EnemySoundKind.ALIEN -> enqueue(VoiceKind.ENEMY_ALIEN, 0.42f, pan, 420f + Random.nextFloat() * 140f, 0.22f)
            EnemySoundKind.ZOMBIE -> enqueue(VoiceKind.ENEMY_ZOMBIE, 0.65f, pan, 88f + Random.nextFloat() * 20f, 0.26f)
            EnemySoundKind.VAMPIRE -> enqueue(VoiceKind.ENEMY_VAMPIRE, 0.36f, pan, 680f + Random.nextFloat() * 120f, 0.20f)
            EnemySoundKind.REAPER -> enqueue(VoiceKind.ENEMY_REAPER, 0.92f, pan, 196f + Random.nextFloat() * 20f, 0.24f)
            EnemySoundKind.DEMON -> enqueue(VoiceKind.ENEMY_DEMON, 0.68f, pan, 56f + Random.nextFloat() * 14f, 0.30f)
            EnemySoundKind.MONSTER -> enqueue(VoiceKind.ENEMY_MONSTER, 0.44f, pan, 64f + Random.nextFloat() * 16f, 0.29f)
            EnemySoundKind.WRAITH -> enqueue(VoiceKind.ENEMY_WRAITH, 0.62f, pan, 146f, 0.22f)
            EnemySoundKind.MIMIC -> enqueue(VoiceKind.ENEMY_MIMIC, 0.34f, pan, 190f, 0.30f)
        }
    }

    fun playGunPlasma() = enqueue(VoiceKind.GUN_PLASMA, 0.18f, 0f, 920f, 0.26f)
    fun playShotgun() = enqueue(VoiceKind.GUN_SHOTGUN, 0.28f, 0f, 110f, 0.36f)
    fun playCrossbow() = enqueue(VoiceKind.CROSSBOW, 0.16f, 0f, 340f, 0.24f)
    fun playMagicCast() = enqueue(VoiceKind.MAGIC_CAST, 0.56f, 0f, 360f, 0.28f)
    fun playPotion() = enqueue(VoiceKind.POTION, 0.42f, 0f, 440f, 0.24f)
    fun playMimicSnap() = enqueue(VoiceKind.ENEMY_MIMIC, 0.36f, 0f, 210f, 0.34f)
    fun playCountdownTick() = enqueue(VoiceKind.TICK, 0.08f, 0f, 880f, 0.18f)

    fun playFlare() = enqueue(VoiceKind.FLARE, 0.65f, 0f, 380f, 0.32f)
    fun playStrike() = enqueue(VoiceKind.STRIKE, 0.22f, 0f, 220f, 0.28f)
    fun playHit(playerHurt: Boolean) =
        enqueue(VoiceKind.HIT, if (playerHurt) 0.32f else 0.18f, 0f, if (playerHurt) 82f else 170f, if (playerHurt) 0.36f else 0.24f)
    fun playDoor() = enqueue(VoiceKind.DOOR, 0.58f, 0f, 75f, 0.30f)
    fun playPortalActivate() = enqueue(VoiceKind.PORTAL_ACTIVATE, 1.35f, 0f, 146f, 0.38f)
    fun playPortalWarp() = enqueue(VoiceKind.PORTAL_WARP, 0.9f, 0f, 260f, 0.36f)
    fun playHeal() = enqueue(VoiceKind.HEAL, 0.52f, 0f, 392f, 0.24f)
    fun playUpgrade() = enqueue(VoiceKind.UPGRADE, 0.48f, 0f, 440f, 0.26f)
    fun playDeath() = enqueue(VoiceKind.DEATH, 1.15f, 0f, 92f, 0.34f)
    fun playWraithHum(pan: Float) = playEnemySound(EnemySoundKind.WRAITH, pan)

    fun playTreasure(rarity: TreasureRarity) {
        val base = when (rarity) {
            TreasureRarity.COMMON -> 523f
            TreasureRarity.RARE -> 587f
            TreasureRarity.EPIC -> 659f
            TreasureRarity.MYTHIC -> 784f
        }
        enqueue(VoiceKind.TREASURE, 0.62f, 0f, base, 0.28f)
    }

    private fun runAudioLoop() {
        val rawMinBuf = try {
            AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        } catch (_: Throwable) {
            running = false
            return
        }
        if (rawMinBuf <= 0) {
            running = false
            return
        }
        val minBuf = rawMinBuf.coerceAtLeast(2048)
        val chunkFrames = 512
        val pcm = ShortArray(chunkFrames * 2)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            running = false
            return
        }

        val activeVoices = ArrayList<Voice>(18)
        var dronePhase1 = 0.0
        var dronePhase2 = 0.0
        var lfoPhase = 0.0
        var windLp = 0f
        var stepLp = 0f
        var noiseState = 0x13579BDF

        // Dark action/mystery home-screen soundtrack state (96 BPM -> 0.3125s per eighth note)
        var musicTime = 0.0
        var bassPhase = 0.0
        var padPhase1 = 0.0
        var padPhase2 = 0.0
        var leadPhase = 0.0
        val bassProgression = doubleArrayOf(36.71, 36.71, 29.14, 32.70) // D1 - D1 - Bb0 - C1
        val leadArp = doubleArrayOf(
            293.66, 349.23, 440.00, 349.23, 293.66, 329.63, 261.63, 220.00, // D minor mystery motif
            233.08, 293.66, 349.23, 466.16, 440.00, 349.23, 329.63, 220.00, // Dark heroic turn
        )

        val dt = 1f / sampleRate

        try {
            track.play()
            while (running) {
                if (paused) {
                    Thread.sleep(45)
                    continue
                }

                synchronized(voiceLock) {
                    while (pendingVoices.isNotEmpty() && activeVoices.size < 18) {
                        activeVoices.add(pendingVoices.removeFirst())
                    }
                }

                val currentMode = mode
                val planet = currentPlanet
                val baseFreq = when (planet.biome) {
                    BiomeStyle.SCIFI_LAB -> 65.41
                    BiomeStyle.SPACE_STATION -> 58.27
                    BiomeStyle.DUNGEON -> 49.0
                    BiomeStyle.VAMPIRE_CASTLE -> 55.0
                    BiomeStyle.MAGMA_CORE -> 43.65
                    BiomeStyle.DEMONIC_CITADEL -> 41.2
                    BiomeStyle.ALIEN_HIVE -> 46.25
                    BiomeStyle.ANCIENT_RUINS -> 61.74
                    BiomeStyle.UNDERGROUND -> 48.0
                    BiomeStyle.FOREST -> 51.9
                }
                val fifthRatio = if (planet.biome == BiomeStyle.DEMONIC_CITADEL || planet.biome == BiomeStyle.VAMPIRE_CASTLE) 1.4142 else 1.498
                val roomMuffle = if (inRoom) 0.55f else 1.0f
                val threat = threatIntensity

                for (f in 0 until chunkFrames) {
                    var left = 0f
                    var right = 0f

                    noiseState = noiseState xor (noiseState shl 13)
                    noiseState = noiseState xor (noiseState ushr 17)
                    noiseState = noiseState xor (noiseState shl 5)
                    val white = ((noiseState and 0xFFFF) / 32768f) - 1f
                    windLp += (white - windLp) * (if (inRoom) 0.015f else 0.042f)
                    stepLp += (white - stepLp) * 0.24f

                    if (ambienceEnabled) {
                        if (currentMode == AudioMode.MENU_MUSIC) {
                            musicTime += dt
                            val eighthDur = 0.29 // ~103 BPM driving dark mystery pace
                            val stepIdx = (musicTime / eighthDur).toInt()
                            val stepFrac = (musicTime % eighthDur) / eighthDur
                            val barIdx = (stepIdx / 8) % bassProgression.size
                            val bassHz = bassProgression[barIdx]

                            // 1. Pulsing dark synth bass
                            val bassEnv = exp(-stepFrac * (if (stepIdx % 2 == 0) 3.4 else 5.2))
                            bassPhase += bassHz * dt
                            val bassWave = (sin(2.0 * PI * bassPhase) * 0.65 + sin(4.0 * PI * bassPhase) * 0.35) * bassEnv * 0.22

                            // 2. Cinematic dark war-tom / heartbeat percussion
                            val beatPos = stepIdx % 8
                            val kickTrig = (beatPos == 0 || beatPos == 3 || beatPos == 6)
                            val drumEnv = if (kickTrig) exp(-stepFrac * 13.0) else 0.0
                            val drumPitch = 52.0 + 78.0 * exp(-stepFrac * 26.0)
                            val drum = sin(2.0 * PI * musicTime * drumPitch * 0.0 + bassPhase * (drumPitch / bassHz)) * drumEnv * 0.24
                            val hatTrig = (beatPos % 2 == 1)
                            val hat = if (hatTrig) (white - stepLp) * exp(-stepFrac * 28.0) * 0.045 else 0.0

                            // 3. Haunting mystery arpeggio melody
                            val arpHz = leadArp[stepIdx % leadArp.size]
                            leadPhase += arpHz * dt
                            val leadEnv = exp(-stepFrac * 4.0) * (0.45 + 0.55 * sin(2.0 * PI * musicTime * 0.06))
                            val lead = (sin(2.0 * PI * leadPhase) * 0.7 + sin(4.0 * PI * leadPhase) * 0.22 + sin(6.0 * PI * leadPhase) * 0.08) * leadEnv * 0.095

                            // 4. Slow gothic dark pad (D minor chord swell)
                            val padSwell = 0.55 + 0.45 * sin(2.0 * PI * musicTime * 0.09)
                            padPhase1 += bassHz * 4.0 * dt
                            padPhase2 += bassHz * 4.0 * 1.1892 * dt // minor 3rd
                            val pad = (sin(2.0 * PI * padPhase1) * 0.55 + sin(2.0 * PI * padPhase2) * 0.45) * padSwell * 0.065

                            val panSwell = (0.15 * sin(2.0 * PI * musicTime * 0.23)).toFloat()
                            left += (bassWave + drum + pad + windLp * 0.06 + hat).toFloat() + (lead * (0.65f - panSwell)).toFloat()
                            right += (bassWave + drum + pad + windLp * 0.06 + hat).toFloat() + (lead * (0.65f + panSwell)).toFloat()
                        } else {
                            // In-game biome-tailored ambience + threat heartbeat
                            lfoPhase += 0.14 * dt
                            val swell = (0.65 + 0.35 * sin(2.0 * PI * lfoPhase)).toFloat()
                            val throb = (1f + threat * 0.55f * sin(2.0 * PI * lfoPhase * 12.0)).toFloat()

                            dronePhase1 += baseFreq * (1.0 + threat * 0.04) * dt
                            dronePhase2 += baseFreq * fifthRatio * dt
                            val drone = (sin(2.0 * PI * dronePhase1) * 0.55 + sin(2.0 * PI * dronePhase2) * 0.32).toFloat()
                            val wind = windLp * swell * roomMuffle * 0.28f

                            val heart = if (threat > 0.35f) {
                                val pulse = sin(2.0 * PI * (lfoPhase * 10.5))
                                (if (pulse > 0.88) (pulse - 0.88) * 6.0 else 0.0).toFloat() *
                                    sin(2.0 * PI * dronePhase1 * 1.15).toFloat() * threat * 0.26f
                            } else 0f

                            val ambMix = drone * 0.068f * throb + wind + heart
                            left += ambMix * (0.94f + 0.06f * swell)
                            right += ambMix * (0.94f - 0.06f * swell)
                        }
                        left *= musicVolume
                        right *= musicVolume
                    }

                    // Mix active stereo SFX voices
                    val sfxVol = sfxVolume
                    var vi = activeVoices.size - 1
                    while (vi >= 0) {
                        val v = activeVoices[vi]
                        v.age += dt
                        if (v.age >= v.duration) {
                            activeVoices.removeAt(vi)
                            vi--
                            continue
                        }
                        val t = v.age / v.duration
                        val env = when (v.kind) {
                            VoiceKind.STEP_STONE, VoiceKind.STEP_DIRT, VoiceKind.STEP_METAL, VoiceKind.STEP_BIO -> (1f - t) * (1f - t)
                            VoiceKind.PORTAL_ACTIVATE -> sin(t * PI).toFloat()
                            VoiceKind.FLARE -> (1f - t) * (0.35f + 0.65f * (1f - (t * 2f).coerceAtMost(1f)))
                            VoiceKind.ENEMY_REAPER -> sin(t * PI).toFloat() * (1f - t * 0.35f)
                            else -> (1f - t)
                        }

                        v.phase += v.freq * dt
                        val sample = when (v.kind) {
                            // Crisp realistic multi-surface footsteps
                            VoiceKind.STEP_STONE -> {
                                val thump = sin(2.0 * PI * v.phase * (1.0 - t * 0.65)).toFloat() * exp(-t * 14f)
                                val grit = (white - stepLp) * exp(-t * 11f) * 0.45f
                                (thump * 0.72f + grit) * v.gain
                            }
                            VoiceKind.STEP_DIRT -> {
                                val thump = sin(2.0 * PI * v.phase * (0.85 - t * 0.4)).toFloat() * exp(-t * 12f)
                                val rustle = stepLp * sin(t * PI).toFloat() * 0.85f
                                (thump * 0.45f + rustle) * v.gain
                            }
                            VoiceKind.STEP_METAL -> {
                                val clang = (sin(2.0 * PI * v.phase) * 0.55 + sin(2.0 * PI * v.phase * 2.71) * 0.35).toFloat() * exp(-t * 9f)
                                val click = (white - stepLp) * exp(-t * 24f) * 0.55f
                                (clang + click) * v.gain
                            }
                            VoiceKind.STEP_BIO -> {
                                val squelch = sin(2.0 * PI * v.phase * (0.6 + sin(t * 28.0) * 0.35)).toFloat() * sin(t * PI).toFloat()
                                (squelch * 0.65f + stepLp * 0.55f) * v.gain
                            }

                            // Distinct enemy sound signatures
                            VoiceKind.ENEMY_ALIEN -> {
                                val mod = 1.0 + 0.42 * sin(t * 38.0)
                                val chirp = sin(2.0 * PI * v.phase * mod).toFloat()
                                val harmonic = sin(2.0 * PI * v.phase * mod * 1.9).toFloat() * 0.35f
                                (chirp * 0.7f + harmonic) * env * v.gain
                            }
                            VoiceKind.ENEMY_ZOMBIE -> {
                                val rasp = sin(2.0 * PI * v.phase * (0.88 - t * 0.25 + 0.12 * sin(t * 42.0))).toFloat()
                                (rasp * 0.55f + stepLp * 0.45f) * sin(t * PI).toFloat() * v.gain
                            }
                            VoiceKind.ENEMY_VAMPIRE -> {
                                val hiss = (white - stepLp) * 0.62f
                                val shriek = sin(2.0 * PI * v.phase * (1.2 - t * 0.55)).toFloat() * 0.48f
                                (hiss + shriek) * env * v.gain
                            }
                            VoiceKind.ENEMY_REAPER -> {
                                val bell = sin(2.0 * PI * v.phase).toFloat() * 0.6f + sin(2.0 * PI * v.phase * 2.41).toFloat() * 0.35f
                                val wind = windLp * 0.5f
                                (bell + wind) * env * v.gain
                            }
                            VoiceKind.ENEMY_DEMON -> {
                                val roar = sin(2.0 * PI * v.phase * (1.0 - t * 0.3 + 0.18 * sin(t * 31.0))).toFloat()
                                val sub = sin(PI * v.phase).toFloat() * 0.55f
                                (roar * 0.6f + sub + stepLp * 0.28f) * env * v.gain
                            }
                            VoiceKind.ENEMY_MONSTER -> {
                                val stomp = sin(2.0 * PI * v.phase * (1.1 - t * 0.7)).toFloat() * exp(-t * 5f)
                                (stomp * 0.85f + stepLp * 0.4f) * v.gain
                            }
                            VoiceKind.ENEMY_WRAITH -> {
                                val wobble = sin(2.0 * PI * v.phase * (1.0 + 0.09 * sin(t * 18.0))).toFloat()
                                wobble * env * v.gain
                            }
                            VoiceKind.ENEMY_MIMIC -> {
                                // Double snapping jaws!
                                val snap1 = exp(-t * 28f)
                                val snap2 = if (t > 0.38f) exp(-(t - 0.38f) * 28f) else 0f
                                val jaw = (white * 0.65f + sin(2.0 * PI * v.phase).toFloat() * 0.55f) * (snap1 + snap2)
                                jaw * v.gain
                            }

                            // Weapons & Magic
                            VoiceKind.GUN_PLASMA -> {
                                val zap = sin(2.0 * PI * v.phase * (1.4 - t * 1.15)).toFloat()
                                (zap * 0.85f + white * 0.12f) * exp(-t * 8f) * v.gain
                            }
                            VoiceKind.GUN_SHOTGUN -> {
                                val boom = sin(2.0 * PI * v.phase * (1.0 - t * 0.72)).toFloat() * exp(-t * 9f)
                                val blast = (white * 0.75f + stepLp * 0.35f) * exp(-t * 7f)
                                (boom * 0.6f + blast * 0.65f) * v.gain
                            }
                            VoiceKind.CROSSBOW -> {
                                val twang = sin(2.0 * PI * v.phase * (1.3 - t * 0.5)).toFloat() * exp(-t * 14f)
                                (twang * 0.75f + (white - stepLp) * exp(-t * 24f) * 0.35f) * v.gain
                            }
                            VoiceKind.MAGIC_CAST -> {
                                val chime1 = sin(2.0 * PI * v.phase * (1.0 + t * 1.4)).toFloat()
                                val chime2 = sin(2.0 * PI * v.phase * 1.5 * (1.0 + t * 0.9)).toFloat()
                                (chime1 * 0.55f + chime2 * 0.45f) * sin(t * PI).toFloat() * v.gain
                            }
                            VoiceKind.POTION -> {
                                val rise = sin(2.0 * PI * v.phase * (0.8 + t * 0.9)).toFloat()
                                rise * sin(t * PI).toFloat() * v.gain
                            }
                            VoiceKind.TICK -> sin(2.0 * PI * v.phase).toFloat() * exp(-t * 20f) * v.gain

                            VoiceKind.FLARE -> {
                                val sweep = sin(2.0 * PI * (v.phase * (1.0 + t * 1.8))).toFloat()
                                (sweep * 0.5f + white * 0.22f) * env * v.gain
                            }
                            VoiceKind.STRIKE -> (white * 0.55f + sin(2.0 * PI * v.phase * (1.3 - t * 0.7)).toFloat() * 0.45f) * env * v.gain
                            VoiceKind.HIT -> (sin(2.0 * PI * v.phase * (1.0 - t * 0.45)).toFloat() * 0.8f + white * 0.2f) * env * v.gain
                            VoiceKind.DOOR -> (sin(2.0 * PI * v.phase).toFloat() * 0.65f + windLp * 0.35f) * env * v.gain
                            VoiceKind.PORTAL_ACTIVATE -> {
                                val f1 = sin(2.0 * PI * v.phase * (1.0 + t * 1.1)).toFloat()
                                val f2 = sin(2.0 * PI * v.phase * 1.5 * (1.0 + t * 0.8)).toFloat()
                                (f1 * 0.55f + f2 * 0.45f) * env * v.gain
                            }
                            VoiceKind.PORTAL_WARP -> {
                                val f1 = sin(2.0 * PI * v.phase * (1.6 - t * 1.1)).toFloat()
                                val f2 = sin(2.0 * PI * v.phase * 2.02).toFloat()
                                (f1 * 0.5f + f2 * 0.35f + white * 0.15f) * env * v.gain
                            }
                            VoiceKind.TREASURE -> {
                                val note = when {
                                    t < 0.28f -> 1.0
                                    t < 0.56f -> 1.25
                                    else -> 1.5
                                }
                                (sin(2.0 * PI * v.phase * note) * 0.7 + sin(2.0 * PI * v.phase * note * 2.0) * 0.3).toFloat() * env * v.gain
                            }
                            VoiceKind.HEAL -> {
                                val n = if (t < 0.4f) 1.0 else 1.25
                                sin(2.0 * PI * v.phase * n).toFloat() * env * v.gain
                            }
                            VoiceKind.UPGRADE -> {
                                val n = when {
                                    t < 0.3f -> 1.0
                                    t < 0.6f -> 1.333
                                    else -> 1.5
                                }
                                sin(2.0 * PI * v.phase * n).toFloat() * env * v.gain
                            }
                            VoiceKind.DEATH -> sin(2.0 * PI * v.phase * (1.0 - t * 0.55)).toFloat() * env * v.gain
                        }

                        val lGain = ((1f - v.pan) * 0.5f).coerceIn(0.12f, 1f)
                        val rGain = ((1f + v.pan) * 0.5f).coerceIn(0.12f, 1f)
                        left += sample * lGain * sfxVol
                        right += sample * rGain * sfxVol
                        vi--
                    }

                    pcm[f * 2] = (left.coerceIn(-0.98f, 0.98f) * 32000f).toInt().toShort()
                    pcm[f * 2 + 1] = (right.coerceIn(-0.98f, 0.98f) * 32000f).toInt().toShort()
                }

                track.write(pcm, 0, pcm.size)
            }
        } catch (_: Throwable) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }
}

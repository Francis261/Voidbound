package com.example.game.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.model.GameSettings
import com.example.game.model.PlanetId
import com.example.game.model.TreasureRarity
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight real-time procedural stereo audio engine using Android AudioTrack.
 * Generates planet-specific ambient soundscapes (wind, low drones, cave resonance) and
 * positional stereo SFX (creatures heard before they are seen, footsteps, doors, portals, chimes).
 */
class AudioEngine {

    private val sampleRate = 22050
    private var thread: Thread? = null
    @Volatile private var running = false
    @Volatile private var paused = false

    @Volatile private var ambienceEnabled = true
    @Volatile private var sfxEnabled = true
    @Volatile private var currentPlanet: PlanetId = PlanetId.FORGOTTEN_FRONTIER
    @Volatile private var inRoom: Boolean = false
    @Volatile private var threatIntensity: Float = 0f

    private class Voice(
        var kind: VoiceKind = VoiceKind.STEP,
        var age: Float = 0f,
        var duration: Float = 0.2f,
        var pan: Float = 0f, // -1 left, +1 right
        var freq: Float = 220f,
        var gain: Float = 0.3f,
        var phase: Double = 0.0,
    )

    private enum class VoiceKind {
        STEP,
        FLARE,
        STRIKE,
        HIT,
        DOOR,
        PORTAL_ACTIVATE,
        PORTAL_WARP,
        TREASURE,
        CREATURE,
        WRAITH_HUM,
        HEAL,
        DEATH,
        UPGRADE,
    }

    private val pendingVoices = ArrayDeque<Voice>(24)
    private val voiceLock = Any()

    fun updateSettings(settings: GameSettings) {
        ambienceEnabled = settings.ambienceEnabled
        sfxEnabled = settings.sfxEnabled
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
            if (pendingVoices.size >= 16) pendingVoices.removeFirst()
            pendingVoices.addLast(
                Voice(kind = kind, duration = duration, pan = pan.coerceIn(-1f, 1f), freq = freq, gain = gain)
            )
        }
    }

    fun playFootstep(surfaceHard: Boolean) {
        val base = if (surfaceHard) 150f + Random.nextFloat() * 45f else 95f + Random.nextFloat() * 25f
        enqueue(VoiceKind.STEP, 0.08f, (Random.nextFloat() - 0.5f) * 0.25f, base, 0.14f)
    }

    fun playFlare() = enqueue(VoiceKind.FLARE, 0.65f, 0f, 380f, 0.34f)
    fun playStrike() = enqueue(VoiceKind.STRIKE, 0.22f, 0f, 220f, 0.28f)
    fun playHit(playerHurt: Boolean) =
        enqueue(VoiceKind.HIT, if (playerHurt) 0.32f else 0.18f, 0f, if (playerHurt) 82f else 170f, if (playerHurt) 0.38f else 0.26f)
    fun playDoor() = enqueue(VoiceKind.DOOR, 0.6f, 0f, 75f, 0.32f)
    fun playPortalActivate() = enqueue(VoiceKind.PORTAL_ACTIVATE, 1.35f, 0f, 146f, 0.4f)
    fun playPortalWarp() = enqueue(VoiceKind.PORTAL_WARP, 0.9f, 0f, 260f, 0.38f)
    fun playHeal() = enqueue(VoiceKind.HEAL, 0.55f, 0f, 392f, 0.25f)
    fun playUpgrade() = enqueue(VoiceKind.UPGRADE, 0.48f, 0f, 440f, 0.28f)
    fun playDeath() = enqueue(VoiceKind.DEATH, 1.2f, 0f, 92f, 0.36f)
    fun playWraithHum(pan: Float) = enqueue(VoiceKind.WRAITH_HUM, 0.55f, pan, 138f, 0.22f)

    fun playCreatureCue(pan: Float, deep: Boolean) {
        val freq = if (deep) 68f + Random.nextFloat() * 18f else 210f + Random.nextFloat() * 90f
        enqueue(VoiceKind.CREATURE, if (deep) 0.52f else 0.26f, pan, freq, if (deep) 0.28f else 0.18f)
    }

    fun playTreasure(rarity: TreasureRarity) {
        val base = when (rarity) {
            TreasureRarity.COMMON -> 523f
            TreasureRarity.RARE -> 587f
            TreasureRarity.EPIC -> 659f
            TreasureRarity.MYTHIC -> 784f
        }
        enqueue(VoiceKind.TREASURE, 0.62f, 0f, base, 0.30f)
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
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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

        val activeVoices = ArrayList<Voice>(16)
        var dronePhase1 = 0.0
        var dronePhase2 = 0.0
        var lfoPhase = 0.0
        var windLp = 0f
        var noiseState = 0x1234567
        val dt = 1f / sampleRate

        try {
            track.play()
            while (running) {
                if (paused) {
                    Thread.sleep(45)
                    continue
                }

                synchronized(voiceLock) {
                    while (pendingVoices.isNotEmpty() && activeVoices.size < 16) {
                        activeVoices.add(pendingVoices.removeFirst())
                    }
                }

                val planet = currentPlanet
                val baseFreq = when (planet) {
                    PlanetId.FORGOTTEN_FRONTIER -> 55.0
                    PlanetId.HOLLOW_DEPTHS -> 46.25
                    PlanetId.LOST_CIVILIZATION -> 61.74
                    PlanetId.DEMONIC_REALM -> 41.2
                }
                val fifthRatio = if (planet == PlanetId.DEMONIC_REALM) 1.4142 else 1.498
                val roomMuffle = if (inRoom) 0.52f else 1.0f
                val threat = threatIntensity

                for (f in 0 until chunkFrames) {
                    var left = 0f
                    var right = 0f

                    // Fast xorshift noise
                    noiseState = noiseState xor (noiseState shl 13)
                    noiseState = noiseState xor (noiseState ushr 17)
                    noiseState = noiseState xor (noiseState shl 5)
                    val white = ((noiseState and 0xFFFF) / 32768f) - 1f

                    if (ambienceEnabled) {
                        lfoPhase += 0.14 * dt
                        val swell = (0.65 + 0.35 * sin(2.0 * PI * lfoPhase)).toFloat()
                        val throb = (1f + threat * 0.55f * sin(2.0 * PI * lfoPhase * 12.0)).toFloat()

                        dronePhase1 += baseFreq * (1.0 + threat * 0.04) * dt
                        dronePhase2 += baseFreq * fifthRatio * dt
                        val drone = (sin(2.0 * PI * dronePhase1) * 0.55 + sin(2.0 * PI * dronePhase2) * 0.32).toFloat()

                        // Filtered atmospheric wind
                        windLp += (white - windLp) * (if (inRoom) 0.015f else 0.04f)
                        val wind = windLp * swell * roomMuffle * 0.32f

                        // Low heartbeat pulse when danger is very close
                        val heart = if (threat > 0.35f) {
                            val pulse = sin(2.0 * PI * (lfoPhase * 9.5))
                            (if (pulse > 0.88) (pulse - 0.88) * 6.0 else 0.0).toFloat() *
                                sin(2.0 * PI * dronePhase1 * 1.1).toFloat() * threat * 0.26f
                        } else 0f

                        val ambMix = (drone * 0.075f * throb + wind + heart)
                        left += ambMix * (0.94f + 0.06f * swell)
                        right += ambMix * (0.94f - 0.06f * swell)
                    }

                    // Mix active SFX voices with stereo panning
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
                            VoiceKind.STEP -> (1f - t) * (1f - t)
                            VoiceKind.PORTAL_ACTIVATE -> sin(t * PI).toFloat()
                            VoiceKind.FLARE -> (1f - t) * (0.35f + 0.65f * (1f - (t * 2f).coerceAtMost(1f)))
                            else -> (1f - t)
                        }

                        v.phase += v.freq * dt
                        val sample = when (v.kind) {
                            VoiceKind.STEP -> (white * 0.55f + sin(2.0 * PI * v.phase).toFloat() * 0.45f) * env * v.gain
                            VoiceKind.FLARE -> {
                                val sweep = sin(2.0 * PI * (v.phase * (1.0 + t * 1.8))).toFloat()
                                (sweep * 0.5f + white * 0.22f) * env * v.gain
                            }
                            VoiceKind.STRIKE -> (white * 0.6f + sin(2.0 * PI * v.phase * (1.3 - t * 0.7)).toFloat() * 0.4f) * env * v.gain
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
                            VoiceKind.CREATURE -> {
                                val growl = sin(2.0 * PI * v.phase * (1.0 + 0.18 * sin(t * 24.0))).toFloat()
                                (growl * 0.65f + white * 0.22f) * env * v.gain
                            }
                            VoiceKind.WRAITH_HUM -> {
                                val wobble = sin(2.0 * PI * v.phase * (1.0 + 0.08 * sin(t * 18.0))).toFloat()
                                wobble * env * v.gain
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
                        left += sample * lGain
                        right += sample * rGain
                        vi--
                    }

                    // Soft clip
                    pcm[f * 2] = (left.coerceIn(-0.98f, 0.98f) * 32000f).toInt().toShort()
                    pcm[f * 2 + 1] = (right.coerceIn(-0.98f, 0.98f) * 32000f).toInt().toShort()
                }

                track.write(pcm, 0, pcm.size)
            }
        } catch (_: Throwable) {
            // Gracefully ignore audio teardown exceptions
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }
}

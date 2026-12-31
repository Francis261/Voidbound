package com.example.game.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.game.model.BiomeStyle
import com.example.game.model.DoorDef
import com.example.game.model.EnemyEntity
import com.example.game.model.EnemyState
import com.example.game.model.EnemyType
import com.example.game.model.LevelHazard
import com.example.game.model.LootBoxStyle
import com.example.game.model.MerchantDef
import com.example.game.model.PetType
import com.example.game.model.PlanetId
import com.example.game.model.PortalDef
import com.example.game.model.PropDef
import com.example.game.model.PropKind
import com.example.game.model.ShrineDef
import com.example.game.model.TileType
import com.example.game.model.TreasureDef
import com.example.game.model.TreasureKind
import com.example.game.model.WorldArea
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Distinct multi-biome 2.5D Canvas renderer for VOIDBOUND.
 * Renders 10 visibly unique environments (starfield glass floors in Space Station,
 * hazard strips in Sci-Fi Lab, velvet carpets in Vampire Castle, organic bio-hive walls, etc.),
 * 13 custom enemy designs, loot box mimics with drag tentacles, companion pets, projectiles,
 * magic arcs, and rising magma / toxic fog hazards.
 */
class GameRenderer(
    private val lightingEngine: LightingEngine,
) {
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val rect = RectF()
    private val path = Path()
    private val portalGlows = ArrayList<Triple<Float, Float, Int>>(4)

    fun render(canvas: Canvas, engine: GameEngine, width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        val area = engine.currentArea
        val zoom = engine.viewZoom
        val ts = area.tileSize

        val sxOff = if (engine.shakeMag > 0.2f) (Random.nextFloat() - 0.5f) * engine.shakeMag * 2f else 0f
        val syOff = if (engine.shakeMag > 0.2f) (Random.nextFloat() - 0.5f) * engine.shakeMag * 2f else 0f
        val camX = engine.camX + sxOff
        val camY = engine.camY + syOff

        canvas.drawColor(Color.rgb(5, 7, 14))

        canvas.save()
        canvas.scale(zoom, zoom)
        canvas.translate(-camX, -camY)

        val minTx = floor(camX / ts).toInt().coerceAtLeast(0)
        val maxTx = floor((camX + width / zoom) / ts).toInt().coerceAtMost(area.width - 1)
        val minTy = floor(camY / ts).toInt().coerceAtLeast(0)
        val maxTy = floor((camY + height / zoom) / ts).toInt().coerceAtMost(area.height - 1)

        // 1. Distinct biome floor tiles
        drawFloorTiles(canvas, area, minTx, maxTx, minTy, maxTy, engine.elapsedTime)

        // 2. Doors & shrines
        for (door in area.doors) drawDoor(canvas, door, door.isLocked && !engine.openedDoorIds.contains(door.id), engine.elapsedTime)
        for (shrine in area.shrines) drawShrine(canvas, shrine, engine.elapsedTime)

        // 3. Portals
        portalGlows.clear()
        for (portal in area.portals) {
            val active = engine.unlockedPortalIds.contains(portal.id)
            drawPortal(canvas, portal, active, engine.elapsedTime)
            if (active) {
                portalGlows.add(Triple(portal.x, portal.y, if (portal.isFinalAscension) Color.rgb(255, 212, 108) else Color.rgb(71, 224, 255)))
            }
        }

        // 4. Walls & Pillars styled per biome
        drawWallsAndPillars(canvas, area, minTx, maxTx, minTy, maxTy)

        // 5. Props
        val viewMinX = camX - 90f
        val viewMaxX = camX + width / zoom + 90f
        val viewMinY = camY - 90f
        val viewMaxY = camY + height / zoom + 90f
        for (prop in area.props) {
            if (prop.x < viewMinX || prop.x > viewMaxX || prop.y < viewMinY || prop.y > viewMaxY) continue
            drawProp(canvas, prop, area.planetId, engine.elapsedTime)
        }

        // 6. Treasures & mystery loot boxes
        for (t in area.treasures) {
            if (engine.collectedTreasureIds.contains(t.id)) continue
            if (t.x < viewMinX || t.x > viewMaxX || t.y < viewMinY || t.y > viewMaxY) continue
            drawTreasure(canvas, t, engine.elapsedTime)
        }

        // 7. Mimic tentacle drag tether!
        engine.grabbingMimic?.let { m ->
            if (!m.dead) drawMimicTether(canvas, m, engine.playerX, engine.playerY, engine.elapsedTime)
        }

        // 7b. Hooded camp merchant NPCs
        for (m in area.merchants) {
            if (m.x < viewMinX || m.x > viewMaxX || m.y < viewMinY || m.y > viewMaxY) continue
            drawMerchant(canvas, m, engine.elapsedTime)
        }

        // 8. Enemies
        for (e in engine.enemies) {
            if (e.x < viewMinX || e.x > viewMaxX || e.y < viewMinY || e.y > viewMaxY) continue
            drawEnemy(canvas, e, engine.elapsedTime)
        }

        // 9. Companion Pet & Player
        if (engine.equippedPet != PetType.NONE) drawPet(canvas, engine)
        drawPlayer(canvas, engine)

        // 10. Particles under darkness
        drawParticles(canvas, engine, emissiveOnly = false)

        // 11. Rising magma world-space wave (glows fiercely!)
        if (area.hazard == LevelHazard.RISING_LAVA) {
            drawRisingLava(canvas, area, engine.lavaLineY, camX, width / zoom, engine.elapsedTime)
        }

        canvas.restore()

        // 12. Real-time raycasted darkness & dynamic lightmap
        lightingEngine.renderLighting(
            screenCanvas = canvas,
            screenWidth = width,
            screenHeight = height,
            camX = camX,
            camY = camY,
            zoom = zoom,
            area = area,
            lampX = engine.lampWorldX,
            lampY = engine.lampWorldY,
            facingAngle = engine.facingAngle,
            lampRadius = engine.effectiveLampRadius,
            lampCoreColor = engine.effectiveLampCoreColor,
            lampMidColor = engine.effectiveLampMidColor,
            lampIntensity = engine.effectiveLampIntensity,
            flareBoost = engine.flareTimer,
            timeSec = engine.elapsedTime,
            highPrecision = engine.settings.highPrecisionLighting && !engine.settings.performanceMode,
            extraActivePortals = portalGlows,
        )

        // 13. Post-darkness emissive pass: projectiles, lightning, eyes, radar pings, floating texts
        canvas.save()
        canvas.scale(zoom, zoom)
        canvas.translate(-camX, -camY)

        drawBossTelegraphs(canvas, engine)
        drawProjectiles(canvas, engine)
        drawLightningArcs(canvas, engine)
        drawParticles(canvas, engine, emissiveOnly = true)
        if (engine.equippedPet != PetType.NONE) drawPetGlow(canvas, engine)
        drawEmissiveCreatureEyesAndRadar(canvas, engine)
        drawTreasureSensePings(canvas, engine)
        drawPortalEmissiveCore(canvas, engine)
        drawFloatingTexts(canvas, engine)

        canvas.restore()

        // 14. Screen-space atmosphere, toxic fog veil, storm flash, countdown pulse
        drawScreenAtmosphere(canvas, engine, width, height)
    }

    private fun drawFloorTiles(canvas: Canvas, area: WorldArea, minTx: Int, maxTx: Int, minTy: Int, maxTy: Int, time: Float) {
        val ts = area.tileSize
        val planet = area.planetId
        for (ty in minTy..maxTy) {
            for (tx in minTx..maxTx) {
                val tile = area.tiles[ty * area.width + tx]
                if (tile == TileType.WALL) continue

                val x = tx * ts
                val y = ty * ts
                val hash = abs(tx * 73856093 xor ty * 19349663) and 0xFF

                val color = when (tile) {
                    TileType.PATH -> tintColor(planet.groundAltColor, 1.15f)
                    TileType.MOSS_FLOOR -> tintColor(planet.groundBaseColor, 0.94f)
                    TileType.RUNE_FLOOR -> tintColor(planet.groundAltColor, 1.08f)
                    TileType.METAL_FLOOR -> Color.rgb(44, 54, 66)
                    TileType.CARPET -> Color.rgb(122, 22, 42)
                    TileType.GLASS_SPACE -> Color.rgb(8, 12, 26)
                    TileType.HAZARD_STRIP -> Color.rgb(46, 52, 58)
                    TileType.BIO_FLOOR -> Color.rgb(42, 28, 56)
                    TileType.WATER_OR_FISSURE -> when (planet.biome) {
                        BiomeStyle.MAGMA_CORE, BiomeStyle.DEMONIC_CITADEL -> Color.rgb(196, 54, 24)
                        BiomeStyle.ALIEN_HIVE -> Color.rgb(66, 132, 42)
                        BiomeStyle.SCIFI_LAB -> Color.rgb(22, 118, 112)
                        BiomeStyle.VAMPIRE_CASTLE -> Color.rgb(108, 16, 34)
                        else -> Color.rgb(20, 56, 86)
                    }
                    else -> if (hash % 2 == 0) planet.groundBaseColor else tintColor(planet.groundBaseColor, 1.07f)
                }

                fillPaint.color = color
                canvas.drawRect(x, y, x + ts + 0.5f, y + ts + 0.5f, fillPaint)

                when (tile) {
                    TileType.METAL_FLOOR -> {
                        strokePaint.color = Color.argb(90, 14, 18, 24)
                        strokePaint.strokeWidth = 2.2f
                        canvas.drawRect(x + 2f, y + 2f, x + ts - 2f, y + ts - 2f, strokePaint)
                        fillPaint.color = Color.argb(85, 130, 165, 188)
                        canvas.drawCircle(x + 8f, y + 8f, 2f, fillPaint)
                        canvas.drawCircle(x + ts - 8f, y + 8f, 2f, fillPaint)
                        canvas.drawCircle(x + 8f, y + ts - 8f, 2f, fillPaint)
                        canvas.drawCircle(x + ts - 8f, y + ts - 8f, 2f, fillPaint)
                    }
                    TileType.HAZARD_STRIP -> {
                        fillPaint.color = Color.argb(140, 240, 190, 42)
                        canvas.drawRect(x, y, x + ts, y + 6f, fillPaint)
                        canvas.drawRect(x, y + ts - 6f, x + ts, y + ts, fillPaint)
                        strokePaint.color = Color.argb(120, 18, 18, 20)
                        strokePaint.strokeWidth = 5f
                        canvas.drawLine(x + 8f, y + 6f, x + 28f, y + ts - 6f, strokePaint)
                        canvas.drawLine(x + 36f, y + 6f, x + 56f, y + ts - 6f, strokePaint)
                    }
                    TileType.CARPET -> {
                        strokePaint.color = Color.argb(120, 242, 194, 96)
                        strokePaint.strokeWidth = 2f
                        canvas.drawLine(x + 6f, y, x + 6f, y + ts, strokePaint)
                        canvas.drawLine(x + ts - 6f, y, x + ts - 6f, y + ts, strokePaint)
                        if ((tx + ty) % 2 == 0) {
                            fillPaint.color = Color.argb(55, 255, 206, 112)
                            drawDiamond(canvas, x + ts * 0.5f, y + ts * 0.5f, 9f, 11f)
                        }
                    }
                    TileType.GLASS_SPACE -> {
                        // Deep space viewport floor revealing stars beneath your boots!
                        val twinkle = (140 + sin(time * 3f + hash) * 90).toInt().coerceIn(40, 240)
                        fillPaint.color = Color.argb(twinkle, 210, 232, 255)
                        canvas.drawCircle(x + (hash % 46) + 9f, y + ((hash * 7) % 46) + 9f, 1.8f, fillPaint)
                        if (hash % 3 == 0) {
                            fillPaint.color = Color.argb((twinkle * 0.7f).toInt().coerceIn(0, 255), 112, 192, 255)
                            canvas.drawCircle(x + ((hash * 3) % 42) + 11f, y + ((hash * 5) % 42) + 11f, 2.4f, fillPaint)
                        }
                        strokePaint.color = Color.argb(65, 92, 152, 230)
                        strokePaint.strokeWidth = 1.6f
                        canvas.drawRect(x + 1f, y + 1f, x + ts - 1f, y + ts - 1f, strokePaint)
                    }
                    TileType.BIO_FLOOR -> {
                        val pulse = 1f + sin(time * 2.4f + hash) * 0.14f
                        fillPaint.color = Color.argb(72, 158, 248, 92)
                        canvas.drawCircle(x + (hash % 30) + 17f, y + ((hash * 5) % 30) + 17f, 6f * pulse, fillPaint)
                        strokePaint.color = Color.argb(60, 128, 68, 172)
                        strokePaint.strokeWidth = 2f
                        canvas.drawLine(x, y + ts * 0.4f, x + ts, y + ts * 0.65f, strokePaint)
                    }
                    TileType.MOSS_FLOOR -> {
                        fillPaint.color = Color.argb(65, Color.red(planet.accentGlowColor), Color.green(planet.accentGlowColor), Color.blue(planet.accentGlowColor))
                        canvas.drawCircle(x + (hash % 30) + 16f, y + ((hash * 7) % 30) + 16f, 7f, fillPaint)
                    }
                    TileType.RUNE_FLOOR -> {
                        strokePaint.color = Color.argb(56, Color.red(planet.accentGlowColor), Color.green(planet.accentGlowColor), Color.blue(planet.accentGlowColor))
                        strokePaint.strokeWidth = 1.6f
                        canvas.drawRect(x + 8f, y + 8f, x + ts - 8f, y + ts - 8f, strokePaint)
                        if ((tx + ty) % 3 == 0) canvas.drawCircle(x + ts * 0.5f, y + ts * 0.5f, 12f, strokePaint)
                    }
                    TileType.WATER_OR_FISSURE -> {
                        val rip = sin(time * 2.6f + tx + ty) * 6f
                        strokePaint.color = if (planet.biome == BiomeStyle.MAGMA_CORE || planet.biome == BiomeStyle.DEMONIC_CITADEL)
                            Color.argb(175, 255, 198, 62) else Color.argb(115, 132, 232, 255)
                        strokePaint.strokeWidth = 2.6f
                        canvas.drawLine(x + 8f, y + ts * 0.5f + rip, x + ts - 8f, y + ts * 0.45f - rip * 0.5f, strokePaint)
                    }
                    TileType.PATH -> {
                        strokePaint.color = Color.argb(40, 0, 0, 0)
                        strokePaint.strokeWidth = 1.8f
                        canvas.drawRect(x + 4f, y + 4f, x + ts - 4f, y + ts - 4f, strokePaint)
                    }
                    else -> {
                        if (hash % 3 == 0) {
                            strokePaint.color = Color.argb(36, 0, 0, 0)
                            strokePaint.strokeWidth = 1.5f
                            val cx = x + (hash % 24) + 12f
                            val cy = y + ((hash * 5) % 24) + 12f
                            canvas.drawLine(cx, cy, cx + 14f, cy + 7f, strokePaint)
                        }
                    }
                }
            }
        }
    }

    private fun drawWallsAndPillars(canvas: Canvas, area: WorldArea, minTx: Int, maxTx: Int, minTy: Int, maxTy: Int) {
        val ts = area.tileSize
        val planet = area.planetId
        val faceH = 16f
        for (ty in minTy..maxTy) {
            for (tx in minTx..maxTx) {
                val tile = area.tiles[ty * area.width + tx]
                if (!TileType.blocksLight(tile)) continue
                val x = tx * ts
                val y = ty * ts
                if (tile == TileType.PILLAR) {
                    fillPaint.color = Color.argb(115, 0, 0, 0)
                    canvas.drawRoundRect(x + 6f, y + 14f, x + ts - 2f, y + ts + 4f, 10f, 10f, fillPaint)
                    fillPaint.color = planet.wallFaceColor
                    canvas.drawRoundRect(x + 8f, y + 18f, x + ts - 8f, y + ts - 4f, 6f, 6f, fillPaint)
                    fillPaint.color = tintColor(planet.wallTopColor, 1.18f)
                    canvas.drawRoundRect(x + 6f, y + 4f, x + ts - 6f, y + ts - 18f, 6f, 6f, fillPaint)
                    strokePaint.color = Color.argb(72, Color.red(planet.accentGlowColor), Color.green(planet.accentGlowColor), Color.blue(planet.accentGlowColor))
                    strokePaint.strokeWidth = 1.8f
                    canvas.drawRoundRect(x + 8f, y + 6f, x + ts - 8f, y + ts - 20f, 4f, 4f, strokePaint)
                } else {
                    val southOpen = ty + 1 < area.height && !TileType.blocksLight(area.tiles[(ty + 1) * area.width + tx])
                    if (southOpen) {
                        fillPaint.color = planet.wallTopColor
                        canvas.drawRect(x, y, x + ts + 0.5f, y + ts - faceH, fillPaint)
                        fillPaint.color = planet.wallFaceColor
                        canvas.drawRect(x, y + ts - faceH, x + ts + 0.5f, y + ts + 0.5f, fillPaint)
                        strokePaint.color = if (planet.biome == BiomeStyle.SCIFI_LAB || planet.biome == BiomeStyle.SPACE_STATION)
                            Color.argb(115, Color.red(planet.accentGlowColor), Color.green(planet.accentGlowColor), Color.blue(planet.accentGlowColor))
                        else Color.argb(65, 255, 255, 255)
                        strokePaint.strokeWidth = 1.8f
                        canvas.drawLine(x, y + ts - faceH, x + ts, y + ts - faceH, strokePaint)
                        fillPaint.color = Color.argb(78, 0, 0, 0)
                        canvas.drawRect(x, y + ts, x + ts, y + ts + 8f, fillPaint)
                    } else {
                        fillPaint.color = tintColor(planet.wallTopColor, 0.85f)
                        canvas.drawRect(x, y, x + ts + 0.5f, y + ts + 0.5f, fillPaint)
                    }
                }
            }
        }
    }

    private fun drawProp(canvas: Canvas, prop: PropDef, planet: PlanetId, time: Float) {
        val x = prop.x; val y = prop.y; val s = prop.scale
        when (prop.kind) {
            PropKind.CRYO_POD -> {
                fillPaint.color = Color.rgb(52, 66, 80)
                canvas.drawRoundRect(x - 14f * s, y - 24f * s, x + 14f * s, y + 14f * s, 10f, 10f, fillPaint)
                fillPaint.color = Color.argb(190, 62, 232, 240)
                canvas.drawRoundRect(x - 9f * s, y - 18f * s, x + 9f * s, y + 6f * s, 7f, 7f, fillPaint)
            }
            PropKind.SERVER_RACK -> {
                fillPaint.color = Color.rgb(36, 44, 54)
                canvas.drawRoundRect(x - 16f * s, y - 20f * s, x + 16f * s, y + 12f * s, 4f, 4f, fillPaint)
                for (i in 0..2) {
                    val blink = if ((time * 4f + i + prop.seed).toInt() % 2 == 0) Color.rgb(72, 255, 168) else Color.rgb(255, 92, 92)
                    fillPaint.color = blink
                    canvas.drawCircle(x - 8f + i * 8f, y - 10f + (i % 2) * 8f, 2.5f, fillPaint)
                }
            }
            PropKind.IRON_CAGE -> {
                strokePaint.color = Color.rgb(88, 92, 102)
                strokePaint.strokeWidth = 3f
                canvas.drawRoundRect(x - 16f * s, y - 18f * s, x + 16f * s, y + 14f * s, 4f, 4f, strokePaint)
                for (i in -1..1) canvas.drawLine(x + i * 8f, y - 18f * s, x + i * 8f, y + 14f * s, strokePaint)
            }
            PropKind.SARCOPHAGUS -> {
                fillPaint.color = Color.rgb(66, 56, 68)
                canvas.drawRoundRect(x - 14f * s, y - 20f * s, x + 14f * s, y + 18f * s, 5f, 5f, fillPaint)
                strokePaint.color = Color.rgb(188, 52, 78)
                strokePaint.strokeWidth = 2f
                canvas.drawLine(x, y - 12f * s, x, y + 10f * s, strokePaint)
                canvas.drawLine(x - 6f * s, y - 4f * s, x + 6f * s, y - 4f * s, strokePaint)
            }
            PropKind.BLOOD_FOUNTAIN -> {
                fillPaint.color = Color.rgb(68, 62, 72)
                canvas.drawCircle(x, y, 20f * s, fillPaint)
                fillPaint.color = Color.rgb(168, 22, 46)
                canvas.drawCircle(x, y, 14f * s, fillPaint)
            }
            PropKind.MUSHROOM_RING -> {
                for (i in 0..3) {
                    val a = i * 1.57f
                    val mx = x + cos(a) * 11f * s
                    val my = y + sin(a) * 8f * s
                    fillPaint.color = Color.rgb(198, 184, 152)
                    canvas.drawRect(mx - 2f, my, mx + 2f, my + 7f, fillPaint)
                    fillPaint.color = Color.rgb(104, 240, 178)
                    canvas.drawCircle(mx, my, 6f * s, fillPaint)
                }
            }
            PropKind.GRAVESTONE -> {
                fillPaint.color = Color.rgb(92, 96, 102)
                canvas.drawRoundRect(x - 10f * s, y - 16f * s, x + 10f * s, y + 10f * s, 8f, 8f, fillPaint)
                strokePaint.color = Color.rgb(42, 46, 52)
                strokePaint.strokeWidth = 2f
                canvas.drawLine(x, y - 9f * s, x, y + 2f * s, strokePaint)
                canvas.drawLine(x - 4f * s, y - 4f * s, x + 4f * s, y - 4f * s, strokePaint)
            }
            PropKind.ALIEN_EGG -> {
                val throb = 1f + sin(time * 3f + prop.seed) * 0.08f
                fillPaint.color = Color.rgb(66, 86, 48)
                canvas.drawOval(x - 11f * s * throb, y - 15f * s * throb, x + 11f * s * throb, y + 11f * s, fillPaint)
                fillPaint.color = Color.rgb(164, 255, 86)
                canvas.drawCircle(x, y - 4f, 3.5f, fillPaint)
            }
            PropKind.SOLAR_PANEL -> {
                fillPaint.color = Color.rgb(28, 62, 118)
                canvas.drawRect(x - 20f * s, y - 12f * s, x + 20f * s, y + 10f * s, fillPaint)
                strokePaint.color = Color.rgb(118, 188, 255)
                strokePaint.strokeWidth = 1.5f
                canvas.drawRect(x - 20f * s, y - 12f * s, x + 20f * s, y + 10f * s, strokePaint)
                canvas.drawLine(x, y - 12f * s, x, y + 10f * s, strokePaint)
            }
            PropKind.LAVA_VENT -> {
                fillPaint.color = Color.rgb(46, 26, 22)
                canvas.drawCircle(x, y, 16f * s, fillPaint)
                val fl = 8f + sin(time * 7f + prop.seed) * 3f
                fillPaint.color = Color.rgb(255, 112, 32)
                canvas.drawCircle(x, y, fl * s, fillPaint)
            }
            PropKind.ALIEN_FERN -> {
                strokePaint.strokeWidth = 5f * s; strokePaint.strokeCap = Paint.Cap.ROUND
                for (i in 0..4) {
                    val ang = i * 1.25f + 0.2f
                    strokePaint.color = if (i % 2 == 0) Color.rgb(52, 152, 108) else Color.rgb(34, 108, 78)
                    canvas.drawLine(x, y, x + cos(ang) * 18f * s, y + sin(ang) * 12f * s, strokePaint)
                }
            }
            PropKind.CRYSTAL_CLUSTER -> {
                fillPaint.color = Color.argb(65, Color.red(planet.accentGlowColor), Color.green(planet.accentGlowColor), Color.blue(planet.accentGlowColor))
                canvas.drawCircle(x, y, 22f * s, fillPaint)
                fillPaint.color = planet.accentGlowColor
                drawDiamond(canvas, x - 6f, y - 6f, 7f * s, 14f * s)
                fillPaint.color = tintColor(planet.accentGlowColor, 1.3f)
                drawDiamond(canvas, x + 5f, y - 10f, 8f * s, 18f * s)
            }
            PropKind.BRAZIER_STAND -> {
                fillPaint.color = Color.rgb(52, 46, 44)
                canvas.drawCircle(x, y, 13f * s, fillPaint)
                val fl = 8f + sin(time * 8f + prop.seed) * 2.5f
                fillPaint.color = Color.rgb(255, 138, 44)
                canvas.drawCircle(x, y - 2f, fl * s, fillPaint)
            }
            PropKind.TERMINAL_CONSOLE -> {
                fillPaint.color = Color.rgb(42, 50, 62)
                canvas.drawRoundRect(x - 18f * s, y - 14f * s, x + 18f * s, y + 12f * s, 5f, 5f, fillPaint)
                fillPaint.color = Color.argb((150 + sin(time * 4f + prop.seed) * 55).toInt().coerceIn(80, 230), 71, 210, 240)
                canvas.drawRect(x - 12f * s, y - 9f * s, x + 12f * s, y + 1f * s, fillPaint)
            }
            PropKind.CARVED_OBELISK -> {
                fillPaint.color = planet.wallTopColor
                canvas.drawRoundRect(x - 10f * s, y - 26f * s, x + 10f * s, y + 10f * s, 4f, 4f, fillPaint)
                strokePaint.color = planet.accentGlowColor; strokePaint.strokeWidth = 2f
                canvas.drawLine(x, y - 18f * s, x, y + 2f * s, strokePaint)
            }
            PropKind.DEAD_TREE -> {
                strokePaint.color = Color.rgb(44, 38, 36); strokePaint.strokeWidth = 6f * s; strokePaint.strokeCap = Paint.Cap.ROUND
                canvas.drawLine(x, y + 8f, x, y - 20f * s, strokePaint)
                strokePaint.strokeWidth = 3.5f * s
                canvas.drawLine(x, y - 8f * s, x - 14f * s, y - 22f * s, strokePaint)
                canvas.drawLine(x, y - 12f * s, x + 15f * s, y - 24f * s, strokePaint)
            }
            PropKind.BONE_PILE, PropKind.FLOOR_SKELETON -> {
                strokePaint.color = Color.rgb(196, 186, 168); strokePaint.strokeWidth = 3f * s
                canvas.drawLine(x - 10f, y - 4f, x + 10f, y + 6f, strokePaint)
                canvas.drawLine(x - 9f, y + 6f, x + 9f, y - 5f, strokePaint)
                fillPaint.color = Color.rgb(212, 204, 184)
                canvas.drawCircle(x, y - 6f, 5.5f * s, fillPaint)
            }
            PropKind.BANNER_POLE -> {
                strokePaint.color = Color.rgb(92, 82, 72); strokePaint.strokeWidth = 3.5f
                canvas.drawLine(x, y + 10f, x, y - 28f * s, strokePaint)
                val wave = sin(time * 2.4f + prop.seed) * 4f
                fillPaint.color = planet.accentGlowColor
                path.reset()
                path.moveTo(x, y - 26f * s); path.lineTo(x + 18f * s + wave, y - 21f * s)
                path.lineTo(x + 14f * s + wave * 0.7f, y - 6f * s); path.lineTo(x, y - 9f * s)
                path.close(); canvas.drawPath(path, fillPaint)
            }
            else -> {
                fillPaint.color = planet.wallFaceColor
                canvas.drawCircle(x - 6f, y + 3f, 8f * s, fillPaint)
                fillPaint.color = planet.wallTopColor
                canvas.drawCircle(x + 6f, y - 3f, 6f * s, fillPaint)
            }
        }
    }

    private fun drawDoor(canvas: Canvas, door: DoorDef, locked: Boolean, time: Float) {
        val x = door.x; val y = door.y
        fillPaint.color = Color.rgb(34, 38, 48)
        canvas.drawRoundRect(x - 28f, y - 24f, x + 28f, y + 22f, 8f, 8f, fillPaint)
        fillPaint.color = when {
            door.isExit -> Color.rgb(42, 68, 78)
            locked -> Color.rgb(52, 26, 48)
            else -> Color.rgb(66, 52, 38)
        }
        canvas.drawRoundRect(x - 20f, y - 18f, x + 20f, y + 16f, 5f, 5f, fillPaint)
        val glow = if (locked) Color.rgb(198, 108, 255) else if (door.isExit) Color.rgb(112, 224, 240) else Color.rgb(255, 198, 92)
        val pulse = (140 + sin(time * 3.4f) * 65).toInt().coerceIn(60, 255)
        strokePaint.color = Color.argb(pulse, Color.red(glow), Color.green(glow), Color.blue(glow))
        strokePaint.strokeWidth = 2.8f
        canvas.drawRoundRect(x - 21f, y - 19f, x + 21f, y + 17f, 6f, 6f, strokePaint)
        fillPaint.color = glow
        if (locked) {
            canvas.drawCircle(x, y - 3f, 6f, fillPaint)
            canvas.drawRect(x - 2.5f, y + 1f, x + 2.5f, y + 9f, fillPaint)
        } else {
            drawDiamond(canvas, x, y - 1f, 7f, 9f)
        }
    }

    private fun drawShrine(canvas: Canvas, shrine: ShrineDef, time: Float) {
        val x = shrine.x; val y = shrine.y
        val pulse = 1f + sin(time * 2.8f) * 0.1f
        fillPaint.color = Color.argb(55, 255, 206, 98)
        canvas.drawCircle(x, y, 30f * pulse, fillPaint)
        fillPaint.color = Color.rgb(62, 56, 50)
        canvas.drawCircle(x, y, 18f, fillPaint)
        strokePaint.color = Color.rgb(255, 206, 98); strokePaint.strokeWidth = 2.4f
        canvas.drawCircle(x, y, 18f, strokePaint)
        fillPaint.color = Color.rgb(255, 232, 168)
        drawDiamond(canvas, x, y - 4f + sin(time * 3f) * 2.5f, 7f, 11f)
    }

    private fun drawMerchant(canvas: Canvas, m: MerchantDef, time: Float) {
        val x = m.x; val y = m.y
        val pulse = 1f + sin(time * 2.2f) * 0.08f
        // Warm camp lantern aura
        fillPaint.color = Color.argb(48, 255, 196, 86)
        canvas.drawCircle(x, y, 42f * pulse, fillPaint)
        // Small wooden potion stall table
        fillPaint.color = Color.rgb(78, 52, 34)
        canvas.drawRoundRect(x - 22f, y + 6f, x + 22f, y + 20f, 4f, 4f, fillPaint)
        // Glowing potion vials on stall
        fillPaint.color = Color.rgb(86, 238, 178)
        canvas.drawCircle(x - 10f, y + 8f, 3.5f, fillPaint)
        fillPaint.color = Color.rgb(71, 212, 255)
        canvas.drawCircle(x, y + 8f, 3.5f, fillPaint)
        fillPaint.color = Color.rgb(255, 186, 72)
        canvas.drawCircle(x + 10f, y + 8f, 3.5f, fillPaint)
        // Hooded traveler silhouette
        fillPaint.color = Color.rgb(34, 42, 58)
        canvas.drawOval(x - 13f, y - 16f, x + 13f, y + 10f, fillPaint)
        fillPaint.color = Color.rgb(58, 72, 98)
        canvas.drawCircle(x, y - 13f, 9f, fillPaint)
        fillPaint.color = Color.rgb(255, 224, 148)
        canvas.drawCircle(x - 3f, y - 13f, 1.8f, fillPaint)
        canvas.drawCircle(x + 3f, y - 13f, 1.8f, fillPaint)
        // Tiny hanging lantern
        fillPaint.color = Color.rgb(255, 226, 132)
        canvas.drawCircle(x + 18f, y - 8f + sin(time * 3f) * 1.5f, 4.5f, fillPaint)
    }

    private fun drawBossTelegraphs(canvas: Canvas, engine: GameEngine) {
        for (e in engine.enemies) {
            if (e.dead || e.bossTelegraphTimer <= 0f) continue
            val maxDur = if (e.bossPhase == 2) 0.95f else 1.2f
            val prog = (1f - e.bossTelegraphTimer / maxDur).coerceIn(0f, 1f)
            val r = e.bossTelegraphRadius
            val c = e.type.accentColor
            // Outer warning ring
            strokePaint.color = Color.argb((180 + (prog * 70)).toInt().coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))
            strokePaint.strokeWidth = 3.5f + prog * 3f
            canvas.drawCircle(e.bossTelegraphX, e.bossTelegraphY, r, strokePaint)
            // Expanding inner danger fill showing exact impact moment
            fillPaint.color = Color.argb((38 + prog * 95).toInt().coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))
            canvas.drawCircle(e.bossTelegraphX, e.bossTelegraphY, r * prog, fillPaint)
        }
    }

    private fun drawPortal(canvas: Canvas, portal: PortalDef, active: Boolean, time: Float) {
        val x = portal.x; val y = portal.y
        fillPaint.color = Color.rgb(38, 42, 54)
        canvas.drawOval(x - 56f, y - 22f, x + 56f, y + 34f, fillPaint)
        strokePaint.color = if (active) Color.rgb(71, 224, 255) else Color.rgb(92, 98, 118); strokePaint.strokeWidth = 2.5f
        canvas.drawOval(x - 52f, y - 18f, x + 52f, y + 30f, strokePaint)
        fillPaint.color = Color.rgb(52, 58, 72)
        canvas.drawRoundRect(x - 58f, y - 54f, x - 34f, y + 20f, 6f, 6f, fillPaint)
        canvas.drawRoundRect(x + 34f, y - 54f, x + 58f, y + 20f, 6f, 6f, fillPaint)
        canvas.drawRoundRect(x - 62f, y - 62f, x + 62f, y - 44f, 6f, 6f, fillPaint)
        if (active) {
            val vc = if (portal.isFinalAscension) Color.rgb(255, 200, 88) else Color.rgb(71, 224, 255)
            fillPaint.shader = RadialGradient(x, y - 10f, 44f, intArrayOf(Color.WHITE, vc, Color.TRANSPARENT), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(x, y - 10f, 44f, fillPaint)
            fillPaint.shader = null
        } else {
            fillPaint.color = Color.argb(175, 10, 12, 20)
            canvas.drawOval(x - 32f, y - 40f, x + 32f, y + 18f, fillPaint)
        }
    }

    private fun drawLootBoxVisual(canvas: Canvas, x: Float, y: Float, style: LootBoxStyle, openJaws: Boolean, time: Float) {
        val wobble = if (!openJaws && sin(time * 3.1f + x * 0.05f) > 0.90f) 1.5f else 0f
        fillPaint.color = Color.argb(95, 0, 0, 0)
        canvas.drawRoundRect(x - 17f, y - 8f, x + 19f, y + 18f, 4f, 4f, fillPaint)
        val bodyCol = when (style) {
            LootBoxStyle.WOODEN_CRATE -> Color.rgb(112, 72, 38)
            LootBoxStyle.TECH_POD -> Color.rgb(54, 72, 92)
            LootBoxStyle.CURSED_COFFIN -> Color.rgb(62, 24, 38)
            LootBoxStyle.GOLD_CHEST -> Color.rgb(148, 102, 28)
        }
        val trimCol = when (style) {
            LootBoxStyle.WOODEN_CRATE -> Color.rgb(212, 168, 72)
            LootBoxStyle.TECH_POD -> Color.rgb(71, 232, 255)
            LootBoxStyle.CURSED_COFFIN -> Color.rgb(232, 68, 92)
            LootBoxStyle.GOLD_CHEST -> Color.rgb(255, 224, 112)
        }
        fillPaint.color = bodyCol
        canvas.drawRoundRect(x - 16f + wobble, y - 14f, x + 16f + wobble, y + 13f, 5f, 5f, fillPaint)
        strokePaint.color = trimCol; strokePaint.strokeWidth = 2.6f
        canvas.drawRoundRect(x - 16f + wobble, y - 14f, x + 16f + wobble, y + 13f, 5f, 5f, strokePaint)
        if (openJaws) {
            fillPaint.color = Color.rgb(22, 6, 14)
            canvas.drawRect(x - 13f, y - 5f, x + 13f, y + 6f, fillPaint)
            fillPaint.color = Color.rgb(248, 238, 210)
            for (tx in -2..2) canvas.drawCircle(x + tx * 5f, y - 4f, 2.5f, fillPaint)
        } else {
            fillPaint.color = trimCol
            canvas.drawCircle(x + wobble, y, 3.5f, fillPaint)
        }
    }

    private fun drawTreasure(canvas: Canvas, t: TreasureDef, time: Float) {
        val bob = if (t.kind == TreasureKind.LOOT_BOX) 0f else sin(time * 3.4f + t.x * 0.05f) * 4f
        val x = t.x; val y = t.y + bob
        val color = t.rarity.colorInt

        if (t.kind == TreasureKind.LOOT_BOX) {
            drawLootBoxVisual(canvas, x, y, t.boxStyle, openJaws = false, time = time)
            return
        }

        fillPaint.color = Color.argb(65, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawCircle(x, y, 22f, fillPaint)
        when (t.kind) {
            TreasureKind.STAR_SHARD -> {
                fillPaint.color = color; drawDiamond(canvas, x, y, 13f, 20f)
                fillPaint.color = Color.WHITE; drawDiamond(canvas, x, y, 6f, 10f)
            }
            TreasureKind.KEY_SIGIL -> {
                strokePaint.color = color; strokePaint.strokeWidth = 3.5f
                canvas.drawCircle(x - 4f, y - 2f, 7f, strokePaint)
                canvas.drawLine(x + 3f, y - 2f, x + 14f, y - 2f, strokePaint)
            }
            TreasureKind.POTION_SPEED -> {
                fillPaint.color = Color.rgb(71, 228, 255)
                canvas.drawCircle(x, y + 3f, 9f, fillPaint)
                fillPaint.color = Color.WHITE
                canvas.drawRect(x - 3f, y - 10f, x + 3f, y - 3f, fillPaint)
            }
            TreasureKind.POTION_OIL -> {
                fillPaint.color = Color.rgb(255, 208, 72)
                canvas.drawCircle(x, y + 3f, 9f, fillPaint)
                fillPaint.color = Color.WHITE
                canvas.drawRect(x - 3f, y - 10f, x + 3f, y - 3f, fillPaint)
            }
            TreasureKind.WEAPON_DROP, TreasureKind.MAGIC_SCROLL, TreasureKind.PET_EGG -> {
                fillPaint.color = color; drawDiamond(canvas, x, y, 12f, 16f)
                fillPaint.color = Color.WHITE; canvas.drawCircle(x, y, 4.5f, fillPaint)
            }
            else -> {
                fillPaint.color = Color.rgb(255, 208, 82)
                canvas.drawCircle(x - 3f, y + 2f, 7f, fillPaint)
                canvas.drawCircle(x + 4f, y - 3f, 7f, fillPaint)
            }
        }
    }

    private fun drawMimicTether(canvas: Canvas, mimic: EnemyEntity, px: Float, py: Float, time: Float) {
        val midX = (mimic.x + px) * 0.5f + sin(time * 22f) * 8f
        val midY = (mimic.y + py) * 0.5f + cos(time * 22f) * 8f
        path.reset()
        path.moveTo(mimic.x, mimic.y)
        path.quadTo(midX, midY, px, py)
        strokePaint.color = Color.rgb(218, 52, 86)
        strokePaint.strokeWidth = 7f
        strokePaint.strokeCap = Paint.Cap.ROUND
        canvas.drawPath(path, strokePaint)
        strokePaint.color = Color.rgb(255, 132, 162)
        strokePaint.strokeWidth = 2.5f
        canvas.drawPath(path, strokePaint)
    }

    private fun drawEnemy(canvas: Canvas, e: EnemyEntity, time: Float) {
        val alpha = (e.fadeAlpha * 255).toInt().coerceIn(0, 255)
        val x = e.x; val y = e.y; val r = e.type.radius
        val flash = e.hitFlash > 0.1f

        if (e.type == EnemyType.UMBRAL_MIMIC) {
            drawLootBoxVisual(canvas, x, y, e.boxStyle, openJaws = e.state != EnemyState.DISGUISED, time = time)
            return
        }

        val visFactor = if (e.type == EnemyType.SHADOW_STALKER && e.lightExposure < 0.15f) 0.45f else 1f
        val a = (alpha * visFactor).toInt().coerceIn(0, 255)
        val bodyCol = if (flash) Color.WHITE else Color.argb(a, Color.red(e.type.bodyColor), Color.green(e.type.bodyColor), Color.blue(e.type.bodyColor))
        val accentCol = if (flash) Color.rgb(255, 240, 180) else Color.argb(a, Color.red(e.type.accentColor), Color.green(e.type.accentColor), Color.blue(e.type.accentColor))
        val bob = sin(e.animTime * 6f) * 3f

        fillPaint.color = Color.argb((110 * e.fadeAlpha).toInt().coerceIn(0, 255), 0, 0, 0)
        canvas.drawOval(x - r, y + r * 0.35f, x + r, y + r * 1.1f, fillPaint)

        when (e.type) {
            EnemyType.ALIEN_DRONE -> {
                fillPaint.color = bodyCol
                canvas.drawOval(x - r * 1.15f, y - r * 0.65f + bob, x + r * 1.15f, y + r * 0.65f + bob, fillPaint)
                strokePaint.color = accentCol; strokePaint.strokeWidth = 2.6f
                canvas.drawOval(x - r * 1.15f, y - r * 0.65f + bob, x + r * 1.15f, y + r * 0.65f + bob, strokePaint)
                fillPaint.color = accentCol
                canvas.drawCircle(x, y - 4f + bob, r * 0.38f, fillPaint)
            }
            EnemyType.ZOMBIE -> {
                fillPaint.color = bodyCol
                canvas.drawRoundRect(x - r * 0.7f, y - r * 0.5f + bob, x + r * 0.7f, y + r * 0.9f, 6f, 6f, fillPaint)
                fillPaint.color = Color.argb(a, 108, 138, 92)
                canvas.drawCircle(x, y - r * 0.65f + bob, r * 0.55f, fillPaint)
                strokePaint.color = Color.argb(a, 108, 138, 92); strokePaint.strokeWidth = 5f
                canvas.drawLine(x - r * 0.65f, y, x - r * 1.1f, y - 6f + bob, strokePaint)
                canvas.drawLine(x + r * 0.65f, y, x + r * 1.1f, y - 6f + bob, strokePaint)
            }
            EnemyType.VAMPIRE -> {
                val wing = sin(e.animTime * 11f) * 8f
                fillPaint.color = bodyCol
                path.reset()
                path.moveTo(x, y - r * 0.8f + bob)
                path.lineTo(x + r * 1.45f, y - r * 0.3f + wing)
                path.lineTo(x + r * 0.85f, y + r)
                path.lineTo(x, y + r * 0.5f)
                path.lineTo(x - r * 0.85f, y + r)
                path.lineTo(x - r * 1.45f, y - r * 0.3f + wing)
                path.close(); canvas.drawPath(path, fillPaint)
                fillPaint.color = accentCol
                canvas.drawCircle(x, y - r * 0.6f + bob, r * 0.48f, fillPaint)
            }
            EnemyType.SOUL_REAPER -> {
                val floatY = y - 6f + sin(e.animTime * 3.5f) * 6f
                fillPaint.color = bodyCol
                path.reset()
                path.moveTo(x, floatY - r * 1.1f)
                path.lineTo(x + r * 0.85f, floatY + r * 1.0f)
                path.lineTo(x, floatY + r * 0.7f)
                path.lineTo(x - r * 0.85f, floatY + r * 1.0f)
                path.close(); canvas.drawPath(path, fillPaint)
                // Giant glowing crescent scythe!
                strokePaint.color = Color.rgb(180, 198, 224); strokePaint.strokeWidth = 3f
                canvas.drawLine(x + r * 0.7f, floatY - r * 1.2f, x - r * 0.4f, floatY + r, strokePaint)
                strokePaint.color = accentCol; strokePaint.strokeWidth = 5f
                canvas.drawArc(x + r * 0.1f, floatY - r * 1.4f, x + r * 1.55f, floatY - r * 0.2f, 200f, 160f, false, strokePaint)
            }
            EnemyType.LAB_MUTANT -> {
                fillPaint.color = bodyCol
                canvas.drawRoundRect(x - r, y - r * 0.8f + bob, x + r, y + r * 0.9f, 9f, 9f, fillPaint)
                fillPaint.color = accentCol
                canvas.drawCircle(x - r * 0.55f, y - 4f + bob, 6f, fillPaint)
                canvas.drawCircle(x + r * 0.55f, y - 6f + bob, 5f, fillPaint)
            }
            EnemyType.VAMPIRE_LORD -> {
                val hover = sin(e.animTime * 4f) * 6f
                // Huge bat-cape silhouette + crown
                fillPaint.color = if (e.bossPhase == 2) Color.rgb(122, 16, 38) else bodyCol
                path.reset()
                path.moveTo(x, y - r * 1.15f + hover)
                path.lineTo(x + r * 1.55f, y - r * 0.2f + hover)
                path.lineTo(x + r * 1.1f, y + r * 0.9f + hover)
                path.lineTo(x, y + r * 0.55f + hover)
                path.lineTo(x - r * 1.1f, y + r * 0.9f + hover)
                path.lineTo(x - r * 1.55f, y - r * 0.2f + hover)
                path.close(); canvas.drawPath(path, fillPaint)
                fillPaint.color = accentCol
                drawDiamond(canvas, x, y - r * 1.15f + hover, 9f, 13f)
                strokePaint.color = accentCol; strokePaint.strokeWidth = 3f
                canvas.drawCircle(x, y + hover, r * (0.6f + if (e.bossPhase == 2) 0.3f else 0f), strokePaint)
            }
            EnemyType.LAB_OVERMIND -> {
                val pulse = sin(e.animTime * 4.5f) * 4f
                // Armored bio-core with orbiting cyan node ring
                fillPaint.color = bodyCol
                canvas.drawCircle(x, y, r + pulse * 0.4f, fillPaint)
                strokePaint.color = accentCol; strokePaint.strokeWidth = 3.5f
                canvas.drawCircle(x, y, r * 1.25f, strokePaint)
                for (i in 0..3) {
                    val a = e.animTime * (if (e.bossPhase == 2) 3.2f else 1.8f) + i * 1.57f
                    fillPaint.color = if (e.bossPhase == 2) Color.rgb(255, 92, 118) else accentCol
                    canvas.drawCircle(x + cos(a) * r * 1.25f, y + sin(a) * r * 1.25f, 7f, fillPaint)
                }
                fillPaint.color = Color.WHITE
                canvas.drawCircle(x, y, r * 0.35f, fillPaint)
            }
            EnemyType.DEMON, EnemyType.VOIDBOUND_ARCHON, EnemyType.OBSIDIAN_SENTINEL -> {
                val isBoss = e.type == EnemyType.VOIDBOUND_ARCHON
                val hover = if (isBoss) sin(e.animTime * 2.8f) * 5f else 0f
                if (isBoss && e.bossPhase == 2) {
                    strokePaint.color = Color.argb(170, 255, 76, 68); strokePaint.strokeWidth = 4f
                    canvas.drawCircle(x, y + hover, r * 1.38f + sin(e.animTime * 6f) * 5f, strokePaint)
                }
                fillPaint.color = bodyCol
                canvas.drawRoundRect(x - r, y - r + hover, x + r, y + r * 0.85f + hover, 10f, 10f, fillPaint)
                fillPaint.color = accentCol
                drawDiamond(canvas, x, y + hover, r * 0.42f, r * 0.5f)
                strokePaint.color = accentCol; strokePaint.strokeWidth = if (isBoss) 6f else 4f
                canvas.drawLine(x - r * 0.55f, y - r * 0.75f + hover, x - r * 1.15f, y - r * 1.5f + hover, strokePaint)
                canvas.drawLine(x + r * 0.55f, y - r * 0.75f + hover, x + r * 1.15f, y - r * 1.5f + hover, strokePaint)
            }
            else -> {
                fillPaint.color = bodyCol
                canvas.drawOval(x - r, y - r * 0.8f + bob, x + r, y + r * 0.8f + bob, fillPaint)
                fillPaint.color = accentCol
                canvas.drawCircle(x, y - 4f + bob, r * 0.36f, fillPaint)
            }
        }

        if (!e.dead && !e.isBossOrUnique && e.hp < e.maxHp) {
            val bw = r * 1.8f
            val frac = (e.hp / e.maxHp).coerceIn(0f, 1f)
            fillPaint.color = Color.argb(180, 10, 12, 18)
            canvas.drawRect(x - bw * 0.5f, y - r - 12f, x + bw * 0.5f, y - r - 7f, fillPaint)
            fillPaint.color = Color.rgb(235, 76, 94)
            canvas.drawRect(x - bw * 0.5f, y - r - 12f, x - bw * 0.5f + bw * frac, y - r - 7f, fillPaint)
        }
    }

    private fun drawPet(canvas: Canvas, engine: GameEngine) {
        val x = engine.petX; val y = engine.petY + sin(engine.elapsedTime * 5f) * 4f
        val c = engine.equippedPet.colorInt
        fillPaint.color = c
        canvas.drawCircle(x, y, if (engine.equippedPet == PetType.SHADOW_WOLF) 10f else 8f, fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawCircle(x, y - 1f, 3.5f, fillPaint)
    }

    private fun drawPetGlow(canvas: Canvas, engine: GameEngine) {
        val x = engine.petX; val y = engine.petY + sin(engine.elapsedTime * 5f) * 4f
        val c = engine.equippedPet.colorInt
        fillPaint.color = Color.argb(85, Color.red(c), Color.green(c), Color.blue(c))
        canvas.drawCircle(x, y, 22f, fillPaint)
    }

    private fun drawPlayer(canvas: Canvas, engine: GameEngine) {
        val x = engine.playerX; val y = engine.playerY; val facing = engine.facingAngle
        val bob = sin(engine.walkAnimPhase * 2f) * if (engine.isMoving) 3.5f else 1.2f

        fillPaint.color = Color.argb(120, 0, 0, 0)
        canvas.drawOval(x - 18f, y + 6f, x + 18f, y + 20f, fillPaint)

        if (engine.flareTimer > 0.05f) {
            strokePaint.color = Color.argb((engine.flareTimer * 180).toInt().coerceIn(0, 255), 255, 232, 158)
            strokePaint.strokeWidth = 6f * engine.flareTimer + 2f
            canvas.drawCircle(engine.lampWorldX, engine.lampWorldY, 36f + (1f - engine.flareTimer) * 290f, strokePaint)
        }
        if (engine.spellNovaTimer > 0.05f) {
            val sc = engine.equippedSpell.colorInt
            strokePaint.color = Color.argb((engine.spellNovaTimer * 220).toInt().coerceIn(0, 255), Color.red(sc), Color.green(sc), Color.blue(sc))
            strokePaint.strokeWidth = 10f * engine.spellNovaTimer + 2f
            canvas.drawCircle(x, y, 28f + (1f - engine.spellNovaTimer) * 200f, strokePaint)
        }

        val stride = if (engine.isMoving) sin(engine.walkAnimPhase) * 7f else 0f
        fillPaint.color = Color.rgb(34, 38, 48)
        canvas.drawCircle(x - 6f, y + 10f + stride * 0.6f, 5.5f, fillPaint)
        canvas.drawCircle(x + 6f, y + 10f - stride * 0.6f, 5.5f, fillPaint)

        val trailX = -cos(facing) * (if (engine.isMoving) 16f else 9f)
        val trailY = -sin(facing) * (if (engine.isMoving) 16f else 9f)
        fillPaint.color = if (engine.damageFlash > 0.1f) Color.rgb(255, 132, 132) else Color.rgb(44, 66, 86)
        path.reset()
        path.moveTo(x - 14f, y - 6f + bob); path.lineTo(x + 14f, y - 6f + bob)
        path.lineTo(x + trailX + 12f, y + trailY + 14f); path.lineTo(x + trailX - 12f, y + trailY + 14f)
        path.close(); canvas.drawPath(path, fillPaint)

        fillPaint.color = Color.rgb(92, 68, 44)
        canvas.drawRoundRect(x - 12f, y - 10f + bob, x + 12f, y + 6f + bob, 6f, 6f, fillPaint)
        fillPaint.color = if (engine.damageFlash > 0.1f) Color.WHITE else Color.rgb(58, 78, 96)
        canvas.drawOval(x - 15f, y - 12f + bob, x + 15f, y + 6f + bob, fillPaint)
        fillPaint.color = Color.rgb(38, 52, 66)
        canvas.drawCircle(x, y - 16f + bob, 11.5f, fillPaint)
        fillPaint.color = Color.rgb(112, 232, 250)
        canvas.drawCircle(x + cos(facing) * 5.5f, y - 16f + bob + sin(facing) * 4.5f, 3.2f, fillPaint)

        val lx = engine.lampWorldX; val ly = engine.lampWorldY
        fillPaint.color = Color.rgb(198, 146, 62)
        canvas.drawRoundRect(lx - 6f, ly - 6f, lx + 6f, ly + 8f, 3f, 3f, fillPaint)
        fillPaint.color = engine.effectiveLampCoreColor
        canvas.drawCircle(lx, ly + 1f, 4.5f, fillPaint)

        if (engine.attackAnimTimer > 0.01f && !engine.equippedWeapon.isRanged) {
            val frac = engine.attackAnimTimer / 0.24f
            val deg = Math.toDegrees(engine.attackAngle.toDouble()).toFloat()
            val wc = engine.equippedWeapon.colorInt
            strokePaint.color = Color.argb((frac * 235).toInt().coerceIn(0, 255), Color.red(wc), Color.green(wc), Color.blue(wc))
            strokePaint.strokeWidth = 10f * frac + 2f; strokePaint.strokeCap = Paint.Cap.ROUND
            val r = engine.equippedWeapon.range * 0.72f
            rect.set(x - r, y - r, x + r, y + r)
            canvas.drawArc(rect, deg - 65f, 130f, false, strokePaint)
        }
    }

    private fun drawRisingLava(canvas: Canvas, area: WorldArea, lavaY: Float, camX: Float, viewW: Float, time: Float) {
        val bottomY = area.height * area.tileSize + 200f
        if (lavaY > bottomY) return
        fillPaint.color = Color.argb(235, 224, 58, 16)
        canvas.drawRect(camX - 100f, lavaY, camX + viewW + 100f, bottomY, fillPaint)
        strokePaint.color = Color.rgb(255, 224, 92); strokePaint.strokeWidth = 8f
        val wave = sin(time * 4f) * 6f
        canvas.drawLine(camX - 100f, lavaY + wave, camX + viewW + 100f, lavaY - wave, strokePaint)
    }

    private fun drawProjectiles(canvas: Canvas, engine: GameEngine) {
        for (p in engine.projectiles) {
            if (!p.active) continue
            fillPaint.color = Color.argb(115, Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            canvas.drawCircle(p.x, p.y, p.radius * 2f, fillPaint)
            fillPaint.color = if (p.fromPlayer) Color.WHITE else p.color
            canvas.drawCircle(p.x, p.y, p.radius, fillPaint)
        }
    }

    private fun drawLightningArcs(canvas: Canvas, engine: GameEngine) {
        if (engine.lightningArcTimer <= 0f) return
        strokePaint.color = Color.rgb(122, 238, 255); strokePaint.strokeWidth = 4.5f
        for (seg in engine.lightningArcs) {
            val midX = (seg[0] + seg[2]) * 0.5f + (Random.nextFloat() - 0.5f) * 28f
            val midY = (seg[1] + seg[3]) * 0.5f + (Random.nextFloat() - 0.5f) * 28f
            canvas.drawLine(seg[0], seg[1], midX, midY, strokePaint)
            canvas.drawLine(midX, midY, seg[2], seg[3], strokePaint)
        }
    }

    private fun drawParticles(canvas: Canvas, engine: GameEngine, emissiveOnly: Boolean) {
        for (p in engine.particles) {
            if (!p.active || p.isEmissive != emissiveOnly) continue
            val frac = (p.life / p.maxLife).coerceIn(0f, 1f)
            fillPaint.color = Color.argb((frac * 180f).toInt().coerceIn(0, 255), Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            canvas.drawCircle(p.x, p.y, p.size * (0.5f + frac * 0.5f), fillPaint)
        }
    }

    private fun drawEmissiveCreatureEyesAndRadar(canvas: Canvas, engine: GameEngine) {
        val senseRange = engine.upgrades.creatureDetectRange()
        for (e in engine.enemies) {
            if (e.dead || e.state == EnemyState.DISGUISED) continue
            val d = hypot(e.x - engine.playerX, e.y - engine.playerY)
            if (d < 420f) {
                val alpha = ((1f - d / 420f) * 235f * e.fadeAlpha).toInt().coerceIn(0, 235)
                val ec = e.type.eyeColor
                fillPaint.color = Color.argb(alpha, Color.red(ec), Color.green(ec), Color.blue(ec))
                val spread = if (e.type == EnemyType.VOIDBOUND_ARCHON) 10f else 5.5f
                canvas.drawCircle(e.x - spread, e.y - 6f, if (e.type == EnemyType.VOIDBOUND_ARCHON) 4.2f else 2.6f, fillPaint)
                canvas.drawCircle(e.x + spread, e.y - 6f, if (e.type == EnemyType.VOIDBOUND_ARCHON) 4.2f else 2.6f, fillPaint)
            }
            if (senseRange > 0f && d < senseRange && e.lightExposure < 0.35f) {
                val pulse = ((engine.elapsedTime * 1.8f + abs(e.id.hashCode() % 100) * 0.01f) % 1f).coerceIn(0f, 1f)
                strokePaint.color = Color.argb(((1f - pulse) * 145f).toInt().coerceIn(0, 255), 255, 92, 112)
                strokePaint.strokeWidth = 2.2f
                canvas.drawCircle(e.x, e.y, 12f + pulse * 30f, strokePaint)
            }
        }
    }

    private fun drawTreasureSensePings(canvas: Canvas, engine: GameEngine) {
        val range = engine.upgrades.treasureDetectRange()
        if (range <= 0f) return
        for (t in engine.currentArea.treasures) {
            if (engine.collectedTreasureIds.contains(t.id)) continue
            if (hypot(t.x - engine.playerX, t.y - engine.playerY) > range) continue
            val pulse = ((engine.elapsedTime * 1.4f + abs(t.x * 0.01f)) % 1f).coerceIn(0f, 1f)
            // Treasure Sense warns players with a crimson pulse on Mimic Traps!
            val c = if (t.isMimicTrap) Color.rgb(255, 68, 92) else t.rarity.colorInt
            strokePaint.color = Color.argb(((1f - pulse) * 165f).toInt().coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))
            strokePaint.strokeWidth = 2.4f
            canvas.drawCircle(t.x, t.y, 8f + pulse * 26f, strokePaint)
        }
    }

    private fun drawPortalEmissiveCore(canvas: Canvas, engine: GameEngine) {
        for (p in engine.currentArea.portals) {
            if (!engine.unlockedPortalIds.contains(p.id)) continue
            val c = if (p.isFinalAscension) Color.rgb(255, 224, 132) else Color.rgb(112, 238, 255)
            fillPaint.color = Color.argb(90, Color.red(c), Color.green(c), Color.blue(c))
            canvas.drawCircle(p.x, p.y - 10f, 34f * (0.85f + sin(engine.elapsedTime * 3.5f) * 0.15f), fillPaint)
        }
    }

    private fun drawFloatingTexts(canvas: Canvas, engine: GameEngine) {
        for (ft in engine.floatingTexts) {
            if (!ft.active) continue
            val frac = (ft.life / ft.maxLife).coerceIn(0f, 1f)
            textPaint.textSize = 18f * ft.scale
            textPaint.color = Color.argb((frac * 240f).toInt().coerceIn(0, 255), 0, 0, 0)
            canvas.drawText(ft.text, ft.x + 1.5f, ft.y + 1.5f, textPaint)
            textPaint.color = Color.argb((frac * 255f).toInt().coerceIn(0, 255), Color.red(ft.color), Color.green(ft.color), Color.blue(ft.color))
            canvas.drawText(ft.text, ft.x, ft.y, textPaint)
        }
    }

    private fun drawScreenAtmosphere(canvas: Canvas, engine: GameEngine, width: Int, height: Int) {
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 1f || h <= 1f) return
        val rad = (maxOf(w, h) * 0.72f).coerceAtLeast(1f)

        if (engine.currentArea.hazard == LevelHazard.TOXIC_FOG) {
            fillPaint.color = Color.argb(38, 92, 224, 72)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
        }
        if (engine.stormFlashTimer > 0.05f) {
            fillPaint.color = Color.argb((engine.stormFlashTimer * 150f).toInt().coerceIn(0, 255), 220, 210, 255)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
        }
        if (engine.damageFlash > 0.02f || (engine.currentArea.hazard == LevelHazard.COLLAPSE_TIMER && engine.hazardTimeRemainingSec < 18f)) {
            val pulse = if (engine.damageFlash > 0.02f) engine.damageFlash else (0.35f + sin(engine.elapsedTime * 8f) * 0.25f)
            fillPaint.shader = RadialGradient(w * 0.5f, h * 0.5f, rad, intArrayOf(Color.TRANSPARENT, Color.argb((pulse * 145f).toInt().coerceIn(0, 255), 210, 30, 52)), floatArrayOf(0.45f, 1f), Shader.TileMode.CLAMP)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            fillPaint.shader = null
        }
        if (engine.portalWarpPulse > 0.02f) {
            fillPaint.color = Color.argb((engine.portalWarpPulse * 110f).toInt().coerceIn(0, 255), 92, 232, 255)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
        }

        fillPaint.shader = RadialGradient(w * 0.5f, h * 0.55f, rad, intArrayOf(Color.TRANSPARENT, Color.argb(115, 2, 4, 10)), floatArrayOf(0.55f, 1f), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null

        if (engine.transitionAlpha > 0.01f) {
            fillPaint.color = Color.argb((engine.transitionAlpha * 255f).toInt().coerceIn(0, 255), 4, 6, 13)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
        }
    }

    private fun drawDiamond(canvas: Canvas, cx: Float, cy: Float, hw: Float, hh: Float) {
        path.reset(); path.moveTo(cx, cy - hh); path.lineTo(cx + hw, cy); path.lineTo(cx, cy + hh); path.lineTo(cx - hw, cy); path.close()
        canvas.drawPath(path, fillPaint)
    }

    private fun tintColor(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255),
    )
}

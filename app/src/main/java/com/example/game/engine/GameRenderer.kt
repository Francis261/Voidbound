package com.example.game.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.game.model.DoorDef
import com.example.game.model.EnemyEntity
import com.example.game.model.EnemyState
import com.example.game.model.EnemyType
import com.example.game.model.PlanetId
import com.example.game.model.PortalDef
import com.example.game.model.PropDef
import com.example.game.model.PropKind
import com.example.game.model.ShrineDef
import com.example.game.model.TileType
import com.example.game.model.TreasureDef
import com.example.game.model.TreasureKind
import com.example.game.model.WorldArea
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-craft 2.5D top-down Canvas renderer for VOIDBOUND.
 * Layers:
 * 1. Camera-culled textured terrain tiles (cracks, moss, runes, metal grates, simmering fissures)
 * 2. Beveled 2.5D walls, pillars, and props
 * 3. Doors, Ancient twin-pillar Portals, Lamp Shrines, Treasures
 * 4. Animated enemies & articulated cloaked Explorer with swinging handheld lamp
 * 5. Strike arcs, flare shockwaves, floating particles
 * 6. Dynamic 2D raycasted multiply lightmap + volumetric lamp haze (LightingEngine)
 * 7. Post-darkness emissive pass: gleaming predator eyes, creature/treasure sense pings, floating texts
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

        // Subtle screen shake offset
        val sxOff = if (engine.shakeMag > 0.2f) (Random.nextFloat() - 0.5f) * engine.shakeMag * 2f else 0f
        val syOff = if (engine.shakeMag > 0.2f) (Random.nextFloat() - 0.5f) * engine.shakeMag * 2f else 0f
        val camX = engine.camX + sxOff
        val camY = engine.camY + syOff

        // Fill base opaque void background (crucial for MULTIPLY lightmap compositing)
        canvas.drawColor(Color.rgb(6, 9, 16))

        canvas.save()
        canvas.scale(zoom, zoom)
        canvas.translate(-camX, -camY)

        val minTx = floor(camX / ts).toInt().coerceAtLeast(0)
        val maxTx = floor((camX + width / zoom) / ts).toInt().coerceAtMost(area.width - 1)
        val minTy = floor(camY / ts).toInt().coerceAtLeast(0)
        val maxTy = floor((camY + height / zoom) / ts).toInt().coerceAtMost(area.height - 1)

        // 1. Floor tiles pass (camera-culled!)
        drawFloorTiles(canvas, area, minTx, maxTx, minTy, maxTy, engine.elapsedTime)

        // 2. Doors & Shrines on ground
        for (door in area.doors) {
            val locked = door.isLocked && !engine.openedDoorIds.contains(door.id)
            drawDoor(canvas, door, locked, engine.elapsedTime)
        }
        for (shrine in area.shrines) {
            drawShrine(canvas, shrine, area.planetId, engine.elapsedTime)
        }

        // 3. Portals
        portalGlows.clear()
        for (portal in area.portals) {
            val active = engine.unlockedPortalIds.contains(portal.id)
            drawPortal(canvas, portal, active, engine.elapsedTime)
            if (active) {
                val glow = if (portal.isFinalAscension) Color.rgb(255, 212, 108) else Color.rgb(71, 224, 255)
                portalGlows.add(Triple(portal.x, portal.y, glow))
            }
        }

        // 4. Walls & Pillars with beveled 2.5D top caps and vertical front faces
        drawWallsAndPillars(canvas, area, minTx, maxTx, minTy, maxTy)

        // 5. Environmental props
        val viewMinX = camX - 80f
        val viewMaxX = camX + width / zoom + 80f
        val viewMinY = camY - 80f
        val viewMaxY = camY + height / zoom + 80f
        for (prop in area.props) {
            if (prop.x < viewMinX || prop.x > viewMaxX || prop.y < viewMinY || prop.y > viewMaxY) continue
            drawProp(canvas, prop, area.planetId, engine.elapsedTime)
        }

        // 6. Uncollected Treasures
        for (t in area.treasures) {
            if (engine.collectedTreasureIds.contains(t.id)) continue
            if (t.x < viewMinX || t.x > viewMaxX || t.y < viewMinY || t.y > viewMaxY) continue
            drawTreasure(canvas, t, engine.elapsedTime)
        }

        // 7. Enemies
        for (e in engine.enemies) {
            if (e.x < viewMinX || e.x > viewMaxX || e.y < viewMinY || e.y > viewMaxY) continue
            drawEnemy(canvas, e, engine.elapsedTime)
        }

        // 8. Explorer Player + Attack Arc + Flare Shockwave
        drawPlayer(canvas, engine)

        // 9. World-space particles (under darkness)
        drawParticles(canvas, engine, emissiveOnly = false)

        canvas.restore()

        // 10. REAL 2D RAYCASTED DARKNESS & COLORED MULTIPLY LIGHTMAP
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
            highPrecision = engine.settings.highPrecisionLighting,
            extraActivePortals = portalGlows,
        )

        // 11. POST-DARKNESS EMISSIVE PASS (gleaming monster eyes, magic spores, sense pings, floating texts!)
        canvas.save()
        canvas.scale(zoom, zoom)
        canvas.translate(-camX, -camY)

        drawParticles(canvas, engine, emissiveOnly = true)
        drawEmissiveCreatureEyesAndRadar(canvas, engine)
        drawTreasureSensePings(canvas, engine)
        drawPortalEmissiveCore(canvas, engine)
        drawFloatingTexts(canvas, engine)

        canvas.restore()

        // 12. Subtle atmospheric edge vignette & damage/warp screen overlays
        drawScreenAtmosphere(canvas, engine, width, height)
    }

    private fun drawFloorTiles(
        canvas: Canvas,
        area: WorldArea,
        minTx: Int,
        maxTx: Int,
        minTy: Int,
        maxTy: Int,
        time: Float,
    ) {
        val ts = area.tileSize
        val planet = area.planetId
        for (ty in minTy..maxTy) {
            for (tx in minTx..maxTx) {
                val tile = area.tiles[ty * area.width + tx]
                if (tile == TileType.WALL) continue

                val x = tx * ts
                val y = ty * ts
                val hash = (tx * 73856093 xor ty * 19349663) and 0xFF

                val color = when (tile) {
                    TileType.PATH -> tintColor(planet.groundAltColor, 1.14f)
                    TileType.MOSS_FLOOR -> tintColor(planet.groundBaseColor, 0.96f)
                    TileType.RUNE_FLOOR -> tintColor(planet.groundAltColor, 1.04f)
                    TileType.METAL_FLOOR -> Color.rgb(46, 54, 62)
                    TileType.WATER_OR_FISSURE -> if (planet == PlanetId.DEMONIC_REALM) Color.rgb(168, 42, 34) else Color.rgb(20, 54, 78)
                    else -> if (hash % 2 == 0) planet.groundBaseColor else tintColor(planet.groundBaseColor, 1.06f)
                }

                fillPaint.color = color
                canvas.drawRect(x, y, x + ts + 0.5f, y + ts + 0.5f, fillPaint)

                // Procedural surface micro-detail
                when (tile) {
                    TileType.PATH -> {
                        strokePaint.color = Color.argb(38, 0, 0, 0)
                        strokePaint.strokeWidth = 2f
                        canvas.drawRect(x + 3f, y + 3f, x + ts - 3f, y + ts - 3f, strokePaint)
                        if (hash % 5 == 0) {
                            fillPaint.color = Color.argb(26, 255, 255, 255)
                            canvas.drawCircle(x + ts * 0.35f, y + ts * 0.6f, 3f, fillPaint)
                        }
                    }
                    TileType.MOSS_FLOOR -> {
                        fillPaint.color = Color.argb(65, Color.red(planet.accentGlowColor), Color.green(planet.accentGlowColor), Color.blue(planet.accentGlowColor))
                        canvas.drawCircle(x + (hash % 30) + 16f, y + ((hash * 7) % 30) + 16f, 7f, fillPaint)
                        if (hash % 4 == 0) {
                            canvas.drawCircle(x + ((hash * 3) % 36) + 14f, y + 20f, 4f, fillPaint)
                        }
                    }
                    TileType.RUNE_FLOOR -> {
                        strokePaint.color = Color.argb(46, Color.red(planet.accentGlowColor), Color.green(planet.accentGlowColor), Color.blue(planet.accentGlowColor))
                        strokePaint.strokeWidth = 1.6f
                        canvas.drawRect(x + 8f, y + 8f, x + ts - 8f, y + ts - 8f, strokePaint)
                        if ((tx + ty) % 3 == 0) {
                            canvas.drawCircle(x + ts * 0.5f, y + ts * 0.5f, 11f, strokePaint)
                        }
                    }
                    TileType.METAL_FLOOR -> {
                        strokePaint.color = Color.argb(72, 16, 20, 26)
                        strokePaint.strokeWidth = 2.2f
                        canvas.drawRect(x + 2f, y + 2f, x + ts - 2f, y + ts - 2f, strokePaint)
                        strokePaint.color = Color.argb(35, 160, 210, 230)
                        strokePaint.strokeWidth = 1.2f
                        canvas.drawLine(x + 10f, y + 18f, x + ts - 10f, y + 18f, strokePaint)
                        canvas.drawLine(x + 10f, y + 44f, x + ts - 10f, y + 44f, strokePaint)
                    }
                    TileType.WATER_OR_FISSURE -> {
                        val ripple = (sin(time * 2.5f + tx + ty) * 6f)
                        val hiColor = if (planet == PlanetId.DEMONIC_REALM) Color.argb(145, 255, 146, 56) else Color.argb(100, 120, 224, 255)
                        strokePaint.color = hiColor
                        strokePaint.strokeWidth = 2.4f
                        canvas.drawLine(x + 8f, y + ts * 0.5f + ripple, x + ts - 8f, y + ts * 0.45f - ripple * 0.5f, strokePaint)
                    }
                    else -> {
                        if (hash % 3 == 0) {
                            strokePaint.color = Color.argb(32, 0, 0, 0)
                            strokePaint.strokeWidth = 1.6f
                            val cx = x + (hash % 24) + 12f
                            val cy = y + ((hash * 5) % 24) + 12f
                            canvas.drawLine(cx, cy, cx + 14f, cy + 7f, strokePaint)
                        }
                    }
                }
            }
        }
    }

    private fun drawWallsAndPillars(
        canvas: Canvas,
        area: WorldArea,
        minTx: Int,
        maxTx: Int,
        minTy: Int,
        maxTy: Int,
    ) {
        val ts = area.tileSize
        val planet = area.planetId
        val faceHeight = 16f

        for (ty in minTy..maxTy) {
            for (tx in minTx..maxTx) {
                val tile = area.tiles[ty * area.width + tx]
                if (!TileType.blocksLight(tile)) continue

                val x = tx * ts
                val y = ty * ts

                if (tile == TileType.PILLAR) {
                    // Drop shadow
                    fillPaint.color = Color.argb(110, 0, 0, 0)
                    canvas.drawRoundRect(x + 6f, y + 14f, x + ts - 2f, y + ts + 4f, 10f, 10f, fillPaint)
                    // Vertical front face
                    fillPaint.color = planet.wallFaceColor
                    canvas.drawRoundRect(x + 8f, y + 18f, x + ts - 8f, y + ts - 4f, 6f, 6f, fillPaint)
                    // Top carved cap
                    fillPaint.color = tintColor(planet.wallTopColor, 1.18f)
                    canvas.drawRoundRect(x + 6f, y + 4f, x + ts - 6f, y + ts - 18f, 6f, 6f, fillPaint)
                    // Top highlight bevel
                    strokePaint.color = Color.argb(72, 255, 255, 255)
                    strokePaint.strokeWidth = 1.6f
                    canvas.drawRoundRect(x + 8f, y + 6f, x + ts - 8f, y + ts - 20f, 4f, 4f, strokePaint)
                } else {
                    val southIsOpen = ty + 1 < area.height && !TileType.blocksLight(area.tiles[(ty + 1) * area.width + tx])
                    if (southIsOpen) {
                        // Top cap + tall front face
                        fillPaint.color = planet.wallTopColor
                        canvas.drawRect(x, y, x + ts + 0.5f, y + ts - faceHeight, fillPaint)
                        fillPaint.color = planet.wallFaceColor
                        canvas.drawRect(x, y + ts - faceHeight, x + ts + 0.5f, y + ts + 0.5f, fillPaint)
                        // Edge highlight along cornice
                        strokePaint.color = Color.argb(65, 255, 255, 255)
                        strokePaint.strokeWidth = 1.5f
                        canvas.drawLine(x, y + ts - faceHeight, x + ts, y + ts - faceHeight, strokePaint)
                        // Subtle shadow onto floor
                        fillPaint.color = Color.argb(75, 0, 0, 0)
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
        val x = prop.x
        val y = prop.y
        val s = prop.scale
        when (prop.kind) {
            PropKind.ALIEN_FERN -> {
                val sway = sin(time * 1.8f + prop.seed) * 3f
                fillPaint.color = Color.argb(90, 0, 0, 0)
                canvas.drawOval(x - 16f * s, y - 4f, x + 16f * s, y + 12f * s, fillPaint)
                fillPaint.color = Color.rgb(34, 88, 72)
                for (i in 0..4) {
                    val ang = i * 1.25f + 0.2f
                    val ex = x + cos(ang) * 18f * s + sway * 0.4f
                    val ey = y + sin(ang) * 12f * s
                    canvas.drawLine(x, y, ex, ey, strokePaint.apply {
                        color = if (i % 2 == 0) Color.rgb(52, 138, 108) else Color.rgb(38, 104, 82)
                        strokeWidth = 5f * s
                        strokeCap = Paint.Cap.ROUND
                    })
                }
            }
            PropKind.CRYSTAL_CLUSTER -> {
                fillPaint.color = Color.argb(65, Color.red(planet.accentGlowColor), Color.green(planet.accentGlowColor), Color.blue(planet.accentGlowColor))
                canvas.drawCircle(x, y, 22f * s, fillPaint)
                fillPaint.color = planet.accentGlowColor
                drawDiamond(canvas, x - 6f, y - 6f, 7f * s, 14f * s)
                fillPaint.color = tintColor(planet.accentGlowColor, 1.28f)
                drawDiamond(canvas, x + 5f, y - 10f, 8f * s, 18f * s)
                drawDiamond(canvas, x + 12f, y - 2f, 5f * s, 10f * s)
            }
            PropKind.RUIN_CRATE -> {
                fillPaint.color = Color.argb(95, 0, 0, 0)
                canvas.drawRoundRect(x - 16f * s, y - 10f * s, x + 18f * s, y + 16f * s, 4f, 4f, fillPaint)
                fillPaint.color = Color.rgb(86, 66, 48)
                canvas.drawRoundRect(x - 15f * s, y - 14f * s, x + 15f * s, y + 12f * s, 4f, 4f, fillPaint)
                strokePaint.color = Color.rgb(48, 36, 26)
                strokePaint.strokeWidth = 2.4f
                canvas.drawRoundRect(x - 15f * s, y - 14f * s, x + 15f * s, y + 12f * s, 4f, 4f, strokePaint)
                canvas.drawLine(x - 14f * s, y - 2f * s, x + 14f * s, y - 2f * s, strokePaint)
            }
            PropKind.BRAZIER_STAND -> {
                fillPaint.color = Color.rgb(52, 46, 44)
                canvas.drawCircle(x, y, 13f * s, fillPaint)
                val fl = 8f + sin(time * 8f + prop.seed) * 2.5f
                fillPaint.color = Color.rgb(255, 138, 44)
                canvas.drawCircle(x, y - 2f, fl * s, fillPaint)
                fillPaint.color = Color.rgb(255, 224, 128)
                canvas.drawCircle(x, y - 3f, fl * 0.5f * s, fillPaint)
            }
            PropKind.TERMINAL_CONSOLE -> {
                fillPaint.color = Color.rgb(42, 50, 62)
                canvas.drawRoundRect(x - 18f * s, y - 14f * s, x + 18f * s, y + 12f * s, 5f, 5f, fillPaint)
                val pulse = (145 + sin(time * 4f + prop.seed) * 55).toInt()
                fillPaint.color = Color.argb(pulse, 71, 210, 240)
                canvas.drawRect(x - 12f * s, y - 9f * s, x + 12f * s, y + 1f * s, fillPaint)
            }
            PropKind.CARVED_OBELISK -> {
                fillPaint.color = Color.argb(95, 0, 0, 0)
                canvas.drawOval(x - 15f * s, y + 2f, x + 15f * s, y + 16f * s, fillPaint)
                fillPaint.color = planet.wallTopColor
                canvas.drawRoundRect(x - 10f * s, y - 26f * s, x + 10f * s, y + 10f * s, 4f, 4f, fillPaint)
                strokePaint.color = planet.accentGlowColor
                strokePaint.strokeWidth = 2f
                canvas.drawLine(x, y - 18f * s, x, y + 2f * s, strokePaint)
            }
            PropKind.DEAD_TREE -> {
                strokePaint.color = Color.rgb(44, 38, 36)
                strokePaint.strokeWidth = 6f * s
                strokePaint.strokeCap = Paint.Cap.ROUND
                canvas.drawLine(x, y + 8f, x, y - 20f * s, strokePaint)
                strokePaint.strokeWidth = 3.5f * s
                canvas.drawLine(x, y - 8f * s, x - 14f * s, y - 22f * s, strokePaint)
                canvas.drawLine(x, y - 12f * s, x + 15f * s, y - 24f * s, strokePaint)
            }
            PropKind.BONE_PILE, PropKind.FLOOR_SKELETON -> {
                strokePaint.color = Color.rgb(186, 178, 160)
                strokePaint.strokeWidth = 3f * s
                canvas.drawLine(x - 10f, y - 4f, x + 10f, y + 6f, strokePaint)
                canvas.drawLine(x - 9f, y + 6f, x + 9f, y - 5f, strokePaint)
                fillPaint.color = Color.rgb(206, 198, 178)
                canvas.drawCircle(x, y - 6f, 5.5f * s, fillPaint)
            }
            PropKind.RUBBLE -> {
                fillPaint.color = planet.wallFaceColor
                canvas.drawCircle(x - 6f, y + 3f, 8f * s, fillPaint)
                fillPaint.color = planet.wallTopColor
                canvas.drawCircle(x + 7f, y - 2f, 6f * s, fillPaint)
                canvas.drawCircle(x - 1f, y - 6f, 5f * s, fillPaint)
            }
            PropKind.BANNER_POLE -> {
                strokePaint.color = Color.rgb(92, 82, 72)
                strokePaint.strokeWidth = 3.5f
                canvas.drawLine(x, y + 10f, x, y - 28f * s, strokePaint)
                val wave = sin(time * 2.4f + prop.seed) * 4f
                fillPaint.color = Color.argb(215, Color.red(planet.accentGlowColor) / 2 + 40, Color.green(planet.accentGlowColor) / 2 + 20, Color.blue(planet.accentGlowColor) / 2 + 30)
                path.reset()
                path.moveTo(x, y - 26f * s)
                path.lineTo(x + 18f * s + wave, y - 21f * s)
                path.lineTo(x + 14f * s + wave * 0.7f, y - 6f * s)
                path.lineTo(x, y - 9f * s)
                path.close()
                canvas.drawPath(path, fillPaint)
            }
        }
    }

    private fun drawDoor(canvas: Canvas, door: DoorDef, locked: Boolean, time: Float) {
        val x = door.x
        val y = door.y
        // Doorway frame
        fillPaint.color = Color.rgb(34, 38, 48)
        canvas.drawRoundRect(x - 28f, y - 24f, x + 28f, y + 22f, 8f, 8f, fillPaint)
        // Recessed interior slab
        fillPaint.color = when {
            door.isExit -> Color.rgb(42, 68, 78)
            locked -> Color.rgb(48, 28, 46)
            else -> Color.rgb(66, 52, 38)
        }
        canvas.drawRoundRect(x - 20f, y - 18f, x + 20f, y + 16f, 5f, 5f, fillPaint)

        // Glowing rune seal or open guide chevron
        val glow = if (locked) Color.rgb(198, 108, 255) else if (door.isExit) Color.rgb(112, 224, 240) else Color.rgb(255, 198, 92)
        val pulse = (140 + sin(time * 3.4f) * 65).toInt()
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

    private fun drawShrine(canvas: Canvas, shrine: ShrineDef, planet: PlanetId, time: Float) {
        val x = shrine.x
        val y = shrine.y
        val pulse = 1f + sin(time * 2.8f) * 0.1f
        fillPaint.color = Color.argb(55, 255, 206, 98)
        canvas.drawCircle(x, y, 30f * pulse, fillPaint)
        fillPaint.color = Color.rgb(62, 56, 50)
        canvas.drawCircle(x, y, 18f, fillPaint)
        strokePaint.color = Color.rgb(255, 206, 98)
        strokePaint.strokeWidth = 2.4f
        canvas.drawCircle(x, y, 18f, strokePaint)
        fillPaint.color = Color.rgb(255, 232, 168)
        drawDiamond(canvas, x, y - 4f + sin(time * 3f) * 2.5f, 7f, 11f)
    }

    private fun drawPortal(canvas: Canvas, portal: PortalDef, active: Boolean, time: Float) {
        val x = portal.x
        val y = portal.y
        // Dais base
        fillPaint.color = Color.rgb(38, 42, 54)
        canvas.drawOval(x - 56f, y - 22f, x + 56f, y + 34f, fillPaint)
        strokePaint.color = if (active) Color.rgb(71, 224, 255) else Color.rgb(92, 98, 118)
        strokePaint.strokeWidth = 2.5f
        canvas.drawOval(x - 52f, y - 18f, x + 52f, y + 30f, strokePaint)

        // Left & Right ancient carved pillars
        fillPaint.color = Color.rgb(52, 58, 72)
        canvas.drawRoundRect(x - 58f, y - 54f, x - 34f, y + 20f, 6f, 6f, fillPaint)
        canvas.drawRoundRect(x + 34f, y - 54f, x + 58f, y + 20f, 6f, 6f, fillPaint)
        // Arch lintel
        canvas.drawRoundRect(x - 62f, y - 62f, x + 62f, y - 44f, 6f, 6f, fillPaint)

        // Pillar runes
        val runeColor = when {
            portal.isFinalAscension && active -> Color.rgb(255, 214, 102)
            active -> Color.rgb(71, 224, 255)
            else -> Color.rgb(104, 112, 134)
        }
        strokePaint.color = runeColor
        strokePaint.strokeWidth = 2.6f
        canvas.drawLine(x - 46f, y - 34f, x - 46f, y + 6f, strokePaint)
        canvas.drawLine(x + 46f, y - 34f, x + 46f, y + 6f, strokePaint)

        if (active) {
            val vortexColor = if (portal.isFinalAscension) Color.rgb(255, 200, 88) else Color.rgb(71, 224, 255)
            fillPaint.shader = RadialGradient(
                x, y - 10f, 44f,
                intArrayOf(Color.WHITE, vortexColor, Color.argb(60, 20, 60, 90), Color.TRANSPARENT),
                floatArrayOf(0f, 0.45f, 0.85f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x, y - 10f, 44f, fillPaint)
            fillPaint.shader = null
            // Rotating inner glyph ring
            canvas.save()
            canvas.translate(x, y - 10f)
            canvas.rotate(time * 55f)
            strokePaint.color = Color.argb(210, 255, 255, 255)
            strokePaint.strokeWidth = 2f
            canvas.drawArc(-24f, -24f, 24f, 24f, 0f, 95f, false, strokePaint)
            canvas.drawArc(-24f, -24f, 24f, 24f, 180f, 95f, false, strokePaint)
            canvas.restore()
        } else {
            fillPaint.color = Color.argb(170, 10, 12, 20)
            canvas.drawOval(x - 32f, y - 40f, x + 32f, y + 18f, fillPaint)
        }
    }

    private fun drawTreasure(canvas: Canvas, t: TreasureDef, time: Float) {
        val bob = sin(time * 3.4f + t.x * 0.05f) * 4f
        val x = t.x
        val y = t.y + bob
        val color = t.rarity.colorInt

        // Floor shadow
        fillPaint.color = Color.argb(85, 0, 0, 0)
        canvas.drawOval(t.x - 14f, t.y + 8f, t.x + 14f, t.y + 18f, fillPaint)

        // Rarity aura pulse
        val pulse = 1f + sin(time * 4.2f) * 0.14f
        fillPaint.color = Color.argb(65, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawCircle(x, y, 22f * pulse, fillPaint)

        when (t.kind) {
            TreasureKind.STAR_SHARD -> {
                fillPaint.color = color
                drawDiamond(canvas, x, y, 13f, 20f)
                fillPaint.color = Color.WHITE
                drawDiamond(canvas, x, y, 6f, 10f)
            }
            TreasureKind.KEY_SIGIL -> {
                strokePaint.color = color
                strokePaint.strokeWidth = 3.5f
                canvas.drawCircle(x - 4f, y - 2f, 7f, strokePaint)
                canvas.drawLine(x + 3f, y - 2f, x + 14f, y - 2f, strokePaint)
                canvas.drawLine(x + 10f, y - 2f, x + 10f, y + 5f, strokePaint)
            }
            TreasureKind.MEDKIT -> {
                fillPaint.color = Color.rgb(235, 240, 245)
                canvas.drawRoundRect(x - 11f, y - 9f, x + 11f, y + 9f, 4f, 4f, fillPaint)
                fillPaint.color = Color.rgb(224, 68, 86)
                canvas.drawRect(x - 2.5f, y - 6f, x + 2.5f, y + 6f, fillPaint)
                canvas.drawRect(x - 6f, y - 2.5f, x + 6f, y + 2.5f, fillPaint)
            }
            TreasureKind.COINS -> {
                fillPaint.color = Color.rgb(255, 204, 82)
                canvas.drawCircle(x - 4f, y + 2f, 7f, fillPaint)
                fillPaint.color = Color.rgb(255, 228, 138)
                canvas.drawCircle(x + 4f, y - 3f, 7f, fillPaint)
            }
            else -> {
                fillPaint.color = color
                drawDiamond(canvas, x, y, 10f, 14f)
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = 1.6f
                drawDiamondStroke(canvas, x, y, 10f, 14f)
            }
        }
    }

    private fun drawEnemy(canvas: Canvas, e: EnemyEntity, time: Float) {
        val alpha = (e.fadeAlpha * 255).toInt().coerceIn(0, 255)
        val x = e.x
        val y = e.y
        val r = e.type.radius
        val flash = e.hitFlash > 0.1f

        // Disguised Umbral Mimic looks like a suspicious weathered crate!
        if (e.type == EnemyType.UMBRAL_MIMIC && e.state == EnemyState.DISGUISED) {
            val wobble = if (sin(time * 2.1f + e.id.hashCode()) > 0.92f) 1.5f else 0f
            fillPaint.color = Color.argb(95, 0, 0, 0)
            canvas.drawRoundRect(x - 16f, y - 10f, x + 18f, y + 16f, 4f, 4f, fillPaint)
            fillPaint.color = Color.rgb(88, 64, 48)
            canvas.drawRoundRect(x - 16f + wobble, y - 15f, x + 16f + wobble, y + 13f, 5f, 5f, fillPaint)
            strokePaint.color = Color.rgb(52, 34, 24)
            strokePaint.strokeWidth = 2.4f
            canvas.drawRoundRect(x - 16f + wobble, y - 15f, x + 16f + wobble, y + 13f, 5f, 5f, strokePaint)
            return
        }

        // Shadow Stalker fades slightly when hiding in darkness
        val visFactor = if (e.type == EnemyType.SHADOW_STALKER && e.lightExposure < 0.15f) 0.48f else 1f
        val bodyAlpha = (alpha * visFactor).toInt().coerceIn(0, 255)

        // Contact shadow
        fillPaint.color = Color.argb((110 * e.fadeAlpha).toInt(), 0, 0, 0)
        canvas.drawOval(x - r, y + r * 0.35f, x + r, y + r * 1.1f, fillPaint)

        val bob = sin(e.animTime * 6f) * 3f
        val bodyColor = if (flash) Color.WHITE else Color.argb(bodyAlpha, Color.red(e.type.bodyColor), Color.green(e.type.bodyColor), Color.blue(e.type.bodyColor))
        val accentColor = if (flash) Color.rgb(255, 240, 180) else Color.argb(bodyAlpha, Color.red(e.type.accentColor), Color.green(e.type.accentColor), Color.blue(e.type.accentColor))

        when (e.type) {
            EnemyType.VOIDLING_SCOUT -> {
                // Chittering alien legs
                strokePaint.color = accentColor
                strokePaint.strokeWidth = 3f
                for (i in -1..1) {
                    val swing = sin(e.animTime * 16f + i * 1.6f) * 5f
                    canvas.drawLine(x - r * 0.5f, y + i * 5f, x - r - 6f, y + i * 8f + swing, strokePaint)
                    canvas.drawLine(x + r * 0.5f, y + i * 5f, x + r + 6f, y + i * 8f - swing, strokePaint)
                }
                fillPaint.color = bodyColor
                canvas.drawOval(x - r, y - r * 0.8f + bob, x + r, y + r * 0.8f + bob, fillPaint)
                fillPaint.color = accentColor
                canvas.drawCircle(x, y - 4f + bob, r * 0.38f, fillPaint)
            }

            EnemyType.SHADOW_STALKER -> {
                // Jagged spectral cape/tendrils
                fillPaint.color = bodyColor
                path.reset()
                path.moveTo(x, y - r * 1.15f + bob)
                path.lineTo(x + r * 0.95f, y - r * 0.1f + bob)
                path.lineTo(x + r * 0.7f, y + r * 0.95f)
                path.lineTo(x, y + r * 0.55f + bob)
                path.lineTo(x - r * 0.7f, y + r * 0.95f)
                path.lineTo(x - r * 0.95f, y - r * 0.1f + bob)
                path.close()
                canvas.drawPath(path, fillPaint)
                strokePaint.color = accentColor
                strokePaint.strokeWidth = 2f
                canvas.drawPath(path, strokePaint)
            }

            EnemyType.LAMP_WRAITH -> {
                // Floating violet shroud + orbiting shards
                val floatY = y - 6f + sin(e.animTime * 3.8f) * 6f
                fillPaint.color = Color.argb((75 * e.fadeAlpha).toInt(), 160, 102, 255)
                canvas.drawCircle(x, floatY, r * 1.35f, fillPaint)
                fillPaint.color = bodyColor
                canvas.drawCircle(x, floatY - 4f, r * 0.8f, fillPaint)
                // Tail wisp
                path.reset()
                path.moveTo(x - r * 0.7f, floatY)
                path.lineTo(x + r * 0.7f, floatY)
                path.lineTo(x + sin(e.animTime * 7f) * 6f, floatY + r * 1.3f)
                path.close()
                canvas.drawPath(path, fillPaint)
            }

            EnemyType.UMBRAL_MIMIC -> {
                fillPaint.color = bodyColor
                canvas.drawRoundRect(x - r, y - r * 0.8f + bob, x + r, y + r * 0.8f + bob, 6f, 6f, fillPaint)
                // Open toothy maw
                fillPaint.color = Color.rgb(18, 8, 16)
                canvas.drawRect(x - r * 0.7f, y - 3f + bob, x + r * 0.7f, y + 7f + bob, fillPaint)
                fillPaint.color = Color.rgb(245, 232, 200)
                for (tx in -2..2) {
                    canvas.drawCircle(x + tx * 6f, y - 2f + bob, 2.5f, fillPaint)
                }
            }

            EnemyType.OBSIDIAN_SENTINEL, EnemyType.VOIDBOUND_ARCHON -> {
                val isBoss = e.type == EnemyType.VOIDBOUND_ARCHON
                val hover = if (isBoss) sin(e.animTime * 2.8f) * 5f else 0f
                // Massive armored mantle
                fillPaint.color = bodyColor
                canvas.drawRoundRect(x - r, y - r + hover, x + r, y + r * 0.85f + hover, 10f, 10f, fillPaint)
                // Glowing chest core
                fillPaint.color = accentColor
                drawDiamond(canvas, x, y + hover, r * 0.42f, r * 0.5f)
                // Horns / Crown
                strokePaint.color = accentColor
                strokePaint.strokeWidth = if (isBoss) 6f else 4f
                canvas.drawLine(x - r * 0.6f, y - r * 0.8f + hover, x - r * 1.05f, y - r * 1.45f + hover, strokePaint)
                canvas.drawLine(x + r * 0.6f, y - r * 0.8f + hover, x + r * 1.05f, y - r * 1.45f + hover, strokePaint)
            }
        }

        // Small enemy HP bar if damaged (not for boss, boss has HUD bar)
        if (!e.dead && !e.isBossOrUnique && e.hp < e.maxHp) {
            val bw = r * 1.8f
            val frac = (e.hp / e.maxHp).coerceIn(0f, 1f)
            fillPaint.color = Color.argb(180, 10, 12, 18)
            canvas.drawRect(x - bw * 0.5f, y - r - 12f, x + bw * 0.5f, y - r - 7f, fillPaint)
            fillPaint.color = Color.rgb(235, 76, 94)
            canvas.drawRect(x - bw * 0.5f, y - r - 12f, x - bw * 0.5f + bw * frac, y - r - 7f, fillPaint)
        }
    }

    private fun drawPlayer(canvas: Canvas, engine: GameEngine) {
        val x = engine.playerX
        val y = engine.playerY
        val facing = engine.facingAngle
        val bob = sin(engine.walkAnimPhase * 2f) * if (engine.isMoving) 3.5f else 1.2f
        val flash = engine.damageFlash > 0.1f

        // Ground shadow
        fillPaint.color = Color.argb(120, 0, 0, 0)
        canvas.drawOval(x - 18f, y + 6f, x + 18f, y + 20f, fillPaint)

        // Flare shockwave ring
        if (engine.flareTimer > 0.05f) {
            val progress = 1f - engine.flareTimer
            val radius = 36f + progress * 290f
            strokePaint.color = Color.argb((engine.flareTimer * 180).toInt(), 255, 232, 158)
            strokePaint.strokeWidth = 6f * engine.flareTimer + 2f
            canvas.drawCircle(engine.lampWorldX, engine.lampWorldY, radius, strokePaint)
        }

        // Animated legs stride
        val stride = if (engine.isMoving) sin(engine.walkAnimPhase) * 7f else 0f
        fillPaint.color = Color.rgb(34, 38, 48)
        canvas.drawCircle(x - 6f, y + 10f + stride * 0.6f, 5.5f, fillPaint)
        canvas.drawCircle(x + 6f, y + 10f - stride * 0.6f, 5.5f, fillPaint)

        // Flowing expedition cloak trailing opposite facing direction
        val trailX = -cos(facing) * (if (engine.isMoving) 16f else 9f)
        val trailY = -sin(facing) * (if (engine.isMoving) 16f else 9f)
        fillPaint.color = if (flash) Color.rgb(255, 132, 132) else Color.rgb(44, 62, 78)
        path.reset()
        path.moveTo(x - 14f, y - 6f + bob)
        path.lineTo(x + 14f, y - 6f + bob)
        path.lineTo(x + trailX + 12f, y + trailY + 14f)
        path.lineTo(x + trailX - 12f, y + trailY + 14f)
        path.close()
        canvas.drawPath(path, fillPaint)

        // Backpack & shoulders
        fillPaint.color = Color.rgb(92, 68, 44)
        canvas.drawRoundRect(x - 12f, y - 10f + bob, x + 12f, y + 6f + bob, 6f, 6f, fillPaint)
        fillPaint.color = if (flash) Color.WHITE else Color.rgb(58, 78, 96)
        canvas.drawOval(x - 15f, y - 12f + bob, x + 15f, y + 6f + bob, fillPaint)

        // Hooded head & glowing visor eyes
        fillPaint.color = Color.rgb(38, 52, 66)
        canvas.drawCircle(x, y - 16f + bob, 11.5f, fillPaint)
        val vx = x + cos(facing) * 5.5f
        val vy = y - 16f + bob + sin(facing) * 4.5f
        fillPaint.color = Color.rgb(112, 232, 250)
        canvas.drawCircle(vx, vy, 3.2f, fillPaint)

        // Handheld swaying brass lamp!
        val lx = engine.lampWorldX
        val ly = engine.lampWorldY
        strokePaint.color = Color.rgb(140, 102, 48)
        strokePaint.strokeWidth = 2.6f
        canvas.drawLine(x + cos(facing + 0.55f) * 10f, y - 6f + bob, lx, ly - 5f, strokePaint)
        fillPaint.color = Color.rgb(198, 146, 62)
        canvas.drawRoundRect(lx - 6f, ly - 6f, lx + 6f, ly + 8f, 3f, 3f, fillPaint)
        fillPaint.color = engine.effectiveLampCoreColor
        canvas.drawCircle(lx, ly + 1f, 4.5f, fillPaint)

        // Lantern-Edge melee slash arc
        if (engine.attackAnimTimer > 0.01f) {
            val frac = engine.attackAnimTimer / 0.24f
            val deg = Math.toDegrees(engine.attackAngle.toDouble()).toFloat()
            strokePaint.color = Color.argb((frac * 235).toInt(), 255, 224, 138)
            strokePaint.strokeWidth = 10f * frac + 2f
            strokePaint.strokeCap = Paint.Cap.ROUND
            val r = 68f + (engine.upgrades.weaponLevel - 1) * 8f
            rect.set(x - r, y - r, x + r, y + r)
            canvas.drawArc(rect, deg - 65f, 130f, false, strokePaint)
        }
    }

    private fun drawParticles(canvas: Canvas, engine: GameEngine, emissiveOnly: Boolean) {
        for (p in engine.particles) {
            if (!p.active || p.isEmissive != emissiveOnly) continue
            val frac = (p.life / p.maxLife).coerceIn(0f, 1f)
            val a = (frac * (if (emissiveOnly) 185 else 140)).toInt()
            fillPaint.color = Color.argb(a, Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            canvas.drawCircle(p.x, p.y, p.size * (0.5f + frac * 0.5f), fillPaint)
        }
    }

    private fun drawEmissiveCreatureEyesAndRadar(canvas: Canvas, engine: GameEngine) {
        val senseRange = engine.upgrades.creatureDetectRange()
        for (e in engine.enemies) {
            if (e.dead || e.state == EnemyState.DISGUISED) continue
            val d = hypot(e.x - engine.playerX, e.y - engine.playerY)
            // Gleaming eerie eyes piercing the darkness when reasonably close!
            if (d < 420f) {
                val alpha = ((1f - d / 420f) * 235 * e.fadeAlpha).toInt().coerceIn(0, 235)
                val ec = e.type.eyeColor
                fillPaint.color = Color.argb(alpha, Color.red(ec), Color.green(ec), Color.blue(ec))
                val eyeSpread = if (e.type == EnemyType.VOIDBOUND_ARCHON) 10f else 5.5f
                val eyeY = if (e.type == EnemyType.LAMP_WRAITH) e.y - 11f else e.y - 6f
                val eyeR = if (e.type == EnemyType.VOIDBOUND_ARCHON) 4.2f else 2.6f
                canvas.drawCircle(e.x - eyeSpread, eyeY, eyeR, fillPaint)
                canvas.drawCircle(e.x + eyeSpread, eyeY, eyeR, fillPaint)
            }
            // Creature Sense Upgrade radar ping ring
            if (senseRange > 0f && d < senseRange && e.lightExposure < 0.35f) {
                val pulse = ((engine.elapsedTime * 1.8f + kotlin.math.abs(e.id.hashCode() % 100) * 0.01f) % 1f).coerceIn(0f, 1f)
                val alpha = ((1f - pulse) * 145f).toInt().coerceIn(0, 255)
                strokePaint.color = Color.argb(alpha, 255, 92, 112)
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
            val d = hypot(t.x - engine.playerX, t.y - engine.playerY)
            if (d > range) continue
            val pulse = ((engine.elapsedTime * 1.4f + kotlin.math.abs(t.x * 0.01f)) % 1f).coerceIn(0f, 1f)
            val c = t.rarity.colorInt
            val alpha = ((1f - pulse) * 165f).toInt().coerceIn(0, 255)
            strokePaint.color = Color.argb(alpha, Color.red(c), Color.green(c), Color.blue(c))
            strokePaint.strokeWidth = 2.2f
            canvas.drawCircle(t.x, t.y, 8f + pulse * 26f, strokePaint)
        }
    }

    private fun drawPortalEmissiveCore(canvas: Canvas, engine: GameEngine) {
        for (p in engine.currentArea.portals) {
            if (!engine.unlockedPortalIds.contains(p.id)) continue
            val c = if (p.isFinalAscension) Color.rgb(255, 224, 132) else Color.rgb(112, 238, 255)
            val pulse = 0.85f + sin(engine.elapsedTime * 3.5f) * 0.15f
            fillPaint.color = Color.argb(90, Color.red(c), Color.green(c), Color.blue(c))
            canvas.drawCircle(p.x, p.y - 10f, 34f * pulse, fillPaint)
        }
    }

    private fun drawFloatingTexts(canvas: Canvas, engine: GameEngine) {
        for (ft in engine.floatingTexts) {
            if (!ft.active) continue
            val frac = (ft.life / ft.maxLife).coerceIn(0f, 1f)
            textPaint.textSize = 18f * ft.scale
            textPaint.color = Color.argb((frac * 240).toInt(), 0, 0, 0)
            canvas.drawText(ft.text, ft.x + 1.5f, ft.y + 1.5f, textPaint)
            textPaint.color = Color.argb((frac * 255).toInt(), Color.red(ft.color), Color.green(ft.color), Color.blue(ft.color))
            canvas.drawText(ft.text, ft.x, ft.y, textPaint)
        }
    }

    private fun drawScreenAtmosphere(canvas: Canvas, engine: GameEngine, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 1f || h <= 1f) return

        // Damage crimson flash
        if (engine.damageFlash > 0.02f) {
            fillPaint.shader = RadialGradient(
                w * 0.5f, h * 0.5f, (maxOf(w, h) * 0.65f).coerceAtLeast(1f),
                intArrayOf(Color.TRANSPARENT, Color.argb((engine.damageFlash * 150).toInt().coerceIn(0, 255), 210, 30, 52)),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            fillPaint.shader = null
        }

        // Portal warp cyan flash
        if (engine.portalWarpPulse > 0.02f) {
            fillPaint.color = Color.argb((engine.portalWarpPulse * 110).toInt().coerceIn(0, 255), 92, 232, 255)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
        }

        // Subtle atmospheric edge vignette
        fillPaint.shader = RadialGradient(
            w * 0.5f, h * 0.55f, (maxOf(w, h) * 0.72f).coerceAtLeast(1f),
            intArrayOf(Color.TRANSPARENT, Color.argb(115, 2, 4, 10)),
            floatArrayOf(0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null

        // Room/Portal transition fade
        if (engine.transitionAlpha > 0.01f) {
            fillPaint.color = Color.argb((engine.transitionAlpha * 255).toInt(), 4, 6, 13)
            canvas.drawRect(0f, 0f, w, h, fillPaint)
        }
    }

    private fun drawDiamond(canvas: Canvas, cx: Float, cy: Float, hw: Float, hh: Float) {
        path.reset()
        path.moveTo(cx, cy - hh)
        path.lineTo(cx + hw, cy)
        path.lineTo(cx, cy + hh)
        path.lineTo(cx - hw, cy)
        path.close()
        canvas.drawPath(path, fillPaint)
    }

    private fun drawDiamondStroke(canvas: Canvas, cx: Float, cy: Float, hw: Float, hh: Float) {
        path.reset()
        path.moveTo(cx, cy - hh)
        path.lineTo(cx + hw, cy)
        path.lineTo(cx, cy + hh)
        path.lineTo(cx - hw, cy)
        path.close()
        canvas.drawPath(path, strokePaint)
    }

    private fun tintColor(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255),
    )
}

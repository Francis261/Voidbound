package com.example.game.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.game.model.WallSegment
import com.example.game.model.WorldArea
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Real-time 2D dynamic lighting and shadow-casting engine.
 *
 * Uses a downscaled offscreen multiply lightmap combined with raycasted visibility polygons
 * against merged wall/pillar segments. All ray arrays and buffers are pre-allocated for 60 FPS
 * performance with minimal GC pressure on ordinary Android devices.
 */
class LightingEngine {

    private var lightBitmap: Bitmap? = null
    private var lightCanvas: Canvas? = null
    private var lightScale: Float = 0.42f

    // Pre-allocated raycast buffers (max 216 rays)
    private val maxRays = 216
    private val polyX = FloatArray(maxRays)
    private val polyY = FloatArray(maxRays)
    private val cosTableHigh = FloatArray(maxRays)
    private val sinTableHigh = FloatArray(maxRays)
    private val lowRayCount = 128
    private val cosTableLow = FloatArray(lowRayCount)
    private val sinTableLow = FloatArray(lowRayCount)

    // Filtered occluder segment indices within current light bounds
    private val activeSegIndices = IntArray(512)
    private var activeSegCount = 0

    // Reusable paths and paints
    private val visPath = Path()
    private val lightAddPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.LIGHTEN)
        style = Paint.Style.FILL
    }
    private val softScreenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        style = Paint.Style.FILL
    }
    private val multiplyBlitPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.MULTIPLY)
    }
    private val additiveOverlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        style = Paint.Style.FILL
    }
    private val destRect = RectF()

    // Cached last player visibility polygon in world coordinates (for soft volumetric overlay)
    var lastPlayerPolyCount = 0
        private set
    val lastPlayerPolyX = FloatArray(maxRays)
    val lastPlayerPolyY = FloatArray(maxRays)
    var lastLampWorldX = 0f
        private set
    var lastLampWorldY = 0f
        private set
    var lastLampRadius = 260f
        private set

    init {
        for (i in 0 until maxRays) {
            val angle = (i.toDouble() / maxRays) * 2.0 * PI
            cosTableHigh[i] = cos(angle).toFloat()
            sinTableHigh[i] = sin(angle).toFloat()
        }
        for (i in 0 until lowRayCount) {
            val angle = (i.toDouble() / lowRayCount) * 2.0 * PI
            cosTableLow[i] = cos(angle).toFloat()
            sinTableLow[i] = sin(angle).toFloat()
        }
    }

    fun ensureLightmapSize(screenWidth: Int, screenHeight: Int, highPrecision: Boolean) {
        if (screenWidth <= 0 || screenHeight <= 0) return
        val targetScale = if (highPrecision) 0.40f else 0.30f
        val lw = (screenWidth * targetScale).toInt().coerceIn(144, 480)
        val lh = (screenHeight * targetScale).toInt().coerceIn(256, 880)
        lightScale = targetScale
        val existing = lightBitmap
        if (existing == null || existing.isRecycled || existing.width != lw || existing.height != lh) {
            existing?.recycle()
            val bmp = Bitmap.createBitmap(lw, lh, Bitmap.Config.ARGB_8888)
            lightBitmap = bmp
            lightCanvas = Canvas(bmp)
        }
    }

    /**
     * Computes a 2D visibility polygon around (originX, originY) bounded by [radius].
     * Populates [outX], [outY] and returns vertex count.
     */
    fun computeVisibilityPolygon(
        originX: Float,
        originY: Float,
        radius: Float,
        segments: List<WallSegment>,
        highPrecision: Boolean,
        outX: FloatArray,
        outY: FloatArray,
    ): Int {
        val minX = originX - radius
        val maxX = originX + radius
        val minY = originY - radius
        val maxY = originY + radius

        // Broad-phase segment culling
        activeSegCount = 0
        val segCount = segments.size
        for (i in 0 until segCount) {
            val s = segments[i]
            val sxMin = if (s.x1 < s.x2) s.x1 else s.x2
            val sxMax = if (s.x1 > s.x2) s.x1 else s.x2
            val syMin = if (s.y1 < s.y2) s.y1 else s.y2
            val syMax = if (s.y1 > s.y2) s.y1 else s.y2
            if (sxMax < minX || sxMin > maxX || syMax < minY || syMin > maxY) continue
            if (activeSegCount < activeSegIndices.size) {
                activeSegIndices[activeSegCount++] = i
            }
        }

        val rayCount = if (highPrecision) maxRays else lowRayCount
        val cosArr = if (highPrecision) cosTableHigh else cosTableLow
        val sinArr = if (highPrecision) sinTableHigh else sinTableLow

        // Ray-segment intersection with slight wall penetration so beveled faces receive rim illumination
        val wallRimBias = 14f

        for (r in 0 until rayCount) {
            val rdx = cosArr[r]
            val rdy = sinArr[r]
            var closestT = radius

            for (si in 0 until activeSegCount) {
                val s = segments[activeSegIndices[si]]
                val sdx = s.x2 - s.x1
                val sdy = s.y2 - s.y1

                val denom = rdx * sdy - rdy * sdx
                if (denom > -0.0001f && denom < 0.0001f) continue

                val invDenom = 1f / denom
                val qpx = s.x1 - originX
                val qpy = s.y1 - originY

                val t = (qpx * sdy - qpy * sdx) * invDenom
                if (t < 0f || t >= closestT) continue

                val u = (qpx * rdy - qpy * rdx) * invDenom
                if (u < -0.001f || u > 1.001f) continue

                closestT = t
            }

            val finalDist = if (closestT < radius) min(radius, closestT + wallRimBias) else radius
            outX[r] = originX + rdx * finalDist
            outY[r] = originY + rdy * finalDist
        }

        return rayCount
    }

    /**
     * Renders the full offscreen lightmap and blits it onto [screenCanvas] with MULTIPLY blending,
     * plus a subtle additive volumetric lamp haze so the lantern feels genuinely radiant in darkness.
     */
    fun renderLighting(
        screenCanvas: Canvas,
        screenWidth: Int,
        screenHeight: Int,
        camX: Float,
        camY: Float,
        zoom: Float,
        area: WorldArea,
        lampX: Float,
        lampY: Float,
        facingAngle: Float,
        lampRadius: Float,
        lampCoreColor: Int,
        lampMidColor: Int,
        lampIntensity: Float,
        flareBoost: Float,
        timeSec: Float,
        highPrecision: Boolean,
        extraActivePortals: List<Triple<Float, Float, Int>>,
    ) {
        ensureLightmapSize(screenWidth, screenHeight, highPrecision)
        val bmp = lightBitmap ?: return
        val lc = lightCanvas ?: return

        val actualScaleX = bmp.width.toFloat() / screenWidth.toFloat()
        val actualScaleY = bmp.height.toFloat() / screenHeight.toFloat()

        // 1. Fill lightmap with planet/room ambient darkness color blended by ambientIntensity
        // Lower ambientIntensity (e.g., sunlit or lit rooms) lifts the darkness toward bright neutral white!
        val dark = area.ambientDarknessColor
        val amb = area.ambientIntensity.coerceIn(0f, 1f)
        val baseR = lerpInt(245, Color.red(dark), amb)
        val baseG = lerpInt(242, Color.green(dark), amb)
        val baseB = lerpInt(235, Color.blue(dark), amb)
        lc.drawColor(Color.rgb(baseR, baseG, baseB))

        // Helper conversions from world -> lightmap coordinates
        val invScaleX = zoom * actualScaleX
        val invScaleY = zoom * actualScaleY

        // 2. Render static environmental lights (braziers, crystals, skylight shafts, emergency strips, beacons)
        val viewMargin = 380f
        val viewMinX = camX - viewMargin
        val viewMaxX = camX + screenWidth / zoom + viewMargin
        val viewMinY = camY - viewMargin
        val viewMaxY = camY + screenHeight / zoom + viewMargin

        for (i in area.lights.indices) {
            val l = area.lights[i]
            if (l.x < viewMinX || l.x > viewMaxX || l.y < viewMinY || l.y > viewMaxY) continue

            val flick = 1f + sin(timeSec * l.flickerSpeed + i * 2.13f).toFloat() * l.flickerAmount +
                cos(timeSec * l.flickerSpeed * 1.9f + i * 0.7f).toFloat() * (l.flickerAmount * 0.45f)
            val rad = l.radius * flick
            val lx = (l.x - camX) * invScaleX
            val ly = (l.y - camY) * invScaleY
            val lRad = rad * invScaleX

            if (!lRad.isFinite() || lRad < 2f) continue

            val intensity = (l.intensity * flick).coerceIn(0.15f, 1.35f)
            val r = (Color.red(l.colorInt) * intensity).toInt().coerceIn(0, 255)
            val g = (Color.green(l.colorInt) * intensity).toInt().coerceIn(0, 255)
            val b = (Color.blue(l.colorInt) * intensity).toInt().coerceIn(0, 255)

            softScreenPaint.shader = RadialGradient(
                lx, ly, lRad,
                intArrayOf(
                    Color.argb(235, r, g, b),
                    Color.argb(145, (r * 0.85f).toInt(), (g * 0.85f).toInt(), (b * 0.85f).toInt()),
                    Color.argb(38, (r * 0.55f).toInt(), (g * 0.55f).toInt(), (b * 0.55f).toInt()),
                    Color.argb(0, 0, 0, 0),
                ),
                floatArrayOf(0f, 0.35f, 0.72f, 1f),
                Shader.TileMode.CLAMP,
            )

            if (l.castsShadows && highPrecision) {
                val count = computeVisibilityPolygon(l.x, l.y, rad, area.segments, false, polyX, polyY)
                if (count >= 3) {
                    buildScaledPath(visPath, polyX, polyY, count, camX, camY, invScaleX, invScaleY)
                    lc.drawPath(visPath, softScreenPaint)
                } else {
                    lc.drawCircle(lx, ly, lRad, softScreenPaint)
                }
            } else {
                lc.drawCircle(lx, ly, lRad, softScreenPaint)
            }
        }

        // 3. Render active portal glows
        for (i in extraActivePortals.indices) {
            val (px, py, pColor) = extraActivePortals[i]
            if (px < viewMinX || px > viewMaxX || py < viewMinY || py > viewMaxY) continue
            val lx = (px - camX) * invScaleX
            val ly = (py - camY) * invScaleY
            val pulse = 1f + sin(timeSec * 3.1f + i).toFloat() * 0.12f
            val lRad = 220f * pulse * invScaleX
            if (!lRad.isFinite() || lRad < 2f) continue
            val r = Color.red(pColor)
            val g = Color.green(pColor)
            val b = Color.blue(pColor)
            softScreenPaint.shader = RadialGradient(
                lx, ly, lRad,
                intArrayOf(
                    Color.argb(245, r, g, b),
                    Color.argb(130, r, g, b),
                    Color.argb(0, 0, 0, 0),
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
            lc.drawCircle(lx, ly, lRad, softScreenPaint)
        }

        // 4. Player dynamic raycasted lamp!
        val effectiveRadius = (lampRadius + flareBoost * 240f).coerceAtLeast(40f)
        lastLampWorldX = lampX
        lastLampWorldY = lampY
        lastLampRadius = effectiveRadius

        val polyCount = computeVisibilityPolygon(
            lampX, lampY, effectiveRadius, area.segments, highPrecision, lastPlayerPolyX, lastPlayerPolyY
        )
        lastPlayerPolyCount = polyCount

        val lx = (lampX - camX) * invScaleX
        val ly = (lampY - camY) * invScaleY
        val lRad = (effectiveRadius * invScaleX).coerceAtLeast(2f)

        buildScaledPath(visPath, lastPlayerPolyX, lastPlayerPolyY, polyCount, camX, camY, invScaleX, invScaleY)

        val coreBoost = (lampIntensity + flareBoost * 0.4f).coerceIn(0.25f, 1.35f)
        val cR = (Color.red(lampCoreColor) * coreBoost).toInt().coerceIn(0, 255)
        val cG = (Color.green(lampCoreColor) * coreBoost).toInt().coerceIn(0, 255)
        val cB = (Color.blue(lampCoreColor) * coreBoost).toInt().coerceIn(0, 255)
        val mR = (Color.red(lampMidColor) * coreBoost).toInt().coerceIn(0, 255)
        val mG = (Color.green(lampMidColor) * coreBoost).toInt().coerceIn(0, 255)
        val mB = (Color.blue(lampMidColor) * coreBoost).toInt().coerceIn(0, 255)

        softScreenPaint.shader = RadialGradient(
            lx, ly, lRad,
            intArrayOf(
                Color.argb(255, cR, cG, cB),
                Color.argb(230, lerpInt(mR, cR, 0.45f), lerpInt(mG, cG, 0.45f), lerpInt(mB, cB, 0.45f)),
                Color.argb(128, mR, mG, mB),
                Color.argb(38, (mR * 0.5f).toInt(), (mG * 0.5f).toInt(), (mB * 0.5f).toInt()),
                Color.argb(0, 0, 0, 0),
            ),
            floatArrayOf(0f, 0.24f, 0.56f, 0.84f, 1f),
            Shader.TileMode.CLAMP,
        )
        if (polyCount >= 3) {
            lc.drawPath(visPath, softScreenPaint)
        } else {
            lc.drawCircle(lx, ly, lRad, softScreenPaint)
        }

        // Directional ahead beam offset slightly in player's facing direction (so looking upward reveals further ahead!)
        val beamOffset = effectiveRadius * 0.26f
        val beamX = lx + cos(facingAngle) * beamOffset * invScaleX
        val beamY = ly + sin(facingAngle) * beamOffset * invScaleY
        val beamRad = lRad * 0.72f
        if (beamRad.isFinite() && beamRad > 4f && polyCount >= 3) {
            lc.save()
            lc.clipPath(visPath)
            softScreenPaint.shader = RadialGradient(
                beamX, beamY, beamRad,
                intArrayOf(
                    Color.argb(95, cR, cG, cB),
                    Color.argb(40, mR, mG, mB),
                    Color.argb(0, 0, 0, 0),
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
            lc.drawCircle(beamX, beamY, beamRad, softScreenPaint)
            lc.restore()
        }

        // Personal dim rim around explorer so silhouette is never totally lost even under heavy interference
        val rimRad = (62f * invScaleX).coerceAtLeast(2f)
        lightAddPaint.shader = RadialGradient(
            lx, ly, rimRad,
            intArrayOf(Color.rgb(110, 108, 122), Color.rgb(0, 0, 0)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        lc.drawCircle(lx, ly, rimRad, lightAddPaint)

        // 5. Blit multiply lightmap over entire screen!
        if (!bmp.isRecycled) {
            destRect.set(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat())
            screenCanvas.drawBitmap(bmp, null, destRect, multiplyBlitPaint)
        }

        // 6. Subtle additive volumetric lamp haze clipped to visibility polygon on main screen
        val sx = (lampX - camX) * zoom
        val sy = (lampY - camY) * zoom
        val sRad = (effectiveRadius * zoom * 0.85f).coerceAtLeast(2f)
        if (polyCount >= 3 && sRad.isFinite()) {
            buildScaledPath(visPath, lastPlayerPolyX, lastPlayerPolyY, polyCount, camX, camY, zoom, zoom)
            val hazeAlpha = ((26 + flareBoost * 65) * amb.coerceAtLeast(0.35f)).toInt().coerceIn(0, 95)
            additiveOverlayPaint.shader = RadialGradient(
                sx, sy, sRad,
                intArrayOf(
                    Color.argb(hazeAlpha, cR, cG, cB),
                    Color.argb((hazeAlpha * 0.45f).toInt(), mR, mG, mB),
                    Color.argb(0, mR, mG, mB),
                ),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP,
            )
            screenCanvas.drawPath(visPath, additiveOverlayPaint)
        }
    }

    private fun buildScaledPath(
        path: Path,
        xs: FloatArray,
        ys: FloatArray,
        count: Int,
        camX: Float,
        camY: Float,
        scaleX: Float,
        scaleY: Float,
    ) {
        path.reset()
        if (count <= 0) return
        path.moveTo((xs[0] - camX) * scaleX, (ys[0] - camY) * scaleY)
        for (i in 1 until count) {
            path.lineTo((xs[i] - camX) * scaleX, (ys[i] - camY) * scaleY)
        }
        path.close()
    }

    private fun lerpInt(a: Int, b: Int, t: Float): Int =
        (a + (b - a) * t).toInt().coerceIn(0, 255)

    fun release() {
        lightBitmap?.recycle()
        lightBitmap = null
        lightCanvas = null
    }
}

package com.example.game.engine

import android.content.Context
import android.graphics.Canvas
import android.view.Choreographer
import android.view.View

/**
 * Hardware-accelerated custom Android View driven by Choreographer VSYNC callbacks.
 * Keeps game loop crisp at 60 FPS without SurfaceView z-order issues beneath Compose overlays.
 */
class VoidboundGameView(
    context: Context,
    private val engine: GameEngine,
    private val renderer: GameRenderer,
    private val onHudTick: () -> Unit,
) : View(context), Choreographer.FrameCallback {

    private var running = false
    private var lastFrameNanos = 0L
    private var hudTickAccum = 0f

    init {
        isFocusable = true
        isClickable = false
        keepScreenOn = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        engine.updateViewport(w, h)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startLoop()
    }

    override fun onDetachedFromWindow() {
        stopLoop()
        super.onDetachedFromWindow()
    }

    fun startLoop() {
        if (running) return
        running = true
        lastFrameNanos = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stopLoop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        val dt = if (lastFrameNanos == 0L) {
            1f / 60f
        } else {
            ((frameTimeNanos - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        }
        lastFrameNanos = frameTimeNanos

        engine.update(dt)
        invalidate()

        hudTickAccum += dt
        if (hudTickAccum >= 0.08f) {
            hudTickAccum = 0f
            onHudTick()
        }

        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        try {
            renderer.render(canvas, engine, width, height)
        } catch (_: Throwable) {
        }
    }
}

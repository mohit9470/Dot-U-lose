package com.example.wallpaper

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.example.data.ActiveWallpaperStore
import com.example.engine.AtmosphereProcessor
import com.example.engine.AtmosphereSourceBitmap
import com.example.engine.BatteryMonitor
import com.example.engine.BatteryReading
import com.example.engine.DotRenderer
import com.example.engine.LiveFrameState
import com.example.engine.TiltMonitor
import com.example.engine.TiltReading
import com.example.engine.TouchRipple
import com.example.model.DotConfig
import com.example.model.DotStyle

/**
 * Genuine Android Live Wallpaper engine powered by [DotRenderer].
 * Reacts to screen touches, device tilt, and charging status while pausing cleanly when hidden.
 */
class DotMatrixWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = DotMatrixEngine()

    inner class DotMatrixEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val renderer = DotRenderer()
        private val prefs: SharedPreferences =
            getSharedPreferences(ActiveWallpaperStore.PREFS_NAME, Context.MODE_PRIVATE)

        private var config: DotConfig = ActiveWallpaperStore.load(this@DotMatrixWallpaperService)
        private var atmosphereBitmap: AtmosphereSourceBitmap? = null
        private var surfaceWidth = 0
        private var surfaceHeight = 0
        private var visible = false
        private val startClock = SystemClock.uptimeMillis()

        private var tilt = TiltReading()
        private var battery = BatteryReading()
        private val ripples = mutableListOf<TouchRipple>()

        private val tiltMonitor = TiltMonitor(this@DotMatrixWallpaperService) { reading ->
            tilt = reading
        }
        private val batteryMonitor = BatteryMonitor(this@DotMatrixWallpaperService) { reading ->
            battery = reading
        }

        private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == ActiveWallpaperStore.KEY_CONFIG_JSON) {
                reloadConfig()
                drawFrame()
            }
        }

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                scheduleNextFrame()
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            prefs.registerOnSharedPreferenceChangeListener(prefsListener)
            reloadConfig()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width
            surfaceHeight = height
            drawFrame()
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            if (isVisible) {
                reloadConfig()
                if (config.style == DotStyle.LIVE_INTERACTIVE && config.tiltReactive) {
                    tiltMonitor.start()
                }
                if (config.style == DotStyle.LIVE_INTERACTIVE && config.chargingPulse) {
                    batteryMonitor.start()
                }
                drawFrame()
                scheduleNextFrame()
            } else {
                handler.removeCallbacks(drawRunnable)
                tiltMonitor.stop()
                batteryMonitor.stop()
            }
        }

        override fun onTouchEvent(event: MotionEvent) {
            if (
                config.style == DotStyle.LIVE_INTERACTIVE &&
                config.touchRipple &&
                (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_POINTER_DOWN) &&
                surfaceWidth > 0 && surfaceHeight > 0
            ) {
                val now = elapsedSec()
                ripples.add(
                    TouchRipple(
                        xFraction = (event.x / surfaceWidth.toFloat()).coerceIn(0f, 1f),
                        yFraction = (event.y / surfaceHeight.toFloat()).coerceIn(0f, 1f),
                        startTimeSec = now,
                    ),
                )
                if (ripples.size > 6) ripples.removeAt(0)
                if (visible) {
                    handler.removeCallbacks(drawRunnable)
                    drawFrame()
                    scheduleNextFrame()
                }
            }
            super.onTouchEvent(event)
        }

        override fun onDestroy() {
            handler.removeCallbacks(drawRunnable)
            tiltMonitor.stop()
            batteryMonitor.stop()
            prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
            super.onDestroy()
        }

        private fun reloadConfig() {
            config = ActiveWallpaperStore.load(this@DotMatrixWallpaperService)
            atmosphereBitmap = if (config.style == DotStyle.ATMOSPHERE_PHOTO) {
                AtmosphereProcessor.loadBlockingForService(
                    this@DotMatrixWallpaperService,
                    config.atmosphereSourceId,
                    config.atmosphereCustomUri,
                )
            } else {
                null
            }
            if (visible) {
                if (config.style == DotStyle.LIVE_INTERACTIVE && config.tiltReactive) {
                    tiltMonitor.start()
                } else {
                    tiltMonitor.stop()
                }
                if (config.style == DotStyle.LIVE_INTERACTIVE && config.chargingPulse) {
                    batteryMonitor.start()
                } else {
                    batteryMonitor.stop()
                }
            }
        }

        private fun scheduleNextFrame() {
            handler.removeCallbacks(drawRunnable)
            if (!visible) return
            val shouldAnimate = config.style == DotStyle.LIVE_INTERACTIVE &&
                (config.ambientPulse || config.tiltReactive || (config.chargingPulse && battery.isCharging) || ripples.isNotEmpty())
            if (shouldAnimate) {
                val delayMs = if (ripples.isNotEmpty()) 16L else 33L
                handler.postDelayed(drawRunnable, delayMs)
            }
        }

        private fun drawFrame() {
            val holder = surfaceHolder
            var canvas = null as android.graphics.Canvas?
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    val now = elapsedSec()
                    ripples.removeAll { now - it.startTimeSec > 1.9f }
                    renderer.draw(
                        canvas = canvas,
                        width = canvas.width.toFloat(),
                        height = canvas.height.toFloat(),
                        density = resources.displayMetrics.density.coerceAtLeast(1f),
                        config = config,
                        atmosphereBitmap = atmosphereBitmap,
                        liveState = LiveFrameState(
                            timeSec = now,
                            tiltX = tilt.x,
                            tiltY = tilt.y,
                            isCharging = battery.isCharging,
                            batteryLevel = battery.level,
                            ripples = ripples.toList(),
                        ),
                    )
                }
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
        }

        private fun elapsedSec(): Float = (SystemClock.uptimeMillis() - startClock) / 1000f
    }
}

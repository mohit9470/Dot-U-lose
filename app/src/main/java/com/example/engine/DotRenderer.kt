package com.example.engine

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.example.model.AtmosphereTint
import com.example.model.DotConfig
import com.example.model.DotShape
import com.example.model.DotStyle
import com.example.model.GridLayout
import com.example.model.HalftonePattern
import com.example.model.TelemetryCalculator
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

data class TouchRipple(
    val xFraction: Float,
    val yFraction: Float,
    val startTimeSec: Float,
)

data class LiveFrameState(
    val timeSec: Float = 0f,
    val tiltX: Float = 0f,
    val tiltY: Float = 0f,
    val isCharging: Boolean = false,
    val batteryLevel: Float = 0.8f,
    val ripples: List<TouchRipple> = emptyList(),
)

/**
 * Shared pure Android Canvas renderer for Compose previews, WallpaperService live rendering,
 * and full-resolution static wallpaper export.
 */
class DotRenderer {
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val diamondPath = Path()
    private val rectF = RectF()

    fun draw(
        canvas: Canvas,
        width: Float,
        height: Float,
        density: Float,
        config: DotConfig,
        atmosphereBitmap: AtmosphereSourceBitmap? = null,
        liveState: LiveFrameState = LiveFrameState(),
        spacingScale: Float = 1f,
    ) {
        canvas.drawColor(config.backgroundColor)
        if (width <= 1f || height <= 1f) return

        val spacingPx = (config.spacingDp * density * spacingScale).coerceAtLeast(6f)
        val baseRadius = (spacingPx * 0.5f * config.dotSizeRatio).coerceAtLeast(1.0f)
        val rowStep = if (config.gridLayout == GridLayout.STAGGERED) spacingPx * 0.866f else spacingPx
        val aspect = width / height

        val cols = (width / spacingPx).toInt() + 3
        val rows = (height / rowStep).toInt() + 3
        val gridWidth = (cols - 1) * spacingPx
        val gridHeight = (rows - 1) * rowStep
        val startX = (width - gridWidth) * 0.5f
        val startY = (height - gridHeight) * 0.5f

        val isDarkBg = TelemetryCalculator.isDarkColor(config.backgroundColor)
        val activeRipples = if (config.style == DotStyle.LIVE_INTERACTIVE && config.touchRipple) {
            liveState.ripples.filter { liveState.timeSec - it.startTimeSec in 0f..1.85f }
        } else {
            emptyList()
        }

        val tiltShiftX = if (config.style == DotStyle.LIVE_INTERACTIVE && config.tiltReactive) {
            liveState.tiltX * spacingPx * 0.34f
        } else {
            0f
        }
        val tiltShiftY = if (config.style == DotStyle.LIVE_INTERACTIVE && config.tiltReactive) {
            liveState.tiltY * spacingPx * 0.34f
        } else {
            0f
        }

        for (r in 0 until rows) {
            val staggerOffset = if (config.gridLayout == GridLayout.STAGGERED && (r and 1) == 1) {
                spacingPx * 0.5f
            } else {
                0f
            }
            val cyBase = startY + r * rowStep
            for (c in 0 until cols) {
                val cxBase = startX + c * spacingPx + staggerOffset
                val cx = cxBase + tiltShiftX
                val cy = cyBase + tiltShiftY
                if (cx < -spacingPx || cx > width + spacingPx || cy < -spacingPx || cy > height + spacingPx) {
                    continue
                }

                val u = (cxBase / width).coerceIn(0f, 1f)
                val v = (cyBase / height).coerceIn(0f, 1f)
                val cellHash = hashCell(c, r, config.seed)
                val isAccent = cellHash < config.accentDensity

                when (config.style) {
                    DotStyle.STATIC_MATRIX -> {
                        val color = if (isAccent) config.accentColor else config.dotColor
                        drawSingleDot(canvas, cx, cy, baseRadius, color, config.shape, 0f)
                    }

                    DotStyle.HALFTONE_WAVE -> {
                        val field = evaluateHalftoneField(u, v, config.halftonePattern, config.wavePhase, aspect)
                        val shaped = field.coerceIn(0f, 1f).pow(config.contrast)
                        val rad = baseRadius * (0.14f + 0.96f * shaped)
                        if (rad < 0.85f) continue
                        val blend = if (isAccent && shaped > 0.25f) {
                            config.accentColor
                        } else {
                            TelemetryCalculator.blendColor(
                                config.backgroundColor,
                                config.dotColor,
                                (0.28f + 0.72f * shaped).coerceIn(0f, 1f),
                            )
                        }
                        drawSingleDot(canvas, cx, cy, rad, blend, config.shape, 0f)
                    }

                    DotStyle.LIVE_INTERACTIVE -> {
                        var intensity = 0f
                        var radBoost = 0f

                        // Subtle tilt specular sweep across the dot field
                        if (config.tiltReactive) {
                            val lightU = (0.5f + liveState.tiltX * 0.48f).coerceIn(0f, 1f)
                            val lightV = (0.5f + liveState.tiltY * 0.48f).coerceIn(0f, 1f)
                            val dist = hypot((u - lightU) * aspect, v - lightV)
                            val sheen = exp(-dist * dist * 5.2f)
                            intensity += sheen * 0.55f
                            radBoost += sheen * 0.42f
                        }

                        // Gentle ambient breathing pulse
                        if (config.ambientPulse) {
                            val wave = sin(u * 4.5f + v * 3.0f - liveState.timeSec * 1.45f) * 0.5f + 0.5f
                            val breath = (wave.pow(2.4f)) * 0.35f
                            intensity += breath * 0.6f
                            radBoost += breath * 0.28f
                        }

                        // Real charging status upward energy wave
                        if (config.chargingPulse && liveState.isCharging) {
                            val bandY = 1f - ((liveState.timeSec * 0.42f) % 1.25f) + 0.1f
                            val bandDist = abs(v - bandY)
                            val chargeGlow = exp(-bandDist * bandDist * 65f)
                            val levelHighlight = if (1f - v <= liveState.batteryLevel) 0.12f else 0f
                            intensity += chargeGlow * 0.9f + levelHighlight
                            radBoost += chargeGlow * 0.62f
                        }

                        // Touch ripples expanding across the grid
                        for (ripple in activeRipples) {
                            val age = liveState.timeSec - ripple.startTimeSec
                            val dist = hypot((u - ripple.xFraction) * aspect, v - ripple.yFraction)
                            val front = age * 0.72f
                            val diff = abs(dist - front)
                            val ring = exp(-diff * diff * 180f) * (1f - age / 1.85f).coerceIn(0f, 1f)
                            intensity += ring * 1.15f
                            radBoost += ring * 0.85f
                        }

                        val clampedIntensity = intensity.coerceIn(0f, 1f)
                        val dotColor = if (isAccent) {
                            TelemetryCalculator.blendColor(config.accentColor, Color.WHITE, clampedIntensity * 0.28f)
                        } else if (clampedIntensity > 0.08f) {
                            TelemetryCalculator.blendColor(config.dotColor, config.accentColor, clampedIntensity * 0.88f)
                        } else {
                            config.dotColor
                        }
                        val rad = (baseRadius * (1f + radBoost)).coerceAtMost(spacingPx * 0.49f)
                        drawSingleDot(
                            canvas = canvas,
                            cx = cx,
                            cy = cy,
                            radius = rad,
                            color = dotColor,
                            shape = config.shape,
                            glowStrength = if (clampedIntensity > 0.35f) (clampedIntensity - 0.35f) * 0.6f else 0f,
                        )
                    }

                    DotStyle.ATMOSPHERE_PHOTO -> {
                        val sampled = atmosphereBitmap?.sampleCoverRgb(u, v, aspect)
                            ?: fallbackAtmosphereColor(u, v, config.accentColor, config.backgroundColor)
                        val luma = TelemetryCalculator.relativeLuminance(sampled)
                        val boostedLuma = (luma * config.atmosphereBrightness).coerceIn(0f, 1f)
                        val sizeDriver = if (isDarkBg) boostedLuma else (1f - boostedLuma * 0.88f)
                        val shaped = sizeDriver.pow(0.85f).coerceIn(0.05f, 1f)
                        val rad = (baseRadius * (0.20f + 0.92f * shaped)).coerceAtMost(spacingPx * 0.49f)
                        if (rad < 0.7f) continue

                        val dotColor = when (config.atmosphereTint) {
                            AtmosphereTint.ORIGINAL -> adjustRgbBrightness(sampled, config.atmosphereBrightness)
                            AtmosphereTint.MONOCHROME -> TelemetryCalculator.blendColor(
                                config.backgroundColor,
                                if (isDarkBg) Color.rgb(245, 245, 245) else Color.rgb(26, 26, 28),
                                boostedLuma.coerceIn(0.08f, 1f),
                            )
                            AtmosphereTint.CRIMSON_DUO -> {
                                if (boostedLuma > 0.52f) {
                                    TelemetryCalculator.blendColor(
                                        config.accentColor,
                                        Color.rgb(255, 232, 228),
                                        (boostedLuma - 0.52f) / 0.48f,
                                    )
                                } else {
                                    TelemetryCalculator.blendColor(
                                        config.backgroundColor,
                                        config.accentColor,
                                        (boostedLuma / 0.52f).coerceIn(0.06f, 1f),
                                    )
                                }
                            }
                            AtmosphereTint.E_INK -> {
                                val slate = Color.rgb(34, 40, 46)
                                val paper = Color.rgb(244, 239, 230)
                                TelemetryCalculator.blendColor(slate, paper, boostedLuma.coerceIn(0f, 1f))
                            }
                        }

                        val glow = if (isDarkBg && config.atmosphereGlow > 0.01f && boostedLuma > 0.25f) {
                            config.atmosphereGlow * boostedLuma * 0.42f
                        } else {
                            0f
                        }
                        drawSingleDot(canvas, cx, cy, rad, dotColor, config.shape, glow)
                    }
                }
            }
        }
    }

    private fun drawSingleDot(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        color: Int,
        shape: DotShape,
        glowStrength: Float,
    ) {
        if (glowStrength > 0.02f) {
            glowPaint.color = Color.argb(
                (glowStrength * 140f).toInt().coerceIn(0, 120),
                Color.red(color),
                Color.green(color),
                Color.blue(color),
            )
            canvas.drawCircle(cx, cy, radius * 1.95f, glowPaint)
        }

        when (shape) {
            DotShape.CIRCLE -> {
                dotPaint.color = color
                canvas.drawCircle(cx, cy, radius, dotPaint)
            }
            DotShape.ROUNDED_SQUARE -> {
                dotPaint.color = color
                rectF.set(cx - radius, cy - radius, cx + radius, cy + radius)
                val corner = radius * 0.42f
                canvas.drawRoundRect(rectF, corner, corner, dotPaint)
            }
            DotShape.DIAMOND -> {
                dotPaint.color = color
                diamondPath.reset()
                diamondPath.moveTo(cx, cy - radius * 1.12f)
                diamondPath.lineTo(cx + radius * 1.12f, cy)
                diamondPath.lineTo(cx, cy + radius * 1.12f)
                diamondPath.lineTo(cx - radius * 1.12f, cy)
                diamondPath.close()
                canvas.drawPath(diamondPath, dotPaint)
            }
            DotShape.RING -> {
                ringPaint.color = color
                ringPaint.strokeWidth = max(1.2f, radius * 0.36f)
                canvas.drawCircle(cx, cy, radius * 0.84f, ringPaint)
            }
        }
    }

    private fun evaluateHalftoneField(
        u: Float,
        v: Float,
        pattern: HalftonePattern,
        phase: Float,
        aspect: Float,
    ): Float {
        val phaseAngle = phase * (PI * 2.0).toFloat()
        return when (pattern) {
            HalftonePattern.HORIZON -> {
                val center = 0.25f + phase * 0.5f
                val wave = sin(u * 5.0f + phaseAngle) * 0.08f
                val d = abs(v - (center + wave))
                (1f - d * 1.65f).coerceIn(0f, 1f)
            }
            HalftonePattern.RADIAL -> {
                val cx = 0.5f
                val cy = 0.42f + (phase - 0.5f) * 0.28f
                val dist = hypot((u - cx) * aspect, v - cy)
                (1f - dist * 1.45f).coerceIn(0f, 1f)
            }
            HalftonePattern.DIAGONAL_WAVE -> {
                val w1 = sin((u * 4.2f + v * 5.2f) + phaseAngle) * 0.5f + 0.5f
                val w2 = cos((u * 2.6f - v * 3.8f) - phaseAngle * 0.5f) * 0.5f + 0.5f
                (w1 * 0.65f + w2 * 0.35f).coerceIn(0f, 1f)
            }
            HalftonePattern.INTERFERENCE -> {
                val d1 = hypot((u - 0.3f) * aspect, v - 0.32f)
                val d2 = hypot((u - 0.7f) * aspect, v - 0.68f)
                val r1 = sin(d1 * 18f - phaseAngle) * 0.5f + 0.5f
                val r2 = sin(d2 * 18f + phaseAngle) * 0.5f + 0.5f
                (r1 * 0.52f + r2 * 0.48f).coerceIn(0f, 1f)
            }
        }
    }

    private fun adjustRgbBrightness(color: Int, factor: Float): Int {
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    private fun fallbackAtmosphereColor(u: Float, v: Float, accent: Int, bg: Int): Int {
        val glow = exp(-hypot(u - 0.5f, v - 0.45f) * 3.2f)
        return TelemetryCalculator.blendColor(bg, accent, min(1f, glow))
    }

    private fun hashCell(col: Int, row: Int, seed: Int): Float {
        var h = col * 374761393 + row * 668265263 + seed * 1442695041
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return ((h and 0x7FFFFFFF).toFloat()) / 2147483647f
    }
}

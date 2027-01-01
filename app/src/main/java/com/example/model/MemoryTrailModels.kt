package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class MemoryClusterStyle(val label: String) {
    ORBITAL("Orbital"),
    SCATTER("Scatter"),
    CONSTELLATION("Stars"),
    BLOOM("Bloom"),
}

data class MemoryPoint(
    val id: Long,
    val xFraction: Float,
    val yFraction: Float,
    val colorInt: Int,
    val intensity: Float,
    val clusterSize: Float,
    val seed: Int,
    val clusterStyle: MemoryClusterStyle = MemoryClusterStyle.ORBITAL,
    val timestampMs: Long = System.currentTimeMillis(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("x", xFraction.toDouble())
        put("y", yFraction.toDouble())
        put("color", colorInt)
        put("intensity", intensity.toDouble())
        put("size", clusterSize.toDouble())
        put("seed", seed)
        put("style", clusterStyle.name)
        put("ts", timestampMs)
    }

    companion object {
        fun safeFiniteFloat(value: Double, fallback: Float, min: Float, max: Float): Float {
            if (!value.isFinite()) return fallback
            val f = value.toFloat()
            return if (f.isFinite()) f.coerceIn(min, max) else fallback
        }

        fun safeFiniteFloat(value: Float, fallback: Float, min: Float, max: Float): Float =
            if (value.isFinite()) value.coerceIn(min, max) else fallback

        const val MAX_POINTS_JSON_LENGTH = 64 * 1024
        const val MIN_RETAINED_POINTS = 4
        const val MAX_RETAINED_POINTS = 64

        fun fromJson(o: JSONObject): MemoryPoint = MemoryPoint(
            id = o.optLong("id", System.nanoTime()),
            xFraction = safeFiniteFloat(o.optDouble("x", 0.5), 0.5f, 0f, 1f),
            yFraction = safeFiniteFloat(o.optDouble("y", 0.5), 0.5f, 0f, 1f),
            colorInt = o.optInt("color", 0xFFD71921.toInt()),
            intensity = safeFiniteFloat(o.optDouble("intensity", 0.72), 0.72f, 0.1f, 1f),
            clusterSize = safeFiniteFloat(o.optDouble("size", 0.55), 0.55f, 0.15f, 1f),
            seed = o.optInt("seed", 1),
            clusterStyle = runCatching {
                MemoryClusterStyle.valueOf(o.optString("style", MemoryClusterStyle.ORBITAL.name))
            }.getOrDefault(MemoryClusterStyle.ORBITAL),
            timestampMs = o.optLong("ts", System.currentTimeMillis()),
        )

        fun listToJson(points: List<MemoryPoint>): String {
            val capped = if (points.size > MAX_RETAINED_POINTS) {
                points.takeLast(MAX_RETAINED_POINTS)
            } else {
                points
            }
            val arr = JSONArray()
            for (point in capped) arr.put(point.toJson())
            return arr.toString()
        }

        fun listFromJson(raw: String?): List<MemoryPoint> {
            if (raw.isNullOrBlank() || raw.length > MAX_POINTS_JSON_LENGTH) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                val total = arr.length()
                val startIdx = (total - MAX_RETAINED_POINTS).coerceAtLeast(0)
                buildList((total - startIdx).coerceAtLeast(0)) {
                    for (i in startIdx until total) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(fromJson(obj))
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

data class MemoryTrailConfig(
    val enabled: Boolean = false,
    val intensity: Float = 0.72f,
    val clusterSize: Float = 0.55f,
    val opacity: Float = 0.85f,
    val maxPatterns: Int = 24,
    val glowEnabled: Boolean = true,
    val useAccentColor: Boolean = true,
    val clusterStyle: MemoryClusterStyle = MemoryClusterStyle.ORBITAL,
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("enabled", enabled)
        put("intensity", MemoryPoint.safeFiniteFloat(intensity, 0.72f, 0.15f, 1f).toDouble())
        put("clusterSize", MemoryPoint.safeFiniteFloat(clusterSize, 0.55f, 0.2f, 1f).toDouble())
        put("opacity", MemoryPoint.safeFiniteFloat(opacity, 0.85f, 0.15f, 1f).toDouble())
        put("maxPatterns", maxPatterns.coerceIn(MemoryPoint.MIN_RETAINED_POINTS, MemoryPoint.MAX_RETAINED_POINTS))
        put("glowEnabled", glowEnabled)
        put("useAccentColor", useAccentColor)
        put("clusterStyle", clusterStyle.name)
    }

    fun toJson(): String = toJsonObject().toString()

    companion object {
        const val MAX_CONFIG_JSON_LENGTH = 4 * 1024

        fun fromJsonObject(o: JSONObject): MemoryTrailConfig = MemoryTrailConfig(
            enabled = o.optBoolean("enabled", false),
            intensity = MemoryPoint.safeFiniteFloat(o.optDouble("intensity", 0.72), 0.72f, 0.15f, 1f),
            clusterSize = MemoryPoint.safeFiniteFloat(o.optDouble("clusterSize", 0.55), 0.55f, 0.2f, 1f),
            opacity = MemoryPoint.safeFiniteFloat(o.optDouble("opacity", 0.85), 0.85f, 0.15f, 1f),
            maxPatterns = o.optInt("maxPatterns", 24).coerceIn(
                MemoryPoint.MIN_RETAINED_POINTS,
                MemoryPoint.MAX_RETAINED_POINTS,
            ),
            glowEnabled = o.optBoolean("glowEnabled", true),
            useAccentColor = o.optBoolean("useAccentColor", true),
            clusterStyle = runCatching {
                MemoryClusterStyle.valueOf(o.optString("clusterStyle", MemoryClusterStyle.ORBITAL.name))
            }.getOrDefault(MemoryClusterStyle.ORBITAL),
        )

        fun fromJson(raw: String?): MemoryTrailConfig {
            if (raw.isNullOrBlank() || raw.length > MAX_CONFIG_JSON_LENGTH) return MemoryTrailConfig()
            return runCatching { fromJsonObject(JSONObject(raw)) }.getOrDefault(MemoryTrailConfig())
        }
    }
}

/**
 * Deterministic, low-allocation organic dot-cluster generator for Memory Trail.
 * Uses pre-seeded PRNG math directly into reusable scratch arrays during Canvas rendering.
 */
object MemoryTrailGenerator {
    const val MAX_PARTICLES_PER_CLUSTER = 24
    private const val GOLDEN_ANGLE = 2.3999632f

    /**
     * Writes particle offsets into caller-provided arrays to avoid per-frame object allocations.
     * Returns the number of particles written (<= MAX_PARTICLES_PER_CLUSTER).
     */
    fun generateOffsets(
        point: MemoryPoint,
        spreadPx: Float,
        outDx: FloatArray,
        outDy: FloatArray,
        outRadiusFactor: FloatArray,
        outAlphaFactor: FloatArray,
        outIsRing: BooleanArray,
    ): Int {
        val capacity = outDx.size.coerceAtMost(MAX_PARTICLES_PER_CLUSTER)
        val count = (7 + (point.intensity * 13f).toInt() + (point.clusterSize * 4f).toInt())
            .coerceIn(6, capacity)
        var state = point.seed * 747796405 + -1403630843
        fun nextFloat(): Float {
            state = state * 1664525 + 1013904223
            return ((state ushr 8) and 0xFFFFFF).toFloat() / 16777215f
        }

        val baseAngle = nextFloat() * (PI * 2.0).toFloat()
        val effectiveSpread = spreadPx * (0.62f + point.clusterSize * 0.78f)

        return when (point.clusterStyle) {
            MemoryClusterStyle.ORBITAL -> {
                for (i in 0 until count) {
                    val t = i.toFloat() / count.coerceAtLeast(1).toFloat()
                    val jitter = (nextFloat() - 0.5f) * 0.28f
                    val angle = baseAngle + i * GOLDEN_ANGLE + jitter
                    val dist = sqrt(t) * effectiveSpread * (0.78f + nextFloat() * 0.36f)
                    outDx[i] = cos(angle) * dist
                    outDy[i] = sin(angle) * dist
                    outRadiusFactor[i] = (1.15f - t * 0.68f) * (0.82f + nextFloat() * 0.32f)
                    outAlphaFactor[i] = (1f - t * 0.58f).coerceIn(0.22f, 1f)
                    outIsRing[i] = (i == 0 && nextFloat() > 0.45f) || (i > count / 2 && nextFloat() > 0.78f)
                }
                count
            }

            MemoryClusterStyle.SCATTER -> {
                for (i in 0 until count) {
                    val angle = nextFloat() * (PI * 2.0).toFloat()
                    // Bias closer to origin for organic density falloff
                    val rNorm = nextFloat().pow(1.45f)
                    val dist = rNorm * effectiveSpread * 1.18f
                    outDx[i] = cos(angle) * dist
                    outDy[i] = sin(angle) * dist
                    outRadiusFactor[i] = (1.1f - rNorm * 0.72f) * (0.68f + nextFloat() * 0.55f)
                    outAlphaFactor[i] = (1f - rNorm * 0.62f).coerceIn(0.20f, 1f)
                    outIsRing[i] = nextFloat() > 0.85f
                }
                count
            }

            MemoryClusterStyle.CONSTELLATION -> {
                val starCount = count.coerceAtMost(14)
                val anchors = 3 + (nextFloat() * 2f).toInt()
                for (i in 0 until starCount) {
                    if (i < anchors) {
                        val aAngle = baseAngle + (i.toFloat() / anchors) * (PI * 2.0).toFloat() + (nextFloat() - 0.5f) * 0.65f
                        val aDist = effectiveSpread * (0.35f + nextFloat() * 0.68f)
                        outDx[i] = cos(aAngle) * aDist
                        outDy[i] = sin(aAngle) * aDist
                        outRadiusFactor[i] = 0.92f + nextFloat() * 0.45f
                        outAlphaFactor[i] = 0.88f + nextFloat() * 0.12f
                        outIsRing[i] = i == 0
                    } else {
                        val parent = i % anchors
                        val subAngle = nextFloat() * (PI * 2.0).toFloat()
                        val subDist = effectiveSpread * (0.12f + nextFloat() * 0.34f)
                        outDx[i] = outDx[parent] + cos(subAngle) * subDist
                        outDy[i] = outDy[parent] + sin(subAngle) * subDist
                        outRadiusFactor[i] = 0.32f + nextFloat() * 0.36f
                        outAlphaFactor[i] = 0.38f + nextFloat() * 0.38f
                        outIsRing[i] = false
                    }
                }
                starCount
            }

            MemoryClusterStyle.BLOOM -> {
                val petals = 5 + (nextFloat() * 3f).toInt()
                outDx[0] = 0f
                outDy[0] = 0f
                outRadiusFactor[0] = 1.05f
                outAlphaFactor[0] = 0.95f
                outIsRing[0] = true
                for (i in 1 until count) {
                    val ringIdx = (i - 1) / petals
                    val petalIdx = (i - 1) % petals
                    val ringFactor = (ringIdx + 1).toFloat() / ((count / petals).coerceAtLeast(1) + 0.6f)
                    val angle = baseAngle + (petalIdx.toFloat() / petals) * (PI * 2.0).toFloat() + ringIdx * 0.38f + (nextFloat() - 0.5f) * 0.16f
                    val dist = effectiveSpread * ringFactor * (0.85f + nextFloat() * 0.25f)
                    outDx[i] = cos(angle) * dist
                    outDy[i] = sin(angle) * dist
                    outRadiusFactor[i] = (0.92f - ringFactor * 0.45f).coerceAtLeast(0.32f)
                    outAlphaFactor[i] = (0.86f - ringFactor * 0.48f).coerceIn(0.22f, 0.92f)
                    outIsRing[i] = ringIdx >= 2 && nextFloat() > 0.65f
                }
                count
            }
        }
    }

    /**
     * Generates a fresh organic [MemoryPoint] at normalized screen coordinates.
     */
    fun createPoint(
        xFraction: Float,
        yFraction: Float,
        config: DotConfig,
        nowMs: Long = System.currentTimeMillis(),
        uniqueId: Long? = null,
    ): MemoryPoint {
        val safeX = MemoryPoint.safeFiniteFloat(xFraction, 0.5f, 0f, 1f)
        val safeY = MemoryPoint.safeFiniteFloat(yFraction, 0.5f, 0f, 1f)
        val trail = config.memoryTrailConfig
        val safeIntensity = MemoryPoint.safeFiniteFloat(trail.intensity, 0.72f, 0.1f, 1f)
        val safeSize = MemoryPoint.safeFiniteFloat(trail.clusterSize, 0.55f, 0.15f, 1f)
        val resolvedId = uniqueId ?: (nowMs xor ((safeX * 10000f).toLong() shl 16) xor (safeY * 10000f).toLong())
        val colorInt = if (trail.useAccentColor) config.accentColor else config.dotColor
        val seed = ((safeX * 9973f).toInt() * 31) xor
            ((safeY * 7919f).toInt() * 17) xor
            ((nowMs and 0xFFFFL).toInt() * 13) xor
            config.seed
        return MemoryPoint(
            id = resolvedId,
            xFraction = safeX,
            yFraction = safeY,
            colorInt = colorInt,
            intensity = safeIntensity,
            clusterSize = safeSize,
            seed = seed,
            clusterStyle = trail.clusterStyle,
            timestampMs = nowMs,
        )
    }
}

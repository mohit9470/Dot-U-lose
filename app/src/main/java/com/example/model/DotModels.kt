package com.example.model

import android.graphics.Color as AndroidColor
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

import java.util.Calendar
import java.util.Locale

enum class DotStyle(val label: String, val subtitle: String, val code: String) {
    STATIC_MATRIX("Matrix", "Uniform geometric grid", "01"),
    HALFTONE_WAVE("Halftone", "Gradient & wave density", "02"),
    LIVE_INTERACTIVE("Live", "Touch, tilt & charging", "03"),
    ATMOSPHERE_PHOTO("Atmosphere", "Dot-matrix glass filter", "04"),
    YEAR_CALENDAR("Year", "365-day progress calendar", "05"),
}

enum class CalendarLayout(val label: String) {
    GRID("Grid"),
    MONTHS("Months"),
}

data class YearProgressInfo(
    val year: Int,
    val dayOfYear: Int,
    val totalDays: Int,
    val daysPerMonth: IntArray,
) {
    val daysRemaining: Int get() = (totalDays - dayOfYear).coerceAtLeast(0)
    val progressPercent: Float get() = ((dayOfYear.toFloat() / totalDays.coerceAtLeast(1)) * 100f).coerceIn(0f, 100f)

    override fun equals(other: Any?): Boolean =
        other is YearProgressInfo &&
            year == other.year &&
            dayOfYear == other.dayOfYear &&
            totalDays == other.totalDays &&
            daysPerMonth.contentEquals(other.daysPerMonth)

    override fun hashCode(): Int {
        var result = year
        result = 31 * result + dayOfYear
        result = 31 * result + totalDays
        result = 31 * result + daysPerMonth.contentHashCode()
        return result
    }
}

object YearCalendarCalculator {
    val monthLabels: List<String> = listOf(
        "JAN", "FEB", "MAR", "APR", "MAY", "JUN",
        "JUL", "AUG", "SEP", "OCT", "NOV", "DEC",
    )

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysPerMonthFor(year: Int): IntArray = intArrayOf(
        31,
        if (isLeapYear(year)) 29 else 28,
        31, 30, 31, 30,
        31, 31, 30, 31, 30, 31,
    )

    fun compute(calendar: Calendar = Calendar.getInstance()): YearProgressInfo {
        val year = calendar.get(Calendar.YEAR)
        val totalDays = if (isLeapYear(year)) 366 else 365
        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR).coerceIn(1, totalDays)
        return YearProgressInfo(
            year = year,
            dayOfYear = dayOfYear,
            totalDays = totalDays,
            daysPerMonth = daysPerMonthFor(year),
        )
    }

    fun formatSummary(info: YearProgressInfo): String = String.format(
        Locale.US,
        "%d · DAY %d/%d · %.0f%%",
        info.year,
        info.dayOfYear,
        info.totalDays,
        info.progressPercent,
    )
}

enum class DotShape(val label: String) {
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Square"),
    DIAMOND("Diamond"),
    RING("Ring"),
}

enum class GridLayout(val label: String) {
    SQUARE("Grid"),
    STAGGERED("Hex"),
}

enum class HalftonePattern(val label: String) {
    HORIZON("Horizon"),
    RADIAL("Radial"),
    DIAGONAL_WAVE("Wave"),
    INTERFERENCE("Rings"),
}

enum class AtmosphereTint(val label: String) {
    ORIGINAL("Original"),
    MONOCHROME("Mono"),
    CRIMSON_DUO("Crimson"),
    E_INK("E-Ink"),
}

enum class AtmosphereSource(
    val id: String,
    val label: String,
    @DrawableRes val resId: Int,
) {
    BRUTALIST_ARCH("arch", "Monolith", R.drawable.img_atmos_arch),
    LUMINOUS_NEBULA("nebula", "Prism", R.drawable.img_atmos_nebula),
    MIST_BOTANICAL("botanical", "Botanic", R.drawable.img_atmos_botanical),
}

enum class PaletteFamily(val label: String) {
    INDUSTRIAL("Industrial"),
    E_INK("E-Ink / Paper"),
    MATERIAL_YOU("Pastel You"),
}

data class DotPalette(
    val id: String,
    val name: String,
    val family: PaletteFamily,
    val backgroundColor: Int,
    val dotColor: Int,
    val accentColor: Int,
)

object PresetCatalog {
    val palettes: List<DotPalette> = listOf(
        DotPalette(
            id = "cyber_crimson",
            name = "Cyber Red",
            family = PaletteFamily.INDUSTRIAL,
            backgroundColor = 0xFF000000.toInt(),
            dotColor = 0xFF222222.toInt(),
            accentColor = 0xFFD71921.toInt(),
        ),
        DotPalette(
            id = "obsidian_white",
            name = "Obsidian",
            family = PaletteFamily.INDUSTRIAL,
            backgroundColor = 0xFF000000.toInt(),
            dotColor = 0xFF2E2E32.toInt(),
            accentColor = 0xFFF5F5F5.toInt(),
        ),
        DotPalette(
            id = "phosphor_amber",
            name = "Terminal",
            family = PaletteFamily.INDUSTRIAL,
            backgroundColor = 0xFF050504.toInt(),
            dotColor = 0xFF2B2418.toInt(),
            accentColor = 0xFFEFA93A.toInt(),
        ),
        DotPalette(
            id = "retro_eink",
            name = "E-Ink",
            family = PaletteFamily.E_INK,
            backgroundColor = 0xFFF4EFE6.toInt(),
            dotColor = 0xFF2C3238.toInt(),
            accentColor = 0xFFB84A39.toInt(),
        ),
        DotPalette(
            id = "paper_minimal",
            name = "Paper",
            family = PaletteFamily.E_INK,
            backgroundColor = 0xFFF5F5F5.toInt(),
            dotColor = 0xFFC2C2C2.toInt(),
            accentColor = 0xFF1A1A1A.toInt(),
        ),
        DotPalette(
            id = "pastel_sage",
            name = "Sage",
            family = PaletteFamily.MATERIAL_YOU,
            backgroundColor = 0xFFCDD8C8.toInt(),
            dotColor = 0xFF83997E.toInt(),
            accentColor = 0xFF2D422A.toInt(),
        ),
        DotPalette(
            id = "muted_lavender",
            name = "Lavender",
            family = PaletteFamily.MATERIAL_YOU,
            backgroundColor = 0xFFD8D1E3.toInt(),
            dotColor = 0xFF9486AE.toInt(),
            accentColor = 0xFF3A2D54.toInt(),
        ),
        DotPalette(
            id = "terracotta_clay",
            name = "Terracotta",
            family = PaletteFamily.MATERIAL_YOU,
            backgroundColor = 0xFFE2B8A4.toInt(),
            dotColor = 0xFFB47B63.toInt(),
            accentColor = 0xFF5D2D1D.toInt(),
        ),
    )

    val customColorChoices: List<Int> = listOf(
        0xFF000000.toInt(),
        0xFF0D0D10.toInt(),
        0xFF1B1C20.toInt(),
        0xFF222222.toInt(),
        0xFF3D3D42.toInt(),
        0xFF6B6B73.toInt(),
        0xFFD71921.toInt(),
        0xFFEFA93A.toInt(),
        0xFF38C976.toInt(),
        0xFF4CA5E8.toInt(),
        0xFFF4EFE6.toInt(),
        0xFFF5F5F5.toInt(),
        0xFFCDD8C8.toInt(),
        0xFFD8D1E3.toInt(),
        0xFFE2B8A4.toInt(),
        0xFF2C3238.toInt(),
    )

    val featuredPresets: List<DotPreset> = listOf(
        DotPreset(
            id = "curated_stealth_led",
            name = "Stealth LED",
            tag = "AMOLED 96%",
            config = DotConfig(
                style = DotStyle.STATIC_MATRIX,
                spacingDp = 16f,
                dotSizeRatio = 0.28f,
                shape = DotShape.CIRCLE,
                gridLayout = GridLayout.SQUARE,
                accentDensity = 0.018f,
                backgroundColor = 0xFF000000.toInt(),
                dotColor = 0xFF222222.toInt(),
                accentColor = 0xFFD71921.toInt(),
                paletteId = "cyber_crimson",
                seed = 101,
            ),
        ),
        DotPreset(
            id = "curated_glyph_horizon",
            name = "Glyph Horizon",
            tag = "Halftone",
            config = DotConfig(
                style = DotStyle.HALFTONE_WAVE,
                spacingDp = 18f,
                dotSizeRatio = 0.72f,
                shape = DotShape.CIRCLE,
                gridLayout = GridLayout.STAGGERED,
                halftonePattern = HalftonePattern.HORIZON,
                wavePhase = 0.35f,
                contrast = 1.2f,
                accentDensity = 0.025f,
                backgroundColor = 0xFF000000.toInt(),
                dotColor = 0xFF38383E.toInt(),
                accentColor = 0xFFD71921.toInt(),
                paletteId = "cyber_crimson",
                seed = 202,
            ),
        ),
        DotPreset(
            id = "curated_kinetic_tilt",
            name = "Kinetic Field",
            tag = "Live Gyro",
            config = DotConfig(
                style = DotStyle.LIVE_INTERACTIVE,
                spacingDp = 20f,
                dotSizeRatio = 0.38f,
                shape = DotShape.CIRCLE,
                gridLayout = GridLayout.STAGGERED,
                accentDensity = 0.02f,
                tiltReactive = true,
                touchRipple = true,
                chargingPulse = true,
                ambientPulse = true,
                backgroundColor = 0xFF000000.toInt(),
                dotColor = 0xFF2C2C32.toInt(),
                accentColor = 0xFFD71921.toInt(),
                paletteId = "cyber_crimson",
                seed = 303,
            ),
        ),
        DotPreset(
            id = "curated_atmos_monolith",
            name = "Crimson Glass",
            tag = "Atmosphere",
            config = DotConfig(
                style = DotStyle.ATMOSPHERE_PHOTO,
                spacingDp = 13f,
                dotSizeRatio = 0.84f,
                shape = DotShape.CIRCLE,
                gridLayout = GridLayout.SQUARE,
                atmosphereSourceId = AtmosphereSource.BRUTALIST_ARCH.id,
                atmosphereTint = AtmosphereTint.ORIGINAL,
                atmosphereGlow = 0.35f,
                atmosphereBrightness = 1.15f,
                backgroundColor = 0xFF000000.toInt(),
                dotColor = 0xFF2E2E32.toInt(),
                accentColor = 0xFFD71921.toInt(),
                paletteId = "obsidian_white",
                seed = 404,
            ),
        ),
        DotPreset(
            id = "curated_atmos_prism",
            name = "Prism Mosaic",
            tag = "Atmosphere",
            config = DotConfig(
                style = DotStyle.ATMOSPHERE_PHOTO,
                spacingDp = 12f,
                dotSizeRatio = 0.82f,
                shape = DotShape.CIRCLE,
                gridLayout = GridLayout.STAGGERED,
                atmosphereSourceId = AtmosphereSource.LUMINOUS_NEBULA.id,
                atmosphereTint = AtmosphereTint.ORIGINAL,
                atmosphereGlow = 0.65f,
                atmosphereBrightness = 1.25f,
                backgroundColor = 0xFF000000.toInt(),
                dotColor = 0xFF2E2E32.toInt(),
                accentColor = 0xFFF5F5F5.toInt(),
                paletteId = "obsidian_white",
                seed = 505,
            ),
        ),
        DotPreset(
            id = "curated_eink_journal",
            name = "Dot Journal",
            tag = "Retro E-Ink",
            config = DotConfig(
                style = DotStyle.STATIC_MATRIX,
                spacingDp = 22f,
                dotSizeRatio = 0.22f,
                shape = DotShape.CIRCLE,
                gridLayout = GridLayout.SQUARE,
                accentDensity = 0.012f,
                backgroundColor = 0xFFF4EFE6.toInt(),
                dotColor = 0xFF2C3238.toInt(),
                accentColor = 0xFFB84A39.toInt(),
                paletteId = "retro_eink",
                seed = 606,
            ),
        ),
        DotPreset(
            id = "curated_eink_rings",
            name = "Press Relief",
            tag = "E-Ink Wave",
            config = DotConfig(
                style = DotStyle.HALFTONE_WAVE,
                spacingDp = 17f,
                dotSizeRatio = 0.68f,
                shape = DotShape.DIAMOND,
                gridLayout = GridLayout.STAGGERED,
                halftonePattern = HalftonePattern.INTERFERENCE,
                wavePhase = 0.1f,
                contrast = 1.05f,
                accentDensity = 0.0f,
                backgroundColor = 0xFFF5F5F5.toInt(),
                dotColor = 0xFFB4B4B4.toInt(),
                accentColor = 0xFF1A1A1A.toInt(),
                paletteId = "paper_minimal",
                seed = 707,
            ),
        ),
        DotPreset(
            id = "curated_sage_wave",
            name = "Sage Breeze",
            tag = "Pastel You",
            config = DotConfig(
                style = DotStyle.HALFTONE_WAVE,
                spacingDp = 19f,
                dotSizeRatio = 0.72f,
                shape = DotShape.CIRCLE,
                gridLayout = GridLayout.STAGGERED,
                halftonePattern = HalftonePattern.DIAGONAL_WAVE,
                wavePhase = 0.55f,
                contrast = 0.9f,
                accentDensity = 0.015f,
                backgroundColor = 0xFFCDD8C8.toInt(),
                dotColor = 0xFF83997E.toInt(),
                accentColor = 0xFF2D422A.toInt(),
                paletteId = "pastel_sage",
                seed = 808,
            ),
        ),
        DotPreset(
            id = "curated_lavender_live",
            name = "Aura Matrix",
            tag = "Pastel Live",
            config = DotConfig(
                style = DotStyle.LIVE_INTERACTIVE,
                spacingDp = 22f,
                dotSizeRatio = 0.42f,
                shape = DotShape.ROUNDED_SQUARE,
                gridLayout = GridLayout.SQUARE,
                accentDensity = 0.02f,
                tiltReactive = true,
                touchRipple = true,
                chargingPulse = false,
                ambientPulse = true,
                backgroundColor = 0xFFD8D1E3.toInt(),
                dotColor = 0xFF9486AE.toInt(),
                accentColor = 0xFF3A2D54.toInt(),
                paletteId = "muted_lavender",
                seed = 909,
            ),
        ),
        DotPreset(
            id = "curated_terracotta_radial",
            name = "Clay Pulse",
            tag = "Pastel You",
            config = DotConfig(
                style = DotStyle.HALFTONE_WAVE,
                spacingDp = 16f,
                dotSizeRatio = 0.70f,
                shape = DotShape.RING,
                gridLayout = GridLayout.SQUARE,
                halftonePattern = HalftonePattern.RADIAL,
                wavePhase = 0.4f,
                contrast = 1.15f,
                accentDensity = 0.02f,
                backgroundColor = 0xFFE2B8A4.toInt(),
                dotColor = 0xFFB47B63.toInt(),
                accentColor = 0xFF5D2D1D.toInt(),
                paletteId = "terracotta_clay",
                seed = 1010,
            ),
        ),
        DotPreset(
            id = "curated_atmos_botanic",
            name = "Mist Herbarium",
            tag = "E-Ink Photo",
            config = DotConfig(
                style = DotStyle.ATMOSPHERE_PHOTO,
                spacingDp = 14f,
                dotSizeRatio = 0.80f,
                shape = DotShape.CIRCLE,
                gridLayout = GridLayout.STAGGERED,
                atmosphereSourceId = AtmosphereSource.MIST_BOTANICAL.id,
                atmosphereTint = AtmosphereTint.ORIGINAL,
                atmosphereGlow = 0.1f,
                atmosphereBrightness = 1.0f,
                backgroundColor = 0xFFF4EFE6.toInt(),
                dotColor = 0xFF2C3238.toInt(),
                accentColor = 0xFFB84A39.toInt(),
                paletteId = "retro_eink",
                seed = 1111,
            ),
        ),
        DotPreset(
            id = "curated_terminal_punch",
            name = "Punch Card",
            tag = "Amber LED",
            config = DotConfig(
                style = DotStyle.STATIC_MATRIX,
                spacingDp = 15f,
                dotSizeRatio = 0.46f,
                shape = DotShape.ROUNDED_SQUARE,
                gridLayout = GridLayout.SQUARE,
                accentDensity = 0.032f,
                backgroundColor = 0xFF050504.toInt(),
                dotColor = 0xFF2B2418.toInt(),
                accentColor = 0xFFEFA93A.toInt(),
                paletteId = "phosphor_amber",
                seed = 1212,
            ),
        ),
        DotPreset(
            id = "curated_year_amoled",
            name = "Year Progress",
            tag = "Calendar Grid",
            config = DotConfig(
                style = DotStyle.YEAR_CALENDAR,
                spacingDp = 16f,
                dotSizeRatio = 0.62f,
                shape = DotShape.CIRCLE,
                calendarLayout = CalendarLayout.GRID,
                calendarHighlightToday = true,
                calendarShowLabel = true,
                calendarAccentFill = false,
                backgroundColor = 0xFF000000.toInt(),
                dotColor = 0xFF222222.toInt(),
                accentColor = 0xFFD71921.toInt(),
                paletteId = "cyber_crimson",
                seed = 1313,
            ),
        ),
        DotPreset(
            id = "curated_year_eink",
            name = "E-Ink Year",
            tag = "12 Months",
            config = DotConfig(
                style = DotStyle.YEAR_CALENDAR,
                spacingDp = 16f,
                dotSizeRatio = 0.66f,
                shape = DotShape.CIRCLE,
                calendarLayout = CalendarLayout.MONTHS,
                calendarHighlightToday = true,
                calendarShowLabel = true,
                calendarAccentFill = false,
                backgroundColor = 0xFFF4EFE6.toInt(),
                dotColor = 0xFFCFC6B8.toInt(),
                accentColor = 0xFFB84A39.toInt(),
                paletteId = "retro_eink",
                seed = 1414,
            ),
        ),
    )

    fun paletteById(id: String): DotPalette =
        palettes.firstOrNull { it.id == id } ?: palettes.first()

    fun atmosphereSourceById(id: String): AtmosphereSource =
        AtmosphereSource.entries.firstOrNull { it.id == id } ?: AtmosphereSource.BRUTALIST_ARCH
}

data class DotPreset(
    val id: String,
    val name: String,
    val tag: String,
    val config: DotConfig,
)

data class DotConfig(
    val style: DotStyle = DotStyle.STATIC_MATRIX,
    val spacingDp: Float = 16f,
    val dotSizeRatio: Float = 0.30f,
    val shape: DotShape = DotShape.CIRCLE,
    val gridLayout: GridLayout = GridLayout.SQUARE,
    val halftonePattern: HalftonePattern = HalftonePattern.HORIZON,
    val wavePhase: Float = 0.35f,
    val contrast: Float = 1.15f,
    val accentDensity: Float = 0.02f,
    val tiltReactive: Boolean = true,
    val touchRipple: Boolean = true,
    val chargingPulse: Boolean = true,
    val ambientPulse: Boolean = true,
    val atmosphereSourceId: String = AtmosphereSource.BRUTALIST_ARCH.id,
    val atmosphereCustomUri: String? = null,
    val atmosphereTint: AtmosphereTint = AtmosphereTint.ORIGINAL,
    val atmosphereGlow: Float = 0.35f,
    val atmosphereBrightness: Float = 1.15f,
    val backgroundColor: Int = 0xFF000000.toInt(),
    val dotColor: Int = 0xFF222222.toInt(),
    val accentColor: Int = 0xFFD71921.toInt(),
    val paletteId: String = "cyber_crimson",
    val seed: Int = 101,
    val memoryTrailConfig: MemoryTrailConfig = MemoryTrailConfig(),
    val memoryPoints: List<MemoryPoint> = emptyList(),
    val calendarLayout: CalendarLayout = CalendarLayout.GRID,
    val calendarHighlightToday: Boolean = true,
    val calendarShowLabel: Boolean = true,
    val calendarAccentFill: Boolean = false,
) {
    fun toJson(): String = JSONObject().apply {
        put("style", style.name)
        put("spacingDp", spacingDp.toDouble())
        put("dotSizeRatio", dotSizeRatio.toDouble())
        put("shape", shape.name)
        put("gridLayout", gridLayout.name)
        put("halftonePattern", halftonePattern.name)
        put("wavePhase", wavePhase.toDouble())
        put("contrast", contrast.toDouble())
        put("accentDensity", accentDensity.toDouble())
        put("tiltReactive", tiltReactive)
        put("touchRipple", touchRipple)
        put("chargingPulse", chargingPulse)
        put("ambientPulse", ambientPulse)
        put("atmosphereSourceId", atmosphereSourceId)
        if (atmosphereCustomUri != null) put("atmosphereCustomUri", atmosphereCustomUri)
        put("atmosphereTint", atmosphereTint.name)
        put("atmosphereGlow", atmosphereGlow.toDouble())
        put("atmosphereBrightness", atmosphereBrightness.toDouble())
        put("backgroundColor", backgroundColor)
        put("dotColor", dotColor)
        put("accentColor", accentColor)
        put("paletteId", paletteId)
        put("seed", seed)
        put("memoryTrailConfig", memoryTrailConfig.toJsonObject())
        if (memoryPoints.isNotEmpty()) {
            put("memoryPoints", MemoryPoint.listToJson(memoryPoints))
        }
        put("calendarLayout", calendarLayout.name)
        put("calendarHighlightToday", calendarHighlightToday)
        put("calendarShowLabel", calendarShowLabel)
        put("calendarAccentFill", calendarAccentFill)
    }.toString()

    companion object {
        const val MAX_CONFIG_JSON_LENGTH = 128 * 1024
        const val MAX_IDENTIFIER_LENGTH = 64
        const val MAX_CUSTOM_URI_LENGTH = 2048

        fun sanitizeIdentifier(raw: String?, fallback: String): String {
            if (raw.isNullOrBlank()) return fallback
            val cleaned = raw.trim().take(MAX_IDENTIFIER_LENGTH)
            return if (cleaned.isNotEmpty() && cleaned.all { it.isLetterOrDigit() || it == '_' || it == '-' }) {
                cleaned
            } else {
                fallback
            }
        }

        fun sanitizeCustomUri(raw: String?): String? {
            if (raw.isNullOrBlank() || raw.length > MAX_CUSTOM_URI_LENGTH) return null
            val trimmed = raw.trim()
            if (trimmed.equals("null", ignoreCase = true)) return null
            if (trimmed.any { it.code < 0x20 || it.code == 0x7F }) return null
            if (!trimmed.startsWith("content://", ignoreCase = true)) return null
            return trimmed
        }

        fun fromJson(json: String): DotConfig {
            if (json.length > MAX_CONFIG_JSON_LENGTH) return DotConfig()
            return runCatching {
                val o = JSONObject(json)
                val rawUri = if (o.has("atmosphereCustomUri") && !o.isNull("atmosphereCustomUri")) {
                    o.optString("atmosphereCustomUri")
                } else {
                    null
                }
                DotConfig(
                    style = enumOrDefault(o.optString("style"), DotStyle.STATIC_MATRIX),
                    spacingDp = MemoryPoint.safeFiniteFloat(o.optDouble("spacingDp", 16.0), 16f, 8f, 38f),
                    dotSizeRatio = MemoryPoint.safeFiniteFloat(o.optDouble("dotSizeRatio", 0.30), 0.30f, 0.12f, 0.92f),
                    shape = enumOrDefault(o.optString("shape"), DotShape.CIRCLE),
                    gridLayout = enumOrDefault(o.optString("gridLayout"), GridLayout.SQUARE),
                    halftonePattern = enumOrDefault(o.optString("halftonePattern"), HalftonePattern.HORIZON),
                    wavePhase = MemoryPoint.safeFiniteFloat(o.optDouble("wavePhase", 0.35), 0.35f, 0f, 1f),
                    contrast = MemoryPoint.safeFiniteFloat(o.optDouble("contrast", 1.15), 1.15f, 0.4f, 2.2f),
                    accentDensity = MemoryPoint.safeFiniteFloat(o.optDouble("accentDensity", 0.02), 0.02f, 0f, 0.12f),
                    tiltReactive = o.optBoolean("tiltReactive", true),
                    touchRipple = o.optBoolean("touchRipple", true),
                    chargingPulse = o.optBoolean("chargingPulse", true),
                    ambientPulse = o.optBoolean("ambientPulse", true),
                    atmosphereSourceId = sanitizeIdentifier(
                        o.optString("atmosphereSourceId"),
                        AtmosphereSource.BRUTALIST_ARCH.id,
                    ),
                    atmosphereCustomUri = sanitizeCustomUri(rawUri),
                    atmosphereTint = enumOrDefault(o.optString("atmosphereTint"), AtmosphereTint.ORIGINAL),
                    atmosphereGlow = MemoryPoint.safeFiniteFloat(o.optDouble("atmosphereGlow", 0.35), 0.35f, 0f, 1f),
                    atmosphereBrightness = MemoryPoint.safeFiniteFloat(o.optDouble("atmosphereBrightness", 1.15), 1.15f, 0.5f, 1.8f),
                    backgroundColor = o.optInt("backgroundColor", 0xFF000000.toInt()),
                    dotColor = o.optInt("dotColor", 0xFF222222.toInt()),
                    accentColor = o.optInt("accentColor", 0xFFD71921.toInt()),
                    paletteId = sanitizeIdentifier(o.optString("paletteId"), "cyber_crimson"),
                    seed = o.optInt("seed", 101),
                    memoryTrailConfig = o.optJSONObject("memoryTrailConfig")
                        ?.let { MemoryTrailConfig.fromJsonObject(it) }
                        ?: MemoryTrailConfig(),
                    memoryPoints = if (o.has("memoryPoints") && !o.isNull("memoryPoints")) {
                        MemoryPoint.listFromJson(o.optString("memoryPoints"))
                    } else {
                        emptyList()
                    },
                    calendarLayout = enumOrDefault(o.optString("calendarLayout"), CalendarLayout.GRID),
                    calendarHighlightToday = o.optBoolean("calendarHighlightToday", true),
                    calendarShowLabel = o.optBoolean("calendarShowLabel", true),
                    calendarAccentFill = o.optBoolean("calendarAccentFill", false),
                )
            }.getOrDefault(DotConfig())
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
            runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }
}

data class AmoledTelemetry(
    val amoledOffPercent: Float,
    val contrastRatio: Float,
    val legibilityLabel: String,
    val materialSeedPrimary: Color,
    val materialSeedContainer: Color,
    val materialSeedSurface: Color,
) {
    val isTrueAmoled: Boolean get() = amoledOffPercent >= 70f
}

object TelemetryCalculator {
    fun compute(config: DotConfig): AmoledTelemetry {
        val bgLum = relativeLuminance(config.backgroundColor)
        val dotLum = relativeLuminance(config.dotColor)
        val shapeFactor = when (config.shape) {
            DotShape.CIRCLE -> (PI / 4.0).toFloat()
            DotShape.ROUNDED_SQUARE -> 0.88f
            DotShape.DIAMOND -> 0.50f
            DotShape.RING -> 0.36f
        }
        val effectiveRatio = when (config.style) {
            DotStyle.HALFTONE_WAVE -> config.dotSizeRatio * 0.62f
            DotStyle.ATMOSPHERE_PHOTO -> config.dotSizeRatio * 0.55f
            else -> config.dotSizeRatio
        }.coerceIn(0.08f, 0.95f)
        val trailPenalty = if (config.memoryTrailConfig.enabled && config.memoryPoints.isNotEmpty()) {
            (config.memoryPoints.size * 0.0022f * config.memoryTrailConfig.clusterSize * config.memoryTrailConfig.opacity)
                .coerceIn(0f, 0.09f)
        } else {
            0f
        }
        val dotAreaFraction = (effectiveRatio * effectiveRatio * shapeFactor + trailPenalty).coerceIn(0.01f, 0.94f)

        val bgDarkness = (1f - bgLum.pow(0.45f)).coerceIn(0f, 1f)
        val amoledOff = ((1f - dotAreaFraction) * bgDarkness * 100f).coerceIn(0f, 99.6f)

        val hi = max(bgLum, dotLum)
        val lo = min(bgLum, dotLum)
        val contrast = ((hi + 0.05f) / (lo + 0.05f)).coerceIn(1f, 21f)

        val legibility = when {
            contrast < 1.35f -> "Ultra Subtle"
            contrast < 2.2f -> "Balanced"
            contrast < 4.5f -> "Crisp"
            else -> "High Contrast"
        }

        val primary = Color(config.accentColor)
        val container = blendColor(config.backgroundColor, config.accentColor, 0.24f)
        val surface = blendColor(config.backgroundColor, config.dotColor, 0.35f)

        return AmoledTelemetry(
            amoledOffPercent = amoledOff,
            contrastRatio = contrast,
            legibilityLabel = legibility,
            materialSeedPrimary = primary,
            materialSeedContainer = Color(container),
            materialSeedSurface = Color(surface),
        )
    }

    fun relativeLuminance(colorInt: Int): Float {
        fun channel(c: Int): Float {
            val s = c / 255f
            return if (s <= 0.03928f) s / 12.92f else ((s + 0.055f) / 1.055f).pow(2.4f)
        }
        val r = channel(AndroidColor.red(colorInt))
        val g = channel(AndroidColor.green(colorInt))
        val b = channel(AndroidColor.blue(colorInt))
        return (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
    }

    fun blendColor(from: Int, to: Int, fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f)
        val inv = 1f - f
        val r = (AndroidColor.red(from) * inv + AndroidColor.red(to) * f).toInt().coerceIn(0, 255)
        val g = (AndroidColor.green(from) * inv + AndroidColor.green(to) * f).toInt().coerceIn(0, 255)
        val b = (AndroidColor.blue(from) * inv + AndroidColor.blue(to) * f).toInt().coerceIn(0, 255)
        return AndroidColor.rgb(r, g, b)
    }

    fun colorHex(colorInt: Int): String = String.format("#%06X", 0xFFFFFF and colorInt)

    fun isDarkColor(colorInt: Int): Boolean = relativeLuminance(colorInt) < 0.35f
}

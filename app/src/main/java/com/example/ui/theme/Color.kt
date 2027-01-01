package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.DotConfig
import com.example.model.PaletteFamily
import com.example.model.PresetCatalog
import com.example.model.TelemetryCalculator

// Foundational Obsidian Frost dark tokens (Industrial / Cyberpunk)
val ObsidianBackground = Color(0xFF080B10)
val ObsidianSurface = Color(0xFF111720)
val ObsidianElevated = Color(0xFF171F2A)
val ObsidianSubtle = Color(0xFF0D1219)
val ObsidianForeground = Color(0xFFF3F5F7)
val ObsidianSecondary = Color(0xFFAAB4C0)
val ObsidianDivider = Color(0x14FFFFFF)
val ObsidianGlassBorder = Color(0xFFFFFFFF)

// Signature accents
val SignalCrimson = Color(0xFFD71921)
val SignalCrimsonSoft = Color(0xFFFFB4B0)
val TerminalEmerald = Color(0xFF38C976)
val AmberPulse = Color(0xFFEFA93A)
val DestructiveRed = Color(0xFFE55353)
val DestructiveInk = Color(0xFFB3261E)

// Warm Retro E-Ink / Paper chrome tokens (matte parchment, never forced dark glass)
val PaperCanvas = Color(0xFFF3EEE5)
val PaperSurface = Color(0xFFECE5D8)
val PaperElevated = Color(0xFFE3DACB)
val PaperSubtle = Color(0xFFF7F3EC)
val PaperInk = Color(0xFF1B2026)
val PaperInkSecondary = Color(0xFF565E66)
val PaperDivider = Color(0x1A1B2026)

/**
 * Resolves a cohesive, WCAG-aware UI chrome palette from the active DotMatrix wallpaper theme.
 * Preserves Industrial smoked glass, Retro E-Ink matte paper, and Pastel Material You frost.
 */
fun resolveChromePalette(config: DotConfig): DotChromePalette {
    val catalogPalette = PresetCatalog.palettes.firstOrNull { it.id == config.paletteId }
    val family = catalogPalette?.family ?: if (TelemetryCalculator.isDarkColor(config.backgroundColor)) {
        PaletteFamily.INDUSTRIAL
    } else {
        PaletteFamily.E_INK
    }

    val rawAccent = config.accentColor
    val isDarkBg = when (family) {
        PaletteFamily.INDUSTRIAL -> true
        PaletteFamily.E_INK -> false
        PaletteFamily.MATERIAL_YOU -> TelemetryCalculator.isDarkColor(config.backgroundColor)
    }

    return when {
        // 1. Industrial / Cyberpunk — Smoked Obsidian Glass
        isDarkBg -> {
            val accentColor = ensureReadableAccent(rawAccent, ObsidianBackground.toArgbInt())
            val accent = Color(accentColor)
            val onAccent = if (TelemetryCalculator.isDarkColor(accentColor)) Color(0xFFF8FAFC) else Color(0xFF0A0D12)
            val softContainer = Color(TelemetryCalculator.blendColor(0xFF111720.toInt(), accentColor, 0.22f))
            val onSoft = if (TelemetryCalculator.isDarkColor(accentColor)) Color(0xFFF3F5F7) else accent

            DotChromePalette(
                isDark = true,
                background = ObsidianBackground,
                surface = ObsidianSurface,
                surfaceElevated = ObsidianElevated,
                surfaceSubtle = ObsidianSubtle,
                onSurface = ObsidianForeground,
                onSurfaceSecondary = ObsidianSecondary,
                accent = accent,
                onAccent = onAccent,
                accentSoftContainer = softContainer,
                onAccentSoftContainer = onSoft,
                divider = ObsidianDivider,
                glassBorder = ObsidianGlassBorder,
                glassHighlight = Color.White,
                glassThinFill = Color(0xFF0E131B).copy(alpha = 0.68f),
                glassRegularFill = Color(0xFF121822).copy(alpha = 0.78f),
                glassThickFill = Color(0xFF111720).copy(alpha = 0.92f),
                destructive = DestructiveRed,
                destructiveContainer = Color(0xFF3A181A),
                positive = TerminalEmerald,
                ambientGlow = accent.copy(alpha = 0.14f),
            )
        }

        // 2. Retro E-Ink / Paper — Warm Matte Parchment (minimal translucency, crisp ink)
        family == PaletteFamily.E_INK -> {
            val accentColor = ensureReadableLightAccent(rawAccent, 0xFFF3EEE5.toInt())
            val accent = Color(accentColor)
            val onAccent = if (TelemetryCalculator.isDarkColor(accentColor)) Color(0xFFFDFBF7) else Color(0xFF181C20)
            val softContainer = Color(TelemetryCalculator.blendColor(0xFFECE5D8.toInt(), accentColor, 0.14f))

            DotChromePalette(
                isDark = false,
                background = PaperCanvas,
                surface = PaperSurface,
                surfaceElevated = PaperElevated,
                surfaceSubtle = PaperSubtle,
                onSurface = PaperInk,
                onSurfaceSecondary = PaperInkSecondary,
                accent = accent,
                onAccent = onAccent,
                accentSoftContainer = softContainer,
                onAccentSoftContainer = PaperInk,
                divider = PaperDivider,
                glassBorder = PaperInk,
                glassHighlight = Color.White,
                glassThinFill = Color(0xFFF5F0E7).copy(alpha = 0.84f),
                glassRegularFill = Color(0xFFF2ECE2).copy(alpha = 0.90f),
                glassThickFill = Color(0xFFF4EFE6).copy(alpha = 0.96f),
                destructive = DestructiveInk,
                destructiveContainer = Color(0xFFF2DDD9),
                positive = Color(0xFF1E7E4C),
                ambientGlow = accent.copy(alpha = 0.08f),
            )
        }

        // 3. Pastel Material You — Soft Tonal Frost derived from the active pastel canvas
        else -> {
            val bg = TelemetryCalculator.blendColor(0xFFF5F6F7.toInt(), config.backgroundColor, 0.36f)
            val surf = TelemetryCalculator.blendColor(0xFFFFFFFF.toInt(), config.backgroundColor, 0.24f)
            val elev = TelemetryCalculator.blendColor(0xFFEAECEF.toInt(), config.backgroundColor, 0.42f)
            val subtle = TelemetryCalculator.blendColor(0xFFFFFFFF.toInt(), config.backgroundColor, 0.12f)
            val accentColor = ensureReadableLightAccent(rawAccent, bg)
            val accent = Color(accentColor)
            val onAccent = if (TelemetryCalculator.isDarkColor(accentColor)) Color(0xFFF8F9FA) else Color(0xFF181C20)
            val softContainer = Color(TelemetryCalculator.blendColor(bg, accentColor, 0.16f))
            val ink = Color(0xFF181C22)

            DotChromePalette(
                isDark = false,
                background = Color(bg),
                surface = Color(surf),
                surfaceElevated = Color(elev),
                surfaceSubtle = Color(subtle),
                onSurface = ink,
                onSurfaceSecondary = Color(0xFF4C5560),
                accent = accent,
                onAccent = onAccent,
                accentSoftContainer = softContainer,
                onAccentSoftContainer = ink,
                divider = ink.copy(alpha = 0.10f),
                glassBorder = ink,
                glassHighlight = Color.White,
                glassThinFill = Color(surf).copy(alpha = 0.72f),
                glassRegularFill = Color(surf).copy(alpha = 0.82f),
                glassThickFill = Color(surf).copy(alpha = 0.93f),
                destructive = DestructiveInk,
                destructiveContainer = Color(0xFFF2DCDD),
                positive = Color(0xFF1B7A4A),
                ambientGlow = Color(config.dotColor).copy(alpha = 0.20f),
            )
        }
    }
}

private fun Color.toArgbInt(): Int {
    val a = (alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
    val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
    val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
    val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

private fun ensureReadableAccent(accentInt: Int, bgInt: Int): Int {
    val lumA = TelemetryCalculator.relativeLuminance(accentInt)
    val lumB = TelemetryCalculator.relativeLuminance(bgInt)
    val contrast = (maxOf(lumA, lumB) + 0.05f) / (minOf(lumA, lumB) + 0.05f)
    return if (contrast >= 3.2f) accentInt else TelemetryCalculator.blendColor(accentInt, 0xFFF3F5F7.toInt(), 0.55f)
}

private fun ensureReadableLightAccent(accentInt: Int, bgInt: Int): Int {
    val lumA = TelemetryCalculator.relativeLuminance(accentInt)
    val lumB = TelemetryCalculator.relativeLuminance(bgInt)
    val contrast = (maxOf(lumA, lumB) + 0.05f) / (minOf(lumA, lumB) + 0.05f)
    return if (contrast >= 3.5f) accentInt else TelemetryCalculator.blendColor(accentInt, 0xFF1B2026.toInt(), 0.52f)
}

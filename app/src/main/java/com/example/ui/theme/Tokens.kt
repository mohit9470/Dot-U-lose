package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Mathematical 4dp baseline / 8dp primary spacing rhythm for DotMatrix (Obsidian Frost).
 */
object DotSpacing {
    val Space1 = 4.dp
    val Space2 = 8.dp
    val Space3 = 12.dp
    val Space4 = 16.dp
    val Space5 = 20.dp
    val Space6 = 24.dp
    val Space7 = 32.dp
    val Space8 = 40.dp
    val Space9 = 48.dp
    val Space10 = 64.dp

    val ScreenMarginCompact = 20.dp
    val ScreenMarginExpanded = 24.dp
    val SectionGap = 24.dp
    val MajorSectionGap = 32.dp
}

/**
 * Reusable geometry radius tokens — avoids generic full-pill rounding on every control.
 */
object DotRadius {
    val XS = 8.dp
    val SM = 12.dp
    val MD = 16.dp
    val LG = 20.dp
    val XL = 24.dp
}

/**
 * Canonical component dimensions ensuring >= 48dp accessible touch targets.
 */
object DotSize {
    val ToolbarHeight = 56.dp
    val NavBarHeight = 68.dp
    val PrimaryButtonHeight = 52.dp
    val SecondaryButtonHeight = 48.dp
    val TextFieldHeight = 54.dp
    val MinTouchTarget = 48.dp
    val IconCompact = 20.dp
    val IconStandard = 24.dp
    val IconProminent = 28.dp
    val ChipVisualHeight = 36.dp
    val Hairline = 1.dp
}

/**
 * Restrained, bounce-free motion language tuned for a precision studio instrument.
 */
object DotMotion {
    const val PRESS_MS = 120
    const val TOGGLE_MS = 160
    const val STATE_MS = 160
    const val PANEL_MS = 220
    const val SHEET_MS = 260
    const val SCREEN_MS = 260

    val EaseOut = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val Standard = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun <T> stateSpec(): FiniteAnimationSpec<T> = tween(STATE_MS, easing = EaseOut)
    fun <T> panelSpec(): FiniteAnimationSpec<T> = tween(PANEL_MS, easing = EaseOut)
    fun <T> screenSpec(): FiniteAnimationSpec<T> = tween(SCREEN_MS, easing = Standard)
}

/**
 * Three-tier Obsidian Frost material system.
 */
enum class GlassTier {
    THIN,    // Floating navigation, compact contextual badges & controls (58-72% fill)
    REGULAR, // Floating panels, overlays & selected interactive surfaces (72-84% fill)
    THICK,   // Bottom sheets, dialogs & confirmation surfaces (88-94% fill)
}

@Immutable
data class DotChromePalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val onSurface: Color,
    val onSurfaceSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoftContainer: Color,
    val onAccentSoftContainer: Color,
    val divider: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val glassThinFill: Color,
    val glassRegularFill: Color,
    val glassThickFill: Color,
    val destructive: Color,
    val destructiveContainer: Color,
    val positive: Color,
    val ambientGlow: Color,
)

/**
 * Applies a refined Obsidian Frost surface treatment:
 * tinted translucent fill + 1dp hairline border + subtle top-edge specular reflection.
 * Does NOT blur its own content (true backdrop blur is applied solely to ambient backdrop layers).
 */
fun Modifier.obsidianGlass(
    chrome: DotChromePalette,
    tier: GlassTier,
    shape: Shape,
    cornerRadiusForHighlight: Dp = DotRadius.LG,
    highlightedBorder: Boolean = false,
    accentTint: Boolean = false,
): Modifier {
    val fill = when {
        accentTint -> chrome.accentSoftContainer.copy(alpha = if (chrome.isDark) 0.78f else 0.88f)
        tier == GlassTier.THIN -> chrome.glassThinFill
        tier == GlassTier.REGULAR -> chrome.glassRegularFill
        else -> chrome.glassThickFill
    }
    val borderColor = when {
        highlightedBorder -> chrome.accent.copy(alpha = if (chrome.isDark) 0.58f else 0.50f)
        tier == GlassTier.THIN -> chrome.glassBorder.copy(alpha = if (chrome.isDark) 0.12f else 0.14f)
        tier == GlassTier.REGULAR -> chrome.glassBorder.copy(alpha = if (chrome.isDark) 0.14f else 0.16f)
        else -> chrome.glassBorder.copy(alpha = if (chrome.isDark) 0.16f else 0.18f)
    }
    val topSpecAlpha = when {
        !chrome.isDark -> 0.55f
        tier == GlassTier.THIN -> 0.18f
        tier == GlassTier.REGULAR -> 0.14f
        else -> 0.11f
    }

    return this
        .clip(shape)
        .background(fill)
        .border(DotSize.Hairline, borderColor, shape)
        .drawWithContent {
            drawContent()
            val inset = 0.5.dp.toPx()
            val radiusPx = (cornerRadiusForHighlight - 0.5.dp).coerceAtLeast(0.dp).toPx()
            // Delicate top-edge specular sheen mimicking milled smoked glass
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        chrome.glassHighlight.copy(alpha = topSpecAlpha),
                        Color.Transparent,
                    ),
                    startY = inset,
                    endY = size.height * 0.38f,
                ),
                topLeft = Offset(inset, inset),
                size = Size(
                    width = (size.width - inset * 2f).coerceAtLeast(0f),
                    height = (size.height - inset * 2f).coerceAtLeast(0f),
                ),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = 1.dp.toPx()),
            )
        }
}

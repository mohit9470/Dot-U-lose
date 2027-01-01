package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.DotConfig

val LocalDotChrome = staticCompositionLocalOf {
    resolveChromePalette(DotConfig())
}

val DotMatrixShapes = Shapes(
    extraSmall = RoundedCornerShape(DotRadius.XS),
    small = RoundedCornerShape(DotRadius.SM),
    medium = RoundedCornerShape(DotRadius.MD),
    large = RoundedCornerShape(DotRadius.LG),
    extraLarge = RoundedCornerShape(DotRadius.XL),
)

private fun DotChromePalette.toMaterialColorScheme(): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSoftContainer,
        onPrimaryContainer = onAccentSoftContainer,
        secondary = onSurface,
        onSecondary = background,
        secondaryContainer = surfaceElevated,
        onSecondaryContainer = onSurface,
        tertiary = positive,
        onTertiary = Color(0xFF06150C),
        error = destructive,
        onError = Color(0xFFFFFFFF),
        errorContainer = destructiveContainer,
        onErrorContainer = Color(0xFFFFDADA),
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceElevated,
        onSurfaceVariant = onSurfaceSecondary,
        surfaceContainerLowest = background,
        surfaceContainerLow = surfaceSubtle,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceElevated,
        surfaceContainerHighest = surfaceElevated,
        outline = glassBorder.copy(alpha = 0.14f),
        outlineVariant = divider,
    )
} else {
    lightColorScheme(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentSoftContainer,
        onPrimaryContainer = onAccentSoftContainer,
        secondary = onSurface,
        onSecondary = background,
        secondaryContainer = surfaceElevated,
        onSecondaryContainer = onSurface,
        tertiary = positive,
        onTertiary = Color.White,
        error = destructive,
        onError = Color.White,
        errorContainer = destructiveContainer,
        onErrorContainer = destructive,
        background = background,
        onBackground = onSurface,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceElevated,
        onSurfaceVariant = onSurfaceSecondary,
        surfaceContainerLowest = surfaceSubtle,
        surfaceContainerLow = surfaceSubtle,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceElevated,
        surfaceContainerHighest = surfaceElevated,
        outline = glassBorder.copy(alpha = 0.16f),
        outlineVariant = divider,
    )
}

@Composable
fun DotMatrixTheme(
    activeConfig: DotConfig = DotConfig(),
    content: @Composable () -> Unit,
) {
    val chrome = remember(
        activeConfig.paletteId,
        activeConfig.backgroundColor,
        activeConfig.dotColor,
        activeConfig.accentColor,
    ) {
        resolveChromePalette(activeConfig)
    }
    val scheme = remember(chrome) { chrome.toMaterialColorScheme() }

    CompositionLocalProvider(LocalDotChrome provides chrome) {
        MaterialTheme(
            colorScheme = scheme,
            typography = DotMatrixTypography,
            shapes = DotMatrixShapes,
            content = content,
        )
    }
}

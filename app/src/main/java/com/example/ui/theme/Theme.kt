package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DotMatrixDarkColorScheme = darkColorScheme(
    primary = SignalCrimson,
    onPrimary = StarkWhite,
    primaryContainer = SignalCrimsonContainer,
    onPrimaryContainer = SignalCrimsonSoft,
    secondary = StarkWhite,
    onSecondary = ObsidianBlack,
    secondaryContainer = SlateElevated,
    onSecondaryContainer = StarkWhite,
    tertiary = TerminalEmerald,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = StarkWhite,
    surface = CarbonSurface,
    onSurface = StarkWhite,
    surfaceVariant = GraphitePanel,
    onSurfaceVariant = DimWhite,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = GraphitePanel,
    surfaceContainerHigh = SlateElevated,
    surfaceContainerHighest = HairlineBorder,
    outline = HairlineBorder,
    outlineVariant = ColorTokens.SubtleDivider,
)

private object ColorTokens {
    val SubtleDivider = androidx.compose.ui.graphics.Color(0xFF1F1F24)
}

val DotMatrixShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DotMatrixTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DotMatrixDarkColorScheme,
        typography = DotMatrixTypography,
        shapes = DotMatrixShapes,
        content = content,
    )
}

package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AmoledTelemetry
import com.example.model.DotPalette
import com.example.model.TelemetryCalculator
import com.example.ui.theme.DotMotion
import com.example.ui.theme.DotRadius
import com.example.ui.theme.DotSize
import com.example.ui.theme.DotSpacing
import com.example.ui.theme.DotTextRoles
import com.example.ui.theme.LocalDotChrome
import java.util.Locale

/**
 * Delicate 1dp hairline divider aligned with the Swiss editorial grid.
 */
@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    val chrome = LocalDotChrome.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(DotSize.Hairline)
            .background(chrome.divider),
    )
}

/**
 * Flat editorial section with generous vertical rhythm — replaces repetitive nested card boxes.
 */
@Composable
fun EditorialSection(
    modifier: Modifier = Modifier,
    showTopDivider: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DotSpacing.Space3),
    ) {
        if (showTopDivider) {
            HairlineDivider(modifier = Modifier.padding(bottom = DotSpacing.Space2))
        }
        content()
    }
}

/**
 * Sentence-case editorial section title paired with an optional IBM Plex Mono technical readout.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    trailingHighlight: Boolean = false,
) {
    val chrome = LocalDotChrome.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = DotTextRoles.Title,
            color = chrome.onSurface,
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = DotTextRoles.TechnicalData,
                color = if (trailingHighlight) chrome.accent else chrome.onSurfaceSecondary,
                maxLines = 1,
            )
        }
    }
}

/**
 * Precision studio slider: Manrope label + IBM Plex Mono tabular readout + slim 4dp track / 20dp thumb.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrecisionSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalDotChrome.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = DotTextRoles.BodyMedium,
                color = chrome.onSurface,
            )
            Text(
                text = valueText,
                style = DotTextRoles.TechnicalData,
                color = chrome.onSurfaceSecondary,
                maxLines = 1,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            thumb = {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(chrome.onSurface)
                        .border(2.dp, chrome.background, CircleShape),
                )
            },
            track = { sliderState ->
                val activeFraction = ((sliderState.value - sliderState.valueRange.start) /
                    (sliderState.valueRange.endInclusive - sliderState.valueRange.start).coerceAtLeast(0.0001f))
                    .coerceIn(0f, 1f)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                ) {
                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                    drawRoundRect(
                        color = chrome.divider.copy(alpha = if (chrome.isDark) 0.14f else 0.16f),
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = radius,
                    )
                    drawRoundRect(
                        color = chrome.accent,
                        topLeft = Offset.Zero,
                        size = Size(size.width * activeFraction, size.height),
                        cornerRadius = radius,
                    )
                }
            },
            colors = SliderDefaults.colors(
                thumbColor = chrome.onSurface,
                activeTrackColor = chrome.accent,
                inactiveTrackColor = chrome.divider,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
        )
    }
}

/**
 * Disciplined segmented selector (12dp outer / 9dp inner radius, no full-pill rounding).
 */
@Composable
fun SegmentedChoiceRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    tagPrefix: String,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalDotChrome.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DotRadius.SM))
            .background(chrome.surface)
            .border(DotSize.Hairline, chrome.divider, RoundedCornerShape(DotRadius.SM))
            .padding(DotSpacing.Space1),
        horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space1),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (selected) chrome.onSurface else Color.Transparent,
                animationSpec = DotMotion.stateSpec(),
                label = "seg_bg_$index",
            )
            val fg by animateColorAsState(
                targetValue = if (selected) chrome.background else chrome.onSurfaceSecondary,
                animationSpec = DotMotion.stateSpec(),
                label = "seg_fg_$index",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(9.dp))
                    .background(bg)
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp, horizontal = 4.dp)
                    .testTag("${tagPrefix}_$index"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = DotTextRoles.Label.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = fg,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Borderless flat editorial toggle row (never wrapped in nested cards).
 */
@Composable
fun ToggleControlRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalDotChrome.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DotRadius.SM))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = DotSpacing.Space2)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = DotSpacing.Space3),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = DotTextRoles.BodyMedium.copy(fontWeight = FontWeight.Medium),
                color = chrome.onSurface,
            )
            Text(
                text = subtitle,
                style = DotTextRoles.Supporting.copy(fontWeight = FontWeight.Normal),
                color = chrome.onSurfaceSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = chrome.onAccent,
                checkedTrackColor = chrome.accent,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = chrome.onSurfaceSecondary,
                uncheckedTrackColor = chrome.surfaceElevated,
                uncheckedBorderColor = chrome.divider,
            ),
        )
    }
}

/**
 * Architectural palette swatch tile (12dp radius) featuring a crisp 3-tone proportion strip.
 */
@Composable
fun PaletteSwatchTile(
    palette: DotPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalDotChrome.current
    val shape = RoundedCornerShape(DotRadius.SM)
    val borderColor by animateColorAsState(
        targetValue = if (selected) chrome.accent else chrome.divider,
        animationSpec = DotMotion.stateSpec(),
        label = "swatch_border",
    )

    Column(
        modifier = modifier
            .width(86.dp)
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(if (selected) chrome.surfaceElevated else chrome.surface)
            .border(if (selected) 1.5.dp else DotSize.Hairline, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(DotSpacing.Space2)
            .testTag("palette_${palette.id}"),
        verticalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(0.5.dp, chrome.glassBorder.copy(alpha = 0.16f), RoundedCornerShape(6.dp)),
        ) {
            Box(modifier = Modifier.weight(1.4f).height(22.dp).background(Color(palette.backgroundColor)))
            Box(modifier = Modifier.weight(0.7f).height(22.dp).background(Color(palette.dotColor)))
            Box(modifier = Modifier.weight(0.55f).height(22.dp).background(Color(palette.accentColor)))
        }
        Text(
            text = palette.name,
            style = DotTextRoles.Label.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) chrome.onSurface else chrome.onSurfaceSecondary,
            maxLines = 1,
        )
    }
}

/**
 * Compact tone-color selector showing swatch, Manrope role label, and IBM Plex Mono HEX code.
 */
@Composable
fun ColorSlotItem(
    label: String,
    colorInt: Int,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalDotChrome.current
    val shape = RoundedCornerShape(DotRadius.SM)
    val borderColor = if (selected) chrome.accent else chrome.divider

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(if (selected) chrome.surfaceElevated else chrome.surface)
            .border(if (selected) 1.5.dp else DotSize.Hairline, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(colorInt))
                .border(0.75.dp, chrome.glassBorder.copy(alpha = 0.24f), RoundedCornerShape(6.dp)),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = label,
                style = DotTextRoles.Label,
                color = chrome.onSurfaceSecondary,
                maxLines = 1,
            )
            Text(
                text = TelemetryCalculator.colorHex(colorInt),
                style = DotTextRoles.TechnicalData,
                color = chrome.onSurface,
                maxLines = 1,
            )
        }
    }
}

/**
 * Precision AMOLED & Legibility instrument readout — flat layout with IBM Plex Mono 22sp metrics.
 * No nested metric cards.
 */
@Composable
fun AmoledTelemetryPanel(
    telemetry: AmoledTelemetry,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalDotChrome.current
    val offFormatted = String.format(Locale.US, "%.1f%%", telemetry.amoledOffPercent)
    val contrastFormatted = String.format(Locale.US, "%.1f:1", telemetry.contrastRatio)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DotSpacing.Space4),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space5),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "AMOLED pixels off",
                    style = DotTextRoles.Supporting,
                    color = chrome.onSurfaceSecondary,
                )
                Text(
                    text = offFormatted,
                    style = DotTextRoles.MainMetrics,
                    color = if (telemetry.isTrueAmoled) chrome.positive else chrome.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = if (telemetry.isTrueAmoled) "OLED efficient" else "Lit canvas",
                    style = DotTextRoles.TechnicalData,
                    color = chrome.onSurfaceSecondary,
                )
            }

            Box(
                modifier = Modifier
                    .width(DotSize.Hairline)
                    .height(60.dp)
                    .background(chrome.divider),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Contrast ratio",
                    style = DotTextRoles.Supporting,
                    color = chrome.onSurfaceSecondary,
                )
                Text(
                    text = contrastFormatted,
                    style = DotTextRoles.MainMetrics,
                    color = chrome.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = telemetry.legibilityLabel,
                    style = DotTextRoles.TechnicalData,
                    color = chrome.onSurfaceSecondary,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Material You extracted tones",
                    style = DotTextRoles.Supporting,
                    color = chrome.onSurfaceSecondary,
                )
                Text(
                    text = "Surface · Container · Seed",
                    style = DotTextRoles.TechnicalData,
                    color = chrome.onSurfaceSecondary,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .border(0.5.dp, chrome.divider, RoundedCornerShape(4.dp)),
            ) {
                Box(modifier = Modifier.weight(1.4f).height(14.dp).background(telemetry.materialSeedSurface))
                Box(modifier = Modifier.weight(1f).height(14.dp).background(telemetry.materialSeedContainer))
                Box(modifier = Modifier.weight(0.75f).height(14.dp).background(telemetry.materialSeedPrimary))
            }
        }
    }
}

/**
 * Restrained geometric DotMatrix brand mark — 3-node matrix glyph + Space Grotesk wordmark.
 */
@Composable
fun DotMatrixBrandMark(modifier: Modifier = Modifier) {
    val chrome = LocalDotChrome.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(chrome.onSurfaceSecondary.copy(alpha = 0.55f)),
        )
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(chrome.accent),
        )
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(chrome.onSurface),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "DotMatrix",
            style = DotTextRoles.Title,
            color = chrome.onSurface,
        )
    }
}

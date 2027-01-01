package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MemoryClusterStyle
import com.example.model.MemoryPoint
import com.example.model.MemoryTrailConfig
import com.example.ui.theme.DotMotion
import com.example.ui.theme.DotRadius
import com.example.ui.theme.DotSize
import com.example.ui.theme.DotSpacing
import com.example.ui.theme.DotTextRoles
import com.example.ui.theme.LocalDotChrome
import java.util.Locale

@Composable
fun MemoryTrailSection(
    trailConfig: MemoryTrailConfig,
    points: List<MemoryPoint>,
    onToggleEnabled: (Boolean) -> Unit,
    onClusterStyleChange: (MemoryClusterStyle) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onClusterSizeChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onMaxPatternsChange: (Int) -> Unit,
    onToggleGlow: (Boolean) -> Unit,
    onToggleUseAccent: (Boolean) -> Unit,
    onRemovePoint: (Long) -> Unit,
    onClearTrail: () -> Unit,
    onSaveTrail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalDotChrome.current

    EditorialSection(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.section_memory_trail),
            trailing = if (trailConfig.enabled) "${points.size}/${trailConfig.maxPatterns}" else "Off",
            trailingHighlight = trailConfig.enabled,
        )

        ToggleControlRow(
            title = stringResource(R.string.memory_trail_enable),
            subtitle = stringResource(R.string.memory_trail_enable_sub),
            checked = trailConfig.enabled,
            onCheckedChange = onToggleEnabled,
            testTag = "toggle_memory_trail",
        )

        AnimatedVisibility(
            visible = trailConfig.enabled,
            enter = expandVertically(DotMotion.panelSpec()) + fadeIn(DotMotion.stateSpec()),
            exit = shrinkVertically(DotMotion.panelSpec()) + fadeOut(DotMotion.stateSpec()),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(DotSpacing.Space3)) {
                SegmentedChoiceRow(
                    options = MemoryClusterStyle.entries.map { it.label },
                    selectedIndex = MemoryClusterStyle.entries.indexOf(trailConfig.clusterStyle),
                    onSelect = { onClusterStyleChange(MemoryClusterStyle.entries[it]) },
                    tagPrefix = "memory_cluster_style",
                )

                PrecisionSliderRow(
                    label = stringResource(R.string.memory_trail_intensity),
                    valueText = "${(trailConfig.intensity * 100).toInt()}%",
                    value = trailConfig.intensity,
                    valueRange = 0.15f..1f,
                    onValueChange = onIntensityChange,
                    testTag = "slider_memory_intensity",
                )

                PrecisionSliderRow(
                    label = stringResource(R.string.memory_trail_cluster_size),
                    valueText = "${(trailConfig.clusterSize * 100).toInt()}%",
                    value = trailConfig.clusterSize,
                    valueRange = 0.2f..1f,
                    onValueChange = onClusterSizeChange,
                    testTag = "slider_memory_size",
                )

                PrecisionSliderRow(
                    label = stringResource(R.string.memory_trail_opacity),
                    valueText = "${(trailConfig.opacity * 100).toInt()}%",
                    value = trailConfig.opacity,
                    valueRange = 0.15f..1f,
                    onValueChange = onOpacityChange,
                    testTag = "slider_memory_opacity",
                )

                PrecisionSliderRow(
                    label = stringResource(R.string.memory_trail_max_patterns),
                    valueText = "${trailConfig.maxPatterns}",
                    value = trailConfig.maxPatterns.toFloat(),
                    valueRange = 4f..64f,
                    onValueChange = { onMaxPatternsChange(it.toInt()) },
                    testTag = "slider_memory_max",
                )

                HairlineDivider()

                ToggleControlRow(
                    title = stringResource(R.string.memory_trail_glow),
                    subtitle = stringResource(R.string.memory_trail_glow_sub),
                    checked = trailConfig.glowEnabled,
                    onCheckedChange = onToggleGlow,
                    testTag = "toggle_memory_glow",
                )

                ToggleControlRow(
                    title = stringResource(R.string.memory_trail_accent_color),
                    subtitle = if (trailConfig.useAccentColor) "Active accent tone" else "Subtle dot tone",
                    checked = trailConfig.useAccentColor,
                    onCheckedChange = onToggleUseAccent,
                    testTag = "toggle_memory_accent",
                )

                // Individual retained pattern chips
                if (points.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(DotSpacing.Space2)) {
                        Text(
                            text = "Retained patterns (${points.size})",
                            style = DotTextRoles.Supporting,
                            color = chrome.onSurfaceSecondary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
                        ) {
                            points.asReversed().forEachIndexed { idx, pt ->
                                val label = String.format(
                                    Locale.US,
                                    "#%d · %s",
                                    points.size - idx,
                                    pt.clusterStyle.label.take(3),
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onRemovePoint(pt.id) }
                                        .padding(vertical = 4.dp)
                                        .testTag("memory_point_chip_${pt.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(chrome.surface)
                                            .border(DotSize.Hairline, chrome.divider, RoundedCornerShape(10.dp))
                                            .padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(Color(pt.colorInt)),
                                        )
                                        Text(
                                            text = label,
                                            style = DotTextRoles.TechnicalData,
                                            color = chrome.onSurface,
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove pattern",
                                            tint = chrome.onSurfaceSecondary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(DotRadius.SM))
                            .background(chrome.surface)
                            .padding(horizontal = DotSpacing.Space3, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = chrome.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Tap the preview canvas or live wallpaper to compose persistent dot clusters.",
                            style = DotTextRoles.Supporting.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                            color = chrome.onSurfaceSecondary,
                        )
                    }
                }

                // Clear & Save actions using the unified button hierarchy
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = DotSpacing.Space1),
                    horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space3),
                ) {
                    DotDestructiveButton(
                        label = stringResource(R.string.action_clear_memory),
                        leadingIcon = Icons.Rounded.DeleteSweep,
                        enabled = points.isNotEmpty(),
                        onClick = onClearTrail,
                        testTag = "clear_memory_trail_button",
                        modifier = Modifier.weight(1f),
                    )
                    DotSecondaryButton(
                        label = stringResource(R.string.action_save_trail),
                        leadingIcon = Icons.Rounded.BookmarkAdd,
                        enabled = points.isNotEmpty(),
                        accentTinted = true,
                        onClick = onSaveTrail,
                        testTag = "save_memory_trail_button",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

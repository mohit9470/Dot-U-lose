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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MemoryClusterStyle
import com.example.model.MemoryPoint
import com.example.model.MemoryTrailConfig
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(
                width = if (trailConfig.enabled) 1.5.dp else 1.dp,
                color = if (trailConfig.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(18.dp),
            )
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionHeader(
            title = stringResource(R.string.section_memory_trail),
            trailing = if (trailConfig.enabled) "${points.size}/${trailConfig.maxPatterns} ACTIVE" else "OFF",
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
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

                ToggleControlRow(
                    title = stringResource(R.string.memory_trail_glow),
                    subtitle = stringResource(R.string.memory_trail_glow_sub),
                    checked = trailConfig.glowEnabled,
                    onCheckedChange = onToggleGlow,
                    testTag = "toggle_memory_glow",
                )

                ToggleControlRow(
                    title = stringResource(R.string.memory_trail_accent_color),
                    subtitle = if (trailConfig.useAccentColor) "Uses active accent tone" else "Uses subtle dot tone",
                    checked = trailConfig.useAccentColor,
                    onCheckedChange = onToggleUseAccent,
                    testTag = "toggle_memory_accent",
                )

                // Individual retained pattern chips for single-pattern removal
                if (points.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "RETAINED PATTERNS (${points.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            points.asReversed().forEachIndexed { idx, pt ->
                                val label = String.format(
                                    Locale.US,
                                    "#%d · %s",
                                    points.size - idx,
                                    pt.clusterStyle.label.take(3).uppercase(),
                                )
                                Row(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(100.dp))
                                        .clickable { onRemovePoint(pt.id) }
                                        .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                                        .testTag("memory_point_chip_${pt.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(pt.colorInt)),
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove pattern",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Tap the preview canvas or live wallpaper to compose persistent clusters.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Clear & Save actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onClearTrail,
                        enabled = points.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("clear_memory_trail_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_clear_memory),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }
                    FilledTonalButton(
                        onClick = onSaveTrail,
                        enabled = points.isNotEmpty(),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_memory_trail_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_save_trail),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

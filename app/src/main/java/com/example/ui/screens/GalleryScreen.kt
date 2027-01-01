package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.engine.AtmosphereSourceBitmap
import com.example.model.DotPreset
import com.example.model.DotStyle
import com.example.model.TelemetryCalculator
import com.example.ui.components.DotFilterChip
import com.example.ui.components.DotIconButton
import com.example.ui.components.MiniDotThumbnail
import com.example.ui.theme.DotRadius
import com.example.ui.theme.DotSize
import com.example.ui.theme.DotSpacing
import com.example.ui.theme.DotTextRoles
import com.example.ui.theme.LocalDotChrome
import java.util.Locale

@Composable
fun GalleryScreen(
    presets: List<DotPreset>,
    selectedStyleFilter: DotStyle?,
    atmosphereCache: Map<String, AtmosphereSourceBitmap>,
    onSelectFilter: (DotStyle?) -> Unit,
    onOpenPreset: (DotPreset) -> Unit,
    onSavePreset: (DotPreset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalDotChrome.current
    val filtered = remember(presets, selectedStyleFilter) {
        if (selectedStyleFilter == null) presets
        else presets.filter { it.config.style == selectedStyleFilter }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = DotSpacing.ScreenMarginCompact),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = DotSpacing.Space4, bottom = DotSpacing.Space2),
            verticalArrangement = Arrangement.spacedBy(DotSpacing.Space1),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "Gallery",
                    style = DotTextRoles.Heading1,
                    color = chrome.onSurface,
                )
                Text(
                    text = "${filtered.size} presets",
                    style = DotTextRoles.TechnicalData,
                    color = chrome.onSurfaceSecondary,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            Text(
                text = "Industrial AMOLED, Retro E-Ink, Pastel You & Atmosphere studies.",
                style = DotTextRoles.BodyMedium,
                color = chrome.onSurfaceSecondary,
            )
        }

        // Compact geometric filter bar
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
            contentPadding = PaddingValues(vertical = DotSpacing.Space2),
        ) {
            item {
                DotFilterChip(
                    label = "All",
                    selected = selectedStyleFilter == null,
                    onClick = { onSelectFilter(null) },
                    testTag = "gallery_filter_all",
                )
            }
            items(DotStyle.entries) { style ->
                DotFilterChip(
                    label = style.label,
                    selected = selectedStyleFilter == style,
                    useAccentWhenSelected = true,
                    onClick = {
                        onSelectFilter(if (selectedStyleFilter == style) null else style)
                    },
                    testTag = "gallery_filter_${style.name.lowercase()}",
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space4),
            verticalArrangement = Arrangement.spacedBy(DotSpacing.Space5),
            contentPadding = PaddingValues(top = DotSpacing.Space2, bottom = DotSpacing.Space6),
            modifier = Modifier.weight(1f),
        ) {
            items(filtered, key = { it.id }) { preset ->
                GalleryArtworkTile(
                    preset = preset,
                    atmosphereBitmap = atmosphereCache[preset.config.atmosphereSourceId],
                    onOpen = { onOpenPreset(preset) },
                    onSave = { onSavePreset(preset) },
                )
            }
        }
    }
}

@Composable
private fun GalleryArtworkTile(
    preset: DotPreset,
    atmosphereBitmap: AtmosphereSourceBitmap?,
    onOpen: () -> Unit,
    onSave: () -> Unit,
) {
    val chrome = LocalDotChrome.current
    val telemetry = remember(preset.config) { TelemetryCalculator.compute(preset.config) }
    val isDarkBg = TelemetryCalculator.isDarkColor(preset.config.backgroundColor)
    val offBadge = String.format(Locale.US, "%.0f%%", telemetry.amoledOffPercent)
    val artShape = RoundedCornerShape(DotRadius.MD)

    // Artwork-first framing: bare canvas metadata below full-bleed dot artwork (no chunky card container)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("gallery_card_${preset.id}"),
        verticalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(artShape)
                .border(
                    width = DotSize.Hairline,
                    color = chrome.divider,
                    shape = artShape,
                ),
        ) {
            MiniDotThumbnail(
                config = preset.config,
                atmosphereBitmap = atmosphereBitmap,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(DotSpacing.Space2)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isDarkBg) Color(0xFF0A0E14).copy(alpha = 0.68f) else Color(0xFFF6F2EA).copy(alpha = 0.80f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "$offBadge off",
                    style = DotTextRoles.TechnicalData,
                    color = if (isDarkBg) Color(0xFFF3F5F7) else Color(0xFF1B2026),
                )
            }
            DotIconButton(
                icon = Icons.Rounded.BookmarkAdd,
                contentDescription = "Save ${preset.name}",
                onClick = onSave,
                overArtwork = true,
                darkArtwork = isDarkBg,
                iconSize = 18.dp,
                testTag = "gallery_save_${preset.id}",
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = preset.name,
                    style = DotTextRoles.Title,
                    color = chrome.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = preset.tag,
                    style = DotTextRoles.Supporting.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                    color = chrome.onSurfaceSecondary,
                    maxLines = 1,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(preset.config.backgroundColor))
                        .border(0.75.dp, chrome.glassBorder.copy(alpha = 0.28f), CircleShape),
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(preset.config.accentColor)),
                )
            }
        }
    }
}

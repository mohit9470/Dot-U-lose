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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.AtmosphereSourceBitmap
import com.example.model.DotPreset
import com.example.model.DotStyle
import com.example.model.TelemetryCalculator
import com.example.ui.components.DotMatrixBrandMark
import com.example.ui.components.MiniDotThumbnail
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
    val filtered = remember(presets, selectedStyleFilter) {
        if (selectedStyleFilter == null) presets
        else presets.filter { it.config.style == selectedStyleFilter }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            DotMatrixBrandMark()
            Text(
                text = "Curated Collection",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Industrial AMOLED, Retro E-Ink, Pastel Material You & Atmosphere glass presets.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Filter chip bar
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
        ) {
            item {
                FilterChip(
                    selected = selectedStyleFilter == null,
                    onClick = { onSelectFilter(null) },
                    label = { Text("All (${presets.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                    modifier = Modifier.testTag("gallery_filter_all"),
                )
            }
            items(DotStyle.entries) { style ->
                FilterChip(
                    selected = selectedStyleFilter == style,
                    onClick = {
                        onSelectFilter(if (selectedStyleFilter == style) null else style)
                    },
                    label = { Text(style.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.testTag("gallery_filter_${style.name.lowercase()}"),
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(filtered, key = { it.id }) { preset ->
                GalleryPresetCard(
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
private fun GalleryPresetCard(
    preset: DotPreset,
    atmosphereBitmap: AtmosphereSourceBitmap?,
    onOpen: () -> Unit,
    onSave: () -> Unit,
) {
    val telemetry = remember(preset.config) { TelemetryCalculator.compute(preset.config) }
    val offBadge = String.format(Locale.US, "%.0f%% OFF", telemetry.amoledOffPercent)

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .testTag("gallery_card_${preset.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.76f)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
        ) {
            MiniDotThumbnail(
                config = preset.config,
                atmosphereBitmap = atmosphereBitmap,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(100.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = offBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
            IconButton(
                onClick = onSave,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f))
                    .testTag("gallery_save_${preset.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdd,
                    contentDescription = "Save ${preset.name}",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = preset.tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(preset.config.backgroundColor))
                        .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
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

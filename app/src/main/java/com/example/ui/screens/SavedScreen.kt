package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DotPresetEntity
import com.example.engine.AtmosphereSourceBitmap
import com.example.model.TelemetryCalculator
import com.example.ui.components.DotMatrixBrandMark
import com.example.ui.components.MiniDotThumbnail
import java.util.Locale

@Composable
fun SavedScreen(
    presets: List<DotPresetEntity>,
    favoritesOnly: Boolean,
    atmosphereCache: Map<String, AtmosphereSourceBitmap>,
    onToggleFavoritesOnly: (Boolean) -> Unit,
    onOpenPreset: (DotPresetEntity) -> Unit,
    onToggleFavorite: (DotPresetEntity) -> Unit,
    onDuplicate: (DotPresetEntity) -> Unit,
    onDelete: (DotPresetEntity) -> Unit,
    onGoToStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayed = remember(presets, favoritesOnly) {
        if (favoritesOnly) presets.filter { it.isFavorite } else presets
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                DotMatrixBrandMark()
                Text(
                    text = "Saved Vault",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (presets.isNotEmpty()) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { onToggleFavoritesOnly(!favoritesOnly) },
                    label = { Text("Favorites") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.testTag("saved_favorites_filter"),
                )
            }
        }

        if (displayed.isEmpty()) {
            SavedEmptyState(
                isFiltered = presets.isNotEmpty() && favoritesOnly,
                onAction = {
                    if (presets.isNotEmpty() && favoritesOnly) {
                        onToggleFavoritesOnly(false)
                    } else {
                        onGoToStudio()
                    }
                },
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(displayed, key = { it.id }) { entity ->
                    SavedPresetCard(
                        entity = entity,
                        atmosphereCache = atmosphereCache,
                        onOpen = { onOpenPreset(entity) },
                        onToggleFavorite = { onToggleFavorite(entity) },
                        onDuplicate = { onDuplicate(entity) },
                        onDelete = { onDelete(entity) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedPresetCard(
    entity: DotPresetEntity,
    atmosphereCache: Map<String, AtmosphereSourceBitmap>,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    val config = remember(entity.configJson) { entity.toConfig() }
    val telemetry = remember(config) { TelemetryCalculator.compute(config) }
    val offText = String.format(Locale.US, "%.0f%% OFF", telemetry.amoledOffPercent)

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .testTag("saved_card_${entity.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.84f)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
        ) {
            MiniDotThumbnail(
                config = config,
                atmosphereBitmap = atmosphereCache[config.atmosphereSourceId],
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(Color.Black.copy(alpha = 0.64f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = offText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.56f))
                    .testTag("saved_fav_${entity.id}"),
            ) {
                Icon(
                    imageVector = if (entity.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = stringResource(R.string.cd_toggle_favorite),
                    tint = if (entity.isFavorite) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
        ) {
            Text(
                text = entity.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = config.style.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row {
                    IconButton(
                        onClick = onDuplicate,
                        modifier = Modifier.testTag("saved_dup_${entity.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.action_duplicate),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("saved_del_${entity.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_preset),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedEmptyState(
    isFiltered: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val dot = MaterialTheme.colorScheme.outline

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Minimal dot-matrix emblem illustration
        Canvas(modifier = Modifier.size(112.dp)) {
            val cols = 5
            val step = size.width / (cols + 1)
            for (r in 0 until cols) {
                for (c in 0 until cols) {
                    val isCenter = (r == 2 && c == 2)
                    val isAccent = isCenter || (r == 1 && c == 3) || (r == 3 && c == 1)
                    val rad = if (isCenter) step * 0.28f else if (isAccent) step * 0.21f else step * 0.14f
                    drawCircle(
                        color = if (isAccent) accent else dot,
                        radius = rad,
                        center = Offset((c + 1) * step, (r + 1) * step),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = if (isFiltered) "No Favorite Presets" else stringResource(R.string.empty_saved_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isFiltered) "Tap the heart icon on any saved preset to pin it here."
            else stringResource(R.string.empty_saved_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.testTag("empty_saved_cta_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isFiltered) "Show All" else stringResource(R.string.empty_saved_cta),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

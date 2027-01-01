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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DotPresetEntity
import com.example.engine.AtmosphereSourceBitmap
import com.example.model.TelemetryCalculator
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DotFilterChip
import com.example.ui.components.DotIconButton
import com.example.ui.components.DotPrimaryButton
import com.example.ui.components.MiniDotThumbnail
import com.example.ui.theme.DotRadius
import com.example.ui.theme.DotSize
import com.example.ui.theme.DotSpacing
import com.example.ui.theme.DotTextRoles
import com.example.ui.theme.LocalDotChrome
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
    val chrome = LocalDotChrome.current
    var pendingDelete by remember { mutableStateOf<DotPresetEntity?>(null) }

    val displayed = remember(presets, favoritesOnly) {
        if (favoritesOnly) presets.filter { it.isFavorite } else presets
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = DotSpacing.ScreenMarginCompact),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = DotSpacing.Space4, bottom = DotSpacing.Space3),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Vault",
                    style = DotTextRoles.Heading1,
                    color = chrome.onSurface,
                )
                Text(
                    text = if (presets.isEmpty()) "Local saved compositions"
                    else "${displayed.size} saved locally",
                    style = DotTextRoles.Supporting.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                    color = chrome.onSurfaceSecondary,
                )
            }
            if (presets.isNotEmpty()) {
                DotFilterChip(
                    label = "Favorites",
                    selected = favoritesOnly,
                    useAccentWhenSelected = true,
                    leadingIcon = if (favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    onClick = { onToggleFavoritesOnly(!favoritesOnly) },
                    testTag = "saved_favorites_filter",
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
                horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space4),
                verticalArrangement = Arrangement.spacedBy(DotSpacing.Space5),
                contentPadding = PaddingValues(top = DotSpacing.Space2, bottom = DotSpacing.Space6),
                modifier = Modifier.weight(1f),
            ) {
                items(displayed, key = { it.id }) { entity ->
                    SavedArtworkTile(
                        entity = entity,
                        atmosphereCache = atmosphereCache,
                        onOpen = { onOpenPreset(entity) },
                        onToggleFavorite = { onToggleFavorite(entity) },
                        onDuplicate = { onDuplicate(entity) },
                        onRequestDelete = { pendingDelete = entity },
                    )
                }
            }
        }
    }

    pendingDelete?.let { entity ->
        ConfirmDeleteDialog(
            presetName = entity.name,
            onConfirm = {
                onDelete(entity)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun SavedArtworkTile(
    entity: DotPresetEntity,
    atmosphereCache: Map<String, AtmosphereSourceBitmap>,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDuplicate: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val chrome = LocalDotChrome.current
    val config = remember(entity.configJson) { entity.toConfig() }
    val telemetry = remember(config) { TelemetryCalculator.compute(config) }
    val isDarkBg = TelemetryCalculator.isDarkColor(config.backgroundColor)
    val offText = String.format(Locale.US, "%.0f%% off", telemetry.amoledOffPercent)
    val artShape = RoundedCornerShape(DotRadius.MD)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("saved_card_${entity.id}"),
        verticalArrangement = Arrangement.spacedBy(DotSpacing.Space1),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.76f)
                .clip(artShape)
                .border(DotSize.Hairline, chrome.divider, artShape),
        ) {
            MiniDotThumbnail(
                config = config,
                atmosphereBitmap = atmosphereCache[config.atmosphereSourceId],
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
                    text = offText,
                    style = DotTextRoles.TechnicalData,
                    color = if (isDarkBg) Color(0xFFF3F5F7) else Color(0xFF1B2026),
                )
            }
            DotIconButton(
                icon = if (entity.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(R.string.cd_toggle_favorite),
                onClick = onToggleFavorite,
                overArtwork = true,
                darkArtwork = isDarkBg,
                tint = if (entity.isFavorite) chrome.accent else null,
                iconSize = 18.dp,
                testTag = "saved_fav_${entity.id}",
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = entity.name,
                style = DotTextRoles.Title,
                color = chrome.onSurface,
                maxLines = 1,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = config.style.label,
                    style = DotTextRoles.Supporting.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal),
                    color = chrome.onSurfaceSecondary,
                    maxLines = 1,
                )
                Row {
                    DotIconButton(
                        icon = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.action_duplicate),
                        onClick = onDuplicate,
                        tint = chrome.onSurfaceSecondary,
                        iconSize = 17.dp,
                        testTag = "saved_dup_${entity.id}",
                    )
                    DotIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_preset),
                        onClick = onRequestDelete,
                        tint = chrome.onSurfaceSecondary,
                        iconSize = 18.dp,
                        testTag = "saved_del_${entity.id}",
                    )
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
    val chrome = LocalDotChrome.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DotSpacing.Space6),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(modifier = Modifier.size(96.dp)) {
            val cols = 5
            val step = size.width / (cols + 1)
            for (r in 0 until cols) {
                for (c in 0 until cols) {
                    val isCenter = (r == 2 && c == 2)
                    val isAccent = isCenter || (r == 1 && c == 3) || (r == 3 && c == 1)
                    val rad = if (isCenter) step * 0.28f else if (isAccent) step * 0.20f else step * 0.13f
                    drawCircle(
                        color = if (isAccent) chrome.accent else chrome.onSurfaceSecondary.copy(alpha = 0.28f),
                        radius = rad,
                        center = Offset((c + 1) * step, (r + 1) * step),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(DotSpacing.Space5))
        Text(
            text = if (isFiltered) "No favorite presets" else stringResource(R.string.empty_saved_title),
            style = DotTextRoles.Heading2,
            color = chrome.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DotSpacing.Space2))
        Text(
            text = if (isFiltered) "Tap the heart icon on any saved preset to pin it here."
            else stringResource(R.string.empty_saved_subtitle),
            style = DotTextRoles.BodyMedium,
            color = chrome.onSurfaceSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DotSpacing.Space6))
        DotPrimaryButton(
            label = if (isFiltered) "Show all" else stringResource(R.string.empty_saved_cta),
            leadingIcon = Icons.Rounded.Tune,
            onClick = onAction,
            testTag = "empty_saved_cta_button",
        )
    }
}

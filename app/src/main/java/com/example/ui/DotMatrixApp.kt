package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.BatteryMonitor
import com.example.engine.TiltMonitor
import com.example.model.DotStyle
import com.example.ui.components.ApplyWallpaperSheet
import com.example.ui.components.SavePresetDialog
import com.example.ui.screens.FullscreenPreviewOverlay
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.state.AppDestination
import com.example.ui.state.DotMatrixViewModel

@Composable
fun DotMatrixApp(
    viewModel: DotMatrixViewModel,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val savedPresets by viewModel.savedPresets.collectAsStateWithLifecycle()
    val atmosphereCache by viewModel.atmosphereCache.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Real hardware tilt & battery monitors active when viewing Live Interactive mode
    val isLiveMode = state.config.style == DotStyle.LIVE_INTERACTIVE
    DisposableEffect(context, isLiveMode, state.config.tiltReactive) {
        val monitor = if (isLiveMode && state.config.tiltReactive) {
            TiltMonitor(context) { viewModel.updateTilt(it) }.also { it.start() }
        } else {
            null
        }
        onDispose { monitor?.stop() }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncMemoryTrailFromStore()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(context) {
        val batteryMonitor = BatteryMonitor(context) { viewModel.updateBattery(it) }.also { it.start() }
        onDispose { batteryMonitor.stop() }
    }

    // Handle back from Gallery / Saved back to Studio
    BackHandler(enabled = !state.showFullscreenPreview && destination != AppDestination.STUDIO) {
        viewModel.navigateTo(AppDestination.STUDIO)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = destination == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = dest.icon(selected),
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = destination == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = dest.icon(selected),
                                            contentDescription = dest.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("rail_${dest.route}"),
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (destination) {
                            AppDestination.STUDIO -> StudioScreen(
                                state = state,
                                palettes = viewModel.palettes,
                                viewModel = viewModel,
                            )

                            AppDestination.GALLERY -> GalleryScreen(
                                presets = viewModel.curatedPresets,
                                selectedStyleFilter = state.galleryStyleFilter,
                                atmosphereCache = atmosphereCache,
                                onSelectFilter = viewModel::setGalleryStyleFilter,
                                onOpenPreset = { viewModel.loadPreset(it, openStudio = true) },
                                onSavePreset = viewModel::savePresetFromGallery,
                            )

                            AppDestination.SAVED -> SavedScreen(
                                presets = savedPresets,
                                favoritesOnly = state.savedFavoritesOnly,
                                atmosphereCache = atmosphereCache,
                                onToggleFavoritesOnly = viewModel::setSavedFavoritesOnly,
                                onOpenPreset = { viewModel.loadSavedPreset(it, openStudio = true) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDuplicate = viewModel::duplicateSaved,
                                onDelete = viewModel::deleteSaved,
                                onGoToStudio = { viewModel.navigateTo(AppDestination.STUDIO) },
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.showFullscreenPreview,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            FullscreenPreviewOverlay(
                state = state,
                onToggleOverlay = viewModel::toggleHomeOverlay,
                onMemoryTap = viewModel::recordMemoryTouch,
                onApply = {
                    viewModel.setFullscreenPreview(false)
                    viewModel.setApplySheetVisible(true)
                },
                onClose = { viewModel.setFullscreenPreview(false) },
            )
        }

        if (state.showApplySheet) {
            ApplyWallpaperSheet(
                currentStyle = state.config.style,
                isExporting = state.isExporting,
                onApplyStatic = viewModel::applyStaticWallpaper,
                onSetLiveWallpaper = viewModel::setAsLiveWallpaper,
                onExportPng = viewModel::exportPng,
                onDismiss = { viewModel.setApplySheetVisible(false) },
            )
        }

        if (state.showSaveDialog) {
            SavePresetDialog(
                initialName = state.activePresetName,
                onConfirm = viewModel::saveCurrentPreset,
                onDismiss = { viewModel.setSaveDialogVisible(false) },
            )
        }
    }
}

private fun AppDestination.icon(selected: Boolean): ImageVector = when (this) {
    AppDestination.STUDIO -> if (selected) Icons.Rounded.Tune else Icons.Outlined.Tune
    AppDestination.GALLERY -> if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView
    AppDestination.SAVED -> if (selected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder
}

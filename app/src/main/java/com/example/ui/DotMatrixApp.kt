package com.example.ui

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.theme.DotMatrixTheme
import com.example.ui.theme.DotMotion
import com.example.ui.theme.DotRadius
import com.example.ui.theme.DotSize
import com.example.ui.theme.DotSpacing
import com.example.ui.theme.DotTextRoles
import com.example.ui.theme.GlassTier
import com.example.ui.theme.LocalDotChrome
import com.example.ui.theme.obsidianGlass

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

    BackHandler(enabled = !state.showFullscreenPreview && destination != AppDestination.STUDIO) {
        viewModel.navigateTo(AppDestination.STUDIO)
    }

    DotMatrixTheme(activeConfig = state.config) {
        val chrome = LocalDotChrome.current
        val view = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !chrome.isDark
                controller.isAppearanceLightNavigationBars = !chrome.isDark
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(chrome.background),
        ) {
            // Subtle atmospheric diffused backdrop layer (API 31+ native RenderEffect blur ONLY on backdrop)
            AmbientFrostBackdrop(
                glowColor = chrome.ambientGlow,
                isDark = chrome.isDark,
                modifier = Modifier.fillMaxSize(),
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 700.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!useRail) {
                            ObsidianBottomNavBar(
                                selected = destination,
                                onSelect = viewModel::navigateTo,
                            )
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                    ) {
                        if (useRail) {
                            ObsidianNavRail(
                                selected = destination,
                                onSelect = viewModel::navigateTo,
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(start = DotSpacing.Space3, top = DotSpacing.Space3, bottom = DotSpacing.Space3),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        ) {
                            AnimatedContent(
                                targetState = destination,
                                transitionSpec = {
                                    fadeIn(DotMotion.screenSpec()) togetherWith fadeOut(DotMotion.stateSpec())
                                },
                                label = "screen_transition",
                            ) { target ->
                                when (target) {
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
            }

            AnimatedVisibility(
                visible = state.showFullscreenPreview,
                enter = fadeIn(DotMotion.panelSpec()),
                exit = fadeOut(DotMotion.stateSpec()),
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
}

/**
 * Restrained atmospheric radial tint diffused softly behind Obsidian Frost glass chrome.
 * On API 31+ uses native hardware RenderEffect blur solely on this backdrop layer.
 */
@Composable
private fun AmbientFrostBackdrop(
    glowColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            renderEffect = RenderEffect.createBlurEffect(120f, 120f, Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
        }
    } else {
        Modifier
    }
    Canvas(modifier = modifier.then(blurModifier)) {
        val alphaTop = if (isDark) 0.14f else 0.08f
        val alphaBot = if (isDark) 0.10f else 0.06f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = alphaTop), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.08f),
                radius = size.maxDimension * 0.42f,
            ),
            radius = size.maxDimension * 0.42f,
            center = Offset(size.width * 0.85f, size.height * 0.08f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = alphaBot), Color.Transparent),
                center = Offset(size.width * 0.18f, size.height * 0.94f),
                radius = size.maxDimension * 0.36f,
            ),
            radius = size.maxDimension * 0.36f,
            center = Offset(size.width * 0.18f, size.height * 0.94f),
        )
    }
}

/**
 * Floating translucent Obsidian Frost bottom navigation bar respecting Android gesture insets.
 */
@Composable
private fun ObsidianBottomNavBar(
    selected: AppDestination,
    onSelect: (AppDestination) -> Unit,
) {
    val chrome = LocalDotChrome.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = DotSpacing.ScreenMarginCompact, vertical = DotSpacing.Space2),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(DotSize.NavBarHeight)
                .obsidianGlass(
                    chrome = chrome,
                    tier = GlassTier.THIN,
                    shape = RoundedCornerShape(DotRadius.LG),
                    cornerRadiusForHighlight = DotRadius.LG,
                )
                .padding(horizontal = DotSpacing.Space2),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppDestination.entries.forEach { dest ->
                val isSelected = selected == dest
                val tint by animateColorAsState(
                    targetValue = if (isSelected) chrome.onSurface else chrome.onSurfaceSecondary,
                    animationSpec = DotMotion.stateSpec(),
                    label = "nav_tint_${dest.route}",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 6.dp)
                        .clip(RoundedCornerShape(DotRadius.SM))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = chrome.onSurface.copy(alpha = 0.12f)),
                            onClick = { onSelect(dest) },
                        )
                        .testTag("nav_${dest.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = dest.roundedIcon(),
                        contentDescription = dest.label,
                        tint = if (isSelected) chrome.accent else tint,
                        modifier = Modifier.size(DotSize.IconCompact),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = dest.label,
                        style = DotTextRoles.Label.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = tint,
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 16.dp, height = 2.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) chrome.accent else Color.Transparent),
                    )
                }
            }
        }
    }
}

/**
 * Adaptive frosted side navigation rail for expanded tablet screens (>= 700dp).
 */
@Composable
private fun ObsidianNavRail(
    selected: AppDestination,
    onSelect: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalDotChrome.current
    Column(
        modifier = modifier
            .width(76.dp)
            .fillMaxHeight()
            .obsidianGlass(
                chrome = chrome,
                tier = GlassTier.THIN,
                shape = RoundedCornerShape(DotRadius.LG),
                cornerRadiusForHighlight = DotRadius.LG,
            )
            .padding(vertical = DotSpacing.Space4, horizontal = DotSpacing.Space2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DotSpacing.Space3),
    ) {
        AppDestination.entries.forEach { dest ->
            val isSelected = selected == dest
            val tint by animateColorAsState(
                targetValue = if (isSelected) chrome.onSurface else chrome.onSurfaceSecondary,
                animationSpec = DotMotion.stateSpec(),
                label = "rail_tint_${dest.route}",
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(DotRadius.SM))
                    .background(if (isSelected) chrome.accentSoftContainer.copy(alpha = 0.7f) else Color.Transparent)
                    .clickable { onSelect(dest) }
                    .padding(vertical = DotSpacing.Space3)
                    .testTag("rail_${dest.route}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = dest.roundedIcon(),
                    contentDescription = dest.label,
                    tint = if (isSelected) chrome.accent else tint,
                    modifier = Modifier.size(DotSize.IconCompact),
                )
                Text(
                    text = dest.label,
                    style = DotTextRoles.Label,
                    color = tint,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun AppDestination.roundedIcon(): ImageVector = when (this) {
    AppDestination.STUDIO -> Icons.Rounded.Tune
    AppDestination.GALLERY -> Icons.Rounded.GridView
    AppDestination.SAVED -> Icons.Rounded.Bookmark
}

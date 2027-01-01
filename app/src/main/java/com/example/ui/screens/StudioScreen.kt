package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AtmosphereSource
import com.example.model.AtmosphereTint
import com.example.model.CalendarLayout
import com.example.model.DotPalette
import com.example.model.DotShape
import com.example.model.DotStyle
import com.example.model.GridLayout
import com.example.model.HalftonePattern
import com.example.model.PresetCatalog
import com.example.model.TelemetryCalculator
import com.example.model.YearCalendarCalculator
import com.example.ui.components.AmoledTelemetryPanel
import com.example.ui.components.ColorSlotItem
import com.example.ui.components.DotCanvasPreview
import com.example.ui.components.DotIconButton
import com.example.ui.components.DotMatrixBrandMark
import com.example.ui.components.DotPrimaryButton
import com.example.ui.components.DotSecondaryButton
import com.example.ui.components.EditorialSection
import com.example.ui.components.HairlineDivider
import com.example.ui.components.MemoryTrailSection
import com.example.ui.components.PaletteSwatchTile
import com.example.ui.components.PrecisionSliderRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedChoiceRow
import com.example.ui.components.ToggleControlRow
import com.example.ui.state.ColorSlot
import com.example.ui.state.DotMatrixViewModel
import com.example.ui.state.StudioUiState
import com.example.ui.theme.DotMotion
import com.example.ui.theme.DotRadius
import com.example.ui.theme.DotSize
import com.example.ui.theme.DotSpacing
import com.example.ui.theme.DotTextRoles
import com.example.ui.theme.GlassTier
import com.example.ui.theme.LocalDotChrome
import com.example.ui.theme.obsidianGlass
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun StudioScreen(
    state: StudioUiState,
    palettes: List<DotPalette>,
    viewModel: DotMatrixViewModel,
    modifier: Modifier = Modifier,
) {
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> uri?.let { viewModel.updateCustomPhotoUri(it) } },
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 700.dp
        val viewportHeight = (maxHeight * 0.46f).coerceIn(272.dp, 420.dp)

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = DotSpacing.ScreenMarginExpanded, vertical = DotSpacing.Space3),
                horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space6),
            ) {
                PreviewViewport(
                    state = state,
                    onToggleOverlay = viewModel::toggleHomeOverlay,
                    onExpand = { viewModel.setFullscreenPreview(true) },
                    onMemoryTap = viewModel::recordMemoryTouch,
                    modifier = Modifier
                        .weight(1.08f)
                        .fillMaxHeight(),
                )

                Column(
                    modifier = Modifier
                        .weight(0.92f)
                        .fillMaxHeight(),
                ) {
                    StudioTopHeader(
                        presetName = state.activePresetName,
                        onRandomize = viewModel::randomize,
                        modifier = Modifier.padding(bottom = DotSpacing.Space3),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(DotSpacing.SectionGap),
                    ) {
                        InspectorContent(
                            state = state,
                            palettes = palettes,
                            viewModel = viewModel,
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                        )
                        Spacer(modifier = Modifier.height(DotSpacing.Space4))
                    }
                    StudioActionDock(
                        onSave = { viewModel.setSaveDialogVisible(true) },
                        onApply = { viewModel.setApplySheetVisible(true) },
                        modifier = Modifier.padding(top = DotSpacing.Space3),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter),
            ) {
                StudioTopHeader(
                    presetName = state.activePresetName,
                    onRandomize = viewModel::randomize,
                    modifier = Modifier.padding(
                        horizontal = DotSpacing.ScreenMarginCompact,
                        vertical = DotSpacing.Space2,
                    ),
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = DotSpacing.ScreenMarginCompact),
                    verticalArrangement = Arrangement.spacedBy(DotSpacing.SectionGap),
                ) {
                    // Artwork-first centerpiece occupying ~46% of initial viewport height
                    PreviewViewport(
                        state = state,
                        onToggleOverlay = viewModel::toggleHomeOverlay,
                        onExpand = { viewModel.setFullscreenPreview(true) },
                        onMemoryTap = viewModel::recordMemoryTouch,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(viewportHeight),
                    )

                    InspectorContent(
                        state = state,
                        palettes = palettes,
                        viewModel = viewModel,
                        onPickPhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                    )
                    Spacer(modifier = Modifier.height(DotSpacing.Space4))
                }

                StudioActionDock(
                    onSave = { viewModel.setSaveDialogVisible(true) },
                    onApply = { viewModel.setApplySheetVisible(true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DotSpacing.ScreenMarginCompact, vertical = DotSpacing.Space2),
                )
            }
        }
    }
}

@Composable
private fun StudioTopHeader(
    presetName: String,
    onRandomize: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalDotChrome.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = DotSize.ToolbarHeight),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            DotMatrixBrandMark()
            Text(
                text = presetName,
                style = DotTextRoles.Supporting,
                color = chrome.onSurfaceSecondary,
                maxLines = 1,
            )
        }
        DotIconButton(
            icon = Icons.Rounded.Casino,
            contentDescription = stringResource(R.string.cd_randomize),
            onClick = onRandomize,
            iconSize = DotSize.IconCompact,
            testTag = "header_shuffle_button",
        )
    }
}

@Composable
private fun PreviewViewport(
    state: StudioUiState,
    onToggleOverlay: () -> Unit,
    onExpand: () -> Unit,
    onMemoryTap: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalDotChrome.current
    val isDarkBg = TelemetryCalculator.isDarkColor(state.config.backgroundColor)
    val badgeBg = if (isDarkBg) Color(0xFF0A0E14).copy(alpha = 0.64f) else Color(0xFFF6F2EA).copy(alpha = 0.78f)
    val badgeFg = if (isDarkBg) Color(0xFFF3F5F7) else Color(0xFF1B2026)
    val badgeBorder = if (isDarkBg) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f)
    val offText = String.format(Locale.US, "%.0f%% off", state.telemetry.amoledOffPercent)
    val frameShape = RoundedCornerShape(DotRadius.LG)

    Box(
        modifier = modifier
            .clip(frameShape)
            .border(
                width = DotSize.Hairline,
                color = if (chrome.isDark) Color.White.copy(alpha = 0.12f) else chrome.divider,
                shape = frameShape,
            ),
    ) {
        DotCanvasPreview(
            config = state.config,
            atmosphereBitmap = state.atmosphereBitmap,
            tilt = state.tilt,
            battery = state.battery,
            interactive = true,
            animateLive = true,
            showHomeOverlay = state.showHomeOverlay,
            onMemoryTap = onMemoryTap,
            modifier = Modifier.fillMaxSize(),
        )

        // Minimal top status readout + floating glass icon controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = DotSpacing.Space3, vertical = DotSpacing.Space2),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg)
                    .border(DotSize.Hairline, badgeBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.telemetry.isTrueAmoled) chrome.positive
                            else Color(state.config.accentColor),
                        ),
                )
                Text(
                    text = if (state.config.style == DotStyle.LIVE_INTERACTIVE) {
                        "Live · $offText"
                    } else {
                        "${state.config.style.code} · $offText"
                    },
                    style = DotTextRoles.TechnicalData,
                    color = badgeFg,
                    maxLines = 1,
                )
                if (state.config.memoryTrailConfig.enabled) {
                    Text(
                        text = "· Trail ${state.config.memoryPoints.size}",
                        style = DotTextRoles.TechnicalData,
                        color = chrome.accent,
                        maxLines = 1,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                DotIconButton(
                    icon = if (state.showHomeOverlay) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = stringResource(R.string.cd_preview_overlay),
                    onClick = onToggleOverlay,
                    overArtwork = true,
                    darkArtwork = isDarkBg,
                    iconSize = 18.dp,
                    testTag = "toggle_overlay_button",
                )
                DotIconButton(
                    icon = Icons.Rounded.OpenInFull,
                    contentDescription = stringResource(R.string.cd_fullscreen_preview),
                    onClick = onExpand,
                    overArtwork = true,
                    darkArtwork = isDarkBg,
                    iconSize = 18.dp,
                    testTag = "expand_preview_button",
                )
            }
        }

        // Subtle interactive hint chip at bottom center only when live or Memory Trail is active
        if ((state.config.style == DotStyle.LIVE_INTERACTIVE || state.config.memoryTrailConfig.enabled) && !state.showHomeOverlay) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = DotSpacing.Space3)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg)
                    .border(DotSize.Hairline, badgeBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = Color(state.config.accentColor),
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = when {
                        state.config.memoryTrailConfig.enabled && state.config.style == DotStyle.LIVE_INTERACTIVE ->
                            "Tap for trail & ripple · Tilt device"
                        state.config.memoryTrailConfig.enabled ->
                            "Tap canvas to place memory cluster"
                        else ->
                            "Tap to ripple · Tilt device"
                    },
                    style = DotTextRoles.Label,
                    color = badgeFg,
                )
            }
        }
    }
}

@Composable
private fun InspectorContent(
    state: StudioUiState,
    palettes: List<DotPalette>,
    viewModel: DotMatrixViewModel,
    onPickPhoto: () -> Unit,
) {
    val chrome = LocalDotChrome.current
    val cfg = state.config

    // 1. Visual Style selector with miniature live-drawn geometric dot glyphs
    EditorialSection(showTopDivider = false) {
        SectionHeader(
            title = "Visual style",
            trailing = "${cfg.style.code} / 05",
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
            contentPadding = PaddingValues(end = DotSpacing.Space2),
        ) {
            items(DotStyle.entries) { style ->
                StyleSelectorTile(
                    style = style,
                    selected = cfg.style == style,
                    accentColor = Color(cfg.accentColor),
                    dotColor = Color(cfg.dotColor),
                    bgColor = Color(cfg.backgroundColor),
                    onClick = { viewModel.updateStyle(style) },
                )
            }
        }
    }

    // 2. Color Palette & Custom Tone selector (flat, borderless section)
    EditorialSection {
        SectionHeader(title = stringResource(R.string.section_palette))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
            contentPadding = PaddingValues(end = DotSpacing.Space2),
        ) {
            items(palettes, key = { it.id }) { palette ->
                PaletteSwatchTile(
                    palette = palette,
                    selected = cfg.paletteId == palette.id,
                    onClick = { viewModel.applyPalette(palette) },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = DotSpacing.Space1),
            horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
        ) {
            ColorSlotItem(
                label = "Canvas",
                colorInt = cfg.backgroundColor,
                selected = state.activeColorSlot == ColorSlot.BACKGROUND,
                onClick = { viewModel.selectColorSlot(ColorSlot.BACKGROUND) },
                testTag = "color_slot_bg",
                modifier = Modifier.weight(1f),
            )
            ColorSlotItem(
                label = "Dots",
                colorInt = cfg.dotColor,
                selected = state.activeColorSlot == ColorSlot.DOT,
                onClick = { viewModel.selectColorSlot(ColorSlot.DOT) },
                testTag = "color_slot_dot",
                modifier = Modifier.weight(1f),
            )
            ColorSlotItem(
                label = "Accent",
                colorInt = cfg.accentColor,
                selected = state.activeColorSlot == ColorSlot.ACCENT,
                onClick = { viewModel.selectColorSlot(ColorSlot.ACCENT) },
                testTag = "color_slot_accent",
                modifier = Modifier.weight(1f),
            )
        }

        AnimatedVisibility(
            visible = state.activeColorSlot != null,
            enter = expandVertically(DotMotion.panelSpec()) + fadeIn(DotMotion.stateSpec()),
            exit = shrinkVertically(DotMotion.panelSpec()) + fadeOut(DotMotion.stateSpec()),
        ) {
            val activeSlot = state.activeColorSlot ?: return@AnimatedVisibility
            val currentVal = when (activeSlot) {
                ColorSlot.BACKGROUND -> cfg.backgroundColor
                ColorSlot.DOT -> cfg.dotColor
                ColorSlot.ACCENT -> cfg.accentColor
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
            ) {
                PresetCatalog.customColorChoices.forEach { colorInt ->
                    val isPicked = colorInt == currentVal
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { viewModel.updateSlotColor(activeSlot, colorInt) }
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(colorInt))
                                .border(
                                    width = if (isPicked) 2.dp else DotSize.Hairline,
                                    color = if (isPicked) chrome.accent else chrome.glassBorder.copy(alpha = 0.24f),
                                    shape = RoundedCornerShape(10.dp),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isPicked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = stringResource(R.string.cd_color_swatch),
                                    tint = if (TelemetryCalculator.isDarkColor(colorInt)) Color.White else Color.Black,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 3. Contextual style-specific section
    when (cfg.style) {
        DotStyle.HALFTONE_WAVE -> {
            EditorialSection {
                SectionHeader(title = stringResource(R.string.section_pattern))
                SegmentedChoiceRow(
                    options = HalftonePattern.entries.map { it.label },
                    selectedIndex = HalftonePattern.entries.indexOf(cfg.halftonePattern),
                    onSelect = { viewModel.updateHalftonePattern(HalftonePattern.entries[it]) },
                    tagPrefix = "halftone_pattern",
                )
                PrecisionSliderRow(
                    label = "Wave position",
                    valueText = "${(cfg.wavePhase * 100).toInt()}%",
                    value = cfg.wavePhase,
                    valueRange = 0f..1f,
                    onValueChange = viewModel::updateWavePhase,
                    testTag = "slider_wave_phase",
                )
                PrecisionSliderRow(
                    label = "Contrast curve",
                    valueText = String.format(Locale.US, "%.2f", cfg.contrast),
                    value = cfg.contrast,
                    valueRange = 0.4f..2.2f,
                    onValueChange = viewModel::updateContrast,
                    testTag = "slider_contrast",
                )
            }
        }

        DotStyle.LIVE_INTERACTIVE -> {
            val batteryPct = (state.battery.level * 100).toInt()
            EditorialSection {
                SectionHeader(
                    title = stringResource(R.string.section_interactivity),
                    trailing = if (state.battery.isCharging) "Charging $batteryPct%" else "Battery $batteryPct%",
                    trailingHighlight = state.battery.isCharging,
                )
                ToggleControlRow(
                    title = "Touch ripple waves",
                    subtitle = "Expanding dot rings wherever you tap",
                    checked = cfg.touchRipple,
                    onCheckedChange = viewModel::updateTouchRipple,
                    testTag = "toggle_touch_ripple",
                )
                HairlineDivider()
                ToggleControlRow(
                    title = "Gyroscope / tilt sheen",
                    subtitle = "Parallax offset & light sweep on tilt",
                    checked = cfg.tiltReactive,
                    onCheckedChange = viewModel::updateTiltReactive,
                    testTag = "toggle_tilt_reactive",
                )
                HairlineDivider()
                ToggleControlRow(
                    title = "Charging status pulse",
                    subtitle = "Rising wave synced to battery level",
                    checked = cfg.chargingPulse,
                    onCheckedChange = viewModel::updateChargingPulse,
                    testTag = "toggle_charging_pulse",
                )
                HairlineDivider()
                ToggleControlRow(
                    title = "Ambient rhythm wave",
                    subtitle = "Subtle breathing matrix motion",
                    checked = cfg.ambientPulse,
                    onCheckedChange = viewModel::updateAmbientPulse,
                    testTag = "toggle_ambient_pulse",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = DotSpacing.Space1)
                        .clip(RoundedCornerShape(DotRadius.SM))
                        .background(chrome.surface)
                        .padding(horizontal = DotSpacing.Space3, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
                ) {
                    Icon(
                        imageVector = if (state.battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = chrome.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Tilt X:%+.2f  Y:%+.2f  ·  Apply → Set live wallpaper",
                            state.tilt.x,
                            state.tilt.y,
                        ),
                        style = DotTextRoles.TechnicalData,
                        color = chrome.onSurfaceSecondary,
                    )
                }
            }
        }

        DotStyle.ATMOSPHERE_PHOTO -> {
            EditorialSection {
                SectionHeader(title = stringResource(R.string.section_atmosphere))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
                ) {
                    AtmosphereSource.entries.forEach { source ->
                        val selected = cfg.atmosphereCustomUri == null && cfg.atmosphereSourceId == source.id
                        val previewPainter = if (LocalInspectionMode.current) {
                            painterResource(source.resId)
                        } else {
                            null
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(92.dp)
                                .clip(RoundedCornerShape(DotRadius.SM))
                                .border(
                                    width = if (selected) 2.dp else DotSize.Hairline,
                                    color = if (selected) chrome.accent else chrome.divider,
                                    shape = RoundedCornerShape(DotRadius.SM),
                                )
                                .clickable { viewModel.updateAtmosphereSource(source) }
                                .testTag("atmos_source_${source.id}"),
                        ) {
                            AsyncImage(
                                model = source.resId,
                                contentDescription = source.label,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.60f))
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = source.label,
                                    style = DotTextRoles.Label,
                                    color = Color.White,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                DotSecondaryButton(
                    label = if (cfg.atmosphereCustomUri != null) "Change device photo"
                    else stringResource(R.string.action_pick_photo),
                    leadingIcon = Icons.Rounded.AddPhotoAlternate,
                    onClick = onPickPhoto,
                    testTag = "pick_custom_photo_button",
                    modifier = Modifier.fillMaxWidth(),
                )

                SegmentedChoiceRow(
                    options = AtmosphereTint.entries.map { it.label },
                    selectedIndex = AtmosphereTint.entries.indexOf(cfg.atmosphereTint),
                    onSelect = { viewModel.updateAtmosphereTint(AtmosphereTint.entries[it]) },
                    tagPrefix = "atmos_tint",
                )

                PrecisionSliderRow(
                    label = "Luminance boost",
                    valueText = String.format(Locale.US, "%.2fx", cfg.atmosphereBrightness),
                    value = cfg.atmosphereBrightness,
                    valueRange = 0.5f..1.8f,
                    onValueChange = viewModel::updateAtmosphereBrightness,
                    testTag = "slider_atmos_brightness",
                )

                PrecisionSliderRow(
                    label = "Glass glow",
                    valueText = "${(cfg.atmosphereGlow * 100).toInt()}%",
                    value = cfg.atmosphereGlow,
                    valueRange = 0f..1f,
                    onValueChange = viewModel::updateAtmosphereGlow,
                    testTag = "slider_atmos_glow",
                )
            }
        }

        DotStyle.YEAR_CALENDAR -> {
            val yearInfo = YearCalendarCalculator.compute()
            EditorialSection {
                SectionHeader(
                    title = stringResource(R.string.section_year_calendar),
                    trailing = String.format(
                        Locale.US,
                        "Day %d/%d",
                        yearInfo.dayOfYear,
                        yearInfo.totalDays,
                    ),
                    trailingHighlight = true,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(DotRadius.SM))
                        .background(chrome.surface)
                        .padding(horizontal = DotSpacing.Space3, vertical = DotSpacing.Space3),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${yearInfo.year} · ${yearInfo.daysRemaining} days left",
                        style = DotTextRoles.Supporting,
                        color = chrome.onSurface,
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f%%", yearInfo.progressPercent),
                        style = DotTextRoles.TechnicalData,
                        color = chrome.accent,
                    )
                }
                SegmentedChoiceRow(
                    options = CalendarLayout.entries.map { it.label },
                    selectedIndex = CalendarLayout.entries.indexOf(cfg.calendarLayout),
                    onSelect = { viewModel.updateCalendarLayout(CalendarLayout.entries[it]) },
                    tagPrefix = "calendar_layout",
                )
                ToggleControlRow(
                    title = stringResource(R.string.calendar_highlight_today),
                    subtitle = "Highlight current day dot with accent ring",
                    checked = cfg.calendarHighlightToday,
                    onCheckedChange = viewModel::updateCalendarHighlightToday,
                    testTag = "toggle_calendar_today",
                )
                HairlineDivider()
                ToggleControlRow(
                    title = stringResource(R.string.calendar_show_label),
                    subtitle = "Minimal year & day progress counter",
                    checked = cfg.calendarShowLabel,
                    onCheckedChange = viewModel::updateCalendarShowLabel,
                    testTag = "toggle_calendar_label",
                )
                HairlineDivider()
                ToggleControlRow(
                    title = stringResource(R.string.calendar_accent_fill),
                    subtitle = "Fill elapsed days in active accent color",
                    checked = cfg.calendarAccentFill,
                    onCheckedChange = viewModel::updateCalendarAccentFill,
                    testTag = "toggle_calendar_accent",
                )
            }
        }

        DotStyle.STATIC_MATRIX -> Unit
    }

    // 4. Grid Geometry section
    EditorialSection {
        SectionHeader(
            title = stringResource(R.string.section_geometry),
            trailing = cfg.gridLayout.label,
        )
        PrecisionSliderRow(
            label = "Dot pitch",
            valueText = "${cfg.spacingDp.toInt()} dp",
            value = cfg.spacingDp,
            valueRange = 8f..38f,
            onValueChange = viewModel::updateSpacing,
            testTag = "slider_spacing",
        )
        PrecisionSliderRow(
            label = "Dot scale",
            valueText = "${(cfg.dotSizeRatio * 100).toInt()}%",
            value = cfg.dotSizeRatio,
            valueRange = 0.12f..0.92f,
            onValueChange = viewModel::updateDotSize,
            testTag = "slider_dot_size",
        )
        if (cfg.style != DotStyle.ATMOSPHERE_PHOTO && cfg.style != DotStyle.YEAR_CALENDAR) {
            PrecisionSliderRow(
                label = "Accent signals",
                valueText = String.format(Locale.US, "%.1f%%", cfg.accentDensity * 100f),
                value = cfg.accentDensity,
                valueRange = 0f..0.12f,
                onValueChange = viewModel::updateAccentDensity,
                testTag = "slider_accent_density",
            )
        }
        SegmentedChoiceRow(
            options = DotShape.entries.map { it.label },
            selectedIndex = DotShape.entries.indexOf(cfg.shape),
            onSelect = { viewModel.updateShape(DotShape.entries[it]) },
            tagPrefix = "dot_shape",
        )
        SegmentedChoiceRow(
            options = GridLayout.entries.map { it.label },
            selectedIndex = GridLayout.entries.indexOf(cfg.gridLayout),
            onSelect = { viewModel.updateGridLayout(GridLayout.entries[it]) },
            tagPrefix = "grid_layout",
        )
    }

    // 5. Optional Memory Trail generative touch-to-art controls
    MemoryTrailSection(
        trailConfig = cfg.memoryTrailConfig,
        points = cfg.memoryPoints,
        onToggleEnabled = viewModel::updateMemoryTrailEnabled,
        onClusterStyleChange = viewModel::updateMemoryClusterStyle,
        onIntensityChange = viewModel::updateMemoryIntensity,
        onClusterSizeChange = viewModel::updateMemoryClusterSize,
        onOpacityChange = viewModel::updateMemoryOpacity,
        onMaxPatternsChange = viewModel::updateMemoryMaxPatterns,
        onToggleGlow = viewModel::updateMemoryGlow,
        onToggleUseAccent = viewModel::updateMemoryUseAccent,
        onRemovePoint = viewModel::removeMemoryPoint,
        onClearTrail = viewModel::clearMemoryTrail,
        onSaveTrail = viewModel::saveMemoryTrailToVault,
    )

    // 6. AMOLED & Legibility telemetry instrument readout
    EditorialSection {
        SectionHeader(title = stringResource(R.string.section_telemetry))
        AmoledTelemetryPanel(telemetry = state.telemetry)
    }
}

@Composable
private fun StyleSelectorTile(
    style: DotStyle,
    selected: Boolean,
    accentColor: Color,
    dotColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
) {
    val chrome = LocalDotChrome.current
    val shape = RoundedCornerShape(DotRadius.SM)

    Column(
        modifier = Modifier
            .width(96.dp)
            .minimumInteractiveComponentSize()
            .obsidianGlass(
                chrome = chrome,
                tier = if (selected) GlassTier.REGULAR else GlassTier.THIN,
                shape = shape,
                cornerRadiusForHighlight = DotRadius.SM,
                highlightedBorder = selected,
                accentTint = selected,
            )
            .clickable(onClick = onClick)
            .padding(DotSpacing.Space2)
            .testTag("style_chip_${style.name.lowercase()}"),
        verticalArrangement = Arrangement.spacedBy(DotSpacing.Space2),
    ) {
        StyleGlyphPreview(
            style = style,
            bgColor = bgColor,
            dotColor = if (TelemetryCalculator.isDarkColor(bgColor.toArgbSafe()) && dotColor == Color(0xFF222222)) {
                Color(0xFF4A4E55)
            } else {
                dotColor
            },
            accentColor = accentColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(8.dp)),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = style.label,
                style = DotTextRoles.Label,
                color = if (selected) chrome.onAccentSoftContainer else chrome.onSurface,
                maxLines = 1,
            )
            Text(
                text = style.code,
                style = DotTextRoles.TechnicalData,
                color = if (selected) chrome.accent else chrome.onSurfaceSecondary,
            )
        }
    }
}

@Composable
private fun StyleGlyphPreview(
    style: DotStyle,
    bgColor: Color,
    dotColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.background(bgColor)) {
        val cols = 7
        val rows = 3
        val stepX = size.width / (cols + 1)
        val stepY = size.height / (rows + 1)
        val baseR = minOf(stepX, stepY) * 0.24f

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cx = (c + 1) * stepX
                val cy = (r + 1) * stepY
                when (style) {
                    DotStyle.STATIC_MATRIX -> {
                        val isAcc = (r == 1 && c == 3)
                        drawCircle(if (isAcc) accentColor else dotColor, baseR, Offset(cx, cy))
                    }
                    DotStyle.HALFTONE_WAVE -> {
                        val wave = (0.5f + 0.5f * sin(c * 0.85f + r * 0.5f)).coerceIn(0.25f, 1f)
                        drawCircle(if (wave > 0.85f) accentColor else dotColor, baseR * (0.4f + wave * 0.9f), Offset(cx, cy))
                    }
                    DotStyle.LIVE_INTERACTIVE -> {
                        val d = hypot((c - 3).toFloat(), (r - 1).toFloat())
                        val ring = d in 1.1f..2.1f
                        drawCircle(if (ring || d == 0f) accentColor else dotColor, if (d == 0f) baseR * 1.1f else baseR * 0.85f, Offset(cx, cy))
                    }
                    DotStyle.ATMOSPHERE_PHOTO -> {
                        val lum = (1f - (c.toFloat() / cols) * 0.55f - (r * 0.1f)).coerceIn(0.2f, 1f)
                        val color = if (c == 1 && r == 1) accentColor else dotColor.copy(alpha = lum)
                        drawCircle(color, baseR * (0.65f + lum * 0.55f), Offset(cx, cy))
                    }
                    DotStyle.YEAR_CALENDAR -> {
                        val idx = r * cols + c
                        val elapsed = idx < 11
                        val today = idx == 11
                        val color = when {
                            today -> accentColor
                            elapsed -> if (TelemetryCalculator.isDarkColor(bgColor.toArgbSafe())) Color.White.copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.8f)
                            else -> dotColor.copy(alpha = 0.55f)
                        }
                        drawCircle(color, if (today) baseR * 1.2f else baseR * 0.9f, Offset(cx, cy))
                    }
                }
            }
        }
    }
}

private fun Color.toArgbSafe(): Int {
    val a = (alpha * 255f + 0.5f).toInt().coerceIn(0, 255)
    val r = (red * 255f + 0.5f).toInt().coerceIn(0, 255)
    val g = (green * 255f + 0.5f).toInt().coerceIn(0, 255)
    val b = (blue * 255f + 0.5f).toInt().coerceIn(0, 255)
    return (a shl 24) or (r shl 16) or (g shl 8) or b
}

@Composable
private fun StudioActionDock(
    onSave: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(DotSpacing.Space3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DotSecondaryButton(
            label = stringResource(R.string.action_save_preset),
            leadingIcon = Icons.Rounded.BookmarkBorder,
            onClick = onSave,
            testTag = "save_preset_button",
            modifier = Modifier.weight(0.38f),
        )
        DotPrimaryButton(
            label = "Apply wallpaper",
            leadingIcon = Icons.Rounded.GridView,
            onClick = onApply,
            testTag = "apply_wallpaper_button",
            modifier = Modifier.weight(0.62f),
        )
    }
}

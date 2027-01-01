package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.AmoledTelemetryCard
import com.example.ui.components.ColorSlotChip
import com.example.ui.components.DotCanvasPreview
import com.example.ui.components.DotMatrixBrandMark
import com.example.ui.components.MemoryTrailSection
import com.example.ui.components.PaletteSwatchPill
import com.example.ui.components.PrecisionSliderRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedChoiceRow
import com.example.ui.components.ToggleControlRow
import com.example.ui.state.ColorSlot
import com.example.ui.state.DotMatrixViewModel
import com.example.ui.state.StudioUiState
import com.example.ui.theme.TerminalEmerald
import java.util.Locale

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

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Left Live Viewport
                PreviewViewportCard(
                    state = state,
                    onToggleOverlay = viewModel::toggleHomeOverlay,
                    onExpand = { viewModel.setFullscreenPreview(true) },
                    onMemoryTap = viewModel::recordMemoryTouch,
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight(),
                )

                // Right Precision Inspector + Action Dock
                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                ) {
                    StudioTopHeader(
                        presetName = state.activePresetName,
                        onRandomize = viewModel::randomize,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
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
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    StudioActionDock(
                        onRandomize = viewModel::randomize,
                        onSave = { viewModel.setSaveDialogVisible(true) },
                        onApply = { viewModel.setApplySheetVisible(true) },
                        modifier = Modifier.padding(top = 10.dp),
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
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )

                // Scrollable body with hero interactive canvas at top
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    PreviewViewportCard(
                        state = state,
                        onToggleOverlay = viewModel::toggleHomeOverlay,
                        onExpand = { viewModel.setFullscreenPreview(true) },
                        onMemoryTap = viewModel::recordMemoryTouch,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp),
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
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Sticky bottom Action Dock
                StudioActionDock(
                    onRandomize = viewModel::randomize,
                    onSave = { viewModel.setSaveDialogVisible(true) },
                    onApply = { viewModel.setApplySheetVisible(true) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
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
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            DotMatrixBrandMark()
            Text(
                text = presetName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        FilledTonalIconButton(
            onClick = onRandomize,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier.testTag("header_shuffle_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Casino,
                contentDescription = stringResource(R.string.cd_randomize),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun PreviewViewportCard(
    state: StudioUiState,
    onToggleOverlay: () -> Unit,
    onExpand: () -> Unit,
    onMemoryTap: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDarkBg = TelemetryCalculator.isDarkColor(state.config.backgroundColor)
    val badgeBg = if (isDarkBg) Color.Black.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.72f)
    val badgeFg = if (isDarkBg) Color(0xFFF5F5F5) else Color(0xFF151618)
    val badgeBorder = if (isDarkBg) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f)
    val offText = String.format(Locale.US, "%.0f%% OFF", state.telemetry.amoledOffPercent)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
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

        // Top floating status pill + controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, RoundedCornerShape(100.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (state.telemetry.isTrueAmoled) TerminalEmerald
                            else MaterialTheme.colorScheme.primary,
                        ),
                )
                Text(
                    text = if (state.config.style == DotStyle.LIVE_INTERACTIVE) {
                        "LIVE · $offText"
                    } else {
                        "${state.config.style.code} · $offText"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = badgeFg,
                    maxLines = 1,
                )
                if (state.config.memoryTrailConfig.enabled) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Text(
                        text = "TRAIL ${state.config.memoryPoints.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onToggleOverlay,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBg)
                        .border(1.dp, badgeBorder, CircleShape)
                        .testTag("toggle_overlay_button"),
                ) {
                    Icon(
                        imageVector = if (state.showHomeOverlay) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = stringResource(R.string.cd_preview_overlay),
                        tint = badgeFg,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = onExpand,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBg)
                        .border(1.dp, badgeBorder, CircleShape)
                        .testTag("expand_preview_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = stringResource(R.string.cd_fullscreen_preview),
                        tint = badgeFg,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Bottom contextual hint pill for Live mode or active Memory Trail
        if ((state.config.style == DotStyle.LIVE_INTERACTIVE || state.config.memoryTrailConfig.enabled) && !state.showHomeOverlay) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(100.dp))
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, RoundedCornerShape(100.dp))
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
                            "Tap for Memory Trail & ripple · Tilt device"
                        state.config.memoryTrailConfig.enabled ->
                            "Tap anywhere to compose Memory Trail"
                        else ->
                            "Tap to ripple · Tilt device"
                    },
                    style = MaterialTheme.typography.labelSmall,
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
    val cfg = state.config

    // 1. Style selector strip
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Visual Style",
            trailing = "${cfg.style.code} / 05",
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 4.dp),
        ) {
            items(DotStyle.entries) { style ->
                val selected = cfg.style == style
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainer,
                        )
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(16.dp),
                        )
                        .clickable { viewModel.updateStyle(style) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("style_chip_${style.name.lowercase()}"),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = style.code,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    // 2. Color palette horizontal strip
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = stringResource(R.string.section_palette))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(palettes, key = { it.id }) { palette ->
                PaletteSwatchPill(
                    palette = palette,
                    selected = cfg.paletteId == palette.id,
                    onClick = { viewModel.applyPalette(palette) },
                )
            }
        }
    }

    // 3. Custom tone color chips
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = stringResource(R.string.section_custom_colors))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ColorSlotChip(
                label = "BG",
                colorInt = cfg.backgroundColor,
                selected = state.activeColorSlot == ColorSlot.BACKGROUND,
                onClick = { viewModel.selectColorSlot(ColorSlot.BACKGROUND) },
                testTag = "color_slot_bg",
                modifier = Modifier.weight(1f),
            )
            ColorSlotChip(
                label = "DOT",
                colorInt = cfg.dotColor,
                selected = state.activeColorSlot == ColorSlot.DOT,
                onClick = { viewModel.selectColorSlot(ColorSlot.DOT) },
                testTag = "color_slot_dot",
                modifier = Modifier.weight(1f),
            )
            ColorSlotChip(
                label = "ACCENT",
                colorInt = cfg.accentColor,
                selected = state.activeColorSlot == ColorSlot.ACCENT,
                onClick = { viewModel.selectColorSlot(ColorSlot.ACCENT) },
                testTag = "color_slot_accent",
                modifier = Modifier.weight(1f),
            )
        }

        AnimatedVisibility(
            visible = state.activeColorSlot != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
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
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PresetCatalog.customColorChoices.forEach { colorInt ->
                    val isPicked = colorInt == currentVal
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(colorInt))
                            .border(
                                width = if (isPicked) 2.5.dp else 1.dp,
                                color = if (isPicked) MaterialTheme.colorScheme.primary
                                else Color.White.copy(alpha = 0.28f),
                                shape = CircleShape,
                            )
                            .clickable { viewModel.updateSlotColor(activeSlot, colorInt) },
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

    // 4. Contextual style-specific panel
    when (cfg.style) {
        DotStyle.HALFTONE_WAVE -> {
            ControlPanelCard {
                SectionHeader(title = stringResource(R.string.section_pattern))
                SegmentedChoiceRow(
                    options = HalftonePattern.entries.map { it.label },
                    selectedIndex = HalftonePattern.entries.indexOf(cfg.halftonePattern),
                    onSelect = { viewModel.updateHalftonePattern(HalftonePattern.entries[it]) },
                    tagPrefix = "halftone_pattern",
                )
                PrecisionSliderRow(
                    label = "Wave Position",
                    valueText = "${(cfg.wavePhase * 100).toInt()}%",
                    value = cfg.wavePhase,
                    valueRange = 0f..1f,
                    onValueChange = viewModel::updateWavePhase,
                    testTag = "slider_wave_phase",
                )
                PrecisionSliderRow(
                    label = "Contrast Curve",
                    valueText = String.format(Locale.US, "%.2f", cfg.contrast),
                    value = cfg.contrast,
                    valueRange = 0.4f..2.2f,
                    onValueChange = viewModel::updateContrast,
                    testTag = "slider_contrast",
                )
            }
        }

        DotStyle.LIVE_INTERACTIVE -> {
            ControlPanelCard {
                val batteryPct = (state.battery.level * 100).toInt()
                SectionHeader(
                    title = stringResource(R.string.section_interactivity),
                    trailing = if (state.battery.isCharging) "CHARGING $batteryPct%" else "BATTERY $batteryPct%",
                )
                ToggleControlRow(
                    title = "Touch Ripple Waves",
                    subtitle = "Expanding dot rings wherever you tap",
                    checked = cfg.touchRipple,
                    onCheckedChange = viewModel::updateTouchRipple,
                    testTag = "toggle_touch_ripple",
                )
                ToggleControlRow(
                    title = "Gyroscope / Tilt Sheen",
                    subtitle = "Parallax offset & light sweep on tilt",
                    checked = cfg.tiltReactive,
                    onCheckedChange = viewModel::updateTiltReactive,
                    testTag = "toggle_tilt_reactive",
                )
                ToggleControlRow(
                    title = "Charging Status Pulse",
                    subtitle = "Rising wave synchronized to battery level",
                    checked = cfg.chargingPulse,
                    onCheckedChange = viewModel::updateChargingPulse,
                    testTag = "toggle_charging_pulse",
                )
                ToggleControlRow(
                    title = "Ambient Rhythm Wave",
                    subtitle = "Subtle breathing matrix motion",
                    checked = cfg.ambientPulse,
                    onCheckedChange = viewModel::updateAmbientPulse,
                    testTag = "toggle_ambient_pulse",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (state.battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = String.format(
                            Locale.US,
                            "Tilt X:%+.2f  Y:%+.2f  ·  Use Apply → Set Live Wallpaper",
                            state.tilt.x,
                            state.tilt.y,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        DotStyle.ATMOSPHERE_PHOTO -> {
            ControlPanelCard {
                SectionHeader(title = stringResource(R.string.section_atmosphere))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                .height(86.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(14.dp),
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
                                    .background(Color.Black.copy(alpha = 0.56f))
                                    .padding(vertical = 3.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = source.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onPickPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_custom_photo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (cfg.atmosphereCustomUri != null) "Change Device Photo"
                        else stringResource(R.string.action_pick_photo),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                SegmentedChoiceRow(
                    options = AtmosphereTint.entries.map { it.label },
                    selectedIndex = AtmosphereTint.entries.indexOf(cfg.atmosphereTint),
                    onSelect = { viewModel.updateAtmosphereTint(AtmosphereTint.entries[it]) },
                    tagPrefix = "atmos_tint",
                )

                PrecisionSliderRow(
                    label = "Luminance Boost",
                    valueText = String.format(Locale.US, "%.2fx", cfg.atmosphereBrightness),
                    value = cfg.atmosphereBrightness,
                    valueRange = 0.5f..1.8f,
                    onValueChange = viewModel::updateAtmosphereBrightness,
                    testTag = "slider_atmos_brightness",
                )

                PrecisionSliderRow(
                    label = "Glass Glow",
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
            ControlPanelCard {
                SectionHeader(
                    title = stringResource(R.string.section_year_calendar),
                    trailing = String.format(
                        Locale.US,
                        "DAY %d / %d",
                        yearInfo.dayOfYear,
                        yearInfo.totalDays,
                    ),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${yearInfo.year} · ${yearInfo.daysRemaining} days left",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f%%", yearInfo.progressPercent),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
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
                ToggleControlRow(
                    title = stringResource(R.string.calendar_show_label),
                    subtitle = "Show minimal year & day progress counter",
                    checked = cfg.calendarShowLabel,
                    onCheckedChange = viewModel::updateCalendarShowLabel,
                    testTag = "toggle_calendar_label",
                )
                ToggleControlRow(
                    title = stringResource(R.string.calendar_accent_fill),
                    subtitle = "Fill elapsed days in accent color",
                    checked = cfg.calendarAccentFill,
                    onCheckedChange = viewModel::updateCalendarAccentFill,
                    testTag = "toggle_calendar_accent",
                )
            }
        }

        DotStyle.STATIC_MATRIX -> Unit
    }

    // 5. Grid Geometry controls
    ControlPanelCard {
        SectionHeader(
            title = stringResource(R.string.section_geometry),
            trailing = cfg.gridLayout.label.uppercase(),
        )
        PrecisionSliderRow(
            label = "Dot Pitch",
            valueText = "${cfg.spacingDp.toInt()} dp",
            value = cfg.spacingDp,
            valueRange = 8f..38f,
            onValueChange = viewModel::updateSpacing,
            testTag = "slider_spacing",
        )
        PrecisionSliderRow(
            label = "Dot Scale",
            valueText = "${(cfg.dotSizeRatio * 100).toInt()}%",
            value = cfg.dotSizeRatio,
            valueRange = 0.12f..0.92f,
            onValueChange = viewModel::updateDotSize,
            testTag = "slider_dot_size",
        )
        if (cfg.style != DotStyle.ATMOSPHERE_PHOTO && cfg.style != DotStyle.YEAR_CALENDAR) {
            PrecisionSliderRow(
                label = "Accent Signals",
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

    // 6. Optional Memory Trail generative touch-to-art controls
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

    // 7. Real AMOLED Efficiency & Material You extraction telemetry
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title = stringResource(R.string.section_telemetry))
        AmoledTelemetryCard(telemetry = state.telemetry)
    }
}

@Composable
private fun ControlPanelCard(
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        content()
    }
}

@Composable
private fun StudioActionDock(
    onRandomize: () -> Unit,
    onSave: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onSave,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            modifier = Modifier
                .weight(0.42f)
                .testTag("save_preset_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.BookmarkBorder,
                contentDescription = stringResource(R.string.cd_save_preset),
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.action_save_preset),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
        Button(
            onClick = onApply,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            modifier = Modifier
                .weight(0.58f)
                .testTag("apply_wallpaper_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.GridView,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Apply Wallpaper",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
            )
        }
    }
}

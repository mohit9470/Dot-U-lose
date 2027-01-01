package com.example.ui.state

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DotDatabase
import com.example.data.DotPresetEntity
import com.example.data.DotRepository
import com.example.data.MemoryTrailStore
import com.example.data.SavePresetOutcome
import com.example.engine.AtmosphereProcessor
import com.example.engine.AtmosphereSourceBitmap
import com.example.engine.BatteryReading
import com.example.engine.ExportResult
import com.example.engine.TiltReading
import com.example.engine.WallpaperExporter
import com.example.engine.WallpaperTarget
import com.example.model.AmoledTelemetry
import com.example.model.AtmosphereSource
import com.example.model.AtmosphereTint
import com.example.model.CalendarLayout
import com.example.model.DotConfig
import com.example.model.DotPalette
import com.example.model.DotPreset
import com.example.model.DotShape
import com.example.model.DotStyle
import com.example.model.GridLayout
import com.example.model.HalftonePattern
import com.example.model.MemoryClusterStyle
import com.example.model.MemoryTrailGenerator
import com.example.model.PresetCatalog
import com.example.model.TelemetryCalculator
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppDestination(val route: String, val label: String) {
    STUDIO("studio", "Studio"),
    GALLERY("gallery", "Gallery"),
    SAVED("saved", "Saved"),
}

enum class ColorSlot(val label: String) {
    BACKGROUND("Canvas"),
    DOT("Dots"),
    ACCENT("Accent"),
}

data class StudioUiState(
    val config: DotConfig = DotConfig(),
    val activePresetName: String = "Stealth LED",
    val telemetry: AmoledTelemetry = TelemetryCalculator.compute(DotConfig()),
    val showHomeOverlay: Boolean = false,
    val showFullscreenPreview: Boolean = false,
    val showApplySheet: Boolean = false,
    val showSaveDialog: Boolean = false,
    val activeColorSlot: ColorSlot? = null,
    val isExporting: Boolean = false,
    val atmosphereBitmap: AtmosphereSourceBitmap? = null,
    val tilt: TiltReading = TiltReading(),
    val battery: BatteryReading = BatteryReading(),
    val galleryStyleFilter: DotStyle? = null,
    val savedFavoritesOnly: Boolean = false,
)

class DotMatrixViewModel(application: Application) : AndroidViewModel(application) {
    private val context: Context = application.applicationContext
    private val repository: DotRepository = DotRepository(
        context = context,
        dao = DotDatabase.getInstance(context).presetDao(),
    )

    private val initialConfig = run {
        val active = repository.loadActiveConfig()
        val storedTrail = MemoryTrailStore.loadConfig(context)
        val storedPoints = MemoryTrailStore.loadPoints(context)
        active.copy(
            memoryTrailConfig = storedTrail,
            memoryPoints = storedPoints,
        )
    }
    private val _uiState = MutableStateFlow(
        StudioUiState(
            config = initialConfig,
            telemetry = TelemetryCalculator.compute(initialConfig),
        ),
    )
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    val savedPresets: StateFlow<List<DotPresetEntity>> = repository.savedPresets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _destination = MutableStateFlow(AppDestination.STUDIO)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _atmosphereCache = MutableStateFlow<Map<String, AtmosphereSourceBitmap>>(emptyMap())
    val atmosphereCache: StateFlow<Map<String, AtmosphereSourceBitmap>> = _atmosphereCache.asStateFlow()

    val curatedPresets: List<DotPreset> = PresetCatalog.featuredPresets
    val palettes: List<DotPalette> = PresetCatalog.palettes

    init {
        preloadAtmosphereSamples()
        ensureAtmosphereLoaded(initialConfig)
    }

    private fun preloadAtmosphereSamples() {
        viewModelScope.launch {
            val loaded = mutableMapOf<String, AtmosphereSourceBitmap>()
            for (src in AtmosphereSource.entries) {
                AtmosphereProcessor.load(context, src.id, null)?.let { bmp ->
                    loaded[src.id] = bmp
                }
            }
            _atmosphereCache.value = loaded
            val current = _uiState.value.config
            if (current.atmosphereCustomUri == null) {
                loaded[current.atmosphereSourceId]?.let { bmp ->
                    _uiState.update { it.copy(atmosphereBitmap = bmp) }
                }
            }
        }
    }

    fun navigateTo(dest: AppDestination) {
        _destination.value = dest
    }

    fun updateStyle(style: DotStyle) = mutateConfig(
        label = style.label,
    ) { it.copy(style = style) }

    fun updateSpacing(spacingDp: Float) = mutateConfig {
        it.copy(spacingDp = spacingDp.coerceIn(8f, 38f))
    }

    fun updateDotSize(ratio: Float) = mutateConfig {
        it.copy(dotSizeRatio = ratio.coerceIn(0.12f, 0.92f))
    }

    fun updateShape(shape: DotShape) = mutateConfig { it.copy(shape = shape) }

    fun updateGridLayout(layout: GridLayout) = mutateConfig { it.copy(gridLayout = layout) }

    fun updateHalftonePattern(pattern: HalftonePattern) = mutateConfig {
        it.copy(halftonePattern = pattern)
    }

    fun updateWavePhase(phase: Float) = mutateConfig {
        it.copy(wavePhase = phase.coerceIn(0f, 1f))
    }

    fun updateContrast(contrast: Float) = mutateConfig {
        it.copy(contrast = contrast.coerceIn(0.4f, 2.2f))
    }

    fun updateAccentDensity(density: Float) = mutateConfig {
        it.copy(accentDensity = density.coerceIn(0f, 0.12f))
    }

    fun updateTiltReactive(enabled: Boolean) = mutateConfig { it.copy(tiltReactive = enabled) }
    fun updateTouchRipple(enabled: Boolean) = mutateConfig { it.copy(touchRipple = enabled) }
    fun updateChargingPulse(enabled: Boolean) = mutateConfig { it.copy(chargingPulse = enabled) }
    fun updateAmbientPulse(enabled: Boolean) = mutateConfig { it.copy(ambientPulse = enabled) }

    fun updateCalendarLayout(layout: CalendarLayout) = mutateConfig {
        it.copy(calendarLayout = layout)
    }

    fun updateCalendarHighlightToday(enabled: Boolean) = mutateConfig {
        it.copy(calendarHighlightToday = enabled)
    }

    fun updateCalendarShowLabel(enabled: Boolean) = mutateConfig {
        it.copy(calendarShowLabel = enabled)
    }

    fun updateCalendarAccentFill(enabled: Boolean) = mutateConfig {
        it.copy(calendarAccentFill = enabled)
    }

    fun updateAtmosphereSource(source: AtmosphereSource) {
        val previousUri = _uiState.value.config.atmosphereCustomUri
        mutateConfig {
            it.copy(
                style = DotStyle.ATMOSPHERE_PHOTO,
                atmosphereSourceId = source.id,
                atmosphereCustomUri = null,
            )
        }
        if (previousUri != null) {
            releaseUriPermissionIfUnused(previousUri)
        }
    }

    fun updateCustomPhotoUri(uri: Uri) {
        if (!AtmosphereProcessor.isAllowedImageUri(context, uri)) {
            _messages.tryEmit("Selected file is not a supported image")
            return
        }
        val uriString = uri.toString()
        val previousUri = _uiState.value.config.atmosphereCustomUri
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        mutateConfig(label = "Custom Photo") {
            it.copy(
                style = DotStyle.ATMOSPHERE_PHOTO,
                atmosphereCustomUri = uriString,
            )
        }
        if (previousUri != null && previousUri != uriString) {
            releaseUriPermissionIfUnused(previousUri)
        }
    }

    private fun releaseUriPermissionIfUnused(uriString: String) {
        viewModelScope.launch {
            val stillReferenced = runCatching {
                repository.isCustomUriReferenced(uriString)
            }.getOrDefault(true)
            if (!stillReferenced && _uiState.value.config.atmosphereCustomUri != uriString) {
                runCatching {
                    context.contentResolver.releasePersistableUriPermission(
                        Uri.parse(uriString),
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }
        }
    }

    fun updateAtmosphereTint(tint: AtmosphereTint) = mutateConfig { it.copy(atmosphereTint = tint) }
    fun updateAtmosphereGlow(glow: Float) = mutateConfig { it.copy(atmosphereGlow = glow.coerceIn(0f, 1f)) }
    fun updateAtmosphereBrightness(brightness: Float) = mutateConfig {
        it.copy(atmosphereBrightness = brightness.coerceIn(0.5f, 1.8f))
    }

    fun applyPalette(palette: DotPalette) = mutateConfig {
        it.copy(
            paletteId = palette.id,
            backgroundColor = palette.backgroundColor,
            dotColor = palette.dotColor,
            accentColor = palette.accentColor,
        )
    }

    fun selectColorSlot(slot: ColorSlot?) {
        _uiState.update { it.copy(activeColorSlot = if (it.activeColorSlot == slot) null else slot) }
    }

    fun updateSlotColor(slot: ColorSlot, colorInt: Int) = mutateConfig {
        when (slot) {
            ColorSlot.BACKGROUND -> it.copy(backgroundColor = colorInt, paletteId = "custom")
            ColorSlot.DOT -> it.copy(dotColor = colorInt, paletteId = "custom")
            ColorSlot.ACCENT -> it.copy(accentColor = colorInt, paletteId = "custom")
        }
    }

    fun loadPreset(preset: DotPreset, openStudio: Boolean = true) {
        mutateConfig(label = preset.name) { current ->
            preset.config.copy(
                memoryTrailConfig = current.memoryTrailConfig,
                memoryPoints = current.memoryPoints,
            )
        }
        if (openStudio) _destination.value = AppDestination.STUDIO
    }

    fun loadSavedPreset(entity: DotPresetEntity, openStudio: Boolean = true) {
        val loaded = entity.toConfig()
        MemoryTrailStore.saveConfig(context, loaded.memoryTrailConfig)
        MemoryTrailStore.savePoints(context, loaded.memoryPoints, loaded.memoryTrailConfig.maxPatterns)
        mutateConfig(label = entity.name) { loaded }
        if (openStudio) _destination.value = AppDestination.STUDIO
    }

    fun updateMemoryTrailEnabled(enabled: Boolean) {
        val updated = _uiState.value.config.memoryTrailConfig.copy(enabled = enabled)
        MemoryTrailStore.saveConfig(context, updated)
        mutateConfig { it.copy(memoryTrailConfig = updated) }
    }

    fun updateMemoryClusterStyle(style: MemoryClusterStyle) {
        val updated = _uiState.value.config.memoryTrailConfig.copy(clusterStyle = style)
        MemoryTrailStore.saveConfig(context, updated)
        mutateConfig { it.copy(memoryTrailConfig = updated) }
    }

    fun updateMemoryIntensity(intensity: Float) {
        val updated = _uiState.value.config.memoryTrailConfig.copy(intensity = intensity.coerceIn(0.15f, 1f))
        MemoryTrailStore.saveConfig(context, updated)
        mutateConfig { it.copy(memoryTrailConfig = updated) }
    }

    fun updateMemoryClusterSize(size: Float) {
        val updated = _uiState.value.config.memoryTrailConfig.copy(clusterSize = size.coerceIn(0.2f, 1f))
        MemoryTrailStore.saveConfig(context, updated)
        mutateConfig { it.copy(memoryTrailConfig = updated) }
    }

    fun updateMemoryOpacity(opacity: Float) {
        val updated = _uiState.value.config.memoryTrailConfig.copy(opacity = opacity.coerceIn(0.15f, 1f))
        MemoryTrailStore.saveConfig(context, updated)
        mutateConfig { it.copy(memoryTrailConfig = updated) }
    }

    fun updateMemoryMaxPatterns(maxPatterns: Int) {
        val cappedMax = maxPatterns.coerceIn(4, 64)
        val updatedCfg = _uiState.value.config.memoryTrailConfig.copy(maxPatterns = cappedMax)
        val trimmedPoints = _uiState.value.config.memoryPoints.takeLast(cappedMax)
        MemoryTrailStore.saveConfig(context, updatedCfg)
        MemoryTrailStore.savePoints(context, trimmedPoints)
        mutateConfig { it.copy(memoryTrailConfig = updatedCfg, memoryPoints = trimmedPoints) }
    }

    fun updateMemoryGlow(enabled: Boolean) {
        val updated = _uiState.value.config.memoryTrailConfig.copy(glowEnabled = enabled)
        MemoryTrailStore.saveConfig(context, updated)
        mutateConfig { it.copy(memoryTrailConfig = updated) }
    }

    fun updateMemoryUseAccent(useAccent: Boolean) {
        val updated = _uiState.value.config.memoryTrailConfig.copy(useAccentColor = useAccent)
        MemoryTrailStore.saveConfig(context, updated)
        mutateConfig { it.copy(memoryTrailConfig = updated) }
    }

    fun recordMemoryTouch(xFraction: Float, yFraction: Float) {
        if (!xFraction.isFinite() || !yFraction.isFinite()) return
        val current = _uiState.value.config
        if (!current.memoryTrailConfig.enabled) return
        val point = MemoryTrailGenerator.createPoint(
            xFraction = xFraction,
            yFraction = yFraction,
            config = current,
        )
        val updatedPoints = MemoryTrailStore.appendPoint(
            context = context,
            point = point,
            maxPatterns = current.memoryTrailConfig.maxPatterns,
        )
        mutateConfig { it.copy(memoryPoints = updatedPoints) }
    }

    fun removeMemoryPoint(pointId: Long) {
        val updatedPoints = MemoryTrailStore.removePoint(context, pointId)
        mutateConfig { it.copy(memoryPoints = updatedPoints) }
    }

    fun clearMemoryTrail() {
        MemoryTrailStore.clearPoints(context)
        mutateConfig { it.copy(memoryPoints = emptyList()) }
        _messages.tryEmit("Memory Trail cleared")
    }

    fun saveMemoryTrailToVault() {
        val state = _uiState.value
        val trailName = "${state.activePresetName} Trail"
        viewModelScope.launch {
            when (repository.savePreset(trailName, state.config)) {
                is SavePresetOutcome.Saved -> _messages.tryEmit("Trail saved to vault")
                is SavePresetOutcome.AlreadyExists -> _messages.tryEmit("Already saved in vault")
            }
        }
    }

    fun syncMemoryTrailFromStore() {
        val storedConfig = MemoryTrailStore.loadConfig(context)
        val storedPoints = MemoryTrailStore.loadPoints(context)
        val current = _uiState.value.config
        if (storedConfig != current.memoryTrailConfig || storedPoints != current.memoryPoints) {
            mutateConfig { it.copy(memoryTrailConfig = storedConfig, memoryPoints = storedPoints) }
        }
    }

    fun randomize() {
        val currentStyle = _uiState.value.config.style
        val palette = palettes[Random.nextInt(palettes.size)]
        val shape = DotShape.entries[Random.nextInt(DotShape.entries.size)]
        val layout = GridLayout.entries[Random.nextInt(GridLayout.entries.size)]
        val pattern = HalftonePattern.entries[Random.nextInt(HalftonePattern.entries.size)]
        val spacing = (11 + Random.nextInt(18)).toFloat()
        val ratio = when (currentStyle) {
            DotStyle.STATIC_MATRIX -> 0.18f + Random.nextFloat() * 0.42f
            DotStyle.HALFTONE_WAVE -> 0.50f + Random.nextFloat() * 0.36f
            DotStyle.LIVE_INTERACTIVE -> 0.25f + Random.nextFloat() * 0.34f
            DotStyle.ATMOSPHERE_PHOTO -> 0.62f + Random.nextFloat() * 0.28f
            DotStyle.YEAR_CALENDAR -> 0.52f + Random.nextFloat() * 0.32f
        }
        val seed = Random.nextInt(10_000)
        mutateConfig(label = "${palette.name} Mix") { cfg ->
            cfg.copy(
                spacingDp = spacing,
                dotSizeRatio = ratio,
                shape = shape,
                gridLayout = layout,
                halftonePattern = pattern,
                wavePhase = Random.nextFloat(),
                contrast = 0.7f + Random.nextFloat() * 1.1f,
                accentDensity = Random.nextFloat() * 0.055f,
                atmosphereTint = AtmosphereTint.entries[Random.nextInt(AtmosphereTint.entries.size)],
                atmosphereGlow = 0.1f + Random.nextFloat() * 0.75f,
                calendarLayout = CalendarLayout.entries[Random.nextInt(CalendarLayout.entries.size)],
                calendarAccentFill = Random.nextBoolean(),
                backgroundColor = palette.backgroundColor,
                dotColor = palette.dotColor,
                accentColor = palette.accentColor,
                paletteId = palette.id,
                seed = seed,
            )
        }
    }

    fun toggleHomeOverlay() {
        _uiState.update { it.copy(showHomeOverlay = !it.showHomeOverlay) }
    }

    fun setFullscreenPreview(visible: Boolean) {
        _uiState.update { it.copy(showFullscreenPreview = visible) }
    }

    fun setApplySheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showApplySheet = visible) }
    }

    fun setSaveDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showSaveDialog = visible) }
    }

    fun setGalleryStyleFilter(style: DotStyle?) {
        _uiState.update { it.copy(galleryStyleFilter = style) }
    }

    fun setSavedFavoritesOnly(favoritesOnly: Boolean) {
        _uiState.update { it.copy(savedFavoritesOnly = favoritesOnly) }
    }

    fun updateTilt(reading: TiltReading) {
        _uiState.update { it.copy(tilt = reading) }
    }

    fun updateBattery(reading: BatteryReading) {
        _uiState.update { it.copy(battery = reading) }
    }

    fun saveCurrentPreset(name: String) {
        val current = _uiState.value.config
        val sanitizedDisplay = DotRepository.sanitizePresetName(name, _uiState.value.activePresetName)
        viewModelScope.launch {
            val outcome = repository.savePreset(name, current)
            _uiState.update {
                it.copy(
                    showSaveDialog = false,
                    activePresetName = sanitizedDisplay,
                )
            }
            when (outcome) {
                is SavePresetOutcome.Saved -> _messages.tryEmit("Saved to vault")
                is SavePresetOutcome.AlreadyExists -> _messages.tryEmit("Already saved in vault")
            }
        }
    }

    fun savePresetFromGallery(preset: DotPreset) {
        viewModelScope.launch {
            when (repository.savePreset(preset.name, preset.config)) {
                is SavePresetOutcome.Saved -> _messages.tryEmit("Saved \"${preset.name}\"")
                is SavePresetOutcome.AlreadyExists -> _messages.tryEmit("\"${preset.name}\" is already in vault")
            }
        }
    }

    fun toggleFavorite(entity: DotPresetEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(entity.id, entity.isFavorite)
        }
    }

    fun duplicateSaved(entity: DotPresetEntity) {
        viewModelScope.launch {
            repository.duplicatePreset(entity)
            _messages.tryEmit("Duplicated \"${entity.name}\"")
        }
    }

    fun deleteSaved(entity: DotPresetEntity) {
        viewModelScope.launch {
            repository.deletePreset(entity.id)
            _messages.tryEmit("Removed \"${entity.name}\"")
        }
    }

    fun applyStaticWallpaper(target: WallpaperTarget) {
        val config = _uiState.value.config
        repository.persistActiveConfig(config)
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = WallpaperExporter.applyStaticWallpaper(context, config, target)
            _uiState.update { it.copy(isExporting = false, showApplySheet = false) }
            when (result) {
                is ExportResult.Success -> _messages.tryEmit(result.message)
                is ExportResult.Failure -> _messages.tryEmit(result.message)
            }
        }
    }

    fun setAsLiveWallpaper() {
        val liveConfig = if (_uiState.value.config.style == DotStyle.LIVE_INTERACTIVE) {
            _uiState.value.config
        } else {
            _uiState.value.config
        }
        repository.persistActiveConfig(liveConfig)
        val result = WallpaperExporter.launchLiveWallpaperPicker(context)
        _uiState.update { it.copy(showApplySheet = false) }
        when (result) {
            is ExportResult.Success -> _messages.tryEmit(result.message)
            is ExportResult.Failure -> _messages.tryEmit(result.message)
        }
    }

    fun exportPng() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val result = WallpaperExporter.savePngToGallery(context, state.config, state.activePresetName)
            _uiState.update { it.copy(isExporting = false, showApplySheet = false) }
            when (result) {
                is ExportResult.Success -> _messages.tryEmit(result.message)
                is ExportResult.Failure -> _messages.tryEmit(result.message)
            }
        }
    }

    private fun mutateConfig(
        label: String? = null,
        transform: (DotConfig) -> DotConfig,
    ) {
        val updated = transform(_uiState.value.config)
        repository.persistActiveConfig(updated)
        val telemetry = TelemetryCalculator.compute(updated)
        val cached = if (updated.atmosphereCustomUri == null) {
            _atmosphereCache.value[updated.atmosphereSourceId]
        } else {
            AtmosphereProcessor.getCached(updated.atmosphereSourceId, updated.atmosphereCustomUri)
        }
        _uiState.update {
            it.copy(
                config = updated,
                activePresetName = label ?: it.activePresetName,
                telemetry = telemetry,
                atmosphereBitmap = cached ?: it.atmosphereBitmap,
            )
        }
        if (updated.style == DotStyle.ATMOSPHERE_PHOTO) {
            ensureAtmosphereLoaded(updated)
        }
    }

    private fun ensureAtmosphereLoaded(config: DotConfig) {
        viewModelScope.launch {
            val bmp = AtmosphereProcessor.load(
                context = context,
                sourceId = config.atmosphereSourceId,
                customUri = config.atmosphereCustomUri,
            )
            if (bmp != null) {
                if (config.atmosphereCustomUri == null) {
                    _atmosphereCache.update { it + (config.atmosphereSourceId to bmp) }
                }
                val current = _uiState.value.config
                if (
                    current.atmosphereSourceId == config.atmosphereSourceId &&
                    current.atmosphereCustomUri == config.atmosphereCustomUri
                ) {
                    _uiState.update { it.copy(atmosphereBitmap = bmp) }
                }
            }
        }
    }
}

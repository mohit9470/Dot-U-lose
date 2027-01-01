# DotMatrix

**DotMatrix** is a local-only, AMOLED-efficient dot-matrix wallpaper studio for Android built with Kotlin and Jetpack Compose. Design static geometric grids, halftone waves, interactive live wallpapers, dot-matrix filtered photos, and a 365/366-day year progress calendar—all rendered offline with zero `INTERNET` permission, zero accounts, and zero telemetry.

---

## Key Features

### 1. Five Wallpaper Styles
| Code | Style | Description |
|---|---|---|
| `01` | **Matrix** (`STATIC_MATRIX`) | Uniform geometric grids (`Grid` or staggered `Hex`) with configurable spacing, dot size ratio, dot shape (`Circle`, `Square`, `Diamond`, `Ring`), and accent density. |
| `02` | **Halftone** (`HALFTONE_WAVE`) | Dynamic density and size gradients across four wave patterns: `Horizon`, `Radial`, `Wave` (`DIAGONAL_WAVE`), and `Rings` (`INTERFERENCE`), with phase control. |
| `03` | **Live** (`LIVE_INTERACTIVE`) | Interactive `WallpaperService` (`DotMatrixWallpaperService`) that reacts to screen touches, gyroscope/accelerometer tilt (`TiltAndBatteryMonitor`), and charging status. |
| `04` | **Atmosphere** (`ATMOSPHERE_PHOTO`) | Dot-matrix glass filter applied to three bundled artworks (`Monolith`, `Prism`, `Botanic`) or any device photo chosen via the zero-permission Android Photo Picker (`PickVisualMedia`), with four tint modes (`Original`, `Mono`, `Crimson`, `E-Ink`). |
| `05` | **Year** (`YEAR_CALENDAR`) | Calendar-driven dot field tracking days elapsed vs. remaining in the current year (leap-year aware), supporting `Grid` and `Months` layouts, today highlight, year label, and accent fill toggles. |

### 2. Memory Trail (Touch-to-Art Persistence)
Convert touch interactions into subtle, persistent dot clusters layered over your live wallpaper or Studio preview:
- **Four cluster shapes:** `Orbital`, `Scatter`, `Stars` (`CONSTELLATION`), and `Bloom`.
- **Tunable controls:** Enable/disable toggle, trail intensity, cluster size, opacity, max retained patterns (`4–64`), AMOLED-safe subtle glow, and accent tint toggle.
- **Local persistence:** Coordinates (normalized `0f..1f`), colors, intensity, cluster style, seed, and timestamps are saved locally in `SharedPreferences` (`dotmatrix_memory_trail.xml`) via `MemoryTrailStore` and restored when the live wallpaper restarts.
- **Management:** Remove individual saved trail points or clear the entire trail; save Memory Trail settings alongside your active preset.

### 3. Curated Palettes & Custom Tones
Eight built-in palettes organized into three families, plus 16 custom color swatches for background, dot, and accent tone slots:
- **Industrial / Cyberpunk:** `Cyber Red` (`#000000` / `#222222` / `#D71921`), `Obsidian`, `Terminal`
- **Retro E-Ink / Paper:** `E-Ink`, `Paper`
- **Pastel Material You:** `Sage`, `Lavender`, `Terracotta`

Includes real-time **AMOLED Off-% & Contrast Telemetry** (`TelemetryCalculator`) and a toggleable **Home Screen Icon Legibility Overlay** to preview clocks, dates, and app icon labels directly over your design.

### 4. Gallery, Saved Vault & Export
- **Curated Gallery:** 14 featured presets across all five styles and palette families, filterable by style and saveable to your vault with one tap.
- **Saved Vault (Room SQLite):** Save, favorite, edit in Studio, duplicate, and safely delete custom presets (with confirmation dialog) in `dotmatrix_local.db`.
- **Apply & Export Options:** Apply static wallpapers to **Home Screen**, **Lock Screen**, or **Home & Lock** (`WallpaperManager`), launch the system **Live Wallpaper** picker for `DotMatrixWallpaperService`, or export high-resolution PNG files via `MediaStore` (`WallpaperExporter`).
- **Fullscreen Preview:** Distraction-free edge-to-edge preview with floating frosted controls.

---

## Design System — Obsidian Frost

The UI follows the **Obsidian Frost** design language combining smoked/frosted glass depth, Swiss International editorial typography, and industrial instrument precision.

- **Bundled Local Fonts** (`app/src/main/res/font/`, zero runtime font downloads):
  - **Space Grotesk** — display clocks and screen/sheet/dialog headings
  - **Manrope** — UI controls, body copy, labels, and buttons
  - **IBM Plex Mono** — telemetry metrics, HEX readouts, and tabular numerals (`tnum`)
- **Adaptive Theme Chrome:** `resolveChromePalette(config)` adapts the app shell to match the active wallpaper family—smoked obsidian glass for Industrial, warm matte parchment for Retro E-Ink, and soft tonal frost for Pastel Material You—while automatically switching system status and navigation bar icon contrast.
- **Layered Frost Glass:** `Modifier.obsidianGlass(...)` defines `THIN`, `REGULAR`, and `THICK` tiers with hairline borders and top specular highlights. On Android 12+ (API 31+), `RenderEffect.createBlurEffect` is applied strictly to the subtle ambient backdrop glow behind floating navigation and sheets (never blurring foreground text), with clean translucent fallbacks on API 24–30.
- **Responsive Navigation:** Floating bottom navigation bar on compact screens and a side `ObsidianNavRail` on wide screens (`>= 700dp`).
- **Accessibility:** Minimum `48×48dp` touch targets across interactive controls, `>= 12sp` text floor with `sp` scaling, programmatic accent contrast checks (`>= 3.2:1` dark / `>= 3.5:1` light), and descriptive content descriptions / Compose `testTag` identifiers.

See [`DESIGN_SYSTEM.md`](DESIGN_SYSTEM.md) and [`UI_REDESIGN_REPORT.md`](UI_REDESIGN_REPORT.md) for full tokens and redesign details.

---

## Tech Stack & Build Configuration

| Category | Value |
|---|---|
| **App Name** | `DotMatrix` |
| **Application ID** | `com.aistudio.dotmatrix.kvnqxp` |
| **Namespace** | `com.example` |
| **SDK Levels** | `minSdk 24` · `targetSdk 37` · `compileSdk 37` |
| **Build Toolchain** | AGP `9.1.1` · Kotlin `2.4.21` · KSP `2.3.14` · Java 11 bytecode |
| **UI Framework** | Jetpack Compose (BOM `2026.06.01`), Material 3, Material Icons Extended, Activity Compose `1.10.1` |
| **State & Concurrency** | Lifecycle `2.8.7` (`ViewModel`, `collectAsStateWithLifecycle`), Kotlin Coroutines `1.10.2` |
| **Local Storage** | Room `2.7.0` (`runtime`, `ktx`, `compiler` via KSP) + `SharedPreferences` |
| **Media Loading** | Coil Compose `2.7.0` |
| **Testing** | JUnit `4.13.2`, Robolectric `4.16.1`, AndroidX Test (`core 1.6.1`, `junit 1.3.0`, `runner 1.6.2`), Compose UI Test JUnit4, Coroutines Test `1.10.2` |
| **Release Optimization** | `isMinifyEnabled = true`, `isShrinkResources = true`, ProGuard optimize rules |

> Unused template dependencies (Firebase, Retrofit, OkHttp, CameraX, DataStore, Navigation Compose, etc.) remain commented out in `app/build.gradle.kts` to keep the APK compact and strictly offline.

---

## Architecture & Project Structure

DotMatrix uses a single-activity MVVM architecture with a pure Kotlin rendering engine shared between the Compose preview canvas, static PNG exporter, and live `WallpaperService`.

```text
.
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt                     # Edge-to-edge host activity
│       │   │   ├── data/
│       │   │   │   ├── DotDatabase.kt                  # Room database (dotmatrix_local.db)
│       │   │   │   ├── DotPresetDao.kt                 # Preset DAO queries
│       │   │   │   ├── DotPresetEntity.kt              # Room entity
│       │   │   │   ├── DotRepository.kt                # Sanitized preset CRUD
│       │   │   │   └── MemoryTrailStore.kt             # Thread-safe local trail persistence
│       │   │   ├── engine/
│       │   │   │   ├── AtmosphereProcessor.kt          # Bounded URI/MIME/size/OOM-safe decoder
│       │   │   │   ├── DotRenderer.kt                  # Shared dot, halftone, calendar & trail renderer
│       │   │   │   ├── TiltAndBatteryMonitor.kt        # Sensor & charging state listener
│       │   │   │   └── WallpaperExporter.kt            # WallpaperManager & MediaStore PNG exporter
│       │   │   ├── model/
│       │   │   │   ├── DotModels.kt                    # Styles, palettes, presets, year calendar & config
│       │   │   │   └── MemoryTrailModels.kt            # MemoryPoint, cluster styles & bounded JSON
│       │   │   ├── ui/
│       │   │   │   ├── DotMatrixApp.kt                 # App shell, adaptive backdrop & floating nav/rail
│       │   │   │   ├── components/
│       │   │   │   │   ├── ApplySheet.kt               # Apply sheet, save preset & delete confirm dialogs
│       │   │   │   │   ├── ControlComponents.kt        # Editorial sections, sliders, swatches & telemetry
│       │   │   │   │   ├── DotButtons.kt               # Unified Obsidian Frost button & chip system
│       │   │   │   │   ├── DotCanvasPreview.kt         # Interactive preview & icon legibility overlay
│       │   │   │   │   └── MemoryTrailSection.kt       # Memory Trail controls & saved point chips
│       │   │   │   ├── screens/
│       │   │   │   │   ├── FullscreenPreviewOverlay.kt # Edge-to-edge preview mode
│       │   │   │   │   ├── GalleryScreen.kt            # Curated 14-preset gallery grid
│       │   │   │   │   ├── SavedScreen.kt              # Local preset vault & favorites filter
│       │   │   │   │   └── StudioScreen.kt             # Artwork-first studio editor
│       │   │   │   ├── state/
│       │   │   │   │   └── DotMatrixViewModel.kt       # StateFlow state holder & actions
│       │   │   │   └── theme/
│       │   │   │       ├── Color.kt                    # Adaptive palette resolver & contrast guards
│       │   │   │       ├── Theme.kt                    # Dynamic DotMatrixTheme & LocalDotChrome
│       │   │   │       ├── Tokens.kt                   # Spacing, radii, sizes, motion & obsidianGlass
│       │   │   │       └── Type.kt                     # Space Grotesk / Manrope / IBM Plex Mono roles
│       │   │   └── wallpaper/
│       │   │       └── DotMatrixWallpaperService.kt    # Interactive live wallpaper engine
│       │   └── res/
│       │       ├── drawable/                           # Bundled atmosphere photos & launcher assets
│       │       ├── font/                               # space_grotesk.ttf, manrope.ttf, ibm_plex_mono.ttf
│       │       ├── mipmap-*/                           # Adaptive launcher icons
│       │       ├── values/                             # strings.xml, colors.xml, themes.xml
│       │       └── xml/                                # backup_rules.xml, data_extraction_rules.xml, dot_wallpaper.xml
│       └── test/java/com/example/
│           ├── ExampleRobolectricTest.kt
│           ├── ExampleUnitTest.kt
│           ├── MemoryTrailTest.kt
│           ├── SecurityHardeningTest.kt
│           └── YearCalendarTest.kt
├── DESIGN_SYSTEM.md
├── UI_REDESIGN_REPORT.md
├── SECURITY_AUDIT_REPORT.md
├── SECURITY_FIXES.md
├── SECURITY_TEST_RESULTS.md
├── SECURITY_CHECKLIST.md
├── gradle/libs.versions.toml
├── metadata.json
└── settings.gradle.kts
```

---

## Permissions, Privacy & Security

DotMatrix is designed to operate completely offline with minimal platform permissions:

- **Declared Permission:** `android.permission.SET_WALLPAPER` only (plus optional `<uses-feature android:name="android.software.live_wallpaper" android:required="false" />`).
- **No Sensitive Permissions:** Zero `INTERNET`, zero `READ_EXTERNAL_STORAGE`, zero `READ_MEDIA_IMAGES`, zero `MANAGE_EXTERNAL_STORAGE`, zero camera/location/contacts/microphone access.
- **No Cloud Backup of Local Data:** `android:allowBackup="false"` with explicit exclusions in `backup_rules.xml` and `data_extraction_rules.xml` for `dotmatrix_active_wallpaper.xml`, `dotmatrix_memory_trail.xml`, and `dotmatrix_local.db*`.
- **Protected Live Wallpaper Service:** `DotMatrixWallpaperService` requires `android.permission.BIND_WALLPAPER`.
- **Hardened Input & Media Handling:**
  - `AtmosphereProcessor` enforces `content://` scheme checks (length `<= 2048`, no control chars), raster MIME allowlist, `25 MB` byte cap, `16,384 px` / `100M` pixel decoding caps, and safe persistable URI permission release.
  - `DotConfig` and `MemoryTrailModels` enforce bounded JSON lengths, finite float clamping (blocking `NaN`/`Infinity`), and point retention caps (`<= 64`).
  - `TiltAndBatteryMonitor` registers battery receivers with `RECEIVER_NOT_EXPORTED` and validates sensor vector bounds.
  - `WallpaperExporter` cleans up orphaned `MediaStore` pending rows on write failure and sanitizes exported labels.
  - Release builds enable R8 minification (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`).

> **Note:** Full audit findings, remediations, and scope disclaimers (noting static/unit/R8 verification rather than external penetration testing or on-device dynamic testing) are documented in [`SECURITY_AUDIT_REPORT.md`](SECURITY_AUDIT_REPORT.md), [`SECURITY_FIXES.md`](SECURITY_FIXES.md), [`SECURITY_TEST_RESULTS.md`](SECURITY_TEST_RESULTS.md), and [`SECURITY_CHECKLIST.md`](SECURITY_CHECKLIST.md).

---

## Build, Test & Verification

Run from the repository root:

```bash
# Compile & assemble debug APK
./gradlew :app:assembleDebug

# Run all local JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Run Android Lint checks
./gradlew :app:lintDebug

# Verify release R8 shrinking (requires release signing env vars for full signed APK)
./gradlew :app:minifyReleaseWithR8
```

### Latest Verified Status
- **Debug Compilation (`compile_applet`):** Succeeded
- **Unit & Robolectric Tests (`:app:testDebugUnitTest`):** **18/18 passed** (0 failures, 0 errors, 0 skipped)
  - `SecurityHardeningTest` (8)
  - `MemoryTrailTest` (5)
  - `YearCalendarTest` (3)
  - `ExampleRobolectricTest` (1)
  - `ExampleUnitTest` (1)
- **Android Lint (`:app:lintDebug`):** Passed (**0 errors**, 0 fatal issues, 78 non-fatal warnings)
- **Visual / Device QA Note:** Automated emulator/ADB screenshot capture is not available in the cloud build container. Visually spot-check the Studio, Gallery, Vault, Apply Sheet, Live Wallpaper Service, Photo Picker (`HEIC`/`AVIF`), and API 24–30 glass fallbacks on a physical device or streaming emulator.

---

## Documentation Index

| File | Contents |
|---|---|
| [`DESIGN_SYSTEM.md`](DESIGN_SYSTEM.md) | Obsidian Frost typography, spacing, radii, glass tiers, adaptive chrome, button hierarchy, and motion tokens. |
| [`UI_REDESIGN_REPORT.md`](UI_REDESIGN_REPORT.md) | Anti-pattern audit, Obsidian Frost redesign changes, file inventory, and verification results. |
| [`SECURITY_AUDIT_REPORT.md`](SECURITY_AUDIT_REPORT.md) | Detailed findings (`DM-01`–`DM-08`), OWASP mappings, root causes, and residual risks. |
| [`SECURITY_FIXES.md`](SECURITY_FIXES.md) | Summary of applied code and configuration hardening fixes. |
| [`SECURITY_TEST_RESULTS.md`](SECURITY_TEST_RESULTS.md) | Security verification and regression test outcomes. |
| [`SECURITY_CHECKLIST.md`](SECURITY_CHECKLIST.md) | Distribution readiness and OWASP MASVS checklist. |

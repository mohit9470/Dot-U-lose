# DotMatrix — Android Security Audit Report

**Application:** DotMatrix (`com.aistudio.dotmatrix.kvnqxp`, namespace `com.example`)  
**Platform:** Android (`minSdk 24`, `targetSdk 37`, `compileSdk 37`)  
**Architecture:** Local-only Kotlin / Jetpack Compose app using Room SQLite, SharedPreferences, Android Photo Picker, `MediaStore`, `WallpaperManager`, `SensorManager`, sticky `ACTION_BATTERY_CHANGED`, and `DotMatrixWallpaperService`.  
**Standards Referenced:** OWASP MASVS v2, OWASP MASTG, OWASP Mobile Top 10 (2024), Android Security Best Practices.

> **Important Scope & Disclaimer:** This audit covers static code review, manifest/build review, Android Lint, local JVM/Robolectric regression testing, and release R8 verification within a cloud build environment. It does **not** certify the application as "100% secure," OWASP-certified, or penetration-tested. Dynamic on-device runtime testing (ADB/emulator), bytecode decompilation inspection, and external SAST/SCA scanners (`gitleaks`, `semgrep`, `jadx`, `apktool`, `mobsf`, `trivy`) were not run in this environment; see `SECURITY_TEST_RESULTS.md`.

---

## Executive Summary

DotMatrix has a strong baseline privacy posture: zero `INTERNET` permission, zero broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `MANAGE_EXTERNAL_STORAGE`), zero `WebView`, zero dynamic code loading, zero hardcoded secrets/API keys, zero `Log.` output, and properly protected `DotMatrixWallpaperService` (`BIND_WALLPAPER`).

The audit identified **8 confirmed security/hardening findings** (0 Critical, 1 High, 3 Medium, 4 Low/Informational). All 7 code/configuration remediations were implemented without modifying visual features, wallpaper styles, palettes, Memory Trail, Year Calendar, Gallery, Saved Vault, or signing configs. One informational item (updating version-catalog dependencies) was intentionally deferred to avoid breaking the verified Gradle/AGP/Compose compatibility matrix.

| ID | Severity | Finding | Status |
|----|----------|---------|--------|
| DM-01 | High | Unvalidated content URI, missing MIME allowlist, unbounded stream/dimensions, and OOM risk in `AtmosphereProcessor` & persistable URI retention | Remediated |
| DM-02 | Medium | Unrestricted Android Auto Backup & device transfer stubs (`allowBackup="true"` with empty XML rules) | Remediated |
| DM-03 | Medium | Unbounded JSON deserialization, non-finite float propagation (`NaN`/`Infinity`), and JSON `"null"` URI coercion in `DotConfig` & `MemoryTrailModels` | Remediated |
| DM-04 | Medium | Release build shrinking/obfuscation disabled (`isMinifyEnabled = false`) and unused `firebase-bom` dependency | Remediated |
| DM-05 | Low | Missing receiver export flag (`RECEIVER_NOT_EXPORTED`) and sensor array bounds/finiteness check in `TiltAndBatteryMonitor` | Remediated |
| DM-06 | Low | Unsynchronized read-modify-write and optional cap bypass in `MemoryTrailStore`; unthrottled disk writes & non-finite touch coords in `DotMatrixWallpaperService` | Remediated |
| DM-07 | Low | Orphaned `MediaStore` pending row on write failure, unbounded export label length, and raw exception message exposure in `WallpaperExporter`; unsanitized preset names in `DotRepository` | Remediated |
| DM-08 | Info | Dependency updates flagged by Android Lint (`GradleDependency`, `NewerVersionAvailable`, `AndroidGradlePluginVersion`) | Deferred (Documented) |

---

## Detailed Findings

### DM-01 — Unvalidated Content URI, Missing MIME/Dimension/Size Guards & Stale Persistable Permissions
- **Severity:** High
- **OWASP Mapping:** MASVS-PLATFORM-1, MASVS-STORAGE-2, MASVS-CODE-4, Mobile Top 10 M8 (Security Misconfiguration) / M4 (Insufficient Input Validation)
- **Affected Files & Lines (pre-fix):**
  - `app/src/main/java/com/example/engine/AtmosphereProcessor.kt` (lines 64–69, 94–99, 123–144)
  - `app/src/main/java/com/example/ui/state/DotMatrixViewModel.kt` (lines 200–222)
- **Root Cause:** `customUri` strings were passed directly to `Uri.parse()` and `contentResolver.openInputStream()` without verifying URI scheme (`content://` only), MIME type allowlist, file byte size, or decoded image dimensions/pixel count. `DotMatrixViewModel.updateCustomPhotoUri()` called `takePersistableUriPermission()` before validating the URI and never released stale persisted permissions when switching photos or back to bundled sources.
- **Exploit / Risk Scenario:** A malformed, tampered, or oversized URI stored in config could trigger unintended scheme access (e.g., `file://`), decoding of non-raster MIME types, memory exhaustion (decompression bomb / OOM crash in both Studio and `DotMatrixWallpaperService`), or prolonged access to previously picked device photos.
- **Remediation Applied:** Enforced `content://` scheme syntax validation (length `<= 2048`, no control chars), strict raster MIME allowlist (`jpeg`, `jpg`, `png`, `webp`, `gif`, `heic`, `heif`, `bmp`, `avif`), 25 MB file/stream cap via single bounded byte read, `16,384 px` max dimension & `100M` max pixel check, bounded `calculateInSampleSize`, explicit `OutOfMemoryError`/exception guards, pre-permission validation in `DotMatrixViewModel`, and conditional `releasePersistableUriPermission()` when a URI is no longer referenced in Room.
- **Verification:** Covered by `SecurityHardeningTest.atmosphereProcessor_rejectsNonContentSchemesAndBadMimeTypes` and `atmosphereProcessor_rejectsExtremeOrZeroDimensions`.
- **Residual Risk:** Providers that omit or spoof `getType()` are blocked (if `null`) or still parsed safely by `BitmapFactory` bounded byte decoding with strict dimension caps. Real on-device Photo Picker behavior with HEIC/AVIF files should be spot-checked on hardware.

### DM-02 — Unrestricted Auto Backup & Cloud Extraction Rules
- **Severity:** Medium
- **OWASP Mapping:** MASVS-STORAGE-1, MASVS-STORAGE-2, MASVS-PRIVACY-1, Mobile Top 10 M9 (Insecure Data Storage)
- **Affected Files & Lines (pre-fix):**
  - `app/src/main/AndroidManifest.xml` (lines 12–14)
  - `app/src/main/res/xml/backup_rules.xml` (lines 8–13)
  - `app/src/main/res/xml/data_extraction_rules.xml` (lines 6–19)
- **Root Cause:** `android:allowBackup="true"` referenced empty template XML stub files, allowing Android Auto Backup and device-to-device extraction to back up all SharedPreferences (`dotmatrix_active_wallpaper.xml`, `dotmatrix_memory_trail.xml`) and the Room database (`dotmatrix_local.db`), which contain device-local `content://` photo URIs and user touch timestamps.
- **Exploit / Risk Scenario:** Device-local URI references and touch-pattern timestamps could leave the device via cloud backup contrary to the app's local-only design, and restored `content://` URIs would be invalid/dangling on a new device.
- **Remediation Applied:** Set `android:allowBackup="false"` in `AndroidManifest.xml` and populated explicit `<exclude>` rules for `dotmatrix_active_wallpaper.xml`, `dotmatrix_memory_trail.xml`, and `dotmatrix_local.db*` in both `backup_rules.xml` and `data_extraction_rules.xml` (`<cloud-backup>` and `<device-transfer>`).
- **Verification:** Verified in final release merged manifest and `SecurityHardeningTest.manifest_enforcesBindWallpaperBackupOffAndLeastPrivilegePermissions`.
- **Residual Risk:** Users who switch phones will not automatically migrate saved local presets (intentional privacy/local-only trade-off).

### DM-03 — Unbounded JSON Deserialization & Non-Finite Float Propagation
- **Severity:** Medium
- **OWASP Mapping:** MASVS-CODE-4, Mobile Top 10 M4 (Insufficient Input/Output Validation)
- **Affected Files & Lines (pre-fix):**
  - `app/src/main/java/com/example/model/DotModels.kt` (lines 598–637)
  - `app/src/main/java/com/example/model/MemoryTrailModels.kt` (lines 42–118, 238–262)
- **Root Cause:** `DotConfig.fromJson()` and `MemoryPoint.listFromJson()` accepted arbitrarily large JSON strings and arrays. Kotlin's `Float.coerceIn()` does not neutralize `Float.NaN` (returning `NaN`). `optString("atmosphereCustomUri")` converted JSON `null` into the literal string `"null"`, and `atmosphereSourceId`/`paletteId`/`atmosphereCustomUri` were not sanitized.
- **Exploit / Risk Scenario:** Corrupted or oversized persisted JSON could cause excessive memory allocation, `NaN`/`Infinity` rendering corruption, or invalid URI strings (`"null"`, `file://`).
- **Remediation Applied:** Added `safeFiniteFloat()` helpers, JSON length caps (`DotConfig`: 128 KB, `MemoryPoint` list: 64 KB, `MemoryTrailConfig`: 4 KB), retention cap (`4..64` points) on both encode and decode, `sanitizeIdentifier()` for `atmosphereSourceId`/`paletteId`, `sanitizeCustomUri()` allowing only `content://` strings `<= 2048` chars with proper JSON `isNull()` handling, and sanitized `MemoryTrailGenerator.createPoint()`.
- **Verification:** Covered by `SecurityHardeningTest.dotConfigFromJson_neutralizesMalformedValuesOversizedPayloadsAndBadUris` and `memoryPoint_sanitizesNonFiniteValuesAndCapsArrayLength`.
- **Residual Risk:** Low.

### DM-04 — Release Build Hardening Disabled & Unused Dependency BOM
- **Severity:** Medium
- **OWASP Mapping:** MASVS-RESILIENCE-1, MASVS-CODE-2, Mobile Top 10 M7 (Insufficient Binary Protections)
- **Affected Files & Lines (pre-fix):**
  - `app/build.gradle.kts` (lines 46, 87)
  - `app/proguard-rules.pro` (lines 1–22)
- **Root Cause:** The `release` build type had `isMinifyEnabled = false` and lacked R8 keep rules and `isShrinkResources = true`. `implementation(platform(libs.firebase.bom))` remained active even though all Firebase libraries are commented out and unused.
- **Exploit / Risk Scenario:** Larger unshrunk release artifacts retain unused code/resources and expose full symbol names unnecessarily.
- **Remediation Applied:** Enabled `isMinifyEnabled = true` and `isShrinkResources = true` in `release`, added targeted keep rules for `MainActivity`, `DotMatrixWallpaperService`, Room database/entities/DAOs, and model enums (with `-renamesourcefileattribute SourceFile`), and commented out the unused `firebase-bom` dependency without touching `signingConfigs` or `signingConfig` assignments.
- **Verification:** `./gradlew :app:minifyReleaseWithR8` succeeded (exit 0). Release merged manifest confirmed no `android:debuggable="true"` and no debug-only `PreviewActivity`.
- **Residual Risk:** Release APK runtime behavior after R8 shrinking should be smoke-tested on a physical device or emulator before Play Store release (specifically Room queries, live wallpaper launch, and custom photo Atmosphere mode).

### DM-05 — Missing Explicit Receiver Export Flag & Sensor Bounds Checks
- **Severity:** Low
- **OWASP Mapping:** MASVS-PLATFORM-1, MASVS-CODE-4
- **Affected Files & Lines (pre-fix):**
  - `app/src/main/java/com/example/engine/TiltAndBatteryMonitor.kt` (lines 56–60, 96–102)
- **Root Cause:** `BatteryMonitor.start()` called `context.registerReceiver()` without an explicit export flag (`ContextCompat.RECEIVER_NOT_EXPORTED`). `TiltMonitor.onSensorChanged()` accessed `event.values[0]`/`[1]` without checking `event.values.size >= 2` or `isFinite()`.
- **Exploit / Risk Scenario:** On API 33+, explicit receiver export flags clarify intent and prevent unintended cross-app broadcasts; malformed sensor events could cause `ArrayIndexOutOfBoundsException` or `NaN` tilt propagation.
- **Remediation Applied:** Switched to `ContextCompat.registerReceiver(..., ContextCompat.RECEIVER_NOT_EXPORTED)` and added `event.values.size >= 2` and `isFinite()` guards.
- **Verification:** Verified compilation, lint, and unit tests.
- **Residual Risk:** Confirm sticky `ACTION_BATTERY_CHANGED` updates still arrive reliably on target API 33–37 physical devices with `RECEIVER_NOT_EXPORTED` (Android system protected sticky broadcasts continue to work).

### DM-06 — Unsynchronized Store Operations, Optional Cap Bypass & Unthrottled Touch I/O
- **Severity:** Low
- **OWASP Mapping:** MASVS-CODE-4, MASVS-STORAGE-1
- **Affected Files & Lines (pre-fix):**
  - `app/src/main/java/com/example/data/MemoryTrailStore.kt` (lines 20–72)
  - `app/src/main/java/com/example/wallpaper/DotMatrixWallpaperService.kt` (lines 118–160)
- **Root Cause:** `MemoryTrailStore` read-modify-write operations were unsynchronized, and `savePoints(points, maxPatterns = null)` skipped the 64-point cap. `DotMatrixWallpaperService.onTouchEvent()` did not validate `event.x.isFinite()`/`event.y.isFinite()` or throttle rapid taps writing to SharedPreferences.
- **Exploit / Risk Scenario:** Concurrent callbacks could drop updates or persist unbounded point arrays; rapid multi-touch bursts could trigger excessive disk writes.
- **Remediation Applied:** Added `synchronized(lock)` around all `MemoryTrailStore` operations, enforced unconditional `4..64` clamping on `savePoints()`, validated `event.x`/`event.y` finiteness, and throttled Memory Trail writes in `DotMatrixWallpaperService` (`MIN_MEMORY_TAP_INTERVAL_MS = 80L`).
- **Verification:** Covered by `SecurityHardeningTest.memoryTrailStore_enforcesRetentionCapEvenWithoutExplicitMax`.
- **Residual Risk:** Low.

### DM-07 — MediaStore Orphan Cleanup, Label/Name Sanitization & Generic Failure Messages
- **Severity:** Low
- **OWASP Mapping:** MASVS-CODE-4, MASVS-STORAGE-1, MASVS-CODE-3
- **Affected Files & Lines (pre-fix):**
  - `app/src/main/java/com/example/engine/WallpaperExporter.kt` (lines 80–121)
  - `app/src/main/java/com/example/data/DotRepository.kt` (lines 44–75)
  - `app/src/main/java/com/example/ui/state/DotMatrixViewModel.kt` (lines 437–452)
- **Root Cause:** `WallpaperExporter.savePngToGallery()` did not delete pending `MediaStore` rows if `openOutputStream()` returned `null` or `compress()` failed, did not cap sanitized filename length, and surfaced raw `error.localizedMessage` to the UI. `DotRepository.savePreset()` and `duplicatePreset()` did not strip control characters or cap length (repeated `" Copy"` could grow unbounded).
- **Exploit / Risk Scenario:** Failed PNG exports could leave broken pending gallery entries; raw exception strings could leak internal paths/class info; control characters or excessively long names could degrade Vault UI rendering.
- **Remediation Applied:** Added `sanitizeExportLabel()` (lowercase alphanumeric + `_`, max 40 chars), deleted orphaned pending `MediaStore` rows in `finally` when `!committed`, replaced raw exception text with safe generic messages, added `DotRepository.sanitizePresetName()` (strip control chars, collapse whitespace, max 48 chars), and normalized configs before Room insertion.
- **Verification:** Covered by `SecurityHardeningTest.wallpaperExporter_sanitizesTraversalAndLongFilenames` and `repository_sanitizesPresetNamesAndChecksUriReferences`.
- **Residual Risk:** Low.

### DM-08 — Dependency Updates Flagged by Lint (Informational)
- **Severity:** Info
- **OWASP Mapping:** MASVS-CODE-2
- **Affected Files:** `gradle/libs.versions.toml`
- **Detail:** Android Lint reported update hints (`23 GradleDependency`, `9 NewerVersionAvailable`, `2 AndroidGradlePluginVersion`). Versions were intentionally **not** changed to preserve the project's verified compatible dependency group.
- **Recommendation:** Schedule periodic reviewed upgrades and run Dependabot/Renovate plus SCA scanning (`trivy` or OSV-Scanner) in CI prior to public releases.

---

## Verified Positive Security Controls (Preserved)
- **Minimal Permissions:** Release manifest requests only `android.permission.SET_WALLPAPER` (plus AndroidX signature-level `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`). Zero `INTERNET`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `MANAGE_EXTERNAL_STORAGE`, `CAMERA`, `RECORD_AUDIO`, or location permissions.
- **Zero-Permission Photo Picker:** `StudioScreen.kt` uses `ActivityResultContracts.PickVisualMedia(ImageOnly)`.
- **Live Wallpaper Protection:** `DotMatrixWallpaperService` is exported with `android:permission="android.permission.BIND_WALLPAPER"`.
- **SQL Injection Safe:** All Room DAO queries in `DotPresetDao.kt` use parameterized Room annotations (`:configJson`, `:favorite`, `:id`).
- **EXIF/GPS Privacy:** `AtmosphereProcessor` retains only downscaled RGB pixel `IntArray` values; source photo metadata is never stored or re-exported in generated PNGs.
- **Clean Codebase:** Zero `WebView`, zero `DexClassLoader` / dynamic code loading, zero `Runtime.exec` / `ProcessBuilder`, zero `Log.` / `println` calls, zero `MODE_WORLD_*`, zero `PendingIntent`, zero hardcoded API keys or secrets, and zero `MD5`/`SHA-1` usage.
- **Safe Wallpaper Picker Intent:** `WallpaperExporter.launchLiveWallpaperPicker()` uses an explicit `ComponentName` for `DotMatrixWallpaperService`.
- **Minor Manifest Cleanup:** Removed redundant `android:label` from `MainActivity` (resolving the Lint `RedundantLabel` warning).

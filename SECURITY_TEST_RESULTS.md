# DotMatrix — Security Test & Verification Results

## 1. Automated Tests Executed
Command: `./gradlew :app:testDebugUnitTest`  
Result: **BUILD SUCCESSFUL** (exit code `0`)

| Test Suite | Tests | Passed | Failed | Errors | Skipped | Time |
|------------|-------|--------|--------|--------|---------|------|
| `com.example.ExampleUnitTest` | 1 | 1 | 0 | 0 | 0 | 0.002s |
| `com.example.ExampleRobolectricTest` | 1 | 1 | 0 | 0 | 0 | 14.177s |
| `com.example.MemoryTrailTest` | 5 | 5 | 0 | 0 | 0 | 2.496s |
| `com.example.YearCalendarTest` | 3 | 3 | 0 | 0 | 0 | 0.268s |
| `com.example.SecurityHardeningTest` | 8 | 8 | 0 | 0 | 0 | 1.210s |
| **Total** | **18** | **18** | **0** | **0** | **0** | — |

### New Security Regression Tests (`SecurityHardeningTest.kt`)
1. `atmosphereProcessor_rejectsNonContentSchemesAndBadMimeTypes` — PASS
2. `atmosphereProcessor_rejectsExtremeOrZeroDimensions` — PASS
3. `dotConfigFromJson_neutralizesMalformedValuesOversizedPayloadsAndBadUris` — PASS
4. `memoryPoint_sanitizesNonFiniteValuesAndCapsArrayLength` — PASS
5. `memoryTrailStore_enforcesRetentionCapEvenWithoutExplicitMax` — PASS
6. `repository_sanitizesPresetNamesAndChecksUriReferences` — PASS
7. `wallpaperExporter_sanitizesTraversalAndLongFilenames` — PASS
8. `manifest_enforcesBindWallpaperBackupOffAndLeastPrivilegePermissions` — PASS

---

## 2. Static Analysis — Android Lint
Command: `./gradlew :app:lintDebug --quiet`  
Result: **0 errors, 78 warnings** (exit code `0`)  
Report: `app/build/reports/lint-results-debug.txt`

Primary warning categories (none indicate confirmed security vulnerabilities):
- `UnusedResources`: 23
- `GradleDependency`: 23 (deferred to preserve verified version group)
- `UseKtx`: 9
- `NewerVersionAvailable`: 9
- `IconLauncherShape`: 6
- `IconLocation`: 4
- `AndroidGradlePluginVersion`: 2
- `StaticFieldLeak`: 1 (stores `application.applicationContext`, not an `Activity`)

Resolved during audit: `RedundantLabel` on `MainActivity`.

---

## 3. Build, R8 Shrinking & Final Release Manifest Inspection
- **`./gradlew :app:minifyReleaseWithR8 --quiet`** — **Exit code 0** (R8 shrinking/obfuscation succeeded with `app/proguard-rules.pro`).
- **`compile_applet`** — **Build succeeded**.
- **Release Merged Manifest** (`app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml`):
  - `android:allowBackup="false"` confirmed
  - `android:debuggable` absent (not debuggable)
  - `android:extractNativeLibs="false"` confirmed
  - Permissions: `android.permission.SET_WALLPAPER` and signature-level `com.aistudio.dotmatrix.kvnqxp.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` only (no `INTERNET`, no broad storage/media permissions, no dangerous runtime permissions)
  - `com.example.MainActivity`: `exported="true"` (`MAIN`/`LAUNCHER`)
  - `com.example.wallpaper.DotMatrixWallpaperService`: `exported="true"`, `android:permission="android.permission.BIND_WALLPAPER"`
  - `androidx.startup.InitializationProvider`: `exported="false"`
  - `androidx.room.MultiInstanceInvalidationService`: `exported="false"`
  - `androidx.profileinstaller.ProfileInstallReceiver`: `exported="true"`, `android:permission="android.permission.DUMP"`
  - Debug-only components (`PreviewActivity`, `androidx.activity.ComponentActivity`) confirmed absent from release manifest

---

## 4. Source Code Pattern Audit (`grep`)
Scanned `app/src/main/`:
- `WebView` / `addJavascriptInterface`: None found
- `DexClassLoader` / `PathClassLoader` / `System.loadLibrary`: None found
- `Runtime.getRuntime()` / `ProcessBuilder`: None found
- `Log.` / `println`: None found
- `PendingIntent`: None found
- `MODE_WORLD_READABLE` / `MODE_WORLD_WRITEABLE`: None found
- `FileProvider`: None found
- Hardcoded API keys / tokens / credentials: None found
- Weak cryptographic hashes (`MD5`, `SHA-1`): None found
- `BroadcastReceiver`: 1 (`TiltAndBatteryMonitor.kt`, registered with `ContextCompat.RECEIVER_NOT_EXPORTED` for sticky `ACTION_BATTERY_CHANGED`)

---

## 5. Checks Not Executed / Tooling Unavailable in This Environment
The following checks could **not** be performed in this cloud build container and should be run locally or in CI before public distribution:

- **Dynamic / On-Device Testing (`adb`, emulator, instrumented tests):** Forbidden in this container (no attached emulator). Verify live wallpaper rendering, `RECEIVER_NOT_EXPORTED` battery updates, Photo Picker HEIC/AVIF decoding, `MediaStore` PNG export on API 24–37, and R8-shrunk release APK smoke test on real hardware.
- **Signed Release APK/AAB Build (`assembleRelease` / `bundleRelease`):** Not signed/assembled because upload keystore environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) are not present in this environment.
- **External Security Scanners Unavailable on PATH:** `gitleaks`, `semgrep`, `jadx`, `apktool`, `mobsf`, `trivy` were not installed.

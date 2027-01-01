# DotMatrix — Android Security Audit Checklist

Status legend: **PASS** (verified by code review, manifest inspection, and/or automated test) | **FAIL** (unremediated confirmed issue) | **PARTIAL** (mitigated or verified statically only; requires on-device/external check) | **N/A** (feature not present in DotMatrix).

| # | Audit Category | Status | Notes |
|---|----------------|--------|-------|
| 1 | Application Architecture & Attack Surface | **PASS** | Local-only MVVM app; minimal components; zero background daemons beyond system-bound `WallpaperService`. |
| 2 | Permissions & Least Privilege | **PASS** | Release manifest requests only `SET_WALLPAPER` + signature-level dynamic receiver permission; zero dangerous permissions; zero broad storage permissions. |
| 3 | Live Wallpaper Service Security (`BIND_WALLPAPER`) | **PASS** | `DotMatrixWallpaperService` exported with `android:permission="android.permission.BIND_WALLPAPER"`; touch coords checked for finiteness; Memory Trail writes throttled (80 ms). |
| 4 | Exported Components & IPC Security | **PASS** | Only `MainActivity` (launcher), `DotMatrixWallpaperService` (`BIND_WALLPAPER`), and AndroidX `ProfileInstallReceiver` (`DUMP`) are exported; `InitializationProvider` and Room invalidation service are `exported="false"`; battery receiver uses `RECEIVER_NOT_EXPORTED`. |
| 5 | Photo Picker, Content URI & Image Processing Safety | **PARTIAL** | Uses zero-permission `PickVisualMedia(ImageOnly)`; `content://` scheme, raster MIME allowlist, 25 MB byte cap, dimension/pixel limits, OOM safety, and stale URI release implemented and unit-tested. Needs real-device spot-check across photo providers/formats (HEIC/AVIF). |
| 6 | Local Data Storage, Backup & Privacy | **PASS** | Private `MODE_PRIVATE` prefs and Room DB; `android:allowBackup="false"`; explicit `backup_rules.xml` & `data_extraction_rules.xml` exclude app prefs and DB; zero EXIF/GPS retention in rendered pixels. |
| 7 | Serialization, Input Validation & Injection Defense | **PASS** | Parameterized Room SQL queries; JSON length limits, array caps (`4..64`), `safeFiniteFloat()` against `NaN`/`Infinity`, identifier/URI sanitization, preset name sanitization, and export filename truncation/sanitization. |
| 8 | MediaStore Export & File Handling | **PASS** | Scoped `MediaStore` (`IS_PENDING`) with sanitized `<= 40`-char filenames; orphaned pending rows deleted on write failure; safe generic error messages. |
| 9 | Sensors & Hardware Access | **PASS** | Uses `DisplayManager` rotation; validates `SensorEvent.values.size >= 2` and finiteness; stops sensors/receivers when hidden or destroyed. |
| 10 | Network Security & Third-Party SDKs | **N/A** | App has zero `INTERNET` permission and makes no network requests; unused `firebase-bom` commented out. |
| 11 | Secrets, Logging & Error Handling | **PASS** | Zero hardcoded API keys/secrets; zero `Log.` / `println` calls; raw exception messages removed from export failure UI messages. |
| 12 | WebView, Dynamic Code Loading & Cryptography | **N/A** | No `WebView`, no `DexClassLoader` / native dynamic loading, and no custom cryptography or weak hashes (`MD5`/`SHA-1`). |
| 13 | Release Build Hardening & Dependency Hygiene | **PARTIAL** | `isMinifyEnabled = true`, `isShrinkResources = true`, ProGuard rules added, `:app:minifyReleaseWithR8` passed, release manifest not debuggable. Full signed release smoke test & version-catalog updates (`DM-08`) / external SCA scan remain recommended before store publishing. |
| 14 | Dynamic Testing & External Penetration Tooling | **PARTIAL** | 18/18 unit & Robolectric tests pass (including 8 security regression tests). On-device dynamic testing (`adb`/emulator) and external scanners (`gitleaks`, `semgrep`, `jadx`, `apktool`, `mobsf`, `trivy`) are unavailable in this environment. |

# DotMatrix — Obsidian Frost Design System

**Design Language:** Obsidian Frost — Smoked Glass + Swiss International Typography + Industrial Instrument Precision.  
**Single Source of Truth:** `app/src/main/java/com/example/ui/theme/` (`Tokens.kt`, `Color.kt`, `Type.kt`, `Theme.kt`) and `app/src/main/java/com/example/ui/components/DotButtons.kt`.

---

## 1. Typography System

All fonts are bundled locally in `app/src/main/res/font/` (zero runtime network downloads):
- **Display & Headings:** `Space Grotesk` (`R.font.space_grotesk`)
- **Interface, Controls & Body:** `Manrope` (`R.font.manrope`)
- **Technical Readouts, HEX & Metrics:** `IBM Plex Mono` (`R.font.ibm_plex_mono`, `fontFeatureSettings = "tnum"` for tabular numerals)

| Role (`DotTextRoles`) | Family | Size | Weight | Line Height | Usage |
|---|---|---:|---:|---:|---|
| `Display` | Space Grotesk | 32sp | 600 | 38sp | Hero / overlay clock displays |
| `Heading1` | Space Grotesk | 26sp | 600 | 32sp | Gallery & Vault screen titles |
| `Heading2` | Space Grotesk | 22sp | 600 | 28sp | Bottom sheet titles & empty states |
| `Heading3` | Space Grotesk | 18sp | 600 | 24sp | Dialog headings |
| `Title` | Manrope | 16sp | 600 | 22sp | Editorial section titles, artwork names |
| `BodyLarge` | Manrope | 16sp | 400 | 24sp | Text fields & primary prose |
| `BodyMedium` | Manrope | 14sp | 400 | 20sp | Descriptions, slider labels, toggles |
| `Supporting` | Manrope | 13sp | 500 | 18sp | Subtitles, helper lines |
| `Label` | Manrope | 12sp | 600 | 16sp | Nav labels, chips, swatch names |
| `Button` | Manrope | 14sp | 600 | 20sp | All button labels |
| `TechnicalData` | IBM Plex Mono | 12sp | 500 | 18sp | HEX codes, slider values, badges, day counter |
| `MainMetrics` | IBM Plex Mono | 22sp | 500 | 28sp | AMOLED off-% & contrast telemetry figures |

Rules enforced: `sp` units throughout, sentence case for most labels, minimum 12sp body floor, zero uppercase monospace terminal overuse, zero fixed-height text containers.

---

## 2. Spacing & Geometry Tokens

Base grid: **4dp baseline / 8dp primary rhythm** (`DotSpacing`).

| Token | Value | Token | Value |
|---|---:|---|---:|
| `Space1` | 4dp | `Space6` | 24dp |
| `Space2` | 8dp | `Space7` | 32dp |
| `Space3` | 12dp | `Space8` | 40dp |
| `Space4` | 16dp | `Space9` | 48dp |
| `Space5` | 20dp | `Space10` | 64dp |

Margins: Compact phone `20dp` (`ScreenMarginCompact`), expanded tablet `24dp` (`ScreenMarginExpanded`), section spacing `24dp`.

Border radii (`DotRadius`): `XS = 8dp`, `SM = 12dp`, `MD = 16dp`, `LG = 20dp`, `XL = 24dp`. Full-pill (`100dp`) rounding has been eliminated from buttons, chips, palette swatches, and badges.

Component sizes (`DotSize`): Toolbar `56dp`, Floating Nav Bar `68dp` (+ gesture inset), Primary Button `52dp`, Secondary Button `48dp`, Text Field `54dp`, Minimum Touch Target `48×48dp`, Icons `20dp` (compact) / `24dp` (standard).

---

## 3. Obsidian Frost Material System

Implemented via `GlassTier` and `Modifier.obsidianGlass(...)` in `Tokens.kt`:

| Tier | Fill Opacity (Dark) | Hairline Border | Specular Top Highlight | Usage |
|---|---:|---|---|---|
| `GlassTier.THIN` | 68% (`#0E131B`) | 1dp white @ 12% | Top vertical gradient @ 18% | Floating bottom nav, side rail, unselected style tiles |
| `GlassTier.REGULAR` | 78% (`#121822`) | 1dp white @ 14% | Top vertical gradient @ 14% | Secondary buttons, selected style tiles, sheet action group |
| `GlassTier.THICK` | 92% (`#111720`) | 1dp white @ 16% | Top vertical gradient @ 11% | Bottom sheets, confirmation & save dialogs |

**True backdrop blur separation:** Foreground glass content is **never** blurred. Instead, `AmbientFrostBackdrop` in `DotMatrixApp.kt` applies native Android API 31+ `RenderEffect.createBlurEffect(120f, 120f, CLAMP)` exclusively to the subtle radial palette glow behind the frosted navigation and sheets, with clean translucent fallbacks on API 24–30.

---

## 4. Palette-Adaptive Theme Chrome

`resolveChromePalette(config)` in `Color.kt` dynamically adapts the entire application chrome to the active wallpaper palette while preserving WCAG-checked contrast (`>= 3.2:1` dark / `>= 3.5:1` light accent check):

1. **Cyberpunk / Industrial:** Smoked obsidian background (`#080B10`), charcoal surface (`#111720`), elevated (`#171F2A`), foreground (`#F3F5F7`), secondary (`#AAB4C0`), hairline dividers (`#FFFFFF14`).
2. **Retro E-Ink / Paper:** Warm matte parchment (`#F3EEE5` / `#ECE5D8`), crisp ink foreground (`#1B2026`), muted ink secondary (`#565E66`), subtle matte overlays (never forces dark glass onto paper themes).
3. **Pastel Material You:** Soft neutral surfaces tinted from the active canvas (`#CDD8C8`, `#D8D1E3`, `#E2B8A4`), controlled frost, strong dark ink (`#181C22`).

System status and navigation bar icon contrast (`isAppearanceLightStatusBars` / `isAppearanceLightNavigationBars`) updates automatically with chrome polarity.

---

## 5. Unified Button & Control Hierarchy (`DotButtons.kt`)

| Component | Visual Style | Geometry | Feedback |
|---|---|---|---|
| `DotPrimaryButton` | Solid active-theme accent | 52dp height, 14dp radius | 120ms ease-out scale + haptic tick |
| `DotSecondaryButton` | `GlassRegular` tonal surface + hairline | 48dp height, 14dp radius | 120ms ease-out scale + ripple |
| `DotDestructiveButton` | Restrained error-tinted hairline | 48dp height, 14dp radius | 120ms ease-out scale + ripple |
| `DotTertiaryButton` | Minimal text action | 48dp touch area | Material ripple |
| `DotIconButton` | Minimal Material Rounded icon (frosted circular backing only over artwork) | 48×48dp touch target | 120ms scale + unbounded ripple |
| `DotFilterChip` | Crisp geometric tab chip | 36dp visual height, 48dp touch area, 10dp radius | 160ms color transition |

---

## 6. Motion Tokens (`DotMotion`)

All animations use bounce-free ease-out (`CubicBezierEasing(0.22, 1.0, 0.36, 1.0)`) and standard (`CubicBezierEasing(0.2, 0.0, 0.0, 1.0)`) curves:
- Button press: `120ms`
- Toggle / state transition: `160ms`
- Expandable panel: `220ms`
- Bottom sheet / screen crossfade: `260ms`

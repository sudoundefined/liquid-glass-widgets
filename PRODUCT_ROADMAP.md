# Glasora (formerly Liquid Glass) — Product Management Roadmap (Updated 2026-12-24)

**Brand Identity:** **Glasora** (`Glasora: Glass Widgets`) · *"Your screen, in a new light."* (see [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md) — **trademark & Play Store name availability verification required before release**)  
**Canonical Production App:** `LiquidGlassWidgets/` (Kotlin/Compose, `com.liquidglass.widgets`, API 36, **`34` widgets — 100% parity**)  
**Transitional Sideload Reference:** `LiquidGlassApk/` (pure Java, `34` widgets, preserved intact)  
**Baseline:** [LIQUID_GLASS_PRODUCT_ROADMAP.md](file:///home/antigravity/upload/dcff5121-faf8-49e7-b5e3-b713e472977e/LIQUID_GLASS_PRODUCT_ROADMAP.md)

| ID | Priority | Work Item | Current Status | Notes / Next Action |
| :--- | :---: | :--- | :--- | :--- |
| `LG-001` | P0 | Reproducible Kotlin build | **PASS (Online CI)** | Verified green on GitHub Actions (`p2/feature-parity` `#51764076762`, `BUILD SUCCESSFUL in 2m 58s`, GCS mirror + Robolectric cache). |
| `LG-002` | P0 | Update Play target (`>= 36`) | **PASS (Kotlin CI)** | `compileSdk = 36`, `targetSdk = 36` verified in CI (`aapt2 dump badging`). Java sideload remains API 35. |
| `LG-003` | P0 | Inventory & migration contract | **Complete (CI Verified)** | `registry/widget-parity-manifest.json` maps all 34 Java widgets → **`34/34` implemented in Kotlin** (`22` v1.0 + `7` P1 + `5` P2). Dynamic `WidgetRegistry.count` everywhere. |
| `LG-004` | P0 | Guard unfinished destinations | **Complete (CI Verified)** | Dead-end shortcuts fixed, `Apply to all widgets` clarified, `proPreview` gated to `BuildConfig.SHOW_DEV_TOOLS`, Bedside Mode live (`LG-013`). |
| `LG-005` | P0 | Widget reliability & fallback | **Code Complete · Device QA Pending** | System widget radii, XML optical fallbacks, `TIME_SET`/`NEXT_ALARM_CLOCK_CHANGED`, `PendingIntent` fixes, and `widget_world_clock.xml` `RemoteViewLayout` fix applied. |
| `LG-006` | P0 | Refresh, data & error handling | **Complete (CI Verified)** | Removed fabricated defaults/charts/mock events across Kotlin & Java; added TTL/retry/backoff/debounce and honest permission fallbacks. |
| `LG-007` | P0 | Release security & privacy | **Complete (CI Verified)** | Health Connect `READ_STEPS` removed; `backup_rules.xml`, `data_extraction_rules.xml`, `network_security_config.xml` added; `BLUETOOTH_CONNECT` check added; env-var release signing wired. |
| `LG-008` | P0 | Store-readiness | **Pending** | Needs production upload keystore (`RELEASE_STORE_*` secrets + `v1.0.0` tag for signed `.aab`), trademark check for *Glasora*, privacy policy URL, Data Safety form, screenshots, and 12-tester × 14-day closed testing. |
| `LG-009` | P1 | First-widget 3-step onboarding | **Complete (CI Verified)** | Primary 3-step flow + optional 7-step tour; cold-start DataStore race fixed in PR #2 (`1f18ab7`). |
| `LG-010` | P1 | Widget detail screen | **Complete · CI PASSING** | `WidgetDetailScreen.kt` with live size/material/backdrop preview, transparency chips, favorite toggle, and pin/configure actions. |
| `LG-011` | P1 | Port Smart Stack | **Complete · CI PASSING** | `SmartStackWidget.kt` + `SmartStackScreen.kt` (`Glasora Stack`). |
| `LG-012` | P1 | Port Home Composer | **Complete · CI PASSING** | `ComposerScreen.kt` (`Glasora Compose` simulated 4-col planner, honest launcher disclaimer). |
| `LG-013` | P1 | Port Bedside Mode | **Complete · CI PASSING** | `StandByActivity.kt` + `StandByTileService.kt` (`Glasora Bedside`). |
| `LG-014` | P1 | Port high-value missing widgets | **Complete · CI PASSING** | Ported `TasksWidget`, `NotesWidget`, `PomodoroWidget`, `ShortcutsDockWidget`, `MediaPlayerWidget`, and `AgendaWidget`. |
| `LG-015` | P1 | Complete backup/restore | **Complete (CI Verified)** | Versioned JSON export + SAF file import + schema validation + Merge/Replace preview dialog. |
| `LG-016` | P1 | Widget-instance lifecycle | **Complete · CI PASSING** | `InstalledWidgetsSheet.kt` + `WidgetConfigActivity.kt`. |
| `LG-017` | P2 | Remaining 5 Java-only widgets | **Complete · CI PASSING** | Ported `ExpenseRingWidget` (dynamic ISO currency via `CurrencyFormatter`), `NetworkSpeedWidget` (real `ConnectivityManager` + `TrafficStats` delta), `BreathingWidget` (4-7-8 calm cue + cycles), `RainRadarWidget` (real Open-Meteo hourly precip), and `CityCompareWidget` (real dual-city Open-Meteo, configurable 2nd city in Settings). CI `#51764076762`. |
| `LG-018` | P2 | Port QR preset sharing | **Complete · CI PASSING** | Pure-Kotlin ISO/IEC 18004 `QrCodeGenerator.kt` (Versions 1..20, ECC-L, Reed-Solomon, 858-byte limit) embedded in Share Preset modal (`PresetDialogs.kt`). |
| `LG-019` | P2 | Theme bundles & presets | **Existing (Both Repos)** | Ready for on-device QA. |
| `LG-020` | P2 | Glass compare, redo/history | **Complete · CI PASSING** | Persisted `REDO_GLASS_SNAPSHOT` flow + Studio **Redo (`↷`)** button + **Compare / Showing Before** toggle chip in `GlassStudioScreen.kt`. *(Per-widget type scale deferred to P3.)* |
| `LG-021` | P2 | Local diagnostics & redacted report | **Complete · CI PASSING** | **Diagnostics & Report** accordion + copyable dialog in `SettingsScreen.kt` (version, SDK, widget counts, pinned instances, permission booleans, weather cache age/error — zero PII/GPS/tokens). |
| `LG-022` | P3 | Custom Widget Builder | **Missing** | Deferred. |
| `LG-023` | P3 | Monetization (`Glasora Pro`) | **Missing** | Deferred. |

## Design System Milestone
- **Prismatic UI Kit v1.0.0 Integrated & Fonts Bound (CI Verified):** Canonical tokens (`PrismaticTokens.kt`, `M3Theme.java`, `colors.xml`, `themes.xml`, `bg_glass_*.xml` system radii) with SIL OFL 1.1 **Manrope** (`manrope_variable.ttf`) and **Roboto Flex** (`roboto_flex_variable.ttf`) committed, license-bundled (`assets/licenses/*_OFL.txt`), and bound in `PrismaticFonts` via `FontVariation.Settings`.
- **Glasora Rebrand & Cold-Start Onboarding Fix (2026-12-24):** Rebranded user-facing strings, launcher icons (`512×512`, adaptive foreground/background/monochrome, legacy `mdpi`–`xxxhdpi`), native splash screen, UI kit copy, and docs to **Glasora** (`Glasora: Glass Widgets`); fixed DataStore cold-start onboarding race in `MainActivity.kt` + `GlassPreferencesRepository.kt`. Internal package ID (`com.liquidglass.widgets`), signing keystore, provider classes, and storage schemas preserved. **Trademark & Play Store name availability verification required before public release.**

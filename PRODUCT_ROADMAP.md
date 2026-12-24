# Glasora (formerly Liquid Glass) — Product Management Roadmap (Updated 2026-12-24)

**Brand Identity:** **Glasora** (`Glasora: Glass Widgets`) · *"Your screen, in a new light."* (see [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md) — **trademark & Play Store name availability verification required before release**)  
**Canonical Production App:** `LiquidGlassWidgets/` (Kotlin/Compose, `com.liquidglass.widgets`, API 36, `29` widgets)  
**Transitional Sideload Reference:** `LiquidGlassApk/` (pure Java, `34` widgets, preserved intact)  
**Baseline:** [LIQUID_GLASS_PRODUCT_ROADMAP.md](file:///home/antigravity/upload/dcff5121-faf8-49e7-b5e3-b713e472977e/LIQUID_GLASS_PRODUCT_ROADMAP.md)

| ID | Priority | Work Item | Current Status | Notes / Next Action |
| :--- | :---: | :--- | :--- | :--- |
| `LG-001` | P0 | Reproducible Kotlin build | **PASS (Online CI)** | Verified green on GitHub Actions (`p1/feature-parity` `#51531290662`, `BUILD SUCCESSFUL in 2m 54s`). Optional: commit `gradlew`/`gradle-wrapper.jar`. |
| `LG-002` | P0 | Update Play target (`>= 36`) | **PASS (Kotlin CI)** | `compileSdk = 36`, `targetSdk = 36` verified in CI (`aapt2 dump badging`). Java sideload remains API 35. |
| `LG-003` | P0 | Inventory & migration contract | **Complete (CI Verified)** | `registry/widget-parity-manifest.json` maps all 34 Java widgets → **29 implemented in Kotlin** (`22` v1.0 + `7` P1), `5` deferred to P2. Dynamic `WidgetRegistry.count` everywhere. |
| `LG-004` | P0 | Guard unfinished destinations | **Complete (CI Verified)** | Dead-end shortcuts fixed, `Apply to all widgets` clarified, `proPreview` gated to `BuildConfig.SHOW_DEV_TOOLS`, Bedside Mode now live (`LG-013`). |
| `LG-005` | P0 | Widget reliability & fallback | **Code Complete · Device QA Pending** | System widget radii, XML optical fallbacks, `TIME_SET`/`NEXT_ALARM_CLOCK_CHANGED`, `PendingIntent` fixes, and `widget_world_clock.xml` `RemoteViewLayout` fix applied. |
| `LG-006` | P0 | Refresh, data & error handling | **Complete (CI Verified)** | Removed fabricated defaults/charts/mock events across Kotlin & Java; added TTL/retry/backoff/debounce and honest permission fallbacks. |
| `LG-007` | P0 | Release security & privacy | **Complete (CI Verified)** | Health Connect `READ_STEPS` removed; `backup_rules.xml`, `data_extraction_rules.xml`, `network_security_config.xml` added; `BLUETOOTH_CONNECT` check added; env-var release signing wired. |
| `LG-008` | P0 | Store-readiness | **Pending** | Needs production upload keystore (`RELEASE_STORE_*` secrets + `v1.0.0` tag for signed `.aab`), privacy policy URL, Data Safety form, screenshots, and 12-tester × 14-day closed testing. |
| `LG-009` | P1 | First-widget 3-step onboarding | **Complete (CI Verified)** | Primary 3-step flow + optional 7-step tour wired in `OnboardingScreen.kt`. |
| `LG-010` | P1 | Widget detail screen | **Complete · CI PASSING** | `WidgetDetailScreen.kt` with live size/material/backdrop preview, transparency chips, favorite toggle, and pin/configure actions (`#51531290662`). |
| `LG-011` | P1 | Port Smart Stack | **Complete · CI PASSING** | `SmartStackWidget.kt` + `SmartStackScreen.kt` (6 honest rotating slides, enable/disable, reorder, manual prev/next). |
| `LG-012` | P1 | Port Home Composer | **Complete · CI PASSING** | `ComposerScreen.kt` (simulated 4-col planner, honest launcher disclaimer, backdrop picker, resize/remove, DataStore persistence, guided pin). |
| `LG-013` | P1 | Port Bedside Mode | **Complete · CI PASSING** | `StandByActivity.kt` + `StandByTileService.kt` (landscape `Standard Dim` / `Extra Dim`, OLED pixel shift, honest battery & cached weather, lifecycle-scoped wake flag, wired in Settings). |
| `LG-014` | P1 | Port high-value missing widgets | **Complete · CI PASSING** | Ported `TasksWidget`, `NotesWidget`, `PomodoroWidget` (native `Chronometer`), `ShortcutsDockWidget`, `MediaPlayerWidget` (zero-perm `AudioManager` media keys), and `AgendaWidget` (zero-perm Calendar shortcut). |
| `LG-015` | P1 | Complete backup/restore | **Complete (CI Verified)** | Versioned JSON export + SAF file import + schema validation + Merge/Replace preview dialog. |
| `LG-016` | P1 | Widget-instance lifecycle | **Complete · CI PASSING** | `InstalledWidgetsSheet.kt` + `WidgetConfigActivity.kt` (list active `AppWidgetManager` instances, Edit, Reset to global, Use as global, Refresh all). |
| `LG-017` | P2 | Remaining Java-only widgets | **Deferred (v1.2)** | `ExpenseRing` (parameterize `₹`), `NetworkSpeed`, `Breathing`, `RainRadar`, `CityCompare` (needs real dual-city fetch). |
| `LG-018` | P2 | Port QR preset sharing | **Deferred (v1.2)** | Existing in Java (`QrCodeGenerator.java`). |
| `LG-019` | P2 | Theme bundles & presets | **Existing (Both Repos)** | Verify on device. |
| `LG-020` | P2 | Glass compare, redo/history, type scale | **Partial** | Single-step undo exists; compare slider & per-widget type scale pending. |
| `LG-021` | P2 | Local diagnostics & redacted report | **Missing** | Planned for v1.2. |
| `LG-022` | P3 | Custom Widget Builder | **Missing** | Deferred. |
| `LG-023` | P3 | Monetization | **Missing** | Deferred. |

## Design System Milestone
- **Prismatic UI Kit v1.0.0 Integrated & Fonts Bound (CI Verified):** Canonical tokens (`PrismaticTokens.kt`, `M3Theme.java`, `colors.xml`, `themes.xml`, `bg_glass_*.xml` system radii) with SIL OFL 1.1 **Manrope** (`manrope_variable.ttf`) and **Roboto Flex** (`roboto_flex_variable.ttf`) committed, license-bundled (`assets/licenses/*_OFL.txt`), and bound in `PrismaticFonts` via `FontVariation.Settings`.
- **Glasora Rebrand & Cold-Start Onboarding Fix (2026-12-24):** Rebranded user-facing strings, launcher icons (`512×512`, adaptive foreground/background/monochrome, legacy `mdpi`–`xxxhdpi`), native splash screen, UI kit copy, and docs to **Glasora** (`Glasora: Glass Widgets`); fixed DataStore cold-start onboarding race in `MainActivity.kt` + `GlassPreferencesRepository.kt`. Internal package ID (`com.liquidglass.widgets`), signing keystore, provider classes, and storage schemas preserved. **Trademark & Play Store name availability verification required before public release.**

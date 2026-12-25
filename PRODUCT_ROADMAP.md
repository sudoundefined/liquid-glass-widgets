# Glasora (formerly Liquid Glass) — Product Management Roadmap (Updated 2026-12-24)

**Brand Identity:** **Glasora** (`Glasora: Glass Widgets`) · *"Your screen, in a new light."* (see [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md) — **trademark & Play Store name availability verification required before release**)  
**Canonical Production App:** `LiquidGlassWidgets/` (Kotlin/Compose, `com.liquidglass.widgets`, API 36, **`35` widgets**)  
**Transitional Sideload Reference:** `LiquidGlassApk/` (pure Java, `34` widgets, preserved intact)  
**Baseline:** [LIQUID_GLASS_PRODUCT_ROADMAP.md](file:///home/antigravity/upload/dcff5121-faf8-49e7-b5e3-b713e472977e/LIQUID_GLASS_PRODUCT_ROADMAP.md)

| ID | Priority | Work Item | Current Status | Notes / Next Action |
| :--- | :---: | :--- | :--- | :--- |
| `LG-001` | P0 | Reproducible Kotlin build | **PASS (Online CI)** | Verified green on GitHub Actions (`p3/builder-and-pro` `#51766793267`, `BUILD SUCCESSFUL in 2m 45s`, GCS mirror + Robolectric cache). |
| `LG-002` | P0 | Update Play target (`>= 36`) | **PASS (Kotlin CI)** | `compileSdk = 36`, `targetSdk = 36` verified in CI (`aapt2 dump badging`). Java sideload remains API 35. |
| `LG-003` | P0 | Inventory & migration contract | **Complete (CI Verified)** | `registry/widget-parity-manifest.json` maps all 34 Java widgets → **`34/34` ported + `custom_builder` (`35` total in Kotlin)**. Dynamic `WidgetRegistry.count` everywhere. |
| `LG-004` | P0 | Guard unfinished destinations | **Complete (CI Verified)** | Dead-end shortcuts fixed, `Apply to all widgets` clarified, `proPreview` gated to `BuildConfig.SHOW_DEV_TOOLS`, Bedside Mode live (`LG-013`). |
| `LG-005` | P0 | Widget reliability & fallback | **Code Complete · Device QA Pending** | System widget radii, XML optical fallbacks, `TIME_SET`/`NEXT_ALARM_CLOCK_CHANGED`, `PendingIntent` fixes, and `widget_world_clock.xml` `RemoteViewLayout` fix applied. |
| `LG-006` | P0 | Refresh, data & error handling | **Complete (CI Verified)** | Removed fabricated defaults/charts/mock events across Kotlin & Java; added TTL/retry/backoff/debounce and honest permission fallbacks. |
| `LG-007` | P0 | Release security & privacy | **Complete (CI Verified)** | Health Connect `READ_STEPS` removed; `backup_rules.xml`, `data_extraction_rules.xml`, `network_security_config.xml` added; `BLUETOOTH_CONNECT` check added; env-var release signing wired. |
| `LG-008` | P0 | Store-readiness | **Docs Ready · Manual Steps Pending** | Drafted `play_store/PRIVACY_POLICY.md` and `play_store/PLAY_STORE_LISTING.md` (title, descriptions, Data Safety guide, 512×512 icon ready). Still needs: trademark check, hosted HTTPS privacy URL + support email, screenshots/feature graphic, `RELEASE_STORE_*` upload keystore + `v1.0.0` tag for signed `.aab`, and 12-tester × 14-day closed testing. |
| `LG-009` | P1 | First-widget 3-step onboarding | **Complete (CI Verified)** | Primary 3-step flow + optional 7-step tour; cold-start DataStore race fixed in PR #2 (`1f18ab7`). |
| `LG-010` | P1 | Widget detail screen | **Complete · CI PASSING** | `WidgetDetailScreen.kt` with live size/material/backdrop preview, transparency chips, favorite toggle, and pin/configure actions. |
| `LG-011` | P1 | Port Smart Stack | **Complete · CI PASSING** | `SmartStackWidget.kt` + `SmartStackScreen.kt` (`Glasora Stack`). |
| `LG-012` | P1 | Port Home Composer | **Complete · CI PASSING** | `ComposerScreen.kt` (`Glasora Compose` simulated 4-col planner, honest launcher disclaimer). |
| `LG-013` | P1 | Port Bedside Mode | **Complete · CI PASSING** | `StandByActivity.kt` + `StandByTileService.kt` (`Glasora Bedside`). |
| `LG-014` | P1 | Port high-value missing widgets | **Complete · CI PASSING** | Ported `TasksWidget`, `NotesWidget`, `PomodoroWidget`, `ShortcutsDockWidget`, `MediaPlayerWidget`, and `AgendaWidget`. |
| `LG-015` | P1 | Complete backup/restore | **Complete (CI Verified)** | Versioned JSON export + SAF file import + schema validation + Merge/Replace preview dialog. |
| `LG-016` | P1 | Widget-instance lifecycle | **Complete · CI PASSING** | `InstalledWidgetsSheet.kt` + `WidgetConfigActivity.kt`. |
| `LG-017` | P2 | Remaining 5 Java-only widgets | **Complete · CI PASSING** | Ported `ExpenseRingWidget`, `NetworkSpeedWidget`, `BreathingWidget`, `RainRadarWidget`, and `CityCompareWidget`. CI `#51764076762`. |
| `LG-018` | P2 | Port QR preset sharing | **Complete · CI PASSING** | Pure-Kotlin ISO/IEC 18004 `QrCodeGenerator.kt` embedded in Share Preset modal (`PresetDialogs.kt`). |
| `LG-019` | P2 | Theme bundles & presets | **Existing (Both Repos)** | Ready for on-device QA. |
| `LG-020` | P2/P3 | Glass compare, redo/history & text scale | **Complete · CI PASSING** | Persisted `REDO_GLASS_SNAPSHOT`, Studio **Redo (`↷`)** + **Compare**, and per-widget **Text Scale (`90%/100%/110%`)** via `BaseGlassWidgetProvider.scaledSp()` (`WidgetConfigActivity`, `CustomBuilderWidget`, `TasksWidget`, `NotesWidget`). |
| `LG-021` | P2 | Local diagnostics & redacted report | **Complete · CI PASSING** | **Diagnostics & Report** accordion + copyable dialog in `SettingsScreen.kt` (zero PII/GPS/tokens). |
| `LG-022` | P3 | Custom Widget Builder | **Complete · CI PASSING** | `CustomBuilderWidget.kt` (35th widget) + `CustomBuilderScreen.kt` (6 real/text modes, live optical preview, tap action picker, kicker switch, DataStore template). CI `#51766793267`. |
| `LG-023` | P3 | Monetization (`Glasora Pro`) | **Hub Ready · Play Billing Pending** | `ProEntitlement.kt` (`BillingBridge` contract + planned SKUs `glasora_pro_annual`/`glasora_pro_lifetime`) & `GlasoraProScreen.kt`. Zero fake unlocks or paywalls on core 34 widgets; live SDK wiring waits on Play Console SKUs. |

## Design System Milestone
- **Prismatic UI Kit v1.0.0 Integrated & Fonts Bound (CI Verified):** Canonical tokens (`PrismaticTokens.kt`, `M3Theme.java`, `colors.xml`, `themes.xml`, `bg_glass_*.xml` system radii) with SIL OFL 1.1 **Manrope** (`manrope_variable.ttf`) and **Roboto Flex** (`roboto_flex_variable.ttf`) committed, license-bundled (`assets/licenses/*_OFL.txt`), and bound in `PrismaticFonts` via `FontVariation.Settings`.
- **Glasora Rebrand & Cold-Start Onboarding Fix (2026-12-24):** Rebranded user-facing strings, launcher icons (`512×512`, adaptive foreground/background/monochrome, legacy `mdpi`–`xxxhdpi`), native splash screen, UI kit copy, and docs to **Glasora** (`Glasora: Glass Widgets`); fixed DataStore cold-start onboarding race in `MainActivity.kt` + `GlassPreferencesRepository.kt`. Internal package ID (`com.liquidglass.widgets`), signing keystore, provider classes, and storage schemas preserved. **Trademark & Play Store name availability verification required before public release.**

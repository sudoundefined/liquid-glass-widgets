# Glasora: Glass Widgets (Android) — Project Summary

**Brand:** **Glasora** (*Your screen, in a new light.*) — formerly *Liquid Glass* (see [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md); **pre-release trademark & Play Store name availability check pending**)  
**Version:** `1.0` (`versionCode = 1`)  
**SDK Targets (Kotlin canonical app):** `minSdk = 34` (Android 14) · `targetSdk = 36` (Android 16) · `compileSdk = 36` · **`35` widgets (`34/34` parity + Custom Card)**  
**SDK Targets (Java transitional sideload):** `minSdk = 34` · `targetSdk = 35` · **`34` widgets**  
**Latest Direct Kotlin QA Release (main `1f18ab7`):** [`v1.0.0-glasora-qa1`](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.0.0-glasora-qa1) (`65,817,512` bytes, SHA-256 `fe44cc552933a97d244a85cc0f042e0a59b0788945ecdf32e5062a00cbe3e3c4`)  
**Latest Verified P2 Kotlin CI (PR #3):** [`#51764076762`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51764076762) (`28/28` unit tests pass, `0` lint errors, `65,945,990` B)  
**Latest Verified P3 Kotlin CI (PR #4, stacked):** [`#51766793267`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51766793267) (`32/32` unit tests pass, `0` lint errors, `66,096,343` B, SHA-256 `efc795be2f1c662211f33a8007ac8cc0274900270538fb9b5ff6decb0e716dbf`)  
**Latest Verified Sideload APK (Java):** `/home/antigravity/output/Glasora-v1.0-rebranded.apk` (`548,864` bytes / `536K`, v3-signed, `zipalign` + `apksigner` verified)  
**Java APK SHA-256:** `72233d34ee7c0f2ee7d0b64ed437c966f4191948264c9caf3aecb87f4000eaf7`  
**Output Deliverables:** `/home/antigravity/output/` (`Glasora-v1.0-rebranded.apk`, `glasora_icon_512.png`, `BRAND_GUIDELINES.md`, `FEATURE_PARITY_REPORT.md`, `QA_REPORT.md`, `BUILD_REPORT.md`, `CHANGELOG.md`, `PRODUCT_ROADMAP.md`, `PROJECT_SUMMARY.md`)  
**Parity Registry:** [widget-parity-manifest.json](file:///home/antigravity/LiquidGlassWidgets/registry/widget-parity-manifest.json) (`34` Java widgets ported + `custom_builder` = **`35` Kotlin widgets**)

---

## 1. Two Codebases in This Workspace

| Project | Path | Purpose | Build Status |
| :--- | :--- | :--- | :--- |
| **Kotlin + Jetpack Compose** *(Canonical)* | `/home/antigravity/LiquidGlassWidgets/` | Primary production Android app using Kotlin, Jetpack Compose, Material 3 Expressive, DataStore, WorkManager, hardware step sensor, and native `RemoteViews` (`59` main `.kt` files, `7` unit test files, `22` widgets, `26` widget layouts, `63` XML files). | **Statically verified (`0` errors, `0` warnings)**. Targets **API 36**. Online CI workflow added (`.github/workflows/android-ci.yml`). Requires online CI or Android Studio to download Maven deps and run Gradle compile/tests/lint/AAB. |
| **Java SDK 35** *(Transitional Sideload)* | `/home/antigravity/LiquidGlassApk/` | Zero-dependency pure-Java reference & sideload APK compiled offline (`90` `.java` files, `34` widgets, `35` widget layouts). Preserved untouched with optional `scripts/build_sideload_apk.sh --sideload-suffix`. | **Built, aligned, signed & verified** (`0` warnings, `PLAY_SECURITY_SCAN=CLEAN`). |

> **Why two projects exist:** This VM has Android SDK platforms `34/35/36` and build-tools `33.0.2/34.0.0/35.0.0`, but no `kotlinc`, `gradlew`/`gradle-wrapper.jar`, `android` CLI, or cached Maven artifacts. `LiquidGlassApk/` enables real signed sideload APKs offline, while `LiquidGlassWidgets/` is the canonical Google Play app.

---

## 2. P0 / P1 Milestone Execution Log (Roadmap-Aligned)

| Milestone | Roadmap IDs | Status | Summary & Verified Changes |
| :--- | :--- | :--- | :--- |
| **P0-1: Build & SDK 36** | `LG-001`, `LG-002` | **Code complete · Online CI PASSING** | Bumped `compileSdk`/`targetSdk` `35 → 36` in `app/build.gradle.kts`; added env-var `signingConfigs` (`RELEASE_STORE_FILE`, unsigned when absent — never debug key); added `BuildConfig.SHOW_DEV_TOOLS` (`false` release / `true` debug); removed `androidx.health.connect:connect-client:1.1.0-alpha10`, `READ_STEPS`, `<queries>`, `HealthRationaleActivity.kt`, and `ViewPermissionUsageActivity`; added `.github/workflows/android-ci.yml` — **verified green in GitHub Actions run `#51520708789` (commit `d015650`): `testDebugUnitTest` (21/21 pass), `lintDebug` (0 errors, 153 warnings), `assembleDebug` (`64,079,789` bytes)**; added non-destructive `LiquidGlassApk/scripts/build_sideload_apk.sh --sideload-suffix`. |
| **P0-2: Registry & Migration** | `LG-003` | **Complete (static)** | Created `registry/widget-parity-manifest.json` mapping all 34 Java widgets to canonical Kotlin IDs + legacy aliases (`digital_pill_clock → digital_pill`, `flip_date_clock → flip_date`, `five_day_forecast → five_day`), sizes, permissions, data sources, and launch status. Enriched `WidgetRegistry.kt` (`legacyIds`, `supportedSizes`, `permissionNote`, `dataSourceNote`, `count`, `resolveByIdOrAlias`). Replaced all hardcoded `"22"` strings in `HomePreviewScreen.kt`, `MainActivity.kt`, `SettingsScreen.kt`, and `BaseGlassWidgetProvider.kt`. Fixed `getEffectiveGlassConfig()` to sync `glassMaterial` alongside `preset`. |
| **P0-3: Guard UI & Security** | `LG-004`, `LG-007` | **Complete (static)** | Added `backup_rules.xml`, `data_extraction_rules.xml`, `network_security_config.xml`, and `enableOnBackInvokedCallback="true"` to Kotlin `AndroidManifest.xml`. Replaced misleading `Smart Stack` hero → `Featured preview`, `Home Composer` → `Widget Library`, `Sync & Bedside` → `Refresh widgets`, and `Apply to widget` → single `Apply to all widgets`. Fixed `pinWidget()` so `addedWidgetIds` reflects real `AppWidgetManager` IDs instead of optimistic taps. Gated `proPreview` behind `BuildConfig.SHOW_DEV_TOOLS` (default `false`), removed Health Connect permission row in `SettingsScreen.kt` & `PermissionCenterScreen.kt`, and replaced unported Bedside Mode switches with an honest `v1.1` note. Hardened `PendingIntent` requestCode spacing and passed user theme + targeted single-widget refresh in `WidgetConfigActivity.kt`. |
| **P0-4: Data Integrity & Sync** | `LG-005`, `LG-006` | **Complete (static)** | Removed fabricated defaults/charts: `WeatherSnapshot` defaults zeroed with `hasData`/`lastError` & nullable `usAqi` (no fabricated `26°C / Bengaluru / AQI 46` or `42`); `CurrentWeatherWidget`, `HourlyForecastWidget`, `FiveDayForecastWidget`, and `UvAqiWidget` show honest `—` / `Offline` / `Cached` states; removed hardcoded 7-day trend in `StepCounterWidget.kt` and hardcoded 12-bar sparkline in `DataUsageWidget.kt`. Updated `SyncWorkers.kt` to respect `refreshMinutes`/`batterySaver` (`>= 60m`), use `ExistingPeriodicWorkPolicy.UPDATE` when changed, and return `Result.retry()` with exponential backoff. Added `ACTION_TIME_SET` and `ACTION_NEXT_ALARM_CLOCK_CHANGED` to `BootAndSystemReceiver.kt` and 15 s debounce on `ACTION_REFRESH_WEATHER`. Expanded `WeatherAndCurrencyParserTest.kt` and `PresetAndThemeValidationTest.kt`. |
| **P1-1: Onboarding & Backup** | `LG-009`, `LG-015` | **Complete (static)** | Streamlined `OnboardingScreen.kt` primary flow to **3 short steps** (Pick Style → Place First Widget → Ready) with optional **"Explore Liquid Glass (7-step tour)"** toggle. Added `BackupValidator` (schema version `1`, safe bounds, preset filtering, `proPreview = false`) + `applyBackupPayload()` + SAF `OpenDocument` **Import JSON** button with **Merge / Replace** preview `AlertDialog` in `SettingsScreen.kt`. |
| **P1-2: Prismatic UI Kit Tokens** | Design System | **Complete (static)** | Copied UI kit reference into `design-reference/prismatic-ui-kit/` (no `WebView`). Added canonical `PrismaticTokens.kt` (`liquid-glass-tokens.json` v1.0.0: 38 dark/light/semantic/widget color tokens, Manrope display + Roboto Flex body/numeral roles with `FontFamily.SansSerif` fallback, `tnum`, `PrismaticSpace`, `PrismaticRadius`, `PrismaticSize`, `PrismaticMotion`, `PrismaticGlassTokens` for 8 materials / 4 finishes / 6 wallpapers / 4 widget sizes). Rewired `StudioTheme.kt` (preserving Dynamic Color accents + legacy symbols), standardized `GlassComponents.kt`, `HomePreviewScreen.kt`, `WidgetLibraryScreen.kt`, `GlassStudioScreen.kt` (applies material/finish defaults), `SettingsScreen.kt`, and `MainActivity.kt` motion tokens. Updated `colors.xml`, `themes.xml` (tabular widget styles), and `bg_glass_*.xml` to `@android:dimen/system_app_widget_background_radius` / `inner_radius`. Added `scripts/download_prismatic_fonts.sh` (OFL Manrope + Roboto Flex + licenses) and `PrismaticTokensTest.kt`. |

---

## 3. What Is Built

### A. Material 3 Expressive Companion App (Kotlin/Compose — `LiquidGlassWidgets/`)
Zero `WebView` — native Jetpack Compose built on the Liquid Glass Material 3 Expressive system:
- **3-Step Quick Onboarding + Optional 7-Step Tour** (`OnboardingScreen.kt`): Style → First Widget (optional pin) → Ready, zero forced permissions.
- **Home Dashboard** (`HomePreviewScreen.kt`): Featured preview hero, Active theme card, 2×2 Quick tools (`Glass Studio`, `Widget Library`, `Wallpapers`, `Refresh widgets`), Recommended previews.
- **Widget Library** (`WidgetLibraryScreen.kt`): Search, favorites filter, category chips, 2-column live Compose previews, dynamic registry counts.
- **Glass Studio** (`GlassStudioScreen.kt`): Live `4×2` preview, backdrop chips, `Apply to all widgets` / `Undo` / `Reset` / `+ Save preset`, 5 tabs (`Material`, `Optics`, `Layout`, `Blur`, `Presets`).
- **Wallpapers & Theme Manager** (`WallpaperGalleryScreen.kt`, `ThemeManagerScreen.kt`): 6 curated collections, extracted palettes, `Set home`, preset CRUD.
- **Settings** (`SettingsScreen.kt`): Collapsible accordion groups for Appearance, Widgets & Refresh (honors `refreshMinutes` + Battery Saver `>= 60m`, `proPreview` hidden in release), Weather & Location, Regional Preferences, Bedside Mode (`v1.1` note), Backup & Restore (SAF Export JSON, SAF Import JSON with Merge/Replace preview, Paste preset code), and optional Permissions (no Health Connect).

### B. 22 Canonical Home-Screen Widgets (`LiquidGlassWidgets/`)
- *Time (4):* Analog Clock, Digital Pill Clock (`4×1` strip + `4×2`), World Clock, Flip Clock & Date.
- *Weather (5):* Current Weather (`2×2`/`4×1`/`4×2`), Hourly Forecast, 5-Day Forecast, UV & Air Quality, Sun & Moon Arc.
- *System (4):* Battery Rings, Storage Gauge, RAM Monitor, Quick Toggles.
- *Health & Lifestyle (5):* Step Counter (hardware sensor only, no HC), Water & Habit, Photo Frame (Photo Picker), Daily Quotes, Event Countdown.
- *Utility (4):* Glass Calculator, Screen Time, Data Usage (`2×2`/`4×1`/`4×2`), Currency & Units.

*Deferred 12 Java-only widgets (`LiquidGlassApk/`):* Smart Stack, Media Player, Tasks, Notes, Pomodoro, Shortcuts Dock, Agenda *(hardcoded events in Java — needs real `CalendarContract`)*, Expense Ring *(parameterize `₹`)*, Network Status, 4-7-8 Breathing, Rain Radar *(remove hardcoded empty strip)*, City Compare *(hardcoded City B in Java — needs dual-city fetch)*.

---

## 4. Security & Google Play Policy Compliance

- **Target SDK 36:** `compileSdk = 36` and `targetSdk = 36` in canonical Kotlin app (meets Google Play API 36+ requirement effective 31 Aug 2026).
- **No Health Connect risk in v1.0:** `READ_STEPS` permission, `connect-client` alpha dependency, and rationale activities removed; uses on-device `Sensor.TYPE_STEP_COUNTER` (`ACTIVITY_RECOGNITION`) only.
- **No Enhanced Fraud Protection triggers:** Verified zero `RECEIVE_SMS`, `READ_SMS`, `BIND_NOTIFICATION_LISTENER_SERVICE`, or `BIND_ACCESSIBILITY_SERVICE`.
- **Zero `WebView` & HTTPS-only:** `usesCleartextTraffic="false"` plus `network_security_config.xml`, `backup_rules.xml`, and `data_extraction_rules.xml`.
- **Production signing hygiene:** `RELEASE_STORE_FILE` env vars required for release signing; debug keystore is never wired to release builds.

---

## 5. Verification Results (Honest Status)

| Check | Status | Details |
| :--- | :--- | :--- |
| **Static cross-file verifier (Python)** | **PASS** | `XML_CHECKED=63`, `PARITY_WIDGETS=34`, `LAUNCH_WIDGETS=22`, `MODIFIED_KT=24`, `ERRORS=0`, `WARNINGS=0`, zero banned tokens, balanced braces, valid JSON manifest. |
| **Sideload script syntax (`bash -n`)** | **PASS** | `SIDELOAD_SCRIPT_SYNTAX=OK` |
| **Online Gradle compile / unit tests / lint / font & APK verify** | **PASS (CI `#51531290662`)** | Passed on GitHub Actions (`p1/feature-parity`, commit `eafafd4`, `BUILD SUCCESSFUL in 2m 54s`): **29 Kotlin widgets** + P1 screens (`WidgetDetailScreen`, `InstalledWidgetsSheet`, `StandByActivity`/`Tile`, `SmartStackScreen`, `ComposerScreen`), OFL Manrope & Roboto Flex bound in `PrismaticFonts`, `compileDebugKotlin` (API 36), `testDebugUnitTest` (`22/22` pass), `lintDebug` (`0` errors, `185` warnings, `2` info), `assembleDebug` (`65,569,518` B, SHA-256 `b6b5e8a635a81d6525cab0f4c3d19f917c070c53a50b42088b514f169a2b805e`), `zipalign -c 4: OK`, `apksigner verify` v2 = `true`. |
| **Signed release AAB (API 36)** | **NOT RUN (needs keystore)** | Tag `v1.0.0` once `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` secrets are configured in GitHub Actions. |
| **Physical device / multi-launcher QA** | **NOT RUN** | Test `2×2`/`4×1`/`4×2`, Smart Stack, Bedside Mode, Pomodoro, reboot, time/alarm change, offline/cached weather, Battery Saver, and Arctic contrast on Pixel Launcher, One UI Home, and Nova Launcher (Android 14–16). |

---

## 6. Remaining Blockers Before Public Play Launch (`LG-008`)

1. Merge `p1/feature-parity` into `main` on GitHub (and optionally commit `gradlew`/`gradle-wrapper.jar` via `gradle wrapper --gradle-version 8.8`) and verify R8 release shrinking (`bundleRelease`).
2. Generate a production **upload keystore** (never ship `liquidglass-debug.keystore`) and build/test the signed API 36 `.aab`.
3. Complete **Play Console** prerequisites: hosted Privacy Policy URL, truthful Data Safety form (no Health Connect declaration needed for v1.0), store screenshots/icon/metadata, and 12-tester × 14-day closed testing if applicable.
4. Execute physical-device & multi-launcher QA matrix across all 29 implemented Kotlin widgets.
5. **P2/v1.2 follow-ups:** `ExpenseRing` (parameterized currency), `NetworkSpeed`, `Breathing`, `RainRadar`, `CityCompare` (real dual-city fetch) (`LG-017`), `QR` preset sharing (`LG-018`), compare slider / type scale (`LG-020`), and local diagnostics (`LG-021`).

# Glasora `v1.3.1` — Functional Completion & Regression Fixes Report

- **Branch:** `feat/v1.3-personalization` (PR #9 remains **OPEN**, not merged)
- **Verified Code Commit SHA:** `419204a6a1b256bd55ee2a5859825e713d52134a` (`419204a`)
- **Release Tag:** `v1.3.1-qa1` (`versionName = "1.3.1"`, `versionCode = 5`)
- **Package ID:** `com.liquidglass.widgets` (preserved) · **Merged Widget Providers:** **`35`** (frozen; zero added)
- **SDK:** `minSdk = 34` (Android 14) · `compileSdk = 36` · `targetSdk = 36` (Android 16)
- **Published QA APK:** [**Glasora-v1.3.1-qa1.apk**](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.3.1-qa1/Glasora-v1.3.1-qa1.apk) (`66,950,888` bytes)
- **APK SHA-256 (release tag artifact):** `a23f670c2292d08791e75bad629d592d1ddef6f0e5d2e0021891f0edf9cb90a4`

---

## 1. Completed P0 & P1 Items

| Item | Priority | Status | Implementation Evidence |
| :--- | :---: | :---: | :--- |
| Native Custom Builder V2 renderer | **P0** | **PASS (Unit + CI)** | `CustomBuilderWidget.kt`, `widget_custom_builder.xml`, `widget_custom_block_{text,time,progress,image}.xml`. Eliminates `toLegacyV1()` as primary render path; natively renders all 9 block types (`TEXT`, `DATE`, `TIME`, `ICON`, `IMAGE`, `PROGRESS`, `BATTERY`, `WEATHER`, `COUNTDOWN`), H/V layouts, alignment, padding, spacing, bold typography, material/accent overrides, safe local photos, and tap actions. |
| Independent multi-city weather | **P0** | **PASS (Unit + CI)** | `WeatherRepository.kt` (`locationKeyForInstance`, `fetchWeatherForLocation`, `getWeatherForWidget`, `groupInstancesByLocationKey`, `syncDeduplicatedInstanceCities`), `SyncWorkers.kt` (`WeatherSyncWorker` inline deduplicated fan-out), `CurrentWeatherWidget.kt`, `WidgetConfigActivity.kt` (real Open-Meteo geocoding search & verification). Never displays global weather under an unverified or mismatched city label. |
| Genuine Duplicate & pin callback | **P0** | **PASS (Unit + CI)** | `WidgetPinReceiver.kt` (`EXTRA_SOURCE_WIDGET_ID`, `EXTRA_EXISTING_WIDGET_IDS`, `resolveConfirmedNewWidgetId`), `MainActivity.kt` (`pinWidget(..., duplicateFromWidgetId)`), `GlassPreferencesRepository.duplicateWidgetConfig()`, `MyWidgetsScreen.kt`. Copies config + per-instance content **only** after confirming a unique newly installed owned widget ID; zero copy on cancel. |
| Separated lifecycle timestamps | **P0** | **PASS (Unit + CI)** | `Models.kt` (`lastRefreshRequestedMs`, `lastFetchSuccessMs`, `lastRenderSuccessMs`), `BaseGlassWidgetProvider.kt` (records render success after `updateAppWidget`), `WidgetActionReceiver.kt` & `MyWidgetsScreen.kt` (records request on tap), `SyncWorkers.kt` & `WeatherRepository.kt` (records fetch success only when `!lastError && hasData`). Removed premature `Live` / `Updated` labels. |
| Widget-type defaults connected | **P1** | **PASS (Unit + CI)** | `BaseGlassWidgetProvider.widgetTypeId()` resolves the provider's registry ID and passes it to `getEffectiveGlassConfig(appWidgetId, widgetTypeId)`. |
| Custom mesh wired to renderer & cache | **P1** | **PASS (Unit + CI)** | `MeshWallpaperSpec.contentSignature()`, `ProceduralWallpaperGenerator.generateMesh()`, `GlassBitmapCache.cardKey()`, `GlassStyleConfig.customMeshSignature`, `GlassPaletteResolver.resolveInternal(..., meshSpec)`, `LiquidGlassRenderer.loadBlurredBackdrop()`, `WallpaperStudioScreen.kt`. Clearing mesh signature on built-in theme/collection/Studio switches prevents stale mesh shadowing. |
| Smart Contrast secondary/accent & no fake `7.0` | **P1** | **PASS (Unit + CI)** | `SmartContrastEngine.kt` (`contrastRatioSecondary`, `contrastRatioAccent`, `effectiveBgArgb`, `meshAverageRgb`), `GlassStyleConfig.kt` (nullable `contrastRatioPrimary`/`Secondary`/`Accent` with zero fabricated `7.0` default), `GlassStudioScreen.kt` (displays `Unmeasured · Off` when disabled and measured secondary/accent ratios when enabled). |
| Versioned Backup & Restore `v3` | **P1** | **PASS (Unit + CI)** | `Models.kt` (`BackupValidator.SUPPORTED_VERSION = 3`, reads `1..3`, `256 KB` cap, validates collections, Builder V2 templates, mesh specs, and widget-type defaults), `GlassPreferencesRepository.exportBackupJson()` / atomic `applyBackupPayload()`. |
| Intentional empty Tasks & Notes | **P1** | **PASS (Unit + CI)** | `GlassPreferencesRepository.kt` (`clearTasksForWidget`, `clearNotesForWidget`, removed `"Add a note in Configure"` fallback, empty-safe `cycleNoteNext`), `WidgetConfigActivity.kt` (`Clear all` buttons), `TasksWidget.kt` & `NotesWidget.kt` honest empty states. |
| Explicit system wallpaper for Collections | **P1** | **PASS (CI)** | `CollectionsScreen.kt` separates **Apply glass theme** (in-app theme + widget backdrop) from **Set system wallpaper** (`WallpaperManager.setBitmap` on `Dispatchers.IO`) with accurate confirmation messages. |
| Studio apply scope & parity | **P1** | **Verified (Code + Unit)** | Verified `GlassStudioScreen` uses non-destructive draft (`Apply draft to all` vs `Per widget` → `My Widgets`) and shares `SmartContrastEngine` + mesh backdrop signatures with native renderer. Live pixel-level visual parity on OEM launchers remains **Pending physical-device QA**. |
| `content://` URI & image decode hardening | **P1** | **PASS (Unit + CI)** | Added `SafeImageDecoder.kt` (`content://`-only scheme enforcement, `inJustDecodeBounds` pre-decode, dynamic power-of-2 `inSampleSize`, `1024px` cap, `SecurityException`/`OutOfMemoryError` handling, intermediate bitmap recycling, `tryPersistReadPermission`). Wired into `LiquidGlassRenderer.kt`, `PhotoFrameWidget.kt`, `CustomBuilderWidget.kt`, `WidgetConfigActivity.kt`, `CustomBuilderScreen.kt`, and `GlassStudioScreen.kt`. |

---

## 2. Signing Certificate Reconciliation

The certificate difference observed in `v1.3.0` (`7d7cbab4...` vs `edbeefb8...`) occurs because **each GitHub Actions `ubuntu-latest` runner generates a fresh ephemeral `CN=Android Debug` keystore** when no stable QA keystore secret is configured.

Observed digests for commit `419204a` (`v1.3.1-qa1`):

| CI Run | Purpose | APK SHA-256 | Signer Cert SHA-256 (`CN=Android Debug`) |
| :--- | :--- | :--- | :--- |
| `#51931330616` | Branch CI (`push`) | `25cf970dae83b82b1ba4c4c2a3c3fe997f43febc09c63455826484cd3bcfc5d6` | `a50429c6959229bfe7ebae04bf517a2d823f017e6071625da35e66ee6efdce5a` |
| `#51931832288` | Emulator QA (`workflow_dispatch`) | `18fe2bf246b2cf3c57c1bbd463ee38824ce707a78234767d12bbbce1d43a4eb1` | `d1bdf85495cb59dabd1fba59a598758debd7b40c16911e28f11f36f940d59793` |
| **`#51931833043`** | **Published Release `v1.3.1-qa1`** | **`a23f670c2292d08791e75bad629d592d1ddef6f0e5d2e0021891f0edf9cb90a4`** | **`f13920975c156533b6237877e70a015ea8a565ad214c55188c62b8adf6c69c34`** |

**Resolution implemented:** Added optional `QA_STORE_FILE`, `QA_STORE_PASSWORD`, `QA_KEY_ALIAS`, and `QA_KEY_PASSWORD` support in `app/build.gradle.kts` exclusively for `debug` QA builds (leaving the strict production `release` signing gate untouched). Once authorized secrets are configured in GitHub Actions, QA builds will share a stable upgrade-compatible certificate.

- **Production AAB:** **Not built** (`0` GitHub Actions secrets configured; production signing gate enforced).

---

## 3. Build, Lint & Automated Verification Summary

- **Gradle:** `testDebugUnitTest lintDebug assembleDebug` — **BUILD SUCCESSFUL**
- **Unit tests:** **`71` total, `0` failures, `0` errors** (`+11` new regression tests in `V131RegressionTest.kt`)
- **Lint:** **`194` warnings** (`0` errors, `0` info, down from `198` in `v1.3.0-qa1`)
- **APK verification:** `zipalign -c 4: OK`, `apksigner` v2 verified, `com.liquidglass.widgets`, `versionCode=5`, `versionName=1.3.1`, `35` merged widget providers, `ACCESS_FINE_LOCATION` absent, OFL fonts (`Manrope` & `Roboto Flex`) bundled.
- **Emulator QA (`#51931832288`):** **API 34, 35, and 36 ALL PASS** (`35/35` receivers, `WidgetConfigActivity` invalid-ID guard closed cleanly, `adb install -r` reinstall upgrade check PASS, permission revocation PASS, broadcast matrix PASS, `0` fatals, `0` ANRs, `5/5` non-blank screenshots per API).

---

## 4. Remaining Limitations & Pending Verification

- **Physical-device & multi-launcher QA (Pending hardware):** Real OEM launchers (Pixel, One UI, Nova), drag-resizing, launcher-delivered `WidgetPinReceiver` duplicate-pin confirmation callbacks, TalkBack traversal, live Bluetooth/step sensors, system wallpaper application across home/lock screens, and real device reboot persistence are **not** certified by headless emulator runs.
- **Release-oriented performance benchmarks (Pending):** Macrobenchmark / Perfetto cold-start and jank traces under release R8 shrinking require physical hardware and a release-signed build.
- **Google Play publication blockers (External/Owner):** Production upload keystore secrets (`RELEASE_STORE_*`), *Glasora* trademark check, Open-Meteo commercial licensing decision, hosted HTTPS Privacy Policy URL, and Play Billing SKUs.
- **PR #9:** Remains **open** for owner review (`feat/v1.3-personalization` → `main`). Not merged or published automatically.

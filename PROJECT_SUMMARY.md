# Glasora: Glass Widgets (Android) — Project Summary

**Brand:** **Glasora** (*Your screen, in a new light.*) — formerly *Liquid Glass* (see [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md); **pre-release trademark & Play Store name availability check pending**)  
**Version:** `1.2.0` (`versionCode = 3`) on branch `stabilize/v1.2.0` (RC1 code commit `59887da`; **not yet merged into `main` @ `78fb725`**)  
**SDK Targets (Kotlin canonical app):** `minSdk = 34` (Android 14) · `targetSdk = 36` (Android 16) · `compileSdk = 36` · **`35` native widgets (frozen)**  
**SDK Targets (Java transitional sideload):** `minSdk = 34` · `targetSdk = 35` · **`34` widgets**  
**Latest Verified Kotlin RC QA Release (`stabilize/v1.2.0` @ `59887da`):** [`v1.2.0-rc1-qa`](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.2.0-rc1-qa) (`Glasora-v1.2.0-rc1-qa.apk`, `66,342,727` bytes, SHA-256 `62489a898b440dd722e9def81dc6c2d1e7df71c0330cd498dba1d6fa8a70d698`)  
**Verified Kotlin Build CI:** [`#51902435944`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51902435944) (`0` compiler warnings, **`54/54` unit tests**, **`0` lint errors / `0` info / `198` warnings**, strict APK/font/manifest/signature checks **PASS**)  
**Verified Emulator QA Matrix:** [`#51902435645`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51902435645) (`workflow_dispatch` manual run — **API 34, 35, 36 ALL PASS**, `aapt2`-verified `auto` ID, `35/35` receivers, `0` fatals, `0` ANRs)  
**Production Release AAB:** **SKIPPED (enforced signing gate)** — `0` GitHub Actions release signing secrets configured; debug keys are never used for production.  
**Parity Registry:** [widget-parity-manifest.json](registry/widget-parity-manifest.json) (`34` Java widgets ported + `custom_builder` = **`35` Kotlin widgets**)

---

## 1. Two Codebases

| Project | Path | Purpose | Status |
| :--- | :--- | :--- | :--- |
| **Kotlin + Jetpack Compose** *(Canonical)* | `LiquidGlassWidgets/` | Primary production Android app (`com.liquidglass.widgets`): Kotlin, Jetpack Compose, Material 3 Expressive, DataStore, WorkManager, hardware step sensor, and **35 native `RemoteViews` widget providers** (zero WebViews). | **CI Verified (`f8f14a7`)**: `47/47` unit tests, `0` lint errors, API 34/35/36 emulator smoke PASS. |
| **Java SDK 35** *(Transitional Sideload)* | `LiquidGlassApk/` | Zero-dependency pure-Java offline reference (`34` widgets). Preserved intact as historical reference. | Legacy `Glasora-v1.0-rebranded.apk` (`548,864` B). |

---

## 2. Glasora `v1.2.0` Stabilization Highlights (`f8f14a7`)

`42` files changed (`+2,012` / `-542` lines) implementing P0 and P1 stabilization findings without adding new widget providers:

- **Honest Data States (`DataState.kt`, `Models.kt`, repositories, widgets):** Zero fabricated weather, currency, battery, RAM, storage, or hydration defaults. Explicit `FRESH`, `STALE`, `UNAVAILABLE`, `ERROR`, and `PERMISSION_REQUIRED` states.
- **Location Privacy & Cache Identity (`AndroidManifest.xml`, `WeatherRepository.kt`):** Removed `ACCESS_FINE_LOCATION` completely; retains only optional `ACCESS_COARSE_LOCATION` with permission-free manual city search fallback. Weather caches key by `locationKey` (resolved coordinates/city) and send `User-Agent: Glasora/1.2.0`.
- **Safe Background Networking & Ownership (`SyncWorkers.kt`, `WidgetActionReceiver.kt`, `WidgetOwnershipValidator.kt`):** Eliminated `runBlocking` and HTTP fetches inside `BroadcastReceiver`; widget taps enqueue expedited WorkManager jobs. Configuration and receiver actions validate `appWidgetId` ownership.
- **Atomic Backup v2 (`Models.kt`, `GlassPreferencesRepository.kt`):** Hardened `BackupValidator` (`SUPPORTED_VERSION = 2`, reads `1..2`, `128 KB` / `100` preset caps, strict bounds & unique IDs) and `PresetValidator` (`8 KB` cap) with single-transaction atomic DataStore restore.
- **Android 15+ Compatibility (`SystemStatsProvider.kt`, `StepRepository.kt`):** Safe `toggleDnd()` / `toggleAutoRotate()` returning `ToggleResult` without `startActivity()` from receiver context; boot step baseline stores `-1L` (not `0L`).
- **Per-Instance Lifecycle & Caching (`WidgetPinReceiver.kt`, `GlassBitmapCache.kt`, `WidgetConfigActivity.kt`):** Registered non-exported launcher pin callback, orphan override cleanup, `12 MB` LRU bitmap cache with `onTrimMemory(level)` trimming, per-instance storage for Tasks, Notes, Pomodoro (`elapsedRealtime` + completion worker), and Glasora Stack, plus inline Tasks/Notes editors and `SurfaceFinish` override in `WidgetConfigActivity`.
- **Live World Clock & SmartStack Polish (`widget_world_clock.xml`, `WorldClockWidget.kt`, `CanvasGaugeRenderer.kt`, `SmartStackWidget.kt`):** Native `<TextClock>` with `setTimeZone()` and accurate half-hour UTC offsets (`UTC+05:30`); dedicated quote glyph replacing clock dial icon.
- **Studio Architecture & Accessibility (`StudioViewModel.kt`, `GlassStudioScreen.kt`, `MotionPolicy.kt`, `GlassStyleConfig.kt`):** Scoped ViewModel with non-destructive draft + 20-step Undo/Redo + Discard, guarded bidirectional pager sync, `Dynamic` Material You accent fix, reactive `ContentObserver` reduced motion, `collectAsStateWithLifecycle()`, and `48dp` touch targets.
- **Regression Tests (`V12StabilizationTest.kt`):** 12 Robolectric/unit tests covering `DataState`, `BackupValidator`, `PresetValidator`, `WeatherRepository` strict parsing & `locationKey`, `PomodoroState.computeRemainingMs()`, and `StudioViewModel` Undo/Redo/Discard.

---

## 3. Complete Native Widget Inventory (`35` Providers — Frozen)

- **Time & Date (4):** Analog Clock, Digital Pill Clock, World Clock (`<TextClock>`), Flip Clock & Date
- **Weather (7):** Current Weather, Hourly Forecast, 5-Day Forecast, UV & Air Quality, Sun & Moon Arc, Rain Radar, City Compare
- **System & Battery (5):** Battery Rings, Storage Gauge, RAM Monitor, Quick Toggles (API 35+ safe DND), Network Status
- **Health & Lifestyle (6):** Step Counter, Water & Habit, Photo Frame (Photo Picker), Daily Quotes, Event Countdown, 4-7-8 Breathing
- **Smart Utility (5):** Glass Calculator, Screen Time, Data Usage, Currency & Units, Shortcuts Dock
- **Productivity, Smart & Custom (8):** Glasora Stack, Tasks Checklist, Glass Notes, Pomodoro Focus, Agenda Shortcut, Expense Ring, Media Controls, Custom Card

---

## 4. Verification Evidence (Honest Status)

| Check | Status | Details |
| :--- | :--- | :--- |
| **`compileDebugKotlin` (API 36)** | **PASS** | CI `#51897793240` (`f8f14a7`) — `0` errors, `0` warnings (`unsafeCheckOpNoThrow` cleared). |
| **Unit tests (`testDebugUnitTest`)** | **PASS** | **`47/47` passing**, `0` failures, `0` errors (includes 12 new `V12StabilizationTest` cases). |
| **Android Lint (`lintDebug`)** | **PASS (0 errors)** | `0` errors, `224` warnings, `3` info. |
| **Strict APK / Manifest / Signature Check** | **PASS** | `com.liquidglass.widgets`, `versionCode='3'`, `versionName='1.2.0'`, `targetSdkVersion='36'`, `application-label='Glasora'`, **`35` merged widget providers**, **`ACCESS_FINE_LOCATION` absent**, OFL Manrope + Roboto Flex + licenses bundled, `zipalign -c 4: OK`, `apksigner` v2 verified (debug key). |
| **Emulator Smoke — API 34** | **PASS** | CI `#51898231729`: `35/35` receivers, normal PID `2854`, live reduced-motion/1.3× font PID `2854`, cold reduced PID `4410`, `0` fatals (`glasora-emulator-screenshots-api-34`). |
| **Emulator Smoke — API 35** | **PASS** | CI `#51898231729`: `35/35` receivers, normal PID `2292`, live reduced-motion/1.3× font PID `2292`, cold reduced PID `3301`, `0` fatals (`glasora-emulator-screenshots-api-35`). *(Note: `02_keyboard_nav.png` and `03_live_reduced_motion_large_font.png` were both `351698` B.)* |
| **Emulator Smoke — API 36** | **PASS** | CI `#51898231729`: `35/35` receivers, normal PID `2390`, live reduced-motion/1.3× font PID `2390`, cold reduced PID `3218`, `0` fatals (`glasora-emulator-screenshots-api-36`). |
| **Signed release AAB (API 36)** | **SKIPPED (gate enforced)** | `0` GitHub Actions signing secrets configured; debug key never substituted. |
| **Physical device / multi-launcher QA** | **PENDING** | Full launcher drag-resize, multi-instance placement, TalkBack traversal, OEM DND/battery handling, reboot & timezone changes not automated by smoke script. |

---

## 5. Security & Google Play Compliance

- **Target SDK 36:** Meets Google Play API 36+ requirement (`minSdk = 34`).
- **Least-privilege permissions:** `ACCESS_FINE_LOCATION` removed (`ACCESS_COARSE_LOCATION` optional only); no background location, no Health Connect `READ_STEPS`, no storage/SMS/accessibility/notification-listener permissions. `WAKE_LOCK` and `FOREGROUND_SERVICE` in the merged manifest originate solely from AndroidX WorkManager.
- **Zero `WebView` & HTTPS-only:** `usesCleartextTraffic="false"`, `network_security_config.xml`, `backup_rules.xml`, `data_extraction_rules.xml`.
- **Open-Meteo disclosure:** Free tier carries non-commercial terms + CC BY 4.0 attribution; flagged in `play_store/PRIVACY_POLICY.md`, `play_store/PLAY_STORE_LISTING.md`, and Settings Diagnostics (`User-Agent: Glasora/1.2.0`).

---

## 6. Remaining Blockers Before Production Launch

1. Merge `stabilize/v1.2.0` into `main` after review.
2. Configure production upload keystore secrets and build/verify signed API 36 `.aab`.
3. Complete Open-Meteo commercial licensing check, *Glasora* trademark check, hosted HTTPS Privacy Policy URL + support email, screenshots & feature graphic, and 12-tester × 14-day closed testing.
4. Run physical-device & multi-launcher QA matrix (Pixel, One UI, Nova) including TalkBack, drag-resize, and multi-instance widgets.
5. Clean up remaining `224` lint warnings in a future hygiene pass.

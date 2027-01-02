# Glascend — Product Summary

> **QA baseline · 2 January 2027** — [v1.4.4-hotfix.3-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.4-hotfix.3-qa1) (code 19, `b32fee5`) passed fresh, permission and 18 → 19 upgrade checks on Android 14–16 at 4 KB. **Source candidate** `1.4.4-hotfix.4` (code 20) needs Android CI. [QA instructions](QUICK_SETUP_QA.md).

> **Historical branding PR #17 (merged; CI & upgrade verified):** Glascend: Glass Widgets · *Elevate your everyday.* · `v1.4.1` (`versionCode = 9`), based on `main` @ `c6d5a7c` (PR #16). [Brand guidelines](BRAND_GUIDELINES.md).

> **Tagline:** *Elevate your everyday.*
> **Positioning:** A premium, privacy-first Android home-screen personalization studio.
> **Play Store Title (planned):** `Glascend: Glass Widgets`
> **Package ID:** `com.liquidglass.widgets` · **Source candidate:** `v1.4.4-hotfix.4` (code 20) · **Published QA baseline:** `v1.4.4-hotfix.3-qa1` (code 19)
> **SDK:** `minSdk 34` (Android 14) / `targetSdk 36` (Android 16) · **Widgets:** **35 native providers (frozen)**

---

## Download

| Build | Version | Package ID | Size | SHA-256 | Download |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Glascend v1.4.4-hotfix.3-qa1** | `1.4.4-hotfix.3` (code 19) | `com.liquidglass.widgets` | 68,406,107 B | `a51da087124d8de4e6f18673178bc8cd6d30680a1d27ecc8c82e28f6691633ad` | [Direct APK](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.4.4-hotfix.3-qa1/Glascend-v1.4.4-hotfix.3-qa1.apk) |
| **Glascend v1.4.2-qa1 (historical)** | `1.4.2` (code 10) | `com.liquidglass.widgets` | 67,693,272 B | `06b9a3e6025a5f76afeed821a8277776389d768bc36019e7cc7fb7ce25bb8c05` | [Direct APK](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.4.2-qa1/Glascend-v1.4.2-qa1.apk) |
| **Glascend `v1.4.1` QA Candidate (historical PR #17 CI)** | `1.4.1` (`code 9`) | `com.liquidglass.widgets` | `67,689,172` B | `33066ce1aa947f8896ee892ea490787d95855ea4e00b471a4880f100851e793c` | [CI Run `#52333632260`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52333632260) → **`Glascend-v1.4.1-qa1`** (`18066576792`, ZIP, stable QA-signed) |
| **Glasora `v1.4.0` QA (`main` / `v1.4.0-qa1`)** | `1.4.0` (`code 8`) | `com.liquidglass.widgets` | `67,196,648` B | `0f326e4e279f69f6a7a9fa2147ed375ca615150e45f22409ad1701ac51616555` | [**Download Glasora-v1.4.0-qa1.apk**](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.4.0-qa1/Glasora-v1.4.0-qa1.apk) · [Release Page](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.0-qa1) |
| **Glasora `v1.3.1` QA (previous)** | `1.3.1` (`v1.3.1-qa1`) | `com.liquidglass.widgets` | `66,950,888` B | `a23f670c2292d08791e75bad629d592d1ddef6f0e5d2e0021891f0edf9cb90a4` | [**Download Glasora-v1.3.1-qa1.apk**](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.3.1-qa1/Glasora-v1.3.1-qa1.apk) · [Release Page](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.3.1-qa1) |

> **Install note:** Both **`Glascend-v1.4.1-qa1`** and **`Glasora-v1.4.0-qa1`** share the verified stable QA signing cert `589a65cbed4d114b5405959e67568dace73630b6054b3d5ce5f9a8ab02e5a7dc` (QA sideload only; **not** for Google Play). Upgrading `v1.4.0-qa1` → `v1.4.1` passed `HISTORICAL_UPGRADE=PASS` across API 34, 35, and 36. v1.4.2 code 9 → 10 private-file retention also passed; production signing has not been executed/verified.
> **Historical verification:** `v1.4.1` Matrix + Upgrade CI [`#52333632260`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52333632260) (`96/96` Android tests, `14/14` Python tests, `201` lint warnings / `0` errors, `35` providers, `16 KB` ZIP/ELF OK, API 34/35/36 `BOUND_WIDGET_HOST=PASS` & `HISTORICAL_UPGRADE=PASS`). Screenshots archived in CI (`18065597934` / `18065793858` / `18067525401`; visual inspection pending outside sandbox VM).

---

## v1.4.0 architecture/performance (PR #15 merged @ `1926ade` — verified on CI & emulators)

The catalog remains frozen at 35. Portable per-instance profiles, exact striped render caching, lower blur allocations, and preference-flow deduplication passed post-merge `main` CI [`#51965230472`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51965230472) (`1926ade`, artifact **`Glasora-v1.4.0-qa1`** / `17919245834`, SHA-256 `b891ac4bc8d44f9a28e3d273de1483c9dc012f6b16a1e9179a9ec17628133ec7`) and full emulator matrix [`#51962158621`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962158621) (`7342e23`): **`94/94` Android unit tests**, **`7/7` Python tests**, **`194` lint warnings / `0` errors**, **`35` providers**, **`zipalign -c -P 16 4 and native ELF: OK`**, and **API 34/35/36 `BOUND_WIDGET_HOST=PASS`** (`35` bindings, `35` resizes, `1` duplicate clock, `0` fatals, `0` ANRs, `PAGE_SIZE=4096`). Named matrix artifact: **`Glasora-v1.4.0-qa1`** (`17917871083`, `67,180,264` B, SHA-256 `142d638a5d4d7227987d687b7356523ff8f10e8ee65dc462e823a8e6ade9c1c3`, ephemeral debug cert). See [V140_MERGE_FINDINGS_AND_NEXT_STEPS.md](V140_MERGE_FINDINGS_AND_NEXT_STEPS.md) and [V140_ARCHITECTURE_HANDOFF.md](V140_ARCHITECTURE_HANDOFF.md).

**Remaining:** No release tag or production `.aab` published (`0` secrets configured); historical cross-version upgrade (`NOT_RUN`), rendered pixel-contrast inspection, device benchmarks, physical-device QA, and Play prerequisites remain pending.

## 0b. `v1.3.2` Stabilization (PR #12 merged — not yet tagged)

- **Hardened P0/P1 reliability:** Nullable optional weather measurements with schema versioning & strict `locationKey` reads; bounded UTF-8 backup input/nesting & portable stripping (no imported photo URI grants); single-use explicit pin `PendingIntent`s carrying template IDs; demand-aware worker lanes; `onRestored` ID remapping; atomic hydration/calculator/expense updates; boot-aware Pomodoro `bootCount` check; full `GlassStyleConfig` Undo/Redo; explicit missing template placeholder; safer bitmap cache keys (no caching user-picked photo backdrops). See [STABILIZATION_HANDOFF.md](STABILIZATION_HANDOFF.md).
- **Verified (CI & Emulators):** CI [`#51942104596`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51942104596) (`80/80` tests, `194` lint warnings / `0` errors, `35` providers, **`zipalign -c -P 16 4 and native ELF: OK`**, SHA-256 `ecf872fb3ec44f51fb74ea48fa945d3ef80010e138674f54702c118a37f4eb78`) and Emulator QA Matrix [`#51942481035`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51942481035) (**API 34, 35, 36 ALL PASS**, `0` fatals, `0` ANRs).
- **Blocked / Pending:** `v1.3.2-qa1` release APK tag awaits `QA_KEYSTORE_B64` / `QA_CERT_SHA256` secrets (`0` secrets configured); production `.aab`, cross-key upgrade testing, physical-device QA, Open-Meteo commercial licensing, and Play Billing remain pending.

---

## 0a. What's New in `v1.3.1` (Functional Completion & Regression Fixes)

- **Native Custom Builder V2 Renderer (`CustomBuilderWidget.kt`):** Eliminates `toLegacyV1()` as primary render path; natively renders all 9 block types (`TEXT`, `DATE`, `TIME`, `ICON`, `IMAGE`, `PROGRESS`, `BATTERY`, `WEATHER`, `COUNTDOWN`), H/V layouts, alignment, padding, spacing, typography, material/accent overrides, and safe local photos inside `RemoteViews`.
- **Independent Multi-City Weather:** Open-Meteo geocoding search & verification in `WidgetConfigActivity`, isolated per-instance cache (`getWeatherForWidget`), and deduplicated request fan-out inside `WeatherSyncWorker` — never leaks global weather under a different city label.
- **Genuine Duplicate & Pin Callback (`WidgetPinReceiver.kt`):** Copies config & instance content (tasks, notes, stack, weather cache; pauses Pomodoro; zeroes timestamps) **only** after confirming a unique newly installed owned widget ID. Zero copy on cancel.
- **Separated Lifecycle Timestamps:** Distinct `lastRefreshRequestedMs`, `lastFetchSuccessMs`, and `lastRenderSuccessMs` timestamps; removed premature `Live` / `Updated` labels.
- **Widget-Type Defaults & Custom Mesh Optics:** `BaseGlassWidgetProvider` now resolves real `widgetTypeId` for inheritance; `MeshWallpaperSpec.contentSignature()` drives palette sampling, blurred backdrop rendering, and cache invalidation.
- **Smart Contrast Honesty:** Nullable `contrastRatioPrimary`/`Secondary`/`Accent` (no fake `7.0` default); measures secondary & accent ratios against the final composited background and shows `Unmeasured · Off` when disabled.
- **Backup & Restore `v3` (`256 KB` cap):** Backward-compatible with `v1`/`v2`; adds custom collections, Builder V2 templates, custom mesh specs, active mesh ID, and widget-type defaults.
- **Intentional Empty Lists & System Wallpaper Action:** Explicit **Clear all** actions for Tasks & Notes with honest empty widget states; dedicated **Set system wallpaper** action separated from **Apply glass theme** in Collections.
- **Hardened Image Decoding (`SafeImageDecoder.kt`):** `content://`-only scheme check, `inJustDecodeBounds` pre-decode, dynamic power-of-2 `inSampleSize`, `1024px` cap, safe exception handling, and intermediate bitmap recycling.
- **Post-reboot step increments & dynamic `User-Agent`:** Added `StepRepository.carryOverSteps` so same-day steps continue incrementing accurately after reboot, and switched `ExternalApiInfo.USER_AGENT` to derive dynamically from `BuildConfig.VERSION_NAME`.

---

## 0. What's New in `v1.3.0` (Advanced Personalization)

- **My Widgets 2.0 (`MyWidgetsScreen.kt`):** Full-screen instance manager with custom names, search, category filters, 4-tier inheritance pill, `DataState`/permission badges, refresh timestamps, **Refresh all**, **Duplicate & pin**, **Reset**, and honest launcher guidance.
- **4-Tier Multi-Instance Architecture (`ConfigHierarchy.kt`):** `INSTANCE_OVERRIDE` → `WIDGET_TYPE_DEFAULT` → `GLOBAL_THEME` → `APP_DEFAULT`; DataStore retained (no unnecessary Room). Extended `WidgetConfigActivity` with custom label, weather city label, Smart Contrast override, and Custom Card V2 template selector.
- **Glascend Smart Contrast (`SmartContrastEngine.kt`):** WCAG 2.1 luminance & adaptive scrim solver targeting `4.5:1` AA / `7.0:1` AAA (`192`-combo unit matrix passed), LRU-cached, zero extra permissions; fixed `ADAPTIVE` dark sapphire base and preserved `Dynamic` Material You accent in light palettes.
- **Glascend Collections (`GlasoraCollections.kt`, `CollectionsScreen.kt`):** 6 original setups (`Essential`, `Focus`, `Wellness`, `Midnight`, `Aurora`, `Arctic`), preview, apply appearance, guided pinning, save/duplicate/rename/delete custom, versioned JSON import/export.
- **Custom Builder 2.0 (`CustomBuilderSchema.kt`, `CustomBuilderScreen.kt`):** Declarative multi-template block editor (`TEXT`, `DATE`, `TIME`, `ICON`, `IMAGE`, `PROGRESS`, `BATTERY`, `WEATHER`, `COUNTDOWN`), H/V layout, alignment, padding, typography, safe tap actions, strict `content://` photo URI allowlist, legacy V1 migration.
- **Glass Studio Pro:** Smart Contrast & High-Contrast Glass toggles, live WCAG ratio badge, curated optical presets, non-destructive draft + 20-step Undo/Redo.
- **Wallpaper Studio (`MeshWallpaperSpec.kt`, `WallpaperStudioScreen.kt`):** Interactive draggable mesh anchor node canvas, intensity/softness sliders, zero-permission Photo Picker local color extraction, off-main-thread bounded rendering, SAF PNG export, coordinated theme matching.
- **API Hygiene:** Migrated Frankfurter to canonical `api.frankfurter.dev/v1/latest` and bumped `User-Agent: Glasora/1.3.0`.

---

## 1. What's New in `v1.2.0` (Stabilization Release)

- **Honest Data States (`DataState.kt`):** Eliminated fabricated weather, currency, battery, RAM, storage, and hydration values. Widgets render explicit `FRESH`, `STALE`, `UNAVAILABLE`, `ERROR`, and `PERMISSION_REQUIRED` states.
- **Coarse-Only Location & Cache Identity:** Removed `ACCESS_FINE_LOCATION` entirely — optional auto-location uses **`ACCESS_COARSE_LOCATION`** only, with permission-free manual city search fallback. Weather caches key by resolved `locationKey` (city/coordinates) with `User-Agent: Glasora/1.2.0`.
- **Safe Background Networking & Ownership:** Removed `runBlocking` and HTTP requests from `BroadcastReceiver`; taps enqueue expedited WorkManager jobs. `WidgetOwnershipValidator` verifies `appWidgetId` ownership before configuring or updating widgets.
- **Atomic Backup v2:** Hardened `BackupValidator` (`SUPPORTED_VERSION = 2`, reads `1..2`, `128 KB` / `100` preset caps, strict bounds & unique IDs) and `PresetValidator` (`8 KB` cap) with single-transaction atomic DataStore restore.
- **Android 15+ DND & Auto-Rotate:** Safe `ToggleResult` handling verifying `SecurityException` and actual `currentInterruptionFilter` change, with zero `startActivity()` calls from receiver context.
- **Per-Instance Lifecycle & Caching:** Non-exported `WidgetPinReceiver` callback, orphan override pruning, `GlassBitmapCache` (`12 MB` LRU + `onTrimMemory`), and independent per-instance state for Tasks, Notes, Pomodoro (`elapsedRealtime` + completion worker), and Glascend Stack.
- **Live World Clock & SmartStack Glyph:** Native `<TextClock>` with `setTimeZone()` and accurate half-hour UTC offsets (`UTC+05:30`); dedicated quote glyph in SmartStack.
- **Non-Destructive Studio & Accessibility:** Scoped `StudioViewModel` with in-memory draft + **20-step Undo/Redo** + Discard, guarded bidirectional pager sync, `Dynamic` Material You accent fix, reactive `ContentObserver` reduced motion, `collectAsStateWithLifecycle()`, and `48dp` touch targets.

---

## 2. Core App Navigation & Screens

Glascend uses **4 primary bottom-navigation tabs** (`Home`, `Widgets`, `Studio`, `Wallpapers`) plus dedicated sub-screens and overlays:

| Screen / Route | Source | Functionality |
| :--- | :--- | :--- |
| **Cold-Start Splash** | `MainActivity.kt` | Renders branded `GlasoraSplash` until DataStore loads so onboarding never flashes erroneously on returning users. |
| **Onboarding** | `OnboardingScreen.kt` | Three steps for glass, optional widget placement and dashboard. `saveOnboarding()` persists the selection and completion together. |
| **Home Dashboard** | `HomePreviewScreen.kt` | Swipeable **4-widget Featured Carousel**, **Active theme card** with `System`/`Dark`/`Light` sliding-pill switcher, **Quick tools** grid, and **Recommended** widgets with `48dp` touch targets. |
| **Widget Library** | `WidgetLibraryScreen.kt` | Visual 2-column catalog of all **35 registered native widgets** with search, favorites, category chips, dynamic count, and quick pin. |
| **Widget Detail** | `WidgetDetailScreen.kt` | Swipeable multi-size carousel (`2×2`/`4×1`/`4×2`/`4×4`) inside a fixed `262dp` stage, material/backdrop chips, keyboard stepping, and pin CTA. |
| **Glascend Studio** | `GlassStudioScreen.kt` · `StudioViewModel.kt` | Non-destructive draft editor with **20-step Undo/Redo**, Discard banner, swipeable 8-material carousel, Before/After Compare, **Apply to all widgets**, **Per widget**, and 5 tabs (`Material`, `Optics`, `Layout`, `Blur`, `Presets`). |
| **Wallpapers** | `WallpaperGalleryScreen.kt` | Procedural mesh/aurora gallery with palette previews, favorites, **Set home**, and **Apply** matching theme. |
| **Glascend Themes** | `ThemeManagerScreen.kt` | Curated themes & saved custom presets with apply, save, rename, duplicate, delete, and QR/code sharing. |
| **Glascend Compose** | `ComposerScreen.kt` | Simulated 4-column layout planner clearly labeled as a planning canvas, with per-card Resize, Remove, and Pin. |
| **Glascend Stack** | `SmartStackScreen.kt` | Configures rotating slides (`‹ Prev` / `Next ›`), order, save, and pin (`SmartStackWidget`). |
| **My Widgets 2.0** | `MyWidgetsScreen.kt` | Instance manager for placed widgets with custom names, search, category filters, inheritance badge, split `Req/Fetch/Render` timestamps, **Refresh all**, genuine **Duplicate & pin**, **Reset**, and honest launcher guidance. |
| **Glascend Collections** | `CollectionsScreen.kt` · `GlasoraCollections.kt` | 6 original setups (`Essential`, `Focus`, `Wellness`, `Midnight`, `Aurora`, `Arctic`), save/duplicate/rename/delete custom, JSON import/export, separate **Apply glass theme** vs **Set system wallpaper**, and guided pinning. |
| **Wallpaper Studio** | `WallpaperStudioScreen.kt` · `MeshWallpaperSpec.kt` | Interactive draggable mesh anchor nodes, intensity/softness sliders, Photo Picker local color extraction, SAF PNG export, saved meshes, and coordinated glass theme matching. |
| **Custom Builder 2.0** | `CustomBuilderScreen.kt` · `CustomBuilderSchema.kt` | Multi-template declarative block editor (`TEXT`, `DATE`, `TIME`, `ICON`, `IMAGE`, `PROGRESS`, `BATTERY`, `WEATHER`, `COUNTDOWN`) with H/V layout, alignment, padding, spacing, typography, safe `content://` photos, tap actions, and save/pin. |
| **Glascend Pro** | `GlasoraProScreen.kt` · `ProEntitlement.kt` | Play-policy-compliant tier overview (`FREE` vs planned `PRO` SKUs). Zero ads, zero fake payment bypasses, zero paywalls on existing widgets. |
| **Installed Widgets Sheet** | `InstalledWidgetsSheet.kt` | Quick sheet listing placed home-screen instances across all 35 providers, supporting per-widget Studio style application. |
| **Per-Widget Configurator** | `WidgetConfigActivity.kt` | Validates `appWidgetId` ownership; configures **Glass Preset & Surface Finish overrides**, **Text Scale** (`90%/100%/110%`), **custom widget name**, **verified Open-Meteo city geocoding**, **Smart Contrast override**, **Custom Card V2 template**, **editable Tasks & Notes with Clear all**, Flip/Minimal Date mode, Converter mode, Photo Frame album, Custom Quote, and Countdown Event. |
| **Permission Center** | `PermissionCenterScreen.kt` | Optional permission dashboard: **Approximate Location** (`ACCESS_COARSE_LOCATION` only), **Bluetooth Connect**, **Activity Recognition**, **Usage Access**, **Do Not Disturb Policy**, and **Modify System Settings**. |
| **Bedside Mode** | `StandByActivity.kt` · `StandByTileService.kt` | Ambient landscape nightstand clock with Extra Dim toggle and Quick Settings tile. |
| **Settings** | `SettingsScreen.kt` | Accordion-grouped preferences, atomic **`v3` JSON Import/Export** (`v1`–`v3` compatible), and local zero-PII Diagnostics report. |

---

## 3. Complete Native Widget Catalog (35 Providers — Frozen)

All **35 widgets** are native Android `AppWidgetProvider` (`RemoteViews`) implementations registered in [`WidgetRegistry.kt`](app/src/main/java/com/liquidglass/widgets/core/data/WidgetRegistry.kt) with zero WebViews.

### Time & Date (4)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Analog Clock** | `2×2` | Glass dial & luminous second hand | Local · Zero perms |
| **Digital Pill Clock** | `4×1 / 4×2` | Capsule clock, date & next alarm | Local · Zero perms |
| **World Clock** | `4×2` | Live `<TextClock>` zones with accurate UTC offsets | Local · Zero perms |
| **Flip Clock & Date** | `2×2 / 4×2` | Split flip tiles or minimal date | Local · Zero perms |

### Weather (7)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Current Weather** | `2×2 / 4×1 / 4×2` | Local conditions with honest `DataState` | Open-Meteo · Optional Coarse Location |
| **Hourly Forecast** | `4×2` | 6-hour strip & rain chance | Open-Meteo · Optional Coarse Location |
| **5-Day Forecast** | `4×2 / 4×4` | Gradient temperature range bars | Open-Meteo · Optional Coarse Location |
| **UV & Air Quality** | `2×2 / 4×2` | UV index, AQI, humidity & wind | Open-Meteo · Optional Coarse Location |
| **Sun & Moon Arc** | `2×2 / 4×2` | Solar path, sunrise & moon phase | Open-Meteo · Optional Coarse Location |
| **Rain Radar** | `4×2` | Hourly rain chance ring & 4h strip | Open-Meteo · Optional Coarse Location |
| **City Compare** | `4×2` | Dual-city live weather side-by-side | Open-Meteo · Optional Coarse Location |

### System & Battery (5)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Battery Rings** | `2×2 / 4×2` | Phone & connected device power (honest unavailable state) | BatteryManager · Optional Bluetooth |
| **Storage Gauge** | `2×2` | Used & free internal storage ring (`StatFs`) | StatFs · Zero perms |
| **RAM Monitor** | `2×2` | Live memory usage & refresh tap (`ActivityManager`) | ActivityManager · Zero perms |
| **Quick Toggles** | `4×1 / 4×2` | Torch, API 35+ safe DND, ringer & rotate pills | Local · Optional DND / Write |
| **Network Status** | `2×2` | Active transport & session bytes | TrafficStats · Zero perms |

### Health & Lifestyle (6)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Step Counter** | `2×2 / 4×2` | Daily steps (`-1L` boot baseline fix) | Step Sensor · Optional Activity |
| **Water & Habit** | `2×2 / 4×2` | `+250ml` hydration (starts at `0 ml`) & habit check | Local · Zero perms |
| **Photo Frame** | `2×2 / 4×4` | Frosted squircle frame via hardened `SafeImageDecoder` | Local · Photo Picker |
| **Daily Quotes** | `2×2 / 4×2` | Curated quotes with tap shuffle | Local · Zero perms |
| **Event Countdown** | `2×2 / 4×2` | Days remaining & progress pill | Local · Zero perms |
| **4-7-8 Breathing** | `2×2` | Tap-guided calm breathing cue ring | Local · Zero perms |

### Smart Utility (5)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Calculator** | `4×4` | Quick calculations on home screen | Local · Zero perms |
| **Screen Time** | `2×2 / 4×2` | Today's usage ring & top 3 apps | UsageStats · Optional Usage Access |
| **Data Usage** | `2×2 / 4×1 / 4×2` | Daily & monthly Wi-Fi vs mobile | NetworkStats · Optional Usage Access |
| **Currency & Units** | `2×2 / 4×2` | Live rates (no fake offline fallback) & converter | Frankfurter / er-api · Zero perms |
| **Shortcuts Dock** | `4×1` | Phone, Camera, Web & Studio pills | Local · Zero perms |

### Productivity, Smart & Custom (8)
| Widget | Sizes | Description | Data / Permissions |
| :--- | :--- | :--- | :--- |
| **Glascend Stack** | `4×2` | Rotating stack (per-instance state, quote glyph, `DataState`) | Multi-source · Zero perms |
| **Tasks Checklist** | `2×2 / 4×2` | Interactive per-instance 3-item checklist with Clear all & honest empty state | Local · Zero perms |
| **Glass Notes** | `2×2 / 4×2` | Editable per-instance 3-note deck with Clear all & honest empty state | Local · Zero perms |
| **Pomodoro Focus** | `4×2` | Per-instance timer (`elapsedRealtime` + completion worker) | Local · Zero perms |
| **Agenda Shortcut** | `2×2 / 4×2` | Date card opening Calendar app | Local · Zero perms |
| **Expense Ring** | `4×2` | Daily budget ring with dynamic currency symbol | Local · Zero perms |
| **Media Controls** | `4×2` | Universal play, pause & skip keys | AudioManager · Zero perms |
| **Custom Card** | `2×2 / 4×2` | Native `RemoteViews` Builder 2.0 multi-block renderer (`TEXT`/`DATE`/`TIME`/`ICON`/`IMAGE`/`PROGRESS`/`BATTERY`/`WEATHER`/`COUNTDOWN`) | Builder 2.0 · Zero perms |

---

## 4. Optical Glass Engine & Design System

- **Engine:** `GlassStyleConfig.kt`, `LiquidGlassRenderer.kt`, `GlassBitmapCache.kt` (`12 MB` LRU + `onTrimMemory`, mesh content-signature invalidation), `SmartContrastEngine.kt` (primary/secondary/accent WCAG measurements; `Unmeasured` when off), `SafeImageDecoder.kt` (`content://`-only, bounds pre-decode, dynamic `inSampleSize`, `1024px` cap), `FastStackBlur.kt`, `CanvasGaugeRenderer.kt`, `BitmapBudget.kt`. Zero WebViews.
- **8 Glass Materials:** `Adaptive`, `Clear`, `Frosted`, `Smoked`, `Crystal`, `Satin`, `Obsidian`, `Pearl`.
- **4 Surface Finishes:** `Crystal`, `Frosted`, `Satin`, `Obsidian`.
- **6 Accent Modes:** `Dynamic` (Material You wallpaper extraction), `Wallpaper auto`, `Mint`, `Blue`, `Cyan`, `Indigo`.
- **Prismatic UI Kit + Material 3 Expressive:** Graphite (`#11141E`), luminous mint (`#B8F3DF`), OFL variable fonts **Manrope** & **Roboto Flex** with license texts in `assets/licenses/`.
- **`21ar/open-ui` Motion + Reactive Reduced Motion:** `HorizontalPager` carousels (Pool `1649654424`) and sliding-pill `StudioSegmentedControl` (Cosmos `1463945321`), paired with `ContentObserver`-backed `rememberReducedMotion()` that reacts live to `ANIMATOR_DURATION_SCALE` changes without restarting the app.

---

## 5. Settings, Backup, Sharing & Diagnostics

- **Appearance, Widgets & Refresh, Weather & Location (coarse only / verified manual city), Regional Preferences, Bedside Mode, Permissions.**
- **Backup & Restore:** Hardened **`v3`** JSON export/import (`v1`–`v3` compatible, `256 KB` / `100` preset caps, covers collections, Builder V2 templates, custom mesh specs, active mesh ID, and widget-type defaults; atomic single-transaction restore, Merge/Replace dialog) plus pure-Kotlin ISO/IEC 18004 QR Code preset sharing (`QrCodeGenerator.kt`).
- **Diagnostics & Report:** Local redacted report showing `DataState`, `locationKey` presence, `GlassBitmapCache` usage, orphan cleanup, permission flags, and Open-Meteo / Frankfurter / OFL attributions (zero PII).

---

## 6. Architecture, Privacy & Release Readiness

- **Stack:** Kotlin, Jetpack Compose, Material 3, Android `AppWidgetProvider` (`RemoteViews`), WorkManager, DataStore Preferences, Kotlinx Serialization, Open-Meteo (CC BY 4.0 / non-commercial free tier), Frankfurter v2 (`api.frankfurter.dev`) / ExchangeRate-API.
- **Privacy:** Zero ads, zero analytics SDKs, zero account sign-in, no `ACCESS_FINE_LOCATION`, no background location, no storage permissions (Photo Picker only), no `QUERY_ALL_PACKAGES`.
- **Still Pending Before Play Store Production:**
  1. Configure release upload keystore secrets (`RELEASE_STORE_*`, and optionally `QA_STORE_*` for stable sideload QA upgrades) and generate/verify a signed API 36 `.aab` (`bundleRelease`).
  2. Review Open-Meteo commercial licensing before monetizing.
  3. Physical-device & multi-launcher QA (launcher duplicate-pin callback, drag-resize, multi-instance placement, TalkBack traversal, OEM battery/DND, reboot/timezone changes, and release R8 Macrobenchmark / Perfetto traces).
  4. Trademark & Play Store name check for *Glascend*, hosted HTTPS Privacy Policy URL, store graphics, Play Billing SKUs, and 12-tester × 14-day closed testing.
  5. Optional lint hygiene pass on the remaining **`194`** warnings (`0` errors, `0` info).

---

## 7. Related Project Docs

- [`README.md`](README.md) · [`BRAND_GUIDELINES.md`](BRAND_GUIDELINES.md) · [`PROJECT_SUMMARY.md`](PROJECT_SUMMARY.md) · [`PRODUCT_ROADMAP.md`](PRODUCT_ROADMAP.md) · [`CHANGELOG.md`](CHANGELOG.md) · [`V1_3_1_COMPLETION_REPORT.md`](V1_3_1_COMPLETION_REPORT.md) · [`UPDATED_WIDGET_PARITY_REPORT.md`](UPDATED_WIDGET_PARITY_REPORT.md) · [`REGRESSION_TEST_REPORT.md`](REGRESSION_TEST_REPORT.md) · [`play_store/PLAY_STORE_LISTING.md`](play_store/PLAY_STORE_LISTING.md) · [`play_store/PRIVACY_POLICY.md`](play_store/PRIVACY_POLICY.md)

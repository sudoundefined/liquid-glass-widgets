# Glasora — Product Summary (`v1.3.0`)

> **Tagline:** *Your screen, in a new light.*  
> **Positioning:** A premium, privacy-first Android home-screen personalization studio.  
> **Play Store Title (planned):** `Glasora: Glass Widgets`  
> **Package ID:** `com.liquidglass.widgets` · **Version:** `1.3.0` (`versionCode = 4`) · **Branch:** `feat/v1.3-personalization` (`9675326`, pending merge to `main`)  
> **SDK:** `minSdk 34` (Android 14) / `targetSdk 36` (Android 16) · **Widgets:** **35 native providers (frozen)**

---

## Download

| Build | Version | Package ID | Size | SHA-256 | Direct Download |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Glasora `v1.3` QA (`feat/v1.3-personalization`)** | `1.3.0` (`v1.3.0-qa1`) | `com.liquidglass.widgets` | `66,817,863` B | `03e12e15256d473da41dd02c3104a9773ad9bd94ae4cad19b9a317c426dd73c8` | [**Download Glasora-v1.3.0-qa1.apk**](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.3.0-qa1/Glasora-v1.3.0-qa1.apk) · [Release Page](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.3.0-qa1) |
| **Glasora `v1.2` RC1 (`main` baseline)** | `1.2.0` (`v1.2.0-rc1-qa`) | `com.liquidglass.widgets` | `66,342,727` B | `62489a898b440dd722e9def81dc6c2d1e7df71c0330cd498dba1d6fa8a70d698` | [**Download Glasora-v1.2.0-rc1-qa.apk**](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.2.0-rc1-qa/Glasora-v1.2.0-rc1-qa.apk) · [Release Page](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.2.0-rc1-qa) |

> **Install note:** QA APKs are **debug-signed (v2)** for sideload testing on Android 14+ (API 34+). No production `.aab` has been built because release signing secrets are not yet configured in GitHub Actions (enforced signing gate).  
> **Verification:** CI [`#51908815104`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51908815104) — `compileDebugKotlin` & `compileDebugUnitTestKotlin` `0` warnings, **`60/60` unit tests**, **`0` lint errors / `0` info / `198` warnings** (`0` new), `35` merged widget providers, `ACCESS_FINE_LOCATION` absent, `zipalign -c 4: OK`, `apksigner` v2 verified. Expanded emulator QA matrix [`#51908814608`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51908814608) — **API 34, 35, and 36 ALL PASS** (`aapt2`-verified `auto` ID, `35/35` receivers, `0` fatals, `0` ANRs).

---

## 0. What's New in `v1.3.0` (Advanced Personalization)

- **My Widgets 2.0 (`MyWidgetsScreen.kt`):** Full-screen instance manager with custom names, search, category filters, 4-tier inheritance pill, `DataState`/permission badges, refresh timestamps, **Refresh all**, **Duplicate & pin**, **Reset**, and honest launcher guidance.
- **4-Tier Multi-Instance Architecture (`ConfigHierarchy.kt`):** `INSTANCE_OVERRIDE` → `WIDGET_TYPE_DEFAULT` → `GLOBAL_THEME` → `APP_DEFAULT`; DataStore retained (no unnecessary Room). Extended `WidgetConfigActivity` with custom label, weather city label, Smart Contrast override, and Custom Card V2 template selector.
- **Glasora Smart Contrast (`SmartContrastEngine.kt`):** WCAG 2.1 luminance & adaptive scrim solver targeting `4.5:1` AA / `7.0:1` AAA (`192`-combo unit matrix passed), LRU-cached, zero extra permissions; fixed `ADAPTIVE` dark sapphire base and preserved `Dynamic` Material You accent in light palettes.
- **Glasora Collections (`GlasoraCollections.kt`, `CollectionsScreen.kt`):** 6 original setups (`Essential`, `Focus`, `Wellness`, `Midnight`, `Aurora`, `Arctic`), preview, apply appearance, guided pinning, save/duplicate/rename/delete custom, versioned JSON import/export.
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
- **Per-Instance Lifecycle & Caching:** Non-exported `WidgetPinReceiver` callback, orphan override pruning, `GlassBitmapCache` (`12 MB` LRU + `onTrimMemory`), and independent per-instance state for Tasks, Notes, Pomodoro (`elapsedRealtime` + completion worker), and Glasora Stack.
- **Live World Clock & SmartStack Glyph:** Native `<TextClock>` with `setTimeZone()` and accurate half-hour UTC offsets (`UTC+05:30`); dedicated quote glyph in SmartStack.
- **Non-Destructive Studio & Accessibility:** Scoped `StudioViewModel` with in-memory draft + **20-step Undo/Redo** + Discard, guarded bidirectional pager sync, `Dynamic` Material You accent fix, reactive `ContentObserver` reduced motion, `collectAsStateWithLifecycle()`, and `48dp` touch targets.

---

## 2. Core App Navigation & Screens

Glasora uses **4 primary bottom-navigation tabs** (`Home`, `Widgets`, `Studio`, `Wallpapers`) plus dedicated sub-screens and overlays:

| Screen / Route | Source | Functionality |
| :--- | :--- | :--- |
| **Cold-Start Splash** | `MainActivity.kt` | Renders branded `GlasoraSplash` until DataStore loads so onboarding never flashes erroneously on returning users. |
| **Onboarding** | `OnboardingScreen.kt` | 3-step **Quick setup** + optional **7-step full tour**. Persists completion atomically (`markOnboardingDone()`). |
| **Home Dashboard** | `HomePreviewScreen.kt` | Swipeable **4-widget Featured Carousel**, **Active theme card** with `System`/`Dark`/`Light` sliding-pill switcher, **Quick tools** grid, and **Recommended** widgets with `48dp` touch targets. |
| **Widget Library** | `WidgetLibraryScreen.kt` | Visual 2-column catalog of all **35 registered native widgets** with search, favorites, category chips, dynamic count, and quick pin. |
| **Widget Detail** | `WidgetDetailScreen.kt` | Swipeable multi-size carousel (`2×2`/`4×1`/`4×2`/`4×4`) inside a fixed `262dp` stage, material/backdrop chips, keyboard stepping, and pin CTA. |
| **Glasora Studio** | `GlassStudioScreen.kt` · `StudioViewModel.kt` | Non-destructive draft editor with **20-step Undo/Redo**, Discard banner, swipeable 8-material carousel, Before/After Compare, **Apply to all widgets**, **Per widget**, and 5 tabs (`Material`, `Optics`, `Layout`, `Blur`, `Presets`). |
| **Wallpapers** | `WallpaperGalleryScreen.kt` | Procedural mesh/aurora gallery with palette previews, favorites, **Set home**, and **Apply** matching theme. |
| **Glasora Themes** | `ThemeManagerScreen.kt` | Curated themes & saved custom presets with apply, save, rename, duplicate, delete, and QR/code sharing. |
| **Glasora Compose** | `ComposerScreen.kt` | Simulated 4-column layout planner clearly labeled as a planning canvas, with per-card Resize, Remove, and Pin. |
| **Glasora Stack** | `SmartStackScreen.kt` | Configures rotating slides (`‹ Prev` / `Next ›`), order, save, and pin (`SmartStackWidget`). |
| **Custom Builder** | `CustomBuilderScreen.kt` | No-code builder for **Custom Card** (`custom_builder`) with header kicker toggle, labels/values, live preview, tap action, and save/pin. |
| **Glasora Pro** | `GlasoraProScreen.kt` · `ProEntitlement.kt` | Play-policy-compliant tier overview (`FREE` vs planned `PRO` SKUs). Zero ads, zero fake payment bypasses, zero paywalls on existing widgets. |
| **Installed Widgets Sheet** | `InstalledWidgetsSheet.kt` | Lists placed home-screen instances across all 35 providers, supporting per-widget Studio style application. |
| **Per-Widget Configurator** | `WidgetConfigActivity.kt` | Validates `appWidgetId` ownership; configures **Glass Preset & Surface Finish overrides**, **Text Scale** (`90%/100%/110%`), **editable per-instance Tasks & Notes**, Flip/Minimal Date mode, Converter mode, Photo Frame album, Custom Quote, and Countdown Event. |
| **Permission Center** | `PermissionCenterScreen.kt` | Optional permission dashboard: **Approximate Location** (`ACCESS_COARSE_LOCATION` only), **Bluetooth Connect**, **Activity Recognition**, **Usage Access**, **Do Not Disturb Policy**, and **Modify System Settings**. |
| **Bedside Mode** | `StandByActivity.kt` · `StandByTileService.kt` | Ambient landscape nightstand clock with Extra Dim toggle and Quick Settings tile. |
| **Settings** | `SettingsScreen.kt` | Accordion-grouped preferences, atomic v2 JSON Import/Export, and local zero-PII Diagnostics report. |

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
| **Photo Frame** | `2×2 / 4×4` | Frosted squircle frame & rotation | Local · Photo Picker |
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
| **Glasora Stack** | `4×2` | Rotating stack (per-instance state, quote glyph, `DataState`) | Multi-source · Zero perms |
| **Tasks Checklist** | `2×2 / 4×2` | Interactive & editable per-instance 3-item checklist | Local · Zero perms |
| **Glass Notes** | `2×2 / 4×2` | Editable per-instance 3-note frosted deck | Local · Zero perms |
| **Pomodoro Focus** | `4×2` | Per-instance timer (`elapsedRealtime` + completion worker) | Local · Zero perms |
| **Agenda Shortcut** | `2×2 / 4×2` | Date card opening Calendar app | Local · Zero perms |
| **Expense Ring** | `4×2` | Daily budget ring with dynamic currency symbol | Local · Zero perms |
| **Media Controls** | `4×2` | Universal play, pause & skip keys | AudioManager · Zero perms |
| **Custom Card** | `2×2 / 4×2` | User-configured glass widget template | Builder template · Zero perms |

---

## 4. Optical Glass Engine & Design System

- **Engine:** `GlassStyleConfig.kt`, `LiquidGlassRenderer.kt`, `GlassBitmapCache.kt` (12 MB LRU + `onTrimMemory`), `FastStackBlur.kt`, `CanvasGaugeRenderer.kt`, `BitmapBudget.kt`. Zero WebViews.
- **8 Glass Materials:** `Adaptive`, `Clear`, `Frosted`, `Smoked`, `Crystal`, `Satin`, `Obsidian`, `Pearl`.
- **4 Surface Finishes:** `Crystal`, `Frosted`, `Satin`, `Obsidian`.
- **6 Accent Modes:** `Dynamic` (Material You wallpaper extraction), `Wallpaper auto`, `Mint`, `Blue`, `Cyan`, `Indigo`.
- **Prismatic UI Kit + Material 3 Expressive:** Graphite (`#11141E`), luminous mint (`#B8F3DF`), OFL variable fonts **Manrope** & **Roboto Flex** with license texts in `assets/licenses/`.
- **`21ar/open-ui` Motion + Reactive Reduced Motion:** `HorizontalPager` carousels (Pool `1649654424`) and sliding-pill `StudioSegmentedControl` (Cosmos `1463945321`), paired with `ContentObserver`-backed `rememberReducedMotion()` that reacts live to `ANIMATOR_DURATION_SCALE` changes without restarting the app.

---

## 5. Settings, Backup, Sharing & Diagnostics

- **Appearance, Widgets & Refresh, Weather & Location (coarse only / manual city), Regional Preferences, Bedside Mode, Permissions.**
- **Backup & Restore:** Hardened `v2` JSON export/import (`v1` compatible, `128 KB` / `100` preset caps, atomic single-transaction restore, Merge/Replace dialog) plus pure-Kotlin ISO/IEC 18004 QR Code preset sharing (`QrCodeGenerator.kt`).
- **Diagnostics & Report:** Local redacted report showing `DataState`, `locationKey` presence, `GlassBitmapCache` usage, orphan cleanup, permission flags, and Open-Meteo / Frankfurter / OFL attributions (zero PII).

---

## 6. Architecture, Privacy & Release Readiness

- **Stack:** Kotlin, Jetpack Compose, Material 3, Android `AppWidgetProvider` (`RemoteViews`), WorkManager, DataStore Preferences, Kotlinx Serialization, Open-Meteo (CC BY 4.0 / non-commercial free tier), Frankfurter / er-api.
- **Privacy:** Zero ads, zero analytics SDKs, zero account sign-in, no `ACCESS_FINE_LOCATION`, no background location, no storage permissions (Photo Picker only).
- **Still Pending Before Play Store Production:**
  1. Merge `stabilize/v1.2.0` into `main`.
  2. Configure release upload keystore secrets (`RELEASE_STORE_*`) and generate/verify a signed `.aab` (`bundleRelease`).
  3. Review Open-Meteo commercial licensing before monetizing.
  4. Physical-device & multi-launcher QA (drag-resize, multi-instance placement, TalkBack traversal, OEM battery/DND, reboot/timezone changes).
  5. Trademark & Play Store name check for *Glasora*, hosted HTTPS Privacy Policy URL, store graphics, and remaining `224` lint warnings.

---

## 7. Related Project Docs

- [`README.md`](README.md) · [`BRAND_GUIDELINES.md`](BRAND_GUIDELINES.md) · [`PRODUCT_ROADMAP.md`](PRODUCT_ROADMAP.md) · [`PROJECT_SUMMARY.md`](PROJECT_SUMMARY.md) · [`OPEN_UI_NIGHTLY.md`](OPEN_UI_NIGHTLY.md) · [`play_store/PLAY_STORE_LISTING.md`](play_store/PLAY_STORE_LISTING.md) · [`play_store/PRIVACY_POLICY.md`](play_store/PRIVACY_POLICY.md)

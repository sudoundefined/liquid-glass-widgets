# Glasora: Glass Widgets (Android 14+)

> *Your screen, in a new light.*  
> A premium, privacy-first Android home-screen personalization studio.

Formerly developed under the working title *Liquid Glass*, **Glasora** (`v1.2.0`, `versionCode = 3`) is a standalone, ad-free native Android 14+ (`minSdk = 34`, `compileSdk = 36`, `targetSdk = 36`) widget ecosystem with **35 native Kotlin `AppWidgetProvider` widgets** (zero WebViews), powered by a **Hybrid Optical Glass Engine**, **Prismatic UI Kit** (Manrope + Roboto Flex), and a **Material 3 Expressive Companion Studio**.

See [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md) for official brand identity, naming conventions, icon specifications, and the pre-release trademark verification notice.

## What's New in `v1.2.0` (Stabilization Release)

- **Honest data states everywhere:** Zero fabricated weather, currency, battery, RAM, storage, or hydration defaults; explicit `FRESH`, `STALE`, `UNAVAILABLE`, `ERROR`, and `PERMISSION_REQUIRED` states.
- **Privacy tightened:** `ACCESS_FINE_LOCATION` removed entirely — optional weather auto-location uses **`ACCESS_COARSE_LOCATION`** only, with full manual city search fallback.
- **Strict cache identity & background networking:** Weather caches key by resolved coordinates/city; widget refresh taps enqueue expedited WorkManager jobs instead of fetching HTTP in `BroadcastReceiver`.
- **Instance-scoped state & editing:** Independent per-widget state for Tasks, Notes, Pomodoro, and Glasora Stack; editable Tasks & Notes + Surface Finish override in `WidgetConfigActivity`; ownership validation for `appWidgetId`s; real launcher `WidgetPinReceiver` callback.
- **Security & atomic backups:** Size-capped, strictly validated `v2` JSON backup (`v1` compatible) with single-transaction atomic DataStore restore.
- **Android 15/16 readiness:** Safe DND/Auto-Rotate toggles (`ToggleResult`, zero background `startActivity` crashes), live `<TextClock>` World Clock with accurate half-hour UTC offsets, `GlassBitmapCache` (12 MB LRU + `onTrimMemory`), and reactive `ContentObserver` reduced motion.
- **Non-destructive Studio:** `StudioViewModel` holds an in-memory draft with **20-step Undo/Redo**, Discard, `48dp` touch targets, and `Dynamic` Material You accent fix.

## Product Naming

- **Glasora** — Main app & widget pack (`com.liquidglass.widgets`)
- **Glasora Studio** — Non-destructive optical material, blur, opacity, rim, Compare & 20-step Undo/Redo customizer
- **Glasora Compose** — Simulated 4-column home-screen layout planner
- **Glasora Stack** — Rotating multi-slide smart widget (independent per instance)
- **Glasora Themes** — Saved themes, presets, QR sharing & wallpaper-matched palettes
- **Glasora Bedside** — Landscape dim night clock & Quick Settings tile
- **Glasora Pro** — Reserved future tier naming (zero fake payment bypasses; all 35 widgets have free starter access)

## Build & Verify (Kotlin / Compose — API 36)

OFL variable fonts (**Manrope** and **Roboto Flex**) and licenses are bundled directly inside `app/src/main/res/font/` and `app/src/main/assets/licenses/`.

```bash
gradle testDebugUnitTest lintDebug assembleDebug
```

Install the debug QA build on an Android 14+ device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> **Note:** Production `.aab` builds (`bundleRelease`) require valid signing secrets (`RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`) and fail loudly if missing — debug keys are never used for production.

## Widget Lineup (35 Kotlin Providers)

- **Time & Date (4):** Analog Clock, Digital Pill Clock, World Clock (`TextClock` live zones), Flip Clock & Minimal Date
- **Weather (7):** Current Weather, Hourly Forecast (6h), 5-Day Forecast, UV & Air Quality, Sun & Moon Arc, Rain Radar, City Compare (`Open-Meteo` keyless API, configurable 2nd city)
- **System & Battery (5):** Battery Rings, Storage Gauge, RAM Monitor, Quick Toggles (API 35+ safe DND), Network Status (`ConnectivityManager` + `TrafficStats` delta)
- **Health & Lifestyle (6):** Step Counter (on-device `TYPE_STEP_COUNTER`), Water & Habit Tracker, Glass Photo Frame, Daily Quotes, Event Countdown, 4-7-8 Breathing
- **Smart Utility (5):** Interactive Glass Calculator, Screen Time (`UsageStatsManager`), Wi-Fi & Mobile Data Usage (`NetworkStatsManager`), Currency & Unit Converter, Shortcuts Dock
- **Productivity, Media, Smart & Custom (8):** Glasora Stack, Tasks Checklist (editable per widget), Glass Notes (editable per widget), Pomodoro Timer, Agenda Shortcut (zero-perm Calendar launch), Expense Ring (dynamic ISO currency), Media Player (zero-perm `AudioManager`), Custom Card (`CustomBuilderWidget` template + per-widget text scale)

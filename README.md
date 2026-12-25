# Glasora: Glass Widgets (Android 14+)

> *Your screen, in a new light.*  
> A premium, privacy-first Android home-screen personalization studio.

Formerly developed under the working title *Liquid Glass*, **Glasora** is a standalone, ad-free native Android 14+ (`minSdk = 34`, `compileSdk = 36`, `targetSdk = 36`) widget ecosystem with **34 distinct responsive Kotlin/Compose home-screen widgets** (**100% parity** with the Java sideload reference), powered by a **Hybrid Optical Glass Engine**, **Prismatic UI Kit** (Manrope + Roboto Flex), and a **Material 3 Expressive Companion Studio**.

See [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md) for official brand identity, naming conventions, icon specifications, and the pre-release trademark verification notice.

## Product Naming

- **Glasora** — Main app & widget pack
- **Glasora Studio** — Optical material, blur, opacity, rim, Compare & Undo/Redo customizer
- **Glasora Compose** — Simulated 4-column home-screen layout planner
- **Glasora Stack** — Rotating multi-slide smart widget
- **Glasora Themes** — Saved themes, presets, QR sharing & wallpaper-matched palettes
- **Glasora Bedside** — Landscape dim night clock & Quick Settings tile
- **Glasora Pro** — Reserved future tier naming

## Build & Verify (Kotlin / Compose — API 36)

OFL variable fonts (**Manrope** and **Roboto Flex**) and licenses are bundled directly inside `app/src/main/res/font/` and `app/src/main/assets/licenses/`.

```bash
gradle testDebugUnitTest lintDebug assembleDebug
```

Install the debug build on an Android 14+ device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> **Note:** Internal package ID (`com.liquidglass.widgets`), widget provider component identifiers, DataStore/SharedPreferences keys, and backup schemas are preserved for seamless upgrade compatibility.

## Widget Lineup (35 Kotlin Providers)

- **Time & Date (4):** Analog Clock, Digital Pill Clock, World Clock, Flip Clock & Minimal Date
- **Weather (7):** Current Weather, Hourly Forecast (6h), 5-Day Forecast, UV & Air Quality, Sun & Moon Arc, Rain Radar, City Compare (`Open-Meteo` keyless API, configurable 2nd city)
- **System & Battery (5):** Battery Rings, Storage Gauge, RAM Monitor, Quick Toggles, Network Status (`ConnectivityManager` + `TrafficStats` delta)
- **Health & Lifestyle (6):** Step Counter (on-device `TYPE_STEP_COUNTER`), Water & Habit Tracker, Glass Photo Frame, Daily Quotes, Event Countdown, 4-7-8 Breathing
- **Smart Utility (5):** Interactive Glass Calculator, Screen Time (`UsageStatsManager`), Wi-Fi & Mobile Data Usage (`NetworkStatsManager`), Currency & Unit Converter, Shortcuts Dock
- **Productivity, Media, Smart & Custom (8):** Glasora Stack, Tasks Checklist, Quick Notes, Pomodoro Timer, Agenda Shortcut (zero-perm Calendar launch), Expense Ring (dynamic ISO currency), Media Player (zero-perm `AudioManager`), Custom Card (`CustomBuilderWidget` template + per-widget text scale)

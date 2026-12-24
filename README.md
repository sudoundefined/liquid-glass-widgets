# Glasora: Glass Widgets (Android 14+)

> *Your screen, in a new light.*  
> A premium, privacy-first Android home-screen personalization studio.

Formerly developed under the working title *Liquid Glass*, **Glasora** is a standalone, ad-free native Android 14+ (`minSdk = 34`, `compileSdk = 36`, `targetSdk = 36`) widget ecosystem with **29 distinct responsive Kotlin/Compose home-screen widgets** (`34` in the Java sideload reference), powered by a **Hybrid Optical Glass Engine**, **Prismatic UI Kit** (Manrope + Roboto Flex), and a **Material 3 Expressive Companion Studio**.

See [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md) for official brand identity, naming conventions, icon specifications, and the pre-release trademark verification notice.

## Product Naming

- **Glasora** — Main app & widget pack
- **Glasora Studio** — Optical material, blur, opacity, rim & finish customizer
- **Glasora Compose** — Simulated 4-column home-screen layout planner
- **Glasora Stack** — Rotating multi-slide smart widget
- **Glasora Themes** — Saved themes, presets & wallpaper-matched palettes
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

## Widget Lineup (29 Kotlin Providers)

- **Time & Date (4):** Analog Clock, Digital Pill Clock, World Clock, Flip Clock & Minimal Date
- **Weather (5):** Current Weather, Hourly Forecast (6h), 5-Day Forecast, UV & Air Quality, Sun & Moon Arc (`Open-Meteo` keyless API)
- **System & Battery (4):** Battery Rings, Storage Gauge, RAM Monitor, Quick Toggles
- **Health & Lifestyle (5):** Step Counter (on-device `TYPE_STEP_COUNTER`), Water & Habit Tracker, Glass Photo Frame, Daily Quotes, Event Countdown
- **Smart Utility (4):** Interactive Glass Calculator, Screen Time (`UsageStatsManager`), Wi-Fi & Mobile Data Usage (`NetworkStatsManager`), Currency & Unit Converter
- **Productivity, Media & Smart (7):** Glasora Stack, Tasks Checklist, Quick Notes, Pomodoro Timer, Shortcuts Dock, Media Player (zero-perm `AudioManager`), Agenda Shortcut (zero-perm Calendar launch)

*Five additional Java-only widgets (`ExpenseRing`, `NetworkSpeed`, `Breathing`, `RainRadar`, `CityCompare`) remain tracked for v1.2 in [PRODUCT_ROADMAP.md](PRODUCT_ROADMAP.md).*

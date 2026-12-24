# Liquid Glass Widgets (Android 14+)

A standalone, ad-free native Android 14+ (`minSdk = 34`, `targetSdk = 35`) widget pack featuring **22 distinct responsive home-screen widgets** across 5 categories, rendered in an **Apple iOS 26 "Liquid Glass"** aesthetic with a **Hybrid Liquid Glass Engine** and a full **Jetpack Compose Companion Studio**.

## Build & Sideload

1. *(Optional)* Bundle open-source **Inter** TTF font weights:
   ```bash
   ./scripts/download_inter_fonts.sh
   ```
2. Build the debug APK and run unit tests (requires internet on first build to fetch Gradle/Maven dependencies):
   ```bash
   gradle testDebugUnitTest assembleDebug
   ```
3. Install on your connected Android 14+ device:
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

## Widget Pack Lineup (22 Providers)

- **Time & Date (4):** Analog Clock, Digital Pill Clock, World Clock, Flip Clock & Minimal Date (`4×2` / `2×2`)
- **Weather (5):** Current Weather, Hourly Forecast (6h), 5-Day Forecast (Apple-style gradient bars), UV & Air Quality, Sun & Moon Arc (`Open-Meteo` keyless API)
- **System & Battery (4):** Battery Rings (phone + BT accessories), Storage Gauge, RAM Monitor, Quick Toggles (Torch, DND, Ringer, Auto-Rotate, Internet Panel, BT Settings)
- **Health & Lifestyle (5):** Step Counter (Health Connect → `TYPE_STEP_COUNTER` fallback), Water & Habit Tracker (`+250ml` / `−250ml`), Glass Photo Frame, Daily Quotes, Event Countdown
- **Smart Utility (4):** Interactive Glass Calculator, Screen Time (`UsageStatsManager`), Wi-Fi & Mobile Data Usage (`NetworkStatsManager`), Currency & Unit Converter (`Frankfurter` + `open.er-api.com` fallback)

## Glass Modes & Blur Strategy

- **Adaptive Auto** (follows system light/dark mode)
- **Liquid Clear** (airy translucent Apple glass)
- **Smoked Dark** (obsidian translucent glass with crisp white specular rims)
- **Material You** (Android 14 dynamic wallpaper accent tinting)
- **Optional Wallpaper-Crop Frosted Blur:** Pick your wallpaper via the permission-free Android Photo Picker (or select one of 6 procedural aurora/mesh wallpapers) inside **Glass Studio**.

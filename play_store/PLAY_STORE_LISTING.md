# Google Play Store Listing & Asset Specs — Glasora (`v1.3.1`)

> **Brand Notice:** Working brand **"Glasora"** / **"Glasora: Glass Widgets"** is **pending owner approval** and pre-release trademark / Play Store title availability checks (IP India, USPTO, EUIPO, WIPO — Classes 9 & 42).  
> **Monetization Status:** `Glasora Pro` paid features are **disabled** (`LocalPreviewBillingBridge`, `isPlayBillingConnected = false`) until Open-Meteo commercial licensing and Google Play Billing are resolved.

---

## 1. Store Listing Copy

- **App Title (22 / 30 chars, pending approval):** `Glasora: Glass Widgets`
- **Short Description (74 / 80 chars):** `35 minimal glassmorphic widgets with live studio, wallpapers & QR presets.`
- **Tagline:** `Your screen, in a new light.`
- **Category:** Personalization
- **Contains Ads:** No
- **In-App Purchases:** No *(paid features disabled in `v1.3.1`)*

### Full Description

```text
Your screen, in a new light.

Glasora is a privacy-first, ad-free Android 14+ home-screen personalization studio featuring 35 thoughtfully crafted glassmorphic widgets — built with native performance, Material You dynamic color, and crisp Manrope & Roboto Flex typography.

WHY GLASORA
• Zero ads, zero account, zero tracking — your presets, collections, notes, and layouts stay on your device.
• Approximate location only (optional) — no precise GPS or background location permission requested.
• Native Android widgets with honest live/stale/offline states, Smart Contrast protection, bounded bitmap caching, and low battery impact.
• System-matched corner radii, adaptive light/dark themes, and graceful fallback optics.

35 WIDGETS ACROSS 7 CATEGORIES
• Time & Date (4): Analog Clock, Digital Pill Clock, World Clock (live TextClock zones), Flip Clock & Minimal Date
• Weather (7): Current Weather (verified multi-city per widget), Hourly Forecast, 5-Day Forecast, UV & Air Quality, Sun & Moon Arc, Rain Radar, City Compare (dual-city live weather)
• System & Battery (5): Battery Rings, Storage Gauge, RAM Monitor, Quick Toggles (Android 15+ safe DND), Network Status
• Health & Lifestyle (6): Step Counter (on-device sensor), Water & Habit Tracker, Photo Frame, Daily Quotes, Event Countdown, 4-7-8 Breathing
• Smart Utility (5): Interactive Calculator, Screen Time, Data Usage, Currency & Unit Converter, Shortcuts Dock
• Productivity, Media & Smart (8): Glasora Stack, Tasks Checklist (editable per widget), Glass Notes (editable per widget), Pomodoro Focus, Agenda Shortcut, Expense Ring (dynamic currency), Media Controls, Custom Builder 2.0 Card

POWERFUL COMPANION STUDIO
• Glasora Studio — Non-destructive draft editor with 20-step Undo/Redo, Before/After compare, 8 glass materials, 4 surface finishes, Smart Contrast, opacity, blur, rounding, accents, and wallpaper calibration.
• My Widgets 2.0 — Manage placed instances with custom names, search, category filters, inheritance pills, split refresh timestamps, and safe Duplicate & pin.
• Glasora Collections — 6 curated setups (Essential, Focus, Wellness, Midnight, Aurora, Arctic) plus custom JSON import/export and separate glass theme vs system wallpaper application.
• Custom Builder 2.0 — Multi-template native block editor (Text, Date, Time, Icon, Image, Progress, Battery, Weather, Countdown) with H/V layouts, alignment, typography, and safe tap actions.
• Mesh Wallpaper Studio — Interactive draggable gradient nodes, Photo Picker color extraction, SAF PNG export, and matched glass themes.
• Glasora Compose & Stack — Plan 4-column layouts and configure rotating multi-slide widgets (independent per instance).
• Glasora Themes & QR Sharing — Save presets, export/import validated atomic JSON backups (v3, v1–v2 compatible), and share looks via scannable QR codes.
• Glasora Bedside — Landscape dim night clock with Quick Settings tile.
• Diagnostics & Redacted Report — One-tap local health check with zero personal data.
```

PERMISSIONS (ALL OPTIONAL)
Every permission is optional and requested only when you turn on the related widget: Approximate Location (optional auto weather city — manual city search needs zero permission), Bluetooth Connect (paired accessory battery), Activity Recognition (hardware step counter), Usage Access (Screen Time & Data Usage), Do Not Disturb / Modify System Settings (Quick Toggles), and Android Photo Picker (Photo Frame / wallpaper blur).

THIRD-PARTY DATA ATTRIBUTION
Weather & Air Quality data by Open-Meteo.com (CC BY 4.0) & CAMS ENSEMBLE.
Rates By Exchange Rate API (open.er-api.com) & Frankfurter (MIT / ECB reference rates).
Typography: Manrope & Roboto Flex (SIL Open Font License 1.1).
```

---

## 2. Visual Asset Specifications

| Asset | Dimensions / Format | Status | Notes |
| :--- | :--- | :--- | :--- |
| **App Icon (Play Store)** | `512 × 512` PNG, 32-bit, no transparency (`<= 1 MB`) | **Ready** | `play_store/glasora_icon_512.png` (`233,893` B). |
| **Adaptive Launcher Icon** | `108 × 108dp` fg/bg/monochrome | **Ready** | Bundled in `res/mipmap-anydpi-v26/`. |
| **Feature Graphic** | `1024 × 500` PNG/JPEG (`<= 15 MB`), no border/alpha | **Pending (Design)** | Showcase 3–4 hero glass widgets (Weather, Digital Pill, Battery Rings, Stack) on Graphite `#11141E` + subtle aurora rim, tagline *"Your screen, in a new light."* |
| **Phone Screenshots** | 2–8 screenshots, `1080 × 2400` (9:20) PNG/JPEG | **Pending (Real Device)** | Recommended set: (1) Home screen showcase w/ widgets, (2) Glasora Studio live draft + Undo/Redo, (3) Widget Library catalog (35 widgets), (4) Widget Detail multi-size carousel, (5) Wallpapers & Themes, (6) Per-widget Tasks/Notes config, (7) Bedside Mode, (8) Permission Center / Privacy. |
| **Tablet / Foldable Screenshots** *(optional)* | `1600 × 2560` or 16:9 / 9:16 | **Optional** | Capture after phone launch if targeting large screens. |

---

## 3. Google Play Data Safety Declaration (Code-Verified)

| Question / Data Type | Declaration | Code Evidence |
| :--- | :--- | :--- |
| **Does your app collect or share user data?** | **Yes — Approximate Location (ephemeral only, optional)** | `ACCESS_COARSE_LOCATION` read only when `useGpsLocation == true` in `WeatherRepository.kt`, sent directly via HTTPS to `api.open-meteo.com` / `air-quality-api.open-meteo.com`. Not sent to developer servers. |
| **Location — Precise** | **Not collected / Not shared** | `ACCESS_FINE_LOCATION` removed; enforced by CI guard. |
| **Location — Approximate** | **Collected: No (ephemerally processed)** / **Shared: No** *(verify Play's third-party service-provider nuance before submitting)*; **Purpose:** App functionality (weather forecasts); **Optional:** Yes (manual city search needs zero permission). | `WeatherRepository.kt` sends coarse lat/lon over HTTPS only; no advertising/analytics SDKs exist. |
| **Health & Fitness (Steps)** | **Not collected / Not shared** (on-device only) | `StepRepository.kt` uses hardware `Sensor.TYPE_STEP_COUNTER` stored locally in DataStore; Health Connect removed. |
| **Financial info (Expense Ring)** | **Not collected / Not shared** (manual local entry only) | Local DataStore only; `CurrencyRepository.kt` sends only 3-letter ISO currency codes (e.g., `USD`/`EUR`). |
| **Photos / Videos** | **Not collected / Not shared** (on-device only) | Android Photo Picker (`PickVisualMedia`); zero broad storage permissions. |
| **App activity / Installed apps (`PACKAGE_USAGE_STATS`)** | **Not collected / Not shared** (on-device only) | `ScreenTimeWidget` / `DataUsageWidget` read system stats locally only. |
| **Device or other IDs / Contacts / Accounts** | **Not collected / Not shared** | Zero analytics/ad SDKs, zero sign-in, zero `AdvertisingId`. |
| **Encrypted in transit?** | **Yes** | `usesCleartextTraffic="false"` + `network_security_config.xml`. |
| **Data deletion mechanism?** | Clear app storage / uninstall (no accounts or developer servers). | Local DataStore only. |

---

## 4. Health Apps Declaration (Google Play Policy)

- **Does your app access Health Connect?** **No** (`androidx.health.connect` and `READ_STEPS` are completely removed).
- **Selected Health Category (Play Console):** **Activity & Fitness** *(for on-device `TYPE_STEP_COUNTER` Step Counter widget and local manual Water & Habit tracker; `4-7-8 Breathing` is a simple local visual cue — **not** a medical device or clinical feature)*.
- **Medical / Diagnostic / Clinical Claims:** **None.** Clearly disclose in Play Console that Glasora is a general lifestyle/personalization widget app with no cloud health storage or medical claims.

---

## 5. Target Audience & Content Rating

- **Target Age:** 13+ / General Audience (no UGC, no chat, no gambling, no ads, no real-money transactions).
- **Special Declarations NOT used:** Health Connect, `ACCESS_FINE_LOCATION`, Background Location, `QUERY_ALL_PACKAGES`, Broad Storage (`READ_EXTERNAL_STORAGE`/`MANAGE_EXTERNAL_STORAGE`), SMS/Call Log, Accessibility Service, Notification Listener, Custom Foreground Service, Media Projection.

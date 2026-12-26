# Privacy Policy — Glasora: Glass Widgets

**Effective Date:** December 26, 2026  
**App Name:** Glasora (`Glasora: Glass Widgets`)  
**Package ID:** `com.liquidglass.widgets`  
**Contact Email:** *[REPLACE WITH YOUR SUPPORT EMAIL BEFORE PUBLISHING]*

## 1. Summary

Glasora is a privacy-first, ad-free Android 14+ home-screen personalization studio and widget pack.

- **No account required.**
- **No ads, ad SDKs, or behavioral tracking.**
- **No developer-operated servers or cloud analytics.**
- **No precise GPS (`ACCESS_FINE_LOCATION`) or background location permissions.**
- **Preferences, presets, notes, tasks, expense entries, photos, and widget configurations stay locally on your device.**

## 2. Information Accessed & How It Is Used

All sensitive permissions are **optional** and requested only if you enable the related widget feature:

| Permission | Feature | Where Data Goes |
| :--- | :--- | :--- |
| **Approximate Location** (`ACCESS_COARSE_LOCATION` only) | Optionally auto-detecting your city for Weather, AQI, Rain Radar, Sun/Moon, and City Compare widgets. *(Optional — manual city search works with zero location permission. `ACCESS_FINE_LOCATION` and background location are **not** requested.)* | Coarse latitude and longitude are sent ephemerally over HTTPS directly to Open-Meteo (`api.open-meteo.com` / `air-quality-api.open-meteo.com`) to fetch forecasts. Coordinates are **not** sent to the developer or stored by third-party ad networks. |
| **Bluetooth Connect** (`BLUETOOTH_CONNECT`) | Reading battery levels of paired accessories in the Battery Rings widget. | Stays on-device only. |
| **Activity Recognition** (`ACTIVITY_RECOGNITION`) | Counting daily steps using the hardware `TYPE_STEP_COUNTER` sensor in the Step Counter widget. *(No Health Connect permission is requested.)* | Stays on-device only. |
| **Usage Access** (`PACKAGE_USAGE_STATS`) | Showing daily Screen Time and Wi-Fi/mobile Data Usage inside those respective widgets. | Stays on-device only. |
| **Do Not Disturb Policy** (`ACCESS_NOTIFICATION_POLICY`) | Toggling DND from the Quick Toggles widget (Android 15+ Modes/Zen restrictions respected). | System control only; no notification content is read. |
| **Modify System Settings** (`WRITE_SETTINGS`) | Toggling auto-rotate from the Quick Toggles widget. | System control only. |
| **Selected Photos** (Android Photo Picker — zero broad storage permission) | Displaying chosen images in the Photo Frame widget or calibrating wallpaper blur. | Stays on-device only. |
| **Set Wallpaper / Boot Completed / Internet / Network State** | Applying generated wallpapers, restoring widgets/timers after reboot, checking connectivity, and fetching weather or currency rates. | Network calls go only to the keyless public endpoints listed below. |
| **Library-Merged WorkManager Permissions** (`WAKE_LOCK`, `FOREGROUND_SERVICE`) | Merged automatically by AndroidX WorkManager (`work-runtime-ktx`) solely for scheduled background sync jobs (weather, currency, steps, Pomodoro completion). No custom foreground service is declared by Glasora. | System scheduling only. |

## 3. Third-Party Public Data Endpoints & Attribution

When connected to the internet and using weather, city search, or currency widgets, the app makes direct HTTPS requests (no API keys, no user IDs, `User-Agent: Glasora/1.2.0`) to:

- **Open-Meteo Weather, Air Quality & Geocoding** *(CC BY 4.0 — note: free tier is non-commercial; review commercial licensing before monetized Play Store launch)*: `https://api.open-meteo.com`, `https://air-quality-api.open-meteo.com`, `https://geocoding-api.open-meteo.com`
- **Public Exchange Rates:** `https://api.frankfurter.app` (fallback: `https://open.er-api.com`)

These providers receive standard HTTP request metadata (such as IP address and requested coordinates/city/currency pair) under their own privacy policies.

## 4. Data Storage, Backups, Diagnostics & Deletion

- **Local Storage:** Settings, presets, notes, tasks, hydration, expenses, and per-widget overrides are stored in Android DataStore on your device.
- **Export / Backup & QR Sharing:** Versioned JSON exports (`v2`, backward-compatible with `v1`) and QR preset codes contain only visual/settings data you explicitly choose to share or save. Imports are strictly validated and applied atomically.
- **Diagnostics Report:** The redacted diagnostics report generated inside Settings is created locally on-device and never includes GPS coordinates, tokens, or personal data. It is only copied if you tap **Copy**.
- **Data Deletion:** You may clear app data or uninstall **Glasora** at any time in Android Settings to remove all locally stored data immediately.

## 5. Children's Privacy

Glasora does not knowingly collect personal information from children under 13 (or the applicable age of digital consent in your region).

## 6. Changes to This Policy

Updates to this Privacy Policy will be published at this URL with a revised effective date.

## 7. Contact

If you have questions about this Privacy Policy, contact: *[REPLACE WITH YOUR SUPPORT EMAIL BEFORE PUBLISHING]*

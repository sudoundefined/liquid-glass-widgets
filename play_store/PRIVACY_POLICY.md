# Privacy Policy — Glascend: Glass Widgets *(Working Brand — Pending Owner Approval)*

**Draft updated:** January 2, 2027 (not yet effective)
**Working App Name:** Glascend (`Glascend: Glass Widgets` — pending final trademark & owner approval)
**Package ID:** `com.liquidglass.widgets`  
**Version:** `1.4.4-hotfix.4` candidate (`versionCode = 20`)
**Contact Email:** *[REPLACE WITH YOUR SUPPORT EMAIL BEFORE PUBLISHING]*

## 1. Summary

Glascend is a privacy-first, ad-free Android 14+ home-screen personalization studio and widget pack.

- **No account required.**
- **No ads, ad SDKs, or behavioral tracking.**
- **No developer-operated servers or cloud analytics.**
- **No precise GPS (`ACCESS_FINE_LOCATION`) or background location permissions.**
- **No Health Connect permission or cloud health sync.**
- **Paid features (`Glascend Pro`) are currently disabled** — zero in-app purchases or payment collection in the `v1.4.4-hotfix.4` candidate.
- The app stores widget settings and personal entries on your device. You control exports, sharing and Android device transfer. Weather and exchange-rate providers receive the requests described below.

## 2. Information Accessed & How It Is Used

Permissions are optional. During setup you can allow approximate location for weather and, if supported, physical activity for steps. Nearby devices is a separate choice. You may skip all requests and review them later in Settings.

| Permission | Feature | Where Data Goes |
| :--- | :--- | :--- |
| **Approximate Location** (`ACCESS_COARSE_LOCATION` only) | Optionally auto-detecting your area for Weather, Hourly/5-Day Forecast, UV/AQI, Rain Radar, Sun/Moon, and City Compare widgets. *(Optional — verified manual city search requires zero location permission. `ACCESS_FINE_LOCATION` and background location are **not** requested.)* | Approximate coordinates (or coordinates of a manually selected city) are sent over HTTPS directly to Open-Meteo for forecasts; resolved coordinates can be cached on-device. Provider retention and processing are governed by its own terms and privacy policy; no ephemeral-processing exemption is asserted. Coordinates are **not** sent to the developer, stored on developer servers, or used for ads/profiling. |
| **Bluetooth Connect** (`BLUETOOTH_CONNECT`) | Reading battery levels and display names of paired accessories in the Battery Rings widget. | Processed strictly on-device. |
| **Activity Recognition** (`ACTIVITY_RECOGNITION`) | Counting daily steps using the on-device hardware `TYPE_STEP_COUNTER` sensor in the Step Counter widget. *(No Health Connect permission is requested.)* | Processed strictly on-device. |
| **Usage Access** (`PACKAGE_USAGE_STATS`) | Showing daily Screen Time (top 3 apps) and Wi-Fi/mobile Data Usage inside those respective widgets. | Processed strictly on-device. |
| **Do Not Disturb Policy** (`ACCESS_NOTIFICATION_POLICY`) | Toggling DND from the Quick Toggles widget (Android 15+ Modes/Zen restrictions respected). | System control only; no notification content is read. |
| **Modify System Settings** (`WRITE_SETTINGS`) | Toggling auto-rotate from the Quick Toggles widget. | System control only. |
| **Selected Photos** (Android Photo Picker — zero broad storage permission) | Displaying chosen images in the Photo Frame, Custom Builder 2.0, local mesh color extraction, or wallpaper blur calibration. Decoded locally via `SafeImageDecoder` (`content://`-only, bounded dimensions). | Processed strictly on-device. |
| **Set Wallpaper / Boot Completed / Internet / Network State** | Explicitly applying generated wallpapers (Collections / Wallpaper Studio), restoring widgets/timers/step carry-over after reboot, checking connectivity, and fetching weather or currency rates. | Network requests go only to the keyless public endpoints listed in Section 3. |
| **Library-Merged WorkManager Permissions** (`WAKE_LOCK`, `FOREGROUND_SERVICE`) | Merged automatically by AndroidX WorkManager (`work-runtime-ktx`) solely for scheduled background sync jobs (weather, currency, step refresh, Pomodoro completion). No custom foreground service is declared by Glascend. | System scheduling only. |

## 3. Third-Party Public Data Endpoints, Licensing & Attribution

When connected to the internet and using weather, city search, or currency widgets, the app sends direct HTTPS requests (no API keys, no user identifiers, `User-Agent: Glascend/<version>`) to:

1. **Open-Meteo — Weather, Air Quality & Geocoding**
   - Endpoints: `https://api.open-meteo.com`, `https://air-quality-api.open-meteo.com`, `https://geocoding-api.open-meteo.com`
   - License & Terms: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) · [Open-Meteo Licence](https://open-meteo.com/en/licence) · [Terms](https://open-meteo.com/en/terms)
   - Attribution: *"Weather & Air Quality data by Open-Meteo.com (CC BY 4.0). Air Quality data powered by CAMS ENSEMBLE. This app is not affiliated with or endorsed by Open-Meteo."*
   - **Commercial Status:** Open-Meteo's free tier is **non-commercial only** (`<10,000` calls/day, `<5,000`/hour, `<600`/min). A commercial Open-Meteo subscription (`customer-api.open-meteo.com`) or alternative weather provider is required before commercial monetization.

2. **Frankfurter — Primary Exchange Rates**
   - Endpoint: `https://api.frankfurter.dev/v1/latest`
   - License & Terms: MIT (source) · Free for commercial & non-commercial use; request processing and retention must be checked against the current hosted-service privacy terms. Reference rates from central banks including ECB remain subject to each source's citation terms (*ECB cited where applicable*).

3. **ExchangeRate-API (Open Access) — Fallback Exchange Rates**
   - Endpoint: `https://open.er-api.com`
   - License & Terms: [Open Access Docs](https://www.exchangerate-api.com/docs/free) — free for personal or commercial currency conversion; **redistribution prohibited**; **attribution required**.
   - Attribution: *"Rates By [Exchange Rate API](https://www.exchangerate-api.com)."*

4. **Typography**
   - **Manrope** and **Roboto Flex** variable fonts under **SIL Open Font License 1.1** (license texts bundled at `assets/licenses/MANROPE_OFL.txt` and `assets/licenses/ROBOTOFLEX_OFL.txt`).

These API providers receive standard HTTP request metadata (such as IP address, `User-Agent`, and requested coordinates/city/currency codes) under their own privacy policies.

## 4. Data Storage, Backups, Diagnostics & Deletion

- **Local Storage:** Settings, presets, custom collections, Builder V2 templates, custom mesh specs, notes, tasks, hydration logs, expense entries, step carry-over, and per-widget overrides are stored locally in Android DataStore.
- **Export / Backup & QR Sharing:** Versioned JSON backups (`v3`, backward-compatible with `v1`–`v2`) may include the stored personal content described above when you choose to export. Portable widget profiles default to appearance only and may include supported personal content if enabled. QR preset codes contain visual preset settings. Android cloud backup excludes the main preferences file, but device-to-device transfer rules may allow it. Photo URI access may need to be granted again after transfer. Review exports before sharing. Imports are size-capped (`256 KB`), strictly validated (including `content://`-only image URI checks), and applied atomically.
- A style pack contains appearance settings, widget types, text sizes and any custom gradient colors and positions. It excludes widget IDs, photos, tasks, notes and locations. If you select the Custom Card option, the file can contain text you wrote, including personal details. Review the file before sharing it. Android saves it to the location you choose, which may be a cloud provider.
- Android backup rules exclude the main preferences file and cached media art from cloud backup. Android device-to-device transfer can copy preferences. Media art is excluded from that transfer.
- **Diagnostics Report:** Generated locally on-device with redacted fields; raw network error text and weather coordinates are not included in the report; review the contents before copying or sharing.
- **Data Deletion:** Clear app storage or uninstall **Glascend** to remove its local app data. User-exported files, OS backups and copies shared with others may remain separately.

## 5. Health & Fitness Data Statement

- **Step Counter:** Reads hardware `Sensor.TYPE_STEP_COUNTER` locally only.
- **Water & Habit Tracker:** Stores manual hydration taps locally only.
- **4-7-8 Breathing:** Local timed visual breathing cue only (not a medical device).
- None of these features collect, transmit, or share health/fitness data off-device, and **Health Connect is not used**.

## 6. Children's Privacy

Glascend does not knowingly collect personal information from children under 13 (or the applicable age of digital consent in your region).

## 7. Changes to This Policy

Updates to this Privacy Policy will be published at this URL with a revised effective date.

## 8. Contact

If you have questions about this Privacy Policy, contact: *[REPLACE WITH YOUR SUPPORT EMAIL BEFORE PUBLISHING]*

# Google Play Store Listing & Release Checklist — Glasora

> **Before Publishing — Required Manual Actions:**
> 1. **Trademark & Play Title Check:** Verify **"Glasora"** and **"Glasora: Glass Widgets"** on IP India, USPTO, EUIPO, WIPO Global Brand Database (Classes 9 & 42), and Google Play Store.
> 2. **Host Privacy Policy:** Replace the placeholder email in `PRIVACY_POLICY.md`, publish it at a public HTTPS URL (e.g., GitHub Pages), and enter that URL in Play Console.
> 3. **Production Upload Keystore:** Generate an upload keystore locally, add `RELEASE_STORE_FILE` (base64/path in CI), `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD` secrets in GitHub Actions, and tag `v1.0.0` (non-`-qa`) to produce a signed `.aab`.
> 4. **Phone Screenshots & Feature Graphic:** Capture real device screenshots (`1080×2400` or similar, 2–8 phone screenshots) + a `1024×500` feature graphic showcasing actual Glasora widgets.
> 5. **Physical Device QA & Closed Testing:** Complete multi-launcher smoke QA and Google Play's **12-tester × 14-day** closed testing requirement (for personal developer accounts).

---

## 1. Store Listing Copy

- **App Title (22 / 30 chars):**
  `Glasora: Glass Widgets`

- **Short Description (74 / 80 chars):**
  `35 minimal glassmorphic widgets with live studio, wallpapers & QR presets.`

- **Tagline:**
  `Your screen, in a new light.`

- **Category:** Personalization  
- **Contains Ads:** No  
- **In-App Purchases:** No *(until live Play Billing SKUs are connected for optional future Glasora Pro expansion)*  
- **Icon Ready:** `play_store/glasora_icon_512.png` (`512 × 512` PNG)

- **Full Description:**

```text
Your screen, in a new light.

Glasora is a privacy-first, ad-free Android 14+ home-screen personalization studio featuring 35 thoughtfully crafted glassmorphic widgets — built with native performance, Material You dynamic color, and crisp Manrope & Roboto Flex typography.

WHY GLASORA
• Zero ads, zero account, zero tracking — your presets, notes, and layouts stay on your device.
• Native Android widgets designed for smooth performance and low battery impact.
• System-matched corner radii, adaptive light/dark themes, and graceful fallback optics.

35 WIDGETS ACROSS 7 CATEGORIES
• Time & Date (4): Analog Clock, Digital Pill Clock, World Clock, Flip Clock & Minimal Date
• Weather (7): Current Weather, Hourly Forecast, 5-Day Forecast, UV & Air Quality, Sun & Moon Arc, Rain Radar, City Compare (dual-city live weather)
• System & Battery (5): Battery Rings, Storage Gauge, RAM Monitor, Quick Toggles, Network Status
• Health & Lifestyle (6): Step Counter (on-device sensor), Water & Habit Tracker, Photo Frame, Daily Quotes, Event Countdown, 4-7-8 Breathing
• Smart Utility (5): Interactive Calculator, Screen Time, Data Usage, Currency & Unit Converter, Shortcuts Dock
• Productivity, Media & Smart (8): Glasora Stack, Tasks Checklist, Glass Notes, Pomodoro Focus, Agenda Shortcut, Expense Ring (dynamic currency), Media Controls, Custom Builder Card

POWERFUL COMPANION STUDIO
• Glasora Studio — Customize 8 glass materials, 4 surface finishes, opacity, blur, rounding, accents, wallpaper calibration, Undo/Redo, and Before/After compare.
• Custom Builder — Design your own widget card with live clock, date, battery, cached weather, saved note, or custom text plus configurable tap actions and per-widget text scale (90% / 100% / 110%).
• Glasora Compose — Plan a 4-column home screen layout before pinning widgets to your launcher.
• Glasora Stack — Combine rotating cards inside one sleek 4×2 widget.
• Glasora Themes & QR Sharing — Save presets, export/import full JSON backups, and share looks via scannable QR codes.
• Glasora Bedside — Landscape dim night clock with Quick Settings tile.
• Diagnostics & Redacted Report — One-tap local health check with zero personal data.

PERMISSIONS (ALL OPTIONAL)
Every permission is optional and requested only when you turn on the related widget: Location (auto weather city), Bluetooth Connect (paired accessory battery), Activity Recognition (hardware step counter), Usage Access (Screen Time & Data Usage), Do Not Disturb / Modify System Settings (Quick Toggles), and Android Photo Picker (Photo Frame / wallpaper blur). Manual city entry works without location access.
```

---

## 2. Google Play Data Safety Questionnaire Guide

> Verify these answers against your final signed `.aab` before submitting:

- **Does your app collect or share any of the required user data types?**
  - **Location (Approximate / Precise — optional):** Sent **ephemerally** over HTTPS directly from the device to Open-Meteo solely to return weather/AQI forecasts when the user enables GPS weather. **Not** collected on developer servers, **not** used for ads/analytics/profiling. *(Declare ephemeral processing accurately per Google Play's Data Safety guidance.)*
  - **All other permissions (Bluetooth, Activity Recognition, Usage Access, Photo Picker, DND, Write Settings):** Processed **strictly on-device**; never transmitted off the device.
- **Is data encrypted in transit?** Yes (HTTPS enforced via `network_security_config.xml`).
- **Do you provide a way for users to request data deletion?** All data is stored locally; users can clear app storage or uninstall at any time. No developer-side accounts or servers exist.
- **Independent security review / Ads / Accounts:** No account creation, no ads, no third-party analytics SDKs.

---

## 3. Target Audience & Content Rating Notes

- **Target Age:** 13+ / General Audience (no user-generated public content, no chat, no gambling, no ads, no financial transactions — Expense Ring is a local manual counter only).
- **Special Declarations:**
  - **Health Connect:** **NOT used** (removed for v1.0).
  - **QUERY_ALL_PACKAGES:** **NOT used**.
  - **Foreground Service / Media Projection / Accessibility:** **NOT used** (Media Controls use zero-permission `AudioManager` media key dispatch).
  - **Broad Storage Permissions:** **NOT used** (uses Android Photo Picker & SAF).

# Glascend: Glass Widgets (Android 14+)

> **Branding PR #17 (CI & upgrade verified; pending review/merge):** Glascend: Glass Widgets · *Elevate your everyday.* · `v1.4.1` (`versionCode = 9`), based on `main` @ `c6d5a7c` (PR #16). [Brand guidelines](BRAND_GUIDELINES.md).

> *Elevate your everyday.*
> A premium, privacy-first Android home-screen personalization studio.

Formerly *Liquid Glass* and *Glasora*, **Glascend** is a standalone, ad-free native Android 14+ (`minSdk = 34`, `compileSdk = 36`, `targetSdk = 36`) widget ecosystem with **35 native Kotlin `AppWidgetProvider` widgets** (zero WebViews), powered by a **Hybrid Optical Glass Engine**, **Prismatic UI Kit** (Manrope + Roboto Flex), and a **Material 3 Expressive Companion Studio**.

- **Verified `v1.4.1` Branding Candidate (PR #17 @ `0e0b7c7`):** [Matrix + Upgrade Run `#52333632260`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52333632260) — **`96/96` Android tests**, **`14/14` Python tests**, **`201` lint warnings / `0` errors**, **`35` providers**, **`16 KB` ZIP/ELF OK**, **API 34/35/36 `BOUND_WIDGET_HOST=PASS`** & **`HISTORICAL_UPGRADE=PASS`** (`v1.4.0` code `8` → `v1.4.1` code `9`, same stable QA cert `589a65cb…a7dc`). Named CI artifact: **`Glascend-v1.4.1-qa1`** (`18066576792`, `67,689,172` B, SHA-256 `33066ce1aa947f8896ee892ea490787d95855ea4e00b471a4880f100851e793c`).
- **Latest Published QA Pre-release (`v1.4.0-qa1`):** [**Glasora-v1.4.0-qa1.apk**](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.4.0-qa1/Glasora-v1.4.0-qa1.apk) · [Release Notes](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.0-qa1) *(stable QA-signed sideload only, cert `589a65cb…a7dc`; `v1.4.1-qa1` tag awaits PR #17 merge & approval)*
- **Brand Guidelines:** [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md) *(pre-release trademark & Play Store name availability check pending)*
- **Full Summaries:** [V140_MERGE_FINDINGS_AND_NEXT_STEPS.md](V140_MERGE_FINDINGS_AND_NEXT_STEPS.md) · [V140_ARCHITECTURE_HANDOFF.md](V140_ARCHITECTURE_HANDOFF.md) · [STABILIZATION_HANDOFF.md](STABILIZATION_HANDOFF.md) · [PROJECT_SUMMARY.md](PROJECT_SUMMARY.md) · [PRODUCT_SUMMARY.md](PRODUCT_SUMMARY.md) · [PRODUCT_ROADMAP.md](PRODUCT_ROADMAP.md) · [CHANGELOG.md](CHANGELOG.md)

## Architecture and performance (`v1.4.0`, PR #15 merged @ `1926ade`)

Portable per-instance profiles (appearance by default; optional supported personal content), exact striped render cache keys, lower blur allocations, and preference-flow deduplication. See [V140_MERGE_FINDINGS_AND_NEXT_STEPS.md](V140_MERGE_FINDINGS_AND_NEXT_STEPS.md) and [V140_ARCHITECTURE_HANDOFF.md](V140_ARCHITECTURE_HANDOFF.md).

- **Verified (post-merge `main` @ `1926ade`):** [`#51965230472`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51965230472) — **`94/94` Android unit tests**, **`194` lint warnings / `0` errors**, **`35` providers**, **`zipalign -c -P 16 4 and native ELF: OK`**, artifact **`Glasora-v1.4.0-qa1`** (`17919245834`, `67,180,264` B, SHA-256 `b891ac4bc8d44f9a28e3d273de1483c9dc012f6b16a1e9179a9ec17628133ec7`, ephemeral debug cert).
- **Verified (matrix @ `7342e23`):** [`#51962158621`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962158621) (`workflow_dispatch`, `run_emulator=true`) — **`7/7` Python tests**, API 34/35/36 **`BOUND_WIDGET_HOST=PASS`** (`35` bindings, `35` resizes, `1` duplicate clock, `0` fatals, `0` ANRs, `PAGE_SIZE=4096`). Named artifact: **`Glasora-v1.4.0-qa1`** (`17917871083`, `67,180,264` B, SHA-256 `142d638a5d4d7227987d687b7356523ff8f10e8ee65dc462e823a8e6ade9c1c3`, ephemeral debug cert).
- **Still pending:** Stable QA signing secrets / release tag, historical upgrade test (`NOT_RUN`), production `.aab`, screenshot pixel-contrast review, benchmarks, and physical-device / Play Store prerequisites.

See [RELEASE_READINESS_V133.md](RELEASE_READINESS_V133.md) for the unchanged release gates.

## Highlights (v1.3.1 and later)

- **Native Custom Builder 2.0 (`CustomBuilderWidget.kt`):** Declarative multi-template block renderer (`TEXT`, `DATE`, `TIME`, `ICON`, `IMAGE`, `PROGRESS`, `BATTERY`, `WEATHER`, `COUNTDOWN`) with H/V layouts, alignment, padding, spacing, typography, material/accent overrides, safe `content://` photos, and tap actions directly in `RemoteViews`.
- **Independent Multi-City Weather:** Verified Open-Meteo city geocoding search, isolated per-instance caches, and deduplicated `WeatherSyncWorker` sync — never substitutes global weather under a different city label.
- **My Widgets 2.0 & Safe Duplicate-Pin:** Instance manager with custom names, search, category filters, 4-tier inheritance pill (`INSTANCE_OVERRIDE` → `WIDGET_TYPE_DEFAULT` → `GLOBAL_THEME` → `APP_DEFAULT`), separated `Req`/`Fetch`/`Render` timestamps, and pin-success-only cloning (`WidgetPinReceiver.kt`).
- **Glascend Smart Contrast & Mesh Wallpaper Studio:** WCAG 2.1 adaptive scrim solver measuring primary, secondary, and accent contrast (honest `Unmeasured · Off` when disabled); interactive draggable mesh nodes with content-signature cache invalidation, Photo Picker color extraction, and SAF PNG export.
- **Glascend Collections (6 Curated Setups + JSON):** `Essential`, `Focus`, `Wellness`, `Midnight`, `Aurora`, and `Arctic` with separate **Apply glass theme** and **Set system wallpaper** actions.
- **Hardened & Honest Architecture:** `SafeImageDecoder` (`content://`-only, bounds pre-decode, dynamic `inSampleSize`), atomic **Backup `v3`** (`256 KB` cap, `v1`–`v3` compatible), intentional **Clear all** empty states for Tasks & Notes, post-reboot step counter `carryOverSteps` fix, dynamic `BuildConfig.VERSION_NAME` `User-Agent`, zero `ACCESS_FINE_LOCATION`, zero `QUERY_ALL_PACKAGES`, and zero WebViews.

## Product Naming

- **Glascend** — Main app & widget pack (`com.liquidglass.widgets`)
- **Glascend Studio** — Non-destructive optical material, blur, opacity, rim, Compare & 20-step Undo/Redo customizer
- **Glascend Compose** — Simulated 4-column home-screen layout planner
- **Glascend Stack** — Rotating multi-slide smart widget (independent per instance)
- **Glascend Themes** — Saved themes, presets, QR sharing & wallpaper-matched palettes
- **Glascend Bedside** — Landscape dim night clock & Quick Settings tile
- **Glascend Pro** — Reserved future tier naming (disabled pending Play Console SKUs & commercial licensing; zero fake unlocks)

## Build & Verify (Kotlin / Compose — API 36)

OFL variable fonts (**Manrope** and **Roboto Flex**) and licenses are bundled directly inside `app/src/main/res/font/` and `app/src/main/assets/licenses/`.

```bash
gradle testDebugUnitTest lintDebug assembleDebug
```

Install the debug QA build on an Android 14+ device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> **Signing note:** Production `.aab` builds (`bundleRelease`) require `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD` secrets and fail loudly if missing. Optional `QA_STORE_*` env vars enable a stable sideload QA upgrade certificate for `debug` builds without weakening the production signing gate.

## Widget Lineup (35 Native Providers — Frozen)

- **Time & Date (4):** Analog Clock, Digital Pill Clock, World Clock (`<TextClock>` live zones), Flip Clock & Minimal Date
- **Weather (7):** Current Weather (verified multi-city + dedup), Hourly Forecast (6h), 5-Day Forecast, UV & Air Quality, Sun & Moon Arc, Rain Radar, City Compare
- **System & Battery (5):** Battery Rings, Storage Gauge, RAM Monitor, Quick Toggles (API 35+ safe DND), Network Status
- **Health & Lifestyle (6):** Step Counter (`TYPE_STEP_COUNTER` + reboot `carryOverSteps`), Water & Habit Tracker, Glass Photo Frame (`SafeImageDecoder`), Daily Quotes, Event Countdown, 4–7–8 Breathing
- **Smart Utility (5):** Interactive Glass Calculator, Screen Time, Data Usage, Currency & Unit Converter (Frankfurter v2 / `open.er-api.com`), Shortcuts Dock
- **Productivity, Media, Smart & Custom (8):** Glascend Stack, Tasks Checklist (Clear all + empty state), Glass Notes (Clear all + empty state), Pomodoro Timer, Agenda Shortcut, Expense Ring, Media Player, Custom Card (native Builder 2.0)

## Documentation Map

- **Active Reports:** [V140_MERGE_FINDINGS_AND_NEXT_STEPS.md](V140_MERGE_FINDINGS_AND_NEXT_STEPS.md) · [V140_ARCHITECTURE_HANDOFF.md](V140_ARCHITECTURE_HANDOFF.md) · [PROJECT_SUMMARY.md](PROJECT_SUMMARY.md) · [PRODUCT_SUMMARY.md](PRODUCT_SUMMARY.md) · [PRODUCT_ROADMAP.md](PRODUCT_ROADMAP.md) · [CHANGELOG.md](CHANGELOG.md) · [V1_3_1_COMPLETION_REPORT.md](V1_3_1_COMPLETION_REPORT.md) · [UPDATED_WIDGET_PARITY_REPORT.md](UPDATED_WIDGET_PARITY_REPORT.md) · [REGRESSION_TEST_REPORT.md](REGRESSION_TEST_REPORT.md) · [REGRESSION_TEST_MATRIX.md](REGRESSION_TEST_MATRIX.md) · [PERFORMANCE_REPORT.md](PERFORMANCE_REPORT.md) · [SECURITY_REVIEW.md](SECURITY_REVIEW.md) · [SECURITY_PRIVACY_AUDIT.md](SECURITY_PRIVACY_AUDIT.md) · [LINT_TRIAGE.md](LINT_TRIAGE.md) · [PHYSICAL_DEVICE_QA.md](PHYSICAL_DEVICE_QA.md) · [PLAY_STORE_CHECKLIST.md](PLAY_STORE_CHECKLIST.md)
- **Play Store Assets:** [play_store/PLAY_STORE_LISTING.md](play_store/PLAY_STORE_LISTING.md) · [play_store/PRIVACY_POLICY.md](play_store/PRIVACY_POLICY.md) · `play_store/glascend-play-store-512.png`
- **Historical Archive:** [`docs/archive/`](docs/archive/)

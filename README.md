<p align="center">
  <img src="brand/glascend/preview/glascend-preview.png" alt="Glascend: Glass Widgets" width="100%" />
</p>

# Glascend: Glass Widgets

> **Elevate your everyday.**
> A premium, privacy-first Android 14+ home-screen personalization studio.

Formerly *Liquid Glass* and *Glasora*, **Glascend** is a standalone, ad-free native Android widget ecosystem (`minSdk = 34`, `compileSdk = 36`, `targetSdk = 36`) with **35 native Kotlin `AppWidgetProvider` widgets** (zero WebViews), powered by a **Hybrid Optical Glass Engine**, the **Prismatic UI Kit** (*Manrope* + *Roboto Flex*), and a **Material 3 Expressive** companion studio.

---

## Latest QA and source candidate

> **QA baseline · 2 January 2027** — [v1.4.4-hotfix.3-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.4-hotfix.3-qa1) (code 19, `b32fee5`) passed fresh, permission and 18 → 19 upgrade checks on Android 14–16 at 4 KB. **Source candidate** `1.4.4-hotfix.4` (code 20) needs Android CI. [QA instructions](QUICK_SETUP_QA.md).

Setup has four screens. Choose glass, review optional access, optionally pin a widget and open the dashboard. The recommended action requests approximate location and, on devices with a step counter, physical activity. Nearby devices access is separate.

[Stable QA APK · code 19](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.4.4-hotfix.3-qa1/Glascend-v1.4.4-hotfix.3-qa1.apk) · [Fresh](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/53110375609) · [Permissions](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/53108992030) · [Upgrade](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/53108994899)

### Changes awaiting Android verification

- Transfer up to 12 styles from My Widgets. Match each to a distinct placed widget of the same type. Custom gradients travel with styles. Custom Card layout and text require separate consent on both devices. Photos, private app records and launcher IDs stay local.
- Adapt Home and Bedside to large type and available width. Simplify Calculator, World Clock and compact Quick Toggles. Adjust forecast density in native samples and placed widgets.
- Retire disconnected launcher resources. Check app readiness during emulator starts and screen the hosted privacy notice before production builds.

## Historical QA release (`v1.4.2-qa1`)

| Field | Value |
| :--- | :--- |
| **Direct APK Download** | [Glascend-v1.4.2-qa1.apk](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.4.2-qa1/Glascend-v1.4.2-qa1.apk) · [Release notes](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.2-qa1) |
| **Version & Commit** | `1.4.2` (code 10), `main` @ [27b62a3](https://github.com/sudoundefined/liquid-glass-widgets/commit/27b62a33589fb2cd2ab1a52080cd40c641e57243) |
| **Package ID & SDK** | `com.liquidglass.widgets`, minSdk 34, targetSdk 36 |
| **File Size** | 67,693,272 bytes |
| **APK SHA-256** | `06b9a3e6025a5f76afeed821a8277776389d768bc36019e7cc7fb7ce25bb8c05` |
| **Signing** | Stable QA fingerprint verified; sideload only, not a Play upload key |
| **Upgrade** | API 34/35/36 historical code 9 → 10 with private-file probe retained ([matrix #52736113567](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52736113567)); actual preference and physical launcher retention still require validation |

> **Previous stable QA baseline:** [v1.4.1-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.1-qa1), code 9, SHA-256 `33066ce1aa947f8896ee892ea490787d95855ea4e00b471a4880f100851e793c`.

> **Brand notice:** *Glascend* trademark clearance and live Play Store title verification are pending prior to public store launch (see [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md)).

---

## Historical CI & QA status (v1.4.1)

| Gate | Result | Evidence |
| :--- | :---: | :--- |
| **Android Unit Tests** | **96/96 PASS** | `0` failures, `0` errors ([Matrix `#52336819097`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52336819097)) |
| **Python Verification Tests** | **14/14 PASS** | `7/7` `test_glascend_brand.py` + `7/7` `test_verify_qa_apk.py` |
| **Android Lint** | **0 Errors** | `201` warnings (`SmallSp` 65, `HardcodedText` 57, `UnusedResources` 45, `NestedWeights` 11, `GradleDependency` 10, `ModifierParameter` 9, `IconXmlAndPng` 2, `DiscouragedApi` 1, `ObsoleteSdkInt` 1) |
| **Merged Widget Providers** | **35 / 35** | Exact match against [widget-parity-manifest.json](registry/widget-parity-manifest.json) |
| **16 KB Page-Size (Static)** | **PASS** | `zipalign -c -P 16 4` and `scripts/verify_elf_16k.py` OK |
| **API 34 / 35 / 36 Emulators** | **ALL PASS** | `BOUND_WIDGET_HOST=PASS` (`35` bindings, `35` resize updates, `1` duplicate clock), `0` fatals, `0` ANRs, `5/5` PNGs per API |
| **Historical Upgrade (`8 → 9`)** | **PASS** | `HISTORICAL_UPGRADE=PASS` (`v1.4.0-qa1` `#51980426184` → `v1.4.1-qa1`, same stable QA signer, private-data probe retained on API 34/35/36) |
| **QA Pre-release Workflow** | **PASS** | [Run `#52338379335`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52338379335) — `QA_MATRIX_GATE=PASS` + `Publish QA prerelease APK` |
| **Production `.aab` (Play Store)** | **GATED** | Awaits offline production upload keystore (`RELEASE_*` secrets) & owner approval |

---

## What's New

### `v1.4.1` — Glascend Branding & Compatibility (`5cbeaae`, PR #17)
- Rebranded user-facing identity to **Glascend** / **Glascend: Glass Widgets** (*Elevate your everyday.*).
- Added faceted-prism adaptive, round, monochrome, and 24dp Quick Settings tile icons across all 6 densities (`ldpi`–`xxxhdpi`), Midnight `#101827` native & Compose splash screens, `play_store/glascend-play-store-512.png`, and `brand/glascend/` vector/PNG masters.
- Updated onboarding, Smart Stack, default starter strings, diagnostics, `User-Agent`, Pro labels, Play Store listing copy, and documentation.
- Preserved `com.liquidglass.widgets`, all 35 widget provider classes, DataStore compatibility, `glasora-widget-profile` schema, `glasora://pin/` URI, `glasora_pro_annual` / `glasora_pro_lifetime` SKU IDs, and permissions.

### `v1.4.0` — Architecture, Performance & Portable Profiles (`1926ade` / `c6d5a7c`, PR #15 & #16)
- **Portable Widget Profiles v1:** Strict versioned JSON export/import scoped to a single matching owned widget (appearance default, opt-in tasks/notes/Stack slides; excludes IDs, photos, coordinates, and live state) with `PendingProfileDraftStore` surviving config changes and process death.
- **Render Cache & Blur Optimization:** Exact structured cache keys, striped locks coalescing concurrent renders, trim-aware generation guards, packed-RGB blur pass reducing intermediate buffer allocations, and reference-based memory-trim handling.
- **State & Testing:** Deduplicated preference flows before JSON decode, single-snapshot style/mesh resolution, `RenderedPixelContrastTest`, and `scripts/measure_device_baseline.sh`.

### `v1.3.x` Highlights
- **Native Custom Builder 2.0 (`CustomBuilderWidget.kt`):** Declarative 9-block `RemoteViews` renderer (`TEXT`, `DATE`, `TIME`, `ICON`, `IMAGE`, `PROGRESS`, `BATTERY`, `WEATHER`, `COUNTDOWN`) with safe `content://` photos and tap actions.
- **Independent Multi-City Weather:** Verified Open-Meteo city geocoding, isolated per-instance caches, and deduplicated `WeatherSyncWorker` fetching.
- **My Widgets 2.0 & Safe Duplicate-Pin:** Custom names, search, category filters, 4-tier inheritance pill (`INSTANCE_OVERRIDE` → `WIDGET_TYPE_DEFAULT` → `GLOBAL_THEME` → `APP_DEFAULT`), separated `Req`/`Fetch`/`Render` timestamps, and pin-success-only cloning (`WidgetPinReceiver.kt`).
- **Glascend Smart Contrast & Mesh Wallpaper Studio:** Adaptive WCAG scrim solver, draggable mesh nodes with signature-based cache invalidation, Photo Picker color extraction, and SAF PNG export.
- **Glascend Collections:** 6 curated setups (`Essential`, `Focus`, `Wellness`, `Midnight`, `Aurora`, `Arctic`) with separate **Apply glass theme** and **Set system wallpaper** actions.
- **Privacy & Hardening:** `ACCESS_FINE_LOCATION` removed (`ACCESS_COARSE_LOCATION` optional only), zero `QUERY_ALL_PACKAGES`, zero WebViews, zero ad/analytics SDKs, `SafeImageDecoder`, atomic **Backup `v3`** (`256 KB` cap, `v1`–`v3` compatible), intentional empty states for Tasks & Notes, and post-reboot step counter `carryOverSteps` fix.

---

## Product Naming

| Name | Role |
| :--- | :--- |
| **Glascend** | Main app & 35-widget native pack (`com.liquidglass.widgets`) |
| **Glascend Studio** | Non-destructive optical material, blur, opacity, rim, Compare & 20-step Undo/Redo editor |
| **Glascend Compose** | Simulated 4-column home-screen layout planner |
| **Glascend Stack** | Rotating multi-slide smart widget (independent per instance) |
| **Glascend Themes** | Saved themes, presets, QR sharing & wallpaper-matched palettes |
| **Glascend Bedside** | Landscape dimmed night clock & Quick Settings tile |
| **Glascend Pro** | Reserved future tier naming (disabled pending Play Billing & commercial licensing) |

---

## Widget Lineup (35 Native Providers — Frozen)

- **Time & Date (4):** Analog Clock, Digital Pill Clock, World Clock (`<TextClock>` live zones), Flip Clock & Minimal Date
- **Weather (7):** Current Weather (multi-city + dedup), Hourly Forecast (6h), 5-Day Forecast, UV & Air Quality, Sun & Moon Arc, Rain Radar, City Compare
- **System & Battery (5):** Battery Rings, Storage Gauge, RAM Monitor, Quick Toggles (API 35+ safe DND), Network Status
- **Health & Lifestyle (6):** Step Counter (`TYPE_STEP_COUNTER` + reboot `carryOverSteps`), Water & Habit Tracker, Glass Photo Frame (`SafeImageDecoder`), Daily Quotes, Event Countdown, 4–7–8 Breathing
- **Smart Utility (5):** Interactive Glass Calculator, Screen Time, Data Usage, Currency & Unit Converter (Frankfurter v2 / `open.er-api.com`), Shortcuts Dock
- **Productivity, Media, Smart & Custom (8):** Glascend Stack, Tasks Checklist, Glass Notes, Pomodoro Timer, Agenda Shortcut, Expense Ring, Media Player, Custom Card (native Builder 2.0)

---

## Build & Verify

Requires **JDK 17**, **Android SDK 36**, **Gradle 8.8**, and **Python 3**. OFL variable fonts (*Manrope* & *Roboto Flex*) and licenses are bundled under `app/src/main/res/font/` and `app/src/main/assets/licenses/`.

```bash
# Python branding, manifest & QA verification tests
python3 -m unittest discover -s scripts/tests -v

# Android unit tests, lint & debug APK
gradle --no-daemon testDebugUnitTest lintDebug assembleDebug

# Install QA APK on a connected Android 14+ device
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Signing Model
- **Stable QA (`QA_*` secrets):** Configured in GitHub Actions strictly for sideloading and cross-version QA upgrades (`debug` / `v*-qa*` tags). Tag releases require a passing exact-commit API 34/35/36 `workflow_dispatch` matrix (`scripts/require_qa_matrix.sh`).
- **Production:** [production-candidate workflow](.github/workflows/production-candidate.yml) requires separate pinned upload and QA certificates, validated public support/privacy configuration, and stable-signed exact-commit historical QA. Local `bundleRelease` is also fail-closed; see the readiness guide for configuration. No automatic Play publishing.

---

## Remaining Limitations & Pre-Launch Gates

- **Visual & physical-device QA pending:** Real Pixel / One UI / Nova launcher testing (adaptive icon masks, themed icons, cached label refresh, Quick Settings tile, splash timing, TalkBack, `1.3×`/`2.0×` font scale, live reduced motion, sensors, reboot, and `PAGE_SIZE=16384` runtime). Emulator PNG screenshots are archived on fresh CI run `#52963567806` for code 17.
- **Performance & pixel contrast benchmarks pending:** Real-device latency (`p50`/`p95`), `dumpsys meminfo` PSS, battery drain, and rendered pixel contrast measurements via `scripts/measure_device_baseline.sh`.
- **Play Store & legal prerequisites:** *Glascend* trademark / Play Store title clearance, replacement support email & publicly hosted HTTPS privacy policy, Open-Meteo commercial licensing decision, Google Play Billing SDK integration, Data Safety / Health apps forms, real-device screenshots, `1024 × 500` feature graphic, and offline production upload keystore (`RELEASE_*`).
- **Lint baseline** — 72 warnings and zero errors on code 19. See [triage](LINT_TRIAGE.md).

---

## Documentation Map

- **Brand & Store:** [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md) · [PLAY_STORE_CHECKLIST.md](PLAY_STORE_CHECKLIST.md) · [play_store/PLAY_STORE_LISTING.md](play_store/PLAY_STORE_LISTING.md) · [play_store/PRIVACY_POLICY.md](play_store/PRIVACY_POLICY.md) · `play_store/glascend-play-store-512.png` · `brand/glascend/`
- **Project & Release:** [PROJECT_SUMMARY.md](PROJECT_SUMMARY.md) · [PRODUCT_SUMMARY.md](PRODUCT_SUMMARY.md) · [PRODUCT_ROADMAP.md](PRODUCT_ROADMAP.md) · [CHANGELOG.md](CHANGELOG.md) · [RELEASE_READINESS_V133.md](RELEASE_READINESS_V133.md)
- **Engineering & QA:** [V140_ARCHITECTURE_HANDOFF.md](V140_ARCHITECTURE_HANDOFF.md) · [V140_MERGE_FINDINGS_AND_NEXT_STEPS.md](V140_MERGE_FINDINGS_AND_NEXT_STEPS.md) · [STABILIZATION_HANDOFF.md](STABILIZATION_HANDOFF.md) · [V1_3_1_COMPLETION_REPORT.md](V1_3_1_COMPLETION_REPORT.md) · [UPDATED_WIDGET_PARITY_REPORT.md](UPDATED_WIDGET_PARITY_REPORT.md) · [PHYSICAL_DEVICE_QA.md](PHYSICAL_DEVICE_QA.md) · [REGRESSION_TEST_MATRIX.md](REGRESSION_TEST_MATRIX.md) · [REGRESSION_TEST_REPORT.md](REGRESSION_TEST_REPORT.md) · [PERFORMANCE_REPORT.md](PERFORMANCE_REPORT.md) · [SECURITY_REVIEW.md](SECURITY_REVIEW.md) · [SECURITY_PRIVACY_AUDIT.md](SECURITY_PRIVACY_AUDIT.md) · [LINT_TRIAGE.md](LINT_TRIAGE.md)
- **Historical Archive:** [`docs/archive/`](docs/archive/)

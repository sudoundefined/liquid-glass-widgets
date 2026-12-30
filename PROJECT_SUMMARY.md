# Glascend: Glass Widgets (Android) — Build & Project Summary

> **Current status (2026-12-30):** [v1.4.2-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.2-qa1) (code 10) is published and verified on API 34–36 at main `27b62a3`. v1.4.3 (code 11) is the next source candidate: English widget resource extraction, targeted spoken labels, and exact-binary QA evidence. No v1.4.3 Android build or device results are claimed. See [quality handoff](QUALITY_HANDOFF_V143.md). Older sections are historical.

> **Historical branding PR #17 (merged; CI & historical upgrade verified):** Glascend: Glass Widgets · *Elevate your everyday.* · `v1.4.1` (`versionCode = 9`), based on `main` @ `c6d5a7c` (PR #16). [Brand guidelines](BRAND_GUIDELINES.md).

**Brand:** **Glascend** (*Elevate your everyday.*) — formerly *Glasora* and *Liquid Glass* (see [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md); **pre-release trademark & Play Store name availability check pending**)
**Latest published QA:** [v1.4.2-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.2-qa1), code 10, main `27b62a3`; see quality handoff for evidence.
**Historical branding build (PR #17):** **`0e0b7c7`** ([Matrix + Upgrade `#52333632260`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52333632260) PASS, **`Glascend-v1.4.1-qa1`** / `18066576792`, `67,689,172` B, SHA-256 `33066ce1aa947f8896ee892ea490787d95855ea4e00b471a4880f100851e793c`)
**Historical QA baseline (`main` @ `c6d5a7c`):** [`v1.4.0-qa1`](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.0-qa1) — [**Glasora-v1.4.0-qa1.apk**](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.4.0-qa1/Glasora-v1.4.0-qa1.apk) (`67,196,648` B, SHA-256 `0f326e4e279f69f6a7a9fa2147ed375ca615150e45f22409ad1701ac51616555`, stable QA cert `589a65cbed4d114b5405959e67568dace73630b6054b3d5ce5f9a8ab02e5a7dc`)
**SDK Targets:** `minSdk = 34` (Android 14) · `compileSdk = 36` · `targetSdk = 36` (Android 16) · **`35` native widgets (frozen)**
**QA Signing:** **Stable QA signing verified for v1.4.2** (`QA_CERT_SHA256 = 589a65cb…a7dc`, QA sideload only — **never** for Google Play).
**Production Release AAB:** **SKIPPED** — production environment configuration and signing execution not verified. Debug/QA keys are never substituted for production.
**Parity Registry:** [widget-parity-manifest.json](registry/widget-parity-manifest.json) (`34` Java widgets ported + `custom_builder` = **`35` Kotlin widgets**)

---

## `v1.4.1` Glascend branding verification (PR #17 @ `0e0b7c7`)

- **Full Matrix + Upgrade CI [`#52333632260`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52333632260):** **PASS** (also PR [`#52333600995`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52333600995) PASS, Push [`#52333589939`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52333589939) PASS).
- **Build & Static Checks:** **`96/96` Android unit tests**, **`14/14` Python tests** (`7/7` `test_glascend_brand.py` + `7/7` `test_verify_qa_apk.py`), **`201` lint warnings / `0` errors** (`SmallSp` 65, `HardcodedText` 57, `UnusedResources` 45, `NestedWeights` 11, `GradleDependency` 10, `ModifierParameter` 9, `IconXmlAndPng` 2, `DiscouragedApi` 1, `ObsoleteSdkInt` 1), **`35` merged providers**, `application-label:'Glascend'`, `ACCESS_FINE_LOCATION` absent, **`zipalign -c -P 16 4 and native ELF: OK`**, `Stable QA (fingerprint verified)`.
- **API 34/35/36 Emulators + Historical Upgrade:** **ALL PASS** — `35/35` receivers, **`BOUND_WIDGET_HOST=PASS`** (`35` bindings, `35` resize updates, `1` duplicate clock), invalid-ID guard closed, **`HISTORICAL_UPGRADE=PASS`** (`v1.4.0` code `8` from `#51980426184` → `v1.4.1` code `9`, same stable QA signer, private-data probe retained), `0` fatals, `0` ANRs, `5/5` PNGs per API (`18065597934` / `18065793858` / `18067525401`).
- **Remaining after the historical branding QA:** visual screenshot inspection (artifact blob host blocked in sandbox VM), physical launcher/TalkBack/mask/themed-icon/16 KB runtime QA, trademark & Play title clearance, hosted privacy policy & support email, Open-Meteo commercial license, Play Billing, and production `.aab` signing secrets.

## v1.4.0 verification

[V140_MERGE_FINDINGS_AND_NEXT_STEPS.md](V140_MERGE_FINDINGS_AND_NEXT_STEPS.md) and [V140_ARCHITECTURE_HANDOFF.md](V140_ARCHITECTURE_HANDOFF.md) document the merge summary, implementation, and acceptance gates.
- **Post-merge `main` CI [`#51965230472`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51965230472)** (`1926ade`): **`94/94` Android unit tests**, **`194` lint warnings / `0` errors**, **`35` merged providers**, **`zipalign -c -P 16 4 and native ELF: OK`**, artifact **`Glasora-v1.4.0-qa1`** (`id: 17919245834`, `67,180,264` B, SHA-256 `b891ac4bc8d44f9a28e3d273de1483c9dc012f6b16a1e9179a9ec17628133ec7`, ephemeral debug cert `a1821c93fad69f0c720d2903b32fadfd3a6140c76f90dbb819855d5bb639f138`).
- **Full Matrix CI [`#51962158621`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962158621)** (`7342e23`): **`94/94` Android unit tests**, **`7/7` Python tests**, **`194` lint warnings / `0` errors**, **`35` merged providers**, `ACCESS_FINE_LOCATION` absent, **`zipalign -c -P 16 4 and native ELF: OK`**.
- **Named debug QA APK artifact:** **`Glasora-v1.4.0-qa1`** (`id: 17917871083`, `67,180,264` B, SHA-256 `142d638a5d4d7227987d687b7356523ff8f10e8ee65dc462e823a8e6ade9c1c3`, ephemeral debug cert `eb720dbc97fe726a783ca40f2e1c3ed7b7b5ba1ab46e85807fe3d6cd8597d67d`).
- **API 34/35/36 Emulators:** **ALL PASS** — `35/35` receivers, **`BOUND_WIDGET_HOST=PASS` (`35` bindings, `35` resize updates, `1` duplicate clock)**, `0` fatals, `0` ANRs, `5/5` valid PNGs per API, runtime `PAGE_SIZE=4096`. `HISTORICAL_UPGRADE=NOT_RUN`.
- **Remaining:** Stable QA signing secrets / release tag, historical upgrade test, production `.aab`, screenshot pixel-contrast review, benchmarks, physical-device QA, and Play prerequisites. Historical tables below remain historical.

## 1. Repository & Branch Status

| Item | Status |
| :--- | :--- |
| **Baseline** | **`main`** @ `17561e0` (v1.3.2; candidate based on this commit) |
| **Merged & deleted branches** | `feat/v1.3-personalization`, `stabilize/v1.2.0`, `p3/builder-and-pro`, `p2/feature-parity`, `chore/glasora-rebrand` (all verified `0` commits ahead of `main` prior to deletion) |
| **Preserved tags** | `v1.3.1-qa1`, `v1.3.0-qa1`, `v1.2.0-rc1-qa`, `v1.2.0-qa1`, `v1.1.0-qa1`, `v1.1.0-nightly-qa{1,2,3}` |
| **Kotlin codebase** *(Canonical)* | `app/` (`com.liquidglass.widgets`): Kotlin, Jetpack Compose, Material 3 Expressive, DataStore, WorkManager, hardware step sensor, **`35` native `RemoteViews` providers**, zero WebViews |
| **Java reference** *(Legacy)* | Separate archival sideload baseline preserved historically (`LiquidGlassApk/` not in this repo root) |

---

## 2. Build & Verification Matrix

| Build / Run | Commit | Size | APK SHA-256 | Signer Cert SHA-256 | Tests / Lint | Result |
| :--- | :--- | ---: | :--- | :--- | :--- | :---: |
| **`v1.3.2` Stabilization (`#51942104596`)** | `c70685e` | `67,032,812` B | `ecf872fb3ec44f51fb74ea48fa945d3ef80010e138674f54702c118a37f4eb78` | `43df7f56e0f62e15249c306f91069cde29765c412b41c8f465ce84267262e89d` | `80/80` · `194` warn / `0` err · 16 KB OK | **PASS** |
| **`v1.3.2` Emulator QA (`#51942481035`)** | `c70685e` | CI artifact | — | Ephemeral `CN=Android Debug` (v2) | API 34, 35, 36 (`35/35` rcv) | **PASS** |
| **Published `v1.3.1-qa1` (`#51931833043`)** | `419204a` | `66,950,888` B | `a23f670c2292d08791e75bad629d592d1ddef6f0e5d2e0021891f0edf9cb90a4` | `f13920975c156533b6237877e70a015ea8a565ad214c55188c62b8adf6c69c34` | `71/71` · `194` warn / `0` err | **PASS** |
| **Post-merge `main` (`#51933639955`)** | `52087be` | `66,950,888` B | `429d993daf0286e7ebc8b79c73441d7cb8ee8043f76cece63c88b1394ca11ddc` | `77e86d71e98cbecd30c71294b671301af8851c7aa2b76db26bbc1e967d2f5f47` | `71/71` · `194` warn / `0` err | **PASS** |
| **Emulator QA (`#51931832288`)** | `419204a` | `66,950,888` B | `18fe2bf246b2cf3c57c1bbd463ee38824ce707a78234767d12bbbce1d43a4eb1` | `d1bdf85495cb59dabd1fba59a598758debd7b40c16911e28f11f36f940d59793` | API 34, 35, 36 (`35/35` rcv) | **PASS** |
| **Previous `v1.3.0-qa1` (`#51908815104`)** | `9675326` | `66,817,863` B | `03e12e15256d473da41dd02c3104a9773ad9bd94ae4cad19b9a317c426dd73c8` | `7d7cbab47d3b537c6240ff668e9dbafbd3320bc7ec9cea62ef5472b3229b16d0` | `60/60` · `198` warn / `0` err | **PASS** |
| **Previous `v1.2.0-rc1-qa` (`#51902435944`)** | `59887da` | `66,342,727` B | `62489a898b440dd722e9def81dc6c2d1e7df71c0330cd498dba1d6fa8a70d698` | `CN=Android Debug` (v2) | `54/54` · `198` warn / `0` err | **PASS** |

> **Signing reconciliation:** Ephemeral GitHub Actions `ubuntu-latest` runners generate a fresh `CN=Android Debug` keystore per job when `QA_STORE_*` secrets are absent. Optional `QA_STORE_FILE`, `QA_STORE_PASSWORD`, `QA_KEY_ALIAS`, and `QA_KEY_PASSWORD` support is wired in `app/build.gradle.kts` strictly for `debug`/QA builds without weakening the production `release` signing gate.

---

## 3. Release Progression Summary

### `v1.3.1` — Functional Completion & Regression Fixes (merged in PR #9)
- **Native Custom Builder V2 Renderer (`CustomBuilderWidget.kt` + 4 block XML layouts):** Direct `RemoteViews` rendering of all 9 block types (`TEXT`, `DATE`, `TIME`, `ICON`, `IMAGE`, `PROGRESS`, `BATTERY`, `WEATHER`, `COUNTDOWN`), H/V orientation, alignment, padding, spacing, typography, material/accent overrides, safe local photos, and tap actions (zero `toLegacyV1()` primary path).
- **Independent Multi-City Weather (`WeatherRepository.kt`, `SyncWorkers.kt`, `WidgetConfigActivity.kt`):** Open-Meteo city geocoding search & verification, isolated per-instance cache lookup (`getWeatherForWidget`), and deduplicated worker sync — never displays global weather under another city label.
- **Genuine Duplicate & Pin Callback (`WidgetPinReceiver.kt`, `MainActivity.kt`):** Copies config and per-instance content (tasks, notes, stack, weather cache; pauses Pomodoro; zeroes timestamps) **only** after confirming a unique newly installed owned widget ID. Zero copy on cancel.
- **Separated Lifecycle Timestamps (`Models.kt`, `BaseGlassWidgetProvider.kt`, `MyWidgetsScreen.kt`):** Split `lastRefreshRequestedMs`, `lastFetchSuccessMs`, and `lastRenderSuccessMs`; removed premature `Live` / `Updated` labels.
- **Widget-Type Defaults & Mesh Optics:** Connected `widgetTypeId()` inheritance inside `BaseGlassWidgetProvider`; added `MeshWallpaperSpec.contentSignature()` for cache invalidation, `GlassPaletteResolver` sampling, and `LiquidGlassRenderer` blurred backdrops; cleared stale mesh IDs on built-in theme/collection switches.
- **Smart Contrast Honesty:** Nullable `contrastRatioPrimary`/`Secondary`/`Accent` (no fake `7.0` default); measures secondary & accent ratios against the final composited surface and displays `Unmeasured · Off` when disabled.
- **Backup & Restore `v3` (`256 KB` cap):** Backward-compatible with `v1`–`v2`; covers custom collections, Builder V2 templates, custom mesh specs, active mesh ID, and widget-type defaults atomically.
- **Empty Tasks/Notes & Collections Wallpaper:** Explicit **Clear all** actions with honest empty widget states (`TASKS · EMPTY`, `GLASS NOTE · EMPTY`); separated **Set system wallpaper** (`WallpaperManager.setBitmap` on `Dispatchers.IO`) from **Apply glass theme** in `CollectionsScreen`.
- **`SafeImageDecoder.kt`:** `content://`-only scheme enforcement, `inJustDecodeBounds` pre-decode, dynamic power-of-2 `inSampleSize`, `1024px` cap, safe exception handling, and intermediate bitmap recycling.
- **Post-merge `v1.3.1` hygiene & fixes:** Fixed post-reboot same-day step increments via `StepRepository.carryOverSteps` (`Keys.STEP_CARRY_OVER`), switched `ExternalApiInfo.USER_AGENT` to dynamic `BuildConfig.VERSION_NAME`, archived 5 superseded milestone reports into [`docs/archive/`](docs/archive/), and removed obsolete `scripts/download_inter_fonts.sh`.

### `v1.3.0` — Advanced Personalization (merged in PR #9)
- My Widgets 2.0, 4-tier `ConfigHierarchyResolver`, `SmartContrastEngine` (`192`-combo WCAG matrix), 6 curated Glascend Collections + JSON validator, Custom Builder 2.0 editor & schema, Glass Studio Pro controls & presets, interactive Mesh Wallpaper Studio, and canonical Frankfurter v2 (`api.frankfurter.dev`).

### `v1.2.0` — Stabilization & RC1 (merged in PR #8)
- Honest `DataState` (zero fabricated values), `ACCESS_FINE_LOCATION` removed (`ACCESS_COARSE_LOCATION` only), safe WorkManager background networking, `WidgetOwnershipValidator`, atomic Backup v2, Android 15+ safe DND/rotate toggles, `GlassBitmapCache` (`12 MB` LRU + `onTrimMemory`), live World Clock `<TextClock>`, `StudioViewModel` (non-destructive draft + 20-step Undo/Redo), reactive reduced motion, `48dp` touch targets, minimal `<queries>` intents, and reboot-safe step baseline (`-1L`).

---

## 4. Lint Breakdown (`194` Warnings, `0` Errors, `0` Info)

| Lint ID | Count | Category |
| :--- | ---: | :--- |
| `SmallSp` | `65` | Usability |
| `HardcodedText` | `58` | Internationalization |
| `UnusedResources` | `39` | Performance |
| `NestedWeights` | `11` | Performance |
| `GradleDependency` | `10` | Correctness |
| `ModifierParameter` | `9` | Correctness |
| `DiscouragedApi` | `1` | Correctness |
| `ObsoleteSdkInt` | `1` | Performance |

---

## 5. Security, Privacy & Google Play Compliance

- **Target SDK 36 (`minSdk 34`):** Meets Google Play API 36+ requirement.
- **Least-privilege permissions:** `ACCESS_COARSE_LOCATION` optional only (`ACCESS_FINE_LOCATION` absent & enforced in CI), zero background location, zero Health Connect `READ_STEPS`, zero storage permissions (Photo Picker only), zero `QUERY_ALL_PACKAGES`. `WAKE_LOCK` / `FOREGROUND_SERVICE` originate solely from AndroidX WorkManager.
- **Hardened networking & assets:** Zero `WebView`s, `usesCleartextTraffic="false"`, `network_security_config.xml`, bounded HTTP reads (`256 KB` currency / `512 KB` weather), strict `content://`-only image decoding (`SafeImageDecoder`).
- **Third-party attributions:** Open-Meteo (CC BY 4.0 / non-commercial free tier), CAMS ENSEMBLE, Frankfurter / ECB, ExchangeRate-API, and SIL OFL 1.1 fonts (`Manrope` & `Roboto Flex`).

---

## 6. Pending Before Google Play Production Release

1. **Production upload keystore & AAB:** Configure `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD` secrets (and optionally `QA_STORE_*` for stable sideload QA upgrades) and tag a non-`-qa` release to generate a signed API 36 `.aab`.
2. **Physical-device & multi-launcher QA:** Interactive launcher `requestPinAppWidget` duplicate-pin callbacks, manual drag-resizing (Pixel, One UI, Nova), TalkBack traversal, live Bluetooth/step sensors, system wallpaper visual inspection, real reboot persistence, and R8-shrunk Macrobenchmark / Perfetto traces.
3. **External / Store Readiness:** *Glascend* trademark & Play Store name availability check, Open-Meteo commercial licensing decision, hosted HTTPS Privacy Policy URL + support email, store graphics/screenshots, Play Billing SKUs, and 12-tester × 14-day closed testing.
4. **Optional Lint Hygiene:** Address remaining `194` warnings (`SmallSp`, `HardcodedText`, `UnusedResources`, etc.) in a follow-up cleanup pass.

---

## 7. Related Reports

[`PRODUCT_SUMMARY.md`](PRODUCT_SUMMARY.md) · [`PRODUCT_ROADMAP.md`](PRODUCT_ROADMAP.md) · [`CHANGELOG.md`](CHANGELOG.md) · [`V1_3_1_COMPLETION_REPORT.md`](V1_3_1_COMPLETION_REPORT.md) · [`UPDATED_WIDGET_PARITY_REPORT.md`](UPDATED_WIDGET_PARITY_REPORT.md) · [`REGRESSION_TEST_REPORT.md`](REGRESSION_TEST_REPORT.md) · [`SECURITY_PRIVACY_AUDIT.md`](SECURITY_PRIVACY_AUDIT.md) · [`PLAY_STORE_CHECKLIST.md`](PLAY_STORE_CHECKLIST.md) · [`BRAND_GUIDELINES.md`](BRAND_GUIDELINES.md)

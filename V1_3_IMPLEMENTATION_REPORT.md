# Glasora `v1.3.0-qa1` — Implementation Report

**Date:** 2026-12-26  
**Branch:** `feat/v1.3-personalization` (**branched from `main` @ `c535263`; NOT yet merged to `main`**)  
**Verified Code Commit / Tag:** `9675326aa9224ab1d8a320be31cf6806ba044181` (`v1.3.0-qa1`)  
**Package ID:** `com.liquidglass.widgets` · **Version:** `1.3.0` (`versionCode = 4`) · **SDK:** `minSdk 34` / `targetSdk 36` · **Widgets:** **`35` native providers (frozen)**

---

## 1. Release Candidate Artifact

| Field | Value |
| :--- | :--- |
| **APK File** | `Glasora-v1.3.0-qa1.apk` |
| **Direct Download** | https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.3.0-qa1/Glasora-v1.3.0-qa1.apk |
| **Release Page** | https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.3.0-qa1 |
| **Size** | `66,817,863` bytes (`+475,136` B / `+0.72%` vs `v1.2.0` baseline) |
| **SHA-256** | `03e12e15256d473da41dd02c3104a9773ad9bd94ae4cad19b9a317c426dd73c8` |
| **Signature** | **v2 verified** (`Android Debug` ephemeral CI certificate `7d7cbab47d3b537c6240ff668e9dbafbd3320bc7ec9cea62ef5472b3229b16d0` — **QA sideload only, never for Google Play**) |
| **Production `.aab`** | **SKIPPED (strict signing gate enforced)** — `0` GitHub Actions release signing secrets configured. |

---

## 2. Phase-by-Phase Delivery Summary

| Phase | Deliverable | Key Files | Status |
| :--- | :--- | :--- | :---: |
| **Phase 0** | Independent `v1.2` regression audit & baselines | `V1_2_REGRESSION_REPORT.md` | **PASS** |
| **Phase 1** | **My Widgets 2.0** (custom names, search, category filters, instance counts, inheritance pill, data/perm badge, refresh timestamps, Refresh All, Duplicate & pin, Reset, honest launcher disclaimer) | `studio/MyWidgetsScreen.kt` | **PASS** |
| **Phase 2** | **4-tier Multi-Instance Architecture** (`INSTANCE_OVERRIDE` → `WIDGET_TYPE_DEFAULT` → `GLOBAL_THEME` → `APP_DEFAULT`); DataStore retained (no unnecessary Room); `WidgetConfigActivity` extended with custom label, weather city label, Smart Contrast override, and Custom Card V2 selector | `core/data/ConfigHierarchy.kt`, `core/data/Models.kt`, `core/data/GlassPreferencesRepository.kt`, `studio/WidgetConfigActivity.kt` | **PASS** |
| **Phase 3** | **Glasora Smart Contrast** (WCAG 2.1 luminance/contrast math, adaptive scrim solver targeting `4.5:1` AA / `7.0:1` AAA, `LruCache`, unified Studio + native renderer pass, zero extra wallpaper perms); fixed `ADAPTIVE` dark base + preserved `Dynamic` Material You accent | `core/glass/SmartContrastEngine.kt`, `core/glass/GlassStyleConfig.kt`, `core/glass/LiquidGlassRenderer.kt`, `core/glass/GlassBitmapCache.kt` | **PASS (192-combo unit matrix)** |
| **Phase 4** | **Glasora Collections** (6 built-in setups: `Essential`, `Focus`, `Wellness`, `Midnight`, `Aurora`, `Arctic`; preview, apply appearance, guided pinning, save/duplicate/rename/delete custom, versioned JSON import/export) | `core/data/GlasoraCollections.kt`, `studio/CollectionsScreen.kt` | **PASS** |
| **Phase 5** | **Custom Builder 2.0** (declarative block schema: Text, Date, Time, Icon, Photo, Progress, Battery, Weather, Countdown; H/V layout, alignment, padding, typography, material, safe tap actions; multi-template saving + legacy migration + per-instance selection) | `core/data/CustomBuilderSchema.kt`, `studio/CustomBuilderScreen.kt`, `widgets/custom/CustomBuilderWidget.kt` | **PASS** |
| **Phase 6** | **Glass Studio Pro** (Smart Contrast & High-Contrast Glass toggles, live WCAG ratio badge, curated optical presets, non-destructive draft + 20-step Undo/Redo, no refresh-all during slider drags, `Per widget` routes to My Widgets 2.0) | `studio/GlassStudioScreen.kt` | **PASS** |
| **Phase 7** | **Wallpaper Studio** (interactive draggable mesh anchor node canvas, intensity/softness sliders, Photo Picker local color extraction, off-main-thread bounded rendering, SAF PNG export, saved meshes, coordinated theme generation) | `core/glass/MeshWallpaperSpec.kt`, `core/glass/ProceduralWallpaperGenerator.kt`, `studio/WallpaperStudioScreen.kt` | **PASS** |
| **Phase 8** | **UI/UX Refinement** (Prismatic UI Kit, Manrope + Roboto Flex, `48dp` targets, discoverable Home & Gallery links, 4-tab nav preserved, zero WebViews) | `studio/HomePreviewScreen.kt`, `studio/WallpaperGalleryScreen.kt`, `studio/MainActivity.kt` | **PASS** |
| **Phase 9** | **Perf, API & Privacy Gates** (migrated Frankfurter to canonical `api.frankfurter.dev/v1`, bumped `User-Agent: Glasora/1.3.0`, zero new perms/workers/SDKs) | `core/data/CurrencyRepository.kt`, `core/data/DataState.kt`, `PERFORMANCE_REPORT.md`, `SECURITY_REVIEW.md` | **PASS** |
| **Phase 10** | **Tests, CI & Docs** (`V13FeaturesTest.kt`, API 34/35/36 emulator QA matrix, full reports) | `V13FeaturesTest.kt`, `WIDGET_PARITY_REPORT.md`, `PERFORMANCE_REPORT.md`, `SECURITY_REVIEW.md`, `CHANGELOG.md` | **PASS** |

---

## 3. Verified CI & Emulator Test Evidence (`9675326`)

| Gate | Result | Details |
| :--- | :---: | :--- |
| **Tag Build CI ([`#51908815104`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51908815104))** | **PASS** | `compileDebugKotlin` & `compileDebugUnitTestKotlin`: `0` errors, **`0` warnings**. |
| **Unit / Robolectric Tests** | **PASS** | **`60 / 60` passed** (`0` failures, `0` errors) — includes `V13FeaturesTest` 192-combo WCAG matrix. |
| **Android Lint (`lintDebug`)** | **PASS** | **`0` Errors, `0` Information, `198` Warnings** (zero new warnings vs `v1.2`). |
| **Strict APK / Manifest Verification** | **PASS** | `com.liquidglass.widgets`, `versionCode=4`, `versionName=1.3.0`, `targetSdk=36`, **`35` merged providers**, `ACCESS_FINE_LOCATION` absent, OFL fonts + licenses bundled, `zipalign -c 4: OK`, `apksigner` v2 verified. |
| **Emulator QA — API 34 ([`#51908814608`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51908814608))** | **PASS** | `35/35` receivers, normal/live-reduced PID `3624`, cold-reduced `4580`, perm-revoked `5139`, **`0` fatals, `0` ANRs**, 5 screenshots. |
| **Emulator QA — API 35 ([`#51908814608`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51908814608))** | **PASS** | `35/35` receivers, normal/live-reduced PID `2680`, cold-reduced `3720`, perm-revoked `3990`, **`0` fatals, `0` ANRs**, 5 full screenshots. |
| **Emulator QA — API 36 ([`#51908814608`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51908814608))** | **PASS** | `35/35` receivers, normal/live-reduced PID `2352`, cold-reduced `3393`, perm-revoked `3732`, **`0` fatals, `0` ANRs**, 5 full screenshots. |

---

## 4. Known Scope Boundaries & Remaining Limitations

1. **Per-instance automatic multi-city Weather fetch:** `instanceCityName` and `widgetWeatherCache(id)` are persisted for My Widgets 2.0 / WidgetConfigActivity, while full per-instance city geocoding + WorkManager fan-out is intentionally deferred to `v1.3.1` to avoid adding extra background network workers in this release.
2. **Custom Builder 2.0 native layout renderer:** `CustomBuilderWidget` loads per-instance `CustomCardTemplateV2` cleanly via `toLegacyV1()` into the existing `widget_custom_builder.xml` RemoteViews layout (guaranteeing zero launcher inflation risk across launchers). Full dynamic multi-block `RemoteViews.addView` rendering can be evaluated on real launchers in `v1.3.1`.
3. **Physical-device QA pending:** Emulators do not certify OEM launcher drag-resize, TalkBack traversal, real Bluetooth/step sensors, DND hardware behavior, or real reboot persistence.
4. **External Play blockers unchanged:** Release upload keystore secrets (`0` configured), Open-Meteo commercial licensing decision, *Glasora* brand approval & trademark check, hosted HTTPS Privacy Policy URL, store graphics/screenshots, and closed testing.
5. **Merge pending:** `feat/v1.3-personalization` is awaiting review before merging into `main`.

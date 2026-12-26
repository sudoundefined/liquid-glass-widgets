# Glasora `v1.2` — Independent Regression Audit Report

**Audit Date:** 2026-12-26  
**Audited Baseline:** `main` @ `c535263` (PR #8 merge of `stabilize/v1.2.0` @ `1e3f905` / code `59887da`)  
**Audited CI Run:** [`#51906075046`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51906075046) (`success`)  
**Audited Emulator QA Run:** [`#51902435645`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51902435645) (API 34/35/36 `PASS` on identical code `59887da`)

---

## 1. Recorded `v1.2` Baselines (for `v1.3` Comparison)

| Metric | `v1.2` Baseline Value | Source |
| :--- | :--- | :--- |
| **Application ID** | `com.liquidglass.widgets` | `app/build.gradle.kts` |
| **Version** | `1.2.0` (`versionCode = 3`) | `app/build.gradle.kts` |
| **SDK Targets** | `minSdk = 34` / `compileSdk = 36` / `targetSdk = 36` | `app/build.gradle.kts` |
| **Widget Providers** | **35** (exact match: `AndroidManifest.xml`, `WidgetRegistry.kt`, `aapt2 xmltree`) | CI `#51906075046` |
| **APK Size (Debug QA)** | **`66,342,727` bytes** (`63.27 MB`) | CI `#51906075046` (`SHA-256: 71d5baa663342ec1f45c71f95775b41974afe7444038be644c191e0745774f80`) |
| **Unit / Robolectric Tests** | **`54 / 54` PASS** (`0` failures, `0` errors) | CI `#51906075046` |
| **Lint Issues** | **`0` Errors, `0` Info, `198` Warnings** | CI `#51906075046` |
| **Kotlin Compiler Warnings** | **`0`** (`compileDebugKotlin` & `compileDebugUnitTestKotlin`) | CI `#51902435944` |
| **Bitmap Caches** | `ProceduralWallpaperGenerator`: `16 MB` LRU · `GlassBitmapCache`: `12 MB` LRU (`28 MB` combined cap) | Source audit |
| **WebViews / Legacy Fine Loc** | **`0` WebViews · `0` `ACCESS_FINE_LOCATION` · `0` `QUERY_ALL_PACKAGES`** | `git grep` + `aapt2` |
| **Production Signing Secrets** | **`0` configured** (strict signing gate active; QA APK only) | `gh secret list` |
| **Cold Launch / Render / Heap** | *Not benchmarked on physical hardware (emulator PID stability verified)* | Pending physical device |

---

## 2. Independent Reconciliation of `v1.2` P0 & P1 Findings

| Area | Status | Verified Source Evidence | Residual Gap (Non-Critical) |
| :--- | :---: | :--- | :--- |
| Zero fabricated live data | **VERIFIED** | `git grep` confirms `0.0119`, `84.0`, `108/256`, `5/12`, `82%`, `London 12°` absent; `DataState.kt` defines 5 explicit states. | None |
| Coarse-only location & cache identity | **VERIFIED** | `ACCESS_FINE_LOCATION` absent from manifest/UI/runtime requests; `WeatherRepository.kt` keys cache by `locationKey`. | Weather widgets share global city rather than per-instance city (addressed in **v1.3 Phase 2**). |
| Background networking & ownership | **VERIFIED** | No `runBlocking` or HTTP in `BroadcastReceiver`; `WidgetActionReceiver` delegates to WorkManager; `WidgetOwnershipValidator` enforces `appWidgetId` ownership. | None |
| HTTP hardening & API attributions | **VERIFIED** | ISO 4217 regex + `256 KB`/`512 KB` response caps; `ExternalApiInfo` lists Open-Meteo/CC BY 4.0/CAMS ENSEMBLE, Frankfurter/ECB, ExchangeRate-API. | `CurrencyRepository.kt` still uses legacy `api.frankfurter.app` v1 (canonical v2 is `api.frankfurter.dev`); Open-Meteo free tier is non-commercial. |
| Atomic `v2` backup & restore | **VERIFIED** | `BackupValidator` v2 (`128 KB` / `100` preset caps, reads v1–v2) + single-transaction `applyBackupPayload()`. | Extend backup cleanly to cover Collections & Custom Builder 2.0 templates in **v1.3**. |
| Android 15+ DND & auto-rotate | **VERIFIED** | `ToggleResult`, `SecurityException` catch, no `startActivity()` from broadcast context. | Physical OEM DND hardware QA still pending. |
| Boot step preservation | **VERIFIED (with nuance)** | `StepRepository.computeDailySteps()` preserves same-day `storedToday` on `baseline = -1L` and resets to `0L` on new calendar day. | Same-day post-reboot increments stay floored at `storedToday` until `raw - baseline > storedToday` (add `carryOver` key in **v1.3 Phase 2/9**). |
| Pin callback & instance lifecycle | **VERIFIED** | `WidgetPinReceiver` (non-exported), `deleteWidgetOverride()`, `pruneOrphanOverrides()`. | Tasks/Notes/Pomodoro/Stack are per-instance; Weather, World Clock, Countdown, and Custom Card still lack full per-instance content (addressed in **v1.3 Phase 2**). |
| Smart contrast & wallpaper safety | **PARTIAL** | `GlassPaletteResolver` switches light/dark ink by `effectiveDark` + Arctic preset. | No composited WCAG luminance scrim calculation, high-contrast glass toggle, or custom wallpaper luminance cache (addressed in **v1.3 Phase 3**). |
| Studio draft & Undo/Redo | **VERIFIED** | `StudioViewModel` holds non-destructive draft + 20-step Undo/Redo + Discard + `Dynamic` accent fix. | Lacks Basic/Advanced toggle, debounced preview, curated optical preset chips, and multi-widget scope selection (addressed in **v1.3 Phase 6**). |
| World Clock & SmartStack | **VERIFIED** | Live `<TextClock>` with `setTimeZone()`, `+00:00`/`-00:00` → `"UTC"`, half-hour offsets, dedicated quote glyph. | Per-instance timezone list added in **v1.3 Phase 2**. |
| Reactive reduced motion & a11y | **VERIFIED** | `ContentObserver` on `ANIMATOR_DURATION_SCALE`, `collectAsStateWithLifecycle()`, `48dp` targets on core controls. | `66` `SmallSp` warnings remain in compact `2×2` RemoteViews XML (track for physical-device audit). |
| Release signing & Play readiness | **VERIFIED (gated)** | `android-ci.yml` + `build.gradle.kts` fail hard on missing/debug certs. | Requires owner upload keystore, Open-Meteo commercial decision, trademark approval, hosted privacy URL, real-device QA. |

---

## 3. Audit Conclusion & Go/No-Go for `v1.3`

**GO for `v1.3` feature development on `feat/v1.3-personalization`.** Zero critical (`P0`) regressions exist in `main` (`c535263`). All identified partial items above are directly targeted in Phases 1–9 of `v1.3`, and the legacy `api.frankfurter.app` host + `StepRepository` post-reboot `carryOver` nuance will be documented/addressed cleanly without breaking any existing user data.

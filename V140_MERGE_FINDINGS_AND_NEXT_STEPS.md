# Glasora v1.4.0 — Merge Summary, Findings, Limitations & Next Steps

> **Repository:** `https://github.com/sudoundefined/liquid-glass-widgets`  
> **Branch:** `main` @ [`1926ade`](https://github.com/sudoundefined/liquid-glass-widgets/commit/1926ade64fb2212df62d7735e80ed4e85c8fd13e) (PR #15 merged; only `main` remains locally and remotely)  
> **Version:** `versionName = "1.4.0"` · `versionCode = 8`  
> **Canonical Identity:** `com.liquidglass.widgets` · `minSdk = 34` · `compileSdk = 36` · `targetSdk = 36` · **35** native `AppWidgetProvider` widgets  
> **Generated:** 2026-12-26

---

## 1. Merge & CI Verification Summary

PR #15 (`feat/v1.4.0-architecture-performance` → `main`) has been merged as `1926ade64fb2212df62d7735e80ed4e85c8fd13e`, and the feature branch was deleted both locally and remotely.

### Verified GitHub Actions Runs

| Stage | Commit | Run | Result | Key Details |
| :--- | :--- | :--- | :--- | :--- |
| **Post-merge `main` push** | `1926ade` | [`#51965230472`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51965230472) | **PASS** | **94/94** unit tests · **194** lint warnings, **0** errors · **35** providers · 16 KB ZIP/ELF OK · Ephemeral debug APK |
| **Docs PR #15 check** | `15861fe` | [`#51963287272`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51963287272) | **PASS** | `pull_request` validation |
| **Docs push check** | `15861fe` | [`#51963283099`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51963283099) | **PASS** | `push` validation |
| **Full Emulator QA Matrix** | `7342e23` | [`#51962158621`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962158621) | **PASS** | `workflow_dispatch`, `run_emulator=true` · **API 34, 35, 36** all `BOUND_WIDGET_HOST=PASS` (**35** bindings, **35** resizes, **1** duplicate clock, **0** fatals, **0** ANRs, **5/5** PNGs each) · **7/7** Python tests |
| **Code PR #15 check** | `7342e23` | [`#51962159236`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962159236) | **PASS** | `pull_request` validation |

### Verified Debug QA APK Artifacts

| Artifact | Run | Artifact ID | Zipped Size | APK Size | SHA-256 | Signer Cert SHA-256 (Ephemeral Debug) |
| :--- | :--- | :--- | ---: | ---: | :--- | :--- |
| **`Glasora-v1.4.0-qa1`** (`main` @ `1926ade`) | `#51965230472` | `17919245834` | `19,393,218` B | `67,180,264` B | `b891ac4bc8d44f9a28e3d273de1483c9dc012f6b16a1e9179a9ec17628133ec7` | `a1821c93fad69f0c720d2903b32fadfd3a6140c76f90dbb819855d5bb639f138` |
| **`Glasora-v1.4.0-qa1`** (matrix @ `7342e23`) | `#51962158621` | `17917871083` | `19,393,219` B | `67,180,264` B | `142d638a5d4d7227987d687b7356523ff8f10e8ee65dc462e823a8e6ade9c1c3` | `eb720dbc97fe726a783ca40f2e1c3ed7b7b5ba1ab46e85807fe3d6cd8597d67d` |

> **Note:** Both APKs pass `apksigner` **v2**, `zipalign -c -P 16 4 and native ELF: OK`, merged provider count (`35`), font/license bundling (`manrope_variable.ttf`, `roboto_flex_variable.ttf`, `MANROPE_OFL.txt`, `ROBOTOFLEX_OFL.txt`), and permission audit (`ACCESS_FINE_LOCATION` absent; `ACCESS_COARSE_LOCATION` optional only). No release tag or production `.aab` has been published.  
> The latest direct one-tap GitHub Release `.apk` remains **`v1.3.1-qa1`** (`releases/download/v1.3.1-qa1/Glasora-v1.3.1-qa1.apk`).

---

## 2. What Changed in `v1.4.0`

- **Portable Widget Profiles** (`PortableWidgetProfile.kt`, `GlassPreferencesRepository.kt`, `MyWidgetsScreen.kt`):
  - Separate strict versioned JSON export/import scoped to a single owned widget of the same canonical provider type, applied via atomic target-only write.
  - Appearance and text scale are exported by default; optional label, tasks, notes, and Smart Stack slides are opt-in.
  - Deliberately excludes live state, widget IDs, photos, external backdrops, coordinates, custom templates, and custom mesh references.
  - Confirmation prompt shown before restore; no new permissions added. Existing global backup v1–v3 format is unchanged.
- **Render Cache Correctness & Safety** (`GlassBitmapCache.kt`):
  - Exact structured cache key covering config, palette (`GlassPalette` data class), density scale, and shape.
  - Striped locks coalesce concurrent same-key renders; generation counter guards trims occurring mid-render.
  - Never caches URI-backed renders; does not recycle borrowed launcher bitmaps.
- **Blur & Memory Optimization** (`LiquidGlassRenderer.kt`, `FastStackBlur.kt`, `BitmapCacheTrimPolicy.kt`, `LiquidGlassApp.kt`, `ProceduralWallpaperGenerator.kt`, `GlassComponents.kt`):
  - Direct source-rectangle sampling into a small blur buffer with owned allocations released in `finally`.
  - Packed RGB horizontal pass uses a single array instead of three (`460,800` bytes fewer intermediate arrays at `240×240`), and high radii avoid large division lookup allocations.
  - Memory-trim policy handles `running-low` / `critical` / `background` levels and clears the UI preview cache.
- **State & Renderer Fidelity** (`GlassPreferencesRepository.kt`, `BaseGlassWidgetProvider.kt`, `FlipDateClockWidget.kt`):
  - Deduplicates raw relevant preference fields before JSON decoding; single snapshot for initial render style and mesh.
  - `MyWidgetsScreen` skips type-default reads for unplaced widget types.
  - Reuses resolved palette where available, passes custom mesh into flip-tile rendering, and enforces finite geometry safeguards.
- **Regression Tests & CI Packaging** (`V140RegressionTest.kt`, `.github/workflows/android-ci.yml`):
  - **8** targeted regression tests in `V140RegressionTest.kt` (`6` from the patch + `2` added for deleted/unowned target rejection, state preservation, invalid crop, `NaN`, duplicate/unknown stack slides, and multibyte UTF-8 `> 256 KB`).
  - Added dedicated `Glasora-v1.4.0-qa1` CI artifact upload while keeping single-APK `liquid-glass-debug-artifacts` intact for `single_apk()` in `scripts/run_emulator_qa.sh`.

---

## 3. Audit Findings

### Verified Good (No Regressions Found)
- **Merged permissions unchanged & minimal (12 runtime/install + 1 internal):** `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_COARSE_LOCATION`, `BLUETOOTH_CONNECT`, `ACTIVITY_RECOGNITION`, `ACCESS_NOTIFICATION_POLICY`, `WRITE_SETTINGS`, `PACKAGE_USAGE_STATS`, `RECEIVE_BOOT_COMPLETED`, `SET_WALLPAPER`, `WAKE_LOCK`, `FOREGROUND_SERVICE`, and `com.liquidglass.widgets.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`. No `ACCESS_FINE_LOCATION`, no `QUERY_ALL_PACKAGES`, no background location, no WebViews, no analytics/ad SDKs.
- **Unit & Python test health:** **94/94** Android unit tests and **7/7** Python verification tests passing.
- **All 35 providers verified on emulators:** API 34, 35, and 36 each confirmed 35 bound widget renders, 35 resize updates, 1 duplicate clock, 0 fatals, and 0 ANRs on `7342e23`.
- **16 KB page-size static readiness:** `zipalign -c -P 16 4` and `scripts/verify_elf_16k.py` pass.
- **Structural cache safety confirmed:** `GlassPalette` is a `data class`; `clearTasksForWidget` / `clearNotesForWidget` persist `[]`; `FastStackBlur.blurBitmap` returns a new bitmap so intermediate buffer recycling in `finally` is safe.

### Actionable Technical Debt — Lint Baseline (`194` Warnings, `0` Errors, `0` Info)

| Lint ID | Category | Count | Sample Locations |
| :--- | :--- | ---: | :--- |
| `SmallSp` | Usability | **65** | `res/layout/widget_agenda.xml:57`, `widget_battery_rings.xml` (text `< 11sp`, e.g. `10sp`) |
| `HardcodedText` | Internationalization | **58** | `res/layout/widget_agenda.xml:27`, `widget_breathing.xml`, `widget_calculator.xml`, `widget_city_compare.xml` |
| `UnusedResources` | Performance | **39** | `res/values/colors.xml` (keep/audit carefully before deleting XML entries) |
| `NestedWeights` | Performance | **11** | `res/layout/widget_calculator.xml:61-101`, `widget_quick_toggles.xml:31` |
| `GradleDependency` | Correctness | **10** | `app/build.gradle.kts:128-141` (e.g., `androidx.core:core-ktx` `1.15.0` → newer available) |
| `ModifierParameter` | Correctness | **9** | `GlassComponents.kt:286,742,882,927`, `OnboardingScreen.kt:86`, `WidgetLibraryScreen.kt:289` |
| `DiscouragedApi` | Correctness | **1** | `AndroidManifest.xml:102` (fixed orientation restriction may letterbox on large screens) |
| `ObsoleteSdkInt` | Performance | **1** | `res/mipmap-anydpi-v26` (`minSdk` is `34`; merge into `mipmap-anydpi`) |

> Note: `stripDebugDebugSymbols` logs two harmless notices (`libandroidx.graphics.path.so`, `libdatastore_shared_counter.so`). Also `scripts/emulator_smoke.sh` retains executable mode (`100755`).

---

## 4. Known Limitations & Unverified Items

### Functional Scope Limits (By Design in `v1.4.0`)
- **Portable profiles are plaintext JSON** — opt-in personal content (tasks, notes, labels, Stack slides) may contain sensitive text and should not be shared publicly.
- **Not included in portable profiles:** custom meshes, custom templates, multi-instance batches, photos/external backdrops, location coordinates, countdowns/timer state, global settings, and automatic launcher recreation.
- **Process-death behavior on profile import:** the picker target survives configuration changes, but a parsed confirmation draft may be lost on process death (requiring re-selection rather than silent import).
- **Memory trimming is reference-based:** `BitmapCacheTrimPolicy` clears references and UI preview caches; it does not force-recycle borrowed launcher bitmaps or guarantee total process PSS.

### Environment & Verification Gaps (Not Claimed as Passed)
1. **No GitHub Actions signing secrets configured (`0` secrets):**
   - Ephemeral debug certificates differ on every CI run (e.g., `eb720dbc…` vs. `a1821c93…`).
   - Blocks `v1.4.0-qa1` GitHub Release tag publication, **`HISTORICAL_UPGRADE=NOT_RUN`**, and signed production **`.aab`**.
2. **Screenshots not visually inspected in this VM:** `*.blob.core.windows.net` artifact downloads are blocked from the sandbox, so screenshot PNGs from `#51962158621` were verified for validity in CI but not opened visually or sampled for pixel contrast.
3. **No real-device / hardware measurements yet:**
   - No physical launcher QA on Pixel Launcher, One UI, or Nova Launcher.
   - No cold/warm render latency `p50`/`p95`, `dumpsys meminfo` PSS, post-trim PSS, idle worker count, or battery measurements.
   - No measured pixel-level WCAG contrast ratios over bright, dark, or high-frequency wallpapers (light, pearl, smoked, and custom mesh materials).
   - No runtime **16 KB page-size (`PAGE_SIZE=16384`)** device test (emulators ran `PAGE_SIZE=4096`).
   - No real Bluetooth battery, step-counter sensor, reboot, or timezone-change verification on physical hardware.
4. **Post-merge `main` commit `1926ade` did not re-run the emulator matrix** (expected: `workflow_dispatch` ran on `7342e23`; `15861fe` changed Markdown docs only).
5. **Play Store / Legal / Commercial blockers remain open** (see Section 5, Step 4).

---

## 5. How to Proceed (Prioritized Action Plan)

### Step 1 — Configure Signing Secrets & Publish Stable QA Release *(Owner Action)*
1. Add the **stable QA keystore** secrets in GitHub repository settings (never commit keystores or paste secrets into chat):
   - `QA_KEYSTORE_B64`
   - `QA_STORE_PASSWORD`
   - `QA_KEY_ALIAS`
   - `QA_KEY_PASSWORD`
   - `QA_CERT_SHA256`
2. Manually trigger **`Android CI (Glasora)`** on `main` with `run_emulator=true`.
   - For future versions (`v1.4.1+`), pass `baseline_run_id` and `baseline_sha256` so **`HISTORICAL_UPGRADE`** runs and passes.
3. Once the exact-commit matrix passes with the stable QA cert, tag **`v1.4.0-qa1`** to publish the direct downloadable `.apk` release.
4. Separately, when ready for Play Store submission, generate an **offline production upload keystore**, configure `RELEASE_KEYSTORE_B64` (or `RELEASE_STORE_FILE`), `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD`, enroll in Google Play App Signing, and tag a non-`-qa` release only after owner approval.

### Step 2 — Run Physical-Device QA & Real Measurements
Follow [`PHYSICAL_DEVICE_QA.md`](PHYSICAL_DEVICE_QA.md) on real Android 14–16 hardware across **Pixel Launcher**, **One UI**, and **Nova Launcher**:
- **Core widget & UX checks:** placement/pin callbacks, drag-resize, duplicate instance & pin cancellation, `WidgetConfigActivity` across Light/Dark/Dynamic themes, scrolling smoothness.
- **Portable profile checks:** style-only export/import with two same-type widgets, opt-in tasks/notes/Stack slides, wrong provider rejection, oversized/malformed JSON, target deleted while picker is open, cancellation, rotation, and process restart (verify unrelated state & global settings stay untouched).
- **Accessibility & scaling:** TalkBack traversal (including profile controls), D-Pad navigation, font scale **`1.3×`** and **`2.0×`**, live reduced-motion toggle.
- **Sensors & lifecycle:** real Bluetooth battery & step counter, device reboot, timezone change, and **`PAGE_SIZE=16384`** runtime check where hardware/AVD allows.
- **Performance & contrast baseline:** compare `v1.3.3` vs. `v1.4.0` on identical hardware/wallpaper/35-widget setup for cold/warm render latency (`p50`/`p95`), peak/retained/post-trim PSS (`adb shell dumpsys meminfo`), idle worker count, battery drain, and **actual rendered pixel contrast ratios** across bright/dark/high-frequency wallpapers (light, pearl, smoked, and custom mesh materials).
- **Visual inspection:** download and inspect the CI screenshot artifacts (`glasora-emulator-screenshots-api-34/35/36` from run `#51962158621`) from your browser.

### Step 3 — Next Engineering Sprint (`v1.4.1` / `v1.5`)
- Fix any visual contrast or physical-device regressions found in Step 2 (only adjust refresh intervals after latency/battery data exists).
- Triage and burn down the **`194` lint warnings** safely:
  1. Quick wins: `ObsoleteSdkInt` (`mipmap-anydpi-v26` → `mipmap-anydpi`), `DiscouragedApi` (`AndroidManifest.xml:102` orientation lock), `ModifierParameter` (9 composables).
  2. Layout & accessibility: `SmallSp` (65 instances `< 11sp`), `NestedWeights` (11 in widget XMLs), `HardcodedText` (58 → `@string` resources).
  3. Careful review: `GradleDependency` (10 updates, re-run full matrix after bumping) and `UnusedResources` (39 entries — confirm dynamic lookups before removing).
- Optionally expand **Portable Widget Profiles** to collection / template / custom mesh bundles with explicit dependency mapping and user-selected targets (never launcher IDs).
- Incrementally split oversized state/repository and Studio files into smaller tested feature modules.
- **Keep the 35-widget catalog frozen** until signing, physical-device QA, and Play readiness criteria pass.

### Step 4 — Google Play Store & Legal Readiness
Tracked in [`PLAY_STORE_CHECKLIST.md`](PLAY_STORE_CHECKLIST.md):
- **Brand & trademark:** owner sign-off on **Glasora** / *Glasora: Glass Widgets*, plus trademark search (IP India, USPTO, EUIPO, WIPO Classes 9 & 42) and live Play Store title search.
- **Weather API licensing:** decide on **Open-Meteo commercial subscription** (`customer-api.open-meteo.com`) or keep the app strictly free/non-commercial (`< 10,000` req/day free tier).
- **Monetization:** keep `Glasora Pro` disabled (`isPlayBillingConnected = false`) until Open-Meteo licensing and **Google Play Billing SDK** integration are complete.
- **Privacy policy:** replace the placeholder support email in `play_store/PRIVACY_POLICY.md` and host it at a public HTTPS URL.
- **Play Console forms:** complete Data Safety (approximate location only, ephemeral HTTPS, no ads/analytics/accounts), Health Apps declaration (*Activity & Fitness*; no Health Connect), IARC content rating, and App Access instructions.
- **Store assets:** create the **`1024 × 500`** Feature Graphic and capture **2–8** real-device screenshots (`1080 × 2400`). *(512 × 512 icon and listing copy already exist.)*
- **Closed testing:** run **12 testers × 14 consecutive days** if publishing from a personal developer account, and review final merged `.aab` R8/manifest output before rollout.

---

## 6. Key Reference Links
- **Merged PR #15:** https://github.com/sudoundefined/liquid-glass-widgets/pull/15
- **Post-merge `main` CI `#51965230472`:** https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51965230472
- **Full Emulator QA Matrix `#51962158621`:** https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962158621
- **Direct Release APK (`v1.3.1-qa1`, latest tagged):** https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.3.1-qa1/Glasora-v1.3.1-qa1.apk
- **Repo Docs:** [`V140_ARCHITECTURE_HANDOFF.md`](V140_ARCHITECTURE_HANDOFF.md) · [`PHYSICAL_DEVICE_QA.md`](PHYSICAL_DEVICE_QA.md) · [`PLAY_STORE_CHECKLIST.md`](PLAY_STORE_CHECKLIST.md) · [`LINT_TRIAGE.md`](LINT_TRIAGE.md) · [`PROJECT_SUMMARY.md`](PROJECT_SUMMARY.md)

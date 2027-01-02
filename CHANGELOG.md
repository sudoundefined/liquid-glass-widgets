# Glascend — Changelog

## 1.4.4-hotfix.4 · code 20 · source candidate

- Transfer up to 12 styles from My Widgets. Match each to a distinct placed widget of the same type. Custom gradients travel with styles. Custom Card layout and text require separate consent on both devices. Photos, private app records and launcher IDs stay local.
- Adapt Home and Bedside to large type and available width. Simplify Calculator, World Clock and compact Quick Toggles. Adjust forecast density in native samples and placed widgets.
- Retire disconnected launcher resources. Check app readiness during emulator starts and screen the hosted privacy notice before production builds.

## 1.4.4-hotfix.3 · code 19 · published QA

- Verify all three emulator journeys against one signed APK and one source commit. Add a 16 KB option for API 35.
- Keep permission denial feedback with the affected control and leave navigation reachable. Make large-text navigation responsive.
- Resolve preview inputs from one DataStore snapshot. Record host timing and label constraints by provider and size.
- Add a fresh 2× font check and a read-only hardware review script. See [QA instructions](QUICK_SETUP_QA.md).

## 1.4.4-hotfix.2 · code 18 · PRs #27 and #28

- Reserve space for the measured navigation dock, keep Home permission text readable and simplify the final setup screen.
- Use Android plurals for city and widget counts. Pair start and end padding in Flip Clock and Quick Toggles.
- Add an opt-in Android location dialog journey on disposable fresh CI emulators. Retain separate skip and historical upgrade checks.

## 1.4.4-hotfix.1 · code 17 · PR #26

- Balanced material rows, selected-style starter previews, sensor-aware access, separate Bluetooth and six additional setup screenshots.

## 1.4.4 · code 16 · PR #25

- Added four-step onboarding, a permissions reminder and a floating glass dock.

## 1.4.3-hotfix.4 · code 15 · PR #24

- Unified in-app native previews and launcher layouts. Updated clock metadata and stack hands.

## 1.4.3-hotfix.3 · code 14 · PR #23

- Aligned native launcher widgets with gallery styling.

## `v1.4.3-hotfix.2` — Quick setup and accessibility (historical)

- Keep one three-step setup with optional placement, skip and Back. Preserve saved appearance and wallpaper choices.
- Announce progress and selected controls, provide gauge labels, enlarge library actions and support single-column browsing.
- Share the wallpaper renderer cache, generate missing previews off the UI thread and run Bedside Mode updates only while visible.
- Exercise all three steps on fresh emulator runs. Leave historical upgrade data intact.

## `v1.4.3-hotfix.1` — Setup, permissions and widget fixes (QA published)

- Preview and save onboarding edits, preserve quick setup and tour position, and let users return to an earlier step with system Back.
- Refresh Android access on resume and separate current status from grant and management actions.
- Group Settings by task and move diagnostics, preview cache and debug controls into Advanced.
- Supply individual launcher and pin previews for all 35 providers and validate previews in the Android host smoke test.
- Refresh active battery consumers and distinguish discharging, charging, full, paused and unknown states.

## `v1.4.3` — QA evidence and widget accessibility (QA published)

- Publishes verified exact-commit matrix APK bytes rather than a potentially different tag rebuild; verifies per-API artifact identity, completion, runtime page size and exact widget counts.
- Extracts 57 literal widget layout strings, adds spoken action labels and selected dynamic bitmap descriptions, removes misleading initial AQI/media defaults and masks unavailable UV/AQI values.
- Preserves all 35 widget providers, permissions, package and brand. See the [published QA release](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.3-qa1) and [successful emulator matrix](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52752594738).

## `v1.4.2` — Production readiness & quality assurance (QA released 2026-12-30)

- [v1.4.2-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.2-qa1), main `27b62a3`, version code 10: [matrix #52736113567](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52736113567) and [build #52737577687](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52737577687). 96 Android tests, 38 Python tests, 201 lint warnings / 0 errors, 35 actual widget binds and resizes per API, historical 9 → 10 marker retained; 4096-byte runtime pages on all three emulators. Production AAB not verified.

- Separates protected production candidate signing from stable QA signing; independently pins upload certificate, validates every bundle payload entry, and rejects QA/debug certificates.
- Requires exact-commit API 34–36 widget-host and historical QA evidence before an AAB artifact; adds release manifest, bundletool and ELF gates and explicit true-16-KB runtime option.
- Adds About & Privacy, configurable public support contact and policy URL, accessible accordion states, and removes raw weather failures and diagnostic side effects.
- Adds synthetic signing, manifest and DataStore comparison tests. On-device preference retention, real-device UX and production signing remain unverified.

## `v1.4.1` — Glascend branding (PR #17 merged; historical QA release published)

- New public name (**Glascend** / **Glascend: Glass Widgets**), tagline (**Elevate your everyday.**), supplied faceted-prism launcher/round/monochrome/Quick Settings tile/Play Store icons, splash (`#101827`), Smart Stack label, default strings, diagnostics, `User-Agent`, Pro label, and store/documentation updates (`84` changed paths from `Glascend-v1.4.1-branding.patch`, SHA-256 `fb7303f1da5b8ce11f35c353297691be41e39401883240215b39bd4f437b3835`).
- Same package (`com.liquidglass.widgets`), all `35` provider classes, permissions (`ACCESS_FINE_LOCATION` absent), DataStore preferences, `glasora-widget-profile` schema, `glasora://pin/` URI, `glasora_pro_annual` / `glasora_pro_lifetime` SKU IDs, and signing gates. No new dependencies.
- **Verified (PR #17 @ `0e0b7c7`, based on `main` @ `c6d5a7c`):**
  - Full Matrix + Upgrade CI [`#52333632260`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52333632260) (**PASS**), PR check [`#52333600995`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52333600995) (**PASS**), Push check [`#52333589939`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52333589939) (**PASS**).
  - **`96/96` Android unit tests**, **`14/14` Python tests** (`7/7` `test_glascend_brand.py` + `7/7` `test_verify_qa_apk.py`), **`201` lint warnings / `0` errors** *(delta vs `194`: `HardcodedText` `58 → 57`, `UnusedResources` `39 → 45` dormant legacy `ic_launcher_*` aliases, `IconXmlAndPng` `0 → 2` for `ic_glascend` XML + density PNG fallbacks)*.
  - **`zipalign -c -P 16 4 and native ELF: OK`**, `application-label:'Glascend'`, `versionCode='9'`, `versionName='1.4.1'`, `35` merged widget providers, `Stable QA (fingerprint verified)` cert SHA-256 `589a65cbed4d114b5405959e67568dace73630b6054b3d5ce5f9a8ab02e5a7dc`.
  - Named CI artifact **`Glascend-v1.4.1-qa1`** (ID `18066576792`, `67,689,172` B, SHA-256 `33066ce1aa947f8896ee892ea490787d95855ea4e00b471a4880f100851e793c`).
  - **API 34, 35, and 36 emulators:** **ALL PASS** — `35/35` receivers, **`BOUND_WIDGET_HOST=PASS`** (`35` bindings, `35` resizes, `1` duplicate clock), invalid-ID guard closed, **`HISTORICAL_UPGRADE=PASS`** (`v1.4.0` code `8` from `#51980426184` → `v1.4.1` code `9`, same signer, private-data probe retained), `0` fatals, `0` ANRs, `5/5` PNGs captured per API (`18065597934` / `18065793858` / `18067525401`).
- **Remaining:** PR #17 review/merge, visual screenshot inspection (artifact blob host blocked in sandbox VM), physical launcher/TalkBack/mask/themed-icon/16 KB runtime QA, trademark & Play title clearance, hosted HTTPS privacy policy & support email, Open-Meteo commercial license decision, Play Billing, and production `.aab` signing secrets.

## `v1.4.0` — Architecture & performance (2026-12-26, PR #15 merged @ `1926ade`)

- Version code 8; no new dependencies, permissions or widget providers.
- Portable widget profile v1: user chooses a matching placed instance; appearance-only default and explicit optional personal content. No local widget identifiers, photo grants, coordinates, timers or caches in the wire schema.
- Exact card cache keys, duplicate render suppression, trim-aware invalidation, reduced blur-buffer allocations, finite bitmap geometry, and dedicated flip-clock palette/mesh inputs.
- Raw preference-flow deduplication before JSON decoding, snapshot-based style/mesh resolution, skip defaults for unplaced types.
- **Verified:** Post-merge `main` [`#51965230472`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51965230472) (`1926ade`, artifact `Glasora-v1.4.0-qa1` / `17919245834`, SHA-256 `b891ac4bc8d44f9a28e3d273de1483c9dc012f6b16a1e9179a9ec17628133ec7`), emulator matrix [`#51962158621`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962158621) (`workflow_dispatch`, `run_emulator=true` @ `7342e23`), [`#51962159236`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962159236) (`pull_request`), [`#51962134021`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962134021) (`push`) — **`94/94` Android unit tests** (`+6` patch + `+2` extra in `V140RegressionTest.kt`), **`7/7` Python tests**, **`194` lint warnings / `0` errors**, **`35` providers**, **`zipalign -c -P 16 4 and native ELF: OK`**, API 34/35/36 **`BOUND_WIDGET_HOST=PASS`** (`35` bindings, `35` resize updates, `1` duplicate clock, `0` fatals, `0` ANRs, `5/5` valid PNGs, `PAGE_SIZE=4096`). Named debug QA matrix artifact **`Glasora-v1.4.0-qa1`** (`17917871083`, `67,180,264` B, SHA-256 `142d638a5d4d7227987d687b7356523ff8f10e8ee65dc462e823a8e6ade9c1c3`, ephemeral debug cert).
- **Still pending:** Stable QA signing secrets / release tag, historical cross-version upgrade (`NOT_RUN`), production `.aab`, visual screenshot/pixel-contrast review, benchmarks, physical-device QA, and Play prerequisites. See [V140_MERGE_FINDINGS_AND_NEXT_STEPS.md](V140_MERGE_FINDINGS_AND_NEXT_STEPS.md) and [V140_ARCHITECTURE_HANDOFF.md](V140_ARCHITECTURE_HANDOFF.md).

## `v1.3.3` — Release readiness & UI virtualization (build verified; merged PR #13 and #14)

[CI #51951608981](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51951608981): 86 Android unit tests, 7 Python tests, 194 lint warnings / 0 errors, 35 providers and static 16 KB checks passed. The manual bound-host matrix [#51946215659](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51946215659) passed API 34/35/36 on the earlier PR #13 head, not the latest main. All three emulators used 4 KB runtime pages.


- Version code 7; no catalog, manifest permissions, dependencies or package changes.
- Fail-closed QA fingerprint, package/version/tag and historical APK checksum checks; QA prerelease requires same-commit, stable-signed API 34–36 emulator matrix evidence.
- Test-only real Android widget host binds all 35 providers, observes RemoteViews updates, changes size options, and exercises a second clock instance. Existing synthetic broadcast smoke is explicitly distinguished.
- Optional historical APK upgrade on disposable emulators verifies older versionCode, same signer and private app-data marker; not a complete DataStore migration test.
- Production bundle checksum/artifact output and configured certificate identity check.
- Corrected alpha-aware estimated text/accent contrast and Studio estimate labeling. Actual rendered-pixel contrast remains unverified.
- See [RELEASE_READINESS_V133.md](RELEASE_READINESS_V133.md). Same-commit emulator verification and physical devices are pending.

## `v1.3.2` — P0/P1 Stabilization (2026-12-26, PR #12 merged at `17561e0`)

- **Scope:** P0/P1 stabilization patch (`versionCode = 6`, `versionName = "1.3.2"`): nullable optional weather measurements + schema check & strict location-key reads, bounded UTF-8 backup input/nesting & portable backup stripping (no imported photo URI grants), single-use explicit pin `PendingIntent`s carrying template IDs, demand-aware worker lanes, `onRestored` ID remapping, atomic hydration/calculator/expense updates, boot-aware Pomodoro `bootCount` check, full `GlassStyleConfig` Undo/Redo, explicit missing template placeholder, safer bitmap cache keys (no caching user-picked photo backdrops), optional stable QA keystore provisioning (`QA_KEYSTORE_B64` / `QA_CERT_SHA256`), and 16 KB ZIP + native ELF alignment verification (`scripts/verify_elf_16k.py`). See [STABILIZATION_HANDOFF.md](STABILIZATION_HANDOFF.md).
- **Verified (CI & Emulators):**
  - Build CI [`#51942104596`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51942104596): **`80/80` unit tests PASS**, **`194` lint warnings / `0` errors / `0` info**, **`35` merged widget providers**, **`zipalign -c -P 16 4 and native ELF: OK`**, `ACCESS_FINE_LOCATION` absent (`67,032,812` B, SHA-256 `ecf872fb3ec44f51fb74ea48fa945d3ef80010e138674f54702c118a37f4eb78`, ephemeral debug cert).
  - Emulator QA Matrix [`#51942481035`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51942481035): **API 34, 35, and 36 ALL PASS** (`35/35` receivers, invalid-ID guard closed, `adb install -r` reinstall PASS, `0` fatals, `0` ANRs, `5/5` non-blank screenshots per API).
- **Not yet published / verified:** `v1.3.2-qa1` release tag is blocked pending `QA_KEYSTORE_B64` / `QA_CERT_SHA256` secrets; production `.aab`, cross-key upgrade testing, physical-device/launcher QA, Open-Meteo commercial licensing, and Play Billing remain pending.

## `v1.3.1-qa1` — Functional Completion & Regression Fixes (2026-12-26, `feat/v1.3-personalization` @ `419204a`)

### Fixed & Completed
- **Native Custom Builder V2 Renderer (`CustomBuilderWidget.kt`, `widget_custom_block_*.xml`):** Renders all 9 declarative block types (`TEXT`, `DATE`, `TIME`, `ICON`, `IMAGE`, `PROGRESS`, `BATTERY`, `WEATHER`, `COUNTDOWN`), H/V layouts, alignment, padding, spacing, bold typography, material/accent overrides, safe `content://` photos, and tap actions directly in `RemoteViews` — eliminating `toLegacyV1()` as primary path.
- **Independent Multi-City Weather (`WeatherRepository.kt`, `SyncWorkers.kt`, `CurrentWeatherWidget.kt`, `WidgetConfigActivity.kt`):** Added Open-Meteo city geocoding search & coordinate verification, strict per-instance cache lookup (never leaks global weather under a different city label), and deduplicated background fetching inside `WeatherSyncWorker`.
- **Genuine Duplicate & Pin Callback (`WidgetPinReceiver.kt`, `MainActivity.kt`, `GlassPreferencesRepository.kt`):** Snapshots existing widget IDs and clones source config/content (tasks, notes, stack, weather cache; pauses Pomodoro; resets timestamps to `0L`) **only** after confirming a unique newly installed owned widget ID. Zero copy on canceled pins.
- **Separated Lifecycle Timestamps (`Models.kt`, `BaseGlassWidgetProvider.kt`, `WidgetActionReceiver.kt`, `MyWidgetsScreen.kt`):** Split `lastRefreshRequestedMs`, `lastFetchSuccessMs`, and `lastRenderSuccessMs`; removed premature `Live` / `Updated` labels.
- **Widget-Type Defaults Connected:** `BaseGlassWidgetProvider.widgetTypeId()` resolves the registry ID and passes it to `getEffectiveGlassConfig(appWidgetId, widgetTypeId)`.
- **Custom Mesh Optics & Cache Invalidation (`MeshWallpaperSpec.kt`, `ProceduralWallpaperGenerator.kt`, `GlassBitmapCache.kt`, `LiquidGlassRenderer.kt`, `WallpaperStudioScreen.kt`):** Added `contentSignature()` across mesh caches & card keys, wired mesh sampling into `GlassPaletteResolver` and blurred backdrop rendering, and cleared stale mesh IDs when switching to built-in themes/collections.
- **Smart Contrast Honesty (`SmartContrastEngine.kt`, `GlassStyleConfig.kt`, `GlassStudioScreen.kt`):** Removed fabricated `7.0` default (`contrastRatioPrimary/Secondary/Accent` are nullable), measured secondary & accent ratios against the final composited surface, and displayed `Unmeasured · Off` when disabled.
- **Backup & Restore `v3` (`256 KB` cap):** Backward-compatible with `v1`–`v2`; covers custom collections, Builder V2 templates, custom mesh specs, active mesh ID, and widget-type defaults atomically.
- **Intentional Empty Tasks & Notes:** Added **Clear all** actions in `WidgetConfigActivity`, removed `"Add a note in Configure"` fallback, added empty-safe `cycleNoteNext`, and added honest empty states in `TasksWidget` & `NotesWidget`.
- **Explicit System Wallpaper Action (`CollectionsScreen.kt`):** Separated **Apply glass theme** from **Set system wallpaper** (`WallpaperManager.setBitmap` on `Dispatchers.IO`) with accurate confirmation toasts.
- **Image Decode & URI Hardening (`SafeImageDecoder.kt`):** Enforces `content://` scheme, bounds pre-decode, dynamic power-of-2 `inSampleSize`, `1024px` cap, safe exception handling, and intermediate bitmap recycling across `LiquidGlassRenderer`, `PhotoFrameWidget`, `CustomBuilderWidget`, `WidgetConfigActivity`, `CustomBuilderScreen`, and `GlassStudioScreen`.
- **Optional QA Keystore Config (`app/build.gradle.kts`):** Bumped to `versionCode = 5` / `versionName = "1.3.1"`; supports optional `QA_STORE_*` env vars for stable debug/QA upgrades without altering the strict production release gate.

### Verified
- **Unit tests:** `71/71` PASS (`+11` new regression tests in `V131RegressionTest.kt`).
- **Lint:** `194` warnings (`-4` vs `v1.3.0-qa1`), `0` errors, `0` info.
- **Release APK:** `Glasora-v1.3.1-qa1.apk` (`66,950,888` B, SHA-256 `a23f670c2292d08791e75bad629d592d1ddef6f0e5d2e0021891f0edf9cb90a4`, CI `#51931833043`).
- **Emulator QA (`#51931832288`):** **API 34, 35, and 36 ALL PASS** (`35/35` receivers, invalid-ID guard closed, `adb install -r` reinstall PASS, `0` fatals, `0` ANRs).
- **Reports added:** `V1_3_1_COMPLETION_REPORT.md`, `UPDATED_WIDGET_PARITY_REPORT.md`, `REGRESSION_TEST_REPORT.md`.

### Post-Merge Cleanup & Fixes (`main`, keeping `v1.3.1` / `versionCode = 5`)
- **Post-reboot same-day step increments (`StepRepository.kt`, `GlassPreferencesRepository.kt`):** Added `StepCounterState.carryOverSteps` (`Keys.STEP_CARRY_OVER`) so steps continue climbing immediately after `BOOT_COMPLETED` or unexpected counter resets on the same day.
- **Dynamic HTTP `User-Agent` (`DataState.kt`):** `ExternalApiInfo.USER_AGENT` now reads `BuildConfig.VERSION_NAME` dynamically instead of a hardcoded version string.
- **Regression tests (`V131RegressionTest.kt`):** Added `stepCounterCarryOverIncrementsAccuratelyAfterReboot` and `dynamicUserAgentMatchesBuildConfigVersion`.
- **Documentation & repo hygiene:** Archived 5 superseded milestone reports (`OPEN_UI_NIGHTLY.md`, `RELEASE_READINESS.md`, `V1_2_REGRESSION_REPORT.md`, `V1_3_IMPLEMENTATION_REPORT.md`, `WIDGET_PARITY_REPORT.md`) into [`docs/archive/`](docs/archive/); removed obsolete `scripts/download_inter_fonts.sh`; updated `README.md`, `PRODUCT_ROADMAP.md`, `LINT_TRIAGE.md`, `SECURITY_PRIVACY_AUDIT.md`, `REGRESSION_TEST_MATRIX.md`, `PHYSICAL_DEVICE_QA.md`, `PROJECT_SUMMARY.md`, `PRODUCT_SUMMARY.md`, `PLAY_STORE_CHECKLIST.md`, `play_store/PLAY_STORE_LISTING.md`, and `play_store/PRIVACY_POLICY.md` to `v1.3.1` on `main`.

## `v1.3.0-qa1` — Advanced Personalization & Product Experience (2026-12-26, `feat/v1.3-personalization` @ `9675326`)

### Added
- **My Widgets 2.0 (`MyWidgetsScreen.kt`):** Full-screen instance manager with custom names, search, category filters, 4-tier inheritance pill, `DataState`/permission badges, refresh timestamps, Refresh All, Duplicate & pin, Reset, and honest launcher guidance.
- **4-Tier Multi-Instance Architecture (`ConfigHierarchy.kt`):** `INSTANCE_OVERRIDE` → `WIDGET_TYPE_DEFAULT` → `GLOBAL_THEME` → `APP_DEFAULT`; DataStore retained (no Room). Extended `WidgetConfigActivity` with custom widget name, weather city label, Smart Contrast override, and Custom Card V2 selector.
- **Glasora Smart Contrast (`SmartContrastEngine.kt`):** WCAG 2.1 luminance & adaptive scrim solver targeting `4.5:1` AA / `7.0:1` AAA, LRU-cached, unified Studio + native renderer pass, zero extra wallpaper permissions.
- **Glasora Collections (`GlasoraCollections.kt`, `CollectionsScreen.kt`):** 6 original curated setups (`Essential`, `Focus`, `Wellness`, `Midnight`, `Aurora`, `Arctic`), preview, apply appearance, guided pinning, save/duplicate/rename/delete custom, versioned JSON import/export (`CollectionValidator`).
- **Custom Builder 2.0 (`CustomBuilderSchema.kt`, `CustomBuilderScreen.kt`):** Strictly validated declarative multi-template block editor (`TEXT`, `DATE`, `TIME`, `ICON`, `IMAGE`, `PROGRESS`, `BATTERY`, `WEATHER`, `COUNTDOWN`), H/V layout, alignment, padding, typography, material, safe tap actions, `content://` photo URI allowlist, legacy V1 migration, per-instance template selection.
- **Glass Studio Pro:** Smart Contrast & High-Contrast Glass toggles, live WCAG ratio badge, curated optical presets, `Per widget` routed to My Widgets 2.0.
- **Interactive Mesh Wallpaper Studio (`MeshWallpaperSpec.kt`, `WallpaperStudioScreen.kt`):** Draggable mesh gradient anchor nodes, intensity/softness sliders, zero-permission Photo Picker color extraction, off-main-thread bounded rendering, SAF PNG export, saved meshes, coordinated theme generation.
- **Reports & Tests:** Added `V13FeaturesTest.kt` (**`60/60` unit tests passing**), `V1_2_REGRESSION_REPORT.md`, `V1_3_IMPLEMENTATION_REPORT.md`, `PERFORMANCE_REPORT.md`, `SECURITY_REVIEW.md`, and `WIDGET_PARITY_REPORT.md`.

### Fixed & Improved
- **`ADAPTIVE` dark base & `Dynamic` accent (`GlassStyleConfig.kt`):** Used dark sapphire base for `ADAPTIVE` dark glass so dark wallpapers stay light-ink polarity; preserved Material You `Dynamic` accent color in light palettes.
- **Canonical Frankfurter host (`CurrencyRepository.kt`):** Migrated `api.frankfurter.app` → `api.frankfurter.dev/v1/latest` and bumped `User-Agent: Glasora/1.3.0`.
- **Verification:** CI `#51908815104` (`60/60` tests, `198` lint warnings / `0` new / `0` errors, `0` compiler warnings, `66,817,863` B / `+0.72%` APK) and Emulator QA `#51908814608` (**API 34, 35, 36 ALL PASS**, `35/35` receivers, `0` fatals, `0` ANRs).

## `v1.2.0-rc1-qa` — Release Candidate Hardening (2026-12-26, merged to `main` @ `c535263`)

### Fixed
- **Step Counter reboot preservation (`StepRepository.kt`):** Preserves same-day pre-reboot step counts when `storedBaseline == -1L` instead of wiping to `0L` (new calendar days still reset cleanly to `0L`).
- **World Clock UTC formatting (`WorldClockWidget.kt`):** Formats `+00:00` and `-00:00` offset IDs as plain `"UTC"` instead of `"UTC+00"`.
- **Android 14–16 package visibility (`AndroidManifest.xml`):** Added 5 minimal targeted `<queries>` intents (`APP_CALENDAR`, `APP_MUSIC`, `DIAL`, `STILL_IMAGE_CAMERA`, `https`) so `AgendaWidget`, `MediaPlayerWidget`, and `ShortcutsDockWidget` resolve apps reliably without `QUERY_ALL_PACKAGES`.
- **Lint & compiler hygiene (`227 → 198`, zero suppressions):** Resolved `QueryPermissionsNeeded` (5), `DefaultLocale` (1), `AutoboxingStateCreation` (3 Info — using `mutableIntStateOf` / `mutableFloatStateOf`), `UseOfNonLambdaOffsetOverload` (1), `ObsoleteSdkInt` (2 Kotlin), `TypographyDashes` (1), `DisableBaselineAlignment` (6), `RtlSymmetry` (8), `UselessParent` (2), and the `P3FeaturesTest.kt` redundant `Json` compiler warning. Confirmed `+1` warning in `v1.2.0` baseline (`223 → 224`) came from adding `androidx.lifecycle:lifecycle-runtime-compose:2.8.7`.

### Security & Hardening
- **HTTP bounds & validation:** Added ISO 4217 regex validation (`^[A-Z]{3}$`) and `256 KB` response cap in `CurrencyRepository.kt`, plus `512 KB` response cap in `WeatherRepository.kt`.
- **Release signing gate:** Added `keytool` and `jarsigner` non-debug certificate rejection in `.github/workflows/android-ci.yml`.
- **Third-party attributions:** Updated `ExternalApiInfo` (`DataState.kt`), `PRIVACY_POLICY.md`, and `PLAY_STORE_LISTING.md` with CAMS ENSEMBLE, CC BY 4.0, Frankfurter/ECB, and *"Rates By Exchange Rate API"* attributions.

### Testing & Documentation
- **Tests:** Added `RcRegressionTest.kt` (**`54/54` unit tests passing**, `0` failures, `0` errors).
- **Emulator QA (`#51902435645`):** Expanded `scripts/emulator_smoke.sh` (`aapt2`-verified `auto` package ID, invalid config ID guard, permission-revoked relaunch, multi-ID widget + timezone/date broadcasts, ANR detection). **API 34, 35, and 36 ALL PASS (`35/35` receivers, `0` fatals, `0` ANRs).**
- **Added RC docs:** `RELEASE_READINESS.md`, `LINT_TRIAGE.md`, `REGRESSION_TEST_MATRIX.md`, `PHYSICAL_DEVICE_QA.md`, `SECURITY_PRIVACY_AUDIT.md`, `PLAY_STORE_CHECKLIST.md`, `CHANGELOG.md`.

## `v1.2.0-qa1` — Stabilization Release (2026-12-26, `stabilize/v1.2.0` @ `f8f14a7`)

### Fixed & Changed
- **Honest `DataState` (zero fabricated values):** Added `DataState.kt` (`FRESH`, `STALE`, `UNAVAILABLE`, `ERROR`, `PERMISSION_REQUIRED`); eliminated synthetic weather, currency, battery, RAM, storage, and hydration defaults.
- **Privacy tightened:** Removed `ACCESS_FINE_LOCATION` completely (retains optional `ACCESS_COARSE_LOCATION` only, with manual city fallback); enforced in CI.
- **Weather cache & background sync:** Keyed weather cache by resolved `locationKey`; moved HTTP fetches out of broadcast receivers into WorkManager; removed `runBlocking`.
- **Atomic `v2` backups & ownership:** Hardened `BackupValidator` (`v2`, reads `1..2`, `128 KB` / `100` preset caps) and `PresetValidator` (`8 KB` cap) with single-transaction atomic restore; added `WidgetOwnershipValidator`.
- **Android 15+ DND & auto-rotate:** Safe `ToggleResult` handling without `startActivity()` from receiver context.
- **Per-instance lifecycle & caching:** Added non-exported `WidgetPinReceiver`, orphan override pruning, `GlassBitmapCache` (`12 MB` LRU + `onTrimMemory`), per-instance state for Tasks, Notes, Pomodoro (`elapsedRealtime` + completion worker), and Smart Stack, plus inline Tasks/Notes editors & `SurfaceFinish` override in `WidgetConfigActivity`.
- **World Clock & SmartStack:** Switched World Clock to live `<TextClock>` with accurate half-hour UTC offsets; added dedicated quote glyph in `CanvasGaugeRenderer`.
- **Studio architecture & a11y:** Added `StudioViewModel` (non-destructive draft + 20-step Undo/Redo + Discard), guarded bidirectional pager sync, `Dynamic` Material You accent fix, reactive `ContentObserver` reduced motion, `collectAsStateWithLifecycle()`, and `48dp` touch targets.
- **CI:** Strict APK/manifest/provider/signature checks; `v1.2.0-qa1` (`47/47` tests, API 34/35/36 smoke PASS).

## P3 Builder, Text Scale & Glasora Pro Hub — 2026-12-25 (`PR #4`, CI `#51766793267`)

### Added
- **Custom Widget Builder (`LG-022` — 35th widget):** Added `CustomWidgetTemplate`, `CustomBuilderWidget.kt`, `widget_custom_builder.xml`, and `CustomBuilderScreen.kt`.
- **Per-Widget Text Scale (`LG-020`):** Added `textScalePct` (`90% / 100% / 110%`) and `BaseGlassWidgetProvider.scaledSp()`.
- **Glasora Pro Entitlement Hub (`LG-023`):** Added `ProEntitlement.kt` (`BillingBridge` contract) and `GlasoraProScreen.kt` (zero fake unlocks, zero paywalls on core 34 widgets).
- **Tests:** Added `P3FeaturesTest.kt` (`32/32` unit tests).

## P2 Feature Parity & CI Hardening — 2026-12-25 (`PR #3`, CI `#51764076762`)

### Added
- **Full 34/34 Kotlin Widget Parity (`LG-017`):** Ported `ExpenseRingWidget`, `NetworkSpeedWidget`, `BreathingWidget`, `RainRadarWidget`, and `CityCompareWidget`.
- **Pure-Kotlin QR Preset Sharing (`LG-018`):** Zero-dependency ISO/IEC 18004 `QrCodeGenerator.kt`.
- **Studio Compare & Redo History (`LG-020`):** Persisted `REDO_GLASS_SNAPSHOT`, **Redo (`↷`)**, and **Compare / Showing Before**.
- **Local Diagnostics & Redacted Report (`LG-021`):** Zero-PII copyable support report in `SettingsScreen.kt`.
- **Tests:** Added `P2FeaturesTest.kt` (`28/28` unit tests).

## Glasora Rebrand & Onboarding Fix — 2026-12-24 (`v1.0`, `versionCode = 1`)

### Fixed & Changed
- Fixed cold-start onboarding race condition (`MainActivity.kt` waits on DataStore with branded `GlasoraSplash()`).
- Completed rebrand from *Liquid Glass* to **Glasora** (`Glasora: Glass Widgets`), preserving `com.liquidglass.widgets`, provider IDs, and user data; added `BRAND_GUIDELINES.md`, launcher icons, and `512×512` Play Store icon.

## Verified Build & Prismatic Integration — 2026-12-23 (`v1.0`, `versionCode = 1`)

### Added & Changed
- Integrated Prismatic UI Kit tokens (`Manrope` & `Roboto Flex` OFL variable fonts), `compileSdk/targetSdk = 36`, removed Health Connect `READ_STEPS`, eliminated legacy fabricated defaults, added `BackupValidator` v1, 3-step onboarding, and GitHub Actions CI.

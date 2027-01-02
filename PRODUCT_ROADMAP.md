# Glascend (formerly Glasora) — Product Management Roadmap (Updated 2027-01-01)

> **QA baseline · 2 January 2027** — [v1.4.4-hotfix.3-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.4-hotfix.3-qa1) (code 19, `b32fee5`) passed fresh, permission and 18 → 19 upgrade checks on Android 14–16 at 4 KB. **Source candidate** `1.4.4-hotfix.4` (code 20) needs Android CI. [QA instructions](QUICK_SETUP_QA.md).

> **Historical branding PR #17 (merged; CI & upgrade verified):** Glascend: Glass Widgets · *Elevate your everyday.* · `v1.4.1` (`versionCode = 9`), based on `main` @ `c6d5a7c` (PR #16). [Brand guidelines](BRAND_GUIDELINES.md).

**Brand Identity:** **Glascend** (`Glascend: Glass Widgets`) · *"Elevate your everyday."* (see [BRAND_GUIDELINES.md](BRAND_GUIDELINES.md) — **trademark & Play Store name availability verification required before release**)
**Canonical App:** `app/` (Kotlin/Compose, `com.liquidglass.widgets`, v1.4.4-hotfix.4 source candidate, code 20, API 34–36, **35 widgets frozen**)
**Transitional Sideload Reference:** `LiquidGlassApk/` (pure Java, `34` widgets, preserved historically outside repo root)
**Early progression:** `v1.3.1` (`8c3b826`, `5`) → `v1.3.2` (`17561e0`, `6`) → `v1.3.3` (`9191859`, `7`) → `v1.4.0` (`c6d5a7c`, `8`, `v1.4.0-qa1` published) → `v1.4.1` (code 9) → `v1.4.2-qa1` (code 10, published) → **v1.4.3 (code 11, source candidate)**

## Code 20 · P2 candidate

- Transfer up to 12 styles from My Widgets. Match each to a distinct placed widget of the same type. Custom gradients travel with styles. Custom Card layout and text require separate consent on both devices. Photos, private app records and launcher IDs stay local.
- Adapt Home and Bedside to large type and available width. Simplify Calculator, World Clock and compact Quick Toggles. Adjust forecast density in native samples and placed widgets.
- Retire disconnected launcher resources. Check app readiness during emulator starts and screen the hosted privacy notice before production builds.

## Historical v1.4.3 quality milestone

- P0: publish only the exact digest-tested QA artifact from a successful exact-commit matrix.
- P1: localize initial RemoteViews labels and expose key glyph controls / bitmap values to accessibility services.
- P1: rerun build and actual widget-host matrix with v1.4.2 historical baseline; physical QA and true 16 KB runtime remain release gates.
- P2: remaining runtime localization, small text/contrast checks, layout/profile expansion after baseline QA.
- Store gates remain owner decisions; no live billing or production publication in this patch.

## `v1.4.1` — Historical Glascend branding (PR #17 merged)

| Priority | Item | Current Status |
|---|---|---|
| P0 | Branding patch & static checks | **PASS** — `84` paths, `14/14` Python tests, `0` new permissions, `0` legacy user-facing literals. |
| P0 | CI build, tests, lint, 16 KB | **PASS (`#52333632260`)** — `96/96` Android tests, `201` lint warnings / `0` errors, `35` providers, `16 KB` ZIP/ELF OK. |
| P0 | Stable QA signing & historical upgrade | **PASS (`#52333632260`)** — `QA_CERT_SHA256 = 589a65cb…a7dc`, **`HISTORICAL_UPGRADE=PASS`** (`v1.4.0` code `8` → `v1.4.1` code `9`) on API 34, 35, and 36. |
| P0 | Production signing & store launch | **BLOCKED (Owner)** — `RELEASE_*` upload keystore, trademark clearance, HTTPS privacy policy, Open-Meteo license, Play Billing. |
| P1 | Visual & physical-device QA | **PENDING** — inspect CI screenshots (`18065597934`/`18065793858`/`18067525401`), Pixel/One UI/Nova masks, themed icons, TalkBack, font scaling, 16 KB runtime. |

## v1.4.0 — Architecture and performance (PR #15 merged @ `1926ade`)

| Priority | Item | Current Status |
|---|---|---|
| P1 | Portable profile | **PASS (Unit + CI)** — same-type user-selected target, appearance-only default, optional supported content, atomic instance-only restore, no imported local references. |
| P1 | Renderer | **PASS (Unit + CI + Emu)** — exact optical keys, striped shared render cache, bounded inputs, lower blur allocations, `35/35` host renders & resize updates on API 34/35/36 (`#51962158621`). |
| P1 | State | **PASS (Unit + CI)** — raw preference flow deduplication before JSON decode; single-snapshot style/mesh resolution. |
| P0 | Signing / Release | **BLOCKED (Secrets)** — `0` secrets configured; `v1.4.0-qa1` release tag, historical upgrade (`NOT_RUN`), and production `.aab` await owner-controlled keys. |
| P1 | Measured quality | **PENDING** — physical-device render timing, PSS/memory, idle battery, actual pixel contrast, screenshot visual inspection, and TalkBack/16 KB runtime evidence. |
| P2 | Remaining portability | Code 20 adds bundle mapping, custom meshes and optional photo-free cards. Other instance data stays local. |

See [V140_MERGE_FINDINGS_AND_NEXT_STEPS.md](V140_MERGE_FINDINGS_AND_NEXT_STEPS.md) and [V140_ARCHITECTURE_HANDOFF.md](V140_ARCHITECTURE_HANDOFF.md). Verified by post-merge `main` CI [`#51965230472`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51965230472) (`1926ade`, artifact `17919245834`) and full emulator matrix [`#51962158621`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962158621) (`7342e23`, `94/94` Android tests, `7/7` Python tests, `194` lint warnings / `0` errors, `16 KB` static OK, artifact `Glasora-v1.4.0-qa1` / `17917871083`).

## v1.3.3 — Release readiness (merged; latest build verified)

[CI #51951608981](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51951608981): 86 Android unit tests, 7 Python tests, 194 lint warnings / 0 errors, 35 providers and static 16 KB checks passed. The manual bound-host matrix [#51946215659](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51946215659) passed API 34/35/36 on the earlier PR #13 head, not the latest main. All three emulators used 4 KB runtime pages.

| Priority | Item | Exit criterion |
|---|---|---|
| P0 | Stable QA signing and real upgrade | Configure owner-controlled QA key, full same-signature upgrade with historical APK (or establish new stable baseline). |
| P0 | Real widget-host matrix | API 34/35/36: 35/35 bound RemoteViews and size updates on each; no crash/ANR; duplicate clock. |
| P0 | Production signing and store | Verified upload-key AAB, commercial weather licensing, hosted privacy policy, billing, Play listing and required device/testing evidence. |
| P1 | Manual device QA | Pixel/One UI/Nova adaptive resize, pin/cancel, multi-instance, reboot/timezone, TalkBack, 16 KB runtime. |
| P1 | Visual/performance quality | Evaluate actual rendered contrast (not model ratio) and refresh/bitmap/battery benchmarks. |
| P1 | Portable instance backup | Design opt-in mapping and restore UX, preserve content, never grant imported URIs. Scheduled after release-readiness infrastructure. |

See [RELEASE_READINESS_V133.md](RELEASE_READINESS_V133.md). Full same-commit matrix and store prerequisites remain pending.

## P0/P1 Stabilization (`v1.3.2`, PR #12 merged on `main` @ `17561e0`)

| Item | Priority | Deliverable | Current Status | Evidence |
| :--- | :---: | :--- | :--- | :--- |
| `V1.3.2-P0` | P0 | Weather nullable schema & strict location-key reads; bounded UTF-8 backup & nesting; no imported photo URI grants; single-use explicit pin `PendingIntent`s; demand-aware worker lanes | **PASS (Unit + CI + Emu)** | CI `#51942104596` (`80/80`), Emulator `#51942481035` (API 34–36). |
| `V1.3.2-P1` | P1 | `onRestored` ID remapping, atomic hydration/calc/expense writes, Pomodoro `bootCount`, full `GlassStyleConfig` Undo/Redo, explicit missing template placeholder, safer bitmap cache keys | **PASS (Unit + CI + Emu)** | `V131RegressionTest.kt` (`+7` tests), `STABILIZATION_HANDOFF.md`. |
| `V1.3.2-16K` | P0 | 16 KB ZIP & native ELF alignment (`scripts/verify_elf_16k.py` + `zipalign -c -P 16 4`) | **PASS (CI)** | `zipalign -c -P 16 4 and native ELF: OK` (`#51942104596`). |
| `V1.3.2-QA` | QA | `v1.3.2-qa1` release tag & cross-key upgrade test | **BLOCKED (Secrets)** | `0` secrets configured; requires `QA_KEYSTORE_B64`, `QA_STORE_PASSWORD`, `QA_KEY_ALIAS`, `QA_KEY_PASSWORD`, `QA_CERT_SHA256`. |

## Functional Completion & Regression Fixes (`v1.3.1`, merged on `main`)

| Item | Priority | Deliverable | Current Status | Evidence |
| :--- | :---: | :--- | :--- | :--- |
| `V1.3.1-P0-1` | P0 | Native Custom Builder V2 `RemoteViews` renderer | **PASS (Unit + CI)** | `CustomBuilderWidget.kt` + 4 block XML layouts; zero `toLegacyV1()` primary path (`V131RegressionTest`). |
| `V1.3.1-P0-2` | P0 | Multi-city weather geocoding, isolation & worker dedup | **PASS (Unit + CI)** | `WeatherRepository.kt`, `SyncWorkers.kt`, `CurrentWeatherWidget.kt`, `WidgetConfigActivity.kt`. |
| `V1.3.1-P0-3` | P0 | Safe Duplicate & pin callback | **PASS (Unit + CI)** | `WidgetPinReceiver.kt` + `MainActivity.pinWidget()` + `duplicateWidgetConfig()`. |
| `V1.3.1-P0-4` | P0 | Split request/fetch/render timestamps | **PASS (Unit + CI)** | `Models.kt`, `BaseGlassWidgetProvider.kt`, `MyWidgetsScreen.kt`. |
| `V1.3.1-P1-5..12` | P1 | Type defaults, mesh optics/cache, Smart Contrast secondary/accent & null off-state, Backup v3, intentional empty tasks/notes, explicit Collections system wallpaper, `SafeImageDecoder` | **PASS (Unit + CI)** | [V1_3_1_COMPLETION_REPORT.md](V1_3_1_COMPLETION_REPORT.md), [REGRESSION_TEST_REPORT.md](REGRESSION_TEST_REPORT.md), [UPDATED_WIDGET_PARITY_REPORT.md](UPDATED_WIDGET_PARITY_REPORT.md). |
| `V1.3.1-FIX` | P1 | Post-reboot same-day `StepRepository.carryOverSteps` & dynamic `BuildConfig.VERSION_NAME` `User-Agent` | **In PR (CI verified before merge)** | `StepRepository.kt`, `GlassPreferencesRepository.kt`, `DataState.kt`, `V131RegressionTest.kt`. |
| `V1.3.1-QA` | QA | `73/73` unit tests (with `+2` new tests), `194` lint warnings (`0` err / `0` info), API 34/35/36 emulator matrix + `adb install -r` + invalid-ID close check | **PASS (CI + Emu)** | Release `#51931833043`, `main` `#51933639955`, Emulator `#51931832288`. Physical-device QA pending. |

## Advanced Personalization Milestone (`v1.3.0`, merged on `main`)

| Phase | Deliverable | Current Status | Evidence |
| :--- | :--- | :--- | :--- |
| `V1.3-P0` | Independent `v1.2` regression audit | **PASS** | [docs/archive/V1_2_REGRESSION_REPORT.md](docs/archive/V1_2_REGRESSION_REPORT.md) (verified `main` @ `c535263`, CI `#51906075046`). |
| `V1.3-P1` | My Widgets 2.0 | **PASS (CI + Emu)** | `MyWidgetsScreen.kt` (search, category filter, inheritance pill, badges, Duplicate & pin, Reset, honest launcher note). |
| `V1.3-P2` | 4-Tier Multi-Instance Architecture | **PASS (Unit + CI)** | `ConfigHierarchy.kt` + extended `WidgetConfigOverride` & `WidgetConfigActivity` (DataStore retained, no Room). |
| `V1.3-P3` | Glascend Smart Contrast | **PASS (192-combo matrix)** | `SmartContrastEngine.kt` + `ADAPTIVE` dark base & `Dynamic` accent fix (`V13FeaturesTest` + `V12StabilizationTest`). |
| `V1.3-P4` | Glascend Collections (6 curated + JSON) | **PASS (Unit + CI)** | `GlasoraCollections.kt` + `CollectionsScreen.kt` (`Essential`, `Focus`, `Wellness`, `Midnight`, `Aurora`, `Arctic`). |
| `V1.3-P5` | Custom Builder 2.0 | **PASS (Unit + CI)** | `CustomBuilderSchema.kt` + `CustomBuilderScreen.kt` + per-instance `CustomBuilderWidget` V2. |
| `V1.3-P6` | Glass Studio Pro controls | **PASS (CI + Emu)** | Smart Contrast/High-Contrast toggles, live WCAG ratio badge, curated optical presets, draft-only sliders. |
| `V1.3-P7` | Interactive Mesh Wallpaper Studio | **PASS (CI + Emu)** | `MeshWallpaperSpec.kt` + `WallpaperStudioScreen.kt` (draggable nodes, Photo Picker color extract, SAF PNG export). |
| `V1.3-P8/9` | UI polish, Frankfurter v2, Perf & Security | **PASS (`+0.72%` APK)** | [PERFORMANCE_REPORT.md](PERFORMANCE_REPORT.md), [SECURITY_REVIEW.md](SECURITY_REVIEW.md), [docs/archive/WIDGET_PARITY_REPORT.md](docs/archive/WIDGET_PARITY_REPORT.md); `0` new perms/workers/lint warnings. |
| `V1.3-P10` | Tests, CI & API 34/35/36 QA | **PASS (`60/60`)** | CI `#51908815104` + Emulator `#51908814608` (`35/35` receivers, `0` fatals, `0` ANRs). |

## Stabilization Milestone (`v1.2.0`, merged to `main` @ `c535263`)

| ID | Priority | Work Item | Current Status | Evidence / Notes |
| :--- | :---: | :--- | :--- | :--- |
| `STAB-01` | P0 | Eliminate fabricated data & add explicit `DataState` | **PASS (Unit + CI)** | Added `DataState.kt` (`FRESH`/`STALE`/`UNAVAILABLE`/`ERROR`/`PERMISSION_REQUIRED`); removed fake weather, currency, battery, RAM, storage & hydration defaults (`V12StabilizationTest`). |
| `STAB-02` | P0 | Weather cache identity & coarse-only location | **PASS (Unit + CI)** | Keyed weather cache by `locationKey` (city/GPS); removed `ACCESS_FINE_LOCATION` completely (manifest, runtime checks, UI, docs); manual city fallback preserved. |
| `STAB-03` | P0 | Background network fetches & safe receivers | **PASS (Unit + CI)** | Removed `runBlocking` and receiver HTTP calls; `WidgetActionReceiver` delegates to expedited WorkManager jobs; added `WidgetOwnershipValidator`. |
| `STAB-04` | P0 | Atomic v2 JSON import/export & validation | **PASS (Unit + CI)** | Hardened `BackupValidator` (upgraded to `v3` in `v1.3.1`, reads `v1–v3`, `256 KB` / `100` preset caps, strict bounds, unique IDs); `PresetValidator` (`8 KB` cap); single-transaction `applyBackupPayload()`. |
| `STAB-05` | P0 | Android 15+ safe DND & Auto-Rotate toggles | **PASS (CI + API 35/36 Smoke)** | `ToggleResult` enum; verifies `SecurityException` and actual `currentInterruptionFilter`; zero `startActivity()` from broadcast context. |
| `STAB-06` | P0 | Strict CI verification & signing gate | **PASS (CI `#51933639955`)** | Hard-fails on missing APK, fonts/licenses, wrong package, `ACCESS_FINE_LOCATION`, merged provider count != `35`, `zipalign`, or `apksigner`; release `.aab` fails fast if signing secrets are absent (`0` secrets configured). |
| `STAB-07` | P0 | API 34 / 35 / 36 emulator smoke matrix | **PASS (CI `#51931832288`)** | Manual `workflow_dispatch` only (auto runs disabled). All 3 APIs passed: `35/35` receivers, normal/live reduced-motion + `font_scale=1.3`/cold reduced-motion launch, invalid-ID guard, `adb install -r` reinstall, `0` fatal crashes, `0` ANRs. *(Note: automated launcher drag-resize & TalkBack traversal still require device QA.)* |
| `STAB-08` | P1 | Pin callback, instance lifecycle & per-widget state | **PASS (Unit + CI)** | Non-exported `WidgetPinReceiver`; `deleteWidgetOverride()` / `pruneOrphanOverrides()`; per-instance keys for Tasks, Notes, Pomodoro (`elapsedRealtime` + completion worker) & Glascend Stack. |
| `STAB-09` | P1 | Bounded bitmap cache & `onTrimMemory` | **PASS (CI)** | `GlassBitmapCache` (12 MB LRU + `trim(level)`), recycles intermediate bitmaps in `LiquidGlassRenderer`. |
| `STAB-10` | P1 | Live World Clock & SmartStack quote glyph | **PASS (CI)** | `widget_world_clock.xml` uses `<TextClock>` with `setTimeZone()` and accurate half-hour UTC offsets (`UTC+05:30`); dedicated `renderQuoteGlyph`. |
| `STAB-11` | P1 | Non-destructive Studio draft & 20-step Undo/Redo | **PASS (Unit + CI)** | `StudioViewModel` holds draft + 20-step Undo/Redo + `isDirty` / Discard; guarded bidirectional pager sync; `Dynamic` Material You accent fix. |
| `STAB-12` | P1 | Reactive reduced motion & `48dp` touch targets | **PASS (CI + API 34/35/36 Smoke)** | `ContentObserver` on `ANIMATOR_DURATION_SCALE`; `collectAsStateWithLifecycle()`; `48dp` targets on Studio & Home controls. |

## Core Feature Backlog (`LG-001` – `LG-023`)

| ID | Priority | Work Item | Current Status | Notes / Next Action |
| :--- | :---: | :--- | :--- | :--- |
| `LG-001` | P0 | Reproducible Kotlin build | **PASS (Online CI)** | CI `#51933639955` (`52087be`): `compileDebugKotlin` 0 warnings, `71/71` unit tests (`73/73` after cleanup PR), `0` lint errors. |
| `LG-002` | P0 | Update Play target (`>= 36`) | **PASS (Kotlin CI)** | `compileSdk = 36`, `targetSdk = 36` verified in CI (`aapt2 dump badging`). |
| `LG-003` | P0 | Inventory & migration contract | **Complete (CI Verified)** | `registry/widget-parity-manifest.json` maps all 34 Java widgets → **`34/34` ported + `custom_builder` (`35` total in Kotlin, frozen)**. |
| `LG-004` | P0 | Guard unfinished destinations | **Complete (CI Verified)** | Dead-end shortcuts fixed, `proPreview` gated to `BuildConfig.SHOW_DEV_TOOLS`, Bedside Mode live (`LG-013`). |
| `LG-005` | P0 | Widget reliability & fallback | **Code + Smoke Verified · Device QA Pending** | System widget radii, XML fallbacks, live `<TextClock>`, ownership validation, `GlassBitmapCache`, and `35/35` receivers verified across API 34–36 emulators. |
| `LG-006` | P0 | Refresh, data & error handling | **Complete (CI Verified)** | Explicit `DataState`, `locationKey` cache identity, WorkManager sync & Pomodoro completion, no receiver HTTP, `StepRepository` `-1L` boot baseline + `carryOverSteps`. |
| `LG-007` | P0 | Release security & privacy | **Complete (CI Verified)** | `ACCESS_FINE_LOCATION` removed (`ACCESS_COARSE_LOCATION` only), zero Health Connect, atomic `v3` backup, `SafeImageDecoder`, `WidgetOwnershipValidator`, strict signing gate. |
| `LG-008` | P0 | Store-readiness | **Docs Ready · Manual Steps Pending** | Needs: trademark check, Open-Meteo commercial license review, hosted HTTPS privacy URL + support email, screenshots/feature graphic, `RELEASE_STORE_*` upload keystore + non-`-qa` tag for signed `.aab`, and 12-tester × 14-day closed testing. |
| `LG-009` | P1 | First-widget 3-step onboarding | **Complete (CI Verified)** | Primary 3-step flow + optional 7-step tour; cold-start DataStore race fixed. |
| `LG-010` | P1 | Widget detail screen | **Complete · CI PASSING** | `WidgetDetailScreen.kt` with live multi-size carousel, material/backdrop chips, favorite toggle, and pin/configure actions. |
| `LG-011` | P1 | Port Smart Stack | **Complete · CI PASSING** | `SmartStackWidget.kt` (per-instance state, quote glyph, honest `DataState`) + `SmartStackScreen.kt`. |
| `LG-012` | P1 | Port Home Composer | **Complete · CI PASSING** | `ComposerScreen.kt` (`Glascend Compose` simulated 4-col planner, honest launcher disclaimer). |
| `LG-013` | P1 | Port Bedside Mode | **Complete · CI PASSING** | `StandByActivity.kt` + `StandByTileService.kt` (`Glascend Bedside`). |
| `LG-014` | P1 | Port high-value missing widgets | **Complete · CI PASSING** | `TasksWidget`, `NotesWidget` (both editable per instance + Clear all), `PomodoroWidget`, `ShortcutsDockWidget`, `MediaPlayerWidget`, `AgendaWidget`. |
| `LG-015` | P1 | Complete backup/restore | **Complete (CI Verified)** | Strict `v3` JSON export/import (`v1–v3` compatible), `256 KB` cap, single-transaction atomic restore, Merge/Replace preview dialog. |
| `LG-016` | P1 | Widget-instance lifecycle | **Complete · CI PASSING** | `MyWidgetsScreen.kt`, `InstalledWidgetsSheet.kt`, `WidgetConfigActivity.kt` (ownership check, Tasks/Notes editors, finish override), `WidgetPinReceiver.kt`, orphan cleanup. |
| `LG-017` | P2 | Remaining 5 Java-only widgets | **Complete · CI PASSING** | `ExpenseRingWidget`, `NetworkSpeedWidget`, `BreathingWidget`, `RainRadarWidget`, `CityCompareWidget`. |
| `LG-018` | P2 | Port QR preset sharing | **Complete · CI PASSING** | Pure-Kotlin ISO/IEC 18004 `QrCodeGenerator.kt`. |
| `LG-019` | P2 | Theme bundles & presets | **Existing** | Ready for on-device QA. |
| `LG-020` | P2/P3 | Glass compare, Undo/Redo & text scale | **Complete · CI PASSING** | `StudioViewModel` 20-step Undo/Redo + non-destructive draft + Compare + per-widget Text Scale (`90%/100%/110%`). |
| `LG-021` | P2 | Local diagnostics & redacted report | **Complete · CI PASSING** | Diagnostics accordion reports `DataState`, `locationKey` presence, `GlassBitmapCache` usage, orphan cleanup, and Open-Meteo/Frankfurter v2/ExchangeRate-API/OFL attributions (zero PII). |
| `LG-022` | P3 | Custom Widget Builder | **Complete · CI PASSING** | `CustomBuilderWidget.kt` (35th widget, native Builder 2.0 multi-block renderer) + `CustomBuilderScreen.kt`. |
| `LG-023` | P3 | Monetization (`Glascend Pro`) | **Hub Ready · Play Billing Pending** | `ProEntitlement.kt` + `GlasoraProScreen.kt`. Zero fake unlocks or paywalls; waits on Play Console SKUs. |

## Remaining Before Google Play Production Launch
1. Configure production upload keystore secrets (`RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`, plus optional `QA_STORE_*` for stable sideload QA upgrades) and build/verify a signed API 36 `.aab`.
2. Resolve Open-Meteo commercial licensing, trademark check for *Glascend*, hosted HTTPS Privacy Policy URL + support email, Play Store graphics/screenshots, Play Billing SKUs, and 12-tester × 14-day closed testing.
3. Execute physical-device & multi-launcher QA (launcher duplicate-pin callback, drag-resize, multi-instance placement, TalkBack, keyboard focus, OEM battery/DND behavior, reboot/timezone changes, and release R8 Macrobenchmarks).
4. Optional lint hygiene pass on the remaining `194` warnings (`0` errors, `0` info).

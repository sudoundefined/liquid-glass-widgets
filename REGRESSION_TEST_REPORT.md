# Glasora `v1.3.1` — Regression Test Report

- **Commit SHA:** `419204a6a1b256bd55ee2a5859825e713d52134a` (`v1.3.1-qa1`)
- **Branch CI (`#51931330616`):** **PASS** (`71` total, `0` failures, `0` errors · `194` lint warnings, `0` errors, `0` info)
- **Tag Release CI (`#51931833043`):** **PASS** (`Glasora-v1.3.1-qa1.apk`, `66,950,888` B, SHA-256 `a23f670c2292d08791e75bad629d592d1ddef6f0e5d2e0021891f0edf9cb90a4`)
- **Emulator QA Matrix (`#51931832288`):** **PASS** (API 34, 35, 36)

---

## 1. Automated Unit / Robolectric Regression Tests (`V131RegressionTest.kt` + Existing Suites)

Total executed in CI: **`71` tests (`0` failures, `0` errors)** — `+11` new tests added in `v1.3.1`:

| # | Test Method (`V131RegressionTest`) | Scenario Verified | Result |
| :-: | :--- | :--- | :---: |
| 1 | `twoWeatherWidgetsWithDifferentCitiesStayIsolatedAndDeduplicate` | Two distinct cities (London, Tokyo), duplicate London widget deduplicated to 1 group, unverified city never displays global Bengaluru weather | **PASS** |
| 2 | `twoIndependentCustomBuilderTemplatesWithMultipleBlocksRenderNatively` | Template A (VERTICAL, 5 blocks, OBSIDIAN) & Template B (HORIZONTAL, 4 blocks, PEARL, unsafe `https://` URI stripped) render natively via `CustomBuilderWidget.buildRemoteViews()` | **PASS** |
| 3 | `duplicatePinCallbackCopiesOnlyOnConfirmedNewOwnedIdAndNeverOnCancel` | Canceled pin, ambiguous 2-ID diff, and unowned ID return `null`; confirmed unique new ID clones override/tasks/notes/stack, pauses Pomodoro, resets timestamps to `0L` | **PASS** |
| 4 | `widgetTypeDefaultsActuallyInheritInNativeResolution` | `DigitalPillClockWidget().widgetTypeId() == "digital_pill"`, type default overrides global theme, instance override overrides type default | **PASS** |
| 5 | `failedRefreshAndStaleTimestampsStayHonest` | `lastRefreshRequestedMs`, `lastFetchSuccessMs`, and `lastRenderSuccessMs` stay independent; stale/missing weather resolves to `STALE`/`UNAVAILABLE` | **PASS** |
| 6 | `customMeshRenderingUpdatesPaletteAndInvalidatesCacheKey` | Editing mesh node changes `contentSignature()`, invalidates `GlassBitmapCache.cardKey()`, and switches `GlassPaletteResolver` polarity | **PASS** |
| 7 | `smartContrastReportsNullWhenOffAndMeasuresSecondaryAndAccent` | Smart Contrast off returns `null` primary/secondary/accent (never `7.0`); enabled returns measured primary >= `4.5:1`, secondary >= `3.0:1`, and non-null accent ratio | **PASS** |
| 8 | `backupV3ExportsAndRestoresCollectionsTemplatesMeshesAndTypeDefaultsAtomically` | Round-trip `v3` backup preserves collections, Builder V2 templates, mesh specs, active mesh ID, and type defaults; legacy `v1` JSON remains compatible | **PASS** |
| 9 | `emptyTaskAndNoteListsPersistIntentionallyWithoutPlaceholders` | Clearing tasks/notes stores `emptyList()` without placeholder strings; `cycleNoteNext()` on empty list does not crash; `TasksWidget`/`NotesWidget` render cleanly | **PASS** |
| 10 | `safeImageDecoderRejectsUnsafeSchemesAndComputesBoundedSampleSize` | Rejects `https://`, `file://`, `intent://`, empty; accepts `content://`; downsamples 48 MP (`8000×6000`) by `>= 4x` | **PASS** |
| 11 | `upgradePreservesExistingLegacyJsonWithoutDataLoss` | Deserializes legacy `WidgetConfigOverride` and `GlassStyleConfig` JSON safely with default new fields; registry remains `35` | **PASS** |

*Existing suites (`V13FeaturesTest` updated for nullable `contrastRatioPrimary`, `V12StabilizationTest`, `RcRegressionTest`, `P3FeaturesTest`, `P2FeaturesTest`, core tests): **60/60 PASS**.*

---

## 2. Automated Android Emulator QA Matrix (`#51931832288`)

| Check | API 34 (Android 14) | API 35 (Android 15) | API 36 (Android 16) |
| :--- | :---: | :---: | :---: |
| `aapt2` package & version | `com.liquidglass.widgets` `v1.3.1 (5)` | `com.liquidglass.widgets` `v1.3.1 (5)` | `com.liquidglass.widgets` `v1.3.1 (5)` |
| Registered widget receivers | **`35 / 35`** | **`35 / 35`** | **`35 / 35`** |
| Normal launch / onboarding PID | `2743` | `2342` | `2698` |
| Live reduced-motion + `1.3×` font PID | `2743` | `2342` | `2698` |
| Cold reduced-motion launch PID | `4297` | `3389` | `3524` |
| `WidgetConfigActivity` invalid-ID guard | **PASS (closed)** | **PASS (closed)** | **PASS (closed)** |
| Permission-revoked launch PID | `4668` | `3881` | `3961` |
| Multi-ID widget + TIMEZONE/TIME/DATE broadcasts | **PASS** | **PASS** | **PASS** |
| In-place reinstall upgrade (`adb install -r`) PID | `5049` | `4233` | `4359` |
| Fatal exceptions / ANRs | **`0` / `0`** | **`0` / `0`** | **`0` / `0`** |
| Non-blank screenshots (`> 4 KB`) | **`5/5`** (`348–383 KB`) | **`5/5`** (`349–382 KB`) | **`5/5`** (`350–381 KB`) |
| Overall | **PASS** | **PASS** | **PASS** |

---

## 3. Not Yet Verified (Honest Pending List)

- **Physical device & OEM launchers (Pixel, One UI, Nova):** Interactive `requestPinAppWidget` duplicate-pin confirmation callbacks, manual widget drag-resize, live wallpaper-change visual inspection, real reboot persistence, and live Bluetooth/step sensor hardware.
- **Release-mode performance benchmarks:** Macrobenchmark / Perfetto startup & frame-timing measurements on R8-minified release builds.
- **TalkBack screen-reader traversal & keyboard focus order:** Requires interactive human QA on physical hardware.
- **Production `.aab` & signing:** Requires owner-supplied `RELEASE_STORE_*` secrets (currently `0` secrets configured).

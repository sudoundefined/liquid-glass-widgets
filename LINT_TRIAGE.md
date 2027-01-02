# Glascend — Android lint triage

> **QA baseline · 2 January 2027** — [v1.4.4-hotfix.3-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.4-hotfix.3-qa1) (code 19, `b32fee5`) passed fresh, permission and 18 → 19 upgrade checks on Android 14–16 at 4 KB. **Source candidate** `1.4.4-hotfix.4` (code 20) needs Android CI. [QA instructions](QUICK_SETUP_QA.md).

[Code 19 CI](https://github.com/sudoundefined/liquid-glass-widgets/commit/b32fee51d481f481fe368b983302fa5f1bb4a25e#commitcomment-218157202) reports zero errors and 72 warnings. There are 37 NestedWeights, 21 UnusedResources, 10 GradleDependency, 2 IconXmlAndPng, 1 DiscouragedApi and 1 ObsoleteSdkInt.

Code 20 addresses the unused resource list, retires the legacy v26 launcher files and replaces three weighted grids. Re-run lintDebug and compare issue IDs, then review the launcher and large-type captures. The new total is unknown. Keep active Glascend density icons until device checks confirm any replacement.

## Historical reports

**Baseline (`v1.1.0`, `main` @ `78fb725`):** `223` Warnings, `3` Information, `0` Errors  
**Stabilization (`v1.2.0-qa1`, `f8f14a7`, CI `#51901147062`):** `224` Warnings, `3` Information, `0` Errors, `1` Kotlin test compiler warning  
**RC1 (`v1.2.0-rc1-qa`, `59887da`, CI `#51902435944`):** `198` Warnings, `0` Information, `0` Errors, `0` Kotlin compiler warnings  
**`v1.3.1` (`main` @ `52087be`, CI `#51933639955`):** `194` Warnings, `0` Information, `0` Errors, `0` Kotlin compiler warnings  
**`v1.3.2` (`stabilize/v1.3.2-p0-p1` @ `c70685e`, CI `#51942104596`):** `194` Warnings, `0` Information, `0` Errors, `0` Kotlin compiler warnings  
**Historical (`v1.4.0`, `main` @ `1926ade`, CI `#51965230472`):** **`194` Warnings, `0` Information, `0` Errors, `0` Kotlin compiler warnings** *(net **-33** findings vs `v1.2.0-qa1`, zero suppressions added)*

**Historical baseline (v1.4.2):** 201 warnings, 0 errors (65 SmallSp, 57 HardcodedText, 45 UnusedResources, 11 NestedWeights, 10 GradleDependency, 9 ModifierParameter, 2 IconXmlAndPng, 1 DiscouragedApi, 1 ObsoleteSdkInt). The v1.4.3 candidate extracts 57 literal XML attributes without lint suppressions; run lint before claiming a warning reduction.

---

## 1. Root Cause of Historical `223 → 224` Bump

In `v1.2.0`, `app/build.gradle.kts` added `androidx.lifecycle:lifecycle-runtime-compose:2.8.7` to enable lifecycle-aware `collectAsStateWithLifecycle()` in `MainActivity.kt`, triggering **+1 `GradleDependency`** warning (`9 → 10`).

---

## 2. Resolved Findings (`30` Warnings + `3` Information + `1` Compiler Warning)

| Category | Severity | Lint / Compiler ID | Before (`v1.2.0-qa1`) | After (`v1.3.1`) | Resolution & Files |
| :--- | :--- | :--- | ---: | ---: | :--- |
| Correctness | Warning | `QueryPermissionsNeeded` | 5 | **0** | Added minimal targeted `<queries>` intents (`CALENDAR`, `MUSIC`, `DIAL`, `STILL_IMAGE_CAMERA`, `https`) in `AndroidManifest.xml` — zero `QUERY_ALL_PACKAGES`. |
| Correctness | Warning | `DefaultLocale` | 1 | **0** | Specified `java.util.Locale.US` in `UvAqiWidget.kt`. |
| Performance | Information | `AutoboxingStateCreation` | 3 | **0** | Switched to `mutableIntStateOf` / `mutableFloatStateOf`. |
| Performance | Warning | `UseOfNonLambdaOffsetOverload` | 1 | **0** | Lambda `Modifier.offset { ... }` in `StudioSegmentedControl`. |
| Performance | Warning | `ObsoleteSdkInt` | 3 | **1** | Removed redundant `SDK_INT >= S` checks in `StudioTheme.kt` (`minSdk = 34`). |
| Usability | Warning | `TypographyDashes` | 1 | **0** | Updated `widget_breathing` in `strings.xml` to `4–7–8 Breathing`. |
| Performance | Warning | `DisableBaselineAlignment` | 6 | **0** | Added `android:baselineAligned="false"` to horizontal widget rows. |
| i18n / RTL | Warning | `RtlSymmetry` | 8 | **0** | Added symmetric `paddingStart`/`paddingEnd` across widget layouts. |
| Performance | Warning | `UselessParent` | 2 | **0** | Flattened redundant outer `LinearLayout` in `widget_screen_time.xml` & `widget_water_habit.xml`. |
| Usability | Warning | `SmallSp` | 66 | **65** | Reduced during `v1.3.1` widget layout updates (`-1`). |
| Internationalization | Warning | `HardcodedText` | 61 | **58** | Reduced during `v1.3.1` widget layout updates (`-3`). |
| Kotlin Compiler | Warning | Redundant `Json` instance | 1 | **0** | Extracted `companion object { val lenientJson }` in `P3FeaturesTest.kt`. |

---

## 3. Justified Remaining Warnings (`194` Total, `0` Errors)

None of the remaining warnings are suppressed to deflate metrics; each is intentionally deferred where visual/device testing or dependency migration can be performed safely:

| Category | Severity | Lint ID | Count | Justification & Planned Action |
| :--- | :--- | :--- | ---: | :--- |
| Usability | Warning | `SmallSp` | 65 | Micro-labels (`9sp–10sp`) inside compact `2×2` (`~110dp`) RemoteViews layouts. Blindly raising all 65 risks truncation/clipping without multi-launcher visual testing. |
| Internationalization | Warning | `HardcodedText` | 58 | XML placeholder strings (`"AGENDA"`, `"WORLD CLOCK"`, etc.), largely overwritten at runtime via `RemoteViews.setTextViewText`. Extract to `strings.xml` when adding localization. |
| Performance | Warning | `UnusedResources` | 39 | Palette tokens & fallback drawables (e.g., `colors.xml` Prismatic kit parity tokens). Intentionally retained until parity/resource audit. |
| Performance | Warning | `NestedWeights` | 11 | Grid rows in `widget_calculator.xml` and `widget_quick_toggles.xml` (`RemoteViews` does not support `ConstraintLayout`). |
| Correctness | Warning | `GradleDependency` | 10 | Newer AndroidX versions available. Frozen until a dedicated dependency-upgrade pass with full regression tests. |
| Correctness | Warning | `ModifierParameter` | 9 | Parameter ordering in existing composables. Cosmetic API cleanup deferred to avoid unnecessary caller churn. |
| Correctness | Warning | `DiscouragedApi` | 1 | `StandByActivity` `android:screenOrientation="sensorLandscape"`. Intentional for nightstand Bedside Mode on phones; verify large-screen/foldable letterboxing on API 36 hardware. |
| Performance | Warning | `ObsoleteSdkInt` | 1 | `res/mipmap-anydpi-v26` standard Android adaptive icon qualifier convention. |

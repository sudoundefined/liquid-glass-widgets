# Glasora `v1.4.0` — Lint & Compiler Warning Triage Report

> **Current status:** v1.4.2 (code 10) is a source-only quality candidate based on main after the merged v1.4.1 branding release. v1.4.1-qa1 is the published historical QA baseline; older PR, candidate and CI statements below are historical, not v1.4.2 results. See [production readiness](PRODUCTION_READINESS_V142.md).

**Baseline (`v1.1.0`, `main` @ `78fb725`):** `223` Warnings, `3` Information, `0` Errors  
**Stabilization (`v1.2.0-qa1`, `f8f14a7`, CI `#51901147062`):** `224` Warnings, `3` Information, `0` Errors, `1` Kotlin test compiler warning  
**RC1 (`v1.2.0-rc1-qa`, `59887da`, CI `#51902435944`):** `198` Warnings, `0` Information, `0` Errors, `0` Kotlin compiler warnings  
**`v1.3.1` (`main` @ `52087be`, CI `#51933639955`):** `194` Warnings, `0` Information, `0` Errors, `0` Kotlin compiler warnings  
**`v1.3.2` (`stabilize/v1.3.2-p0-p1` @ `c70685e`, CI `#51942104596`):** `194` Warnings, `0` Information, `0` Errors, `0` Kotlin compiler warnings  
**Current (`v1.4.0`, `main` @ `1926ade`, CI `#51965230472`):** **`194` Warnings, `0` Information, `0` Errors, `0` Kotlin compiler warnings** *(net **-33** findings vs `v1.2.0-qa1`, zero suppressions added)*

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

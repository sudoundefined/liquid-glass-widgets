# Glasora `v1.2.0` — Lint & Compiler Warning Triage Report

**Baseline (`v1.1.0`, `main` @ `78fb725`):** `223` Warnings, `3` Information, `0` Errors  
**Stabilization (`v1.2.0-qa1`, `f8f14a7`, CI `#51901147062`):** `224` Warnings, `3` Information, `0` Errors, `1` Kotlin test compiler warning  
**RC1 (`v1.2.0-rc1-qa`, `59887da`, CI `#51902435944`):** **`198` Warnings, `0` Information, `0` Errors, `0` Kotlin compiler warnings** *(net **-29** lint findings resolved, zero suppressions added)*

---

## 1. Root Cause of the `223 → 224` Baseline Increase

In `v1.2.0`, `app/build.gradle.kts:108` added:
```kotlin
implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
```
to enable lifecycle-aware `collectAsStateWithLifecycle()` in `MainActivity.kt`. That single dependency triggered **+1 `GradleDependency`** warning (`9 → 10`), accounting exactly for `223 → 224`.

---

## 2. Resolved Findings (`26` Warnings + `3` Information + `1` Compiler Warning)

| Category | Severity | Lint / Compiler ID | Before | After | Resolution & Files |
| :--- | :--- | :--- | ---: | ---: | :--- |
| Correctness | Warning | `QueryPermissionsNeeded` | 5 | **0** | Added minimal targeted `<queries>` intents (`CALENDAR`, `MUSIC`, `DIAL`, `STILL_IMAGE_CAMERA`, `https`) in `AndroidManifest.xml` — zero `QUERY_ALL_PACKAGES`. Fixes real Android 14–16 package-visibility resolution in `AgendaWidget`, `MediaPlayerWidget`, `ShortcutsDockWidget`. |
| Correctness | Warning | `DefaultLocale` | 1 | **0** | Specified `java.util.Locale.US` in `UvAqiWidget.kt:54`. |
| Performance | Information | `AutoboxingStateCreation` | 3 | **0** | Switched to `mutableIntStateOf` (`GlassComponents.kt:549`, `InstalledWidgetsSheet.kt:69`) and `mutableFloatStateOf` (`SettingsScreen.kt:123` — fixed initial type mismatch caught by CI in `8a77287`). |
| Performance | Warning | `UseOfNonLambdaOffsetOverload` | 1 | **0** | Switched `StudioSegmentedControl` indicator in `GlassComponents.kt:577` to lambda `Modifier.offset { IntOffset(animatedOffset.roundToPx(), 0) }`, eliminating per-frame recomposition. |
| Performance | Warning | `ObsoleteSdkInt` | 3 | **1** | Removed redundant `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S` checks and unused `Build` import in `StudioTheme.kt` (`minSdk = 34`). |
| Usability | Warning | `TypographyDashes` | 1 | **0** | Updated `widget_breathing` in `res/values/strings.xml:81` to `4–7–8 Breathing`. |
| Performance | Warning | `DisableBaselineAlignment` | 6 | **0** | Added `android:baselineAligned="false"` to horizontal rows in `widget_battery_rings.xml`, `widget_city_compare.xml`, `widget_flip_clock.xml`, `widget_hourly_forecast.xml`, and `widget_world_clock.xml` (2 rows). |
| i18n / RTL | Warning | `RtlSymmetry` | 8 | **0** | Added symmetric `paddingStart`/`paddingEnd` across `widget_city_compare.xml` (2), `widget_media_player.xml`, `widget_pomodoro.xml`, and `widget_world_clock.xml` (4). |
| Performance | Warning | `UselessParent` | 2 | **0** | Flattened redundant outer `LinearLayout` in `widget_screen_time.xml` and `widget_water_habit.xml`. |
| Kotlin Compiler | Warning | Redundant `Json` instance | 1 | **0** | Extracted `companion object { val lenientJson }` in `P3FeaturesTest.kt:51`. |

---

## 3. Justified Remaining Warnings (`198` Total, `0` Errors)

None of the remaining warnings are suppressed to deflate metrics; each is intentionally deferred to post-RC work where appropriate visual/device testing or dependency migration can be performed safely:

| Category | Severity | Lint ID | Count | Justification & Planned Action |
| :--- | :--- | :--- | ---: | :--- |
| Usability | Warning | `SmallSp` | 66 | Micro-labels (`9sp–10sp`) inside compact `2×2` (`~110dp`) RemoteViews layouts. Blindly raising all 66 to `11sp` risks truncation/clipping without multi-launcher visual testing. **Action (`v1.3.0`):** Audit & raise per widget with screenshots on Pixel/One UI/Nova. |
| Internationalization | Warning | `HardcodedText` | 61 | XML placeholder strings (`"AGENDA"`, `"WORLD CLOCK"`, etc.), largely overwritten at runtime via `RemoteViews.setTextViewText`. **Action (`v1.3.0`):** Extract to `strings.xml` as part of localization setup. |
| Performance | Warning | `UnusedResources` | 39 | Palette tokens & fallback drawables (e.g., `colors.xml` Prismatic kit parity tokens). Kept during RC freeze to avoid breaking resource parity or dynamic lookups. **Action (`v1.3.0`):** Prune strictly unused entries after parity audit. |
| Performance | Warning | `NestedWeights` | 11 | Grid rows in `widget_calculator.xml` and `widget_quick_toggles.xml` (`RemoteViews` does not support `ConstraintLayout`). **Action (`v1.3.0`):** Evaluate `GridLayout` / flattened XML where supported by launchers. |
| Correctness | Warning | `GradleDependency` | 10 | Newer AndroidX versions available (e.g., `core-ktx 1.15.0 → 1.20.0`). Intentionally frozen for RC stability — no unverified major library bumps before release. **Action (`v1.3.0`):** Batch dependency upgrade with full regression pass. |
| Correctness | Warning | `ModifierParameter` | 9 | Parameter ordering in existing composables (`GlassComponents.kt`, `OnboardingScreen.kt`, `WidgetLibraryScreen.kt`, etc.). Cosmetic API cleanup deferred to avoid churn across callers during RC freeze. |
| Correctness | Warning | `DiscouragedApi` | 1 | `StandByActivity` `android:screenOrientation="sensorLandscape"` (`AndroidManifest.xml:80`). Intentional for nightstand Bedside Mode on phones; verify large-screen/foldable letterboxing behavior on API 36 hardware before removing. |
| Performance | Warning | `ObsoleteSdkInt` | 1 | `res/mipmap-anydpi-v26` standard Android adaptive icon qualifier convention. Retained for clarity and launcher compatibility. |

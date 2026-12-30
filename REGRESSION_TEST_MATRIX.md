# Glasora `v1.3.2` — Regression Test Matrix

> **Current status (2026-12-30):** [v1.4.2-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.2-qa1) (code 10) is published and verified on API 34–36 at main `27b62a3`. v1.4.3 (code 11) is the next source candidate: English widget resource extraction, targeted spoken labels, and exact-binary QA evidence. No v1.4.3 Android build or device results are claimed. See [quality handoff](QUALITY_HANDOFF_V143.md). Older sections are historical.

**Historical baseline branch:** `stabilize/v1.3.2-p0-p1` (`com.liquidglass.widgets`, `versionCode = 6`, `versionName = "1.3.2"`, merged into `main` in PR #12)
**Automated Layers:** JUnit / Robolectric Unit Tests (**`80/80` PASS**, `#51942104596`) · Android Lint (`194` warnings, `0` errors) · Strict APK / 16 KB ELF Verification · API 34/35/36 Emulator QA Smoke Matrix (`#51942481035`, **ALL PASS**)  
**Manual Layer:** Physical-Device & Multi-Launcher QA ([PHYSICAL_DEVICE_QA.md](PHYSICAL_DEVICE_QA.md))

---

## v1.4.0 regression additions (**PASS** — `#51962158621`, `94/94` total)

`V140RegressionTest` (`8` tests): profile opt-in content and preservation, external backdrop stripping, malformed/oversized/unknown/wrong-type profile rejection, exact cache keys and generation-guarded trim, finite bitmap dimensions, packed blur equivalence against a naive separable reference, deleted/unowned target rejection + global/override state preservation, and invalid crop / `NaN` / duplicate & unknown stack slides / multibyte UTF-8 > `256 KB` rejection. Manual profile export/import UI flows (rotation, cancellation, mismatch, removed target), screenshot pixel contrast, and render/memory/battery benchmarks remain pending on physical devices.

## 1. Automated Unit & Robolectric Regression Suite

| Test Class | Area Covered | Key Assertions |
| :--- | :--- | :--- |
| `V131RegressionTest` | `v1.3.1` + `v1.3.2` completion & stabilization | Native Custom Builder V2 block rendering, multi-city weather cache isolation, nullable missing weather metrics & future-timestamp guard, bounded UTF-8 backup & nesting rejection, legacy backup verified-location retention & Replace clearing type defaults, explicit fresh owned pin IDs, full `GlassStyleConfig` Undo/Redo & style-only reset, Pomodoro `bootCount` wall-clock fallback, `remapWidgetIds` preservation, `carryOverSteps` post-reboot increments, dynamic `BuildConfig.VERSION_NAME` `User-Agent`, Smart Contrast off-state/secondary/accent, Backup `v3`. |
| `V13FeaturesTest` | `v1.3.0` personalization | 4-tier `ConfigHierarchyResolver`, `SmartContrastEngine` 192-combo matrix, 6 curated `GlasoraCollections` + JSON import/export, `CustomBuilderSchema` validation & legacy migration, `MeshWallpaperSpec` bounds. |
| `V12StabilizationTest` | P0/P1 stabilization contracts | Zero fabricated defaults (`CurrencySnapshot`, `HydrationState`, `BatteryAccessory`, `StorageStats`, `RamStats`); strict weather parser rejects missing temperature; `locationKey` cache invalidation; `DataStateResolver` covers all 5 states; `BackupValidator` bounds & sanitization; `PresetValidator` limits; `WorldClockWidget` half-hour UTC offsets; `StepRepository` reboot preservation; `PomodoroState` `elapsedRealtime`; `Dynamic` Material You accent; `StudioViewModel` Undo/Redo/Discard; `WidgetOwnershipValidator` & 35-widget parity. |
| `RcRegressionTest` | RC hardening edge cases | `StepRepository` normal increase, reboot without `BOOT_COMPLETED`, reboot with `-1L` marker, midnight rollover; `WorldClockWidget` positive/negative/zero/half/quarter-hour offsets; `CurrencyRepository` & `WeatherRepository` exact TTL boundary expiration; `CurrencyRepository` rejects `0`, negative, missing, malformed JSON; `BackupValidator` rejects corrupt/empty/array/unsupported versions & caps `120 → 100` presets; `PresetValidator` rejects blank/malformed; `PomodoroState` paused/expired/legacy epoch fallback; `StudioViewModel` 20-step Undo cap & `markApplied`; `WidgetOwnershipValidator` rejects `0`, negative, `null`, `.nightly`. |
| `P3FeaturesTest` | Custom Builder & Pro Hub | 35th widget registered (`custom_builder`), `scaledSp` clamping (`90%–110%`), `CustomWidgetTemplate` round-trip, `WidgetConfigOverride` legacy JSON default, `LocalPreviewBillingBridge` honest free state. |
| `P2FeaturesTest` | Parity, QR, Diagnostics | Remaining P2 widgets, pure-Kotlin ISO/IEC 18004 QR generator, redo history, redacted diagnostics. |
| `WeatherAndCurrencyParserTest` | Network parsers | Valid/invalid Open-Meteo, geocoding, Frankfurter v2, and `open.er-api.com` parsing. |
| `PresetAndThemeValidationTest` | Themes & presets | Preset snapshots, material/finish mappings, legacy alias resolution. |
| `PrismaticTokensTest` | Design system | WCAG contrast checks, Manrope/Roboto Flex tokens, color/spacing/size parity. |

*(See [REGRESSION_TEST_REPORT.md](REGRESSION_TEST_REPORT.md) and [docs/archive/RELEASE_READINESS.md](docs/archive/RELEASE_READINESS.md) for historical CI results.)*

---

## 2. Automated Emulator QA Smoke Matrix (API 34, 35, 36)

Executed manually via GitHub Actions `workflow_dispatch` (`run_emulator=true`) using [scripts/emulator_smoke.sh](scripts/emulator_smoke.sh):

| Check | Method | Pass Criteria |
| :--- | :--- | :--- |
| APK identity | `aapt2 dump badging` (`auto`) vs installed package | Matches `com.liquidglass.widgets`, `versionCode=5`, `versionName=1.3.1` (never hardcoded `.nightly`). |
| Widget registration | `pm query-receivers -a APPWIDGET_UPDATE` | Exactly **35** receivers registered. |
| Fresh launch / onboarding | `am start -W` + screenshot (`01_launch.png`) | Process stays alive; zero fatal crashes. |
| Keyboard / D-Pad nav | `KEYCODE_TAB`, `DPAD_RIGHT`, `DPAD_LEFT` + screenshot (`02_keyboard_nav.png`) | Process alive; zero crashes. |
| Live reduced motion + 1.3× font | `animator_duration_scale=0.0`, `font_scale=1.3` (no force-stop) + screenshot (`03_live_reduced_motion_large_font.png`) | Same PID alive; zero crashes. |
| Cold reduced-motion launch | `force-stop` + `am start -W` + screenshot (`04_reduced_cold.png`) | New PID alive; zero crashes. |
| Upgrade reinstall | `adb install -r` over installed APK | Preserves package/state cleanly; zero crashes. |
| Invalid config ID guard | `am start WidgetConfigActivity --ei appWidgetId 0` | Rejects cleanly and closes via `WidgetOwnershipValidator`; zero crashes. |
| Permission denial resilience | `pm revoke ACCESS_COARSE_LOCATION`, `ACTIVITY_RECOGNITION` + relaunch + screenshot (`05_perms_revoked.png`) | Process alive; zero crashes. |
| Multi-widget & system broadcasts | `APPWIDGET_UPDATE` (`appWidgetIds=101,102`) on representative providers + `TIMEZONE_CHANGED`, `TIME_SET`, `DATE_CHANGED` on `BootAndSystemReceiver` | Zero fatal exceptions. |
| Crash & ANR scan | `logcat -d -s AndroidRuntime:E ActivityManager:E` | **`0` fatal exceptions** and **`0` ANRs**. |

---

## 3. Resolved & Remaining Edge Cases

1. **Step Counter post-reboot same-day increment — FIXED (`carryOverSteps`):** `StepRepository` now persists `carryOverSteps` inside `StepCounterState` (`Keys.STEP_CARRY_OVER`). When `ACTION_BOOT_COMPLETED` resets `baseline = -1L`, `carryOverSteps` preserves pre-reboot steps so subsequent same-day steps add accurately (`carryOverSteps + (raw - baseline)`). Covered by `V131RegressionTest.stepCounterCarryOverIncrementsAccuratelyAfterReboot`.
2. **Emulator vs Physical Device:** The emulator matrix does **not** certify OEM launcher drag-resize (`Pixel`, `One UI`, `Nova`), interactive `requestPinAppWidget` duplicate-pin callbacks, live TalkBack announcements, real Bluetooth accessories, physical step sensors, or real reboot power-cycle persistence. Track those in [PHYSICAL_DEVICE_QA.md](PHYSICAL_DEVICE_QA.md).
3. **API 35/36 screenshot timing:** Verify `02_keyboard_nav.png` vs `03_live_reduced_motion_large_font.png` byte sizes in each run (`sleep 4` included in script).

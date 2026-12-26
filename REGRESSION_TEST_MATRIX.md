# Glasora `v1.2.0` — Regression Test Matrix

**Branch:** `stabilize/v1.2.0` (`com.liquidglass.widgets`, `versionCode = 3`, `versionName = "1.2.0"`)  
**Automated Layers:** JUnit / Robolectric Unit Tests · Android Lint · Strict APK / Manifest Verification · API 34/35/36 Emulator QA Smoke Matrix  
**Manual Layer:** Physical-Device & Multi-Launcher QA ([PHYSICAL_DEVICE_QA.md](PHYSICAL_DEVICE_QA.md))

---

## 1. Automated Unit & Robolectric Regression Suite

| Test Class | Area Covered | Key Assertions |
| :--- | :--- | :--- |
| `V12StabilizationTest` | P0/P1 stabilization contracts | Zero fabricated defaults (`CurrencySnapshot`, `HydrationState`, `BatteryAccessory`, `StorageStats`, `RamStats`); strict weather parser rejects missing temperature; `locationKey` cache invalidation; `DataStateResolver` covers all 5 states; `BackupValidator` v1/v2 bounds & sanitization; `PresetValidator` limits; `WorldClockWidget` half-hour UTC offsets; `StepRepository` reboot preservation; `PomodoroState` `elapsedRealtime`; `Dynamic` Material You accent; `StudioViewModel` Undo/Redo/Discard; `WidgetOwnershipValidator` & 35-widget parity. |
| `RcRegressionTest` | RC hardening edge cases | `StepRepository` normal increase, reboot without `BOOT_COMPLETED`, reboot with `-1L` marker, midnight rollover; `WorldClockWidget` positive/negative/zero/half/quarter-hour offsets; `CurrencyRepository` & `WeatherRepository` exact TTL boundary expiration; `CurrencyRepository` rejects `0`, negative, missing, malformed JSON; `BackupValidator` rejects corrupt/empty/array/v0/v3 & caps `120 → 100` presets; `PresetValidator` rejects blank/malformed; `PomodoroState` paused/expired/legacy epoch fallback; `StudioViewModel` 20-step Undo cap & `markApplied`; `WidgetOwnershipValidator` rejects `0`, negative, `null`, `.nightly`. |
| `P3FeaturesTest` | Custom Builder & Pro Hub | 35th widget registered (`custom_builder`), `scaledSp` clamping (`90%–110%`), `CustomWidgetTemplate` round-trip, `WidgetConfigOverride` legacy JSON default, `LocalPreviewBillingBridge` honest free state. |
| `P2FeaturesTest` | Parity, QR, Diagnostics | Remaining P2 widgets, pure-Kotlin ISO/IEC 18004 QR generator, redo history, redacted diagnostics. |
| `WeatherAndCurrencyParserTest` | Network parsers | Valid/invalid Open-Meteo, geocoding, Frankfurter, and `open.er-api.com` parsing. |
| `PresetAndThemeValidationTest` | Themes & presets | Preset snapshots, material/finish mappings, legacy alias resolution. |
| `PrismaticTokensTest` | Design system | WCAG contrast checks, Manrope/Roboto Flex tokens, color/spacing/size parity. |

*(Plus `7` test files total — exact run count verified via CI `TEST-*.xml` results in [RELEASE_READINESS.md](RELEASE_READINESS.md).)*

---

## 2. Automated Emulator QA Smoke Matrix (API 34, 35, 36)

Executed manually via GitHub Actions `workflow_dispatch` (`run_emulator=true`) using [scripts/emulator_smoke.sh](scripts/emulator_smoke.sh):

| Check | Method | Pass Criteria |
| :--- | :--- | :--- |
| APK identity | `aapt2 dump badging` (`auto`) vs installed package | Matches `com.liquidglass.widgets`, `versionCode=3`, `versionName=1.2.0` (never hardcoded `.nightly`). |
| Widget registration | `pm query-receivers -a APPWIDGET_UPDATE` | Exactly **35** receivers registered. |
| Fresh launch / onboarding | `am start -W` + screenshot (`01_launch.png`) | Process stays alive; zero fatal crashes. |
| Keyboard / D-Pad nav | `KEYCODE_TAB`, `DPAD_RIGHT`, `DPAD_LEFT` + screenshot (`02_keyboard_nav.png`) | Process alive; zero crashes. |
| Live reduced motion + 1.3× font | `animator_duration_scale=0.0`, `font_scale=1.3` (no force-stop) + screenshot (`03_live_reduced_motion_large_font.png`) | Same PID alive; zero crashes. |
| Cold reduced-motion launch | `force-stop` + `am start -W` + screenshot (`04_reduced_cold.png`) | New PID alive; zero crashes. |
| Invalid config ID guard | `am start WidgetConfigActivity --ei appWidgetId 0` | Rejects cleanly via `WidgetOwnershipValidator`; zero crashes. |
| Permission denial resilience | `pm revoke ACCESS_COARSE_LOCATION`, `ACTIVITY_RECOGNITION` + relaunch + screenshot (`05_perms_revoked.png`) | Process alive; zero crashes. |
| Multi-widget & system broadcasts | `APPWIDGET_UPDATE` (`appWidgetIds=101,102`) on 10 representative providers + `TIMEZONE_CHANGED`, `TIME_SET`, `DATE_CHANGED` on `BootAndSystemReceiver` | Zero fatal exceptions. |
| Crash & ANR scan | `logcat -d -s AndroidRuntime:E ActivityManager:E` | **`0` fatal exceptions** and **`0` ANRs**. |

---

## 3. Known Edge Cases & Post-RC Nuances

1. **Step Counter post-reboot same-day increment:** When `ACTION_BOOT_COMPLETED` resets `storedBaseline = -1L` while preserving `storedToday` (e.g., `1200`), the next reading sets `baseline = raw` and returns `1200` (preventing loss or double-counting). However, subsequent increments on the same day use `(raw - baseline).coerceAtLeast(storedToday)`, meaning displayed steps won't climb past `1200` until post-reboot `raw - baseline > 1200`. A clean schema addition (`carryOverSteps`) is deferred to `v1.3.0` to avoid a DataStore migration during RC freeze.
2. **Emulator vs Physical Device:** The emulator matrix does **not** certify OEM launcher drag-resize (`Pixel`, `One UI`, `Nova`), live TalkBack announcements, real Bluetooth accessories, physical step sensors, or real reboot power-cycle persistence. Track those in [PHYSICAL_DEVICE_QA.md](PHYSICAL_DEVICE_QA.md).
3. **API 35/36 screenshot timing:** Verify `02_keyboard_nav.png` vs `03_live_reduced_motion_large_font.png` byte sizes in each run (`sleep 4` added in RC1 script).

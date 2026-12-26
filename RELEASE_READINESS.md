# Glasora `v1.2.0-rc1-qa` — Release Readiness Report

**Date:** 2026-12-26  
**Branch:** `stabilize/v1.2.0` (**NOT merged to `main` @ `78fb725`**)  
**RC Tag / Code Commit:** `v1.2.0-rc1-qa` (`59887da5894733a32fe2d03482e741c4072680bb`)  
**Package ID:** `com.liquidglass.widgets` · **Version:** `1.2.0` (`versionCode = 3`) · **SDK:** `minSdk 34` / `targetSdk 36` · **Widgets:** **35 native providers (frozen)**

> **Overall RC Verdict:** **READY FOR PHYSICAL-DEVICE QA · NOT READY FOR PUBLIC GOOGLE PLAY PUBLICATION**  
> All automated code, lint, unit/regression test, APK verification, and API 34/35/36 emulator QA gates **PASS**. Production publication remains gated on external owner/legal/hardware prerequisites listed in Section 4.

---

## 1. Release Candidate Artifact

| Field | Value |
| :--- | :--- |
| **APK File** | `Glasora-v1.2.0-rc1-qa.apk` |
| **Direct Download** | https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.2.0-rc1-qa/Glasora-v1.2.0-rc1-qa.apk |
| **Release Page** | https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.2.0-rc1-qa |
| **Size** | `66,342,727` bytes |
| **SHA-256** | `62489a898b440dd722e9def81dc6c2d1e7df71c0330cd498dba1d6fa8a70d698` |
| **Signature** | APK Signature Scheme **v2 verified** (`Android Debug` ephemeral CI key `512feb43d6f498a7f91de9d839dd62c502ef7b55d251b109b0bbc221cf58c63d` — **QA sideload only, never for Play Store**) |
| **Production AAB** | **NOT BUILT (signing gate enforced)** — `gh secret list` reports `0` configured release secrets; debug key never substituted. |

*Sideload note: Because ephemeral CI runners generate distinct debug certificates per run, uninstall any previous QA APK signed on a different runner before installing if Android reports a signature mismatch (only affects debug QA builds, not production Play App Signing).*

---

## 2. Verified Automated Gate Results

| Gate | Status | Verified Evidence |
| :--- | :---: | :--- |
| **Tag Build CI ([`#51902435944`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51902435944))** | **PASS** | `compileDebugKotlin` & `compileDebugUnitTestKotlin`: `0` errors, **`0` warnings**. |
| **Unit & Regression Tests** | **PASS** | **`54 / 54` passed** (`0` failures, `0` errors), including `12` in `V12StabilizationTest` + `7` in `RcRegressionTest`. |
| **Android Lint (`lintDebug`)** | **PASS** | **`0` Errors, `0` Information, `198` Warnings** (down from `224` Warnings / `3` Information — see [LINT_TRIAGE.md](LINT_TRIAGE.md)). |
| **Strict APK Verification** | **PASS** | `com.liquidglass.widgets`, `versionCode=3`, `versionName=1.2.0`, `targetSdk=36`, `application-label='Glasora'`, **`35` merged widget providers**, **`ACCESS_FINE_LOCATION` absent**, OFL Manrope + Roboto Flex + licenses bundled, `zipalign -c 4: OK`, `apksigner` v2 verified. |
| **Emulator QA — API 34 ([`#51902435645`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51902435645))** | **PASS** | `aapt2`-verified `auto` package ID, **`35/35` receivers**, normal PID `3379`, live reduced-motion/1.3× PID `3379`, cold reduced PID `4711`, invalid config ID guard exercised, perm-revoked PID `4918`, 10 multi-ID broadcasts + TZ/TIME/DATE, **`0` fatals, `0` ANRs**, 5 screenshots. |
| **Emulator QA — API 35 ([`#51902435645`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51902435645))** | **PASS** | `aapt2`-verified `auto` package ID, **`35/35` receivers**, normal PID `2228`, live reduced-motion/1.3× PID `2228`, cold reduced PID `3085`, invalid config ID guard exercised, perm-revoked PID `3519`, 10 multi-ID broadcasts + TZ/TIME/DATE, **`0` fatals, `0` ANRs**, 5 screenshots *(note: `05_perms_revoked.png` was `15,879` B — likely captured during relaunch transition)*. |
| **Emulator QA — API 36 ([`#51902435645`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51902435645))** | **PASS** | `aapt2`-verified `auto` package ID, **`35/35` receivers**, normal PID `2415`, live reduced-motion/1.3× PID `2415`, cold reduced PID `3332`, invalid config ID guard exercised, perm-revoked PID `3845`, 10 multi-ID broadcasts + TZ/TIME/DATE, **`0` fatals, `0` ANRs**, 5 screenshots. |

---

## 3. RC Hardening Fixes Added Since `v1.2.0-qa1` (`f8f14a7` → `59887da`)

1. **Real Reboot & Timezone Bugs Fixed:**
   - `StepRepository.kt`: Preserves same-day pre-reboot steps (`storedToday`) when `storedBaseline == -1L` instead of resetting to `0L`.
   - `WorldClockWidget.kt`: Formats `+00:00` / `-00:00` offset IDs as plain `"UTC"` instead of `"UTC+00"`.
2. **Real Android 14–16 Package Visibility Fixed:**
   - `AndroidManifest.xml`: Added 5 minimal targeted `<queries>` intents (`CALENDAR`, `MUSIC`, `DIAL`, `STILL_IMAGE_CAMERA`, `https`) so `AgendaWidget`, `MediaPlayerWidget`, and `ShortcutsDockWidget` resolve target apps reliably (no `QUERY_ALL_PACKAGES`).
3. **Security, Validation & API Attributions:**
   - `CurrencyRepository.kt`: ISO 4217 regex validation (`^[A-Z]{3}$`) + `256 KB` HTTP response cap.
   - `WeatherRepository.kt`: `512 KB` HTTP response cap.
   - `DataState.kt` (`ExternalApiInfo`): Added required **CAMS ENSEMBLE**, **CC BY 4.0**, **Frankfurter / ECB**, and **"Rates By Exchange Rate API"** attributions.
   - `.github/workflows/android-ci.yml`: Full Lint XML triage reporter, `keytool` + `jarsigner` non-debug certificate rejection in release signing gate, and `aapt2`-based `auto` package ID passed to `scripts/emulator_smoke.sh`.
4. **29 Lint Findings & 1 Compiler Warning Resolved:** See [LINT_TRIAGE.md](LINT_TRIAGE.md).
5. **Expanded Regression Suite & QA Script:** Added `RcRegressionTest.kt` (+7 tests) and expanded `scripts/emulator_smoke.sh` (invalid config ID guard, permission-revoked relaunch, multi-ID widget + timezone/date broadcasts, ANR detection).

---

## 4. Outstanding Blockers Before Merge to `main` / Play Store Launch

| Type | Blocker | Owner Action |
| :--- | :--- | :--- |
| **Hardware QA** | Physical-device & multi-launcher verification (all 35 widgets, drag-resize, TalkBack, live BT/steps, DND, real reboot). | Run [PHYSICAL_DEVICE_QA.md](PHYSICAL_DEVICE_QA.md) on Pixel / One UI / Nova. |
| **Credentials** | No production upload keystore or GitHub Actions signing secrets configured. | Generate keystore offline, configure `RELEASE_STORE_*` secrets, tag non-`-qa` `v1.2.0` for signed `.aab` + R8 verification. |
| **Legal / Licensing** | Open-Meteo free tier is **non-commercial only**. | Decide between commercial plan (`customer-api.open-meteo.com`), alternative provider, or strictly non-commercial launch. |
| **Brand / Trademark** | Working name **"Glasora"** / **"Glasora: Glass Widgets"** pending owner approval & trademark clearance. | Run IP India/USPTO/EUIPO/WIPO + Play Store checks. |
| **Store Assets & Policy** | Placeholder support email & unhosted Privacy Policy; missing `1024×500` feature graphic & `1080×2400` real-device screenshots. | Complete [PLAY_STORE_CHECKLIST.md](PLAY_STORE_CHECKLIST.md) (incl. 12-tester × 14-day closed testing if personal account). |
| **Code Review / Merge** | `stabilize/v1.2.0` not yet merged to `main`. | Open/approve PR after physical-device QA passes. |

---

## 5. Related RC Documentation

- [LINT_TRIAGE.md](LINT_TRIAGE.md) · [REGRESSION_TEST_MATRIX.md](REGRESSION_TEST_MATRIX.md) · [PHYSICAL_DEVICE_QA.md](PHYSICAL_DEVICE_QA.md) · [SECURITY_PRIVACY_AUDIT.md](SECURITY_PRIVACY_AUDIT.md) · [PLAY_STORE_CHECKLIST.md](PLAY_STORE_CHECKLIST.md) · [CHANGELOG.md](CHANGELOG.md) · [play_store/PRIVACY_POLICY.md](play_store/PRIVACY_POLICY.md) · [play_store/PLAY_STORE_LISTING.md](play_store/PLAY_STORE_LISTING.md)

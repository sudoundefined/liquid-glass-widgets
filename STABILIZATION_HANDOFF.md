# Glasora v1.3.2 stabilization candidate — P0/P1

Base: main, GitHub commit `8c3b826cc41ffefc8b9cf540680283c96cfdae31`.
VersionName 1.3.2, versionCode 6; merged via PR #12 at `17561e0`. For the next milestone see [RELEASE_READINESS_V133.md](RELEASE_READINESS_V133.md). The package ID, minimum/target SDK,
permissions and 35 native provider declarations are unchanged.

## Source changes (v1.3.2; verified CI below)
- Optional missing weather measurements are nullable; old weather snapshots
  using fabricated defaults are discarded at read time. Cache reads are
  location-key checked; network fetches are restricted to workers or explicit
  foreground refresh. Manual city selection never saves an unresolved name.
  Current location is retained during v1–v3 backup restoration.
- Bounded UTF-8 backup input and parsing on IO, max size and nesting gates,
  collection deduplication/caps, predictable Replace semantics, no imported
  photo URI grants. Export contains no personal photo references in templates
  or type defaults. Legacy backup remains a configuration backup, not a
  portable complete per-instance productivity-data backup.
- Unique one-shot explicit pin PendingIntents, age and ownership checks,
  no guessing a duplicate target from launcher ID differences. Template pins
  carry the selected template's ID. Launcher callback compatibility is pending.
- Demand-aware worker lanes, custom-city weather across supported consumers,
  widget restoration ID remapping, atomic hydration/calculator/expense changes,
  boot-aware Pomodoro calculation.
- Full config Undo/Redo, non-persistent Studio edits, instance and type style
  application, reset style preserving content, explicit missing template
  placeholder, safer bitmap cache keys, no caching user-picked photo backdrops,
  secondary contrast target and honest estimated contrast labeling.
- CI optional stable QA keystore provisioning using QA_KEYSTORE_B64,
  QA_STORE_PASSWORD, QA_KEY_ALIAS, QA_KEY_PASSWORD and QA_CERT_SHA256.
  QA tags require the configured key and matching certificate. Existing
  releases are never overwritten. Production signing can use
  RELEASE_KEYSTORE_B64 and the existing password/alias secrets. Native ELF and
  16 KB ZIP alignment checks added; release AAB ELF verification added.

## Verified CI & Emulator Checks (`c70685e`)
- All modified tracked files matched pinned base `8c3b826` prior to patch application.
- **CI Build (`#51942104596`):** **PASS** (`BUILD SUCCESSFUL in 1m 59s`, zero Kotlin compiler warnings).
  - Unit tests: **`80/80` PASS** (`0` failures, `0` errors — including all `7` new `v1.3.2` regression tests).
  - Lint: **`194` warnings, `0` errors, `0` info** (no regressions vs `v1.3.1`).
  - APK: `com.liquidglass.widgets`, `versionCode = 6`, `versionName = "1.3.2"`, `compileSdk = 36`, `targetSdk = 36`, **`35` merged widget providers**, `ACCESS_FINE_LOCATION` absent, `67,032,812` bytes, SHA-256 `ecf872fb3ec44f51fb74ea48fa945d3ef80010e138674f54702c118a37f4eb78`.
  - **16 KB alignment & ELF check:** **`zipalign -c -P 16 4 and native ELF: OK`**.
  - Signature: `apksigner` v2 verified (ephemeral `CN=Android Debug` cert `43df7f56e0f62e15249c306f91069cde29765c412b41c8f465ce84267262e89d`).
- **API 34/35/36 Emulator QA Matrix (`#51942481035`):** **ALL PASS**
  - API 34: `35/35` receivers, invalid-ID guard closed, `adb install -r` reinstall PASS, `0` fatals, `0` ANRs, `5/5` non-blank screenshots.
  - API 35: `35/35` receivers, invalid-ID guard closed, `adb install -r` reinstall PASS, `0` fatals, `0` ANRs, `5/5` non-blank screenshots.
  - API 36: `35/35` receivers, invalid-ID guard closed, `adb install -r` reinstall PASS, `0` fatals, `0` ANRs, `5/5` non-blank screenshots.

## Remaining Before Tagging `v1.3.2-qa1` & Google Play Production Release
1. **QA signing secrets (`v1.3.2-qa1` tag blocked):** `gh secret list` reports **`0` secrets configured**. Configure `QA_KEYSTORE_B64`, `QA_STORE_PASSWORD`, `QA_KEY_ALIAS`, `QA_KEY_PASSWORD`, and `QA_CERT_SHA256` before tagging `v1.3.2-qa1` so CI can publish `Glasora-v1.3.2-qa1.apk` with a stable upgrade certificate. *(Existing ephemeral-signature APKs cannot upgrade seamlessly across differing debug certs without a migration plan.)*
2. **Production upload signing & `.aab`:** Configure `RELEASE_KEYSTORE_B64` (or `RELEASE_STORE_FILE`), `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD`, then verify `bundleRelease` and its 16 KB ELF gate on a non-`-qa` release tag.
3. **Physical-device & launcher QA:** Run real-device API 34–36 tests covering concurrent pinning callbacks, drag-resize across Pixel/One UI/Nova, custom templates, offline weather, 16 KB page-size runtime hardware/emulator, TalkBack traversal, real Bluetooth/step sensors, and reboot persistence.
4. **External / Play prerequisites:** Open-Meteo commercial licensing before monetization, *Glasora* trademark check, Play Billing SKUs, hosted HTTPS Privacy Policy URL + support email, store graphics, and 12-tester × 14-day closed testing.
5. **Follow-up engineering items:** Portable cross-device per-instance backup/ID mapping, broader import model validation, actual pixel contrast & rendering benchmarks, and optional lint cleanup (`194` warnings).

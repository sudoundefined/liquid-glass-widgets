# Glasora `v1.3.2` — Security & Privacy Audit

> **Current status:** v1.4.2 (code 10) is a source-only quality candidate based on main after the merged v1.4.1 branding release. v1.4.1-qa1 is the published historical QA baseline; older PR, candidate and CI statements below are historical, not v1.4.2 results. See [production readiness](PRODUCTION_READINESS_V142.md).

**Audit Date:** 2026-12-26  
**Branch / Scope:** `stabilize/v1.3.2-p0-p1` (`com.liquidglass.widgets`, `versionName = "1.3.2"`, `versionCode = 6`, `minSdk = 34`, `compileSdk = 36`, `targetSdk = 36`, `35` widget providers, **`zipalign -c -P 16 4` & native ELF verified**)  
**`v1.4.0` Status Note:** Merged permissions remained unchanged (`12` runtime/install + `1` internal, zero `ACCESS_FINE_LOCATION`, zero `QUERY_ALL_PACKAGES`) in `v1.4.0` (`main` @ `1926ade`, CI `#51965230472`); see [V140_MERGE_FINDINGS_AND_NEXT_STEPS.md](V140_MERGE_FINDINGS_AND_NEXT_STEPS.md).

---

## 1. Merged Manifest Permission Audit

Verified from `aapt2 dump permissions` on CI-built `app-debug.apk`:

| Permission | Source | Risk | Purpose & Mitigation |
| :--- | :--- | :---: | :--- |
| `INTERNET` | App manifest | Low | HTTPS-only calls to Open-Meteo, Frankfurter v2 (`api.frankfurter.dev`), and `open.er-api.com`. `usesCleartextTraffic="false"` + `network_security_config.xml`. |
| `ACCESS_NETWORK_STATE` | App manifest | Low | WorkManager `NetworkType.CONNECTED` constraints + `NetworkSpeedWidget` active transport check. |
| `ACCESS_COARSE_LOCATION` | App manifest | Medium | **Optional** weather auto-location only; manual city search works with zero permission. **`ACCESS_FINE_LOCATION` and background location removed and blocked by CI.** |
| `BLUETOOTH_CONNECT` | App manifest | Medium | **Optional** paired accessory battery name/level in `BatteryRingsWidget`. Checked with `ContextCompat.checkSelfPermission` before reading device alias/name. |
| `ACTIVITY_RECOGNITION` | App manifest | Medium | **Optional** on-device `Sensor.TYPE_STEP_COUNTER` in `StepCounterWidget`. Health Connect `READ_STEPS` removed. |
| `ACCESS_NOTIFICATION_POLICY` | App manifest | Low | **Optional** DND toggle in `QuickTogglesWidget`. API 35+ safe `ToggleResult`, catches `SecurityException`, no notification content access. |
| `WRITE_SETTINGS` | App manifest | Medium | **Optional** auto-rotate toggle in `QuickTogglesWidget`. Checks `Settings.System.canWrite()`. |
| `PACKAGE_USAGE_STATS` | App manifest | Medium | **Optional** Screen Time / Data Usage read strictly on-device. |
| `RECEIVE_BOOT_COMPLETED` | App manifest | Low | Reschedules WorkManager syncs and preserves step baseline + `carryOverSteps` in `BootAndSystemReceiver`. |
| `SET_WALLPAPER` | App manifest | Low | User-initiated procedural wallpaper apply from Wallpapers / Collections. |
| `WAKE_LOCK` | **Merged (WorkManager)** | Low | Added automatically by `androidx.work:work-runtime-ktx`. No custom wake locks held by Glasora. |
| `FOREGROUND_SERVICE` | **Merged (WorkManager)** | Low | Added automatically by `androidx.work:work-runtime-ktx`. No custom foreground service declared by Glasora. |
| `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | **Merged (AndroidX)** | Low | App-scoped signature permission protecting non-exported dynamic receivers. |

**Confirmed ABSENT:** `ACCESS_FINE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`, `READ_STEPS` (Health Connect), `QUERY_ALL_PACKAGES`, `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `MANAGE_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `RECEIVE_SMS`, `READ_SMS`, `BIND_ACCESSIBILITY_SERVICE`, `BIND_NOTIFICATION_LISTENER_SERVICE`, `AD_ID`.

---

## 2. Component Export & Intent Security

| Component | `android:exported` | Protection / Hardening |
| :--- | :---: | :--- |
| `MainActivity` | `true` | Launcher entry point (`MAIN`/`LAUNCHER`). |
| `WidgetConfigActivity` | `true` | Required for `APPWIDGET_CONFIGURE`. **Validates `WidgetOwnershipValidator.isOwnedWidget()` immediately**; finishes `RESULT_CANCELED` on invalid/foreign IDs. |
| `StandByActivity` | `false` | Internal bedside clock only. |
| `StandByTileService` | `true` | Protected by `android.permission.BIND_QUICK_SETTINGS_TILE`. |
| `BootAndSystemReceiver` | `true` | System broadcast actions only; uses `goAsync()` + `try/finally` `pending.finish()`. |
| `WidgetPinReceiver` | **`false`** | Internal pin-success callback `PendingIntent` only; copies duplicated config only for confirmed unique newly installed owned IDs. |
| `WidgetActionReceiver` | **`false`** | Internal widget action receiver; validates `appWidgetId` ownership and delegates HTTP fetches to WorkManager. |
| 35 × `AppWidgetProvider` | `true` | Required by Android launcher protocol for `APPWIDGET_UPDATE`. |

---

## 3. Data Validation, Injection & DoS Hardening

- **Backup Import (`BackupValidator` v3):** Rejects > `256 KB`, caps presets at `100`, validates schema version `1..3`, covers custom collections, Builder V2 templates, custom mesh specs, active mesh ID, and widget-type defaults; sanitizes control characters, enforces unique IDs, restricts currency codes/date formats/accents to allowlists, forces `proPreview = false`, and applies restores in a **single atomic DataStore transaction**.
- **Preset & Collection Import (`PresetValidator`, `GlasoraCollections`):** Rejects blank/malformed payloads and caps length (`8 KB` for presets); sanitizes unknown accents to `Dynamic`.
- **Safe Image Decoding (`SafeImageDecoder.kt`):** Enforces `content://`-only URI scheme, `inJustDecodeBounds` pre-decode, dynamic power-of-2 `inSampleSize`, `1024px` max dimension cap, safe exception handling, and intermediate bitmap recycling.
- **HTTP Hardening (`WeatherRepository` & `CurrencyRepository`):**
  - HTTPS enforced (`usesCleartextTraffic="false"` + `network_security_config.xml`).
  - Explicit `8s` connect/read timeouts and `conn.disconnect()` in `finally`.
  - Dynamic identifying `User-Agent: Glasora/${BuildConfig.VERSION_NAME} (+https://github.com/sudoundefined/liquid-glass-widgets)`.
  - ISO 4217 regex (`^[A-Z]{3}$`) validates currency codes before URL interpolation; bounded response readers cap payloads (`256 KB` currency / `512 KB` weather).
- **Zero WebViews:** Confirmed zero `android.webkit.WebView` imports or layouts in `LiquidGlassWidgets/`.
- **Zero hardcoded secrets or API keys:** All external data endpoints are keyless public APIs. No analytics, crash reporting, or ad SDKs exist.
- **No fabricated data:** Explicit `DataState` (`FRESH`, `STALE`, `UNAVAILABLE`, `ERROR`, `PERMISSION_REQUIRED`) replaces synthetic defaults.

---

## 4. Signing & Supply-Chain Controls

- **Release signing gate (`app/build.gradle.kts` + `android-ci.yml`):** Release `.aab` tasks fail immediately if `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, or `RELEASE_KEY_PASSWORD` are missing or if `keytool` / `jarsigner` detects `CN=Android Debug`. Optional `QA_STORE_*` secrets apply strictly to `debug`/QA builds.
- **Current secret status:** `gh secret list` reports **`0` configured secrets** — production `.aab` skipped; ephemeral debug keystore is used strictly for sideload QA APKs.
- **Bundled fonts:** `manrope_variable.ttf` and `roboto_flex_variable.ttf` committed in-repo with SIL OFL 1.1 license texts (`assets/licenses/`), verified on every CI run.
- **Diagnostics report (`SettingsScreen.kt`):** Redacted local report omits GPS coordinates, user notes/tasks, URIs, and tokens; never leaves the device unless user explicitly copies/shares.

---

## 5. Third-Party API Terms & Privacy Risk Summary

| Provider | Data Sent | Commercial Terms | Risk / Action |
| :--- | :--- | :--- | :--- |
| **Open-Meteo** (`api.`, `air-quality-api.`, `geocoding-api.`) | Coarse lat/lon or city query + IP + `User-Agent` | **Free tier is non-commercial only** (`<10k` req/day); **CC BY 4.0** + **CAMS ENSEMBLE** attribution required. | **HIGH (Blocker for commercial launch / monetization).** Must purchase commercial plan (`customer-api.open-meteo.com`) or switch provider before enabling paid features or commercial Play release. |
| **Frankfurter v2** (`api.frankfurter.dev/v1/latest`) | 3-letter ISO currency codes + IP + `User-Agent` | MIT source; hosted API **free for commercial use**; no IP/URL logging (Cloudflare aggregate only). Cite ECB where applicable. | Low — migrated to canonical `.dev` endpoint in `v1.3.0`. |
| **ExchangeRate-API** (`open.er-api.com`) | Base 3-letter ISO code + IP + `User-Agent` | **Free for personal or commercial use**; **no redistribution**; **attribution required** (*"Rates By Exchange Rate API"*). | Low — attribution included in `ExternalApiInfo`, `PRIVACY_POLICY.md`, and `PLAY_STORE_LISTING.md`. |

---

## 6. Residual Security Items (External)

1. **Upload Keystore Creation:** Owner must generate and store production upload keystore offline + configure GitHub Actions secrets (`RELEASE_STORE_*`, and optionally `QA_STORE_*`).
2. **Hosted Privacy Policy URL & Contact Email:** Replace placeholder email in `play_store/PRIVACY_POLICY.md` and host over HTTPS.
3. **Optional `android:allowBackup="true"` Review:** Currently scoped via `backup_rules.xml` and `data_extraction_rules.xml` — verify rules exclude ephemeral caches if desired before Play launch.
4. **R8 / ProGuard Release Shrinking Verification:** `bundleRelease` shrinking/obfuscation will run for the first time once upload signing secrets are configured.

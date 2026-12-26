# Glasora `v1.3` — Security & Privacy Review

**Review Date:** 2026-12-26  
**Target Build:** `v1.3.0-qa1` (`9675326`, `com.liquidglass.widgets`, `targetSdk = 36`, `35` widget providers)

---

## 1. Permission & Dependency Delta vs `v1.2`

- **New permissions added:** **NONE (`0`)**. `ACCESS_FINE_LOCATION` remains absent (CI-enforced). No background wallpaper-read permission (`READ_EXTERNAL_STORAGE` / `READ_MEDIA_IMAGES`) was added for Smart Contrast or Wallpaper Studio — both operate strictly on local presets or zero-permission Android **Photo Picker** URIs.
- **New SDKs / analytics / ads / WebViews / billing:** **NONE (`0`)**.
- **New exported components:** **NONE (`0`)**. All new screens (`MyWidgetsScreen`, `CollectionsScreen`, `WallpaperStudioScreen`) are internal Compose routes hosted inside `MainActivity`.

---

## 2. Input Validation & Safe Schema Controls Added in `v1.3`

| Surface | Control | Verified Test |
| :--- | :--- | :--- |
| **Custom Builder 2.0 (`CustomBuilderValidator`)** | Declarative block allowlist (`9` types), max `6` blocks, max `24` templates, max `80` chars/text, strips ISO control chars, clamps padding (`8–28dp`), spacing (`2–16dp`), text size (`10–38sp`), progress (`0–100%`). **Zero scripts, zero arbitrary intents, zero network calls.** Photo URIs strictly restricted to **`content://`** (rejects `https://`, `file://`, `intent://`). | `V13FeaturesTest.customBuilderSchemaMigratesLegacyAndBlocksUnsafePhotoUris` |
| **Glasora Collections (`CollectionValidator`)** | Schema version `1`, `16 KB` JSON cap, max `30` custom collections, max `12` widget slots, strips control chars, filters widget IDs against `WidgetRegistry.resolveByIdOrAlias()`, clamps optical parameters. | `V13FeaturesTest.builtInCollectionsAreValidAndRoundTripViaJson` |
| **Mesh Wallpaper Studio (`MeshWallpaperSpec.sanitized()`)** | Max `6` nodes, clamps coordinates (`0.05..0.95`), radius (`0.25..1.0`), intensity (`0.15..1.0`), softness (`0.25..1.0`), forces opaque alpha channel (`0xFF000000L`), SAF-only PNG export (zero storage perm). | `V13FeaturesTest.meshWallpaperSpecSanitizesBoundsAndDetectsLightMode` |
| **Frankfurter Endpoint Update** | Migrated primary exchange-rate host from legacy `api.frankfurter.app` → canonical commercial-friendly **`api.frankfurter.dev/v1/latest`** over HTTPS with ISO 4217 regex validation + `256 KB` cap + `User-Agent: Glasora/1.3.0`. | Code audit |
| **Diagnostics Privacy** | Zero PII, GPS coordinates, custom template photos, or tokens included in local redacted report. | Code audit |
| **Signing Gate** | Strict release signing gate remains active (`keytool` + `jarsigner` non-debug check); `0` signing secrets configured → QA debug APK only. | CI verified |

---

## 3. Open External Security / Compliance Items (Unchanged)

1. Production upload keystore creation & offline storage (owner action).
2. Open-Meteo commercial license decision before commercial monetization / Play launch (`customer-api.open-meteo.com`).
3. Final trademark & brand approval (*Glasora*), hosted HTTPS Privacy Policy URL, real-device QA (`PHYSICAL_DEVICE_QA.md`).

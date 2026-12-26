# Glasora v1.4.0 — Architecture & Performance Handoff

**Status:** **Merged via PR #15 as `1926ade64fb2212df62d7735e80ed4e85c8fd13e`** (post-merge CI [`#51965230472`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51965230472) PASS; see [V140_MERGE_FINDINGS_AND_NEXT_STEPS.md](V140_MERGE_FINDINGS_AND_NEXT_STEPS.md)).  
**Version:** v1.4.0, versionCode 8. **Base source:** main
`91918590f63d8f4f2c086ead6b2c0b03775316e0` (v1.3.3; PR #14).
Package ID, all 35 providers, minSdk 34 / targetSdk 36, Prismatic UI Kit,
native Kotlin/RemoteViews and existing DataStore schema are preserved.

## Previously verified evidence (not this candidate)

- [Main CI #51951608981](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51951608981):
  86 Android tests, 7 Python tests, 194 lint warnings, 0 errors; 35 provider
  registrations, static ZIP and ELF 16 KB verification passed. Debug APK used
  an ephemeral signer. Full emulator job skipped on this main commit.
- [PR #13 matrix #51946215659](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51946215659):
  API 34/35/36 real widget host, 35 render and 35 resize updates per API,
  one duplicate; 4096-byte runtime pages; historical upgrade NOT_RUN.

## Candidate implementation

| Area | Code and scope |
|---|---|
| Portable profiles | `PortableWidgetProfile.kt`, `GlassPreferencesRepository.kt`, `MyWidgetsScreen.kt`: separate strict versioned JSON format, same canonical provider type, actual owned widget selected in UI, atomic target-only write. Appearance and text scale default. Optional label, tasks, notes, Stack slides; no live state, IDs, photos, external backdrops, coordinates or custom template/mesh references serialized. Confirmation before restore, no new permissions. Existing global backup v1–v3 unchanged. |
| Render cache | `GlassBitmapCache.kt`: exact structured key including config, palette, density scale and shape; striped locks coalesce same-key render; generation guards trim during render. Never cache URI-backed renders; no recycling borrowed launcher bitmaps. |
| Blur | `LiquidGlassRenderer.kt`, `FastStackBlur.kt`: direct source rectangle to small blur buffer, release owned allocations in finally; packed RGB horizontal pass uses one rather than three arrays (460,800 bytes fewer intermediate arrays at 240×240); high radii avoid large division lookup allocations. Numerically equivalent blur kernel intended; verify with tests. |
| Memory | `BitmapCacheTrimPolicy.kt`, `LiquidGlassApp.kt`, `ProceduralWallpaperGenerator.kt`, `GlassComponents.kt`: handle running-low/critical and background memory levels; clear UI preview cache. This is reference trimming, not forced recycling or a guarantee of total process memory. |
| State | `GlassPreferencesRepository.kt`: deduplicate raw relevant preference fields before JSON decoding, one snapshot for initial render style and mesh. My Widgets avoids type default reads for unplaced types. |
| Renderer fidelity | `BaseGlassWidgetProvider.kt`, `FlipDateClockWidget.kt`: reuse resolved palette where available; custom mesh passed into flip tile render. Finite geometry safeguards. |

Profile files are user-controlled plaintext JSON. Explicit optional personal
content may contain sensitive text; do not share such exports publicly.
Appearance import replaces the background's styling, using a built-in fallback
for external source backgrounds. Existing photo-frame content, location,
countdowns, timer state, other widgets, and global settings are preserved.
Custom meshes/templates, multi-instance batches, all remaining widget-specific
content and automatic launcher recreation are deliberately not included.
The picker target survives configuration changes; a parsed confirmation draft
may be lost on process death, requiring re-selection rather than silent import.

## Verified CI & Emulator QA (`7342e23`)

Eight tests in `V140RegressionTest.kt` (`6` from the patch + `2` added for deleted/unowned target rejection, state preservation, invalid crop, `NaN`, duplicate/unknown stack slides, and multibyte UTF-8 > `256 KB`).

- **Full Matrix CI [`#51962158621`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962158621)** (`workflow_dispatch`, `run_emulator=true` on `7342e232906ba71ee859b3d1d94c9b21085da360`): **PASS**
  - **PR #15 CI:** [`#51962159236`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962159236) (**PASS**) · **Push CI:** [`#51962134021`](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51962134021) (**PASS**)
  - **Android unit tests:** **`94/94` passed** (`0` failures, `0` errors)
  - **Python verification tests:** **`7/7` passed** (CI + local `0.521s`)
  - **Lint:** **`194` warnings, `0` errors, `0` info**
  - **Package / SDK / Providers:** `com.liquidglass.widgets`, `versionCode = 8`, `versionName = "1.4.0"`, `minSdk = 34`, `compileSdk = 36`, `targetSdk = 36`, **`35` merged widget providers**, `ACCESS_FINE_LOCATION` absent, fonts/OFL bundled
  - **16 KB ZIP & ELF:** **`zipalign -c -P 16 4 and native ELF: OK`**
  - **APK artifact (`Glasora-v1.4.0-qa1`, ID `17917871083`):** `67,180,264` bytes · SHA-256 `142d638a5d4d7227987d687b7356523ff8f10e8ee65dc462e823a8e6ade9c1c3` · `apksigner` v2 verified (**ephemeral `CN=Android Debug`** cert `eb720dbc97fe726a783ca40f2e1c3ed7b7b5ba1ab46e85807fe3d6cd8597d67d`)
  - **API 34 Emulator:** **PASS** — `35/35` receivers, **`BOUND_WIDGET_HOST=PASS` (`35` bindings, `35` resize updates, `1` duplicate clock)**, invalid-ID guard closed, `adb install -r` PASS, `0` fatals, `0` ANRs, `5/5` valid PNGs, runtime `PAGE_SIZE=4096`
  - **API 35 Emulator:** **PASS** — `35/35` receivers, **`BOUND_WIDGET_HOST=PASS` (`35` bindings, `35` resize updates, `1` duplicate clock)**, invalid-ID guard closed, `adb install -r` PASS, `0` fatals, `0` ANRs, `5/5` valid PNGs, runtime `PAGE_SIZE=4096`
  - **API 36 Emulator:** **PASS** — `35/35` receivers, **`BOUND_WIDGET_HOST=PASS` (`35` bindings, `35` resize updates, `1` duplicate clock)**, invalid-ID guard closed, `adb install -r` PASS, `0` fatals, `0` ANRs, `5/5` valid PNGs, runtime `PAGE_SIZE=4096`
  - **Historical upgrade:** `HISTORICAL_UPGRADE=NOT_RUN` (no stable QA signer secrets configured)
- **Not verified in this environment:** Downloaded screenshot visual inspection, rendered pixel-contrast measurement, and render latency/PSS/battery benchmarks (`*.blob.core.windows.net` artifact downloads are blocked in this VM, and no physical device is attached). **No release tag or production `.aab` published.**

## Remaining Verification & Release Gates

1. Apply on a new branch from the pinned main, review the tree and run existing
   CI. Verify all tests and existing Python checks, no lint errors, exactly 35
   providers, no changed permissions, package/version identity, 16 KB ZIP/ELF.
2. Dispatch Android CI manually with `run_emulator=true` on the pushed commit.
   Each API 34/35/36 must report 35 bound renders, 35 resizes, one duplicate,
   zero detected fatals/ANRs. Review every screenshot. Record page size.
3. Test document export/import on a disposable device: style-only with two
   same-type instances, opt-in tasks/notes/Stack content, wrong provider,
   oversized/malformed JSON, target removed while picker open, cancellation,
   rotation, process restart. Verify no changes to global settings, source
   widget, or unrelated target state; personal content must remain if unchecked.
4. Physical QA: Pixel/One UI/Nova placement, resize, duplicate/pin cancellation,
   TalkBack traversal (including the new profile controls), font scale 1.3×
   and 2×, D-Pad, 16 KB runtime, reboot/timezone and actual sensors.
5. Compare baseline and candidate on same device, same 35-widget configuration,
   dimensions, wallpaper, brightness and network conditions. Capture cold/warm
   render latency p50/p95, peak and retained PSS (`adb shell dumpsys meminfo`),
   post-trim PSS, idle refresh worker count and repeatable battery measurement.
   Verify no visual regression in direct-crop sampling. Sample actual rendered
   text/backdrop colors over bright/dark/high-frequency wallpapers with light,
   pearl, smoked and custom mesh materials; report measured ratios and
   screenshots, not palette estimates. Do not claim battery, latency or WCAG
   improvement before measurement.
6. Fix new regressions before review and rerun exact merged commit matrix.
   Do not disable signing/release checks. Stable QA signing, historical
   compatible APK upgrade and production upload signing remain owner-dependent.
   Do not publish a QA tag or release AAB without required signing gates.

## Next development

- After CI/device evidence: targeted contrast corrections and visual snapshots;
  quantify render performance before changing widget refresh intervals.
- Expand portable profiles to collection/template/mesh bundles using explicit
  dependency mapping and user-controlled target selection, not launcher IDs.
- Break oversized state/repository and Studio components into tested feature
  modules incrementally; reduce targeted lint warnings, then assess billing
  integration and Play compliance once owner prerequisites are ready.

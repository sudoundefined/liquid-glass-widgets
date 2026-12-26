# Glasora v1.4.0 — Architecture & Performance Handoff

**Candidate:** v1.4.0, versionCode 8. **Pinned source:** main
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

## Validation and CI

Six new regression tests in `V140RegressionTest.kt` (expected Android test
count 92 if no other changes). No SDK, Gradle or Kotlin compiler available in
the authoring environment; Android compilation and tests not run locally.
The patch was checked for clean application against the pinned source snapshot.
No APK/AAB or release tag has been produced.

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

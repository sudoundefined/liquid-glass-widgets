# Glasora v1.3.2 stabilization candidate — P0/P1

Base: main, GitHub commit `8c3b826cc41ffefc8b9cf540680283c96cfdae31`.
Candidate versionName 1.3.2, versionCode 6. The package ID, minimum/target SDK,
permissions and 35 native provider declarations are unchanged.

## Source changes (pending Android build/QA)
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

## Local checks
- All modified tracked files' original Git blob IDs checked against the pinned
  remote baseline (except this newly added file).
- git diff --check; CI YAML parse; Python ELF verifier tested against five
  synthetic cases (2 valid, 3 invalid).
- Seven new Android unit/regression tests added, NOT run. The local workspace
  has no Gradle/Android SDK; the GitHub connector refused branch creation (403).

## Required before release
1. Apply on the pinned base, review the diff, run testDebugUnitTest, lintDebug,
   assembleDebug in GitHub Actions or Android Studio. Fix compile/test failures.
2. Run API 34/35/36 actual-widget QA including concurrent pinning, restoration,
   drag-resize, custom templates, offline weather, font scaling and TalkBack.
3. Provision and verify the stable QA signer, then test real upgrade from an
   APK signed using the same key. Existing ephemeral-signature APKs may require
   a data-preserving migration plan; do not promise seamless upgrades.
4. Run the ELF/ZIP alignment gates on the actual APK/AAB and verify in a 16 KB
   environment. Configure production secrets and validate production bundle.
5. Obtain weather commercial usage rights before monetization, and complete
   Play prerequisites.
6. Still open: portable per-instance backup/ID mapping across devices, broader
   import model validation, comprehensive actual pixel contrast and rendering
   benchmarks, real launcher/physical-device tests and any findings from CI.
   This is a code candidate, not a verified production release.

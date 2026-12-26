# Glasora v1.3.3 — Release Readiness Sprint

**Candidate:** 1.3.3 (versionCode 7). **Pinned upstream baseline:** main at
`17561e0d861636f1b086bafea2338aa96f1d14d5` (PR #12, v1.3.2).
Baseline post-merge CI [#51943758288](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51943758288)
completed successfully. The preceding v1.3.2 CI reported 80/80 unit tests,
194 lint warnings and zero errors; API 34–36 smoke passed. These are **historical**
results, not v1.3.3 test outcomes.

## Later verification

[CI #51951608981](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51951608981): 86 Android unit tests, 7 Python tests, 194 lint warnings / 0 errors, 35 providers and static 16 KB checks passed. The manual bound-host matrix [#51946215659](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/51946215659) passed API 34/35/36 on the earlier PR #13 head, not the latest main. All three emulators used 4 KB runtime pages. Stable signing, historical cross-version upgrade, physical-device QA and production readiness remain unverified.

## Changes in this candidate

| Change | Evidence/verification target |
|---|---|
| Stable QA certificate verification on every configured signing build | `scripts/verify_qa_apk.py` requires single expected SHA-256 certificate, package and tag identity; partial signing configuration fails. Ordinary PR builds use ephemeral keys. |
| QA prerelease publish gate | `scripts/require_qa_matrix.sh` must find a successful manual workflow on the exact commit, 3 successful emulator jobs and the retained APK signed by expected stable QA key. Existing release assets never overwritten. |
| Real upgrade check (opt-in) | Manual workflow inputs `baseline_run_id` + `baseline_sha256` identify an older retained APK from the same repository. Checks SHA-256, package, strictly increasing versionCode and matching configured QA certificate before installing. Preserves a private-file sentinel across `adb install -r`. No uninstall or downgrade. |
| Real bound widget test | Test-only `WidgetHostSmokeInstrumentation` creates a reserved Android AppWidgetHost, binds all 35 real providers, observes non-null RemoteViews and error-free offscreen layout, changes size options and waits for another update; retains two simultaneous digital clocks. Deletes only its own IDs/host. No new production permissions, dependencies, or providers. |
| Stronger smoke gates | Explicit boot timeout, invalid-ID activity start result, five PNG signature/count checks, runtime page-size record, separate logs for historical upgrade and bound host. Synthetic broadcasts still only test attempted invalid-ID resilience. |
| Production bundle delivery | Verified AAB uploaded with checksum on production tag, refuses unsigned entries and checks leaf signer fingerprint against configured upload key. Production signing remains mandatory. |
| Readability | Alpha-aware foreground composition; normal secondary text threshold 4.5:1; measured accent corresponds to actual palette ink. Studio uses system-aware colors and labels representative theme estimates, not rendered-pixel verification. Two Android regression tests added. |

## Local validation

- Seven Python verification helper tests pass; shell scripts and embedded workflow shell
  blocks parse with Bash, and workflow YAML parses.
- No SDK, Gradle, Android device/emulator, Android build-tools, or full JDK
  (jarsigner) in the patch authoring workspace. Kotlin/Java compilation, Android unit
  tests, actual APK/AAB signing, 16 KB ELF alignment and emulator runs for this
  candidate remain **unverified**. Local parser tests are not APK signature tests.
- Application ID `com.liquidglass.widgets`, minSdk 34, targetSdk 36 and the original
  35 provider declarations stay unchanged. AppWidgetHost is only in androidTest.

## Run this candidate in CI

1. Apply the patch against the pinned GitHub commit on
   `stabilize/v1.3.3-release-readiness` (review new files with `git diff`).
2. Push the branch and inspect Android CI. Expect existing 80 Android unit tests
   plus two new contrast tests, zero lint errors, no new sensitive permissions,
   35 widgets, strict 16 KB static verification. **Do not report pass until CI passes.**
3. Manually dispatch `Android CI (Glasora)` with `run_emulator=true` on the candidate.
   Leave baseline inputs blank unless an older same-signer artifact exists.
   Each API job must report `BOUND_WIDGET_HOST=PASS`, 35 renders, 35 resize
   updates, one duplicate check and zero detected crash/ANR. Review widget-host
   logs and screenshots; failures block the sprint. No silent fallback to
   synthetic broadcasts. Record actual runtime page size.
4. Fix any new CI findings (the authoring environment could not run Android),
   review PR, then rerun the full matrix on the exact merged commit. No QA tag
   until stable signing is configured and that same-commit matrix is green.
5. Tag `v1.3.3-qa1` only after the above, and only if the operations owner confirms.
   The tag workflow checks certificate and finds the earlier retained matrix
   artifact. If it cannot prove readiness it fails without publishing. If a
   successful matrix used an ephemeral debug cert, rerun it with the stable key.

## Owner-controlled signing setup

First determine whether an existing QA key is available. Compare its public
certificate fingerprint with previously distributed APKs using `apksigner verify
--print-certs`. Do not rotate an existing valid key casually, and do not create
a new key expecting cross-signature Android upgrades. If the old key is lost,
export user configuration where possible and explicitly communicate that a new
stable QA baseline uses a different certificate (complete per-instance backup
is not implemented; never promise no data loss). Do not uninstall existing apps
automatically or upload private keystores to chat.

Configure repository Actions secrets via GitHub UI or local authenticated
`gh secret set` prompts:
- `QA_KEYSTORE_B64`: base64 of the owner-controlled QA keystore (local file,
  stored securely outside source control).
- `QA_STORE_PASSWORD`, `QA_KEY_ALIAS`, `QA_KEY_PASSWORD`.
- `QA_CERT_SHA256`: SHA-256 digest of the alias certificate, not the APK hash.

Example of supplying the existing file through the CLI without printing it:

    base64 -w0 /secure/path/glasora-qa.keystore | gh secret set QA_KEYSTORE_B64

On platforms without GNU base64, use the platform's equivalent. Enter the
password and alias values with secret prompts, not as command-line literals.
The QA key is separate from the production upload key. Restrict workflow
dispatch/tag permissions and signing secret access to trusted maintainers.

For production, configure `RELEASE_KEYSTORE_B64` (or a runner-local
`RELEASE_STORE_FILE`), `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`,
`RELEASE_KEY_PASSWORD` only after the Play setup is authorized. A non-QA tag
builds and verifies the release AAB and checksum; the patch does not publish
anything to Google Play. Store compliance is not implied by an AAB build.

## Real historical upgrade test

Use a previously successful same-signer build run and its APK SHA-256 from its
verification log. Set `run_emulator=true`, `baseline_run_id` to that workflow
run number/ID (use the numeric **run ID**) and `baseline_sha256` to its 64
hex-digit APK hash. The artifact must remain available. The old versionCode
must be strictly less than the new one; same-APK reinstall does not count.

The known v1.3.2 ephemeral artifact cannot upgrade to a new stable QA key unless
that original signer is recoverable. If no compatible historical APK exists,
v1.3.3 can establish the new stable QA baseline and the next increasing version
can exercise the genuine upgrade gate. Report historical upgrade as **not run**
until it succeeds. The private-file probe only demonstrates application data
directory retention; settings, user content, widget IDs and DataStore migration
need their own functional checks on physical devices.

## Remaining release blockers / next work

- Test on physical Pixel, One UI and Nova: real pin callbacks/cancellation,
  multi-instance independence/configuration, drag-resize, reboot/timezone,
  permission denial, TalkBack traversal and large text. Test a runtime with
  `adb shell getconf PAGE_SIZE` reporting `16384`; static ELF/ZIP alignment and
  normal 4 KB emulator runs are not runtime verification.
- Inspect actual screenshots for local bright/dark wallpaper contrast,
  clipping and touch targets; profile 15–20 simultaneously placed widgets for
  update latency, memory, binder and battery. Current offscreen host test is
  sequential with a single duplicate, not a benchmark nor launcher simulation.
- Portable cross-device instance backup needs an explicit restore-to-widget
  mapping UX. Do not restore launcher-local IDs blindly or imported photo URI
  grants. No backup schema change in v1.3.3.
- Open-Meteo commercial use terms/contract, live Play Billing, privacy policy
  hosting, Data Safety, support email, trademark/name, store listing and closed
  testing requirements remain external/store owner tasks. No monetization or
  fake entitlement changes are included.
- Follow with targeted lint/accessibility cleanup and architecture/performance
  sprint (v1.4), then optional personalization features.

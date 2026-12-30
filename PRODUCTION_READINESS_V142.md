# GLASCEND v1.4.2 — Production Readiness & Quality Assurance

> **Update 2026-12-30:** v1.4.2-qa1 is now published and main CI/upgrade evidence is verified. This document records original handoff status; use [QUALITY_HANDOFF_V143.md](QUALITY_HANDOFF_V143.md) for current evidence and next release inputs.

**Status:** Source candidate, not a release. Prepared 28 December 2026 against
`main` @ `a104874af88d55ae2a1bfb745f6a45e904e7d57a`. Package
`com.liquidglass.widgets`, version 1.4.2 / code 10, min SDK 34 / target SDK 36.
No APK, AAB, production or QA signing key, remote commit or tag was created in this pass.

## Verified baseline and delta

The prior main branding release v1.4.1-qa1 (code 9) came from
`5cbeaaee5041722a875d6e45da8f8fa8f3729810`. The published SHA-256 is
`33066ce1aa947f8896ee892ea490787d95855ea4e00b471a4880f100851e793c`.
Historical QA evidence: 96 Android tests, 14 Python tests, 201 lint warnings,
0 errors, all 35 bound/resize-tested providers, API 34/35/36 historical private-file
probe 8→9 and 4 KB runtime. These are **not** new v1.4.2 results.
Prior CI: [matrix](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52336819097),
[QA tag](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52338379335),
[latest main](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52339104209).
Verify the most recent repository state again before merging.

| Priority | Change | Evidence |
| --- | --- | --- |
| P0 | Separate production upload certificate from QA and debug keys, pin signer independently in Gradle and CI | Real disposable JDK PKCS12 fixtures and signed ZIP/JAR payload tests |
| P0 | Protected production-only artifact workflow, exact-commit stable QA matrix and pinned historical upgrade input, minified AAB, manifest and bundletool/ELF gates | Local YAML/Bash syntax and fixture validation, workflow not executed |
| P0 | Privacy notice and live support link, reject raw weather exception disclosure and remove mutating diagnostics report reads | Source/static tests; Android UI and actual links pending |
| P1 | Strict 16 KB page-size option; actual 4 KB cannot satisfy it | Shell syntax only; runtime pending |
| P1 | DataStore preference comparison across historical QA upgrade | Synthetic protobuf fixture tests; actual historical device data not yet tested |
| P1 | Settings accordion state semantics, primary diagnostics target 48 dp, unchanged brand identity and native widgets | Source/XML checks; TalkBack/layout validation pending |
| P1 | Cold/warm baseline checks fail on unsuccessful activity start; avoid battery-history reset | Shell syntax only; device pending |
| P2 | Correct policy/checklist and status documentation | Document review; owner/legal sign-off pending |

No dependency, provider ID, permission, backup schema, billing SKU, or package ID
change was intended. No Glance migration, WebView, Pro activation, or additional
features were added. Existing lint debt is retained pending baseline measurements,
not represented as resolved.

### Local verification

38 Python tests passed (14 existing, 24 new: 18 signing/manifest/source checks,
6 DataStore comparison checks). JDK signing was exercised against a disposable fixture,
not an Android AAB. Android brand tests use unchanged raster copies from the preceding
branding work; store icon hash matches the prior assertion. YAML parse, shell syntax,
XML parsing and git whitespace checks were run. Full Android Gradle, lint, R8,
launcher, 16 KB and production CI must be executed remotely. A verified application
of the source patch is not equivalent to a successful Android build.

## 1. Merge and run QA before production signing

1. Create a branch from the pinned base, apply the supplied patch, review the diff,
   and open a PR. Require green verify checks. Do not use the production environment
   on a feature branch or fork. If main has moved, rebase and resolve conflicts; do not
   blindly force-apply the patch.
2. Merge after review. From **Actions → Android CI → Run workflow** on the exact
   candidate main commit set `run_emulator=true`, `baseline_run_id=52338379335`,
   and `baseline_sha256=33066ce1aa947f8896ee892ea490787d95855ea4e00b471a4880f100851e793c`.
   Confirm the selected run's `liquid-glass-debug-artifacts` APK matches that hash
   before trusting the baseline; the script rejects mismatch. The stable QA key must
   match previously published QA artifacts.
3. Require debug tests/lint/build, 35 provider parity, static alignment, all API
   34/35/36 jobs, 35 rendered/resized host instances, duplicate clock, zero fatal/ANR,
   and `UPGRADE_IDENTITY_OK 9 -> 10`, `BASELINE_SHA256_OK ...` and
   `HISTORICAL_UPGRADE=PASS` in each matrix artifact. Inspect actual screenshots.
4. Tag `v1.4.2-qa1` only after the exact commit passes the QA publication gate.
   Keep QA-signed sideload APKs separate from Play artifacts.

## 2. Separate production signing (owner-only)

Set up a protected GitHub environment named `production-signing` with required
reviewers, prevent self-review if available, and restrict deployment branches/tags
to protected main/approved semver tags. Restrict tag creation and main merges.
If Play App Signing already has an upload key, use that key rather than generating
a replacement; otherwise create a separate, backed-up upload keystore offline.
Never send keystore, PIN or passwords to chat or commit them. Play app-signing
certificate and upload certificate may differ; configure the **upload** fingerprint.

Environment secrets:
- `RELEASE_KEYSTORE_B64`: base64 of the separate upload keystore
- `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`
- `RELEASE_CERT_SHA256`: independently read using keytool from the upload cert
- `QA_CERT_SHA256`: existing stable QA fingerprint (not the release pin)

Environment variables:
- `PRIVACY_POLICY_URL`: real, public, HTTPS, no credentials/query/fragment
- `SUPPORT_EMAIL`: real, monitored public support mailbox
- `BUNDLETOOL_SHA256`: independently verified official bundletool-all-1.18.2.jar digest
- `PRODUCTION_BASELINE_SHA256`: verified v1.4.1 APK SHA above for this release

Local builds use a protected local `RELEASE_STORE_FILE` and the other release
credentials plus the public configuration. Do not put secrets into Gradle source.
The workflow verifies QA and historical logs before signing, requires policy
retrievability and Glascend/support address, runs release tests/lint without the
private key, signs with temp key material, verifies every JAR-signed bundle payload,
validates manifest and native alignment, and uploads an AAB with SHA-256 only.
No automatic Play upload, no automatic production GitHub Release.
Policy text existence is not legal quality review. Bundletools are pinned by an
owner-supplied digest; do not insert a guessed hash.

## 3. Actual DataStore upgrade test (disposable emulator only)

A raw marker does not prove actual preference retention. Use a fresh emulator,
verify both APKs with `scripts/verify_qa_apk.py` (old hash, package, lower version
code, same signer), then install the v1.4.1 QA APK. Complete onboarding, select a
non-default glass material, create a synthetic note, task and saved preset.
Force-stop, capture the app-created preferences, upgrade with `adb install -r`,
launch, check all five values in the actual UI, force-stop and capture again:

```bash
# Verify ADB targets the disposable emulator first. Never run this on personal data.
umask 077
PKG=com.liquidglass.widgets
PREF=files/datastore/liquid_glass_prefs.preferences_pb
adb shell am force-stop "$PKG"
adb exec-out run-as "$PKG" cat "$PREF" > before.preferences_pb
adb install -r Glascend-v1.4.2-qa1.apk
adb shell am start -W -n "$PKG/$PKG.studio.MainActivity"
# Manually verify onboarding stays complete and the four other values are present.
adb shell am force-stop "$PKG"
adb exec-out run-as "$PKG" cat "$PREF" > after.preferences_pb
python3 scripts/verify_upgrade_preferences.py before.preferences_pb after.preferences_pb
rm -f before.preferences_pb after.preferences_pb
```

The comparer checks five nonempty selected JSON values in the existing Preferences
protobuf format and never logs values. An intentional schema normalization may fail
the strict equality test; inspect and explicitly approve the change. Android
cross-device backup/restore, multiple IDs, layouts, personal photos and production
Play-signed upgrades are separate tests. Never collect actual user preferences.

## 4. Real Android QA and measurements

Run `adb shell getconf PAGE_SIZE` on a suitable 16 KB emulator/device. For the
existing CI APK plus instrumentation artifact directories on a disposable emulator:

```bash
REQUIRE_16K_RUNTIME=1 bash scripts/run_emulator_qa.sh /path/to/candidate-artifacts /path/to/test-artifacts /tmp/glascend-16k-evidence
```

The strict option rejects 4096; a PASS must show `16384`, app launch, bound widget
host checks and no crashes. Repeat on Play-delivered splits before production;
a static AAB/ELF check is not runtime verification. Ordinary API matrix may be 4 KB.
For measured hardware baselines (force-stops app, changes foreground screen):
`bash scripts/measure_device_baseline.sh ./glascend-device-evidence`.
Track device, launcher, build, test scenario, page size, cold/warm median (5 runs),
warm/trim PSS, refresh jobs per hour, and battery delta over matched idle periods.
Compare v1.4.1 and v1.4.2 on the same device and settings; investigate regressions
over 10% startup/PSS or any excessive sync (proposed engineering thresholds).

Physical verification: Pixel Launcher, One UI and Nova (Android 14–16 where
available); 35 widgets, drag/resize, two instances, delete/re-add, reboot/timezone,
offline/denied permission (no invented readings), photo picker and SAF export/import,
BT/steps, DND, battery saver and accessibility. Check light/dark contrast, 1.3× and
2.0× text, TalkBack, keyboard/D-pad, reduced motion and About & Privacy.
Capture real screenshots, crop personal info, and record device/build details.

## 5. Store launch / owner gate

No monetization switch until a commercial weather license or permitted alternative
and real Play Billing implementation are approved (keep LocalPreviewBillingBridge).
Confirm applicable data safety and health declarations, hosted policy and support,
trademark/title clearance, Play Console account requirements, graphics, screenshot
rights and feature accuracy. Complete minified Play-distributed internal testing,
the account's applicable closed-testing requirement, then a reviewed rollout.
The production candidate workflow only prepares an artifact; human sign-off is
required for Play submission. No claim of store or legal clearance.

**Release decision:** DO NOT PUBLISH until all above applicable gates are evidenced.

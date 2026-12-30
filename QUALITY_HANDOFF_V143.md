# Glascend v1.4.3 — Widget Quality & Release Evidence

**Date:** 2026-12-30
**Base reviewed:** `main` @ `27b62a33589fb2cd2ab1a52080cd40c641e57243`
**Candidate:** versionName 1.4.3 / versionCode 11, package `com.liquidglass.widgets`, API 34–36, frozen catalog of 35 native RemoteViews widgets.
**Status:** apply-ready source candidate; no remote commit, Android build, v1.4.3 APK/tag or production AAB created during this pass.

## Verified state of main

| Gate | Verified result |
| --- | --- |
| Release | [v1.4.2-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.2-qa1) published; [direct APK](https://github.com/sudoundefined/liquid-glass-widgets/releases/download/v1.4.2-qa1/Glascend-v1.4.2-qa1.apk), 67,693,272 bytes |
| APK identity | SHA-256 `06b9a3e6025a5f76afeed821a8277776389d768bc36019e7cc7fb7ce25bb8c05` (tag and matrix build log matched); stable QA certificate verified |
| Build | [#52737577687](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52737577687), 96 Android tests / 0 failures or errors; 38 Python tests on matrix; 201 lint warnings / 0 errors; 35 providers, ZIP/ELF 16 KB static checks pass |
| Emulator | [#52736113567](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52736113567) exact SHA, API 34/35/36 all pass; 35 actual widget binds and resizes and one duplicate clock per API |
| Historical upgrade | Code 9 → 10, same stable signer, previous digest `33066ce1aa947f8896ee892ea490787d95855ea4e00b471a4880f100851e793c`; private-file probe retained; not proof of all preference or launcher state retention |
| Runtime | 4096-byte pages reported across matrix; static 16 KB compatibility is NOT 16 KB runtime validation |
| Production | [#52737577723](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52737577723) skipped; production signing configuration/execution not verified |

## Changes and acceptance gates

| Priority | Files | Change | Verification |
| --- | --- | --- | --- |
| P0 | `scripts/require_qa_matrix.sh`, `scripts/verify_qa_evidence.py`, `scripts/run_emulator_qa.sh`, `.github/workflows/android-ci.yml` | Require exact commit, API, candidate digest and completion marker for every matrix artifact; publish bytes of the tested stable QA APK instead of the tag rebuild (independently verify both). Production continues to require pinned historical proof. | 14 evidence tests + 4 mocked shell gate tests; new GitHub workflow execution pending |
| P1 | `app/src/main/res/layout/widget_*.xml`, `values/widget_labels.xml` | Move 57 literal XML text/description attributes into string resources; 92 new resources, 26 layouts modified out of 43 checked. Add action descriptions to media controls, calculator operators, hydration, stack and conversion. No resource IDs, hierarchy, dimensions or style attribute changes. | 4 source guard tests pass; Android resource compilation, TalkBack and launcher checks pending |
| P1 | `widgets/{system,weather,health,media,smart}/` | Selected dynamic descriptions for battery/device percentage, storage, RAM, network, rain, UV/AQI, breathing, water habit and smart stack; media claims simplified; AQI no longer initially suggests Good, unavailable UV/AQI stale values masked. | XML/source checks; real rendering/a11y not yet tested |
| P1 | Roadmap, changelog, README, project/product summary, regression/lint/device/Play checklist | Correct active version and distinguish historical evidence from next candidate | Document review |

No permissions, libraries, manifest receivers, package, backup schema, billing IDs, brand assets, fonts, or renderer architecture changed. All 35 catalog declarations and existing signatures are preserved at source level. Default English only: resource extraction is not a full translation or a claim that all runtime strings are localized. Remaining 65 SmallSp warnings, contrast and clipping require actual launcher evaluation. We deliberately avoided deleting legacy drawable aliases or enlarging type globally before visual testing.

## Local test evidence

- 38 inherited Python tests and 22 new tests: 60 total, including real temporary JDK signing fixtures, mocked GitHub/Android tooling, exact hashes, contradictory/missing evidence, resource references, control descriptions and bitmap accessibility flags.
- 43 layout trees parsed; independently compared against main. All attributes except text, contentDescription and importantForAccessibility unchanged. 26 layout files modified, 57 literal attributes extracted.
- All fetched baseline files were matched to their Git blob SHA. Both workflow YAML files parsed, every available Bash script passed syntax checks.
- This is a partial source checkout (verified fetched blobs), not a complete Android checkout. Android SDK, Gradle and ADB are unavailable here. No fresh lint count, Android compilation, Android unit tests or device tests claimed. Actual TalkBack node behavior, real launcher contrast and rendering remain unverified.

## Apply and verify

Use a branch, not a direct main push. If main has moved, review the differences and rebase rather than applying blindly.

```bash
git fetch origin main
git switch -c stabilize/v1.4.3-quality origin/main
git rev-parse HEAD
# Expected baseline: 27b62a33589fb2cd2ab1a52080cd40c641e57243
git apply --check /path/to/Glascend-v1.4.3-quality.patch
git apply /path/to/Glascend-v1.4.3-quality.patch
git diff --check
python3 -m unittest discover -s scripts/tests -v
# With the project's Android SDK and Gradle workflow:
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
git add -A
git commit -m "Improve widget accessibility and pin QA publication evidence"
git push -u origin stabilize/v1.4.3-quality
```

Open a PR into main. Review screenshots, source and lint delta. After merge, run workflow on exact main commit using the latest released historical APK (do not reuse the old 9→10 evidence). If historical run artifacts expired, obtain a verified stable QA artifact from the established release and update the approved baseline retrieval procedure; never bypass the digest.

```bash
gh workflow run android-ci.yml --ref main \
  -f run_emulator=true \
  -f baseline_run_id=52737577687 \
  -f baseline_sha256=06b9a3e6025a5f76afeed821a8277776389d768bc36019e7cc7fb7ce25bb8c05
```

Acceptance: 60 Python tests, Android unit tests, lint 0 errors and actual delta reviewed, 35 verified providers, stable QA certificate, static alignment, real host binding and resize counts exactly 35 each, duplicate exactly 1, code 10 → 11 upgrade probe, all three API identities and logs, no crash/ANR. Do not tag before successful matrix for the final commit. The publishing job must use the matrix APK bytes, not a second rebuild; failure or artifact deletion blocks publishing. The old v1.4.2 tag is unchanged.

## Remaining release sequence

1. **P0** Merge after CI and exact artifact evidence. Then verify actual DataStore preferences before/after upgrade using synthetic onboarding/material/note/task/preset on disposable emulator; record UI values and comparer result. QA signer is proven; never regenerate it.
2. **P1** Physical Pixel, One UI, Nova on Android 14–16: pin/resize/edit multiple instances, TalkBack focus/order and spoken values, 1.3x/2.0x text, keyboard, RTL, permission denial, SAF, Bluetooth/steps, DND, reboot/timezones, real 16 KB runtime. Use `bash scripts/measure_device_baseline.sh` on consenting test hardware; collect repeated startup and PSS/drain measurements plus real contrast samples. A 4096-byte runtime cannot certify 16 KB.
3. **P0 store gate** Set up separate protected upload signing environment and owner-supplied production credentials; set `PRODUCTION_BASELINE_SHA256` to the v1.4.2 digest only after it is independently verified for the new release. Validate genuine HTTPS privacy URL/support, API commercial license, branding clearance, store assets and required testing. No secrets in PR/chat.
4. **P2** Review SmallSp/contrast case by case, localization of runtime strings, unused resources, nested weights. After stable release, extend portable profile bundles and studio layout experience. Keep Pro preview disabled until approved billing integration and store policy checks.

## Attribution and access

GitHub main, release and CI logs were read-only verified. The remote feature branch creation returned HTTP 403; direct network clone failed TLS validation and was not bypassed. Apply-ready patch is delivered instead of modifying upstream.

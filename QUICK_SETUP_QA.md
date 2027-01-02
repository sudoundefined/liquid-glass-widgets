# Glascend code 20 verification

The published baseline is [1.4.4-hotfix.3-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.4-hotfix.3-qa1), version code 19. The new code 20 source requires independent checks. Preserve com.liquidglass.widgets and the stable QA signer. Never supply production keys to debug builds.

## Build and verify

Use JDK 17, Android SDK 36 and Gradle 8.8. Check the Python tests, Android tests, lint and debug artifacts.

```bash
python3 -m unittest discover -s scripts/tests -v
gradle --no-daemon testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
```

## Run three Android CI dispatches

Once the reviewed workflow is on main, keep main at one commit for all three dispatches. Confirm the run SHA in Actions. Use disposable English-language emulators. The following commands use GitHub CLI from an authenticated checkout. Each dispatch creates jobs for API 34, 35 and 36.

```bash
gh workflow run android-ci.yml --ref main -f run_emulator=true
gh workflow run android-ci.yml --ref main -f run_emulator=true -f permission_journey=true
gh workflow run android-ci.yml --ref main -f run_emulator=true -f baseline_run_id=53110375609 -f baseline_sha256=a51da087124d8de4e6f18673178bc8cd6d30680a1d27ecc8c82e28f6691633ad
```

| Run | Required evidence |
| --- | --- |
| Fresh | Complete setup without grants, retain Smoked and completion after relaunch, inspect Home, Library and Permissions at 1× and 2×. Check three cold starts and both widget reports. |
| Permissions | API 34 denies approximate location. Off should display inline without covering Back or Continue. APIs 35 and 36 grant foreground access, return from app settings and revoke before cold launch. Check LOCATION_DIALOG on all three, LOCATION_REVOKE on 35 and 36. |
| Upgrade | Confirm version 19 → 20, the exact historical APK digest, expected certificate and retained private-data probe. Do not use a same-version reinstall or reset app data. |

All three runs must use byte-identical candidate APKs. The tag and production workflows reject missing journeys, mixed API evidence, different APK digests and differing baselines between APIs. Production additionally pins the historical digest via PRODUCTION_BASELINE_SHA256. Confirm the historical run still retains its liquid-glass-debug-artifacts archive. If expired, select a retained run of the identical signed baseline. Never substitute an unverified digest.

## Separate 16 KB verification

[Both API 35 attempts on code 19](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/53108989102) reached 16384-byte pages but failed startup checks. Check the foreground activity, PID, screenshot and logcat if the new readiness wait times out. Preserve a failure for a missing or crashing app.

```bash
gh workflow run android-ci.yml --ref main -f run_emulator=true -f runtime_16k=true
```

The 16 KB input selects google_apis_ps16k and requires getconf PAGE_SIZE to return 16384. If unavailable, keep that check open. Standard 4096-byte jobs still validate the ordinary matrix. The release script enforces three journeys and does not require a 16 KB job. Review this extra runtime result before production.

## Read performance and accessibility findings

- Review large-type.log, large_home.png, large_library.png and large_permissions.png. The debug cold-start median is Android am start -W TotalTime across three force-stopped Home starts after setup. Compare matched hardware and images only.
- Review metrics.log and metrics-large.log. Host time includes service delivery, idle waits, 150 ms polling and layout. The median and p95 summarize 35 different providers. Inspect the named ellipsized or height-constrained labels. Some are intentional, so the counts are diagnostic. A missing provider, phase or wrong actual font scale fails the run.
- Inspect all three emulator screenshot sets. Confirm readable labels, no dock overlap and a single completion action. Keep both large text and accessibility service testing in scope.

## P2 acceptance tests

1. At 1×, 1.3× and 2×, check the full Home feature title, sizes and Explore button. Rotate Bedside and reach every action in portrait and landscape, including on a narrow screen.
2. Resize Calculator, World Clock and compact Quick Toggles. Test all 20 keys and six toggles. Check all four city/time pairs. Compare the forecast row and hour counts between same-sized samples and placed widgets. Check the headings and rain row after growing and shrinking. Inspect both text metrics and images.
3. From My Widgets, transfer two different clocks of the same type plus a Custom Card and a custom gradient. Inspect the JSON for private data. Apply to distinct matching instances on a second device. Confirm an untouched control instance, retained local content and unchanged existing library entries. Check again after relaunch.
4. Verify the default file omits card text. Opt in on export, decline on import, then repeat with import consent. Check the text preview and imported tap action. Reject photo layouts when card sharing is enabled. Test picker cancellation, a missing target, repeated mapping, a full library with a new design, damaged JSON and a file over 256 KB. Confirm no partial writes on failure.
5. Review the hosted privacy page and contact against the current app, listing and Data Safety form. The production check is a basic content check. Review accessibility, accuracy and legal requirements separately.

## Physical devices and visual parity

Connect one authorized test device or set ANDROID_SERIAL. The first command collects only redacted system indicators. It never changes permissions or settings. Repeat before and after a manual change. The optional second command explicitly requires 16 KB. The third changes the foreground and force-stops the app on a designated performance device.

```bash
python3 scripts/device_review.py --expected-code 20
python3 scripts/device_review.py --expected-code 20 --require-16k
bash scripts/measure_device_baseline.sh
```

1. On hardware with a counter, test both combinations of accepting location and denying activity, then the reverse. Confirm single-permission recovery, Settings return and optional skip. Walk with the device and check step updates. Check Bluetooth with a real connected accessory.
2. With TalkBack and D-pad, visit every setup action and tab in order, including Back, Continue and Settings. Verify spoken names, current status, focus after denial and no clipped controls at 1×, 1.3× and 2×. A listed service alone does not verify traversal.
3. Compare the same widget at the same size and material in Library, Add to Home, the phone gallery and the launcher. Use Pixel, One UI and Nova. Check two clocks side by side, resize, change a single instance and verify independence. Exercise alarm, battery and Smart Stack text on light and dark wallpaper. Compare geometry and hierarchy separately from sample values.
4. For all 35 side-by-side initial and resized pairs, use GALLERY_PAIRS=1 with scripts/widget_host_smoke.sh on an isolated local test emulator only. Keep the resulting 70 comparisons private. Do not upload live personal data.
5. Connect and disconnect power and check the status against Android. Include a plugged-in device with charging paused. Verify reboot, time zone and storage picker behavior. Record launcher version, device, app build, result and redacted observations.

Only create a new QA tag after reviewing the exact build's evidence. A QA APK does not replace protected production signing or a Play installation test.

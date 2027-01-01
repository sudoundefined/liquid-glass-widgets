# Glascend · Code 18 verification

The published baseline is [1.4.4-hotfix.1-qa1](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.4-hotfix.1-qa1), version code 17. Candidate 18 requires its own build and evidence. Keep the stable QA signer, package ID, preference keys and 35 native providers.

## Build

Run Python checks, then Android unit tests, lint and both debug APK builds with JDK 17, Gradle 8.8 and SDK 36.

```bash
python3 -m unittest discover -s scripts/tests -v
gradle --no-daemon testDebugUnitTest lintDebug assembleDebug assembleDebugAndroidTest
```

## Manual Android CI dispatches

Use the same final source commit for each dispatch. Set run_emulator to true. The permission journey runs only when explicitly selected. Use disposable English-language Google APIs images with no personal accounts.

| Run | permission_journey | baseline_run_id | baseline_sha256 |
| --- | --- | --- | --- |
| Fresh optional skip | false | empty | empty |
| Android location dialog | true | empty | empty |
| Stable QA upgrade 17 → 18 | false | 52963562936 | 40e8121464834d06f4195e09420f2492842b0820e16b92245f55521e962637e8 |

The baseline run must still contain the matching liquid-glass-debug-artifacts archive. If it expires, locate a retained run with the same trusted signed APK and verify its digest. Never substitute a different certificate.

- Fresh setup must retain Smoked and completion after relaunch. Inspect permission, starter, ready, home, library and settings screenshots. Confirm balanced material choices, a full permission reminder title and no text behind the dock.
- The opt-in run selects **Approximate location** individually. API 34 denies the request. APIs 35 and 36 grant foreground use, verify Manage, return from app information, confirm persistence and revoke the test grant before a cold launch. Check LOCATION_DIALOG markers on every API and LOCATION_REVOKE on 35 and 36. A missing or ambiguous system action must fail. Never dismiss foreign dialogs automatically. Inspect foreground diagnostics and rerun an interrupted job.
- The upgrade run must retain the private-data probe, report the exact signer, lower baseline version and 35 bound previews, renders and resizes. This does not compare every saved setting.
- Keep the six real-device checks separate. Exercise the combined location and activity action on step hardware, Bluetooth accessory readings, TalkBack and D-pad, 2× font and dark mode, launcher pin/resize and battery transitions, and reboot with time zone changes. Check RTL day/date spacing and singular and plural city labels.
- On a separate compatible Android runtime, verify that adb shell getconf PAGE_SIZE returns 16384. Run the existing QA runner with REQUIRE_16K_RUNTIME=1. A 4096 result cannot close this gate.

## Release

The fresh and upgrade matrices for code 17 passed with 4096-byte runtime pages. Its 115 Android tests and 77 lint warnings are historical baseline numbers. Gate a new tag on new exact-APK evidence. Never publish a QA signing key to Play.

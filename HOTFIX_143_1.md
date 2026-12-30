# Glascend v1.4.3-hotfix.1

**Source candidate for Android 14–16 • versionCode 12 • package `com.liquidglass.widgets`**

This patch targets [main at 85f0107](https://github.com/sudoundefined/liquid-glass-widgets/commit/85f0107c0b87b32430631e0ebded07fea887c3bd), which already includes the v1.4.3 quality work from PR #20. The [published v1.4.3 QA build](https://github.com/sudoundefined/liquid-glass-widgets/releases/tag/v1.4.3-qa1) uses code 11. This hotfix uses the next code so existing QA installs can upgrade with the same certificate. Reserve code 13 or higher for v1.4.4 if this build ships. No new permissions or libraries are needed.

## Changes and verification

| Area | Problem traced in the source | Change | Acceptance check |
|---|---|---|---|
| Setup | The onboarding controls wrote to the Studio draft but displayed persisted glass. The completion action only recorded the finished flag. | `studio/MainActivity.kt`, `studio/OnboardingScreen.kt`, `core/data/OnboardingChoices.kt` and `GlassPreferencesRepository.kt` share the active choices, wait for saved glass, preserve steps on rotation, support system Back, and save before pinning or completing. Studio retains its explicit Apply behavior. | Choose Smoked and drag opacity. Verify immediate preview, Back/Continue and rotation. Finish and reopen. Check the saved style and that setup stays completed. Repeat with the optional tour, palette, appearance, Skip and a cancelled pin. |
| First widget | Starter cards shared a clock example and the callback could replace a newer preference snapshot. | Three starter cards have distinct examples. `WidgetPinReceiver.kt` only updates installed catalog IDs inside a DataStore edit. | Add from setup and immediately finish, then check the first widget and the next cold start. Cancellation must allow a retry. |
| Permissions | Special-access results were cached after returning from Android settings. A granted chip could just request the same permission again. | `studio/PermissionCenterScreen.kt` shares one snapshot with Settings. It refreshes on resume and activity results. Granted status and Manage are separate. Denial offers app settings. The weather location switch requests coarse access first and offers a saved-city fallback. | Grant and revoke coarse location, nearby devices and activity recognition. Test Usage Access, DND and Modify system settings separately. Return without changing anything, then change each permission. Verify the count, status, action and relevant widget. No precise location. |
| Settings | Everyday settings were mixed with cache statistics, debug controls and diagnostics. | `studio/SettingsScreen.kt` groups everyday controls, weather/units/time, and data/privacy/support. Only one section expands at once. Cache and developer controls moved to Advanced. Refresh work is rescheduled after saving the preference. | Find Permissions without opening other sections. Try the weather city picker, refresh interval, backup and diagnostics. Check 1.3× and 2× text and keyboard navigation. |
| Gallery and Add to Home | All 35 provider descriptors lacked previews. The central pin request passed null extras. | All 35 `res/xml/widget_*_info.xml` files supply a preview layout and a fallback image. `WidgetPickerPreview.kt` supplies the matching resource-backed RemoteViews to Android. These static illustrations contain example values. They never query a sensor, personal content or the network. Live widget layouts are separate. | Inspect the gallery and pin confirmation on Pixel, One UI and Nova. Check at least one square, strip, wide and calculator preview. Confirm, cancel and resize. The launcher controls final presentation and may cache images. |
| Battery | Full charge counted as charging, unplug could race the sticky snapshot, and the widget showed a small symbol without readable status. | `core/data/BatteryUpdates.kt`, `SystemStatsProvider.kt`, `BootAndSystemReceiver.kt`, `SyncWorkers.kt`, `BatteryRingsWidget.kt` and `SmartStackWidget.kt` use level, scale, status and plug state. The dynamic receiver deduplicates unchanged samples and refreshes relevant placed instances. Revoking Bluetooth hides cached accessories. | Pin two Battery Rings widgets and one battery Stack slide. Test plug, unplug, wireless, fully charged and plugged-but-paused at the same percentage. Check unavailable readings, accessory permission revocation, reboot and background behavior. |

The battery listener runs while Android keeps the process alive and a relevant provider is placed. Android can defer broadcasts in cached processes. Existing system power events, manual refresh and Battery Rings' periodic updates remain fallbacks. Immediate changes after process death or on every OEM cannot be certified here. No persistent service or polling loop was added.

## Build and run

Start in a clean clone of the repository. Store the patch outside the repository. The expected base is `85f0107c0b87b32430631e0ebded07fea887c3bd`. If origin/main moved, review the newer changes before applying.

```bash
git fetch origin main
git switch -c stabilize/v1.4.3-hotfix.1 origin/main
git rev-parse HEAD
git apply --check ../Glascend-v1.4.3-hotfix.1.patch
git apply --index ../Glascend-v1.4.3-hotfix.1.patch
git diff --cached --check
python3 -m unittest discover -s scripts/tests -v
gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest
```

The existing Android CI environment uses Gradle 8.8 and Android SDK 36. Verify the six `HotfixRegressionTest.kt` cases, lint and the host test APK. The extended host instrumentation loads every gallery image and inflates the corresponding pin layout. The matrix gate now requires `widget_host_previews=35` as well as existing render, resize and duplicate counts.

For an additional interaction test, use a fresh, disposable emulator running a debuggable candidate still on its first setup screen. Run `python3 scripts/hotfix_setup_smoke.py`. It chooses Smoked, exercises navigation, finishes, reads synthetic setup state with run-as, cold-starts the app and opens Settings → Permissions. It leaves setup completed. It does not clear app data or approve real permission or pin dialogs.

After a reviewed merge, run the existing workflow on the exact commit intended for QA publication. The historical input is the [successful v1.4.3 matrix](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52752594738), whose debug artifact was available at review time.

```bash
gh workflow run android-ci.yml --ref main \
  -f run_emulator=true \
  -f baseline_run_id=52752594738 \
  -f baseline_sha256=af20bc73e0aff2704f7d25f92ee82a60179af2c40b381f88e3a45e8cb3d0572b
```

Verify stable-signer upgrade 11 → 12, API 34/35/36 evidence, 35 previews, 35 binds and resizes, one duplicate clock, no fatal errors or ANRs, and inspect the actual launchers before tagging `v1.4.3-hotfix.1-qa1`. Keep the existing production-signing gates unchanged. A fresh-install setup test and an in-place upgrade test require separate starting states.

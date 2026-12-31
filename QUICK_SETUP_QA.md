# Glascend 1.4.3-hotfix.2 verification

Candidate code 13 targets main at `e979631c3940377b3035daf7f080f7cbe597f739`. Keep the existing package, all 35 providers, preference keys and QA signer. The original hotfix was confirmed working. This candidate removes only the optional tour and focuses on accessibility, lint and performance.

## Verification gates

1. Run `python3 -m unittest discover -s scripts/tests -v`, then `gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleDebugAndroidTest` with the existing CI toolchain. Review lint XML and the new Robolectric tests. Compare with [the previous CI run](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52768494312) which recorded 154 warnings, one informational item and zero errors. Report measured counts only.
2. Dispatch the existing Android CI emulator matrix with run_emulator enabled and no upgrade baseline. The fresh path runs `scripts/hotfix_setup_smoke.py` after the existing launch checks. Require all three progress labels, Smoked selection, Back, completion, persistence and Settings entry. Use a separate disposable profile for Skip, rotation and cancelling a pin.
3. Run the matrix again with the [code 12 baseline](https://github.com/sudoundefined/liquid-glass-widgets/actions/runs/52766200487) and SHA-256 `84812bfa03f3578cc4b8e95712ec54155dc6944b753de971fba0071abc593710`. Check signer continuity, preserved completed setup, saved appearance, presets and placed widgets. Never clear a personal installation to rerun setup.
4. On a narrow phone at 1×, 1.3× and 2× text, check reading order, spoken progress, slider name and percentage, single toggle actions, permission names, filter selection, repeated D-pad presses and keyboard focus. Confirm that Add and Favorite are separate targets. Check all four adjusted widget layouts on real launchers at minimum and default sizes. Verify dynamic descriptions replace all eight initial gauge descriptions.
5. Compare cold start, frame times and memory on identical devices with the same wallpaper and scroll sequence. Use `bash scripts/measure_device_baseline.sh` on a test device. Verify that Bedside Mode updates at minute, date, timezone and charging changes, shifts every 45 seconds, and stops its receiver and shift timer when hidden. Check exit controls with accessibility timeout enabled.

## Scope of the cleanup

Thirty explicit text sizes below 11sp were raised in Battery Rings, Quick Toggles, World Clock and Hourly Forecast with layout adjustments. Thirty-four smaller declarations elsewhere remain for visual review. Other follow-ups include nested widget weights, dependency updates, launcher icon compatibility and Bedside orientation. No suppressions were added. Runtime performance and the new Android lint total require a build.

## Retired XML colors

These 37 unused XML values are retained below for designers. Active Compose tokens and the widget renderer remain in code.

| Name | Value |
|---|---|
| `glass_accent_blue` | `#0A84FF` |
| `glass_accent_mint` | `#B8F3DF` |
| `glass_accent_amber` | `#FFD60A` |
| `glass_accent_orange` | `#FF9F0A` |
| `glass_accent_coral` | `#FF453A` |
| `glass_accent_indigo` | `#7863E4` |
| `glass_accent_pink` | `#FFC6DF` |
| `ink_dark_primary` | `#172335` |
| `ink_dark_secondary` | `#4D5A70` |
| `ink_dark_tertiary` | `#64728A` |
| `studio_surface_dark` | `#1B2030` |
| `studio_surface_raised_dark` | `#252C3E` |
| `studio_edge_dark` | `#343C50` |
| `studio_outline_strong_dark` | `#78849B` |
| `studio_on_primary_dark` | `#102D32` |
| `studio_primary_container_dark` | `#244F49` |
| `studio_on_primary_container_dark` | `#C9F8E8` |
| `studio_bg_light` | `#F0F3F6` |
| `studio_surface_light` | `#FFFFFF` |
| `studio_surface_raised_light` | `#E1E6EE` |
| `studio_edge_light` | `#C9D1DE` |
| `studio_outline_strong_light` | `#68768C` |
| `studio_mint_light` | `#236A5A` |
| `studio_primary_container_light` | `#C9EBDF` |
| `studio_on_primary_container_light` | `#123C34` |
| `status_success_dark` | `#9BE8C3` |
| `status_warning_dark` | `#FFD37D` |
| `status_error_dark` | `#FFB4AB` |
| `status_info_dark` | `#A6CDFF` |
| `status_success_light` | `#236A5A` |
| `status_warning_light` | `#835600` |
| `status_error_light` | `#A52D27` |
| `status_info_light` | `#265E9C` |
| `widget_text_light` | `#102D46` |
| `widget_secondary_light` | `#2D4D68` |
| `widget_accent_light` | `#156B5D` |
| `transparent` | `#00000000` |

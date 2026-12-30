#!/usr/bin/env bash
# Collects Glascend device metrics; stops the app and changes the foreground screen.
# Use a consenting test device; does not clear app data or battery statistics.
# Usage: bash scripts/measure_device_baseline.sh [output-dir]
set -euo pipefail

PKG="com.liquidglass.widgets"
ACT="$PKG.studio.MainActivity"
OUT="${1:-./device-baseline-$(date +%Y%m%d-%H%M%S)}"
mkdir -p "$OUT"

echo "== Device & Launcher Info ==" | tee "$OUT/device.txt"
adb shell getprop ro.product.manufacturer | tee -a "$OUT/device.txt"
adb shell getprop ro.product.model | tee -a "$OUT/device.txt"
adb shell getprop ro.build.version.release | tee -a "$OUT/device.txt"
adb shell getprop ro.build.version.sdk | tee -a "$OUT/device.txt"
PAGE_SIZE="$(adb shell getconf PAGE_SIZE | tr -d '\r')"
echo "PAGE_SIZE=$PAGE_SIZE" | tee -a "$OUT/device.txt"
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME \
  | tee -a "$OUT/device.txt" || true

echo "== Package Identity ==" | tee "$OUT/package.txt"
adb shell dumpsys package "$PKG" | grep -E "versionName=|versionCode=|minSdk=|targetSdk=" | head -n 10 \
  | tee -a "$OUT/package.txt" || true

echo "== Cold Start Timing (force-stop + am start -W) ==" | tee "$OUT/startup.txt"
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/$ACT" | tee "$OUT/startup-cold.txt" | tee -a "$OUT/startup.txt"
grep -Eq '^Status: ok' "$OUT/startup-cold.txt"
sleep 3

echo "== Memory PSS (Warm Active) ==" | tee "$OUT/meminfo-active.txt"
adb shell dumpsys meminfo "$PKG" | tee -a "$OUT/meminfo-active.txt"

echo "== Memory PSS (After Background + TRIM_MEMORY_BACKGROUND) ==" | tee "$OUT/meminfo-post-trim.txt"
adb shell input keyevent KEYCODE_HOME
sleep 2
adb shell am send-trim-memory "$PKG" BACKGROUND || true
sleep 2
adb shell dumpsys meminfo "$PKG" | tee -a "$OUT/meminfo-post-trim.txt"

echo "== Warm Start Timing ==" | tee -a "$OUT/startup.txt"
adb shell am start -W -n "$PKG/$ACT" | tee "$OUT/startup-warm.txt" | tee -a "$OUT/startup.txt"
grep -Eq '^Status: ok' "$OUT/startup-warm.txt"

echo "== Scheduled WorkManager / JobScheduler Entries ==" | tee "$OUT/jobs.txt"
adb shell dumpsys jobscheduler | grep -A 8 "$PKG" | head -n 120 | tee -a "$OUT/jobs.txt" || true

echo "== Battery Snapshot ==" | tee "$OUT/battery.txt"
echo "For repeatable drain tests: collect start/end snapshots under matched conditions on a dedicated device. Do not reset system-wide battery history on a personal device." | tee -a "$OUT/battery.txt"
adb shell dumpsys batterystats "$PKG" | head -n 80 | tee -a "$OUT/battery.txt" || true

echo "Saved real-device baseline metrics to: $OUT"

#!/usr/bin/env bash
set -euo pipefail

# Automated Android 14 Emulator smoke test + screenshot capture for Glasora Nightly.
# Executed inside reactivecircus/android-emulator-runner in GitHub Actions CI.

APK="${1:-app/build/outputs/apk/debug/app-debug.apk}"
OUT_DIR="${2:-/tmp/emu-screenshots}"
PKG="com.liquidglass.widgets.nightly"
ACT="com.liquidglass.widgets.studio.MainActivity"

mkdir -p "$OUT_DIR"
SUMMARY="/tmp/emu-summary.md"
: > "$SUMMARY"

echo "### Android 14 Emulator Smoke Test" >> "$SUMMARY"

echo "[1/6] Installing $APK..."
adb install -r "$APK"

echo "[2/6] Verifying package metadata & registered widget receivers..."
PKG_VER=$(adb shell dumpsys package "$PKG" | grep -E "versionCode=|versionName=" | tr '\n' ' ' | sed 's/  */ /g' | xargs || true)
RCV_COUNT=$(adb shell pm query-receivers --components -a android.appwidget.action.APPWIDGET_UPDATE 2>/dev/null | grep -c "^$PKG/" || echo "0")
echo "- Package: \`$PKG\` ($PKG_VER)" >> "$SUMMARY"
echo "- Registered widget receivers: **$RCV_COUNT**" >> "$SUMMARY"
echo "PKG_VER=$PKG_VER RCV_COUNT=$RCV_COUNT"

echo "[3/6] Normal motion launch (animator_duration_scale=1.0)..."
adb shell logcat -c || true
adb shell settings put global animator_duration_scale 1.0
adb shell am start -W -n "$PKG/$ACT" | tee /tmp/am-start-1.log
sleep 4
adb exec-out screencap -p > "$OUT_DIR/emu_01_launch.png"

PID_NORMAL=$(adb shell pidof "$PKG" | tr -d '\r' || true)
echo "- Normal motion PID: \`${PID_NORMAL:-NOT_RUNNING}\`" >> "$SUMMARY"

echo "[4/6] Keyboard / D-pad input smoke test..."
adb shell input keyevent KEYCODE_TAB
sleep 1
adb shell input keyevent KEYCODE_DPAD_RIGHT
sleep 1
adb shell input keyevent KEYCODE_DPAD_LEFT
sleep 1
adb exec-out screencap -p > "$OUT_DIR/emu_02_keyboard_nav.png"

echo "[5/6] Reduced motion launch (animator_duration_scale=0.0)..."
adb shell am force-stop "$PKG"
sleep 1
adb shell settings put global animator_duration_scale 0.0
adb shell am start -W -n "$PKG/$ACT" | tee /tmp/am-start-2.log
sleep 4
adb exec-out screencap -p > "$OUT_DIR/emu_03_reduced_motion.png"

PID_REDUCED=$(adb shell pidof "$PKG" | tr -d '\r' || true)
echo "- Reduced motion (\`0.0\`) PID: \`${PID_REDUCED:-NOT_RUNNING}\`" >> "$SUMMARY"

# Tap center-bottom area to advance past onboarding / preview screen if possible, capture screenshot
adb shell wm size | tee /tmp/wm-size.txt
adb shell input keyevent KEYCODE_DPAD_DOWN
sleep 1
adb shell input keyevent KEYCODE_ENTER
sleep 2
adb exec-out screencap -p > "$OUT_DIR/emu_04_after_action.png"

echo "[6/6] Checking logcat for fatal crashes..."
FATALS=$(adb logcat -d -s AndroidRuntime:E | grep -c "FATAL EXCEPTION" || true)
echo "- Fatal exceptions in logcat: **$FATALS**" >> "$SUMMARY"
echo "- Screenshots captured:" >> "$SUMMARY"
for f in "$OUT_DIR"/*.png; do
  if [ -s "$f" ]; then
    echo "  - \`$(basename "$f")\` ($(stat -c %s "$f") bytes)" >> "$SUMMARY"
  fi
done

if [ -z "$PID_NORMAL" ] || [ -z "$PID_REDUCED" ] || [ "$FATALS" -gt 0 ]; then
  echo "" >> "$SUMMARY"
  echo "**Logcat errors:**" >> "$SUMMARY"
  echo '```text' >> "$SUMMARY"
  adb logcat -d -s AndroidRuntime:E | tail -n 40 >> "$SUMMARY"
  echo '```' >> "$SUMMARY"
  cat "$SUMMARY"
  exit 1
fi

echo "- Result: **PASS**" >> "$SUMMARY"
cat "$SUMMARY"

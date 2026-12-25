#!/usr/bin/env bash
set -uo pipefail

# Automated Android 14 Emulator smoke test + screenshot capture for Glasora Nightly.
# Executed inside reactivecircus/android-emulator-runner in GitHub Actions CI.

APK="${1:-}"
OUT_DIR="${2:-/tmp/emu-screenshots}"
PKG="com.liquidglass.widgets.nightly"
ACT="com.liquidglass.widgets.studio.MainActivity"
LOG="/tmp/emu-run.log"
SUMMARY="/tmp/emu-summary.md"

mkdir -p "$OUT_DIR"
: > "$LOG"
: > "$SUMMARY"

exec > >(tee -a "$LOG") 2>&1

write_failure_tail() {
  local rc="$1"
  if [ "$rc" -ne 0 ]; then
    {
      echo ""
      echo "- Result: **FAIL (exit $rc)**"
      echo ""
      echo "**Execution log tail:**"
      echo '```text'
      tail -n 60 "$LOG"
      echo '```'
    } >> "$SUMMARY"
  fi
}
trap 'write_failure_tail $?' EXIT

echo "### Android 14 Emulator Smoke Test" >> "$SUMMARY"

if [ -n "$APK" ] && [ -d "$APK" ]; then
  APK="$(find "$APK" -name '*.apk' -type f | head -n 1)"
fi

if [ -z "$APK" ] || [ ! -f "$APK" ]; then
  echo "ERROR: APK not found at '$APK'"
  find /tmp/ci-artifacts -maxdepth 5 2>/dev/null || true
  exit 1
fi

echo "[1/6] Waiting for emulator boot and installing $APK ($(stat -c %s "$APK") bytes)..."
adb wait-for-device
for _ in $(seq 1 30); do
  BOOT="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  [ "$BOOT" = "1" ] && break
  sleep 2
done
adb install -r -t "$APK" || { echo "adb install failed"; exit 1; }

echo "[2/6] Verifying package metadata & registered widget receivers..."
PKG_VER="$(adb shell dumpsys package "$PKG" 2>/dev/null | grep -E 'versionCode=|versionName=' | tr -d '\r' | tr '\n' ' ' | sed 's/  */ /g' | xargs || true)"
RCV_RAW="$(adb shell pm query-receivers --components -a android.appwidget.action.APPWIDGET_UPDATE 2>/dev/null | tr -d '\r' || true)"
RCV_COUNT="$(printf '%s\n' "$RCV_RAW" | grep -c "^$PKG/" || true)"
RCV_COUNT="${RCV_COUNT:-0}"
echo "- Package: \`$PKG\` (${PKG_VER:-unknown})" >> "$SUMMARY"
echo "- Registered widget receivers: **$RCV_COUNT**" >> "$SUMMARY"
echo "PKG_VER=$PKG_VER RCV_COUNT=$RCV_COUNT"

echo "[3/6] Normal motion launch (animator_duration_scale=1.0)..."
adb shell logcat -c || true
adb shell settings put global animator_duration_scale 1.0 || true
adb shell am start -W -n "$PKG/$ACT" || { echo "am start failed"; exit 1; }
sleep 5
adb exec-out screencap -p > "$OUT_DIR/emu_01_launch.png" || true

PID_NORMAL="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}' || true)"
echo "- Normal motion PID: \`${PID_NORMAL:-NOT_RUNNING}\`" >> "$SUMMARY"

echo "[4/6] Keyboard / D-pad input smoke test..."
adb shell input keyevent KEYCODE_TAB || true
sleep 1
adb shell input keyevent KEYCODE_DPAD_RIGHT || true
sleep 1
adb shell input keyevent KEYCODE_DPAD_LEFT || true
sleep 1
adb exec-out screencap -p > "$OUT_DIR/emu_02_keyboard_nav.png" || true

echo "[5/6] Reduced motion launch (animator_duration_scale=0.0)..."
adb shell am force-stop "$PKG" || true
sleep 1
adb shell settings put global animator_duration_scale 0.0 || true
adb shell am start -W -n "$PKG/$ACT" || { echo "am start (reduced motion) failed"; exit 1; }
sleep 5
adb exec-out screencap -p > "$OUT_DIR/emu_03_reduced_motion.png" || true

PID_REDUCED="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}' || true)"
echo "- Reduced motion (\`0.0\`) PID: \`${PID_REDUCED:-NOT_RUNNING}\`" >> "$SUMMARY"

adb shell wm size || true
adb shell input keyevent KEYCODE_DPAD_DOWN || true
sleep 1
adb shell input keyevent KEYCODE_ENTER || true
sleep 2
adb exec-out screencap -p > "$OUT_DIR/emu_04_after_action.png" || true

echo "[6/6] Checking logcat for fatal crashes..."
FATALS="$(adb logcat -d -s AndroidRuntime:E 2>/dev/null | grep -c 'FATAL EXCEPTION' || true)"
FATALS="${FATALS:-0}"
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
  adb logcat -d -s AndroidRuntime:E 2>/dev/null | tail -n 50 >> "$SUMMARY" || true
  echo '```' >> "$SUMMARY"
  exit 1
fi

echo "- Result: **PASS**" >> "$SUMMARY"
echo "EMULATOR_SMOKE=PASS"

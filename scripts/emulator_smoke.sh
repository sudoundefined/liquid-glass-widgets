#!/usr/bin/env bash
set -uo pipefail

# Automated Android Emulator smoke test + screenshot capture for Glasora.
# Usage: bash scripts/emulator_smoke.sh <apk_or_dir> [out_dir] [package_id] [expected_widget_count]

APK="${1:-}"
OUT_DIR="${2:-/tmp/emu-screenshots}"
PKG="${3:-com.liquidglass.widgets}"
EXPECTED_WIDGETS="${4:-35}"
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

API_LVL="$(adb shell getprop ro.build.version.sdk 2>/dev/null | tr -d '\r' || echo 'unknown')"
echo "### Android Emulator Smoke Test (API ${API_LVL})" >> "$SUMMARY"

if [ -n "$APK" ] && [ -d "$APK" ]; then
  APK="$(find "$APK" -name '*.apk' -type f | head -n 1)"
fi

if [ -z "$APK" ] || [ ! -f "$APK" ]; then
  echo "ERROR: APK not found at '$APK'"
  find /tmp/ci-artifacts -maxdepth 5 2>/dev/null || true
  exit 1
fi

echo "[1/7] Waiting for emulator boot and installing $APK ($(stat -c %s "$APK") bytes)..."
adb wait-for-device
for _ in $(seq 1 40); do
  BOOT="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  [ "$BOOT" = "1" ] && break
  sleep 2
done
adb install -r -t "$APK" || { echo "adb install failed"; exit 1; }

echo "[2/7] Verifying package metadata & registered widget receivers..."
PKG_VER="$(adb shell dumpsys package "$PKG" 2>/dev/null | grep -E 'versionCode=|versionName=' | tr -d '\r' | tr '\n' ' ' | sed 's/  */ /g' | xargs || true)"
RCV_RAW="$(adb shell pm query-receivers --components -a android.appwidget.action.APPWIDGET_UPDATE 2>/dev/null | tr -d '\r' || true)"
RCV_COUNT="$(printf '%s\n' "$RCV_RAW" | grep -c "^$PKG/" || true)"
RCV_COUNT="${RCV_COUNT:-0}"
echo "- Package: \`$PKG\` (${PKG_VER:-unknown})" >> "$SUMMARY"
echo "- API Level: \`$API_LVL\`" >> "$SUMMARY"
echo "- Registered widget receivers: **$RCV_COUNT** (expected **$EXPECTED_WIDGETS**)" >> "$SUMMARY"
echo "API=$API_LVL PKG_VER=$PKG_VER RCV_COUNT=$RCV_COUNT"
if [ "$RCV_COUNT" -ne "$EXPECTED_WIDGETS" ]; then
  echo "ERROR: Expected $EXPECTED_WIDGETS widget receivers, found $RCV_COUNT"
  exit 1
fi

echo "[3/7] Normal motion launch (animator_duration_scale=1.0, font_scale=1.0)..."
adb shell logcat -c || true
adb shell settings put global animator_duration_scale 1.0 || true
adb shell settings put system font_scale 1.0 || true
adb shell am start -W -n "$PKG/$ACT" || { echo "am start failed"; exit 1; }
sleep 5
adb exec-out screencap -p > "$OUT_DIR/emu_api${API_LVL}_01_launch.png" || true

PID_NORMAL="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}' || true)"
echo "- Normal motion PID: \`${PID_NORMAL:-NOT_RUNNING}\`" >> "$SUMMARY"

echo "[4/7] Keyboard / D-pad input smoke test..."
adb shell input keyevent KEYCODE_TAB || true
sleep 1
adb shell input keyevent KEYCODE_DPAD_RIGHT || true
sleep 1
adb shell input keyevent KEYCODE_DPAD_LEFT || true
sleep 1
adb exec-out screencap -p > "$OUT_DIR/emu_api${API_LVL}_02_keyboard_nav.png" || true

echo "[5/7] Live reduced-motion toggle (without force-stop) & large font check..."
adb shell settings put global animator_duration_scale 0.0 || true
sleep 1
adb shell settings put system font_scale 1.3 || true
sleep 2
adb exec-out screencap -p > "$OUT_DIR/emu_api${API_LVL}_03_live_reduced_motion_large_font.png" || true
PID_LIVE="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}' || true)"
echo "- Live reduced-motion/large-font PID: \`${PID_LIVE:-NOT_RUNNING}\`" >> "$SUMMARY"

# Reset font scale and re-verify cold reduced-motion launch
adb shell settings put system font_scale 1.0 || true
adb shell am force-stop "$PKG" || true
sleep 1
adb shell am start -W -n "$PKG/$ACT" || { echo "am start (reduced motion) failed"; exit 1; }
sleep 4
adb exec-out screencap -p > "$OUT_DIR/emu_api${API_LVL}_04_reduced_cold.png" || true

PID_REDUCED="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}' || true)"
echo "- Reduced motion cold PID: \`${PID_REDUCED:-NOT_RUNNING}\`" >> "$SUMMARY"

echo "[6/7] Verify exported widget receiver broadcasts do not crash..."
adb shell am broadcast -a android.appwidget.action.APPWIDGET_UPDATE -n "$PKG/.widgets.time.DigitalPillClockWidget" >/dev/null 2>&1 || true
sleep 1

echo "[7/7] Checking logcat for fatal crashes..."
FATALS="$(adb logcat -d -s AndroidRuntime:E 2>/dev/null | grep -c 'FATAL EXCEPTION' || true)"
FATALS="${FATALS:-0}"
echo "- Fatal exceptions in logcat: **$FATALS**" >> "$SUMMARY"
echo "- Screenshots captured:" >> "$SUMMARY"
for f in "$OUT_DIR"/*.png; do
  if [ -s "$f" ]; then
    echo "  - \`$(basename "$f")\` ($(stat -c %s "$f") bytes)" >> "$SUMMARY"
  fi
done

if [ -z "$PID_NORMAL" ] || [ -z "$PID_LIVE" ] || [ -z "$PID_REDUCED" ] || [ "$FATALS" -gt 0 ]; then
  echo "" >> "$SUMMARY"
  echo "**Logcat errors:**" >> "$SUMMARY"
  echo '```text' >> "$SUMMARY"
  adb logcat -d -s AndroidRuntime:E 2>/dev/null | tail -n 50 >> "$SUMMARY" || true
  echo '```' >> "$SUMMARY"
  exit 1
fi

echo "- Result: **PASS**" >> "$SUMMARY"
echo "EMULATOR_SMOKE=PASS"

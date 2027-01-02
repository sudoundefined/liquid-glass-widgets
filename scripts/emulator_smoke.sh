#!/usr/bin/env bash
set -uo pipefail

# Automated Android Emulator QA smoke test + screenshot capture for Glasora.
# Usage: bash scripts/emulator_smoke.sh <apk_or_dir> [out_dir] [package_id|auto] [expected_widget_count]

APK="${1:-}"
OUT_DIR="${2:-/tmp/emu-screenshots}"
PKG_ARG="${3:-auto}"
EXPECTED_WIDGETS="${4:-35}"
ACT="com.liquidglass.widgets.studio.MainActivity"
CFG_ACT="com.liquidglass.widgets.studio.WidgetConfigActivity"
LOG="/tmp/emu-run.log"
SUMMARY="/tmp/emu-summary.md"

mkdir -p "$OUT_DIR"
# Clear only this run's known screenshots so old output cannot satisfy the gate.
rm -f "$OUT_DIR"/emu_api*_0[1-5]_*.png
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
echo "### Android Emulator QA Smoke Test (API ${API_LVL})" >> "$SUMMARY"

if [ -n "$APK" ] && [ -d "$APK" ]; then
  APK="$(find "$APK" -name '*.apk' -type f | head -n 1)"
fi

if [ -z "$APK" ] || [ ! -f "$APK" ]; then
  echo "ERROR: APK not found at '$APK'"
  find /tmp/ci-artifacts -maxdepth 5 2>/dev/null || true
  exit 1
fi

# Auto-detect actual APK application ID from aapt2 whenever available
PKG="$PKG_ARG"
DETECTED_PKG=""
if [ -n "${ANDROID_HOME:-}" ] && [ -d "${ANDROID_HOME}/build-tools" ]; then
  BUILD_TOOLS="$(ls -d "${ANDROID_HOME}"/build-tools/* 2>/dev/null | sort -V | tail -n 1 || true)"
  if [ -n "$BUILD_TOOLS" ] && [ -x "$BUILD_TOOLS/aapt2" ]; then
    DETECTED_PKG="$("$BUILD_TOOLS/aapt2" dump badging "$APK" 2>/dev/null | sed -n "s/^package: name='\([^']*\)'.*/\1/p" | head -n 1 || true)"
  fi
fi
if [ "$PKG" = "auto" ] || [ -z "$PKG" ]; then
  if [ -n "$DETECTED_PKG" ]; then
    PKG="$DETECTED_PKG"
  else
    echo "ERROR: Could not auto-detect package ID (aapt2 unavailable)."
    exit 1
  fi
fi
if [ -n "$DETECTED_PKG" ] && [ "$DETECTED_PKG" != "$PKG" ]; then
  echo "ERROR: APK package '$DETECTED_PKG' does not match expected '$PKG'"
  exit 1
fi

echo "[1/10] Waiting for emulator boot and installing $APK ($(stat -c %s "$APK") bytes) as $PKG..."
adb wait-for-device
for _ in $(seq 1 40); do
  BOOT="$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  [ "$BOOT" = "1" ] && break
  sleep 2
done
[ "${BOOT:-}" = "1" ] || { echo "Emulator boot timed out"; exit 1; }
adb install -r -t "$APK" || { echo "adb install failed"; exit 1; }

echo "[2/10] Verifying package metadata & registered widget receivers..."
PKG_VER="$(adb shell dumpsys package "$PKG" 2>/dev/null | grep -E 'versionCode=|versionName=' | tr -d '\r' | tr '\n' ' ' | sed 's/  */ /g' | xargs || true)"
RCV_RAW="$(adb shell pm query-receivers --components -a android.appwidget.action.APPWIDGET_UPDATE 2>/dev/null | tr -d '\r' || true)"
RCV_COUNT="$(printf '%s\n' "$RCV_RAW" | grep -c "^$PKG/" || true)"
RCV_COUNT="${RCV_COUNT:-0}"
echo "- Package: \`$PKG\` (aapt2-verified: \`${DETECTED_PKG:-n/a}\`, ${PKG_VER:-unknown})" >> "$SUMMARY"
echo "- API Level: \`$API_LVL\`" >> "$SUMMARY"
echo "- Registered widget receivers: **$RCV_COUNT** (expected **$EXPECTED_WIDGETS**)" >> "$SUMMARY"
echo "API=$API_LVL PKG=$PKG PKG_VER=$PKG_VER RCV_COUNT=$RCV_COUNT"
if [ "$RCV_COUNT" -ne "$EXPECTED_WIDGETS" ]; then
  echo "ERROR: Expected $EXPECTED_WIDGETS widget receivers, found $RCV_COUNT"
  exit 1
fi

require_live_app() {
  if ! python3 scripts/wait_for_app.py "$PKG"; then
    echo "- App readiness failed before $1" >> "$SUMMARY"
    adb shell dumpsys activity exit-info "$PKG" 2>/dev/null | grep -E 'reason=|timestamp=' | head -n 8 || true
    exit 1
  fi
}
echo "[3/10] Fresh launch / onboarding check (animator_duration_scale=1.0, font_scale=1.0)..."
adb shell logcat -c || true
adb shell settings put global animator_duration_scale 1.0 || true
adb shell settings put system font_scale 1.0 || true
adb shell am start -W -n "$PKG/$ACT" || { echo "am start failed"; exit 1; }
require_live_app first-launch
adb exec-out screencap -p > "$OUT_DIR/emu_api${API_LVL}_01_launch.png" || true
PID_NORMAL="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}' || true)"
echo "- Normal motion / onboarding PID: \`${PID_NORMAL:-NOT_RUNNING}\`" >> "$SUMMARY"

echo "[4/10] Keyboard / D-pad navigation smoke test..."
adb shell input keyevent KEYCODE_TAB || true
sleep 1
adb shell input keyevent KEYCODE_DPAD_RIGHT || true
sleep 1
adb shell input keyevent KEYCODE_DPAD_LEFT || true
require_live_app keyboard
adb exec-out screencap -p > "$OUT_DIR/emu_api${API_LVL}_02_keyboard_nav.png" || true

echo "[5/10] Live reduced-motion toggle (no force-stop) & 1.3x large font check..."
adb shell settings put global animator_duration_scale 0.0 || true
adb shell settings put system font_scale 1.3 || true
sleep 2
require_live_app live-font-change
adb exec-out screencap -p > "$OUT_DIR/emu_api${API_LVL}_03_live_reduced_motion_large_font.png" || true
PID_LIVE="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}' || true)"
echo "- Live reduced-motion / 1.3x font PID: \`${PID_LIVE:-NOT_RUNNING}\`" >> "$SUMMARY"

echo "[6/10] Cold reduced-motion launch check..."
adb shell settings put system font_scale 1.0 || true
adb shell am force-stop "$PKG" || true
sleep 1
adb shell am start -W -n "$PKG/$ACT" || { echo "am start (reduced motion) failed"; exit 1; }
require_live_app reduced-cold
adb exec-out screencap -p > "$OUT_DIR/emu_api${API_LVL}_04_reduced_cold.png" || true
PID_REDUCED="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}' || true)"
echo "- Reduced motion cold PID: \`${PID_REDUCED:-NOT_RUNNING}\`" >> "$SUMMARY"

echo "[7/11] WidgetConfigActivity invalid-ID ownership rejection test..."
CFG_START="$(adb shell am start -W -n "$PKG/$CFG_ACT" --ei appWidgetId 0 2>&1)"
if ! printf '%s\n' "$CFG_START" | grep -q "Status: ok"; then
  printf '%s\n' "$CFG_START"
  echo "Could not exercise invalid-ID launch"
  exit 1
fi
sleep 1
TOP_ACT="$(adb shell dumpsys activity activities 2>/dev/null | grep -E 'mResumedActivity|topResumedActivity' | head -n 1 || true)"
if [ -z "$TOP_ACT" ] || printf '%s\n' "$TOP_ACT" | grep -q "WidgetConfigActivity"; then
  echo "ERROR: WidgetConfigActivity stayed open for invalid appWidgetId=0"
  echo "- WidgetConfigActivity invalid ID guard: **FAIL** (remained resumed)" >> "$SUMMARY"
  exit 1
fi
echo "- WidgetConfigActivity invalid ID guard: **PASS** (rejected & closed)" >> "$SUMMARY"

echo "[8/11] Permission denial resilience (revoke optional location & activity)..."
adb shell pm revoke "$PKG" android.permission.ACCESS_COARSE_LOCATION >/dev/null 2>&1 || true
adb shell pm revoke "$PKG" android.permission.ACTIVITY_RECOGNITION >/dev/null 2>&1 || true
adb shell am force-stop "$PKG" || true
sleep 1
adb shell am start -W -n "$PKG/$ACT" || { echo "am start (perms revoked) failed"; exit 1; }
require_live_app permissions-revoked
PID_NOPERM="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}' || true)"
adb exec-out screencap -p > "$OUT_DIR/emu_api${API_LVL}_05_perms_revoked.png" || true
echo "- Permission-revoked launch PID: \`${PID_NOPERM:-NOT_RUNNING}\`" >> "$SUMMARY"

echo "[9/11] Synthetic multi-ID broadcast guard smoke test (not rendering)..."
for PROV in \
  ".widgets.time.DigitalPillClockWidget" \
  ".widgets.time.WorldClockWidget" \
  ".widgets.weather.CurrentWeatherWidget" \
  ".widgets.system.BatteryRingsWidget" \
  ".widgets.health.StepCounterWidget" \
  ".widgets.productivity.TasksWidget" \
  ".widgets.productivity.NotesWidget" \
  ".widgets.productivity.PomodoroWidget" \
  ".widgets.smart.SmartStackWidget" \
  ".widgets.custom.CustomBuilderWidget"; do
  adb shell am broadcast -a android.appwidget.action.APPWIDGET_UPDATE --eia appWidgetIds 101,102 -n "$PKG/$PROV" >/dev/null 2>&1 || true
done
for ACT_BCAST in \
  "android.intent.action.TIMEZONE_CHANGED" \
  "android.intent.action.TIME_SET" \
  "android.intent.action.DATE_CHANGED"; do
  adb shell am broadcast -a "$ACT_BCAST" -n "$PKG/.core.data.BootAndSystemReceiver" >/dev/null 2>&1 || true
done
sleep 2
echo "- Synthetic broadcasts: 10 representative providers (unbound IDs 101,102) + TIMEZONE/TIME/DATE attempts; not proof of rendering or delivery" >> "$SUMMARY"

echo "[10/11] Upgrade-style in-place reinstall check (adb install -r)..."
adb install -r -t "$APK" || { echo "Upgrade reinstall failed"; exit 1; }
adb shell am start -W -n "$PKG/$ACT" || { echo "Post-upgrade launch failed"; exit 1; }
require_live_app reinstalled
PID_UPGRADE="$(adb shell pidof "$PKG" 2>/dev/null | tr -d '\r' | awk '{print $1}' || true)"
echo "- In-place reinstall (\`adb install -r\`) PID: \`${PID_UPGRADE:-NOT_RUNNING}\`" >> "$SUMMARY"

echo "[11/11] Checking logcat for fatal exceptions, ANRs, and PNG screenshot integrity (not visual assertions)..."
FATALS="$(adb logcat -d -s AndroidRuntime:E 2>/dev/null | grep -c 'FATAL EXCEPTION' || true)"
FATALS="${FATALS:-0}"
ANRS="$(adb logcat -d -s ActivityManager:E 2>/dev/null | grep -c "ANR in $PKG" || true)"
ANRS="${ANRS:-0}"
EMPTY_SHOTS=0
SHOT_COUNT=0
echo "- Fatal exceptions in logcat: **$FATALS**" >> "$SUMMARY"
echo "- ANRs for \`$PKG\` in logcat: **$ANRS**" >> "$SUMMARY"
echo "- Screenshots captured:" >> "$SUMMARY"
for f in "$OUT_DIR"/emu_api"${API_LVL}"_0[1-5]_*.png; do
  if [ -f "$f" ]; then
    SHOT_COUNT=$((SHOT_COUNT + 1))
    SZ="$(stat -c %s "$f")"
    echo "  - \`$(basename "$f")\` (${SZ} bytes)" >> "$SUMMARY"
    if [ "$SZ" -lt 4096 ] || [ "$(od -An -tx1 -N8 "$f" | tr -d ' \n')" != "89504e470d0a1a0a" ]; then
      EMPTY_SHOTS=$((EMPTY_SHOTS + 1))
    fi
  fi
done
echo "- Scope note: Automated emulator smoke test checks install, same-APK reinstall, invalid-ID rejection, launches with optional permissions revoked and motion/font settings changed, synthetic broadcast attempts, and PNG integrity. It does not assert visual appearance or motion behavior. It does **not** certify physical-device TalkBack traversal, OEM launcher pin/drag-resize callbacks, live Bluetooth/step sensor hardware, or real reboot persistence." >> "$SUMMARY"

if [ -z "$PID_NORMAL" ] || [ -z "$PID_LIVE" ] || [ -z "$PID_REDUCED" ] || [ -z "$PID_NOPERM" ] || [ -z "$PID_UPGRADE" ] || [ "$FATALS" -gt 0 ] || [ "$ANRS" -gt 0 ] || [ "$EMPTY_SHOTS" -gt 0 ] || [ "$SHOT_COUNT" -ne 5 ]; then
  echo "" >> "$SUMMARY"
  echo "**Logcat errors:**" >> "$SUMMARY"
  echo '```text' >> "$SUMMARY"
  adb logcat -d -s AndroidRuntime:E ActivityManager:E 2>/dev/null | tail -n 60 >> "$SUMMARY" || true
  echo '```' >> "$SUMMARY"
  exit 1
fi

echo "- Result: **PASS**" >> "$SUMMARY"
echo "EMULATOR_SMOKE=PASS"

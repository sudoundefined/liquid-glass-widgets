#!/usr/bin/env bash
set -euo pipefail
TEST_APK="${1:?Pass the assembled debug androidTest APK}"
OUT="${2:-/tmp/emu-screenshots}"
PKG=com.liquidglass.widgets
RUNNER="$PKG.test/$PKG.qa.WidgetHostSmokeInstrumentation"
mkdir -p "$OUT"
test -s "$TEST_APK"
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || {
  echo "Widget host permission test is restricted to disposable emulators" >&2
  exit 1
}
adb install -r -t "$TEST_APK"
# Only invoked on disposable CI emulators. No runtime permission is added.
revoke() {
  adb shell appwidget revokebind --package "$PKG" --user 0 >/dev/null 2>&1 ||
    adb shell cmd appwidget revokebind --package "$PKG" --user 0 >/dev/null 2>&1 || true
}
trap revoke EXIT
adb shell appwidget grantbind --package "$PKG" --user 0 ||
  adb shell cmd appwidget grantbind --package "$PKG" --user 0
adb shell am instrument -w -r "$RUNNER" | tr -d '\r' | tee "$OUT/widget-host.log"
grep -Fxq 'INSTRUMENTATION_CODE: -1' "$OUT/widget-host.log"
grep -Fxq 'INSTRUMENTATION_RESULT: widget_host_previews=35' "$OUT/widget-host.log"
grep -Fxq 'INSTRUMENTATION_RESULT: widget_host_rendered=35' "$OUT/widget-host.log"
grep -Fxq 'INSTRUMENTATION_RESULT: widget_host_resized=35' "$OUT/widget-host.log"
grep -Fxq 'INSTRUMENTATION_RESULT: widget_host_duplicate=1' "$OUT/widget-host.log"
echo 'BOUND_WIDGET_HOST=PASS (35 actual bindings + resize updates, duplicate clock)'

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
capture_args=()
if [[ "${GALLERY_PAIRS:-0}" == 1 ]]; then
  # Live views may contain private content. Require an explicit local opt-in.
  [[ -z "${CI:-}" ]] || { echo "Gallery captures are for local test emulators only" >&2; exit 1; }
  capture_args=(-e gallery_pairs 1)
  adb shell run-as "$PKG" rm -rf cache/gallery-pairs
fi
adb shell am instrument -w -r "${capture_args[@]}" "$RUNNER" | tr -d '\r' | tee "$OUT/widget-host.log"
grep -Fxq 'INSTRUMENTATION_CODE: -1' "$OUT/widget-host.log"
grep -Fxq 'INSTRUMENTATION_RESULT: widget_host_previews=35' "$OUT/widget-host.log"
grep -Fxq 'INSTRUMENTATION_RESULT: widget_host_rendered=35' "$OUT/widget-host.log"
grep -Fxq 'INSTRUMENTATION_RESULT: widget_host_resized=35' "$OUT/widget-host.log"
grep -Fxq 'INSTRUMENTATION_RESULT: widget_host_duplicate=1' "$OUT/widget-host.log"
if [[ "${GALLERY_PAIRS:-0}" == 1 ]]; then
  grep -Fxq 'INSTRUMENTATION_RESULT: widget_host_pairs=70' "$OUT/widget-host.log"
  pairs="$(mktemp -d "$OUT/gallery-pairs.XXXXXX")"
  adb shell run-as "$PKG" ls -1 cache/gallery-pairs | tr -d '\r' > "$pairs/files.txt"
  while IFS= read -r name; do
    [[ "$name" =~ ^_[a-zA-Z0-9_]+-(initial|resized)\.png$ ]]
    adb exec-out run-as "$PKG" cat "cache/gallery-pairs/$name" </dev/null > "$pairs/$name"
    test -s "$pairs/$name"
  done < "$pairs/files.txt"
  [[ "$(find "$pairs" -type f -name '*.png' | wc -l)" -eq 70 ]]
  adb shell run-as "$PKG" rm -rf cache/gallery-pairs
  echo "Gallery left, live host right. Private comparisons saved to $pairs"
fi
echo 'BOUND_WIDGET_HOST=PASS (35 actual bindings + resize updates, duplicate clock)'

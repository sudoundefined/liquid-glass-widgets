#!/usr/bin/env bash
set -euo pipefail
OLD="${1:?Pass verified historical APK}"
NEW="${2:?Pass verified candidate APK}"
PKG=com.liquidglass.widgets
ACT="$PKG.studio.MainActivity"
MARKER=glasora_qa_upgrade_probe
VALUE=glasora-qa-preserve-application-data
test -s "$OLD"
test -s "$NEW"
[[ "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || {
  echo "Historical upgrade script is restricted to disposable emulators" >&2
  exit 1
}
# Never uninstall, clear user data, enable downgrade, or replace on a personal device.
if adb shell pm path "$PKG" | grep -q '^package:'; then
  echo "Historical upgrade requires a fresh disposable emulator" >&2
  exit 1
fi
adb install -t "$OLD"
adb shell am start -W -n "$PKG/$ACT"
adb shell run-as "$PKG" sh -c "'mkdir -p files && printf %s $VALUE > files/$MARKER'"
adb install -r -t "$NEW"
ACTUAL="$(adb shell run-as "$PKG" cat "files/$MARKER" | tr -d '\r')"
test "$ACTUAL" = "$VALUE"
adb shell run-as "$PKG" rm "files/$MARKER"
adb shell am start -W -n "$PKG/$ACT"
echo 'HISTORICAL_UPGRADE=PASS (lower versionCode, stable signer, private-data probe retained)'

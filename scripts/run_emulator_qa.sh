#!/usr/bin/env bash
set -euo pipefail
ARTIFACTS="${1:?Candidate artifacts directory required}"
TEST_ARTIFACTS="${2:?Test APK artifacts directory required}"
OUT="${3:-/tmp/emu-screenshots}"
mkdir -p "$OUT"
# Never retain a PASS identity from a prior invocation that failed.
rm -f "$OUT/qa-identity.log" "$OUT/quick-setup.log" "$OUT/upgrade-identity.log" \
  "$OUT/widget-host-large.log" "$OUT/large-type.log" "$OUT/large_"*.png \
  "$OUT/metrics.log" "$OUT/metrics-large.log" "$OUT/setup_"*.png
PAGE_SIZE="$(adb shell getconf PAGE_SIZE | tr -d '\r')"
[[ "$PAGE_SIZE" =~ ^[0-9]+$ && "$PAGE_SIZE" -gt 0 ]]
echo "RUNTIME_PAGE_SIZE=$PAGE_SIZE" | tee "$OUT/runtime-page-size.log"
if [[ "${REQUIRE_16K_RUNTIME:-0}" == 1 && "$PAGE_SIZE" != 16384 ]]; then
  echo "16 KB runtime required; refusing to count a $PAGE_SIZE-byte environment." >&2
  exit 1
fi
single_apk() {
  local -a matches
  mapfile -t matches < <(find "$1" -type f -name '*.apk')
  if [ "${#matches[@]}" -ne 1 ]; then
    echo "Expected exactly one APK in $1, found ${#matches[@]}" >&2
    return 1
  fi
  printf '%s\n' "${matches[0]}"
}
APK="$(single_apk "$ARTIFACTS")"
CANDIDATE_SHA256="$(sha256sum "$APK" | awk '{print $1}')"
DEVICE_API="$(adb shell getprop ro.build.version.sdk | tr -d '\r')"
[[ "$CANDIDATE_SHA256" =~ ^[a-f0-9]{64}$ && "$DEVICE_API" =~ ^[0-9]+$ ]]
TEST_APK="$(single_apk "$TEST_ARTIFACTS")"
if [ -n "${QA_BASELINE_RUN_ID:-}" ]; then
  OLD="$(single_apk /tmp/historical-artifacts)"
  BUILD_TOOLS="$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -n 1)"
  python3 scripts/verify_qa_apk.py --build-tools "$BUILD_TOOLS" --apk "$APK" \
    --expected-signer "${QA_CERT_SHA256:?Missing stable QA fingerprint}" \
    --baseline "$OLD" --baseline-sha256 "${QA_BASELINE_SHA256:?Missing historical APK hash}" \
    | tee "$OUT/upgrade-identity.log"
  adb logcat -c
  bash scripts/historical_upgrade_smoke.sh "$OLD" "$APK" | tee "$OUT/historical-upgrade.log"
  adb logcat -d -s AndroidRuntime:E ActivityManager:E > "$OUT/historical-upgrade-logcat.log"
  if grep -E 'FATAL EXCEPTION|ANR in com.liquidglass.widgets' "$OUT/historical-upgrade-logcat.log"; then
    echo "Historical upgrade produced crash/ANR" >&2
    exit 1
  fi
else
  echo "HISTORICAL_UPGRADE=NOT_RUN (no historical run ID supplied)" | tee "$OUT/historical-upgrade.log"
fi
# Preserve the application's data when the historical path was selected.
bash scripts/emulator_smoke.sh "$APK" "$OUT" auto 35
# A historical install may already have completed onboarding. Never reset its state.
if [[ -z "${QA_BASELINE_RUN_ID:-}" ]]; then
  setup_args=(--screenshots "$OUT")
  if [[ "${QA_PERMISSION_JOURNEY:-false}" == true ]]; then
    setup_args+=(--permission-journey)
  fi
  if python3 scripts/hotfix_setup_smoke.py "${setup_args[@]}" 2>&1 | tee "$OUT/quick-setup.log"; then
    echo "- Quick setup interaction and persistence: **PASS**" >> /tmp/emu-summary.md
    if [[ "${QA_PERMISSION_JOURNEY:-false}" == true ]]; then
      grep -Fq "LOCATION_DIALOG=PASS API=$DEVICE_API " "$OUT/quick-setup.log"
      if [[ "$DEVICE_API" != 34 ]]; then
        grep -Fq "LOCATION_REVOKE=PASS API=$DEVICE_API " "$OUT/quick-setup.log"
      fi
      echo "- Location dialog and Settings return: **PASS** (API $DEVICE_API)" >> /tmp/emu-summary.md
    fi
  else
    {
      echo "- Quick setup interaction and persistence: **FAIL**"
      echo ""
      echo "**Top resumed activity:**"
      echo '```text'
      adb shell dumpsys activity activities 2>/dev/null | grep -E 'mResumedActivity|topResumedActivity|mCurrentFocus' | head -n 5 || true
      echo '```'
      echo "**Quick setup log tail:**"
      echo '```text'
      tail -n 25 "$OUT/quick-setup.log"
      echo '```'
    } >> /tmp/emu-summary.md
    exit 1
  fi
fi
# This is a separate stronger gate after the original UI smoke checks.
bash scripts/widget_host_smoke.sh "$TEST_APK" "$OUT" || {
  echo "- Bound host instrumentation: **FAIL** (see widget-host.log)" >> /tmp/emu-summary.md
  exit 1
}
echo "- Bound host instrumentation: **PASS** (35 bindings and resize updates; simultaneous duplicate clock)" >> /tmp/emu-summary.md
python3 scripts/widget_metrics.py "$OUT/widget-host.log" 1.0 | tee "$OUT/metrics.log" >> /tmp/emu-summary.md
if [[ "${GITHUB_ACTIONS:-}" == true && -z "${QA_BASELINE_RUN_ID:-}" && "${QA_PERMISSION_JOURNEY:-false}" != true ]]; then
  python3 scripts/large_type_qa.py "$OUT" "$TEST_APK" | tee "$OUT/large-type.log" >> /tmp/emu-summary.md
  python3 scripts/widget_metrics.py "$OUT/widget-host-large.log" 2.0 | tee "$OUT/metrics-large.log" >> /tmp/emu-summary.md
fi
echo "- $(tail -n 1 "$OUT/historical-upgrade.log")" >> /tmp/emu-summary.md
adb logcat -d -s AndroidRuntime:E ActivityManager:E > "$OUT/widget-host-logcat.log"
if grep -E 'FATAL EXCEPTION|ANR in com.liquidglass.widgets' "$OUT/widget-host-logcat.log"; then
  echo "- Post-host logcat: **FAIL** (crash/ANR)" >> /tmp/emu-summary.md
  exit 1
fi
echo "- Runtime page size: $PAGE_SIZE bytes (16 KB runtime only if 16384)" >> /tmp/emu-summary.md
# Seal the input binary and API, then verify the expected journey before reporting success.
printf 'CANDIDATE_SHA256=%s\nDEVICE_API=%s\nCOMPLETE_EMULATOR_QA=PASS\n' \
  "$CANDIDATE_SHA256" "$DEVICE_API" > "$OUT/qa-identity.log"
expected=fresh
if [[ -n "${QA_BASELINE_RUN_ID:-}" ]]; then
  expected="upgrade-${QA_BASELINE_SHA256,,}"
elif [[ "${QA_PERMISSION_JOURNEY:-false}" == true ]]; then
  expected=permission
fi
if ! measured="$(python3 scripts/verify_qa_evidence.py --classify --directory "$OUT" \
    --api "$DEVICE_API" --apk-sha256 "$CANDIDATE_SHA256")" || [[ "$measured" != "$expected" ]]; then
  rm -f "$OUT/qa-identity.log"
  echo "Expected $expected evidence for API $DEVICE_API" >&2
  exit 1
fi
echo "- Complete emulator QA: **PASS** ($measured)" >> /tmp/emu-summary.md

#!/usr/bin/env bash
set -euo pipefail
: "${GITHUB_REPOSITORY:?}"
: "${GITHUB_SHA:?}"
: "${QA_CERT_SHA256:?}"
: "${QA_TAG:?}"
: "${ANDROID_HOME:?}"
BUILD_TOOLS="$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -n 1)"
CHECKED_OUT_SHA="$(git rev-parse HEAD)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
# No user-controlled URLs or arbitrary repositories. Only successful dispatch
# runs of this workflow on the exact commit that is being tagged.
RUNS="$(gh api -X GET --paginate "repos/$GITHUB_REPOSITORY/actions/workflows/android-ci.yml/runs" \
  -f head_sha="$CHECKED_OUT_SHA" -f event=workflow_dispatch -f status=success -f per_page=100 \
  --jq '.workflow_runs[].id')"
if [[ "${REQUIRE_HISTORICAL_UPGRADE:-0}" == 1 ]]; then
  [[ "${QA_BASELINE_SHA256:-}" =~ ^[a-fA-F0-9]{64}$ ]] || {
    echo "Production requires the independently verified historical QA APK SHA-256." >&2
    exit 1
  }
fi
for run in $RUNS; do
  JOBS="$(gh api "repos/$GITHUB_REPOSITORY/actions/runs/$run/jobs?per_page=100" \
    --jq '.jobs[] | select(.conclusion == "success") | .name')"
  if ! grep -Fxq 'verify' <<<"$JOBS" || ! grep -Fxq 'emulator-smoke (34)' <<<"$JOBS" ||
     ! grep -Fxq 'emulator-smoke (35)' <<<"$JOBS" || ! grep -Fxq 'emulator-smoke (36)' <<<"$JOBS"; then
    continue
  fi
  mkdir -p "$TMP/$run"
  if ! gh run download "$run" -R "$GITHUB_REPOSITORY" -n liquid-glass-debug-artifacts -D "$TMP/$run"; then
    continue
  fi
  mapfile -t apks < <(find "$TMP/$run" -type f -name '*.apk')
  if [ "${#apks[@]}" -ne 1 ]; then
    continue
  fi
  if [[ "${REQUIRE_HISTORICAL_UPGRADE:-0}" == 1 ]]; then
    complete=1
    for api in 34 35 36; do
      evidence="$TMP/$run/api-$api"
      mkdir -p "$evidence"
      if ! gh run download "$run" -R "$GITHUB_REPOSITORY" -n "glasora-emulator-screenshots-api-$api" -D "$evidence" ||
         ! grep -Fxq "BASELINE_SHA256_OK ${QA_BASELINE_SHA256,,}" "$evidence/upgrade-identity.log" ||
         ! grep -Eq '^UPGRADE_IDENTITY_OK [0-9]+ -> [0-9]+$' "$evidence/upgrade-identity.log" ||
         ! grep -q '^HISTORICAL_UPGRADE=PASS' "$evidence/historical-upgrade.log" ||
         ! grep -q '^INSTRUMENTATION_CODE: -1' "$evidence/widget-host.log" ||
         ! grep -q '^INSTRUMENTATION_RESULT: widget_host_rendered=35' "$evidence/widget-host.log" ||
         ! grep -q '^INSTRUMENTATION_RESULT: widget_host_resized=35' "$evidence/widget-host.log" ||
         ! grep -q '^INSTRUMENTATION_RESULT: widget_host_duplicate=1' "$evidence/widget-host.log"; then
        complete=0
        break
      fi
    done
    [[ "$complete" == 1 ]] || continue
  fi
  if python3 scripts/verify_qa_apk.py --build-tools "$BUILD_TOOLS" --apk "${apks[0]}" \
      --expected-signer "$QA_CERT_SHA256" --tag "$QA_TAG"; then
    echo "QA_MATRIX_GATE=PASS (stable-signed APK, API 34/35/36, exact commit, run $run)"
    exit 0
  fi
done
echo "QA_MATRIX_GATE=FAIL: run the full manual emulator matrix with stable QA signing on this exact commit first." >&2
exit 1

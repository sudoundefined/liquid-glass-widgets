#!/usr/bin/env bash
set -euo pipefail
: "${GITHUB_REPOSITORY:?}"
: "${GITHUB_SHA:?}"
: "${QA_CERT_SHA256:?}"
: "${QA_TAG:?}"
: "${ANDROID_HOME:?}"
BUILD_TOOLS="$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -n 1)"
CHECKED_OUT_SHA="$(git rev-parse HEAD)"
[[ "$CHECKED_OUT_SHA" == "$(git rev-parse "$GITHUB_SHA^{commit}")" ]] || {
  echo "Checked-out source does not match workflow commit" >&2
  exit 1
}
if [[ -n "${QA_EXPECTED_APK_SHA256:-}" && ! "$QA_EXPECTED_APK_SHA256" =~ ^[a-fA-F0-9]{64}$ ]]; then
  echo "Expected candidate APK SHA-256 is malformed" >&2
  exit 1
fi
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
# A complete lane must come from one successful dispatch. Group only by APK bytes.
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
  APK_SHA256="$(sha256sum "${apks[0]}" | awk '{print $1}')"
  # Publishing a newly built APK is allowed only when its bytes match those tested.
  if [[ -n "${QA_EXPECTED_APK_SHA256:-}" &&
        "$APK_SHA256" != "${QA_EXPECTED_APK_SHA256,,}" ]]; then
    echo "Run $run tested a different APK digest; skipping." >&2
    continue
  fi
  lane=""
  complete=1
  for api in 34 35 36; do
    evidence="$TMP/$run/api-$api"
    mkdir -p "$evidence"
    args=(--directory "$evidence" --apk-sha256 "$APK_SHA256" --api "$api")
    if [[ "${REQUIRE_HISTORICAL_UPGRADE:-0}" == 1 ]]; then
      args+=(--baseline-sha256 "$QA_BASELINE_SHA256")
    fi
    if ! gh run download "$run" -R "$GITHUB_REPOSITORY" -n "glasora-emulator-screenshots-api-$api" -D "$evidence" ||
       ! kind="$(python3 scripts/verify_qa_evidence.py --classify "${args[@]}")"; then
      complete=0
      break
    fi
    if [[ -n "$lane" && "$lane" != "$kind" ]]; then
      complete=0
      break
    fi
    lane="$kind"
  done
  [[ "$complete" == 1 ]] || continue
  if python3 scripts/verify_qa_apk.py --build-tools "$BUILD_TOOLS" --apk "${apks[0]}" \
      --expected-signer "$QA_CERT_SHA256" --tag "$QA_TAG"; then
    case "$lane" in
      fresh|permission) ;;
      upgrade-*) lane=upgrade ;;
      *) continue ;;
    esac
    group="$TMP/by-digest/$APK_SHA256"
    mkdir -p "$group"
    echo "$run" > "$group/$lane"
    echo "QA evidence: $lane run=$run sha256=$APK_SHA256"
    [[ -s "$group/fresh" && -s "$group/permission" && -s "$group/upgrade" ]] || continue
    [[ "$(sort -u "$group"/{fresh,permission,upgrade} | wc -l)" -eq 3 ]] || continue
    if [[ -n "${QA_VERIFIED_APK_OUT:-}" ]]; then
      cp -- "${apks[0]}" "$QA_VERIFIED_APK_OUT"
      [[ "$(sha256sum "$QA_VERIFIED_APK_OUT" | awk '{print $1}')" == "$APK_SHA256" ]]
    fi
    echo "QA_MATRIX_GATE=PASS (stable-signed APK, API 34/35/36, exact commit, fresh $(cat "$group/fresh"), permission $(cat "$group/permission"), upgrade $(cat "$group/upgrade"), SHA-256 $APK_SHA256)"
    exit 0
  fi
done
echo "QA_MATRIX_GATE=FAIL: need fresh, permission and historical upgrade runs for the same stable QA APK and commit." >&2
exit 1

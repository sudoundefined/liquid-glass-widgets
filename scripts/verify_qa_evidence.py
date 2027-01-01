#!/usr/bin/env python3
"""Validate exact-APK emulator evidence. The CI run must independently be trusted."""
import argparse
import re
import sys
from pathlib import Path

from verify_qa_apk import normalize_fingerprint


def claims(path, prefix):
    return [line for line in path.read_text(encoding="utf-8").splitlines()
            if line.startswith(prefix)]


def require_one(path, prefix, expected):
    if claims(path, prefix) != [expected]:
        raise ValueError(f"{path.name}: missing, contradictory or incorrect {prefix} evidence")


def verify(directory, apk_sha, api, baseline_sha=None):
    apk_sha = normalize_fingerprint(apk_sha)
    if api not in (34, 35, 36):
        raise ValueError("Unsupported QA matrix API")
    identity = directory / "qa-identity.log"
    require_one(identity, "CANDIDATE_SHA256=", f"CANDIDATE_SHA256={apk_sha}")
    require_one(identity, "DEVICE_API=", f"DEVICE_API={api}")
    require_one(identity, "COMPLETE_EMULATOR_QA=", "COMPLETE_EMULATOR_QA=PASS")

    page = claims(directory / "runtime-page-size.log", "RUNTIME_PAGE_SIZE=")
    if page not in (["RUNTIME_PAGE_SIZE=4096"], ["RUNTIME_PAGE_SIZE=16384"]):
        raise ValueError("Missing or invalid runtime page size")

    host = directory / "widget-host.log"
    for prefix, expected in (
        ("INSTRUMENTATION_CODE:", "-1"),
        ("INSTRUMENTATION_RESULT: widget_host_previews=", "35"),
        ("INSTRUMENTATION_RESULT: widget_host_rendered=", "35"),
        ("INSTRUMENTATION_RESULT: widget_host_resized=", "35"),
        ("INSTRUMENTATION_RESULT: widget_host_duplicate=", "1"),
    ):
        separator = " " if prefix.endswith(":") else ""
        require_one(host, prefix, prefix + separator + expected)
    if baseline_sha is not None:
        upgrade = directory / "upgrade-identity.log"
        require_one(upgrade, "BASELINE_SHA256_OK", "BASELINE_SHA256_OK " + normalize_fingerprint(baseline_sha))
        versions = claims(upgrade, "UPGRADE_IDENTITY_OK")
        match = re.fullmatch(r"UPGRADE_IDENTITY_OK (\d+) -> (\d+)", versions[0]) if len(versions) == 1 else None
        if not match or int(match[1]) >= int(match[2]):
            raise ValueError("Historical upgrade did not use an older version")
        require_one(directory / "historical-upgrade.log", "HISTORICAL_UPGRADE=",
                    "HISTORICAL_UPGRADE=PASS (lower versionCode, stable signer, private-data probe retained)")


def classify(directory, apk_sha, api, baseline_sha=None):
    """Classify one complete lane from evidence, never from a run name."""
    verify(directory, apk_sha, api)
    history = directory / "historical-upgrade.log"
    setup = directory / "quick-setup.log"
    upgrade = directory / "upgrade-identity.log"
    if upgrade.exists():
        if setup.exists():
            raise ValueError("Mixed setup and upgrade evidence")
        hashes = claims(upgrade, "BASELINE_SHA256_OK ")
        if len(hashes) != 1:
            raise ValueError("Missing or ambiguous upgrade identity")
        old = normalize_fingerprint(hashes[0].split(" ", 1)[1])
        if old == normalize_fingerprint(apk_sha):
            raise ValueError("Upgrade baseline matches candidate")
        verify(directory, apk_sha, api, baseline_sha or old)
        return "upgrade-" + old

    require_one(history, "HISTORICAL_UPGRADE=",
                "HISTORICAL_UPGRADE=NOT_RUN (no historical run ID supplied)")
    require_one(setup, "HOTFIX_SETUP=", "HOTFIX_SETUP=PASS (selection, forward/back, finish, persisted material, relaunch, permissions entry)")
    if not claims(setup, "LOCATION_"):
        return "fresh"
    expected = [f"LOCATION_DIALOG=PASS API={api} granted={api != 34} settings_return=PASS"]
    if api != 34:
        expected.append(f"LOCATION_REVOKE=PASS API={api} cold_relaunch=PASS")
    if claims(setup, "LOCATION_") != expected:
        raise ValueError("Missing, conflicting or incorrect permission journey evidence")
    return "permission"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--directory", required=True, type=Path)
    parser.add_argument("--apk-sha256", required=True)
    parser.add_argument("--api", required=True, type=int)
    parser.add_argument("--baseline-sha256")
    parser.add_argument("--classify", action="store_true")
    parser.add_argument("--require-16k", action="store_true")
    args = parser.parse_args()
    try:
        if args.require_16k:
            require_one(args.directory / "runtime-page-size.log", "RUNTIME_PAGE_SIZE=", "RUNTIME_PAGE_SIZE=16384")
        if args.classify:
            print(classify(args.directory, args.apk_sha256, args.api, args.baseline_sha256))
            return 0
        verify(args.directory, args.apk_sha256, args.api, args.baseline_sha256)
    except (OSError, ValueError) as exc:
        print(f"QA evidence rejected: {exc}", file=sys.stderr)
        return 1
    print(f"QA_EVIDENCE_OK API {args.api}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

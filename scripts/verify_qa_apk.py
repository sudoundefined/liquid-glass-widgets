#!/usr/bin/env python3
"""Fail-closed APK identity/signing checks for QA builds and upgrade tests."""
import argparse
import hashlib
import pathlib
import re
import subprocess
import sys


def normalize_fingerprint(value):
    value = value.strip().replace(":", "").lower()
    if not re.fullmatch(r"[0-9a-f]{64}", value):
        raise ValueError("Expected a SHA-256 fingerprint (64 hex digits)")
    return value


def signer_fingerprint(output):
    """Support numbered and scheme-specific apksigner print-certs formats.

    Never interpret the source-stamp certificate or the public-key digest as
    the application's certificate. Repeated identical scheme signers are OK.
    Multiple/distinct signers or missing data are not supported for QA.
    """
    signer_counts = re.findall(r"^[ \t]*Number of signers:\s*(\d+)\s*$", output, re.M)
    if any(int(count) != 1 for count in signer_counts):
        raise ValueError("QA APK must have exactly one signer")
    matches = re.findall(
        r"^[ \t]*(?:Signer #(?P<index>\d+)|V[123](?:\.1)? Signer(?: #(?P<scheme_index>\d+))?)"
        r":? certificate SHA-256 digest:\s*(?P<digest>[0-9a-fA-F:]+)\s*$",
        output, re.M,
    )
    if any((index or scheme_index or "1") != "1" for index, scheme_index, _ in matches):
        raise ValueError("QA APK has an unexpected second signer")
    fingerprints = {normalize_fingerprint(digest) for _, _, digest in matches}
    if len(fingerprints) != 1:
        raise ValueError("Missing or ambiguous APK signer certificate fingerprint")
    return fingerprints.pop()


def apk_identity(badging):
    match = re.search(
        r"^package: name='([^']+)' versionCode='(\d+)' versionName='([^']*)'",
        badging, re.M,
    )
    if not match:
        raise ValueError("Could not identify package/version from aapt2")
    package, code, version = match.groups()
    return package, int(code), version


def output(*args):
    return subprocess.check_output(args, text=True, stderr=subprocess.STDOUT)


def inspect(apk, build_tools):
    if not apk.is_file():
        raise ValueError(f"APK missing: {apk}")
    signer = signer_fingerprint(output(str(build_tools / "apksigner"), "verify",
                                        "--verbose", "--print-certs", str(apk)))
    identity = apk_identity(output(str(build_tools / "aapt2"), "dump", "badging", str(apk)))
    if identity[0] != "com.liquidglass.widgets":
        raise ValueError("Unexpected APK application ID")
    return signer, identity


def file_hash(path):
    with path.open("rb") as stream:
        digest = hashlib.sha256()
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
        return digest.hexdigest()


def verify_upgrade(old, new, baseline_sha, expected_signer):
    old_signer, old_identity = old
    new_signer, new_identity = new
    expected_signer = normalize_fingerprint(expected_signer)
    if old_signer != expected_signer or new_signer != expected_signer:
        raise ValueError("Historical and candidate APKs must use the configured stable QA signer")
    if old_identity[0] != new_identity[0] or old_identity[1] >= new_identity[1]:
        raise ValueError("Upgrade requires the same package and a strictly older versionCode")
    # The input hash has already been compared against the downloaded file.
    normalize_fingerprint(baseline_sha)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--build-tools", required=True, type=pathlib.Path)
    parser.add_argument("--apk", required=True, type=pathlib.Path)
    parser.add_argument("--expected-signer", required=True)
    parser.add_argument("--tag", help="If publishing, require tag v<versionName>-qa<number>")
    parser.add_argument("--baseline", type=pathlib.Path)
    parser.add_argument("--baseline-sha256")
    args = parser.parse_args()
    try:
        candidate = inspect(args.apk, args.build_tools)
        expected = normalize_fingerprint(args.expected_signer)
        if candidate[0] != expected:
            raise ValueError("QA certificate mismatch")
        if args.tag and not re.fullmatch(
                r"v" + re.escape(candidate[1][2]) + r"-qa[1-9][0-9]*", args.tag):
            raise ValueError("QA tag does not match APK versionName")
        if bool(args.baseline) != bool(args.baseline_sha256):
            raise ValueError("Historical APK and expected SHA-256 must be supplied together")
        if args.baseline:
            if file_hash(args.baseline) != normalize_fingerprint(args.baseline_sha256):
                raise ValueError("Historical APK SHA-256 mismatch")
            previous = inspect(args.baseline, args.build_tools)
            verify_upgrade(previous, candidate, args.baseline_sha256, expected)
            print(f"UPGRADE_IDENTITY_OK {previous[1][1]} -> {candidate[1][1]}")
            print(f"BASELINE_SHA256_OK {normalize_fingerprint(args.baseline_sha256)}")
        print(f"QA_CERT_OK {candidate[0]}")
        print(f"APK_IDENTITY_OK {candidate[1][0]} {candidate[1][1]} {candidate[1][2]}")
    except (ValueError, OSError, subprocess.CalledProcessError) as exc:
        print(f"QA verification failed: {exc}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())

#!/usr/bin/env python3
"""Verify a base manifest dumped by bundletool; this is not a runtime test."""
import argparse
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET

A = "{http://schemas.android.com/apk/res/android}"
PKG = "com.liquidglass.widgets"
ROOT = Path(__file__).resolve().parents[1]


def verify_manifest(xml_text, registry, version, code):
    root = ET.fromstring(xml_text)
    app = root.find("application")
    sdk = root.find("uses-sdk")
    if root.get("package") != PKG or root.get(A + "versionName") != version or root.get(A + "versionCode") != str(code):
        raise ValueError("Unexpected release package/version")
    if sdk is None or sdk.get(A+"minSdkVersion") != "34" or sdk.get(A+"targetSdkVersion") != "36":
        raise ValueError("Unexpected release SDK levels")
    if app is None or app.get(A+"debuggable","false") != "false" or app.get(A+"testOnly","false") != "false":
        raise ValueError("Release must not be debuggable or test-only")
    if app.get(A+"usesCleartextTraffic") != "false":
        raise ValueError("Release must disable cleartext traffic")
    perms = {p.get(A+"name") for p in root.findall("uses-permission")}
    if perms & {"android.permission.ACCESS_FINE_LOCATION","android.permission.QUERY_ALL_PACKAGES",
                "android.permission.ACCESS_BACKGROUND_LOCATION"}:
        raise ValueError("Unexpected sensitive permission")
    expected = {w["provider"] for w in registry["widgets"]}
    found = [r.get(A+"name","").removeprefix(".").removeprefix(PKG+".")
             for r in app.findall("receiver")
             if any(m.get(A+"name") == "android.appwidget.provider" for m in r.findall("meta-data"))]
    if len(expected) != 35 or len(found) != 35 or set(found) != expected:
        raise ValueError("Release widget-provider parity mismatch")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("manifest", type=Path)
    parser.add_argument("--gradle", type=Path, default=ROOT/"app/build.gradle.kts")
    parser.add_argument("--registry", type=Path, default=ROOT/"registry/widget-parity-manifest.json")
    args = parser.parse_args()
    try:
        gradle = args.gradle.read_text()
        version = re.search(r'^\s*versionName = "([^"]+)"', gradle, re.M).group(1)
        code = int(re.search(r'^\s*versionCode = (\d+)', gradle, re.M).group(1))
        verify_manifest(args.manifest.read_text(), json.loads(args.registry.read_text()), version, code)
    except (ValueError, OSError, ET.ParseError, AttributeError, KeyError) as e:
        parser.exit(1, f"Release manifest verification failed: {e}\n")
    print("PRODUCTION_MANIFEST=PASS (package/version/SDK/security/35 providers)")


if __name__ == "__main__":
    main()

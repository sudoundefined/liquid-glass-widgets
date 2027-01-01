#!/usr/bin/env python3
"""Opt-in acceptance check for a fresh debug install on a disposable emulator.

Advances onboarding and verifies the saved material. Never clears app data,
approves launcher prompts or logs preference values. Explicit --permission-journey
also tests one location prompt on fresh hosted emulator jobs only.
"""
import argparse
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

from verify_upgrade_preferences import parse

PKG = "com.liquidglass.widgets"
ACTIVITY = PKG + "/.studio.MainActivity"


def adb(*args):
    return subprocess.check_output(["adb", *args], timeout=25)


def find(xml, label):
    for node in ET.fromstring(xml).iter("node"):
        if node.get("package") != PKG or node.get("enabled") != "true":
            continue
        if label not in (node.get("text"), node.get("content-desc")):
            continue
        bounds = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if bounds:
            x, y, right, bottom = map(int, bounds.groups())
            if right > x and bottom > y:
                return ((x + right) // 2, (y + bottom) // 2)
    return None


def locate(label, scroll=False):
    for attempt in range(5):
        data = adb("exec-out", "uiautomator", "dump", "/dev/tty")
        start, end = data.find(b"<hierarchy"), data.find(b"</hierarchy>")
        if 0 <= start < end:
            xml = data[start:end+len(b"</hierarchy>")]
            point = find(xml, label)
            if point:
                return point
            if scroll and attempt > 0 and find(xml, "Set up permissions"):
                bounds = re.findall(rb'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml)
                w = max(int(v[2]) for v in bounds)
                h = max(int(v[3]) for v in bounds)
                adb("shell", "input", "swipe", str(w//2), str(h*7//10), str(w//2), str(h*4//10), "380")
        time.sleep(0.5)
    raise RuntimeError("Expected visible Glascend control: " + label)


def tap(label, scroll=False):
    x, y = locate(label, scroll)
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(0.6)


def capture_foreground():
    activity = adb("shell", "dumpsys", "activity", "activities")
    top = next((line for line in activity.splitlines()
                if b"topResumedActivity" in line or b"mResumedActivity" in line), b"")
    if PKG.encode() + b"/" not in top:
        raise RuntimeError("Glascend is not the foreground activity")
    png = adb("exec-out", "screencap", "-p")
    if not png.startswith(b"\x89PNG\r\n\x1a\n") or b"IEND" not in png[-12:]:
        raise RuntimeError("Invalid emulator screenshot")
    return png


def main():
    if adb("shell", "getprop", "ro.kernel.qemu").strip() != b"1":
        raise SystemExit("Use a disposable emulator with a fresh debug install.")
    if not adb("shell", "run-as", PKG, "id").startswith(b"uid="):
        raise SystemExit("Expected a debuggable installation.")
    parser = argparse.ArgumentParser()
    parser.add_argument("--screenshots", type=Path)
    parser.add_argument("--permission-journey", action="store_true")
    args = parser.parse_args()
    out = args.screenshots
    if args.permission_journey:
        import permission_journey
        permission_journey.require_disposable(adb)

    def capture(name):
        if out is None:
            return
        png = capture_foreground()
        out.mkdir(parents=True, exist_ok=True)
        (out / ("setup_" + name + ".png")).write_bytes(png)

    adb("shell", "am", "start", "-W", "-n", ACTIVITY)
    locate("Quick setup · 1 of 4")
    tap("Smoked", scroll=True)
    tap("Set up permissions")
    locate("Quick setup · 2 of 4")
    locate("Approximate location")
    capture("02_permissions")
    if args.permission_journey:
        permission_journey.exercise(adb, tap, locate, capture)
    tap("Continue")
    locate("Quick setup · 3 of 4")
    locate("Place your first widget")
    capture("03_starters")
    tap("Back")
    locate("Quick setup · 2 of 4")
    tap("Continue")
    locate("Quick setup · 3 of 4")
    tap("Continue")
    locate("Quick setup · 4 of 4")
    capture("04_ready")
    tap("Open dashboard")
    locate("Settings")
    capture("05_home")
    if out is not None:
        tap("Widgets")
        locate("Widget Library")
        capture("06_library")
    raw = adb("exec-out", "run-as", PKG, "cat", "files/datastore/liquid_glass_prefs.preferences_pb")
    values = parse(raw)
    if values["studio_ui_prefs"].get("onboardingDone") is not True or values["glass_config"].get("glassMaterial") != "SMOKED":
        raise RuntimeError("Onboarding did not persist its material and completion together")
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-W", "-n", ACTIVITY)
    tap("Settings")
    tap("Permissions")
    locate("Approximate location")
    capture("07_access_settings")
    if args.permission_journey:
        permission_journey.verify_relaunch(adb, tap, locate, capture)
    print("HOTFIX_SETUP=PASS (selection, forward/back, finish, persisted material, relaunch, permissions entry)")


if __name__ == "__main__":
    main()

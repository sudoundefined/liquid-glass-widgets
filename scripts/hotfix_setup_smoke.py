#!/usr/bin/env python3
"""Opt-in acceptance check for a fresh debug install on a disposable emulator.

Advances onboarding and verifies the saved material. Never clears app data,
changes system permissions, approves launcher prompts or logs preference values.
"""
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


def main():
    if adb("shell", "getprop", "ro.kernel.qemu").strip() != b"1":
        raise SystemExit("Use a disposable emulator with a fresh debug install.")
    if not adb("shell", "run-as", PKG, "id").startswith(b"uid="):
        raise SystemExit("Expected a debuggable installation.")
    adb("shell", "am", "start", "-W", "-n", ACTIVITY)
    locate("Quick setup · 1 of 4")
    tap("Smoked", scroll=True)
    tap("Set up permissions")
    locate("Quick setup · 2 of 4")
    locate("Approximate location")
    tap("Continue")
    locate("Quick setup · 3 of 4")
    locate("Place your first widget")
    tap("Back")
    locate("Quick setup · 2 of 4")
    tap("Continue")
    locate("Quick setup · 3 of 4")
    tap("Continue")
    locate("Quick setup · 4 of 4")
    tap("Open dashboard")
    locate("Settings")
    raw = adb("exec-out", "run-as", PKG, "cat", "files/datastore/liquid_glass_prefs.preferences_pb")
    values = parse(raw)
    if values["studio_ui_prefs"].get("onboardingDone") is not True or values["glass_config"].get("glassMaterial") != "SMOKED":
        raise RuntimeError("Onboarding did not persist its material and completion together")
    adb("shell", "am", "force-stop", PKG)
    adb("shell", "am", "start", "-W", "-n", ACTIVITY)
    tap("Settings")
    tap("Permissions")
    locate("Approximate location")
    print("HOTFIX_SETUP=PASS (selection, forward/back, finish, persisted material, relaunch, permissions entry)")


if __name__ == "__main__":
    main()

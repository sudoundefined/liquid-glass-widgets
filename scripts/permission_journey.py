"""Exercise one genuine Android prompt on a disposable, English-language CI emulator.

The normal smoke path remains permission-free. Never click by button text alone,
never grant background, precise, Bluetooth or activity access, and never clear data.
"""
import os
import re
import time
import xml.etree.ElementTree as ET

APP = "com.liquidglass.widgets"
CONTROLLERS = {"com.android.permissioncontroller", "com.google.android.permissioncontroller"}
COARSE = "ACCESS_COARSE_LOCATION"
OTHER = ("ACCESS_FINE_LOCATION", "ACCESS_BACKGROUND_LOCATION", "BLUETOOTH_CONNECT", "ACTIVITY_RECOGNITION")


def require_disposable(adb):
    if os.getenv("GITHUB_ACTIONS") != "true" or os.getenv("QA_BASELINE_RUN_ID"):
        raise RuntimeError("Permission journey requires fresh GitHub Actions QA")
    if adb("shell", "getprop", "ro.kernel.qemu").strip() != b"1":
        raise RuntimeError("Permission journey requires an emulator")
    if not adb("shell", "run-as", APP, "id").startswith(b"uid="):
        raise RuntimeError("Expected the Glascend debug app")
    api = adb("shell", "getprop", "ro.build.version.sdk").decode().strip()
    if api not in {"34", "35", "36"}:
        raise RuntimeError("Unsupported test image")
    return api


def assert_permissions(adb, allowed):
    dump = adb("shell", "dumpsys", "package", APP).decode(errors="replace")
    if "Package [" + APP + "]" not in dump:
        raise RuntimeError("Glascend package missing")
    states = dict(re.findall(r"android\.permission\.([A-Z_]+): granted=(true|false)", dump))
    # Fresh installs can omit a never-requested permission from the runtime grant table.
    # Require the package's own declaration and a readable user state in that case.
    if COARSE not in states and "android.permission." + COARSE in dump and "User 0:" in dump:
        states[COARSE] = "false"
    if states.get(COARSE) != ("true" if allowed else "false"):
        raise RuntimeError("Unexpected approximate location grant")
    if any(states.get(p) == "true" for p in OTHER):
        raise RuntimeError("Unexpected additional permission")


def location_button(xml, allow):
    """Require a single visible system action for Glascend's location prompt."""
    nodes = list(ET.fromstring(xml).iter("node"))
    owners = {node.get("package") for node in nodes} & CONTROLLERS
    if len(owners) != 1:
        return None
    package = owners.pop()
    prompt = " ".join(n.get("text", "") for n in nodes if n.get("package") == package).lower()
    if "glascend" not in prompt or "location" not in prompt:
        return None
    action = "permission_allow_foreground_only_button" if allow else "permission_deny_button"
    matches = [n for n in nodes if n.get("package") == package
               and n.get("resource-id") in {owner + ":id/" + action for owner in CONTROLLERS}
               and n.get("enabled") == "true" and n.get("clickable") == "true"]
    if len(matches) != 1:
        return None
    bounds = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", matches[0].get("bounds", ""))
    if not bounds:
        return None
    l, t, r, b = map(int, bounds.groups())
    if r > l and b > t:
        return package, str((l + r) // 2), str((t + b) // 2)
    return None


def handle_prompt(adb, allow):
    for _ in range(4):
        data = adb("exec-out", "uiautomator", "dump", "/dev/tty")
        start, end = data.find(b"<hierarchy"), data.find(b"</hierarchy>")
        if 0 <= start < end:
            target = location_button(data[start:end + len(b"</hierarchy>")], allow)
            if target:
                package, x, y = target
                windows = adb("shell", "dumpsys", "window").decode(errors="replace")
                focus = [line.strip() for line in windows.splitlines() if "mCurrentFocus=" in line]
                active = list(dict.fromkeys(line for line in focus if not line.endswith("=null")))
                if active:
                    if len(active) != 1 or package + "/" not in active[0]:
                        raise RuntimeError(f"Permission controller lost focus: {focus!r}")
                    adb("shell", "input", "tap", x, y)
                    return
        time.sleep(0.5)
    raise RuntimeError("No unambiguous Glascend location dialog. No system action taken.")


def exercise(adb, tap, locate, capture):
    """Run inside setup step 2 after confirming the ordinary skip path is available."""
    api = require_disposable(adb)
    assert_permissions(adb, False)
    allow = api != "34"
    tap("Allow · Approximate location")
    handle_prompt(adb, allow)
    expected = ("Manage" if allow else "Settings") + " · Approximate location"
    locate(expected)
    assert_permissions(adb, allow)
    capture("02_location_" + ("granted" if allow else "denied"))
    tap(expected)
    for _ in range(8):
        windows = adb("shell", "dumpsys", "window").decode(errors="replace")
        if any("mCurrentFocus=" in line and "com.android.settings/" in line for line in windows.splitlines()):
            break
        time.sleep(0.5)
    else:
        raise RuntimeError("App details did not open in Android Settings")
    adb("shell", "input", "keyevent", "KEYCODE_BACK")
    locate("Quick setup · 2 of 4")
    locate(expected)
    assert_permissions(adb, allow)
    print(f"LOCATION_DIALOG=PASS API={api} granted={allow} settings_return=PASS")


def verify_relaunch(adb, tap, locate, capture):
    api = require_disposable(adb)
    if api == "34":
        assert_permissions(adb, False)
        return
    locate("Manage · Approximate location")
    assert_permissions(adb, True)
    adb("shell", "am", "force-stop", APP)
    adb("shell", "pm", "revoke", APP, "android.permission." + COARSE)
    assert_permissions(adb, False)
    adb("shell", "am", "start", "-W", "-n", APP + "/.studio.MainActivity")
    tap("Settings")
    tap("Permissions")
    locate("Allow · Approximate location")
    capture("08_location_revoked")
    print(f"LOCATION_REVOKE=PASS API={api} cold_relaunch=PASS")

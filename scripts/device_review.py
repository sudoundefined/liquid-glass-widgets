"""Print a redacted, read-only QA snapshot for one authorized Android 14–16 device."""
import argparse
import json
import re
import subprocess
import sys

APP = "com.liquidglass.widgets"


def summarize(package, features, battery, services, sdk, pages, scale, emulator):
    if f"Package [{APP}]" not in package:
        raise ValueError("Glascend package unavailable on this device")
    code = re.search(r"\bversionCode=(\d+)", package)
    if not code or sdk not in ("34", "35", "36") or pages not in ("4096", "16384"):
        raise ValueError("Expected Glascend on API 34–36 and a readable page size")
    if not re.fullmatch(r"\d+(\.\d+)?", scale):
        raise ValueError("Unreadable font scale")
    status = re.search(r"^\s*status:\s*(\d+)\s*$", battery, re.M)
    battery_states = {"2": "charging", "3": "discharging", "4": "not charging", "5": "full"}
    # Without a runtime permission record an unrequested permission may be absent.
    # Never infer denial from missing data.
    grants = dict(re.findall(r"android\.permission\.([A-Z_]+): granted=(true|false)", package))
    def grant(name):
        return {"true": "granted", "false": "off"}.get(grants.get(name), "unknown")

    flags = set(features.splitlines())
    if "feature:android.hardware.touchscreen" not in flags and "feature:android.hardware.type.pc" not in flags:
        raise ValueError("Expected readable device features on a test phone or tablet")
    if not services or "exception" in services.lower():
        raise ValueError("Accessibility service state unavailable")
    return {
        "version_code": int(code[1]), "api": int(sdk), "page_bytes": int(pages),
        "emulator_property": emulator == "1", "font_scale": float(scale),
        "talkback_service_listed": any("talkback" in service.lower() for service in services.split(":")),
        "step_counter_feature": "feature:android.hardware.sensor.stepcounter" in flags,
        "bluetooth_feature": bool(flags & {"feature:android.hardware.bluetooth", "feature:android.hardware.bluetooth_le"}),
        "approximate_location": grant("ACCESS_COARSE_LOCATION"),
        "activity": grant("ACTIVITY_RECOGNITION"), "bluetooth_connect": grant("BLUETOOTH_CONNECT"),
        "battery_status": battery_states.get(status[1] if status else "", "unknown")
    }


def read(adb):
    user = adb("am", "get-current-user")
    if not user.isdigit():
        raise ValueError("Cannot identify active Android user")
    package = adb("dumpsys", "package", APP)
    # Scope grants to the foreground Android profile, never a work profile or a second user.
    sections = re.split(r"^\s*User (\d+):", package, flags=re.M)
    profiles = dict(zip(sections[1::2], sections[2::2]))
    if not profiles.get(user) or not re.search(r"\binstalled=true\b", profiles[user].splitlines()[0]):
        raise ValueError("Glascend unavailable for the current user")
    package = sections[0] + "\n" + profiles[user]
    return summarize(package, adb("pm", "list", "features"), adb("dumpsys", "battery"),
                     adb("settings", "--user", user, "get", "secure", "enabled_accessibility_services"),
                     adb("getprop", "ro.build.version.sdk"), adb("getconf", "PAGE_SIZE"),
                     adb("settings", "--user", user, "get", "system", "font_scale"),
                     adb("getprop", "ro.kernel.qemu"))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--expected-code", required=True, type=int)
    parser.add_argument("--require-16k", action="store_true")
    args = parser.parse_args()

    def adb(*command):
        return subprocess.check_output(["adb", "shell", *command], text=True, timeout=25,
                                       stderr=subprocess.DEVNULL).strip()

    try:
        result = read(adb)
    except (OSError, subprocess.SubprocessError, ValueError) as exc:
        print(str(exc) if isinstance(exc, ValueError) else "ADB failed. Select one authorized test device.", file=sys.stderr)
        return 1
    print(json.dumps(result, indent=2))
    if result["version_code"] != args.expected_code:
        print("Installed version code does not match the candidate", file=sys.stderr)
        return 1
    if args.require_16k and result["page_bytes"] != 16384:
        print("A 16 KB runtime is required for this check", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())

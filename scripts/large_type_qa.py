"""After fresh setup, measure cold activity starts and check 2x navigation on hosted emulators."""
import os
from pathlib import Path
import re
from statistics import median
import subprocess
import sys
import time

from hotfix_setup_smoke import ACTIVITY, PKG, adb, capture_foreground, locate, tap
from permission_journey import require_disposable


def cold_ms(output):
    def field(key):
        values = re.findall("^" + key + r":\s*([^\r\n]+)", output, re.M)
        if len(values) != 1:
            raise ValueError("Missing or ambiguous launch metric " + key)
        return values[0].strip()
    if field("Status") != "ok" or field("LaunchState") != "COLD":
        raise ValueError("Expected successful cold start")
    ms = int(field("TotalTime"))
    if ms <= 0:
        raise ValueError("Missing elapsed time")
    return ms


def set_scale(value):
    adb("shell", "settings", "put", "system", "font_scale", value)
    time.sleep(2)
    if float(adb("shell", "settings", "get", "system", "font_scale")) != float(value):
        raise RuntimeError("Font scale change failed")


def launch():
    adb("shell", "am", "force-stop", PKG)
    result = adb("shell", "am", "start", "-W", "-n", ACTIVITY).decode()
    locate("Settings")
    return cold_ms(result)


def run(out, test_apk):
    require_disposable(adb)
    if os.getenv("QA_PERMISSION_JOURNEY") == "true":
        raise RuntimeError("Use only the fresh setup lane")
    original = adb("shell", "settings", "get", "system", "font_scale").decode().strip()
    if original not in ("1", "1.0"):
        raise RuntimeError("Expected standard font before measurements")
    times = [launch() for _ in range(3)]
    print(f"- Debug Home cold activity starts (ms) {times}, median {median(times)}", flush=True)
    try:
        set_scale("2.0")
        launch()
        locate("Themes")
        locate("Settings")
        (out / "large_home.png").write_bytes(capture_foreground())
        tap("Widgets")
        locate("Widget Library")
        (out / "large_library.png").write_bytes(capture_foreground())
        tap("Home")
        locate("Settings")
        tap("Settings")
        tap("Permissions")
        locate("Approximate location")
        (out / "large_permissions.png").write_bytes(capture_foreground())
        subprocess.run(["bash", "scripts/widget_host_smoke.sh", test_apk, str(out / "large")],
                       stdout=sys.stderr, check=True)
        (out / "large/widget-host.log").replace(out / "widget-host-large.log")
    finally:
        set_scale(original)


if __name__ == "__main__":
    run(Path(sys.argv[1]), sys.argv[2])

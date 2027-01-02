"""Check a live app window and process before smoke screenshots. Never relaunch or tap."""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET


def visible(data, package):
    start, end = data.find(b"<hierarchy"), data.find(b"</hierarchy>")
    if start < 0 or end < start:
        return False
    try:
        nodes = ET.fromstring(data[start:end + len(b"</hierarchy>")]).iter("node")
        return any(n.get("package") == package and (n.get("content-desc") or n.get("text"))
                   and n.get("enabled") == "true" for n in nodes)
    except ET.ParseError:
        return False


def shell(*args):
    return subprocess.check_output(["adb", *args], timeout=10)


def ready(package, adb=shell):
    pid = adb("shell", "pidof", package).strip()
    if not re.fullmatch(rb"[1-9][0-9]*", pid):
        return False
    if not visible(adb("exec-out", "uiautomator", "dump", "/dev/tty"), package):
        return False
    active = adb("shell", "dumpsys", "activity", "activities").splitlines()
    top = next((row for row in active if b"topResumedActivity" in row or b"mResumedActivity" in row), b"")
    return package.encode() + b"/" in top and adb("shell", "pidof", package).strip() == pid


if __name__ == "__main__":
    pkg = sys.argv[1]
    for _ in range(5):
        try:
            if ready(pkg):
                sys.exit(0)
        except subprocess.SubprocessError:
            pass
        time.sleep(1)
    sys.exit("Missing live Glascend UI after bounded retries. No dialog dismissed or process restarted.")

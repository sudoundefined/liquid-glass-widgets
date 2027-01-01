import json
from pathlib import Path
import sys
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from device_review import APP, read

VALUES = {
    "am get-current-user": "0",
    "dumpsys package " + APP: f"""Package [{APP}] (test):
versionCode=19 minSdk=34 targetSdk=36
User 0: installed=true
 android.permission.ACTIVITY_RECOGNITION: granted=false
User 10: installed=true
 android.permission.ACTIVITY_RECOGNITION: granted=true
 android.permission.BLUETOOTH_CONNECT: granted=true""",
    "pm list features": "feature:android.hardware.touchscreen\nfeature:android.hardware.sensor.stepcounter",
    "dumpsys battery": "USB powered: true\n  status: 4\n  level: 81",
    "settings --user 0 get secure enabled_accessibility_services": "com.private/Secret:com.android.talkback/Service",
    "getprop ro.build.version.sdk": "35", "getconf PAGE_SIZE": "16384",
    "settings --user 0 get system font_scale": "2.0", "getprop ro.kernel.qemu": ""
}


class DeviceReviewTests(unittest.TestCase):
    def snapshot(self, changes=None):
        replies = {**VALUES, **(changes or {})}
        return read(lambda *args: replies[" ".join(args)])

    def test_no_profile_leak_or_service_names(self):
        data = self.snapshot()
        self.assertEqual(data["activity"], "off")
        self.assertEqual(data["bluetooth_connect"], "unknown")
        self.assertTrue(data["talkback_service_listed"])
        self.assertNotIn("com.private", json.dumps(data))
        self.assertTrue(data["step_counter_feature"])
        self.assertEqual(data["page_bytes"], 16384)

    def test_plugged_in_is_not_a_charging_signal(self):
        self.assertEqual(self.snapshot()["battery_status"], "not charging")
        for status, label in ((2, "charging"), (3, "discharging"), (5, "full"), (1, "unknown")):
            self.assertEqual(self.snapshot({"dumpsys battery": f"status: {status}"})["battery_status"], label)

    def test_missing_user_or_invalid_device_data(self):
        for change in ({"am get-current-user":"2"}, {"getconf PAGE_SIZE":"0"},
                       {"dumpsys package " + APP: "Unavailable"}, {"pm list features":""}):
            with self.assertRaises(ValueError):
                self.snapshot(change)

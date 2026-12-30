import importlib.util
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
spec = importlib.util.spec_from_file_location("upgrade", ROOT/"scripts/verify_upgrade_preferences.py")
upgrade = importlib.util.module_from_spec(spec)
spec.loader.exec_module(upgrade)


def varint(n):
    out = bytearray()
    while n > 127:
        out.append((n & 127) | 128)
        n >>= 7
    out.append(n)
    return bytes(out)


def field(n, b):
    return varint(n*8+2)+varint(len(b))+b


def fixture(values):
    return b"".join(field(1,field(1,k.encode())+field(2,field(5,json.dumps(v).encode()))) for k,v in values.items())


class UpgradeTests(unittest.TestCase):
    def setUp(self):
        self.data = {k:{"fixture":True} for k in upgrade.REQUIRED_KEYS}
        self.data["studio_ui_prefs"] = {"onboardingDone":True}
        self.before = fixture(self.data)
    def test_equal(self):
        self.assertEqual(upgrade.compare(self.before,self.before),5)
    def test_changed(self):
        self.data["quick_notes_list"] = ["changed"]
        with self.assertRaises(ValueError): upgrade.compare(self.before,fixture(self.data))
    def test_missing(self):
        self.data.pop("tasks_list")
        with self.assertRaises(ValueError): upgrade.compare(self.before,fixture(self.data))
    def test_empty(self):
        self.data["saved_glass_presets"] = []
        f = fixture(self.data)
        with self.assertRaises(ValueError): upgrade.compare(f,f)
    def test_truncated(self):
        with self.assertRaises(ValueError): upgrade.compare(self.before,self.before[:-1])
    def test_wrong_onboarding(self):
        self.data["studio_ui_prefs"] = {"onboardingDone":False}
        f=fixture(self.data)
        with self.assertRaises(ValueError): upgrade.compare(f,f)

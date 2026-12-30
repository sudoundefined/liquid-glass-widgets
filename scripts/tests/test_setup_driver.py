import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from hotfix_setup_smoke import find


class DriverTests(unittest.TestCase):
    def setUp(self):
        self.xml = '<hierarchy><node package="com.liquidglass.widgets" enabled="true" text="Continue" bounds="[10,20][70,80]" /></hierarchy>'

    def test_visible_own_button(self):
        self.assertEqual((40, 50), find(self.xml, "Continue"))
        self.assertEqual((40, 50), find(self.xml.replace("text=", "content-desc="), "Continue"))

    def test_foreign_or_disabled_button_is_never_tapped(self):
        self.assertIsNone(find(self.xml.replace("com.liquidglass.widgets", "android"), "Continue"))
        self.assertIsNone(find(self.xml.replace("true", "false"), "Continue"))
        self.assertIsNone(find(self.xml.replace("[70,80]", "[10,20]"), "Continue"))

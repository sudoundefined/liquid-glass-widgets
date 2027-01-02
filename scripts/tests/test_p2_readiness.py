from pathlib import Path
import re
import sys
import unittest
from unittest.mock import Mock
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"
CODE = ROOT / "app/src/main/java/com/liquidglass/widgets"
A = "{http://schemas.android.com/apk/res/android}"
sys.path.insert(0, str(ROOT / "scripts"))
import check_store_notice as notice
from wait_for_app import ready, visible


class PolicyTests(unittest.TestCase):
    email = "support@company.org"
    url = "https://company.org/privacy"

    def test_valid_configuration_and_notice(self):
        notice.check_settings(self.url, self.email)
        notice.check_body(b"<main>Glascend privacy policy. Contact support&#64;company.org.</main>", self.email)

    def test_missing_sample_and_invalid_settings(self):
        for email in ("", "support@example.com", "a..b@company.org", "bad\nmail@company.org"):
            with self.assertRaises(ValueError):
                notice.check_settings(self.url, email)
        for url in ("http://company.org", "https://localhost", "https://test.example.com/policy",
                    "https://127.0.0.1", "https://company.org/terms.pdf", "https://u@company.org",
                    "https://company.org/?secret=test"):
            with self.assertRaises(ValueError):
                notice.check_settings(url, self.email)

    def test_unfinished_or_hidden_contact(self):
        for content in ("Glascend privacy <script>support@company.org</script>",
                        "Glascend privacy no-support@company.org", "Glascend privacy support@company.org.invalid",
                        "Glascend privacy support@company.org not yet effective",
                        "%PDF-1.4 Glascend privacy support@company.org"):
            with self.assertRaises(ValueError):
                notice.check_body(content.encode(), self.email)


class ForegroundTests(unittest.TestCase):
    package = "com.liquidglass.widgets"
    xml = b'<hierarchy><node package="com.liquidglass.widgets" enabled="true" text="Home" /></hierarchy>'
    activity = b"topResumedActivity=ActivityRecord{user com.liquidglass.widgets/.studio.MainActivity}"

    def test_app_only_and_no_splash(self):
        self.assertTrue(visible(self.xml, self.package))
        for xml in (self.xml.replace(b"Home", b""), self.xml.replace(b"com.liquidglass.widgets", b"launcher"), b"<hierarchy>"):
            self.assertFalse(visible(xml, self.package))

    def test_requires_same_pid_and_foreground(self):
        self.assertTrue(ready(self.package, Mock(side_effect=[b"123", self.xml, self.activity, b"123"])))
        for results in ([b""], [b"123", self.xml, self.activity, b"124"], [b"123", self.xml, b"launcher"]):
            self.assertFalse(ready(self.package, Mock(side_effect=results)))


class LayoutTests(unittest.TestCase):
    def test_grid_targets_have_distinct_cells(self):
        for name, rows, cols in (("calculator", 5, 4), ("world_clock", 2, 2), ("quick_toggles_compact", 2, 3)):
            grid = ET.parse(RES / f"layout/widget_{name}.xml").find(".//GridLayout")
            self.assertEqual(rows * cols, len(grid))
            cells = {(int(n.get(A+"layout_row")), int(n.get(A+"layout_column"))) for n in grid}
            self.assertEqual(cells, {(r, c) for r in range(rows) for c in range(cols)})
            self.assertTrue(all(n.get(A+"layout_gravity") == "fill" and n.get(A+"layout_rowWeight") == "1"
                                and n.get(A+"layout_columnWeight") == "1" for n in grid))

    def test_sample_and_host_density_targets(self):
        shared = (CODE / "widgets/WidgetDensity.kt").read_text()
        sample = (CODE / "studio/components/NativeWidgetSample.kt").read_text()
        for name, fn, prefix in (("world_clock", "worldClock", "wc_"), ("calculator", "calculator", "calc_"),
                                 ("hourly_forecast", "hourly", "hr_"), ("five_day_forecast", "daily", "fd_")):
            layout = (RES / f"layout/widget_{name}.xml").read_text()
            expected = set(re.findall(r"R\.id\.(" + prefix + r"\w+)", shared))
            self.assertTrue(expected)
            self.assertTrue(expected <= set(re.findall(r"@\+id/(\w+)", layout)))
            if name != "world_clock":
                self.assertIn("WidgetDensity." + fn, sample)
            else:
                self.assertIn("WorldClockWidget.bindCities(", sample)

    def test_no_orphaned_legacy_launcher_icons(self):
        self.assertFalse(list(RES.glob("*/ic_launcher*")))
        self.assertTrue((RES / "mipmap-anydpi/ic_glascend.xml").exists())

    def test_bedside_rotates_without_lock(self):
        manifest = ET.parse(ROOT / "app/src/main/AndroidManifest.xml")
        activity = next(x for x in manifest.iter("activity") if x.get(A+"name").endswith("StandByActivity"))
        self.assertIsNone(activity.get(A+"screenOrientation"))
        code = (CODE / "studio/StandByActivity.kt").read_text()
        self.assertNotIn("requestedOrientation", code)
        self.assertIn("safeDrawingPadding", code)

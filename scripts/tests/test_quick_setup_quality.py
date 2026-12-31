"""Source and resource contracts. Android instrumentation remains a separate gate."""
from pathlib import Path
import re
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
MAIN = ROOT / "app/src/main"
SRC = MAIN / "java/com/liquidglass/widgets"
STUDIO = SRC / "studio"
RES = MAIN / "res"
A = "{http://schemas.android.com/apk/res/android}"


class QuickSetupQualityTests(unittest.TestCase):
    def test_single_four_step_path(self):
        screen = (STUDIO / "OnboardingScreen.kt").read_text()
        perms = (STUDIO / "PermissionCenterScreen.kt").read_text()
        self.assertNotRegex(screen, r"(?i)tour|WelcomeStep|ThemesPaletteStep|AppearanceStep|PrivacyStep")
        self.assertIn("val totalSteps = 4", screen)
        self.assertEqual(re.findall(r"^\s*(\d+) -> (\w+Step)\(", screen, re.M),
                         [("0", "GlassMaterialsStep"), ("1", "PermissionsStep"),
                          ("2", "QuickFirstWidgetStep"), ("3", "ReadyStep")])
        self.assertIn("Skip setup", screen)
        self.assertIn("Open dashboard", screen)
        self.assertIn("BackHandler(enabled = step > 0)", screen)
        self.assertNotIn("ACCESS_FINE_LOCATION", screen)
        self.assertNotIn("ACCESS_FINE_LOCATION", perms)

    def test_semantic_controls(self):
        components = (STUDIO / "components/GlassComponents.kt").read_text()
        for contract in ("role = Role.Switch", "stateDescription = valueText",
                         "contentDescription = label", ".selectable(isSel, role = Role.RadioButton"):
            self.assertIn(contract, components)
        self.assertIn("LiveRegionMode.Polite", (STUDIO / "OnboardingScreen.kt").read_text())

    def test_initial_gauge_descriptions(self):
        strings = {e.get("name"): e.text for e in ET.parse(RES / "values/widget_labels.xml").findall("string")}
        for layout, expected in [("battery_rings", 4), ("storage_gauge", 1), ("ram_monitor", 1), ("uv_aqi", 2)]:
            root = ET.parse(RES / f"layout/widget_{layout}.xml")
            gauges = [v for v in root.iter("ImageView") if v.get(A+"importantForAccessibility") == "yes"]
            self.assertEqual(len(gauges), expected)
            for view in gauges:
                ref = view.get(A+"contentDescription", "")
                self.assertTrue(ref.startswith("@string/"))
                value = strings[ref.split("/")[1]]
                self.assertTrue(value.strip())
                self.assertNotIn("%", value)

    def test_xml_color_references(self):
        colors = {c.get("name") for c in ET.parse(RES / "values/colors.xml").findall("color")}
        for path in MAIN.rglob("*.xml"):
            for name in re.findall(r"@color/(\w+)", path.read_text()):
                if name not in colors:
                    self.assertTrue((RES / f"color/{name}.xml").exists(), f"{path.name} references {name}")

    def test_compact_labels(self):
        for layout in ("battery_rings", "quick_toggles", "world_clock", "hourly_forecast"):
            for node in ET.parse(RES / f"layout/widget_{layout}.xml").iter():
                size = node.get(A+"textSize", "")
                if size.endswith("sp"):
                    self.assertGreaterEqual(float(size[:-2]), 11, layout)

    def test_bedside_receivers_are_scoped(self):
        screen = (STUDIO / "StandByActivity.kt").read_text()
        for marker in ("LifecycleStartEffect", "onStopOrDispose", "unregisterReceiver", "ACTION_TIME_TICK"):
            self.assertIn(marker, screen)
        self.assertNotIn("registerReceiver(null", screen)
        self.assertNotIn("delay(1000L)", screen)

    def test_previews_use_one_cache(self):
        components = (STUDIO / "components/GlassComponents.kt").read_text()
        self.assertNotIn("LruCache<", components)
        self.assertIn("withContext(Dispatchers.Default)", components)
        self.assertIn("ProceduralWallpaperGenerator.cachedPreset", components)
        self.assertNotIn("prewarmThumbnails", (STUDIO / "MainActivity.kt").read_text())

"""Cross-check native preview selection against the registries and actual provider resources."""
import re
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2] / "app/src/main"
BASE = ROOT / "java/com/liquidglass/widgets"
STUDIO = BASE / "studio"
WIDGETS = BASE / "widgets"
A = "{http://schemas.android.com/apk/res/android}"
SAMPLE = (STUDIO / "components/NativeWidgetSample.kt").read_text()
HOST = (STUDIO / "components/WidgetPreviewHost.kt").read_text()
CLOCK = (WIDGETS / "time/ClockFaces.kt").read_text()


def nodes(name):
    layout = ET.parse(ROOT / f"res/layout/widget_{name}.xml")
    return {v.get(A+"id").split("/")[-1]: v for v in layout.iter() if v.get(A+"id")}


class PreviewParity(unittest.TestCase):
    def test_all_sample_layouts_are_their_provider_layouts(self):
        entries = re.findall(r'WidgetCatalogEntry\("(\w+)".*?WidgetCategory\.\w+, (\w+)::class.java',
                             (BASE / "core/data/WidgetRegistry.kt").read_text())
        self.assertEqual(len(entries), 35)
        choices = SAMPLE.split("val layout = when (id) {", 1)[1].split('else -> error("Unknown', 1)[0]
        cases = dict(re.findall(r'^            "(\w+)" -> (.*?)(?=^            "|\Z)', choices, re.M | re.S))
        self.assertEqual(set(cases), {key for key, _ in entries})
        for key, provider in entries:
            source = next(WIDGETS.rglob(provider+".kt")).read_text()
            layouts = set(re.findall(r'R\.layout\.(widget_\w+)', cases[key]))
            live = set(re.findall(r'R\.layout\.(widget_\w+)', source))
            live = {v for v in live if not v.startswith("widget_custom_block_")}
            self.assertTrue(layouts, key)
            self.assertEqual(layouts, live, key)

    def test_no_side_effects_or_unknown_clock_fallback(self):
        for marker in ("PendingIntent", "getWeatherForWidget(", "getRate(", "getTasksForWidget(",
                       "getNotesForWidget(", "getPhoneBattery(", "saveWidget", "buildRemoteViews("):
            self.assertNotIn(marker, HOST + SAMPLE)
        for marker in ("WidgetOwnershipValidator.isOwnedWidget", "ConfigHierarchyResolver.resolve",
                       "getAppWidgetOptions", "getSmartStackConfig(owned)", "getWidgetOverride"):
            self.assertIn(marker, HOST)
        self.assertIn("WidgetPickerPreview.layout(entry.providerClass)", HOST)
        self.assertNotIn("GlassClockWidgetPreview", (STUDIO / "components/WidgetMiniPreviews.kt").read_text())

    def test_catalog_surfaces_share_host_without_second_glass(self):
        for screen in ("WidgetLibraryScreen", "HomePreviewScreen", "WidgetConfigActivity", "WidgetDetailScreen",
                       "MyWidgetsScreen", "OnboardingScreen", "ComposerScreen"):
            self.assertIn("WidgetLibraryMiniPreview(", (STUDIO / (screen+".kt")).read_text(), screen)
        self.assertNotIn("LiquidGlassSurface(", (STUDIO / "WidgetDetailScreen.kt").read_text())
        self.assertIn("setMeasuredDimension", HOST)
        self.assertIn("child.scaleX = fit", HOST)
        self.assertIn("child.scaleY = fit", HOST)
        self.assertIn("Dispatchers.Default", HOST)

    def test_stack_replaces_handless_image_and_remains_actionable(self):
        views = nodes("smart_stack")
        self.assertEqual(views["stk_analog"].tag, "AnalogClock")
        self.assertEqual(views["stk_date"].tag, "TextClock")
        self.assertTrue(views["stk_next"].get(A+"contentDescription"))
        stack = (WIDGETS / "smart/SmartStackWidget.kt").read_text()
        self.assertIn("ClockFaces.stack(", stack)
        self.assertIn("ClockFaces.stack(", SAMPLE)
        for marker in ("setDial", "setHourHand", "setMinuteHand"):
            self.assertIn(marker, CLOCK)
        self.assertNotIn("Tap to cycle", stack)
        for key in ("widget_root", "stk_next"):
            self.assertIn(f"setOnClickPendingIntent(R.id.{key}, nextPi)", stack)

    def test_alarm_and_date_are_bounded_and_native(self):
        for layout in ("digital_pill_clock", "digital_pill_clock_strip"):
            views = nodes(layout)
            self.assertEqual(views["clock_details"].get(A+"gravity"), "center_vertical")
            for k in ("clock_weekday", "clock_date", "clock_alarm"):
                self.assertEqual(views[k].get(A+"autoSizeTextType"), "uniform")
                self.assertEqual(views[k].get(A+"maxLines"), "1")
        self.assertIn("setViewLayoutHeight(R.id.clock_details", CLOCK)
        self.assertIn("widget_ui_next_alarm", CLOCK)
        self.assertIn("ClockFaces.digital(", (WIDGETS / "time/DigitalPillClockWidget.kt").read_text())
        self.assertIn("ClockFaces.digital(", SAMPLE)
        self.assertNotIn("⏰", CLOCK)
        self.assertEqual(set(nodes("flip_clock")), set(nodes("flip_clock_compact")))

    def test_card_actions_separate_state_from_action(self):
        lib = (STUDIO / "WidgetLibraryScreen.kt").read_text()
        self.assertNotIn("Alignment.TopEnd", lib)
        self.assertNotIn("✓ Added", lib)
        self.assertIn("getAppWidgetIds(", lib)
        for key in ("library_on_home", "library_add_again", "library_add_another_description"):
            self.assertIn("R.string."+key, lib)
        self.assertIn("heightIn(min = PrismaticSize.touchMinimum)", lib)

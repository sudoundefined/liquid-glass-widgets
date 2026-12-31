"""Static contracts for gallery-inspired RemoteViews. Device rendering is tested separately."""
from pathlib import Path
import re
import unittest
import xml.etree.ElementTree as ET

MAIN = Path(__file__).resolve().parents[2] / "app/src/main"
RES = MAIN / "res"
SRC = MAIN / "java/com/liquidglass/widgets"
A = "{http://schemas.android.com/apk/res/android}"


def live_widgets():
    for node in ET.parse(MAIN / "AndroidManifest.xml").iter("receiver"):
        for meta in node.findall("meta-data"):
            if meta.get(A + "name") == "android.appwidget.provider":
                name = node.get(A + "name").lstrip(".").replace(".", "/")
                yield (SRC / (name + ".kt")), ET.parse(RES / (meta.get(A + "resource")[1:] + ".xml")).getroot()


def views(layout):
    root = ET.parse(RES / "layout" / (layout + ".xml"))
    result = {}
    for view in root.iter():
        key = view.get(A + "id", "").split("/")[-1]
        if key:
            if key in result:
                raise AssertionError(f"{layout}: repeated ID {key}")
            result[key] = view
    return result


class LiveGalleryTests(unittest.TestCase):
    def test_live_bindings_exist_and_do_not_paste_sample_art(self):
        widgets = list(live_widgets())
        self.assertEqual(len(widgets), 35)
        for path, info in widgets:
            with self.subTest(widget=path.stem):
                source = path.read_text()
                self.assertNotIn("R.drawable.picker_", source)
                self.assertNotIn("R.layout.picker_", source)
                layouts = set(re.findall(r"R\.layout\.(\w+)", source))
                self.assertIn(info.get(A + "initialLayout").split("/")[-1], layouts)
                ids = set()
                for layout in layouts:
                    self.assertNotIn("/picker_", (RES / f"layout/{layout}.xml").read_text())
                    ids.update(views(layout))
                self.assertFalse(set(re.findall(r"R\.id\.(\w+)", source)) - ids)
                self.assertIn("widget_root", ids)
                self.assertIn("setOnClickPendingIntent", source)
                if path.stem != "PhotoFrameWidget":
                    self.assertIn("applyGlassBackground(", source)
                    self.assertIn("glass_bg", ids)

    def test_native_clocks_survive_the_relayout(self):
        for layout, keys in {
            "digital_pill_clock": ["clock_time", "clock_weekday", "clock_date"],
            "digital_pill_clock_strip": ["clock_time", "clock_weekday", "clock_date"],
            "flip_clock": ["flip_hour", "flip_minute", "flip_day", "flip_day_badge"],
            "world_clock": [f"wc_time_{n}" for n in range(1, 5)],
            "agenda": ["ag_day", "ag_month", "ag_weekday"],
            "smart_stack": ["stk_clock"],
        }.items():
            nodes = views("widget_" + layout)
            for key in keys:
                self.assertEqual(nodes[key].tag, "TextClock", key)
        self.assertEqual(views("widget_analog_clock")["analog_clock"].tag, "AnalogClock")
        self.assertEqual(views("widget_pomodoro")["pomo_chrono"].tag, "Chronometer")

    def test_controls_keep_both_layouts_and_accessible_dock(self):
        for variant in ["widget_quick_toggles", "widget_quick_toggles_compact"]:
            nodes = views(variant)
            for action in ("torch", "dnd", "ringer", "rotate", "internet", "bt"):
                self.assertIn("qt_" + action, nodes)
        dock = views("widget_shortcuts_dock")
        for n in range(1, 5):
            self.assertTrue(dock[f"sc_{n}"].get(A+"contentDescription").startswith("@string/"))
            self.assertEqual(dock[f"sc_icon_{n}"].get(A+"importantForAccessibility"), "no")

    def test_live_resource_types_and_labels(self):
        keys = set()
        for path in (RES / "values").glob("*.xml"):
            for node in ET.parse(path).getroot():
                if node.tag in ("string", "style", "plurals"):
                    pair = node.tag, node.get("name")
                    self.assertNotIn(pair, keys)
                    keys.add(pair)
        for path in (RES / "layout").glob("widget_*.xml"):
            for kind, name in re.findall(r"@(style|string|plurals)/([\w.]+)", path.read_text()):
                self.assertIn((kind, name), keys, path.name)
            for node in ET.parse(path).iter():
                size = node.get(A+"textSize", "")
                if size.endswith("sp"):
                    self.assertGreaterEqual(float(size[:-2]), 11, path.name)
                if node.get(A+"autoSizeTextType") == "uniform":
                    minimum = float(node.get(A+"autoSizeMinTextSize")[:-2])
                    maximum = float(node.get(A+"autoSizeMaxTextSize")[:-2])
                    self.assertGreaterEqual(minimum, 11, path.name)
                    self.assertGreater(maximum, minimum, path.name)

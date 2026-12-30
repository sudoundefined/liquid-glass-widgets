"""Source-level localization/accessibility guards; launcher testing is separate."""
import re
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"
SRC = ROOT / "app/src/main/java/com/liquidglass/widgets/widgets"
A = "{http://schemas.android.com/apk/res/android}"


class WidgetLabelsTests(unittest.TestCase):
    def test_widget_layout_labels_are_resources(self):
        files = list((RES / "layout").glob("widget_*.xml"))
        self.assertGreaterEqual(len(files), 35)
        for path in files:
            for node in ET.parse(path).iter():
                for attr in ("text", "contentDescription"):
                    value = node.get(A + attr)
                    if value:
                        self.assertTrue(value.startswith(("@", "?")), f"{path.name}: {attr}: {value}")

    def test_new_resource_references_resolve(self):
        labels = {node.get("name") for node in ET.parse(RES / "values/widget_labels.xml").getroot()}
        self.assertGreaterEqual(len(labels), 80)
        for path in list((RES / "layout").glob("*.xml")) + list(SRC.rglob("*.kt")):
            for name in re.findall(r"(?:@string/|R\.string\.)(widget_ui_\w+)", path.read_text()):
                self.assertIn(name, labels, f"{path.name}: {name}")

    def test_bitmap_values_not_hidden_from_accessibility(self):
        for layout, ids in {
            "widget_battery_rings": 4, "widget_ram_monitor": 1,
            "widget_storage_gauge": 1, "widget_uv_aqi": 2,
        }.items():
            nodes = list(ET.parse(RES / f"layout/{layout}.xml").iter("ImageView"))
            self.assertEqual(sum(n.get(A + "importantForAccessibility") == "yes" for n in nodes), ids)

    def test_symbol_controls_have_spoken_names(self):
        for layout, ids in {
            "widget_media_player": ["mp_prev", "mp_play", "mp_next"],
            "widget_calculator": ["k_ac", "k_sign", "k_pct", "k_div", "k_mul", "k_sub", "k_add", "k_dot", "k_del", "k_eq"],
            "widget_water_habit": ["wh_minus", "wh_plus"],
            "widget_smart_stack": ["stk_next"],
            "widget_currency_unit": ["cu_swap"],
        }.items():
            nodes = {n.get(A + "id", "").split("/")[-1]: n for n in ET.parse(RES / f"layout/{layout}.xml").iter()}
            for key in ids:
                self.assertTrue(nodes[key].get(A + "contentDescription", "").startswith("@string/widget_ui_"), f"{layout}: {key}")


if __name__ == "__main__":
    unittest.main()

"""Check actual provider-to-art associations without an Android SDK."""
import hashlib
from pathlib import Path
import re
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
APP = ROOT / "app/src/main"
RES = APP / "res"
A = "{http://schemas.android.com/apk/res/android}"
SRC = APP / "java/com/liquidglass/widgets"


def providers():
    for receiver in ET.parse(APP / "AndroidManifest.xml").iter("receiver"):
        for meta in receiver.findall("meta-data"):
            if meta.get(A + "name") == "android.appwidget.provider":
                yield receiver, ET.parse(RES / (meta.get(A + "resource")[1:] + ".xml")).getroot()


class PickerTests(unittest.TestCase):
    def test_provider_picker_and_pin_agree(self):
        mapping = (SRC / "core/data/WidgetPickerPreview.kt").read_text()
        actual = dict(re.findall(r"com\.liquidglass\.widgets(\.widgets\.\S+)::class\.java -> R.layout\.(picker_\w+)", mapping))
        self.assertEqual(len(actual), 35)
        self.assertEqual(len(list(providers())), 35)
        for receiver, info in providers():
            name = receiver.get(A + "name")
            layout = actual[name]
            self.assertEqual(info.get(A + "previewLayout"), "@layout/" + layout)
            self.assertEqual(info.get(A + "previewImage"), "@drawable/" + layout)
            self.assertNotEqual(info.get(A + "initialLayout"), info.get(A + "previewLayout"))
            self.assertTrue((RES / (info.get(A + "initialLayout")[1:] + ".xml")).is_file())

    def test_static_preview_has_no_personal_data_or_click_actions(self):
        for receiver, info in providers():
            layout = ET.parse(RES / (info.get(A + "previewLayout")[1:] + ".xml")).getroot()
            self.assertEqual(layout.tag, "ImageView")
            self.assertEqual(layout.get(A + "src"), info.get(A + "previewImage"))
            self.assertEqual(layout.get(A + "contentDescription"), receiver.get(A + "label"))
            self.assertEqual(layout.get(A + "scaleType"), "fitCenter")
            self.assertIsNone(layout.get(A + "onClick"))

    def test_unique_art_dimensions_and_memory_budget(self):
        hashes = set()
        for receiver, info in providers():
            path = RES / "drawable-nodpi" / (info.get(A + "previewImage").split("/")[-1] + ".webp")
            data = path.read_bytes()
            self.assertEqual(data[:4], b"RIFF")
            self.assertEqual(data[8:16], b"WEBPVP8X")
            self.assertEqual(int.from_bytes(data[4:8], "little") + 8, len(data))
            w, h = (int.from_bytes(data[i:i+3], "little") + 1 for i in (24, 27))
            self.assertEqual(w * int(info.get(A+"targetCellHeight")), h * int(info.get(A+"targetCellWidth")))
            self.assertLessEqual(w * h, 576 * 576)
            hashes.add(hashlib.sha256(data).hexdigest())
        self.assertEqual(len(hashes), 35)


if __name__ == "__main__":
    unittest.main()

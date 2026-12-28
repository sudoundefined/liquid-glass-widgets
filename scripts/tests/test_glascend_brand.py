"""Offline branding guardrails. Does not replace Android resource linking or launcher QA."""
import hashlib
import json
import struct
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"
SRC = ROOT / "app/src/main/java/com/liquidglass/widgets"
A = "{http://schemas.android.com/apk/res/android}"


class GlascendBrandTest(unittest.TestCase):
    def test_public_identity(self):
        strings = {e.attrib["name"]: e.text for e in ET.parse(RES / "values/strings.xml").getroot() if e.tag == "string"}
        brand = (SRC / "core/GlasoraBrand.kt").read_text()
        for resource, constant, expected in (
            ("app_name", "APP_NAME", "Glascend"),
            ("app_play_title", "PLAY_TITLE", "Glascend: Glass Widgets"),
            ("app_tagline", "TAGLINE", "Elevate your everyday."),
            ("tile_glasora_bedside", "BEDSIDE_TILE_LABEL", "Glascend Bedside"),
            ("widget_smart_stack", "STACK_NAME", "Glascend Stack"),
        ):
            self.assertEqual(strings[resource], expected)
            self.assertIn(f'const val {constant} = "{expected}"', brand)
        self.assertLessEqual(len(strings["app_play_title"]), 30)

    def test_manifest_identity_and_catalog(self):
        root = ET.parse(ROOT / "app/src/main/AndroidManifest.xml").getroot()
        app = root.find("application")
        self.assertEqual(app.get(A + "label"), "@string/app_name")
        self.assertEqual(app.get(A + "icon"), "@mipmap/ic_glascend")
        self.assertEqual(app.get(A + "roundIcon"), "@mipmap/ic_glascend_round")
        tiles = [x for x in app.findall("service") if x.get(A + "name").endswith("StandByTileService")]
        self.assertEqual(len(tiles), 1)
        self.assertEqual(tiles[0].get(A + "icon"), "@drawable/ic_glascend_tile")
        self.assertEqual(tiles[0].get(A + "label"), "@string/tile_glasora_bedside")
        manifest = json.loads((ROOT / "registry/widget-parity-manifest.json").read_text())
        self.assertEqual(len(manifest["widgets"]), 35)
        expected = {x["provider"] for x in manifest["widgets"]}
        receivers = {x.get(A + "name").removeprefix(".").removeprefix("com.liquidglass.widgets.")
                     for x in app.findall("receiver")
                     if any(m.get(A + "name") == "android.appwidget.provider" for m in x.findall("meta-data"))}
        self.assertEqual(receivers, expected)
        perms = {x.get(A + "name") for x in root.findall("uses-permission")}
        self.assertNotIn("android.permission.ACCESS_FINE_LOCATION", perms)
        self.assertNotIn("android.permission.QUERY_ALL_PACKAGES", perms)

    def test_adaptive_layers(self):
        for icon in ("ic_glascend", "ic_glascend_round"):
            root = ET.parse(RES / f"mipmap-anydpi/{icon}.xml").getroot()
            self.assertEqual(root.tag, "adaptive-icon")
            for part in ("background", "foreground", "monochrome"):
                self.assertEqual(root.find(part).get(A+"drawable"), f"@drawable/ic_glascend_{part}")
        mono = ET.parse(RES / "drawable/ic_glascend_monochrome.xml").getroot()
        tile = ET.parse(RES / "drawable/ic_glascend_tile.xml").getroot()
        self.assertEqual(mono.get(A+"width"), "108dp")
        self.assertEqual(tile.get(A+"width"), "24dp")
        self.assertEqual(mono.find("group/path").get(A+"pathData"), tile.find("group/path").get(A+"pathData"))
        self.assertEqual(tile.find("group/path").get(A+"fillColor"), "#FFFFFFFF")

    def test_density_rasters(self):
        for density, adaptive, legacy in (
            ("ldpi",81,36),("mdpi",108,48),("hdpi",162,72),
            ("xhdpi",216,96),("xxhdpi",324,144),("xxxhdpi",432,192),
        ):
            for kind, size, names in (
                ("drawable",adaptive,("ic_glascend_background","ic_glascend_foreground")),
                ("mipmap",legacy,("ic_glascend","ic_glascend_round")),
            ):
                for name in names:
                    data = (RES / f"{kind}-{density}/{name}.png").read_bytes()
                    self.assertEqual(data[:8], b"\x89PNG\r\n\x1a\n")
                    self.assertEqual(struct.unpack(">II", data[16:24]), (size,size))

    def test_play_store_icon_and_metadata(self):
        data = (ROOT / "play_store/glascend-play-store-512.png").read_bytes()
        self.assertEqual(struct.unpack(">II", data[16:24]), (512,512))
        self.assertLessEqual(len(data), 1024*1024)
        self.assertEqual(hashlib.sha256(data).hexdigest(),
                         "a989668a6ffc6c4addd0a81f79df990a469c6c001f2841c07a790d34cc7a97c5")
        listing = (ROOT / "play_store/PLAY_STORE_LISTING.md").read_text()
        self.assertIn("Glascend: Glass Widgets", listing)
        self.assertIn("play_store/glascend-play-store-512.png", listing)
        self.assertIn("Elevate your everyday.", listing)

    def test_splash_and_widget_label(self):
        themes = (RES / "values/themes.xml").read_text()
        self.assertIn('name="android:windowSplashScreenBackground">#101827', themes)
        self.assertIn('name="android:windowSplashScreenAnimatedIcon">@drawable/ic_glascend_foreground', themes)
        activity = (SRC / "studio/MainActivity.kt").read_text()
        self.assertIn("R.drawable.ic_glascend_foreground", activity)
        self.assertNotIn("R.drawable.ic_launcher_foreground_art", activity)
        self.assertIn('android:text="@string/widget_smart_stack"', (RES / "layout/widget_smart_stack.xml").read_text())

    def test_stable_identifiers(self):
        gradle = (ROOT / "app/build.gradle.kts").read_text()
        self.assertIn('applicationId = "com.liquidglass.widgets"', gradle)
        self.assertIn('namespace = "com.liquidglass.widgets"', gradle)
        self.assertIn("minSdk = 34", gradle)
        self.assertIn('const val SCHEMA = "glasora-widget-profile"', (SRC / "core/data/PortableWidgetProfile.kt").read_text())
        pro = (SRC / "core/billing/ProEntitlement.kt").read_text()
        for sku in ("glasora_pro_annual", "glasora_pro_lifetime"):
            self.assertIn(f'productId = "{sku}"', pro)
        self.assertIn("glasora://pin/", (SRC / "studio/MainActivity.kt").read_text())


if __name__ == "__main__":
    unittest.main()

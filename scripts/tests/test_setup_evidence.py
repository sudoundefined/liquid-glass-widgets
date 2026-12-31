"""Test the fresh emulator capture safeguards without an attached device."""
import sys
import unittest
from pathlib import Path
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))
import hotfix_setup_smoke as setup

TOP = b"topResumedActivity=ActivityRecord{123 u0 com.liquidglass.widgets/.studio.MainActivity t12}"
PNG = b"\x89PNG\r\n\x1a\n" + b"sample" + b"\x00\x00\x00\x00IEND\xaeB\x60\x82"


class SetupEvidenceTest(unittest.TestCase):
    def test_wrong_app_cannot_be_captured(self):
        with patch.object(setup, "adb", return_value=b"mResumedActivity=ActivityRecord{u0 com.android.settings/.Settings}") as adb:
            with self.assertRaises(RuntimeError):
                setup.capture_foreground()
            self.assertEqual(adb.call_count, 1)

    def test_truncated_png_rejected(self):
        with patch.object(setup, "adb", side_effect=[TOP, PNG[:-10]]):
            with self.assertRaises(RuntimeError):
                setup.capture_foreground()

    def test_capture_valid_png_envelope(self):
        with patch.object(setup, "adb", side_effect=[TOP, PNG]):
            self.assertEqual(setup.capture_foreground(), PNG)

    def test_starter_preview_uses_selected_material(self):
        base = ROOT / "app/src/main/java/com/liquidglass/widgets/studio"
        source = (base / "OnboardingScreen.kt").read_text()
        self.assertNotIn("R.drawable.picker_", source)
        self.assertIn("WidgetLibraryMiniPreview(entry.id, glassConfig, testMaterial = true)", source)
        self.assertIn("missingCoreRuntimeAccess(controls.granted, stepSensor)", source)
        self.assertIn("materials.chunked(columns)", source)

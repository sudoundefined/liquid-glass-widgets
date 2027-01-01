"""Test CI guards, prompt identity and transitions. No emulator or live grants here."""
import os
from pathlib import Path
import sys
import unittest
from unittest.mock import Mock, patch
import xml.etree.ElementTree as ET

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import permission_journey as journey

CONTROLLER = "com.google.android.permissioncontroller"
BUTTON = '<node package="{0}" enabled="true" clickable="true" bounds="[100,200][200,400]" resource-id="{0}:id/{1}"/>'
ALLOW = BUTTON.format(CONTROLLER, "permission_allow_foreground_only_button")
DENY = BUTTON.format(CONTROLLER, "permission_deny_button")
XML = f'<hierarchy><node package="{CONTROLLER}" text="Allow Glascend to access location?"/>{ALLOW}{DENY}</hierarchy>'
FOCUS = "mCurrentFocus=Window{123 u0 " + CONTROLLER + "/.GrantPermissionsActivity}"
CI = {"GITHUB_ACTIONS": "true", "QA_BASELINE_RUN_ID": ""}


def package(granted):
    return (f"Package [{journey.APP}]\nandroid.permission.ACCESS_COARSE_LOCATION: granted={str(granted).lower()}, flags=[]").encode()


class PermissionJourneyTests(unittest.TestCase):
    def setUp(self):
        # Simulated transitions must not publish live emulator success markers.
        output = patch("builtins.print")
        output.start()
        self.addCleanup(output.stop)

    def test_preconditions_require_fresh_ci(self):
        for env in ({}, dict(CI, QA_BASELINE_RUN_ID="123")):
            with patch.dict(os.environ, env, clear=True), self.assertRaises(RuntimeError):
                journey.require_disposable(Mock(side_effect=AssertionError("must stop before adb")))

    @patch.dict(os.environ, CI)
    def test_physical_release_and_unsupported_api_rejected(self):
        for responses in ([b"0"], [b"1", b""], [b"1", b"uid=123", b"33"]):
            with self.assertRaises(RuntimeError):
                journey.require_disposable(Mock(side_effect=responses))

    def test_controller_and_permission_scoped(self):
        for allow in (True, False):
            self.assertEqual(journey.location_button(XML, allow), (CONTROLLER, "150", "300"))
        for xml in (XML.replace("Glascend", "Other"), XML.replace("location", "camera"),
                    XML.replace(CONTROLLER, "launcher"), XML.replace(ALLOW, ALLOW * 2),
                    XML.replace("true", "false"), XML.replace(ALLOW, ""),
                    XML.replace("foreground_only", "always"), XML.replace("200,400", "100,200")):
            self.assertIsNone(journey.location_button(xml, True))

    def test_overlay_aborts_before_tap(self):
        adb = Mock(side_effect=[XML.encode(), b"mCurrentFocus=Window{Application Not Responding: launcher}"])
        with self.assertRaises(RuntimeError):
            journey.handle_prompt(adb, False)
        self.assertEqual(adb.call_count, 2)

    def test_multi_display_null_and_duplicate_focus_handled(self):
        dumpsys = f"mCurrentFocus=null\n{FOCUS}\n{FOCUS}\n".encode()
        adb = Mock(side_effect=[XML.encode(), dumpsys, b""])
        journey.handle_prompt(adb, False)
        adb.assert_any_call("shell", "input", "tap", "150", "300")

    def test_ambiguous_non_null_focus_aborts_before_tap(self):
        dumpsys = f"{FOCUS}\nmCurrentFocus=Window{{999 u0 com.android.systemui/.Dialog}}\n".encode()
        adb = Mock(side_effect=[XML.encode(), dumpsys])
        with self.assertRaises(RuntimeError):
            journey.handle_prompt(adb, False)
        self.assertEqual(adb.call_count, 2)

    def test_transient_null_focus_retries_before_tap(self):
        adb = Mock(side_effect=[XML.encode(), b"mCurrentFocus=null", XML.encode(), FOCUS.encode(), b""])
        with patch.object(journey.time, "sleep"):
            journey.handle_prompt(adb, False)
        adb.assert_any_call("shell", "input", "tap", "150", "300")

    def test_missing_never_requested_permission_needs_evidence(self):
        dump = f"Package [{journey.APP}]\nrequested permissions:\n android.permission.ACCESS_COARSE_LOCATION\nUser 0: installed=true"
        journey.assert_permissions(Mock(return_value=dump.encode()), False)
        with self.assertRaises(RuntimeError):
            journey.assert_permissions(Mock(return_value=dump.encode()), True)
        with self.assertRaises(RuntimeError):
            journey.assert_permissions(Mock(return_value=dump.split("User")[0].encode()), False)

    def test_extra_permission_and_unknown_state_fail(self):
        for body in (b"", package(False), package(True) + b"\nandroid.permission.ACCESS_FINE_LOCATION: granted=true",
                     package(True) + b"\nandroid.permission.BLUETOOTH_CONNECT: granted=true"):
            with self.assertRaises(RuntimeError):
                journey.assert_permissions(Mock(return_value=body), True)

    @patch.dict(os.environ, CI)
    def test_dialog_and_settings_return(self):
        for api in (34, 35, 36):
            allow = api != 34
            adb = Mock(side_effect=[
                b"1", b"uid=12", str(api).encode(), package(False), XML.encode(),
                FOCUS.encode(), b"", package(allow), b"mCurrentFocus=Window{u0 com.android.settings/.Details}",
                b"", package(allow)
            ])
            tap, locate, capture = Mock(), Mock(), Mock()
            journey.exercise(adb, tap, locate, capture)
            action = ("Manage" if allow else "Settings") + " · Approximate location"
            tap.assert_called_with(action)
            locate.assert_called_with(action)
            adb.assert_any_call("shell", "input", "tap", "150", "300")
            capture.assert_called_once()

    @patch.dict(os.environ, CI)
    def test_revoke_is_coarse_only(self):
        adb = Mock(side_effect=[b"1", b"uid=12", b"36", package(True), b"", b"", package(False), b""])
        locate = Mock()
        journey.verify_relaunch(adb, Mock(), locate, Mock())
        adb.assert_any_call("shell", "pm", "revoke", journey.APP, "android.permission.ACCESS_COARSE_LOCATION")
        locate.assert_called_with("Allow · Approximate location")


class UIResourceTests(unittest.TestCase):
    def test_quantity_resources(self):
        values = Path(__file__).resolve().parents[2] / "app/src/main/res/values"
        for file, key in [("strings", "library_preview_hint"), ("widget_labels", "widget_ui_city_count")]:
            table = ET.parse(values / (file + ".xml")).find(f"plurals[@name='{key}']")
            self.assertIsNotNone(table)
            self.assertEqual({"one", "other"}, {item.get("quantity") for item in table})
            self.assertTrue(all("%1$d" in item.text for item in table))

    def test_start_and_end_padding_paired(self):
        root = Path(__file__).resolve().parents[2] / "app/src/main/res/layout"
        a = "{http://schemas.android.com/apk/res/android}"
        for layout in ("widget_flip_clock_compact.xml", "widget_quick_toggles.xml"):
            for view in ET.parse(root / layout).iter():
                self.assertEqual(a+"paddingStart" in view.attrib, a+"paddingEnd" in view.attrib, layout)

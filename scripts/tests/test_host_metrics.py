"""Exercise CI measurement and recovery paths without Android hardware."""
import contextlib
from io import StringIO
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import large_type_qa as large
import widget_metrics as metrics


class HostMetricsTests(unittest.TestCase):
    def setUp(self):
        self.logs = ["INSTRUMENTATION_RESULT: widget_host_font_scale=2.0"]
        for provider in sorted(metrics.providers()):
            for phase in ("initial", "resized"):
                self.logs.append(f"INSTRUMENTATION_RESULT: widget_metrics_{provider}_{phase}=150,3,0,0")

    def test_each_registrant_measured_and_ranking_per_phase(self):
        self.logs[1] = self.logs[1].replace("150,3,0,0", "1000,3,1,1")
        rows = metrics.parse("\n".join(self.logs), 2.0)
        self.assertEqual(70, len(rows))
        report = list(metrics.summary(rows, 2.0))
        self.assertEqual(3, len(report))
        self.assertIn("p95 150 ms", report[0])
        self.assertIn("ellipsis 1, height 1", report[-1])

    def test_incomplete_duplicate_or_wrong_provider(self):
        for lines in [self.logs[:-1], self.logs + self.logs[1:2],
                      self.logs[:-1] + [self.logs[-1].replace("com.", "other.")],
                      self.logs[:-1] + [self.logs[-1].replace("3,0,0", "3,4,0")]]:
            with self.assertRaises(ValueError):
                metrics.parse("\n".join(lines), 2.0)

    def test_actual_font_configuration_required(self):
        with self.assertRaises(ValueError):
            metrics.parse("\n".join(self.logs), 1.0)

    def test_measurement_rejects_resumed_or_unknown_start(self):
        output = "Status: ok\nLaunchState: COLD\nTotalTime: 3420\nWaitTime: 3429"
        self.assertEqual(3420, large.cold_ms(output))
        for bad in [output.replace("COLD", "HOT"), output.replace("ok", "timeout"),
                    output.replace("3420", "-1"), output + "\nTotalTime: 1"]:
            with self.assertRaises(ValueError):
                large.cold_ms(bad)

    def test_recover_font_on_ui_failure(self):
        with tempfile.TemporaryDirectory() as tmp, patch.dict(large.os.environ, {"QA_PERMISSION_JOURNEY":"false"}), \
                patch.object(large, "require_disposable"), patch.object(large, "adb", return_value=b"1.0"), \
                patch.object(large, "launch", return_value=2490), patch.object(large, "set_scale") as setter, \
                patch.object(large, "locate", side_effect=RuntimeError("tab missing")), \
                contextlib.redirect_stdout(StringIO()):
            with self.assertRaisesRegex(RuntimeError, "tab missing"):
                large.run(Path(tmp), "test.apk")
            self.assertEqual(["2.0", "1.0"], [call.args[0] for call in setter.call_args_list])

    def test_non_emulator_rejected_before_any_change(self):
        with patch.dict(large.os.environ, {"GITHUB_ACTIONS":"true", "QA_BASELINE_RUN_ID":""}), \
                patch.object(large, "adb", return_value=b"0") as adb:
            with self.assertRaisesRegex(RuntimeError, "emulator"):
                large.run(Path("unused"), "test.apk")
            adb.assert_called_once_with("shell", "getprop", "ro.kernel.qemu")

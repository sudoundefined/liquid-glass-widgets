"""Exercise the evidence verifier independently of GitHub or Android."""
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from verify_qa_evidence import verify

APK = "a" * 64
BASE = "b" * 64


class EvidenceTests(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        self.write("qa-identity.log", f"CANDIDATE_SHA256={APK}\nDEVICE_API=34\nCOMPLETE_EMULATOR_QA=PASS\n")
        self.write("runtime-page-size.log", "RUNTIME_PAGE_SIZE=4096\n")
        self.write("widget-host.log", """INSTRUMENTATION_RESULT: widget_host_previews=35\nINSTRUMENTATION_RESULT: widget_host_rendered=35
INSTRUMENTATION_RESULT: widget_host_resized=35
INSTRUMENTATION_RESULT: widget_host_duplicate=1
INSTRUMENTATION_CODE: -1
""")
        self.write("upgrade-identity.log", f"UPGRADE_IDENTITY_OK 10 -> 11\nBASELINE_SHA256_OK {BASE}\n")
        self.write("historical-upgrade.log", "HISTORICAL_UPGRADE=PASS (lower versionCode, stable signer, private-data probe retained)\n")

    def write(self, name, contents):
        (self.root / name).write_text(contents, encoding="utf-8")

    def change(self, name, old, new):
        p = self.root / name
        p.write_text(p.read_text().replace(old, new), encoding="utf-8")

    def check(self):
        verify(self.root, APK, 34, BASE)

    def rejects(self):
        with self.assertRaises((ValueError, OSError)):
            self.check()

    def test_complete_4k(self):
        self.check()

    def test_complete_16k(self):
        self.write("runtime-page-size.log", "RUNTIME_PAGE_SIZE=16384\n")
        self.check()

    def test_unmeasured_page_size(self):
        self.write("runtime-page-size.log", "RUNTIME_PAGE_SIZE=0\n")
        self.rejects()

    def test_wrong_candidate(self):
        self.change("qa-identity.log", APK, BASE)
        self.rejects()

    def test_wrong_api(self):
        self.change("qa-identity.log", "DEVICE_API=34", "DEVICE_API=35")
        self.rejects()

    def test_missing_completion(self):
        self.change("qa-identity.log", "COMPLETE_EMULATOR_QA=PASS", "")
        self.rejects()

    def test_conflicting_completion(self):
        self.change("qa-identity.log", "COMPLETE_EMULATOR_QA=PASS", "COMPLETE_EMULATOR_QA=PASS\nCOMPLETE_EMULATOR_QA=FAIL")
        self.rejects()

    def test_missing_preview_rejects_matrix(self):
        self.change("widget-host.log", "widget_host_previews=35", "widget_host_previews=34")
        self.rejects()

    def test_prefix_counter_not_exact(self):
        self.change("widget-host.log", "rendered=35", "rendered=350")
        self.rejects()

    def test_duplicate_counter(self):
        self.change("widget-host.log", "resized=35", "resized=35\nINSTRUMENTATION_RESULT: widget_host_resized=35")
        self.rejects()

    def test_wrong_instrumentation_code(self):
        self.change("widget-host.log", "CODE: -1", "CODE: -10")
        self.rejects()

    def test_wrong_baseline(self):
        self.change("upgrade-identity.log", BASE, APK)
        self.rejects()

    def test_non_increasing_version(self):
        self.change("upgrade-identity.log", "10 -> 11", "11 -> 11")
        self.rejects()

    def test_historical_skip_rejected_when_required(self):
        self.write("historical-upgrade.log", "HISTORICAL_UPGRADE=NOT_RUN\n")
        self.rejects()
        verify(self.root, APK, 34)

    def test_missing_artifact(self):
        (self.root / "widget-host.log").unlink()
        self.rejects()


if __name__ == "__main__":
    unittest.main()

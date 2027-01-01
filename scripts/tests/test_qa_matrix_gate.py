"""Shell gate integration with disposable artifacts and stub GitHub/Android tools."""
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]
SIGNER = "c" * 64


@unittest.skipUnless(all(shutil.which(x) for x in ("bash", "git", "sha256sum")), "Bash and Git required")
class GateTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        for name in ("require_qa_matrix.sh", "verify_qa_evidence.py", "verify_qa_apk.py"):
            (self.root / "scripts").mkdir(exist_ok=True)
            shutil.copyfile(ROOT / "scripts" / name, self.root / "scripts" / name)
        subprocess.run(["git", "init", "-q", str(self.root)], check=True)
        subprocess.run(["git", "-C", str(self.root), "-c", "user.email=fixture@example.invalid", "-c", "user.name=fixture", "commit", "--allow-empty", "-qm", "fixture"], check=True)
        sha = subprocess.check_output(["git", "-C", str(self.root), "rev-parse", "HEAD"], text=True).strip()
        self.fixtures = self.root / "artifacts"
        app = self.fixtures / "liquid-glass-debug-artifacts"
        app.mkdir(parents=True)
        self.apk = app / "actual-tested.apk"
        self.apk.write_bytes(b"matrix APK fixture, deliberately not a second tag build")
        self.digest = hashlib.sha256(self.apk.read_bytes()).hexdigest()
        for api in (34, 35, 36):
            d = self.fixtures / f"glasora-emulator-screenshots-api-{api}"
            d.mkdir()
            (d / "qa-identity.log").write_text(f"CANDIDATE_SHA256={self.digest}\nDEVICE_API={api}\nCOMPLETE_EMULATOR_QA=PASS\n")
            (d / "runtime-page-size.log").write_text("RUNTIME_PAGE_SIZE=4096\n")
            (d / "widget-host.log").write_text("INSTRUMENTATION_RESULT: widget_host_previews=35\nINSTRUMENTATION_RESULT: widget_host_rendered=35\nINSTRUMENTATION_RESULT: widget_host_resized=35\nINSTRUMENTATION_RESULT: widget_host_duplicate=1\nINSTRUMENTATION_CODE: -1\n")
            (d / "historical-upgrade.log").write_text("HISTORICAL_UPGRADE=NOT_RUN (no historical run ID supplied)\n")
            (d / "quick-setup.log").write_text("HOTFIX_SETUP=PASS (selection, forward/back, finish, persisted material, relaunch, permissions entry)\n")
        sources = self.root / "runs"
        sources.mkdir()
        self.fixtures.rename(sources / "123")
        self.fixtures = sources / "123"
        self.apk = self.fixtures / "liquid-glass-debug-artifacts/actual-tested.apk"
        self.permission = shutil.copytree(self.fixtures, sources / "124")
        self.upgrade = shutil.copytree(self.fixtures, sources / "125")
        for api in (34, 35, 36):
            name = f"glasora-emulator-screenshots-api-{api}"
            log = self.permission / name / "quick-setup.log"
            decision = f"LOCATION_DIALOG=PASS API={api} granted={api != 34} settings_return=PASS\n"
            if api != 34:
                decision += f"LOCATION_REVOKE=PASS API={api} cold_relaunch=PASS\n"
            log.write_text(decision + log.read_text())
            d = self.upgrade / name
            (d / "quick-setup.log").unlink()
            (d / "upgrade-identity.log").write_text("UPGRADE_IDENTITY_OK 10 -> 11\nBASELINE_SHA256_OK " + "a" * 64 + "\n")
            (d / "historical-upgrade.log").write_text("HISTORICAL_UPGRADE=PASS (lower versionCode, stable signer, private-data probe retained)\n")
        self.tool("bin/gh", """#!/bin/bash
set -eu
if [[ "$1" == api ]]; then
  if [[ "$*" == *'/jobs?'* ]]; then
    printf '%s\\n' verify 'emulator-smoke (34)' 'emulator-smoke (35)' 'emulator-smoke (36)'
  else
    echo "${TEST_RUNS:-125 123 124}"
  fi
else
  run="$3"
  shift 3
  while [[ $# -gt 0 ]]; do
    case "$1" in -n) NAME="$2"; shift 2;; -D) DIR="$2"; shift 2;; *) shift;; esac
  done
  cp -r "$FIXTURES/$run/$NAME/." "$DIR/"
fi
""")
        self.tool("sdk/build-tools/35.0.0/apksigner", f"#!/bin/bash\necho 'V2 Signer: certificate SHA-256 digest: {SIGNER}'\n")
        self.tool("sdk/build-tools/35.0.0/aapt2", """#!/bin/bash
echo "package: name='com.liquidglass.widgets' versionCode='11' versionName='1.4.3'"
""")
        self.out = self.root / "published.apk"
        # Do not inherit real CI signing or historical inputs.
        self.env = {k: v for k, v in os.environ.items() if not k.startswith(("QA_", "REQUIRE_"))}
        self.env.update(PATH=str(self.root / "bin") + os.pathsep + os.environ["PATH"], GITHUB_REPOSITORY="fixture/test",
                        GITHUB_SHA=sha, ANDROID_HOME=str(self.root / "sdk"), QA_CERT_SHA256=SIGNER,
                        QA_TAG="v1.4.3-qa1", QA_VERIFIED_APK_OUT=str(self.out), FIXTURES=str(sources))

    def tool(self, name, code):
        p = self.root / name
        p.parent.mkdir(parents=True, exist_ok=True)
        p.write_text(code)
        p.chmod(0o700)

    def run_gate(self, expect_success):
        p = subprocess.run(["bash", "scripts/require_qa_matrix.sh"], cwd=self.root, env=self.env, capture_output=True, text=True)
        self.assertEqual(p.returncode == 0, expect_success, p.stdout + p.stderr)
        if expect_success:
            self.assertEqual(self.out.read_bytes(), self.apk.read_bytes())
        else:
            self.assertFalse(self.out.exists())

    def test_missing_journey(self):
        for runs in ("123 124", "125 124", "125 123"):
            with self.subTest(runs=runs):
                self.env["TEST_RUNS"] = runs
                self.run_gate(False)

    def test_cross_build_evidence_rejected(self):
        other = self.permission / "liquid-glass-debug-artifacts/actual-tested.apk"
        other.write_bytes(b"different signed build")
        digest = hashlib.sha256(other.read_bytes()).hexdigest()
        for log in self.permission.glob("*/qa-identity.log"):
            log.write_text(log.read_text().replace(self.digest, digest))
        self.run_gate(False)

    def test_missing_revoke_fails(self):
        log = self.permission / "glasora-emulator-screenshots-api-36/quick-setup.log"
        log.write_text(log.read_text().replace("LOCATION_REVOKE=PASS", "LOCATION_REVOKE=FAIL"))
        self.run_gate(False)

    def test_mixed_journey_rejected(self):
        name = "glasora-emulator-screenshots-api-34/quick-setup.log"
        shutil.copyfile(self.fixtures / name, self.permission / name)
        self.run_gate(False)

    def test_mixed_baselines_rejected(self):
        log = self.upgrade / "glasora-emulator-screenshots-api-36/upgrade-identity.log"
        log.write_text(log.read_text().replace("a" * 64, "f" * 64))
        self.run_gate(False)

    def test_production_accepts_expected_baseline_only(self):
        self.env.update(REQUIRE_HISTORICAL_UPGRADE="1", QA_BASELINE_SHA256="a" * 64)
        self.run_gate(True)

    def test_copies_only_matrix_binary(self):
        self.run_gate(True)

    def test_wrong_binary_in_one_api_rejects_publish(self):
        p = self.fixtures / "glasora-emulator-screenshots-api-35" / "qa-identity.log"
        p.write_text(p.read_text().replace(self.digest, "f" * 64))
        self.run_gate(False)

    def test_mismatching_expected_digest_rejects(self):
        self.env["QA_EXPECTED_APK_SHA256"] = "f" * 64
        self.run_gate(False)

    def test_production_requires_historical_evidence(self):
        self.env.update(REQUIRE_HISTORICAL_UPGRADE="1", QA_BASELINE_SHA256="b" * 64)
        self.run_gate(False)


if __name__ == "__main__":
    unittest.main()

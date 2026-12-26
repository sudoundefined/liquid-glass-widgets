import importlib.util
import pathlib
import subprocess
import sys
import tempfile
import unittest

path = pathlib.Path(__file__).resolve().parents[1] / "verify_qa_apk.py"
spec = importlib.util.spec_from_file_location("verify_qa_apk", path)
qa = importlib.util.module_from_spec(spec)
spec.loader.exec_module(qa)
A, B = "ab" * 32, "cd" * 32


class VerifyQaApkTest(unittest.TestCase):
    def test_numbered_signer_and_source_stamp(self):
        self.assertEqual(A, qa.signer_fingerprint(
            f"Number of signers: 1\nSigner #1 certificate SHA-256 digest: {A}\n"
            f"Source Stamp Signer certificate SHA-256 digest: {B}\n"
            f"Signer #1 public key SHA-256 digest: {B}\n"))

    def test_scheme_specific_and_duplicate_signer(self):
        self.assertEqual(A, qa.signer_fingerprint(
            f"V2 Signer: certificate SHA-256 digest: {A}\n"
            f"V3 Signer: certificate SHA-256 digest: {A.upper()}\n"))

    def test_reject_missing_ambiguous_or_multiple(self):
        outputs = [
            f"Signer #1 public key SHA-256 digest: {A}\n",
            f"Number of signers: 2\nSigner #1 certificate SHA-256 digest: {A}\n",
            f"Signer #1 certificate SHA-256 digest: {A}\nSigner #2 certificate SHA-256 digest: {A}\n",
            f"V2 Signer: certificate SHA-256 digest: {A}\nV3 Signer: certificate SHA-256 digest: {B}\n",
            "Signer #1 certificate SHA-256 digest: 123\n",
        ]
        for result in outputs:
            with self.subTest(result=result), self.assertRaises(ValueError):
                qa.signer_fingerprint(result)

    def test_normalization(self):
        self.assertEqual(A, qa.normalize_fingerprint(":".join(["AB"] * 32)))
        for invalid in ("", "abc", "not-a-hash", A + "0"):
            with self.assertRaises(ValueError):
                qa.normalize_fingerprint(invalid)

    def test_badging(self):
        self.assertEqual(("com.liquidglass.widgets", 7, "1.3.3"),
            qa.apk_identity("package: name='com.liquidglass.widgets' versionCode='7' versionName='1.3.3'"))
        with self.assertRaises(ValueError):
            qa.apk_identity("no metadata")

    def test_upgrade_identity(self):
        old = (A, ("com.liquidglass.widgets", 6, "1.3.2"))
        new = (A, ("com.liquidglass.widgets", 7, "1.3.3"))
        qa.verify_upgrade(old, new, B, A)
        for previous in (new, (B, old[1]), (A, ("other.package", 6, "1.3.2"))):
            with self.assertRaises(ValueError):
                qa.verify_upgrade(previous, new, B, A)

    def test_cli_historical_checksum_version_and_tag_gate(self):
        # Stub Android tools: this exercises CLI wiring/failure handling, not cryptography.
        with tempfile.TemporaryDirectory() as temp:
            root = pathlib.Path(temp)
            older = root / "older.apk"
            older.write_bytes(b"historical fixture")
            newer = root / "newer.apk"
            newer.write_bytes(b"candidate fixture")
            signer = root / "apksigner"
            signer.write_text("#!/bin/bash\necho 'V2 Signer: certificate SHA-256 digest: " + A + "'\n")
            aapt = root / "aapt2"
            aapt.write_text("#!/bin/bash\n"
                            "case \"$3\" in *older.apk) code=6; version=1.3.2;; *) code=7; version=1.3.3;; esac\n"
                            "echo \"package: name='com.liquidglass.widgets' versionCode='$code' versionName='$version'\"\n")
            signer.chmod(0o700)
            aapt.chmod(0o700)
            prefix = [sys.executable, str(path), "--build-tools", str(root),
                      "--apk", str(newer), "--expected-signer", A]
            good = subprocess.run(prefix + ["--baseline", str(older), "--baseline-sha256",
                                            qa.file_hash(older), "--tag", "v1.3.3-qa1"],
                                  capture_output=True, text=True)
            self.assertEqual(0, good.returncode, good.stderr)
            self.assertIn("UPGRADE_IDENTITY_OK 6 -> 7", good.stdout)
            for args in (["--tag", "v1.3.2-qa1"],
                         ["--baseline", str(older), "--baseline-sha256", B],
                         ["--baseline", str(newer), "--baseline-sha256", qa.file_hash(newer)],
                         ["--baseline", str(older)]):
                result = subprocess.run(prefix + args, capture_output=True, text=True)
                self.assertNotEqual(0, result.returncode, args)
            signer.write_text("#!/bin/bash\nexit 1\n")
            self.assertNotEqual(0, subprocess.run(prefix, capture_output=True).returncode)


if __name__ == "__main__":
    unittest.main()

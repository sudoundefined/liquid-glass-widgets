"""Real JDK signing fixtures; keys are temporary test-only and never used for an APK."""
import hashlib
import importlib.util
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parents[2]
spec = importlib.util.spec_from_file_location("verify_release_manifest", ROOT/"scripts/verify_release_manifest.py")
manifest = importlib.util.module_from_spec(spec)
spec.loader.exec_module(manifest)
A = manifest.A


class ManifestTests(unittest.TestCase):
    def setUp(self):
        self.registry = json.loads((ROOT/"registry/widget-parity-manifest.json").read_text())
        self.root = ET.Element("manifest", {"package": manifest.PKG, A+"versionName": "1.4.2", A+"versionCode": "10"})
        self.sdk = ET.SubElement(self.root, "uses-sdk", {A+"minSdkVersion":"34", A+"targetSdkVersion":"36"})
        self.app = ET.SubElement(self.root, "application", {A+"usesCleartextTraffic":"false"})
        for w in self.registry["widgets"]:
            r = ET.SubElement(self.app, "receiver", {A+"name":manifest.PKG+"."+w["provider"]})
            ET.SubElement(r, "meta-data", {A+"name":"android.appwidget.provider"})
    def verify(self):
        manifest.verify_manifest(ET.tostring(self.root),self.registry,"1.4.2",10)
    def test_exact(self):
        self.verify()
    def test_reject_provider_removed(self):
        self.app.remove(self.app.find("receiver"))
        with self.assertRaises(ValueError): self.verify()
    def test_reject_debuggable(self):
        self.app.set(A+"debuggable","true")
        with self.assertRaises(ValueError): self.verify()
    def test_reject_precise_location(self):
        ET.SubElement(self.root, "uses-permission", {A+"name":"android.permission.ACCESS_FINE_LOCATION"})
        with self.assertRaises(ValueError): self.verify()
    def test_reject_wrong_sdk(self):
        self.sdk.set(A+"targetSdkVersion","35")
        with self.assertRaises(ValueError): self.verify()
    def test_reject_cleartext(self):
        self.app.set(A+"usesCleartextTraffic","true")
        with self.assertRaises(ValueError): self.verify()
    def test_reject_version(self):
        self.root.set(A+"versionCode","9")
        with self.assertRaises(ValueError): self.verify()


@unittest.skipUnless(shutil.which("java") and shutil.which("keytool"), "JDK required")
class SigningTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.temp = tempfile.TemporaryDirectory()
        cls.addClassCleanup(cls.temp.cleanup)
        cls.dir = Path(cls.temp.name)
        cls.password = "fixture-only-123"
        key = cls.dir/"fixture.p12"
        subprocess.run(["keytool","-genkeypair","-alias","fixture","-keyalg","RSA","-keysize","2048",
                        "-dname","CN=Test Upload","-validity","30","-storetype","PKCS12",
                        "-keystore",str(key),"-storepass",cls.password,"-keypass",cls.password],
                       check=True,capture_output=True)
        der = subprocess.check_output(["keytool","-exportcert","-alias","fixture","-keystore",str(key),"-storepass",cls.password])
        cls.pin = hashlib.sha256(der).hexdigest()
        cls.env = {**os.environ,"RELEASE_STORE_FILE":str(key),"RELEASE_STORE_PASSWORD":cls.password,
                   "RELEASE_KEY_ALIAS":"fixture","RELEASE_KEY_PASSWORD":cls.password,
                   "RELEASE_CERT_SHA256":cls.pin,"QA_CERT_SHA256":"f"*64}
        cls.bundle = cls.dir/"bundle.aab"
        with zipfile.ZipFile(cls.bundle,"w") as z:
            for name in ("base/manifest/AndroidManifest.xml","base/dex/classes.dex","BundleConfig.pb"):
                z.writestr(name,b"fixture only")
        cls.unsigned = cls.dir/"unsigned.aab"
        shutil.copyfile(cls.bundle,cls.unsigned)
        signer = ["jarsigner"] if shutil.which("jarsigner") else ["java","-m","jdk.jartool/sun.security.tools.jarsigner.Main"]
        subprocess.run(signer+["-keystore",str(key),"-storepass",cls.password,str(cls.bundle),"fixture"],
                       check=True,capture_output=True)
    def check(self, *args, expected=0, env=None):
        p = subprocess.run(["java",str(ROOT/"scripts/VerifyReleaseSigner.java"),*map(str,args)],
                           env=self.env if env is None else env,capture_output=True,text=True)
        self.assertEqual(p.returncode,expected,p.stdout+p.stderr)
    def test_pinned_keystore(self):
        self.check("keystore")
    def test_qa_cannot_be_production(self):
        self.check("keystore",expected=1,env={**self.env,"QA_CERT_SHA256":self.pin})
    def test_wrong_pin(self):
        self.check("keystore",expected=1,env={**self.env,"RELEASE_CERT_SHA256":"a"*64})
    def test_missing_pin(self):
        env = {**self.env}
        env.pop("RELEASE_CERT_SHA256")
        self.check("keystore",expected=1,env=env)
    def test_wrong_password(self):
        self.check("keystore",expected=1,env={**self.env,"RELEASE_KEY_PASSWORD":"wrong"})
    def test_signed_bundle(self):
        self.check("bundle",self.bundle)
    def test_unsigned_bundle(self):
        self.check("bundle",self.unsigned,expected=1)
    def test_reject_extra_unsigned_payload(self):
        extra = self.dir/"extra.aab"
        shutil.copyfile(self.bundle,extra)
        with zipfile.ZipFile(extra,"a") as z: z.writestr("base/assets/extra","unsigned")
        self.check("bundle",extra,expected=1)
    def test_reject_tampered_entry(self):
        bad = self.dir/"tampered.aab"
        with zipfile.ZipFile(self.bundle) as src, zipfile.ZipFile(bad,"w") as dst:
            for entry in src.infolist():
                dst.writestr(entry,b"modified" if entry.filename=="base/dex/classes.dex" else src.read(entry))
        self.check("bundle",bad,expected=1)


class SourceGuardTests(unittest.TestCase):
    def test_no_raw_error_in_weather_or_diagnostics(self):
        base=ROOT/"app/src/main/java/com/liquidglass/widgets"
        weather=(base/"core/data/WeatherRepository.kt").read_text()
        settings=(base/"studio/SettingsScreen.kt").read_text()
        self.assertNotIn("err.message",weather)
        self.assertNotIn('wx.lastError ?:',settings)
        self.assertNotIn('cur.lastError ?:',settings)
        self.assertNotIn("pruneOrphanOverrides",settings)
        self.assertIn("if (err is CancellationException) throw err",weather)
    def test_release_gates_not_bypassed(self):
        gradle=(ROOT/"app/build.gradle.kts").read_text()
        workflow=(ROOT/".github/workflows/production-candidate.yml").read_text()
        self.assertIn('VerifyReleaseSigner.java',gradle)
        self.assertIn('isMinifyEnabled = true',gradle)
        self.assertIn('isShrinkResources = true',gradle)
        self.assertIn('contents: read',workflow)
        self.assertIn('environment: production-signing',workflow)
        self.assertIn('VerifyReleaseSigner.java bundle',workflow)
        self.assertNotIn('gh release create',workflow)
        self.assertNotIn('publishRelease',workflow)

if __name__ == "__main__":
    unittest.main()

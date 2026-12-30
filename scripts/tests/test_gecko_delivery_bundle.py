import sys
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
from check_gecko_delivery_bundle import check_bundle, check_base_manifest


class DeliveryBundleTests(unittest.TestCase):
    def check(self, additions, omitted=()):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "fixture.aab"
            entries = [
                "base/manifest/AndroidManifest.xml",
                "gecko_feature/manifest/AndroidManifest.xml",
                "gecko_feature/lib/arm64-v8a/libxul.so",
                "gecko_feature/lib/x86_64/libxul.so",
                "gecko_feature/assets/omni.ja",
            ]
            with ZipFile(path, "w") as z:
                for name in entries + additions:
                    if name not in omitted:
                        z.writestr(name, b"fixture")
            return check_bundle(path)

    def test_base_provider_fails_closed(self):
        with self.assertRaisesRegex(ValueError, "NO-GO"):
            check_base_manifest('E: provider\nA: android:name="org.mozilla.gecko.GeckoClipboardContentProvider"')

    def test_no_provider_manifest(self):
        check_base_manifest('E: provider\nA: android:name="androidx.startup.InitializationProvider"')

    def test_module_layout(self):
        abis, _ = self.check([])
        self.assertEqual(abis, ["arm64-v8a", "x86_64"])

    def test_reject_base_leak(self):
        with self.assertRaisesRegex(ValueError, "unexpectedly present"):
            self.check(["base/lib/arm64-v8a/libxul.so"])

    def test_require_arm64_and_emulator(self):
        with self.assertRaisesRegex(ValueError, "Missing ARM64"):
            self.check([], ("gecko_feature/lib/arm64-v8a/libxul.so",))

    def test_require_assets(self):
        with self.assertRaisesRegex(ValueError, "Missing Gecko resource"):
            self.check([], ("gecko_feature/assets/omni.ja",))

    def test_require_feature_manifest(self):
        with self.assertRaisesRegex(ValueError, "Missing gecko_feature manifest"):
            self.check([], ("gecko_feature/manifest/AndroidManifest.xml",))

if __name__ == "__main__":
    unittest.main()

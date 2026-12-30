import hashlib
import sys
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import patch
from zipfile import ZipFile

HERE = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(HERE))
import build_native
import configure_tv
import verify_apk

def elf_arm64_fixture():
    header = bytearray(64)
    header[:4] = b"\x7fELF"
    header[4:7] = bytes([2, 1, 1])
    header[16:18] = (3).to_bytes(2, "little")
    header[18:20] = (183).to_bytes(2, "little")
    return bytes(header)


class BuildPolicyTests(unittest.TestCase):
    def test_unsupported_host_fails_without_writes(self):
        with patch.object(build_native.platform, "system", return_value="Windows"):
            with self.assertRaisesRegex(RuntimeError, "Linux x86-64"):
                build_native.require_resources(Path("not-created") / "build")

    def test_unreviewed_recipe_cannot_write_or_run_upstream(self):
        with tempfile.TemporaryDirectory() as tmp:
            workspace = Path(tmp) / "never-created"
            output = Path(tmp) / "never-created-output"
            with patch.object(build_native, "run") as run, patch.object(build_native, "require_resources") as resources:
                with self.assertRaisesRegex(RuntimeError, "independent browser extension security"):
                    build_native.do_build(workspace, output, build_native.locked())
                run.assert_not_called()
                resources.assert_not_called()
            self.assertFalse(workspace.exists())
            self.assertFalse(output.exists())

    def test_preflight_aggregates_wsl_and_capacity_stop_reasons(self):
        with tempfile.TemporaryDirectory() as tmp:
            workspace = Path(tmp) / "not-created"
            with patch.object(build_native.platform, "system", return_value="Linux"), \
                 patch.object(build_native.platform, "machine", return_value="x86_64"), \
                 patch.object(build_native.platform, "release", return_value="microsoft-standard-WSL2"), \
                 patch.object(build_native.shutil, "which", return_value=None), \
                 patch.object(build_native.shutil, "disk_usage", return_value=SimpleNamespace(free=82 * 1024 ** 3)):
                issues = build_native.preflight_blockers(workspace)
            for message in ["WSL sparse disk", "120 GiB", "git and JDK keytool"]:
                self.assertTrue(any(message in issue for issue in issues), issues)
            self.assertFalse(workspace.exists())

    def test_missing_signature_tool_fails(self):
        with self.assertRaisesRegex(ValueError, "signature verification is mandatory"):
            verify_apk.verify(Path("not-present.apk"), "io.rudycity.tvbrowser.chromium", "aapt", None)

    def test_unrelated_arm64_library_is_not_engine(self):
        with tempfile.TemporaryDirectory() as tmp:
            apk = Path(tmp) / "not-browser.apk"
            with ZipFile(apk, "w") as z:
                z.writestr("AndroidManifest.xml", b"xml")
                z.writestr("classes.dex", b"dex")
                z.writestr("lib/arm64-v8a/libhelper.so", elf_arm64_fixture())
            with self.assertRaisesRegex(ValueError, "Missing expected Chromium"):
                verify_apk.verify(apk, "io.rudycity.tvbrowser.chromium", "aapt", "apksigner")

    def test_signature_failure_and_no_leanback_fail(self):
        import subprocess
        with tempfile.TemporaryDirectory() as tmp:
            apk = Path(tmp) / "native.apk"
            with ZipFile(apk, "w") as z:
                z.writestr("AndroidManifest.xml", b"xml")
                z.writestr("classes.dex", b"dex")
                z.writestr("lib/arm64-v8a/libchrome.so", elf_arm64_fixture())
            badging = SimpleNamespace(stdout="package: name='io.rudycity.tvbrowser.chromium'\nsdkVersion:'29'\nleanback\n")
            failure = subprocess.CalledProcessError(1, "apksigner")
            with patch.object(verify_apk.subprocess, "run", side_effect=[badging, failure]):
                with self.assertRaises(subprocess.CalledProcessError):
                    verify_apk.verify(apk, "io.rudycity.tvbrowser.chromium", "aapt", "apksigner")
            with patch.object(verify_apk.subprocess, "run", side_effect=[badging, SimpleNamespace(stdout="verified"), SimpleNamespace(stdout="feature leanback")]):
                with self.assertRaisesRegex(ValueError, "No Android TV launcher"):
                    verify_apk.verify(apk, "io.rudycity.tvbrowser.chromium", "aapt", "apksigner")

    def test_pinned_upstream(self):
        v = build_native.locked()
        self.assertEqual(v["chromium_version"], "157.0.8103.78")
        self.assertEqual(len(v["upstream_commit"]), 40)
        self.assertEqual(v["minimum_android_api"], 29)

    def test_mutable_extension_url_replaced(self):
        old = build_native.MUTABLE_EXTENSION_URL
        x = build_native.patch_gclient("'" + old + "'", "file:///verified/titanium.crx")
        self.assertNotIn("releases/latest/download", x)
        self.assertIn("file:///verified/titanium.crx", x)
        for raw, url in [("no match", "file:///ok"),
                         (old, "https://untrusted.example/x.crx")]:
            with self.assertRaises(ValueError):
                build_native.patch_gclient(raw, url)

    def test_build_hook_fail_closed(self):
        output = build_native.patch_build(
            "source $SCRIPT_DIR/patch.sh\ngn gen out/Default\n")
        self.assertLess(output.index("configure_tv.py"), output.index("gn gen"))
        with self.assertRaises(ValueError):
            build_native.patch_build("echo no-hook")

    def test_gn_package_override(self):
        old = 'chrome_public_manifest_package = "io.github.jqssun.helium"\n'
        new = build_native.patch_args(old + "is_desktop_android = true\n",
                                      "io.rudycity.tvbrowser.chromium")
        self.assertIn('io.rudycity.tvbrowser.chromium"', new)
        self.assertNotIn('io.github.jqssun.helium', new)
        with self.assertRaises(ValueError):
            build_native.patch_args(old, "io.rudycity.tvbrowser.chromium")

    def test_leanback_manifest(self):
        xml = ('<manifest xmlns:android="http://schemas.android.com/apk/res/android">'
               '<application><activity-alias><intent-filter>'
               '<category android:name="android.intent.category.LAUNCHER" />'
               '</intent-filter></activity-alias></application></manifest>')
        result = configure_tv.rewrite(xml)
        self.assertIn("android.intent.category.LEANBACK_LAUNCHER", result)
        self.assertIn('android.hardware.touchscreen" android:required="false"', result)
        with self.assertRaises(ValueError):
            configure_tv.rewrite(result)
        with self.assertRaises(ValueError):
            configure_tv.rewrite("<manifest><application /></manifest>")

    def test_native_apk_requires_binary_and_known_package(self):
        with tempfile.TemporaryDirectory() as tmp:
            apk = Path(tmp) / "native.apk"
            with ZipFile(apk, "w") as z:
                z.writestr("AndroidManifest.xml", b"xml")
                z.writestr("classes.dex", b"dex")
                z.writestr("lib/arm64-v8a/libmonochrome.so", elf_arm64_fixture())
            with patch.object(verify_apk.subprocess, "run", return_value=SimpleNamespace(
                    stdout="package: name='io.rudycity.tvbrowser.chromium'\nsdkVersion:'29'\nandroid.intent.category.LEANBACK_LAUNCHER\n")):
                sha = verify_apk.verify(apk, "io.rudycity.tvbrowser.chromium", "aapt", "apksigner")
            self.assertEqual(sha, hashlib.sha256(apk.read_bytes()).hexdigest())
            with patch.object(verify_apk.subprocess, "run", return_value=SimpleNamespace(
                    stdout="package: name='wrong.package'\nsdkVersion:'29'\nandroid.intent.category.LEANBACK_LAUNCHER\n")):
                with self.assertRaises(ValueError):
                    verify_apk.verify(apk, "io.rudycity.tvbrowser.chromium", "aapt", "apksigner")

    def test_reject_fake_or_wrong_architecture_native_binaries(self):
        self.assertTrue(verify_apk.valid_arm64_elf(elf_arm64_fixture()))
        for invalid in [b"native", b"\\x7fELF", elf_arm64_fixture()[:63]]:
            self.assertFalse(verify_apk.valid_arm64_elf(invalid))
        x86_64 = bytearray(elf_arm64_fixture())
        x86_64[18:20] = (62).to_bytes(2, "little")
        self.assertFalse(verify_apk.valid_arm64_elf(x86_64))
        with tempfile.TemporaryDirectory() as tmp:
            apk = Path(tmp) / "fake-native.apk"
            with ZipFile(apk, "w") as z:
                z.writestr("AndroidManifest.xml", b"xml")
                z.writestr("classes.dex", b"dex")
                z.writestr("lib/arm64-v8a/libchrome.so", b"not-an-elf")
            with self.assertRaisesRegex(ValueError, "ELF64 AArch64"):
                verify_apk.verify(apk, "io.rudycity.tvbrowser.chromium", "aapt", "apksigner")

    def test_reject_fake_apk_without_native_engine(self):
        with tempfile.TemporaryDirectory() as tmp:
            apk = Path(tmp) / "webview.apk"
            with ZipFile(apk, "w") as z:
                z.writestr("AndroidManifest.xml", b"xml")
                z.writestr("classes.dex", b"dex")
            with self.assertRaises(ValueError):
                verify_apk.verify(apk, "io.rudycity.tvbrowser.chromium", "aapt", "apksigner")

if __name__ == "__main__":
    unittest.main()

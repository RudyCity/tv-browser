import importlib.util
from pathlib import Path
import unittest

spec = importlib.util.spec_from_file_location(
    "android_version", Path(__file__).resolve().parents[1] / "android-version.py")
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)


class AndroidVersionTest(unittest.TestCase):
    def test_reads_exact_version(self):
        self.assertEqual(("23", "0.8.11"), module.parse_android_version(
            "defaultConfig {\n  versionCode 23\n  versionName '0.8.11'\n}"))

    def test_rejects_missing_duplicate_or_malformed_version(self):
        for text in (
            "versionCode 23",
            "versionCode 23\nversionName 'x'",
            "versionCode 23\nversionCode 24\nversionName '0.8.11'",
            "versionCode 23\nversionName '0.8.11'\nversionName '0.8.12'",
            "versionCode 23\nversionName '0.8.11'\nversionName dynamicVersion",
            "versionCode 23\nversionCode dynamicCode\nversionName '0.8.11'",
        ):
            with self.subTest(text=text), self.assertRaises(ValueError):
                module.parse_android_version(text)

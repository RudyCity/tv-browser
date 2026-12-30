#!/usr/bin/env python3
"""Check genuine Gecko libraries/assets are only in the optional signed AAB module.

This is a layout gate. It does not prove that Play can deliver the feature or
that the Gecko process starts on a given device.
"""
import argparse
import subprocess
from pathlib import Path
from zipfile import ZipFile


def check_bundle(path):
    with ZipFile(path) as bundle:
        if bundle.testzip():
            raise ValueError("Corrupt bundle ZIP")
        names = bundle.namelist()
        if len(names) != len(set(names)):
            raise ValueError("Duplicate bundle members")
        for module in ("base", "gecko_feature"):
            if f"{module}/manifest/AndroidManifest.xml" not in names:
                raise ValueError(f"Missing {module} manifest")
        leaked = [n for n in names if n.startswith("base/")
                  and n.endswith(("/libxul.so", "/libmozglue.so", "/omni.ja"))]
        if leaked:
            raise ValueError("Gecko engine bytes unexpectedly present in base")
        abis = sorted({n.split("/")[2] for n in names
                       if n.startswith("gecko_feature/lib/")
                       and n.endswith("/libxul.so")})
        if not {"arm64-v8a", "x86_64"}.issubset(abis):
            raise ValueError("Missing ARM64 or x86_64 Gecko split library")
        if not any(n.startswith("gecko_feature/") and n.endswith("/omni.ja")
                   for n in names):
            raise ValueError("Missing Gecko resource archive")
        sizes = {}
        for module in ("base", "gecko_feature"):
            sizes[module] = sum(i.compress_size for i in bundle.infolist()
                                if i.filename.startswith(module + "/"))
        return abis, sizes


def check_base_manifest(tree):
    # The feature-only Java prototype cannot instantiate Mozilla's eagerly
    # initialized clipboard provider before its DEX is present. Do not ship
    # this known crash. This gate must be revisited if a future architecture
    # intentionally puts the unmodified provider implementation in the base.
    if "org.mozilla.gecko.GeckoClipboardContentProvider" in tree:
        raise ValueError("NO-GO: base manifest declares Gecko clipboard provider before feature code is installed")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("bundle", type=Path)
    parser.add_argument("--base-apk", type=Path)
    parser.add_argument("--aapt")
    args = parser.parse_args()
    if bool(args.base_apk) != bool(args.aapt):
        parser.error("Pass both --base-apk and --aapt for the base startup gate")
    abis, sizes = check_bundle(args.bundle)
    print("Bundle ZIP layout PASS; Gecko ABIs:", ", ".join(abis))
    print("Compressed module entries (not Play download size):", sizes)
    if args.base_apk:
        manifest = subprocess.run([args.aapt, "dump", "xmltree", str(args.base_apk),
                                   "AndroidManifest.xml"], capture_output=True, text=True, check=True).stdout
        check_base_manifest(manifest)
        print("Base manifest eager-provider gate PASS (runtime still NOT tested)")
    else:
        print("Base manifest eager-provider gate NOT RUN; do not distribute")

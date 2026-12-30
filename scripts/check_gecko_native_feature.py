#!/usr/bin/env python3
"""Check native-only optional delivery against the exact original Gecko AAR.

Structural and byte-integrity evidence only. Device startup and delivery remain
separate mandatory gates.
"""
import argparse
import hashlib
import struct
from zipfile import ZipFile

PROVIDER = b"Lorg/mozilla/gecko/GeckoClipboardContentProvider;"
PIN = "8b8c3b677f8aac38d77bf4ebc7c7790d98bdb975802896687a9bd34623c95aea"


def defines_class(data, descriptor):
    if data[:4] != b"dex\n" or len(data) < 112:
        raise ValueError("Invalid DEX")
    strings, string_off, types, type_off = struct.unpack_from("<4I", data, 56)
    definitions, definition_off = struct.unpack_from("<2I", data, 96)
    for i in range(definitions):
        typ = struct.unpack_from("<I", data, definition_off + 32*i)[0]
        if typ >= types:
            raise ValueError("Invalid class type index")
        idx = struct.unpack_from("<I", data, type_off + 4*typ)[0]
        if idx >= strings:
            raise ValueError("Invalid type string index")
        pos = struct.unpack_from("<I", data, string_off + 4*idx)[0]
        while data[pos] & 128:
            pos += 1
        pos += 1
        if data[pos:data.index(0, pos)] == descriptor:
            return True
    return False


def verify(bundle, aar):
    with open(aar, "rb") as f:
        if hashlib.file_digest(f, "sha256").hexdigest() != PIN:
            raise ValueError("Unexpected official Gecko AAR hash")
    with ZipFile(bundle) as z, ZipFile(aar) as a:
        if z.testzip() or len(z.namelist()) != len(set(z.namelist())):
            raise ValueError("Invalid bundle archive")
        n = set(z.namelist())
        if "gecko_feature/manifest/AndroidManifest.xml" not in n:
            raise ValueError("Missing optional feature")
        if z.read("base/assets/omni.ja") != a.read("assets/omni.ja"):
            raise ValueError("Gecko omni not unchanged in base")
        if "gecko_feature/assets/omni.ja" in n:
            raise ValueError("Duplicate optional omni")
        libs = {x for x in a.namelist() if x.startswith("jni/") and x.endswith(".so")}
        actual = {x for x in n if x.startswith("gecko_feature/lib/") and x.endswith(".so")}
        expected = {"gecko_feature/lib/" + x[4:] for x in libs}
        if actual != expected:
            raise ValueError("Native feature membership mismatch")
        for name in libs:
            part = name[4:]
            if "base/lib/" + part in n or z.read("gecko_feature/lib/" + part) != a.read(name):
                raise ValueError("Native library is duplicated or changed: " + name)
        owners = [name for name in n if name.endswith(".dex") and defines_class(z.read(name), PROVIDER)]
        if len(owners) != 1 or not owners[0].startswith("base/dex/"):
            raise ValueError("Provider class must be defined exactly once in base")
        return len(libs), owners[0]


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("bundle")
    parser.add_argument("aar")
    args = parser.parse_args()
    count, owner = verify(args.bundle, args.aar)
    print(f"Native feature layout PASS: {count} byte-identical libraries, original omni in base, provider defined in {owner}")
    print("Runtime, provider behavior and actual delivery still require separate verification.")

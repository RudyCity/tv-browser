"""Read a single Android version from the committed Gradle configuration."""

from pathlib import Path
import re
import sys


def parse_android_version(text):
    codes = re.findall(r"^[ \t]*versionCode[ \t]+([^\r\n]+)$", text, re.MULTILINE)
    names = re.findall(r"^[ \t]*versionName[ \t]+([^\r\n]+)$", text, re.MULTILINE)
    if len(codes) != 1 or len(names) != 1:
        raise ValueError("Expected one versionCode and one versionName")
    code = re.fullmatch(r"[1-9][0-9]*", codes[0].strip())
    name = re.fullmatch(r"""(['"])([0-9]+\.[0-9]+\.[0-9]+)\1""", names[0].strip())
    if code is None or name is None:
        raise ValueError("Expected a numeric versionCode and semantic versionName")
    return code.group(), name.group(2)


def main():
    try:
        print(*parse_android_version(Path("app/build.gradle").read_text(encoding="utf-8")))
    except (OSError, ValueError) as error:
        print(error, file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())

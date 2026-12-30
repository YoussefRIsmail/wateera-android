#!/usr/bin/env python3
"""Verify XML validity, uniqueness, and 100% key parity across all 7 Wateera strings.xml files."""
import glob
import sys
import xml.etree.ElementTree as ET


def main() -> int:
    paths = sorted(glob.glob("app/src/main/res/values*/strings.xml"))
    if len(paths) < 7:
        print(f"ERROR: Expected at least 7 strings.xml files, found {len(paths)}: {paths}")
        return 1

    key_sets = {}
    for path in paths:
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError as exc:
            print(f"ERROR: Invalid XML in {path}: {exc}")
            return 1

        keys = [el.attrib.get("name", "") for el in root.findall("string")]
        if "" in keys:
            print(f"ERROR: Empty string name attribute in {path}")
            return 1
        if len(keys) != len(set(keys)):
            dupes = sorted({k for k in keys if keys.count(k) > 1})
            print(f"ERROR: Duplicate keys in {path}: {dupes}")
            return 1

        key_sets[path] = set(keys)
        print(f"OK  {path}: {len(keys)} keys")

    base_path = paths[0]
    base_keys = key_sets[base_path]
    ok = True
    for path in paths[1:]:
        missing = sorted(base_keys - key_sets[path])
        extra = sorted(key_sets[path] - base_keys)
        if missing or extra:
            print(f"ERROR: Key mismatch in {path} (vs {base_path}):")
            if missing:
                print(f"  Missing: {missing}")
            if extra:
                print(f"  Extra:   {extra}")
            ok = False

    if not ok:
        return 1

    print(f"SUCCESS: 100% key parity verified across {len(paths)} locales ({len(base_keys)} keys each).")
    return 0


if __name__ == "__main__":
    sys.exit(main())

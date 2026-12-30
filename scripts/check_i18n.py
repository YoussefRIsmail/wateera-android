#!/usr/bin/env python3
"""Verify XML validity, key uniqueness, 100% key parity, placeholder parity, and literal-% safety across all 7 Wateera strings.xml files."""
import glob
import re
import sys
import xml.etree.ElementTree as ET

PLACEHOLDER_RE = re.compile(r"%(\d+\$)?([sdfoxXegcbrh])")


def extract_placeholders(text: str, formatted_attr: str) -> list[str]:
    if formatted_attr == "false":
        return []
    cleaned = text.replace("%%", "")
    tokens = [f"%{idx or ''}{conv}" for idx, conv in PLACEHOLDER_RE.findall(cleaned)]
    # Detect raw unescaped '%' that isn't a valid format specifier
    stripped = PLACEHOLDER_RE.sub("", cleaned)
    if "%" in stripped:
        raise ValueError(f"Unescaped literal '%' without formatted=\"false\" in: {text!r}")
    return sorted(tokens)


def main() -> int:
    paths = sorted(glob.glob("app/src/main/res/values*/strings.xml"))
    if len(paths) < 7:
        print(f"ERROR: Expected at least 7 strings.xml files, found {len(paths)}: {paths}")
        return 1

    key_maps: dict[str, dict[str, list[str]]] = {}
    for path in paths:
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError as exc:
            print(f"ERROR: Invalid XML in {path}: {exc}")
            return 1

        entries: dict[str, list[str]] = {}
        for el in root.findall("string"):
            name = el.attrib.get("name", "")
            if not name:
                print(f"ERROR: Empty string name attribute in {path}")
                return 1
            if name in entries:
                print(f"ERROR: Duplicate key '{name}' in {path}")
                return 1
            body = "".join(el.itertext())
            try:
                placeholders = extract_placeholders(body, el.attrib.get("formatted", "true"))
            except ValueError as exc:
                print(f"ERROR: {path} key '{name}': {exc}")
                return 1
            entries[name] = placeholders

        key_maps[path] = entries
        print(f"OK  {path}: {len(entries)} keys")

    base_path = "app/src/main/res/values/strings.xml"
    if base_path not in key_maps:
        base_path = paths[0]
    base_entries = key_maps[base_path]
    base_keys = set(base_entries.keys())

    ok = True
    for path, entries in key_maps.items():
        if path == base_path:
            continue
        keys = set(entries.keys())
        missing = sorted(base_keys - keys)
        extra = sorted(keys - base_keys)
        if missing or extra:
            print(f"ERROR: Key mismatch in {path} (vs {base_path}):")
            if missing:
                print(f"  Missing: {missing}")
            if extra:
                print(f"  Extra:   {extra}")
            ok = False
        for k in sorted(base_keys & keys):
            if entries[k] != base_entries[k]:
                print(
                    f"ERROR: Placeholder mismatch for '{k}' in {path}: "
                    f"got {entries[k]}, expected {base_entries[k]} (from {base_path})"
                )
                ok = False

    if not ok:
        return 1

    print(
        f"SUCCESS: 100% key & placeholder parity verified across {len(paths)} locales "
        f"({len(base_keys)} keys each)."
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())

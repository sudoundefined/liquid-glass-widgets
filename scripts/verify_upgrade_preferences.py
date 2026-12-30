#!/usr/bin/env python3
"""Compare selected nonempty, app-created DataStore JSON values across a QA upgrade.

Only for synthetic test data on a disposable emulator. Never logs values.
AndroidX Preferences proto: PreferenceMap.preferences (map field 1), map key
(field 1), map Value (field 2), Value.string (field 5). Unknown fields skipped.
"""
import argparse
import json
from pathlib import Path

MAX_BYTES = 4 * 1024 * 1024
REQUIRED_KEYS = {"studio_ui_prefs", "glass_config", "quick_notes_list", "tasks_list", "saved_glass_presets"}


def read_varint(data, pos):
    value = 0
    for shift in range(0, 70, 7):
        if pos >= len(data):
            raise ValueError("Truncated varint")
        byte = data[pos]
        pos += 1
        value |= (byte & 127) << shift
        if byte < 128:
            return value, pos
    raise ValueError("Oversized varint")


def fields(data):
    pos = 0
    while pos < len(data):
        tag, pos = read_varint(data, pos)
        number, wire = tag >> 3, tag & 7
        if number == 0:
            raise ValueError("Invalid field")
        if wire == 0:
            value, pos = read_varint(data, pos)
        elif wire == 2:
            size, pos = read_varint(data, pos)
            if size > len(data) - pos:
                raise ValueError("Truncated length-delimited field")
            value = data[pos:pos+size]
            pos += size
        elif wire in (1, 5):
            length = 8 if wire == 1 else 4
            if pos + length > len(data):
                raise ValueError("Truncated fixed field")
            value = data[pos:pos+length]
            pos += length
        else:
            raise ValueError("Unsupported protobuf wire type")
        yield number, wire, value


def one(data, field):
    matches = [v for n, w, v in fields(data) if n == field and w == 2]
    if len(matches) != 1:
        raise ValueError("Missing or duplicate map field")
    return matches[0]


def parse(data):
    if len(data) > MAX_BYTES:
        raise ValueError("Fixture exceeds size limit")
    result = {}
    for n, w, entry in fields(data):
        if (n, w) != (1, 2):
            continue
        key = one(entry, 1).decode("utf-8")
        if key not in REQUIRED_KEYS:
            continue
        if key in result:
            raise ValueError("Duplicate fixture key")
        result[key] = json.loads(one(one(entry, 2), 5).decode("utf-8"))
    return result


def compare(before, after):
    old, new = parse(before), parse(after)
    for key in sorted(REQUIRED_KEYS):
        if not old.get(key) or key not in new or old[key] != new[key]:
            raise ValueError(f"Missing, empty or changed synthetic preference: {key}")
    if not isinstance(old["studio_ui_prefs"], dict) or old["studio_ui_prefs"].get("onboardingDone") is not True:
        raise ValueError("Old app must have completed onboarding")
    return len(REQUIRED_KEYS)


def read_bounded(path):
    with path.open("rb") as f:
        return f.read(MAX_BYTES + 1)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("before", type=Path)
    p.add_argument("after", type=Path)
    args = p.parse_args()
    try:
        count = compare(read_bounded(args.before), read_bounded(args.after))
    except (OSError, ValueError, UnicodeError, TypeError) as e:
        # JSON parse errors and filesystem paths need not be emitted.
        p.exit(1, f"DATASTORE_UPGRADE=FAIL ({type(e).__name__}; inspect synthetic fixture locally)\n")
    print(f"DATASTORE_UPGRADE=PASS ({count} selected synthetic preference values retained)")


if __name__ == "__main__":
    main()

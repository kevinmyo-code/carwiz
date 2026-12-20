#!/usr/bin/env bash
set -euo pipefail

device_file="${1:?usage: boot_simulator.sh DEVICE_FILE}"
device=$(xcrun simctl list devices available --json | python3 -c '
import json, re, sys
devices = json.load(sys.stdin)["devices"]
def version(runtime):
    match = re.search(r"\.iOS-(\d+)(?:-(\d+))?(?:-(\d+))?", runtime)
    return tuple(int(part or 0) for part in match.groups()) if match else None
phones = [
    (version(runtime), device["udid"])
    for runtime, listed in devices.items()
    if version(runtime) is not None
    for device in listed
    if device["name"].startswith("iPhone")
]
if not phones:
    sys.exit("no available iPhone simulator")
print(max(phones)[1])
')
echo "$device" > "$device_file"
xcrun simctl boot "$device"

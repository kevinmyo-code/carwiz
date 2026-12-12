#!/usr/bin/env bash
set -euo pipefail

app="iosApp/build/Build/Products/Debug-iphonesimulator/Otto.app"
out="${1:-screenshots}"
device=$(xcrun simctl list devices available --json | python3 -c '
import json, sys
devices = json.load(sys.stdin)["devices"]
phones = [d for runtime, found in devices.items() if "iOS" in runtime for d in found if d["name"].startswith("iPhone")]
print(phones[-1]["udid"])
')

mkdir -p "$out"
xcrun simctl boot "$device"
xcrun simctl bootstatus "$device" -b
xcrun simctl install "$device" "$app"
for look in dark light; do
  xcrun simctl ui "$device" appearance "$look"
  for screen in home call; do
    xcrun simctl launch --terminate-running-process "$device" app.otto -OttoScreen "$screen"
    sleep 4
    xcrun simctl io "$device" screenshot "$out/$screen-$look.png"
  done
done
xcrun simctl shutdown "$device"

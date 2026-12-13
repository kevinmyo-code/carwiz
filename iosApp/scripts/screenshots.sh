#!/usr/bin/env bash
set -euo pipefail

app="iosApp/build/Build/Products/Debug-iphonesimulator/Otto.app"
out="${1:-screenshots}"
device=$(xcrun simctl list devices available --json | python3 -c '
import json, sys
devices = json.load(sys.stdin)["devices"]
def version(runtime):
    return [int(part) for part in runtime.rsplit(".iOS-", 1)[1].split("-")]
runtimes = sorted((r for r in devices if ".iOS-" in r), key=version)
phones = [d for d in devices[runtimes[-1]] if d["name"].startswith("iPhone")]
print(phones[0]["udid"])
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

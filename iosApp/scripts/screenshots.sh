#!/usr/bin/env bash
set -euo pipefail

app="iosApp/build/Build/Products/Debug-iphonesimulator/Otto.app"
out="${1:-screenshots}"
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

mkdir -p "$out"
xcrun simctl boot "$device"
xcrun simctl bootstatus "$device" -b
xcrun simctl install "$device" "$app"
for look in dark light; do
  xcrun simctl ui "$device" appearance "$look"
  for screen in home homecar homeclear homenone homewaiting car carnew carclear carbmw livedata freezeframe freezeframetrend freezeframenone maintenance maintenancenone service-intervals logbook logbooknone logbook-add logbook-entry edit-entry delete-entry share-logbook share-logbook-all share-logbook-none garage pick reading bluetoothoff notallowed noadapter newcar addcar adapter adapternone adapterlost firstrun call gauge chat voice-chat settings memory forgotten past-calls transcript delete-call drive-history drive-history-calendar drive-history-empty; do
    xcrun simctl launch --terminate-running-process "$device" com.kevinmyo.otto -OttoScreen "$screen"
    sleep 4
    xcrun simctl io "$device" screenshot "$out/$screen-$look.png"
  done
done
xcrun simctl shutdown "$device"

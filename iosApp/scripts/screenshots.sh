#!/usr/bin/env bash
set -euo pipefail

app="iosApp/build/Build/Products/Debug-iphonesimulator/Otto.app"
out="${1:?usage: screenshots.sh OUT_DIR [DEVICE_FILE]}"
device_file="${2:-$(mktemp)}"
[ -s "$device_file" ] || bash iosApp/scripts/boot_simulator.sh "$device_file"
device=$(cat "$device_file")

mkdir -p "$out"
xcrun simctl bootstatus "$device" -b
xcrun simctl install "$device" "$app"

shoot() {
  xcrun simctl io "$device" screenshot "$out/$1-$2.png"
}

look=dark
other=light
xcrun simctl ui "$device" appearance "$look"
for screen in home homecar homeclear homechecking homenone homerate homeratewhy homebuild homeone homemany homephoto homenopicture homewaiting check-start check-vin check-cleared check-mismatch car codes codes-scanning car3d-none car3d-sending car3d-stopped walk-intro walk-front walk-live walk-report walk-badphotos walk-build carnew carclear carchecking carbmw carfixed carbuild vin-none vin-typed vin-sheet vin-camera sheet-empty sheet-add sheet-review sheet-saved livedata trouble-code freezeframe freezeframetrend freezeframenone recalls recalls-none recalls-details own-tests own-tests-old leak-check leak-places edit-details edit-details-known maintenance maintenancenone service-intervals logbook logbooknone logbook-add logbook-entry edit-entry delete-entry share-history share-history-all share-history-none share-history-pdf give-car give-car-waiting give-car-received take-car take-car-ended share-scan share-scan-all share-scan-pdf notificationsoff pick reading bluetoothoff notallowed noadapter newcar addcar adapter adapternone adapterlost firstrun agree call gauge misfire leaks chat voice-chat on-hold call-bluetooth call-bar settings settings-signed-in settings-another-account delete-account delete-data memory memory-none memory-name memory-repairs memory-budget memory-add forgotten past-calls transcript delete-call drive-history drive-history-calendar drive-history-empty health-history health-history-on update-required update-recommended; do
  xcrun simctl launch --terminate-running-process "$device" com.kevinmyo.otto -OttoScreen "$screen"
  sleep 4
  shoot "$screen" "$look"
  xcrun simctl ui "$device" appearance "$other"
  sleep 1
  shoot "$screen" "$other"
  read -r look other <<< "$other $look"
done
xcrun simctl shutdown "$device"

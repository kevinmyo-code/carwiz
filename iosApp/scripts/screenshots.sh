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

xcrun simctl privacy "$device" grant microphone com.kevinmyo.otto || true
xcrun simctl io "$device" recordVideo --codec h264 --force "$out/drive.mp4" &
recorder=$!
sleep 2
xcrun simctl launch "$device" com.kevinmyo.otto -OttoDrive YES
sleep 90
kill -INT "$recorder"
wait "$recorder" || true
exit 0

look=dark
other=light
xcrun simctl ui "$device" appearance "$look"
for screen in home homecar homeclear homechecking homenone homerate homeratewhy homebuild homewaiting car codes codes-scanning carnew carclear carchecking carbmw carfixed carbuild vin-none vin-typed vin-sheet livedata trouble-code freezeframe freezeframetrend freezeframenone recalls recalls-none recalls-details own-tests own-tests-old leak-check leak-places edit-details edit-details-known maintenance maintenancenone service-intervals logbook logbooknone logbook-add logbook-entry edit-entry delete-entry share-history share-history-all share-history-none share-history-pdf give-car give-car-waiting give-car-received take-car take-car-ended share-scan share-scan-all share-scan-pdf garage notificationsoff pick reading bluetoothoff notallowed noadapter newcar addcar adapter adapternone adapterlost firstrun call gauge misfire leaks chat voice-chat on-hold call-bluetooth call-bar settings settings-signed-in settings-another-account delete-account delete-data memory memory-none memory-name memory-repairs memory-budget memory-add forgotten past-calls transcript delete-call drive-history drive-history-calendar drive-history-empty health-history health-history-on update-required update-recommended; do
  xcrun simctl launch --terminate-running-process "$device" com.kevinmyo.otto -OttoScreen "$screen"
  sleep 4
  shoot "$screen" "$look"
  xcrun simctl ui "$device" appearance "$other"
  sleep 1
  shoot "$screen" "$other"
  read -r look other <<< "$other $look"
done
xcrun simctl shutdown "$device"

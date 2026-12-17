#!/usr/bin/env bash
set -euo pipefail

log_dir="${1:?usage: build_simulator.sh LOG_DIR}"
log="$log_dir/xcodebuild.log"
mkdir -p "$log_dir"

command -v xcodegen >/dev/null || brew install xcodegen
xcodegen generate --spec iosApp/project.yml

status=0
xcodebuild build \
  -project iosApp/Otto.xcodeproj \
  -scheme Otto \
  -configuration Debug \
  -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath iosApp/build \
  ARCHS=arm64 \
  ONLY_ACTIVE_ARCH=NO \
  CODE_SIGNING_ALLOWED=NO \
  OTTO_BACKEND_URL="${OTTO_BACKEND_URL:-}" 2>&1 | tee "$log" || status=$?
if [ "$status" -ne 0 ]; then
  echo "xcodebuild failed with status $status. Errors and deprecation warnings from $log:"
  grep -E "error:|warning: .*deprecated" -A3 "$log" || true
  exit "$status"
fi

python3 iosApp/scripts/check_bundled_clips.py iosApp/build/Build/Products/Debug-iphonesimulator/Otto.app

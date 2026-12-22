#!/usr/bin/env bash
set -euo pipefail

out_dir="${1:?usage: archive_release.sh OUT_DIR}"
build_number="${BUILD_NUMBER:-}"
archive="$out_dir/Otto.xcarchive"
app="$archive/Products/Applications/Otto.app"
log="$out_dir/xcodebuild-archive.log"
packages="$out_dir/SourcePackages"
firebase_plist=iosApp/Otto/GoogleService-Info.plist

if ! [[ "$build_number" =~ ^[0-9]+$ ]]; then
  echo "Set BUILD_NUMBER to a whole number, not '$build_number'." >&2
  exit 1
fi

case "${OTTO_UPLOAD:-}" in
  false)
    signing=(CODE_SIGNING_ALLOWED=NO)
    ;;
  true)
    missing=""
    for name in APPLE_TEAM_ID ASC_KEY_ID ASC_ISSUER_ID ASC_KEY_P8 OTTO_BACKEND_URL GOOGLE_SERVICE_INFO_PLIST; do
      if [ -z "${!name:-}" ]; then
        missing="$missing $name"
      fi
    done
    if [ -n "$missing" ]; then
      echo "OTTO_UPLOAD=true needs these, and they are empty:$missing" >&2
      exit 1
    fi
    upload_dir=$(mktemp -d)
    trap 'rm -rf "$upload_dir"' EXIT
    key="$upload_dir/AuthKey_$ASC_KEY_ID.p8"
    printf '%s\n' "$ASC_KEY_P8" > "$key"
    chmod 600 "$key"
    auth=(
      -allowProvisioningUpdates
      -authenticationKeyPath "$key"
      -authenticationKeyID "$ASC_KEY_ID"
      -authenticationKeyIssuerID "$ASC_ISSUER_ID"
    )
    signing=(CODE_SIGN_STYLE=Automatic DEVELOPMENT_TEAM="$APPLE_TEAM_ID" "${auth[@]}")
    ;;
  *)
    echo "Set OTTO_UPLOAD to true or false, not '${OTTO_UPLOAD:-}'." >&2
    exit 1
    ;;
esac

run_logged() {
  local status=0
  "$@" 2>&1 | tee -a "$log" || status=$?
  if [ "$status" -ne 0 ]; then
    echo "$1 $2 failed with status $status. Errors and deprecation warnings from $log:"
    grep -E "error:|warning: .*deprecated" -A3 "$log" || true
    exit "$status"
  fi
}

google_url_scheme=$(bash iosApp/scripts/google_url_scheme.sh "${OTTO_GOOGLE_IOS_CLIENT_ID:-}")
mkdir -p "$out_dir"
rm -rf "$archive" "$out_dir/export"
: > "$log"

if [ -n "${GOOGLE_SERVICE_INFO_PLIST:-}" ]; then
  printf '%s' "$GOOGLE_SERVICE_INFO_PLIST" > "$firebase_plist"
fi

command -v xcodegen >/dev/null || brew install xcodegen
xcodegen generate --spec iosApp/project.yml

run_logged xcodebuild archive \
  -project iosApp/Otto.xcodeproj \
  -scheme Otto \
  -configuration Release \
  -destination 'generic/platform=iOS' \
  -archivePath "$archive" \
  -clonedSourcePackagesDirPath "$packages" \
  CURRENT_PROJECT_VERSION="$build_number" \
  OTTO_BACKEND_URL="${OTTO_BACKEND_URL:-}" \
  OTTO_GOOGLE_IOS_CLIENT_ID="${OTTO_GOOGLE_IOS_CLIENT_ID:-}" \
  OTTO_GOOGLE_IOS_URL_SCHEME="$google_url_scheme" \
  "${signing[@]}"

if [ ! -f "$app/PrivacyInfo.xcprivacy" ]; then
  echo "$app has no PrivacyInfo.xcprivacy, and App Store Connect rejects a build without it." >&2
  exit 1
fi
python3 iosApp/scripts/check_bundled_clips.py "$app"

if [ "$OTTO_UPLOAD" = true ]; then
  run_logged "$packages/checkouts/firebase-ios-sdk/Crashlytics/upload-symbols" -gsp "$firebase_plist" -p ios "$archive/dSYMs"

  options="$upload_dir/ExportOptions.plist"
  plutil -create xml1 "$options"
  plutil -insert method -string app-store-connect "$options"
  plutil -insert destination -string upload "$options"
  plutil -insert signingStyle -string automatic "$options"
  plutil -insert teamID -string "$APPLE_TEAM_ID" "$options"
  plutil -insert uploadSymbols -bool YES "$options"
  plutil -insert manageAppVersionAndBuildNumber -bool NO "$options"

  run_logged xcodebuild -exportArchive \
    -archivePath "$archive" \
    -exportOptionsPlist "$options" \
    -exportPath "$out_dir/export" \
    "${auth[@]}"
  echo "Build $build_number of Otto is uploaded to App Store Connect. TestFlight shows it once Apple finishes processing."
fi

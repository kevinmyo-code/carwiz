PLAY_APP="v3/applications/$(sed -n 's/^otto.applicationId=//p' gradle.properties)/edits"
EDITS="https://androidpublisher.googleapis.com/androidpublisher/$PLAY_APP"
UPLOADS="https://androidpublisher.googleapis.com/upload/androidpublisher/$PLAY_APP"

play() {
  local answer
  if ! answer=$(curl --fail-with-body --silent --show-error -H "Authorization: Bearer $PLAY_TOKEN" "$@"); then
    echo "::error::Google Play refused: $(tr -d '\n' <<< "$answer")" >&2
    return 1
  fi
  echo "$answer"
}

start_edit() {
  play -X POST "$EDITS" | jq -r .id
}

upload_bundle() {
  local edit=$1 bundle=$2
  play -X POST -H "Content-Type: application/octet-stream" --data-binary "@$bundle" "$UPLOADS/$edit/bundles?uploadType=media" > /dev/null
}

offer_build() {
  local edit=$1 track=$2 version_code=$3
  jq -n --arg track "$track" --arg code "$version_code" --arg notes "$(cat "$RUNNER_TEMP/release-notes.txt")" \
    '{track: $track, releases: [{versionCodes: [$code], status: "completed", releaseNotes: [{language: "en-US", text: $notes}]}]}' \
    | play -X PUT -H "Content-Type: application/json" --data @- "$EDITS/$edit/tracks/$track" > /dev/null
}

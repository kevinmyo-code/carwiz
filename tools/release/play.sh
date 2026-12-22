play() {
  local answer
  if ! answer=$(curl --fail-with-body --silent --show-error -H "Authorization: Bearer $PLAY_TOKEN" "$@"); then
    echo "::error::Google Play refused: $(tr -d '\n' <<< "$answer")" >&2
    return 1
  fi
  echo "$answer"
}

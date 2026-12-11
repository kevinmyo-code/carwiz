#!/usr/bin/env bash
set -euo pipefail

ANDROID_HOME="${ANDROID_HOME:-/opt/android-sdk}"
CMDLINE_TOOLS_BUILD="17093898"
PLATFORM="platforms;android-36"
BUILD_TOOLS="build-tools;36.0.0"

if [ ! -x "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" ]; then
	tmp="$(mktemp -d)"
	curl -fsSL -o "$tmp/tools.zip" "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS_BUILD}_latest.zip"
	mkdir -p "$ANDROID_HOME/cmdline-tools"
	unzip -q "$tmp/tools.zip" -d "$tmp"
	rm -rf "$ANDROID_HOME/cmdline-tools/latest"
	mv "$tmp/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
	rm -rf "$tmp"
fi

sdkmanager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
"$sdkmanager" --sdk_root="$ANDROID_HOME" "platform-tools" "$PLATFORM" "$BUILD_TOOLS" >/dev/null

echo "ANDROID_HOME=$ANDROID_HOME"
if [ -n "${CLAUDE_ENV_FILE:-}" ]; then
	echo "export ANDROID_HOME=$ANDROID_HOME" >> "$CLAUDE_ENV_FILE"
fi

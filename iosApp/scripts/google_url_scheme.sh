#!/usr/bin/env bash
set -euo pipefail

client_id="${1:-}"
suffix=".apps.googleusercontent.com"

if [ -z "$client_id" ]; then
  exit 0
fi
prefix="${client_id%"$suffix"}"
if [ "$prefix" = "$client_id" ] || ! [[ "$prefix" =~ ^[A-Za-z0-9-]+$ ]]; then
  echo "OTTO_GOOGLE_IOS_CLIENT_ID must look like <id>$suffix, not '$client_id'." >&2
  exit 1
fi
echo "com.googleusercontent.apps.$prefix"

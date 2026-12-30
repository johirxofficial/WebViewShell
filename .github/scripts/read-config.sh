#!/usr/bin/env bash
# Reads and validates app-config.properties, then exposes values as GitHub
# Actions step outputs (and prints a short summary).
set -euo pipefail

CONFIG_FILE="${1:-app-config.properties}"

fail() {
  echo "::error file=${CONFIG_FILE}::app-config.properties: $*"
  exit 1
}

[[ -f "$CONFIG_FILE" ]] || fail "File not found."

read_value() {
  local key="$1" line value
  line="$(grep -E "^[[:space:]]*${key}[[:space:]]*=" "$CONFIG_FILE" | tail -n 1 || true)"
  value="${line#*=}"
  value="${value//$'\r'/}"
  value="${value#"${value%%[![:space:]]*}"}"
  value="${value%"${value##*[![:space:]]}"}"
  printf '%s' "$value"
}

require_value() {
  local key="$1" value
  value="$(read_value "$key")"
  [[ -n "$value" ]] || fail "Missing required setting: $key"
  printf '%s' "$value"
}

APP_NAME="$(require_value app_name)"
APP_ID="$(require_value app_id)"
START_URL="$(require_value start_url)"
VERSION_NAME="$(require_value version_name)"
VERSION_CODE="$(require_value version_code)"

[[ "$APP_ID" =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$ ]] ||
  fail "app_id = \"$APP_ID\" is not valid. Use com.yourname.yourapp (lowercase, at least two segments)."

[[ "$START_URL" =~ ^https?://[^[:space:]]+$ ]] ||
  fail "start_url = \"$START_URL\" must start with http:// or https:// and contain no spaces."

[[ "$VERSION_CODE" =~ ^[1-9][0-9]*$ ]] ||
  fail "version_code = \"$VERSION_CODE\" must be a positive whole number."
if (( ${#VERSION_CODE} > 10 )) || (( VERSION_CODE > 2100000000 )); then
  fail "version_code = \"$VERSION_CODE\" must be between 1 and 2100000000."
fi

[[ "$VERSION_NAME" =~ ^[0-9]+\.[0-9]+(\.[0-9]+)*(-[0-9A-Za-z-]+(\.[0-9A-Za-z-]+)*)?(\+[0-9A-Za-z-]+(\.[0-9A-Za-z-]+)*)?$ ]] ||
  fail "version_name = \"$VERSION_NAME\" is not valid. Use a version like 1.0.0 or 2.0.0-beta.1 (no leading \"v\", no spaces)."

# Safe file name prefix for release assets, e.g. "My App" -> "My-App".
ASSET_BASE="$(printf '%s' "$APP_NAME" | LC_ALL=C sed -E 's/[^A-Za-z0-9._-]+/-/g; s/^[^A-Za-z0-9]+//; s/[^A-Za-z0-9]+$//')"
if [[ -z "$ASSET_BASE" ]]; then
  ASSET_BASE="${APP_ID##*.}"
fi
ASSET_BASE="${ASSET_BASE:0:48}"
ASSET_BASE="$(printf '%s' "$ASSET_BASE" | sed -E 's/[^A-Za-z0-9]+$//')"
if [[ -z "$ASSET_BASE" ]]; then
  ASSET_BASE="${APP_ID##*.}"
fi

TAG="v${VERSION_NAME}"

if [[ -n "${GITHUB_OUTPUT:-}" ]]; then
  {
    printf 'app_name=%s\n' "$APP_NAME"
    printf 'app_id=%s\n' "$APP_ID"
    printf 'start_url=%s\n' "$START_URL"
    printf 'version_name=%s\n' "$VERSION_NAME"
    printf 'version_code=%s\n' "$VERSION_CODE"
    printf 'asset_base=%s\n' "$ASSET_BASE"
    printf 'tag=%s\n' "$TAG"
  } >> "$GITHUB_OUTPUT"
fi

echo "App:          ${APP_NAME} (${APP_ID})"
echo "Start page:   ${START_URL}"
echo "Version:      ${VERSION_NAME} (build ${VERSION_CODE})"
echo "Release tag:  ${TAG}"
echo "Release files: ${ASSET_BASE}-${VERSION_NAME}.apk / .aab"

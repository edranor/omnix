#!/usr/bin/env bash
set -e

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_DIR"

echo "==> Finding connected physical iOS/iPadOS device..."
DEVICE_LINE=$(xcrun devicectl list devices | grep "physical" | grep -E "connected|available" | head -n 1)

if [ -z "$DEVICE_LINE" ]; then
    echo "Error: No connected physical iOS/iPadOS device found via devicectl."
    echo "Make sure your iPad is unlocked and connected via USB or Wi-Fi."
    exit 1
fi

DEVICE_ID=$(echo "$DEVICE_LINE" | awk '{print $3}')
DEVICE_NAME=$(echo "$DEVICE_LINE" | awk -F'  +' '{print $1}')

echo "Found device: $DEVICE_NAME ($DEVICE_ID)"

echo "==> Building iosApp for device..."
xcodebuild \
  -project iosApp/iosApp.xcodeproj \
  -scheme iosApp \
  -destination "id=$DEVICE_ID" \
  -configuration Debug \
  build

APP_PATH=$(xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -destination "id=$DEVICE_ID" -configuration Debug -showBuildSettings | grep " TARGET_BUILD_DIR =" | awk '{print $3}')/omnix-kmp.app
BUNDLE_ID=$(xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -destination "id=$DEVICE_ID" -configuration Debug -showBuildSettings | grep " PRODUCT_BUNDLE_IDENTIFIER =" | awk '{print $3}')

echo "==> Terminating any running instance of $BUNDLE_ID..."
RUNNING_PIDS=$(xcrun devicectl device info processes --device "$DEVICE_ID" 2>/dev/null | grep "$BUNDLE_ID" | awk '{print $1}' || true)
for pid in $RUNNING_PIDS; do
  echo "Terminating PID $pid..."
  xcrun devicectl device process terminate --device "$DEVICE_ID" --pid "$pid" 2>/dev/null || true
done

echo "==> Installing $APP_PATH to $DEVICE_NAME..."
xcrun devicectl device install app --device "$DEVICE_ID" "$APP_PATH"

echo "==> Launching $BUNDLE_ID on $DEVICE_NAME..."
xcrun devicectl device process launch --device "$DEVICE_ID" --activate "$BUNDLE_ID"

#!/usr/bin/env bash
set -euo pipefail

ADB_BIN="${ADB:-$(command -v adb || echo "$HOME/Library/Android/sdk/platform-tools/adb")}"

echo "Clearing KidsLauncher themed icon cache and triggering re-render..."
"$ADB_BIN" shell am broadcast -a com.kidsos.launcher.RETHEME_ICONS -n com.kidsos.launcher/.system.PackageIconReceiver
"$ADB_BIN" shell am force-stop com.kidsos.launcher
"$ADB_BIN" shell am start -a android.intent.action.MAIN -c android.intent.category.HOME
echo "Done! All app icons re-themed."

#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
OVERLAY_DIR="$REPO_ROOT/aosp-overlay"
AOSP_DIR="${AOSP_DIR:-$HOME/aosp-android-14}"

if [[ ! -d "$AOSP_DIR/build/make" ]]; then
    echo "ERROR: AOSP tree not found at $AOSP_DIR (expected $AOSP_DIR/build/make)."
    echo "Set AOSP_DIR=/path/to/aosp or run scripts/setup_aosp.sh first."
    exit 1
fi

# Regenerate bootanimation.zip, wallpapers, and audio if Pillow is installed
BOOTANIM_SCRIPT="$OVERLAY_DIR/device/kids/kidsos_x86_64/bootanimation/generate_bootanimation.py"
if command -v python3 >/dev/null 2>&1 && python3 -c "import PIL" >/dev/null 2>&1; then
    echo "Generating Kids OS bootanimation.zip and wallpapers..."
    python3 "$BOOTANIM_SCRIPT"
    python3 "$REPO_ROOT/scripts/generate_wallpapers.py"
    python3 "$REPO_ROOT/scripts/generate_audio.py"
fi

echo "Applying Kids OS overlay into $AOSP_DIR (idempotent rsync)..."
mkdir -p "$AOSP_DIR/packages/apps/KidsLauncher"
mkdir -p "$AOSP_DIR/packages/apps/KidsSettings"
mkdir -p "$AOSP_DIR/device/kids/kidsos_x86_64"

for app in KidsLauncher KidsSettings; do
    rsync -av --delete \
        --exclude=".gradle" \
        --exclude="build" \
        --exclude="*.iml" \
        "$OVERLAY_DIR/packages/apps/$app/" \
        "$AOSP_DIR/packages/apps/$app/"
done

rsync -av --delete \
    "$OVERLAY_DIR/device/kids/kidsos_x86_64/" \
    "$AOSP_DIR/device/kids/kidsos_x86_64/"

echo "Overlay applied successfully."

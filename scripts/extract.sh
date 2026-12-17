#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
DIST_DIR="$REPO_ROOT/dist"
AOSP_DIR="${AOSP_DIR:-$HOME/aosp-android-14}"
AOSP_TAG="android-14.0.0_r67"
DEVICE_NAME="${KIDSOS_DEVICE:-kidsos_x86_64}"
PRODUCT_OUT="${ANDROID_PRODUCT_OUT:-$AOSP_DIR/out/target/product/$DEVICE_NAME}"

mkdir -p "$DIST_DIR"

echo "============================================================"
echo " Kids OS — Phase 6 Artifact Extraction -> $DIST_DIR"
echo "============================================================"

# 1. Extract KidsLauncher.apk & KidsSettings.apk from the built OS image
OS_APK="$PRODUCT_OUT/system/priv-app/KidsLauncher/KidsLauncher.apk"
if [[ ! -f "$OS_APK" ]]; then
    echo "ERROR: Built OS APK not found at $OS_APK"
    echo "Build the OS first via scripts/build_os.sh (and ensure ANDROID_PRODUCT_OUT is set)."
    exit 1
fi
cp -f "$OS_APK" "$DIST_DIR/KidsLauncher.apk"
echo "Copied OS KidsLauncher.apk -> $DIST_DIR/KidsLauncher.apk"

SETTINGS_OS_APK="$PRODUCT_OUT/system/priv-app/KidsSettings/KidsSettings.apk"
if [[ -f "$SETTINGS_OS_APK" ]]; then
    cp -f "$SETTINGS_OS_APK" "$DIST_DIR/KidsSettings.apk"
    echo "Copied OS KidsSettings.apk -> $DIST_DIR/KidsSettings.apk"
fi

# 2. Bundle emulator OS image set into kidsos-images.zip
IMG_STAGE="$(mktemp -d)"
trap 'rm -rf "$IMG_STAGE"' EXIT

for img in system.img vendor.img userdata.img ramdisk.img; do
    if [[ -f "$PRODUCT_OUT/$img" ]]; then
        cp -f "$PRODUCT_OUT/$img" "$IMG_STAGE/$img"
    else
        echo "ERROR: Required OS image missing: $PRODUCT_OUT/$img"
        exit 1
    fi
done

if [[ -f "$PRODUCT_OUT/kernel-ranchu" ]]; then
    cp -f "$PRODUCT_OUT/kernel-ranchu" "$IMG_STAGE/kernel"
elif [[ -f "$PRODUCT_OUT/kernel-ranchu-64" ]]; then
    cp -f "$PRODUCT_OUT/kernel-ranchu-64" "$IMG_STAGE/kernel"
elif [[ -f "$PRODUCT_OUT/kernel" ]]; then
    cp -f "$PRODUCT_OUT/kernel" "$IMG_STAGE/kernel"
else
    echo "ERROR: Emulator kernel image not found in $PRODUCT_OUT"
    exit 1
fi

if [[ -f "$PRODUCT_OUT/config.ini" ]]; then
    cp -f "$PRODUCT_OUT/config.ini" "$IMG_STAGE/config.ini"
else
    cat >"$IMG_STAGE/config.ini" <<'EOF'
avd.ini.encoding=UTF-8
hw.cpu.arch=x86_64
hw.ramSize=4096
hw.lcd.width=1080
hw.lcd.height=1920
hw.lcd.density=420
hw.gpu.enabled=yes
hw.gpu.mode=auto
image.sysdir.1=
EOF
fi

(cd "$IMG_STAGE" && zip -q "$DIST_DIR/kidsos-images.zip" system.img vendor.img userdata.img ramdisk.img kernel config.ini)
echo "Created $DIST_DIR/kidsos-images.zip"

# 3. Record build info
{
    echo "Kids OS Build Info"
    echo "Date (UTC): $(date -u +%Y-%m-%dT%H:%M:%SZ)"
    echo "AOSP Tag: $AOSP_TAG"
    echo "Device: $DEVICE_NAME"
    echo "KidsLauncher APK SHA-256: $(sha256sum "$DIST_DIR/KidsLauncher.apk" | awk '{print $1}')"
    if git -C "$REPO_ROOT" rev-parse HEAD >/dev/null 2>&1; then
        echo "Kids OS Repo Commit: $(git -C "$REPO_ROOT" rev-parse HEAD)"
    fi
    if [[ -d "$AOSP_DIR/build/make/.git" ]]; then
        echo "AOSP build/make Commit: $(git -C "$AOSP_DIR/build/make" rev-parse HEAD)"
    fi
    if [[ -d "$AOSP_DIR/frameworks/base/.git" ]]; then
        echo "AOSP frameworks/base Commit: $(git -C "$AOSP_DIR/frameworks/base" rev-parse HEAD)"
    fi
} >"$DIST_DIR/build-info.txt"
echo "Wrote $DIST_DIR/build-info.txt"

# 4. Build standalone debug-signed APK for stock Android devices
LAUNCHER_DIR="$REPO_ROOT/aosp-overlay/packages/apps/KidsLauncher"
if command -v gradle >/dev/null 2>&1; then
    echo "Building KidsLauncher-standalone.apk (debug-signed)..."
    (cd "$LAUNCHER_DIR" && gradle assembleDebug)
    STANDALONE_APK="$LAUNCHER_DIR/build/outputs/apk/debug/KidsLauncher-debug.apk"
    if [[ -f "$STANDALONE_APK" ]]; then
        cp -f "$STANDALONE_APK" "$DIST_DIR/KidsLauncher-standalone.apk"
        echo "Copied $DIST_DIR/KidsLauncher-standalone.apk"
    fi
else
    echo "NOTE: 'gradle' not in PATH; skipping KidsLauncher-standalone.apk."
    echo "Run inside $LAUNCHER_DIR: gradle assembleDebug"
fi

ls -lh "$DIST_DIR"

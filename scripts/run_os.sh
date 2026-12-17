#!/usr/bin/env bash
set -euo pipefail

AOSP_DIR="${AOSP_DIR:-$HOME/aosp-android-14}"
VARIANT="${KIDSOS_VARIANT:-userdebug}"
GPU_MODE="${KIDSOS_GPU_MODE:-host}"
USE_CUTTLEFISH="${KIDSOS_USE_CUTTLEFISH:-0}"

if [[ ! -f "$AOSP_DIR/build/envsetup.sh" ]]; then
    echo "ERROR: AOSP tree not found at $AOSP_DIR"
    exit 1
fi

cd "$AOSP_DIR"
set +u
# shellcheck source=/dev/null
source build/envsetup.sh
if [[ -d "build/release/flag_values/ap2a" ]]; then
    LUNCH_TARGET="kidsos_x86_64-ap2a-${VARIANT}"
elif [[ -d "build/release/flag_values/trunk_staging" ]]; then
    LUNCH_TARGET="kidsos_x86_64-trunk_staging-${VARIANT}"
else
    LUNCH_TARGET="kidsos_x86_64-${VARIANT}"
fi
lunch "$LUNCH_TARGET"
set -u

if [[ "$USE_CUTTLEFISH" == "1" ]] || ! command -v emulator >/dev/null 2>&1; then
    if command -v launch_cvd >/dev/null 2>&1; then
        echo "Launching Kids OS via Cuttlefish (launch_cvd)..."
        exec launch_cvd --daemon --gpu_mode=drm_virgl
    fi
    echo "ERROR: Neither AOSP 'emulator' nor Cuttlefish 'launch_cvd' found in PATH after lunch $LUNCH_TARGET."
    exit 1
fi

echo "Launching Kids OS Emulator ($LUNCH_TARGET) with -no-snapshot -gpu $GPU_MODE..."
exec emulator -no-snapshot -gpu "$GPU_MODE" -wipe-data

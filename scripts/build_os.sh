#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
AOSP_DIR="${AOSP_DIR:-$HOME/aosp-android-14}"
BUILD_LOG="${BUILD_LOG:-$REPO_ROOT/build.log}"
VARIANT="${KIDSOS_VARIANT:-userdebug}"

if [[ ! -f "$AOSP_DIR/build/envsetup.sh" ]]; then
    echo "ERROR: AOSP build/envsetup.sh not found under $AOSP_DIR"
    exit 1
fi

cd "$AOSP_DIR"
set +u
# shellcheck source=/dev/null
source build/envsetup.sh

# Resolve and verify the exact Android 14 lunch target for this tree
if [[ -d "build/release/flag_values/ap2a" ]]; then
    LUNCH_TARGET="kidsos_x86_64-ap2a-${VARIANT}"
elif [[ -d "build/release/flag_values/trunk_staging" ]]; then
    LUNCH_TARGET="kidsos_x86_64-trunk_staging-${VARIANT}"
else
    LUNCH_TARGET="kidsos_x86_64-${VARIANT}"
fi

echo "Verified lunch target: $LUNCH_TARGET"
lunch "$LUNCH_TARGET"
set -u

JOBS="$(nproc 2>/dev/null || sysctl -n hw.ncpu 2>/dev/null || echo 8)"
echo "Building Kids OS with m -j${JOBS} (logging to $BUILD_LOG)..."

set +e
m -j"$JOBS" 2>&1 | tee "$BUILD_LOG"
BUILD_RC=${PIPESTATUS[0]}
set -e

if [[ "$BUILD_RC" -ne 0 ]]; then
    echo ""
    echo "============================================================"
    echo " Kids OS BUILD FAILED (exit $BUILD_RC) — Diagnostic Summary"
    echo "============================================================"
    grep -nE "FAILED:|error:|ninja: build stopped" "$BUILD_LOG" | tail -n 40 || true
    echo "Full log saved at: $BUILD_LOG"
    exit "$BUILD_RC"
fi

echo "Kids OS build succeeded! Lunch target: $LUNCH_TARGET"
echo "Product output: $ANDROID_PRODUCT_OUT"

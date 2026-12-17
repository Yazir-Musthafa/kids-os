#!/usr/bin/env bash
set -euo pipefail

AOSP_TAG="android-14.0.0_r67"
AOSP_DIR="${AOSP_DIR:-$HOME/aosp-android-14}"
JOBS="${REPO_JOBS:-8}"

echo "============================================================"
echo " Kids OS — AOSP Android 14 ($AOSP_TAG) Setup"
echo "============================================================"
echo "Minimum Host Requirements:"
echo "  * OS:   Ubuntu 22.04 LTS (x86_64)"
echo "  * Disk: 300 GB+ free space"
echo "  * RAM:  16 GB+ (32 GB+ or 16 GB + swap recommended for linking)"
echo "Target Directory: $AOSP_DIR"
echo ""

if [[ "$(uname -s)" != "Linux" ]]; then
    echo "ERROR: AOSP 14 compilation requires a Linux x86_64 host (Ubuntu 22.04)."
    echo "Detected host: $(uname -s) $(uname -m). Run this script on your Ubuntu 22.04 build machine."
    exit 1
fi

avail_kb=$(df -Pk "$(dirname "$AOSP_DIR")" | awk 'NR==2 {print $4}')
avail_gb=$((avail_kb / 1024 / 1024))
ram_gb=$(awk '/MemTotal/ {printf "%d", $2/1024/1024}' /proc/meminfo)
echo "Detected free disk: ${avail_gb} GB | Detected RAM: ${ram_gb} GB"

if (( avail_gb < 300 )); then
    echo "WARNING: Less than 300 GB free disk detected (${avail_gb} GB). repo sync + build may run out of space."
fi
if (( ram_gb < 16 )); then
    echo "WARNING: Less than 16 GB RAM detected (${ram_gb} GB). Configure swap before building."
fi

echo "[1/4] Installing Ubuntu 22.04 AOSP build dependencies..."
sudo apt-get update
sudo apt-get install -y \
    git-core gnupg flex bison build-essential zip curl zlib1g-dev \
    libc6-dev-i386 x11proto-core-dev libx11-dev lib32z1-dev \
    libgl1-mesa-dev libxml2-utils xsltproc unzip fontconfig \
    python3 python3-pil rsync openjdk-17-jdk

echo "[2/4] Installing repo launcher..."
mkdir -p "$HOME/.local/bin"
curl -fsSL https://storage.googleapis.com/git-repo-downloads/repo -o "$HOME/.local/bin/repo"
chmod a+x "$HOME/.local/bin/repo"
export PATH="$HOME/.local/bin:$PATH"

if ! git config --get user.name >/dev/null || ! git config --get user.email >/dev/null; then
    echo "ERROR: Configure git identity first:"
    echo "  git config --global user.name \"Your Name\""
    echo "  git config --global user.email \"you@example.com\""
    exit 1
fi

echo "[3/4] Initializing AOSP manifest at $AOSP_TAG..."
mkdir -p "$AOSP_DIR"
cd "$AOSP_DIR"
repo init -u https://android.googlesource.com/platform/manifest -b "$AOSP_TAG" --depth=1

echo "[4/4] Syncing AOSP sources (repo sync -c -j${JOBS})..."
repo sync -c -j"$JOBS" --no-tags --no-clone-bundle

echo "AOSP setup complete at $AOSP_DIR ($AOSP_TAG)."

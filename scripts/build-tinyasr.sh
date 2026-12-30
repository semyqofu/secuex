#!/usr/bin/env bash
set -euo pipefail

# Builds libtinyasr.a (with c-api + tinylid) for Android and places it into
# app/src/main/cpp/prebuilt/<abi>/libtinyasr.a
#
# Only downloads the ~750 KB source tree (Cargo.toml, include/, src/) —
# NEVER the 1.4 GB models/ directory (models are downloaded on demand on-device).
#
# Usage:
#   ./scripts/build-tinyasr.sh                       # builds arm64-v8a
#   ./scripts/build-tinyasr.sh arm64-v8a x86_64      # builds both
#   TINYASR_DIR=/path/to/tinyasr ./scripts/build-tinyasr.sh

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT_BASE="${ROOT_DIR}/app/src/main/cpp/prebuilt"
TINYASR_DIR="${TINYASR_DIR:-${ROOT_DIR}/.cache/tinyasr}"
API_LEVEL="${ANDROID_API_LEVEL:-26}"

if [[ $# -eq 0 ]]; then
    ABIS=("arm64-v8a")
else
    ABIS=("$@")
fi

# Auto-detect ANDROID_NDK_HOME if unset
if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
    SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
    if [[ -d "${SDK_ROOT}/ndk" ]]; then
        LATEST_NDK="$(ls -1 "${SDK_ROOT}/ndk" | sort -V | tail -n 1 || true)"
        if [[ -n "${LATEST_NDK}" ]]; then
            export ANDROID_NDK_HOME="${SDK_ROOT}/ndk/${LATEST_NDK}"
        fi
    fi
fi

if [[ -z "${ANDROID_NDK_HOME:-}" || ! -d "${ANDROID_NDK_HOME}" ]]; then
    echo "Error: ANDROID_NDK_HOME not found. Install NDK (Side by side) via Android Studio SDK Manager." >&2
    exit 1
fi

command -v rustup >/dev/null || { echo "Error: rustup is not installed (sudo pacman -S rustup)" >&2; exit 1; }
command -v cargo-ndk >/dev/null || { echo "Error: cargo-ndk is not installed (sudo pacman -S cargo-ndk)" >&2; exit 1; }

if [[ ! -f "${TINYASR_DIR}/Cargo.toml" ]]; then
    echo "Fetching dkaraush/tinyasr source files only (no models/) into ${TINYASR_DIR}..."
    mkdir -p "${TINYASR_DIR}"
    python3 - "${TINYASR_DIR}" <<'PY'
import json
import os
import sys
import urllib.request

dest = sys.argv[1]
tree_url = "https://api.github.com/repos/dkaraush/tinyasr/git/trees/main?recursive=1"
req = urllib.request.Request(tree_url, headers={"User-Agent": "secuex-build/1.0"})
with urllib.request.urlopen(req, timeout=30) as resp:
    data = json.load(resp)

files = [
    item["path"]
    for item in data.get("tree", [])
    if item["type"] == "blob"
    and (
        item["path"] == "Cargo.toml"
        or item["path"].startswith("src/")
        or item["path"].startswith("include/")
    )
]
print(f"Downloading {len(files)} source files...")
for rel in files:
    raw_url = f"https://raw.githubusercontent.com/dkaraush/tinyasr/main/{rel}"
    out_path = os.path.join(dest, rel)
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    r = urllib.request.Request(raw_url, headers={"User-Agent": "secuex-build/1.0"})
    with urllib.request.urlopen(r, timeout=30) as f:
        with open(out_path, "wb") as out:
            out.write(f.read())
print("Source download complete.")
PY
fi

echo "Using ANDROID_NDK_HOME=${ANDROID_NDK_HOME}"
echo "Using TINYASR_DIR=${TINYASR_DIR}"

cp "${TINYASR_DIR}/include/tinyasr.h" "${ROOT_DIR}/app/src/main/cpp/tinyasr.h"
cp "${TINYASR_DIR}/include/tinylid.h" "${ROOT_DIR}/app/src/main/cpp/tinylid.h"

for ABI in "${ABIS[@]}"; do
    case "${ABI}" in
        arm64-v8a)    TARGET="aarch64-linux-android" ;;
        x86_64)       TARGET="x86_64-linux-android" ;;
        armeabi-v7a)  TARGET="armv7-linux-androideabi" ;;
        *)
            echo "Unsupported ABI: ${ABI}" >&2
            exit 1
            ;;
    esac

    echo "Ensuring Rust target ${TARGET} is installed..."
    rustup target add "${TARGET}"

    echo "Building tinyasr (c-api) for ${ABI} (${TARGET}, API ${API_LEVEL})..."
    (
        cd "${TINYASR_DIR}"
        cargo ndk --target "${TARGET}" --platform "${API_LEVEL}" build --release --features c-api
    )

    mkdir -p "${OUT_BASE}/${ABI}"
    cp "${TINYASR_DIR}/target/${TARGET}/release/libtinyasr.a" "${OUT_BASE}/${ABI}/libtinyasr.a"
    ls -lh "${OUT_BASE}/${ABI}/libtinyasr.a"
done

echo "Done! Rebuild Secuex with ./gradlew assembleDebug"

#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
IMAGE="${IMAGE:-ccoke/mixiaoandroid:latest}"
VERSION="${VERSION:-14.0.1}"
REDROID_BASE_IMAGE="${REDROID_BASE_IMAGE:-redroid/redroid:14.0.0-latest}"

cd "$ROOT"
bash "$ROOT/scripts/build-launcher.sh"
docker build \
    --build-arg "REDROID_BASE_IMAGE=$REDROID_BASE_IMAGE" \
    --build-arg "MIXIAOAN_VERSION=$VERSION" \
    -t "$IMAGE" \
    "$ROOT"
echo "Built $IMAGE"

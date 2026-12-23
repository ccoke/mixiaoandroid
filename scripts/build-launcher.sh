#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SDK_ROOT="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
if [[ -z "$SDK_ROOT" ]]; then
    echo "ANDROID_SDK_ROOT (or ANDROID_HOME) is required" >&2
    exit 1
fi

BUILD_TOOLS_VERSION="${ANDROID_BUILD_TOOLS_VERSION:-34.0.0}"
PLATFORM_VERSION="${ANDROID_PLATFORM_VERSION:-34}"
BUILD_TOOLS="$SDK_ROOT/build-tools/$BUILD_TOOLS_VERSION"
PLATFORM_JAR="${ANDROID_PLATFORM_JAR:-$SDK_ROOT/platforms/android-$PLATFORM_VERSION/android.jar}"
OUT_DIR="${OUT_DIR:-$ROOT/dist}"
WORK_DIR="$ROOT/build/launcher"
KEYSTORE="${LAUNCHER_KEYSTORE:-$ROOT/launcher/keystore/mixiaoan.jks}"
KEYSTORE_PASS="${LAUNCHER_KEYSTORE_PASS:-mixiaoan}"
KEY_ALIAS="${LAUNCHER_KEY_ALIAS:-mixiaoan}"
KEY_PASS="${LAUNCHER_KEY_PASS:-mixiaoan}"

for tool in aapt2 d8 zipalign apksigner; do
    if [[ ! -x "$BUILD_TOOLS/$tool" ]]; then
        echo "Missing Android build tool: $BUILD_TOOLS/$tool" >&2
        exit 1
    fi
done
if [[ ! -f "$PLATFORM_JAR" ]]; then
    echo "Missing Android platform jar: $PLATFORM_JAR" >&2
    exit 1
fi
if [[ ! -f "$KEYSTORE" ]]; then
    echo "Missing launcher keystore: $KEYSTORE" >&2
    exit 1
fi
if ! command -v javac >/dev/null 2>&1; then
    echo "javac is required (set JAVA_HOME to JDK 17)" >&2
    exit 1
fi

rm -rf "$WORK_DIR"
mkdir -p "$WORK_DIR/res" "$WORK_DIR/gen" "$WORK_DIR/classes" "$WORK_DIR/dex" "$OUT_DIR"

echo "==> Compiling resources"
"$BUILD_TOOLS/aapt2" compile --dir "$ROOT/launcher/res" -o "$WORK_DIR/res.zip"

echo "==> Linking resources and manifest"
"$BUILD_TOOLS/aapt2" link \
    -o "$WORK_DIR/unsigned.apk" \
    -I "$PLATFORM_JAR" \
    --manifest "$ROOT/launcher/AndroidManifest.xml" \
    --java "$WORK_DIR/gen" \
    --min-sdk-version 28 \
    --target-sdk-version 34 \
    --auto-add-overlay \
    "$WORK_DIR/res.zip"

echo "==> Compiling Java sources"
JAVA_FILES="$(find "$WORK_DIR/gen" "$ROOT/launcher/java" -name '*.java' -print)"
# shellcheck disable=SC2086
javac \
    -encoding UTF-8 \
    -source 8 \
    -target 8 \
    -Xlint:-options \
    -classpath "$PLATFORM_JAR" \
    -d "$WORK_DIR/classes" \
    $JAVA_FILES

echo "==> Dexing"
CLASS_FILES="$(find "$WORK_DIR/classes" -name '*.class' -print)"
# shellcheck disable=SC2086
"$BUILD_TOOLS/d8" \
    --lib "$PLATFORM_JAR" \
    --min-api 28 \
    --output "$WORK_DIR/dex" \
    $CLASS_FILES

echo "==> Packaging APK"
(cd "$WORK_DIR/dex" && zip -q -u "$WORK_DIR/unsigned.apk" classes.dex)
"$BUILD_TOOLS/zipalign" -f 4 "$WORK_DIR/unsigned.apk" "$WORK_DIR/aligned.apk"

echo "==> Signing APK"
"$BUILD_TOOLS/apksigner" sign \
    --ks "$KEYSTORE" \
    --ks-pass "pass:$KEYSTORE_PASS" \
    --key-pass "pass:$KEY_PASS" \
    --ks-key-alias "$KEY_ALIAS" \
    --out "$OUT_DIR/MiXiaoAnLauncher.apk" \
    "$WORK_DIR/aligned.apk"
"$BUILD_TOOLS/apksigner" verify "$OUT_DIR/MiXiaoAnLauncher.apk"

echo "Built $OUT_DIR/MiXiaoAnLauncher.apk"

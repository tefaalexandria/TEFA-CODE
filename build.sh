#!/usr/bin/env bash
# ============================================================
#  TEFA CODE - build script (Android SDK command line tools)
#  Output: TEFA-CODE.apk  (in this same folder)
# ============================================================
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"

# ---------- 1. locate the Android SDK ----------
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/lib/android-sdk}}"
if [ ! -d "$SDK/build-tools" ]; then
  echo "ERROR: Android SDK not found at: $SDK"
  echo "Set it first, e.g.:  export ANDROID_HOME=/path/to/android-sdk"
  exit 1
fi

# newest installed build-tools (skip non-versioned folders like "debian")
BTNAME="$(ls -1 "$SDK/build-tools" | grep -E '^[0-9]+(\.[0-9]+)*$' | sort -V | tail -1)"
if [ -z "$BTNAME" ]; then
  BTNAME="$(ls -1 "$SDK/build-tools" | sort -V | tail -1)"
fi
BT="$SDK/build-tools/$BTNAME"
if [ ! -x "$BT/aapt2" ]; then
  echo "ERROR: aapt2 not found in $BT"
  exit 1
fi

# newest installed platform (android.jar)
PLAT="$(ls -1 "$SDK/platforms" | sort -V | tail -1)"
AJAR="$SDK/platforms/$PLAT/android.jar"
if [ ! -f "$AJAR" ]; then
  echo "ERROR: android.jar not found in $SDK/platforms"
  exit 1
fi

# ---------- 2. locate a JDK 8+ ----------
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
  :
elif command -v javac >/dev/null 2>&1; then
  JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")"
else
  echo "ERROR: no JDK found. Install JDK 17 and/or set JAVA_HOME."
  exit 1
fi
export JAVA_HOME
PATH="$JAVA_HOME/bin:$PATH"

ZXING="$ROOT/libs/core-3.5.3.jar"
if [ ! -f "$ZXING" ]; then
  echo "ERROR: libs/core-3.5.3.jar is missing (ZXing QR library)."
  exit 1
fi

echo "SDK        : $SDK"
echo "build-tools: $BT"
echo "platform   : $PLAT"
echo "JAVA_HOME  : $JAVA_HOME"

# ---------- 3. compile ----------
rm -rf build
mkdir -p build/gen build/classes build/dex

echo "[1/6] aapt2 compile"
"$BT/aapt2" compile --dir res -o build/res.zip

echo "[2/6] aapt2 link"
"$BT/aapt2" link \
  -o build/app-unsigned.apk \
  -I "$AJAR" \
  --manifest AndroidManifest.xml \
  --java build/gen \
  --min-sdk-version 21 \
  --target-sdk-version 34 \
  --version-code 1 \
  --version-name 1.0 \
  --auto-add-overlay \
  build/res.zip

echo "[3/6] javac"
find src build/gen -name '*.java' > build/sources.txt
javac -source 8 -target 8 -nowarn -encoding UTF-8 \
  -bootclasspath "$AJAR" \
  -classpath "$AJAR:$ZXING" \
  -d build/classes \
  @build/sources.txt 2>&1 | grep -v "bootstrap class path" || true

echo "[4/6] d8 (dex)"
find build/classes -name '*.class' > build/classes.txt
"$BT/d8" --release --lib "$AJAR" --min-api 21 \
  --output build/dex \
  @build/classes.txt "$ZXING"

echo "[5/6] package"
cd build/dex
zip -q -X ../app-unsigned.apk classes.dex
cd "$ROOT"

# ---------- 4. align + sign ----------
echo "[6/6] zipalign + apksigner"
"$BT/zipalign" -f -p 4 build/app-unsigned.apk build/app-aligned.apk

KS="${TEFA_KS:-$ROOT/tools/keystore.jks}"
KS_ALIAS="${TEFA_KS_ALIAS:-tefa}"
if [ -z "${TEFA_KS_PASS:-}" ]; then
  echo "ERROR: set TEFA_KS_PASS to the keystore password (the keystore itself is not in the repo)."
  echo "  export TEFA_KS_PASS='...'   then run ./build.sh again"
  exit 1
fi
if [ ! -f "$KS" ]; then
  keytool -genkeypair -v -keystore "$KS" -alias "$KS_ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10950 \
    -storepass "$TEFA_KS_PASS" -keypass "$TEFA_KS_PASS" \
    -dname "CN=TEFA CODE, OU=TEFA, O=TEFA, L=Cairo, C=EG" >/dev/null 2>&1
fi

"$BT/apksigner" sign --ks "$KS" --ks-alias "$KS_ALIAS" --ks-pass "pass:$TEFA_KS_PASS" \
  --key-pass "pass:$TEFA_KS_PASS" --v1-signing-enabled true --v2-signing-enabled true \
  --out TEFA-CODE.apk build/app-aligned.apk

"$BT/apksigner" verify --print-certs TEFA-CODE.apk | head -5
ls -la TEFA-CODE.apk
echo "APK_BUILD_OK"

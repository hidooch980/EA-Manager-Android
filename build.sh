#!/bin/bash
# EA Manager rebuild: aapt2 -> javac -> d8 -> zipalign -> apksigner
set -e
cd "$(dirname "$0")"
JAVA_HOME="$HOME/workspace/tools/jdk17"
ANDROID_HOME="$HOME/workspace/tools/android-sdk"
BT="$ANDROID_HOME/build-tools/34.0.0"
AJAR="$ANDROID_HOME/platforms/android-34/android.jar"
export JAVA_HOME ANDROID_HOME
export PATH="$JAVA_HOME/bin:$PATH"
KEYSTORE="${KEYSTORE:-$HOME/.ea-manager/ea-manager-release.keystore}"
KS_PASS_FILE="${KS_PASS_FILE:-$HOME/.ea-manager/keystore-password.txt}"
OUT="${OUT:-build/EA-Manager-v2.38.apk}"
rm -rf build/gen build/classes build/dex
mkdir -p build/gen build/classes build/dex
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJAR" --manifest AndroidManifest.xml --java build/gen build/res.zip
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 17 -target 17 -cp "$AJAR" -d build/classes $(find src build/gen -name '*.java')
"$BT/d8" --lib "$AJAR" --min-api 26 --output build/dex $(find build/classes -name '*.class')
cp build/base.apk build/unsigned.apk
cd build/dex && zip -q ../unsigned.apk classes.dex && cd ../..
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
KS_PASS="$(cat "$KS_PASS_FILE")"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" --out "$OUT" build/aligned.apk
"$BT/apksigner" verify --verbose --print-certs "$OUT"
"$BT/aapt2" dump badging "$OUT" | head -5
ls -l "$OUT"; sha256sum "$OUT"

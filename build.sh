#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_HOME:?Set Android SDK home}"
: "${JAVA_HOME:?Set JDK home}"
BT="$ANDROID_HOME/build-tools/${BUILD_TOOLS:-34.0.0}"
PLAT="$ANDROID_HOME/platforms/android-34/android.jar"
for p in "$BT/aapt2" "$BT/d8" "$BT/zipalign" "$BT/apksigner" "$JAVA_HOME/bin/java"; do test -x "$p"; done
test -f "$PLAT"
mkdir -p build/classes build/dex
"$BT/aapt2" compile --dir res -o build/resources.zip
"$BT/aapt2" link -o build/base.apk -I "$PLAT" --manifest AndroidManifest.xml -A assets build/resources.zip
"$JAVA_HOME/bin/java" -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8 -cp "$PLAT" -d build/classes $(find src -name '*.java' ! -name '*Test.java')
(cd build/classes && zip -qr ../classes.jar .)
"$BT/d8" --release --min-api 28 --lib "$PLAT" --output build/dex build/classes.jar
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes*.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
: "${KEYSTORE:?Set signing keystore path}"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass env:KS_PASS --out XiaomiFlasher-0.7-preview.apk build/aligned.apk
"$BT/apksigner" verify --verbose XiaomiFlasher-0.7-preview.apk

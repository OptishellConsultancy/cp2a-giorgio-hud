#!/bin/sh
# Builds build/hud-back.apk without Gradle. Needs:
#   brew install openjdk@17 && brew install --cask android-commandlinetools
#   sdkmanager "platforms;android-31" "build-tools;34.0.0"
set -eu
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}"
TOOLS="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-31/android.jar"

rm -rf build
mkdir -p build/classes
"$TOOLS/aapt2" compile --dir res -o build/res.zip
"$TOOLS/aapt2" link -I "$JAR" --manifest AndroidManifest.xml build/res.zip -o build/unaligned.apk
javac -nowarn --release 8 -classpath "$JAR" -d build/classes src/hud/back/*.java
"$TOOLS/d8" --min-api 30 --lib "$JAR" --output build build/classes/hud/back/*.class
(cd build && zip -q unaligned.apk classes.dex)
"$TOOLS/zipalign" -f 4 build/unaligned.apk build/aligned.apk
# The key stays outside build/ so updates install over the old app.
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android \
    -keypass android -alias debug -dname CN=debug -keyalg RSA -keysize 2048 -validity 10000
"$TOOLS/apksigner" sign --ks debug.keystore --ks-pass pass:android \
    --out build/hud-back.apk build/aligned.apk
echo "built $(pwd)/build/hud-back.apk"

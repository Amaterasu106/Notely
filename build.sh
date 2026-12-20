#!/usr/bin/env bash
set -euo pipefail

export PREFIX="/data/user/0/com.agy/files/usr"
export HOME="/data/user/0/com.agy/files"
export JAVA_HOME="$PREFIX/lib/jvm/java-21-openjdk"
export PATH="$JAVA_HOME/bin:$PREFIX/bin:/data/user/0/com.agy/files/runtime/bin:$PATH"

PROJECT="/data/user/0/com.agy/files/.gemini/antigravity-app/scratch/Notely"
ANDROID_JAR="$HOME/android-sdk/platforms/android-35/android.jar"
BUILD="$PROJECT/build"

echo "=== 1. Clean build directory ==="
rm -rf "$BUILD"
mkdir -p "$BUILD/gen" "$BUILD/classes" "$BUILD/dex" "$BUILD/tools" "$BUILD/res_compiled"

echo "=== 2. Compile resources with aapt2 ==="
aapt2 compile --dir "$PROJECT/res" -o "$BUILD/res_compiled/resources.zip"

echo "=== 3. Link resources & generate R.java ==="
aapt2 link \
    -o "$BUILD/base.apk" \
    -I "$ANDROID_JAR" \
    --manifest "$PROJECT/AndroidManifest.xml" \
    --java "$BUILD/gen" \
    --min-sdk-version 26 \
    --target-sdk-version 35 \
    --auto-add-overlay \
    "$BUILD/res_compiled/resources.zip"

echo "=== 4. Compile Java sources (targeting Java 17 for d8) ==="
javac --release 17 -encoding UTF-8 -Xlint:deprecation \
    -cp "$ANDROID_JAR" \
    -d "$BUILD/classes" \
    "$BUILD/gen/com/amaterasu/notely/R.java" \
    "$PROJECT/src/com/amaterasu/notely/"*.java

echo "=== 5. Convert bytecode to DEX with d8 ==="
CLASS_FILES=$(find "$BUILD/classes" -name "*.class")
d8 --min-api 26 \
   --lib "$ANDROID_JAR" \
   --output "$BUILD/dex" \
   $CLASS_FILES

echo "=== 6. Pack & 4-byte align APK ==="
javac --release 17 -d "$BUILD/tools" "$PROJECT/build_tools/ApkPacker.java"
java -cp "$BUILD/tools" ApkPacker "$BUILD/base.apk" "$BUILD/dex/classes.dex" "$BUILD/unsigned.apk"

echo "=== 7. Generate signing key (if missing) & sign APK ==="
KEYSTORE="$PROJECT/build_tools/notely-release.jks"
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -v \
        -keystore "$KEYSTORE" \
        -storepass notely106 -keypass notely106 \
        -alias notely \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=Amaterasu106,O=Notely,C=IN"
fi

apksigner sign \
    --ks "$KEYSTORE" \
    --ks-pass pass:notely106 \
    --key-pass pass:notely106 \
    --ks-key-alias notely \
    --v1-signing-enabled true \
    --v2-signing-enabled true \
    --v3-signing-enabled true \
    --out "$BUILD/Notely-v1.2.2.apk" \
    "$BUILD/unsigned.apk"

echo "=== 8. Verify APK signature & metadata ==="
apksigner verify --verbose --print-certs "$BUILD/Notely-v1.2.2.apk"
aapt2 dump badging "$BUILD/Notely-v1.2.2.apk" | head -n 25

echo "=== 9. Build info ==="
ls -lh "$BUILD/Notely-v1.2.2.apk"
echo "BUILD SUCCEEDED!"

#!/usr/bin/env bash
# Build do Lil TV Lite. aapt2 + javac + d8 + zipalign + apksigner (chave AOSP,
# mesma assinatura do Lil TV instalado). Saída: build/LilTVLite.apk
set -euo pipefail
cd "$(dirname "$0")"

export JAVA_HOME="${JAVA_HOME:-$HOME/workspace/hy320-remote/toolchain/jdk-17.0.21.1+2}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BT="${BUILD_TOOLS:-$SDK/build-tools/35.0.0}"
AJ="${ANDROID_JAR:-$SDK/platforms/android-30/android.jar}"

VERSION_CODE=$(grep -oP 'android:versionCode="\K[0-9]+' AndroidManifest.xml)
VERSION_NAME=$(grep -oP 'android:versionName="\K[^"]+' AndroidManifest.xml)
echo "Lil TV Lite v$VERSION_NAME (versionCode $VERSION_CODE)"
rm -rf build && mkdir -p build/gen build/classes build/dex

"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml \
  --java build/gen --min-sdk-version 28 --target-sdk-version 30 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" build/res.zip

javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" \
  -classpath "$BT/core-lambda-stubs.jar" -Xlint:-options \
  -d build/classes $(find src build/gen -name '*.java')

"$BT/d8" --release --min-api 28 --lib "$AJ" --output build/dex \
  $(find build/classes -name '*.class')

python3 - <<'EOF'
import shutil, zipfile
shutil.copy('build/base.apk', 'build/unsigned.apk')
with zipfile.ZipFile('build/unsigned.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    z.write('build/dex/classes.dex', 'classes.dex')
EOF

KEYS="$HOME/android-keys"
if [ ! -f "$KEYS/platform.pk8" ] || [ ! -f "$KEYS/platform.x509.pem" ]; then
  mkdir -p build/keys
  for f in platform.pk8 platform.x509.pem; do
    curl -sfL --retry 5 --retry-delay 3 "https://android.googlesource.com/platform/build/+/refs/heads/master/target/product/security/$f?format=TEXT" \
      | base64 -d > "build/keys/$f"
  done
  KEYS="build/keys"
fi

"$BT/zipalign" -p -f 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --key "$KEYS/platform.pk8" --cert "$KEYS/platform.x509.pem" \
  --out build/LilTVLite.apk build/aligned.apk
"$BT/apksigner" verify --print-certs build/LilTVLite.apk | head -3
"$BT/aapt2" dump badging build/LilTVLite.apk | head -5
ls -l build/LilTVLite.apk
echo BUILD-OK

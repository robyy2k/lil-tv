#!/usr/bin/env bash
# Build do TV ao vivo. aapt2 + javac + d8 + zipalign + apksigner (chave AOSP,
# mesma assinatura do Lil TV instalado). Saída: build/TVAovivo.apk
set -euo pipefail
cd "$(dirname "$0")"

export JAVA_HOME="${JAVA_HOME:-$HOME/workspace/hy320-remote/toolchain/jdk-17.0.21.1+2}"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
BT="${BUILD_TOOLS:-$SDK/build-tools/35.0.0}"
AJ="${ANDROID_JAR:-$SDK/platforms/android-30/android.jar}"

VERSION_CODE=$(grep -oP 'android:versionCode="\K[0-9]+' AndroidManifest.xml)
VERSION_NAME=$(grep -oP 'android:versionName="\K[^"]+' AndroidManifest.xml)
echo "TV ao vivo v$VERSION_NAME (versionCode $VERSION_CODE)"
if [ ! -d libs/x ]; then
  echo "Baixando dependências (Media3 1.4.1 + Guava)..."
  mkdir -p libs/x
  for a in media3-common media3-container media3-datasource media3-decoder media3-exoplayer media3-exoplayer-hls media3-extractor; do
    curl -sfL --retry 5 --retry-delay 3 "https://dl.google.com/android/repository/addons_list-5.xml" > /dev/null || true
    curl -sfL --retry 5 --retry-delay 3 "https://maven.google.com/androidx/media3/$a/1.4.1/$a-1.4.1.aar" -o "libs/$a.aar"
    mkdir -p "libs/x/$a" && (cd "libs/x/$a" && unzip -qo "../../$a.aar" classes.jar)
  done
  curl -sfL --retry 5 --retry-delay 3 "https://repo1.maven.org/maven2/com/google/guava/guava/32.1.2-android/guava-32.1.2-android.jar" -o libs/guava.jar
  curl -sfL --retry 5 --retry-delay 3 "https://repo1.maven.org/maven2/com/google/guava/failureaccess/1.0.2/failureaccess-1.0.2.jar" -o libs/failureaccess.jar
  curl -sfL --retry 5 --retry-delay 3 "https://repo1.maven.org/maven2/com/google/guava/listenablefuture/9999.0-empty-to-avoid-conflict-with-guava/listenablefuture-9999.0-empty-to-avoid-conflict-with-guava.jar" -o libs/listenablefuture.jar
  curl -sfL --retry 5 --retry-delay 3 "https://maven.google.com/androidx/annotation/annotation-jvm/1.7.1/annotation-jvm-1.7.1.jar" -o libs/annotation.jar
fi
rm -rf build && mkdir -p build/gen build/classes build/dex

"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml \
  --java build/gen --min-sdk-version 28 --target-sdk-version 30 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" build/res.zip

javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" \
  -classpath "$BT/core-lambda-stubs.jar:$(echo libs/x/*/classes.jar | tr ' ' ':')" -Xlint:-options \
  -d build/classes $(find src build/gen -name '*.java')

"$BT/d8" --release --min-api 28 --lib "$AJ" --output build/dex \
  $(find build/classes -name '*.class') libs/x/*/classes.jar libs/guava.jar libs/failureaccess.jar libs/listenablefuture.jar libs/annotation.jar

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
  --out build/TVAovivo.apk build/aligned.apk
"$BT/apksigner" verify --print-certs build/TVAovivo.apk
"$BT/aapt2" dump badging build/TVAovivo.apk
ls -l build/TVAovivo.apk
echo BUILD-OK

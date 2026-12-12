#!/usr/bin/env bash
# Build Linux do Lil TV (launcher novo, pacote com.lilgoat.tvlauncher).
# Adaptado de ~/projetor-build/app/build-linux30.sh (pipeline validado):
# aapt2 + javac 11 (-source 8) + d8 + zipalign + apksigner (chave AOSP).
# Roda NO PC (~/projetor-novo). Saída: build/LilTV.apk. Nada é instalado.
set -euo pipefail
cd "$(dirname "$0")"

export JAVA_HOME=/usr/lib/jvm/java-11-openjdk
export PATH="$JAVA_HOME/bin:$PATH"
SDK=$HOME/Android/Sdk
BT=$SDK/build-tools/35.0.0
AJ=$SDK/platforms/android-30/android.jar
KEYS=$HOME/android-keys

VERSION_CODE=$(grep -oP 'android:versionCode="\K[0-9]+' AndroidManifest.xml)
VERSION_NAME=$(grep -oP 'android:versionName="\K[^"]+' AndroidManifest.xml)
rm -rf build && mkdir -p build/gen build/classes build/dex

echo "== aapt2 compile =="
"$BT/aapt2" compile --dir res -o build/res.zip
echo "== aapt2 link =="
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml \
  --java build/gen --min-sdk-version 28 --target-sdk-version 30 \
  --version-code "$VERSION_CODE" --version-name "$VERSION_NAME" build/res.zip

echo "== javac =="
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" -classpath "$BT/core-lambda-stubs.jar" -Xlint:-options \
  -d build/classes $(find src build/gen -name '*.java')

echo "== d8 =="
"$BT/d8" --release --min-api 28 --lib "$AJ" --output build/dex $(find build/classes -name '*.class')

python3 - build <<'EOF'
import shutil, zipfile
shutil.copy('build/base.apk', 'build/unsigned.apk')
with zipfile.ZipFile('build/unsigned.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    z.write('build/dex/classes.dex', 'classes.dex')
EOF

echo "== zipalign + apksigner =="
"$BT/zipalign" -p -f 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --key "$KEYS/platform.pk8" --cert "$KEYS/platform.x509.pem" \
  --out build/LilTV.apk build/aligned.apk
"$BT/apksigner" verify --print-certs build/LilTV.apk
ls -l build/LilTV.apk
echo BUILD-OK

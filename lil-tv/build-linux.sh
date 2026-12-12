#!/usr/bin/env bash
# Build Linux do Lil TV (launcher, pacote com.lilgoat.tvlauncher).
# aapt2 + javac (-source 8) + d8 + zipalign + apksigner (chave AOSP).
# Saída: build/LilTV.apk. Nada é instalado.
#
# Toolchain: usa JAVA_HOME/ANDROID_HOME se definidos; senão procura nos
# lugares usuais (PC do Roberth, VM, CI). Se as chaves de plataforma não
# existirem em ~/android-keys, baixa as chaves AOSP públicas (as mesmas
# do workflow de release — mesma assinatura das versões anteriores).
set -euo pipefail
cd "$(dirname "$0")"

# --- JDK ---
if [ -z "${JAVA_HOME:-}" ] || [ ! -x "$JAVA_HOME/bin/javac" ]; then
  for d in /usr/lib/jvm/java-11-openjdk /usr/lib/jvm/java-17-openjdk \
           /usr/lib/jvm/java-21-openjdk /usr/lib/jvm/default-java; do
    if [ -x "$d/bin/javac" ]; then JAVA_HOME="$d"; break; fi
  done
fi
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
  export JAVA_HOME
  export PATH="$JAVA_HOME/bin:$PATH"
fi
command -v javac >/dev/null || { echo "ERRO: javac nao encontrado (instale um JDK 11+)"; exit 1; }

# --- Android SDK ---
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
[ -d "$SDK" ] || SDK="$HOME/android-sdk"
[ -d "$SDK" ] || { echo "ERRO: Android SDK nao encontrado em $SDK"; exit 1; }
BT="${BUILD_TOOLS:-}"
if [ -z "$BT" ] || [ ! -x "$BT/aapt2" ]; then
  for d in "$SDK"/build-tools/35.0.0 "$SDK"/build-tools/34.0.0 "$SDK"/build-tools/*; do
    if [ -x "$d/aapt2" ]; then BT="$d"; break; fi
  done
fi
[ -n "$BT" ] && [ -x "$BT/aapt2" ] || { echo "ERRO: build-tools (aapt2) nao encontrado"; exit 1; }
AJ="${ANDROID_JAR:-}"
if [ -z "$AJ" ] || [ ! -f "$AJ" ]; then
  for p in android-30 android-34 android-35 android-33 android-31; do
    if [ -f "$SDK/platforms/$p/android.jar" ]; then AJ="$SDK/platforms/$p/android.jar"; break; fi
  done
fi
[ -n "$AJ" ] && [ -f "$AJ" ] || { echo "ERRO: android.jar nao encontrado"; exit 1; }
echo "JDK: $(javac -version 2>&1) | build-tools: $BT | android.jar: $AJ"

VERSION_CODE=$(grep -oP 'android:versionCode="\K[0-9]+' AndroidManifest.xml)
VERSION_NAME=$(grep -oP 'android:versionName="\K[^"]+' AndroidManifest.xml)
echo "Lil TV v$VERSION_NAME (versionCode $VERSION_CODE)"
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

python3 - <<'EOF'
import shutil, zipfile
shutil.copy('build/base.apk', 'build/unsigned.apk')
with zipfile.ZipFile('build/unsigned.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    z.write('build/dex/classes.dex', 'classes.dex')
EOF

# --- Chave de assinatura (plataforma AOSP) ---
KEYS="${ANDROID_KEYS:-$HOME/android-keys}"
if [ ! -f "$KEYS/platform.pk8" ] || [ ! -f "$KEYS/platform.x509.pem" ]; then
  echo "== chaves AOSP publicas (download) =="
  mkdir -p build/keys
  for f in platform.pk8 platform.x509.pem; do
    curl -sL "https://android.googlesource.com/platform/build/+/refs/heads/master/target/product/security/$f?format=TEXT" \
      | base64 -d > "build/keys/$f"
  done
  KEYS="build/keys"
fi

echo "== zipalign + apksigner =="
"$BT/zipalign" -p -f 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --key "$KEYS/platform.pk8" --cert "$KEYS/platform.x509.pem" \
  --out build/LilTV.apk build/aligned.apk
"$BT/apksigner" verify --print-certs build/LilTV.apk
ls -l build/LilTV.apk
echo BUILD-OK

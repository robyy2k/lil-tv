#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME=${JAVA_HOME:-$PWD/toolchain/jdk-17.0.21.1+2}
export PATH="$JAVA_HOME/bin:$PATH"
BT=${BUILD_TOOLS:-$PWD/toolchain/bt/android-14}
AJ=${ANDROID_JAR:-$PWD/toolchain/plat/android-34/android.jar}
# Receptor de arquivos embutido (RecvJar.java) é gerado por recv-helper/build.sh
# quando Recv.java muda; o build normal usa o que já está no código.
rm -rf app/build && mkdir -p app/build/gen app/build/classes app/build/dex
"$BT/aapt2" compile --dir app/res -o app/build/res.zip
"$BT/aapt2" link -o app/build/base.apk -I "$AJ" --manifest app/AndroidManifest.xml \
  --java app/build/gen --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 13 --version-name 2.7.0 app/build/res.zip
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" -classpath "$BT/core-lambda-stubs.jar" -Xlint:-options \
  -d app/build/classes $(find app/src app/build/gen -name '*.java')
"$BT/d8" --release --min-api 26 --lib "$AJ" --output app/build/dex $(find app/build/classes -name '*.class')
python3 - <<'EOF'
import shutil, zipfile
shutil.copy('app/build/base.apk', 'app/build/unsigned.apk')
with zipfile.ZipFile('app/build/unsigned.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    z.write('app/build/dex/classes.dex', 'classes.dex')
EOF
# Keystore própria fora do repositório; senha via variável de ambiente.
: "${KEYSTORE_PASS:?defina KEYSTORE_PASS com a senha da keystore}"
if [ ! -f keystore.jks ]; then
  keytool -genkeypair -keystore keystore.jks -alias hy320 -keyalg RSA -keysize 2048 \
    -validity 10000 -storepass "$KEYSTORE_PASS" -keypass "$KEYSTORE_PASS" \
    -dname "CN=Lil Goat, O=Lil Controller, C=BR" >/dev/null 2>&1
fi
"$BT/zipalign" -p -f 4 app/build/unsigned.apk app/build/aligned.apk
"$BT/apksigner" sign --ks keystore.jks --ks-pass "pass:$KEYSTORE_PASS" --key-pass "pass:$KEYSTORE_PASS" \
  --out LilController.apk app/build/aligned.apk
"$BT/apksigner" verify LilController.apk && ls -l LilController.apk && echo BUILD-OK

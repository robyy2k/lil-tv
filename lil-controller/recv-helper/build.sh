#!/usr/bin/env bash
# Compila o receptor (Recv.java) pra dex, empacota como jar e gera
# app/src/.../RecvJar.java com o jar em base64 + md5, pra ir embutido
# no Lil Controller igual aos outros helpers (apps.jar, inject.jar).
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME=${JAVA_HOME:-$PWD/../toolchain/jdk-17.0.21.1+2}
export PATH="$JAVA_HOME/bin:$PATH"
BT=${BUILD_TOOLS:-$PWD/../toolchain/bt/android-14}
AJ=${ANDROID_JAR:-$PWD/../toolchain/plat/android-34/android.jar}
rm -rf classes dex && mkdir -p classes dex
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" \
  -classpath "$BT/core-lambda-stubs.jar" -Xlint:-options \
  -d classes src/Recv.java
"$BT/d8" --release --min-api 26 --lib "$AJ" --output dex classes/Recv.class 'classes/Recv$Transfer.class'
python3 - <<'EOF'
import base64, hashlib, zipfile
with zipfile.ZipFile('recv.jar', 'w', zipfile.ZIP_DEFLATED) as z:
    z.write('dex/classes.dex', 'classes.dex')
data = open('recv.jar', 'rb').read()
md5 = hashlib.md5(data).hexdigest()
b64 = base64.b64encode(data).decode()
lines = [b64[i:i+100] for i in range(0, len(b64), 100)]
body = '\n            + '.join('"%s"' % l for l in lines)
out = '''package com.lilgoat.hy320remote;

/** Receptor de arquivos (recv-helper/src/Recv.java) embutido em base64. Gerado por recv-helper/build.sh — não editar na mão. */
final class RecvJar {
    static final String MD5 = "%s";
    static final String B64 =
            %s;
    private RecvJar() {}
}
''' % (md5, body)
open('../app/src/com/lilgoat/hy320remote/RecvJar.java', 'w').write(out)
print('recv.jar', len(data), 'bytes md5', md5)
EOF
echo RECV-BUILD-OK

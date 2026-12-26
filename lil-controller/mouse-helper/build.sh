#!/usr/bin/env bash
# Compila o ajudante do modo mouse (MouseHelper.java) pra dex, empacota como
# jar e gera app/src/.../MouseJar.java com o jar em base64 + tamanho, pra ir
# embutido no Lil Controller igual aos outros helpers (inject.jar, recv.jar).
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME=${JAVA_HOME:-$PWD/../toolchain/jdk-17.0.21.1+2}
export PATH="$JAVA_HOME/bin:$PATH"
BT=${BUILD_TOOLS:-$PWD/../toolchain/bt/android-14}
AJ=${ANDROID_JAR:-$PWD/../toolchain/plat/android-34/android.jar}
rm -rf classes dex && mkdir -p classes dex
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" \
  -classpath "$BT/core-lambda-stubs.jar" -Xlint:-options \
  -d classes src/MouseHelper.java
"$BT/d8" --release --min-api 26 --lib "$AJ" --output dex classes/MouseHelper.class
python3 - <<'EOF'
import base64, zipfile
with zipfile.ZipFile('mouse.jar', 'w', zipfile.ZIP_DEFLATED) as z:
    z.write('dex/classes.dex', 'classes.dex')
data = open('mouse.jar', 'rb').read()
b64 = base64.b64encode(data).decode()
lines = [b64[i:i+100] for i in range(0, len(b64), 100)]
body = '\n            + '.join('"%s"' % l for l in lines)
out = '''package com.lilgoat.hy320remote;

/** Ajudante do modo mouse (mouse-helper/src/MouseHelper.java) embutido em base64. Gerado por mouse-helper/build.sh — não editar na mão. */
final class MouseJar {
    static final int SIZE = %d;
    static final String B64 =
            %s;
    private MouseJar() {}
}
''' % (len(data), body)
open('../app/src/com/lilgoat/hy320remote/MouseJar.java', 'w').write(out)
print('mouse.jar', len(data), 'bytes')
EOF
echo MOUSE-BUILD-OK

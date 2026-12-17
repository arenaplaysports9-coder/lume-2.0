#!/bin/bash
set -e
cd "$(dirname "$0")"
export JAVA_HOME="$PWD/jdk"
export PATH="$JAVA_HOME/bin:$PATH"
BT="$PWD/sdk/build-tools/34.0.0"
AJAR="$PWD/sdk/platforms/android-34/android.jar"
rm -rf build && mkdir -p build/compiled build/classes build/dex
"$BT/aapt2" compile --dir res -o build/compiled/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJAR" --manifest AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 3 --version-name 1.0.2 build/compiled/res.zip
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 8 -target 8 -cp "$AJAR" \
  -d build/classes src/br/lltv/lume/*.java
"$BT/d8" --lib "$AJAR" --min-api 26 --output build/dex build/classes/br/lltv/lume/*.class
cd build && zip -q base.apk dex/classes.dex && cd ..
# classes.dex precisa ficar na raiz do APK
python3 - <<'EOF'
import zipfile, shutil
zin = zipfile.ZipFile('build/base.apk')
zout = zipfile.ZipFile('build/unsigned.apk', 'w', zipfile.ZIP_DEFLATED)
for item in zin.infolist():
    nome = 'classes.dex' if item.filename == 'dex/classes.dex' else item.filename
    # Android 11+ (targetSdk>=30): resources.arsc PRECISA ficar sem compressao,
    # senao a instalacao falha com "O app nao foi instalado".
    tipo = zipfile.ZIP_STORED if nome == 'resources.arsc' else zipfile.ZIP_DEFLATED
    info = zipfile.ZipInfo(nome, date_time=item.date_time)
    info.compress_type = tipo
    info.external_attr = item.external_attr
    zout.writestr(info, zin.read(item.filename))
zout.close(); zin.close()
EOF
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f debug.keystore ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore debug.keystore -storepass android \
    -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Lume 2.0, O=LLTV Brasil, C=BR" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --key-pass pass:android \
  --min-sdk-version 21 --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --out lume-2.0-v1.0.2.apk build/aligned.apk
"$BT/apksigner" verify --verbose lume-2.0-v1.0.2.apk | head -4
"$BT/aapt2" dump badging lume-2.0-v1.0.2.apk | head -6
ls -la lume-2.0-v1.0.2.apk

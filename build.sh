#!/bin/bash
set -e
export JAVA_HOME=/downloads/jdk
export PATH=$JAVA_HOME/bin:$PATH
BT=/downloads/sdk/build-tools/34.0.0
AJ=/downloads/sdk/platforms/android-34/android.jar
cd /downloads/noor
rm -rf gen out
mkdir -p gen out/classes out/dex
echo "[1/6] aapt2 compile"
$BT/aapt2 compile --dir res -o out/res.zip
echo "[2/6] aapt2 link"
$BT/aapt2 link -o out/base.apk -I $AJ --manifest AndroidManifest.xml -R out/res.zip --java gen --auto-add-overlay
echo "[3/6] javac"
javac -encoding UTF-8 -nowarn -source 8 -target 8 -bootclasspath $AJ -d out/classes $(find java gen -name '*.java') > out/javac.log 2>&1 || { grep -v -i 'bootstrap class path\|obsolete\|source value 8\|target value 8' out/javac.log; echo "JAVAC FAILED"; exit 1; }
echo "[4/6] d8"
$BT/d8 --lib $AJ --min-api 24 --output out/dex $(find out/classes -name '*.class')
cp out/base.apk out/unsigned.apk
(cd out/dex && zip -q -u ../unsigned.apk classes.dex)
zip -q -r out/unsigned.apk assets
echo "[5/6] zipalign"
$BT/zipalign -f 4 out/unsigned.apk out/aligned.apk
echo "[6/6] sign"
KS=${KS:-/downloads/noor-release.keystore}
KSPASS=${KSPASS:-$(cat /downloads/noor-release.pass 2>/dev/null)}
KEYPASS=${KEYPASS:-$KSPASS}
$BT/apksigner sign --ks "$KS" --ks-pass "pass:$KSPASS" --key-pass "pass:$KEYPASS" \
   --out out/noor.apk out/aligned.apk
$BT/apksigner verify out/noor.apk && echo "SIGNED OK"
ls -la out/noor.apk

#!/bin/bash
# Builds and signs the app with open-source tools only.
set -e
cd "$(dirname "$0")"; T=${TOOLS:-../tools}; B=../build; rm -rf $B; mkdir -p $B/gen $B/cls $B/dex
export JAVA_TOOL_OPTIONS= _JAVA_OPTIONS=
[ -f beambank.p12 ] || keytool -genkeypair -keystore beambank.p12 -storetype PKCS12 -storepass beambank -alias beambank -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Beam Bank"
$T/aapt2 compile --dir res -o $B/res.zip
$T/aapt2 link -I $T/android.jar --manifest AndroidManifest.xml -o $B/base.apk $B/res.zip --auto-add-overlay --java $B/gen
javac -nowarn -source 11 -target 11 -d $B/cls -cp $T/android.jar src/uk/beambank/app/*.java $B/gen/uk/beambank/app/R.java 2>&1 | grep -E 'error|\.java' || true
java -cp $T/r8.jar com.android.tools.r8.D8 --release --min-api 31 --lib $T/android.jar --output $B/dex $(find $B/cls -name '*.class')
cp $B/base.apk $B/un.apk; (cd $B/dex && zip -q ../un.apk classes.dex)
javac -d $B -cp $T/apksig.jar Sign.java; java -cp $B:$T/apksig.jar Sign $B/un.apk $B/BeamBank.apk beambank.p12 beambank
ls -la $B/BeamBank.apk

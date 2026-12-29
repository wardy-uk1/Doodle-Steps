#!/bin/bash
# Builds Doodle Steps without Gradle. Needs: JDK 17+, kotlinc, aapt, zipalign, and the Android SDK's android-35 and android-32 platforms and build-tools 35.
set -e; cd "$(dirname "$0")"; SDK=${SDK:-/opt/dev/sdk}; KC=${KC:-/opt/dev/kotlinc}; J=$SDK/platforms/android-35/android.jar; BT=$SDK/build-tools/35.0.0/lib
rm -rf out; mkdir -p out/dex
$KC/bin/kotlinc -nowarn -jvm-target 1.8 -cp $J app/src/main/kotlin/uk/doodlesteps/*.kt -d out/app.jar 2>&1 | grep -v "Picked up" || true; test -s out/app.jar
java -cp $BT/d8.jar com.android.tools.r8.D8 --release --min-api 29 --lib $J --output out/dex out/app.jar $KC/lib/kotlin-stdlib.jar 2>&1 | grep -v "Picked up" || true
A=aapt; Z=zipalign; if ! command -v aapt >/dev/null; then A=$SDK/build-tools/35.0.0/aapt; Z=$SDK/build-tools/35.0.0/zipalign; fi
$A package -f -M app/src/main/AndroidManifest.xml -S app/src/main/res -A app/src/main/assets -I ${RES:-$SDK/platforms/android-32/android.jar} -F out/raw.apk
(cd out/dex && zip -q ../raw.apk classes*.dex); $Z -f 4 out/raw.apk out/aligned.apk
# The signing key comes from the SIGNING secret on GitHub, or from signing.txt on your own computer ("password:key").
S=${SIGNING:-$(cat signing.txt)}; PASS=${S%%:*}; export PASS; printf '%s' "${S#*:}" | base64 -d > out/key.jks; trap 'rm -f out/key.jks' EXIT
java -jar $BT/apksigner.jar sign --ks out/key.jks --ks-pass env:PASS --out out/DoodleSteps.apk out/aligned.apk 2>&1 | grep -v "Picked up" || true
ls -la out/DoodleSteps.apk

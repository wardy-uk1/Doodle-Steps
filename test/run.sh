#!/bin/bash
# Runs the app's own code against real Android graphics libraries.
cd /home/claude/doodle; SDK=/opt/dev/sdk; J=$SDK/platforms/android-35/android.jar; D=$SDK/build-tools/35.0.0/lib/d8.jar; X=${1:-Play}
/opt/dev/kotlinc/bin/kotlinc -nowarn -jvm-target 1.8 -cp $J:out/app.jar:/opt/dev/t/out test/*.kt -d out/test.jar 2>&1 | grep -E "error|exception"
rm -rf out/tdex; mkdir -p out/tdex; java -cp $D com.android.tools.r8.D8 --min-api 28 --lib $J --output out/tdex --classpath out/app.jar --classpath /opt/dev/kotlinc/lib/kotlin-stdlib.jar out/test.jar $(find /opt/dev/t/out/com -name '*.class') 2>&1 | grep -iE "error"
mv out/tdex/classes.dex out/tdex/classes2.dex; cp out/dex/classes.dex out/tdex/   # the very same code that is in the APK
(cd out/tdex && zip -q t.jar *.dex); mkdir -p /opt/dev/img/tmp/assets; cp app/src/main/assets/* /opt/dev/img/tmp/assets/; cp out/tdex/t.jar /opt/dev/img/tmp/; : > /opt/dev/logcat.txt
/opt/dev/arun t.jar $X 2>&1 | tail -${2:-90}

#!/bin/sh
set -e
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
rm -rf out && mkdir -p out/classes
aapt package -f -M AndroidManifest.xml -S res -I $JAR -F out/unsigned.apk
javac -nowarn -source 8 -target 8 -bootclasspath $JAR -d out/classes src/app/newshade/*.java
dalvik-exchange --dex --output=out/classes.dex out/classes
(cd out && aapt add unsigned.apk classes.dex >/dev/null)
zipalign -f 4 out/unsigned.apk out/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias k -keyalg RSA -keysize 2048 -validity 10000 -dname CN=NewShade
apksigner sign --ks debug.keystore --ks-pass pass:android --out out/NewShade.apk out/aligned.apk

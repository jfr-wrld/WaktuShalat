#!/bin/bash
set -eu
cd "$(dirname "$0")"
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
sdk=${ANDROID_HOME:-$HOME/Library/Android/sdk}
export PATH="$JAVA_HOME/bin:$sdk/build-tools/36.0.0:$PATH"
jar="$sdk/platforms/android-37.0/android.jar"
mkdir -p out/{gen,classes} .local
if [ ! -f res/drawable-nodpi/frame_4_47.webp ]; then node frames.cjs; fi
python3 themes.py
aapt2 compile --dir out/widget-res -o out/res.zip
aapt2 link -I "$jar" --manifest AndroidManifest.xml --java out/gen -o out/base.apk out/res.zip
javac --release 11 -Xlint:all -cp "$jar" -d out/classes out/gen/id/waktu/lokal/R.java *.java
java -cp out/classes id.waktu.lokal.Test
d8 --min-api 30 --lib "$jar" --output out out/classes/id/waktu/lokal/*.class
(cd out && zip -q base.apk classes.dex)
zipalign -f 4 out/base.apk out/aligned.apk
umask 077
if [ ! -f .local/test.jks ]; then
openssl rand -hex 24 > .local/pass
keytool -genkeypair -keystore .local/test.jks -storepass:file .local/pass -alias waktu -keyalg RSA -validity 3650 -dname CN=Waktu
fi
apksigner sign --ks .local/test.jks --ks-pass file:.local/pass --out out/Waktu.apk out/aligned.apk
apksigner verify --verbose out/Waktu.apk

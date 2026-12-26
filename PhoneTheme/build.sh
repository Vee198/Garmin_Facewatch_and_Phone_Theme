#!/bin/bash
# build.sh - art -> test pictures -> .mtz -> signed APK.  Needs JDK 17+, Gradle, Python (pillow, numpy). No Android Studio.
set -e; cd "$(dirname "$0")"; export PYTHONDONTWRITEBYTECODE=1
B=build; T=build-tools; L=$T/libs; PKG=com/veerachai/cattheme
[ -d $L ] || (cd $T && gradle -q --no-daemon fetch)
SDK=$(ls $L/sdk/*.jar); mkdir -p $B/{gen,cls,dex,tcls,shots,aapt,robo}
[ -x $B/aapt/aapt2 ] || { unzip -qo $L/aapt/*.jar aapt2 -d $B/aapt; chmod +x $B/aapt/aapt2; }
python3 tools/make_art.py; python3 tools/make_icons.py; python3 tools/make_widget_art.py; python3 tools/make_sounds.py
[ -f app/assets/CatTheme.mtz ] || touch app/assets/CatTheme.mtz
link(){ $B/aapt/aapt2 compile --dir app/res -o $B/res.zip; $B/aapt/aapt2 link -I $SDK --manifest app/AndroidManifest.xml -A app/assets --java $B/gen -o $B/base.apk -0 mtz -0 ogg $B/res.zip; }
link
javac -nowarn -source 11 -target 11 -cp $SDK -d $B/cls $(find app/src $B/gen -name '*.java') 2>&1 | grep -v -E "^warning|^[0-9]+ warning|^Note" || true
[ -f $B/cls/$PKG/CatWallpaper.class ]
bash test/run.sh
python3 tools/make_mtz.py; link
java -cp $L/tools/r8-*.jar com.android.tools.r8.D8 --release --min-api 26 --lib $SDK --lib $(dirname $(dirname $(readlink -f $(which javac)))) --output $B/dex $(find $B/cls -name '*.class')
cp $B/base.apk $B/unsigned.apk; (cd $B/dex && zip -q ../unsigned.apk classes.dex)
# signing key: kept outside git. The same key is needed for every update, otherwise the phone refuses it.
[ -f key/cattheme.p12 ] || ( mkdir -p key; umask 077; head -c 24 /dev/urandom | base64 | tr -d '/+=\n' > key/password.txt
  keytool -genkeypair -keystore key/cattheme.p12 -storetype PKCS12 -storepass:file key/password.txt -alias cat -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=CatTheme" 2>/dev/null )
mkdir -p dist; javac -cp $L/tools/apksig-*.jar -d $B tools/Sign.java
java -cp $B:$(ls $L/tools/apksig-*.jar) Sign $B/unsigned.apk dist/CatTheme.apk key/cattheme.p12 key/password.txt
cp app/assets/CatTheme.mtz dist/; ls -la dist

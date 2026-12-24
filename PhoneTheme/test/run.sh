#!/bin/bash
# test/run.sh - runs SceneTest (called by build.sh)
set -e; cd "$(dirname "$0")/.."; B=build; L=build-tools/libs; J=$B/robo
for a in $L/robo/*.aar; do n=$(basename $a .aar); [ -f $J/$n.jar ] || { unzip -qo -p $a classes.jar > $J/$n.jar; }; done
[ -f $J/android-all-instrumented-16-robolectric-13921718-i7.jar ] || cp $L/robo/android-all-instrumented*.jar $J/
CP=$(ls $L/robo/*.jar | grep -v android-all | tr '\n' ':')$(ls $J/*.jar | grep -v android-all | tr '\n' ':')
mkdir -p $B/tcls/com/android/tools
printf 'android_merged_manifest=%s\nandroid_merged_assets=%s\nandroid_resource_apk=%s\nandroid_custom_package=com.veerachai.cattheme\n' $PWD/app/AndroidManifest.xml $PWD/app/assets $PWD/$B/base.apk > $B/tcls/com/android/tools/test_config.properties
javac -nowarn -cp $CP:$B/cls:$(ls $L/sdk/*.jar) -d $B/tcls test/SceneTest.java 2>&1 | grep -v -E "^Note|^warning|warning" || true
java -Xmx3g -Dshots=$PWD/$B/shots -Drobolectric.offline=true -Drobolectric.dependency.dir=$PWD/$J -Duser.timezone=Asia/Bangkok -cp $B/tcls:$B/cls:$CP:$(ls $L/sdk/*.jar) org.junit.runner.JUnitCore com.veerachai.cattheme.SceneTest 2>&1 | grep -v "Picked up" | tee $B/test.log | grep -v "^\s*at " | cut -c1-400 | head -50
grep -q "^OK" $B/test.log

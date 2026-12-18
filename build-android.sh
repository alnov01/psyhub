#!/usr/bin/env bash
# Generates the Android project, adds permissions + home-screen widget, and builds a debug APK.
# If the build WITH the widget fails, it is retried WITHOUT the widget so you still get an APK.
set -e
npm install
[ -d android ] || npx cap add android
npx cap sync android
cp -r brand/android-res/* android/app/src/main/res/
find android/app/src/main/res -name 'splash*.png' -exec cp brand/splash.png {} \;
M=android/app/src/main/AndroidManifest.xml
grep -q POST_NOTIFICATIONS $M || sed -i 's#</manifest>#    <uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>\n    <uses-permission android:name="android.permission.USE_EXACT_ALARM"/>\n    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED"/>\n</manifest>#' $M

W=native/widget
J=android/app/src/main/java/id/noviasari/hub
R=android/app/src/main/res
STATUS=android/widget-status.txt

add_widget() {
  [ -f "$J/MainActivity.java.orig" ] || cp "$J/MainActivity.java" "$J/MainActivity.java.orig"
  cp $W/java/NoviaWidget.java $W/java/NoviaCalWidget.java $W/java/MainActivity.java "$J/"
  cp $W/res/layout/widget_agenda.xml $R/layout/
  cp $W/res/layout/widget_calendar.xml $R/layout/
  cp $W/res/drawable/*.xml $R/drawable/
  cp $W/res/xml/widget_agenda_info.xml $W/res/xml/widget_calendar_info.xml $R/xml/
  cp $W/res/values/widget_strings.xml $R/values/
  python3 - "$M" "$W/receiver.xml" <<'PY'
import re,sys
m,r=sys.argv[1:3];s=open(m,encoding='utf-8').read();rc=open(r,encoding='utf-8').read()
for blk in re.findall(r'[ \t]*<receiver.*?</receiver>',rc,flags=re.S):
    name=re.search(r'android:name="([^"]+)"',blk).group(1)
    if 'android:name="'+name+'"' in s: continue
    i=s.rindex('</application>')
    s=s[:i]+blk.rstrip('\n')+'\n    '+s[i:]
open(m,'w',encoding='utf-8').write(s)
PY
}

remove_widget() {
  rm -f "$J/NoviaWidget.java" "$J/NoviaCalWidget.java" $R/layout/widget_agenda.xml $R/layout/widget_calendar.xml $R/drawable/widget_bg.xml $R/drawable/cal_*.xml $R/xml/widget_agenda_info.xml $R/xml/widget_calendar_info.xml $R/values/widget_strings.xml
  [ -f "$J/MainActivity.java.orig" ] && mv "$J/MainActivity.java.orig" "$J/MainActivity.java"
  python3 - "$M" <<'PY'
import re,sys
p=sys.argv[1];s=open(p,encoding='utf-8').read()
s=re.sub(r'\s*<receiver android:name="\.Novia(Cal)?Widget".*?</receiver>','',s,flags=re.S)
open(p,'w',encoding='utf-8').write(s)
PY
}

add_widget
cd android
if ./gradlew assembleDebug; then
  echo "Widget: INCLUDED" > widget-status.txt
else
  echo "WARNING: build with widget failed; retrying without widget"
  cd ..
  remove_widget
  cd android
  ./gradlew assembleDebug
  echo "Widget: NOT included (build with widget failed; see Actions log)" > widget-status.txt
fi
echo "APK: android/app/build/outputs/apk/debug/app-debug.apk"
cat widget-status.txt

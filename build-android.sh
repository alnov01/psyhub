#!/usr/bin/env bash
# Generates the Android project, adds permissions, and builds a debug APK.
set -e
npm install
[ -d android ] || npx cap add android
npx cap sync android
cp -r brand/android-res/* android/app/src/main/res/
find android/app/src/main/res -name 'splash*.png' -exec cp brand/splash.png {} \;
M=android/app/src/main/AndroidManifest.xml
grep -q POST_NOTIFICATIONS $M || sed -i 's#</manifest>#    <uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>\n    <uses-permission android:name="android.permission.USE_EXACT_ALARM"/>\n    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED"/>\n</manifest>#' $M
cd android && ./gradlew assembleDebug
echo "APK: android/app/build/outputs/apk/debug/app-debug.apk"

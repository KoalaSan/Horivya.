#!/usr/bin/env bash
set -euo pipefail
./gradlew :app:connectedDebugAndroidTest
# Gradle cleanup uninstalls test APK; reinstall on this disposable emulator for durable screenshots.
adb install -r app/build/outputs/apk/debug/*.apk
adb install -r app/build/outputs/apk/androidTest/debug/*.apk
mkdir -p suite-settings-evidence
runner=com.horivya.app.debug.test/androidx.test.runner.AndroidJUnitRunner
tests=com.horivya.app.update.SettingsEntryTest,com.horivya.app.update.UpdatePanelUiTest
for scale in 1.0 1.3; do
  adb shell settings put system font_scale "$scale"
  if [ "$scale" = 1.0 ]; then adb shell cmd uimode night no; else adb shell cmd uimode night yes; fi
  adb shell am force-stop com.horivya.app.debug
  adb shell am instrument -w -e class "$tests" "$runner" | tee "suite-settings-evidence/test-$scale.txt"
  grep -Eq '^OK \([1-9][0-9]* tests?\)' "suite-settings-evidence/test-$scale.txt"
done
adb pull /sdcard/Android/data/com.horivya.app.debug/files/suite-settings-evidence suite-settings-evidence/
adb shell settings put system font_scale 1.0
adb shell cmd uimode night no

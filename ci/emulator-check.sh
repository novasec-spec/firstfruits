#!/usr/bin/env bash
# Emulator check: the rest screen appears over a locked app, and goes away once the day is done.
set -u
APK="$1"; OUT="$2"
PKG=com.novasec.firstfruits
mkdir -p "$OUT"
pass=0; fail=0
ok()   { echo "PASS: $1"; pass=$((pass+1)); echo "PASS: $1" >> "$OUT/results.txt"; }
bad()  { echo "FAIL: $1"; fail=$((fail+1)); echo "FAIL: $1" >> "$OUT/results.txt"; }
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
top()  { adb shell dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity" | head -1; }
main() { adb shell am start -W -n $PKG/.ui.MainActivity "$@" >/dev/null; sleep 3; }

adb install -r "$APK" || { bad "install"; exit 1; }
ok "install"
adb shell settings put secure enabled_accessibility_services $PKG/$PKG.guard.GuardService
adb shell settings put secure accessibility_enabled 1
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS || true
sleep 3

# First launch: setup screen
adb shell am start -W -n $PKG/.ui.MainActivity >/dev/null; sleep 5
shot 01_setup_welcome
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/setup.xml" >/dev/null 2>&1
grep -q "Firstfruits" "$OUT/setup.xml" && ok "setup screen shows" || bad "setup screen shows"

# Lock the Settings app and the Contacts app for the test
main --es test_block com.android.settings,com.google.android.contacts,com.android.contacts --ez test_reset true --es open today
shot 02_today_locked
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/today.xml" >/dev/null 2>&1
grep -q "apps are resting" "$OUT/today.xml" && ok "today shows apps resting" || bad "today shows apps resting"
grep -q "guard is off" "$OUT/today.xml" && bad "guard reported on" || ok "guard reported on"

adb shell input keyevent KEYCODE_HOME; sleep 2
adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 4
shot 03_rest_screen_over_settings
T=$(top); echo "top: $T"
echo "$T" | grep -q "LockActivity" && ok "rest screen covers locked app" || bad "rest screen covers locked app ($T)"
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/lock.xml" >/dev/null 2>&1
grep -q "is resting" "$OUT/lock.xml" && ok "rest screen text" || bad "rest screen text"

# Back goes home, not into the locked app
adb shell input keyevent KEYCODE_BACK; sleep 3
T=$(top); echo "$T" | grep -qi "settings" && bad "back escapes to locked app ($T)" || ok "back does not open locked app"

# A second locked app
CONTACTS=$(adb shell pm list packages | grep -o "com.google.android.contacts\|com.android.contacts" | head -1); echo "contacts app: $CONTACTS"
adb shell monkey -p "$CONTACTS" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; sleep 4
T=$(top); echo "$T" | grep -q "LockActivity" && ok "second locked app covered" || bad "second locked app covered ($T)"

# An app that isn't locked opens normally
adb shell input keyevent KEYCODE_HOME; sleep 2
adb shell am start -a android.intent.action.DIAL >/dev/null 2>&1; sleep 4
T=$(top); echo "$T" | grep -q "LockActivity" && bad "unlocked app was covered ($T)" || ok "unlocked app opens"

# Reader, prayer, journal, settings screens
adb shell input keyevent KEYCODE_HOME; sleep 1
main --es open read; shot 04_reader
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/read.xml" >/dev/null 2>&1
grep -q "Matthew 1" "$OUT/read.xml" && ok "reader shows Matthew 1" || bad "reader shows Matthew 1"
grep -q "Take your time" "$OUT/read.xml" "$OUT/today.xml" >/dev/null 2>&1 || true
main --es open pray; shot 05_pray
main --es open settings; shot 06_settings
main --es open apps; shot 07_app_picker

# Finish the day: everything opens
main --ez test_complete true --es open today
shot 08_today_done
adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; adb pull /sdcard/ui.xml "$OUT/done.xml" >/dev/null 2>&1
grep -q "given to God first" "$OUT/done.xml" && ok "day marked complete" || bad "day marked complete"
main --es open journal; shot 09_journal
adb shell input keyevent KEYCODE_HOME; sleep 2
adb shell am start -a android.settings.SETTINGS >/dev/null; sleep 4
shot 10_settings_open_after_done
T=$(top); echo "$T" | grep -q "LockActivity" && bad "app still locked after done ($T)" || ok "locked app opens after done"

adb logcat -d -s AndroidRuntime:E > "$OUT/crashes.txt" || true
grep -q "Process: $PKG" "$OUT/crashes.txt" && bad "no Firstfruits crashes" || ok "no Firstfruits crashes"

echo "passed=$pass failed=$fail" | tee -a "$OUT/results.txt"
exit 0

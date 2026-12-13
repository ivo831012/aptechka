#!/bin/bash
# Снимки на всички екрани в емулатора.
set -x
mkdir -p shots
adb root || true
sleep 3
adb shell settings put global auto_time 0
adb shell setprop persist.sys.timezone Europe/Sofia
adb shell "date 121314202026.00" || true
adb shell settings put global hide_error_dialogs 1 || true
sleep 20
adb install -r Aptechka.apk
P=bg.anastasov.aptechka
adb shell pm grant $P android.permission.POST_NOTIFICATIONS || true
shot() { sleep "${2:-4}"; adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1; sleep 1; adb exec-out screencap -p > "shots/$1.png"; }
start() { adb shell am start -n $P/.MainActivity "$@" >/dev/null; }

start --es shot cabinet --ez shot_wipe true; shot empty 6
start --es shot cabinet --ez shot_demo true; shot cabinet 5
adb shell input swipe 500 1800 500 700 400; shot cabinet-2 2
start --es shot add; shot add
start --es shot edit; shot edit
start --es shot detail; shot detail
start --es shot plan; shot plan
start --es shot today; shot today
start --es shot family; shot family
start --es shot card; shot card
start --es shot more; shot more
start --es shot cabinet --ei shot_theme 2; shot dark-cabinet
start --es shot today --ei shot_theme 2; shot dark-today
start --es shot card --ei shot_theme 2; shot dark-card
start --es shot more --ei shot_theme 1; sleep 2
adb shell am start -n $P/.DoseActivity >/dev/null; shot dose 5
adb logcat -d -b crash > shots/crash.txt || true
adb logcat -d | grep -E "AndroidRuntime|FATAL|aptechka" | tail -200 > shots/log.txt || true
find shots -empty -delete
ls -la shots

#!/usr/bin/env bash
# Runs on a booted Android emulator inside GitHub Actions.
# reactivecircus/android-emulator-runner executes `script` line by line through
# /usr/bin/sh, so the workflow calls this file as a single command.
set -euo pipefail

MATRIX_NAME="${MATRIX_NAME:-device}"
CUTOUT="${CUTOUT:-none}"
WM_SIZE="${WM_SIZE:-}"
DENSITY="${DENSITY:-}"

mkdir -p artifacts
collect() {
  local rc=$?
  adb logcat -d > "artifacts/logcat-${MATRIX_NAME}.txt" 2>/dev/null || true
  adb shell dumpsys window windows > "artifacts/windows-${MATRIX_NAME}.txt" 2>/dev/null || true
  adb shell dumpsys activity > "artifacts/activity-${MATRIX_NAME}.txt" 2>/dev/null || true
  adb shell wm size > "artifacts/wm-size-${MATRIX_NAME}.txt" 2>/dev/null || true
  adb shell wm density > "artifacts/wm-density-${MATRIX_NAME}.txt" 2>/dev/null || true
  exit "$rc"
}
trap collect EXIT

adb wait-for-device
until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; do sleep 2; done
adb shell input keyevent 82 || true
adb shell wm dismiss-keyguard || true

if [ "$CUTOUT" != "none" ] && [ -n "$CUTOUT" ]; then
  adb shell cmd overlay enable "com.android.internal.display.cutout.emulation.$CUTOUT" || true
fi
if [ -n "$WM_SIZE" ]; then adb shell wm size "$WM_SIZE" || true; fi
if [ -n "$DENSITY" ]; then adb shell wm density "$DENSITY" || true; fi
adb shell wm size
adb shell wm density

adb install -r -t app/build/outputs/apk/debug/app-debug.apk
adb install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell appops set com.koki SYSTEM_ALERT_WINDOW allow || true
adb shell appops set com.koki SCHEDULE_EXACT_ALARM allow || true
adb shell pm grant com.koki android.permission.POST_NOTIFICATIONS || true

echo "Smoke launch of the real debug APK:"
adb logcat -c
adb shell am start -W -n com.koki/.MainActivity || true
sleep 6
PID="$(adb shell pidof com.koki | tr -d '\r' || true)"
if [ -z "$PID" ]; then
  echo "Koki process is not alive after launch; crash log:" >&2
  adb logcat -d | grep -A 60 "FATAL EXCEPTION" >&2 || true
  exit 1
fi
echo "Koki PID: $PID"
adb shell dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity" || true
adb shell am force-stop com.koki || true
sleep 1

adb logcat -c
set +e
./gradlew :app:connectedDebugAndroidTest --no-daemon
RC=$?
set -e
exit "$RC"

#!/usr/bin/env bash
# Installs and smoke-checks the signed release APK on a booted emulator.
set -euo pipefail

mkdir -p artifacts
collect() {
  local rc=$?
  adb logcat -d > artifacts/release-logcat-exit.txt 2>/dev/null || true
  adb shell dumpsys window windows > artifacts/release-windows-exit.txt 2>/dev/null || true
  exit "$rc"
}
trap collect EXIT

adb wait-for-device
until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; do sleep 2; done
adb shell input keyevent 82 || true
adb shell wm dismiss-keyguard || true

APK="$(ls dist/Koki-*-Android.apk | head -1)"
echo "Installing $APK"
adb install -r "$APK"
adb shell cmd overlay enable com.android.internal.display.cutout.emulation.tall || true
adb shell appops set com.koki SYSTEM_ALERT_WINDOW allow || true
adb shell appops set com.koki SCHEDULE_EXACT_ALARM allow || true
adb shell pm grant com.koki android.permission.POST_NOTIFICATIONS || true
adb shell dumpsys package com.koki | grep -E "versionName|versionCode" | head -3 || true

adb logcat -c
adb shell am start -W -n com.koki/.MainActivity || true
sleep 6
PID="$(adb shell pidof com.koki | tr -d '\r' || true)"
if [ -z "$PID" ]; then
  echo "Release app is not alive after launch; crash log:" >&2
  adb logcat -d | grep -A 60 "FATAL EXCEPTION" >&2 || true
  exit 1
fi
echo "Koki PID: $PID"

dump_ui() {
  adb shell uiautomator dump /sdcard/window.xml >/dev/null
  adb pull /sdcard/window.xml "$1" >/dev/null
}

tap_text() {
  local target="$1"
  dump_ui artifacts/tap-target.xml
  python3 - "$target" <<'PY' > /tmp/tap.txt
import re, sys, xml.etree.ElementTree as ET
target = sys.argv[1]
root = ET.parse("artifacts/tap-target.xml").getroot()
for node in root.iter("node"):
    if node.attrib.get("text", "") == target or node.attrib.get("content-desc", "") == target:
        m = re.findall(r"\d+", node.attrib.get("bounds", ""))
        if len(m) == 4:
            x = (int(m[0]) + int(m[2])) // 2
            y = (int(m[1]) + int(m[3])) // 2
            print(f"{x} {y}")
            break
PY
  local coords
  coords="$(cat /tmp/tap.txt)"
  if [ -z "$coords" ]; then
    echo "Could not find UI element '$target'" >&2
    return 1
  fi
  adb shell input tap $coords
}

# Onboarding: skip, then verify the home screen rendered.
dump_ui artifacts/onboarding.xml
if grep -q 'text="Skip"' artifacts/onboarding.xml || grep -q 'text="Get started"' artifacts/onboarding.xml; then
  tap_text "Skip"
  sleep 5
else
  echo "Onboarding skip button not found in UI dump" >&2
  exit 1
fi
dump_ui artifacts/home.xml
grep -q "KOKI" artifacts/home.xml
grep -qE "Good morning|Good afternoon|Good evening|Hello, night owl" artifacts/home.xml

STILL="$(adb shell pidof com.koki | tr -d '\r' || true)"
if [ -z "$STILL" ]; then
  echo "Release app died after onboarding" >&2
  exit 1
fi
adb logcat -d > artifacts/release-logcat.txt || true
if grep -q "FATAL EXCEPTION" artifacts/release-logcat.txt; then
  echo "Crash detected in release APK" >&2
  grep -A 30 "FATAL EXCEPTION" artifacts/release-logcat.txt >&2
  exit 1
fi
adb shell dumpsys window windows > artifacts/release-windows.txt || true
echo "Release APK installed, launched and reached the home screen."

#!/usr/bin/env bash
# Synthetic scheduler fixture on a disposable CI emulator. Never use on a user device.
set -euo pipefail
test "${GITHUB_ACTIONS:-}" = true
case "$(adb get-serialno)" in emulator-*) ;; *) exit 1 ;; esac
pkg=ro.spotpatru.validation
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am force-stop "$pkg"
adb shell run-as "$pkg" mkdir -p shared_prefs
adb shell 'run-as ro.spotpatru.validation sh -c "cat > shared_prefs/quotes.xml"' <<'XML'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="bg47" value="true" />
    <int name="interval47" value="30" />
    <boolean name="auto44" value="false" />
    <int name="provider" value="0" />
    <boolean name="lock40" value="false" />
</map>
XML
cleanup(){
  adb shell dumpsys deviceidle unforce >/dev/null 2>&1 || true
  adb shell dumpsys battery reset >/dev/null 2>&1 || true
  adb shell input keyevent 224 >/dev/null 2>&1 || true
  adb shell input keyevent 82 >/dev/null 2>&1 || true
}
trap cleanup EXIT
check_job(){
  # get-job-state is stable shell output across API 36/37; no execution is forced.
  for n in $(seq 1 25); do
    state="$(adb shell cmd jobscheduler get-job-state "$pkg" 4701 2>/dev/null | tr -d '\r' || true)"
    if grep -Eq "(^|[[:space:]])(waiting|ready|pending|active|user-stopped|backing-up|no-component)([[:space:]]|$)" <<< "$state"; then echo "Scheduler state: $state"; return 0; fi
    sleep 1
  done
  echo '::error::Persisted job 4701 not found'
  adb shell dumpsys jobscheduler | grep -F "$pkg" || true
  return 1
}
adb shell am start -W -n "$pkg/ro.spotpatru.Spot"
check_job
adb shell input keyevent 3
adb shell dumpsys battery unplug
adb shell input keyevent 223
# Some x86_64 AVD images disable deep idle by default. Enable it explicitly on the disposable device.
adb shell dumpsys deviceidle enable deep
adb shell dumpsys deviceidle force-idle deep
adb shell dumpsys deviceidle get deep | grep -E 'IDLE|IDLE_MAINTENANCE'
check_job
echo "DOZE PASS: periodic background job remains scheduled; Android controls execution time."
cleanup
adb reboot
adb wait-for-device
for n in $(seq 1 100); do
  if [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; then break; fi
  sleep 3
done
test "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1
adb shell input keyevent 82
# Confirm scheduler restored the persisted job before opening the app.
check_job
echo "REBOOT PASS: Android restored the periodically scheduled background job without launching the activity."

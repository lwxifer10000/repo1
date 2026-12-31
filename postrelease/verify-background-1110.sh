#!/usr/bin/env bash
# Post-release checks of the genuine APK, only on isolated GitHub Actions emulators.
set -euo pipefail
test "${GITHUB_ACTIONS:-}" = true
case "$(adb get-serialno)" in emulator-*) ;; *) echo 'Refusing a physical device'; exit 1;; esac
apk="$1"
work="$(mktemp -d "$RUNNER_TEMP/metal-postrelease.XXXXXX")"
pin=572914 # Public, disposable test fixture, never a real credential.
cleanup() {
  local result=$?
  if [ "$result" != 0 ]; then
    echo "POSTRELEASE TEST FAILURE: exit $result"
    if [ -f "$work/ui.xml" ]; then
      python3 - "$work/ui.xml" <<'PY_UI'
import sys,xml.etree.ElementTree as ET
for n in ET.parse(sys.argv[1]).iter("node"):
    if n.get("text") or n.get("content-desc") or n.get("resource-id"):
        print(n.get("package"),n.get("class"),n.get("resource-id"),n.get("text"),n.get("content-desc"),"checked="+str(n.get("checked")))
PY_UI
    fi
    adb shell dumpsys window | grep -Ei 'mCurrentFocus|mFocusedApp' || true
    adb shell dumpsys activity activities | grep -Ei 'mResumedActivity|topResumedActivity' || true
  fi
  adb uninstall ro.spotpatru >/dev/null 2>&1 || true
  adb shell locksettings clear --old "$pin" >/dev/null 2>&1 || true
  rm -rf "$work"
}
trap cleanup EXIT
tools="$ANDROID_HOME/build-tools/37.0.0"
echo "48865045a0c9c1ac2e2036e878705ce25f653ce14b2cdfeda087db512c138d3a  $apk" | sha256sum -c -
test "$("$tools/apksigner" verify --print-certs "$apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)" = 708bbc01407206bfe5d936fb77f836a825fe1d550aedc599b4cb892409d26a0f
adb uninstall ro.spotpatru >/dev/null 2>&1 || true
adb shell wm size 1080x1920
adb shell wm density 360
adb shell svc power stayon true
adb shell cmd statusbar collapse || true
adb install "$apk"
adb shell dumpsys package ro.spotpatru | grep 'versionCode=109'
adb shell cmd statusbar collapse || true
adb shell am start -W -n ro.spotpatru/.Spot
dump_ui() {
  timeout 12 adb shell uiautomator dump /sdcard/metal-postrelease.xml >/dev/null &&
  adb exec-out cat /sdcard/metal-postrelease.xml > "$work/ui.xml" &&
  grep -q '^<?xml' "$work/ui.xml"
}
find_node() {
  dump_ui && python3 - "$work/ui.xml" "$1" "${2:-any}" "${3:-any}" <<'PY'
import re,sys,xml.etree.ElementTree as ET
file, pattern, position, state = sys.argv[1:]
for node in ET.parse(file).iter('node'):
    label=' '.join((node.get('text',''),node.get('content-desc',''))).strip()
    if not re.search(pattern,label,re.I): continue
    if state!='any' and node.get('checked')!=state: continue
    b=list(map(int,re.findall(r'\d+',node.get('bounds',''))))
    if len(b)!=4 or b[2]<=b[0] or b[3]<=b[1]: continue
    x,y=(b[0]+b[2])//2,(b[1]+b[3])//2
    if position=='nav' and y<1500: continue
    print(x,y)
    break
else: sys.exit(1)
PY
}
wait_node() {
  for n in $(seq 1 6); do
    if coords="$(find_node "$1" "${2:-any}" "${3:-any}")"; then printf '%s\n' "$coords"; return 0; fi
    sleep 1
  done
  echo "Missing expected UI element: $1" >&2
  return 1
}
tap() { local coords; coords="$(wait_node "$1" "${2:-any}" "${3:-any}")"; adb shell input tap $coords; }
scroll_find() {
  local coords
  for n in $(seq 1 10); do
    if coords="$(find_node "$1" any "${2:-any}")"; then printf '%s\n' "$coords"; return 0; fi
    adb shell input swipe 530 1410 530 500 350
    sleep 1
  done
  echo "Missing scrollable element: $1" >&2; return 1
}
scroll_tap() { local coords; coords="$(scroll_find "$1" "${2:-any}")"; adb shell input tap $coords; }
wait_node '^RON$' >/dev/null
tap '^Setări$' nav
scroll_tap '^English'
wait_node '^Quotes$' nav >/dev/null
# Exercise the published APK's background scheduler through its actual Settings UI.
tap '^Settings$' nav
scroll_tap '^60 min'
tap '^30 min'
scroll_tap '^Background refresh and alerts$' false
wait_node '^Background refresh and alerts$' any true >/dev/null
adb shell cmd jobscheduler get-job-state -u 0 ro.spotpatru 4701 > "$work/job-state.txt"
cat "$work/job-state.txt"
if grep -Eqi 'unknown|not found|no such' "$work/job-state.txt"; then
  echo 'Background job was not registered' >&2
  exit 1
fi
adb shell dumpsys jobscheduler > "$work/jobs.txt"
python3 - "$work/jobs.txt" <<'PY_JOB'
import re,sys
s=open(sys.argv[1]).read()
# Find the registered app job and check the interval shown by the Android scheduler.
for m in re.finditer(r'(?im)^.*(?:JOB #|JobStatus).*ro\.spotpatru.*(?:4701|Refresh47).*$', s):
    block=s[m.start():m.start()+6500]
    if re.search(r'(?i)interval\s*[=:]\s*(?:\+?30m(?:0s)?(?:0ms)?|1800000(?:ms)?)',block):
        print('BACKGROUND SCHEDULE PASS: actual Android job uses the selected 30-minute interval.')
        break
else:
    # Some builds print the interval in a separately formatted dump.
    for ln in s.splitlines():
        if 'ro.spotpatru' in ln or 'Refresh47' in ln: print(ln)
    raise SystemExit('Registered 30-minute job not found in scheduler dump')
PY_JOB
adb shell input keyevent 3
sleep 1
adb shell cmd jobscheduler get-job-state -u 0 ro.spotpatru 4701 > "$work/job-bg.txt"
if grep -Eqi 'unknown|not found|no such' "$work/job-bg.txt"; then
  echo 'Background job disappeared on HOME' >&2
  exit 1
fi
adb shell cmd jobscheduler run -f -u 0 ro.spotpatru 4701
# JobScheduler force-run is a lifecycle test, not a measurement of real battery usage.
sleep 8
adb shell dumpsys jobscheduler > "$work/jobs-after.txt"
grep -Ei 'START|STOP|Refresh47' "$work/jobs-after.txt" | grep -E 'ro\.spotpatru|Refresh47' | tail -15 || true
echo 'BACKGROUND RUN PASS: Android JobScheduler accepted the registered job while app was in background.'
adb shell am start -W -n ro.spotpatru/.Spot
wait_node '^Quotes$' nav >/dev/null
tap '^Settings$' nav
scroll_tap '^Background refresh and alerts$' true
wait_node '^Background refresh and alerts$' any false >/dev/null
adb shell cmd jobscheduler get-job-state -u 0 ro.spotpatru 4701 > "$work/job-disabled.txt" 2>&1 || true
cat "$work/job-disabled.txt"
grep -Eqi 'unknown|not found|no such' "$work/job-disabled.txt"
adb shell am force-stop ro.spotpatru
adb shell am start -W -n ro.spotpatru/.Spot
wait_node '^Quotes$' nav >/dev/null
echo 'BACKGROUND OFF PASS: disabling background refresh removes the scheduled job.'


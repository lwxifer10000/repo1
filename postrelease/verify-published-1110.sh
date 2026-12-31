#!/usr/bin/env bash
# Post-release checks of the genuine APK, only on isolated GitHub Actions emulators.
set -euo pipefail
test "${GITHUB_ACTIONS:-}" = true
case "$(adb get-serialno)" in emulator-*) ;; *) echo 'Refusing a physical device'; exit 1;; esac
apk="$1"
work="$(mktemp -d "$RUNNER_TEMP/metal-postrelease.XXXXXX")"
pin=572914 # Public, disposable test fixture, never a real credential.
trap 'adb uninstall ro.spotpatru >/dev/null 2>&1 || true; adb shell locksettings clear --old "$pin" >/dev/null 2>&1 || true; rm -rf "$work"' EXIT
tools="$ANDROID_HOME/build-tools/37.0.0"
echo "48865045a0c9c1ac2e2036e878705ce25f653ce14b2cdfeda087db512c138d3a  $apk" | sha256sum -c -
test "$("$tools/apksigner" verify --print-certs "$apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)" = 708bbc01407206bfe5d936fb77f836a825fe1d550aedc599b4cb892409d26a0f
adb uninstall ro.spotpatru >/dev/null 2>&1 || true
adb shell wm size 1080x1920
adb shell wm density 360
adb shell locksettings set-pin "$pin"
adb install "$apk"
adb shell dumpsys package ro.spotpatru | grep -q 'versionCode=109'
adb shell input keyevent 82
adb shell am start -W -n ro.spotpatru/.Spot
dump_ui() {
  timeout 20 adb shell uiautomator dump /sdcard/metal-postrelease.xml >/dev/null &&
  adb exec-out cat /sdcard/metal-postrelease.xml > "$work/ui.xml"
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
# Basic UI and all four tabs.
wait_node '^RON$' >/dev/null
tap '^Portofoliu$' nav
wait_node '^Portofoliul meu$' >/dev/null
tap '^Alerte$' nav
wait_node '^Alerte de preț$' >/dev/null
tap '^Setări$' nav
wait_node '^Surse de cotații$' >/dev/null
# Change locale in the real UI. The Activity is recreated.
scroll_tap '^English'
wait_node '^Quotes$' nav >/dev/null
tap '^Settings$' nav
wait_node '^Quote sources$' >/dev/null
scroll_tap 'About'
wait_node '^Metal Prices 11\.10 Beta · GPL-3\.0$' >/dev/null
adb shell input keyevent 4
adb shell am force-stop ro.spotpatru
adb shell am start -W -n ro.spotpatru/.Spot
wait_node '^Quotes$' nav >/dev/null
echo 'UI PASS: all tabs, language change, correct About version, language persisted after force-stop.'
# System PIN test. Set lock option only via real UI. The test PIN belongs only to this AVD.
tap '^Settings$' nav
scroll_tap '^Biometric or PIN authentication$' false
# Some Android images show a "Use PIN" button before the credential screen.
if coords="$(find_node '^(Use PIN|Use device credential|Use screen lock|PIN)$')"; then adb shell input tap $coords; fi
# Credential keypad can accept shell text or physical key events; ensure only system prompt is active.
for n in $(seq 1 5); do
  dump_ui || true
  if grep -Eqi 'PIN|Confirm your identity|Metal Prices' "$work/ui.xml"; then break; fi
  sleep 1
done
# Ensure the OS credential UI is foreground, rather than entering the fixture into the app.
adb shell dumpsys window windows > "$work/windows.txt"
grep -Ei 'mCurrentFocus|mFocusedApp' "$work/windows.txt" | grep -Ei 'systemui|settings|credential|biometric'
adb shell input text "$pin"
adb shell input keyevent 66
wait_node '^Biometric or PIN authentication$' any true >/dev/null
echo 'PIN PASS: system credential accepted and app lock enabled.'
adb shell am force-stop ro.spotpatru
adb shell am start -W -n ro.spotpatru/.Spot
# Cancel the credential dialog; app must not remain open.
sleep 3
adb shell input keyevent 4
for n in $(seq 1 8); do
  if ! adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' | grep -q 'ro.spotpatru'; then break; fi
  sleep 1
done
! adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' | grep -q 'ro.spotpatru'
echo 'PIN CANCEL PASS: access denied after credential cancellation.'
adb shell am start -W -n ro.spotpatru/.Spot
sleep 2
if coords="$(find_node '^(Use PIN|Use device credential|Use screen lock|PIN)$')"; then adb shell input tap $coords; fi
adb shell dumpsys window windows > "$work/windows.txt"
grep -Ei 'mCurrentFocus|mFocusedApp' "$work/windows.txt" | grep -Ei 'systemui|settings|credential|biometric'
adb shell input text "$pin"
adb shell input keyevent 66
wait_node '^Quotes$' nav >/dev/null
wait_node '^RON$' >/dev/null
echo 'PIN REOPEN PASS: protected app reopened with system PIN.'

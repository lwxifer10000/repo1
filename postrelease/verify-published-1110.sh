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
# System PIN test. Configure the disposable credential only after all unprotected UI tests.
adb shell locksettings set-pin "$pin"
adb shell locksettings verify --old "$pin"
adb shell cmd statusbar collapse || true
# The app remains active after configuring a lock credential; ensure it has focus.
adb shell am start -W -n ro.spotpatru/.Spot
wait_node '^Quotes$' nav >/dev/null
tap '^Settings$' nav
scroll_tap '^Biometric or PIN authentication$' false
# Detect Android system credential rather than typing into a user-facing app field.
wait_credential() {
  for n in $(seq 1 6); do
    adb shell dumpsys window > "$work/windows.txt"
    if grep -Ei 'mCurrentFocus' "$work/windows.txt" | grep -Ei 'systemui.*(biometric|pin|cred|auth|keyguard)|settings.*(Confirm|Credential|Password|Lock)|BiometricPrompt|AuthCredential|ConfirmDeviceCredential'; then
      echo 'Android system credential window detected.'
      return 0
    fi
    if dump_ui; then
      if python3 - "$work/ui.xml" <<'PY_CRED'
import re,sys,xml.etree.ElementTree as ET
nodes=list(ET.parse(sys.argv[1]).iter("node"))
system=[n for n in nodes if n.get("package","").startswith(("com.android.systemui","com.android.settings"))]
labels=" ".join(" ".join(n.get(k,"") or "" for k in ("text","resource-id","content-desc")) for n in system)
sys.exit(0 if system and re.search(r"PIN|credential|biometric|Confirm your identity|password_entry|keyguard|lockscreen", labels,re.I) else 1)
PY_CRED
      then
        echo 'Android system credential surface detected using accessibility.'
        return 0
      fi
    fi
    sleep 1
  done
  echo 'System credential UI not identified; refusing to enter even the fixture PIN.' >&2
  return 1
}
enter_pin() {
  wait_credential
  if coords="$(find_node '^(Use PIN|Use device credential|Use screen lock)$')"; then
    adb shell input tap $coords
    wait_credential
  fi
  adb shell input text "$pin"
  adb shell input keyevent 66
}
echo 'Testing real system PIN confirmation for enabling lock.'
enter_pin
wait_node '^Biometric or PIN authentication$' any true >/dev/null
echo 'PIN PASS: system credential accepted and app lock enabled.'
adb shell am force-stop ro.spotpatru
adb shell am start -W -n ro.spotpatru/.Spot
wait_credential
# Cancel the credential dialog; app must not remain open.
adb shell input keyevent 4
for n in $(seq 1 8); do
  adb shell dumpsys activity activities > "$work/activities.txt"
  if ! grep -E 'mResumedActivity|topResumedActivity' "$work/activities.txt" | grep -q 'ro.spotpatru'; then break; fi
  sleep 1
done
if grep -E 'mResumedActivity|topResumedActivity' "$work/activities.txt" | grep -q 'ro.spotpatru'; then
  echo 'Locked app remained resumed after cancellation' >&2
  exit 1
fi
echo 'PIN CANCEL PASS: access denied after credential cancellation.'
adb shell am start -W -n ro.spotpatru/.Spot
enter_pin
wait_node '^Quotes$' nav >/dev/null
wait_node '^RON$' >/dev/null
echo 'PIN REOPEN PASS: protected app reopened with system PIN.'

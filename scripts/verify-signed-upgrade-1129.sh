#!/usr/bin/env bash
# Real release-to-release upgrade; never touch a non-CI device.
set -euo pipefail
test "${GITHUB_ACTIONS:-}" = true
case "$(adb get-serialno)" in emulator-*) ;; *) echo "Refusing to modify a non-emulator device"; exit 1;; esac
old="$1"; new="$2"
tools="$ANDROID_HOME/build-tools/37.0.0"
apk_cert() {
  "$tools/apksigner" verify --print-certs "$1" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u
}
expected=708bbc01407206bfe5d936fb77f836a825fe1d550aedc599b4cb892409d26a0f
test "$(apk_cert "$old")" = "$expected"
test "$(apk_cert "$new")" = "$expected"
adb uninstall ro.spotpatru >/dev/null 2>&1 || true
adb shell wm size 1080x1920
adb shell wm density 360
adb install "$old"
before="$(adb shell dumpsys package ro.spotpatru | tr -d '\r')"
grep -q 'versionCode=127' <<< "$before"
grep -q 'versionName=11.28' <<< "$before"
first_install="$(grep 'firstInstallTime=' <<< "$before" | head -1 | xargs)"
test -n "$first_install"
# Set a real persistent preference through the actual release UI, not run-as.
work="$(mktemp -d "$RUNNER_TEMP/metal-signed-upgrade.XXXXXX")"
trap 'rm -rf "$work"; adb uninstall ro.spotpatru >/dev/null 2>&1 || true' EXIT
find_text() {
  timeout 20 adb shell uiautomator dump /sdcard/metal-signed-upgrade.xml >/dev/null &&
  adb exec-out cat /sdcard/metal-signed-upgrade.xml > "$work/ui.xml" &&
  python3 - "$work/ui.xml" "$1" <<'PY'
import re,sys,xml.etree.ElementTree as ET
for n in ET.parse(sys.argv[1]).iter("node"):
    label=(n.get("text") or "").strip().replace("▾","").strip()
    if label==sys.argv[2]:
        b=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
        if len(b)==4 and b[2]>b[0] and b[3]>b[1]:
            print((b[0]+b[2])//2,(b[1]+b[3])//2)
            break
else: sys.exit(1)
PY
}
wait_text() {
  for n in $(seq 1 8); do
    if coords="$(find_text "$1")"; then printf '%s\n' "$coords"; return 0; fi
    sleep 2
  done
  echo "Missing expected UI label: $1" >&2
  return 1
}
adb shell am start -W -n ro.spotpatru/.Spot
# The quote header currency selector is RON by default.
coords="$(wait_text RON)"; adb shell input tap $coords
coords="$(wait_text EUR)"; adb shell input tap $coords
wait_text EUR >/dev/null
adb shell am force-stop ro.spotpatru
adb shell am start -W -n ro.spotpatru/.Spot
wait_text EUR >/dev/null
adb shell am force-stop ro.spotpatru
adb install -r "$new"
after="$(adb shell dumpsys package ro.spotpatru | tr -d '\r')"
grep -q 'versionCode=128' <<< "$after"
grep -q 'versionName=11.29' <<< "$after"
test "$(grep 'firstInstallTime=' <<< "$after" | head -1 | xargs)" = "$first_install"
adb shell am start -W -n ro.spotpatru/.Spot
wait_text EUR >/dev/null
echo "SIGNED UPGRADE PASS: published 11.28 Stable updated in place to 11.29 Stable, identical permanent certificate, preserved currency setting and first-install timestamp."

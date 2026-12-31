#!/usr/bin/env bash
# Test ONLY on the disposable CI emulator. Never use these APKs or the transient key for distribution.
set -euo pipefail
test "${GITHUB_ACTIONS:-}" = true
case "$(adb get-serialno)" in emulator-*) ;; *) echo "Refusing to modify a non-emulator device"; exit 1;; esac
work="$(mktemp -d "$RUNNER_TEMP/metal-upgrade.XXXXXX")"
chmod 700 "$work"
trap 'adb uninstall ro.spotpatru >/dev/null 2>&1 || true; rm -rf "$work"' EXIT
tools="$(find "$ANDROID_HOME/build-tools" -type f -name apksigner | sort -V | tail -1 | xargs dirname)"
signer="$tools/apksigner"
test -x "$signer"
gh release download v11.8-beta --repo "$GITHUB_REPOSITORY" --pattern Metal-Prices-11.8.apk --pattern SHA256SUMS.txt --dir "$work"
(cd "$work" && sha256sum -c SHA256SUMS.txt)
"$signer" verify "$work/Metal-Prices-11.8.apk"
# Both test APKs share a transient, disposable certificate. It is not the previous release certificate.
export FIXTURE_PASSWORD="$(openssl rand -hex 24)"
keytool -genkeypair -keystore "$work/fixture.p12" -storetype PKCS12 -storepass:env FIXTURE_PASSWORD -keypass:env FIXTURE_PASSWORD -alias fixture -keyalg RSA -keysize 2048 -validity 10 -dname "CN=Disposable Emulator Upgrade Fixture" >/dev/null 2>&1
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/old-fixture.apk" "$work/Metal-Prices-11.8.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/new-fixture.apk" app/build/outputs/apk/release/app-release-unsigned.apk
"$signer" verify "$work/old-fixture.apk"
"$signer" verify "$work/new-fixture.apk"
unset FIXTURE_PASSWORD
# Fresh emulator only; no human data.
adb uninstall ro.spotpatru >/dev/null 2>&1 || true
adb install "$work/old-fixture.apk"
adb shell dumpsys package ro.spotpatru | grep 'versionCode=107'
adb shell am force-stop ro.spotpatru
adb shell run-as ro.spotpatru mkdir -p shared_prefs
python3 - "$work/quotes.xml" <<'PY'
import json,sys,xml.etree.ElementTree as ET
root=ET.Element("map")
holding={"m":0,"g":10,"p":999,"cost":1250,"name":"Metal-upgrade-fixture-119","date":"2026-01-02","serial":"Fixture-119"}
alert={"m":0,"v":100,"unit47":"RON","native50":True,"above":True,"on":False}
for name,payload in {"hold33":[holding],"alerts33":[alert],"sales38":[],"history37":[],"alerts38":[]}.items():
    ET.SubElement(root,"string",name=name).text=json.dumps(payload,separators=(",",":"))
for name,value in {"bg47":"false","auto44":"false","lock40":"false","hide45":"false"}.items():
    ET.SubElement(root,"boolean",name=name,value=value)
ET.SubElement(root,"int",name="provider",value="0")
ET.SubElement(root,"string",name="currency").text="RON"
ET.ElementTree(root).write(sys.argv[1],encoding="utf-8",xml_declaration=True)
PY
adb shell 'run-as ro.spotpatru sh -c "cat > shared_prefs/quotes.xml"' < "$work/quotes.xml"
adb shell run-as ro.spotpatru cat shared_prefs/quotes.xml | grep -q 'Metal-upgrade-fixture-119'
python3 scripts/export-legacy-11.8.py --output "$work/legacy-recovery.json"
python3 - "$work/legacy-recovery.json" <<'PY_CHECK'
import json,sys
b=json.load(open(sys.argv[1]))
assert b["schema"]==2 and b["hold33"][0]["name"]=="Metal-upgrade-fixture-119"
assert b["alerts33"][0]["v"]==100 and "sales38" in b and "history37" in b
print("LEGACY EXPORT PASS: actual 11.8 package data exported without modifying device")
PY_CHECK
adb install -r "$work/new-fixture.apk"
expected_code="$(sed -nE "s/.*versionCode ([0-9]+); versionName.*/\\1/p" app/build.gradle)"
expected_name="$(sed -nE "s/.*versionName '([^']+)'.*/\\1/p" app/build.gradle)"
[[ "$expected_code" =~ ^[0-9]+$ && "$expected_name" =~ ^[0-9]+\.[0-9]+([.-][A-Za-z0-9]+)*$ ]]
"$tools/aapt" dump badging "$work/new-fixture.apk" | grep -F "package: name='ro.spotpatru' versionCode='$expected_code' versionName='$expected_name'"
adb shell dumpsys package ro.spotpatru | grep -F "versionCode=$expected_code"
# A standard phone viewport; default AVD images can be 320x640 with different density.
adb shell wm size 1080x1920
adb shell wm density 360
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
dump_ui() {
  timeout 20 adb shell uiautomator dump /sdcard/metal-fixture-ui.xml &&
    adb exec-out cat /sdcard/metal-fixture-ui.xml > "$work/ui.xml"
}
tap_portfolio() {
  python3 - "$work/ui.xml" <<'PY'
import re,sys,xml.etree.ElementTree as ET
for n in ET.parse(sys.argv[1]).iter("node"):
    if n.get("text") in ("Portofoliu","Portfolio"):
        b=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
        if len(b)==4: print((b[0]+b[2])//2,(b[1]+b[3])//2);break
else: sys.exit(1)
PY
}
found_tab=0
for n in $(seq 1 4); do
  if dump_ui && coords="$(tap_portfolio)"; then
    # shellcheck disable=SC2086
    adb shell input tap $coords
    found_tab=1
    break
  fi
  sleep 2
done
if [ "$found_tab" != 1 ]; then
  echo "::error::Portfolio tab not found in upgrade UI"
  [ ! -f "$work/ui.xml" ] || cat "$work/ui.xml"
  adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' || true
  adb logcat -d -t 200 -s AndroidRuntime MetalPrices || true
  exit 1
fi
echo "Opened migrated portfolio"
sleep 2
found_fixture=0
for n in $(seq 1 8); do
  if dump_ui && grep -q 'Metal-upgrade-fixture-119' "$work/ui.xml"; then found_fixture=1; break; fi
  adb shell input swipe 540 1450 540 500 350
  sleep 1
done
if [ "$found_fixture" != 1 ]; then
  echo "::error::Preserved holding not found in migrated portfolio UI"
  [ ! -f "$work/ui.xml" ] || cat "$work/ui.xml"
  adb logcat -d -t 200 -s AndroidRuntime MetalPrices || true
  exit 1
fi
echo "UPGRADE PASS: Android installed $expected_name over v11.8 using a common disposable test certificate, and displayed the preserved portfolio fixture."
# Test exact release (not debuggable) without relying on or changing its production signature.

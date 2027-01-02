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
# Previous published Stable (real APK, re-signed only for the isolated migration fixture).
previous="${METAL_PREVIOUS_STABLE:-v11.15}"
[[ "$previous" =~ ^v[0-9]+\.[0-9]+$ ]]
version_prev="${previous#v}"
asset="Metal-Prices-$version_prev.apk"
gh api "repos/$GITHUB_REPOSITORY/releases/tags/$previous" > "$work/previous.json"
expected_sha="$(python3 - "$work/previous.json" "$asset" <<'PY_HASH'
import json,sys,re
r=json.load(open(sys.argv[1])); assert not r["draft"] and not r["prerelease"]
a=next(x for x in r["assets"] if x["name"]==sys.argv[2])
assert re.fullmatch(r"sha256:[a-f0-9]{64}",a.get("digest",""))
print(a["digest"].split(":")[1])
PY_HASH
)"
gh release download "$previous" --repo "$GITHUB_REPOSITORY" --pattern "$asset" --dir "$work"
echo "$expected_sha  $work/$asset" | sha256sum -c -
certificate="$("$signer" verify --print-certs "$work/$asset" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)"
test "$certificate" = 708bbc01407206bfe5d936fb77f836a825fe1d550aedc599b4cb892409d26a0f
echo "Previous Stable certificate verified: $certificate"

# Exact 11.16 candidate from its successful validation, not a public release.
candidate_run=53077493046
gh api "repos/$GITHUB_REPOSITORY/actions/runs/$candidate_run" > "$work/candidate-run.json"
python3 - "$work/candidate-run.json" <<'PY_RUN'
import json,sys
r=json.load(open(sys.argv[1]))
assert r["head_sha"]=="9fe921c4062167bd68a8f6ff82a6882bdcd1b100" and r["conclusion"]=="success"
PY_RUN
gh run download "$candidate_run" --repo "$GITHUB_REPOSITORY" --name metal-prices-builds-not-for-distribution --dir "$work/candidate-1116"
candidate="$(find "$work/candidate-1116" -name app-release-unsigned.apk -print -quit)"
manifest="$(find "$work/candidate-1116" -name SHA256SUMS.txt -print -quit)"
test -f "$candidate" && test -f "$manifest"
candidate_sha="$(awk '$2 ~ /\/release\/app-release-unsigned.apk$/ {print $1}' "$manifest")"
[[ "$candidate_sha" =~ ^[a-f0-9]{64}$ ]]
echo "$candidate_sha  $candidate" | sha256sum -c -
"$tools/aapt" dump badging "$candidate" | grep -F "package: name='ro.spotpatru' versionCode='115' versionName='11.16'"

# Next public Stable, pinned to the exact published digest and original certificate.
gh release download v11.17 --repo "$GITHUB_REPOSITORY" --pattern Metal-Prices-11.17.apk --dir "$work"
echo "6654249f44519589188ae84a4fe821153499c947a3b5793a39c70d620abe6353  $work/Metal-Prices-11.17.apk" | sha256sum -c -
cert1117="$("$signer" verify --print-certs "$work/Metal-Prices-11.17.apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)"
test "$cert1117" = "$certificate"
"$tools/aapt" dump badging "$work/Metal-Prices-11.17.apk" | grep -F "package: name='ro.spotpatru' versionCode='116' versionName='11.17'"


# Actual 11.18 Stable with an independently verified production certificate.
gh release download v11.18 --repo "$GITHUB_REPOSITORY" --pattern Metal-Prices-11.18.apk --dir "$work"
echo "e660bf1933691fb161abf29b55ca359e4c9c138e96d70f88fc9aff7da68ada17  $work/Metal-Prices-11.18.apk" | sha256sum -c -
cert1118="$("$signer" verify --print-certs "$work/Metal-Prices-11.18.apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)"
test "$cert1118" = "$certificate"
"$tools/aapt" dump badging "$work/Metal-Prices-11.18.apk" | grep -F "package: name='ro.spotpatru' versionCode='117' versionName='11.18'"


# Actual 11.19 Stable, verified before isolated fixture migration.
gh release download v11.19 --repo "$GITHUB_REPOSITORY" --pattern Metal-Prices-11.19.apk --dir "$work"
echo "91eccafcbcdf1fe37263ebdeadf7e479927f90588874b7d69fdff46711775d9d  $work/Metal-Prices-11.19.apk" | sha256sum -c -
cert1119="$("$signer" verify --print-certs "$work/Metal-Prices-11.19.apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)"
test "$cert1119" = "$certificate"
"$tools/aapt" dump badging "$work/Metal-Prices-11.19.apk" | grep -F "package: name='ro.spotpatru' versionCode='118' versionName='11.19'"

# Actual 11.20 Stable, verified before isolated fixture migration.
gh release download v11.20 --repo "$GITHUB_REPOSITORY" --pattern Metal-Prices-11.20.apk --dir "$work"
echo "ce60723c4aae28891e01b62d4eeff39d75b5135c6d63ff75aa1b552d87438bca  $work/Metal-Prices-11.20.apk" | sha256sum -c -
cert1120="$("$signer" verify --print-certs "$work/Metal-Prices-11.20.apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)"
test "$cert1120" = "$certificate"
"$tools/aapt" dump badging "$work/Metal-Prices-11.20.apk" | grep -F "package: name='ro.spotpatru' versionCode='119' versionName='11.20'"

# Actual 11.23 Stable, verified before isolated fixture migration.
gh release download v11.23 --repo "$GITHUB_REPOSITORY" --pattern Metal-Prices-11.23.apk --dir "$work"
echo "7e761a89ae668bc23f21e886efc4cb6b2210dc117a4db7aab066a48b5e17319b  $work/Metal-Prices-11.23.apk" | sha256sum -c -
cert1123="$("$signer" verify --print-certs "$work/Metal-Prices-11.23.apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)"
test "$cert1123" = "$certificate"
"$tools/aapt" dump badging "$work/Metal-Prices-11.23.apk" | grep -F "package: name='ro.spotpatru' versionCode='122' versionName='11.23'"

# Actual 11.24 Stable, same permanent identity.
gh release download v11.24 --repo "$GITHUB_REPOSITORY" --pattern Metal-Prices-11.24.apk --dir "$work"
echo "59702dde62a4236fe246d40dcb2ada677e2b541d2086e6be397d7c6f39baa5f2  $work/Metal-Prices-11.24.apk" | sha256sum -c -
cert1124="$("$signer" verify --print-certs "$work/Metal-Prices-11.24.apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)"
test "$cert1124" = "$certificate"
"$tools/aapt" dump badging "$work/Metal-Prices-11.24.apk" | grep -F "package: name='ro.spotpatru' versionCode='123' versionName='11.24'"

# Actual 11.26 Stable, same permanent identity.
gh release download v11.26 --repo "$GITHUB_REPOSITORY" --pattern Metal-Prices-11.26.apk --dir "$work"
echo "7332d780ac707c0009835dde1dd9fef1a2b3ad7dbde358329e9387389472e076  $work/Metal-Prices-11.26.apk" | sha256sum -c -
cert1126="$("$signer" verify --print-certs "$work/Metal-Prices-11.26.apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)"
test "$cert1126" = "$certificate"
"$tools/aapt" dump badging "$work/Metal-Prices-11.26.apk" | grep -F "package: name='ro.spotpatru' versionCode='125' versionName='11.26'"

# Actual 11.27 Stable, same permanent identity.
gh release download v11.27 --repo "$GITHUB_REPOSITORY" --pattern Metal-Prices-11.27.apk --dir "$work"
echo "b3cba986249db1c79d36657a77076215f4fd0aa68e8366046b4d4b3b4a664055  $work/Metal-Prices-11.27.apk" | sha256sum -c -
cert1127="$("$signer" verify --print-certs "$work/Metal-Prices-11.27.apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)"
test "$cert1127" = "$certificate"
"$tools/aapt" dump badging "$work/Metal-Prices-11.27.apk" | grep -F "package: name='ro.spotpatru' versionCode='126' versionName='11.27'"
# Actual 11.28 Stable, same permanent identity.
gh release download v11.28 --repo "$GITHUB_REPOSITORY" --pattern Metal-Prices-11.28.apk --dir "$work"
echo "ed4a37fe32181ee223fd7e0934b7ccd01acba1cb9e48391e3faf6fd935f8f056  $work/Metal-Prices-11.28.apk" | sha256sum -c -
cert1128="$("$signer" verify --print-certs "$work/Metal-Prices-11.28.apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)"
test "$cert1128" = "$certificate"
"$tools/aapt" dump badging "$work/Metal-Prices-11.28.apk" | grep -F "package: name='ro.spotpatru' versionCode='127' versionName='11.28'"
# Actual 11.29 Stable, same permanent identity.
gh release download v11.29 --repo "$GITHUB_REPOSITORY" --pattern Metal-Prices-11.29.apk --dir "$work"
echo "70a26fe09bf00c1d881b21655e4235fdb2c66ffff4b25881e02492b55715e044  $work/Metal-Prices-11.29.apk" | sha256sum -c -
cert1129="$("$signer" verify --print-certs "$work/Metal-Prices-11.29.apk" | awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' | sort -u)"
test "$cert1129" = "$certificate"
"$tools/aapt" dump badging "$work/Metal-Prices-11.29.apk" | grep -F "package: name='ro.spotpatru' versionCode='128' versionName='11.29'"

# The test APKs share a transient, disposable certificate. It is not the previous release certificate.
export FIXTURE_PASSWORD="$(openssl rand -hex 24)"
keytool -genkeypair -keystore "$work/fixture.p12" -storetype PKCS12 -storepass:env FIXTURE_PASSWORD -keypass:env FIXTURE_PASSWORD -alias fixture -keyalg RSA -keysize 2048 -validity 10 -dname "CN=Disposable Emulator Upgrade Fixture" >/dev/null 2>&1
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/old-fixture.apk" "$work/Metal-Prices-11.8.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/new-fixture.apk" app/build/outputs/apk/release/app-release-unsigned.apk
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/previous-fixture.apk" "$work/$asset"
"$signer" verify "$work/previous-fixture.apk"
"$signer" verify "$work/old-fixture.apk"
"$signer" verify "$work/new-fixture.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/candidate-fixture.apk" "$candidate"
"$signer" verify "$work/candidate-fixture.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/stable-1117-fixture.apk" "$work/Metal-Prices-11.17.apk"
"$signer" verify "$work/stable-1117-fixture.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/stable-1118-fixture.apk" "$work/Metal-Prices-11.18.apk"
"$signer" verify "$work/stable-1118-fixture.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/stable-1119-fixture.apk" "$work/Metal-Prices-11.19.apk"
"$signer" verify "$work/stable-1119-fixture.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/stable-1120-fixture.apk" "$work/Metal-Prices-11.20.apk"
"$signer" verify "$work/stable-1120-fixture.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/stable-1123-fixture.apk" "$work/Metal-Prices-11.23.apk"
"$signer" verify "$work/stable-1123-fixture.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/stable-1124-fixture.apk" "$work/Metal-Prices-11.24.apk"
"$signer" verify "$work/stable-1124-fixture.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/stable-1126-fixture.apk" "$work/Metal-Prices-11.26.apk"
"$signer" verify "$work/stable-1126-fixture.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/stable-1127-fixture.apk" "$work/Metal-Prices-11.27.apk"
"$signer" verify "$work/stable-1127-fixture.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/stable-1128-fixture.apk" "$work/Metal-Prices-11.28.apk"
"$signer" verify "$work/stable-1128-fixture.apk"
"$signer" sign --ks "$work/fixture.p12" --ks-key-alias fixture --ks-pass env:FIXTURE_PASSWORD --key-pass env:FIXTURE_PASSWORD --out "$work/stable-1129-fixture.apk" "$work/Metal-Prices-11.29.apk"
"$signer" verify "$work/stable-1129-fixture.apk"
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
# First upgrade to the exact previous Stable release and verify that it migrated the legacy fixture.
adb install -r "$work/previous-fixture.apk"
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
    if n.get("text") in ("Portofoliu","Portfolio") or n.get("content-desc") in ("Portofoliu","Portfolio"):
        b=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
        if len(b)==4: print((b[0]+b[2])//2,(b[1]+b[3])//2);break
else: sys.exit(1)
PY
}
check_migrated_portfolio() {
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
for n in $(seq 1 12); do
  if dump_ui; then
    if grep -q 'Metal-upgrade-fixture-119' "$work/ui.xml"; then found_fixture=1; break; fi
    # 11.18 keeps individual positions out of the overview. Navigate through the
    # actual localized button instead of reaching into private application data.
    if coords="$(python3 - "$work/ui.xml" <<'PY_HOLDINGS'
import re,sys,xml.etree.ElementTree as ET
for n in ET.parse(sys.argv[1]).iter("node"):
    if (n.get("text") or "").strip() in ("Vezi deținerile","View holdings"):
        b=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
        if len(b)==4 and b[2]>b[0] and b[3]>b[1]:
            print((b[0]+b[2])//2,(b[1]+b[3])//2); break
else: sys.exit(1)
PY_HOLDINGS
)"; then
      adb shell input tap $coords
      sleep 2
      continue
    fi
  fi
  adb shell input swipe 540 1450 540 500 350
  sleep 1
done
if [ "$found_fixture" != 1 ]; then
  echo "::error::Preserved holding not found in migrated portfolio UI"
  [ ! -f "$work/ui.xml" ] || cat "$work/ui.xml"
  adb logcat -d -t 200 -s AndroidRuntime MetalPrices || true
  exit 1
fi
}
check_migrated_portfolio
echo "UPGRADE PASS: v11.8 -> $previous migrated the synthetic fixture."
adb shell am force-stop ro.spotpatru
adb install -r "$work/candidate-fixture.apk"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: $previous -> 11.16 preserved fixture."
adb shell am force-stop ro.spotpatru
adb install -r "$work/stable-1117-fixture.apk"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: 11.16 -> 11.17 preserved fixture."
adb shell am force-stop ro.spotpatru
adb install -r "$work/stable-1118-fixture.apk"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: 11.17 -> 11.18 preserved fixture."
adb shell am force-stop ro.spotpatru
adb install -r "$work/stable-1119-fixture.apk"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: 11.18 -> 11.19 preserved fixture."
adb shell am force-stop ro.spotpatru
adb install -r "$work/stable-1120-fixture.apk"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: 11.19 -> 11.20 preserved fixture."
adb shell am force-stop ro.spotpatru
adb install -r "$work/stable-1123-fixture.apk"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: 11.20 -> 11.23 preserved fixture."
adb shell am force-stop ro.spotpatru
adb install -r "$work/stable-1124-fixture.apk"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: 11.23 -> 11.24 preserved fixture."
adb shell am force-stop ro.spotpatru
adb install -r "$work/stable-1126-fixture.apk"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: 11.24 -> 11.26 preserved fixture."
adb install -r "$work/stable-1127-fixture.apk"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: 11.26 -> 11.27 preserved fixture."
adb install -r "$work/stable-1128-fixture.apk"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: 11.27 -> 11.28 preserved fixture."
adb install -r "$work/stable-1129-fixture.apk"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: 11.28 -> 11.29 preserved fixture."
adb shell am force-stop ro.spotpatru
adb install -r "$work/new-fixture.apk"
expected_code="$(sed -nE "s/.*versionCode ([0-9]+); versionName.*/\\1/p" app/build.gradle)"
expected_name="$(sed -nE "s/.*versionName '([^']+)'.*/\\1/p" app/build.gradle)"
[[ "$expected_code" =~ ^[0-9]+$ && "$expected_name" =~ ^[0-9]+\.[0-9]+([.-][A-Za-z0-9]+)*$ ]]
"$tools/aapt" dump badging "$work/new-fixture.apk" | grep -F "package: name='ro.spotpatru' versionCode='$expected_code' versionName='$expected_name'"
adb shell dumpsys package ro.spotpatru | grep -F "versionCode=$expected_code"
adb shell am start -W -n ro.spotpatru/.Spot
sleep 3
check_migrated_portfolio
echo "UPGRADE PASS: 11.29 -> $expected_name preserved the encrypted fixture using a common disposable test certificate."

#!/usr/bin/env python3
"""Deterministic manifest/network configuration checks. Not an independent penetration test."""
import pathlib, re, xml.etree.ElementTree as ET
root=pathlib.Path(__file__).resolve().parents[1]
a="{http://schemas.android.com/apk/res/android}"
manifest=ET.parse(root/"app/src/main/AndroidManifest.xml").getroot()
app=manifest.find("application")
assert app.get(a+"allowBackup")=="false"
assert app.get(a+"fullBackupContent")=="false"
assert app.get(a+"usesCleartextTraffic")=="false"
assert app.get(a+"dataExtractionRules")=="@xml/no_system_backup"
assert {p.get(a+"name") for p in manifest.findall("uses-permission")}=={
    "android.permission.INTERNET","android.permission.POST_NOTIFICATIONS","android.permission.USE_BIOMETRIC",
    "android.permission.ACCESS_NETWORK_STATE","android.permission.RECEIVE_BOOT_COMPLETED"}
exported=[c.get(a+"name") for c in app if c.get(a+"exported")=="true"]
assert exported==[".Spot"],exported
provider=app.find("provider")
assert provider.get(a+"exported")=="false" and provider.get(a+"grantUriPermissions")=="true"
assert app.find("service").get(a+"exported")=="false"
backup=ET.parse(root/"app/src/main/res/xml/no_system_backup.xml").getroot()
for domain in ("cloud-backup","device-transfer"):
    section=backup.find(domain)
    assert section is not None and section.findall("exclude"), domain
src=root/"app/src/main/java/ro/spotpatru"
for file in src.glob("*.java"):
    text=file.read_text()
    assert not re.search(r"setDefaultHostnameVerifier|setHostnameVerifier\s*\(|setDefaultSSLSocketFactory|X509TrustManager|setSSLSocketFactory\s*\(",text),file.name
    if ".openConnection()" in text: assert file.name=="SecureEndpoint.java",file.name
text=(src/"SecureEndpoint.java").read_text()
assert "setInstanceFollowRedirects(false)" in text and "getRawUserInfo()" in text
print("SECURITY PASS: restricted permissions, exported components, system backup policy, TLS destination control")

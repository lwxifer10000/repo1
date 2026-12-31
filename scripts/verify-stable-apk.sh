#!/usr/bin/env bash
# Verify a signed release APK against the original public certificate, not a private key.
set -euo pipefail
[[ $# == 3 ]] || { echo "Usage: $0 APK VERSION VERSION_CODE" >&2; exit 64; }
apk="$1" version="$2" code="$3"
[[ "$version" =~ ^[0-9]+\.[0-9]+$ && "$code" =~ ^[1-9][0-9]*$ ]]
tools="$(dirname "$(find "$ANDROID_HOME/build-tools" -type f -name apksigner | sort -V | tail -1)")"
manifest="$("$tools/aapt" dump badging "$apk")"
grep -F "package: name='ro.spotpatru' versionCode='$code' versionName='$version'" <<< "$manifest"
grep -F "targetSdkVersion:'37'" <<< "$manifest"
! grep -Fq 'application-debuggable' <<< "$manifest"
cert="$("$tools/apksigner" verify --print-certs "$apk")"
actual="$(awk '/^Signer #[0-9]+ certificate SHA-256 digest:|^V[0-9.]+ Signer: certificate SHA-256 digest:/ {print $NF}' <<< "$cert" | sort -u)"
[[ "$actual" = 708bbc01407206bfe5d936fb77f836a825fe1d550aedc599b4cb892409d26a0f ]]
echo "Verified original certificate: $actual"
sha256sum "$apk"

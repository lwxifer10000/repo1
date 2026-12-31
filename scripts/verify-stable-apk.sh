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
grep -Fx 'Signer #1 certificate SHA-256 digest: 708bbc01407206bfe5d936fb77f836a825fe1d550aedc599b4cb892409d26a0f' <<< "$cert"
[[ "$(grep -c 'certificate SHA-256 digest:' <<< "$cert")" = 1 ]]
sha256sum "$apk"

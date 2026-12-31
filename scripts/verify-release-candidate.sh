#!/usr/bin/env bash
# Validate manifest and APK state without handling credentials or publishing.
set -euo pipefail
[[ $# == 3 ]] || { echo 'Usage: verify-release-candidate.sh APK VERSION VERSION_CODE' >&2; exit 64; }
apk="$1" version="$2" code="$3"
[[ "$version" =~ ^[0-9]+\.[0-9]+([.-][A-Za-z0-9]+)*$ && "$code" =~ ^[1-9][0-9]*$ ]]
[[ -f "$apk" && -n "${ANDROID_HOME:-}" ]]
tools="$(dirname "$(find "$ANDROID_HOME/build-tools" -type f -name apksigner | sort -V | tail -1)")"
manifest="$("$tools/aapt" dump badging "$apk")"
grep -F "package: name='ro.spotpatru' versionCode='$code' versionName='$version'" <<< "$manifest"
grep -F "targetSdkVersion:'37'" <<< "$manifest"
if grep -Fq 'application-debuggable' <<< "$manifest"; then echo 'Debuggable candidate rejected' >&2; exit 1; fi
if "$tools/apksigner" verify "$apk" >/dev/null 2>&1; then echo 'Expected unsigned candidate' >&2; exit 1; fi
sha256sum "$apk"

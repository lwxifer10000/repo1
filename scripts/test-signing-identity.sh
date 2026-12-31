#!/usr/bin/env bash
# Synthetic credentials only; never use these keys for an APK release.
set +x
set -euo pipefail
umask 077
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
export METAL_STORE_PASSWORD="$(openssl rand -hex 24)" METAL_KEY_ALIAS=fixture
export METAL_KEY_PASSWORD="$METAL_STORE_PASSWORD"
keytool -genkeypair -storetype PKCS12 -keystore "$work/fixture.p12" -alias "$METAL_KEY_ALIAS" -storepass:env METAL_STORE_PASSWORD -keypass:env METAL_KEY_PASSWORD -keyalg RSA -keysize 2048 -validity 1 -dname 'CN=Disposable signing verification fixture' >/dev/null 2>&1
export METAL_KEYSTORE_B64="$(base64 -w0 "$work/fixture.p12")"
keytool -exportcert -storetype PKCS12 -keystore "$work/fixture.p12" -alias "$METAL_KEY_ALIAS" -storepass:env METAL_STORE_PASSWORD -file "$work/fixture.der" >/dev/null 2>&1
export EXPECTED_METAL_CERT_SHA256="$(sha256sum "$work/fixture.der" | cut -d' ' -f1)"
bash scripts/verify-permanent-key.sh
if EXPECTED_METAL_CERT_SHA256="$(printf '%064d' 0)" bash scripts/verify-permanent-key.sh; then echo 'Wrong certificate accepted' >&2; exit 1; fi
if METAL_KEYSTORE_B64=invalid bash scripts/verify-permanent-key.sh; then echo 'Malformed keystore accepted' >&2; exit 1; fi
if METAL_STORE_PASSWORD='' bash scripts/verify-permanent-key.sh; then echo 'Missing credential accepted' >&2; exit 1; fi
if METAL_KEY_ALIAS=incorrect bash scripts/verify-permanent-key.sh; then echo 'Wrong alias accepted' >&2; exit 1; fi
if METAL_KEY_PASSWORD=incorrect bash scripts/verify-permanent-key.sh; then echo 'Wrong private key password accepted' >&2; exit 1; fi
echo 'SIGNING IDENTITY: all six synthetic checks passed' 

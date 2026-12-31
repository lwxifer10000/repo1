#!/usr/bin/env bash
# Verify an authorized PKCS#12 without exposing private material, storing it or publishing anything.
set +x
set -euo pipefail
umask 077
expected="${EXPECTED_METAL_CERT_SHA256:-708bbc01407206bfe5d936fb77f836a825fe1d550aedc599b4cb892409d26a0f}"
[[ "$expected" =~ ^[0-9a-f]{64}$ ]] || { echo 'Invalid expected fingerprint' >&2; exit 1; }
for var in METAL_KEYSTORE_B64 METAL_STORE_PASSWORD METAL_KEY_ALIAS METAL_KEY_PASSWORD; do
  [[ -n "${!var:-}" ]] || { echo "Missing private configuration: $var" >&2; exit 1; }
done
[[ "$METAL_KEY_PASSWORD" = "$METAL_STORE_PASSWORD" ]] || { echo 'PKCS#12 key password must match the store password' >&2; exit 1; }
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
printf '%s' "$METAL_KEYSTORE_B64" | base64 --decode > "$work/release.p12"
[[ -s "$work/release.p12" ]] || { echo 'Keystore missing' >&2; exit 1; }
keytool -exportcert -storetype PKCS12 -keystore "$work/release.p12" -alias "$METAL_KEY_ALIAS" -storepass:env METAL_STORE_PASSWORD -file "$work/cert.der" >/dev/null 2>&1 || { echo 'Certificate unavailable or private configuration invalid' >&2; exit 1; }
actual="$(sha256sum "$work/cert.der" | cut -d' ' -f1)"
[[ "$actual" = "$expected" ]] || { echo 'Unexpected signing certificate; refusing release key' >&2; exit 1; }
# Proof of possession: certificate request must be signed by the matching private key.
keytool -certreq -storetype PKCS12 -keystore "$work/release.p12" -alias "$METAL_KEY_ALIAS" -storepass:env METAL_STORE_PASSWORD -keypass:env METAL_KEY_PASSWORD -file "$work/request.csr" >/dev/null 2>&1 || { echo 'Matching private key unavailable' >&2; exit 1; }
openssl req -in "$work/request.csr" -verify -noout >/dev/null 2>&1 || { echo 'Private-key proof failed' >&2; exit 1; }
openssl x509 -inform DER -in "$work/cert.der" -pubkey -noout > "$work/cert.pub"
openssl req -in "$work/request.csr" -pubkey -noout > "$work/request.pub"
cmp -s "$work/cert.pub" "$work/request.pub" || { echo 'Private and public keys do not match' >&2; exit 1; }
printf 'Verified permanent signing certificate SHA-256: %s\n' "$actual"

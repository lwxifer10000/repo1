# Metal Prices 11.9 Beta
Native Android FOSS application for Au, Ag, Pd and Pt quotes, precious-metal calculators, portfolio, alerts, sales and historical futures charts. GPL-3.0-only. No gemstone evaluation or AI service integrations.

The repository now contains the directly buildable source; no version patch chain is needed. The original source and release history are retained through Git history.

## Build and validation
JDK 17, Android SDK 36, Gradle wrapper 8.13:
```sh
bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```
The release APK is unsigned unless the existing production keystore is supplied via `METAL_KEYSTORE`, `METAL_STORE_PASSWORD`, `METAL_KEY_ALIAS`, and `METAL_KEY_PASSWORD`. Never publish the CI debug APK. Existing debug-signed installs may require certificate-compatible signing or a verified export/reinstall/restore migration. Validation workflows never publish releases. The separate guarded Beta workflow publishes only if the historical certificate matches and all tests on the exact current commit pass.

Quotes are attributed per metal; source dates and fetch dates differ. The app preserves cached values for offline use but evaluates alerts only on verified fresh data. Daily benchmark and futures prices are not live spot prices. Jobs can be delayed by Android. The ledger migrates legacy preferences to authenticated encrypted SQLite storage. Portable encrypted JSON backup is optional, and the password cannot be recovered. Backup includes holdings, sales, price alerts, portfolio history, selected non-secret settings and readable attachments (up to 24 MiB). API credentials are stored in Android Keystore-protected envelopes and never exported. Export a verified backup before testing updates and record the signing certificate.

## Device regression
The CI debug variant uses the isolated package `ro.spotpatru.validation`; it cannot replace a production installation. The Android instrumentation suite uses only synthetic fixtures to check durable legacy migration (including failed writes), authenticated Android Keystore encryption, provider key storage, encrypted attachment backup/restore, rejection of invalid backups, application tabs, screenshot protection, and persisted background scheduling. Run it on a disposable Android API 36 or 37 emulator:
```sh
bash gradlew :app:connectedDebugAndroidTest
```
The official release APK retains its original application ID. Physical-device authentication, signing-certificate compatibility, upgrade from an installed production APK and Android-specific power-management behavior still need real-device verification. CI tests both Android API 36 and 37 when the corresponding SDK emulator images are available.


## Release safety and remaining compatibility limits
v11.8 was published as a debug-signed APK. The signing compatibility workflow compares the SHA-256 certificate of the published APK against authorized signing credentials and fails closed on a mismatch. A matching original private key is necessary for an in-place production update. Never substitute the disposable emulator test key or publish a debug APK. CI performs an upgrade using a re-signed copy of the real v11.8 APK and a signed copy of the release build with **one disposable test certificate**, only on an emulator. This verifies package/version migration and fixture preservation, not possession of the original production key. Real-device biometric hardware and battery behavior require a physical device.

The Lint warnings for synchronous ledger migration and key writes are intentional durability checks. The historical chart is constructed from Java with a host activity rather than XML. Build tooling and target SDK are pinned to the tested configuration; a future target SDK or major Gradle/AGP upgrade requires separate regression testing. The three credentialed quote integrations are covered by deterministic protocol fixtures, and live checks run only if the corresponding API keys are configured privately.

### Restore the original signing key

The verified v11.8 signing-certificate SHA-256 is `b64704b01e931c1e22b49040ab294cf03fba1b7a36fd756c8663f5aa7e2e3ad7`. The original v11.8 build used the hosted runner's debug key, not an explicitly persisted production signing configuration. The APK contains the public certificate, not the private key.

If an authorized backup of the matching key is found, configure these **private GitHub Actions secrets** in the repository settings: `METAL_KEYSTORE_B64` (or `METAL_KEYSTORE_BASE64`, Base64 of the original keystore), `METAL_STORE_PASSWORD`, `METAL_KEY_ALIAS`, and `METAL_KEY_PASSWORD`. Never commit the keystore or passphrases. Trigger a push to `metal-prices-11.9-beta` after configuring secrets; the workflow revalidates the original certificate, requires successful tests for the exact commit, signs, and checks the resulting certificate and version before creating only the `v11.9-beta` prerelease. It refuses to release an obsolete branch head or overwrite an existing Beta. If the original private key cannot be recovered, no certificate-compatible update is possible; use an explicitly approved export/reinstall/restore migration with a new durable key instead.

## Important: approved transition to a permanent signing key

The original 11.8 debug key was not retained. 11.9 Beta will use a new dedicated permanent release key, after the signed candidate and its private backup have been independently verified. **Android cannot install this release as an update to 11.8. Do not uninstall 11.8 until the backup is exported, checked, and copied outside the app.** Previous GitHub releases remain available.

On the existing phone, use Settings → Data and backup → Local backup to create the original JSON. The original 11.8 in-app backup includes holdings and price alerts only. If you have Fedora or another Linux system with Python 3, GNU timeout and ADB, connect your own phone via USB, approve ADB authorization on the phone and run:

```sh
python3 scripts/export-legacy-11.8.py --output metal-prices-11.8-migration.json
```

This strictly read-only helper verifies the installed version, exports all five record collections and supported settings, includes the original accessible attached documents, and confirms the local output. It does not uninstall, install, write phone data, or upload anything. If it reports an unreadable document, retain the old app and original documents; use an explicit local attachment map or copy those files separately before uninstalling. The resulting JSON is private financial data: keep it in a safe local location, with a second copy, and do not upload publicly. API keys, biometric/PIN settings and Android document grants are not transferable; set them again in 11.9. Only after verifying the backup, uninstall the old APK, install the signed 11.9 Beta and choose Restore data in Settings. Restore accepts both the original 11.8 JSON and the full migration JSON; check the portfolio, alerts, sales and history personally before deleting the backup.

The one-time signing bootstrap workflow generates a dedicated release PKCS#12 key only after successful validation of the exact source commit. The privately retained key is recoverable through an authenticated encrypted envelope; no plaintext keystore or passphrase is committed or uploaded as a public artifact. The release key must be securely retained before the publication workflow is enabled.

### Permanent release signing identity

The new dedicated release key was generated once, the signed APK and certificate were verified, and the password-protected PKCS#12 backup and password were separately saved and read back for verification in the owner's private storage. The new signing-certificate SHA-256 is `708bbc01407206bfe5d936fb77f836a825fe1d550aedc599b4cb892409d26a0f`; the key alias is `metalprices-release`. Keep the backups offline in separate secure locations. For subsequent releases, configure the same keystore privately as `METAL_KEYSTORE_B64`, `METAL_STORE_PASSWORD`, `METAL_KEY_ALIAS`, and `METAL_KEY_PASSWORD`. Never rerun the one-time key bootstrap or commit a private key or password. The 11.9 publication workflow uses only the independently verified signed APK and will publish it as a prerelease after installing the exact APK on Android 16 and Android 17.

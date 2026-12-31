# Metal Prices 11.10 Beta
Native Android FOSS application for Au, Ag, Pd and Pt quotes, precious-metal calculators, portfolio, alerts, sales and historical futures charts. GPL-3.0-only. No gemstone evaluation or AI service integrations.

The repository now contains the directly buildable source; no version patch chain is needed. The maintenance branch includes a Beta-only updater that compares the installed package version instead of notifying about an already installed release. The published 11.9 APK and tag remain unchanged. Version 11.10 increments the Android versionCode to 109 and uses the same dedicated release certificate, allowing a normal in-place upgrade from 11.9. The Beta updater also rejects assets whose version does not match the release tag. The original source and release history are retained through Git history.

## Build and validation (maintenance branch)
JDK 17, Android SDK 37, Android Gradle Plugin 9.5.3, checksum-pinned Gradle wrapper 9.9.4:
```sh
bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```
The release APK is unsigned unless the existing production keystore is supplied via `METAL_KEYSTORE`, `METAL_STORE_PASSWORD`, `METAL_KEY_ALIAS`, and `METAL_KEY_PASSWORD`. Never publish the CI debug APK. Existing debug-signed installs may require certificate-compatible signing or a verified export/reinstall/restore migration. Validation workflows never publish releases. The already published 11.9 Beta tag is immutable; this maintenance branch does not automatically publish any release. Future Beta publication must use a new version and the verified permanent signing key.

Quotes are attributed per metal; source dates and fetch dates differ. The app preserves cached values for offline use but evaluates alerts only on verified fresh data. Daily benchmark and futures prices are not live spot prices. Jobs can be delayed by Android. The ledger migrates legacy preferences to authenticated encrypted SQLite storage. Portable encrypted JSON backup is optional, and the password cannot be recovered. Backup includes holdings, sales, price alerts, portfolio history, selected non-secret settings and readable attachments (up to 24 MiB). API credentials are stored in Android Keystore-protected envelopes and never exported. Export a verified backup before testing updates and record the signing certificate.

## Device regression
The CI debug variant uses the isolated package `ro.spotpatru.validation`; it cannot replace a production installation. The Android instrumentation suite uses only synthetic fixtures to check durable legacy migration (including failed writes), authenticated Android Keystore encryption, provider key storage, encrypted attachment backup/restore, rejection of invalid backups, application tabs, screenshot protection, and persisted background scheduling. Run it on a disposable Android API 36 or 37 emulator:
```sh
bash gradlew :app:connectedDebugAndroidTest
```
The official release APK retains its original application ID. Physical-device biometric authentication, migration of actual user data, and Android-specific power-management behavior still need real-device verification. The exact published APK’s new certificate, fresh installation and same-key reinstallation have already passed on Android 16 and 17. CI tests both Android API 36 and 37 when the corresponding SDK emulator images are available.


## Release safety and remaining compatibility limits
v11.8 was published as a debug-signed APK. The permanent signing identity workflow compares authorized signing credentials to the new v11.9 certificate and fails closed on a mismatch. 11.8 cannot be updated in place without its unavailable original private key. Never substitute the disposable emulator test key or publish a debug APK. CI performs an upgrade using a re-signed copy of the real v11.8 APK and a signed copy of the release build with **one disposable test certificate**, only on an emulator. This verifies package/version migration and fixture preservation, not possession of the original production key. Real-device biometric hardware and battery behavior require a physical device.

Synchronous ledger cleanup and API-key writes remain intentional durability checks, with narrowly scoped Lint annotations. The historical chart is programmatically attached to its activity, not XML. The 11.10 Beta candidate targets Android SDK 37 with AGP 9.5.3 and the official checksum-pinned Gradle 9.9.4 wrapper. It handles enforced edge-to-edge insets, updates test-only dependencies and tests public HTTPS requests from the actual Android runtime. The application does not request local network access; its quote services are public HTTPS endpoints. The three credentialed quote integrations are covered by deterministic protocol fixtures, and live checks run only if the corresponding API keys are configured privately.

### Signing history

The verified v11.8 signing-certificate SHA-256 is `b64704b01e931c1e22b49040ab294cf03fba1b7a36fd756c8663f5aa7e2e3ad7`. The original v11.8 build used the hosted runner's debug key, not an explicitly persisted production signing configuration. The APK contains the public certificate, not the private key. The matching original private key was not recovered. 11.9 uses the new permanent key documented below.

## Important: approved transition to a permanent signing key

The original 11.8 debug key was not retained. 11.9 Beta was published using a new dedicated permanent release key, after the signed candidate and its private backup were independently verified. **Android cannot install 11.9 or 11.10 as an update to 11.8. Do not uninstall 11.8 until the backup is exported, checked, and copied outside the app.** Previous GitHub releases remain available.

On the existing phone, use Settings → Data and backup → Local backup to create the original JSON. The original 11.8 in-app backup includes holdings and price alerts only. If you have Fedora or another Linux system with Python 3, GNU timeout and ADB, connect your own phone via USB, approve ADB authorization on the phone and run:

```sh
python3 scripts/export-legacy-11.8.py --output metal-prices-11.8-migration.json
```

This strictly read-only helper verifies the installed version, exports all five record collections and supported settings, includes the original accessible attached documents, and confirms the local output. It does not uninstall, install, write phone data, or upload anything. If it reports an unreadable document, retain the old app and original documents; use an explicit local attachment map or copy those files separately before uninstalling. The resulting JSON is private financial data: keep it in a safe local location, with a second copy, and do not upload publicly. API keys, biometric/PIN settings and Android document grants are not transferable; set them again in 11.9. Only after verifying the backup, uninstall the old APK, install the signed 11.9 or 11.10 Beta and choose Restore data in Settings. Restore accepts both the original 11.8 JSON and the full migration JSON; check the portfolio, alerts, sales and history personally before deleting the backup.

The one-time signing bootstrap and 11.9 publication workflows have been retired on the maintenance branch; they remain in Git history. Do not generate another key. No plaintext keystore or passphrase was committed or uploaded as a public artifact.

### Permanent release signing identity

The new dedicated release key was generated once, the signed APK and certificate were verified, and the password-protected PKCS#12 backup and password were separately saved and read back for verification in the owner's private storage. The new signing-certificate SHA-256 is `708bbc01407206bfe5d936fb77f836a825fe1d550aedc599b4cb892409d26a0f`; the key alias is `metalprices-release`. Keep the backups offline in separate secure locations. For subsequent releases, configure the same keystore privately as `METAL_KEYSTORE_B64`, `METAL_STORE_PASSWORD`, `METAL_KEY_ALIAS`, and `METAL_KEY_PASSWORD`. Never rerun the one-time key bootstrap or commit a private key or password. The published 11.9 Beta uses the independently verified signed APK tested on Android 16 and Android 17.

The owner authorized configuration of the four private secrets in the GitHub Actions environment `metal-prices-beta-signing`, restricted to the exact branch `metal-prices-11.9-beta` (no tags). Run the **Metal Prices permanent signing identity** workflow on that branch. It validates the public fingerprint and privately proves possession of the matching key by verifying a certificate request. It refuses incomplete or incompatible material and never publishes, stores or uploads credentials. An absent credential fails validation; a release must not proceed without successful proof of possession. The published tag and APK must not be overwritten. For subsequent Beta releases, increment versionCode/versionName and sign with the same permanent key only after exact-source validation.

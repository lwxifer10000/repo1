# Metal Prices 11.9 Beta
Native Android FOSS application for Au, Ag, Pd and Pt quotes, precious-metal calculators, portfolio, alerts, sales and historical futures charts. GPL-3.0-only. No gemstone evaluation or AI service integrations.

The repository now contains the directly buildable source; no version patch chain is needed. The original source and release history are retained through Git history.

## Build and validation
JDK 17, Android SDK 36, Gradle wrapper 8.13:
```sh
bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```
The release APK is unsigned unless the existing production keystore is supplied via `METAL_KEYSTORE`, `METAL_STORE_PASSWORD`, `METAL_KEY_ALIAS`, and `METAL_KEY_PASSWORD`. Never publish the CI debug APK. Existing debug-signed installs may require certificate-compatible signing or a verified export/reinstall/restore migration. CI intentionally does not publish releases.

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

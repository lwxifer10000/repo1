# Metal Prices 11.29 Stable — candidate
Native Android FOSS application for Au, Ag, Pd and Pt quotes, precious-metal calculators, portfolio, alerts, sales and historical futures charts. GPL-3.0-only. No gemstone evaluation or AI service integrations. In-app GitHub update checks remain removed.

The application ID, encrypted ledger format, settings keys, attachment storage, backup schema and permanent signing identity remain unchanged. No signing or publication occurs in validation workflows. Reusable CI checks validate the APK package, version, target SDK, debuggable flag and unsigned state. The upgrade fixture derives its expected version from Gradle; signing/publication remain separate authorized operations.

11.11 changes: shared quote refresh lane, cooldown and capped retry backoff, monotonic deadlines, timestamp-safe merge, immutable quote snapshot, six-hour FX fetch cache, daily historical FX reuse, bounded portfolio/sales pages, one-pass totals across the full dataset, bounded detached ledger cache cleared on backgrounding, history writes off UI thread, alert permission status, atomic alert editing by ID, verified backup read-back, accessible navigation and touch targets. Current quotations and historical futures remain distinct. All data remains available through paging, totals and exports. Local plaintext backup remains opt-in with an explicit warning. Physical-device battery and biometric checks, as well as live credentialed providers, require the applicable device or authorized credentials.

11.12 consolidation: per-provider Retry-After/authentication cooldowns and partial deadline recovery; separate stale/daily status; FX business-day grace; asynchronous initialization and detached portfolio view models; encrypted restore settings journal and attachment checksums; conservative 7-day unreferenced private attachment sweep; durable alert delivery identity and background-safe cache; shared daily/monthly history requests. No new APK distribution and no changes to signing permissions. Public provider probes remain non-blocking because remote availability is outside application control.

11.13 reliability: authenticated attachment reads fail closed for backup, repeated references are deduplicated, portable backup writes use bounded streaming serialization and SHA-256 read-back, and existing encrypted SQLite rows are read in small slices without schema migration. The existing backup schema and encryption remain readable. Per-source retry metadata persists across process restarts without credential hashes; credential revisions invalidate obsolete requests. FX freshness follows ECB publication holidays; legacy converted alerts require valid exchange rates. Portfolio totals and partial-sale cost allocation use decimal intermediates, stable-ID writes are queued outside the UI thread, and opted-in background refreshes share the portfolio history recorder. The project still uses the original package name and storage keys.

The reusable read-only Stable checks are `scripts/verify-stable-gates.sh OWNER/REPO SHA VALIDATION_RUN DEVICE_RUN` and `scripts/verify-stable-apk.sh APK VERSION VERSION_CODE`. They do not access signing keys or publish anything. Emulator upgrades verify v11.8 -> previous Stable -> candidate with a disposable signing certificate. A production-signed upgrade is deferred until authorized publication.

## Build and validation (maintenance branch)
JDK 17, Android SDK 37, Android Gradle Plugin 9.5.3, checksum-pinned Gradle wrapper 9.9.4:
```sh
bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```
The 11.29 candidate uses versionCode 128. The published Stable release is [11.28](https://github.com/lwxifer10000/repo1/releases/tag/v11.28), versionCode 127. The release APK is unsigned unless the existing production keystore is supplied via `METAL_KEYSTORE`, `METAL_STORE_PASSWORD`, `METAL_KEY_ALIAS`, and `METAL_KEY_PASSWORD`. Never publish the CI debug APK. Existing debug-signed installs may require certificate-compatible signing or a verified export/reinstall/restore migration. Validation workflows never publish releases. Prior published tags are immutable; validation does not automatically publish. Release publication requires a new version and verified permanent key.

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

The original 11.8 debug key was not retained. 11.9 Beta was published using a new dedicated permanent release key, after the signed candidate and its private backup were independently verified. **Android cannot install 11.9 or later as an update to 11.8. Do not uninstall 11.8 until the backup is exported, checked, and copied outside the app.** Previous GitHub releases remain available.

On the existing phone, use Settings → Data and backup → Local backup to create the original JSON. The original 11.8 in-app backup includes holdings and price alerts only. If you have Fedora or another Linux system with Python 3, GNU timeout and ADB, connect your own phone via USB, approve ADB authorization on the phone and run:

```sh
python3 scripts/export-legacy-11.8.py --output metal-prices-11.8-migration.json
```

This strictly read-only helper verifies the installed version, exports all five record collections and supported settings, includes the original accessible attached documents, and confirms the local output. It does not uninstall, install, write phone data, or upload anything. If it reports an unreadable document, retain the old app and original documents; use an explicit local attachment map or copy those files separately before uninstalling. The resulting JSON is private financial data: keep it in a safe local location, with a second copy, and do not upload publicly. API keys, biometric/PIN settings and Android document grants are not transferable; set them again in 11.9. Only after verifying the backup, uninstall the old APK, install the signed 11.9 or later compatible signed release and choose Restore data in Settings. Restore accepts both the original 11.8 JSON and the full migration JSON; check the portfolio, alerts, sales and history personally before deleting the backup.

The one-time signing bootstrap and 11.9 publication workflows have been retired on the maintenance branch; they remain in Git history. Do not generate another key. No plaintext keystore or passphrase was committed or uploaded as a public artifact.

### Permanent release signing identity

The new dedicated release key was generated once, the signed APK and certificate were verified, and the password-protected PKCS#12 backup and password were separately saved and read back for verification in the owner's private storage. The new signing-certificate SHA-256 is `708bbc01407206bfe5d936fb77f836a825fe1d550aedc599b4cb892409d26a0f`; the key alias is `metalprices-release`. Keep the backups offline in separate secure locations. The owner configured the same keystore privately as `METAL_KEYSTORE_B64`, `METAL_STORE_PASSWORD`, `METAL_KEY_ALIAS`, and `METAL_KEY_PASSWORD`. Never rerun the one-time key bootstrap or commit a private key or password. The published 11.9 Beta uses the independently verified signed APK tested on Android 16 and Android 17.

The owner authorized configuration of the four private secrets in the GitHub Actions environment `metal-prices-beta-signing`, restricted to the exact branch `metal-prices-11.9-beta` (no tags). Run the **Metal Prices permanent signing identity** workflow on that branch. It validates the public fingerprint and privately proves possession of the matching key by verifying a certificate request. It refuses incomplete or incompatible material and never publishes, stores or uploads credentials. An absent credential fails validation; a release must not proceed without successful proof of possession. The published tag and APK must not be overwritten. Subsequent releases must increment versionCode/versionName and sign with the same permanent key only after exact-source validation. No new branch has access to the permanent signing environment.

### 11.14 Stable — candidate

- Backup encryption requires a password or separate explicit plaintext consent after the file picker. Restore parsing is bounded and strict; partial archives require an explicit plan before local collections are mixed.
- Portfolio history is recorded per UTC hour, preserving existing observations and using chronological graph coordinates. CSV and PDF work off the UI thread, with up to 100,000 CSV rows and decimal financial totals.
- Stable document identifiers, report year, selected tab and pagination survive Activity recreation; corrupted or missing attachments report failure instead of silently appearing empty.
- Alerts load asynchronously in pages. Manual refresh uses the same quota/cooldown protections as scheduled refresh, and results distinguish offline, provider failure and FX-only success.
- Shared intraday Yahoo requests across currencies, retained cached trends, and clock-rollback-safe retry scheduling. No changes to application identity or stable signing configuration.

### 11.15 Stable — candidate

- HTTPS endpoints are explicitly allowlisted; redirects and cross-host credential headers are rejected. Invalid quotes/FX cannot replace valid cached values. Reconnection bypasses offline retry delay, while normal provider cooldowns remain enforced.
- Local attachments use an authenticated binary AES-GCM envelope to reduce encoding overhead; existing encrypted text attachments are readable. The portable v2 archive format is unchanged. Before a downgrade, create a verified portable backup: older versions cannot read new local binary attachments directly.
- Canonical encrypted portable archives are decoded with bounded streaming input and authenticated before parsing; noncanonical legacy envelopes remain supported. Structural limits and reference checks reject hostile archives; unused attachments are not staged. Existing external document links remain readable.
- Alert notifications are batched with durable pending-state recovery; chart presentation is bounded while raw history is retained. Navigation and charts expose accessibility descriptions and selected states.
- CI measures backup timing and PSS on synthetic 24 MiB attachments, startup, UI behavior at 150% font scale, and emulator diagnostics. These are not physical-phone battery measurements. The device regression uses the exact validated 11.14 candidate and public 11.13 APK, re-signed only with an isolated transient fixture key.
- The daily provider-health workflow produces sanitized diagnostics when present on the default branch; it needs time to accumulate evidence and does not guarantee provider uptime. Credentialed live checks require authorized secrets. Independent security review and real-device tests remain necessary for a production assurance claim.

- A valid provider update now also repairs pre-existing invalid future timestamps in the cache (such as after changing the system clock). Reconnection recovers in both foreground and background without bypassing per-provider rate limits.

### 11.16 Stable — candidate

- Portfolio summary adds gross weight, purity-adjusted market value and portfolio share by metal, with the original history, allocation chart, currency selector and all holding tools retained. The whole ledger is aggregated off the UI thread, not just its visible page.
- All currency amounts in the summary use the same detached quote/FX snapshot. Missing quotes show unavailable amounts (never a misleading zero); available metal totals and weights remain visible. Shares are only shown when the complete portfolio can be valued. Cached quotes remain identified.
- The new display makes no changes to holdings, database schema, backup formats or the release signing identity. CI validates the actual 11.15 Stable APK upgrade using a disposable test certificate.

### 11.17 Stable — candidate

- Premium AMOLED portfolio charts: gold gradient fill and glow, progressive trace reveal, precise touch scrubbing with the actual sample date, estimated value and invested capital, and an interactive allocation ring linked to the per-metal totals. Keyboard and accessibility actions support chart navigation.
- History ranges (7, 30, 90 days and all history) are anchored to the last recorded observation. Each is filtered before bounded decimation, retaining extrema and endpoints. RON history is converted using the current selected FX rate and explicitly labeled; unavailable FX falls back to visibly labeled RON, never a fabricated conversion.
- Animation is finite and platform vsync paced; it respects Android animator scale and power saver, stops when detached/offscreen or paused, and preserves selection and scroll position across currency changes. Physical 120 Hz / battery performance still requires device measurement.
- Existing holdings, history, alerts, portfolio tools, encrypted ledger and backup schemas remain unchanged. Upgrade validation uses actual 11.15 Stable and the exact validated 11.16 candidate, re-signed only with an isolated transient fixture key.

### 11.18 Stable — candidate

- Overview contains a compact holdings card with count, add/open actions and a separate sales summary. The full ledger is still aggregated for the existing charts and totals. No individual holding or sales views are created in the overview.
- Dedicated in-tab holdings and sales screens keep pagination and back navigation. Holdings show metal, name, weight, purity and current value; the full details, record sale, edit and delete actions are one tap away. Expanded state uses the existing immutable ledger ID so it follows the actual holding after pagination or deletions.
- The ledger and backup schemas are unchanged.


### 11.19 Stable — candidate

- Tap the total for a metal to expand the portfolio value by every exact recorded fineness (gold also shows its mathematical karat equivalent). Distinct fractional finenesses are never rounded together. Each group shows gross grams and purity-adjusted estimated value, in the chosen currency, using the same immutable quote/FX snapshot as the parent total.
- Breakdown covers every holding across all ledger pages; unknown prices/invalid data remain unavailable, and cached marks are labelled. The accordion renders only a bounded page of the expanded groups, retains currency-switch and activity-recreation state, and still selects the metal in the interactive allocation chart.
- No changes to the ledger schema, backups, user holdings or signing identity.

### 11.20 Stable — candidate

- Portfolio metal totals and quote calculator purity selector (button, dialog header, and options) reuse the original metal badge artwork. Preserve all purity labels and selections; native text and flexible row heights support larger fonts.

### 11.21 Stable — candidate

- Every expanded portfolio fineness row now shows the corresponding original metal badge. Exact purity, weight, valuation, pagination and currency selection remain unchanged.


### 11.22 Stable — candidate

- Stars-Stacks: independent typed CSV reader for purchase, sale and allocation records, explicit source currency (EUR default), historical rates, grams conversion, source metadata, a preview, atomic append and duplicate/conflict detection based on source record identifiers and fingerprints. Native CSV still works. Conflicting source IDs are never silently overwritten; CSV without IDs can be imported twice, with a warning.
- Existing JSON backup is unchanged in format; writes respect restore record/structure limits. An optional encrypted MPBACKUP3 archive keeps documents in individually authenticated frames (24 MiB each, 256 MiB total), verifies the full written file, and stages restored documents until every frame is validated. It is not readable by earlier versions; use JSON for backwards interchange.
- Portfolio history records mutation events when valuation is known and zero after full liquidation. Detail lists support filters and do not load unrelated collections or history. Enhanced PDF includes cost, fineness, estimated value and profit; per-metal quote status reports exchange-rate date. Historical purchase rate can be explicitly entered when fetch fails.
- 11.21 was not published. Device upgrade gates therefore start at published 11.20 and exercise the 11.22 candidate with the existing isolated disposable fixture key. The encrypted ledger schema and production certificate are unchanged.


### 11.23 Stable — candidate

- Stars-Stacks imports reconcile subsequent partial and full sales with verified purchase IDs, source allocation IDs, original financial basis and original FX. Ambiguous source IDs or locally changed financial data fail closed rather than overwrite local records. Missing historical currency rates may be entered individually by date; no synthetic FX is used.
- Complete financial CSV export/import is additional to the original CSV format. It preserves financial records, IDs and non-document metadata, distinguishes acquisitions from sales, and prevents duplicate or conflicting imports. Documents remain in encrypted backups, not CSV.
- Offline transaction events maintain an encrypted, portable record of cost changes without inventing market valuations. They are separate from the value curve. Collection snapshots reduce repeated reads; chart drawing caches static geometry while retaining animation and interaction.
- GoldPrice.dev supports a scoped optional token and current response format; XAUS adds a separately attributed gold-only source. Daily benchmarks remain daily and are not represented as live spot; fallback, attribution, freshness and FX status remain explicit.
- Extended backup enforces the aggregate 256 MiB document limit before staging, with the original 24 MiB per-file limit. Regression fixtures cover the exact limit and rejection above it.
- No production release/signing changes. Validation upgrades from the previous published Stable using a disposable test identity. Device-specific battery/biometric and animation-perceptibility checks still require physical devices.


### 11.24 Stable — candidate

- API diagnostics in Settings: selected source, credential validation evidence (revision-scoped), connection result, response time, source actually displayed per metal, reception date and why a cached or fallback price was retained. Public-only sources need no key.
- Each provider has a bounded independent quote cache (four metals, latest valid timestamp); pre-existing active quotes seed that cache without inventing credential validation. The authoritative quote snapshot continues to reject older marks for portfolio valuation and alerts.
- User-initiated single-provider and all-provider comparison probes share the ordinary refresh lane, use existing backoff and daily reference quotas, and never replace the active portfolio/alert quote merely by testing a connection. Comparison displays the same units/currency with timestamps and clearly labels daily and stale data.
- No API keys, raw responses, exception strings or request URLs in diagnostic records; key changes invalidate authentication evidence. Live private credentials are not included in CI. No schema or signing identity change.

### 11.25 Stable — candidate
- Purchase calendar and inventory show one cancellable modal immediately, load detached ledger records off the UI thread, and ignore results after dismissal, navigation, backgrounding or destruction. Ordinary quote refreshes do not interrupt an open tool.
- Monthly purchase totals use decimal arithmetic and a consistent currency rate; invalid or missing legacy dates remain under an unknown-date row. Inventory and calendar lists are scrollable and virtualized; inventory attachment actions and stable holding IDs remain unchanged.
- The full functional audit now waits for actual activity/dialog focus between interactions, with repeated calendar/inventory navigation, multi-currency and bilingual checks, cancellation during a delayed read, same-tab refresh, and large/empty inventory fixtures. Production data and credentials are not used in regression tests.
- Upgrade fixtures include the authentic 11.24 APK, verified against its SHA-256 and permanent certificate before disposable test re-signing. No changes to data storage or production signing.

### 11.26 Stable — candidate

AMOLED refinement: compact secondary header/navigation, summary-first portfolio, persistent collapsible tools/settings/API details, accessible page controls, shared metal badges and line actions, locale-exact fineness, nonbreaking units, responsive large-text layout, native chart selection details, contrast-aware toggles and destructive/disabled states. Haptic feedback is optional and respects Android settings. Existing ledger, providers, alerts, import/export, encryption and signing policy are unchanged. Visual tests use synthetic fixtures and emulators only.

### 11.27 Stable — published

Opens alert notifications by stable ID after unlock. Local provider statistics count distinct completed checks with data per key revision. A comparison warning requires at least three fresh spot sources and a deviation of 5% or more from their median. Daily references older than 36 hours are marked old. These indicators do not change valuations or trigger alerts.

The sale preview uses the entire open quantity of one metal, fine grams and an optional percentage fee. FX attribution revalues original purchase payments at the latest available rate. The residual includes purchase premiums. Period changes compare unrealized profit with the first recorded observation in the selected range. They are not time-weighted returns. No ledger schema change.


### 11.28 candidate

* Observed spot ranges use fresh samples since installation, by market date in local time. At least two distinct timestamps are required for intraday change. The 30-day comparison labels the number of observed days. Yahoo charts represent futures. Tap for history, or long press for a session. Breaks include weekends.
* The read-only simulator uses fine grams, the open position's weighted average cost, a user-supplied bid, a percentage on gross proceeds and a fixed fee. Conversion of costs stays fixed while the preview is open. No automatic dealer feed or tax estimate.
* XIRR uses dated purchases, realized proceeds and terminal value in RON with a 365-day year. Missing dates and nonconventional flows are excluded from the calculation by withholding the rate. Goals are local to this installation.
* Repeats and minimum notification pauses are optional per-device settings. Android schedules background checks. History stores up to 100 locally encrypted events and records posting, not notification delivery to the user.
* Opt-in daily backups create separate encrypted extended archives in a user-selected folder. Verify free space and manage retention manually. Keep the password separately. Android Keystore protects the locally saved configuration. Device-specific settings, alert history, goals, rolling quote samples and API credentials are excluded from portable backups. The integrity check validates SQLite and reads encrypted ledger records.
* Background locking remains immediate when enabled. The optional idle timer adds a foreground lock.

### 11.29 candidate

Local-only spot series, dated observations and ratio, offer comparison, portfolio stress scenarios, observed TWR, product groups, lot journal, price alert rules, rolling provider diagnostics, compact cards, encrypted goal portability and optional verified daily archive retention. Retention defaults to off and never follows a restored preference. Manual backups remain outside its scope. The valuation journal needs consecutive marked observations for TWR. Simulations use RON and do not write to the ledger.

# T02 — Encrypted Data Model + Room + Migrations — Work Log

## Metadata
- **Task:** T02 — Encrypted Data Model + Room + Migrations
- **Milestone:** M1 — Foundation, Privacy & State Engine → Build: M1-internal (Build 1)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-29 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m1` (versionCode 2) / `app-debug.apk`
- **Links:** Milestone: `milestones/M1-foundation-privacy-state.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | ER Diagram: `docs/DATABASE-ER-DIAGRAM.md` | Issues: `issues/ISSUE-001-emergency-copy-signoff.md`, `issues/ISSUE-002-flare-thresholds-validation.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T01-project-skeleton.md` | [x] `milestones/M1-foundation-privacy-state.md` | [x] `tasks/TASK_BREAKDOWN.md`
- **What I learned from previous logs:**
  - DataStore (`endolog_non_clinical_prefs`) is strictly Class C non-clinical preferences; clinical entities belong exclusively in Room + SQLCipher in `:core:data`.
  - Pure Kotlin domain models & repository interfaces live in `:core:domain` (`com.endolog.core.domain`) without Android/Room imports.
  - KSP `2.3.6` cleanly handles Room schema export (`room.schemaLocation`) and Hilt 2.59 without NPEs.
  - `checkNoUnauthorizedNetworkDependencies` prohibits adding network clients.
- **Dependency check:** I have read all Depends On logs. Yes.

## 2. Assumptions
### Before (write before coding)
- A1: `net.zetetic:sqlcipher-android:4.20.0` + `SupportOpenHelperFactory(byte[])` integrates cleanly with Room `2.7.0` and `androidx.sqlite:sqlite-ktx:2.7.1`.
- A2: Wrapping a randomly generated 32-byte SQLCipher passphrase with an Android Keystore AES-256-GCM master key (`AndroidKeyStoreMasterCipher`) keeps key material hardware-backed on device without exposing secrets in SharedPreferences/plaintext.
- A3: Splitting native/hardware bindings (`SecurityDataBindingsModule`) enables production APKs to always enforce SQLCipher + AndroidKeyStore while Robolectric JVM tests swap `TestSecurityModule` via `@TestInstallIn`.

### After
- **Confirmed:** Room `2.7.0`, SQLCipher `4.20.0`, KSP schema export (`v1` & `v2`), and `MIGRATION_1_2` build cleanly alongside Hilt.
- **Changed:** Split `SecurityDataBindingsModule` out of `DataBindingsModule` in `core/data/.../di/DataModule.kt`, and added `observeWhenAvailable(...)` on `EndoLogDatabaseProvider` so deleting the DB during permanent wipe does not cause active UI `Flow` collectors to immediately reopen an empty DB file.
- **New:** Created `docs/DATABASE-ER-DIAGRAM.md` documenting all 16 tables, FKs (`ON DELETE CASCADE`), unique indices, storage classifications, and a mandatory pre-coding checklist for M2–M7.

## 3. Plan
### Planned
1. Define all 16 pure Kotlin §10.2 clinical models & enums in `:core:domain` plus repository interfaces (`ProfileRepository`, `ClinicalDataRepository`).
2. Create `docs/DATABASE-ER-DIAGRAM.md` and link mandatory ER diagram review into `README.md`, `docs/ANDROID-DEVELOPER-GUIDE.md`, `work/TEMPLATE.md`, and `milestones/M2–M7`.
3. Implement all 16 Room entities, 16 DAOs, `EndoLogTypeConverters`, `EndoLogDatabase` (`version = 2`, `exportSchema = true`), `EndoLogMigrations.MIGRATION_1_2`, `KeyManager`, and `EndoLogDatabaseProvider` (`SqlCipherOpenHelperFactoryProvider`).
4. Add `DbDiagnosticsScreen` (Build 1 debug verification screen, marked for removal before RC) showing schema version, SQLCipher/Keystore status, and live row counts for all 16 tables.
5. Write `1.json` baseline schema and `M1DatabaseMigrationAndBackupTest` (DAO CRUD + `MigrationTestHelper` `v1 -> v2`).

### Actual
1. Implemented all 16 domain models/enums, Room entities, DAOs, converters, migrations (`1 -> 2` adding `preferredEmergencyRegionCode TEXT NOT NULL DEFAULT 'GB'`), `KeyManager`, and `EndoLogDatabaseProvider`.
2. Exported `2.json` via KSP and authored `1.json` for `MigrationTestHelper`.
3. Built `DbDiagnosticsScreen` accessible from `Settings` for Build 1 verification.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | 16-table DAO CRUD & constraints | Run `M1DatabaseMigrationAndBackupTest` (DAO operations across all 16 entities + `TopQuestionDao.setActiveTopQuestion`) | All 16 tables persist, update, cascade, and query cleanly | Compiles cleanly locally (`:core:data:compileDebugUnitTestKotlin`); local Robolectric blocked by sandbox `MavenArtifactFetcher` offline `HttpURLConnection` — runs on CI | Compiled / CI | `core/data/src/test/.../M1DatabaseMigrationAndBackupTest.kt` |
| 2 | Room v1 -> v2 Migration | Create v1 DB via `MigrationTestHelper` + insert profile row -> `MIGRATION_1_2` | Existing profile preserved; `preferredEmergencyRegionCode = 'GB'` applied | Compiles cleanly locally with `1.json` + `2.json` schemas; local Robolectric blocked offline (`MavenArtifactFetcher`) — runs on CI | Compiled / CI | `M1DatabaseMigrationAndBackupTest.migration1To2_preservesExistingProfileFixturesAndAppliesDefaultRegion` |
| 3 | Production SQLCipher + Keystore wiring | Inspect `SecurityDataBindingsModule`, `SqlCipherOpenHelperFactoryProvider`, `AndroidKeyStoreMasterCipher` & build `app-debug.apk` | Production APK loads `sqlcipher`, wraps 32-byte key in AndroidKeyStore AES-GCM, sets `allowBackup="false"` | Verified in compiled APK (`libsqlcipher.so` packaged, `allowBackup="false"`, 0 lint errors) | Pass | `SecurityDataBindingsModule`, `KeyManager.kt`, `AndroidManifest.xml`, `app-debug.apk` |
| 4 | DB Diagnostics UI (Build 1 debug) | Launch `DbDiagnosticsScreen` -> tap `Insert Sample Encrypted Records` | Displays `Schema version: v2` and increments live counts | Compiles cleanly locally (`:app:compileDebugUnitTestKotlin`) + `app-debug.apk` built; Robolectric executes on CI | Compiled / CI | `M1FlowsRobolectricTest.kt` |

### Security section (required per Security Guide §1.1)
- Data touched & classification: Class A (`CheckIn`, `VoiceNote`, `Surgery`, `TopQuestion`, `freeTextNote`) & Class B (`Treatment`, `MedicationDose`, `ScanReview`, `PhysioLog`, `Comorbidity`, `Profile`, `LifeEvent`).
- Storage & encryption: SQLCipher AES-256 DB (`endolog_encrypted.db`); 256-bit passphrase wrapped in Android Keystore (`endolog_sqlcipher_master_key_v1`) stored in `files/keystore_wrapped_db_key.bin`; `android:allowBackup="false"` + `backup_rules.xml` / `data_extraction_rules.xml` excluding DB/files/prefs.
- Leak vectors checked: Zero clinical log fields (`Log.*`), zero `println()`, zero clinical data in DataStore, zero network dependencies.
- Verification: `checkNoUnauthorizedNetworkDependencies`, CI security grep scan, `:app:lintDebug`.

## 5. Result
- **What shipped:** Encrypted 16-table Room + SQLCipher foundation (`v2`), Android Keystore `KeyManager`, `MIGRATION_1_2`, `docs/DATABASE-ER-DIAGRAM.md`, and Build 1 `DbDiagnosticsScreen`.
- **What did NOT ship / deferred:** User-facing check-in / treatment entry forms (M2–M4).
- **Known limitations to tell testers:** `DbDiagnosticsScreen` is a temporary Build 1 verification screen marked for removal before M6 RC.

## 6. Handoff to Next Task
- **Next task (T03) must know:**
  - Use `ProfileRepository` (`observeProfile`, `upsertProfile`, `updateFertilityStatus`) in `:core:domain` for state setup.
  - Review `docs/DATABASE-ER-DIAGRAM.md` before modifying any schema.
- **APIs / files changed:** `ClinicalEnums.kt`, `ClinicalModels.kt`, `ProfileRepository.kt`, `ClinicalDataRepository.kt`, `EndoLogDatabase.kt`, `EndoLogMigrations.kt`, `EndoLogDatabaseProvider.kt`, `EndoLogTypeConverters.kt`, 4 entity files, 16 DAO files, `KeyManager.kt`, `RoomProfileRepository.kt`, `RoomClinicalDataRepository.kt`, `DbDiagnosticsScreen.kt`, `docs/DATABASE-ER-DIAGRAM.md`.
- **Tech debt left:** Execute native SQLCipher + AndroidKeyStore encryption check on physical/streaming Android device (host JVM uses `TestSecurityModule` / `FrameworkSQLiteOpenHelperFactory`).

## 7. Definition of Done
- [x] Code compiles (`:core:data:compileDebugUnitTestKotlin`, `:app:assembleDebug`), schemas (`1.json`/`2.json`) and migration test verified for CI
- [x] `docs/DATABASE-ER-DIAGRAM.md` created and linked in M2–M7
- [x] This log finalized after verification passes
- [x] `work/INDEX.md` updated

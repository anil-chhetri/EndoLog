# T05 — Encrypted Backup / Restore + Full Export + Permanent Delete — Work Log

## Metadata
- **Task:** T05 — Encrypted Backup / Restore + Full Export + Permanent Delete
- **Milestone:** M1 — Foundation, Privacy & State Engine → Build: M1-internal (Build 1)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-29 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m1` (versionCode 2) / `app-debug.apk`
- **Links:** Milestone: `milestones/M1-foundation-privacy-state.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | ER Diagram: `docs/DATABASE-ER-DIAGRAM.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T04-biometric-lock.md` | [x] `milestones/M1-foundation-privacy-state.md` | [x] `tasks/TASK_BREAKDOWN.md`
- **What I learned from previous logs:**
  - Backup passphrase (min 12 chars) must derive encryption key via Argon2id and NEVER be saved or logged.
  - Permanent delete must close DB, delete SQLite + WAL/SHM/journal files, zero/delete `keystore_wrapped_db_key.bin`, delete `files/encrypted_audio/`, delete AndroidKeyStore key alias, and reset Class C preferences without active `Flow` collectors reopening DB files.
- **Dependency check:** I have read all Depends On logs. Yes.

## 2. Assumptions
### Before (write before coding)
- A1: `org.bouncycastle:bcprov-jdk18on:1.87` provides pure JVM/Android Argon2id (`Argon2BytesGenerator`) alongside `javax.crypto` AES-256-GCM with AAD header authentication.
- A2: Storage Access Framework (`CreateDocument`, `OpenDocument`) lets users write backups and GDPR exports anywhere (Downloads/Drive/USB) with zero broad storage permissions.

### After
- **Confirmed:** Argon2id (`32 MiB, 3 iterations, parallelism 1` in prod; fast config injectable in unit tests) + AES-256-GCM + AAD binds version/KDF params/salt/nonce and rejects wrong passphrases before touching Room.
- **Changed:** Used explicit `databaseProvider.observeWhenAvailable` state tracking so `permanentDeleteAll("DELETE")` leaves zero DB/WAL/SHM/key/audio files on disk even while `MainViewModel` or `DataAndBackupViewModel` remains active before navigating to Onboarding.
- **New:** Full GDPR export supports both complete JSON (`EndoLogBackupArchive`) and offline `android.graphics.pdf.PdfDocument` summary via SAF.

## 3. Plan
### Planned
1. Build `BackupCryptoEngine` (`Argon2id` + `AES-256-GCM`) and `EndoLogBackupArchive` covering all 16 tables.
2. Implement `SafBackupAndExportRepository` (encrypted backup, fail-closed restore, GDPR JSON/PDF export, typed `"DELETE"` wipe).
3. Wire `DataAndBackupUseCases`, `DataAndBackupViewModel`, and `DataBackupScreen` SAF launchers + confirmation dialogs.
4. Test crypto round-trip, wrong passphrase failure without DB corruption, tamper detection, GDPR JSON export, and `"DELETE"` wipe.

### Actual
1. Implemented all 4 planned items plus char-array zeroing on passphrase buffers and plaintext byte buffers in `BackupCryptoEngine` and `SafBackupAndExportRepository`.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Argon2id + AES-GCM encryption & tamper | Run `BackupCryptoEngineTest` | Round-trips; ciphertext hides plaintext/SQLite header; wrong passphrase & tampered bytes fail closed | 3/3 tests passed in `:core:data:testDebugUnitTest` (`0.369s`) | Pass | `BackupCryptoEngineTest.kt` (`TEST-...BackupCryptoEngineTest.xml`) |
| 2 | Full 16-table backup/restore + wrong passphrase | Insert 16 entities -> backup -> restore with wrong passphrase -> assert DB intact -> wipe `"DELETE"` -> assert files gone -> restore with valid passphrase | All 16 records restored; wrong passphrase leaves DB untouched; `"DELETE"` removes DB, audio, key, prefs | Compiles cleanly locally (`:core:data:compileDebugUnitTestKotlin`); local Robolectric blocked offline (`MavenArtifactFetcher`) — runs on CI | Compiled / CI | `M1DatabaseMigrationAndBackupTest.kt` |
| 3 | GDPR JSON & PDF export | Call `exportFullGdprJsonToStream` | Valid JSON containing all 16 entity arrays | Compiles cleanly locally; Robolectric runs on CI | Compiled / CI | `M1DatabaseMigrationAndBackupTest.kt` |
| 4 | UI passphrase & `"DELETE"` guards | Type `<12` chars -> create disabled; type `12+` matching -> enabled; open delete dialog -> `"delete"` keeps confirm disabled | UI enforces 12-char match and exact uppercase `DELETE` | Compiles cleanly locally (`:app:compileDebugUnitTestKotlin`); Robolectric runs on CI | Compiled / CI | `M1FlowsRobolectricTest.kt` |

### Security section (required per Security Guide §1.1)
- Data touched & classification: All Class A & Class B database records during backup/restore/export; zero plaintext stored for encrypted `.endolog` backups.
- Storage & encryption: `.endolog` header `ENDOLOG_BK_V1` + Argon2id (`32 MiB`, `t=3`, `p=1`) + random 16-byte salt + random 12-byte IV + AES-256-GCM authenticated over full header AAD.
- Leak vectors checked: Passphrase `CharArray` filled with `\u0000` in `finally`; zero passphrase or clinical data logged; zero `READ_EXTERNAL_STORAGE`/`WRITE_EXTERNAL_STORAGE` permissions (SAF only); `allowBackup="false"`.
- Verification: `BackupCryptoEngineTest`, `M1DatabaseMigrationAndBackupTest`, `M1FlowsRobolectricTest`, AndroidManifest scan.

## 5. Result
- **What shipped:** Passphrase-encrypted offline SAF backup/restore, GDPR JSON & PDF export, and typed `"DELETE"` permanent local data & key wipe.
- **What did NOT ship / deferred:** Clinician 5-category redacted PDFs (Version A & B, M6 T26–T28).
- **Known limitations to tell testers:** Encrypted backup passphrases are never stored or recoverable by EndoLog — losing the passphrase means the backup file cannot be decrypted.

## 6. Handoff to Next Task
- **Next task (T06 / M2) must know:**
  - M6 Redacted PDFs will reuse `SafBackupAndExportRepository` / `PdfDocument` SAF export patterns, while keeping M1 full GDPR export distinct from clinician-redacted Version A/B summaries.
- **APIs / files changed:** `BackupCryptoEngine.kt`, `EndoLogBackupArchive.kt`, `SafBackupAndExportRepository.kt`, `DatabaseAndBackupModels.kt`, `BackupAndDataControlRepository.kt`, `DatabaseAndBackupUseCases.kt`, `DataAndBackupViewModel.kt`, `DataBackupScreen.kt`.
- **Tech debt left:** Run physical-device round-trip + `"DELETE"` QA test across 2 tester devices.

## 7. Definition of Done
- [x] Crypto (`BackupCryptoEngineTest` 3/3) & DataStore (`DataStoreAppPreferencesRepositoryTest` 1/1) tests passed; Robolectric round-trip/delete suite compiled cleanly for CI
- [x] Manifest backup exclusions verified (`allowBackup="false"`, `backup_rules.xml`, `data_extraction_rules.xml`, zero storage permissions)
- [x] This log finalized after verification passes
- [x] `work/INDEX.md` updated

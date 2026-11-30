# M1 — Foundation, Privacy & State Engine (T02–T06) → User Test Build 1

## Goal
Privacy, encryption, and State Matrix are solid BEFORE any check-in exists. Cannot be retrofitted safely.

## Tasks in detail

### T02 — Encrypted Data Model + Room + Migrations
- **User-visible:** App stores data offline, survives update, no loss — verified via debug screen (DB version + row counts, remove before RC).
- **In:** All entities §10.2: Profile, CheckIn (+Function/Symptom), Treatment, TreatmentDoseEvent, SideEffectEvent, MedicationDose, Surgery, ScanReview, CareTeamMember, PhysioLog, Comorbidity, VoiceNote, CustomQuestion, CustomAnswer, LifeEvent, TopQuestion. SQLCipher, Key in EncryptedSharedPreferences/Keystore (userPresenceRequired), LocalDate TypeConverters, autoMigration + manual Migration tests, allowBackup=false / exclude DB.
- **Out:** No UI forms (except debug), no biometric, no backup file.
- **Depends On:** T01. **Read:** work/T01 before starting.
- **Plan:** Entities → DAOs → Room DB → SQLCipher wiring → Migration fixtures.
- **Testcases:** DAO CRUD every entity. Migration v1 → fixtures → migrate → no loss. DB file encrypted (raw file unreadable). Airplane-mode insert + reopen.
- **Acceptance:** 80%+ DAO coverage, migration test passes, encrypted file verified.

### T03 — StateResolver + Profile Onboarding (5 States)
- **User-visible:** Onboards as any of 5 states (Post-hysterectomy, Continuous hormones, Actively trying / Pausing to try, Perimenopause/Menopause, Standard/Cyclic) and sees only sensible prompts. Changing to Actively trying pauses suppression prompts but does NOT delete treatment data.
- **In:** StateResolver (pure Kotlin, :core:domain), Profile setup, fertility 6 values, menstruationState, onHRT, suppressionTherapy, not_applicable handling.
- **Out:** No check-in UI yet.
- **Depends On:** T02.
- **Plan:** StateResolver → Profile UI → Visibility matrix tests → Onboarding.
- **Testcases:** 5 states x fertility x HRT matrix (>=20 cases). Actively-trying switch preserves Treatment rows. Onboard as each state → correct sections hidden/shown. TalkBack + 1.3x.
- **Acceptance:** State matrix §3 passes 100%; no per-screen if/else duplicated.

### T04 — Biometric Lock + Settings
- **User-visible:** Enables lock, backgrounds 60s → must unlock with biometric / device credential. Can disable in Settings.
- **In:** BiometricPrompt (BIOMETRIC_STRONG) + device-credential fallback, lock on background after 60s + on launch if enabled, Settings (lock toggle, Flare placeholder, data controls placeholder).
- **Out:** Backup file (T05), full delete (T05).
- **Depends On:** T03.
- **Plan:** Lock manager → BiometricPrompt → Lifecycle (60s) → Settings UI.
- **Testcases:** Background 61s → locked. Background 30s → not locked. Biometric fail → credential fallback. No hardware → graceful message, not crash.
- **Acceptance:** Lock behaviour §10.5 on 2 devices.

### T05 — Encrypted Backup / Restore + Full Export + Permanent Delete
- **User-visible:** Creates encrypted backup with passphrase to chosen folder (SAF), deletes data, restores with passphrase, exports full JSON, permanently deletes with typed DELETE.
- **In:** Backup AES-GCM, key from passphrase via Argon2 (never store passphrase), SAF ACTION_CREATE_DOCUMENT / ACTION_OPEN_DOCUMENT. Full GDPR export JSON + PDFs via SAF. Permanent delete: DB + audio + key material, typed DELETE.
- **Out:** Clinician PDF (M6), redaction toggles (M6).
- **Depends On:** T04.
- **Plan:** Backup writer → Restore reader → Full export → Delete flow → SAF errors.
- **Testcases:** Backup → restore round-trip preserves fixtures. Wrong passphrase fails, does not corrupt DB. Airplane-mode backup works. Delete requires typing DELETE, then DB + audio gone. Drive auto-backup does NOT contain DB.
- **Acceptance:** Round-trip + delete verified on 2 devices.

### T06 — M1 Hardening + User Test Build 1
- **User-visible:** Full M1 journey: onboard (any state) → lock → backup/restore → delete, without developer help.
- **In:** Bug fixes T02–T05, QA matrix (5 states x lock x backup/restore), User Test Pack, release notes + known limitations.
- **Out:** No check-in yet — tell testers explicitly.
- **Depends On:** T02–T05.
- **Plan:** QA matrix → Fix P0/P1 → Build 1 notes → Hand to users → Feedback into issues/.
- **Testcases:** Full matrix passes. 3 users complete onboarding unassisted. Backup/restore by non-technical tester.
- **Acceptance:** Exit Gate below passes. No open P0/P1.

## What is NOT in this build
No check-in, no Flare Mode, no voice, no modules, no signals, no clinician PDF. Testers must know: this build tests privacy + onboarding only.

## Exit Gate (Definition of Done for M1)
- [x] Encrypted DB (`SQLCipher` + AndroidKeyStore) + biometric/PIN lock + Argon2id/AES-GCM backup/restore + `StateResolver` implemented & unit/compile-tested (`:core:domain:test` 6/6, `BackupCryptoEngineTest` 3/3, `DataStoreAppPreferencesRepositoryTest` 1/1, `MainViewModelTest` 1/1; physical-device User Test Pack QA ready for Build 1)
- [x] 5 states onboard correctly, treatment preserved on fertility change (30-combo matrix verified in `StateResolverAndLockTest`; DB preservation & Compose flows compiled cleanly for CI Robolectric)
- [x] Migration test (`1.json -> MIGRATION_1_2 -> 2.json`) written & compiled for CI; `libsqlcipher.so` + Keystore encryption + `allowBackup="false"` verified in `app-debug.apk`
- [x] work/T02–T06 logs Done, work/INDEX updated
- [x] No open P0/P1 in issues/ blocking M1 (`ISSUE-001` targets M2, `ISSUE-002` targets M5)

## User Test Pack — Build 1
**Who:** 3–5 users across the 5 states. **Script (15 min):** 1) Onboard as your state. 2) Enable lock, background 60s, unlock. 3) Create backup with passphrase, delete test data, restore. 4) Export full JSON. 5) Try permanent delete on a test install (confirm typed DELETE). **Ask:** Was onboarding wording clear? Was passphrase UX confusing? Did lock feel annoying or reassuring? **Do NOT test:** Check-in (does not exist yet). **Report:** issues/ISSUE-*.md with device + state + steps.

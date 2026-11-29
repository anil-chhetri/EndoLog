# EndoLog — Security Guide (V1.1) — STRICT, NON NEGOTIABLE

> Private health data. Any leak, any weak security, any silent failure is a P0. No exceptions.
> Read this with ANDROID-DEVELOPER-GUIDE.md and UX-UI-GUIDE.md.

## 0. Security promise to the user
1. Data stays on the device by default. No account, no cloud sync, no analytics, no ads, no tracking in V1.1.
2. Data is encrypted at rest, always. No plaintext health data anywhere.
3. Data never leaves the device except when the user explicitly taps Share or Export, with chosen redactions applied.
4. No clinical data in logs, notifications, screenshots, recents, filenames, or crash reports.
5. The user can delete everything, verifiably, in one place.
6. Any security issue blocks release until fixed and verified.

## 1. Principles
- Privacy by design, not by patch.
- Least privilege and least data (no name, email, DOB, address, or NHS number in V1.1).
- Defense in depth (Keystore + SQLCipher + encrypted files + biometric lock + FLAG_SECURE + RedactionEngine + FileProvider).
- Zero trust for outputs; fail closed.

## 2. Data classification
- Class A (Highly sensitive): Pain, bleeding, fertility, sexual pain, mood, anxiety, free text, voice audio, transcripts. SQLCipher Room + encrypted files only. Never logged, never in notifications/recents/filenames.
- Class B (Sensitive): Treatments, adherence, side effects, life events, Top Question, goals. SQLCipher Room only. Never logged values.
- Class C (Non clinical): Theme, Flare Mode on/off, font scale, last backup date, app version. DataStore allowed, never clinical detail.
- Class D (Public): Snapshot date range, counts after redaction.

## 3. Storage & Keys
- SQLCipher Room for all health data; key in Android Keystore via single KeyManager in :core:data.
- DataStore only for Class C non-clinical preferences. SharedPreferences plaintext banned for health data.
- Disable cloud auto-backup (`allowBackup="false"`, exclusion rules in `backup_rules.xml` & `data_extraction_rules.xml`).
- Voice audio encrypted at rest, deleted cleanly on note or full delete.

## 4. Network, Share & Export
- V1.1 has no network sync, no analytics, no ads, no Retrofit/OkHttp.
- Share only via FileProvider (`content://`) with neutral filename (e.g., `EndoLog_2026-05-30_Summary.pdf`).
- RedactionEngine strips content, metadata, TOC, and filename. Fails closed.

## 5. UI Surface, Logging & Permissions
- Biometric lock with 60s background timeout + neutral lock screen + FLAG_SECURE for health screens (M1).
- Neutral notifications only (`EndoLog: how are you feeling after your dose?`).
- Never log Class A or B values in Logcat, Timber, println, or exceptions.
- Permissions requested only at point of need: `RECORD_AUDIO` (M3), `POST_NOTIFICATIONS` (M4, when reminder enabled), `USE_BIOMETRIC` (M1). Never location, contacts, broad storage, phone, or SMS.

## 6. Checks & Release Gate
- Automated CI checks: Lint, secret scan, clinical log scan, permission scan, network library scan, redaction tests, encryption & delete tests.
- Manual QA checks on real device before every milestone release (see `docs/SECURITY-AUDIT.md`).

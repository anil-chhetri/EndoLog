# EndoLog — Security Guide (V1.1) — STRICT, NON NEGOTIABLE

> Private health data. Any leak, any weak security, any silent failure is a P0. No exceptions.
> Read this with DEVELOPER_GUIDE.md and UX_UI_GUIDE.md. Developer guide says HOW to build. UX guide says HOW it feels. This guide says HOW IT STAYS SAFE.
> Rule: If you are unsure whether something is safe, stop. Open a security issue in issues/ and do not ship it. Security is not a trade off for speed or convenience.

## 0. Security promise to the user

EndoLog stores the most private health data a person has: pain, bleeding, fertility, mood, anxiety, sexual pain, treatments, voice notes, free text.
Our promise:
1. Data stays on the device by default. No account, no cloud sync, no analytics, no ads, no tracking in V1.1.
2. Data is encrypted at rest, always. No plaintext health data anywhere.
3. Data never leaves the device except when the user explicitly taps Share or Export, and then only the exact snapshot they reviewed in Export Prep, with their chosen redactions applied.
4. No clinical data in logs, notifications, screenshots, recents, filenames, or crash reports.
5. The user can delete everything, verifiably, in one place.
6. Any security issue found, in code, in testing, or in review, blocks release until fixed and verified.

If a feature cannot meet this promise, it does not ship. No TODO for security. No partial encryption. No later.

## 1. Principles

### 1.1 Privacy by design, not by patch
Security is designed in at task start, not added in hardening. Every task log must include a Security section: what data it touches, where it is stored, how it is encrypted, what could leak, and how it was tested. A task without a Security section is not Done.

### 1.2 Least privilege and least data
- Collect only what V1.1 needs. No name, no email, no DOB, no address, no NHS number in V1.1. Ever.
- Ask for only the permissions V1.1 needs: microphone for voice notes only when recording, biometric for lock only. No contacts, no location, no storage broad access, no phone state.
- Code can only access what it needs. Repositories expose only what the UseCase needs. UI never touches Room or files directly.
- Keep retention minimal. No hidden copies, no caches that outlive the data, no temp files that survive export.

### 1.3 Defense in depth
No single layer is trusted alone. We use: Keystore plus SQLCipher plus DataStore encrypted plus file encryption plus biometric lock plus UI leak controls plus redaction plus share controls. If one layer fails, the next still protects the user.

### 1.4 Zero trust for outputs
Every output is untrusted until checked: logs, notifications, screenshots, share sheet, export PDF, backup file, crash report, clipboard, TalkBack, recent apps thumbnail. Assume each output could be seen by someone else. Check it.

### 1.5 Fail closed
If encryption fails, if key is missing, if biometric fails, if redaction fails, if backup passphrase is wrong, the app fails closed: it does not save plaintext, does not show data, does not export, does not share. It shows a plain language error and a safe path: Try again, or contact support without sending health data.

### 1.6 No security through obscurity
Do not hide data in a weird folder and call it secure. Do not rename a field and call it redacted. Security must be real encryption, real redaction, real access control, verified by tests.

## 2. Threat model: who we protect against, and what we assume

### 2.1 Attackers and situations we must handle
1. Lost or stolen phone, locked or unlocked, with a stranger, family member, or colleague picking it up.
2. Shoulder surfing, over the shoulder in clinic, bus, home, or work.
3. Someone with brief access to an unlocked phone, e.g. child, partner, coworker, who opens the app or checks notifications.
4. Someone who gets a shared PDF, a backup file, or a screenshot the user sent, and tries to infer hidden categories.
5. Someone who reads a notification on a lock screen, or sees app content in recent apps.
6. A malicious or compromised library, SDK, or dependency that tries to read data or exfiltrate logs.
7. A bug that writes health data to a log, a cache, a temp file, or a filename.
8. A user who accidentally shares the wrong export, or shares with redaction off, and needs to understand what happened.
9. A backup restored on a different device by someone who knows the passphrase, or who tries without it.
10. A forensic style read of device storage after app uninstall, if backup or cache was left behind.

### 2.2 What we do NOT promise in V1.1
- We do not protect against a fully compromised device with root plus a keylogger plus the user entering their passphrase. We still reduce risk: no plaintext, no cloud, no logs.
- We do not protect against a user who willingly shares an unredacted export. We make the risk visible in Export Prep and make the safe choice the easy choice.
- We do not claim HIPAA or NHS certification in V1.1. We follow privacy by design, UK GDPR principles, and data minimisation, and we document what we do so a future audit can verify it.

### 2.3 Assets to protect
- Check-ins: pain, locations, function, quality, pattern, fatigue, bleeding, GI, bladder, sleep, mood, tags, custom questions, Rotating Prompt answers, free text, voice transcripts, audio files.
- Treatments and adherence: drug name, dose, start, stop, adherence, side effects, and any overlap notes.
- Goals and Top Question, life events, care team names, and any free text that may contain names or identifiers.
- Derived data: baseline, flare history, triggers, insights, export PDFs, backup files.
- Metadata: filenames, dates, counts, and any string that could reveal a hidden category, e.g. a filename that says mood or fertility.

## 3. Data classification

| Class | Examples | Storage rule | Log rule | UI rule |
| --- | --- | --- | --- | --- |
| Class A, Highly sensitive | Pain, bleeding, fertility, sexual pain, mood, anxiety, free text, voice audio, transcripts | SQLCipher Room plus encrypted files, never plaintext | Never log, never in crash report | Never in notification, recents, lock screen, or share filename |
| Class B, Sensitive | Treatments, adherence, side effects, life events, Top Question, goals | SQLCipher Room, never plaintext | Never log values, only counts or IDs | Never in notification, show only inside app after unlock |
| Class C, Non clinical | Theme, Flare Mode on or off, font scale, last backup date, app version, has data true or false | Encrypted DataStore where possible, never health values | May log category only, never value | May show in Settings, never clinical detail |
| Class D, Public | Export snapshot date range, counts after redaction, e.g. Based on 22 logged days | Only in generated PDF the user chose to share | May log counts only | May show in Export Prep preview and in PDF |

Rule: If you are unsure which class data is, treat it as Class A. Ask in issues/ if needed.

## 4. Storage: encrypted at rest, always

### 4.1 Database
- Use Room plus SQLCipher for all health data. No plain Room database for health data. No second plaintext database for convenience.
- Key: generated once, stored in Android Keystore, never in code, never in DataStore, never in SharedPreferences, never in a file, never in a log.
- Key handling: use a single KeyManager in :core:data. No other file creates or reads a key. Key is not exported, not backed up in plaintext, not logged.
- Migrations: every migration must preserve encryption. Test migration from V1 to V2 with encrypted data, not empty data. A migration that drops encryption is a P0.
- No plaintext backup of the database. Backup is an encrypted export, see Section 9.

### 4.2 DataStore and Preferences
- Use Encrypted DataStore or encrypted file for settings that touch health, e.g. has data, last logged date, Top Question present true or false. Never store Top Question text, drug names, or any Class A or B value in DataStore or SharedPreferences.
- SharedPreferences plaintext is banned for any health data. If you see SharedPreferences with health data, it is a P0.
- No health data in saved state, Bundle, Intent extras, or ViewModel SavedStateHandle beyond an ID. Pass IDs, not objects, across screens. IDs are opaque, not names.

### 4.3 Files and audio
- Voice notes: encrypt audio files at rest. Store as encrypted blobs with a reference ID in Room, not as plain .m4a files in a public folder.
- Temp files: encrypt, use app private storage only, delete on success and on failure. No temp file may survive a save, export, or app kill.
- Caches: no health data in cache. If a cache must hold a preview, encrypt it and clear it on lock and on logout and on delete.
- External storage: never write health data to external storage, Downloads, or a public folder except the exact PDF the user explicitly chose to share, via FileProvider, with a neutral filename.
- Delete: deleting a check-in must delete its audio, its temp files, and its cache entries. Deleting all data must delete Room DB, key material, DataStore, files, audio, backups metadata, and caches. Verify with a test that no file remains.

### 4.4 Keys and secrets
- No hardcoded keys, passwords, salts, or API keys in code, in resources, in BuildConfig, or in git history. If a secret is in git, rotate it and treat it as leaked.
- No key in logs, no key in crash reports, no key in screenshots of code.
- Keystore: use StrongBox where available, fallback to TEE. Key requires biometric or device credential for use where possible, with timeout aligned to 60 second lock.
- Passphrase for backup: user chosen, never stored, never logged, never sent. If forgotten, backup is unrecoverable. Say this plainly in UI.

## 5. In transit and sharing: nothing leaves unless user taps Share

### 5.1 Network
- V1.1 has no network sync, no analytics, no crash reporting with health data, no ads SDK, no remote config that could exfiltrate data.
- If a future version adds network, it must use TLS 1.2 plus, certificate pinning, no health data in URL, no health data in headers, and explicit user consent per sync. Do not add network in V1.1 to save time.
- No data in URLs, no data in deep links, no data in Intent URIs. Pass IDs only.
- No web view with health data. No JS bridge with health data.

### 5.2 Share and export
- Share only via system share sheet plus FileProvider, with a neutral filename, e.g. EndoLog_2026-05-30_Summary.pdf. Never include name, DOB, drug name, or category in filename.
- Export PDF is a snapshot: Snapshot: 1 Mar to 30 May 2026, generated 29 Nov 2026. Later edits do not change it. State this in UI.
- Redaction must be applied to content plus metadata plus filename plus table of contents, and verified by RedactionEngine tests. Redaction is not blur, not white text on white, not hidden layer that can be copied. It is removal.
- Before Share, show a preview with exact counts: what is included, what is hidden, e.g. 3 categories hidden. If redaction toggles are all off, show a clear warning: No categories hidden, all included data will be in this PDF.
- Clipboard: never auto copy health data. If user taps Copy, copy only the exact text they chose, show Copied, and clear clipboard after 60 seconds where possible. Never copy a full export to clipboard.
- Screenshot: warn in Export Prep that a screenshot of the preview is not redacted by the app. Suggest using Generate PDF with redactions, not a screenshot.


## 6. UI and device surface: stop leaks you can see

### 6.1 Lock and timeout
- Biometric lock: optional but strongly encouraged. Offer at first launch with plain explainer, not a forced setup.
- Auto lock after 60 seconds in background. On resume after 60 seconds, require biometric or device credential before showing any health data.
- Lock screen must show only a neutral placeholder, e.g. EndoLog is locked, plus Unlock button. No pain, no date, no preview, no last logged text on the lock screen inside the app.
- If biometric fails 3 times, fall back to device credential, not to an open app. Never bypass lock with a back button or a deep link.
- Lock must apply to every screen, including Export, Insights, Timeline, and Settings. Test: lock, then try deep link to export, it must still ask for unlock.

### 6.2 Notifications, recents, screenshots
- Notifications: neutral only. Use EndoLog: how are you feeling after your dose. Never drug name, dose, pain score, mood, or any Class A or B value. Test with lock screen on, notification must reveal nothing.
- Recents: set FLAG_SECURE on all screens that show health data, so recent apps thumbnail is blank. Test on real device, not emulator only.
- Screenshots: FLAG_SECURE also blocks screenshots in app. If user needs to share, they use Export PDF, not a screenshot. Explain this in Export Prep.
- Screen recording: same FLAG_SECURE rule. If a screen must allow recording for accessibility, it must not show health data.
- TalkBack and accessibility: TalkBack must not read health data on the lock screen, and must not read hidden redacted categories in Export Prep. Test with TalkBack on, lock screen, and Export Prep with a toggle off.
- Clipboard and autofill: disable autofill for health fields, disable clipboard for health fields where possible. Never autofill a drug name or Top Question from another app.

### 6.3 Shoulder surfing and Flare Mode
- Flare Mode is not only low glare, it is also low exposure. In Flare Mode, show less detail by default, larger targets, fewer cards. Do not show full free text in a list view.
- Detail is one tap away, not visible in a list. Timeline shows a one line summary, not full notes, until tapped.
- In clinic mode, user can use Export Prep preview to show only what they choose, and can hide categories before generating. That is a safety feature, not a nice to have.

## 7. Logging, crash, and diagnostics: never log health data

### 7.1 Logging rules, absolute
- Never log Class A or B values. Never log pain, bleeding, fertility, mood, anxiety, sexual pain, drug name, dose, Top Question text, free text, voice transcript, or any part of it.
- Allowed in logs: event category only, e.g. checkin_saved, export_generated, redaction_applied, plus counts, plus opaque IDs, plus duration. Example allowed: checkin_saved, id=abc123, partial=true. Example banned: checkin_saved, pain=7, mood=anxious.
- No health data in Timber, Logcat, println, or any debug log, even in debug builds. Debug builds must use the same redaction as release.
- No health data in exception messages, stack traces, or crash reports. Wrap exceptions and strip values before reporting.
- No health data in analytics, even if analytics is added later. Analytics is off in V1.1. If added, it must be opt in, aggregate only, and never contain health values.
- Before every PR, run: grep for log calls with health field names, check for println, check for Log.d, check for Timber with variables. See Section 11 checks.

### 7.2 Crash and support
- Crash reports: only app version, device model, OS version, and stack trace with values stripped. No check-in, no export, no Top Question, no drug name.
- Support: user must never be asked to send health data to support. Support flow must say: Do not send screenshots of check-ins or exports. Send only app version and error text.
- Screenshots in issues/: never include real health data in a screenshot in issues/. Use fixture data, e.g. Pain 6, Test User, and blur or crop any real data. If a screenshot with real data is posted, delete it and rotate any exposed secret.

## 8. Code, dependencies, and permissions

### 8.1 Code rules
- No reflection to bypass access, no dynamic code loading, no JS bridge, no WebView with health data.
- No hardcoded secrets, no API keys, no test keys in release.
- No use of insecure storage: no plain SharedPreferences, no plain files, no plain SQLite, no external storage for health data.
- No use of insecure crypto: no MD5, no SHA1 for passwords, no ECB, no hard coded IV, no custom crypto. Use Android Keystore plus SQLCipher plus Encrypted DataStore only.
- Input validation: all inputs validated, length limited, e.g. Top Question max 120, life event title max 120, free text max 5000, no script, no HTML, no file path injection. Validate on save, not only in UI.
- Output encoding: PDF generation must escape user input, no HTML injection, no file path traversal. Filenames are generated by the app, never from user input.
- No TODO for security. No FIXME for encryption. If you write a security TODO, open a P0 issue in issues/ and do not merge.

### 8.2 Dependencies and supply chain
- Keep dependencies minimal. Every new dependency needs a review: what does it do, does it need network, does it log, does it collect data, is it maintained. Add it to DEVELOPER_GUIDE reuse table and to SECURITY_GUIDE dependency list in your PR.
- Banned in V1.1: analytics SDKs, ads SDKs, crash SDKs that send full logs, social SDKs, any SDK that sends data off device without explicit user consent.
- Update dependencies monthly. Check for known CVEs. If a dependency has a critical CVE that touches storage, crypto, or PDF, update within 24 hours or remove it.
- Lock versions. No dynamic versions, no latest.release. Use version catalog and check lockfile in PR.
- Build: release build must have R8, minify, and no debug logs. Verify release build has no Logcat health data and no debuggable true.

### 8.3 Permissions
- Request only: microphone when recording voice note, biometric for lock. Request at time of use, with a plain explainer, not at launch.
- Never request: contacts, location, storage broad access, phone, SMS, calendar. If a library requests one, remove the library or strip the permission in manifest.
- Manifest review in every PR: list every permission and why. If a new permission appears, it must have a security issue and a user visible explainer.

## 9. Backup and restore: encrypted, user controlled, recoverable only with passphrase

- Backup is an encrypted file, created only when user taps Create backup, with a passphrase they choose.
- Backup contains encrypted Room data plus encrypted audio references, with a manifest that lists what is included, e.g. check-ins, treatments, settings, but no health values in manifest.
- Passphrase: minimum 12 characters, strength hint, never stored, never logged, never sent. If forgotten, backup is unrecoverable. Say this plainly before creating backup.
- Restore: requires passphrase, verifies integrity, checks version, and asks for confirm before overwriting current data. Restore never merges silently. Show what will be replaced.
- Backup file: neutral filename, e.g. EndoLog_Backup_2026-11-29.enc, never name, DOB, or category. Share via FileProvider only when user taps Share backup.
- Backup storage: user chooses where to store backup, e.g. their own drive or device. App does not upload it. App does not keep a copy after share unless user explicitly saves it in app private storage, encrypted.
- Delete backup: deleting app data must delete local backup metadata and offer to delete local backup file. User is told to delete any copies they shared elsewhere, as app cannot delete those.

## 10. Redaction: the last line before sharing

- RedactionEngine is the single source of truth for redaction. No screen, no export, no PDF code may implement its own redaction.
- Redaction must apply to: content, headers, footers, table of contents, metadata, filenames, chart labels, and any derived counts that could reveal a hidden category. If a count would reveal a hidden category, e.g. 3 mood entries, it must be removed or aggregated.
- Test redaction with all toggles off: generated PDF must contain zero strings from hidden categories, zero drug names if treatments hidden, zero mood words if mood hidden, and no filename leak. Test with all toggles on: PDF must contain expected data.
- Test redaction with edge inputs: free text that mentions a hidden category, voice transcript that mentions it, Top Question that mentions it. Redaction must catch free text and transcript, not only structured fields.
- If RedactionEngine fails, fail closed: do not generate PDF, show error, do not offer an unredacted fallback. Log only category, never value.
- After generate, user can view PDF before sharing. Viewing must not create a second unredacted copy.

## 11. Checks that surface any security issue: automated plus manual

This is the core of this guide. Every check below must pass before a task is Done, before a milestone is released, and before a release build ships. If any check fails, open a security issue in issues/ and block release.

### 11.1 Automated checks, run in CI and in PR
1. Static analysis: Android Lint plus Detekt plus dependency vulnerability scan. No high severity, no plaintext storage, no hardcoded secret.
2. Secret scan: grep for API key, password, secret, private key, and for hardcoded SQLCipher key. Fail on match.
3. Log scan: grep for Log., Timber., println, and for health field names in log calls: pain, bleeding, mood, fertility, drug, dose, TopQuestion, freeText, transcript. Fail on match.
4. Permission scan: list manifest permissions, fail if a new permission appears without a security issue link.
5. Storage scan: grep for SharedPreferences, openFileOutput without encryption, plain Room without SQLCipher, external storage writes. Fail on match for health data paths.
6. Network scan: grep for HttpURLConnection, OkHttp, Retrofit, WebView. In V1.1, fail if any network call touches health data.
7. Dependency scan: check for known CVEs, fail on critical CVE, warn on high.
8. Redaction tests: all toggles off must produce zero redacted strings. All toggles on must produce expected data. Free text and transcript redaction tests must pass.
9. Encryption tests: DB file must not be readable without key, DataStore must not contain plaintext health values, audio file must not be playable without decryption.
10. Migration tests: encrypted data survives migration, no plaintext copy left after migration.
11. Delete tests: delete check-in deletes audio plus temp plus cache, delete all deletes DB plus key plus DataStore plus files plus cache, verified by file listing after delete.
12. Lock tests: lock after 60 seconds, lock blocks deep link, lock shows neutral placeholder, biometric fallback works.

### 11.2 Manual checks, run on a real device before every milestone build
1. Lost phone test: lock phone, try to open app from recents, try notification, try deep link. Must require unlock, must show no health data.
2. Shoulder surfing test: open Timeline and Insights in a bright room, from 1 meter away, can you read full free text or drug names without tapping. If yes, fail.
3. Notification test: trigger a reminder, lock phone, read lock screen notification. Must be neutral, no clinical data.
4. Recents test: open app, press Home, open recents. Thumbnail must be blank due to FLAG_SECURE.
5. Screenshot test: try screenshot in app. Must be blocked. Try screenshot of Export Prep preview, must be blocked or must warn.
6. Export test: generate PDF with one toggle off, open PDF, search for hidden strings, check metadata, check filename. Must contain zero hidden strings.
7. Share test: share PDF, check share sheet filename, check that no second copy is left in Downloads or cache.
8. Backup test: create backup, try restore with wrong passphrase, must fail closed. Try restore with correct passphrase, must ask for confirm before overwrite.
9. Log test: run app, do check-in, export, backup, then pull Logcat. Search for pain, mood, drug, Top Question, transcript. Must contain zero values.
10. Airplane test: check-in, voice, export, backup all work offline, no network call, no silent upload.
11. TalkBack test: TalkBack on, lock screen, Export Prep with toggle off. Must not read hidden categories or health data on lock screen.
12. Delete test: delete all data, verify app shows empty state, verify no files remain in app private storage, verify key is gone.

### 11.3 How to surface a security issue
- Open an issue in issues/ with template: Title [SECURITY] plus short title, Severity P0 or P1 or P2, Found in task or build, Data class affected, Repro steps, Expected safe behaviour, Actual behaviour, Logs with values stripped, Screenshot with fixture data only, Fix, Verification test.
- Severity: P0 means leak, plaintext storage, bypass lock, redaction bypass, export leak, key leak. Blocks release, fix within 24 hours, verify with test. P1 means weak security that could lead to leak, e.g. missing FLAG_SECURE, missing lock on deep link, log with category plus count that could reveal pattern. Fix before milestone. P2 means hardening, e.g. missing permission explainer, weak passphrase hint. Fix before release.
- Do not post real health data in the issue. Use fixture data. If real data was leaked in an issue, delete it, rotate secrets, and note it in the issue.
- Every security issue must have: a fix PR, a regression test that would have caught it, and a verification step in the work/ log. A fix without a test is not Done.
- Security issues are never closed as wont fix without Tech Lead plus PM plus a written risk note in issues/, and never for P0.

## 12. Incident response: if a leak happens

1. Stop: stop the release, stop the share, do not delete evidence.
2. Contain: revoke secret if leaked, block the export path if redaction failed, tell user to delete any shared PDF or backup copy they sent.
3. Assess: what data, what class, how many users, how was it exposed, for how long, via which path. Use logs with values stripped, not real data.
4. Fix: fix code, add regression test, run full Section 11 checks, verify on real device.
5. Communicate: tell affected users in plain language, what happened, what data, what to do, e.g. delete shared PDF, change backup passphrase, delete backup copy. Do not hide it, do not minimise it.
6. Learn: add a new check to Section 11 so it cannot happen again, update this guide in the same PR, log it in work/ and issues/.

## 13. Release gate: no release without these

- All Section 11 automated checks pass, with evidence in CI.
- All Section 11 manual checks pass on a real device, with results in work/ log for the hardening task.
- No open P0 or P1 security issues. No open security TODO.
- Dependency scan clean for critical CVEs.
- Manifest permissions reviewed, with reasons in PR.
- Release build verified: debuggable false, R8 on, no Logcat health data, FLAG_SECURE on, lock after 60 seconds works, redaction tests pass.
- README and SECURITY_GUIDE updated if a new data class, permission, or dependency was added.

## 14. Do and Do Not, for every developer

Do:
- Encrypt at rest, always, with SQLCipher plus Keystore, Encrypted DataStore, encrypted audio and temp files.
- Pass IDs, not objects, across screens. Pass IDs, not health values, in logs and Intents.
- Fail closed. If encryption, redaction, or lock fails, do not save plaintext, do not export, do not show data.
- Use RedactionEngine for every export, including metadata and filename. Verify with a test.
- Set FLAG_SECURE, neutral notifications, neutral filenames, neutral lock screen.
- Delete everything on delete, including audio, temp, cache, key, and DataStore. Verify with a test.
- Open a security issue for any doubt, and block release for P0.

Do Not:
- Do not store health data in SharedPreferences, plain files, plain SQLite, external storage, logs, or crash reports.
- Do not log health values, even in debug. Do not put health data in exception messages.
- Do not hardcode keys, passwords, salts, or API keys. Do not put secrets in git.
- Do not add analytics, ads, cloud sync, or network calls with health data in V1.1.
- Do not use MD5, SHA1 for passwords, ECB, hard coded IV, or custom crypto.
- Do not request contacts, location, storage broad access, phone, or SMS.
- Do not implement your own redaction, your own crypto, or your own key storage.
- Do not share health data via clipboard, URL, deep link, or screenshot. Use Export PDF via FileProvider only.
- Do not close a security issue without a fix plus a regression test plus verification.

---
Guide owner: Tech Lead plus PM. Update this guide in your PR when you add a data class, permission, dependency, or export path. Note the guide change in your work/ log Handoff.

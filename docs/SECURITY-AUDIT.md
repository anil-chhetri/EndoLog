# EndoLog — Security Audit (run before every milestone release)

## How to run
Run on a real device, with a release build, with fixture data plus one real style edge case, e.g. free text that mentions a hidden category.
Log results in work/ log for the hardening task, plus issues/ for any P0 or P1.

## Automated, from CI
- [ ] Lint plus Detekt, no high severity
- [ ] Secret scan, no match
- [ ] Log scan, no health field names in log calls
- [ ] Permission scan, no new permission without issue link
- [ ] Storage scan, no plain storage for health paths
- [ ] Network scan, no network with health data
- [ ] Dependency scan, no critical CVE
- [ ] Redaction tests, all toggles off zero hidden strings
- [ ] Encryption tests, DB and audio not readable without key
- [ ] Migration tests, encryption preserved
- [ ] Delete tests, no files remain
- [ ] Lock tests, lock after 60 seconds, lock blocks deep link

## Manual, on real device
- [ ] Lost phone: recents, notification, deep link all require unlock, no health data shown
- [ ] Shoulder surfing: Timeline and Insights from 1 meter, no full free text or drug names without tap
- [ ] Notification: lock screen notification neutral, no clinical data
- [ ] Recents: thumbnail blank due to FLAG_SECURE
- [ ] Screenshot: blocked in app, Export Prep warns about screenshot of preview
- [ ] Export: PDF with one toggle off, search for hidden strings, check metadata and filename, zero hidden strings
- [ ] Share: share sheet filename neutral, no second copy in Downloads or cache
- [ ] Backup: wrong passphrase fails closed, correct passphrase asks confirm before overwrite
- [ ] Logcat: run check-in, export, backup, pull Logcat, search pain, mood, drug, Top Question, transcript, zero values
- [ ] Airplane: check-in, voice, export, backup work offline, no network call
- [ ] TalkBack: lock screen and Export Prep with toggle off, no hidden categories read aloud
- [ ] Delete: delete all, app shows empty state, no files in private storage, key gone

## Release gate
- No open P0 or P1, no security TODO, dependency scan clean for critical, manifest reviewed, release build debuggable false, R8 on, FLAG_SECURE on, lock works, redaction tests pass.
- If any item fails, open a security issue with template in `issues/SECURITY_ISSUE_TEMPLATE.md` and block release.

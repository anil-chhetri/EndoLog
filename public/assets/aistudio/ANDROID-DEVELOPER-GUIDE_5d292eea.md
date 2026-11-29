# EndoLog — Android + Kotlin Developer Guide (V1.1)

> Read this before your first task. Then read it again before every task, with your milestone file and the work/ logs for your Depends On tasks.
> This guide is the single source of truth for how we write code. If this guide and a task disagree, stop and open an issue in issues/. Do not invent your own pattern.

## 0. How this guide connects to tasks

Every task in tasks/TASK_BREAKDOWN.md and milestones/ follows this guide. The task tells you WHAT to build. This guide tells you HOW to build it so all developers stay in sync.

Task workflow, always:
1. Read work/ logs for Depends On tasks + your milestone file + this guide section for your area.
2. Copy work/TEMPLATE.md to work/Txx-*.md. Fill Dependency Read + Assumptions before coding.
3. Build using the patterns in this guide. Reuse, do not duplicate.
4. Test using Section 9. Log testcases with evidence in your work/ log.
5. Open issues/ for bugs or decisions. Open PR with checklist in Section 11.
6. Update work/INDEX.md. Task is Done only when log + tests + PR checklist pass.

If you are about to copy paste a block from another screen, stop. That block belongs in a shared module. See Section 3.

## 1. Environment setup (do once, verify before T01)

- Android Studio: latest stable. Kotlin 2.x. AGP: latest stable.
- SDK: minSdk 26, targetSdk = latest Play-required at build time, compileSdk = targetSdk. Do not lower minSdk without PM + issue.
- JDK: version required by AGP (check AGP release notes). Use the same JDK for CI and local builds.
- Emulators: 1 phone API 26 (min), 1 phone API latest (target), 1 tablet if available. Test TalkBack on a physical device at least once per milestone.
- Required checks: Build passes, unit tests pass, lint passes, Accessibility Scanner installed.
- Do NOT add network libraries (Retrofit / OkHttp) without review. Lint must fail builds that add them without approval. V1 has no network except optional encrypted backup (M1).

## 2. Architecture: MVVM + Clean Architecture

One direction only. Never skip a layer.

```
UI (Compose screen + ViewModel)
  -> UseCase (in :core:domain, pure logic + orchestration)
    -> Repository (interface in :core:domain, impl in :core:data)
      -> Room DAO / DataStore (in :core:data only)
```

Rules:
- UI never calls DAO, Room, SQLCipher, or File I/O directly. UI calls ViewModel only.
- ViewModel never calls DAO directly. ViewModel calls UseCase only.
- UseCase never imports android.* (except for pure Kotlin types that are unavoidable and approved). Signal engine, StateResolver, RedFlagEvaluator, adherence live in :core:domain with zero Android dependencies.
- Repository interface lives in :core:domain. Implementation lives in :core:data.
- No business logic in Composables. Composables render state and emit events. Logic lives in ViewModel / UseCase / Domain.
- No hidden now. Every date/time decision takes a clock as a parameter. Example: fun evaluate(checkIns, clock: Clock). Tests pass a fake clock. Production passes Clock.systemDefaultZone(). This is mandatory for baseline, flare, treatment response, and recurrence.
- Single Activity + Jetpack Navigation / Compose Navigation. No second Activity without PM approval + issue.

Module split (keep simple for V1):
- :app — UI + DI + Navigation
- :core:data — Room + repositories impl + SQLCipher + SAF file helpers
- :core:domain — UseCases + pure logic + repository interfaces + models
- :feature:checkin / :feature:export — only if team > 3. Otherwise keep features in :app with clear package separation. Do not create a new module per screen.

Dependency rules:
- :app may depend on :core:domain and :core:data.
- :core:data may depend on :core:domain.
- :core:domain depends on nothing Android, nothing Room, nothing Hilt.
- :feature:* may depend on :core:domain, never on another :feature:* directly. Share via :core:domain.
- If you need something from another feature, move it to :core:domain or :core:data and reuse it. Do not import across features.

## 3. Reuse first: what you must reuse, never duplicate

Before writing new code, search for an existing one. Checklist, in order:
1. Is there a StateResolver rule for this visibility? Use it. Never write per-screen if/else for cycle / hormone / fertility visibility.
2. Is there a CheckIn upsert / partial / Same as Yesterday helper? Use it. Never write a second save path.
3. Is there a RedFlagEvaluator call? Use it on every CheckIn save, including Flare Quick. Never write a second red-flag check.
4. Is there a redaction helper? Use it for every export. Never write export without redaction.
5. Is there a theme token / component for this UI? Use it. Never hardcode colors, sizes, or paddings that already exist.
6. Is there a date / clock helper? Use it. Never call LocalDate.now() or System.currentTimeMillis() directly in domain logic.

Shared building blocks you must reuse:

| Need | Reuse this | Never do this |
|---|---|---|
| Show / hide bleeding, hormone, fertility UI | StateResolver | Per-screen if menstruationState == ... |
| Save a check-in | CheckInRepository.upsert + partial flag + updatedAt | Direct DAO insert from UI |
| Same as Yesterday | SameAsYesterdayUseCase (copy, not reference, fill empty only) | Reference yesterday object |
| Flare Quick | FlareQuickUseCase (pain = last or 7, function Bedbound/Stayed home, GoodDay No, partial true, source FLARE_QUICK) | New quick-log logic |
| Red flags | RedFlagEvaluator on every save | Check flags only on full check-in |
| Adherence | AdherenceCalculator (taken / expected, PRN = no adherence) | Bare percent without denominator |
| Export redaction | RedactionEngine (content + metadata + filename) | Manual string removal in PDF code |
| Snapshot | ExportSnapshot (date range + generatedAt) | Regenerate from live data after export |
| Theme | Material 3 tokens + FlareMode tokens | Hardcoded #FFFFFF in Flare Mode, hardcoded dp/sp |
| Navigation | NavGraph + typed routes | Intent extras with magic strings |
| Errors | Sealed Result / UiState (Loading, Success, Error) | Null + toast only, no state |

If you need a new shared helper, put it in :core:domain if pure, or :core:data if it touches storage. Add it to this guide table in your PR. Do not leave it hidden in one screen.

## 4. Kotlin style (all developers, same manner)

### 4.1 Naming
- Files: PascalCase for classes, camelCase for functions and properties. No abbreviations except well known ones (id, url).
- Packages: lower case, e.g. com.endolog.checkin, com.endolog.domain.signal.
- ViewModels: XxxViewModel. UseCases: XxxUseCase (verb first, e.g. SaveCheckInUseCase). Repositories: XxxRepository. DAOs: XxxDao. Entities: singular noun.
- Booleans: is / has / should prefix, e.g. isPartial, hasGoodDays, shouldShowBleeding.
- Enums: UPPER_SNAKE for values, e.g. FLARE_QUICK, BEFORE_PEAK, CONTINUOUS. No magic strings for domain values.

### 4.2 Immutability and nullability
- Prefer val over var. Prefer immutable lists. Use data class for state and entities.
- Make nullability explicit. If a field can be missing, it is nullable and you handle it. Never use !! in production code. Use require, check, or early return.
- Partial check-ins are first class: many CheckIn fields are nullable. partial = true if any Tier 1A field is null. Do not default missing pain to 0.
- Use sealed interfaces for UI state and for results:
```kotlin
sealed interface CheckInUiState {
  data object Loading : CheckInUiState
  data class Loaded(val draft: CheckInDraft, val isPartial: Boolean) : CheckInUiState
  data class Error(val message: String) : CheckInUiState
}
```

### 4.3 Coroutines and Flow
- Use Coroutines + Flow for all async work. No callbacks, no AsyncTask, no Thread.sleep in production.
- ViewModel uses viewModelScope. Repository exposes Flow for lists, suspend for single writes.
- Collect Flow in UI with collectAsStateWithLifecycle(). Never collect in a Composable without lifecycle awareness.
- Dispatcher: IO for DB / file, Default for pure computation, Main for UI. Inject dispatchers for testability. Do not hardcode Dispatchers.IO inside UseCase without injection.
- Cancel correctly. Long voice transcription must be cancellable. Do not leak a job after screen leaves.

### 4.4 Functions and files
- One public class per file. Keep functions small: if it does 2 things, split it.
- Pure functions for domain: no Android, no DB, no random, no hidden clock. Inputs in, outputs out.
- Avoid comments that restate code. Comment why, not what. Comment every non-obvious rule with spec reference, e.g. // Spec 6: flare end = within 1 point for 24h.
- No TODO without an issue link. Format: // TODO(ISSUE-014): handle X. No bare TODO.
- No commented out code in PR. Delete it. Git keeps history.

### 4.5 Errors and logging
- Never log clinical data, passphrase, backup key, transcript, or red-flag content. Logs must never contain pain, bleeding, mood, medication, or free text.
- Use a single logger wrapper. No println, no Log.d with user data.
- Show user-facing errors in plain language, no stack traces, no technical codes in UI. Keep error copy neutral, never shaming.

## 5. Jetpack Compose + Material 3

### 5.1 Structure
- Screen = Composable that takes UiState + onEvent callbacks. State hoisting is mandatory.
- Example pattern (follow this shape for every screen):
```kotlin
@Composable
fun CheckInScreen(state: CheckInUiState, onEvent: (CheckInEvent) -> Unit) {
  // Render only. No ViewModel call, no DB call, no logic here.
}
@Composable
private fun CheckInContent(state: CheckInUiState, onEvent: (CheckInEvent) -> Unit) { }
```
- ViewModel exposes StateFlow<UiState>. UI does not hold business state in remember.
- Preview every reusable component with @Preview for light, Flare Mode, and font 1.3x. Previews must compile.

### 5.2 Theming, Flare Mode, and tokens
- Use Material 3 colorScheme + typography + shapes. Never hardcode colors in screens.
- Flare Mode is a theme, not a boolean in each screen. Define tokens once:
  - Surfaces: #121212 / #1E1E1E in Flare Mode. No pure white #FFFFFF in Flare Mode.
  - Body text >= 16sp. Minimum touch target 48dp on every interactive element.
  - Contrast: >= 4.5:1 for body, >= 7:1 for critical text in Flare Mode.
  - Respect system font scaling to 1.3x without clipping. Respect system reduced-motion / animator settings.
- Use existing components: EndoLogChip, EndoLogSlider, EndoLogCard. Do not create a one-off chip with new paddings.
- Colour must never be the only signal. Use labels + icons + text for pain, flare, and red-flag states.

### 5.3 Lists, navigation, and performance
- Use LazyColumn / LazyRow for lists. Never Column with many items.
- Keys for Lazy items: use stable id (UUID / date), never index.
- Keep Composables skippable: stable parameters, no unstable lambdas that change every recomposition without reason.
- Navigation: typed routes, single NavHost in :app. Pass ids, not whole objects. Pass date as ISO string, not LocalDate object in route.


## 6. Data layer: Room, SQLCipher, DataStore, Files

### 6.1 Entities and DAOs
- Entities from spec 10.2 only. Do not add a field without a task + migration + work log entry.
- Key fields to remember:
  - Profile: menstruationState, fertilityStatus (6 values), onHRT, suppressionTherapy
  - CheckIn: date, pain, fatigue, bloating, mood, goodDay, sleepHours, poorSleep, wokeWithPain, brainFog, anxiety, lowMood, bleeding, partial, source (NORMAL / FLARE_QUICK / SAME_AS_YESTERDAY), createdAt, updatedAt
  - Treatment: name, dose, unit, startDate, stopDate, regimen (CONTINUOUS / CYCLIC / PRN), expectedSchedule (JSON), reasonForChange, status
  - TreatmentDoseEvent, SideEffectEvent (8 values), MedicationDose (timing BEFORE_PEAK / AFTER_PEAK, reliefScore nullable, reliefAt nullable)
  - Surgery (baselinePain, baselineFunction, baselineGoodDayRate), ScanReview (cystSizeMm nullable, nextReviewDate, escalationPlan)
  - CareTeamMember, PhysioLog, Comorbidity, VoiceNote (transcriptStatus PENDING / DONE / FAILED / DECLINED), CustomQuestion (1 to 3), CustomAnswer, LifeEvent (title max 120), TopQuestion (max 280, only one active)
- Dates: LocalDate / LocalDateTime, stored as ISO strings via TypeConverters. No server IDs in V1. No epoch millis as primary date.
- DAO rules: One DAO per entity. Suspend for writes, Flow for reads. No raw SQL with string concatenation. Use @Query with named params.
- Upsert by date for CheckIn: one CheckIn per date. Every save updates updatedAt. Never create duplicate rows for the same date.

### 6.2 Migrations
- Room autoMigration + manual Migration tests for every schema change. V1 must ship with instrumentation test: create DB v1, insert fixtures, migrate, export, verify no data loss.
- Flare thresholds, windows, and other rules must be config, not migration. Never require a migration to change a threshold.
- Do not delete a column with user data without a migration that preserves it. If you must change a field, write the migration test first.

### 6.3 Encryption, DataStore, Files
- Local-first: Room DB encrypted with SQLCipher. Key in EncryptedSharedPreferences / Android Keystore with userPresenceRequired.
- DataStore (Proto) for profile / state only. Never for clinical data. Never store CheckIn, Treatment, VoiceNote, or transcripts in DataStore.
- Backup (M1): Encrypted file export (AES-GCM, key derived from user passphrase via Argon2, never store passphrase) to user-chosen SAF location (ACTION_CREATE_DOCUMENT). Restore via ACTION_OPEN_DOCUMENT + passphrase.
- Do NOT use Google Drive auto-backup for DB. Disable allowBackup for DB file or exclude it via backup rules.
- Full data export (GDPR): JSON + PDFs via SAF. Permanent delete: DB + audio + backup key material + confirm with typed DELETE, not just a tap.
- Share via FileProvider (content://, FLAG_GRANT_READ_URI_PERMISSION, no world-readable files). Never share via file:// or world-readable path.
- Voice audio: stored encrypted, in DB dir, deleted on permanent delete and on VoiceNote delete. Never store audio in cache without encryption.

### 6.4 DI with Hilt
- One Hilt module per layer: AppModule (dispatchers, clock), DataModule (DB, DAOs, repositories), DomainModule (UseCases, evaluators).
- Scopes: Singleton for DB, Repository, StateResolver, Clock. ViewModelScoped for ViewModels via @HiltViewModel. Never Singleton for a ViewModel.
- Inject Clock, Dispatchers, Repositories, UseCases. Never new() a Repository or UseCase inside a ViewModel.

## 7. Domain layer: pure Kotlin, testable, single source of truth

### 7.1 StateResolver
- Single source of truth for UI visibility. Every form observes it. Never duplicate if/else per screen.
- Input: Profile (menstruationState, fertilityStatus, onHRT, suppressionTherapy). Output: Visibility (showBleeding, showHormone, showFertility, etc.).
- Changing fertility to Actively trying / Pausing treatment to try pauses suppression prompts and shows preconception tracking, but must NOT delete treatment data. Test this.
- Matrix to implement (spec 3):
  - Post-hysterectomy: bleeding hidden by default (optional override for spotting), hormone only if HRT or suppression, fertility hidden / Not applicable
  - Continuous hormones: bleeding collapsed to quick check (None default, Breakthrough / spotting available), adherence + side effects shown, fertility tailored to contraception vs suppression
  - Actively trying / Pausing to try: full cycle + bleeding active, suppression paused, preconception / supplement shown, fertility active
  - Perimenopause / Menopause: bleeding optional / irregular, no fixed cycle length, HRT focus, fertility hidden / Not applicable
  - Standard / Cyclic: full cycle + bleeding active, cyclic vs continuous tracked, fertility per selection
- Tests: at least 20 cases covering all 5 states x fertility x HRT.

### 7.2 Check-In rules (spec 2.3, 4, 10.4)
- Every check-in is saved immediately on any field change. partial = true if any Tier 1A field is null. UI shows Partial, tap to finish, never blocks navigation.
- Same as Yesterday: COPY values from yesterday into today draft (do not reference). If yesterday was partial, copy only non-null fields and mark today partial. If user already started today, fill only empty fields, never overwrite user input.
- Flare Quick: one tap creates check-in with pain pre-filled from last pain (or 7 if none), function pre-selected as Bedbound or Stayed home (editable), Good day = No, partial = true, source = FLARE_QUICK. Must work in under 3 taps from Home, including with TalkBack. Red-flag check still runs on save.
- Zero-guilt copy: Last logged: 2 days ago. Never You missed 2 days or any shame language. Mood never tied to badges or streaks. No streak counters in V1.

### 7.3 RedFlagEvaluator (spec 6, 10.6)
- Pure Kotlin, unit tested, runs on every Check-In save, including Flare Quick.
- 6 exact cases: severe sudden pelvic pain, fainting, fever paired with pelvic pain, inability to pass urine or stool, heavy bleeding with dizziness, heavy bleeding after positive pregnancy test. Keep these 6 as exact acceptance tests. Do not merge wording.
- UI: calm, non-alarmist full-screen prompt with what was logged, Consider urgent care + local emergency guidance (default UK NHS 111 / 999, approved by clinical / legal, do NOT hard-code US 911), Call emergency services action (ACTION_DIAL, never ACTION_CALL), I have got help / Dismiss (logs dismissal, does not delete entry).
- Safety: never block saving behind alert. No analytics on red-flag content in V1.

### 7.4 Signal engine (spec 6, 10.8)
- Implement in :core:domain as pure functions with passed-in clock. No hidden now.
- Baseline: rolling 30-day average of pain and function on days marked Good day = Yes (or pre-surgery baseline when evaluating post-op recurrence). If fewer than 5 good days, show Not enough good days yet, never fabricate baseline.
- Flare: start = pain rises >= 2 above baseline (or reaches >= 7) alongside impaired function. End = pain and function return within 1 point of baseline for at least 24h. Recovery = hours/days start to end. Ongoing = not ended within 14 days, show Flare ongoing, keep counting, do not close silently.
- Treatment response: compare average pain, lost function days, good days, flare recovery in 30 days before start/change vs days 30 to 90 after (accounting for adjustment). Show sample size (Based on 22 logged days). Flag overlapping changes: Another treatment changed in this window, effects may overlap.
- Recurrence watch: pain trending back toward pre-surgery baseline, declining ratio of good days, lengthening flare recovery, pain shifting from cycle-linked to constant / all month.
- Trigger co-occurrence: tags most frequent in 72h before high-pain days, labelled Often seen before flares, never as proven causation.
- Side-effect burden: rank by frequency and persistence since active treatment start.
- Adherence: for Continuous / Cyclic, adherence = taken / expected in window. For PRN, do NOT compute adherence, show count + relief only. Export shows missed with denominator, e.g. 3 missed of 28 expected, never bare percent.
- Validation note: flare thresholds (>= 2, >= 7, 24h) and 30 vs 30 to 90 windows must be validated with clinician and changeable without migration.

### 7.5 Export and redaction (spec 7, 10.5)
- Exports embed snapshot (date range + generatedAt) so later edits do not change a shared PDF.
- Version A: One-Page Clinician Summary: header (date range, care team, fertility, Top Goals), Top Question callout (or No top question set, never invent one), Symptom + Impact Snapshot (Top 3 symptoms, worst days, good days, lost function days, avg flare recovery), Treatment + Adherence (current treatments, start dates, missed with denominator, top side effects, rescue frequency / relief).
- Version B: 90-Day Visual Timeline: synchronised horizontal timeline (daily pain, bleeding if applicable, flares, med / treatment changes, surgeries, scans, life events). If no life events, show only medical events, never placeholder events.
- Pre-export toggles (5): sexual pain / intimacy logs, fertility goals + status, mood + anxiety entries, free-text notes + voice transcripts, life events. Excluded categories stripped completely from rendered document AND metadata.
- Taxonomy: toggle says sexual pain / intimacy logs. Do not collect broader sexual history in V1. If ever added, it needs its own redaction category.
- Redaction must strip fields from PDF content AND PDF metadata (title / author / keywords) + filename (never include name / DOB in filename).
- PDF library: decide in M6 spike (PdfDocument vs iText / PdfBox) by pagination + metadata control. Do not use WebView print for clinical export (metadata leakage + pagination risk).
- Life Events: included in Version B only, never in Version A unless user toggles it on. Covered by its own toggle.


## 8. Privacy, Safety, Accessibility, and Copy (non-negotiable)

### 8.1 Privacy-first
- Local-first encrypted storage by default, optional E2E encrypted backup, zero data selling, OS biometric / passcode lock, granular export redaction, one-tap full export or permanent deletion.
- Permissions (spec 10.7):
  - RECORD_AUDIO: M3, runtime, explain why before requesting, text-only fallback on permanent denial.
  - POST_NOTIFICATIONS (Android 13+): only when user enables relief reminder or daily check-in reminder. Never at onboarding.
  - USE_BIOMETRIC: normal permission, no runtime prompt.
  - Location / Contacts / Storage: never in V1. Use SAF for file access.
- Relief reminder: WorkManager OneTimeWorkRequest with 1 to 2h delay from MedicationDose time. If exact timing matters, use AlarmManager.setExactAndAllowWhileIdle + SCHEDULE_EXACT_ALARM with graceful WorkManager fallback if denied. Daily reminder: optional, user-chosen time, default OFF.
- Notification copy: neutral, no clinical data in title / body, e.g. EndoLog: how are you feeling after your dose? Never drug name or pain score on lock screen.
- Never add analytics on clinical data in V1. Never sell data. Play Data Safety form must match actual behaviour.

### 8.2 Clinical tone and boundaries
- All analytics are descriptive patterns for discussion with a clinician, never diagnosis, guarantee of cause, or replacement for medical care.
- Trigger patterns labelled Often seen before flares, never as proven causation.
- Top Question: max 280 chars, only one active. If none, export shows No top question set, never invent one from notes. Rotating prompt What do you want to remember for your next review? offers one-tap Set as Top Question.
- Life Event: date, title required max 120, type (Life event, Work, Travel, Illness, Other), optional note. Entry from Timeline and Check-In overflow only, not a full module.

### 8.3 Accessibility (V1.1)
- TalkBack content descriptions on every chip, slider, and button. Full keyboard / switch-access operability for check-in and export.
- Colour must never be only signal (labels + icons + text for pain, flare, red-flag).
- Verify with Accessibility Scanner on Home, Check-In, Export before M6 release.
- Manual QA matrix for every milestone: 5 profile states x partial / full check-in x Flare Mode on / off x TalkBack on / off x font 1.3x.
- Privacy QA: airplane-mode check-in + voice + export must all work (V1 is offline-first).

### 8.4 Copy rules (check in every PR)
- Zero-guilt: Last logged: 2 days ago. Never You missed X days.
- No streaks, no badges tied to mood or logging.
- No shame, no alarmist red-flag copy. Calm, clear, actionable.
- No diagnosis language. No causation language for triggers.
- Top Goals: Pain reduction, Fertility, Sex without pain, Fewer missed workdays, Fewer emergency visits. Use these exact labels in export.

## 9. Testing: same manner for every developer

### 9.1 Test pyramid (spec 11)
- Unit (signal engine, StateResolver, RedFlagEvaluator, adherence): 80%+ coverage on :core:domain.
- Room migration + DAO tests.
- Compose UI tests for check-in, Flare Mode, redaction, export.
- Manual QA matrix (see 8.3).
- Privacy QA: airplane-mode check-in + voice + export.

### 9.2 How to write tests (same manner)
- Naming: Given_When_Then or Should_When. Example: flareDetector_shouldReturnOngoing_whenFlareExceeds14Days.
- Location: domain tests in :core:domain/src/test. DAO / migration in :core:data/src/androidTest. UI in :app/src/androidTest.
- Use fixtures, not random data. Create TestFixtures with known check-ins, treatments, surgeries. Reuse fixtures across signal, adherence, redaction tests.
- Fake clock: always pass a fake Clock in domain tests. Never rely on real now.
- Test cases to always include: empty data, partial data, overlapping treatments, pre-surgery baseline, flare that never ends (cap at 14 days + Flare ongoing), red-flag near-misses, redaction with all toggles off (zero redacted strings), Same as Yesterday with partial yesterday, Top Question limit, Custom Question limit (1 to 3).
- Signal engine: at least 20 unit tests covering empty, partial, overlapping, pre-surgery baseline, ongoing flare.
- Redaction: automated test with fixture data containing every redacted category. All toggles off must contain zero redacted strings in content + metadata + filename.

### 9.3 Test template (copy this shape)
```kotlin
@Test
fun baseline_shouldShowNotEnough_whenFewerThan5GoodDays() {
  // Given: 3 good days, fake clock = 2026-06-01
  // When: calculateBaseline(checkIns, clock)
  // Then: result is NotEnoughGoodDays, no fabricated baseline
}
```
- Arrange / Act / Assert. One assertion focus per test. No test that checks 5 unrelated behaviours.
- Do not test framework code (Room, Compose). Test your logic.

### 9.4 Manual QA before marking Done
- Run your task manual script on a real device, not only emulator.
- Check: rotation, font 1.3x, TalkBack traversal, Flare Mode on/off, airplane mode, permission denied flow.
- Record device + build + result in your work/ log Test Cases table. Screenshot if UI changed.

## 10. Task workflow: following the guidelines of the task

### 10.1 Before coding (15 min, mandatory)
1. Read work/INDEX.md, find your task, check Depends On.
2. Read work/ logs for Depends On tasks. Note assumptions that affect you.
3. Read your milestone file (milestones/Mx-*.md) for Goal, Exit Gate, User Test Pack.
4. Read this guide section for your area (e.g. Section 7.2 for check-in, 7.4 for signals).
5. Copy work/TEMPLATE.md to work/Txx-*.md. Fill Dependency Read + Assumptions before coding.
6. If a previous assumption is now wrong, log it as Assumption Change in your log and open an issue if user-facing. Do not silently fix.

### 10.2 While coding
- Follow Sections 2 to 8. Reuse, do not duplicate.
- If you need to change a shared helper (StateResolver, RedactionEngine, CheckIn upsert), update this guide table + all callers + tests. Do not fork a second version.
- If spec is ambiguous, open a decision issue in issues/ (TEMPLATE-decision.md). Do not guess and hide it.
- Commit small, with task id in message (see Section 11).

### 10.3 After coding (20 min, mandatory)
1. Run unit + UI tests for your area. Run full :core:domain tests.
2. Run manual QA matrix for your task.
3. Fill work/ log: Assumptions confirmed/changed/new, Plan actual, Test Cases with evidence, Result, Handoff.
4. Update work/INDEX.md to Done or In progress with issue link if blocked.
5. Update tasks/TASK_BREAKDOWN.md if scope moved.
6. Open issues/ for any bug / blocker / decision. Link issue from work/ log.
7. Open PR with checklist (Section 11). Task is Done only when log + tests + PR checklist pass.

## 11. Git, Branches, PRs, Reviews

### 11.1 Branches and commits
- Branch: Txx-short-slug, e.g. T08-tier1a-quicklog, T10-redflag-engine. One branch per task. No long-lived feature branches.
- Commits: Txx: verb + what, e.g. T08: add Tier 1A quick-log with partial save. Small, focused commits. No WIP commits in PR without squash.
- Never commit: secrets, keys, real user data, screenshots with real names, audio files, PDFs with real data. Use fixtures.

### 11.2 PR checklist (paste into every PR, all boxes must be checked)
- [ ] Task id + milestone in title (Txx: ...)
- [ ] work/Txx-*.md filled (Dependency Read, Assumptions, Plan, Test Cases, Handoff) + work/INDEX.md updated
- [ ] Architecture: UI -> ViewModel -> UseCase -> Repository -> Room. No layer skipped. No logic in Composable.
- [ ] Reuse: checked Section 3 table, no duplicate StateResolver / upsert / red-flag / redaction / theme code
- [ ] Kotlin style: val, no !!, sealed UiState, injected Clock + Dispatchers, no hidden now
- [ ] Compose: state hoisting, previews for new components, 48dp, >=16sp, TalkBack descriptions
- [ ] Data: migration test if schema changed, TypeConverters for dates, no clinical data in DataStore
- [ ] Privacy: no clinical data in logs, no analytics on clinical data, FileProvider for sharing, SAF for files, no network added
- [ ] Accessibility: TalkBack + font 1.3x + Flare Mode checked on real device, colour not sole signal
- [ ] Copy: zero-guilt, no streaks/badges, no diagnosis/causation, Top Question never invented
- [ ] Tests: new unit / DAO / UI tests pass, :core:domain coverage still >=80%, redaction / red-flag / Same as Yesterday cases covered where relevant
- [ ] Manual QA: device + build + result recorded in work/ log
- [ ] Issues: new bugs / decisions opened in issues/ and linked, no open P0/P1 without issue file
- [ ] No TODO without issue link, no commented out code, no hardcoded emergency numbers, no hardcoded colours

### 11.3 Review rules
- Reviewer checks: architecture, reuse, tests, privacy, accessibility, copy. Not only does it build.
- Reviewer must run the task manual script or verify work/ log evidence. Approve only if log + tests + checklist are complete.
- If reviewer finds a duplicate pattern, request change: move to shared module, do not approve a second copy.
- If reviewer finds a privacy / safety issue (redaction, red-flag, backup, biometric), it is P0. Block PR.

## 12. Common pitfalls (from spec, do not repeat)

1. Assuming menstruation: every cycle prompt must handle No period, Continuous hormones, Post-hysterectomy, Perimenopause / Menopause as valid, not missing.
2. Duplicating StateResolver logic per screen: one resolver, all screens observe it.
3. Blocking save behind red-flag alert: never block, always save, then show calm prompt.
4. Auto-switching Flare Mode: suggest once when pain >=7, never auto-switch without consent.
5. Overwriting user input with Same as Yesterday: fill only empty fields if already started today.
6. Referencing yesterday instead of copying: copy values, do not reference.
7. Bare adherence percent: always show denominator, e.g. 3 missed of 28 expected. PRN: no adherence.
8. Inventing Top Question from notes: if none, show No top question set.
9. Placeholder life events: if none, timeline shows medical only, no placeholders.
10. Redaction in content only: must strip from content + metadata + filename.
11. Hard-coding US 911: default UK NHS 111 / 999, configurable, clinical/legal sign-off.
12. Drug / pain in notification: neutral copy only on lock screen.
13. Mood tied to streaks / badges: never.
14. Pure white in Flare Mode: use #121212 / #1E1E1E, no #FFFFFF.
15. Hidden now in domain: always pass Clock.
16. Clinical data in DataStore, logs, analytics, or Drive auto-backup: never.
17. WebView print for export: do not use, metadata + pagination risk.
18. Building post-V1 in V1: community, AI diagnosis, diet plans, wearable auto-detection, predictive forecasting are out of V1. Log as future, do not build.

## 13. Quick start for a new developer (first day)

1. Clone, build, run Build 0 / latest milestone build on emulator.
2. Read README.md, PROJECT_PLAN.md, this guide, and work/INDEX.md.
3. Pick T00 or your assigned task. Read its milestone + Depends On work/ logs.
4. Create work/Txx log from TEMPLATE, fill Dependency Read + Assumptions.
5. Implement smallest testable slice first (e.g. ViewModel + UseCase + test), then UI.
6. Run tests + manual QA, fill log, open PR with checklist.
7. Ask for review. Do not merge without log + tests + checklist.

---
*Guide owner: PM + Tech Lead. Update this guide in your PR when you add a shared helper, change a pattern, or fix a pitfall. Version with the task: note guide change in your work/ log Handoff.*

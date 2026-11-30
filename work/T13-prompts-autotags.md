# T13 — Rotating Prompts + Editable Auto-Tags — Work Log

## Metadata
- **Task:** T13 — Rotating Prompts + Editable Auto-Tags
- **Milestone:** M3 — Tier 2 Capture & Custom Tracking → Build: Build 3 (M3)
- **Developer:** Android Eng
- **Dates:** Started: 2026-11-30 | Finished: 2026-11-30
- **Status:** Done
- **Build / Branch:** `1.0.0-m3` (versionCode 4)
- **Links:** Milestone: `milestones/M3-tier2-capture.md` | Task spec: `tasks/TASK_BREAKDOWN.md` | Dependency logs: `work/T12-voice-transcription.md`

## 1. Dependency Read (BEFORE coding — mandatory)
- **Logs read:** [x] `work/T12-voice-transcription.md` | [x] `milestones/M3-tier2-capture.md` | [x] `docs/DATABASE-ER-DIAGRAM.md`
- **What I learned from previous logs:**
  - `check_ins` already stores `freeTextNote`, `rotatingPromptId`, `rotatingPromptText`, and `confirmedTagsJson`.
  - Auto-tags MUST be deterministic (no diagnostic claims / no LLM) and NEVER auto-applied — every tag requires explicit user confirmation and easy 1-tap removal.
- **Dependency check:** Yes (`T12`).

## 2. Assumptions
### Before
- A1: 5 rotating prompts rotate deterministically by `LocalDate.toEpochDay() % 5` (never repeating on consecutive days), with manual cycling via `"Next prompt"` when a user wants another question.
- A2: `AutoTagExtractor` scans both `freeTextNote` and `TranscriptStatus.DONE` voice transcripts across `TRIGGER`, `TREATMENT`, `LOCATION`, and `SYMPTOM` keyword rules using word boundaries so unknown phrases do not false-trigger.

### After
- **Confirmed:** Word-boundary regex prevented substring false positives; debounced free-text persistence in `CheckInViewModel` keeps typing cursor smooth while flushing cleanly on disposal (`DisposableEffect`).
- **Changed / New:** Dismissed suggested tags stay hidden for the session via `dismissedTags` in local ViewModel state unless explicitly confirmed.

## 3. Plan
1. Implement `RotatingPromptProvider` and `AutoTagExtractor` in `:core:domain`.
2. Add prompt rotation, debounced `onFreeTextChanged`/`flushFreeTextNote`, and tag confirm/dismiss/remove actions in `CheckInViewModel`.
3. Build `Tier2PromptAndTagsCard` showing rotating prompt, free-text field, suggested chips (with confirm & dismiss), and removable confirmed tag chips.

## 4. Test Cases
| # | Test Case | Steps | Expected | Actual | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|
| 1 | Rotating prompts never repeat consecutive days | Query `RotatingPromptProvider.promptForDate` across 5 consecutive days and cycle `nextPromptAfter` | 5 distinct prompts rotating cleanly | All 5 prompts distinct and cyclic | Pass | `M3DomainTier2Test.rotatingPrompts_doNotRepeatAcrossConsecutiveDays_andRememberSupportsTopQuestion` |
| 2 | Deterministic tag suggestion & zero auto-apply | Enter free text/transcript with known (`coffee`, `heat pad`, `pelvis`, `cramping`) and unknown words | Known tags suggested (`TRIGGER`/`TREATMENT`/`LOCATION`/`SYMPTOM`), `confirmedTags` remains empty until user taps | Exact category mapping verified; zero auto-apply; unknown words return empty | Pass | `M3DomainTier2Test.autoTagExtractor_suggestsExpectedCategories_ignoresUnknownText_andNeverAutoApplies`, `CheckInViewModelTest.tier2_voiceNoteEncryptionAndTranscription_promptsAndUserConfirmedTags_andCustomQuestionLimits` |
| 3 | Confirm, dismiss & remove tags in UI | Wait for transcript auto-tags -> tap suggested chip -> tap confirmed chip | Moves from suggested to confirmed, then removes cleanly from `confirmedTags` | Verified end-to-end in Compose UI | Pass | `M3Tier2RobolectricTest.voice65sRecording_offlineTranscript_userConfirmedAutoTags_andUnavailableFallback_workEndToEnd` |

### Security section
- Data touched & classification: Class A `freeTextNote`, `rotatingPrompt*`, and `confirmedTags` inside SQLCipher `check_ins`.
- Leak vectors checked: Deterministic on-device string matching only; zero cloud inference; zero clinical strings logged.

## 5. Result
- **What shipped:** 5 rotating daily prompts with manual `"Next prompt"`, debounced free-text Check-In capture, deterministic offline auto-tag suggestions from both text and completed transcripts, explicit confirmation/dismissal, and 1-tap tag removal.

## 6. Handoff to Next Task
- **Next task (T14) must know:** Prompt #5 (`RotatingPromptProvider.PROMPT_REMEMBER_ID` — `"What do you want to remember?"`) sets `supportsTopQuestionAction = true`, driving the `"Set as Top Question"` CTA directly in `Tier2PromptAndTagsCard`.
- **APIs / files changed:** `RotatingPromptProvider.kt`, `AutoTagExtractor.kt`, `CheckInViewModel.kt`, `Tier2Components.kt`, `CheckInScreen.kt`, `M3DomainTier2Test.kt`.

## 7. Definition of Done
- [x] Code builds, unit/ViewModel/Robolectric tests pass
- [x] Log completed and `work/INDEX.md` updated

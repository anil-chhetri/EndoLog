# M3 — Tier 2 Capture & Custom Tracking (T12–T15) → User Test Build 3

## Goal
Hands-free + open-ended capture without breaking privacy or blocking check-in.

## Pre-Coding Review Gate (Mandatory)
- [x] Review `docs/DATABASE-ER-DIAGRAM.md` (`voice_notes`, `custom_questions`, `custom_answers`, `top_questions`, `check_ins` Tier 2 columns) before coding T12–T15, verifying FK cascade rules and encrypted audio path invariants.

## Tasks

### T12 — Voice Notes + Transcription
- **User-visible:** Records voice note in check-in, sees transcript (or 'Transcript unavailable — audio saved'), can play/delete audio. Denying mic still allows text check-in.
- **In:** RECORD_AUDIO runtime (explain why first, handle permanent denial + text fallback), VoiceNote (transcriptStatus: PENDING/DONE/FAILED/DECLINED), audio storage (encrypted), transcription per T00 decision, 60s+ recordings, airplane-mode behaviour.
- **Out:** Auto-tags (T13), prompts (T13).
- **Depends On:** T00 (decision), T11. **Read:** work/T00 + work/T11.
- **Plan:** Permission flow → Recorder → Transcription → Storage → Playback/delete.
- **Testcases:** Airplane-mode transcription (A) works. Deny → text fallback, no crash. Permanent denial → settings guidance. 60s+ saves. Transcript fail → 'Transcript unavailable — audio saved', check-in still saves.
- **Acceptance:** Voice never blocks check-in; permission + offline cases pass.

### T13 — Rotating Prompts + Editable Auto-Tags
- **User-visible:** Sees 1 rotating prompt/day ('What felt different today?' etc.), writes free text, sees suggested tags (Triggers/Treatments/Locations/Symptoms) and can confirm/remove each.
- **In:** 5 rotating prompts (§4), free-text, auto-tag extraction (deterministic, no AI diagnosis), user confirmation required, easy removal.
- **Out:** Custom Qs (T14), Top Question (T14).
- **Depends On:** T12.
- **Plan:** Prompt rotation → Text field → Tag suggester → Confirm/remove UI.
- **Testcases:** Prompt rotates, does not repeat same day. Tag suggester: known triggers → suggested, unknown → not suggested. Remove tag → not saved. Tags from voice transcript appear after transcription.
- **Acceptance:** Tags always user-confirmed; no tag auto-applied.

### T14 — Custom Pinned Questions (1–3) + Top Question
- **User-visible:** Pins 1–3 custom questions (e.g. Pain during intimacy, Pelvic floor exercises, Magnesium taken), answers in check-in, sets Top Question (max 280 chars, one active) from Home or Export Prep, sees 'Set as Top Question' on 'What do you want to remember?' prompt.
- **In:** CustomQuestion (1–3) + CustomAnswer, Top Question entity + Home/Export entry, 280-char limit, one-active rule, 'No top question set' empty state.
- **Out:** Export rendering (M6).
- **Depends On:** T13.
- **Plan:** Custom Q CRUD → Check-in integration → Top Question UI → One-active enforcement.
- **Testcases:** Max 3 enforced; 4th blocked with message. Top Question: one active, old deactivated. 281 chars rejected. Set Top Question from prompt → appears on Home.
- **Acceptance:** Limits enforced, Top Question visible on Home.

### T15 — M3 Hardening + User Test Build 3
- **User-visible:** Completes full Tier 2 check-in (voice + prompt + tags + custom + Top Question) on flare day and good day.
- **In:** QA (voice offline/denied, tags, custom limits), User Test Pack.
- **Depends On:** T12–T14.
- **Plan:** QA → Fix → Build 3 notes → Hand to users.
- **Testcases:** Voice + prompts + tags + custom matrix. Airplane-mode full Tier 2 check-in.
- **Acceptance:** Exit Gate passes.

## NOT in this build
No modules, no signals, no export. Tier 2 only.

## Exit Gate
- [x] Voice + prompts + tags + custom Qs + Top Question (spec §11 M3)
- [x] Airplane-mode voice works or degrades gracefully
- [x] work/T12–T15 Done, no P0/P1

## User Test Pack — Build 3
**Who:** 5 users. **Script:** 1) Record voice note in airplane mode. 2) Deny mic on second run → text fallback. 3) Answer rotating prompt, confirm/remove tags. 4) Pin 2 custom questions, try to pin a 4th. 5) Set Top Question from prompt. **Ask:** Was voice useful during pain? Were suggested tags trustworthy? Was Top Question easy to find? **Report:** issues/.

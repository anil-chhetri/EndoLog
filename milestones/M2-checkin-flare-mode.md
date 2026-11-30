# M2 — Daily Check-In & Flare Mode (T07–T11) → User Test Build 2

## Goal
Check-in in <60s, bad day in <3 taps, never lose partial data, red flags caught without blocking save.

## Pre-Coding Review Gate (Mandatory)
- [x] Review `docs/DATABASE-ER-DIAGRAM.md` (`check_ins`, `profiles`, `top_questions`) before coding T07–T11, confirming unique `date` index upsert-by-date, nullable Tier 1A/1B columns, and `redFlagTriggered` / `redFlagDismissedAt` audit fields. (Confirmed v2 schema already covers all M2 persistence needs with zero migration required.)

## Tasks in detail

### T07 — Flare Mode Theme + Accessibility Baseline
- **User-visible:** Toggles Flare Mode, sees low-glare #121212/#1E1E1E (no pure white), larger targets, reduced density, usable with TalkBack + 1.3x font.
- **In:** Flare theme (Material 3), 48dp min targets, >=16sp body, >=4.5:1 body / >=7:1 critical contrast, 1.3x scaling without clipping, respect reduced-motion, TalkBack descriptions on every chip/slider/button, colour never sole signal, suggestion 'Turn on Flare Mode?' when pain >=7 (never auto-switch).
- **Out:** Log a bad day flow (T08), check-in fields (T08–T09).
- **Depends On:** T06. **Read:** work/T06.
- **Plan:** Theme tokens → Flare theme → Apply to Home/Settings → Accessibility Scanner.
- **Testcases:** All interactive >=48dp (Scanner). Contrast checks. 1.3x font, no clipping. TalkBack traverses Home logically. Pain >=7 suggests Flare once, does not auto-switch.
- **Acceptance:** Scanner clean on Home/Settings, §2.1 quantified spec passes.

### T08 — Tier 1A Quick-Log + Partial Saves + Same as Yesterday + Log a Bad Day
- **User-visible:** Logs pain 0–10, top locations, function impact, Good Day Yes/No in <60s. 'Log a bad day' → check-in with pain pre-filled (last pain or 7), function Bedbound/Stayed home, Good Day=No, partial=true, source=FLARE_QUICK. 'Same as yesterday' → yesterday copied (not referenced), empty fields only if already started today. Leaves mid-check-in → saved, 'Partial — tap to finish'.
- **In:** Tier 1A (§4), upsert by date, partial flag, source (NORMAL/FLARE_QUICK/SAME_AS_YESTERDAY), updatedAt audit, Same-as-Yesterday copy-not-reference, Flare Quick (<3 taps, TalkBack).
- **Out:** Tier 1B (T09), red flags (T10).
- **Depends On:** T07.
- **Plan:** CheckIn ViewModel → Quick-Log UI → Partial-save on any change → Same-as-Yesterday → Flare Quick.
- **Testcases:** Upsert by date, partial=true if any Tier 1A null. Same-as-Yesterday copies, does not reference; partial yesterday → only non-null copied. Fill-only-empty if started today, never overwrites. Bad-day <=3 taps, TalkBack. Time 5 users: Quick-Log <60s, Bad-day <3 taps. Kill app mid-check-in → preserved.
- **Acceptance:** Partial / Same-as-Yesterday rules §2.3 pass; timing targets met.

### T09 — Tier 1B Expandable Detail Cards (State-Aware)
- **User-visible:** Expands 1-tap cards: Pain Quality/Pattern, Fatigue + Brain fog, Bleeding (state-aware), GI & Bladder, Sleep, Mood (optional). Bleeding changes by StateResolver.
- **In:** All Tier 1B §4, state-aware bleeding (None/Spotting/Light/Moderate/Heavy/Clots/After sex/Not applicable), pre-filled where possible, expand/collapse persistence.
- **Out:** Tier 2 (M3), red flags (T10).
- **Depends On:** T08.
- **Plan:** Detail cards UI → State-aware bleeding → Save via same upsert as T08.
- **Testcases:** Bleeding options per 5 states. Expand/collapse, save detail, reopen shows values. 5 states x full/partial matrix. Mood never shows streak/badge. Copy: 'Last logged: X days ago' only.
- **Acceptance:** Detail cards work for all 5 states, no shame copy.

### T10 — Red-Flag Engine + Safety UI
- **User-visible:** Logs any of 6 red-flag cases → calm full-screen prompt: what was logged, 'Consider urgent care' + NHS 111/999 guidance, 'Call emergency services' (dials, does not auto-call), 'I\'ve got help / Dismiss' (logs dismissal, does not delete entry). Entry saved regardless.
- **In:** RedFlagEvaluator (pure Kotlin, :core:domain), runs on every save incl. Flare Quick, 6 exact cases §6, calm UI, dismissal logging, no analytics on red-flag content, emergency copy = T00 + clinical/legal sign-off.
- **Out:** No diagnosis, no triage beyond 6 cases.
- **Depends On:** T08–T09.
- **Plan:** Evaluator → Save hook → Safety UI → Dismissal log → Sign-off.
- **Testcases:** 6 exact cases each trigger; 6 near-miss cases do NOT trigger (heavy bleeding without dizziness, fever without pelvic pain, etc.). Prompt shows on Flare Quick save. Dismiss → entry still saved. Call uses ACTION_DIAL. Clinical/legal sign-off filed.
- **Acceptance:** 6-case QA passes, sign-off filed, never blocks save.

### T11 — M2 Hardening + User Test Build 2
- **User-visible:** Uses app on real flare day: Flare Mode on, logs bad day, finishes later, sees red-flag prompt if relevant.
- **In:** QA matrix: 5 states x partial/full x Flare on/off x TalkBack on/off x font 1.3x, timing tests, User Test Pack.
- **Out:** No voice/modules yet.
- **Depends On:** T07–T10.
- **Plan:** QA matrix → Fix → Build 2 notes → Hand to users.
- **Testcases:** Full matrix. 5 users: Quick-Log <60s, Bad-day <3 taps. Airplane-mode check-in works.
- **Acceptance:** Exit Gate passes.

## What is NOT in this build
No voice, no prompts/tags, no custom questions, no modules, no signals, no export. Check-in only.

## Exit Gate
- [x] Flare Mode + quick-log + red flags (spec §11 M2) — implemented & verified in Build 2 (`1.0.0-m2`)
- [ ] Check-in <60s, bad-day <3 taps, TalkBack pass — `<3` taps & TalkBack semantics implemented; timed 5-user physical-device verification pending User Test Pack below
- [ ] 6 red-flag cases + sign-off filed — 6-case engine & near-miss unit/UI coverage passing; external clinical/legal sign-off still Open in `issues/ISSUE-001-emergency-copy-signoff.md`
- [x] work/T07–T11 logs filled (`T07`, `T08`, `T09`, `T11` Done; `T10` In review pending `ISSUE-001`)
- [ ] No open P0/P1 — Open P1 `issues/ISSUE-001-emergency-copy-signoff.md` awaits external advisor sign-off

## User Test Pack — Build 2
**Who:** 5 users, include at least 2 who have flare days during test week. **Script:** 1) Log a normal day in <60s (time it). 2) Turn on Flare Mode, log a bad day in <3 taps. 3) Leave mid-check-in, reopen → Partial. 4) Tap Same as yesterday. 5) Log a test red-flag case in a test build (or walk through screenshot) → check prompt wording feels calm, not alarming. **Ask:** Was Quick-Log fast enough on a bad day? Was Flare Mode actually easier to use? Did any wording feel shaming? **Report:** issues/ with timing + device + Flare on/off.

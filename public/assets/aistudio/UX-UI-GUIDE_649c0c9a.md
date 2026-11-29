# EndoLog — UX and UI Guide (V1.1)

> Read this with DEVELOPER_GUIDE.md. Developer guide says HOW to build. This guide says HOW IT SHOULD FEEL.
> Goal: EndoLog must feel responsive, clear, nice, and easy to understand and explore. It must never feel like generic AI slop.
> If a screen looks like it could belong to any app, it is wrong for EndoLog.

## 0. What we mean by not AI slop

AI slop in apps looks like this: purple blue gradient hero, glass cards floating everywhere, neon glows, 3D blobs, stock illustrations of smiling people, emoji as icons, centered text for everything, 5 competing calls to action, lorem ipsum, and copy that says Unlock your wellness journey.

EndoLog is the opposite. It is a private health companion for people who are often in pain, tired, and anxious about a clinical review. It must feel grounded, warm, calm, honest, and forgiving.

Anti slop rules, non negotiable:
1. No generic purple blue gradient. No glassmorphism. No neon. No 3D blobs. No stock AI illustration.
2. No hero image that says nothing. Home starts with what matters today, not a banner.
3. No emoji as the only icon. Use real icons plus labels, always.
4. No centered paragraphs for functional screens. Left aligned, scannable, one idea per line.
5. No 5 buttons competing. One primary action per screen, one secondary at most.
6. No fake data in screenshots or previews. Use realistic fixtures, e.g. Pain 6, 22 logged days, 3 missed of 28 expected.
7. No motivational slogans, no streaks, no badges, no guilt. No You missed 2 days. Use Last logged: 2 days ago.
8. No gamification. No confetti for logging pain. No celebration that feels false on a bad day.
9. No invented insight. If data is thin, say Not enough good days yet. Never fabricate a baseline.
10. No dark pattern. No hidden toggles, no prechecked sharing, no shame to force logging.

If you are unsure, ask: would this feel calm and trustworthy at 2am during a flare, on a small phone, with shaky hands and bright light hurting my eyes. If not, redesign.

## 1. Design principles (use these to decide every screen)

### 1.1 Calm first, not loud first
EndoLog is used on bad days. Calm wins over clever.
- Use warm neutrals, soft edges, generous white space, low contrast backgrounds, not saturated color blocks.
- Let one thing stand out at a time. If everything is bold, nothing is clear.
- Empty space is not wasted space. It is breathing room for a person in pain.

### 1.2 One clear job per screen
Every screen answers one question.
- Home: What do I need today.
- Check-In: How am I today, quickly.
- Timeline: What happened over time.
- Insights: What pattern should I notice.
- Export Prep: What do I want to share, and what do I want to hide.
If a screen tries to do two jobs, split it.

### 1.3 Low energy by default
Assume tired hands, tired eyes, low battery in the person, not the phone.
- Most common action in 1 tap from Home. Second action in 2 taps. Never 4 taps for logging a bad day.
- Pre-fill where safe. Offer Same as yesterday. Allow partial. Never force 20 inputs.
- Large targets, large text, forgiving taps. Undo is better than confirm dialogs.

### 1.4 Honest and forgiving
- Show sample size. Show uncertainty. Show what is missing.
- Allow edit, undo, delete. Allow partial. Allow skipping mood, always.
- Never punish gaps. Never use red for shame. Red is only for urgent safety, and even then calm.
- If the user makes a mistake, let them fix it in place. Do not make them start over.

### 1.5 Playful means safe to explore, not gamey
Playful here does not mean games. It means the app feels safe to touch and explore.
- Taps feel responsive. Things move predictably. Nothing jumps.
- Users can preview export before generating. They can toggle redaction and see what changes.
- Users can try a check-in, leave, and come back. Nothing is lost.
- Visual touch: soft pressed states, gentle haptics, clear selection. Not bouncing, not spinning, not confetti.

### 1.6 Private by feel, not only by code
Privacy must be felt in UI, not only in encryption.
- No clinical data on lock screen. Neutral notification copy only.
- Export Prep shows exactly what will be shared, with toggles that visibly change the preview.
- No name or DOB in filenames. No surprise sharing. Share always needs an explicit tap.
- Biometric lock feels reassuring, not annoying. Explain why it locks after 60 seconds.

## 2. Visual system: color, type, spacing, shape

### 2.1 Color: warm, grounded, low glare
Palette intent: warm paper, deep ink, one calm accent, one careful alert.

- Background, light mode: warm off white, not pure white glare. Think #FAF7F2 paper, not #FFFFFF.
- Surface: #FFFFFF for cards on warm background, with soft border, not heavy shadow.
- Ink: #1C1A17 for primary text, #5A5650 for secondary text. Never light grey text on white for body.
- Accent: deep muted teal, e.g. #0F6B5E, for primary actions and selected states. Use sparingly. One accent per screen.
- Secondary accent: warm clay, e.g. #C26A4A, for highlights like Top Question callout, not for errors.
- Alert: muted amber for caution, deep muted red only for red-flag safety prompt. Never bright red for normal errors or for pain alone.
- Pain visualization: use labels plus numbers plus position, not color alone. Color must never be the only signal.
- Flare Mode: backgrounds #121212 and #1E1E1E, no pure white surfaces. Text high contrast, 7:1 for critical text. Accent stays muted but brighter enough for 7:1. Reduced density, larger spacing.

Do not use: purple blue gradient, neon pink, neon green, rainbow charts, glass blur backgrounds, black on pure white in Flare Mode.

### 2.2 Typography: readable first, beautiful second
- Font: system sans, Material 3 type scale. Do not add a decorative display font for body. One font family only.
- Body: minimum 16sp. Never 12sp or 13sp for functional text. Small labels minimum 13sp, only for captions, never for actions.
- Headings: clear hierarchy. Screen title 22sp to 24sp, semibold, left aligned. Section title 16sp to 17sp, semibold. Body 16sp to 17sp, regular, line height 1.5.
- Numbers: pain scores, days, adherence use larger, tabular numbers so they do not jump. E.g. Pain 6, 3 missed of 28 expected, Based on 22 logged days.
- Scaling: must support system font scaling to 1.3x without clipping, overlap, or cut off buttons. Test every screen at 1.3x.
- Line length: max 60 to 70 characters for reading text. Short lines for prompts. One sentence per line for important guidance.

### 2.3 Spacing and layout: rhythm, not randomness
Use an 8dp grid. All spacing is a multiple of 4dp or 8dp. Never random 13dp or 21dp.
- Screen side padding: 16dp on phones, 24dp on tablets.
- Section gap: 24dp. Card inner padding: 16dp. Between label and control: 8dp.
- Card radius: 16dp for large cards, 12dp for small cards. Button radius: 12dp full width, 999dp for chips.
- Elevation: use 0dp to 1dp with a soft 1dp border, not heavy shadows. Flare Mode uses border, not shadow.
- One column on phones. Two columns only on tablets for Timeline plus detail, never for check-in.

### 2.4 Shape, texture, and imagery
- No stock photos. No AI people. No 3D blobs. If you need an illustration, use a simple line diagram, e.g. timeline line, pain scale line, not a character.
- Texture: subtle paper warmth in background, not pattern that distracts. Use dividers sparingly.
- Icons: filled Material symbols, 24dp, with text label. Never icon alone for critical actions. Never emoji as icon.
- Charts: simple, honest, labelled. No 3D, no gradient fills, no smoothing that hides gaps. Show gaps as gaps. Show sample size under every chart.

## 3. Responsive and clear: layout rules for every screen

### 3.1 Responsive means hands, eyes, and devices
Responsive is not only screen size. It is:
- One hand use: primary action in thumb reach, bottom 60 percent of screen. Top bar is for title and back, not for primary action.
- Shaky hands: 48dp minimum target, 8dp minimum gap between targets, no tiny close X in corner. Use a clear Done or Close button.
- Bright light and dark room: Flare Mode is one tap from Home and from Check-In. No hunting in Settings.
- Small phones to tablets: content max width 640dp, centered on tablets. Check-in stays one column even on tablets.
- Rotation: no loss of draft. Partial check-in survives rotation, background, and app kill.
- Slow moments: show skeleton or immediate saved state, never blank white screen. Save is instant, show Saved quietly, not a blocking spinner.

### 3.2 Clear means hierarchy and scannability
Every screen follows this order:
1. What is this, in 1 line.
2. What do I do, as primary action.
3. Details, collapsed or below.
- Screen title tells the job, e.g. Check-In for Today, Export Prep, Insights. Not Welcome Back or Your Journey.
- Labels above controls, not placeholder text inside controls that disappears.
- Selected state is obvious: filled chip plus check plus label change, not color alone.
- Errors are inline, next to the field, in plain language, with how to fix. Never a toast alone for a failed save.
- Empty states are helpful, not sad. E.g. No life events yet. Add one from Timeline when something matters. Not No data found.

### 3.3 Nice means tactile and consistent
- Pressed state: slight scale 0.98 plus darker surface, 80ms. No bounce.
- Selected chip: filled accent plus check icon plus label. Unselected: outlined, calm.
- Slider: large thumb, 48dp touch area, value label always visible, e.g. Pain 6. Never a slider without a number.
- Toggle: clear on and off with label plus state text, e.g. Include life events: On. Never toggle alone without label.
- Cards: one border, one radius, one padding. Same card everywhere. Do not invent a new card per screen.


## 4. Components: one way to do each thing

Use these exact components everywhere. Do not invent a second version.

### 4.1 Buttons
- Primary: full width or large, filled accent, white text, 48dp min height, 12dp radius, label is a verb plus object, e.g. Save check-in, Generate PDF, Add treatment. One per screen.
- Secondary: outlined, same height, e.g. Add detail later, Preview export.
- Text button: for low priority, e.g. Skip for now, Dismiss. Never use text button for primary save.
- Destructive: outlined red, with typed confirm for delete, e.g. Delete all data. Never a red filled button for normal actions.
- Disabled: 40 percent opacity, with reason nearby, e.g. Generate disabled until date range is chosen. Never disabled with no explanation.
- Loading: button shows quiet spinner plus label stays, e.g. Saving. Never a full screen blocking spinner for a save.

### 4.2 Chips and selection
- Multi select chips: outlined, 40dp height, label plus check when selected. Used for pain locations, function impact, quality, pattern.
- Single select: same chip, only one can be selected. Used for Good Day Yes or No, bleeding level.
- Chip group: label above, chips wrap, 8dp gap. Never a chip without a group label.
- Never use chips for navigation. Chips are for data entry only.

### 4.3 Sliders and scores
- Pain, fatigue, bloating, mood: slider 0 to 10 with number always visible, plus word anchors at ends, e.g. 0 No pain, 10 Worst pain.
- Thumb is large, track is thick, tap anywhere on track to set value. Drag must work with TalkBack and keyboard.
- Show value in a large number above slider. Do not hide value in a tooltip.
- After change, show Saved quietly. Do not show a popup for every slider move.

### 4.4 Cards and lists
- Check-in card: title, one line summary, status chip, e.g. Partial, tap to finish, plus chevron. Tap opens detail.
- Insight card: title, one sentence pattern, sample size, e.g. Often seen before flares, Based on 22 logged days. No diagnosis language.
- Timeline row: date on left, dot on timeline line, event title, one line detail. Life events use a different dot plus label, not a different card style.
- List rows: 64dp min height, title 16sp, subtitle 14sp secondary, trailing icon or value. Tap target is whole row.

### 4.5 Inputs, forms, and dialogs
- Text field: label above, helper below, 56dp height, outlined, clear error below field. Never placeholder as label.
- Date picker: native, with clear selected date shown as text, e.g. 14 May 2026. Never a custom calendar that breaks TalkBack.
- Dialogs: only for destructive or safety actions. Title, one clear sentence, two buttons max, e.g. Delete all data, Cancel. Never a dialog for normal save.
- Bottom sheet: for detail cards and export toggles on phones, not for critical safety. Red-flag prompt is full screen, not a bottom sheet.
- Search: only where needed, e.g. care team, treatments. Search field is always visible, not hidden behind an icon.

### 4.6 Navigation and structure
- Bottom navigation, 4 items max: Home, Check-In, Timeline, Insights. Export is reached from Home and from Timeline via a clear button, not a fifth tab that clutters.
- Top bar: back plus screen title plus one overflow action at most. Never 3 icons in top bar.
- Home is the hub. It shows: Today status, primary action for today, Top Question, last logged in neutral language, Flare Mode toggle, and a calm nudge to Export Prep when a review is near. No feed, no social, no news.
- Check-In is always reachable in 1 tap from Home, even from Insights or Timeline.
- Back always goes to where the user came from. Never back to a splash or login loop.
- Deep links: export, check-in for a date, and Top Question editing must be reachable from Home, not buried.

## 5. Screen patterns: what each screen must look like

### 5.1 Home: what do I need today
Layout top to bottom:
1. Date plus Last logged: 2 days ago, neutral.
2. Today card: one primary action. If no check-in today: Log today, plus secondary Same as yesterday and Log a bad day. If check-in done: Today saved, plus Edit.
3. Top Question card: if set, show question plus Edit. If not set, show gentle prompt: Add your top question for your next review, plus Add button. Never invent one.
4. Flare Mode row: toggle plus short explainer, e.g. Larger targets, low glare.
5. Export Prep teaser: only if user has 7 plus logged days, e.g. Ready to prep for your review, plus button. Not a banner every day.
Visual: warm paper background, one accent button, rest calm. No hero, no illustration, no gradient.

### 5.2 Check-In: how am I today, quickly
Layout:
- Title: Check-In for Today, plus date.
- Tier 1A always visible: Overall Pain slider plus number, Top Pain Locations chips, Function Impact chips, Good Day Yes or No.
- Primary button: Save, always visible at bottom, not scrolling away. Secondary: Same as yesterday.
- Tier 1B below: expandable detail cards, 1 tap to expand, collapsed by default on a bad day, remembered preference otherwise. Each card shows a one line summary when collapsed, e.g. Sleep: 6 hours, Poor sleep.
- Tier 2 below detail: Voice Note, Rotating Prompt, Auto Tags, Custom Questions. Each is a separate card, not a long form.
- Partial: top shows Partial, tap to finish, plus Saved quietly after each change. Never a blocking progress bar that says 40 percent complete.
- Mood card: labelled Strictly optional, with note: Mood is never used for badges or streaks. Collapsed by default if user never uses it.
- Keyboard: Next moves to next field, Done saves. No field traps focus.

### 5.3 Flare Mode and Log a bad day
- Flare Mode toggle is on Home and in Check-In header. When on: larger spacing, reduced density, low glare, bigger targets, fewer cards visible, only Tier 1A plus Log a bad day.
- Log a bad day flow: 1 tap from Home opens a prefilled check-in, pain from last pain or 7, function Bedbound or Stayed home, Good Day No. User can tap Save in 1 more tap, total under 3 taps, or tap Add detail. No forced detail.
- Suggestion: when pain is 7 or more, show one gentle inline suggestion: Turn on Flare Mode, plus Yes and Not now. Never auto switch, never show it as a popup that blocks saving.

### 5.4 Timeline: what happened over time
- Chronological list, newest first, grouped by week. Each row: date, pain number, function, major events, e.g. Treatment changed, Surgery, Scan, Life event.
- Filters: All, Flares, Treatments, Life events. Filters are chips at top, one tap, with result count.
- Life event entry: Plus Life event button at top and in Check-In overflow. Form: date, title max 120, type, optional note. Never a full module.
- Empty state: No life events yet, with Add button. No placeholder events.
- Tap a day opens that day check-in for edit. No dead ends.

### 5.5 Insights: what pattern should I notice
- Top: Baseline card. If enough data: Rolling 30 day average on good days, with numbers. If not: Not enough good days yet, with explainer and how many more good days are needed. Never a fabricated baseline.
- Next: Flares card, list with start, end, recovery time, plus Flare ongoing if over 14 days.
- Next: Treatment response card, with before and after numbers, sample size, and overlap flag if another treatment changed. Language: Based on 22 logged days, Another treatment changed in this window, effects may overlap.
- Next: Recurrence watch, with 3 to 4 plain sentences, not charts alone. E.g. Good day ratio is falling. Pain is shifting from cycle linked to constant.
- Next: Triggers card, labelled Often seen before flares, with top tags and counts, plus note: This is a pattern, not a cause.
- Next: Side-effect burden, ranked list with frequency and persistence since treatment start.
- Every insight has a source line: which dates, how many days, what is missing. No insight without evidence.

### 5.6 Export Prep and Export: what do I share, what do I hide
- Export Prep layout: date range selector, Top Goals chips, Top Question callout, then 5 redaction toggles, each with label plus what it hides, plus live preview count, e.g. 3 categories hidden.
- Toggles are large, with On and Off text, not color alone. Turning a toggle off immediately updates the preview.
- Two clear outputs: One-Page Clinician Summary (Version A) and 90-Day Visual Timeline (Version B). Each has a one line description of who it is for and a Generate button.
- After generate: show snapshot line, e.g. Snapshot: 1 Mar to 30 May 2026, generated 29 Nov 2026, plus Share and View buttons. Later edits do not change this PDF.
- Redaction must be visible: hidden categories are gone, not blurred with a note that says hidden. Filename never includes name or DOB.
- Share sheet: system share, via FileProvider, with neutral filename, e.g. EndoLog_2026-05-30_Summary.pdf, not a name.

### 5.7 Settings, Privacy, and Delete
- Settings grouped: Appearance (Flare Mode, font), Privacy and Lock (biometric, backup, export, delete), About (version, data safety).
- Biometric lock: toggle plus explainer, Locks after 60 seconds in background.
- Backup: Create backup, Restore backup, with passphrase explainer in plain language. Never store passphrase.
- Delete: Delete all data, requires typing DELETE, with clear list of what will be deleted: check-ins, audio, backups key material. Never a one tap delete.
- Empty and error states: plain language, one action, e.g. Backup failed, Try again, Check storage.

## 6. Responsive behaviour: how it should feel to play with

### 6.1 Touch and feedback
- Every tap gives instant feedback in under 100ms: pressed state, haptic tick, or state change. Never a dead tap.
- Save is instant and quiet. Show Saved in a small inline label, not a toast that covers content, not a popup.
- Undo: after delete or tag removal, show Undo for 5 seconds. Undo is better than Are you sure for reversible actions.
- Swipe: swipe to delete is allowed only with Undo and with a clear label. Never swipe as the only way to delete.
- Long press: never required. All actions must be reachable by tap, keyboard, and TalkBack.

### 6.2 Playing means exploring safely
- Users should be able to explore without fear of breaking data or sharing it.
- Preview before generate. Toggle before share. Draft before save.
- Check-in can be started, left, and resumed. Nothing is lost on rotation, background, or app kill.
- Users can try Flare Mode on and off without losing data. Users can try a toggle in Export Prep and see preview change without generating.
- No irreversible action without typed confirm or explicit second tap plus Undo where possible.

### 6.3 Loading, empty, and error states
- Loading: skeleton for lists, inline spinner for buttons. Never a full screen spinner for a save.
- Empty: helpful, calm, with one action. E.g. No treatments yet, Add your first treatment. Not No data.
- Error: plain language, what happened, what to do, one button. E.g. Could not save, Check storage and try again, plus Try again. Never a code or stack trace.
- Offline: works fully in airplane mode. Show Offline, saved locally, quietly. Never a blocking No internet screen.
- Permission denied: explain why, offer text fallback, plus Open settings. Never a dead end.


## 7. Motion: calm, predictable, respectful

Motion should help understanding, not show off.
- Duration: 150ms to 250ms for UI transitions, 80ms for pressed states. Never 800ms animations for navigation.
- Easing: ease out for entering, ease in for leaving. No bounce, no spring overshoot, no elastic.
- What moves: only the thing that changed. Expanding a detail card moves that card only. Saving does not animate the whole screen.
- Flare Mode transition: instant theme change, no flash, no white flash. Test in dark room.
- Reduced motion: respect system reduced motion and animator settings. If reduced motion is on, use fade or no animation, never slide or scale.
- No auto playing animation, no looping video, no carousel that moves on its own.
- Haptics: light tick for selection and save, slightly stronger for red-flag prompt. No haptic for every slider tick. Never haptic as the only feedback.

## 8. Content and copy: clear, kind, honest

### 8.1 Voice
- Voice: warm, direct, adult, calm. Like a good clinician plus a trusted friend, not a coach, not a cheerleader.
- Sentences: short, plain, one idea. Use you, not the user. Use we only for what the app does, e.g. We saved your check-in locally.
- Numbers: always with context. Pain 6, not just 6. 3 missed of 28 expected, not 89 percent. Based on 22 logged days, not Based on your data.
- No jargon without explainer. If you use adherence, add one line: Adherence means taken divided by expected in this window.

### 8.2 Copy rules from spec, enforced in UI review
- Zero guilt: Last logged: 2 days ago. Never You missed 2 days, You are behind, You broke your streak.
- No streaks, no badges, no confetti, no motivational slogans.
- No diagnosis: Insights are patterns for discussion, not diagnosis. Use Often seen before flares, not Causes flares.
- No causation: Triggers are co occurrence, not proof.
- No invented Top Question: if none, show No top question set.
- No invented baseline: if fewer than 5 good days, show Not enough good days yet.
- No shame in empty states. No sad illustrations. No red for normal low scores.
- Red-flag copy: calm, clear, actionable. Consider urgent care, plus NHS 111 or 999, plus Call emergency services, plus I have got help or Dismiss. Never Alarm, Emergency, Danger in large red caps.
- Notification copy: neutral, no clinical data. EndoLog: how are you feeling after your dose. Never drug name or pain score on lock screen.
- Export copy: plain, clinical, scannable. Header, Top Question callout, Snapshot, Treatment and Adherence, all with labels and numbers.

### 8.3 Labels that must stay exact
Use these exact labels everywhere, in UI and in export, so users learn them once:
- Overall Pain, Top Pain Locations, Function Impact, Good Day, Pain Quality, Pain Pattern, Fatigue, Bleeding, GI and Bladder, Sleep, Mood (Strictly optional)
- Same as yesterday, Log a bad day, Partial, tap to finish, Saved
- Top Question, Top Goals, One-Page Clinician Summary, 90-Day Visual Timeline, Export Prep
- Often seen before flares, Not enough good days yet, Flare ongoing, Based on X logged days, Another treatment changed in this window, effects may overlap
- Include sexual pain or intimacy logs, Include fertility goals and status, Include mood and anxiety entries, Include free text notes and voice transcripts, Include life events
- Last logged: X days ago, Never You missed

If you need a new label, add it to this list in your PR and update all screens that use it.

## 9. Accessibility: not a checklist at the end, a design input

- Touch: 48dp minimum for every interactive element, 8dp gap. Test with a thumb, not a mouse.
- Text: 16sp minimum body, 4.5 to 1 for body, 7 to 1 for critical text in Flare Mode. Test with Accessibility Scanner on Home, Check-In, Export before M6.
- TalkBack: content description on every chip, slider, button, toggle. Order must be logical: title, then primary action, then details. Test with TalkBack on, eyes closed, for Check-In and Export.
- Keyboard and switch access: full operability for check-in and export. Tab order follows visual order. Focus is visible, not a faint outline.
- Font scaling: 1.3x without clipping, overlap, or cut off buttons. Test every screen at 1.3x.
- Colour: never the only signal. Pain, flare, red-flag, selected, and error all use labels plus icons plus text.
- Reduced motion: respect it. No auto animation.
- Cognitive load: one job per screen, collapsed detail by default on bad days, clear undo, no time pressure, no countdown.
- Manual QA matrix for every milestone: 5 profile states, partial and full check-in, Flare on and off, TalkBack on and off, font 1.3x. If a combo fails, it is a P1 issue in issues/.

## 10. UX QA and anti slop review

### 10.1 Before you call a screen done, check these 12 questions
1. Can a tired person do the main job in under 60 seconds, or under 3 taps for Log a bad day.
2. Is there one primary action, not five.
3. Is the screen scannable in 5 seconds. Title, action, details, in that order.
4. Does it work at 1.3x font, with TalkBack, in Flare Mode, in airplane mode.
5. Does it show sample size, date range, and what is missing, not a fake certainty.
6. Does it allow partial, edit, undo, and exit without loss.
7. Does it use real fixture data, not lorem ipsum or perfect data.
8. Does copy feel calm and zero guilt, with no streaks, badges, or slogans.
9. Does it avoid gradient, glass, neon, emoji as icon, stock illustration, and centered paragraphs for functional screens.
10. Does privacy feel real: no clinical data on lock screen, toggles visibly change preview, share needs explicit tap.
11. Does it feel responsive: instant tap feedback, quiet Saved, no blocking spinner, no dead tap.
12. Would it feel trustworthy at 2am during a flare. If not, what would you change first.

### 10.2 Slop test: screenshot test
Take a screenshot of the screen, blur the logo, and ask: could this be any app. If yes, it fails.
- Fix by: adding real EndoLog content (Top Question, pain numbers, adherence with denominator), using warm paper plus deep teal, using left aligned hierarchy, removing generic hero and glass cards, adding one clear primary action and honest empty or partial states.

### 10.3 Usability test script for each milestone build
- 5 users, include at least 2 who have flare days. Tasks: Log today in under 60 seconds, Log a bad day in under 3 taps, Add treatment and check adherence text, Set Top Question, Generate export with one toggle off and check preview, Turn Flare Mode on and off.
- Ask: What was confusing. What felt fast. What felt calm. What would you change. What felt like another app.
- Log results in work/ log for that milestone hardening task, plus issues/ for P0 or P1 findings.

## 11. Handoff: designer to developer, developer to designer

- Designer delivers: screen in light, Flare Mode, and 1.3x font, plus TalkBack order, plus empty, partial, error, and loading states, plus copy exactly as written. No Figma only, no lorem ipsum.
- Developer implements: one component per pattern in Section 4, tokens from Section 2, not hardcoded colors or sizes. If a token is missing, add it to the theme and to this guide, do not hardcode in the screen.
- If design and DEVELOPER_GUIDE disagree, stop and open a decision issue in issues/. Do not invent a new pattern in code.
- If a screen needs a new component, propose it in PR with: name, when to use, when not to use, states (default, pressed, selected, disabled, error), TalkBack label, and 1.3x screenshot. Add it to this guide.

## 12. Do and Do Not gallery (use in reviews)

Do:
- Warm paper background, one deep teal primary button, left aligned hierarchy, real numbers with context.
- Large chips with check plus label, slider with number always visible, toggle with On and Off text.
- Timeline with date, dot, title, one line detail, and sample size under every chart.
- Export Prep with 5 large toggles, live preview, snapshot line, and neutral filename.
- Calm red-flag prompt: what was logged, Consider urgent care, NHS 111 or 999, Call emergency services, I have got help or Dismiss.
- Quiet Saved, Undo for 5 seconds, helpful empty states with one action.

Do Not:
- Purple blue gradient, glass cards, neon, 3D blobs, stock AI people, emoji as icons.
- Centered paragraphs for functional screens, 5 competing buttons, tiny close X, placeholder as label.
- Slider without number, toggle without label, chip without group label, chart without sample size.
- Bare percent adherence, invented Top Question, placeholder life events, fabricated baseline.
- Confetti, streaks, badges, motivational slogans, You missed X days, Alarm in large red caps.
- Blocking spinner for save, No internet full screen, toast alone for failed save, dead tap with no feedback.
- Fake perfect data, lorem ipsum, hero image that says nothing.

---
Guide owner: PM plus Design plus Tech Lead. Update this guide in your PR when you add a component, change a pattern, or fix a slop issue. Note the guide change in your work/ log Handoff.

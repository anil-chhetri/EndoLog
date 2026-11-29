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

## 1. Design principles

### 1.1 Calm first, not loud first
EndoLog is used on bad days. Calm wins over clever.
- Use warm neutrals, soft edges, generous white space, low contrast backgrounds, not saturated color blocks.
- Let one thing stand out at a time. If everything is bold, nothing is clear.
- Empty space is not wasted space. It is breathing room for a person in pain.

### 1.2 One clear job per screen
Every screen answers one question:
- Home: What do I need today.
- Check-In: How am I today, quickly.
- Timeline: What happened over time.
- Insights: What pattern should I notice.
- Export Prep: What do I want to share, and what do I want to hide.

### 1.3 Low energy by default
- Most common action in 1 tap from Home. Second action in 2 taps. Never 4 taps for logging a bad day.
- Pre-fill where safe. Offer Same as yesterday. Allow partial. Never force 20 inputs.
- Large targets, large text, forgiving taps.

### 1.4 Honest and forgiving
- Show sample size, uncertainty, and what is missing.
- Never punish gaps. Never use red for shame.

### 1.5 Playful means safe to explore, not gamey
- Taps feel responsive. Things move predictably. Nothing jumps.

### 1.6 Private by feel, not only by code
- No clinical data on lock screen. Neutral notification copy only.

## 2. Visual system: color, type, spacing, shape

### 2.1 Color: warm, grounded, low glare
- Background, light mode: warm off white (#FAF7F2 paper, not #FFFFFF).
- Surface: #FFFFFF for cards on warm background, with soft border (#E5DFD5), not heavy shadow.
- Ink: #1C1A17 for primary text, #5A5650 for secondary text.
- Accent: deep muted teal (#0F6B5E) for primary actions and selected states.
- Secondary accent: warm clay (#C26A4A) for highlights like Top Question callout, not for errors.
- Alert: muted amber (#B26A00) for caution, deep muted red (#9E2A2B) only for red-flag safety prompt.
- Flare Mode: backgrounds #121212 and #1E1E1E, no pure white surfaces. Text high contrast (#F0EDE8), 7:1 for critical text. Accent #4DB6A6. Reduced density, larger spacing.

### 2.2 Typography
- Font: system sans, Material 3 type scale. One font family only.
- Body: minimum 16sp. Small labels minimum 13sp, only for captions, never for actions.
- Screen title 22sp to 24sp, semibold, left aligned. Section title 16sp to 17sp, semibold.
- Tabular numbers (`tnum`) for pain scores, days, adherence.
- Scaling: must support system font scaling to 1.3x without clipping or cut off buttons.

### 2.3 Spacing and layout
- 8dp grid. Screen side padding: 16dp on phones, 24dp on tablets. Content max width 640dp.
- Section gap: 24dp. Card inner padding: 16dp. Between label and control: 8dp.
- Card radius: 16dp large, 12dp small. Button radius: 12dp, chips 999dp.
- Elevation: 0dp to 1dp with soft 1dp border.

## 3. Responsive, clear, and component rules
- 48dp minimum touch target, 8dp gap.
- Bottom navigation, 4 items max: Home, Check-In, Timeline, Insights. Export reached from Home and Timeline.
- NavigationRail on Medium/Expanded screens.
- Exact labels maintained across UI and export:
  - Overall Pain, Top Pain Locations, Function Impact, Good Day, Pain Quality, Pain Pattern, Fatigue, Bleeding, GI and Bladder, Sleep, Mood (Strictly optional)
  - Same as yesterday, Log a bad day, Partial, tap to finish, Saved
  - Top Question, Top Goals, One-Page Clinician Summary, 90-Day Visual Timeline, Export Prep
  - Often seen before flares, Not enough good days yet, Flare ongoing, Based on X logged days, Another treatment changed in this window, effects may overlap
  - Last logged: X days ago

---
*Guide owner: PM + Design + Tech Lead.*

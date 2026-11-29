# M0 — Project Setup (T00–T01) → Build 0

## Goal
A clean, empty app that launches, navigates, and enforces guardrails — plus signed decisions so M3/M6 never need rework.

## Tasks in detail

### T00 — Decisions Before Coding + Spikes [BLOCKS M3/M6]
- **User-visible:** Signed decision log unblocking T12 + T27.
- **In:** Transcription spike (A on-device vs B cloud, APK size, accuracy in noise, battery), PDF spike (PdfDocument vs iText/PdfBox, pagination + metadata), emergency locale (default UK NHS 111/999), flare-threshold validation plan (>=2 / >=7 / 24h, 30 vs 30–90d), backup passphrase UX.
- **Out:** No UI, no DB.
- **Depends On:** — first task.
- **Plan:** Spike transcription on 2 devices (quiet + noisy) → Spike PDF with 90-day fixture → Draft red-flag copy for clinical/legal → Log in work/T00.
- **Testcases:** Airplane-mode transcription works (A) OR consent flow documented (B). PDF metadata stripped in spike. All 5 decisions have Owner + Date.
- **Acceptance:** work/T00 Done, decisions signed.

### T01 — Project Skeleton
- **User-visible:** Tester installs app, sees Home / Check-In / Timeline / Export placeholders, navigates without crash, font 1.3x without clipping.
- **In:** Single Activity + Compose Navigation, MVVM + Clean (:app, :core:data, :core:domain), Hilt, Coroutines+Flow, Material 3, DataStore stub, lint: fail build if Retrofit/OkHttp added without review, CI, minSdk 26, targetSdk = latest Play-required.
- **Out:** No DB, no features, no network.
- **Depends On:** T00.
- **Plan:** Scaffold modules → Navigation graph → Placeholder screens → Theme tokens (Flare tokens reserved) → CI.
- **Testcases:** Navigation loads. Launch → Home visible. Rotate, font 1.3x, TalkBack on Home. CI build + lint pass.
- **Acceptance:** APK installs, no crash on rotation/font scaling, CI green.
- **Build:** Build 0 — Skeleton APK.

## What is NOT in this build
No DB, no onboarding, no check-in, no export. Tell testers: this is scaffolding only.

## Exit Gate
- [ ] App launches, navigation works, CI green
- [ ] work/T00 + work/T01 logs Done
- [ ] No open P0

## User Test Pack — Build 0
**Who:** 1–2 internal testers. **Script:** Install → Navigate all tabs → Rotate → Font 1.3x → TalkBack Home. **Ask:** Any crash? Any clipping? **Report:** issues/ISSUE-*.md.

# ISSUE-002 — Clinician Validation of Signal Engine Flare Thresholds & Windows

- **Severity:** P1 (Required before M5/M6 release; does not block M0–M4)
- **Status:** Open — Externalized in `SignalEngineConfig` in T00, awaiting clinician validation before M5 Exit Gate
- **Blocks Task / Milestone:** T22 / M5, T23 / M5
- **Owner:** PM + Clinical Advisor

## Context
Per Developer Guide §7.4 and T00, flare thresholds (`painDelta >= 2`, `absolutePain >= 7`, recovery `within 1 point for 24h`, ongoing cap `14 days`) and windows (`30 days` baseline/pre vs `30–90 days` post-treatment) must be validated with a clinician and stored as configuration, never requiring a Room DB migration to tune.

## Options Considered
1. Externalized `SignalEngineConfig` in `:core:domain` — selected in T00.
2. Hardcoded constants or DB-baked thresholds — rejected.

## Decision & Rationale
`SignalEngineConfig` created in `:core:domain` during M0 so M5 Signal Engine consumes configurable thresholds from day one.

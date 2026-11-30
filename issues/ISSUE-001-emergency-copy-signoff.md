# ISSUE-001 — Clinical/Legal Sign-Off on Emergency Guidance & Red-Flag Copy

- **Severity:** P1 (Release Gate for M2/M6; does not block M0/M1)
- **Status:** Open — Decision logged in T00, awaiting formal clinical/legal sign-off before M2 ships
- **Blocks Task / Milestone:** T10 / M2, T29 / M6
- **Owner:** PM + Clinical/Legal Advisor

## Context
EndoLog V1.1 defaults to UK NHS 111 / 999 guidance (`EmergencyGuidanceConfig.ukDefault()`) rather than hardcoding US 911. The 6 red-flag criteria and calm full-screen safety copy ("Consider urgent care", NHS 111 / 999 guidance, "Call emergency services" via `ACTION_DIAL`, "I've got help / Dismiss") require formal clinical and legal sign-off before M2 Exit Gate.

## Options Considered
1. UK NHS 111 / 999 configurable default (`EmergencyGuidanceConfig`) — selected in T00.
2. Hardcoded US 911 — rejected per Developer Guide §7.3 & §12.

## Decision & Rationale
Implemented `EmergencyGuidanceConfig` in `:core:domain` as configurable data (defaulting to UK NHS 111 / 999) so copy and numbers can be updated or localized without touching UI or DB schema. Final copy sign-off must be filed here before closing T10.

## M2 Engineering Status (2026-11-30)
- Implemented `RedFlagEvaluator` (6 exact cases + near-miss guards) and calm full-screen `RedFlagSafetyDialog` in Build 2 (`1.0.0-m2`) using `Intent.ACTION_DIAL`, UK NHS `111` / `999` copy, and non-blocking save + `"I've got help / Dismiss"` audit timestamp.
- **Still Required Before Closing:** Formal review & sign-off signature from PM and Clinical/Legal Advisor confirming final wording.

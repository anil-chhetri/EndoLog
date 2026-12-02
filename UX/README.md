# UX/ — UI & UX Change Workflow

This folder is the single source of truth for **screen-specific UI and UX improvements** in EndoLog.

## Mandatory AI & Contributor Workflow
1. **Read Context First:** Before brainstorming, planning, or editing any UI code, always read:
   - `UX/CONTEXT_MAP.md` (routes, screens, ViewModels, components, theme, tests)
   - `UX/UI_UX_CRITERIA.md` (progressive disclosure, Flare Mode, accessibility, `testTag` rules)
2. **Create a Targeted Spec First:** Copy `UX/TEMPLATE-uiux-change.md` to `UX/UIUX-XXX-<short-slug>.md`.
3. **Plan Before Coding:** Complete the **Problem**, **Options Considered**, **Target UX Architecture**, and **Implementation Plan** sections inside the `UIUX-XXX` file before touching any Kotlin/Compose or XML files.
4. **Approval Gate:** Present the plan to the user and wait for explicit approval before modifying application source files.
5. **Track Status:** Update `UX/INDEX.md` whenever a UI/UX change is created, approved, or resolved.

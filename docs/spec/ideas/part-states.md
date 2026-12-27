---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Part states

**Status:** Draft
**Date:** 2026-12-27
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** design-gallery, screenshot-checks

## Problem Statement

How might we know which states each design part needs, and notice when one is missing?

## Context

Our buttons cannot show that they are working, our fields cannot show an error, and pages draw their own spinners and dividers. Downloads need all of these.

## Recommended Direction

Keep one table in `docs/android/parts.md` with a row for each design part and a column for each state. A unit test reads it. A new part without a row fails, and so does a row whose part is gone. Each cell holds `yes`, `later` or `no`.

Finish states that current pages or downloads use. An action that is null turns a part off everywhere, as `SonnetButton` already does. Pages use shared spinners, bars and dividers, and our `material` rule stops allowing Google's own.

## Alternatives Considered

| Reference | Version | Last updated | Use |
|---|---|---|---|
| Android Compose component list | web page | 2025-07-11 | Main list of parts |
| Component Gallery | web page | 2026-12-21 | Second look for missing parts |
| IBM Carbon | 11.123.0 | 2026-12-16 | States of text fields |
| Nielsen Norman Group, button states | article | 2025-04-25 | States of buttons |

A list used once, without a table, was simpler. Gaps would return with each new part.

## MVP Scope

A table, its test, shared indicators, a busy button, field errors, and a turned off state for icon buttons, rows, switches and sliders.

## Not Doing (and Why)

- Hover — it comes with our desktop version
- Read-only fields — no page needs one
- Parts that no page uses — we would guess their design

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | A new part without a row fails | Remove one row and run `just android` |
| Must-be-true | Pages look as before | Compare gallery pictures and walk through our app |
| Should-be-true | A null action reads well at each call | Review callers when downloads use them |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

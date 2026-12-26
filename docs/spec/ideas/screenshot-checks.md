---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Screenshot checks

**Status:** Draft
**Date:** 2026-12-26
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** design-gallery, shared-sizes

## Problem Statement

How might we notice that a change made something look different, before a person does?

## Context

Our other checks read code. None of them sees a page. A shared part appears on many pages, and one small edit can move all of them.

## Recommended Direction

Compare a picture of each gallery sample with a saved one. Use Compose Preview Screenshot Testing through AGP test suites. One preview receives every sample as a parameter, which means that a new sample gets its pictures without new test code.

Record three looks: dark, Soft light, and dark with text at 140%. Record at 240 dpi, which keeps 135 pictures below 3 MB.

Samples get unlimited height. This tool measures a sample, then draws it in a space of exactly that height, and a wrapping row drops its last line when a fraction of a pixel is missing. Our pages scroll and never meet that limit.

## Alternatives Considered

| Tool | Release | Date | Result |
|---|---|---|---|
| Compose Preview Screenshot Testing | 0.0.1-alpha18 | 2026-12-14 | Chosen. Runs without an emulator on our versions, about 40 seconds |
| Roborazzi | 1.84.0 | 2026-12-25 | Fallback. Needs Robolectric and its own test code |
| Emulator screenshots | — | — | Slow, and an emulator must run |

## MVP Scope

One test suite, one recipe that records, and a step in `just android` that compares.

## Not Doing (and Why)

- Whole pages — they need made-up sources and stored data, which is separate work
- Open menus, sheets and dialogs — they draw in windows of their own
- detekt on this suite — it cannot resolve classes of a test suite yet, and one small file lives there
- Pictures of real covers — they belong to other people

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | A small change fails | Widen one button by 1 dp and expect three findings |
| Must-be-true | An unchanged sample passes | Record twice and in another order, and compare files |
| Should-be-true | Pictures match on other systems | Run on Linux before anyone else contributes |
| Should-be-true | An experimental tool stays usable | Read its release notes when AGP moves, and switch to Roborazzi if it breaks |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

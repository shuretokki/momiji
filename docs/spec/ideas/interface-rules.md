---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Interface rules

**Status:** Draft
**Date:** 2026-12-25
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** —

## Problem Statement

How might we stop interface mistakes that we already fixed by hand?

## Context

Press highlights did not match their buttons, list tiles lost their state when an order changed, and covers flew between two lists. Each one passed every check, because nothing described how a page may use these parts.

## Recommended Direction

Keep one tested version of each part in our design folder. Ban raw imports of press, selection, list and shared cover calls everywhere else with detekt ForbiddenImport, and name a replacement in each message. Ban fixed `height` there as well, because large text gets cut off. Ban Material `Button` outside `design/` for `SonnetButton`, which holds every button color and size. Ban Material text buttons, icon buttons, filter chips, alert dialogs and bottom sheets there too, because pages drifted apart when each one styled its own. Run commit hooks without a Gradle daemon, because a hook waits until a new daemon exits.

Keep `outlined`, `RoundedCornerShape` and `pressRow` in `design/`.
Use `surface` for cards and `PressRow`, `ActionRow` or `LinkRow` for taps.
Keep `sp` and `em` in `design/` and `reader/Chapter*.kt`.

## Alternatives Considered

- compose-rules 0.7.0 checks order of press and clip, yet has no rule for press styles or list keys. It also overlaps with compose-lints, which we already run.
- Konsist 1.0.0-beta.1 can express these rules as tests. It adds a dependency for a job that detekt already does.
- A custom detekt rule could find a missing list key directly. It needs its own module and tests, while a small wrapper with a required key gives a similar result.

## MVP Scope

Press styles in design/Press.kt, keyed lists in design/KeyedItems.kt, rules in android/app/detekt.yml, and a hook that ends within a minute.

## Not Doing (and Why)

- Custom detekt rules — built-in rules cover these cases
- Screenshot tests — planned as separate work

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | A forbidden import fails our checks | Add a file with raw `clickable` and lazy `items`, run `detektDebug`, and expect two findings |
| Should-be-true | Shared press styles cover every page | Convert each page without an exception outside `design/` |
| Might-be-true | A commit hook ends within a minute | Time a commit after stopping every Gradle daemon |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

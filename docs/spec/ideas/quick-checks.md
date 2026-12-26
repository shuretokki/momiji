---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Quick checks

**Status:** Draft
**Date:** 2026-12-27
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** —

## Problem Statement

How might we hear about a mistake within a minute of making it?

## Context

Our Android checks took about four minutes in one run. Style, code rules and unit tests need about 35 seconds of that. Four of five failed runs on one day failed in that short part, yet each one waited for everything. Gallery pictures took 28 seconds even when nothing had changed, because their plugin turns off reuse of earlier results.

## Recommended Direction

Add `just quick` for Kotlin style, code rules and unit tests. Run it after each edit. Keep `just check` before each push with every check it has today.

Skip gallery pictures when their sources, reference pictures and library versions match a run that passed. A failed run leaves no mark and runs again.

## Alternatives Considered

- Fewer checks before a push — hides problems until later
- A file watcher — keeps Gradle and its memory busy between edits
- Android lint inside `quick` — finds real problems, but takes a minute by itself

## MVP Scope

One recipe, one skip rule for pictures, and a line in our contributor guide.

## Not Doing (and Why)

- Parallel Gradle runs — this needs more memory than our computers have free
- A remote build cache — one person builds this project today

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | A changed part still compares pictures | Change one color, run `just android`, and expect a failure |
| Must-be-true | A failed comparison runs again | Run `just android` twice after that change |
| Should-be-true | `just quick` ends within a minute | Time it after an edit |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

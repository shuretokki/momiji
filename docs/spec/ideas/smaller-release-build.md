---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Smaller release build

**Status:** Draft
**Date:** 2026-12-27
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** —

## Problem Statement

How might we give people a small, fast app and still trust that it works like our test builds?

## Context

Our release build kept all unused library code and named a rules file that does not exist. Preview builds skipped shrinking as well. A problem that shrinking causes would have reached people first.

## Recommended Direction

Turn on R8 with `optimization { enable = true }`, which removes unused code and pictures and brings Android's default rules. Preview builds copy this setting from release builds. Every preview that a person tries is then shrunk in a similar way.

Keep no rules of our own. Our libraries bring theirs, and our saved data uses fixed names.

`just android-release` builds a release file. `just check full` runs it too.

## Alternatives Considered

| Option | Version | Date | Result |
|---|---|---|---|
| `optimization` block | AGP 9.5.3 | 2026-12 | Chosen. One line, no rules file |
| `isMinifyEnabled` and `isShrinkResources` | AGP 9.5.3 | 2026-12 | Works, needs three settings and a default rules file |
| No shrinking | — | — | 17.5 MB in place of 7.6 MB |

## MVP Scope

One setting for both build types, one recipe, and a walk through a shrunk build.

## Not Doing (and Why)

- Startup profiles — speed tests on a real phone come first
- Rules that keep page names — Android drops an open page when an app updates
- Permanent signing key — it belongs to our first release

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | Saved data survives an update | Install a shrunk build over an old one |
| Must-be-true | Plugins still run | Open a source, filters, a novel and a chapter |
| Must-be-true | An open page returns after Android closes our app | Close its process, then open it again |
| Should-be-true | Crash reports stay readable | Keep `mapping.txt` beside each published file |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

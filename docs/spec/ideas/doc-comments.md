---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Doc comments

**Status:** Draft
**Date:** 2026-12-28
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** —

## Problem Statement

How might we show what a Kotlin function does when someone hovers over its name?

## Context

Many functions that other files call have no comment, or a comment that skips parameters. No check reports either case.

## Recommended Direction

- Give each function that other files can call a summary, every parameter and a return value.
- Skip return values for functions that return nothing. Skip overrides, tests and generated code.
- Comment private code only where a name and type leave something out. Such a comment is complete as well.
- Add three ast-grep rules: `kdoc-missing`, `kdoc-parameters` and `kdoc-return`. Test each with good and bad code.
- Turn on Detekt's `OutdatedDocumentation`, which compares parameter names with code.
- Run ast-grep in `just quick`.
- Add comments one group of folders at a time. Checks now cover our whole Kotlin tree.
- Remind authors before each push to reread unchanged doc comments above Kotlin functions whose code changed.

## Alternatives Considered

- Detekt's `UndocumentedPublicFunction`. It skips `internal` functions, which make up most of our app.
- Dokka. It builds a website and leaves editor hover cards unchanged.
- Comments on all private code. Most would repeat a name.

## MVP Scope

Checks and comments for nine small folders first, then larger folders in separate pull requests, until checks cover our whole Kotlin tree.

## Not Doing (and Why)

- Check whether a sentence is still true — no tool can read meaning
- Change any code — these pull requests hold comments and checks only

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | Rules report a missing part | Run `just ast-grep`, which tests bad examples |
| Must-be-true | Reminder lists a changed function with an unchanged doc comment | Change a documented Kotlin function's code, then run `just stale` |
| Must-be-true | Only comments change | Compare Kotlin files with comments removed |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

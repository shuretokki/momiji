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
- Cover folders one group at a time. `documented` in our `justfile` and `includes` in `detekt.yml` list finished folders.

## Alternatives Considered

- Detekt's `UndocumentedPublicFunction`. It skips `internal` functions, which make up most of our app.
- Dokka. It builds a website and leaves editor hover cards unchanged.
- Comments on all private code. Most would repeat a name.

## MVP Scope

Checks and comments for nine small folders. Later pull requests add larger folders and then replace both lists with our whole Kotlin tree.

## Not Doing (and Why)

- Check whether a sentence is still true — no tool can read meaning
- Change any code — these pull requests hold comments and checks only

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | Rules report a missing part | Run `just ast-grep`, which tests bad examples |
| Must-be-true | Only comments change | Compare Kotlin files with comments removed |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

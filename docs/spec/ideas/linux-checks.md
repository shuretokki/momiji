---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Linux checks

**Status:** Draft
**Date:** 2026-12-29
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** extends:release-workflows, extends:quick-checks

## Problem Statement

How might we run full checks for every pull request without spending time on duplicate work?

## Context

GitHub runs shared checks on two systems and checks each merge again. A local push also waits for Android lint, screenshots and a debug build.

## Recommended Direction

- Run checks on Linux for pull requests and manual runs. Cancel superseded runs for each pull request.
- Match `just check full` across jobs, including pin validation, offline links, screenshot comparisons, and an unsigned release build.
- Keep our Android job visible on every pull request. Skip setup and builds only when every changed path is known to be independent of Android.
- Run Android on manual checks. Keep build inputs such as version files, test fixtures, shared sources and tool configuration eligible for Android checks.
- Cache Gradle dependencies and distributions, Bun package downloads and mise tools.
- Run shared lint, TypeScript lint and unit tests, and `just quick` before a push. Run `just check full` locally for full coverage.

## Alternatives Considered

- Keep both operating systems. This preserves Windows coverage and repeats shared checks.
- Filter paths at workflow level. A skipped workflow can leave required checks pending.

## MVP Scope

One Linux workflow, one quick push hook, and updated contributor instructions.

## Not Doing (and Why)

- Emulator walks require a device and have their own workflow.

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | Release assembly and screenshot comparisons run on Linux | Run checks manually and inspect Android task results |
| Must-be-true | A pull request that changes only a spec reports Android success | Inspect its Android job and confirm that setup and build steps skipped |
| Must-be-true | Shared inputs still trigger Android checks | Change `version.txt` or `test/samples/filters.json` and inspect job steps |
| Must-be-true | A new commit cancels its superseded run | Push two commits in succession to one pull request |
| Should-be-true | Downloads take less time on repeat runs | Compare setup times and cache results on two runs of one pull request |
| Should-be-true | Linux renders match saved pictures | Compare screenshots on Linux using existing references |

## SpecScore Integration

- **New Features this would create:** none
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

- Do saved screenshots match on Linux?

---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Stricter Kotlin checks

**Status:** Draft
**Date:** 2026-12-27
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** Quick checks

## Problem Statement

How can quick checks catch discarded results and overly broad exception handling during Android development?

## Context

Kotlin already checks unused return values in full mode. `runCatching` also catches unexpected failures, including coroutine cancellation.

## Recommended Direction

Keep Kotlin's compiler flag for unused results. Kotlin 2.5.0's Gradle setting alone let an ignored result of an app function pass in our build. Enable Detekt's `ForbiddenMethodCall` for `kotlin.runCatching` in production code, and catch expected exceptions by type.

## Alternatives Considered

- Replace our compiler flag with Kotlin's Gradle setting. Try again after a Kotlin update.
- Add a Compose rules plugin to Detekt. That requires a new dependency.

## MVP Scope

Use existing build and analysis tools. Check whether Detekt can catch a missing Compose modifier default with its installed rules.

Use Kotlin value classes for plugin sites, novel paths, and chapter paths.
Mixing up these types at a call site fails compilation. Saved data still
uses JSON strings. Unit tests load literal JSON for `novels.json`,
`plugins.json`, and saved routes. Each test checks that writing those values
again produces equal JSON.

## Not Doing (and Why)

- A check for a missing Compose modifier default. Installed Detekt rules have none, and Android lint still finds it.

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
| --- | --- | --- |
| Must-be-true | Full mode still rejects a discarded result | Discard a result from an unannotated app function and compile debug Kotlin. |
| Must-be-true | Detekt rejects `runCatching` | Add a temporary production call and run `detektDebug`. |
| Must-be-true | Kotlin rejects a chapter path where a novel path is required | Pass a `ChapterPath` to `novel()`, compile debug Kotlin, and restore that call. |
| Must-be-true | Saved addresses still use JSON strings | Run saved-data round-trip tests with `mise exec -- just quick`. |
| Must-be-true | Existing checks pass after each step | Run `mise exec -- just quick` after each part. |

## SpecScore Integration

- **New Features this would create:** None.
- **Existing Features affected:** Android checks.
- **Dependencies:** Kotlin and Detekt versions already in use.

## Open Questions

None at this time.

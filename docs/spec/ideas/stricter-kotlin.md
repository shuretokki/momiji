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
- Replace Slack's Android lint checks with Compose rules in Detekt. Three
  Slack checks have no counterpart there: composition local getters, hash
  codes as list keys, and unstable receivers. Both sets stay.

## MVP Scope

Run Compose rules through Detekt in `just quick`. Fix findings while
preserving existing layout, touch targets and deferred state reads.
Allow shared composition locals from `android/app/lint.xml`. Turn on four
rules that are off by default: nesting depth, Material 2 imports, preview
names and unstable collections. No rule is turned off for our whole app.

Run Dependency Analysis through `buildHealth` in our full check. It fails
on a library that nothing uses or that sits in a wrong configuration. It
ignores libraries that arrive through another one, because declaring each
of those adds many lines and catches no mistake.

| Tool | Release | Date |
| --- | --- | --- |
| Compose Rules for Detekt | 0.7.0 | 2026-12-11 |
| Dependency Analysis | 3.21.0 | 2026-11-27 |

Keep `ModifierClickableOrder` active outside `SettingControls.kt`.
`Segment` has a full-height touch target and no ripple. Its inset pill
clips only its visible content.

Use Kotlin value classes for plugin sites, novel paths, and chapter paths.
Mixing up these types at a call site fails compilation. Saved data still
uses JSON strings. Unit tests load literal JSON for `novels.json`,
`plugins.json`, and saved routes. Each test checks that writing those values
again produces equal JSON.

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
| --- | --- | --- |
| Must-be-true | Full mode still rejects a discarded result | Discard a result from an unannotated app function and compile debug Kotlin. |
| Must-be-true | Detekt rejects `runCatching` | Add a temporary production call and run `detektDebug`. |
| Must-be-true | Kotlin rejects a chapter path where a novel path is required | Pass a `ChapterPath` to `novel()`, compile debug Kotlin, and restore that call. |
| Must-be-true | Saved addresses still use JSON strings | Run saved-data round-trip tests with `mise exec -- just quick`. |
| Must-be-true | `buildHealth` rejects an unused library | Confirmed. Adding MockWebServer to our app without using it failed that check. |
| Must-be-true | Earlier effects keep search focus, volume keys and a saved comic place | Confirmed on an emulator with sample content. |
| Must-be-true | Existing checks pass after each step | Run `mise exec -- just quick` after each part. |

## SpecScore Integration

- **New Features this would create:** None.
- **Existing Features affected:** Android checks.
- **Dependencies:** Kotlin, Detekt, Compose Rules for Detekt and Dependency Analysis.

## Open Questions

None at this time.

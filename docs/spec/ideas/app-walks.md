---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: App walks

**Status:** Draft
**Date:** 2026-12-27
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** Quick checks

## Problem Statement

How might we tap through our app before each preview, in a way that anyone can read and repeat?

## Context

Unit tests and pictures miss problems between pages. One preview crashed on a phone because we had only checked that it opened. Shell scripts for an emulator helped, but they lived outside our repository and said little when they failed.

## Recommended Direction

Keep short Maestro files in `android/walks`. Add `just emulator`, `just try` and `just walk`. Each walk clears a debug build first, which gives every run one starting point. Because clearing deletes a library, `just walk` uses an emulator unless a command names another device.

Mark our main page as an INFO activity in builds that carry our gallery. Tools then open Sonnet first.

| Tool | Release | Date | Result |
| --- | --- | --- | --- |
| Maestro | 2.14.0 | 2026-12-14 | Chosen. Five of five runs passed, 19.3 s on average. A failure saves a picture and visible text |
| Appium | 4.1.0 | 2026-12-09 | Needs its own server |
| UI Automator | 2.4.1 | 2026-11-04 | Needs a test app build after each edit |

## Alternatives Considered

- Our shell scripts — equal reliability, 22.8 s on average, hard to read
- Compose tests on a device — good for one part, and we already use them for plugins

## MVP Scope

Three recipes, one pinned tool and two walks: main tabs, and a setting that is found, changed and kept.

## Not Doing (and Why)

- Walks inside `just check` — they need a running device
- Walks that read a novel — they need test content, which comes with our first own plugin
- Maestro Cloud and its usage tracking — recipes turn tracking off

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | A walk opens Sonnet and skips our gallery | Confirmed. Three of three runs passed on an emulator |
| Must-be-true | A broken page fails a walk | Confirmed. A wrong text and a switch left off each failed |
| Should-be-true | Both walks end within a minute | Confirmed for walks alone: 47 to 58 s. `just walk` takes 65 to 74 s with Maestro starting up |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** Maestro and a Java runtime we already pin

## Open Questions

None at this time.

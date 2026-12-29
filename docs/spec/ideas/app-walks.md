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
**Related Ideas:** Quick checks, Earlier warnings

## Problem Statement

How might we tap through our app before each preview, in a way that anyone can read and repeat?

## Context

Unit tests and pictures miss problems between pages. One preview crashed on a phone because we had only checked that it opened. Shell scripts for an emulator helped, but they lived outside our repository and said little when they failed.

## Recommended Direction

Keep short Maestro files in `android/walks`. Use `just emulator` to start an emulator and `just try` to install and open a debug build. Use `just walk` to install debug and Speed builds and run all flows. Each flow clears its app's data. `just walk` defaults to `emulator-5554`. Use `just walk <flow> <device>` to select a flow and device.

`just walk` fails if Maestro fails or Android records a Momiji crash or ANR during a run. Use `just lint-app` before a push to run Kotlin style checks, Detekt, Android lint and TypeScript lint.

Mark our main page as an INFO activity in builds that carry our gallery. Tools then open Momiji first.

| Tool | Release | Date | Result |
| --- | --- | --- | --- |
| Maestro | 2.14.0 | 2026-12-14 | Chosen. Five of five runs passed, 19.3 s on average. A failure saves a picture and visible text |
| Appium | 4.1.0 | 2026-12-09 | Needs its own server |
| UI Automator | 2.4.1 | 2026-11-04 | Needs a test app build after each edit |

## Alternatives Considered

- Our shell scripts — equal reliability, 22.8 s on average, hard to read
- Compose tests on a device — good for one part, and we already use them for plugins

## MVP Scope

Walk through main tabs, find and change a setting, and verify that its value persists. Use offline samples in Momiji Speed to read a chapter of text and a comic, then open a second chapter from a chapter ending.

Wait for “A Long Novel” on Speed Home before tapping Library. During startup, another app can still expose a Library label. Run this walk after changing a launcher icon to check that transition.

Tap chapter one's first visible paragraph to hide reader controls. Verify that Back disappears before scrolling to Up next. Center Up next and tap its chapter name. Retry if this tap leaves your screen unchanged. Verify chapter two opens by its unique first paragraph. Verify Back returns to title details. After Back, wait up to 15 seconds for Continue on each title. Report whether a missing saved place affects text or comics. When a hosted walk fails, print Maestro command statuses. Run reading last. After a hosted failure, report only matching fixture markers from a device UI query. Keep full UI captures local.

## Not Doing (and Why)

- Walks inside `just check` — they need a running device
- Maestro Cloud and its usage tracking — recipes turn tracking off

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | A walk opens Momiji and skips our gallery | Confirmed. Three of three runs passed on an emulator |
| Must-be-true | A broken page fails a walk | Confirmed. A wrong text and a switch left off each failed |
| Should-be-true | Main tabs and settings walks end within a minute | Measured before adding a reading walk: 47 to 58 s for both flows |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** Maestro and a Java runtime we already pin

## Open Questions

None at this time.

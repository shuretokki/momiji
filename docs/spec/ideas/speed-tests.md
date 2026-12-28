---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Speed tests

**Status:** Draft
**Date:** 2026-12-27
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** smaller-release-build

## Problem Statement

How might we notice that a change makes our app slower before people do?

## Context

Nothing measures speed now. We judge it by hand, on an emulator, whose numbers say little about a phone. Comics, long chapters and long lists each add work while a person scrolls.

## Recommended Direction

Add one test module, `android/speed`, with Jetpack Macrobenchmark. It measures a shrunk build on a real phone, through a separate app with its own name and its own sample content. A person's installed app and library stay untouched, because these tests remove and install whatever they measure.

Sample content ships inside that separate app only. A small plugin without any network use offers a long list, a long text chapter and a comic. Each run then measures equal work.

Five journeys: a cold start, scrolling Home, opening a novel page with many chapters, scrolling a long chapter, and scrolling a comic.

`just speed` runs them on a connected phone and prints a short table. A first run records a baseline. Limits follow once several runs show normal spread.

## Alternatives Considered

| Option | Version | Date | Result |
|---|---|---|---|
| Jetpack Macrobenchmark | 1.5.0 | 2026-09-09 | Chosen. Measures start and frames of a shrunk build from outside |
| Jetpack Microbenchmark | 1.5.0 | 2026-09-09 | Measures one function. Useful once a slow one is known |
| JankStats | 1.0.0 | 2025-10-08 | Counts slow frames inside an app |

## MVP Scope

One module, five journeys, sample content, one recipe, and a first baseline from one phone.

Sample content includes 20 saved titles, 60 popular titles, a novel
with 1,500 chapters, a text chapter with 400 paragraphs and 12 tall
comic pictures. Cold startup runs 10 times. Frame journeys run 5 times.

Connect one unlocked Android 10 or newer phone with English UI and run
`just speed`. Momiji Speed has its own package and sample library.
Use `just speed dry` to exercise each journey once on an emulator.
Dry runs produce no timings.
Each journey first clears sample data in Momiji Speed, because a walk or
an earlier run leaves reading places behind.

Each report gives a median and 95th percentile in milliseconds. Startup
uses time to initial display. Frame timings use deadline overrun when
available and CPU duration otherwise. A positive overrun counts as one
missed deadline. `just check` compiles speed code without a device.

## Not Doing (and Why)

- Limits that fail a build — we lack a known spread
- Runs on an emulator as a measure — numbers do not match phones. A dry run there only proves that journeys work
- Baseline profiles — next change, measured against this baseline
- Speed figures from people's phones — we promised no tracking

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | A person's preview app keeps its data | List installed apps and open it after a run |
| Must-be-true | Sample content needs no network | Run once in airplane mode |
| Should-be-true | Repeated runs agree within about 10% | Run twice and compare |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

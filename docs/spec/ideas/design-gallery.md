---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Design gallery

**Status:** Draft
**Date:** 2026-12-26
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** interface-rules, package-directions

## Problem Statement

How might we see every design part in one place, in each state, on a real phone?

## Context

Our design folder holds 44 files. Two versions of one settings row live there because nobody could see that a part already existed. Some states, such as a waiting button or an empty page, are hard to reach by using Momiji.

## Recommended Direction

Add a gallery with its own launcher icon to debug and preview builds. It shows real parts from `design/` with a short note on when to use each one. Switches for dark mode, style, corners and text size apply to every sample. Release builds leave it out because its files live in `src/gallery`, which only those two build types read.

## Alternatives Considered

- Showkase 1.0.5 finds previews by itself. It adds an annotation processor, and nobody has shown that it works with our Kotlin version.
- Storybook 11.1.0 has no renderer for Android Compose.
- Roborazzi 1.84.0 takes pictures of parts. It suits checks that come later, and pictures cannot show a press.
- A separate catalog app needs its own module and wider visibility for our parts.

## Checks

- `GallerySamplesTest` fails when a part in `design/` has no sample. Parts with nothing to show are listed there with a reason.
- detekt blocks every Material component on pages except a short list of allowed ones, such as `Text` and `Icon`. A new stock part therefore needs a decision first.
- Rules that a sample cannot show live in `docs/android/design.md`.

## MVP Scope

Six chapters: foundations, buttons and choices, rows and settings, covers, waiting and messages, sheets and dialogs.

## Not Doing (and Why)

- Screenshot checks — planned as separate work that can reuse these samples
- A web page of samples — waits for those screenshots
- Shared cover flights — they need two pages, which Momiji itself shows best

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | Release builds leave it out | Build a release and look for gallery classes and its launcher entry |
| Must-be-true | Samples use real parts | Review that no sample draws its own copy |
| Must-be-true | New parts get a sample | Remove one sample and expect `GallerySamplesTest` to name it |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

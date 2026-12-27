---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Earlier warnings

**Status:** Draft
**Date:** 2026-12-27
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** Quick checks, App walks, Speed tests, Stricter Kotlin

## Problem Statement

How might we hear about lint errors, freezes and unused libraries before a push or a preview, instead of after one?

## Context

`just quick` leaves out Android lint and our speed test's code. Lint errors kept reaching a push, and each one cost another full check. One preview also froze for over five seconds on an emulator while a script counted crashes only. Our two walks never open a book.

## Recommended Direction

1. Add `just lint-app`. It runs Kotlin style, Detekt for each build type, Android lint, and our TypeScript linter. Run it before a push.
2. Add a walk that opens a novel and a comic, reads to an ending, and moves to a next chapter. It uses Sonnet Speed, whose sample content needs no network.
3. Make `just walk` fail when Android records a freeze or a crash during that walk, and name which app did it.
4. Run tests in `tools/` with our other unit tests. Bun searched `test/unit` only, which skipped them.
5. Add Dependency Analysis to find libraries that nothing uses or that hide behind another one. It joins our full check.
6. Try compose-rules beside our current Compose lints. Keep each rule that adds a check, even if it finds nothing today. Turn off a rule only when it repeats one we run, clashes with our style, or keeps flagging correct code. List each one we turn off with its reason.
7. Print Compose's stability report once. Fix what it shows in lists and in our reader. Keep no recipe for it. Result: all 361 restartable composables can skip, which leaves nothing to fix.
8. Add Renovate for weekly library updates, once our GitHub App has access to this repository.

| Tool | Release | Date | Result |
| --- | --- | --- | --- |
| Dependency Analysis | 3.21.0 | 2026-11-27 | Chosen for unused and undeclared libraries |
| compose-rules | 0.7.0 | 2026-12-11 | Trial beside our current Compose lints. Rules that add a check stay |
| Renovate | 45.56.0 | 2026-12-27 | Chosen for updates, as in our other repositories |

## Alternatives Considered

- Android lint inside `just quick` — it adds most of a minute to each edit
- A walk on live sites — it fails when a site changes, and sends needless requests
- LeakCanary and Kover now — both belong to our release safety checks

## MVP Scope

One lint recipe, one reading walk, freeze detection, Dependency Analysis, and written results for both one-time trials.

## Not Doing (and Why)

- Running walks inside `just check` — they need a running device
- Keeping a compose-rules rule that repeats one we already run

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | `just lint-app` catches each kind of lint error that reached a push | Confirmed. One run named planted errors in Kotlin style, Detekt, Speed code, Android lint and TypeScript |
| Must-be-true | A freeze fails a walk | Confirmed. An eight second block after a page tap failed a walk and named Sonnet Speed |
| Should-be-true | `just lint-app` takes under two minutes after a small edit | Confirmed. 42 s after an edit, 11 s unchanged |
| Should-be-true | All walks end within two minutes | Confirmed once builds are installed: 106 s for three walks. A first run with builds took 199 s |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** Maestro, Sonnet Speed

## Open Questions

None at this time.

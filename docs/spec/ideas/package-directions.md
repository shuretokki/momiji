---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Package directions

**Status:** Draft
**Date:** 2026-12-26
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** interface-rules

## Problem Statement

How might we keep Android packages from depending on each other in circles again?

## Context

Storage once reached into our application class, library reached into Home and Browse, and shared parts lived inside whichever page used them first. Moving files removed each circle, yet nothing stops a new import from bringing one back.

## Recommended Direction

Give each layer one named instance of detekt ForbiddenImport. Lower layers forbid every Sonnet import and list what they may use. Pages forbid navigation, runtime and other pages.

| Layer | Packages | May use |
|---|---|---|
| Base | shared, storage, verify | nothing of ours |
| Data | appearance, content, plugin, routes | plugin, storage, verify |
| Design | design | appearance, shared |
| Parts | chapters, sourceui | design, plugin, shared, verify |
| Library | library | design, plugin, routes, shared, sourceui, storage |
| Pages | browse, home, novel, reader, settings | every layer above; home, novel and settings may also use reader |
| Runtime | runtime | everything except navigation |
| Navigation | navigation | everything except `MainActivity` |

## Alternatives Considered

- Konsist 1.0.0-beta.1 can describe layers as tests. It adds a dependency for a job that detekt already does.
- Separate Gradle modules enforce direction in a compiler. They add build files and slower setup for a single app this size.
- One list per package would copy our whole import graph into configuration and need an edit for each harmless import.

## MVP Scope

Nine rule instances in android/app/detekt.yml, which our existing check already reads.

## Not Doing (and Why)

- Rules for test code — tests may reach across layers
- Rules inside `browse` — its health and search folders belong to one feature

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | A wrong import fails our checks | Add one wrong import per instance, run `detektDebug`, and expect one finding for each |
| Must-be-true | Current code passes | Run `detektDebug` without those files |
| Should-be-true | A new package gets a layer | Review its place in this table when adding it |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

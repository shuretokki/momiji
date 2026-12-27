---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Folder names

**Status:** Draft
**Date:** 2026-12-28
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** —

## Problem Statement

How might we let folder names tell contributors what they hold?

## Context

Our root `src/` held only code that runs plugins, beside a first novel sample that only its own tests used. `sourceui` joined two words. `reader/` kept 16 comic files among 42.

## Recommended Direction

- Move plugin host code to `host/`, with `#host/` imports. Its tests move to `test/unit/host/`.
- Generate web colors into `web/generated/`, where our landing page will live.
- Delete that novel sample, its schema and `quicktype`.
- Move comic files to `reader/comic/`, and rename `sourceui/` to `source/`.
- Point each check at these new folders. No check loses a rule.

## Alternatives Considered

- Keep `src/` and delete only unused files. Its name would still suggest our whole app.
- Split `design/` as well. Nearly every page would change for little gain.

## MVP Scope

One pull request with moves, renames and deletions.

## Not Doing (and Why)

- Rename `just plugin-host` or its output file — both names already say what they build

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | Plugins still run | Run `just walk` and `just check` |
| Must-be-true | Checks still cover plugin host code | Run each check on `host/` |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

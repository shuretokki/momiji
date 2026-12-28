---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Plugin types

**Status:** Draft
**Date:** 2026-12-28
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** —

## Problem Statement

How might we help plugin authors catch result mistakes in their editor?

## Context

Plugin methods currently promise JSON. TypeScript accepts misspelled fields, and editor hovers give authors no guidance on valid results.

## Recommended Direction

- Write documented plugin and result types first.
- Keep `sdk/` independent of host files for publication by folder copy.
- Check host modules and result schemas against SDK declarations.
- Include SDK files in repository checks and block imports outside `sdk/`.
- Publish on npm once our package name is final.
- Keep a starter template and plugin test command in a separate repository.

## Alternatives Considered

- Keep JSON return types. Authors would still find mistakes at runtime.
- Generate types from host schemas. Generators can keep hover text. Direct generation would expose loose values that Sonnet accepts for older plugins and add a dependency and build step for a small set of types. Hand-written types keep those legacy values out of author contracts. A compile-time check keeps those contracts aligned with host schemas.
- Bundle declarations with `dts-bundle-generator`. Version 10.0.0 needs TypeScript below 7. Sonnet uses TypeScript 7.1. Our SDK can ship by folder copy without a bundler.

## MVP Scope

Documented SDK types, shared library declarations, and a typed sample.

## Not Doing (and Why)

- Publish an npm package before we settle on its name.
- Add a starter template or test command here. Both belong in a separate repository.

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | SDK results match host schemas | Run `just typecheck` |
| Must-be-true | SDK files follow project rules | Run `just check` |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** Plugin host and sample plugin
- **Dependencies:** none

## Open Questions

None at this time.

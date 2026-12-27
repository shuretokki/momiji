---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: TypeScript declaration order

**Status:** Draft
**Date:** 2026-12-28
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** Plugin host validation

## Problem Statement

Readers pass private helpers before reaching a module's main operation.
Module constants also use mixed naming styles.

## Context

Plugin metadata and Zod schemas can read other values during import.
Plugin code also relies on names supplied by its host.

## Recommended Direction

Move main operations near imports and place private helpers after their
first callers. Keep import-time values in dependency order. Use
camelCase for module constants, with unit suffixes such as `Ms`.

## Alternatives Considered

- Sort declarations by name. This separates callers from helpers.

## MVP Scope

Reorder plugin host and Pepper&Carrot declarations and rename private
constants in affected source, tool and test files. Add an ast-grep rule
with fixtures for uppercase constants and PascalCase schemas.

## Not Doing (and Why)

Keep plugin-facing names and error text for compatibility. Keep scan
coverage at `src/` because shared checks need a separate scope review.

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
| --- | --- | --- |
| Must-be-true | Plugins still load | Run Bun tests |
| Must-be-true | PascalCase schemas pass | Run rule fixtures |

## SpecScore Integration

- **New Features this would create:** None.
- **Existing Features affected:** None recorded.
- **Dependencies:** Existing TypeScript checks.

## Open Questions

None at this time.

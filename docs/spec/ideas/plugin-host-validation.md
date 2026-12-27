---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Validate plugin responses

**Status:** Draft
**Date:** 2026-12-27
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** —

## Problem Statement

Malformed plugin results can reach Android and fail during decoding.
Schema exceptions can also expose lengthy validation details.

## Context

Android decodes typed results with defaults and ignores extra fields.
Plugin authors also rely on rejected promises from `response.json()`.

## Recommended Direction

Validate novel lists and details in this host. Preserve extra fields,
optional nulls, and Kotlin decoder defaults. Report malformed results
as broken with a call name and first failing field. Keep fetch JSON
rejection and existing plugin error codes.

## Alternatives Considered

- Make every field strict in JavaScript. This risks rejecting plugins
  whose results Android can already read.

## MVP Scope

Cover invalid lists, missing fields, and compatible results with host
tests. Use package imports for parent paths and enforce this in Oxlint.
Use an ast-grep rule and fixtures to require safe schema parsing.
Leave type declarations out of our unused-file rule, because no module
imports them.

## Not Doing (and Why)

This change uses Android's existing message contract and decoder.

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
| --- | --- | --- |
| Must-be-true | Invalid fields produce short errors | Test host calls |
| Must-be-true | Package imports resolve | Run TypeScript checks |

## SpecScore Integration

- **New Features this would create:** None.
- **Existing Features affected:** None recorded.
- **Dependencies:** Existing TypeScript checks.

## Open Questions

Which optional numeric strings should host validation reject?

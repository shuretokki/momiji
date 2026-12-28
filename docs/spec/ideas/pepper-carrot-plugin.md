---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Pepper&Carrot plugin

**Status:** Draft
**Date:** 2026-12-27
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** [Plugin host validation](plugin-host-validation.md)

## Problem Statement

Readers need a plugin that serves Pepper&Carrot episodes as pictures.

## Context

Pepper&Carrot publishes an English index and web-sized episode pages.
Momiji's plugin host already exposes fetching and HTML selectors.

## Recommended Direction

Read one comic from this index. Fetch each episode page on demand and
return original English picture URLs in site order. Credit each work
through its creator, license, and official website.

## Alternatives Considered

- Use RSS. Its latest-episode feed does not cover earlier episodes.
- Package comics with this plugin. This duplicates official images.

## MVP Scope

One CommonJS plugin bundle and offline tests through Momiji's host.
TypeScript, Oxlint and Knip include plugin sources.

## Not Doing (and Why)

Plugin distribution and Android UI stay outside this change.

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
| --- | --- | --- |
| Must-be-true | One bundle loads in Momiji | Exercise host fixtures |
| Must-be-true | List drift gives a clear error | Test a malformed row |

## SpecScore Integration

- **New Features this would create:** None recorded.
- **Existing Features affected:** None recorded.
- **Dependencies:** Momiji plugin host.

## Open Questions

None at this time.

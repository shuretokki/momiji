---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Know whether a title is a comic or a novel

**Status:** Draft
**Date:** 2026-12-28
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** [Plugin host validation](plugin-host-validation.md)

## Problem Statement

Filters, labels, and reader preferences need a saved title kind.

## Context

Sources can mix comics and novels. Novels can have illustrated pages.

## Recommended Direction

Set `momiji.kind` to `comic` or `novel` for a source. Return `kind`
from `parseNovel` to override that source default for one title.
Both fields are optional. Invalid values count as absent.

Resolve a title declaration against its source default when loading
title details. Save a fresh declaration alongside what chapters teach.
Keep an existing declaration if a refresh gives none. Prefer a saved
declaration over chapter evidence. Unknown counts as novel for
yes-or-no decisions.

## Alternatives Considered

- Inferring kind from pictures alone misclassifies illustrated novels.

## MVP Scope

Save chapter evidence with reading progress. A picture chapter can
upgrade a learned novel to a comic. A text chapter sets an unknown
kind to novel. Empty chapters and prefetches teach nothing.

## Not Doing (and Why)

Filters, labels, and separate reader preferences belong to later work.

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
| --- | --- | --- |
| Must-be-true | Legacy records still load | Decode a saved fixture |
| Must-be-true | Declarations win over learning | Test shelf updates |

## SpecScore Integration

- **New Features this would create:** None.
- **Existing Features affected:** Plugin host and library behavior.
- **Dependencies:** Existing plugin details and reading progress.

## Open Questions

None at this time.

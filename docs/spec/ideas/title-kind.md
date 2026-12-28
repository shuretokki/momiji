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

Filters, labels, and reader preferences need a known title format.

## Context

Sources can mix comics and novels. Novels can have illustrated pages.

## Recommended Direction

Set `momiji.kind` to `comic` or `novel` for a source. Return `kind`
from `parseNovel` to override that source default for one title.
Both fields are optional. Invalid values count as absent.

Resolve a title declaration against its source default when loading
title details. Save a fresh declaration alongside what chapters teach.
Keep an existing declaration if a refresh gives none. Prefer a saved
declaration over chapter evidence.

Infer a source as Comic when at least one record gives format evidence
and every known record for that source resolves to Comic. Use Novel
otherwise, including for LNReader plugins without format evidence.
Compute this fallback once per source for each shelf and keep it out
of storage. A record uses its declaration, learned kind, or source
fallback in that order.

Resolve listed titles in this order:

1. A kind on a link.
2. A saved declaration or chapter evidence for that title.
3. A default on a link.
4. An inferred source kind.

Resolve links even when All is selected. Title details and Quick look
use a loaded title kind when supplied and shelf resolution otherwise.

Show labels across Home, Library, View all (including History), Search,
plugin pages, Quick look, title details, and Continue menu rows when
saved or started titles include both formats. Above name labels both
formats. Other looks mark comics with words or icons. Large headings
use a note prefix for those comic marks. Speak each visible label once.

Offer plugin catalog format chips only when both saved or started
titles and loaded catalog results contain both formats. Offer Load
more titles only below visible results. Library and Search keep their
empty-format recovery.

## Alternatives Considered

- Inferring kind from pictures alone misclassifies illustrated novels.

## MVP Scope

Save chapter evidence with reading progress. A picture chapter can
upgrade a learned novel to a comic. A text chapter sets an unknown
kind to novel. Empty chapters and prefetches teach nothing.

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
| --- | --- | --- |
| Must-be-true | Legacy records still load | Decode a saved fixture |
| Must-be-true | Declarations win over learning | Test shelf updates |
| Must-be-true | Old records gain a format | Test emitted shelves |
| Must-be-true | Empty catalogs hide paging | Test catalog status |

## SpecScore Integration

- **New Features this would create:** None.
- **Existing Features affected:** Plugin host and library behavior.
- **Dependencies:** Existing plugin details and reading progress.

## Open Questions

None at this time.

---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Shared sizes

**Status:** Draft
**Date:** 2026-12-26
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** interface-rules, design-gallery

## Problem Statement

How might we make pages line up without checking every number by hand?

## Context

Momiji used 49 different sizes, about 180 of them typed straight into pages. Gaps of 14, 15, 16 and 18 look almost alike and never line up. Icons came in six small sizes, fades in 15 strengths. Library and Browse used an older settings row than Settings did.

## Recommended Direction

Give each kind of size a short list with a role for each entry: gaps in `Dimens`, then `IconSize`, `RowSize`, `CoverSize`, `PluginSize`, `LineSize` and `Fade` in `design/Sizes.kt`, and fade lengths in `design/Timing.kt`. Pages use these names. A size that fits one page only becomes a named constant in that page.

Checks keep it that way. A unit test reports raw sizes, colors and fades outside `design/`. detekt reports text weights, `tween` and `spring` there.

Setting rows become 48 dp high, which gives every row a full touch height without reaching into its neighbor.

## Alternatives Considered

- detekt `ForbiddenImport` on `dp` alone also blocks named constants, which pages need for one-off sizes.
- A custom detekt rule needs its own module for one check.
- Keeping each value under a new name would keep pages from lining up.

## MVP Scope

Sizes, fades, motion lengths, one warning color, one settings row family, and two fixes that our gallery showed: a menu beside a button at a page start, and page numbers in Soft light.

## Not Doing (and Why)

- New animation lengths — people already approved how motion feels
- Colors of reading themes — each theme is a pair of its own

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | A raw size on a page fails our checks | `PageSizesTest` checks good and bad lines |
| Must-be-true | Pages keep their look | Compare pictures of main pages before and after |
| Should-be-true | Short lists cover new pages | Count new named constants during review |

## SpecScore Integration

- **New Features this would create:** TBD at design time
- **Existing Features affected:** none
- **Dependencies:** none

## Open Questions

None at this time.

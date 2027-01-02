---
format: https://specscore.md/feature-specification
status: Draft
---

# Feature: Home

> [SpecScore.**Studio**](https://specscore.studio): | [Explore](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/home?op=explore) | [Edit](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/home?op=edit) | [Ask question](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/home?op=ask) | [Request change](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/home?op=request-change) |
**Status:** Draft
**Source Ideas:** —

## Summary

Resume reading, find recommendations, and open news about titles and sources.

## Problem

Readers need a way back into started titles and a way to see what changed
since their last visit.

## Behavior

### Resume reading

#### REQ: home-reading-choices

In Cover mode, feature your most recent reading place that matches your
format choice, skipping chapter previews. Use Card presentation when no
title qualifies for a cover across all formats. In Card mode, show a greeting
by local time and a Continue card when a place exists. Both presentations
show other started titles under Jump back in. Show New chapters and Up next
when those shelves have titles. See [Library shelves](../library/README.md#req-library-shelves)
and [Reader's saved position](../reader/README.md#req-saved-position).

#### REQ: home-continue-shortcut

With Continue in navigation on and a reading place available, offer a
shortcut to your most recent place. In Home, hide it while at least half
of its Continue card or featured cover is visible. Hold it to choose from up to
five titles with places, most recently read first.

### Find recommendations and news

#### REQ: home-recommendations

Use popular titles from selected installed sources. Exclude titles already
in Library or History and titles you hide. When reading history supplies
genre preferences, rank covered picks using genre matches and source
popularity. Make room for unfamiliar genres and avoid long runs from one
source when alternatives exist. Use popularity when genre preferences are
unavailable. Hide a pick with Undo, or restore its eligibility from Hidden
titles in Settings.

#### REQ: home-news-destinations

Open News from its bell. Its badge counts titles with new chapters, plugin
updates, and sources that need verification. Show each available group.
Open New chapters, Plugins, or that source's catalog from its corresponding
row. Show Nothing new when all groups are empty.

#### REQ: home-refresh-feedback

Pull down from Home's top and release at its refresh threshold to refresh
selected sources and [check due titles](../library/README.md#req-library-chapter-checks).
Show progress and a brief manual result. Report new chapters first, then
unreachable sources if no chapters were found, or Up to date when neither
applies. Retry on a failed recommendations row asks failed sources again.
Open a source that needs verification from News.

## Acceptance Criteria

### AC: switch-home-reading-presentation

**Given** two titles with saved places outside chapter previews, **when**
you switch Home top from Cover to Card and return to Home, **then** see a
greeting, your most recent title's Continue card, and your other title
under Jump back in. Switch back to see
featured artwork and Jump back in. Verify resume and details routes with
[Reader's reopen acceptance check](../reader/README.md#ac-reopen-saved-chapter).

### AC: open-home-continue-menu

**Given** saved places and Continue in navigation on, **when** you switch
to Library and hold Continue, **then** see recent started titles in newest
order. Select one to resume its place. In Card mode, return to Home and
verify that its visible Continue card takes priority over this shortcut.

### AC: rank-home-recommendations

**Given** recent Fantasy and Mystery reading and three selected sources
with six eligible covered titles each, **when** each source ranks four
Fantasy titles ahead of two Poetry titles and Home loads these picks,
**then** Picked for you shows 12 titles with Poetry picks in fifth and
tenth place, labeled Surprise. No three consecutive picks share a source.
This example uses cached genre tags from `HomeTasteTest`.

### AC: hide-and-restore-home-pick

**Given** a title in Picked for you, **when** you hide it, **then** it leaves
suggestions. Tap Undo to make it eligible again. Hide it again and restore it
from Hidden titles.

### AC: follow-home-news

**Given** one news item in each group, **when** you open News and select
each row in separate visits, **then** new chapters open their shelf, plugin
updates open Plugins, and a verification row opens its source. With no
news items, open this bell and verify that it shows Nothing new.

### AC: report-home-refresh-result

**Given** a due saved title and selected sources, **when** you complete
a pull refresh that finds new chapters and a source failure, **then**
see a new chapter result. Repeat with only a failure, then with neither
change nor failure, and verify each result.

`HomeTasteTest` covers genre ranking and hidden picks. `HomeRefreshTest`
covers refresh state and result priority. `HomeNewsTest` checks greeting
times. Verify News destinations and Continue visibility on Android.

## Open Questions

None at this time.

---

This document follows <https://specscore.md/feature-specification>.

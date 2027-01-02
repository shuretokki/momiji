---
format: https://specscore.md/feature-specification
status: Draft
---

# Feature: Discovery

> [SpecScore.**Studio**](https://specscore.studio): | [Explore](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/discovery?op=explore) | [Edit](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/discovery?op=edit) | [Ask question](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/discovery?op=ask) | [Request change](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/discovery?op=request-change) |
**Status:** Draft
**Source Ideas:** —

## Summary

Browse sources and known genres, or search your library and sources. Open
a title's details to learn about it and choose what to read.

## Problem

Readers need to find titles when they know a genre, source, or part of a name.

## Behavior

### Browse sources and genres

#### REQ: discovery-browse

Browse links to All sources, Plugins, and Search. All sources lists installed
sources by name and opens a catalog when you pick one. With no installed
source, show plugin setup guidance. Group locally known genre tags for titles
from installed sources, combining case variants. Open a group to see its
titles.

#### REQ: discovery-catalog-queries

Start catalogs in Popular order. Offer Latest and source filters when that
source supports them. Applying a different order or filters starts a new
list. Submitting a nonblank catalog query searches that source and takes
precedence over browse order and filters.

#### REQ: discovery-catalog-pages

Request another page near a catalog's end when more results are available.
Append new titles and skip paths already shown. A page with no new paths
ends paging. Keep earlier titles when a later page fails and offer Retry.
Where a format choice leaves no matches, offer Show all. When a filtered
catalog offers Load more titles, use it to continue manually.

### Search for titles

#### REQ: discovery-library-matches

As you type, match part of a Library or History title without regard to
case. Show up to five matches that fit your format choice. Open details
when you select a match.

#### REQ: discovery-source-search

On submission, send your trimmed term to installed sources. Group title
results by source as replies arrive. List sources with no matches or a
failure separately. Blank submission clears results. Changing your term
or clearing its field cancels pending work for an earlier term.

#### REQ: discovery-recent-searches

Keep up to ten submitted nonblank terms, newest first, treating case
variants as one term. An empty field shows these terms. Tap one to search
again, remove one, or clear all recent terms.

#### REQ: discovery-format-filter

Offer All, Novels, and Comics in source catalogs and Search when saved or
started titles include both formats. Start each page at All and reset its
choice if only one format remains. All includes titles without a declared
format. A selected format uses each title's resolved kind.
See [format labels and filters](../../../android/settings.md#android-settings).

### Open a title and start reading

#### REQ: discovery-title-details

Select a title from a catalog, genre list, or Search to open its details.
Show its known name and cover while loading. Show available author, summary,
and genres with its chapter list. You can expand a long summary. Show Retry
after a failed request, or ask for approval if a source needs host access.

#### REQ: discovery-title-actions

Offer Read to open a title's first chapter when available. If you have a
[saved place](../reader/README.md#req-saved-position), offer Continue to open
that place. Use Save to library to add a title and Remove from library to
remove it. Offer Website when a link is available. Tap an author's name to
browse their titles from that source.

#### REQ: discovery-chapter-selection

Search chapters on your selected list page by name or exact chapter number.
Switch between oldest and newest first. Mark completed chapters and your
saved chapter if its place is outside a preview. For a paged list, select
a numbered page to load its chapters. Tap a chapter to open it in Reader.

## Acceptance Criteria

### AC: open-source-and-genre

**Given** installed sources and locally known genres, **when** you open
Browse → All sources and pick a source, **then** its catalog opens. Return
to Browse and choose a genre to see titles with that tag. With no installed
sources, open All sources and verify that setup guidance appears.

Tests: `BrowseGenreTest`

Manual: Check source and genre taps and empty setup guidance on Android.
Unit tests verify genre membership and title identity.

### AC: change-catalog-query

**Given** a catalog that supports Latest and filters, **when** you change
ordering or apply filters, **then** see results for that choice from its
first page. Submit a term and verify that results come from that source's
search.

Tests: `SourceViewModelTest`, `SourceFiltersTest`,
`test/unit/host/filters.test.ts`

Manual: Use a source that supports Latest and filters. Change each
separately from a later page and verify matching first-page titles. Submit
a term and verify that source search takes precedence. Tests check query
state and argument forwarding without verifying filtered results.

### AC: append-and-retry-catalog-pages

**Given** a catalog with a successful first page and a failing second page,
**when** you scroll near its end, **then** see Retry with earlier titles
still visible. Retry with a successful response and verify that only new
paths append. A repeated page ends loading more.

Tests: `SourceViewModelTest`

Manual: Fail page two while scrolling. Check that Retry appears beside
retained titles. Retry with overlapping paths and verify that only new
titles append. Repeat a page and check that requests stop. Unit tests
cover successful paging and its lookahead rule.

### AC: show-live-library-matches

**Given** a kept title with a matching name, **when** you type a substring
with different capitalization, **then** see it under Library before
submitting. Tap its row to open details.

Tests: `LibraryMatchesTest`

Manual: Type without submitting and tap a Library match on Android. Unit
tests check substring matching, with live display and navigation unchecked.

### AC: submit-and-clear-source-search

**Given** installed sources that return matches, no matches, and an error,
**when** you submit a term, **then** see matches grouped by source and
separate rows for unsuccessful sources. Clear a search while a reply is
pending and verify that its late reply stays out of view.

Tests: `SearchViewModelTest`

Manual: Check grouping and clearing on Android, including a fixture that
can reply after cancellation. Unit tests assert result groups and clearing
state with a cooperative request.

### AC: reopen-recent-search

**Given** submitted search terms, **when** you clear your field, **then**
see those terms newest first. Tap a recent term to submit it again, then
verify that deleting one term or clearing all updates this list.

Tests: `RecentSearchesTest`

Manual: Check that clearing, tapping, and deleting terms update Search and
that tapping resubmits. Unit tests check ordering and deletion in storage.

### AC: switch-discovery-formats

**Given** saved or started titles of both formats, **when** you open a
catalog or enter a Search term, **then** see All selected. Choose Comics
to show matching comic titles. Return to All to include other formats.

Tests: `NovelKindTest`, `LibraryMatchesTest`

Manual: Check initial All selection and Comics-to-All switching in both
catalog and Search. Unit tests exercise format eligibility and filtering
without driving either screen's controls.

### AC: open-discovery-title-details

**Given** a catalog title with a cover, author, long summary, and genres,
**when** you open it, **then** see its name and cover while details load.
When loading finishes, check its author, summary, and genres. Tap Read More
to expand its summary. Repeat with a failed load and verify Retry appears.

Tests: `NovelViewModelTest`

Manual: Open a catalog title on Android and inspect loading and loaded
content, summary expansion, and Retry. Tests assert initial name and cover
in model state, leaving rendered details and controls unchecked.

### AC: use-discovery-title-actions

**Given** a title with a first chapter, an author, a website, and no saved
place, **when** you open details and tap Read, **then** Reader opens its
first chapter. Save a reading place, return to details, and tap Continue to
reopen that place. Choose Save to library and verify that Library keeps this
title. Choose Remove from library and verify that it leaves saved titles.
Tap Website to open its link, and tap its author to open that source's
author catalog.

Tests: `NovelShelfTest`, `NovelViewModelTest`, `AuthorNovelsTest`,
`ReadingRestoreTest`, `android/walks/reading.yaml`, `android/walks/restore.yaml`

Manual: Check Read and Continue from details. Save and remove a title,
checking Library after each action. Verify that Website opens its link and
that tapping an author opens that source's author catalog. Tests cover
reading routes, saved positions, shelf edits, and author queries separately.

### AC: select-discovery-chapter

**Given** chapter 1 named Arrival and chapter 2 named Flight on page 1,
and Return on page 2, **when** you search for `2` on page 1, **then** see
only Flight. Clear your search and switch order to reverse both rows.
Choose page 2 and tap Return to open that chapter in Reader.

Tests: `NovelViewModelTest`, `NovelStateTest`

Manual: Search for `2`, clear your search, and verify that switching order
reverses Arrival and Flight. Select page two and tap Return to verify that
Reader opens that chapter. Tests check filtering, page loading, and chapter
page selection.

## Open Questions

When should filtered paging pause? `SourcePaging.kt` remembers its request
count by visible title count, while its tested predicate needs a positive
visible count. Verify when **Load more titles** is reachable with a selected
format and successive pages without matches before fixing a threshold in this
contract.

Should titles without a declared or learned format appear only under All?
`TitleKinds.kt` can infer a format from source metadata or default to Novel.
[Android settings](../../../android/settings.md) describes unknown formats under All.

---

This document follows <https://specscore.md/feature-specification>.

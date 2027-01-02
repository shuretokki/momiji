---
format: https://specscore.md/feature-specification
status: Draft
---

# Feature: Library

> [SpecScore.**Studio**](https://specscore.studio): | [Explore](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/library?op=explore) | [Edit](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/library?op=edit) | [Ask question](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/library?op=ask) | [Request change](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/library?op=request-change) |
**Status:** Draft
**Source Ideas:** —

## Summary

Save titles, pin favorites, review reading history, and transfer a library.

## Problem

Readers need to find saved and started titles, see what has new chapters, and
carry their library to another installation.

## Behavior

### Organize titles and history

#### REQ: library-shelves

Library links to All titles and History when it holds records. An empty
Library offers Browse. Reading shows titles with a resume position.
New chapters shows saved titles with new chapters. Up next shows
saved titles without a resume position or new chapter count. Open a shelf's
full list to see its titles, and tap a title to open details. Show All, Novels,
and Comics when your saved or started titles include both formats.

#### REQ: library-save-and-pin

Choose Save to library or Remove from library from title details or from
its Library actions. Hold a Library title to open its actions and pin or
unpin it. All titles puts pins first, then sorts by name within each group.
Reading puts pins first, then ranks by recent and frequent reading. Removing
a saved title keeps its reading history.

#### REQ: library-history

History shows titles with a reading place or recorded reading time, newest
read first. Remove one title's history from its actions, or confirm Clear
history in Settings to clear all places, completed chapters, and reading
time. Saved titles stay in Library. Both history removals offer Undo.
See Reader's [reading time](../reader/README.md#req-reading-time) and
[saved position](../reader/README.md#req-saved-position) contracts.

### Check saved titles for chapters

#### REQ: library-chapter-checks

Save your New chapter checks choice of Hourly, Daily, or Off. Hourly starts
as your default. Home checks due saved titles on its first load, on return,
and on pull to refresh. Off disables chapter checks. Hourly applies to
unfinished titles read within 14 days. Titles outside that window wait at
least one day. Titles a source marks complete wait at least seven days.
Each pass checks up to 20 due titles, most recently read first.
An unsuccessful attempt still counts
toward that title's wait.

#### REQ: library-new-chapter-count

Use a complete chapter list's distinct chapter count. Start with zero new
chapters when no count has been seen. Later checks show increases over that
seen count. A partial list keeps existing counts. Opening details with a
complete chapter list marks its count seen and clears its new chapter badge.

### Transfer a library

#### REQ: library-backup-file

Use Export library in Settings to create a JSON file through Android's file
picker. Carry saved titles, pins, reading places, completed chapters, and
reading time. Omit cached pictures and fetched chapter counts. Use Import
library to open a file from that picker. Accept validated library backups
from versions 1 through 3, up to 16 MiB. Reject an invalid,
unsupported, or oversized file before any library edit. Canceling either
picker ends that action. For confirmation, plugin restore, and preference
choices, see Reader's [Library transfer contracts](../reader/README.md#library-transfer).

#### REQ: library-backup-merge

On confirmation, merge titles by source and title path. Keep saved and pinned
flags from either copy, take a newer available reading place, combine completed
chapters, and keep whichever recorded reading duration is greater. Keep titles
that appear in only one copy. Import older reading places from legacy backups.

## Acceptance Criteria

### AC: open-library-shelves

**Given** a started title, a saved title with new chapters, and a saved title
with neither a place nor new chapters, **when** you open Library and each
full shelf, **then** find those titles in Reading, New chapters, and Up next,
respectively. Tap a title and verify that its details open.

Tests: `NovelShelfTest`

Manual: Open each full shelf and tap a title on Android. Unit tests assert
Reading and New chapters membership, leaving Up next and navigation unchecked.

### AC: change-library-save-and-pin

**Given** two saved titles with different names, one with history, **when**
you pin that title, **then** see it first in All titles. Unpin to restore
name order. Choose Remove from library and verify that it remains in History.

Tests: `NovelShelfTest`

Manual: Pin and unpin in All titles, check name order, then remove from
Library and open History. Tests assert retention of reading progress after
removal, leaving All titles order and visible History to a device check.

### AC: clear-and-restore-library-history

**Given** a saved title and an unsaved title with reading history, **when**
you confirm Clear history, **then** History empties and All titles keeps
your saved title. Tap Undo to restore both histories. Repeat for one title
with Remove from history and verify that other entries keep their places.

Tests: `NovelShelfTest`, `RecordEditsTest`, `ChapterHistoryTest`

Manual: Confirm Clear history and check that History empties and saved
titles remain. Tap Undo and verify both reading places. Remove one history
entry, check every other reading place, then undo that removal. Tests check
record changes without operating these controls.

### AC: honor-library-check-frequency

**Given** an unfinished saved title read recently and checked less than an
hour ago, **when** you refresh Home with Hourly selected, **then** skip its
check. Refresh after it is due and verify a check occurs. Repeat with Daily
before a day passes, then with Off, and verify that both skip this title.

Tests: `NovelShelfTest`

Manual: Observe Home requests before and after each due time, including
Daily and Off. Unit tests assert due selection for Hourly and Off without
driving Home or changing its frequency setting.

### AC: count-library-chapter-updates

**Given** a saved title with a seen count, **when** a due check returns a
complete list with more chapters, **then** see its increase under New chapters.
Open details with a complete list and verify that its badge clears. A check
with a partial list leaves its prior count intact.

Tests: `NovelShelfTest`, `RecordEditsTest`

Manual: Start with known seen and new chapter counts. Check an increase
after a complete response and badge removal after opening complete details.
Return a partial list and verify that both prior counts remain. Tests check
count arithmetic and storage separately.

### AC: validate-library-backup-before-import

**Given** saved titles and history, **when** you export to an Android picker
destination and open that file through Import library, **then** see a
confirmation before changes. Open malformed, unsupported, and oversized
files and verify that each fails before confirmation and leaves Library intact.

Tests: `LibraryBackupTest`

Manual: Use both Android pickers and check confirmation, rejection, and
unchanged Library. Parser tests assert rejection before any app flow runs.

### AC: merge-library-backup-records

**Given** a valid backup with an overlapping title, a newer reading place,
and a second title absent from Library, **when** you confirm import, **then**
both titles appear and Continue uses that newer place. Check that pin and save
flags survive from either copy, completed chapters combine, and repeated import
keeps reading time steady.

Tests: `LibraryBackupTest`

Manual: Confirm import on Android, inspect both titles in Library, and tap
Continue. Unit tests assert merged records and repeat import stability,
leaving screen updates and navigation unchecked.

## Open Questions

How should new chapter badges work for titles whose sources only return
paginated chapter lists? Current counts require a complete list.

---

This document follows <https://specscore.md/feature-specification>.

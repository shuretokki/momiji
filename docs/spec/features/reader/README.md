---
format: https://specscore.md/feature-specification
status: Draft
---

# Feature: Reader

> [SpecScore.**Studio**](https://specscore.studio): | [Explore](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/reader?op=explore) | [Edit](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/reader?op=edit) | [Ask question](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/reader?op=ask) | [Request change](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/reader?op=request-change) |
**Status:** Draft
**Source Ideas:** —

## Summary

Read novels and comics on Android, resume from a saved place, and complete
site verification when a source requests it.

## Problem

Readers need to find their place after exploring another chapter or closing
Momiji. When a source requests verification, readers need to see which site
they are working with and finish its check inside Momiji.

## Behavior

<!-- How the feature works. Group rules under ### topic headings; write each
     enforceable rule as a `#### REQ: <slug>` entry under its topic. -->

### Reading and progress

Applies to Android. A future reader can reuse these behavior rules and
specify its platform interactions separately.

#### REQ: saved-position

Continue opens a saved chapter and restores its visible text block or
comic picture. Momiji saves a position after scrolling settles or on
pause. Momiji records a comic position at base zoom to account for display
width changes. A title without saved progress offers Read.

#### REQ: chapter-navigation

Back returns to a previous chapter position when available. Leaving a
reader returns to its entry screen. Sampling another chapter preserves
established reading progress until a reading action replaces it.

#### REQ: pull-to-next-chapter

In Pull mode, a novel or comic follows an upward drag past its end
with growing resistance. After 150 dp of pull, its ring fills, grows,
and shows a check. Its instruction crossfades to “Release for”.
Give one threshold tick per gesture when Vibration is on. Restore
its arrow and “Pull for” when a drag retreats below that distance.
Release at full to open a next chapter and slide it up as it becomes
ready. A short release springs its ring and chapter back. Tapping
its ending also opens a next chapter. A pinch or zoomed comic pan
keeps its normal behavior. With Less motion on, keep ring progress,
labels, and icons, and skip chapter movement and ring scaling.

#### REQ: reading-time

Count time only while a resumed reader shows loaded text or rendered
comic pixels. Exclude placeholders, headers, and time in other screens.

#### REQ: reader-defaults

Start novels in Web novel layout with Libron. Start both novels and
comics with Pull as their next chapter action. Keep saved choices when
an update changes defaults.

### Browser

#### REQ: verification-sheet

Android shows site verification in a sheet. Its only header shows which
host is open or loading, a loading indicator, Reload, and Done. Its
embedded browser keeps site session state. When verification succeeds or
someone taps Done or dismisses this sheet, Momiji retries its source request.

### Planned changes

- Select novel text, copy it, or explicitly search for it on a web page.
- Add a browser preference for eligible links. Document routing for
  each entry point and check that returning preserves reader progress.
- Verify that Home, Library, and Continue reopen a title at its last
  saved chapter and position after restarting.

## Acceptance Criteria

<!-- One or more Given/When/Then criteria per REQ. -->

### AC: reopen-saved-chapter

**Given** a saved novel or comic position, **when** a reader taps
Continue, **then** open its chapter and restore its saved content.

Evidence: `KeepPlaceTest`, `ComicStripTest`. Recheck process restart
and entry-point consistency in a device walk.

### AC: return-to-previous-chapter

**Given** a reader moves from a saved chapter to another one, **when**
Back returns to that chapter, **then** restore its previous position.

Evidence: `KeepPlaceTest`.

### AC: release-chapter-pull

**Given** a novel or unzoomed comic with a next chapter in Pull mode,
**when** a reader drags past its end, **then** its ring follows touch
while its chapter moves with growing resistance. At full, show a check,
crossfade to “Release for”, and tick once when Vibration is on. A
retreat below full restores its arrow and instruction. Release below
full to spring back, release at full to slide a next chapter into view,
or tap to open it directly.

### AC: calm-chapter-pull

**Given** Less motion is on, **when** a reader pulls and releases at a
chapter ending, **then** show ring progress and swap its icon and
instruction, with chapter movement and ring scaling off.

Evidence: `PullStateTest` covers distance, threshold, release, and
cancellation. Check visual motion, zoom, and vibration on Android.

### AC: count-visible-reading

**Given** a reader displays loaded content, **when** Android pauses
that reader, **then** count elapsed visible reading before pause only.

Evidence: `ReadingDurationTest`.

### AC: start-with-reader-defaults

**Given** a fresh install, **when** someone opens reading settings,
**then** show Web novel and Libron for novels and Pull for both
novels and comics.

### AC: keep-saved-reader-defaults

**Given** a saved choice of Book, System serif, or Card, **when** an
updated install loads reading settings, **then** keep each saved choice.

Evidence: `ReaderSettingsSerializerTest` covers fresh and saved defaults.

### AC: verify-without-title

**Given** a source presents a browser check, **when** its sheet opens,
**then** show one header with its host, loading state, Reload, and Done.

### AC: finish-site-verification

**Given** an open verification sheet, **when** verification succeeds or
someone taps Done or dismisses it, **then** close this sheet and retry with
its site session.

Check on Android with a local fixture that requests verification.

## Open Questions

Which links should use a future browser preference? Verify each existing
entry point before enabling alternative routing.

---

This document follows <https://specscore.md/feature-specification>.

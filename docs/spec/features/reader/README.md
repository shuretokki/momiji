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

#### REQ: save-picture

Long-press a loaded novel illustration to choose a destination in
Android’s file picker. Save its original bytes, including embedded
pictures. Keep normal taps, scrolling and comic gestures unchanged.
Offer this action in original and translated chapters.

#### REQ: translate-chapter

Offer on-device chapter translation in an optional offline APK. Keep
standard installs free of its controls, language engine and downloads.
Both builds share one app identity and library. In chapters with prose,
offer Translate chapter and Open title details in a reader control menu.
Show From and To side by side. Require two different languages.
Download missing packs over Wi-Fi by default.
Show a size estimate before offering mobile data for one attempt.
After two minutes waiting for packs, offer a retry. Each retry and
new translation starts with mobile data off.
Keep the original available and leave saved chapter content unchanged.
Start with the full translation. Paragraph pairs place each original
above its translation, showing pictures and dividers only once.
Keep completed translations and reading views across rotation.
Dismissal stops translation. After a failure, announce its error to
screen readers and offer Retry.

#### REQ: saved-position

Continue from its card, navigation button and long-press list, plus
Home's featured cover, open a saved chapter and restore its text block or
comic picture after reopening Momiji. Title rows and tiles on Home and
Library open details, where Continue resumes the same position.

Momiji checkpoints visible progress as often as every 300 ms during
scrolling and saves again on pause or when leaving with toolbar or system
Back. If Android kills Momiji without a pause, reopening uses its latest
completed save. Momiji records comic offsets at base zoom. A picture
with unknown dimensions opens at its top.

#### REQ: chapter-navigation

Back returns to a previous chapter position when available. Leaving a
reader returns to its entry screen. Sampling another chapter preserves
established reading progress until a reading action replaces it.

When a source allows prefetching, prepare the next chapter once 80%
of the last loaded chapter's content has come into view. Count text
blocks and pictures. Skip headings, endings and earlier chapters.

#### REQ: pull-to-next-chapter

In Pull mode, a novel or comic follows an upward drag past its end
with growing resistance. After 150 dp of pull, its ring fills, grows,
and turns its arrow into a check. Immediately show “Release for”.
Give one threshold tick per gesture when Vibration is on. Restore
its arrow and “Keep pulling for” when a drag retreats below that distance.
Release at full to open a next chapter and slide it up as it becomes
ready. A short release springs its ring and chapter back. Tapping
its ending also opens a next chapter. A pinch or zoomed comic pan
keeps its normal behavior. With Less motion on, keep ring progress,
labels, and icons, and skip chapter movement and ring scaling.

#### REQ: restore-background-screen

When Android recreates a background task, restore its open screen and
back stack. If a reader was open, restore its last visible chapter and
position, including a chapter sampled outside saved shelf progress.

#### REQ: reading-time

Count time only while a resumed reader shows loaded text or rendered
comic pixels. Exclude placeholders, headers, and time in other screens.

#### REQ: reader-defaults

Start novels in Web novel layout with Libron. Start both novels and
comics with Pull as their next chapter action. Keep saved choices when
an update changes defaults.

### Present novels and comics

#### REQ: reader-novel-presentation

Show a centered chapter heading in Book layout and a start-aligned heading with
available reading details in Web novel layout. Keep headings, quotes, and
dividers in reading order. Save font, size, alignment, bold word starts,
spacing, margins, and background choices. Full screen, Keep screen on, and
Volume keys scroll apply to both formats. See [Android settings](../../../android/settings.md).

#### REQ: reader-inline-illustrations

Show novel illustrations in chapter order. Reserve space while an illustration
loads. Use supplied alternative text or a generic picture description. If an
illustration fails, show Retry in its place. Offer [saving](#req-save-picture)
once it loads.

#### REQ: reader-comic-strip-rendering

Show comic pages as a vertical strip. Center pages at your chosen width and
apply gaps between pages, background, and dimming. Use known dimensions to
reserve page space and draw visible image regions. Keep available pixels
visible while replacement tiles load. Show loading and retry states for pages
without pixels. Show a page count with visible reader controls.

#### REQ: reader-comic-zoom-and-pan

Pinch around your fingers between 1× and 3× relative to your chosen page
width. Double-tap to zoom to 2× from base or return to base when enlarged.
Keep content anchored around your tap or pinch within scroll and pan bounds.
Drag horizontally to pan an enlarged page and vertically to scroll. Touch
interrupts a zoom glide. With Less motion, double-tap applies zoom at once.

### Browser

#### REQ: verification-sheet

Android shows site verification in a sheet. Its only header shows which
host is open or loading, a loading indicator, Reload, and Done. Its
embedded browser keeps site session state. When verification succeeds or
someone taps Done or dismisses this sheet, Momiji retries its source request.

### Library transfer

#### REQ: backup-plugin-identities

Export saved titles and history with plugin list addresses and installed
plugin identities. An identity pairs its list address or file marker with
its plugin ID. Export only this plugin metadata. Keep backups within
16 MiB and require HTTPS list addresses without embedded credentials.
Import version 1 files with an empty set of plugin identities. Older
versions reject version 2 because its `plugins` field is unknown.

#### REQ: confirm-plugin-restore

Show missing list addresses and plugin identities before import. Mark
missing file plugins for manual reinstall. Wait for confirmation before
merging titles and history, fetching lists, or installing plugins. A
missing plugin can require restoring its list even if someone removed
that list before backup.

#### REQ: restore-plugins-independently

Merge titles and history first. Skip lists and plugins already present.
Use standard list and install paths, including code verification and
host approval when a plugin requests a new host. Report failed lists,
missing or failed plugins, and file plugins still to reinstall. Keep
imported library records when a plugin fails.

#### REQ: restore-app-settings-by-choice

Include appearance, launcher icon, reader and comic settings, and new
chapter check frequency in version 3 backups. Exclude sign-ins, tokens,
caches, and per-plugin secrets. When a backup includes app settings, show
an off-by-default switch to replace them. Apply this choice separately
from library and plugin import. Keep each current value when its backup
value is missing, unknown, or invalid.

### Planned changes

- Select novel text, copy it, or explicitly search for it on a web page.
- Add a browser preference for eligible links. Document routing for
  each entry point and check that returning preserves reader progress.

## Acceptance Criteria

<!-- One or more Given/When/Then criteria per REQ. -->

### AC: save-picture

**Given** a novel with embedded and remote pictures, **when** a reader
holds a loaded picture and chooses a file, **then** save matching bytes
with a suitable extension and report success. Cancel without saving.
Repeat in a translated chapter. Verify a quick tap toggles reader controls,
scrolling opens no picker and comic pages keep their zoom gestures.

Tests: `SourcePictureLoaderTest`, `SourcePictureTest`

Manual: Save embedded and remote pictures from original and translated
chapters. Compare bytes and check file extensions and success notices.
Cancel a save and verify that no file remains. Check quick taps, scrolling,
and comic zoom. Tests cover decoding and staging without using Android's
picker.

### AC: translate-chapter

**Given** an optimized offline build and a novel chapter, **when** a
reader opens Menu → Translate chapter, chooses two languages
and confirms translation, **then** translate its text on device in
reading order, keeping pictures in place. Open in Full chapter view.
Switch to Pairs and Original without losing your visible paragraph
or starting another translation. Rotate your device and verify that
your selected view stays open. Close this sheet. With packs installed,
repeat offline.
With a missing pack, cancel while waiting for Wi-Fi and check that
your original remains readable.

On first opening Translate chapter, verify that its estimate of about
30 MB per pack appears above **Allow mobile data this time**, and that
this switch appears above **Translate**. Verify that mobile data starts
off. Allow it for one translation. Check that a retry or new request
needs fresh consent. Leave a pack unavailable for two minutes. When an
error and **Retry** appear, verify that its estimate still appears above
this switch, which now appears above **Retry**.
With TalkBack on, verify that it reads this error as Retry appears,
without moving focus to its text. Retry with that pack still
unavailable and verify that TalkBack reads a new failure.

Install a standard APK over an offline build of that version. Verify
saved titles and progress remain available and translation controls
disappear. Switch back and translate a chapter again.

Tests: `TranslationConsentTest`

Manual: Follow this scenario on signed builds, including pack downloads,
consent reset, timeout, TalkBack, rotation, offline use, and edition switches.
Instrumentation checks control order in preset initial and retry states.

### AC: reopen-saved-chapter

**Given** a saved novel or comic position and a fresh app launch,
**when** a reader taps Continue on its card, navigation button or details
page, taps Home's featured cover, or selects a title from Continue's
long-press list, **then** open its saved chapter and text block or comic
picture. **Given** a title row or tile, **when** a reader taps it,
**then** open its details.

Tests: `ReadingRestoreTest`, `ReaderViewModelTest`, `ComicStripTest`,
`android/walks/restore.yaml`

Manual: After process restart, check Continue from its card, navigation
button, long-press list, and details. Check Home's featured cover. Verify
exact novel and comic positions. Check that title rows and tiles on Home
and Library open details. Our walk checks a novel Continue route and a
comic details route.
`ReaderOpeningTest` separately checks retained chapter metadata when a
chapter disappears from its list.

On a disposable emulator, run `just walk android/walks/restore.yaml <serial>`
to check paragraph 60 and comic row 5 before scrolling. This walk clears
Speed app data at setup.

### AC: save-before-leaving

**Given** a reader scrolls in a loaded chapter, **when** they use toolbar
or system Back within 300 ms or Android pauses Momiji, **then** save
their visible position for reopening. **Given** Android kills Momiji
without a pause, **when** a reader reopens that title, **then** restore
its last completed checkpoint.

Tests: `ReadingRestoreTest`, `ReaderViewModelTest`, `android/walks/restore.yaml`

Manual: Use a long novel chapter and a comic strip with uncached picture
sizes. Scroll and use toolbar Back within 300 ms, then repeat with system
Back. Reopen after each exit and after Android pauses Momiji. Check your
saved position each time. Kill without pause and verify that Reader restores
its last completed checkpoint. Tests check pending saves and relaunch
without measuring exit timing. `KeepPlaceTest` separately checks stale
writes during chapter changes.

### AC: return-to-previous-chapter

**Given** a reader moves from a saved chapter to another one, **when**
Back returns to that chapter, **then** restore its previous position.

Tests: `KeepPlaceTest`

Manual: Use Back between chapters on Android and inspect restored scroll
position. This test asserts Reader's start position after opening a past
chapter through its model.

### AC: release-chapter-pull

**Given** a novel or unzoomed comic with a next chapter in Pull mode,
**when** a reader drags past its end, **then** its ring follows touch
while its chapter moves with growing resistance. At full, turn the arrow
into a check, switch directly to “Release for”, and tick once when Vibration is on. A
retreat below full restores its arrow and instruction. Release below
full to spring back, release at full to slide a next chapter into view,
or tap to open it directly.

Tests: `PullStateTest`, `android/walks/reading.yaml`

Manual: On Android, check ring, arrow, and label changes, actual vibration,
chapter slide, and gesture handoff with comic zoom. State tests cover pull
math and release callbacks, and our walk asserts a tap opens chapter two.

### AC: calm-chapter-pull

**Given** Less motion is on, **when** a reader pulls and releases at a
chapter ending, **then** show ring progress and swap its icon and
instruction, with chapter movement and ring scaling off.

Tests: `PullStateTest`

Manual: Enable Less motion in Android and inspect ring progress, icon,
label, and scale during pull and release. This test supplies zero motion
duration and asserts no chapter offset without rendering ring controls.

### AC: return-after-background-process-death

**Given** Android ends Momiji's process in a background task, **when** a
reader returns to that task, **then** restore its previous screen and
Back history. For an open reader, show its last visible chapter and
position, including a sampled chapter.

Tests: `NavigationStateTest`, `ReaderViewModelTest`

Manual: Return through Recents after Android ends a background process.
Verify your previous screen and Back history. Repeat with an ordinary
chapter and a sampled chapter, checking each visible chapter and scroll
position. Tests check route snapshots and position reporting without ending
a process.

### AC: count-visible-reading

**Given** a reader displays loaded content, **when** Android pauses
that reader, **then** count elapsed visible reading before pause only.

Tests: `ReadingDurationTest`

Manual: Pause Android while loaded content is visible and inspect recorded
time after leaving it paused. This test passes visibility changes directly
to its timer, leaving Android lifecycle wiring unchecked.

### AC: start-with-reader-defaults

**Given** a fresh install, **when** someone opens reading settings,
**then** show Web novel and Libron for novels and Pull for both
novels and comics.

Tests: `ReaderSettingsSerializerTest`

Manual: Open fresh novel and comic reading settings and inspect selected
controls. This test asserts stored defaults without opening either screen.

### AC: keep-saved-reader-defaults

**Given** a saved choice of Book, System serif, or Card, **when** an
updated install loads reading settings, **then** keep each saved choice.

Tests: `ReaderSettingsSerializerTest`

Manual: Install an update over saved choices and inspect controls. This
test reads existing settings JSON without driving an Android update.

### AC: change-novel-presentation

**Given** an open novel, **when** you change layout to Book and adjust text
and background settings, **then** see a centered chapter heading and updated
prose. Return to Web novel and see its start-aligned heading and available
reading details. Reopen this chapter to check your saved choices.

Tests: `ReaderSettingsSerializerTest`

Manual: Check Book's centered heading and updated prose. Switch to Web novel
and check its start-aligned heading and available reading details. Reopen and
verify text and background choices. Serializer tests check stored settings.
`ReaderBackgroundTest` checks custom background contrast and limits separately.

### AC: load-and-retry-reader-illustration

**Given** a novel with text around an illustration and a failing image
request, **when** you reach that picture, **then** see an inline retry state.
Tap Retry after restoring access and verify that this picture fills its
place in reading order and exposes its supplied alternative text.

Tests: `ChapterPictureTest`

Manual: Fail and retry an inline illustration on Android and inspect
picture placement and accessibility output. Parser tests check supplied
alternative text in picture blocks without rendering them.

### AC: display-and-retry-comic-pages

**Given** a multi-page comic with known dimensions and one unavailable page,
**when** you read its strip and change width, gap, background, and dimming,
**then** see centered pages, adjusted spacing and color, and a retry control
in its failed slot. Retry after restoring access and verify that this page
appears in order. Reveal controls to see its chapter page count.

Tests: `ComicStripTest`, `StripTest`

Manual: Change width, gap, background, and dimming. Check centering,
spacing, color, and dimming. Verify that Retry appears in its failed slot
and restores that page in order. Reveal controls and compare their count
with known pages. Tests check geometry and counts without rendering this
strip.

### AC: zoom-and-pan-comic-strip

**Given** a displayed comic page, **when** you pinch and drag horizontally,
**then** keep zoom and pan inside picture bounds and retain vertical scrolling.
Double-tap at base zoom and again when enlarged to toggle 2× and base around
your tap. Repeat with Less motion on and verify that zoom jumps to its target.

Tests: `ComicStripTest`, `ComicGlideTest`

Manual: Pinch, pan, scroll, and double-tap on Android. Repeat with Less
motion to check an immediate zoom. Tests check bounds, pivot math, and zoom
and scroll offsets during a glide without driving Android gestures.

### AC: verify-without-title

**Given** a source presents a browser check, **when** its sheet opens,
**then** show one header with its host, loading state, Reload, and Done.

Manual: Open this sheet on Android with a local verification fixture.
Check its single header and controls. Cookie tests do not inspect rendering.

### AC: finish-site-verification

**Given** an open verification sheet, **when** verification succeeds or
someone taps Done or dismisses it, **then** close this sheet and retry with
its site session.

Tests: `VerificationCheckTest`, `VerificationCookiesTest`

Manual: Use a local Android verification fixture. Check sheet closure and
inspect retry requests after success, Done, and dismissal. Tests assert
completion callbacks and cookie forwarding without driving this sheet.

### AC: round-trip-plugin-identities

**Given** an installation with registered lists and installed plugins,
**when** someone exports and opens a backup, **then** version 2 and later
carry its list addresses and plugin identities. Reject invalid addresses
and read version 1 files with no plugin changes.

Tests: `BackupPluginsTest`

Manual: Open an exported version 3 file through Android's picker and check
its plugin metadata. Unit assertions exercise version 2 metadata, invalid
addresses, and version 1 parsing.

### AC: preview-restore

**Given** a backup lists a new plugin list, a missing remote plugin, and
a missing file plugin, **when** someone opens it, **then** show each
pending change and ask before applying it. Cancel leaves both stores
untouched and starts no downloads.

Tests: `BackupPluginsTest`

Manual: Open and cancel a backup on Android. Check each preview entry,
both stores, and requests. Plan tests assert pending items and no download
before restore without testing cancellation in Android.

### AC: keep-library-on-plugin-failure

**Given** a confirmed backup contains available and missing plugins,
**when** Momiji imports it, **then** report missing or failed plugins
and keep imported titles and history. A repeat import skips lists and
plugins that succeeded. A restored plugin uses normal host approval.

Tests: `BackupPluginsTest`

Manual: Confirm and repeat a partial restore on Android, inspect its failure
report and imported library, then trigger host approval. Plugin tests check
failure results, skipped installs on repeat, and initial host decisions.

### AC: keep-or-replace-app-settings

**Given** a backup with app settings, **when** someone confirms import
with Replace app settings off, **then** keep current settings. When
someone enables this switch, apply valid backup values and keep current
values for missing, unknown, or invalid fields. Library and plugin
import run with either choice. When a backup has no app settings, omit
this switch.

Tests: `BackupPreferencesTest`, `LibraryBackupTest`

Manual: Check switch visibility with and without backup settings. Import
with each choice and inspect resulting settings, titles, and plugins. Tests
check preference merges and library imports without driving confirmation
or plugin installation.

## Open Questions

Which links should use a future browser preference? Verify each existing
entry point before enabling alternative routing.

---

This document follows <https://specscore.md/feature-specification>.

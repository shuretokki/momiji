---
format: https://specscore.md/feature-specification
status: Draft
---

# Feature: Android installation

> [SpecScore.**Studio**](https://specscore.studio): | [Explore](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/android-installation?op=explore) | [Edit](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/android-installation?op=edit) | [Ask question](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/android-installation?op=ask) | [Request change](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/android-installation?op=request-change) |
**Status:** Draft
**Source Ideas:** —

## Summary

Install a signed Android edition, switch editions in place, and check for updates.

## Problem

Readers need to choose whether to install translation support and update
without losing their library or switching editions unexpectedly.

## Behavior

### Install and identify an edition

#### REQ: android-install-editions

Install Momiji on Android 8.0 or later. Standard and Offline packages of one
release share an app ID, signing key, and version. Install a signed package
of your preferred edition at your installed version or a newer one over
Momiji to keep its library, reading progress, and settings. Offline includes
on-device translation. See [Translate chapter](../reader/README.md#req-translate-chapter).

#### REQ: android-about-edition

Show your installed version in Settings and your edition in About. About
links to GitHub and issue reporting and opens Credits, Licenses, and Privacy
in separate sheets.

### Update an installed edition

#### REQ: android-check-for-updates

Published editions check on foreground entry once 24 hours have passed
since their previous attempt. Check for updates in About bypasses this wait.
Manual checks report a failure or confirm that you are up to date. Automatic
check failures stay quiet. Offer only a newer stable release with a valid
asset for your installed edition.

#### REQ: android-download-and-install-update

Show your edition's offered version and download size. Start its APK
download only after you choose Download. Cancel or Back dismisses this
offer without requesting an APK. Allow cancellation during download. Verify
size, SHA-256 digest, package ID, and version before offering Install.
Report failure for an invalid download and discard it. If Android requires
permission, open its settings and let you tap Install again. Android handles
final installation confirmation.

## Acceptance Criteria

### AC: switch-android-editions-in-place

**Given** signed Standard and Offline packages of one version and saved
progress in Offline, **when** you install Standard over it, **then** About
shows Standard, your library and reading place remain, and translation
controls disappear. Install Offline over Standard and verify that its
translation controls return.

Manual: Switch both ways with signed packages on Android. Package inspection
cannot check retained progress or which controls appear after installation.

### AC: open-android-about

**Given** Momiji is installed, **when** you open Settings and tap About,
**then** see your installed edition and version. Open and dismiss each
information sheet and verify that About stays open.

Manual: Open and dismiss each sheet on Android. No test asserts About's
edition and version labels or its screen state after dismissal.

### AC: check-matching-android-update

**Given** a published edition and an automatic check less than 24 hours ago,
**when** you return Momiji to foreground and then check manually in About,
**then** only your manual action asks for release metadata. With both packages
available for a newer stable version, verify that it offers your edition.
Repeat with invalid metadata and verify that no download is offered.

Tests: `UpdateTest`

Manual: Observe release requests on foreground return and from About, then
inspect which offer appears. Unit tests check timing and package selection.

### AC: verify-and-hand-off-android-update

**Given** an update offer, **when** you dismiss it, **then** observe no APK
download request. Check again, select Download, and supply a package with a
mismatched size, digest, ID, or version. Verify that Install stays unavailable.
With a valid package and installer permission off, tap Install, grant
permission, then tap Install again and verify that Android opens its installer.

Tests: `UpdateTest`

Manual: Dismiss an offer on Android and verify that no APK request starts.
Download signed test packages with mismatched size, digest, ID, and version
separately. Verify that Install stays unavailable after each failure. Grant
installer permission for a valid package and tap Install again. Unit tests
check size, digest, and cancellation before writing.
[Release checks](../../README.md#change-note-for-release-verification)
verify artifacts separately.

## Open Questions

None at this time.

---

This document follows <https://specscore.md/feature-specification>.

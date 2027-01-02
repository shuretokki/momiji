---
format: https://specscore.md/feature-specification
status: Draft
---

# Feature: Settings

> [SpecScore.**Studio**](https://specscore.studio): | [Explore](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/settings?op=explore) | [Edit](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/settings?op=edit) | [Ask question](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/settings?op=ask) | [Request change](https://specscore.studio/app/github.com/shuretokki/momiji/spec/features/settings?op=request-change) |
**Status:** Draft
**Source Ideas:** —

## Summary

Find Android settings and change how Momiji looks, moves, and opens.

## Problem

Readers need to locate controls and keep their preferred appearance across visits.

## Behavior

### Find controls and manage data

#### REQ: settings-search

Open Settings from a main tab's gear. Match text against indexed setting
labels and page names without regard to case. Group results by page, expose
their count to screen readers, and show an empty message when none match.
Picking a result opens its page. For a result on Settings itself, clear
search and restore its groups.

#### REQ: settings-picture-cache

Show how much space kept pictures occupy. Clear kept pictures removes cached
covers and chapter pictures and shows a completion notice. For other data
actions, see [Library](../library/README.md#behavior) and
[Home recommendations](../home/README.md#req-home-recommendations).

### Change appearance and feedback

#### REQ: settings-appearance

Save your mode, surface style, corner shape, and color scheme. Auto follows
your device's light or dark mode. Show Highlight in Crisp dark mode and
Black background in Soft dark mode. Save your app font, text size, launcher
icon, start page, Home top, Continue in navigation, and format label style.
See [Android settings](../../../android/settings.md) for defaults.

#### REQ: settings-cover-quality

Apply Cover quality to expanded novel and comic covers. Original skips
sharpening. Auto sharpens covers below 80% of target width. High sharpens
any undersized cover within memory limits.

#### REQ: settings-less-motion

Less motion starts off. When enabled, app-driven page transitions settle at
once, cover travel and press shrink stop, and direct feedback continues to
follow your touch or scroll. When off, supported animation follows Android's
animator duration scale. Vibration has its own switch. See [Motion by area](../../../android/motion.md)
and [Reader's chapter pull](../reader/README.md#req-pull-to-next-chapter).

## Acceptance Criteria

### AC: find-indexed-settings

**Given** Settings is open, **when** you type `less MOTION`, **then** see
Less motion grouped under Appearance. Pick it to open that page. Search
for Clear history and pick its match to return to Settings groups. Enter an
unmatched term to see an empty message.

Tests: `SettingsInventoryTest`, `android/walks/settings-search.yaml`

Manual: Search for `less MOTION` and check Appearance grouping and
navigation. Select Clear history from search and verify that Settings
groups return. Enter an unmatched term and check its empty message. Tests
check index membership and one lowercase search.

### AC: clear-kept-pictures

**Given** cached covers and chapter pictures, **when** you tap Clear kept
pictures, **then** see a completion notice and an updated cache size. Open
Library and verify that saved titles and history remain available.

Manual: Clear a seeded picture cache on Android and inspect its size,
completion notice, and Library. No test asserts these outcomes together
after this action.

### AC: keep-appearance-choices

**Given** Appearance in Dark mode, **when** you switch from Crisp to Soft,
**then** Black background replaces Highlight. Set a different font, text
size, icon, start page, and Home top. Relaunch and verify each choice stays
selected and your chosen start page opens.

Tests: `AppearanceSerializerTest`, `LauncherIconsTest`,
`android/walks/launcher-icon.yaml`

Manual: Change Crisp to Soft and inspect dark controls, then relaunch
after changing all listed choices. Inspect icon presentation in Android's
launcher. Tests check stored values and icon persistence, leaving control
visibility, launcher presentation, and start-page routing unchecked.

### AC: apply-expanded-cover-quality

**Given** a cover whose source width is above 80% and below 100% of its target,
**when** you open its details using Auto, High, and Original, **then** only
High sharpens this cover when memory allows. Repeat below 80% and verify
that Auto also sharpens it.

Tests: `CoverQualityTest`, `CoverSharpeningTest`

Manual: Compare expanded covers on Android at both source sizes across
all modes. Tests check Auto versus High near target and sharpening itself,
leaving Original, below-threshold Auto, and details wiring unchecked.

### AC: reduce-app-motion

**Given** Android animations are enabled, **when** you turn on Less motion
and switch tabs or open a title with eligible cover motion, **then** see an
immediate transition without cover travel. Scroll and verify that shading
still tracks your scroll. Relaunch and verify that Less motion remains on.

Tests: `AppearanceSerializerTest`, `android/walks/settings-search.yaml`

Manual: Enable Android animations and Less motion. Switch tabs, open an
eligible title, and verify immediate transitions without cover travel.
Check scroll shading. Tests verify persistence. `MotionPageTest` separately
checks motion reference entries.

## Open Questions

Which Android window, sheet, and popup transitions still animate with Less
motion? [Motion by area](../../../android/motion.md) marks cases to check.

---

This document follows <https://specscore.md/feature-specification>.

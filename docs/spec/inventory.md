# Find existing Momiji features

Use this inventory to find Android code, contracts, and checks. Start with
[README features][features], [reading][reading], and [release notes][release].
Reader is a draft and is our only [indexed feature specification][index]. Its
requirements describe expected behavior. Linked tests, walks, and Gallery
samples describe coverage. Device results require a run on Android.

**Version baseline.** Release `v0.0.6` includes illustration saving, revised About
and translation screens, and expanded cover quality. Main at `dd933bf` adds a
translation failure live region and updates its Reader contract. Those are
its only changes since `v0.0.6`. [Release notes][release] · [Translation sheet][sheet]

## Resume reading and find Home news

Home offers a featured cover or Continue card, Jump back in, and genre-ranked
picks you can hide and undo. A navigation shortcut also offers Continue and a
long-press title switcher. News shows new chapters, plugin updates, and sources
that need verification. [Settings][settings] · [Parts][parts] · [News code][news] ·
[Home cover samples][home-gallery]

- **Partial contract.** [Saved position][saved] and [reopen a saved chapter][reopen]
  cover Continue entry points and title rows. Picks, news, and refresh have
  no indexed contract.
- **Checks.** [HomeTasteTest][taste-test] checks ranking and hiding picks.
  [HomeRefreshTest][refresh-test] checks refresh state and result priority.
  [HomeNewsTest][news-test] checks greeting times only. Gallery shows cover
  states. News taps and each Continue route need app checks.

## Browse sources and search for titles

Browse opens installed source catalogs and groups locally known genres.
Catalogs have source search and supported ordering and filters. Search shows
recent terms, library matches, and submitted source results. See Settings for
when Novels and Comics filters appear. [Browse][browse] · [Catalog][catalog] ·
[Search][search] · [Format choices][settings]

- **Contract gap.** Discovery, catalog paging, and Search have no indexed contract.
- **Checks.** [SourceViewModelTest][source-test] checks repeat-page stopping,
  lookahead limits, and ordering changes. [SearchViewModelTest][search-test]
  checks result grouping, blank queries, and cancellation on clear. These
  checks use test sources. Catalog and Search interactions need app checks.

## Save titles, review history, and transfer a library

Library keeps saved titles, pins, and history. New chapter checks follow your
saved frequency. JSON backups carry titles and history, plugin identities from
version 2, and settings you can opt to restore from version 3. [Library][library] ·
[Backup reference][settings]

- **Partial contract.** [Reading time][time] and [count visible reading][count]
  cover history timing. For transfer, see [backup identities][backup] and
  [round trip][roundtrip], [confirm restore][confirm] and [preview][preview],
  [independent restore][independent] and [plugin failure][failure], and
  [settings choice][choice] and [keep or replace settings][replace]. Shelf
  management and chapter check scheduling have no indexed contract.
- **Checks.** [ReadingDurationTest][time-test] checks resumed intervals and
  readable content. [LibraryBackupTest][backup-test] checks merge, legacy places,
  and invalid files. [BackupPluginsTest][restore-test] checks metadata and repeat
  and partial restores. [BackupPreferencesTest][pref-test] checks opt-in and
  invalid values. File selection, confirmation, and host approval need app checks.

## Read novels and navigate chapters

Reader offers text, layout, and background settings, chapter selection, and
pull or tap at chapter endings. Hold a loaded illustration to save its original
bytes through Android's file picker, including in translated views.
[Reading][reading] · [Reader settings][settings] · [Picture saving][save-code]

- **Contracts.** See [chapter navigation][nav] and [return to a previous chapter][back],
  [saved position][saved] and [save before leaving][leaving],
  [pull to next chapter][pull] and [release a pull][release-pull],
  [background restore][background] and [return after process death][death], and
  [save a picture][save] and its [acceptance check][save-ac].
  If a source allows prefetching, Reader must prepare its next chapter once
  80% of content in its last loaded chapter has come into view. Count text
  blocks and pictures, skipping headings, endings, and earlier chapters.
- **Checks.** [KeepPlaceTest][place-test] checks sampled chapters and chapter
  Back. [ReaderViewModelTest][reader-test] checks pending saves and restored
  positions. It also calls `loadAhead()` twice and checks that opening chapter 2
  reuses a single fetch. [StripTest][strip-test] checks where that 80% boundary
  falls. Verify on Android when scrolling triggers prefetch.
  [NavigationStateTest][nav-test] checks saved routes and back stack.
  [PullStateTest][pull-test] checks threshold, release, and cancellation logic.
  [ChapterPictureTest][picture-test] checks address parsing and block metadata.
  Check file picker cancellation and saved bytes on Android.
- **Walk.** [Reading walk][walk] runs on a [seeded Speed build][speed-seed].
  It taps into chapter 2 of a sample novel, scrolls a sample comic to its ending,
  and checks Continue after Back for both. Offline needs a separate run, as do
  other resume routes, process death, and pull gestures.

## Read and zoom long-strip comics

Comics scroll in a continuous strip with pinch and double-tap zoom and pan.
Comic settings adjust width, gaps, background, and dimming. [Reading][reading] ·
[Gestures][gestures] · [Comic settings samples][reader-gallery]

- **Partial contract.** [Saved position][saved] and [reopen a saved chapter][reopen]
  include comic offsets. [Pull to next chapter][pull] includes gesture handoff.
  Detailed zoom, pan, and strip rendering have no indexed contract.
- **Checks.** [ComicStripTest][comic-test] checks zoom bounds and pivot,
  visible pixels, and offset fallback when dimensions are missing. Gallery
  shows default and adjusted settings. Pinch, pan, and pull interactions need
  a separate device check from our [reading walk][walk].

## Translate a chapter offline

Offline offers on-device translation for chapters with prose, with Full chapter,
Pairs, and Original views. Standard omits translation. Debug uses Offline's
translation sources. [Reading][reading] · [Build variants][variants]

- **Contract and gap.** [Translate chapter][translate] and its [acceptance check][translate-ac]
  cover pack downloads, reading views, rotation, retry, and edition switching.
  In both baselines, consent copy estimates about 30 MB per pack and appears
  below **Allow mobile data this time**, above Translate or Retry. Reader calls
  for an estimate before offering mobile data. Code resets consent after each
  attempt and requests Wi-Fi when consent is off. [Consent copy][consent] ·
  [Sheet][sheet] · [Pack download code][packs]
- **Release difference.** Both baselines show an error and Retry. Only main
  wires failures into `SpokenStatus`, a polite Compose live region. First and
  repeated announcements without moving focus need a TalkBack check.
  [Sheet][sheet] · [Live region][spoken] · [Acceptance check][translate-ac]
- **Checks.** [ChapterTranslationTest][translation-test] calls `packConditions`
  with false, true, then false and checks `isWifiRequired` each time. It also
  checks block roles, request splitting, and cancellation in block conversion.
  Its Wi-Fi assertions cover flags only. Mobile data switch reset on retry,
  pack downloads, timeout, rotation, and spoken output need Android checks.

## Change appearance and find settings

Appearance offers themes, styles, cover quality, text scale, and Less motion.
Settings search links to matching rows. See [settings and defaults][settings],
[motion by area][motion], [design rules][design], and [shared parts][parts].

- **Partial contract.** [Reader defaults][defaults] covers [fresh][fresh] and
  [saved choices][kept]. [Pull to next chapter][pull] has a [Less motion check][calm].
  General appearance, settings search, and Less motion across other screens
  have no indexed contract.
- **Checks.** [SettingsInventoryTest][settings-test] compares labels and defaults
  with search and settings references. [ReaderSettingsSerializerTest][defaults-test]
  checks fresh defaults and saved choices. [GallerySamplesTest][gallery-test]
  checks sample presence and part and state listings. [Settings search walk][settings-walk]
  finds Less motion and checks its switch after relaunch. Motion needs visual checks.

## Manage plugins and complete site verification

Momiji starts without plugins. Add a list or install from a file. Plugins may
offer settings and sign-in. Our JavaScript host handles calls and validates
returned fields. Site verification opens an embedded browser sheet.
[Plugins][plugins] · [Plugin controls][plugin-code] · [Host][host] · [Sheet][verification]

- **Partial contract.** [Verification sheet][verify] covers [header controls][header]
  and [retry with a site session][finish]. Backup covers [plugin identities][backup]
  and [restore][independent]. General plugin management and host behavior have
  no indexed feature contract.
- **Checks.** [Host call tests][host-test] check result validation and argument
  forwarding. [PluginFileTest][file-test] checks file handling and sign-in
  retention or removal. [VerificationCheckTest][verify-test] checks cookie
  detection and single completion. Use a local Android fixture to check
  sheet controls and source retry after success, Done, or dismissal.

## Install, switch editions, and check for updates

Use signed Standard or Offline APKs. Both editions share an app identity.
About checks manually. Published builds also check on foreground entry with a
daily limit. Momiji offers a newer stable APK for your edition and verifies its
download before handing off to Android. [Install guide][install] · [Updater][updater]

- **Partial contract.** [Android package][packages] and [release verification][proof]
  change notes describe updates and release checks. Reader's [translation acceptance check][translate-ac]
  covers switching editions with progress intact. Installation and updates
  have no indexed feature specification.
- **Checks.** [UpdateTest][update-test] checks daily throttling, edition and
  asset selection, size and digest, and cancellation before writing.
  [APK inspection][apk-check] checks native translation library placement
  and Offline registrar constructors. [Release workflow][publish] checks signed
  packages and verifies attestations. Use signed builds on Android to check
  prompt dismissal, installer permission, and an in-place edition switch.

## Keep this inventory current

Update affected entries when a release, behavior change, contract, or check
changes what a contributor can find here. Put new requirements and acceptance
criteria in their [feature specification][index]. Record each branch check
result with its revision and scope. Use that result as evidence for that revision.

[index]: features/README.md
[features]: ../../README.md#features
[reading]: ../../README.md#reading
[plugins]: ../../README.md#plugins
[install]: ../../README.md#install
[release]: ../../CHANGELOG.md#006-2026-12-31
[settings]: ../android/settings.md
[parts]: ../android/parts.md
[design]: ../android/design.md
[motion]: ../android/motion.md
[saved]: features/reader/README.md#req-saved-position
[reopen]: features/reader/README.md#ac-reopen-saved-chapter
[time]: features/reader/README.md#req-reading-time
[count]: features/reader/README.md#ac-count-visible-reading
[backup]: features/reader/README.md#req-backup-plugin-identities
[roundtrip]: features/reader/README.md#ac-round-trip-plugin-identities
[confirm]: features/reader/README.md#req-confirm-plugin-restore
[preview]: features/reader/README.md#ac-preview-restore
[independent]: features/reader/README.md#req-restore-plugins-independently
[failure]: features/reader/README.md#ac-keep-library-on-plugin-failure
[choice]: features/reader/README.md#req-restore-app-settings-by-choice
[replace]: features/reader/README.md#ac-keep-or-replace-app-settings
[nav]: features/reader/README.md#req-chapter-navigation
[back]: features/reader/README.md#ac-return-to-previous-chapter
[leaving]: features/reader/README.md#ac-save-before-leaving
[pull]: features/reader/README.md#req-pull-to-next-chapter
[release-pull]: features/reader/README.md#ac-release-chapter-pull
[background]: features/reader/README.md#req-restore-background-screen
[death]: features/reader/README.md#ac-return-after-background-process-death
[save]: features/reader/README.md#req-save-picture
[save-ac]: features/reader/README.md#ac-save-picture
[translate]: features/reader/README.md#req-translate-chapter
[translate-ac]: features/reader/README.md#ac-translate-chapter
[defaults]: features/reader/README.md#req-reader-defaults
[fresh]: features/reader/README.md#ac-start-with-reader-defaults
[kept]: features/reader/README.md#ac-keep-saved-reader-defaults
[calm]: features/reader/README.md#ac-calm-chapter-pull
[verify]: features/reader/README.md#req-verification-sheet
[header]: features/reader/README.md#ac-verify-without-title
[finish]: features/reader/README.md#ac-finish-site-verification
[packages]: README.md#change-note-for-android-packages
[proof]: README.md#change-note-for-release-verification
[news]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/home/HomeNews.kt
[home-gallery]: ../../android/app/src/gallery/kotlin/io/github/shuretokki/momiji/gallery/HomeSamples.kt
[taste-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/home/HomeTasteTest.kt
[refresh-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/home/HomeRefreshTest.kt
[news-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/home/HomeNewsTest.kt
[browse]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/browse/BrowseScreen.kt
[catalog]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/browse/SourceScreen.kt
[search]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/browse/search/SearchTab.kt
[source-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/browse/SourceViewModelTest.kt
[search-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/browse/search/SearchViewModelTest.kt
[library]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/library/LibraryScreen.kt
[time-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/reader/ReadingDurationTest.kt
[backup-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/library/LibraryBackupTest.kt
[restore-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/library/BackupPluginsTest.kt
[pref-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/settings/BackupPreferencesTest.kt
[save-code]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/reader/PictureSave.kt
[place-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/reader/KeepPlaceTest.kt
[reader-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/reader/ReaderViewModelTest.kt
[strip-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/reader/StripTest.kt
[nav-test]: ../../android/app/src/androidTest/kotlin/io/github/shuretokki/momiji/navigation/NavigationStateTest.kt
[pull-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/reader/PullStateTest.kt
[picture-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/reader/ChapterPictureTest.kt
[walk]: ../../android/walks/reading.yaml
[speed-seed]: ../../android/app/src/speed/kotlin/io/github/shuretokki/momiji/speed/SpeedSeed.kt
[gestures]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/reader/comic/ComicGestures.kt
[reader-gallery]: ../../android/app/src/gallery/kotlin/io/github/shuretokki/momiji/gallery/ReadingSamples.kt
[comic-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/reader/comic/ComicStripTest.kt
[variants]: ../../android/app/build.gradle.kts
[consent]: ../../android/app/src/translation/res/values/strings.xml
[sheet]: ../../android/app/src/translation/kotlin/io/github/shuretokki/momiji/reader/TranslationSheet.kt
[packs]: ../../android/app/src/translation/kotlin/io/github/shuretokki/momiji/reader/ChapterTranslation.kt
[spoken]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/design/SpokenStatus.kt
[translation-test]: ../../android/app/src/testDebug/kotlin/io/github/shuretokki/momiji/reader/ChapterTranslationTest.kt
[settings-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/settings/SettingsInventoryTest.kt
[defaults-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/reader/ReaderSettingsSerializerTest.kt
[gallery-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/design/GallerySamplesTest.kt
[settings-walk]: ../../android/walks/settings-search.yaml
[plugin-code]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/browse/PluginsScreen.kt
[host]: ../../host/host.ts
[verification]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/source/VerificationSheet.kt
[host-test]: ../../test/unit/host/calls.test.ts
[file-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/plugin/PluginFileTest.kt
[verify-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/verify/VerificationCheckTest.kt
[updater]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/update/AppUpdates.kt
[update-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/update/UpdateTest.kt
[apk-check]: ../../tools/check-apks.ps1
[publish]: ../../.github/workflows/release.yml

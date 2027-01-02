# Find existing Momiji features

Use this inventory to find Android code, contracts, and checks. Start with
[README features][features], [reading][reading], and [release notes][release].
[Feature specifications][index] are Draft contracts for existing behavior.
Reader also lists planned changes separately. Linked tests, walks, and Gallery
samples describe coverage. Device results require a run on Android.

**Version baseline.** Published release `v0.0.6` includes illustration saving,
revised About and translation screens, and expanded cover quality. This
inventory describes Android code in this checkout. Reader translation consent
order and failure announcements differ from `v0.0.6`.
[Release notes][release] · [Translation sheet][sheet]

## Resume reading and find Home news

Home offers a featured cover or Continue card, Jump back in, and genre-ranked
picks you can hide and undo. A navigation shortcut also offers Continue and a
long-press title switcher. News shows new chapters, plugin updates, and sources
that need verification. [Settings][settings] · [Parts][parts] · [News code][news] ·
[Home cover samples][home-gallery]

- **Contracts.** [Home reading choices][home-reading], [Continue shortcut][home-continue],
  [recommendations][home-picks], [News][home-news], and [refresh][home-refresh].
  Reader covers [saved position][saved] and [reopening a saved chapter][reopen].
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

- **Contracts.** [Browse and genres][discover-browse], [catalog queries][discover-query],
  [paging][discover-pages], [Library matches][discover-local], [source search][discover-search],
  [recent terms][discover-recent], [format filters][discover-format],
  [title details][discover-details], [title actions][discover-actions], and
  [chapter selection][discover-chapters].
- **Checks.** [BrowseGenreTest][genre-test] checks grouping and source eligibility.
  [SourceViewModelTest][source-test] checks repeat-page stopping,
  lookahead limits, and ordering changes. [SearchViewModelTest][search-test]
  checks result grouping, blank queries, and cancellation on clear.
  [NovelStateTest][novel-state-test] checks format fallback and chapter page
  selection for Reader. [NovelViewModelTest][novel-model-test] checks chapter
  search and paging. Verify catalog, Search, title actions, and chapter row
  taps on Android. See [Discovery's open questions][discover-open].

## Save titles, review history, and transfer a library

Library keeps saved titles, pins, and history. New chapter checks follow your
saved frequency. JSON backups carry titles and history, plugin identities from
version 2, and settings you can opt to restore from version 3. [Library][library] ·
[Backup reference][settings]

- **Contracts.** [Shelves][library-shelves], [saving and pinning][library-pin],
  [history][library-history], [check frequency][library-checks], and
  [new chapter counts][library-counts]. [Reading time][time] and
  [count visible reading][count] cover history timing. For transfer, see
  [backup file handling][library-file], [record merging][library-merge],
  [backup identities][backup] and
  [round trip][roundtrip], [confirm restore][confirm] and [preview][preview],
  [independent restore][independent] and [plugin failure][failure], and
  [settings choice][choice] and [keep or replace settings][replace].
- **Checks.** [NovelShelfTest][shelf-test] checks ranking and due checks.
  [RecordEditsTest][record-test] checks Undo and partial chapter counts.
  [ReadingDurationTest][time-test] checks resumed intervals and
  readable content. [LibraryBackupTest][backup-test] checks merge, legacy places,
  and invalid files. [BackupPluginsTest][restore-test] checks metadata and repeat
  and partial restores. [BackupPreferencesTest][pref-test] checks opt-in and
  invalid values. Shelf actions, Home check timing, file selection, confirmation,
  and host approval need app checks.

## Read novels and navigate chapters

Reader offers text, layout, and background settings, chapter selection, and
pull or tap at chapter endings. Hold a loaded illustration to save its original
bytes through Android's file picker, including in translated views.
[Reading][reading] · [Reader settings][settings] · [Picture saving][save-code]

- **Contracts.** See [chapter navigation][nav] and [return to a previous chapter][back],
  [saved position][saved] and [save before leaving][leaving],
  [pull to next chapter][pull] and [release a pull][release-pull],
  [background restore][background] and [return after process death][death], and
  [novel presentation][novel-presentation], [inline illustrations][illustrations],
  and [save a picture][save] with its [acceptance check][save-ac].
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

- **Contracts.** [Strip rendering][comic-render] and [zoom and pan][comic-zoom].
  [Saved position][saved] and [reopen a saved chapter][reopen] include comic
  offsets. [Pull to next chapter][pull] includes gesture handoff.
- **Checks.** [ComicStripTest][comic-test] checks zoom bounds and pivot,
  visible pixels, and offset fallback when dimensions are missing. Gallery
  shows default and adjusted settings. Pinch, pan, and pull interactions need
  a separate device check from our [reading walk][walk].

## Translate a chapter offline

Offline offers on-device translation for chapters with prose, with Full chapter,
Pairs, and Original views. Standard omits translation. Debug uses Offline's
translation sources. [Reading][reading] · [Build variants][variants]

- **Contract.** [Translate chapter][translate] and its [acceptance check][translate-ac]
  cover pack downloads, reading views, rotation, retry, and edition switching.
  This checkout shows its estimate of about 30 MB per pack above
  **Allow mobile data this time**. That switch appears above **Translate** or
  **Retry**. Published `v0.0.6` shows its estimate below this switch. Code
  resets consent after each attempt and requests Wi-Fi when consent is off.
  [Consent copy][consent] ·
  [Sheet][sheet] · [Pack download code][packs]
- **Release difference.** Both baselines show an error and Retry. This checkout
  adds `SpokenStatus`, a polite Compose live region for failures. First and
  repeated announcements without moving focus need a TalkBack check.
  [Sheet][sheet] · [Live region][spoken] · [Acceptance check][translate-ac]
- **Checks.** [ChapterTranslationTest][translation-test] calls `packConditions`
  with false, true, then false and checks `isWifiRequired` each time. It also
  checks block roles, request splitting, and cancellation in block conversion.
  Its Wi-Fi assertions cover flags only. [TranslationConsentTest][consent-test]
  checks rendered order for initial and retry states. Mobile data switch reset
  on retry, pack downloads, timeout, rotation, and spoken output need Android checks.

## Change appearance and find settings

Appearance offers themes, styles, cover quality, text scale, and Less motion.
Settings search links to matching rows. See [settings and defaults][settings],
[motion by area][motion], [design rules][design], and [shared parts][parts].

- **Contracts.** [Search][settings-search], [appearance][settings-look],
  [cover quality][settings-cover], [Less motion][settings-motion], and
  [kept pictures][settings-cache]. [Reader defaults][defaults] covers [fresh][fresh] and
  [saved choices][kept]. [Pull to next chapter][pull] has a [Less motion check][calm].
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

- **Contracts.** [Installation][plugin-install], [revisions and uninstall][plugin-revision],
  [settings and checks][plugin-health], [host permissions][plugin-permissions],
  and [host calls][plugin-interface]. [Verification sheet][verify] covers [header controls][header]
  and [retry with a site session][finish]. Backup covers [plugin identities][backup]
  and [restore][independent].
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

- **Contracts.** [Edition installation][android-editions], [About][android-about],
  [update checks][android-check], and [verified download and install][android-download].
  See [Android packages][packages] and [release verification][proof] for release checks
  and [translation acceptance][translate-ac] for switching editions with progress intact.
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
[home-reading]: features/home/README.md#req-home-reading-choices
[home-continue]: features/home/README.md#req-home-continue-shortcut
[home-picks]: features/home/README.md#req-home-recommendations
[home-news]: features/home/README.md#req-home-news-destinations
[home-refresh]: features/home/README.md#req-home-refresh-feedback
[discover-browse]: features/discovery/README.md#req-discovery-browse
[discover-query]: features/discovery/README.md#req-discovery-catalog-queries
[discover-pages]: features/discovery/README.md#req-discovery-catalog-pages
[discover-local]: features/discovery/README.md#req-discovery-library-matches
[discover-search]: features/discovery/README.md#req-discovery-source-search
[discover-recent]: features/discovery/README.md#req-discovery-recent-searches
[discover-format]: features/discovery/README.md#req-discovery-format-filter
[discover-details]: features/discovery/README.md#req-discovery-title-details
[discover-actions]: features/discovery/README.md#req-discovery-title-actions
[discover-chapters]: features/discovery/README.md#req-discovery-chapter-selection
[discover-open]: features/discovery/README.md#open-questions
[library-shelves]: features/library/README.md#req-library-shelves
[library-pin]: features/library/README.md#req-library-save-and-pin
[library-history]: features/library/README.md#req-library-history
[library-checks]: features/library/README.md#req-library-chapter-checks
[library-counts]: features/library/README.md#req-library-new-chapter-count
[library-file]: features/library/README.md#req-library-backup-file
[library-merge]: features/library/README.md#req-library-backup-merge
[novel-presentation]: features/reader/README.md#req-reader-novel-presentation
[illustrations]: features/reader/README.md#req-reader-inline-illustrations
[comic-render]: features/reader/README.md#req-reader-comic-strip-rendering
[comic-zoom]: features/reader/README.md#req-reader-comic-zoom-and-pan
[settings-search]: features/settings/README.md#req-settings-search
[settings-look]: features/settings/README.md#req-settings-appearance
[settings-cover]: features/settings/README.md#req-settings-cover-quality
[settings-motion]: features/settings/README.md#req-settings-less-motion
[settings-cache]: features/settings/README.md#req-settings-picture-cache
[plugin-install]: features/plugins/README.md#req-plugins-install-sources
[plugin-revision]: features/plugins/README.md#req-plugins-change-revision
[plugin-health]: features/plugins/README.md#req-plugins-settings-and-health
[plugin-permissions]: features/plugins/README.md#req-plugins-host-permissions
[plugin-interface]: features/plugins/README.md#req-plugins-host-interface
[android-editions]: features/android-installation/README.md#req-android-install-editions
[android-about]: features/android-installation/README.md#req-android-about-edition
[android-check]: features/android-installation/README.md#req-android-check-for-updates
[android-download]: features/android-installation/README.md#req-android-download-and-install-update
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
[genre-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/browse/BrowseGenreTest.kt
[source-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/browse/SourceViewModelTest.kt
[search-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/browse/search/SearchViewModelTest.kt
[novel-state-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/novel/NovelStateTest.kt
[novel-model-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/novel/NovelViewModelTest.kt
[library]: ../../android/app/src/main/kotlin/io/github/shuretokki/momiji/library/LibraryScreen.kt
[shelf-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/library/NovelShelfTest.kt
[record-test]: ../../android/app/src/test/kotlin/io/github/shuretokki/momiji/library/RecordEditsTest.kt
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
[consent-test]: ../../android/app/src/androidTest/kotlin/io/github/shuretokki/momiji/reader/TranslationConsentTest.kt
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

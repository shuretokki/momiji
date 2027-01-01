# Momiji roadmap

Follow work on reading, navigation and translation for Android.
Priorities can change. Later ideas still need design decisions.

| Priority | Reading and navigation | Translation and links |
| --- | --- | --- |
| **Now** | Smooth cover returns | Announce failed retries |
| **Next** | Check saved places and preloading | Show pack size first |
| **Later** | Select and copy novel text | Choose a browser |

## Now

- **Returning from a title.** A cover should move back to its original
  spot even if you press Back as soon as it opens.
- **Translation errors.** TalkBack should announce a failed translation
  and each failed retry without moving focus.

Our [project board](https://github.com/users/shuretokki/projects/6)
shows open and merged changes. Check [releases][releases] to see which
changes you can install.

## Next

- **Reading position.** After a restart, try Continue from Home,
  navigation and title details. Each path should restore your
  [saved paragraph or comic picture][resume].
- **Chapter loading.** Where a source allows it, Momiji should start
  [preparing another chapter][preload] once you reach 80% of your
  current chapter. Headings and chapter endings do not count.
- **Mobile data.** In Offline, you should see a [language pack size
  estimate][packs] before Momiji asks to use mobile data. Each retry
  should start with mobile data off.

## Later

We’re exploring [text selection and browser options][ideas]. What
would you do with selected text? Which links should open in a browser?
Share a use case in [GitHub Issues][issues].

[releases]: https://github.com/shuretokki/momiji/releases
[resume]: features/reader/README.md#ac-reopen-saved-chapter
[preload]: features/reader/README.md#req-chapter-navigation
[packs]: features/reader/README.md#req-translate-chapter
[ideas]: features/reader/README.md#planned-changes
[issues]: https://github.com/shuretokki/momiji/issues

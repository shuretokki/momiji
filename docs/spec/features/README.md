---
format: https://specscore.md/features-index-specification
---

# Features

Feature specifications for this project.

Start each acceptance criterion with `### AC: slug`. Use a unique ID with
lowercase letters, digits, and hyphens. End each criterion with `Tests:`,
`Manual:`, or both. List comma-separated references in backticks after `Tests:`.
Use a Kotlin test class name, an existing `*.test.ts` path from this
repository's root, or an existing `android/walks/*.yaml` path other than
`android/walks/config.yaml`.

Use `Manual:` to say what to check and which behavior still needs a manual
check. `just test` checks heading format, duplicate IDs, and test references.
It rejects blank entries and requires at least three words after `Manual:`
without a leading placeholder such as `TODO`, `TBD`, or `See above`.
Keep evidence outside code fences, which this check skips.

## Index

| Feature | Status | Description |
|---------|--------|-------------|
| [Library](library/README.md) | Draft | Save titles, pin favorites, review reading history, and transfer a library. |
| [Home](home/README.md) | Draft | Resume reading, find recommendations, and open news about titles and sources. |
| [Discovery](discovery/README.md) | Draft | Browse sources and known genres, or search your library and sources. Open a title's details to learn about it and choose what to read. |
| [Reader](reader/README.md) | Draft | Read novels and comics on Android, resume from a saved place, and complete site verification when a source requests it. |
| [Settings](settings/README.md) | Draft | Find Android settings and change how Momiji looks, moves, and opens. |
| [Plugins](plugins/README.md) | Draft | Install and manage source plugins, and control which sites they can contact. |
| [Android installation](android-installation/README.md) | Draft | Install a signed Android edition, switch editions in place, and check for updates. |

## Open Questions

None at this time.

---

This document follows the <https://specscore.md/features-index-specification>

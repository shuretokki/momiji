# sonnet

Novel reader for Android, web and desktop that loads sources through plugins.

Read the [contributor guide](.github/CONTRIBUTING.md) before making any change. Run `just check` after following its setup steps.
Tasks live in `.beads` and change specs in `docs/spec/`. Write a change spec before work that alters tools, recipes or checks. Use `docs/` as the SpecScore project root.
Use the `pm` Just module for issue and change commands.

## Before building interface

1. Look for a fitting part in `android/app/src/main/kotlin/io/github/shuretokki/sonnet/design/` and read its note in `android/app/src/gallery/`. Reuse it. [Our parts page](docs/android/parts.md) lists which states each part has.
2. Take sizes, fades, colors, text styles and motion from that same folder. Name a size as a constant only when it fits one page.
3. If no part fits, add one to `design/` with a sample and a note in our gallery, and a line in `docs/android/parts.md`. Leave no copy inside a page.
4. Follow [design rules](docs/android/design.md) for wording, vibration and accessibility.
5. Open "Sonnet gallery" from a debug or preview build and compare your page with its parts, in dark and light.

## After cloning

1. Run `just pm bootstrap` to rebuild your issue database.
2. Run `just pm skills --harness claude` to sync SpecScore skills into this checkout.

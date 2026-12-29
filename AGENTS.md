# momiji

Novel and comic reader for Android.

Read the [contributor guide](.github/CONTRIBUTING.md) before making any change. Run `just check` after following its setup steps.
Tasks live in `.beads` and change specs in `docs/spec/`. Write a change spec before work that alters tools, recipes or checks. Use `docs/` as the SpecScore project root.
Use `just pm` for issue and change commands.

## Feature specifications

Before changing a feature, find its scope in our [feature index](docs/spec/features/README.md) and read its specification.
Update requirements and acceptance criteria in that same change when behavior changes.
Internal refactors that preserve documented behavior need no specification edit.
For future desktop reading, reuse shared Reader requirements and describe desktop interactions separately.
Give future public site behavior its own feature specification.
See our [specification guide](docs/spec/README.md) for pre-commit validation.

## Before building interface

1. Look for a fitting part in `android/app/src/main/kotlin/io/github/shuretokki/momiji/design/` and read its note in `android/app/src/gallery/`. Reuse it. [Our parts page](docs/android/parts.md) lists which states each part has.
2. Take sizes, fades, colors, text styles and motion from that same folder. Name a size as a constant only when it fits one page.
3. If no part fits, add one to `design/` with a sample and a note in our gallery, and a line in `docs/android/parts.md`. Leave no copy inside a page.
4. Follow [design rules](docs/android/design.md) for wording, vibration and accessibility.
5. Open "Momiji gallery" from a debug or preview build and compare your page with its parts, in dark and light.

## After cloning

1. Run `just pm bootstrap` to rebuild your issue database.
2. Run `just pm skills --harness claude` to sync SpecScore skills into this checkout.

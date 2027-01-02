# momiji

Novel and comic reader for Android.

Read the [contributor guide](.github/CONTRIBUTING.md) before making any change. Run `just check` after following its setup steps.
Tasks live in `.beads` and change specs in `docs/spec/`. Write a change spec before work that alters tools, recipes or checks. Use `docs/` as the SpecScore project root.
Use `just pm` for issue and change commands.

## Feature checkpoint

Before editing or delegating feature work, write a short checkpoint in
your plan or task notes. Find affected features in our
[feature index](docs/spec/features/README.md) and read their specs.

1. Name affected requirement and acceptance IDs. State what will change
   and which existing behavior must stay intact.
2. If a spec is missing or stale, verify current behavior in code and
   tests. Record any gap. Confirm expected behavior if evidence conflicts.
3. For interface work, follow
   [Before building interface](#before-building-interface).
   Name each shared part you will reuse and link its gallery example.
   If no part fits, explain why and name your planned part and sample.
   Record any missing gallery example.
4. Share this checkpoint with each worker before work starts. At handoff,
   link each affected requirement to a check result, or explain what you
   could not verify. Use **Requirements and evidence** in pull requests.

Update requirements and acceptance criteria when behavior changes or
when this work confirms a gap in an affected spec. Track unrelated gaps
separately. Internal refactors that preserve documented behavior need no
specification edit.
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

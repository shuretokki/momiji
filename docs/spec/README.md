# Specifications

SpecScore uses `docs/` as this project's root.

## Contents

| Directory | Purpose |
|---|---|
| [`features/`](features/README.md) | One specification per feature area |
| [`ideas/`](ideas/README.md) | Proposals that may become feature specifications |

## Feature specification checks

Start at our [feature index](features/README.md) and read each specification that
covers your change. Update its requirements and acceptance criteria when a change
affects what someone sees or does, or what Momiji saves or restores. Internal
refactors that preserve documented behavior need no specification edit.

[Reader](features/reader/README.md) covers Android reading and site verification.
When desktop reading is planned, reuse shared reading requirements and specify
desktop interactions. Add a separate feature specification for public site
behavior when that work is planned.

### Change note for pre-commit validation

Run SpecScore 0.59.5 once per commit when staged files include a feature
specification, its index, or Android Reader or verification Kotlin sources.
Use a feature lint rule allowlist because 31 existing idea diagnostics are
tracked separately. A malformed feature specification blocks a matching commit.
Reviewers decide whether a behavior change also needs a specification update.

To verify this change, run SpecScore against `docs/` with its feature structure
rules. With a valid tree, try a Reader path, a verification path, and a feature
document. Each should run this hook. An ideas-only path should skip it. Remove a
required section in a disposable copy and confirm that a matching path fails.

### Change note for Android packages

Build standard and offline APKs from one commit. Sign both with one key
and keep their package name and version identical. Publish separate
checksums and mapping files. Keep translation libraries out of standard
builds. Inspect both optimized APKs before signing. Fail on a missing
translation registrar constructor or a native translator in a standard APK.

## Open Questions

None at this time.

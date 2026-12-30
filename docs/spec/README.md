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

Both editions check GitHub on foreground entry at most once per 24 hours.
An explicit check in About bypasses this limit. Only offer a matching,
newer stable APK. Dismissing a prompt must make no APK request. Verify
size, digest, package and version before asking Android to install it.
An unavailable or invalid asset must never switch editions.

### Change note for release verification

Generate a CycloneDX JSON bill of materials for each edition from its
Android runtime dependencies and bundled JavaScript dependencies. Reject
empty inventories and check for ML Kit translation only in offline builds.
Produce GitHub build provenance for signed APKs. Bind each inventory to
its matching APK with a separate attestation. Publish proof bundles and
inventories alongside APKs. Stop publication if verification fails.

### Change note for reading restoration checks

Prove that reopening restores a novel paragraph and a comic picture. A
Continue button alone proves neither. A device walk reads past an early position,
restarts Momiji and checks that position before any scroll. Tag each
comic picture with its list row, which tells one picture from another.

To verify this change, save every position as zero in a disposable
worktree and confirm that both walk and `ReadingRestoreTest` fail.

### Change note for checks on a test branch

Run `checks` on each push to `test/reading-restore`, because that branch
has no pull request to start it. Keep pull request and manual runs as
they are. Drop this trigger once that branch merges.

To verify this change, push to that branch and confirm that each job in
`checks` starts.

### Change note for TypeScript coverage

Run `just coverage` in `checks` and in `just check`, because a limit in
`bunfig.toml` does nothing until a check calls it. Keep its 90% line and
function limit and its file list. Bun applies this limit to each file
that a test under `test/unit` loads. Also run `checks` on each push to
`test/plugin-gate` until that branch merges.

To verify this change, delete `test/unit/host/modules.test.ts` in a
disposable worktree and confirm that `just coverage` fails.

### Change note for plugin fixture checks

Check each folder under `plugins/` against its own `fixture.json`, with
saved pages in place of live sites. A fixture covers popular titles,
search, details, one title with its chapters and one chapter. Report each
plugin and call by name, and fail on a missing fixture, a missing call or
an empty `plugins/` folder. Make `run_realPlugins` fail when any chosen
plugin fails.

To verify this change, copy a plugin in a disposable worktree, reverse
its picture order and confirm that only its chapter check fails.

### Change note for quick push checks

On a push, run `just quick` in place of a full Android check, APK builds
and inventories. It keeps unit tests, ktlint, detekt and ast-grep, which
shortens a wait for results. Pull request and manual runs stay full.

To verify this change, push to a listed branch and confirm that its
`android` job runs `just quick` and skips both full steps.

### Change note for a test integrity gate

A green job proves little when its tests never ran. After each test suite,
check its JUnit reports in `reports/bun` or in Gradle's test results.
Fail on a report that is missing, empty, cut short or older than its run,
on any failure or skip, and on a test file with no test that ran. Upload
each verdict and its reports, also after a failure.

End `checks` with a `gate` job that always runs. It fails unless every
other job succeeds and each suite has a passing verdict from that same run.
A pull request that changes prose alone needs no Android verdict. Make
`gate` a required check in repository settings. Screenshot and device tests
have no verdict yet. Also run `checks` on each push to
`test/integrity-gate` until that branch merges.

To verify this change, run `bun test ./tools/gate.test.ts`. Then leave
`./tools` out of `just test` in a disposable worktree and confirm that
`bun tools/gate.ts check bun` fails and names each file left out.

## Open Questions

None at this time.

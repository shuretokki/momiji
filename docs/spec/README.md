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

Use our [feature inventory](inventory.md) to find implementation and checks.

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

### Change note for required checks

In `checks.yml`, one summary job named `complete` fails if any other job fails,
is cancelled, or is skipped. Add each new job ID to its `needs` list.
Run `mise exec -- just test` to verify that `complete` depends on every other
job and runs with `always()`.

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

Check that a fresh store opens a saved later chapter at its recorded item
and offset after reader cancellation. Pause a save at a controlled barrier
before cancelling its reader scope. Removing write protection must fail
this check at its expected chapter or position assertion.

On emulators, `just walk` acknowledges Android's one-time **Viewing full
screen** tutorial. On a real phone, dismiss this tutorial by hand before
starting this walk. Then run
`just walk android/walks/restore.yaml <serial>`. This command clears Speed
app data at setup. Check paragraph 60 and comic row 5 after relaunch and
before any scroll. Forcing either position to zero must fail its
restoration assertion.

Hosted walks keep screenshots, step logs and device logs for 7 days.
Open your `walks` run in GitHub Actions and download `walk-evidence` under
**Artifacts** on its summary page.

### Change note for pull request descriptions

Our pull request template uses field names that checkpoint checks read.
Keep instructions and examples in HTML comments. Checks count only filled
lines outside comments.

Pull requests that touch paths in [`.config/behavior.json`](../../.config/behavior.json)
need a visible `## Requirements and evidence` section with feature IDs and at
least one check result or reason per requirement. Our `description` check ignores
fenced examples and reports missing or invalid fields together. Small fixes
outside these paths can omit an evidence section. A maintainer can apply
`description::waived` to waive this check.

## Open Questions

None at this time.

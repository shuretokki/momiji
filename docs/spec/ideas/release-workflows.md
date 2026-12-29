---
format: https://specscore.md/idea-specification
status: Draft
---

# Idea: Release workflows

**Status:** Draft
**Date:** 2026-12-28
**Owner:** shuretokki
**Promotes To:** —
**Supersedes:** —
**Related Ideas:** extends:smaller-release-build, depends_on:app-walks

## Problem Statement

How might we publish a signed app from one approved pull request, and let anyone run our checks with matching tools?

## Context

Nothing publishes our app today. Our app says version 1.0, although no release exists. GitHub's Linux job skips Detekt and builds without our plugin host. Our Nix setup has no lock file, which lets tools change between two runs.

## Recommended Direction

Turn on three options of our project template: Knope releases, Renovate updates and a Nix-built image. Each brings a workflow or file that other projects already use.

- Knope keeps one release pull request open. Merging it tags a version and publishes a GitHub release.
- Before that, a separate job builds our app, signs it, checks its signature and passes on three files: an APK, its checksum and a mapping file for crash reports. Only this job reads our signing key.
- `version.txt` holds our version. Gradle derives a version code from it: 0.1.0 becomes 101.
- App walks run on an emulator for each release pull request, or by hand.
- Run dependency-cruiser with Node on Windows and Linux. Fail if a dependency check scans zero modules.
- Git must preserve execute permission on `android/gradlew`. A clean Linux checkout must run `./gradlew --version` from `android/` without a permission change.
- GitHub's Linux job also runs Detekt and a library check, and bundles our plugin host. Pictures stay on Windows, where we record them.
- Our image runs text, workflow and TypeScript checks. Android builds need an Android SDK and stay outside it.

Actions stay off until this repository is public, because private runs need a paid plan or free minutes.

## Alternatives Considered

| Option | Version | Date | Result |
|---|---|---|---|
| Knope | 0.23.2 | 2026-10-22 | Chosen. Our template ships it, and it can attach files |
| Gradle signing from environment values | AGP 9.5.3 | 2026-12 | Works, but puts a signing key inside our build |
| A published image with an Android SDK | — | — | Adds several GB for each contributor |

## MVP Scope

Template options, signing job, walks job, version file and a contributor note.

## Not Doing (and Why)

- Store uploads — 0.1.0 ships on GitHub first
- Pre-releases — we decide on them before 0.1.0

## Key Assumptions to Validate

| Tier | Assumption | How to validate |
|------|------------|-----------------|
| Must-be-true | A signed file installs over an earlier one | Install two signed builds on an emulator |
| Must-be-true | Workflows pass on GitHub | Run each by hand once this repository is public |
| Should-be-true | Our image builds from its lock file | Run `just image` in WSL |

## SpecScore Integration

- **New Features this would create:** TBD at design time

## Open Questions

- Which label, if any, do builds before 0.1.0 use?

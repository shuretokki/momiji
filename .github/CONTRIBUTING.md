# Contributing to Momiji

Momiji is a reader for novels and comics. Its Android app is written in Kotlin with Jetpack Compose. A small TypeScript host runs plugins inside that app.

By taking part, you agree to follow our [code of conduct](./CODE_OF_CONDUCT.md). Report a security problem through our [security policy](./SECURITY.md) and keep it out of public issues.

## Set up

1. [Fork](https://docs.github.com/en/get-started/quickstart/fork-a-repo) this repository and clone your fork.
2. Install [mise](https://mise.jdx.dev/) and Android SDK Platform 37.2. Set `ANDROID_HOME` to your SDK folder.
3. Run these commands from your project root:

   ```sh
   mise install
   mise exec -- bun install
   mise exec -- just hooks
   ```

4. Start an emulator or connect a phone with USB debugging. Then run `mise exec -- just try` to build Momiji, install it and open it.

`mise install` brings JDK 21, Bun, Just and every other pinned tool.

Put `mise exec --` before each `just` command below, unless your shell already activates mise.

## Where to make a change

| Change | Edit |
| --- | --- |
| A page or its behavior | `android/app/src/main/kotlin/io/github/shuretokki/momiji/`, in that page's folder |
| A shared design part | [Design rules](../docs/android/design.md) first, then `design/` in that same folder and its sample in `android/app/src/gallery/` |
| Text on screen | `android/app/src/main/res/values/strings.xml` |
| How plugins run | `host/` |
| A plugin | `plugins/` |
| Colors and sizes | `shared/tokens/`, then run `just sync` |
| Kotlin tests | `android/app/src/test/` |
| TypeScript tests | `test/unit/` |
| Walks through our app | `android/walks/` |
| A recipe | `justfile` |
| A tool | `.config/mise.toml` and `nix/packages.nix` |
| A check | `justfile` and `.github/workflows/checks.yml` |

Leave generated files alone. `just sync` writes `web/generated/` and `android/app/src/generated/`.

## Work on Android

1. Run `just quick` after each edit. It checks style and code rules, and runs unit tests.
2. Run `just try`, then tap through your change.
3. Run `just walk` to let Maestro open main pages and read a chapter. It needs an emulator and clears data of our test builds there.
4. Run `just lint-app` if you want Android Lint and TypeScript lint during development.

| Command | Use |
| --- | --- |
| `just emulator` | Start an Android emulator |
| `just format-kt` | Fix Kotlin formatting |
| `just screenshots` | Record gallery pictures again after a wanted change. Look at each one before you commit it |
| `just speed` | Measure scrolling and start on a phone |
| `just android` | Run every Android check |

Read these pages before you change what people see:

- [Design rules](../docs/android/design.md) for wording, vibration and accessibility
- [Design parts](../docs/android/parts.md) and which states each one has
- [Motion](../docs/android/motion.md) for what moves and how Less motion works
- [Settings](../docs/android/settings.md) for each option and its default

Put a file's main operation near its top. Private helpers follow their first caller.

## Work on plugins

Plugins are JavaScript files. Our host in `host/` gives them page requests, an HTML parser and storage, and checks what they return. `plugins/pepper-carrot/` is a full example.

| Command | Use |
| --- | --- |
| `just test` | Run TypeScript unit tests |
| `just lint-ts` | Check TypeScript style and rules |
| `just typecheck` | Check types |
| `just format` | Fix TypeScript formatting |
| `just plugin-host` | Bundle our host for Android |

Each plugin folder holds `index.ts` and `fixture.json`, and `just test` runs one against another without any network. Copy `plugins/pepper-carrot/fixture.json` to start yours. Each case names a `call`, lists pages that your plugin requests in order, with their URL and HTML lines, and states an exact `value` that it returns. Include cases for `popularNovels`, `searchNovels`, `details`, `parseNovel` and `parseChapter`. Write expected values from your saved pages by hand.

A plugin may read only what a site shows its visitors. We accept no plugin that gets around a login, a paywall or a bot check, and none for a site that shares works without permission.

## Open a pull request

1. Create a branch named after your change, such as `fix/broken-link`.
2. Make one logical change per commit, with a [Conventional Commits](https://www.conventionalcommits.org/) message: `type(scope): summary`, imperative, lower case, 72 characters or fewer. Mark a breaking change with `!`.
3. Push your branch. Our push hook runs shared lint, TypeScript lint and unit tests, and Kotlin quick checks.
4. Open a pull request, fill in its template and link an issue that it closes.

GitHub runs full checks on Linux for each pull request. For changes limited to known documentation paths, such as `docs/spec/`, Android reports success after skipping setup and builds. A manual Actions run includes Android even for documentation changes.

Push follow-up commits to your branch. We merge each pull request as one commit once its checks pass.

## Report a problem or an idea

Search open issues first. Then open a new one with a form that fits: bug report, feature request or documentation request. Steps to reproduce help us most.

## More on tools

### All checks

- Run `just check` for standard checks or `just check full` to add dependency-cruiser, Semgrep and both unsigned Android builds. Use Linux for Nix checks. `just --list` shows each recipe.
- Run `just android-release` to build and inspect both optimized APKs. Install Android SDK Command-line Tools (latest) for `apkanalyzer`.
- Run `just sbom` from your checkout to validate both CycloneDX inventories in `android/app/build/reports/`. Each inventory combines one Gradle runtime configuration with production packages from `bun.lock`. It excludes downloaded language packs and plugins.
- Release builds sign APKs first. GitHub then attests both APKs and inventories, binds each inventory to its APK and checks those signatures before publication.
- Debug and offline builds use `android/app/src/translation/`. Standard release, preview and speed builds use `android/app/src/standard/`. Run translation tests with `just quick` and repeat Reader acceptance checks on a signed offline APK.
- Run `just lint lint-ts test quick` to repeat our quick checks from your push hook.
- `just lint` checks text, YAML and recipes. `just links` checks links offline.
- `just actions` checks GitHub workflows, and `just pin` pins their actions to commits.
- `just knip` finds unused TypeScript. `just depcruise` checks TypeScript imports between folders. `just ast-grep` runs our own code rules.
- `just reuse` checks licence data. A new file needs a licence entry in `REUSE.toml`.
- `just doctor` prints tool versions, and `just drift` compares them with our pins.

### Windows

- Recipes need PowerShell 7. `mise install` brings it.
- Nix checks run only on Linux, macOS and CI.
- Keep `.gitattributes` as it is. Git relies on it for line endings.

### Nix

Run `nix develop`, or `direnv allow` once with nix-direnv. Then run `just` without mise. Android work also needs JDK 21 and an Android SDK.

### Development image

`just image` builds a Linux image with our tools, through Docker or Podman. On Windows it runs in WSL. It covers every check except Android builds, which need an Android SDK.

### Recipes and tools

Give each recipe a `[group]` and a one-line summary in a comment above it. Pin each new tool in `.config/mise.toml` and add it to `nix/packages.nix`.

## For maintainers

- Tasks live in `.beads`. After cloning, run `just pm bootstrap`. Then `just pm ready` lists open work, `just pm close <id>` closes a task and `just pm sync` writes `.beads/issues.jsonl`.
- After GitHub issues change, run `just pm triage`.
- Write a spec in `docs/spec/` before you change tools, recipes or checks. `just pm validate` checks it.
- Knope keeps one release pull request open and picks a version from pull request titles. Merging it builds, signs and publishes our app. Change `version.txt` and `CHANGELOG.md` only through Knope.
- `just update` pulls changes from our project template. Keep this guide as it is when a template update offers its own.

## Licence

Your contribution falls under this repository's licence.

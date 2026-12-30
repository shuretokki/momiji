# Shared recipes for this project.
# Give each recipe a group, and put its summary on the last comment line.
set minimum-version := "1.56.0"
set default-list
set lazy
set export
set ignore-comments

[unix]
set shell := ["bash", "-euo", "pipefail", "-c"]

[windows]
set shell := ["pwsh.exe", "-NoLogo", "-NoProfile", "-Command"]

[group("pm")]
mod pm '.config/just/pm.just'

root := justfile_directory()
system := os() + "/" + arch()
in_ci := env("CI", "false")

alias c := check
alias l := lint

# Run standard checks in parallel, with optional full checks.
[arg("mode", pattern="standard|full")]
[group("checks")]
[parallel]
check mode="standard": lint actions links typecheck lint-ts test coverage knip ast-grep sync-check && android
    {{ if mode == "full" { "just depcruise semgrep android-release" } else { "" } }}

# Run text, YAML and recipe linters.
[group("checks")]
[parallel]
lint: typos yamllint just-lsp just-shellcheck nix-lint

[group("checks")]
typos *args:
    {{ require("typos") }} --config .config/text/typos.toml {{ args }}

# Lint every YAML file in strict mode.
[group("checks")]
yamllint *paths=".":
    {{ require("yamllint") }} --strict -c .config/text/yamllint.yaml {{ paths }}

# Analyze recipes for errors with just-lsp.
[group("checks")]
just-lsp:
    {{ require("just-lsp") }} analyze

# Check shell code in recipes with just-shellcheck.
[group("checks")]
just-shellcheck:
    {{ require("just-shellcheck") }}

# Check Nix formatting, style and unused code.
[group("checks")]
[unix]
nix-lint:
    find flake.nix nix -name "*.nix" -exec {{ require("nixfmt") }} --check {} +
    {{ require("statix") }} check .
    {{ require("deadnix") }} --fail flake.nix nix

# Explain where Nix checks run.
[group("checks")]
[windows]
nix-lint:
    @echo "Nix checks run in CI, WSL and Nix shells."

# Check workflows with actionlint, zizmor and pinact.
[group("checks")]
[parallel]
actions: actionlint zizmor pinact

[group("checks")]
actionlint:
    {{ require("actionlint") }}

# Audit workflows for insecure patterns.
[group("checks")]
zizmor:
    {{ require("zizmor") }} .github/workflows

# Verify that every action is pinned to a commit SHA.
[group("checks")]
pinact:
    {{ require("pinact") }} run --check

# Check links, offline by default.
[group("checks")]
links mode="--offline" *args:
    {{ require("lychee") }} {{ mode }} --no-progress --config .config/text/lychee.toml {{ args }} .

# Check licence headers.
[group("checks")]
[script("uv", "run", "--no-project", "--script")]
reuse:
    import shutil
    import subprocess

    reuse = shutil.which("reuse")
    command = [reuse] if reuse else ["uvx", "--from", "reuse[charset-normalizer]==6.2.0", "reuse"]
    raise SystemExit(subprocess.call([*command, "lint"]))

# Pin every action to a commit SHA. This rewrites workflow files.
[confirm("Rewrite the workflows to pin every action?")]
[group("fixes")]
pin:
    {{ require("pinact") }} run

# Pull template changes into this project. Extra flags go to copier, such as --trust.
[group("fixes")]
update *flags:
    {{ require("copier") }} update --answers-file .config/.copier.yml {{ flags }}

# Delete caches and build folders.
[confirm("Delete .direnv?")]
[group("fixes")]
[script("uv", "run", "--no-project", "--script")]
clean:
    import shutil
    from pathlib import Path

    for path in map(Path, [".direnv"]):
        if path.is_dir() and not path.is_symlink():
            shutil.rmtree(path)
        else:
            path.unlink(missing_ok=True)

# Install Git hooks that run prek.
[group("fixes")]
[script("uv", "run", "--no-project", "--script")]
hooks:
    import subprocess
    from pathlib import Path

    stages = ["pre-commit", "commit-msg", "pre-push"]
    marker = b"written by just hooks"
    hooks = {}
    for stage in stages:
        hook = Path(subprocess.check_output(
            ["git", "rev-parse", "--git-path", f"hooks/{stage}"], encoding="utf-8",
        ).rstrip("\n"))
        if hook.is_symlink() or (hook.exists() and marker not in hook.read_bytes()):
            raise SystemExit(f"{hook} exists and was not written by just hooks.")
        hooks[hook] = stage
    for hook, stage in hooks.items():
        command = "prek run --config .config/prek.yaml --stage pre-commit"
        if stage != "pre-commit":
            command = f'prek hook-impl --config .config/prek.yaml --hook-type {stage} -- "$@"'
        shim = (
            "if command -v mise >/dev/null 2>&1; then\n"
            f"    exec mise exec -- {command}\n"
            "fi\n"
            f"exec {command}\n"
        )
        hook.parent.mkdir(parents=True, exist_ok=True)
        hook.write_bytes(b"#!/bin/sh\n# " + marker + b"\n" + shim.encode())
        hook.chmod(hook.stat().st_mode | 0o111)

# Print platform, project root and tool versions.
[group("info")]
[no-cd]
doctor:
    @echo "system: {{ system }}"
    @echo "root:   {{ root }}"
    @echo "ci:     {{ in_ci }}"
    {{ require("typos") }} --version
    {{ require("yamllint") }} --version
    {{ require("just-lsp") }} --version
    {{ require("just-shellcheck") }} --version
    {{ require("shellcheck") }} --version
    {{ require("actionlint") }} --version
    {{ require("zizmor") }} --version
    {{ require("pinact") }} --version
    {{ require("lychee") }} --version

export JUST_DRIFT_PATH := env("PATH")

# Patch mismatches only warn, because nixpkgs trails each release by days.
# Compare each installed tool with its pin in .config/mise.toml.
[group("info")]
[script("uv", "run", "--no-project", "--python", ">=3.11", "--script")]
drift:
    import os
    import re
    import shutil
    import subprocess
    import tomllib
    from pathlib import Path

    config = Path(".config/mise.toml")
    tools = tomllib.loads(config.read_text(encoding="utf-8"))["tools"]
    path = os.environ["JUST_DRIFT_PATH"]
    environment = {**os.environ, "PATH": path}
    executable_names = {"beads": "bd", "PowerShell": "pwsh"}
    failed = False
    for key, tool in tools.items():
        package = re.split(r"[/:]", key)[-1]
        options = {"version": tool} if isinstance(tool, str) else tool
        pin = options["version"]
        number = re.search(r"\d+\.\d+\.\d+", pin)
        wanted = number[0] if number else pin
        name = options.get("bin", executable_names.get(package, package))
        executable = shutil.which(name, path=path)
        if executable is None:
            print(f"missing: {name} (pin {pin})")
            failed = True
            continue
        result = subprocess.run(
            [executable, "--version"], env=environment,
            stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, errors="replace",
        )
        version = re.search(r"\d+\.\d+\.\d+", result.stdout)
        if result.returncode or not version:
            print(f"unknown version: {name} (pin {pin})")
            failed = True
            continue
        installed = version[0]
        if installed.rsplit(".", 1)[0] != wanted.rsplit(".", 1)[0]:
            print(f"drift: {name} is {installed}, {config.as_posix()} pins {pin}")
            failed = True
        elif installed != wanted:
            print(f"warn: {name} is {installed}, {config.as_posix()} pins {pin}")
    raise SystemExit(failed)

# Check TypeScript types with the strict compiler settings.
[group("checks")]
typecheck:
    bunx --no-install tsc --noEmit

# Check formatting and run the type-aware TypeScript linter.
[group("checks")]
lint-ts: (format "--check")
    bunx --no-install oxlint --config .config/lint/oxlint.config.ts --type-aware --deny-warnings

# Format JavaScript, TypeScript, and their tool configuration.
[arg("mode", pattern="--write|--check")]
[group("fixes")]
format mode="--write":
    bunx --no-install oxfmt {{ mode }} host sdk test tools shared package.json tsconfig.json .config/text/commitlint.config.ts .config/lint/oxlint.config.ts .config/lint/oxlint-plugin.mjs .config/lint/.dependency-cruiser.cjs .config/lint/.dependency-cruiser-reporter.mjs .config/lint/knip.json

junit := env("TEST_REPORT", "")

# Run Bun unit tests. TEST_REPORT names a JUnit file to write.
[group("checks")]
test:
    bun test ./test/unit ./tools {{ if junit == "" { "" } else { "--reporter=junit --reporter-outfile=" + junit } }}

# Run the unit tests and enforce line and function coverage thresholds.
[group("checks")]
coverage:
    bun test --coverage

# Find unused files, exports, and dependencies.
[group("checks")]
knip:
    bunx --no-install knip -c .config/lint/knip.json --no-progress

# Check the source and test dependency graph.
[group("checks")]
depcruise:
    {{ if os_family() == "windows" { "mise exec -- node" } else { "node" } }} node_modules/dependency-cruiser/bin/dependency-cruiser.mjs --config .config/lint/.dependency-cruiser.cjs --output-type 'plugin:file:///{{ replace(root, "\\", "/") }}/.config/lint/.dependency-cruiser-reporter.mjs' host sdk test

# Scan plugin host and Kotlin code, then test the ast-grep rules.
[group("checks")]
ast-grep:
    bunx --no-install ast-grep scan --config .config/rules/ast-grep/sgconfig.yml host sdk android/app/src/main/kotlin android/app/src/translation/kotlin android/app/src/standard/kotlin
    bunx --no-install ast-grep test --config .config/rules/ast-grep/sgconfig.yml --skip-snapshot-tests

# List Kotlin functions whose code changed below an unchanged doc comment.
[group("checks")]
stale:
    bun tools/stale.ts

# Scan plugin host code and tests with the Semgrep rules.
[group("checks")]
semgrep:
    {{ require("semgrep") }} scan --config .config/rules/.semgrep.yml --metrics=off --disable-version-check --disable-nosem --strict --error host sdk test

avd := env("MOMIJI_AVD", "momiji")
sdk := env("ANDROID_HOME", "")
debug_app := "io.github.shuretokki.momiji.debug"
ANDROID_SERIAL := env("ANDROID_SERIAL", "emulator-5554")
MAESTRO_CLI_NO_ANALYTICS := "1"
gradle := if os_family() == "windows" { "./gradlew.bat" } else { "./gradlew" }

# Bundle JavaScript that runs plugins inside Android.
[group("shared")]
plugin-host:
    bun build host/host.ts --target browser --format iife --minify --ignore-dce-annotations --outfile android/app/src/generated/assets/plugin-host.js

# Check Kotlin style and run unit tests, for use after each edit.
[group("checks")]
[working-directory("android")]
quick: plugin-host ast-grep
    {{ gradle }} --quiet --continue ktlintCheck detektDebug testDebugUnitTest

# Find style and lint errors in Kotlin, Android and TypeScript code before a push.
[group("checks")]
[parallel]
lint-app: lint-ts _lint-android

[working-directory("android")]
_lint-android: plugin-host
    {{ gradle }} --continue ktlintCheck detektDebug lintDebug

# Check Kotlin formatting, Android lint, unit tests, pictures, libraries and a debug build.
[group("checks")]
[working-directory("android")]
android: plugin-host
    {{ gradle }} --quiet ktlintCheck detektDebug lintDebug testDebugUnitTest testDebugScreenshotTestDefaultTestSuite assembleDebug buildHealth

# build unsigned standard and offline APKs.
[group("checks")]
[working-directory("android")]
android-release: plugin-host
    {{ gradle }} --quiet :app:assembleRelease :app:assembleOffline
    pwsh -NoProfile -File ../tools/check-apks.ps1

# Validate Android and JavaScript inventories for both editions.
[group("checks")]
sbom:
    pwsh -NoProfile -File tools/sbom.ps1

# Start an Android emulator. MOMIJI_AVD names its device.
[group("app")]
emulator:
    {{ sdk }}/emulator/emulator -avd {{ avd }} -no-boot-anim

# Install a debug build on an emulator, or on ANDROID_SERIAL, and open it.
[group("app")]
[working-directory("android")]
try: plugin-host
    {{ gradle }} --quiet installDebug
    {{ sdk }}/platform-tools/adb shell am start -W -n {{ debug_app }}/io.github.shuretokki.momiji.MainActivity

# Walk through debug and Speed builds with Maestro. This clears their data on that device.
[group("app")]
walk flow="android/walks" device="emulator-5554": plugin-host
    bun tools/walk.ts "{{ flow }}" "{{ device }}"

# Measure journeys on one phone, or try each journey in dry mode.
[arg("mode", pattern="measure|dry")]
[group("app")]
speed mode="measure": plugin-host
    bun tools/speed.ts {{ mode }}

# Record new pictures of each gallery sample after a wanted change.
[group("fixes")]
[working-directory("android")]
screenshots:
    {{ gradle }} --quiet clearScreenshots updateDebugScreenshotTestDefaultTestSuite

# Check Kotlin formatting only.
[group("checks")]
[working-directory("android")]
lint-kt:
    {{ gradle }} --no-daemon --quiet ktlintCheck

# Format Kotlin and Gradle files.
[group("fixes")]
[working-directory("android")]
format-kt:
    {{ gradle }} --quiet ktlintFormat

# Generate Kotlin, CSS and TypeScript from shared tokens and schemas.
[group("shared")]
sync:
    bun tools/sync.ts

# Fail when a generated file no longer matches its shared source.
[group("checks")]
sync-check:
    bun tools/sync.ts --check

# Build and load the dev image on Linux or WSL.
[group("development")]
[positional-arguments]
[script("sh")]
[unix]
image *args:
    # shellcheck disable=SC2015,SC2016 # -- fail exits, and nix expands these variables
    # just-shellcheck: allow(manual-required-check, manual-os-detection) -- one script serves each platform
    set -eu

    fail() { printf '%s\n' "$*" >&2; exit 1; }

    usage='Usage: CONTAINER_ENGINE=podman|docker just image [package] [context...]'
    package=${1-image}
    case $package in
        -h|--help) printf '%s\n' "$usage"; exit 0 ;;
        ''|-*) printf '%s\n' "$usage" >&2; exit 2 ;;
    esac
    [ "$#" -eq 0 ] || shift

    if [ "$(uname -s)" != Linux ]; then
        fail 'Run this recipe on Linux or in WSL.'
    fi
    root=$(pwd -P)
    scratch=$(mktemp -d "${TMPDIR:-/tmp}/image.XXXXXXXX")
    trap 'rm -rf -- "$scratch"' EXIT
    trap 'exit 1' HUP INT TERM
    context=$scratch/context
    mkdir "$context"

    for file in flake.nix flake.lock; do
        [ -f "$root/$file" ] && [ ! -L "$root/$file" ] || fail "Expected a regular build input: $file"
        cp "$root/$file" "$context/"
    done
    for path in nix "$@"; do
        directory=${path#./}
        directory=${directory%/}
        case /$directory/ in
            *//*|*/./*|*/../*) fail "Expected a project-relative build context directory: $path" ;;
        esac
        ancestor=$directory
        while :; do
            [ ! -L "$root/$ancestor" ] || fail "Refusing a symlinked $ancestor/ build context."
            case $ancestor in */*) ancestor=${ancestor%/*} ;; *) break ;; esac
        done
        [ -d "$root/$directory" ] || fail "Missing $directory/ directory. Create it before running just image."
        irregular=$(find "$root/$directory" ! -type d ! -type f -print -quit) || fail "Cannot inspect $directory/."
        [ -z "$irregular" ] || fail "Expected regular files in $directory/."
        mkdir -p "$context/$directory"
        cp -R "$root/$directory/." "$context/$directory/"
    done

    engine=${CONTAINER_ENGINE:-}
    if [ -z "$engine" ]; then
        if command -v podman >/dev/null 2>&1; then engine=podman; else engine=docker; fi
    fi
    case $engine in podman|docker) ;; *) fail 'CONTAINER_ENGINE must be podman or docker.' ;; esac
    command -v "$engine" >/dev/null 2>&1 || fail "Install or enable $engine to build the image."

    "$engine" run --rm --pull=missing --security-opt=no-new-privileges \
        --volume "$context:/build-context:ro,Z" \
        docker.io/nixos/nix:2.28.5 sh -eu -c '
            archive=$(nix --extra-experimental-features "nix-command flakes" \
                --option sandbox false \
                build --no-link --no-update-lock-file --print-out-paths "path:/build-context#$1")
            exec cat "$archive"
        ' sh "$package" > "$scratch/image.tar.gz"
    "$engine" load -i "$scratch/image.tar.gz"

# Build and load the dev image through WSL.
[group("development")]
[positional-arguments]
[script("uv", "run", "--no-project", "--script")]
[windows]
image *args:
    import os
    import shutil
    import subprocess
    import sys

    wsl = shutil.which("wsl.exe")
    if wsl is None:
        raise SystemExit("Install or enable WSL (wsl.exe) to build the image.")

    distro = os.environ.get("IMAGE_WSL_DISTRO")
    distribution = ["--distribution", distro] if distro else []
    engine = os.environ.get("CONTAINER_ENGINE")
    engine_env = [] if engine is None else [f"CONTAINER_ENGINE={engine}"]
    dispatch = """
        root=$(wslpath -u "$1")
        shift
        cd "$root"
        if ! command -v just >/dev/null 2>&1; then
            printf '%s\\n' 'Install just in WSL to build the image.' >&2
            exit 1
        fi
        exec env "$@"
    """
    result = subprocess.run([
        wsl, *distribution, "--exec", "sh", "-eu", "-c", dispatch,
        "sh", os.getcwd(), *engine_env, "just", "image", *sys.argv[1:],
    ])
    raise SystemExit(result.returncode)

[group("info")]
fmt-check:
    just --unstable --fmt --check

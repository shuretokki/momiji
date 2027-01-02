<!-- banners need picture tags to follow dark mode -->
<!-- rumdl-disable MD033 -->

<h1>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/hero-dark.webp">
    <img alt="Momiji, a novel and comic reader for Android" src="docs/readme/hero-light.webp">
  </picture>
</h1>

Momiji keeps your novels and comics in one place. Plugins bring in what you read, and you choose which plugins to add.

Momiji is in development. Back up your library before updating.

[Features](#features) · [Reading](#reading) · [Plugins](#plugins) · [Install](#install) · [Roadmap](docs/spec/roadmap.md) · [Contribute](#contribute)

<h2 id="features">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/features-dark.webp">
    <img alt="Features" src="docs/readme/features-light.webp">
  </picture>
</h2>

- **Continue where you stopped.** Home opens with your current title and others you started.
- **Save titles** to your library and pin favorites. Momiji checks them for new chapters every hour, once a day or never.
- **Search** one source or all of them.
- **Make it yours** with light and dark modes, color schemes, sharp or soft styles, and an option for less motion.

<h2 id="reading">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/reading-dark.webp">
    <img alt="Reading" src="docs/readme/reading-light.webp">
  </picture>
</h2>

- **Novels:** pick a font, text size, spacing and background. Fonts include Literata, Libron, Atkinson Hyperlegible and OpenDyslexic.
- **Comics:** scroll through pages as one long strip, zoom in, and set page width, gaps and dimming.
- **Both** can fill your whole screen and keep it on.
- **Save a novel illustration** by holding it and choosing a destination in Android’s file picker.
- **Translate a chapter** in Offline via **Menu → Translate chapter**. Pick two languages, then tap **Translate**. Switch between **Full chapter**, **Pairs** and **Original** without starting over.

<h2 id="plugins">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/plugins-dark.webp">
    <img alt="Plugins" src="docs/readme/plugins-light.webp">
  </picture>
</h2>

A plugin is a small JavaScript file that reads one site. Add a plugin list by its address, then install what you want from it.

Momiji comes without any plugins. Its [example plugin](plugins/pepper-carrot/) reads Pepper&Carrot, an openly licensed comic.

<h2 id="install">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/install-dark.webp">
    <img alt="Install" src="docs/readme/install-light.webp">
  </picture>
</h2>

Choose a signed APK from [Releases](https://github.com/shuretokki/momiji/releases).

- `momiji-<version>.apk` keeps downloads small and omits chapter translation.
- `momiji-<version>-offline.apk` includes on-device translation. On first use,
  download missing language packs over Wi-Fi or allow mobile data once.
  Each pack uses about 30 MB. After setup, translation works offline.

Both APKs update Momiji in place. To switch, install your preferred APK
of that version or a newer one over your existing app. Keep Momiji installed
to preserve your library.

Momiji checks GitHub for a newer version when you open it, at most once
every 24 hours. You can also tap **Settings → About → Check for updates**
anytime. Momiji shows your edition's download size and asks first. After
verification, tap **Install** and confirm in Android. If Android asks
for permission, allow installs from Momiji and tap **Install** again.

<details>
<summary>Verify a download and inspect its dependencies</summary>

Each APK has a matching `.cdx.json` software bill of materials (SBOM).
It lists Android runtime dependencies and JavaScript production packages.
Downloaded plugins and language packs are separate. Each release also
includes a signed provenance bundle and a signed SBOM for each APK.

With GitHub CLI, set `apk` to your downloaded file and run both checks.
These commands fetch proof from GitHub and verify its source workflow.

```sh
repo=shuretokki/momiji
workflow="$repo/.github/workflows/release.yml"
gh attestation verify "$apk" --repo "$repo" --signer-workflow "$workflow"
gh attestation verify "$apk" --repo "$repo" --signer-workflow "$workflow" \
  --predicate-type https://cyclonedx.org/bom
```

</details>

To build Momiji yourself, follow [these setup steps](.github/CONTRIBUTING.md#set-up), connect a phone or start an emulator, then run:

```sh
mise exec -- just try
```

Momiji needs Android 8.0 or later. Android installs Momiji separately from Sonnet. Keep Sonnet installed if you still need its library or reading history.

<h2 id="contribute">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/readme/contribute-dark.webp">
    <img alt="Contribute" src="docs/readme/contribute-light.webp">
  </picture>
</h2>

Read our [contributor guide](.github/CONTRIBUTING.md) to build a plugin or change this app. Open an issue to ask a question or report a bug. Report security problems through our [security policy](.github/SECURITY.md).

## Credits

Our banner shows these works:

- *Give My Regards to Black Jack* by SHUHO SATO, used under [its free reuse terms](https://densho810.com/free/).
- Japanese prints from [Cleveland Museum of Art Open Access](https://www.clevelandart.org/open-access) (CC0). Momiji's sample titles use them as stand-in covers.

## License

Apache-2.0 © Tri Rianto Utomo. Bundled fonts and icons keep their own licenses, listed in [REUSE.toml](REUSE.toml).

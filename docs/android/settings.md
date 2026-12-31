# Android settings

Defaults apply to a fresh install. Kept names each local store. A dash
means an action has no saved preference. Plugin lists change only when
you add or remove one. Each installed plugin defines its own options.

| Setting | Page | Default | Kept | Changes |
|---|---|---|---|---|
| Font | Reader | Libron | `reader.json` | Chapter typeface |
| Text size | Reader | 19 sp | `reader.json` | Chapter text size |
| Alignment | Reader | Both sides in Book, Left in Web novel | `reader.json` | Paragraph alignment |
| Bold word starts | Reader | Off | `reader.json` | Emphasis at word starts |
| Line spacing | Reader | 1.6 em | `reader.json` | Space between lines |
| Paragraph spacing | Reader | 1.0 | `reader.json` | Space after paragraphs |
| Letter spacing | Reader | 0 | `reader.json` | Extra space between letters |
| Side margins | Reader | 24 dp | `reader.json` | Space at chapter edges |
| Background | Reader | Same as app | `reader.json` | Chapter background and text colours |
| Colour | Reader | 215° | `reader.json` | Custom background hue |
| Strength | Reader | 45% | `reader.json` | Custom background saturation |
| Brightness | Reader | 16% | `reader.json` | Custom background brightness |
| Layout | Reader | Web novel | `reader.json` | Chapter title and paragraph layout |
| Next chapter | Reader | Pull | `reader.json` | Shared chapter ending |
| Place and time left | Reader | On | `reader.json` | Reading progress footer |
| Full screen | Reader | On | `reader.json` | Shared system bar setting |
| Keep screen on | Reader | On | `reader.json` | Shared screen timeout |
| Volume keys scroll | Reader | Off | `reader.json` | Shared scrolling |
| Page width | Comics | 100% | `reader.json` | Centered, 50% to 100% |
| Space between pictures | Comics | 0 dp | `reader.json` | 0 to 32 dp |
| Color | Comics | Same as app | `reader.json` | Space behind pictures |
| Dim | Comics | 0% | `reader.json` | Whole percent, 0 to 60% |
| Full screen | Comics | On | `reader.json` | Shared with Reader |
| Keep screen on | Comics | On | `reader.json` | Shared with Reader |
| Volume keys scroll | Comics | Off | `reader.json` | Shared with Reader |
| Next chapter | Comics | Pull | `reader.json` | Shared with Reader |
| Mode | Appearance | Auto | `appearance.json` | Light or dark theme |
| Style | Appearance | Crisp | `appearance.json` | App surface style |
| Corners | Appearance | Round | `appearance.json` | App corner shapes |
| Colour | Appearance | Brown | `appearance.json` | App colour scheme |
| Highlight | Appearance | Off | `appearance.json` | Adds shine and a brighter top outline to cards and buttons in Crisp dark mode |
| Black background | Appearance | Off | `appearance.json` | Black background in Soft dark mode |
| Cover quality | Appearance | Auto | `appearance.json` | On novel and comic details, Auto sharpens covers below 80% of target width. High sharpens any undersized cover within memory limits. Original skips sharpening. |
| App icon | Appearance | Glass | Android | Home screen and app drawer icon |
| Font | Appearance | Default | `appearance.json` | Default uses Inter for app text and Libron for large title names |
| Text size | Appearance | 100% | `appearance.json` | App text scale |
| Continue in navigation | Appearance | On | `appearance.json` | Reading shortcut beside page tabs |
| Start page | Appearance | Home | `appearance.json` | First tab on app start |
| Home top | Appearance | Cover | `appearance.json` | Large cover for a started title or greeting with a reading card |
| Novel and comic labels | Appearance | Above name | `appearance.json` | Label position and style when format filters appear |
| Less motion | Appearance | Off | `appearance.json` | Amount of app motion |
| Vibration | Appearance | On | `appearance.json` | App touch feedback |
| New chapter checks | Settings | Hourly | `novels.json` | Check frequency for saved titles |
| Export library | Settings | — | — | Saves titles, reading history, app settings, plugin list addresses, and plugin IDs in one JSON file |
| Import library | Settings | — | — | Merges your library, restores plugins, and can replace app settings after confirmation |
| Clear kept pictures | Settings | — | — | Removes cached covers and chapter pictures |
| Clear history | Settings | — | — | Clears reading history after confirmation |
| Plugin lists | Plugins | Empty | `plugins.json` | Adds or removes plugin lists |
| Check all | Plugins | — | — | Checks installed plugins |

About sits in its own row below Data and shows your installed version.
Open About to see your edition, visit GitHub or report a problem.
Credits, Licenses and Privacy open in separate sheets.
In published builds, **Check for updates** checks GitHub immediately.
Momiji also checks when it opens if 24 hours have passed since its last
attempt. Automatic failures stay quiet. Manual checks report a failure
or confirm that Momiji is up to date.

Each edition offers only its own stable APK. Check its version and size
before tapping **Download**. Cancel or Back dismisses this offer without
downloading. Momiji checks file size, SHA-256, package name and version
before offering **Install**. Android handles install permission and
final confirmation. If you leave and Momiji closes, check again in About.

Updates keep saved choices, including your previous layout, font, chapter
ending, and Crisp surfaces.

Library backups use JSON and have a 16 MiB limit. Version 2 adds plugin
list addresses and installed plugin IDs. Each ID is paired with its list
address or marked as coming from a file. Momiji copies each address as
saved. Plugin code, per-plugin settings, host permissions, and sign-in
data stay on your device. Version 1 files still import titles and
history. Older Momiji versions reject version 2 files as invalid because
their strict JSON reader rejects its `plugins` field.

Version 3 also saves appearance, launcher icon, reader and comic settings,
and new chapter check frequency. Caches, sign-ins, tokens, and
per-plugin secrets stay on your device. A version 2 reader rejects
version 3 because its strict JSON reader rejects its `settings` field.
Backups without app settings still import and skip this choice.

Turn on **Replace app settings** to restore preferences. This switch
starts off each time. Import keeps each current value if its backup value
is missing, unknown, or invalid. Your choice applies separately from
your library and plugin restore.

Import shows missing list addresses, plugins to install, and plugins to
reinstall from your files. After you confirm, Momiji merges your library
first and fetches missing plugins from their lists. If a plugin needs a
list you removed on your old device, import offers to add that list too.
New installations use normal checksum and host approval rules. If a
list or plugin fails, Momiji reports which items still need attention and
keeps your imported titles and history. Import again to retry missing
items. Reinstall file plugins from your original plugin files.

Navigation uses centered page tabs. Saved Split choices start with
Continue on. Saved Pages, Bar, Label, and Dock choices start with Continue
off. Your switch choice takes priority once saved.

Library, source catalogs, and Search offer All, Novels, and Comics when
your saved or started titles include both formats. Home offers these
choices in Cover mode once you start a title. Choices start at All
on each page and reset when only one format remains. Titles with unknown
formats appear under All. Choose Above name, Beside chapter, Word on
cover, or Icon on cover to change labels alongside these filters.
Beside chapter shows an icon next to a comic chapter name. When a row
or heading has no chapter name, it shows “Comic” instead.
If a catalog keeps returning pages without matches, use Load more titles
to continue or Show all to clear your choice.

# Parts and their states

Each part in our design folder has a line here. A unit test fails when a part is missing from this page, or when this page names a part that is gone.

Pick a part here, then read its note in "Momiji gallery". Add a state when a page needs it, with a sample, and change its cell.

## Parts a person uses

- **Focus:** a keyboard has reached it.
- **Pressed:** a finger is on it.
- **Picked:** it is one choice among others, or switched on.
- **Off:** it cannot be used now. Pass a null action.
- **Busy:** its work is running.
- **Error:** its content needs a fix.

`later` means that no page needs this state yet. `no` means that this state makes no sense here, or that another sign already covers it.

| Part | Focus | Pressed | Picked | Off | Busy | Error |
|---|---|---|---|---|---|---|
| `MomijiButton` | yes | yes | no | yes | no | no |
| `BusyButton` | yes | yes | no | no | yes | no |
| `MomijiIconButton` | yes | yes | no | yes | later | no |
| `PlainIconButton` | yes | yes | no | yes | later | no |
| `IconCapsule` | yes | yes | no | yes | no | no |
| `SettingsGear` | yes | yes | no | no | no | no |
| `LinkRow` | yes | yes | no | no | no | no |
| `PageChip` | yes | yes | yes | later | no | no |
| `WordTabs` | yes | yes | yes | no | no | no |
| `Segment` | yes | no | yes | later | no | no |
| `MenuRow` | yes | yes | yes | later | no | no |
| `ActionRow` | yes | yes | no | yes | later | no |
| `PressRow` | yes | yes | no | yes | no | no |
| `LinkSetting` | yes | yes | no | yes | no | no |
| `MenuSetting` | yes | yes | no | later | no | no |
| `FontSetting` | yes | yes | yes | no | no | no |
| `SwitchSetting` | yes | yes | yes | yes | no | no |
| `StepSetting` | yes | yes | no | yes | no | no |
| `ValueSlider` | yes | yes | no | yes | no | no |
| `SearchField` | yes | no | no | later | later | no |
| `EntryField` | yes | no | no | yes | no | yes |
| `PlainField` | yes | no | no | later | no | later |
| `PersistentSheet` | yes | yes | yes | no | no | no |

`PersistentSheet` keeps groups in one scroll. Group names show which
group is active and jump to it. Drag its handle or names to resize.

Hover comes with our desktop version. Read-only fields come with a page that needs one.

## Parts that show something

- Pages: `TabPage`, `PageTop`, `PageBack`, `WelcomeTop`, `PageTitle`, `PinnedPage`, `SubPage`, `EmptyNotice`, `NoticeHost`, `SpokenStatus`, `CountBadge`.
- Home cover uses `WelcomeMark` over artwork. Gallery shows artwork,
  a title gradient fallback, and a long heading.
- `topBarShade` is clear at rest. With scroll, it fades in across a
  pinned bar and its status inset. Page color goes from 50% opacity at
  its top edge to clear at its bottom edge after 52 dp of scroll.
- `softBar` backs reader and chapter controls that need a solid fill
  over text or pictures.
- Panels: `MomijiSheet`, `MomijiDialog`, `DialogText`, `AnchoredMenu`.
  Setting menus show their name above their choices. `MenuRows` adds
  thin dividers. A check at a row's end marks a picked choice. Action rows
  have no check.
  Comics use a clear `MomijiSheet` for live picture adjustments.
- Motion: `FoldRow` folds optional rows. `FadeMark` fades small marks.
  `TurnCaret` turns to show an open row.
- Pictures fade into a page with `PictureFade`.
- Use `coverOpacity` to reveal title text as a shared cover settles.
- `loadingCoverBrush` shades a saved color while a cover loads.
- Settings: `SettingGroup`, `SettingRow`, `SettingNote`, `Track`.
- Waiting: `Spinner`, `ProgressRing`, `LoadingBar`, `TextBone`, `CoverBone`, `CapsuleBone`.
- Reader pull uses `ProgressRing` inside a `PressRow`. A full ring
  grows and shows a check plus a release instruction. Tapping opens
  a next chapter at any ring progress.
- Refresh: `StatusPill` shows pull progress, checking, new chapters,
  failed sites, or an up-to-date result.
- Small pieces: `PluginIcon`, `MomijiDivider`.
- Title formats: `ComicLabel` marks comic covers in Word on cover mode.
  Library's format filter offers Show all when no titles match.
- Surfaces: `surface` clips, fills and outlines a shape.
- Pages shows centered icon tabs. Continue in navigation adds a shortcut
  when a saved reading place is available. On Home, this shortcut hides
  when at least half of its Continue card shows. Hold Continue to switch
  titles.

## References

Use these as checklists. Our own look stays.

- [Android Compose components](https://developer.android.com/develop/ui/compose/components) for which parts exist.
- [The Component Gallery](https://component.gallery/components/) as a second look.
- [Button states](https://www.nngroup.com/articles/button-states-communicate-interaction/) by Nielsen Norman Group.
- [Text input states](https://carbondesignsystem.com/components/text-input/usage/) in IBM Carbon.

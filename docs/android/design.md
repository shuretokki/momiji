# Design rules

Our gallery shows each design part with a note on when to use it. Open "Momiji gallery" from a debug or preview build. This page holds what a sample cannot show.

## Pictures

Loading covers can use a sampled color saved on this phone.

Each gallery sample has a reference picture in dark, in Soft light and at a text size of 140%. `just android` compares them and fails on any difference.

1. Open `android/app/build/reports/tests/testDebugScreenshotTestDefaultTestSuite/index.html` to see old, new and difference side by side.
2. Fix your change if that difference was not wanted.
3. Run `just screenshots` if it was, and look at each changed picture before you commit it.

## Page starts

Start below system insets with a 52 dp strip for buttons. Leave 20 dp
above a bold title and 14 dp below it. Titles can wrap to two lines.
Home in Cover mode starts with artwork behind system icons and pinned
controls. Its cover scrolls with shelves and fades into page color behind
its heading and reading actions. Jump back in uses three equal columns.
Card mode and Home without reading history use `WelcomeTop`: our mark,
then a 22 sp greeting with 12 dp above and below on plain page color.
Main tabs scroll as one. On pages with a back button, pin its strip and
fade from a large heading to a compact title as content scrolls. Keep a
search field beside Back when it serves as a page title. Leave 28 dp
before later section headings and 10 dp between a settings label and
its card.

Use `LinkRow` to open a page and `ActionRow` for an icon and an action.
Use `PressRow` when a row needs its own content.

## Wording

- Name a button with a verb and, if needed, one noun: `Add plugin`, `Clear history`. Leave out `OK` and `Submit`.
- Use everyday words. Write `site`, `picture` and `chapter`. Leave out `source URL`, `asset` and `sync error`.
- Write labels and titles in sentence case, without a full stop. End full sentences with one.
- An error says what happened, then what to do next: `Could not open this chapter. Check your connection and try again.` Never blame a person.
- An empty page says why it is empty and offers one next step.
- A question names its action on its button: `Remove plugin?` gets `Remove` and `Cancel`.
- Keep every text in `strings.xml`, with plurals for counts.

## Vibration

- Picking one of several choices: `SegmentTick`.
- Reaching Home's refresh threshold: one `SegmentTick` per pull.
- Each step of a slider or a number: `SegmentFrequentTick`.
- A switch: `ToggleOn` or `ToggleOff`.
- A chapter changed, or a plugin finished installing: `Confirm`.
- Nothing else vibrates. Opening a page, a plain button and a message stay still.
- Use `LocalHapticFeedback` only, because it follows our Vibration setting.

## Accessibility

- Everything a person can tap reaches 48 dp. A smaller shape gets extra space with `pressArea`.
- Text reaches a contrast of 4.5 to 1. Text on a colored card uses `onHero` in full. `MomijiColorsTest` checks theme colors.
- Color never carries meaning alone. Add an icon, a word or a state that screen readers speak.
- Give rows a lowest height and let them grow. Check each page at a text size of 140% with a large system font.
- An icon that acts alone has a label. An icon beside its text has none, because a screen reader would say it twice.
- Mark page and section titles with `heading()`. Announce results that appear by themselves with `SpokenStatus`.
- Mirror arrows that point forward or back with `mirrorInRtl`. Letters and up or down arrows stay as they are.
- Movement follows our Less motion setting through shared springs and `Timing`.

## Motion

See [motion by area](motion.md) for what moves and how Less motion works.

- Use motion to confirm a tap, show where something went, or show what
  changed.
- Use less motion for frequent actions. Keep page turns, typing and
  scrolling instant.
- Springs from our shared motion scheme move things, with Apple's
  `smooth` values and no bounce.
  Use effects specs for fades and color. Keep fades under 300 ms.
  Allow slightly longer fades for pages and sheets.
- Start work immediately. Let a new tap interrupt or reverse motion.
- Facts, name, actions and details fade in on a title details page.
- A traveling cover stays sharp as its page below softens.
- Give each animation a calm version when Less motion is on.

# Motion

Each row describes a visible change or groups changes with matching motion. When a page changes, update its row in that change.

**Done** means motion exists in code. **Instant** gives a reason to skip motion. **Gap** means motion is missing. **Check** means behavior needs confirmation. With Less motion, **snaps** means a timed effect should finish at once. Direct input still follows your finger. Android may handle its own effects differently.

## Navigation

| Change | Moves by | Less motion | State |
|---|---|---|---|
| App starts after preferences load (N1) | None | Same | instant — initial setup |
| Switch between Home, Browse, Library, and Search (N2) | Incoming page rises and fades with `dockSpring` and `dockFadeSpring`. Previous page hides at once | Snaps | done |
| Tap a floating dock tab (N3) | No press motion | Same | gap |
| Selected tab changes icon (N5) | Icon swaps | Same | instant — tint already marks selection |
| Selected tab changes tint (N4) | Tint uses `tabTintSpring` | Snaps | done |
| Dock hides on subpages and comes back (N9) | Slides away with its fade by `pageMoveSpring` | Snaps | done |
| Continue appears or hides beside page tabs | Tabs and Continue stay centered as a group. Continue expands or shrinks with `tabSizeSpring` and fades with `dockFadeSpring`. On Back, keep its previous Home visibility until layout measures again | Snaps | done |
| Open or close a standard page (N10) | `pageSlide` slides an incoming page and shifts its underlay | Snaps | done |
| Open or close an eligible novel or reader page (N11) | Titles fade with cover motion. Back during opening reverses cover travel without a sideways slide. Android predictive Back previews a return to a shelf, Search or a matching source. Canceling restores title details. Reader pages keep `timedFade` | Snaps, blur off | done |
| Tap a tab that is already open (N14) | Page scrolls to its top. Search then focuses its field | Scroll snaps | done |
| Content slides below a tab's buttons (N15) | `topBarShade` fades in and out with scroll distance | Follows scroll | done |
| A matching cover travels with its text (N12–N13) | Bounds, corners, text and shelf blur follow one slow spring profile. Text clears as artwork leaves and returns as artwork settles | Off | done |

## Home

| Change | Moves by | Less motion | State |
|---|---|---|---|
| Home first receives shelves and sources (H1) | None | Same | instant — initial local data |
| Continue Reading comes and goes or switches novels (H2, part of H3), Also Reading changes or reorders (H4–H5), and first-use guidance changes or leaves (H23) | Keyed cards, rows, and notices fade and move | Snaps | done |
| Continue Reading title, cover reference, or chapter changes within one novel (H3) | Content swaps. Downloaded pictures can fade separately | Picture fade off | gap |
| Pin or news count badge comes and goes (H6, H17) | `FadeMark` fades a pin or `CountBadge` | Snaps | done |
| New Chapters, Unread, Picked for You, and popular shelves or their tiles change (H7–H13) | Keyed shelves, tiles, and coverless rows fade and move | Snaps | done |
| Recommendation placeholders come and go (H14) | Static placeholders fade with `menuFadeSpring` | Snaps | done |
| Hide a pick or undo a hide | Keyed tiles and rows fade and move. `NoticeHost` offers Undo | Snaps | done |
| Pull to refresh Home | With a cover, content stays in place. Other rows follow a resisted pull and spring back. `StatusPill` fades and slides into its fixed strip. Its ring follows pull distance | Pill snaps. Rows without a cover follow touch, then snap back | done |
| Scroll Home's cover or choose a format | `topBarShade` follows scroll. Mark and system icons use white over artwork and return to theme colors as artwork moves away. A format choice swaps in its cover and returns to top | Follows scroll | done |
| Open a title from Home's featured artwork or return with Back | Both banners share bounds and a crop anchor within their pages. One spring fades Novel's artwork, backdrop and controls together. On Back, source artwork blends into Home's cover as it shrinks. Home's mark and controls stay above its artwork. Format filters and Jump back in follow Home's animated banner height | Snaps | done |
| Home refresh checks and finishes | `StatusPill` changes width with its label. Automatic checks show after 1 s. A manual result stays for 2.5 s | Text swaps at once. Ring stays still | done |
| Missing source warning, Retry, No News, fresh chapters, and update rows come and go (H15, H19–H21) | `FoldRow` folds and fades | Snaps | done |
| Missing source names and count change (H16) | Text swaps | Same | instant — source replies come in quick succession |
| News menu opens or closes (H18) | `AnchoredMenu` fades and scales from its anchor | Snaps expected in popup | done |
| Verification group comes and goes (H22) | `FoldRow` folds and fades | Snaps | done |
| Sources change within an open verification group (H22) | Rows update directly | Same | instant — show which sources need attention as replies arrive |

## Browse

| Change | Moves by | Less motion | State |
|---|---|---|---|
| Browse first receives installed sources (B1) | None | Same | instant — initial local data |
| Empty Browse fills, installed source rows reorder, or plugin lists, guidance, and headings change (B2–B3, B31, B40–B41) | Content swaps or rows rebuild | Same | gap |
| Source health subtitle, saved list count, or installed version changes (B4, B32, B53) | Text or tint swaps | Same | instant — compact metadata update |
| Edit search within a source (B5) | Text updates directly | Same | instant — typing needs immediate feedback |
| Popular and Latest controls, first-source shortcut, or progress strip come and go (B6, B37, B39) | `FoldRow` folds and fades | Snaps | done |
| Latest becomes available or absent (B7) | `WordTabs` pulses its placeholder, then fades and resizes | Pulse stills, fade snaps | done |
| Pick Popular or Latest (B8) | Text color fades and press shrinks with `pressFeedback` | Tint snaps, shrink off | done |
| Filter button comes and goes or Update swaps with a caret (B9, B49) | Control swaps | Same | gap |
| Applied-filter count crosses zero (B10) | `CountBadge` fades with `FadeMark` | Snaps | done |
| Open, drag, or dismiss filters, plugin lists, or plugin details (B11, B29, B50) | `MomijiSheet` uses Material sheet motion | Timed motion should snap. Drag follows touch | done |
| Apply or reset filters, tap Done on plugin lists, or confirm uninstall (B12, B30, B52) | Work starts at once and `MomijiSheet` slides out | Should snap | done |
| Filter group opens, closes, or switches (B13) | `foldSpring` folds from its top edge | Snaps | done |
| Filter caret turns (B14) | `TurnCaret` rotates with `menuSpring` | Snaps | done |
| Boolean filter changes (B15) | Material switch slides and changes tint | Snaps | done |
| Edit text filters or update a filter summary (B16–B17) | Text and summary tint update directly | Same | instant — follow each edit |
| Filter chip cycles or rewraps, or Show More reveals options (B18–B20) | Icon, tint, and layout swap | Same | gap |
| Initial source grid loads (B21) | Cover and title placeholders `pulse` | Still | done |
| Fresh source results replace placeholders (B22) | Grid contents fade in with `menuFadeSpring`. Placeholders leave at once | Fade snaps | done |
| Returning to a cached query restores its results (B23) | Query starts with tiles already opaque | Same | gap |
| Another page of results arrives (B24) | New tiles append in place | Same | instant — keep scrolling position stable |
| Paging spinner, failure, empty results, or recovery controls appear (B25–B28) | Rows and notices swap. Spinner rotates while shown | Spinner should still. Swap stays instant | gap |
| Adding-list progress comes and goes (B33) | `FoldRow` folds and fades below its URL field | Snaps | done |
| Remove-list action turns on or off (B34) | Opacity changes with `dimUnless` | Snaps | done |
| Enter, paste, or clear a list URL, or swap Paste and Add (B35–B36) | Field and button update directly | Same | instant — reflect typing and saving immediately |
| Plugin success or error line changes (B38) | Text swaps | Same | gap |
| Installed and available plugin lists change (B42–B43) | Keyed rows fade and move | Snaps | done |
| Language or plugin selection menu opens or closes (B44, B57) | `AnchoredMenu` fades and scales | Snaps expected in popup | done |
| Pick a language or update language counts (B45–B46) | Label, check, and counts update directly | Same | instant — menu closes on selection and counts follow typing |
| Install action switches to a spinner or back (B47) | Spinner swaps in or out | Spinner should still | gap |
| Install succeeds (B48) | Check fades and grows | Snaps and stays visible briefly | done |
| Uninstall confirmation opens or closes (B51) | `MomijiDialog` uses an Android window | Check window transition | check |
| Plugin actions change or settings arrive or reload (B54–B55) | Rows appear or swap at once | Same | gap |
| Plugin switch changes (B56) | Material switch slides and changes tint | Snaps | done |
| Select a plugin setting or edit its text (B58–B59) | Label or field updates directly. Save waits briefly after typing | Same | instant — menu confirms selection and text follows typing |

## Search

| Change | Moves by | Less motion | State |
|---|---|---|---|
| Edit search text (S1) | Field and library matches update directly | Same | instant — typing needs immediate feedback |
| Clear search text or press Back with text in its field | Recent terms replace matches and source results at once | Same | instant — clearing cancels any search in progress |
| Remove or clear recent terms | Rows leave at once | Same | instant — reflect each change immediately |
| Submit a search or receive successful, empty, or failed source results (S2, S5, S7–S8) | Keyed result shelves and rows fade and move | Snaps | done |
| Searching indicator or Unsuccessful Sources heading comes and goes (S3, S6) | Row appears at once. Spinner rotates while shown | Spinner should still. Row stays instant | gap |
| Number of sources still searching changes (S4) | Text swaps | Same | instant — replies come in quick succession |

## Library

| Change | Moves by | Less motion | State |
|---|---|---|---|
| Library or shelf page first receives records (L1) | None | Same | instant — initial local data |
| Empty Library or full shelf gains or loses content (L2, L7) | Empty guidance swaps at once | Same | gap |
| Saved and History counts or record notes change (L3, L9) | Text and tint swap | Same | instant — compact reading metadata |
| Reading, New, and Unread shelves, tiles, and full-list rows change (L4–L6) | Keyed items fade and move | Snaps | done |
| Pin mark comes and goes (L8) | `FadeMark` fades | Snaps | done |
| Record options open, dismiss, or close after an action (L10–L11) | `MomijiSheet` slides. Edits start at once | Timed motion should snap | done |
| Edit confirms, offers Undo, or fails (L12) | `NoticeHost` slides, fades, and scales a notice | Snaps | done |

## Novel

| Change | Moves by | Less motion | State |
|---|---|---|---|
| Novel page first receives plugin data (V1) | None | Same | instant — initial local data |
| Backdrop, title, author, facts, actions, and description enter (V2–V4) | Cover progress reveals backdrop, facts, title, actions and details in order. Each reaches full opacity at rest | Off | done |
| About, chapters, author, or Read button show placeholders (V5, V26–V27) | Placeholders `pulse` while waiting | Still | done |
| Author or facts arrive late (V7–V8) | Text fades in | Snaps | done |
| Fetched title, or Quick Look description and genres arrive (V6, V10) | Text and placeholders swap or content inserts | Same | gap |
| Full novel description and genres arrive (V9) | Content fades in | Snaps | done |
| Description expands or contracts (V11) | `foldHeight` springs its height. Tags and chapters below follow in each frame | Snaps | done |
| Description toggle label changes (V12) | Label swaps | Same | instant — height already shows expansion |
| Genres switch between strip and wrapped rows (V13) | Wrapped rows fold with `foldHeight`. A strip replaces them once closed | Snaps | done |
| Description caret turns and bottom fade changes (V14) | `TurnCaret` rotates with `menuSpring`. Bottom text mask fades with its description | Snaps | done |
| Read or Save becomes usable while present (V15) | Opacity changes with `dimUnless` | Snaps | done |
| Read or Save disappears, chapter label resolves, or Save icon changes (V16–V18) | Control, label, or icon swaps | Same | gap |
| Banner image resolves, arrives late, or falls back to title coloring (V19–V20, V25) | Image or background swaps outside its initial reveal | Same | gap |
| Novel or chapter page fails to load (V21) | Problem notice swaps in | Same | gap |
| Quick Look opens or dismisses normally (V22) | `MomijiSheet` slides | Timed motion should snap | done |
| Quick Look opens another page (V23) | `MomijiSheet` requests an exit as navigation starts | Timed motion should snap if host stays mounted | check |
| Tap Quick Look heading (V24) | `pressFeedback` shrinks on press | Off | done |

## Chapters

| Change | Moves by | Less motion | State |
|---|---|---|---|
| Page selector appears or its selected chip changes (C1–C2) | Row inserts. Chip fill and text tint swap | Same | gap |
| Chapter heading, tools, or results arrive (C3–C4) | Incoming keyed items fade in | Snaps | done |
| Edit chapter query, remove rows, or reset list position during search (C5, C11–C12) | Text updates, unmatched rows leave, and list resets directly | Same | instant — keep matches visible as you type |
| Reverse chapter sort (C6) | List reverses. Position stays or resets according to pinned controls | Same | gap |
| Jump to first or last chapter (C7) | List moves directly to target | Same | instant — skip travel through a long list |
| Pinned chapter bar comes and goes (C8) | Bar and its shading fade together with `menuFadeSpring`. Back stays in place | Snaps | done |
| Tools move between pinned and inline positions (C9) | Controls and focus move at scroll boundary | Follows scroll | instant — keep controls with their scroll position |
| Search and Cancel replace title and actions, or No Chapters comes and goes (C10, C15) | Controls or text swap | Same | gap |
| Reader chooser locates an open chapter (C13) | List jumps to its reading position | Same | instant — restore reading position |
| Sort and jump menu opens or closes (C14) | `AnchoredMenu` fades and scales | Snaps expected in popup | done |
| Chapter changes between unread, read, and reading (C16) | Tint, background, or note swaps | Same | instant — show reading status clearly |
| Fast-scroll thumb or drag label comes and goes (C17, C20) | Both appear at once. Thumb stays briefly after scroll | Same | gap |
| Drag thumb moves or preview chapter name changes (C18–C19) | Position follows scroll or drag. Chapter name updates directly | Follows input | instant — keep feedback under your finger |

## Reader

When reader controls are visible, a comic page count follows its
chapter title. This count updates as soon as a different chapter shows.

| Change | Moves by | Less motion | State |
|---|---|---|---|
| Reader first receives settings and plugin data (R1) | None | Same | instant — initial reading setup |
| Tap shows or hides top and bottom controls, and scrolling down hides them. First-use hint and footer come and go (R2–R5) | Slide by their height and fade with `pageSlideSpring` and `pageFadeSpring`. Hint stays briefly | Snaps. Hint still stays briefly | done |
| Android status and navigation bars hide or return (R6) | Android controls window insets | Check device behavior | check |
| Restore saved chapter position or append a chapter during continuous reading (R7, R28) | List starts at saved offset or extends in place with a divider | Same | instant — keep reading position steady |
| Open another chapter, arrive at ready text, or see failure or retry (R8–R10) | `menuFadeSpring` crossfades chapter states. Previous content can stay during a short spinner delay | Fade snaps. Spinner still waits | done |
| Chapter title, footer, position, or time remaining updates (R11–R12) | Text updates directly | Same | instant — frequent reading progress updates |
| Previous or Next turns on or off (R13) | Opacity changes with `dimUnless` | Snaps | done |
| Back to saved place comes and goes (R14) | `FoldRow` folds and fades | Snaps | done |
| Seek with progress slider (R15) | Value and position follow input | Direct | instant — keep scrubbing under your finger |
| Turn a volume key into a scroll (R16) | Compose animates a near-screen scroll | Snaps expected | done |
| Open or dismiss chapter chooser or quick settings, or pick a chapter (R17–R18, R22) | `MomijiSheet` slides. A chapter pick starts loading at once. Quick settings can open halfway | Timed motion should snap. Drag follows touch | done |
| Chapter chooser waits for another page (R19) | Placeholders `pulse` | Still | done |
| Chapter chooser fills, fails, or retries (R20–R21) | Body swaps at once. Incoming chapter rows fade separately | Row fade snaps | gap |
| Open All Reader Settings (R23) | Clear saved sheet state, then request a `MomijiSheet` exit as navigation starts | Timed motion should snap if host stays mounted | check |
| Adjust reader size, font, background, or text color (R24–R26) | Text reflows or colors update directly | Same | instant — live reading preview |
| Adjust comic pictures | None | Same | instant — live preview |
| Ending switches between controls (R27) | Controls swap | Same | gap |
| Pull beyond a novel or comic ending (R29) | Chapter follows with growing resistance. Ring tracks pull distance | Chapter stays still. Ring tracks distance | done |
| Reach or retreat from a full pull ring (R30) | Ring grows to 108% with `menuSpring`. The arrow turns and bends into a check with `menuSpring`. Instructions swap at once. With Vibration on, first full ring gives one haptic tick per gesture | Ring stays its usual size. Icon and label swap | done |
| Release a pull (R31) | `pageMoveSpring` brings a ready next chapter up after a full pull. `menuSpring` returns chapter and ring after a short pull | Chapter switches and ring resets directly | done |
| Inline picture loads or shows an error (R32, R34) | Picture or retry view swaps | Same | gap |
| Loaded picture replaces reserved height or retry restores a placeholder (R33, R35) | Height or placeholder updates directly | Same | instant — limit text movement and confirm retry immediately |
| Press next chapter card (R36) | `pressFeedback` shrinks on press. Comic controls start hidden on arrival | Shrink off | done |
| Comic ending glow arrives | Fades in for 150 ms | Snaps | done |
| Pinch or pan a comic (R37) | Pictures follow touch. Tiles stay visible while replacements load | Direct | done |
| Double tap a comic (R38) | Pictures glide around your tap with `menuSpring`. Touch interrupts zoom | Snaps | done |
| Comic picture loads or needs retry (R39) | Picture, spinner, and retry view swap in place | Swaps stay instant. Check spinner | check |
| Open a comic (R40) | Controls show while loading or after failure. On success, controls slide out and fade | Snaps | done |

## Settings

| Change | Moves by | Less motion | State |
|---|---|---|---|
| Settings or Reader Settings first receives preferences (T1, T21) | None | Same | instant — initial local settings |
| Open Settings with a tab's gear or return with Back | `pageSlide` moves Settings and its underlay. Dock slides away or returns | Snaps | done |
| Settings search text, matches, or empty message changes (T2–T4) | Field and results update directly | Same | instant — follow each keystroke |
| Pick a Settings search match | A subpage opens with standard page motion. A match on Settings clears search and shows its rows at once | Page motion snaps | done |
| Check frequency, interface font, or reader font menu opens or closes (T5, T17, T25) | `AnchoredMenu` fades and scales | Snaps expected in popup | done |
| Pick check frequency or update stored picture size (T6–T7) | Text swaps | Same | instant — menu already confirms choice and size is compact metadata |
| Clear History confirmation opens or closes (T8) | `MomijiDialog` uses an Android window | Check window transition | check |
| Pick a library backup or confirm import | Android opens its file picker. `MomijiDialog` previews import. `NoticeHost` shows success. `MomijiSheet` shows plugins that still need attention | Check window and sheet transitions. Notices snap | check |
| Toggle Replace app settings | `SwitchSetting` uses Material switch motion | Check switch motion | check |
| Clear history or pictures confirms or offers Undo (T9) | `NoticeHost` slides, fades, and scales a notice | Snaps | done |
| Show a hidden title again or undo that change | Keyed rows fade and move. `NoticeHost` offers Undo | Snaps | done |
| Pick mode, appearance style, start page, Home top, or reader alignment, layout, or ending (T10–T11, T19–T20, T27) | Theme, layout, or selector styling swaps | Same | gap |
| Pick corner shape or interface text size or font, move a reader text slider, or update reader preview (T12, T18, T24, T26) | Corners, text, and values update directly | Same | instant — live preview follows each edit |
| Pick application color scheme (T13) | Ring and colors swap without press motion | Same | gap |
| Pick an app icon | Selection changes as its menu closes | Menu snaps | done |
| Pick a novel and comic label style | Labels update as `AnchoredMenu` closes | Menu snaps | done |
| Highlight or Black background option comes and goes (T14) | `FoldRow` folds and fades | Snaps | done |
| Toggle Highlight, Black background, Continue in navigation, Less motion, Vibration, or reader switches (T15–T16, T28) | Material switch slides and changes tint | Snaps once preference takes effect | done |
| Reader settings sheet settles (T22) | `PersistentSheet` springs to a stop | Snaps expected | done |
| Drag handle or group names (T23) | Sheet resizes | Direct | done |
| Pick a reader settings group | Scroll by `dockSpring` | Snaps | done |
| Scroll reader settings | Active name follows rows | Direct | done |
| Reader background selection ring changes (T29) | Ring swaps. `pressFeedback` shrinks a pressed swatch | Press off | gap |
| Custom background mixer comes and goes (T30) | Fades and expands or shrinks | Snaps | done |
| Adjust hue, strength, or brightness (T31) | Slider, gradient, and colors follow input | Direct | instant — reflect each adjustment immediately |

## Sign-in and checks

| Change | Moves by | Less motion | State |
|---|---|---|---|
| Account support resolves or sign-in status changes (K1–K2) | `FoldRow` folds and fades prompts, actions, and Sign Out. Sign-in label swaps | Snaps | done |
| Sign-in browser opens, closes, or switches to confirmation (K3–K4) | Android dialog window opens or swaps | Check window transition | check |
| Sign-in site loads, redirects, or displays a challenge (K5) | Website controls its own movement | Check in embedded browser | check |
| Host name changes as browser redirects (K6) | Text swaps | Same | instant — show actual host immediately |
| Browser progress strip comes and goes (K7) | Strip inserts at once and moves while loading | Indicator should still | gap |
| Verification sheet opens or dismisses (K8) | `MomijiSheet` slides | Timed motion should snap | done |
| Verification finishes or Done starts a retry (K9) | Error view and sheet leave directly | Same | instant — retry replaces its sheet host immediately |
| Host approval opens or closes (K10) | `MomijiDialog` uses an Android window | Check window transition | check |
| Check switches to Cancel or back, health details change, or recovery gains last-check details (K11, K15, K19–K20) | Label, action, icon, or color swaps | Same | gap |
| Health progress line comes and goes (K12) | `FoldRow` folds and fades | Snaps | done |
| Current plugin, diagnostic step, or last-check time changes (K13, K16) | Progress text or timestamp swaps | Same | instant — steps change often and timestamps are compact metadata |
| Offline status replaces progress or clears (K14) | Contents swap within a visible row. An empty row folds | Fold snaps | gap |
| Diagnostic steps expand or collapse (K17) | Fades and expands or shrinks | Snaps | done |
| Diagnostic caret appears or turns (K18) | `FadeMark` fades and `TurnCaret` rotates | Snaps | done |
| Source recovery gains or loses Update (K21) | `FoldRow` folds and fades | Snaps | done |

## Shared parts

| Change | Moves by | Less motion | State |
|---|---|---|---|
| Show a format filter or pick All, Novels, or Comics in Library, Browse, or Search | Chip fill and format labels update at once. Lists use their existing item motion | List motion snaps | done |
| Press or release a button, icon, cover, tile, or swatch (P1) | `pressFeedback` shrinks briefly and springs back | Off | done |
| Press a clickable row, menu option, chip, setting, or standard tab (P2) | Touch ripple | Check platform ripple | done |
| Button, icon, row, or slider turns on or off (P3) | `dimUnless` changes opacity | Snaps | done |
| Keyboard focus enters or leaves a quiet control (P4) | Outline appears at once | Same | instant — make keyboard focus immediately visible |
| Menu row becomes selected (P5) | Check and tint swap | Same | instant — menu closes on selection |
| Edit a field, change a hint or Clear button, or enter a password (P6–P9) | Text, hint, button, or masking updates directly | Same | instant — show edits and mask passwords immediately |
| Cursor blinks or selection handles appear (P10) | Text field controls this | Check field behavior | check |
| Slider thumb or fill changes, or determinate `ProgressRing` changes (P11, P21) | Thumb, fill, or ring follows supplied value | Direct | instant — track supplied progress |
| Step number changes or step control reaches a limit (P12–P13) | Number or tint swaps | Same | instant — give immediate feedback and show limits |
| Row becomes first, last, or only (P14) | Corners, rim, and divider update | Same | instant — match card shape to its rows |
| Large and compact titles trade places while scrolling (P15) | Title opacity and `topBarShade` follow scroll offset | Direct | done |
| A scrollable area coasts after release (P16) | Compose fling physics | Check fling with Less motion | done |
| Shelf realigns at its start after data changes (P17) | Scroll position resets directly when idle at start | Same | instant — keep intended start position |
| Skeletons, spinner, or loading bar show work (P18–P20) | `pulse`, `Spinner`, or `LoadingBar` moves while shown | Still expected | done |
| Downloaded cover replaces placeholder (P22) | `timedFade` fades in an eligible picture | Off | done |
| Cached cover arrives or cover is already traveling (P23) | Picture opacity updates immediately | Same | instant — avoid a second flash |
| Failed cover or fetched plugin icon replaces earlier artwork (P24–P25) | Picture swaps | Same | gap |
| Badge count crosses zero (P26) | `CountBadge` fades with `FadeMark` | Snaps | done |
| Positive badge count changes (P27) | Count text swaps | Same | instant — compact count update |
| Notice appears, expires, dismisses, or moves to a sheet host (P28, P30) | `NoticeHost` slides, fades, and scales a notice | Snaps expected. Reading time stays | done |
| New notice replaces old notice (P29) | Notice text crossfades and container resizes | Snaps | done |
| Notice follows a drag (P31) | Offset follows touch | Direct | done |
| Short swipe returns a notice to rest (P32) | Offset springs back | Snaps expected | done |
| New notice resets previous offset (P33) | Offset resets directly when released | Same | instant — start fresh without prior drag offset |

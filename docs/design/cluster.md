# Cluster design spec

This page is the design spec for Otto's Compose build. It holds every rule, token, component, and screen of the Cluster style, in dark and light. Kevin signed it off on 2026-12-12 as round 3 of the design work. See the rulings on [issue #68](https://github.com/kevinmyo-code/carwiz/issues/68). Kevin signed off Otto's brand, Operator, on 2026-12-13. It changes the call green, the name on Home, the font of Otto's lines, and the icons. See Brand in section 2.

The clickable prototype is Kevin's private artifact: [Otto round 3 Cluster](https://claude.ai/artifact/EXJPjSd5TRHMQj5aJAVYpt). Only Kevin can open it. Its source is on his laptop, not in this repository. A cloud session builds from this page alone.

Sizes are dp and type is sp. Compose names follow `OttoColors`, `OttoType`, and `OttoShapes` in `androidApp/src/main/kotlin/app/otto/theme/`. The Status column says how a token compared with `OttoStyle.kt` before the Cluster build, when that one file held every token. Each table header names the class that holds its names.

| Status | Meaning |
| --- | --- |
| Kept | The name existed in `OttoStyle.kt`. Its value may have changed. |
| Changed | The name existed and its role or value changed. |
| New | The name did not exist. |
| Removed | The name is gone. |

All sample data in the prototype is made up. This page uses none. Strings in quotes are the proposed copy.

## 1. Rules

### One loud thing per screen

Each screen has one element that is larger than everything else. The rest of the screen stays quiet.

- The loud element is set in `state` (44 sp). On Home it is the 160 dp call key.
- A list screen has no `state` line. Its screen title in `title` (28 sp) is the loudest type.
- Never put two `state` lines on one screen.
- The prototype does not name the loud element of each screen. Section 4 gives the one read from the largest type on the screen.

### Colour budget

Colour is for status only. Everything else is ink on graphite or ink on grey-white.

| Colour | Allowed for | Never for |
| --- | --- | --- |
| Amber (`fault`, `warning`) | A fault, or a service that needs attention | Anything else |
| Green (`call`) | Starting a call, or returning to one | Success, selected, or confirm states |
| Red (`hangUp`) | Hanging up | Delete, error, or cancel |
| Ink and greys | Everything else | None |

The first Cluster ruling on [issue #68](https://github.com/kevinmyo-code/carwiz/issues/68) showed amber only for a fault. The round 3 sign-off on the same issue came later. It covers the maintenance screens, so it covers amber for a service that needs attention: the Due and Overdue tags, their due lines, the overdue ticks, and the maintenance summary.

Amber shows on these items only.

- Engine light on.
- A count of active codes above zero.
- The Stored and Permanent tags.
- The Due and Overdue tags, with their due lines.
- The ticks of an overdue item.
- The maintenance summary when something is due or overdue.

Amber never shows on these.

- A Pending code. It uses the neutral tag.
- The Soon tag.
- The odometer prompt.
- The Missing details marker.
- A found detail. It takes an ink check, never a green one.
- The call states.
- The Selected tag.

Amber has two values in light mode.

- Text, icons, and outlines take the dark amber `fault`.
- The bright amber `warning` is a fill only. It sits under `onWarning` text, or in overdue ticks. It always carries a `warningEdge` keyline and never stands as the only cue.
- Dark mode uses one amber for text and fills. `fault`, `warning`, and `warningEdge` hold the same value.

Green and red keep one value in both themes.

Green and amber keep to their own shapes. Kevin ruled on 2026-12-13 that green is only ever a round key or the call bar, never an amber shape. The round 2 brand page that the ruling answers counts the wide call button as a call bar, a full-width bar that says Call Otto. So green fills the call keys, the wide call button, and the call bar, and nothing else. Amber is never round. It is text, a 2 dp tag, a tick, or the engine icon.

A status reads by its word first. Fill against outline is the second cue. Colour is the third.

### Shape and depth

- Surfaces are square, 0 dp. That covers screens, sections, sheets, the call bar, ticks, and the shared page.
- Controls are 2 dp. That covers buttons, fields, tags, tick boxes, switches, thumbnails, the menu, and the toast.
- Only call keys are round. That covers the call keys, the hang-up key, the send key, and the Home call key.
- No shadows and no elevation. A boundary is a stroke.
- No pills.

### Motion on a call

- Only opacity changes on a call. Nothing scales, blurs, glows, or changes colour.
- Section 2 lists each call state, its timing, and its reduced-motion static.
- With the system setting "remove animations" on, draw the static column and run no animation.
- A filler is audio only, so nothing is drawn for it. A filler is the spoken phrase Otto says while the model thinks.
- The sheet rises 200 ms and the caret breathes. Both stop under reduced motion.

### Text and numerals

- Numerals are tabular and lining everywhere.
- `state`, `code`, and `label` set their text in capitals. The string is upper-cased by the screen, because Compose has no text-transform. Mileage in a code-style line is the exception and keeps its case.
- Never use a colour name as the only cue for a status. Always write the word.

## 2. Tokens

### Colour

`OttoStyle.kt` had one palette before the Cluster build. Every dark value differs from it. Every light value differs too, except `card` and `onInk`, which were `#FFFFFF` and stay `#FFFFFF`. `info` and `onInfo` are gone. A pending code uses the neutral tag. In Compose, prefix each hex with `0xFF`.

| `OttoColors` name | Status | Role | Dark | Light |
| --- | --- | --- | --- | --- |
| `page` | Kept | Page face | `#0E1012` | `#F1F2F2` |
| `card` | Kept | Raised surface, such as a sheet or the menu | `#16191C` | `#FFFFFF` |
| `callPage` | New | Call screen | `#000000` | `#FFFFFF` |
| `ink` | Kept | Text, icons, lit ticks, solid buttons, selected keys, focus ring | `#F1F3F4` | `#101214` |
| `onInk` | Kept | Text and icons on an `ink` fill | `#0E1012` | `#FFFFFF` |
| `muted` | Kept | Secondary text and labels | `#A7AFB7` | `#444B52` |
| `line` | Kept | Control boundary. Field, tick box, switch, outlined button, tag | `#737C85` | `#6A7178` |
| `bezel` | New | Call key ring, sheet top rule | `#737C85` | `#101214` |
| `ruleStrong` | New | Section rule | `#3D454D` | `#101214` |
| `quiet` | Kept | Row divider. Decorative | `#2A3036` | `#D0D4D7` |
| `tickOff` | New | Unlit tick fill in a tick bar. The call meter does not use it | `#2A3036` | none (transparent) |
| `tickOffEdge` | New | Unlit tick outline in a tick bar, 1 dp, drawn inside the tick. The call meter does not use it | `#2A3036` | `#7A8188` |
| `fault` | New | Amber text, icons, and outlines for a fault | `#F5A524` | `#8A4B00` |
| `warning` | Changed | Amber fill, large areas only. Overdue tag, overdue ticks | `#F5A524` | `#F5A524` |
| `onWarning` | Changed | Text on the amber fill | `#14110A` | `#14110A` |
| `warningEdge` | New | Keyline round the amber fill | `#F5A524` | `#8A4B00` |
| `key` | New | Call key disc fill. This is the `key` colour. The `key` shape is a different token. | `#1B1F23` | `#FFFFFF` |
| `call` | New | Call key, wide call button, call bar | `#1E8469` | `#1E8469` |
| `onCall` | New | Icon and text on call green | `#FFFFFF` | `#FFFFFF` |
| `hangUp` | New | Hang-up key | `#C92A2A` | `#C92A2A` |
| `onHangUp` | New | Icon on hang-up red | `#FFFFFF` | `#FFFFFF` |
| `scrim` | New | Behind a sheet | `#000000` at 64% | `#101214` at 48% |
| `paper` | New | Shared logbook page. Same in both themes | `#FFFFFF` | `#FFFFFF` |
| `onPaper` | New | Text on the shared page | `#101214` | `#101214` |
| `paperMuted` | New | Secondary text on the shared page | `#444B52` | `#444B52` |
| `paperRule` | New | Rules on the shared page | `#D0D4D7` | `#D0D4D7` |
| `info` | Removed | | | |
| `onInfo` | Removed | | | |

Kevin moved `call` from Cluster's `#1A7F45` to the jade `#1E8469` on 2026-12-13. For a driver with no green cones, the jade sits further from the fault amber. The closest green and amber pair moves from 6.4 to 11.0, as OKLab distance times 100 in a Machado 2009 simulation. White on the jade is 4.60 to 1.

The table below says how light differs from dark.

| Part | Dark, a backlit cluster | Light, a printed gauge face |
| --- | --- | --- |
| Page | Graphite | Matte grey-white |
| Call screen | Black | White |
| Rules | Dim, so nothing glares at night. `ruleStrong` and `quiet` are both dark greys. | Section rules, `ruleStrong`, print in ink. Row rules, `quiet`, stay pale. |
| Ticks | Lit ticks glow white. Unlit ticks in a bar are a dim fill. | Lit ticks are solid ink. Unlit ticks in a bar are a hollow outline. |
| Call keys | Graphite disc with a grey ring. Selected turns white. | White disc with an ink ring. Selected turns ink. |
| Solid button | White with dark text | Ink with white text |
| Amber | One amber for text and fills | Dark amber for text, bright amber for fills with a keyline |
| Sheet | Lighter graphite with a grey top rule | White with an ink top rule |

### Type

Barlow Condensed in 500, 600, and 700. Barlow Semi Condensed in 400, 500, and 600. Newsreader in 400 for Otto's lines. Turn on tabular numerals for every style, with `fontFeatureSettings = "tnum"`. Barlow's numerals are lining by default, and Barlow 1.422 has no `lnum` feature.

The app bundles the fonts as font resources.

- Source: the Barlow project, github.com/jpt/barlow, release 1.422 of 2019-07-16, the static files in `fonts/ttf/`.
- Files: six, in `androidApp/src/main/res/font/`. They are `BarlowCondensed-Medium` (500), `-SemiBold` (600), and `-Bold` (700), and `BarlowSemiCondensed-Regular` (400), `-Medium` (500), and `-SemiBold` (600). Android resource names are lower case with underscores, such as `barlow_condensed_medium.ttf`.
- Licence: SIL Open Font License 1.1, Copyright 2017 The Barlow Project Authors. The OFL text ships in `androidApp/src/main/assets/fonts/LICENSE-barlow-ofl.txt`, so it is inside the APK. [The third-party notices](../../THIRD_PARTY_NOTICES.md) list the fonts.
- The prototype falls back to Arial Narrow, then the system sans-serif. The app ships the files, so it needs no fallback.
- Newsreader comes from github.com/productiontype/Newsreader, the static 16 pt optical size `Newsreader16pt-Regular.ttf`, as `newsreader_16pt_regular.ttf`. Its numerals are lining and tabular by default. Its OFL text ships in `androidApp/src/main/assets/fonts/LICENSE-newsreader-ofl.txt`.

Tracking is in em and line height is in sp. `OttoType` stores tracking in sp, as the em value times the size, because Material text fields animate between styles and cannot mix em and sp.

| `OttoType` name | Status | Font | Size | Weight | Tracking | Line | Case | Used for |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `state` | New | Barlow Condensed | 44 | 700 | 0.01 | 46 | Caps | The one loud line. Car health, call state, maintenance summary, screen headline |
| `figure` | Changed | Barlow Condensed | 40 | 600 | 0 | 40 | As typed | Gauge numerals, odometer entry |
| `title` | Changed | Barlow Condensed | 28 | 700 | 0 | 32 | Sentence | Screen titles, sheet titles |
| `speech` | New | Newsreader | 21 | 400 | 0 | 30 | Sentence | Otto's lines in a call and in a transcript |
| `code` | Changed | Barlow Condensed | 20 | 700 | 0.03 | 24 | Caps | Trouble codes, the health word in a row, mileage |
| `heading` | Changed | Barlow Semi Condensed | 18 | 600 | 0 | 24 | Sentence | Row titles |
| `button` | New | Barlow Semi Condensed | 18 | 600 | 0.01 | 24 | Sentence | Button text |
| `lead` | New | Barlow Semi Condensed | 18 | 400 | 0 | 26 | Sentence | The user's lines, sheet intros, field text |
| `body` | Changed | Barlow Semi Condensed | 16 | 400 | 0 | 24 | Sentence | Body text |
| `strong` | Changed | Barlow Semi Condensed | 16 | 600 | 0 | 24 | Sentence | Emphasis, call bar, segmented buttons |
| `small` | Changed | Barlow Semi Condensed | 14 | 500 | 0 | 20 | Sentence | Secondary lines, call key labels |
| `label` | Changed | Barlow Condensed | 14 | 600 | 0.08 | 16 | Caps | Labels, tags, section heads |

Today's `code` uses `FontFamily.Monospace`. The new `code` uses Barlow Condensed.

The drawn wordmark replaced `display` on 2026-12-13, so `OttoType` has no `display`. `speech` is 21 sp, the size of the Newsreader sample on the round 2 page that Kevin ruled on.

Two components need a line height that no token has. They are overrides, not tokens. Copy the token and set the line.

| Where | Token | Override |
| --- | --- | --- |
| Field text | `lead` | `lineHeight = 24.sp`. Size 18 sp and weight 400 stay. |
| Call key label | `small` | `lineHeight = 18.sp`. Size 14 sp and weight 500 stay. |

### Shape and stroke

| Token | `OttoShapes` name | Status | Value | Used for |
| --- | --- | --- | --- | --- |
| Surface | `card`, `tile` | Changed | 0 dp | Screens, sections, sheets, the call bar, ticks, the shared page |
| Control | `field`, `tag`, and `button` in place of `pill` | Changed | 2 dp | Buttons, fields, tags, tick boxes, switches, thumbnails, the menu, the toast |
| Key | `key` | New | Circle. This is the `key` shape. The disc colour is the `key` colour in `OttoColors`. | The call keys, the hang-up key, the send key, the Home call key, and nothing else |
| Rule | none | New | 1 dp | Section rules, row dividers, unlit tick outlines, thumbnail borders |
| Control stroke | none | New | 1.5 dp | Fields, tick boxes, switches, outlined buttons, tags, the call key ring |
| Sheet rule | none | New | 2 dp | The top edge of a sheet |
| Focus ring | none | New | 3 dp wide, 3 dp off | Keyboard focus, in `ink` |

Delete `pill`. Add `button` and `key` to `OttoShapes`.

Two names sit in more than one class.

- `key` is a colour in `OttoColors`, the call key disc. It is also a shape in `OttoShapes`, the circle.
- `button` is a text style in `OttoType`. It is also a shape in `OttoShapes`, the 2 dp control corner.

Each table header says which class its names belong to. Where a sentence could mean either, it says "the `key` colour", "the `key` shape", "the `button` style", or "the `button` shape".

### Spacing

| Step | Used for |
| --- | --- |
| 2 dp | Lines of one text block |
| 4 dp | Label to value, lines in a checklist row |
| 8 dp | Icon to text, label to field, a key to its label, the wordmark to its label |
| 12 dp | Section rule to content, between buttons, row padding |
| 16 dp | Screen gutter, sheet padding, between blocks in a sheet, between rows of call keys |
| 24 dp | Between sections, under the last block of a screen |
| 32 dp | The Home call key to the car card, and the top bar to the Home call key |

### Touch targets and sizes

| Part | Size |
| --- | --- |
| Smallest touch target | 48 x 48 dp |
| Call key | 64 dp, icon 26 dp |
| Hang-up key | 76 dp, icon 32 dp |
| Home call key | 160 dp, icon 68 dp |
| Send key | 56 dp, icon 24 dp |
| Wide call button | 64 dp high, full width |
| Button | 52 dp high, 20 dp side padding |
| Quick reply | 52 dp high, 16 dp side padding, 8 dp apart |
| Icon button | 48 x 48 dp, icon 24 dp |
| Field | 56 dp high. The odometer field is 72 dp. The note field is 96 dp. |
| Tick box | 28 dp box in a 48 dp target |
| List row | 76 dp at least |
| Switch row | 56 dp at least. Track 52 x 30 dp, thumb 21 dp. |
| Found row | 56 dp at least. Check 24 dp. |
| Missing details marker | 56 dp at least, full width |
| First-run choice | Two buttons, 64 dp high, full width, 12 dp apart |
| Call bar | 56 dp high |
| Status tag | 24 dp high. It is not a target. |

The table below lists sizes that are not on the prototype's token page. They come from its layout.

| Part | Size |
| --- | --- |
| Screen gutter | 16 dp on both sides. 24 dp between sections. |
| Top bar | 64 dp at least. The back button sits 12 dp left of the gutter so the arrow aligns with the text. |
| Car switcher button | 48 dp high, 16 dp left and 12 dp right padding, 1.5 dp `line` border, 2 dp radius, `strong` text and a 20 dp chevron |
| Foot bar | A `ruleStrong` rule 1 dp on top. 12 dp above and 16 dp below and on each side. |
| Setting option row | 64 dp at least, 12 dp vertical padding, 1 dp `quiet` rule on top, 28 dp check on the right |
| Call menu | 220 dp wide at least, 16 dp from the left edge. Rows 52 dp high, 16 dp side padding, 1.5 dp `line` border, `card` fill. |
| Toast | 16 dp from each side, 24 dp from the bottom. 16 dp padding, `ink` fill, `onInk` `strong` text, centred. Gone after 2.6 s, or after 4 s when it reports a failure. |
| Thumbnail | 56 x 56 dp, 1 dp `line` border, 2 dp radius, white fill |
| Call photo | 168 x 112 dp, 1 dp `line` border, 2 dp radius |
| Log entry photo | Full width, height from the aspect ratio, 1 dp `line` border |
| Banner | 1.5 dp `line` border, 2 dp radius, 16 dp padding, 12 dp between lines |
| Found card | 1.5 dp `line` border, 2 dp radius, 12 dp side padding, 4 dp above and below |
| First-run step row | 10 dp vertical padding, a 16 dp wide number in `code`, 12 dp gap, 1 dp `quiet` rule on top |
| Gauge row | Three equal columns. Columns after the first have a 12 dp left padding and a 1 dp `ruleStrong` rule on the left. |
| Call meter | 24 ticks, each 12 dp high, 3 dp apart, 3 dp side padding. See Ticks. |
| Call lamp | 10 x 10 dp square in the text colour |

### Ticks

A tick is a parallelogram that leans 14 degrees to the right. Its top edge sits right of its bottom edge, as in a skew of -14 degrees about the centre. The tick keeps its width. The top moves right and the bottom moves left by half of height times tan 14 degrees. That is 1 dp for an 8 dp tick and 1.5 dp for a 12 dp tick. Compose's `graphicsLayer` has no skew, so draw each tick as a four-point path.

Ticks have no fixed width. Each tick takes an equal share of its row, and the gaps are fixed. Use a `Row` with `Arrangement.spacedBy(3.dp)`, the side padding below, and `Modifier.weight(1f)` on every tick. A tick's width is the row width, less the side padding and the gaps, divided by the tick count. The gaps total 3 dp times the tick count less one.

Example. On a 360 dp wide screen the call meter row is 328 dp, after the 16 dp gutters. Less 6 dp of side padding and 69 dp of gaps, 253 dp remain. Each of the 24 ticks is 10.54 dp wide.

| Bar | Ticks | Height | Gap | Side padding | The row it fills |
| --- | --- | --- | --- | --- | --- |
| Call meter | 24 | 12 dp | 3 dp | 3 dp each side | The content width of the call screen, under the state word |
| Checklist row bar | 12 | 8 dp | 3 dp | 2 dp each side, and 4 dp above the bar | The text column of the row, to the right of the tick box target |
| Monitors gauge | 7 | 8 dp | 3 dp | 2 dp left, 12 dp right | One gauge column, in a 20 dp high slot, centred up and down |

A tick bar and the call meter draw an unlit tick in different ways.

- In a tick bar, a lit tick is a solid `ink` fill with no outline. An unlit tick is a `tickOff` fill with a 1 dp `tickOffEdge` outline drawn inside the tick. An overdue tick is a `warning` fill with a 1 dp `warningEdge` outline inside the tick. All of them are at 100% opacity. In light, `tickOff` is transparent, so the outline alone shows.
- In the call meter, a tick is one `ink` fill with no outline. A lit tick is at 100% opacity and an unlit tick is at 16%. The opacity applies to the fill, which is the whole tick. The meter does not use `tickOff` or `tickOffEdge`. In Compose, use `ink.copy(alpha = 0.16f)` for an unlit tick.
- The call states in section 2 animate only the opacity of a call meter tick. The 16% is its resting value.

### Icons

Icons are the Punched set. Each icon is a solid shape on a 24 x 24 grid with a 2 dp margin, filled even-odd. A detail is punched out as a hole or a slot, never drawn on top. The thinnest solid part is 1.8 dp. Outside corners are square, and a round part is a true circle. Strokes stay only for edges, such as fields, tags, tick boxes, and the call key ring. Icons take the text colour of their row. The sizes in the touch table above apply.

The source of each icon is an SVG in `docs/design/brand/icons/`. `OttoIcons` reads the drawable that `tools/brand/make_drawables.py` writes from it.

| `OttoIcons` name | Source | Drawable |
| --- | --- | --- |
| `Back` | `back.svg` | `ic_back` |
| `ChevronRight` | `next.svg` | `ic_next` |
| `ChevronDown` | `down.svg` | `ic_down` |
| `Check` | `check.svg` | `ic_check` |
| `PastCalls` | `history.svg` | `ic_history` |
| `Settings` | `settings.svg` | `ic_settings`. A gear. Kevin asked for a gear on 2026-12-16, because the sliders read as a filter. |
| `Sun` | `sun.svg` | `ic_sun`. The Home toggle in dark, which switches to light. |
| `Moon` | `moon.svg` | `ic_moon`. The Home toggle in light, which switches to dark. |
| `Engine` | `engine.svg` | `ic_engine` |
| `Dial` | `../mark/notification-24.svg` | `ic_otto_dial`. The mark in one colour, on every green key. |
| `HangUp` | `hang-up.svg` | `ic_hang_up`. A handset turned cups down, on the red key. |
| `Mute` | `mute.svg` | `ic_mute`. A microphone with a slash punched through it (#220). |
| `Speaker` | `speaker.svg` | `ic_speaker` |
| `Chat` | `chat.svg` | `ic_chat` |
| `Camera` | `photo.svg` | `ic_photo` |
| `Home` | `app.svg` | `ic_app` |
| `Send` | `send.svg` | `ic_send` |
| `Delete` | `delete.svg` | `ic_delete` |
| `Gauge` | `gauge.svg` | `ic_gauge`. The live gauge card's glyph, a tachometer ring (#318). |

No screen draws the other icons in the set yet. They are `call`, `call-handset`, `close`, `ok`, `earpiece`, `car`, `link`, `log`, `recall`, `scan`, `warning`, and `deeper`. `call.svg` is the small mark, the same shape as `ic_otto_dial`. `call-handset.svg` is the fallback call icon, for use if people miss the dial in testing.

Engine and check icons on a car carry the health tone. The engine icon takes `fault`. The check takes `ink`.

### Motion on a call

The state word changes. A 24-tick meter under it moves. Ticks lean 14 degrees to the right. An unlit tick is `ink` at 16% opacity and a lit tick is `ink` at 100%. The opacity applies to the whole tick, which is a plain fill with no outline, in dark and in light. See Ticks.

| Call state | Word | Meter | Timing | Reduced motion |
| --- | --- | --- | --- | --- |
| Ringing | Ringing | All ticks pulse together between 16% and 100%, twice, then stay dim. That is the one short ring. | 0.5 s a pulse, ease in and out | All ticks dim |
| Pickup, greeting, answer | Talking | Ticks rise and fall out of step, like a level meter. | 0.8 to 1.3 s a tick, 20% to 100%. Each tick takes its own length and a negative start offset. | The first 15 ticks lit |
| Listening | Listening | The 6 centre ticks, number 10 to 15, breathe. The rest stay dim. | 1.6 s, 30% to 100%, ease in and out, repeats | The 6 centre ticks lit |
| Thinking | Thinking | A lit group of about 3 ticks sweeps from left to right. | 1.8 s a pass, linear, repeats | 3 ticks lit, spread out. Ticks 5, 13, and 21 |

The table below lists the other motion.

| Part | Motion | Reduced motion |
| --- | --- | --- |
| Sheet | Rises 24 dp and fades in over 200 ms, ease out | Appears at once |
| Caret | A tick-shaped caret, 8 x 14 dp, leaning 14 degrees, ends the user's line while they are still speaking. It breathes between 30% and 100% once a second. | Solid |
| Setup chat, reading the VIN | The Thinking sweep runs under the adapter line while Otto reads the VIN. | The Thinking static |
| Transcript top edge | Older lines fade out over the top 24 dp. | Same. It is not motion. |

### Brand

Otto's brand is Operator. Its mark is a rotary phone dial that is also a wheel, with an O for Otto in the hub. Kevin made these rulings on [issue #206](https://github.com/kevinmyo-code/carwiz/issues/206) on 2026-12-13.

- The mark is variant A, the Ring O.
- Home showed the drawn wordmark, with the same ring O, until Kevin simplified Home on 2026-12-16. The wordmark art stays in the brand folder.
- Otto's lines use the serif Newsreader. See Type.
- The call green is the jade `#1E8469`. It replaces Cluster's `#1A7F45`. See Colour.
- A green key carries the rotary dial. The hang-up key keeps the turned-down handset on red.
- Icons are solid Punched shapes. Strokes stay for edges only. See Icons.

The art is original, hand-built SVG. The source files are in `docs/design/brand/`. No name or trademark search has been done yet.

#### Mark

The mark is one disc with ten finger holes and a ring O punched out of it. Every path fills even-odd, so the mark is also a clean one-colour silhouette. The inside of the ring O is 68% of its outside, the same proportion as the wordmark's O. The zero hole, at the lower right, takes the call green wherever the mark has colour. A one-colour form leaves the zero open, and the ring O carries the mark.

| Form | Source in `docs/design/brand/mark/` | Use |
| --- | --- | --- |
| Mark | `mark.svg`, `mark-on-dark.svg` | 96 x 96. `#101214` on light, `#F1F3F4` on dark. |
| Small | `mark-24.svg` | 24 x 24 |
| Tiny | `mark-16.svg` | 16 x 16, with seven holes in place of ten |
| One colour | `notification-24.svg` | The drawable `ic_otto_dial`. It is the notification small icon and the icon on a green key. |
| Adaptive icon | `adaptive-foreground.svg`, `adaptive-background.svg`, `adaptive-monochrome.svg` | The drawables `ic_launcher_foreground`, `ic_launcher_background`, and `ic_launcher_monochrome`, joined in `mipmap-anydpi/ic_launcher.xml`. The mark sits inside the 66 dp safe circle of the 108 dp canvas, on a `#F1F2F2` field. |
| iOS icon | `ios-1024.svg` | `iosApp/Otto/Assets.xcassets/AppIcon.appiconset/icon-1024.png`, rendered at 1024 x 1024 with no alpha |

#### Wordmark

The wordmark, `docs/design/brand/wordmark.svg`, spells OTTO in drawn letters on a 226.5 x 64 box. Its two O's are rings in the dial's proportion. No screen draws it since Home was simplified on 2026-12-16. The drawable is `otto_wordmark`.

#### Drawables

`python tools/brand/make_drawables.py` writes every brand and icon drawable in `androidApp/src/main/res/drawable/` from the SVGs. `python tools/brand/make_ios_assets.py` writes the icons and the wordmark that the iPhone app uses into `iosApp/Otto/Assets.xcassets`, as template PDFs with the drawables' names. Change an SVG, then run both scripts. Do not edit the drawables or the PDFs by hand.

## 3. Components

| Component | Size | Shape | Colour | Type | States |
| --- | --- | --- | --- | --- | --- |
| Call key | 64 dp disc. Hang-up 76 dp. Home call key 104 dp. The label sits 8 dp below. 3 columns, 16 dp between rows. | Circle, the `key` shape. A 1.5 dp `bezel` ring inside the edge. No ring on green or red. | The disc is the `key` colour and the icon is `ink`. Hang-up is `hangUp` with `onHangUp`. The Home key is `call` with `onCall`. A green key carries the dial and a red key the turned-down handset. | `small` with the 18 sp line override, in `muted` | A key that is on has an `ink` disc, an `onInk` icon, and no ring. Mute, Speaker, and Chat only are toggles. Speaker and Chat only are never on together. Photo opens the menu. Hang up and App act. |
| Checklist row | Tick target 48 x 48 dp with a 28 dp box, 10 dp left of the gutter. 4 dp between lines. A 12-tick bar under the text. | The box is 2 dp with a 1.5 dp `line` stroke. The row divider is 1 dp `quiet`. | Title `ink`. Due line `fault` for Due and Overdue, else `muted`. | `heading`, `strong`, `small` | Ticking opens the log sheet. A ticked row has an `ink` box, an `onInk` check, and no tag, and its due line says when it was done. A ticked row tapped again shows the toast "Logged today. Edit it in the logbook." |
| Status tag | 24 dp high, 8 dp side padding | 2 dp, 1.5 dp border | Overdue uses a `warning` fill, `onWarning` text, and a `warningEdge` border. Due, Stored, and Permanent use `fault` text and border. Soon, Pending, and Selected use `ink` text and a `line` border. Permanent has no screen in the prototype. | `label` | Not a control. |
| Sheet | Full width. Up to 94% of the screen height, then it scrolls. 16 dp padding, 16 dp between blocks. Two 52 dp buttons at the foot, 12 dp apart, equal width. | 0 dp. A 2 dp `bezel` rule on top. | `card` over `scrim` | `label`, `title` | Rises in 200 ms. Closes on the X, Cancel, or back. Save stays off until a mileage is typed. |
| Call bar | 56 dp high, full width, 16 dp side padding, 12 dp between parts. It sits above every screen but the call. | 0 dp. A 10 dp square lamp. | `call` fill, `onCall` text | `strong`, `small` | Shows "On a call with Otto. Tap to return", then the state word and the call time. A tap returns to the call. |
| Tick bar | Ticks 8 dp high, 3 dp apart, equal width, leaning 14 degrees. The call meter's ticks are 12 dp high. See Ticks. | 0 dp | Lit `ink`. Unlit `tickOff` fill with a 1 dp `tickOffEdge` outline inside the tick, at full opacity. Overdue `warning` fill with a 1 dp `warningEdge` outline inside the tick. The call meter is different. See Ticks. | none | It always sits beside a number or a word that says the same thing. The call meter sits under the state word. |
| Switch row | 56 dp row. Track 52 x 30 dp, thumb 21 dp. The thumb sits 3 dp inside the 1.5 dp border, so 4.5 dp from the outer edge on each side. The word On or Off sits left of the track. | 2 dp, 1.5 dp `line` | On, the track is `ink` and the thumb is `onInk`. Off, the thumb is `line`. | `heading`, `label` | The whole row is the target. On or Off is written beside the track. The word is `muted` when off and `ink` when on. |
| Button | 52 dp high. The wide call button is 64 dp. | 2 dp. Outlined, 1.5 dp `line`. | A solid button is `ink` with `onInk`. The wide call button is `call` with `onCall`. | `button` | A disabled button has a `quiet` border, `line` text, and no fill. Chat with Otto on first run is the wide button with no fill, `ink` text, and a 1.5 dp `line` edge. A text button is 48 dp high, underlined 4 dp off, in `strong`. |
| Segmented choice | 52 dp high. Two or four equal parts. | 2 dp outside, 1.5 dp `line`. Parts split by a 1.5 dp `line` rule. | The selected part has an `ink` fill and `onInk` text. The others have `ink` text. | `strong` | One part selected. In the fuel type choice, a second tap on the selected part clears it. |
| Field | 56 dp high. A `label` above, 8 dp gap. A unit word in `heading` and `muted` sits to the right when the field has one. | 2 dp, 1.5 dp `line`. 16 dp side padding. | Transparent fill, `ink` text, `muted` placeholder | `lead` with the 24 sp line override | A help line in `small` and `muted` can sit below. The odometer field uses `figure`. |
| Found row | 56 dp at least. A 24 dp check, the label over the value, the source at the right. | 0 dp. Row divider 1 dp `quiet`. | Check and value `ink`. Label and source `muted`. | `label`, `heading` | Not a control. It shows a detail the VIN or the car gave, so the app does not ask for it. |
| Missing details marker | A 56 dp row, full width. A neutral tag, then the missing details in words, then a chevron. | Plain under a car card. A 2 dp box with a 1.5 dp `line` edge on the car screen. | The tag has `ink` text and a `line` border. Words `muted`. | `label`, `small` | Opens the car details form. It goes away when nothing is missing. The words list the missing details, for example "Make, model, odometer". |
| Quick reply | An outlined 52 dp button. Replies wrap above the message field, 8 dp apart. | 2 dp, 1.5 dp `line` | `ink` text. The last step uses the solid button. | `button` | A tap sends it as the user's line. A typed answer does the same. A reply that starts with "Skip" leaves the detail empty. |
| Chat line | The speaker label over the line, 16 dp between lines. The same as a transcript line. | No bubble | Otto `ink`. The user `muted`. | `label`, `speech`, `lead` | The newest line sits at the bottom. Older lines fade out at the top. |
| Banner | Full width, 16 dp padding | 2 dp, 1.5 dp `line` | `ink` text with a `muted` line and a solid button | `heading`, `small` | Asks "Is N mi still right?" when the odometer reading is old. |
| Found card | A bordered group of found rows inside a chat line | 2 dp, 1.5 dp `line` | As a found row | `label`, `heading` | Not a control. |
| Menu | See the sizes table | 2 dp, 1.5 dp `line` | `card` fill, `ink` text | `strong` | Opens above the Photo key. A row sends a photo and closes the menu. |
| Toast | See the sizes table | 2 dp | `ink` fill, `onInk` text | `strong` | Announces itself as a status. Gone after 2.6 s, or after 4 s when it reports a failure. The same words shown again get the full time. |
| Shared page | Full width. 16 dp padding, 8 dp between lines. | 0 dp, 1 dp `line` border | `paper` fill, `onPaper` text, `paperMuted` secondary text, `paperRule` rules | `label`, `title`, `strong`, `small` | The same in both themes. It previews what a buyer sees. |

## 4. Screens

The prototype does not build these controls. Each one shows the toast "Not in this prototype". The doc gives no behaviour for them. They are Disconnect, Scan, Edit entry, Add a receipt photo, the quick replies that are not the sample path, "Where is the port?" among them, and Send in the call chat.

Each screen below has a status.

- **New** means the screen is not in `androidApp` today. Build it from this page.
- **Restyle** means the screen exists in `androidApp` today and gets the new style. Today that is Garage (`GarageScreen`), Car (`CarDashboard`), and Call (`CallScreen` and `CallRoute`). `AddCarScreen` also exists, and the #93 add car screens grow from it.
- **#93** means the screen belongs to [issue #93](https://github.com/kevinmyo-code/carwiz/issues/93), first run and missing details. It is not part of Checkpoint 3.
- **CP3** means Checkpoint 3, Logbook. That is maintenance, the logbook, and sharing the logbook.

Every screen has a back button at the left of the top bar unless noted. Back goes to the screen named in the last column.

### Call history

Past calls, Transcript, the toast "Call saved to Past calls", and the Home row with the last call read the call history store. The store is `CallHistory` in `shared/voice`. Kevin ruled on transcript consent and retention on 2026-12-12. See [the open decisions](../open-decisions.md) and [call history in the architecture](../architecture.md#call-history-on-the-phone).

The iPhone builds Past calls, Transcript, the Home row, the delete sheets, and the call history toasts with the same words, in SwiftUI. A call about a garage car carries its name, and a Transcript of any other call is titled "Call with Otto". It has no Help improve Otto and no Delete my data yet.

The spec gives no copy for these, so the build adds its own. Each one is a proposal.

- "Otto could not save this call" in the toast when a save fails.
- "Otto could not delete this call" and "Otto could not delete your calls" in the toast when a delete fails. The calls stay listed.
- A failure toast stays 4 s, not 2.6 s, so that it can be read.
- "Otto could not read your past calls." when the history file cannot be read.
- "No calls yet." on Past calls and on the Home row before the first call.
- A delete icon on Transcript and a "Delete all calls" text button on Past calls, each behind a sheet that asks first.
- "Call with Otto" as the Transcript title of a call with no car.
- A Calls section in Settings with the "Help improve Otto" switch row.
- A "Your data" section in Settings with a "Delete my data" outlined button. Kevin placed it in Settings with its own sheet that asks first. The sheet title is "Delete my data?". While it deletes, both buttons are off and the solid one says "Deleting". When it works, the sheet says "Your data is deleted" with a Done button. When it fails, the sheet stays open, says what happened in `strong`, and the solid button says "Try again". A failure that deleted nothing says "Nothing was deleted." first.
- The `muted` line above "Delete my data" says "Deletes your cars, scans, past calls and notes from this phone, and what Otto's server keeps about this phone." (`delete_my_data_about`). Kevin asked on 2026-12-15, on #327, that it name the notes from calls.
- Kevin signed off these Delete my data lines on 2026-12-13.
  - "Otto deleted your data from this phone." (`my_data_deleted_on_phone_body`) when the phone held no install token, so the server was never asked.
  - "Nothing was deleted. Otto could not read the code this phone uses to reach its server. Try again." (`my_data_not_deleted_token`) when the install token cannot be read.
  - "Otto could not clear the code this phone uses to reach its server. The server no longer accepts that code." (`my_data_old_token_kept`) under "Your data is deleted" when the server deleted the install but the old token could not be cleared.
  - "Otto could not delete all of your data from this phone. Try again." (`my_data_not_cleared_phone_only`) when the phone held no install token and part of the phone step failed.
- A "Delete my uploaded transcripts" outlined button under "Delete my data" in "Your data", with its own `muted` line above it. Kevin ruled on 2026-12-13, in #202, that this control exists beside Delete my data. Its sheet works as the Delete my data sheet does: "Delete uploaded transcripts?", "Deleting", "Your uploaded transcripts are deleted" with Done, and "Try again" with a `strong` line when it fails. [KEVIN: the spec has no copy for this control. The strings `delete_uploads*`, `uploads_deleted*`, and `uploads_not_deleted` are placeholders. #202 also changed three signed-off lines so that they name the server copy: `delete_my_data_body` now lists "uploaded call transcripts", and `delete_call_body` and `delete_all_calls_body` add "and any copy sent to Otto's server".]

### What Otto remembers (#196, memory step 2)

[The memory plan](../proposals/otto-memory.md#step-2-the-screen-the-deletes-the-policy-and-the-switch) places this screen in Settings, beside Delete my data, with the "Remember between calls" switch beside its entry. Kevin approved the wording as shown in the memory prototype on 2026-12-15, on #327, with every pick in it.

- "Your data" in Settings gains two controls above "Delete my data".
  - A switch row "Remember between calls" (`remember_calls`) with the `muted` line "Otto keeps short notes from your calls on this phone and uses them in your next calls." (`remember_calls_about`). It is on for a new install, as the plan says.
  - A "What Otto remembers" outlined button (`memory_open`). It opens the screen.
- The screen's title is "What Otto remembers". Back goes to Settings.
- The list has a `label` heading for each group, in this order: "About you" (`memory_about_you`), one group for each car under the car's name, "Call notes" (`memory_call_notes`), and "Notes not taken" (`memory_not_taken`). A car that is no longer in the garage is headed "A car no longer in your garage" (`memory_other_car`).
- Each fact, issue, or note is a row with a 1 dp `quiet` divider, an optional `label` line in `muted`, the text in `lead` and `ink`, and a delete icon button at the right. The icon's description is "Forget" and the item's text (`memory_forget_item`).
  - An open issue's label is "Open issue" (`memory_issue_open`). A closed one, shown for 30 days, is "Closed" (`memory_issue_closed`).
  - A call note's label is the call's date and time and the car's name.
  - A tap on the icon forgets that item at once, with no sheet. Kevin chose this on 2026-12-15, on #327, with an undo in place of a confirm.
  - The item then shows an undo toast: the toast's look, with "Note forgotten" (`memory_forgotten`) and an underlined `onInk` "Undo" (`undo`) button at its end, 48 dp tall. It stays 6 s, longer than a plain toast so that the button can be reached, and goes when Forget everything runs. Undo puts the item back exactly as it was, unless its call was deleted meanwhile. [KEVIN: "Note forgotten" and the 6 s are new. Kevin named only the "Undo" button.]
- "Notes not taken" lists each call whose notes are missing, in `lead`: "Notes from your call on <date> are not ready yet." (`memory_unread_waiting`) while the distil waits, and "Otto could not take notes from your call on <date>." (`memory_unread_failed`) after it gave up.
- A "Forget everything" text button (`forget_everything`) sits at the foot. Its sheet asks first: "Forget everything?" (`forget_everything_title`), "Otto forgets every note on this screen. Your past calls stay, and Otto does not take notes from them again." (`forget_everything_body`), with Cancel and a solid "Forget" (`forget`).
- An empty store shows "Nothing yet." (`memory_none`) with the `muted` line "After a call, Otto keeps short notes about you and your car here." (`memory_none_line`), and no Forget everything button.
- A memory file that cannot be read shows "Otto could not read the notes from your calls." (`memory_unreadable`), never "Nothing yet.", with the Forget everything button.
- With the switch off, the screen still lists and forgets what is kept, under "Remember between calls is off." (`memory_off`) and the `muted` line "Otto learns nothing new from your calls and uses none of these notes. Turn it on in Settings." (`memory_off_line`).
- A forget that fails shows "Otto could not change the notes. Try again." (`memory_not_changed`) in `strong` at the top of the list, and the items stay.
- When a car is deleted but its notes cannot be cleared, the app shows the failure toast "Otto deleted the car but couldn't clear its notes." (`car_notes_not_cleared`). Kevin set these words on 2026-12-15, on #327. A call delete whose notes cannot be cleared shows "Otto deleted the call but couldn't clear its notes." (`call_notes_not_cleared`), decided on 2026-12-15, on #327, under Kevin's ruling that accepted every pick. Delete all calls shows "Otto deleted your calls but couldn't clear their notes." (`calls_notes_not_cleared`) in that case. [KEVIN: the plural line is new.] A call that could not be deleted still shows "Otto could not delete this call" or "Otto could not delete your calls".
- The iPhone builds this screen and the switch with the same words. Its Settings has only the "Your data" section, with the switch and the button, because the rest of Settings is not on the iPhone yet. The Forget everything sheet and the undo toast are drawn in SwiftUI with the same look. The iPhone has a garage, so it keeps car memories and shows the car groups.
- Step 2 changes three signed-off lines so that they name memory, and Kevin approved them with the prototype on 2026-12-15. `delete_my_data_body` now lists "notes from your calls" and says the Remember between calls setting stays. `delete_call_body` adds "and forgets what Otto learned only from this call". `delete_all_calls_body` adds "and forgets everything Otto learned from your calls".

### App

| Screen | Status | Shows | Loud thing | Goes to |
| --- | --- | --- | --- | --- |
| Home | New | The car dropdown, the Home call key, and the selected car. See the Home list below. | The Home call key | Call key to Call. The dropdown picks a car or Another car, and its My garage row goes to Garage. Light and dark toggle switches the appearance. Settings gear to Settings. Car card to Car. Another car card to Garage. Marker to Car details form. |
| Garage | Restyle | The cars and the adapter. See the Garage list below. | The title | Back to Home. A car row selects the car and goes to Car. The Another car row selects another car and goes to Home. Add car to Add car, found by scan. Marker to Car details form. |
| Car | Restyle | The car's health, its gauges, its codes, maintenance, and scan. See the Car list below. | The health word, such as "Engine light on", "All clear", or "Not scanned yet" | Back to Home. Switch to Garage. Wide button to Call. Marker to Car details form. Maintenance button to Maintenance. |
| Call | Restyle | See the call table below. | The state word | Back arrow and App key to Home. The call keeps running. Hang up ends the call, goes to Home, and shows the toast "Call saved to Past calls". |
| Past calls | New | Title. A row for each call with `label` text of time, car, and length, and a two-line gist in `lead`. | The title | Back to Settings. A row to Transcript. |
| Transcript | New | Title "Call about" and the car's name, with time and length in `label`. Lines in time order, each with a `label` of speaker and call time. Otto's lines use `speech`. The user's use `lead` in `muted`. The foot holds the wide call button. | The title | Back to Past calls. Wide button to Call. |
| Settings | New | Title "Settings". A Past calls row with the last call, then an Appearance section with three radio rows. See section 5. | The title | Back to Home. Past calls row to Past calls. |
| What Otto remembers | New | Title. What memory holds, grouped by you, each car, and call notes, with a forget icon on each row and Forget everything at the foot. See [What Otto remembers](#what-otto-remembers-196-memory-step-2). | The title | Back to Settings. |

**Home** shows these, top to bottom.

Kevin simplified Home on 2026-12-16, to as few choices as possible, with Call Otto as the star. The wordmark, the "Your mechanic" label, the link line, and the Past calls row left Home. The link line stays in Garage, and Past calls opens from Settings.

- A top bar. The car dropdown is at the left. It names the selected car and opens a menu of the garage's cars, then Another car, then a My garage row that opens Garage. The picked car carries a check. During a call, the cars and Another car are disabled, as in Garage. At the right, a light and dark toggle, a moon in light and a sun in dark, then the Settings gear. The toggle saves Light or Dark, the same choice as Settings.
- Centred in the space below, the Home call key at 160 dp, with a `title` under it that says "Call Otto" or "Return to call".
- 32 dp below, a card for the selected car on `card`, with a 1.5 dp `line` border. It has the health icon, the name, the health word in `code`, a line such as the count of codes and the last scan, and a chevron. A tap opens Car.
- When Another car is picked in the garage, the card says "Another car" in its place, with the line "Not in your garage. Otto saves nothing about it." in `muted`. It has no health icon and no health word, and a tap opens Garage. The dropdown says "Another car". The Home call key then starts a call about a car that is not in the garage, with no details and the reason "other", and changes nothing in the garage. Otto asks about the car and fills in its details with `use_another_car`. Kevin moved Another car from a Home button into the car picker on 2026-12-14, in #210. Kevin signed off "Another car" and "Not in your garage. Otto saves nothing about it." (`another_car_line`) on 2026-12-14, in #312.
- The Missing details marker, when a detail is missing.

**Garage** shows these, top to bottom.

- The title "My garage" and an Add car button.
- The line "Pick the car you are working on. Otto talks about the selected car."
- During a live call, the line "You can change the selected car after the call." in `muted` under it. Add car and the Another car row are off, and a car row opens its car without selecting it, so the call and the selection never part. Kevin signed off the line on 2026-12-14, in #312.
- A row for each car. It has the name, a Selected tag on the selected car, the VIN in `label`, and the health word with a lamp.
- The Missing details marker under a car that needs it.
- An "Another car" row after the cars, with the line "Not in your garage. Otto saves nothing about it." in `muted`, and the Selected tag while it is picked. It has no VIN, no lamp, and no delete button. Picking it selects a car that is not in the garage, the same way a car row selects a garage car, and goes to Home. Picking a car row switches back. While Another car is picked, a background read files nothing on a garage car unless its VIN matches that car. After the app restarts, the garage car that was selected before is selected again; Kevin kept this fallback on 2026-12-14, in #312. "Not mine, just check it" on the new car sheet also picks Another car, and `use_another_car` and `use_garage_car` in a call change the selection the same way. While Another car is picked, a scan that files on a garage car, or a car added from the new car sheet, keeps Another car and makes that car the one `use_garage_car` returns to.
- An Adapter section with the link line and a Disconnect button.

The iPhone builds Home and Garage with these words (#335). Its Garage also holds the Scan section, with the same words for searching, reading, and each scan problem. It reaches BLE adapters only, and lists each by its name and the identifier iOS gives it, because iOS hides the Bluetooth address. Two lines are new on the iPhone. Kevin signed off both on 2026-12-15, on #335. The iPhone's Car screen (#336) has the title, VIN, Switch, health block, gauges, Codes, History, and Maintenance sections, Last scan readings, About this car with the Rename sheet, the Scan section, and the wide call button. Kevin chose on 2026-12-16 that About this car waits for this screen rather than sit in Garage. The rest of the Car list below is not on the iPhone yet.

- When Bluetooth is not allowed, the scan problem's second line is "Allow Bluetooth for Otto in the app settings.", with an "App settings" button. Android asks again instead, because Android can.
- iOS asks for Bluetooth at the first scan with "Otto uses Bluetooth to find and connect to your OBD2 adapter."
- When no adapter is found, a `muted` line under the scan problem says "Buying a cheap one? Check the listing says Bluetooth 4.0 or works with iPhone." on both apps. Android holds it as `problem_no_adapter_listing`, iOS as `GarageWords.listingCheck`, and both fill in the listing words from `AdapterPicks.LISTING_WORDS`. Kevin signed off this copy on [#341](https://github.com/kevinmyo-code/carwiz/pull/341#issuecomment-7760032394) on 2026-12-16.

**Car** shows these, top to bottom.

- The title is the car's name, with its VIN in `label` and a Switch button.
- The health word in `state` with a 36 dp icon, and a `body` line under it.
- The boxed Missing details marker.
- Three gauges with `figure` numerals: Codes, Monitors with 7 ticks, and Last scan. The gauges stay hidden until the car's first scan.
- A Codes section with a row for each code. A row has its `code` text, its meaning in `strong`, and a tag. The empty lines are "No codes." and "Not scanned yet."
- A History section, when a code has history.
- A Maintenance section (CP3). It lists the first three open items, a line with the odometer and where it came from, and a "Maintenance and logbook" button. When the odometer is not known, it says "Otto needs the odometer to work out what is due." and shows an "Add the odometer" button that opens the Car details form.
- A Scan section with the line "Plug the adapter in, turn the ignition on, then scan." and a Scan button.
- The foot holds a wide call button, "Call Otto about" and the car's name, or "Return to call".

### The adapter link while it waits (#178)

A saved adapter that is out of range when the app opens stays held, and Otto connects when it answers. The garage's link line and the background notification say so. The notification text names the adapter. An adapter with no name shows its Bluetooth address.

Kevin signed off this copy on 2026-12-13.

| Key | Text |
| --- | --- |
| `link_reconnecting` | "Waiting for %1$s. Otto connects when it is in range.", on the link line while the link reconnects. It was "Connection to %1$s dropped. Reconnecting, try %2$d." |
| `background_watching_connected` | "Connected to %1$s.", the notification text while the adapter is connected |
| `background_watching_waiting` | "Waiting for %1$s. Otto connects when it is in range.", the notification text while the adapter is connecting, reconnecting, or paused |
| `link_asleep` | "Otto stopped looking for %1$s to save battery. It looks again when you open the app, call, or scan.", on the link line after about 10 minutes of failed tries (#180). The notification is gone while the link is asleep. |

The link line shows Disconnect while the adapter is still saved. That includes a link that stopped because Otto lost its Bluetooth permission: the line says it is not connected and why, and Disconnect forgets the adapter.

### Alerts while driving (#53)

While the adapter link is held, Otto posts a heads-up notification on the "Car alerts" channel when a drive raises an alert. Each kind of alert has its own notification, and a new one replaces the earlier one of its kind. Tapping it opens the app. A temperature shows in the phone's units, and a trim shows as a whole signed percent, such as "+14 %". No alert names the adapter, the car, or a place.

[KEVIN: every line below is a proposal. Kevin has not signed off this copy.]

| Key | Text |
| --- | --- |
| `drive_alert_channel` | "Car alerts", the channel name in Android's settings |
| `drive_alert_channel_about` | "Tells you about a new trouble code, an engine running hot, a fuel trim swing, or a car that stops answering while Otto is connected to it." |
| `drive_alert_code` | "New code %1$s", the title for one new stored code. The text is the code's meaning, or `code_meaning_unknown`. |
| `drive_alert_pending_code` | "New pending code %1$s", the title for one new pending code, with the same text |
| `drive_alert_codes` | "%1$d new codes", the title for more than one. The text lists the codes. |
| `drive_alert_hot` | "Engine running hot", the overheating title |
| `drive_alert_hot_text` | "Coolant at %1$s. Pull over when it is safe and switch the engine off." |
| `drive_alert_trim_moved` | "Fuel trim moved", the title when a long-term trim moves more than 10 points |
| `drive_alert_trim_moved_text` | "Bank %1$d long-term fuel trim went from %2$s to %3$s on this drive." |
| `drive_alert_trim_total` | "Fuel trim at %1$s", the title when short-term plus long-term trim stays beyond ±25 % |
| `drive_alert_trim_lean_text` | "Bank %1$d is running lean, so the engine computer is adding fuel.", for a positive trim |
| `drive_alert_trim_rich_text` | "Bank %1$d is running rich, so the engine computer is cutting fuel.", for a negative trim |
| `drive_alert_silent` | "Car stopped answering", the title when the car goes silent while moving |
| `drive_alert_silent_text` | "Otto lost the car's data while you were driving. When it is safe, check that the adapter sits firmly in its port." |

### The call screen

The call screen sits on `callPage`. The call bar is hidden on it.

| Part | Spec |
| --- | --- |
| Top bar | Back arrow. Title "Otto" in `title`. Under it a `label` in `muted`, the car's name, and "N of 6 details" while setup or the call-start check counts details. The call time at the right, in `title` and `muted`. |
| State block | The state word in `state`, centred, announced as a status. The 24-tick meter under it. In a voice call, the caption under the meter. See Cards in the Focus layout. |
| Card stage | In a voice call, fills the space between the state block and the keys: one card, and under it a row of squares, one for each card shown in this call. See Cards in the Focus layout. |
| Transcript | In Chat only, fills the space between the state block and the keys. Anchored at the bottom. The newest line sits last. Each line is a `label` of "Otto" or "You", then the text. Otto's lines use `speech` in `ink`. The user's use `lead` in `muted`. A spoken line still in progress ends in the caret. A photo the user sent shows as a 168 x 112 dp image, and the line says "Photo sent to Otto". A voice call shows no transcript, but Past calls still saves it. |
| Message field | Shown in Chat only mode, and while the call is muted. A 56 dp field with the placeholder "Message Otto", 8 dp gap, and a 56 dp round send key with the Send icon. |
| Keys | A grid of 3 columns and 2 rows, 16 dp between rows. Row 1 holds Mute, Speaker, and Chat only. Row 2 holds Photo, Hang up, and App. Photo and App sit 6 dp lower so they centre on the 76 dp hang-up key. Each key has its label 8 dp below. |
| Photo menu | Rows "Take a photo" and "Choose a photo". |

The call states in order for a normal call are Ringing, Recorded pickup (Talking, "Otto here." plays at once), Greeting (Talking, only if the model has it ready within 2.5 s), Listening, Thinking, and Answer (Talking). A photo is a Thinking step, and then an Answer follows.

While a phone call holds a spoken call (#195), the state word is "On hold", `call_on_hold`, and the meter is still. The call bar says "On hold" too. When another app took the audio for good, or Android refused it, a `muted` line under the meter says "Tap Speaker to resume", `call_hold_tap_speaker`. A call in Chat only and an ended call never show either. Kevin signed off this copy on #195, on 2026-12-13.

#### Cards in the Focus layout (#318)

Kevin ruled on #318, on 2026-12-15, that the call screen uses direction A, Focus: one big card at a time under Otto's state, a row of squares that steps back through this call's cards, and no live transcript on the call screen. Past calls still saves the transcript. Picture and diagram cards are parked. Kevin has not signed off the prototype's card wording.

- **Caption.** Under the meter, the newest sentence of the newest line, at most 2 lines, with a minimum height of 60 dp. Otto's line uses `speech` in `ink`, centred. The user's line uses `lead` with a 30 sp line, in `muted`, after a `label` "You". The caption fades in over 0.25 s, holds 3.6 s after an Otto line and 2.4 s after a user line, then fades out over 0.6 s. A faded caption is hidden from TalkBack and VoiceOver. Chat only shows no caption. Kevin signed off these timings on #318 on 2026-12-15.
- **Card.** One card fills the stage, with 8 dp above it and 16 dp at the sides, and scrolls when it overflows. A 1.5 dp `line` border, radius 2, 12 dp padding, 8 dp between parts. The head row holds a `label` in `muted` on the left and a `small` source in `muted` on the right. A new card replaces the shown card and fades in over 0.3 s. Under reduced motion it appears at once.
- **Squares.** A centred row under the card, 12 dp below it. One 44 dp square for each card shown in this call, in order, 4 dp apart, each inside a 48 dp touch target. When the squares do not fit, the row scrolls sideways and keeps the shown card's square in view. A square has a 1.5 dp `line` border, radius 2, and the card kind's glyph at 22 dp in `ink`. The shown card's square is filled `ink`, with the glyph in `onInk`. A tap shows that card until a new card arrives. TalkBack reads the squares as one group, with each card's label and its code or value name.
- **When a card shows.** Otto never picks a card, and the model has no card tool. A trouble code card shows when Otto's reply names a code from the latest scan of the car the call is about, the user's own car or a guest car. The code can be written, as "P0420" or "P0420s", or spelled out, as "P zero four two zero", "P zero four twenty", or "P-O-4-2-0". Digits never join across punctuation, so "P zero four twenty. One" is not P0421. A live gauge card shows when a live data tool result comes back in the turn, or when Otto answers from the live data without the tool while the car is being sampled. Each turn shows at most one gauge this way. A value's full name in the user's words wins first, so "long term fuel trim bank 2" shows bank 2. Otherwise it shows the value whose name the user's words fit best, whole or shortened, so "coolant temp" shows coolant temperature. The fit needs two words of the name, or one word that only that value has and that is not a general word such as "level", "speed", or "engine", so "oil level" shows no fuel level gauge. When the words fit no value, or fit two equally, no gauge shows. A code card counts only the words the user heard. When the user cuts Otto off, a code in words Otto had not said yet, or a code cut partway, shows no card. In Chat only, text on screen counts as heard. Every value on a card comes from the car facts and the live data, never from Otto's words. A card leaves out any row that no app data supplies. When the call moves to another car, to another guest car, or the user picks another car mid-call, the code cards go. They also go when the adapter reads a guest car a second time. When Otto names a code card that is already shown in this call, a square the user tapped stays picked. A gauge shown again clears the tapped square.
- **Trouble code card.** The engine glyph. Head "Trouble code" and "From the car". The engine icon at 28 dp in `fault`, or in `ink` for a code the car holds only as pending, as the neutral Pending tag, the code in `code` at 28 sp on a 32 sp line, and the code's meaning from the code table in `heading`. No tag, severity, keep-driving row, or longer text yet, because no tool result supplies them.
- **Live gauge card.** The `gauge` glyph, a tachometer ring open at the bottom with a needle. Kevin picked it, option A, on #318 on 2026-12-15. Head "Live" and "From the car, each second". The value's name as a `label` on the left, and on the right the newest value in `figure` and its unit in `figure` at 20 sp on a 24 sp line, in `muted`. A 12-tick bar lights the newest value's place between the lowest and highest values in the live window, and lights half the bar while those two are equal. Under it, "Low" and "High" with those values in `small`, in `muted`. It updates each second from the live data. It says "Not read" when no value was read, when the newest read failed or is older than 5 s plus two of the adapter's latest sweeps, so a slow adapter does not flash it between reads, or when the car stopped answering. After hang-up it says "Call ended", and the head says "From the car".

Kevin signed off the card copy on #318 on 2026-12-15: "Trouble code" (`card_code_label`), "From the car" (`card_from_the_car`), "Live" (`card_live_label`), "From the car, each second" (`card_each_second`), "Not read" (`card_not_read`), "Low %1$s" (`card_low`), and "High %1$s" (`card_high`).

Android and the iPhone both build the Focus layout, the caption, and both card kinds. The iPhone's screenshots show fixed cards.

The prototype's scale row shows a normal range, but the app has no normal range for a live value yet, so the card shows the lowest and highest values seen instead. "Stored" and "Pending" tags, "Severity", and "Keep driving" are not built, because no tool result supplies them.

#### Mute and the Speaker key (#220)

Kevin ruled on #220, on 2026-12-13, that a Mute key turns the mic off, and that Otto keeps talking and hears nothing until the user unmutes. One Speaker key replaces the Speaker and Earpiece keys and toggles the speaker on and off, as a phone's call screen does. Off means the earpiece, or the car when Bluetooth is up. Chat only stays.

Kevin decided four of the items below on #220, on 2026-12-13: where Speaker starts, the loudspeaker fallback, a typed message while muted, and a mute in the middle of a question. Each is marked Decided. Every other item is a proposal for Kevin. The build follows all of them today.

- **Keys.** Row 1 holds Mute, Speaker, and Chat only, in that order, as a phone's call screen puts Mute first. Mute takes the Earpiece key's place, so the grid stays 3 by 2. The icons are the solid Punched `mute.svg` and `speaker.svg`. Each key is a toggle: on, it has the `ink` disc. Mute is on while the call is muted. Speaker is on while the phone's loudspeaker plays the call. Chat only is on in Chat only.
- **Where Speaker routes.** Proposal: the table below holds the routes. Decided: a voice call starts with the speaker off when the car's Bluetooth is up, so the call plays in the car, as Kevin ruled on #195. With no car, it starts with the speaker on, as before. A car that connects mid-call takes the call, and the Speaker key turns off. A car that drops while the speaker is off hands the call to the loudspeaker, and the Speaker key turns on. A car that drops while the speaker is on changes nothing. "The car" means any Bluetooth call device, so a headset counts too.

  | Speaker key | Car's Bluetooth up | Car's Bluetooth down |
  | --- | --- | --- |
  | On | The phone's loudspeaker | The phone's loudspeaker |
  | Off | The car | The earpiece |

- **Chat only.** A tap on Chat only while it is on turns it off and returns to the route a new call would take: the car when it is up, else the loudspeaker. A tap on Speaker in Chat only turns the speaker on.
- **Muted.** While muted, the state word says "Muted", `call_muted`, where it would say "Listening", and the meter is still. Thinking and Talking still show, because Otto still thinks and talks. The call bar shows the same word. The Mute key stays on whatever Otto does.
- **A typed message while muted.** Decided: Otto answers a typed message as usual and says the answer aloud, because he still talks. Proposal: the message field shows while muted, so the user can still reach Otto.
- **A mute in the middle of a question.** Decided: Otto answers what he heard before the mute. The turn ends at the mute, and the next turn after unmute starts fresh.
- **Mute and Chat only.** In Chat only the mic is already off, so Mute is off and cannot be tapped. Mute is kept, and it comes back on when the call returns to a voice route.
- **Mute and the hold (#219).** The two are separate. While the call is on hold, "On hold" wins over "Muted". Mute stays on across the hold, so a muted call is still muted when the hold ends. The Mute key can be tapped during a hold.
- **Tap Speaker to resume.** While a lasting loss or a refusal holds the call, a tap on Speaker asks Android for the audio again and leaves the speaker as it was. TalkBack reads the tap as "Resume" (`call_resume`). A tap during a phone call's hold toggles the speaker as usual.
- **Copy.** "Mute" (`call_mute`) and "Muted" (`call_muted`) are new. The microphone notice drops Earpiece: "Otto cannot hear you without the microphone, so this call is chat only. Speaker needs the microphone." (`call_mic_off`), and "Tap Speaker to allow it." (`call_mic_ask_again`, and the start of `call_mic_in_settings`).
- **A car whose Bluetooth audio fails.** Decided: when the car's Bluetooth audio never connects, or the car refuses the call, the call falls back to the loudspeaker, and the Speaker key turns on to match.

A deeper look (#158) adds three fixed spoken lines. Each appears in the transcript as Otto's line, as "One moment, I'm checking the car." does. All three are proposals for Kevin. The spec has no copy for them.

- To offer a deeper look, Otto says "I can ask a stronger model to go over this with me. It takes about ten seconds. Want me to?" and the turn ends. It is `OttoBrief.DEEPER_LOOK_OFFER` in `shared/voice`. Otto offers on two or more codes, on pushback, or when the user mentions or asks about a deeper look. When the user asks for one directly, such as "Can you take a deeper look?", Otto skips the offer and says the waiting line at once (Kevin, 2026-12-13, #158).
- While a consult runs, Otto says "Let me think this through properly. It takes about ten seconds." It is `OttoBrief.LOOKING_INTO_IT`.
- When a consult fails, Otto says "Sorry, I couldn't finish looking into that. I can still help from what I see in the car's data." and the turn ends. It is `OttoBrief.DEEPER_LOOK_FAILED`.

When the backend refuses a turn because the user has reached the daily turn limit (#159), at pickup or later in the call, Otto says one recorded line and the call ends. A refused speech request, turn count, model request, or speech-to-text socket each counts, on Android and on iOS (#171). The greeting is not in the transcript, because it was never heard. The line is "Sorry, you've reached today's limit. I can help again tomorrow." It appears in the transcript as Otto's line, and it costs no turn and no model request. Until it is recorded, it plays as a placeholder chime, `ClipKind.LimitReached` in `PlaceholderClips`. The line and the hang-up are proposals for Kevin. The spec has no copy for them.

No fixed line Otto speaks may hold a phrase that the app hears as an ask for a deeper look, such as "look into this properly" or "deeper look", or be a whole yes, such as "sure". #158 first proposed "Let me look into this properly", which the app would hear as an ask.

### First car and missing details (#93)

Issue #93 ruled these points on 2026-12-12.

- Otto needs six details to diagnose a car. They are make, model, year, engine, fuel type, and odometer.
- The VIN decode fills in what it can. Otto asks only for what the decode and the car did not give.
- On a first install, the app prompts the user to set up the first car with Otto. The user picks a chat or a call.
- Before Otto starts helping on a call, it checks for missing critical details and asks for them first. The check takes priority over the greeting.
- Otto asks for the odometer again when the last reading is over 30 days or 1,000 miles old, whichever comes first.

The prototype adds these behaviours. No issue rules on them yet, so treat each as a proposal.

- A detail the VIN or the car gave shows as found, with its source, and is not asked.
- Both first-run paths start by plugging in the adapter. Then Otto reads the VIN.
- Otto asks one question each turn.
- In the form every field shows, and any field may stay empty.
- The call-start check is one ring, then the recorded pickup, then the question. The question takes the place of the greeting.
- A car with a missing detail carries the Missing details marker on Home, in the garage, and on its own screen.
- During setup and the check, the line under Otto's name on the call counts the details Otto has, out of 6.

Each headline in the Loud thing column is a `state` line. That covers First run, Add car in both forms, and the Car details form.

| Screen | Status | Shows | Loud thing | Goes to |
| --- | --- | --- | --- | --- |
| First run | #93 | Home while the garage is empty. A `state` headline, a `lead` line, and the choices at the foot. See the First run list below. | The headline | Call Otto to Set up by call. Chat with Otto to Set up by chat. Open the garage to Garage. Settings icon to Settings. |
| Set up by chat | #93 | Top bar with a back arrow, title "Otto", a `label` "Setting up your first car", and a Call icon button. A chat transcript, quick replies, and a message field with the send key. Steps below. | The newest line from Otto | Back to Home. Call icon switches to Set up by call. The last reply "Open" and the car's name goes to Car. |
| Set up by call | #93 | The call screen. The sub line says "Setting up your first car" until the car exists, then the car's name and "N of 6 details". Steps below. | The state word | As Call. |
| Add car, found by scan | #93 | Car details form with the sub line "Found by scan", the found details, and the details still needed. See the Add car list below. | The headline | Back to the screen it came from. Text button to Add car, by hand. Add car to Car, with the toast "Car added". |
| Add car, by hand | #93 | Car details form with the sub line "Added by hand" and the `state` headline "Add a car". It shows a first field "VIN, optional", with 17 characters of capitals and digits, and then every detail field. The text button says "Read the VIN from the car". | The headline | As above. The text button goes to Add car, found by scan. |
| Car details form | #93 | The car's details as fields. See the Car details form list below. | The headline | Back to the screen it came from. Save to Car, with the toast "Details saved". |
| Missing details marker | #93 | See the component. It appears on Home, Garage, and Car. | None. It is a marker. | Car details form |
| Call-start check | #93 | The call screen. One ring, the recorded pickup, then a first question that begins "Before we start" in place of the greeting. One question each turn. Each answer is acknowledged and the next question follows. The last step says "That's all I need" and asks what is wrong with the car. The sub line counts "N of 6 details", except when only the old odometer is asked. | The state word | As Call. |

**First run** shows these.

- A top bar with the `label` "Otto · your mechanic" in `muted` at the left and a Settings icon button at the right.
- The `state` headline "Set up your first car".
- Under it, a `lead` line in `muted`: "Otto asks what he needs to know about your car and saves your answers."
- At the foot, top to bottom: a `label` "Do it with Otto", the wide green "Call Otto", the transcript notice, the wide outlined "Chat with Otto", and the text button "Open the garage".
- The transcript notice sits under "Call Otto", as one `small` line in `muted`: "Otto keeps a text transcript of your calls to get better. No audio. Turn it off in Settings." Kevin ruled this on 2026-12-12 in #93. Otto does not say it in the call.
- "Open the garage" goes to Garage, where the user can add a car by hand or scan one.

**Add car, found by scan** shows these.

- The title "New car", the sub line "Found by scan", the `state` headline "New car found", and a `body` line.
- A Found section that lists the VIN, "Read from the car", and the year, "From the VIN". The right of the section head says "Not asked".
- An "Otto still needs" section with a field for each detail the scan did not give.
- The optional name field.
- The text button "Not this car? Add one by hand".
- At the foot, the solid "Add car".

**Car details form** shows these.

- The title "Car details", the car's name as the sub line, and a `state` headline that says "N details missing", or "All details known".
- A section titled "Otto still needs", or "What you told Otto" when nothing is missing, with a field for each detail. The right of the section head says "Leave any empty".
- An optional name field with the help line "What you call the car. Otto uses it on calls."
- At the foot, the solid "Save".

The form uses these detail fields.

| Field | Input | Help line |
| --- | --- | --- |
| VIN, optional (by hand only) | 17 capitals and digits | "17 characters, on the door jamb or under the windscreen. Otto fills in what the VIN gives." |
| Make | Text | "Who built it. For example, Subaru." |
| Model | Text | "For example, Outback." |
| Year | Number | "The model year." |
| Engine | Text | "For example, 2.5 L. It is on the engine cover or in the handbook." |
| Fuel type | Four-part choice, Petrol, Diesel, Hybrid, Electric | none |
| Odometer | Number with the unit "mi" | "This car does not report its odometer." Shown for a car that does not report it. |
| Name, optional | Text up to 24 characters | "What you call the car. Otto uses it on calls." |

Set up by chat steps. Each step adds one Otto line and the user's reply, and the replies sit above the field.

| Step | What Otto does | Replies |
| --- | --- | --- |
| Plug in the adapter | Asks the user to plug the adapter into the port under the dash and turn the ignition on. | "It's plugged in", "Where is the port?", "I have no adapter yet" |
| Reading the VIN | An adapter line, "Connected to" and the adapter's name, "Reading the VIN." The Thinking sweep runs under it. | none |
| Asks make and model | A found card with the VIN and the year, and the line "Not in the VIN" with what is missing. Then the question. | "Skip for now". The field hint is "Make and model". |
| Asks engine and fuel | Acknowledges the answer and asks for the engine. | Offers the likely engines and "Not sure" |
| Asks the odometer | Says the car does not report its odometer and asks what it shows. | "Skip for now". The field hint is "Odometer, in miles". |
| Asks a name | Acknowledges the miles and asks what to call the car. | "Skip", and a reply that uses the year, make, and model as the name. The field hint is "A name". |
| Set up | Confirms the car with its details and says to call when something feels off. | The solid reply "Open" and the car's name |

Set up by call has the same steps in speech, in this order. Ringing, Recorded pickup, Plug in the adapter, Listening, Reading the VIN (Thinking), Asks make and model, Asks engine and fuel, Asks the odometer, Asks a name, Set up. Each Otto line shows as it is spoken.

The reply "Skip for now" leaves a detail empty and shows the toast "A skipped detail stays empty. Otto asks again on the next call."

### Maintenance, logbook, and share (CP3)

| Screen | Status | Shows | Loud thing | Goes to |
| --- | --- | --- | --- | --- |
| Maintenance | CP3 | The summary, the odometer, the upcoming service checklist, and three rows. See the Maintenance list below. | The summary | Back to Car. Tick opens the Log sheet. Update and the banner open the Odometer sheet. Rows go to Logbook, Service intervals, and Share logbook. |
| Log sheet | CP3 | A sheet with the date, the mileage, a receipt photo, and a note. See the Log sheet list below. | The item name | Save closes the sheet, ticks the item, adds a logbook entry, and shows "Saved to the logbook". |
| Odometer sheet | CP3 | A sheet. A `label` "Odometer". The title "What does the odometer show?" A `body` line that says why Otto asks. A large field in `figure`, the unit "mi", and the line "Last reading" with the miles and where it came from. The foot holds "Not now" and "Save". | The title | Save closes the sheet and shows "Odometer saved". |
| Logbook | CP3 | Title "Logbook" with the car's name. A line with the count and "newest first", and a Share button. A row for each entry with the date in `label`, the item in `heading`, and the mileage in `code` with its case kept. At the right a receipt thumbnail, or the `label` "No receipt". The empty line is "No entries yet. Tick a service item when it is done, and it lands here." | The title | Back to Maintenance. Share to Share logbook. A row to Logbook entry. |
| Logbook entry | CP3 | Title is the item's name, with the car's name. Two gauges, Date and Mileage, in `title`. A Note section, or "No note." A Receipt section with the photo, or "No receipt photo." and a button "Add a receipt photo". An "Edit entry" button. | The title | Back to Logbook. |
| Service intervals | CP3 | Title "Service intervals" with the car's name. The line "An item comes due at the distance or the time, whichever comes first. Leave one empty to use only the other." A section for each item with its name in `label`, and two fields, "Every" in miles and "Or every" in months. The foot holds the solid "Save intervals". | The title | Back to Maintenance. Save returns to Maintenance with "Intervals saved". |
| Share logbook | CP3 | The format, what the buyer sees, and a preview. See the Share logbook list below. | The title | Back to the screen it came from, Maintenance or Logbook. |

**Maintenance** shows these.

- The title "Maintenance" with the car's name.
- A summary in `state`: "N overdue, N due", "Nothing due", or "No records yet". It is in `fault` when something is due.
- Under it a `body` line, "Next:" with the item and when it is due.
- An Odometer section with the reading in `title`, a line saying where it came from, and an Update button, or a banner when the reading is old.
- An Upcoming service section with "Tick when done" and a checklist row for each item.
- Three rows: Logbook, Service intervals, and Share logbook.

**Log sheet** shows these.

- A sheet titled with the item. It has a `label` "Log service" and a close icon button.
- A Date field that starts on today, with the help "Starts on today. Change it if the work was done earlier."
- A Mileage field with the unit "mi".
- An optional receipt photo with the buttons "Take a photo" and "Choose a photo", or a thumbnail and a Remove button.
- An optional note with the placeholder "Oil grade, parts, who did the work".
- At the foot, Cancel and "Save to logbook".

**Share logbook** shows these.

- The title "Share logbook" with the car's name.
- The line "For a buyer. They can read the logbook, and they cannot change it."
- A Format section with a two-part choice, "Read-only link" and "PDF".
- A "Show to the buyer" section with three switch rows: VIN, Receipt photos with the help "A receipt can show your name and address", and Notes with the help "What you wrote on each entry".
- A "What the buyer sees" section with the shared page. It holds the label "Service logbook · read only", the car's model, "VIN not shown" or the VIN, a line with the miles, the entry count and the share date, up to three entries, and "and N more entries".
- At the foot, the solid "Create read-only link" or "Make PDF".

A tick on a checklist row opens the Log sheet. It does not tick the box at once. The box ticks when the user saves.

A checklist row shows these tags. Overdue and Due carry amber. Soon is neutral. An item on track shows no tag.

Due lines. Overdue shows the miles over. Due shows a date and how many days away. Other lines show "In" the miles "or by" a date. An item with no record shows "No record yet" and the line "Tick it when it is next done".

#### The maintenance log slice (#154)

Issue #154 builds the first slice of this section: the log, Otto filling it on a call, and the Car screen showing it. The Maintenance screen, the Log sheet, intervals, and sharing are not built yet. Until intervals exist, the Car screen's Maintenance section lists the log entries, newest first, instead of the first three open items. Each row follows the Logbook row: the date in `label`, the item in `heading`, and the mileage in `code`. A row has no receipt column, because the slice keeps no receipts.

The spec gives no copy for these. Each one is a proposal for Kevin.

| Key | Text |
| --- | --- |
| `maintenance_empty` | "No entries yet. Tell Otto on a call when a service is done, and it lands here." |
| `maintenance_about` | "About %1$s", with a month and year, for an entry told as "about N months ago" |
| `service_oil_change` | "Oil change" |
| `service_tire_rotation` | "Tire rotation" |
| `service_brake_pads` | "Brake pads" |
| `delete_car_body` | "Its scans, code history, and maintenance log are deleted too." It was "Its scans and code history are deleted too." |

Otto's quick check offer is a proposal too. The instructions give it as an example, so the model may vary it: "I can start your maintenance log with a few quick questions. It takes a minute. Want to?"

## 5. Contrast and theme

### Contrast

The standard is WCAG 2.1 AA. Text needs 4.5 to 1. The edge of a control needs 3 to 1. Every text pair clears 4.5, so no pair leans on the large-text allowance. Ratios are cut to two decimals and never rounded up. The prototype's build script worked them out from the colour table and stopped if one failed.

| Pair | Used for | Needs | Dark | Light |
| --- | --- | --- | --- | --- |
| `ink` on `page` | Body text, titles, numerals, lit ticks, focus ring | 4.5 | 17.12 | 16.73 |
| `ink` on `card` | Text on a sheet | 4.5 | 15.85 | 18.77 |
| `ink` on `callPage` | Otto's lines and the state word on a call | 4.5 | 18.86 | 18.77 |
| `muted` on `page` | Secondary text, labels, placeholders | 4.5 | 8.58 | 7.88 |
| `muted` on `card` | Secondary text and placeholders on a sheet | 4.5 | 7.94 | 8.84 |
| `muted` on `callPage` | The user's lines and key labels on a call | 4.5 | 9.45 | 8.84 |
| `fault` on `page` | Fault text, Due and Stored tags, engine icon | 4.5 | 9.34 | 6.06 |
| `fault` on `card` | Fault text on a sheet | 4.5 | 8.64 | 6.80 |
| `onWarning` on `warning` | Overdue tag text on the amber fill | 4.5 | 9.23 | 9.23 |
| `onInk` on `ink` | Solid button, selected key, ticked box, toast | 4.5 | 17.12 | 18.77 |
| `ink` on `key` | Icon on a call key | 4.5 | 14.89 | 18.77 |
| `onCall` on `call` | Call key icon, wide call button, call bar | 4.5 | 4.60 | 4.60 |
| `onHangUp` on `hangUp` | Hang-up icon | 4.5 | 5.45 | 5.45 |
| `onPaper` on `paper` | Shared logbook text | 4.5 | 18.77 | 18.77 |
| `paperMuted` on `paper` | Shared logbook secondary text | 4.5 | 8.84 | 8.84 |
| `line` on `page` | Field, tick box, switch, outlined button boundary | 3.0 | 4.49 | 4.40 |
| `line` on `card` | The same boundaries on a sheet | 3.0 | 4.16 | 4.94 |
| `line` on `callPage` | Message field on a call | 3.0 | 4.95 | 4.94 |
| `bezel` on `callPage` | Call key ring | 3.0 | 4.95 | 18.77 |
| `call` on `page` | Call key against the page | 3.0 | 4.13 | 4.10 |
| `call` on `callPage` | Call green against the call screen | 3.0 | 4.55 | 4.60 |
| `hangUp` on `callPage` | Hang-up key against the call screen | 3.0 | 3.84 | 5.45 |
| `warningEdge` on `page` | Edge of the amber fill against the page | 3.0 | 9.34 | 6.06 |
| `warningEdge` on `card` | Edge of the amber fill on a sheet | 3.0 | 8.64 | 6.80 |

Unlit ticks come in two kinds, and only one passes 3 to 1.

| Unlit tick | How it is drawn | On | Dark | Light |
| --- | --- | --- | --- | --- |
| Tick bar | `tickOff` fill and 1 dp `tickOffEdge` outline, at 100% opacity | `page` | 1.42 | 3.51 |
| Call meter | `ink` fill at 16% opacity, no outline | `callPage` | 1.40 | 1.41 |

- A tick bar sits on `page` only. In light its outline `#7A8188` is 3.51 to 1, so it passes 3 to 1.
- In dark, the `tickOff` fill `#2A3036` is 1.42 to 1 on the page. It is below 3 to 1.
- The call meter's resting unlit tick is `ink` at 16% over `callPage`. That is `#272727` on black in dark and `#D9D9D9` on white in light. Both are below 3 to 1.
- A tick below 3 to 1 is decorative. A number or a word always carries the state. Under the call meter that is the state word. Beside a tick bar it is the count, the figure, or the due line.

These items are not held to 3 to 1.

- The `quiet` and `ruleStrong` rules, the dark unlit tick bar, and the unlit call meter in both themes. They decorate. A number or a word beside them carries the value.
- A disabled button. WCAG exempts it. It uses `line` text on a `quiet` border, so it reads as off in both themes.
- The bright amber fill in light, which is a fill and not a boundary. It is 1.81 to 1 against the light page. Its `warningEdge` keyline and its `onWarning` label carry it, and both pass.

### Theme setting

Settings has an Appearance section with three radio rows. Exactly one is on. The selected row shows a 28 dp check at the right. The first line of a row is `heading` and the second is `small` in `muted`.

| Option | Second line | Palette |
| --- | --- | --- |
| Follow system | "Uses the dark or light setting of your phone" | Dark when the phone is dark, light otherwise |
| Dark | "A backlit cluster, for night and the garage" | Dark |
| Light | "A printed gauge face, for daylight" | Light |

- The choice applies to every screen at once, including sheets and the call screen.
- Both palettes are fixed values. Section 2 lists them.
- Persist the choice.
- Which option a new install starts on is not decided. See section 6.

## 6. Not decided

The prototype shows a value for each of these so the screens are complete. Each one is a proposal. Kevin owns each one. Do not treat any of them as settled, and ask him before you do. See [the open decisions](../open-decisions.md).

- Which appearance option a new install starts on. The prototype starts on Dark.
- When an item turns Soon. The sample data uses 1,000 mi or 30 days.
- The starting service intervals, and where they come from.
- Which share switches start on. The prototype starts with the VIN off, and receipts and notes on.
- Units. The prototype uses miles.
- First run, which choice sits first. The prototype puts Call Otto first in green, and Chat with Otto second as an outline.
- First run, whether Add a car by hand is offered there.
- Whether a detail found from the VIN can be corrected by hand. The prototype shows it read-only.
- The fuel type list. The prototype shows Petrol, Diesel, Hybrid, and Electric.
- What a car is called before it has a name or a make. The prototype says "New car".
- What the maintenance list says for a car with no service record. The prototype says "No records yet".

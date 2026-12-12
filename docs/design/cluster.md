# Cluster design spec

This page is the design spec for Otto's Compose build. It holds every rule, token, component, and screen of the Cluster style, in dark and light. Kevin signed it off on 2026-12-12 as round 3 of the design work. See the rulings on [issue #68](https://github.com/kevinmyo-code/carwiz/issues/68).

The clickable prototype is Kevin's private artifact: [Otto round 3 Cluster](https://claude.ai/artifact/EXJPjSd5TRHMQj5aJAVYpt). Only Kevin can open it. Its source is on his laptop, not in this repository. A cloud session builds from this page alone.

Sizes are dp and type is sp. Compose names follow `OttoColors`, `OttoType`, and `OttoShapes` in `androidApp/src/main/kotlin/app/otto/theme/OttoStyle.kt`. The Status column says how a token compares with that file.

| Status | Meaning |
| --- | --- |
| Kept | The name exists in `OttoStyle.kt`. Its value may still change. |
| Changed | The name exists and its role or value changes. |
| New | The name does not exist yet. Add it. |
| Removed | Delete it. |

All sample data in the prototype is made up. This page uses none. Strings in quotes are the proposed copy.

## 1. Rules

### One loud thing per screen

Each screen has one element that is larger than everything else. The rest of the screen stays quiet.

- The loud element is set in `state` (44 sp). On Home it is the 104 dp call key with Otto's name in `display` (48 sp) above it.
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
- Dark mode uses one amber, `#F5A524`, for text and fills.

Green and red keep one value in both themes.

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
- `display`, `state`, `code`, and `label` set their text in capitals. The string is upper-cased by the screen, because Compose has no text-transform. Mileage in a code-style line is the exception and keeps its case.
- Never use a colour name as the only cue for a status. Always write the word.

## 2. Tokens

### Colour

Every value changes from `OttoStyle.kt`, including the kept names. `info` and `onInfo` go away. A pending code uses the neutral tag. In Compose, prefix each hex with `0xFF`.

| Compose name | Status | Role | Dark | Light |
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
| `tickOff` | New | Unlit tick fill | `#2A3036` | none (transparent) |
| `tickOffEdge` | New | Unlit tick outline | `#2A3036` | `#7A8188` |
| `fault` | New | Amber text, icons, and outlines for a fault | `#F5A524` | `#8A4B00` |
| `warning` | Changed | Amber fill, large areas only. Overdue tag, overdue ticks | `#F5A524` | `#F5A524` |
| `onWarning` | Changed | Text on the amber fill | `#14110A` | `#14110A` |
| `warningEdge` | New | Keyline round the amber fill | `#F5A524` | `#8A4B00` |
| `key` | New | Call key disc | `#1B1F23` | `#FFFFFF` |
| `call` | New | Call key, wide call button, call bar | `#1A7F45` | `#1A7F45` |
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

The table below says how light differs from dark.

| Part | Dark, a backlit cluster | Light, a printed gauge face |
| --- | --- | --- |
| Page | Graphite `#0E1012` | Matte grey-white `#F1F2F2` |
| Call screen | Black | White |
| Rules | Dim, so nothing glares at night. Sections `#3D454D`, rows `#2A3036` | Section rules print in ink `#101214`. Row rules stay pale, `#D0D4D7` |
| Ticks | Lit ticks glow white. Unlit ticks are a dim fill. | Lit ticks are solid ink. Unlit ticks are a hollow outline. |
| Call keys | Graphite disc with a grey ring. Selected turns white. | White disc with an ink ring. Selected turns ink. |
| Solid button | White with dark text | Ink with white text |
| Amber | One amber for text and fills | Dark amber for text, bright amber for fills with a keyline |
| Sheet | Lighter graphite with a grey top rule | White with an ink top rule |

### Type

Barlow Condensed in 500, 600, and 700. Barlow Semi Condensed in 400, 500, and 600. Both families are under the SIL Open Font License 1.1. Ship the licence text with the font files and list it in the app's licences. The prototype falls back to Arial Narrow, then the system sans-serif. Turn on tabular and lining numerals for every style.

Tracking is in em and line height is in sp.

| Compose name | Status | Font | Size | Weight | Tracking | Line | Case | Used for |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `display` | New | Barlow Condensed | 48 | 700 | 0.04 | 48 | Caps | Otto's name on Home |
| `state` | New | Barlow Condensed | 44 | 700 | 0.01 | 46 | Caps | The one loud line. Car health, call state, maintenance summary, screen headline |
| `figure` | Changed | Barlow Condensed | 40 | 600 | 0 | 40 | As typed | Gauge numerals, odometer entry |
| `title` | Changed | Barlow Condensed | 28 | 700 | 0 | 32 | Sentence | Screen titles, sheet titles |
| `speech` | New | Barlow Condensed | 22 | 500 | 0 | 30 | Sentence | Otto's lines in a call and in a transcript |
| `code` | Changed | Barlow Condensed | 20 | 700 | 0.03 | 24 | Caps | Trouble codes, the health word in a row, mileage |
| `heading` | Changed | Barlow Semi Condensed | 18 | 600 | 0 | 24 | Sentence | Row titles |
| `button` | New | Barlow Semi Condensed | 18 | 600 | 0.01 | 24 | Sentence | Button text |
| `lead` | New | Barlow Semi Condensed | 18 | 400 | 0 | 26 | Sentence | The user's lines, sheet intros, field text |
| `body` | Changed | Barlow Semi Condensed | 16 | 400 | 0 | 24 | Sentence | Body text |
| `strong` | Changed | Barlow Semi Condensed | 16 | 600 | 0 | 24 | Sentence | Emphasis, call bar, segmented buttons |
| `small` | Changed | Barlow Semi Condensed | 14 | 500 | 0 | 20 | Sentence | Secondary lines, call key labels |
| `label` | Changed | Barlow Condensed | 14 | 600 | 0.08 | 16 | Caps | Labels, tags, section heads |

Today's `code` uses `FontFamily.Monospace`. The new `code` uses Barlow Condensed. Call key labels use `small` at 14 sp with an 18 sp line.

### Shape and stroke

| Token | Compose name | Status | Value | Used for |
| --- | --- | --- | --- | --- |
| Surface | `card`, `tile` | Changed | 0 dp | Screens, sections, sheets, the call bar, ticks, the shared page |
| Control | `field`, `tag`, and `button` in place of `pill` | Changed | 2 dp | Buttons, fields, tags, tick boxes, switches, thumbnails, the menu, the toast |
| Key | `key` | New | Circle | The call keys, the hang-up key, the send key, the Home call key, and nothing else |
| Rule | none | New | 1 dp | Section rules, row dividers, unlit tick outlines, thumbnail borders |
| Control stroke | none | New | 1.5 dp | Fields, tick boxes, switches, outlined buttons, tags, the call key ring |
| Sheet rule | none | New | 2 dp | The top edge of a sheet |
| Focus ring | none | New | 3 dp wide, 3 dp off | Keyboard focus, in `ink` |

Delete `pill`. Add `button` and `key` to `OttoShapes`.

### Spacing

| Step | Used for |
| --- | --- |
| 2 dp | Lines of one text block |
| 4 dp | Label to value, lines in a checklist row |
| 8 dp | Icon to text, label to field, a key to its label |
| 12 dp | Section rule to content, between buttons, row padding |
| 16 dp | Screen gutter, sheet padding, between blocks in a sheet, between rows of call keys |
| 24 dp | Between sections, under the last block of a screen |
| 32 dp | Otto's status line to the Home call key |

### Touch targets and sizes

| Part | Size |
| --- | --- |
| Smallest touch target | 48 x 48 dp |
| Call key | 64 dp, icon 26 dp |
| Hang-up key | 76 dp, icon 32 dp |
| Home call key | 104 dp, icon 44 dp |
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
| Missing details row | 56 dp at least, full width |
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
| Toast | 16 dp from each side, 24 dp from the bottom. 16 dp padding, `ink` fill, `onInk` `strong` text, centred. Gone after 2.6 s. |
| Thumbnail | 56 x 56 dp, 1 dp `line` border, 2 dp radius, white fill |
| Call photo | 168 x 112 dp, 1 dp `line` border, 2 dp radius |
| Log entry photo | Full width, height from the aspect ratio, 1 dp `line` border |
| Banner | 1.5 dp `line` border, 2 dp radius, 16 dp padding, 12 dp between lines |
| Found card | 1.5 dp `line` border, 2 dp radius, 12 dp side padding, 4 dp above and below |
| First-run step row | 10 dp vertical padding, a 16 dp wide number in `code`, 12 dp gap, 1 dp `quiet` rule on top |
| Gauge row | Three equal columns. Columns after the first have a 12 dp left padding and a 1 dp `ruleStrong` rule on the left. |
| Call meter | 24 ticks, each 12 dp high, 3 dp apart, 3 dp side padding |
| Call lamp | 10 x 10 dp square in the text colour |

### Icons

All icons are outlined on a 24 x 24 grid. Stroke is 2 dp, with square caps and miter joins. The phone glyphs use butt caps and round joins. Icons take the text colour of their row. The sizes in the touch table above apply.

| Icon | Path data (24 x 24) |
| --- | --- |
| Chevron right | `M9 18l6-6-6-6` |
| Back arrow | `M15 18l-6-6 6-6` |
| Chevron down | `M6 9l6 6 6-6` |
| Check | `M20 6 9 17l-5-5`. Stroke 2.5. In a tick box at 20 dp, stroke 3. |
| Close | `M6 6l12 12M18 6 6 18` |
| Settings | `M4 7h8M18 7h2M4 17h2M12 17h8` and `M12 4h4v6h-4zM6 14h4v6H6z` |
| Past calls | `M4 6h16M4 12h16M4 18h10` |
| Engine | `M5 10h3l2-2h5l2 3h2v-1h2v7h-2v-1h-2v2H9l-2-2H5z` and `M10 5h5M12.5 5v3M5 13H2.5M2.5 11v4` |
| Phone | `M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2`. The hang-up icon is this glyph turned 135 degrees. |
| Speaker | `M11 5 6 9H2v6h4l5 4V5z` and `M15.5 8.5a5 5 0 0 1 0 7` and `M19 5a10 10 0 0 1 0 14` |
| Earpiece | `M6 8.5a6 6 0 1 1 12 0c0 3.5-3 4.5-3 7a3.5 3.5 0 0 1-7 0` and `M9.5 9a2.5 2.5 0 0 1 5 0` |
| Chat | `M4 4h16v12H9l-5 4z` |
| Camera | `M2 7h5l2-3h6l2 3h5v13H2z` and a circle at 12, 13 with radius 4 |
| Home | `M3 11 12 3l9 8v10h-6v-6H9v6H3z` |
| Send | `M12 20V5M5 12l7-7 7 7` |

Engine and check icons on a car carry the health tone. The engine icon takes `fault`. The check takes `ink`.

### Motion on a call

The state word changes. A 24-tick meter under it moves. Ticks lean 14 degrees to the right. An unlit tick sits at 16% opacity and a lit tick at 100%.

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

## 3. Components

| Component | Size | Shape | Colour | Type | States |
| --- | --- | --- | --- | --- | --- |
| Call key | 64 dp disc. Hang-up 76 dp. Home call key 104 dp. The label sits 8 dp below. 3 columns, 16 dp between rows. | Circle. A 1.5 dp `bezel` ring inside the edge. No ring on green or red. | The disc is `key` and the icon is `ink`. Hang-up is `hangUp` with `onHangUp`. The Home key is `call` with `onCall`. | `small` in `muted` | A selected key has an `ink` disc, an `onInk` icon, and no ring. Speaker, Earpiece, and Chat only select, and only one is on. Photo opens the menu. Hang up and App act. |
| Checklist row | Tick target 48 x 48 dp with a 28 dp box, 10 dp left of the gutter. 4 dp between lines. A 12-tick bar under the text. | The box is 2 dp with a 1.5 dp `line` stroke. The row divider is 1 dp `quiet`. | Title `ink`. Due line `fault` for Due and Overdue, else `muted`. | `heading`, `strong`, `small` | Ticking opens the log sheet. A ticked row has an `ink` box, an `onInk` check, and no tag, and its due line says when it was done. A ticked row tapped again shows the toast "Logged today. Edit it in the logbook." |
| Status tag | 24 dp high, 8 dp side padding | 2 dp, 1.5 dp border | Overdue uses a `warning` fill, `onWarning` text, and a `warningEdge` border. Due, Stored, and Permanent use `fault` text and border. Soon, Pending, and Selected use `ink` text and a `line` border. Permanent has no screen in the prototype. | `label` | Not a control. |
| Sheet | Full width. Up to 94% of the screen height, then it scrolls. 16 dp padding, 16 dp between blocks. Two 52 dp buttons at the foot, 12 dp apart, equal width. | 0 dp. A 2 dp `bezel` rule on top. | `card` over `scrim` | `label`, `title` | Rises in 200 ms. Closes on the X, Cancel, or back. Save stays off until a mileage is typed. |
| Call bar | 56 dp high, full width, 16 dp side padding, 12 dp between parts. It sits above every screen but the call. | 0 dp. A 10 dp square lamp. | `call` fill, `onCall` text | `strong`, `small` | Shows "On a call with Otto. Tap to return", then the state word and the call time. A tap returns to the call. |
| Tick bar | Ticks 8 dp high, 3 dp apart, leaning 14 degrees. 12 dp high in the call meter. | 0 dp | Lit `ink`. Unlit `tickOff` with a 1 dp `tickOffEdge` outline. Overdue `warning` with `warningEdge`. | none | It always sits beside a number or a word that says the same thing. |
| Switch row | 56 dp row. Track 52 x 30 dp, thumb 21 dp, 3 dp inset. The word On or Off sits left of the track. | 2 dp, 1.5 dp `line` | On, the track is `ink` and the thumb is `onInk`. Off, the thumb is `line`. | `heading`, `label` | The whole row is the target. On or Off is written beside the track. The word is `muted` when off and `ink` when on. |
| Button | 52 dp high. The wide call button is 64 dp. | 2 dp. Outlined, 1.5 dp `line`. | A solid button is `ink` with `onInk`. The wide call button is `call` with `onCall`. | `button` | A disabled button has a `quiet` border, `line` text, and no fill. Chat with Otto on first run is the wide button with no fill, `ink` text, and a 1.5 dp `line` edge. A text button is 48 dp high, underlined 4 dp off, in `strong`. |
| Segmented choice | 52 dp high. Two or four equal parts. | 2 dp outside, 1.5 dp `line`. Parts split by a 1.5 dp `line` rule. | The selected part has an `ink` fill and `onInk` text. The others have `ink` text. | `strong` | One part selected. In the fuel type choice, a second tap on the selected part clears it. |
| Field | 56 dp high. A `label` above, 8 dp gap. A unit word in `heading` and `muted` sits to the right when the field has one. | 2 dp, 1.5 dp `line`. 16 dp side padding. | Transparent fill, `ink` text, `muted` placeholder | 18 sp, weight 400, 24 sp line. That is `lead` with a 24 sp line. | A help line in `small` and `muted` can sit below. The odometer field uses `figure`. |
| Found row | 56 dp at least. A 24 dp check, the label over the value, the source at the right. | 0 dp. Row divider 1 dp `quiet`. | Check and value `ink`. Label and source `muted`. | `label`, `heading` | Not a control. It shows a detail the VIN or the car gave, so the app does not ask for it. |
| Missing details marker | A 56 dp row, full width. A neutral tag, then the missing details in words, then a chevron. | Plain under a car card. A 2 dp box with a 1.5 dp `line` edge on the car screen. | Tag `ink` on `line`. Words `muted`. | `label`, `small` | Opens the car details form. It goes away when nothing is missing. The words list the missing details, for example "Make, model, odometer". |
| Quick reply | An outlined 52 dp button. Replies wrap above the message field, 8 dp apart. | 2 dp, 1.5 dp `line` | `ink` text. The last step uses the solid button. | `button` | A tap sends it as the user's line. A typed answer does the same. A reply that starts with "Skip" leaves the detail empty. |
| Chat line | The speaker label over the line, 16 dp between lines. The same as a transcript line. | No bubble | Otto `ink`. The user `muted`. | `label`, `speech`, `lead` | The newest line sits at the bottom. Older lines fade out at the top. |
| Banner | Full width, 16 dp padding | 2 dp, 1.5 dp `line` | `ink` text with a `muted` line and a solid button | `heading`, `small` | Asks "Is N mi still right?" when the odometer reading is old. |
| Found card | A bordered group of found rows inside a chat line | 2 dp, 1.5 dp `line` | As a found row | `label`, `heading` | Not a control. |
| Menu | See the sizes table | 2 dp, 1.5 dp `line` | `card` fill, `ink` text | `strong` | Opens above the Photo key. A row sends a photo and closes the menu. |
| Toast | See the sizes table | 2 dp | `ink` fill, `onInk` text | `strong` | Announces itself as a status. Gone after 2.6 s. |
| Shared page | Full width. 16 dp padding, 8 dp between lines. | 0 dp, 1 dp `line` border | `paper` fill, `onPaper` text, `paperMuted` secondary text, `paperRule` rules | `label`, `title`, `strong`, `small` | The same in both themes. It previews what a buyer sees. |

## 4. Screens

The prototype does not build these controls. Each one shows the toast "Not in this prototype". The doc gives no behaviour for them. They are Disconnect, Scan, Edit entry, Add a receipt photo, the quick replies that are not the sample path, "Where is the port?" among them, and Send in the call chat.

Each screen below has a status.

- **Restyle** means the screen exists in `androidApp` and gets the new style.
- **#93** means the screen belongs to [issue #93](https://github.com/kevinmyo-code/carwiz/issues/93), first run and missing details. It is not part of Checkpoint 3.
- **CP3** means Checkpoint 3 work. That is maintenance, logbook, and share.

Every screen has a back button at the left of the top bar unless noted. Back goes to the screen named in the last column.

### App

| Screen | Status | Shows | Loud thing | Goes to |
| --- | --- | --- | --- | --- |
| Home | Restyle | Top bar with the car switcher at the left and a Settings icon button at the right. Then, centred, `display` "Otto", a `label` "Your mechanic", a link line with a lamp and "Connected to" and the adapter's name, the Home call key, and a `heading` under it that says "Call Otto" or "Return to call". Then a row for the selected car, with its health icon, name, health word in `code`, and a line such as the count of codes and the last scan. Then the Missing details marker when a detail is missing. Then a Past calls row with the last call. | The Home call key. The name Otto above it is the one `display` line, so the two read as one block. Inferred from the layout. | Call key to Call. Switcher to Garage. Settings icon to Settings. Car row to Car. Marker to Car details form. Past calls row to Past calls. |
| Garage | Restyle | Title "My garage" and an Add car button. The line "Pick the car you are working on. Otto talks about the selected car." A row for each car with its name, a Selected tag, its VIN in `label`, and its health word with a lamp. A Missing details marker under a car that needs it. An Adapter section with the link line and a Disconnect button. | The title | Back to Home. A car row selects the car and goes to Car. Add car to Add car, found by scan. Marker to Car details form. |
| Car | Restyle | Title is the car's name, with its VIN in `label` and a Switch button. Then the health word in `state` with a 36 dp icon, and a `body` line under it. The boxed Missing details marker. Then three gauges, Codes, Monitors with 7 ticks, and Last scan, with `figure` numerals. Then a Codes section with a row for each code, its `code` text, its meaning in `strong`, and a tag. The empty lines are "No codes." and "Not scanned yet." Then a History section when a code has history. Then a Maintenance section (CP3). It lists the first three open items, a line with the odometer and where it came from, and a "Maintenance and logbook" button. When the odometer is not known, it says "Otto needs the odometer to work out what is due." and shows an "Add the odometer" button that opens the Car details form. Then a Scan section with the line "Plug the adapter in, turn the ignition on, then scan." and a Scan button. The foot holds a wide call button, "Call Otto about" and the car's name, or "Return to call". | The health word, such as "Engine light on", "All clear", or "Not scanned yet" | Back to Home. Switch to Garage. Wide button to Call. Marker to Car details form. Maintenance button to Maintenance. |
| Call | Restyle | See the call table below. | The state word | Back arrow and App key to Home. The call keeps running. Hang up ends the call, goes to Home, and shows the toast "Call saved to Past calls". |
| Past calls | Restyle | Title. A row for each call with `label` text of time, car, and length, and a two-line gist in `lead`. | The title | Back to Home. A row to Transcript. |
| Transcript | Restyle | Title "Call about" and the car's name, with time and length in `label`. Lines in time order, each with a `label` of speaker and call time. Otto's lines use `speech`. The user's use `lead` in `muted`. The foot holds the wide call button. | The title | Back to Past calls. Wide button to Call. |
| Settings | Restyle, new Appearance section | Title "Settings". An Appearance section with three radio rows. See section 5. | The title | Back to Home. |

### The call screen

The call screen sits on `callPage`. The call bar is hidden on it.

| Part | Spec |
| --- | --- |
| Top bar | Back arrow. Title "Otto" in `title`. Under it a `label` in `muted`, the car's name, and "N of 6 details" while setup or the call-start check counts details. The call time at the right, in `title` and `muted`. |
| State block | The state word in `state`, centred, announced as a status. The 24-tick meter under it. |
| Transcript | Fills the space between the state block and the keys. Anchored at the bottom. The newest line sits last. Each line is a `label` of "Otto" or "You", then the text. Otto's lines use `speech` in `ink`. The user's use `lead` in `muted`. A spoken line still in progress ends in the caret. A photo the user sent shows as a 168 x 112 dp image, and the line says "Photo sent to Otto". |
| Message field | Shown in Chat only mode. A 56 dp field with the placeholder "Message Otto", 8 dp gap, and a 56 dp round send key with the Send icon. |
| Keys | A grid of 3 columns and 2 rows, 16 dp between rows. Row 1 holds Speaker, Earpiece, and Chat only. Row 2 holds Photo, Hang up, and App. Photo and App sit 6 dp lower so they centre on the 76 dp hang-up key. Each key has its label 8 dp below. |
| Photo menu | Rows "Take a photo" and "Choose a photo". |

The call states in order for a normal call are Ringing, Recorded pickup (Talking, "Otto here." plays at once), Greeting (Talking, only if the model has it ready within 2.5 s), Listening, Thinking, and Answer (Talking). A photo is a Thinking step, and then an Answer follows.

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

| Screen | Status | Shows | Loud thing | Goes to |
| --- | --- | --- | --- | --- |
| First run | #93 | Shown as Home while the garage is empty. A `label` "Otto · your mechanic" and a Settings icon button. A `state` headline "Set up your first car" with a `lead` line in `muted`. Three numbered steps. They are "Plug the adapter in and turn the ignition on", "Otto reads the VIN from the car", and "Otto asks for what the VIN did not give". At the foot, a `label` "Do it with Otto", the wide green "Call Otto", the wide outlined "Chat with Otto", and the text button "Add a car by hand". | The headline | Call Otto to Set up by call. Chat with Otto to Set up by chat. Add a car by hand to Add car, by hand. Settings icon to Settings. |
| Set up by chat | #93 | Top bar with a back arrow, title "Otto", a `label` "Setting up your first car", and a Call icon button. A chat transcript, quick replies, and a message field with the send key. Steps below. | The newest line from Otto | Back to Home. Call icon switches to Set up by call. The last reply "Open" and the car's name goes to Car. |
| Set up by call | #93 | The call screen. The sub line says "Setting up your first car" until the car exists, then the car's name and "N of 6 details". Steps below. | The state word | As Call. |
| Add car, found by scan | #93 | Car details form with the title "New car", the sub line "Found by scan", the headline "New car found", and a `body` line. A Found section lists the VIN, "Read from the car", and the year, "From the VIN". The right of the section head says "Not asked". Then an Otto still needs section with a field for each detail the scan did not give. Then the optional name field. Then the text button "Not this car? Add one by hand". The foot holds the solid "Add car". | The headline | Back to the screen it came from. Text button to Add car, by hand. Add car to Car, with the toast "Car added". |
| Add car, by hand | #93 | Car details form with the sub line "Added by hand" and the headline "Add a car". It shows a first field "VIN, optional", with 17 characters of capitals and digits, and then every detail field. The text button says "Read the VIN from the car". | The headline | As above. The text button goes to Add car, found by scan. |
| Car details form | #93 | The title "Car details", the car's name as the sub line, and a headline that says "N details missing", or "All details known". A section titled "Otto still needs", or "What you told Otto" when nothing is missing, with a field for each detail. The right of the section head says "Leave any empty". An optional name field with the help line "What you call the car. Otto uses it on calls." A foot with the solid "Save". | The headline | Back to the screen it came from. Save to Car, with the toast "Details saved". |
| Missing details marker | #93 | See the component. It appears on Home, Garage, and Car. | None. It is a marker. | Car details form |
| Call-start check | #93 | The call screen. One ring, the recorded pickup, then a first question that begins "Before we start" in place of the greeting. One question each turn. Each answer is acknowledged and the next question follows. The last step says "That's all I need" and asks what is wrong with the car. The sub line counts "N of 6 details", except when only the old odometer is asked. | The state word | As Call. |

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
| Maintenance | CP3 | Title "Maintenance" with the car's name. A summary in `state`, either "N overdue, N due", "Nothing due", or "No records yet", in `fault` when something is due. Under it a `body` line, "Next:" with the item and when it is due. An Odometer section with the reading in `title`, a line saying where it came from, and an Update button, or a banner when the reading is old. An Upcoming service section with "Tick when done" and a checklist row for each item. Then three rows, Logbook, Service intervals, and Share logbook. | The summary | Back to Car. Tick opens the Log sheet. Update and the banner open the Odometer sheet. Rows go to Logbook, Service intervals, and Share logbook. |
| Log sheet | CP3 | A sheet titled with the item. A `label` "Log service" and a close icon button. A Date field that starts on today, with the help "Starts on today. Change it if the work was done earlier." A Mileage field with the unit "mi". An optional receipt photo with buttons "Take a photo" and "Choose a photo", or a thumbnail and a Remove button. An optional note with the placeholder "Oil grade, parts, who did the work". The foot holds Cancel and "Save to logbook". | The item name | Save closes the sheet, ticks the item, adds a logbook entry, and shows "Saved to the logbook". |
| Odometer sheet | CP3 | A sheet. A `label` "Odometer". The title "What does the odometer show?" A `body` line that says why Otto asks. A large field in `figure`, the unit "mi", and the line "Last reading" with the miles and where it came from. The foot holds "Not now" and "Save". | The title | Save closes the sheet and shows "Odometer saved". |
| Logbook | CP3 | Title "Logbook" with the car's name. A line with the count and "newest first", and a Share button. A row for each entry with the date in `label`, the item in `heading`, and the mileage in `code` with its case kept. At the right a receipt thumbnail, or the `label` "No receipt". The empty line is "No entries yet. Tick a service item when it is done, and it lands here." | The title | Back to Maintenance. Share to Share logbook. A row to Logbook entry. |
| Logbook entry | CP3 | Title is the item's name, with the car's name. Two gauges, Date and Mileage, in `title`. A Note section, or "No note." A Receipt section with the photo, or "No receipt photo." and a button "Add a receipt photo". An "Edit entry" button. | The title | Back to Logbook. |
| Service intervals | CP3 | Title "Service intervals" with the car's name. The line "An item comes due at the distance or the time, whichever comes first. Leave one empty to use only the other." A section for each item with its name in `label`, and two fields, "Every" in miles and "Or every" in months. The foot holds the solid "Save intervals". | The title | Back to Maintenance. Save returns to Maintenance with "Intervals saved". |
| Share logbook | CP3 | Title "Share logbook" with the car's name. The line "For a buyer. They can read the logbook, and they cannot change it." A Format section with a two-part choice, "Read-only link" and "PDF". A "Show to the buyer" section with three switch rows. They are VIN, Receipt photos with the help "A receipt can show your name and address", and Notes with the help "What you wrote on each entry". A "What the buyer sees" section with the shared page. It holds the label "Service logbook · read only", the car's model, "VIN not shown" or the VIN, a line with the miles, the entry count and the share date, up to three entries, and "and N more entries". The foot holds the solid "Create read-only link" or "Make PDF". | The title | Back to the screen it came from, Maintenance or Logbook. |

A tick on a checklist row opens the Log sheet. It does not tick the box at once. The box ticks when the user saves.

A checklist row shows these tags. Overdue and Due carry amber. Soon is neutral. An item on track shows no tag.

Due lines. Overdue shows the miles over. Due shows a date and how many days away. Other lines show "In" the miles "or by" a date. An item with no record shows "No record yet" and the line "Tick it when it is next done".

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
| `onCall` on `call` | Call key icon, wide call button, call bar | 4.5 | 5.04 | 5.04 |
| `onHangUp` on `hangUp` | Hang-up icon | 4.5 | 5.45 | 5.45 |
| `onPaper` on `paper` | Shared logbook text | 4.5 | 18.77 | 18.77 |
| `paperMuted` on `paper` | Shared logbook secondary text | 4.5 | 8.84 | 8.84 |
| `line` on `page` | Field, tick box, switch, outlined button boundary | 3.0 | 4.49 | 4.40 |
| `line` on `card` | The same boundaries on a sheet | 3.0 | 4.16 | 4.94 |
| `line` on `callPage` | Message field on a call | 3.0 | 4.95 | 4.94 |
| `bezel` on `callPage` | Call key ring | 3.0 | 4.95 | 18.77 |
| `call` on `page` | Call key against the page | 3.0 | 3.78 | 4.49 |
| `call` on `callPage` | Call green against the call screen | 3.0 | 4.16 | 5.04 |
| `hangUp` on `callPage` | Hang-up key against the call screen | 3.0 | 3.84 | 5.45 |
| `warningEdge` on `page` | Edge of the amber fill against the page | 3.0 | 9.34 | 6.06 |
| `warningEdge` on `card` | Edge of the amber fill on a sheet | 3.0 | 8.64 | 6.80 |

In light, the unlit tick outline `#7A8188` is 3.51 to 1 on the page and 3.94 to 1 on the call screen. It passes 3 to 1, and a number or a word still carries the value.

These items are not held to 3 to 1.

- The `quiet` and `ruleStrong` rules, and unlit ticks in dark. They decorate. A number or a word beside them carries the value.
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
- How long transcripts are kept, and the consent for it.
- First run, which choice sits first. The prototype puts Call Otto first in green, and Chat with Otto second as an outline.
- First run, whether Add a car by hand is offered there.
- Whether a detail found from the VIN can be corrected by hand. The prototype shows it read-only.
- The fuel type list. The prototype shows Petrol, Diesel, Hybrid, and Electric.
- What a car is called before it has a name or a make. The prototype says "New car".
- What the maintenance list says for a car with no service record. The prototype says "No records yet".

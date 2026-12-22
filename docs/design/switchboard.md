# Switchboard design spec

This page is the design spec for Otto on Android and on the iPhone. It holds every rule, token, component, and screen of the Switchboard style, in light and dark. Kevin picked Switchboard on 2026-12-18, from three prototype directions, and ruled the same day that light is the default theme. Switchboard replaces the Cluster style, which Kevin signed off on 2026-12-12. Otto's brand, Operator, stays. See Brand in section 2.

Switchboard copies one object, the telephone. A screen is a few large blocks of colour. The controls are round. The call is the largest thing on Home.

The prototype is Kevin's private artifact: [Otto redesign: three directions](https://claude.ai/artifact/P4gw2tuZ5PkMnpdm3nQAAx). Only Kevin can open it. A cloud session builds from this page alone.

Sizes are dp and type is sp on Android. The iPhone uses the same numbers in points. Compose names follow `OttoColors`, `OttoType`, and `OttoShapes` in `androidApp/src/main/kotlin/app/otto/theme/`. The iPhone holds the same names in `iosApp/Otto/Theme/`. Each table header names the class that holds its names.

All sample data in the prototype is made up. This page uses none. Strings in quotes are the copy.

## What is built

The tokens, the fonts, and the components of sections 2 and 3 are built on both apps. A screen is rebuilt in its own pull request. Until then it keeps its Cluster layout and draws it with the Switchboard tokens and components.

| Screen | Android | iPhone |
| --- | --- | --- |
| Home | Switchboard | Switchboard |
| Call | Switchboard | Switchboard |
| Car | Switchboard | Switchboard |
| Maintenance, Logbook, and Logbook entry | Switchboard | Switchboard |
| Service intervals | Switchboard | Switchboard |
| Odometer sheet | Switchboard | Switchboard |
| Share car history | Switchboard | Switchboard |
| Give to the new owner, and A car for your garage | Switchboard | Switchboard |
| Share scan | Switchboard | Switchboard |
| The Log sheet | Not built | Not built |
| Garage, First run, and Add car, by hand | Switchboard | Switchboard |
| Car details form | Switchboard | Switchboard |
| Trouble code | Switchboard | Switchboard |
| Recalls and complaints, The car's own tests, and Find a fluid leak | Switchboard | Switchboard |
| Add car, found by scan | Not built | Not built |
| Past calls, Transcript, Settings, and What Otto remembers | Switchboard | Switchboard |
| OBD adapter | Switchboard | Switchboard |
| Live data | Switchboard | Switchboard |
| Drive history | Switchboard | Switchboard |
| Health history | Switchboard | Switchboard |
| Codes, scan and clear | Switchboard | Switchboard |

Add car opens the by-hand form on both apps. It has no "Read the VIN from the car" button until the found-by-scan form is built, and a scan still adds a car through the new car sheet. The name on that sheet is optional, as it is on the form. A car added without one is "New car" until the VIN lookup names it. The Missing details marker opens the [Car details form](#first-car-and-missing-details-93).

The Car screen keeps two blocks that the Car list below leaves out, Last scan readings and About this car, under the Maintenance block. How it was built sits between them once the VIN is decoded. Its Maintenance block follows #486 below. The Log sheet of CP3 is not built, and receipts were dropped (Kevin, 2026-12-19).

How it was built (`build_card`) lists how the car left the factory, from the VIN alone. Kevin picked it on 2026-12-22. Its words are proposals that he has not signed off. Each row has a rule above it, its name in `body` and `muted` at the left, and its value in `heading` at the right. In large text a value that does not fit drops below its name. A row shows only when the VIN gives its value, in this order:

| Row | Value |
| --- | --- |
| Built in | "Dearborn, Michigan", or the city and the country outside the US and Canada |
| Engine | "3.5 L turbo V6". Without a known layout it says "2.0 L turbo 4-cylinder". |
| Power | "365 hp when new" |
| Drive | "Four-wheel drive" |
| Cab | "Crew cab" |
| Gearbox | "Automatic, 6-speed". It always shows, and says "Not in the VIN" when the VIN does not give it. |

A VIN says how a car was built. It says nothing about its owners, accidents, or repairs, so the block never does either. A decode that may be wrong still shows, because the banner that says so sits right below, in About this car.

Factory options (`sheet_card`) sits under How it was built, because a VIN never holds the options. Without a build sheet it says where to find one (`sheet_add_help`) and has the button "Add its build sheet" (`sheet_add`). The button opens a sheet with "Take a photo", "Choose a photo", and a field to paste the list. Otto then shows the options that he found, each with a button that removes it, and saves them only on Save. A sheet that names another VIN than the car's says so with the last four characters of both, and Save becomes "It is this car" (`sheet_save_anyway`). A car with a sheet lists its first four options, with the name in `body` at the left and the code in `heading` at the right, then "This is how it left the factory. Parts may have been changed since." (`sheet_as_built`) and "See all" when there are more. "Remove the build sheet" is under the full list, or in the block when it shows all of them, and asks first.

The VIN field is one part, `VinField`, on both apps. It has the text box, the help or error line, and "Scan with camera" (`vin_scan`), which a phone without a camera leaves out. The VIN from the photo goes into the box, so the owner checks it before Save. The words of the field and of Factory options are proposals that Kevin has not signed off.

About this car lists what Otto knows of the VIN, make, model, year, engine, fuel, and odometer. Each detail says at the right where it came from, "From the VIN" or "You told Otto" (`found_from_user`). A typed detail wins over the VIN, and it stays on screen while the lookup waits or fails. Under the details, the quiet button "Edit details" (`edit_details`) opens the Car details form. The line that asks for a scan or a typed VIN shows only when the car has no VIN and one of those details is missing. It opens with the car's photo (#23). With no photo it shows the tonal buttons "Take a photo", only on a phone with a camera, and "Choose a photo". With a photo it shows the photo at full width, its height from the aspect ratio, with the `field` radius, and a tonal "Remove photo" button under it. A failed save shows the toast "Couldn't save the photo. Try again.", and a failed remove shows "Couldn't remove the photo. Try again." Each app keeps one JPEG per car, 1600 px on the long edge, in the `car-photos` folder beside the garage. Deleting a car deletes its photo, and Delete my data deletes the folder. These words are proposals that Kevin has not signed off.

The VIN row comes first in About this car. It says "You typed it" (`vin_from_user`) until a scan of the car reads the same VIN, and then "From the car" (`vin_from_car`). Beside Rename, a car with no VIN has the quiet button "Type the VIN" (`vin_type`), and a typed VIN has "Change the VIN" (`vin_change`). A VIN from the car has neither, because the car itself reported it. The button opens a sheet with that title, one VIN field with the help and error lines of the Add car form, and Cancel and Save. Save works only for a VIN that no other car in the garage has. A new VIN drops what the old one gave, and Otto looks it up again. If a scan reads another VIN than the typed one, Otto offers that VIN as a new car. Correct the typed VIN first, and the next scan lands on this car. The words of the row, the buttons, and the sheet are proposals that Kevin has not signed off.

Change a row of this table in the pull request that rebuilds the screen.

## 1. Rules

### One loud thing per screen

Each screen has one element that is larger than everything else. The rest of the screen stays quiet.

- On Home the loud element is the call block, or the headline of [the car check](#the-car-check) once it has a result. On the call screen it is the state word in `hero`.
- On a screen about one car it is the health word or the summary, set in `state` inside the status block.
- A list screen has no `state` line. Its screen title in `title` is the loudest type.
- Never put two `state` lines or two `hero` lines on one screen.

### Fill, not outline

- A group of content is a block. A block is a filled shape with no edge. On `page` a block is `card`.
- Nothing that groups content has a border. That covers blocks, sections, rows, banners, chips, menus, and sheets.
- Space splits one block from the next. Inside a block, a 1 dp `quiet` rule splits the rows.
- Do not put a block inside a block. A control inside a block takes a `sunk` fill.
- A control has an edge only when it cannot be seen without one. Those controls are a field, a tick box, a radio ring, and a switch that is off. The selected car in the garage carries a ring.
- No shadows, no elevation, no gradients, and no glow.

### Colour budget

Colour is for status, for the call, and for a scan. Everything else is ink on a grey-green page and on white blocks.

| Colour | Allowed for | Never for |
| --- | --- | --- |
| Amber (`alert`, `fault`, `warning`) | A fault, or a service that needs attention | Anything else |
| Jade (`call`, `callPage`, `callKey`) | Starting a call, returning to one, and the call screen | Success, selected, or confirm states |
| Red (`hangUp`) | Hanging up | Delete, error, or cancel |
| Blue (`scan`) | The Scan codes button and the scan sweep | Links, selected states, or any other button |
| Ink and greys | Everything else | None |

Amber shows on these items only.

- The status block of a car with the engine light on.
- The engine icon and the fault line of a car row.
- The Stored and Permanent chips.
- The Due and Overdue chips, with their due lines.
- The segments of an overdue item.
- The maintenance summary when something is due or overdue.
- The code block of the Trouble code screen when the code is Stored or Permanent, and a freeze frame value outside its normal range, with its dot and its High or Low word.
- The park warning of a recall, "Don't drive it until it's fixed." or "Park it outside, away from buildings, until it's fixed."
- A failed test on The car's own tests, on its word and its value.
- The misfiring cylinder on the Trouble code screen, as on the call card.
- The Health history lanes: the stretches when a code was stored or the engine light was on, and the line under a repair whose code came back.

Amber never shows on these.

- A Pending code. It uses the neutral chip, and `line` on a Health history lane.
- The Soon chip.
- The odometer prompt.
- The Missing details marker.
- A found detail. It takes an ink check, never a green one.
- The call states.
- The Selected chip.

Amber has three values, and each has one job.

- `alert` is the fill of a status block and of the Due, Stored, and Permanent chips. Content on it is `onAlert`.
- `fault` is amber text and amber icons on `page`, `card`, and `sunk`.
- `warning` is the bright fill of the Overdue chip, of overdue segments, and of the stored and engine light marks on a Health history lane. Text on it is `onWarning`.

Jade and red keep one value in both themes.

- Jade fills the Home call block, the call pill, the call bar, and the call screen. Nothing else is jade.
- Kevin asked on 2026-12-22 for scan and clear buttons in a colour of their own, because they were hard to find. Scan codes is `scan` blue, and Clear codes beside it is the solid `ink` button.
- Red is the icon and the word of the Hang up pill, on a white pill. The pill is white on jade and says "Hang up", so a driver who cannot tell red from green still finds it.

Kevin ruled on 2026-12-13 that green is only ever a round key or the call bar. The Switchboard pick replaces that ruling with the list above. The comparison that Kevin picked from named this change.

A status reads by its word first. The fill of its block or chip is the second cue. Colour is the third.

### Shape and depth

Each radius has one job.

| Radius | Used for |
| --- | --- |
| 28 dp | A block, a status block, the Home call block, and the top corners of a sheet |
| 24 dp | A tile, a chat bubble, and a toast |
| 16 dp | A field, a menu, a found card, and a photo |
| 12 dp | A thumbnail |
| Pill | A button, a chip, a switch, the car picker, the call pill, the Hang up pill, the call bar, and a segment |
| Circle | A call key, the send key, a card dot, a tick box, a radio ring, and the lamp |

- A pill has ends that are half of its height.
- No shadows and no elevation. A fill is the boundary of a block.

The Cluster rules "No pills" and "Only call keys are round" are gone. The comparison that Kevin picked from named both changes.

### Motion on a call

- On a call only opacity changes, except for Otto's dial, which turns while he thinks. Kevin picked the turning dial on 2026-12-22, and it replaces the rule that nothing but opacity may change. Nothing else on the call page scales, blurs, glows, or changes colour.
- The call page itself grows out of the control that opened it. See Motion between screens.
- Section 2 lists each call state, its timing, and its reduced-motion static.
- With the system setting "remove animations" on, draw the static column and run no animation.
- A filler is audio only, so nothing is drawn for it. A filler is the spoken phrase Otto says while the model thinks.
- The sheet rises 200 ms and the caret breathes. Both stop under reduced motion.

### Motion everywhere

Kevin asked on 2026-12-22 for motion that is "seamless and never jarring", and picked these animations from a moving preview that day.

- Motion never holds back a tap or a result. A tap acts at once, a result shows when it is ready, and a new state takes over from wherever the running animation is.
- Nothing bounces and nothing overshoots.
- A loop runs only while something is happening, and only while its screen is on show. It costs no battery in the background or with the screen off.
- The rotary dial means Otto. No other wait uses it.
- The first frame of a screen does not animate its values. Only a change does.
- Under reduced motion every change is instant, and a loop draws its still state.
- Scrolling, typing, Hang up, and the alerts while driving never animate.
- A screen or a line that is on its way out takes no taps, and a screen reader does not see it.

### Text and numerals

- Numerals are tabular everywhere. Every style turns on `tnum`.
- All text is sentence case. No style sets capitals, and no screen upper-cases a string. A trouble code keeps the capitals it has.
- The smallest text is 13 sp.
- Never use a colour as the only cue for a status. Always write the word.

## 2. Tokens

### Colour

In Compose, prefix each hex with `0xFF`. The Cluster column says what the name was in the Cluster palette.

| `OttoColors` name | Cluster | Role | Light | Dark |
| --- | --- | --- | --- | --- |
| `page` | Kept | Page face | `#EAEFEC` | `#0B100F` |
| `card` | Kept | A block, a sheet, a tile, Otto's chat bubble | `#FFFFFF` | `#161D1B` |
| `sunk` | New | A control inside a block: a tonal button, a neutral chip, a field, a found card. The user's chat bubble | `#E4EAE7` | `#222B28` |
| `ink` | Kept | Text, icons, lit segments, solid buttons, the menu, the toast, rings, the focus ring | `#0F1513` | `#EFF4F2` |
| `onInk` | Kept | Text and icons on an `ink` fill | `#FFFFFF` | `#0B100F` |
| `muted` | Kept | Secondary text and labels | `#4A5552` | `#A2AEAA` |
| `line` | Kept | The edge of a field and of a switch that is off | `#66716D` | `#7B8783` |
| `quiet` | Kept | Row rule inside a block. Decorative | `#E1E7E4` | `#252E2B` |
| `segmentOff` | Was `tickOff` | Unlit segment, and the track of a switch that is off | `#D5DDD9` | `#2B3532` |
| `sketchEdge` | New | The edge of an engine part in a sketch | `#B3B8B6` | `#515A57` |
| `alert` | New | Amber fill of a status block and of the Due, Stored, and Permanent chips | `#FCE2A9` | `#3A2A08` |
| `onAlert` | New | Text and icons on `alert` | `#2E1E00` | `#FFDD9C` |
| `fault` | Kept | Amber text and icons | `#8A4B00` | `#F5B546` |
| `warning` | Kept | Bright amber fill. The Overdue chip, overdue segments, the misfiring cylinder, and Health history marks | `#F5A524` | `#F5A524` |
| `onWarning` | Kept | Text on `warning` | `#14110A` | `#14110A` |
| `call` | Kept | The Home call block, the call pill, the call bar | `#1E8469` | `#1E8469` |
| `onCall` | Kept | Text and icons on jade. The fill of a key that is on, and of the Hang up pill | `#FFFFFF` | `#FFFFFF` |
| `callPage` | Changed | The call screen | `#1E8469` | `#1E8469` |
| `callKey` | New | A call key and a card dot on the call screen | `#17705A` | `#17705A` |
| `hangUp` | Kept | The icon and the word of the Hang up pill | `#C92A2A` | `#C92A2A` |
| `scan` | New | The Scan codes button, and the scan sweep's bar and the part of the car it has passed | `#1D5FC4` | `#8AB8FF` |
| `onScan` | New | Text on `scan` | `#FFFFFF` | `#0B100F` |
| `scrim` | Kept | Behind a sheet | `#0F1513` at 48% | `#000000` at 64% |
| `paper` | Kept | Shared logbook page. Same in both themes | `#FFFFFF` | `#FFFFFF` |
| `onPaper` | Kept | Text on the shared page | `#101214` | `#101214` |
| `paperMuted` | Kept | Secondary text on the shared page | `#444B52` | `#444B52` |
| `paperRule` | Kept | Rules on the shared page | `#D0D4D7` | `#D0D4D7` |
| `bezel`, `ruleStrong`, `tickOffEdge`, `warningEdge`, `key`, `onHangUp` | Removed | | | |

The jade `#1E8469` is Kevin's ruling of 2026-12-13. For a driver with no green cones, the jade sits further from the fault amber than Cluster's first green did. White on the jade is 4.60 to 1.

The table below says how dark differs from light.

| Part | Light, the default | Dark |
| --- | --- | --- |
| Page | Pale grey-green | Near black, with a green cast |
| Block | White | Dark grey-green, lighter than the page |
| Status block in trouble | Pale amber with dark brown text | Dark brown with pale amber text |
| Solid button, menu, toast | Ink with white text | Near white with dark text |
| Call screen, call block, call pill | Jade with white text | The same |
| Amber text | Dark amber | Bright amber |

### Type

Red Hat Display in 700, 800, and 900. Red Hat Text in 400, 500, and 700. Red Hat Mono in 700, for trouble codes. Turn on tabular numerals for every style, with `fontFeatureSettings = "tnum"`. Red Hat Display and Red Hat Text draw proportional numerals until `tnum` is on.

The app bundles the fonts as font resources.

- Source: the Red Hat font project, github.com/RedHatOfficial/RedHatFont, tag 5.0.0, the static TrueType files in `fonts/Proportional/RedHatDisplay/ttf/`, `fonts/Proportional/RedHatText/ttf/`, and `fonts/Mono/RedHatMono/ttf/`.
- Files: seven, in `androidApp/src/main/res/font/`. They are `RedHatDisplay-Bold` (700), `-ExtraBold` (800), and `-Black` (900), `RedHatText-Regular` (400), `-Medium` (500), and `-Bold` (700), and `RedHatMono-Bold` (700). Android resource names are lower case with underscores, such as `red_hat_display_black.ttf`. The iPhone app bundles the same seven files from the same folder, and names each by its PostScript name, such as `RedHatDisplay-Black`.
- Licence: SIL Open Font License 1.1, Copyright 2021 The Red Hat Project Authors. The OFL text ships in `androidApp/src/main/assets/fonts/LICENSE-red-hat-ofl.txt`, so it is inside the APK. [The third-party notices](../../THIRD_PARTY_NOTICES.md) list the fonts.
- Barlow and Newsreader left the app with Cluster. Kevin's ruling of 2026-12-13 set Otto's lines in Newsreader. The Switchboard pick replaces it: Otto's lines are Red Hat Text in a chat bubble.

Tracking is in em and line height is in sp. `OttoType` stores tracking in sp, as the em value times the size, because Material text fields animate between styles and cannot mix em and sp.

| `OttoType` name | Cluster | Font | Size | Weight | Tracking | Line | Used for |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `hero` | New | Red Hat Display | 48 | 900 | -0.03 | 50 | "Call Otto" on Home, and the call state word |
| `figure` | Changed | Red Hat Display | 40 | 900 | -0.02 | 42 | The live gauge value, odometer entry |
| `state` | Changed | Red Hat Display | 34 | 900 | -0.02 | 38 | The one loud line of a car screen. Car health, maintenance summary, screen headline |
| `title` | Changed | Red Hat Display | 30 | 800 | -0.02 | 34 | Screen titles, sheet titles, the odometer reading |
| `subtitle` | New | Red Hat Display | 22 | 800 | -0.01 | 28 | A stat value, a car's name in its block, a tile's value, the call pill, the Hang up pill |
| `heading` | Changed | Red Hat Display | 17 | 700 | 0 | 23 | Row titles, the car picker, menu rows |
| `button` | Changed | Red Hat Display | 16 | 700 | 0 | 22 | Button text |
| `label` | Changed | Red Hat Display | 14 | 700 | 0 | 20 | Block heads, chips, field labels |
| `code` | Changed | Red Hat Mono | 19 | 700 | 0 | 24 | Trouble codes, mileage in a logbook row |
| `speech` | Changed | Red Hat Text | 16 | 500 | 0 | 23 | Otto's lines in a call and in a transcript |
| `lead` | Changed | Red Hat Text | 16 | 400 | 0 | 23 | The user's lines, sheet intros, field text |
| `body` | Changed | Red Hat Text | 15 | 400 | 0 | 22 | Body text |
| `strong` | Changed | Red Hat Text | 15 | 700 | 0 | 22 | Emphasis, a code's meaning, the call bar, the toast |
| `small` | Changed | Red Hat Text | 13 | 500 | 0 | 18 | Secondary lines, stat labels, call key labels |

Every style is sentence case. A style takes the colour of its place: `ink` by default, `muted` for a block head and for a secondary line.

One component needs a size that no token has. It is an override, not a token. Copy the token and set the size and the line.

| Where | Token | Override |
| --- | --- | --- |
| The code on a trouble code card | `code` | 40 sp on a 44 sp line |
| The Miles, Cost, and code cells of the logbook table, and the VIN in About this car | `code` | 15 sp on a 22 sp line |

### Large text

Android scales all text with the phone's font size setting. When the screen is less than 280 dp wide for each 1.0 of that setting, two things no longer fit side by side, and these layouts change. A 360 dp phone reaches this point just above 1.28.

- Tiles stack in one column on Home, Live data, and Logbook entry.
- The two fields of a service interval stack.
- A segmented choice stacks its parts in a `sunk` block with the `card` corners.
- The Disconnect button drops below the adapter line, and the "Selected" chip drops below the car's name.

At any size, a block's note drops below its head, and a code's tags drop below the code, when both do not fit on one line. A readiness state keeps its line, and the monitor's name wraps. A Home tile's name shrinks to stay on one line. The call key labels stop growing at 1.2 times, so that all five stay one size. `pairsFit` in `LargeText.kt` holds the rule.

### Shape and stroke

| Token | `OttoShapes` name | Value | Used for |
| --- | --- | --- | --- |
| Block | `card`, `banner` | 28 dp | Blocks, status blocks, the Home call block, banners. A sheet rounds its top corners only. |
| Tile | `tile` | 24 dp | Tiles, chat bubbles, the toast. A chat bubble has one 6 dp corner. See the Chat line component. |
| Field | `field` | 16 dp | Fields, menus, found cards, photos |
| Thumbnail | `thumbnail` | 12 dp | Thumbnails |
| Pill | `button`, `tag` | Half of the height | Buttons, chips, switches, the car picker, the call pill, the Hang up pill, the call bar, segments |
| Key | `key` | Circle | Call keys, the send key, card dots, tick boxes, radio rings |
| Rule | none | 1 dp | Row rules inside a block, in `quiet` |
| Control edge | none | 1.5 dp | The edge of a field and of a switch that is off, in `line`. The rule between two stats |
| Ring | none | 2 dp | A tick box and a radio ring that is off, in `ink`. The selected car's ring is 2.5 dp. |
| Focus ring | none | 3 dp wide, 3 dp off | Keyboard focus, in `ink`. It follows the shape of the control. |

Two names sit in more than one class.

- `key` was a colour and a shape in Cluster. In Switchboard it is only a shape, the circle.
- `button` is a text style in `OttoType`. It is also a shape in `OttoShapes`, the pill.

### Spacing

| Step | Used for |
| --- | --- |
| 2 dp | Lines of one text block |
| 4 dp | Label to value, a block head to its first row, between segments |
| 8 dp | Icon to text, label to field, a key to its label, between card dots |
| 10 dp | Between two blocks, between two tiles, between two buttons |
| 12 dp | The screen edge to a block. Row padding |
| 16 dp | Sheet content to its buttons, between blocks in a sheet |
| 20 dp | The padding of a block and of a sheet |
| 24 dp | The screen edge to text that sits on the page, such as a screen title. Under the last block of a screen |

### Touch targets and sizes

| Part | Size |
| --- | --- |
| Smallest touch target | 48 x 48 dp |
| Top bar | 56 dp. The back button is 48 x 48 dp, 4 dp from the left edge. |
| Icon button | 48 x 48 dp, icon 24 dp |
| Car picker | 48 dp high pill, 18 dp left and 14 dp right padding, 18 dp chevron |
| Block | The screen width less 12 dp on each side. 20 dp padding. |
| Status block | 20 dp padding, 22 dp at the sides. Icon 30 dp. |
| Tile | 16 dp padding above, 18 dp at the sides and below |
| Home call block | It fills the height that Home has left, and is 168 dp high at least. 24 dp padding. The dial mark is 248 dp. |
| Call pill | 76 dp high, 12 dp from each side, 18 dp side padding, icon 46 dp, 14 dp from the icon to the text |
| Call bar | 52 dp high pill, 12 dp from each side, 18 dp side padding, 12 dp between parts |
| Call key | 58 dp, icon 26 dp |
| Hang up pill | 68 dp high, 12 dp from each side, icon 32 dp, 12 dp from the icon to the word |
| Card dot | 44 dp in a 48 dp target, icon 22 dp |
| Send key | 56 dp, icon 24 dp |
| Button | 48 dp high, 20 dp side padding. A button at the foot of a screen or a sheet is 52 dp high. |
| Quick reply | 48 dp high, 18 dp side padding, 8 dp apart |
| Chip | 24 dp high, 10 dp side padding. It is not a target. |
| Field | 56 dp high, 16 dp side padding. The odometer field is 72 dp. The note field is 96 dp. |
| Tick box | 28 dp circle in a 48 dp target |
| Radio ring | 24 dp circle |
| List row | 56 dp at least |
| Switch row | 60 dp at least. Track 52 x 32 dp, thumb 24 dp. |
| Setting option row | 60 dp at least |
| Found row | 56 dp at least. Check 24 dp. |
| Missing details marker | 56 dp at least, full width |
| Menu | 220 dp wide at least. Rows 52 dp high, 18 dp side padding. |
| Toast | 12 dp from each side, 24 dp from the bottom. 16 dp padding, 20 dp at the sides. Gone after 2.6 s, or after 4 s when it reports a failure. |
| Thumbnail | 56 x 56 dp |
| Call photo | 168 x 112 dp |
| Log entry photo | Full width, height from the aspect ratio |
| Segment | 8 dp high. 10 dp high on a live gauge card. See Segments. |
| Lamp | 10 dp circle in the text colour |

### Segments

A segment bar replaces Cluster's leaning ticks. A segment is a pill: a bar with round ends.

Segments have no fixed width. Each segment takes an equal share of its row, and the gaps are fixed at 4 dp. Use a `Row` with `Arrangement.spacedBy(4.dp)` and `Modifier.weight(1f)` on every segment.

| Bar | Segments | Height | The row it fills |
| --- | --- | --- | --- |
| Call meter | 24 | 8 dp | The content width of the call screen, under the state word |
| Checklist row bar | 12 | 8 dp | The text column of the row, 6 dp under the due line |
| Live gauge bar | 12 | 10 dp | The width of the card's content |

- In a bar on `card` or `page`, a lit segment is `ink`, an unlit segment is `segmentOff`, and an overdue segment is `warning`. All are at 100% opacity. No segment has an outline.
- In the call meter, every segment is one fill. A lit segment is at 100% opacity and an unlit segment is at 30%. The fill is `onCall` on the jade call screen. The Thinking sweep under the adapter line, on `page`, fills with `ink` and dims an unlit segment to 16%.
- The call states in this section animate only the opacity of a call meter segment.
- A segment bar always sits beside a number or a word that says the same thing.

### Icons

Icons are the Punched set. Each icon is a solid shape on a 24 x 24 grid with a 2 dp margin, filled even-odd. A detail is punched out as a hole or a slot, never drawn on top. The thinnest solid part is 1.8 dp. A round part is a true circle. Icons take the text colour of their row. The sizes in the touch table above apply.

The source of each icon is an SVG in `docs/design/brand/icons/`. `OttoIcons` reads the drawable that `tools/brand/make_drawables.py` writes from it.

| `OttoIcons` name | Source | Drawable |
| --- | --- | --- |
| `Back` | `back.svg` | `ic_back` |
| `ChevronRight` | `next.svg` | `ic_next` |
| `ChevronDown` | `down.svg` | `ic_down` |
| `Check` | `check.svg` | `ic_check` |
| `Close` | `close.svg` | `ic_close`. The close key of the call rating on Home. |
| `PastCalls` | `history.svg` | `ic_history` |
| `Settings` | `settings.svg` | `ic_settings`. A gear. Kevin asked for a gear on 2026-12-16, because the sliders read as a filter. |
| `Garage` | `garage.svg` | `ic_garage`. The Garage key on Home. |
| `Plus` | `plus.svg` | `ic_plus`. The mark of the Add a car row in the car picker. |
| `Engine` | `engine.svg` | `ic_engine` |
| `Dial` | `../mark/notification-24.svg` | `ic_otto_dial`. The mark in one colour, on the call block, the call pill, and every jade key. |
| `HangUp` | `hang-up.svg` | `ic_hang_up`. A handset turned cups down. |
| `Mute` | `mute.svg` | `ic_mute`. A microphone with a slash punched through it (#220). |
| `Speaker` | `speaker.svg` | `ic_speaker` |
| `Car` | `car.svg` | `ic_car`. The car in the scan sweep. |
| `Chat` | `chat.svg` | `ic_chat` |
| `Camera` | `photo.svg` | `ic_photo` |
| `Home` | `app.svg` | `ic_app` |
| `Send` | `send.svg` | `ic_send` |
| `Delete` | `delete.svg` | `ic_delete` |
| `Gauge` | `gauge.svg` | `ic_gauge`. The live gauge card's glyph, a tachometer ring (#318). |
| `Link` | `link.svg` | `ic_link`. The adapter key on Home, an adapter with signal arcs. |
| `ThumbsUp` | `thumbs-up.svg` | `ic_thumbs_up`. A good call, on the call rating on Home. |
| `ThumbsDown` | `thumbs-down.svg` | `ic_thumbs_down`. A bad call. The thumbs up turned over. |

No screen draws the other icons in the set yet. They are `call`, `call-handset`, `ok`, `earpiece`, `log`, `recall`, `scan`, `warning`, and `deeper`. `call.svg` is the small mark, the same shape as `ic_otto_dial`. `call-handset.svg` is the fallback call icon, for use if people miss the dial in testing.

Engine and check icons on a car carry the health tone. On `card` the engine icon takes `fault` and the check takes `ink`. In a status block both take the block's content colour.

### Motion on a call

The state word changes. A 24-segment meter under it moves. Only the opacity of a segment changes. See Segments for the two opacity values.

| Call state | Word | Meter | Timing | Reduced motion |
| --- | --- | --- | --- | --- |
| Ringing | Ringing | All segments pulse together between the unlit value and 100%, twice, then stay dim. That is the one short ring. | 0.5 s a pulse, ease in and out | All segments dim |
| Pickup, greeting, answer | Talking | Segments rise and fall out of step, like a level meter. | 0.8 to 1.3 s a segment, 20% to 100%. Each segment takes its own length and a negative start offset. | The first 15 segments lit |
| Listening | Listening | The 6 centre segments, number 10 to 15, breathe. The rest stay dim. | 1.6 s, 30% to 100%, ease in and out, repeats | The 6 centre segments lit |
| Thinking | Thinking | A lit group of about 3 segments sweeps from left to right. | 1.8 s a pass, linear, repeats | 3 segments lit, spread out. Segments 5, 13, and 21 |

Otto's dial, 64 dp, in `onCall`, sits at the right of the state word on the call screen, centred on the word. Large text shrinks nothing: when the word and the dial do not fit side by side, the dial goes.

| Call state | Dial | Reduced motion |
| --- | --- | --- |
| Thinking | Winds 170 degrees clockwise in 0.8 s, runs back in 1.0 s, rests 0.2 s, and repeats. Ease in and out both ways. | At rest |
| Any other state | At rest. When Thinking ends partway, the dial eases back to rest from where it is, the way it came, in 350 ms. | At rest |

The state word cross-fades: the old word leaves in 120 ms, and the new word arrives in 180 ms, 80 ms later. A screen reader hears the new word at once. A meter segment eases to its new level over about 200 ms when the state changes, so the meter never jumps.

### Motion tokens

`OttoMotion` in the theme folder of each app holds these values, and no other file holds a duration or an easing for them.

| Name | Value | Used for |
| --- | --- | --- |
| `arrive` | 250 ms, ease out | A page, a chat line, a toast, a found detail, loaded content |
| `leave` | 150 ms, ease out | A toast or a placeholder on its way out |
| `pageLeave` | 90 ms, linear | The page that a new page replaces |
| `callOpen`, `callClose` | 380 ms and 320 ms, ease in and out | The call page growing and folding |
| `clear` | 600 ms, ease in and out | A status block changing its fill |
| `loop` | 1,800 ms a pass | Every loop except the call states above |
| `placeholderAfter` | 300 ms | How long a load runs before a placeholder shows |
| `stagger` | 70 ms | Between one found detail and the next |

### Motion between screens

| Change | Motion |
| --- | --- |
| Opening a page | The old page fades out over `pageLeave`. The new page fades in and slides 32 dp from the right over `arrive`, starting 50 ms later. |
| Going back | The same, from the left. A page is a step back when it is on the way back from the page before it. |
| A call opens | The jade page grows out of the control that was tapped, the call block, the call pill, or the call bar, from its bounds and its corners to the full screen, over `callOpen`. The control's dial glides to the dial's place beside the state word. The rest of the call page fades in from 160 ms. A call that opens with no such control on screen fades in over `arrive`. |
| A call page closes | It folds back into the call block on Home over `callClose`, and the dial glides back. With no call block in view it fades out over `leave`. |

The call itself starts on the tap. The page grows while the call is already ringing.

### Motion in a screen

| Part | Motion | Reduced motion |
| --- | --- | --- |
| A list that loads: Past calls, Drive history, and What Otto remembers | Blank for `placeholderAfter`. Then a block with the shape of the rows fades in, in `segmentOff`, and breathes between 45% and 100% over `loop`. The content cross-fades in over `arrive`. A load shorter than `placeholderAfter` shows no placeholder, and its content fades in. | The placeholder holds still, and the content replaces it |
| About this car, while the VIN lookup runs | "Looking up this VIN." breathes between 50% and 100% over `loop`. The details then fade in and rise 8 dp, top to bottom, `stagger` apart. Details already known when the screen opens do not move. | Still |
| The adapter key on Home, while the adapter connects | The inner signal arc lights, then the outer one, then both rest, from 20% to 100%, over `loop`. The lamp is off. When the adapter connects both arcs stay lit, the key goes to `ink`, and the lamp fades in over `arrive`. | The key as it was drawn before, in `muted` with its lamp |
| A chat line on a call | It rises 16 dp and fades in over `arrive`, and the older lines slide up with it. A line that grows while it is spoken does not animate. | Appears |
| Toast | Rises 24 dp and fades in over `arrive`. Fades out and sinks 8 dp over `leave`. Its time on screen does not count either. | Appears and goes |
| Status block, when the health changes on screen | The fill changes over `clear`. The old words leave over `leave`, and the new words arrive over `arrive`. When the new state is clear, the check draws itself from left to right over 380 ms. | Changes at once |
| Live trace | The newest point glides to its place over the time between the last two readings, at most 1 s, and the line slides along with it. A gap stays a gap. The number changes at once. | The line steps |
| Live gauge bar on a call | A segment fades to its new state over `leave` | Changes at once |

### Other motion

The table below lists the motion that came before 2026-12-22.

| Part | Motion | Reduced motion |
| --- | --- | --- |
| Scan sweep | While Otto scans, checks, or clears, a 4 dp `scan` bar crosses a 120 dp car icon and back. The car is `segmentOff`, and the part behind the bar is `scan`. 1.8 s a pass, ease in and out, repeats. Kevin asked for it on 2026-12-22. | The bar rests at the middle of the car |
| Sheet | Rises 24 dp and fades in over 200 ms, ease out | Appears at once |
| Caret | A caret, 4 x 16 dp with round ends, ends the user's line while they are still speaking. It breathes between 30% and 100% once a second. | Solid |
| Setup chat, reading the VIN | The Thinking sweep runs under the adapter line while Otto reads the VIN. | The Thinking static |
| Transcript top edge | Older lines fade out over the top 24 dp. | Same. It is not motion. |

### Brand

Otto's brand is Operator. Its mark is a rotary phone dial that is also a wheel, with an O for Otto in the hub. Kevin made these rulings on [issue #206](https://github.com/kevinmyo-code/carwiz/issues/206) on 2026-12-13. The Switchboard pick of 2026-12-18 changed the two that this list marks.

- The mark is variant A, the Ring O.
- Home showed the drawn wordmark, with the same ring O, until Kevin simplified Home on 2026-12-16. The wordmark art stays in the brand folder.
- Otto's lines used the serif Newsreader. Switchboard sets them in Red Hat Text. See Type.
- The call green is the jade `#1E8469`. See Colour.
- A jade key carries the rotary dial. The hang-up control keeps the turned-down handset. Switchboard draws it in red on a white pill.
- Icons are solid Punched shapes. See Icons.

The art is original, hand-built SVG. The source files are in `docs/design/brand/`. No name or trademark search has been done yet.

#### Mark

The mark is one disc with ten finger holes and a ring O punched out of it. Every path fills even-odd, so the mark is also a clean one-colour silhouette. The inside of the ring O is 68% of its outside, the same proportion as the wordmark's O. The zero hole, at the lower right, takes the call green wherever the mark has colour. A one-colour form leaves the zero open, and the ring O carries the mark.

| Form | Source in `docs/design/brand/mark/` | Use |
| --- | --- | --- |
| Mark | `mark.svg`, `mark-on-dark.svg` | 96 x 96. `#101214` on light, `#F1F3F4` on dark. |
| Small | `mark-24.svg` | 24 x 24 |
| Tiny | `mark-16.svg` | 16 x 16, with seven holes in place of ten |
| One colour | `notification-24.svg` | The drawable `ic_otto_dial`. It is the notification small icon, the icon on a jade key and on the call pill, and the large mark on the Home call block. |
| Adaptive icon | `adaptive-foreground.svg`, `adaptive-background.svg`, `adaptive-monochrome.svg` | The drawables `ic_launcher_foreground`, `ic_launcher_background`, and `ic_launcher_monochrome`, joined in `mipmap-anydpi/ic_launcher.xml`. The mark sits inside the 66 dp safe circle of the 108 dp canvas, on a `#F1F2F2` field. |
| iOS icon | `ios-1024.svg` | `iosApp/Otto/Assets.xcassets/AppIcon.appiconset/icon-1024.png`, rendered at 1024 x 1024 with no alpha |

#### Wordmark

The wordmark, `docs/design/brand/wordmark.svg`, spells OTTO in drawn letters on a 226.5 x 64 box. Its two O's are rings in the dial's proportion. No screen draws it since Home was simplified on 2026-12-16. The drawable is `otto_wordmark`.

#### Drawables

`python tools/brand/make_drawables.py` writes every brand and icon drawable in `androidApp/src/main/res/drawable/` from the SVGs. `python tools/brand/make_ios_assets.py` writes the icons and the wordmark that the iPhone app uses into `iosApp/Otto/Assets.xcassets`, as template PDFs with the drawables' names. Change an SVG, then run both scripts. Do not edit the drawables or the PDFs by hand.

## 3. Components

| Component | Size | Shape | Colour | Type | States |
| --- | --- | --- | --- | --- | --- |
| Block | The screen width less 12 dp on each side. 20 dp padding. 10 dp to the next block. | 28 dp, no edge | `card` on `page` | A head, when the block has one: a `label` in `muted` at the left and a `small` note in `muted` at the right, 4 dp above the first row | Rows inside are split by a 1 dp `quiet` rule. A block that opens one thing is one target. |
| Screen title | Under the top bar, 24 dp from each screen edge, 10 dp above the first block. An optional line 2 dp under the title. | none | `ink` on `page`. The line is `muted`. | `title`, the line in `small` | It wraps and never shrinks. It is a heading. The top bar above it holds only the back button and any action icons. `ScreenTitle` on both apps. |
| Status block | A block with 20 dp padding, 22 dp at the sides. A 30 dp icon, the word 10 dp below, a line 4 dp below, and the stats 18 dp below. | 28 dp, no edge | `alert` with `onAlert` content when the car or its maintenance needs attention. Otherwise `card` with `ink` content. | The word in `state`. The line in `body`. A stat is a `small` label over a `subtitle` value. | Up to three stats in one row, from the left, 24 dp apart. Each stat after the first has 14 dp of left padding and a 1.5 dp rule on its left, in the content colour. A stat with no value is left out. |
| Tile | 16 dp padding above, 18 dp at the sides and below. Two tiles share a row, 10 dp apart. One tile takes the whole row. | 24 dp, no edge | `card` | A `small` label in `muted`, the value 6 dp below, and a line 2 dp below in `small` | A tile opens the screen that holds its value. A tile with no value is left out. |
| Chip | 24 dp high, 10 dp side padding | Pill, no edge | Overdue is `warning` with `onWarning`. Due, Stored, and Permanent are `alert` with `onAlert`. Soon and Pending are `sunk` with `ink`. Selected is `ink` with `onInk`. | `label` | Not a control. Permanent has no screen in the prototype. |
| Button | 48 dp high. 52 dp at the foot of a screen or a sheet. | Pill, no edge | A solid button is `ink` with `onInk`. A tonal button is `sunk` with `ink` inside a block, and `card` with `ink` on `page`. | `button` | A disabled button is `sunk` with `line` text. A text button is 48 dp high with no fill, underlined 4 dp off, in `button`. When it stands alone in a block or a sheet, its words start on the same left edge as the text above it. |
| Call pill | 76 dp high, 12 dp from each side. The dial at 46 dp, then two lines. | Pill | `call` fill, `onCall` content | The first line in `subtitle`, the second in `small` | It says "Call Otto" over "About" and the car's name, or "Return to call". It sits at the foot of a screen, on `page`, 14 dp from the bottom. |
| Call block | Home only. It fills the height that Home has left. | 28 dp | `call` fill, `onCall` content | `hero` over `body` | See Home in section 4. |
| Call bar | 52 dp high, 12 dp from each side. It sits above every screen but the call. | Pill. A 10 dp round lamp. | `call` fill, `onCall` text | `strong`, `small` | Shows "On a call with Otto. Tap to return", then the state word and the call time. A tap returns to the call. |
| Call key | 58 dp disc. The label sits 8 dp below. Five keys in one row. | Circle, no ring | On the call screen the disc is `callKey` and the icon is `onCall`. | `small` in `onCall` | A key that is on has an `onCall` disc and a `call` icon. Mute, Speaker, and Chat are toggles. Speaker and Chat can be on together, because Chat opens the chat during a voice call without changing the audio. Photo opens the menu. App acts. |
| Hang up pill | 68 dp high, 12 dp from each side, under the keys | Pill | `onCall` fill. The handset icon and the word "Hang up" are `hangUp`. | `subtitle` | Ends the call. |
| Car picker | 48 dp high. The car's name and an 18 dp chevron. | Pill | `card` fill, `ink` content | `heading` | Opens the menu of cars. See Home in section 4. |
| Segment bar | Segments 8 dp high, 4 dp apart, equal width. See Segments. | Pill segments | Lit `ink`. Unlit `segmentOff`. Overdue `warning`. The call meter is different. See Segments. | none | It always sits beside a number or a word that says the same thing. |
| Checklist row | A 28 dp tick box in a 48 dp target, at the left. 4 dp between lines. A 12-segment bar 6 dp under the due line. | The box is a circle with a 2 dp `ink` ring. The row rule is 1 dp `quiet`. | Title `ink`. Due line `fault` for Due and Overdue, else `muted`. | `heading`, `small`, and a chip at the right | Ticking opens the log sheet. A ticked row has an `ink` box, an `onInk` check, and no chip, and its due line says when it was done. A ticked row tapped again shows the toast "Logged today. Edit it in the logbook." |
| Switch row | 60 dp row. Track 52 x 32 dp, thumb 24 dp, 4 dp inside the track. The word On or Off sits left of the track. | Pill track, round thumb | On, the track is `ink` and the thumb is `onInk`. Off, the track is `segmentOff` with a 1.5 dp `line` edge, and the thumb is `card`. | `heading`, `small`, and `label` for the word | The whole row is the target. The word is `muted` when off and `ink` when on. |
| Setting option row | 60 dp row. A 24 dp ring at the right. | Circle | A ring that is off has a 2 dp `ink` edge. A ring that is on has a 7 dp `ink` edge, so its centre is a dot of the block's fill. | `heading`, and `small` in `muted` | One row of a group is on. The whole row is the target. |
| List row | 56 dp at least. An optional 24 dp icon, the text, and a 20 dp chevron in `muted`. | none | `ink` text, `muted` second line | `heading`, `small` | Opens a screen. |
| Segmented choice | 48 dp high. Two or four equal parts. | A pill track. The selected part is a pill 4 dp inside it. | The track is `sunk`. The selected part is `ink` with `onInk` text. The others have `ink` text. | `button` | One part selected. In the fuel type choice, a second tap on the selected part clears it. |
| Field | 56 dp high. A `label` in `muted` above, 8 dp gap. A unit word in `heading` and `muted` sits to the right when the field has one. | 16 dp, 1.5 dp `line` edge. 16 dp side padding. | `sunk` fill, `ink` text, `muted` placeholder | `lead` | The edge is 2 dp `ink` while the field has focus. A help line in `small` and `muted` can sit below. The odometer field uses `figure`. |
| Found row | 56 dp at least. A 24 dp check, the label over the value, the source at the right. | Row rule 1 dp `quiet` | Check and value `ink`. Label and source `muted`. | `label`, `heading`, `small` | Not a control. It shows a detail the VIN or the car gave, so the app does not ask for it. |
| Missing details marker | A 56 dp row, full width. A neutral chip, then the missing details in words, then a chevron. | A tile, 24 dp | `card` fill. Words `muted`. | `label`, `small` | Opens the car details form. It goes away when nothing is missing. The words list the missing details, for example "Make, model, odometer". |
| Quick reply | A tonal button, 48 dp high. Replies wrap above the message field, 8 dp apart. | Pill | `card` with `ink` text. The last step uses the solid button. | `button` | A tap sends it as the user's line. A typed answer does the same. A reply that starts with "Skip" leaves the detail empty. |
| Chat line | A bubble, at most 80% of the row wide, 10 dp to the next. 12 dp padding above, 18 dp at the sides, 14 dp below. A `small` line in `muted` names the speaker and the call time, 2 dp above the text. The same as a transcript line. | 24 dp. Otto's bubble sits at the left and has a 6 dp bottom-left corner. The user's bubble sits at the right and has a 6 dp bottom-right corner. | Otto's bubble is `card` with `ink` text. The user's bubble is `sunk` with `ink` text. | `speech` for Otto, `lead` for the user | The newest line sits at the bottom. Older lines fade out at the top. |
| Banner | A block | 28 dp | `card` fill, `ink` text with a `muted` line and a solid button | `heading`, `small` | Asks "Is N mi still right?" when the odometer reading is old. A banner inside a block has no fill of its own. |
| Found card | A group of found rows inside Otto's bubble, 12 dp side padding | 16 dp | `sunk` fill | `label`, `heading` | Not a control. |
| Menu | See the sizes table | 16 dp | `ink` fill, `onInk` text. A row that is off is `onInk` at 50%. | `heading` | It opens under the car picker, and above the Photo key. A row acts and closes the menu. The picked car carries an `onInk` check. |
| Toast | See the sizes table | 24 dp | `ink` fill, `onInk` text | `strong` | Announces itself as a status. Gone after 2.6 s, or after 4 s when it reports a failure. The same words shown again get the full time. |
| Sheet | Full width. Up to 94% of the screen height, then it scrolls. 20 dp padding, 16 dp between blocks. Two 52 dp buttons at the foot, 10 dp apart, equal width. | 28 dp top corners. No top rule. | `card` over `scrim` | `label`, `title` | Rises in 200 ms. Closes on the X, Cancel, or back. Save stays off until a mileage is typed. |
| Shared page | Full width inside a `sunk` panel with 12 dp padding. 16 dp padding, 8 dp between lines. | The panel is 16 dp. The page is 12 dp. | `paper` fill, `onPaper` text, `paperMuted` secondary text, `paperRule` rules | `label`, `title`, `strong`, `small` | The same in both themes. It previews what a buyer sees. |

## 4. Screens

The Switchboard prototype is a set of still screens of Home, Call, Car, Maintenance, Garage, Past calls, Transcript, and Settings. A screen that the prototype does not show follows the rules and components of sections 1 to 3. The behaviour and the copy on this page come from the Cluster build and its rulings, and Switchboard keeps them unless this page says otherwise.

Each screen below has a status.

- **Built** means the screen is in `androidApp`. [What is built](#what-is-built) says which layout each app draws.
- **#93** means the screen belongs to [issue #93](https://github.com/kevinmyo-code/carwiz/issues/93), first run and missing details. It is not part of Checkpoint 3.
- **CP3** means Checkpoint 3, Logbook. That is maintenance, the logbook, and sharing the logbook.

Every screen has a back button at the left of the top bar unless noted. Back goes to the screen named in the last column.

### Call history

Past calls, Transcript, the toast "Call saved to Past calls", and the Home row with the last call read the call history store. The store is `CallHistory` in `shared/voice`. Kevin ruled on transcript consent and retention on 2026-12-12. See [the open decisions](../open-decisions.md) and [call history in the architecture](../architecture.md#call-history-on-the-phone).

The iPhone builds Past calls, Transcript, the Home row, the delete sheets, and the call history toasts with the same words, in SwiftUI. A call about a garage car carries its name, and a Transcript of any other call is titled "Call with Otto". It also builds the "Help improve Otto" switch row and the "Delete my uploaded transcripts" and "Delete my data" buttons and sheets with the same words as Android.

The spec gives no copy for these, so the build adds its own. Each one is a proposal.

- "Otto could not save this call" in the toast when a save fails.
- "Otto could not delete this call" and "Otto could not delete your calls" in the toast when a delete fails. The calls stay listed.
- A failure toast stays 4 s, not 2.6 s, so that it can be read.
- "Otto could not read your past calls." when the history file cannot be read.
- "No calls yet." on Past calls and on the Home row before the first call.
- A delete icon on Transcript and a "Delete all calls" text button on Past calls, each behind a sheet that asks first.
- "Call with Otto" as the Transcript title of a call with no car.
- A Calls section in Settings with the "Help improve Otto" switch row.
- A "Your data" section in Settings with a "Delete my data" tonal button. Kevin placed it in Settings with its own sheet that asks first. The sheet title is "Delete my data?". While it deletes, both buttons are off and the solid one says "Deleting". When it works, the sheet says "Your data is deleted" with a Done button. When it fails, the sheet stays open, says what happened in `strong`, and the solid button says "Try again". A failure that deleted nothing says "Nothing was deleted." first.
- The `muted` line above "Delete my data" says "Deletes your cars, scans, past calls and notes from this phone, and what Otto's server keeps about this phone." (`delete_my_data_about`). Kevin asked on 2026-12-15, on #327, that it name the notes from calls.
- Kevin signed off these Delete my data lines on 2026-12-13.
  - "Otto deleted your data from this phone." (`my_data_deleted_on_phone_body`) when the phone held no install token, so the server was never asked.
  - "Nothing was deleted. Otto could not read the code this phone uses to reach its server. Try again." (`my_data_not_deleted_token`) when the install token cannot be read.
  - "Otto could not clear the code this phone uses to reach its server. The server no longer accepts that code." (`my_data_old_token_kept`) under "Your data is deleted" when the server deleted the install but the old token could not be cleared.
  - "Otto could not delete all of your data from this phone. Try again." (`my_data_not_cleared_phone_only`) when the phone held no install token and part of the phone step failed.
- A "Delete my uploaded transcripts" tonal button under "Delete my data" in "Your data", with its own `muted` line above it. Kevin ruled on 2026-12-13, in #202, that this control exists beside Delete my data. Its sheet works as the Delete my data sheet does: "Delete uploaded transcripts?", "Deleting", "Your uploaded transcripts are deleted" with Done, and "Try again" with a `strong` line when it fails. [KEVIN: the spec has no copy for this control. The strings `delete_uploads*`, `uploads_deleted*`, and `uploads_not_deleted` are placeholders. #202 also changed three signed-off lines so that they name the server copy: `delete_my_data_body` now lists "uploaded call transcripts", and `delete_call_body` and `delete_all_calls_body` add "and any copy sent to Otto's server".]

### What Otto remembers (#196, memory step 2)

[The memory plan](../proposals/otto-memory.md#step-2-the-screen-the-deletes-the-policy-and-the-switch) places this screen in Settings, beside Delete my data, with the "Remember between calls" switch beside its entry. Kevin approved the wording as shown in the memory prototype on 2026-12-15, on #327, with every pick in it.

- "Your data" in Settings gains two controls above "Delete my data".
  - A switch row "Remember between calls" (`remember_calls`) with the `muted` line "Otto keeps short notes from your calls and uses them in your next calls." (`remember_calls_about`). It is on for a new install, as the plan says.
  - A "What Otto remembers" list row (`memory_open`) with a chevron, between two rules. It opens the screen. The prototype that Kevin picked on 2026-12-18 showed a list row in place of the tonal button.
- The screen's title is "What Otto remembers". Back goes to Settings.
- The list has a `label` heading for each group, in this order: "About you" (`memory_about_you`), one group for each car under the car's name, "Call notes" (`memory_call_notes`), and "Notes not taken" (`memory_not_taken`). A car that is no longer in the garage is headed "A car no longer in your garage" (`memory_other_car`).
- Each fact, issue, or note is a row with a 1 dp `quiet` divider, an optional `label` line in `muted`, the text in `lead` and `ink`, and a delete icon button at the right. The icon's description is "Forget" and the item's text (`memory_forget_item`).
  - An open issue's label is "Open issue" (`memory_issue_open`). A closed one, shown for 30 days, is "Closed" (`memory_issue_closed`).
  - The profile sits in the "About you" group as rows that open. See [Telling Otto by hand](#telling-otto-by-hand). A row names its field and, under it, the value's words, such as "Does their own repairs", "Keeps repairs under about 500", or "Trusts the shop Joe's Garage, Springfield". A car group with no rows is hidden. [KEVIN: the texts for the budget and the shop are new, for #463.]
  - A call note's label is the call's date and time and the car's name.
  - A tap on the icon forgets that item at once, with no sheet. Kevin chose this on 2026-12-15, on #327, with an undo in place of a confirm.
  - The item then shows an undo toast: the toast's look, with "Note forgotten" (`memory_forgotten`) and an underlined `onInk` "Undo" (`undo`) button at its end, 48 dp tall. It stays 6 s, longer than a plain toast so that the button can be reached, and goes when Forget everything runs. Undo puts the item back exactly as it was, unless its call was deleted meanwhile. [KEVIN: "Note forgotten" and the 6 s are new. Kevin named only the "Undo" button.]
- "Notes not taken" lists each call whose notes are missing, in `lead`: "Notes from your call on <date> are not ready yet." (`memory_unread_waiting`) while the distil waits, and "Otto could not take notes from your call on <date>." (`memory_unread_failed`) after it gave up.
- A "Forget everything" text button (`forget_everything`) sits at the foot. Its sheet asks first: "Forget everything?" (`forget_everything_title`), "Otto forgets every note on this screen. Your past calls stay, and Otto does not take notes from them again." (`forget_everything_body`), with Cancel and a solid "Forget" (`forget`).
- An empty store shows "Nothing yet." (`memory_none`) with the `muted` line "After a call, Otto keeps short notes about you and your car here." (`memory_none_line`), and no Forget everything button.
- A memory file that cannot be read shows "Otto could not read the notes from your calls." (`memory_unreadable`), never "Nothing yet.", with the Forget everything button.
- With the switch off, the screen still lists and forgets what is kept, under "Remember between calls is off." (`memory_off`) and the `muted` line "Otto learns nothing new from your calls and uses none of these notes. Turn it on in Settings." (`memory_off_line`).
- A forget that fails shows "Otto could not change the notes. Try again." (`memory_not_changed`) in `strong` at the top of the list, and the items stay.
- When the phone cannot write a garage change, such as a rename, a logbook entry, or a scan, the app shows the failure toast "Otto couldn't save that. It will try again with your next change." (`garage_not_saved`). The change stays on screen, and the next save writes it. [KEVIN: these words are new, from the 2026-12-21 audit fix.]
- When a car is deleted but its notes cannot be cleared, the app shows the failure toast "Otto deleted the car but couldn't clear its notes." (`car_notes_not_cleared`). Kevin set these words on 2026-12-15, on #327. A call delete whose notes cannot be cleared shows "Otto deleted the call but couldn't clear its notes." (`call_notes_not_cleared`), decided on 2026-12-15, on #327, under Kevin's ruling that accepted every pick. Delete all calls shows "Otto deleted your calls but couldn't clear their notes." (`calls_notes_not_cleared`) in that case. [KEVIN: the plural line is new.] A call that could not be deleted still shows "Otto could not delete this call" or "Otto could not delete your calls".
- The iPhone builds this screen and the switch with the same words. Its Settings has only the "Your data" section, with the switch and the button, because the rest of Settings is not on the iPhone yet. The Forget everything sheet and the undo toast are drawn in SwiftUI with the same look. The iPhone has a garage, so it keeps car memories and shows the car groups.
- Step 2 changes three signed-off lines so that they name memory, and Kevin approved them with the prototype on 2026-12-15. `delete_my_data_body` now lists "notes from your calls" and says the Remember between calls setting stays. `delete_call_body` adds "and forgets what Otto learned only from this call". `delete_all_calls_body` adds "and forgets everything he remembers about you and your cars, also what you typed in." [KEVIN: the last line was "and forgets everything Otto learned from your calls". It changed because the user can now type a memory, and Delete all calls removes that too.]

#### Telling Otto by hand

What Otto learns about the user on a call, the user can also type. The words are proposals that Kevin has not signed off, and both apps use them word for word.

- The "About you" block always shows. It opens with seven rows, each with a chevron, the name in `heading`, and the answer under it in `small` and `muted`, or "Not set" (`about_you_not_set`). They are "Your name", "Working on cars", "Tools", "Answers", "Repairs", "Repair budget", and "Your shop". The facts Otto learned about the user follow in the same block, each with its delete icon.
- A row opens a sheet with the row's name as its title, and Cancel and a solid Save. Save stays off until there is an answer to save. A set answer also has the text button "Remove" (`about_you_remove`).
  - Working on cars, Tools, Answers, and Repairs list their answers as radio rows. `ProfileSlot.choices` in `shared/voice` holds the answers, so a call and the sheet offer the same ones.
  - Your name has one field, "Your name", with the help line "Otto calls you this.", or "Use 40 characters or fewer." in its place when the name is too long.
  - Repair budget has one number field, "Most you'd spend on a repair", with the error line "Use a whole number, like 500."
  - Your shop has the fields "Shop name" and "Where it is, optional".
- A tonal "Add something to remember" (`remember_add`) sits under the blocks. Its sheet has the same title, the field "What should Otto remember?", and chips under "About" for "You" and each car in the garage.
- `HandMemory` in `shared/voice` holds what Otto keeps, with the same rules as for a call. A refused text stays in the sheet, with the reason in `strong` under the field.

| Reason | Text |
| --- | --- |
| Over 140 characters | "Keep it to 140 characters." |
| A long number | "Leave out phone and card numbers." |
| A VIN | "Leave out the VIN. It has its own place on the Car page." |
| A device address | "Leave out device addresses." |
| Already kept | "Otto already remembers this." |
| The phone could not save it | "Couldn't save that. Try again." |

- A save closes the sheet and shows the toast "Saved" (`about_you_saved`).
- With memory empty, "Nothing yet." and its line show under the "About you" block.

### App

| Screen | Status | Shows | Loud thing | Goes to |
| --- | --- | --- | --- | --- |
| Home | Built | The car picker, the status block, the four car tiles or, with Not my car picked, the car check, the call rating after a call or the build offer, and the call block, or the call pill at the foot once the car check has a result. See the Home list below. | The call block, or the headline of a car check with a result | Call block to Call. The car picker picks a car or Not my car, and its Add a car row goes to Add car. Adapter key to OBD adapter. Garage key to Garage. Settings gear to Settings. Codes tile to Car. Maintenance tile to Maintenance. Live data tile to Live data. Drive history tile to Drive history. Marker to Car details form. The status block opens nothing. |
| Garage | Built | The cars and the adapter. See the Garage list below. | The title | Back to Home. A car block selects the car and goes to Car. The Not my car block selects a car that is not in the garage and goes to Home. Add car to Add car, found by scan. Marker to Car details form. Change adapter row to OBD adapter. |
| OBD adapter | Built | Title "OBD adapter". The adapter this phone uses, a block that finds adapters, where the port is, and which adapters work. See the OBD adapter list below. | The title | Back to Home. |
| Car | Built | The car's status block, its codes, maintenance, how it was built, and scan. See the Car list below. | The health word in the status block, such as "Engine light on", "All clear", or "Not scanned yet" | Back to Home. Switch to Garage. Call pill to Call. Marker to Car details form. Maintenance row to Maintenance. Live data row to Live data. Health history block to Health history. Scan codes and Clear codes to Codes. A code row to Trouble code. The rows of Check this car to Recalls and complaints, The car's own tests, and Find a fluid leak. Edit details to Car details form. |
| Trouble code | Built | What a code means, what causes it, the fix, and what the car saw. See [Trouble code](#trouble-code-screen). | The code | Back to Car. Take a deeper look to Call. |
| Recalls and complaints | Built | What NHTSA lists for the model. See [Recalls and complaints](#recalls-and-complaints). | The count, such as "2 recalls for this model" | Back to Car. Check your VIN at NHTSA to the browser. Edit details to Car details form. |
| The car's own tests | Built | The misfire counts and the system tests the car keeps. See [The car's own tests](#the-cars-own-tests). | The title | Back to Car. |
| Find a fluid leak | Built | What the drip looks like, then where to look. See [Find a fluid leak](#find-a-fluid-leak). | The title | Back from the places to the drips, and from the drips to Car. Open the repair guide to the guide, and back to the places. |
| Live data | Built | The car's live readings, read once a second while the screen is open. See [Live data](#live-data). | The focus value's figure | Back to Car. |
| Drive history | Built | Title "Drive history", a date button, the day's block with a chart, and the day's drives. See the Drive history list below. | The day's average | Back to Car. The date button opens the Pick a day sheet. |
| Health history | Built | Which codes were on when, and whether each repair held. See [Health history](#health-history). | The headline, such as "No codes since Nov 21" | Back to Car. Share to Share car history. Call pill to Call. |
| Call | Built | See the call table below. | The state word | Back arrow and App key to Home. The call keeps running. Hang up ends the call, goes to Home, and shows the toast "Call saved to Past calls". |
| Past calls | Built | Title. One block with a row for each call. A row has the time in `heading`, the car and the length in `small` and `muted` at the right, and a two-line gist in `body`. A "Delete all calls" tonal button sits under the block. A row has no chevron, and the whole row opens the call. When the car and the length do not fit beside the time, they wrap under it. | The title | Back to Settings. A row to Transcript. |
| Transcript | Built | Title "Call about" and the car's name, with time and length in `small` and `muted`. Lines in time order, as chat bubbles. See the Chat line component. The foot holds the call pill. | The title | Back to Past calls. Call pill to Call. |
| Settings | Built | Title "Settings". A block with the Past calls row and the last call, then an Appearance block with three setting option rows. See section 5. Each later section is a block with its head. The Notifications block holds the Recall alerts and Car alerts switches. The last block, "About", holds the Open source notices row. | The title | Back to Home. Past calls row to Past calls. Open source notices row to Open source notices. |
| What Otto remembers | Built | Title. What memory holds, grouped by you, each car, and call notes, with a forget icon on each row and Forget everything at the foot. See [What Otto remembers](#what-otto-remembers-196-memory-step-2). | The title | Back to Settings. |
| Open source notices | Built | Title "Open source notices". A "Maker code meanings" block that names dtc-database as the source and shows its MIT license. Both apps build it. | The title | Back to Settings. |

**Home** shows these, top to bottom.

Kevin simplified Home on 2026-12-16, to as few choices as possible, with Call Otto as the star. On 2026-12-21 he asked for Home to be the picked car's own one-page overview, with no scrolling, because the way into the car's pages was hidden behind a tap on the status block that he found by chance. Every way deeper is now a labeled tile with a chevron, and the status block opens nothing. He signed off the mockups on 2026-12-21. The link line stays in Garage, and Past calls opens from Settings.

- A top bar. The car picker is at the left. It names the selected car and opens a menu of the garage's cars, then Not my car, then a rule, then an "Add a car" row with the plus mark that opens Add car. The picked car carries a check. During a call, the cars, Not my car, and Add a car are disabled, as in Garage. With no car the picker says "Add a car". At the right, the adapter key, then the Garage key, labelled "My garage", then the Settings gear. The adapter key is the link icon with the lamp at its top left corner. See the OBD adapter list below. The light and dark choice lives in Settings only.
- The status block of the selected car. The health icon sits beside the health word in `state`, and a `body` line under them gives the last scan and the odometer, such as "Scanned yesterday. 148,210 mi" (`home_scanned_odometer`). A car in trouble takes the engine icon and the `alert` fill. A clear car takes the check and the `card` fill. A car that is [still checking itself](#a-car-that-is-still-checking-itself) takes the `card` fill and no icon, and its line gives the monitors instead of the odometer. It has no stats row; the stats stay on Car. It is not a button.
- The Missing details marker, 10 dp under the status block, when a detail is missing. It opens the Car details form.
- Four car tiles, two in a row, 10 dp apart. Each is one button, `card` fill, `tile` shape, with its name in `heading`, a chevron at its top right, and a line in `small` and `muted` at its foot.

| Tile | Line | Opens |
| --- | --- | --- |
| Codes | "2 active codes" in `fault`, "No codes" (`home_no_codes`), "Codes not read" (`home_codes_not_read`), or "Not scanned yet" | Car |
| Maintenance | The maintenance summary word, such as "1 overdue, 2 due", in `fault` when something is due, "Nothing due", or "No records yet" | Maintenance |
| Live data | "Watch readings now" (`home_live_data_line`) | Live data |
| Drive history | "Your recorded drives" (`home_drive_history_line`) | Drive history |

- Back from a page that a tile opened returns to Home. Back from Maintenance's own pages returns to Maintenance, and from there to Home. Back from Add car returns to the screen that opened it.
- When Not my car is picked, [the car check](#the-car-check) takes the place of the status block and the tiles. Kevin moved this choice from a Home button into the car picker on 2026-12-14, in #210. He signed off "Not in your garage. Otto saves nothing about it." (`another_car_line`) on 2026-12-14, in #312. It was named Another car until 2026-12-22, when Kevin ruled "not my car is ok. that replaces 'another car'". It is the one way in, for a friend's car and for a seller's car.
- With no car selected, the block says "No car yet" in `subtitle`, with the line "Pick Add a car at the top, or plug in an adapter and scan." in `body` and `muted`. It has no tap.
- The call rating, one block between the car's blocks and the call block, which gives up the height. Kevin approved the rating on 2026-12-21. Its copy is a proposal. The answer is kept in the call's record in the call history. When Help improve Otto is on, a thumbs up or a thumbs down also goes to Otto's server with the call's transcript.
  - It asks "How did Otto do?" (`rate_call`) in `heading`, with a thumbs up key and a thumbs down key on `sunk` circles, then a close key. The keys are 48 dp and are labelled "Thumbs up" (`rate_call_good`), "Thumbs down" (`rate_call_bad`), and "Close". Thumbs up and Close end the ask.
  - Thumbs down changes the block to "What went wrong?" (`rate_call_why`) with a close key and four neutral chips in 48 dp targets: "Misheard me" (`rate_call_misheard`), "Wrong diagnosis" (`rate_call_wrong_diagnosis`), "Too slow" (`rate_call_too_slow`), and "Something else" (`rate_call_something_else`). A chip or Close ends the ask. An app closed at this step asks it again.
  - It shows only for the newest call, for 12 hours after the call ends, when the call lasted at least 30 seconds and the user said at least two lines. It never shows during a call, and a rating or a Close on another call that started in the last 24 hours keeps it away. `rateAsk` in `shared/voice` holds these rules for both apps.
  - A rating that cannot be saved shows the failure toast "Otto could not save your rating" (`rating_not_saved`), and the block stays.
- The build offer, one block in the place of the call rating. Kevin picked it on 2026-12-22, and its copy is a proposal. It says "Otto looked up your F-150" (`build_offer`) in `heading`, then "Built in Dearborn, Michigan. Call him to hear the rest." (`build_offer_plant`) in `body` and `muted`, with a 48 dp close key. With no known plant the line is "365 hp when new. Call him to hear the rest." (`build_offer_power`). It has no call button, because the call block is right below.
  - It shows once for each car, when the car has a scan and its VIN gives the plant or the power with no warning. Close ends it. So does a call, once the user has heard Otto tell the facts.
  - It never shows during a call or beside the call rating, which comes first. `buildFactsToTell` in `shared/garage` holds the rest of these rules for both apps.
- The call block. It fills the height that is left, and it is 168 dp high at least. When the content is taller than the screen, Home scrolls and the call block keeps its 168 dp. The dial mark, 248 dp, sits at the top right in `onCall`, and the block cuts it off 44 dp past its right edge and 52 dp past its top edge. On a short block the dial slides up, so that it always ends 8 dp above the words. In large text the block grows to fit its words. At the bottom left, "Call Otto" or "Return to call" in `hero`, and under it "About" and the car's name in `body`. Not my car says "About a car that's not yours", or the car's name once the check knows it. With no car, the second line is left out. The words are `home_call_about` and `home_call_about_another`. The whole block is one button. When the car check has a result, [the call pill](#the-car-check) takes the place of the call block.
- The blocks sit 12 dp from each side of the screen and 10 dp apart. The call block sits 12 dp above the bottom of the screen.

The tile lines other than Codes' are proposals that Kevin has not signed off. The mockups showed "Oil due in 400 mi" and "Last drive 2 days ago"; the built tiles use the words the app already has, because those two need new reads.

#### The car check

Kevin picked "Screen plus call" from four mockups on 2026-12-22. The user types the VIN of a car they may buy, or plugs in the adapter, and Home shows what is known about it. The words are proposals that Kevin has not signed off, except where the Home list says so. Both apps have the check, with the same blocks and the same words. The iPhone's was built with no Mac at hand, so nobody has looked at its screenshots yet.

The start is one `card` block.

- "Which car is it?" (`check_title`) in `state`, then where to find the VIN in `body`.
- A segmented control with "I might buy it", picked at first, and "Just helping".
- The VIN field with a help or error line, "Look it up", and the tonal "Read it with the adapter".
- "Not in your garage. Otto saves nothing about it."
- The VIN of a garage car turns "Look it up" into "Open" and that car's name.

The result has these blocks. The picker shows the year and the model, and the call pill shows the whole name.

- One headline in a status block, with its word in `state`. `CheckHeadline` in `shared/voice` picks it for both apps, the worst first: the VINs differ, a permanent code is left after a clear, the codes were cleared a short time ago, codes are active, the stored codes were not read, the VIN is unknown or its lookup failed, the model has recalls, the recall lookup is still going, or nothing is found so far.
- Only a VIN mismatch and faults that the car reports take the `alert` fill. Pending codes alone do not, and they never hide that the stored codes were not read. "Nothing found so far" always says what is missing or that a fault can still hide.
- On a mismatch, a block with both VINs whole in `code`, what to compare them with, and "Fix what I typed". It does not accuse the seller.
- "What the VIN says" and "From the car", as rows with the name in `muted` and the value in `heading`. Only known VIN rows show. "From the car" comes first once the car is read. It also holds the read button, the search and read progress, and the reason a read stopped, in the words of the Scan block. A row whose read failed says "Not read". The mileage says "The car doesn't share it" only when the car reports that it has no odometer. When other codes read but the stored codes did not, a "Stored codes" row says so.
- "Reports on 2018 Accords", with the recall count and the two parts that owners complain about most. The recalls "cover some" of these cars. The app never says that one is open on this car.
- "Before you pay", for a car the user might buy: three rows that open NHTSA, NICB, and VinAudit in the browser. They say free or paid and give no price. The address never holds the VIN.
- "Check a different car", a quiet button that clears the check.
- The call pill at the foot, as on Car, in place of the call block. A result is longer than the screen, so the pill stays in reach while the blocks scroll above it. It says "Call Otto" over "About" and the car's name, or "About a car that's not yours" while the check has no name. During a call it says "Return to call". The start keeps the call block.

During a call the check only shows. It has no field and no buttons that change it, and a line tells the user to give Otto the VIN or ask him to read the car.

**Garage** shows these, top to bottom.

- A top bar with the back arrow and a solid Add car button at the right.
- The title "My garage" in `title`.
- The line "Pick the car you are working on. Otto talks about the selected car." in `body` and `muted`.
- During a live call, the line "You can change the selected car after the call." in `muted` under it. Add car and the Not my car block are off, and a car block opens its car without selecting it, so the call and the selection never part. Kevin signed off the line on 2026-12-14, in #312.
- A block for each car. A car with a photo shows it as a thumbnail, 12 dp radius, at the start of the block, 12 dp from the text. The thumbnail is decorative. It has the name in `subtitle`, a Selected chip on the selected car, the VIN in `small` and `muted`, and the health word in `label` with an 18 dp icon. A car in trouble takes the engine icon and `fault`. A clear car takes the check and `ink`. A car with no scan has no icon. The delete icon button sits at the right of the health word. The selected car's block carries a 2.5 dp `ink` ring.
- The Missing details marker under a car that needs it.
- A "Not my car" block after the cars, with the name in `subtitle`, the line "Not in your garage. Otto saves nothing about it." in `small` and `muted`, and the Selected chip and the ring while it is picked. It has no VIN, no health word, and no delete button. Picking it selects a car that is not in the garage, the same way a car block selects a garage car, and goes to Home. Picking a car block switches back. While Not my car is picked, a background read files nothing on a garage car unless its VIN matches that car. After the app restarts, the garage car that was selected before is selected again; Kevin kept this fallback on 2026-12-14, in #312. "Not mine, just check it" on the new car sheet also picks Not my car, and `use_another_car` and `use_garage_car` in a call change the selection the same way. While Not my car is picked, a scan that files on a garage car, or a car added from the new car sheet, keeps Not my car and makes that car the one `use_garage_car` returns to.
- An Adapter block with the link line and a Disconnect tonal button at the right, then a ruled "Change adapter" list row with a chevron that opens OBD adapter.

The iPhone builds Home and Garage with these words (#335). Its Garage also holds the Scan block, with the same words for searching, reading, and each scan problem. It reaches BLE adapters only, and lists each by its name and the identifier iOS gives it, because iOS hides the Bluetooth address. Two lines are new on the iPhone. Kevin signed off both on 2026-12-15, on #335. The iPhone's Car screen (#336) has the title, VIN, Switch, the health word and its figures, the Codes, Health history, and Maintenance blocks, Last scan readings, About this car with the Rename sheet, the Scan block, and the call pill. Kevin chose on 2026-12-16 that About this car waits for this screen rather than sit in Garage. The rest of the Car list below is not on the iPhone yet.

- When Bluetooth is not allowed, the scan problem's second line is "Allow Bluetooth for Otto in the app settings.", with an "App settings" button. Android asks again instead, because Android can.
- iOS asks for Bluetooth at the first scan with "Otto uses Bluetooth to find and connect to your OBD2 adapter."
- When no adapter is found, a `muted` line under the scan problem says "Buying a cheap one? Check the listing says Bluetooth 4.0 or works with iPhone." on both apps. Android holds it as `problem_no_adapter_listing`, iOS as `GarageWords.listingCheck`, and both fill in the listing words from `AdapterPicks.LISTING_WORDS`. Kevin signed off this copy on [#341](https://github.com/kevinmyo-code/carwiz/pull/341#issuecomment-7760032394) on 2026-12-16.

**OBD adapter** shows these, top to bottom. Kevin asked for this screen and the adapter key on 2026-12-18, after he tried Otto in his car. These words, the adapter key labels below, and "Change adapter" in Garage are proposals that Kevin has not signed off.

- A top bar with the back arrow, and the title "OBD adapter" in `title`.
- A "This phone uses" block. It has the link line of the held adapter and a "Forget" tonal button at the right, which forgets the adapter, as Disconnect does in Garage. A lost link shows its banner, as in Garage. With no adapter, the block says "No adapter yet. Plug one into the port under the dash, then find it." in `small` and `muted`.
- A "Find an adapter" block with a solid "Find adapters" button. While Otto looks, the block shows the Scan block's searching line, meter, and adapter rows, and a Close button. A row's action word is "Use". Use holds that adapter and connects to it without reading the car, and the link line then says how the link goes. The held adapter's row says "In use" in `muted` and is not a button. A failed search shows the Scan block's problem words and buttons.
- A "Where to plug it in" block (`port_head`) for the picked car, from the port table that Otto uses on a call. It says "On the 2017 Ford F-150, the port is under the steering wheel, above the brake pedal." An older car says "This car has no standard port. It has ..., so an adapter can't read it." A car that is not in the table says "Otto hasn't checked this car. It's usually" and the usual spot. With no car, or a car with details missing, it says only "It's usually" and the usual spot.
- An "Adapters that work" block (`adapters_that_work`) from `AdapterPicks` in `shared/voice`. Each row has the adapter's name, a line such as "About $80. It can stay plugged in for weeks.", and the "View on Amazon" link of the call card. Its foot says "Prices from December 2026. Cheap ELM327 clones work with limits: they are slower and may miss data."

The adapter key on Home says how the link goes in one glance. Its lamp is the 10 dp lamp of the link line. The key keeps to the colour budget. It uses no jade and no amber.

| Lamp | Link states | Icon | Lamp | Label |
| --- | --- | --- | --- | --- |
| Connected | Connected | `ink` | `ink` | "Adapter connected" |
| Waiting | Connecting, reconnecting, or paused | `muted` | `muted` | "Adapter connecting" |
| No adapter | No adapter held | `muted` | none | "No adapter" |
| Stopped | Asleep, or lost | `muted` | none | "Adapter not connected" |

`AdapterLamp` in `shared/garage` maps each link state to its lamp. Both apps draw the key from it.

**Car** shows these, top to bottom.

- A top bar with the back arrow and a Switch tonal button at the right.
- The title is the car's name in `title`, with its VIN under it in `small` and `muted`.
- The status block, as on Home: the health icon, the health word in `state`, a `body` line, and the stats Codes, Monitors, and Odometer. The stats stay hidden until the car's first scan. Under them sit the Scan codes and Clear codes buttons, side by side, or stacked in large text. Each opens the Codes screen and starts there at once. Clear codes checks the car, then asks in its sheet before it clears anything. Clear codes shows only on the selected car, when its last scan found a stored code. Without it, Scan codes takes the full width.
- The Missing details marker.
- The repair card, when a repair waits for an answer. See [the repair card](#the-repair-card-on-the-car-screen).
- An "Otto's take" block. See [Otto's take](#ottos-take-on-the-car-screen).
- A Codes block. A row for each code has the code in `code`, a chip at the right, and the meaning under them in `body`. The empty lines are "No codes." and "Not scanned yet."
- A Health history block, when a scan has ever found a code or the car has at least two scans. See [Health history](#health-history).
- A "Check this car" block (`check_car`) with three ruled rows, each with a chevron. The names are in `heading` and the lines in `small` and `muted`.

| Row | Line | Opens |
| --- | --- | --- |
| "Recalls and complaints" | "What the US safety agency has on this model" | [Recalls and complaints](#recalls-and-complaints) |
| "The car's own tests" | "Misfire counts and system checks" | [The car's own tests](#the-cars-own-tests) |
| "Find a fluid leak" | "Match the drip, then see where to look" | [Find a fluid leak](#find-a-fluid-leak) |

- A Maintenance block (CP3). It lists the first three open items as checklist rows with no tick box, then a list row "Maintenance and logbook" whose second line gives the odometer and where it came from. When the odometer is not known, it says "Otto needs the odometer to work out what is due." and shows an "Add the odometer" tonal button that opens the Car details form.
- A Live data block with one list row, "Live data" in `heading` over "Watch the car's readings as they come in" in `small` and `muted`, and a chevron. It opens Live data.
- A Scan block with the line "Plug the adapter in, turn the ignition on, then scan." and a solid Scan button.
- The foot holds the call pill, "Call Otto" over "About" and the car's name, or "Return to call".

#### A car that is still checking itself

Clearing the codes, or a dead battery, resets the readiness monitors, which are the car's own checks. Until they finish, a scan finds no codes even when the fault is still there. So a car says "All clear" only when a scan read no codes, the engine light is off, and at most one monitor is not ready. The [EPA guidelines](https://dmv.ny.gov/brochure/what-do-you-mean-my-cars-not-ready) let a car from 2001 or later pass an emissions test with one monitor not ready, and some cars rarely finish their last one.

With two or more monitors not ready, the health word is "No codes so far", on Home, Garage, and Car. It takes the `card` fill and no icon.

| Screen | Line |
| --- | --- |
| Home | "Scanned 5 minutes ago. 3 of 7 monitors ready" |
| Car | "Scanned 5 minutes ago. 3 of 7 monitors are ready. Drive for a few days, then scan again." |

Kevin asked for the fix on 2026-12-22. These words are proposals that Kevin has not signed off.

### Account

Sign-in is optional and lives only in Settings. It links this phone's install to a user on Otto's server. The user's name, cars, logbook, and Otto's notes then stay the same on every phone that is signed in. Past calls, drives, and car photos stay on each phone. See [the accounts plan](../proposals/accounts.md) and [account sync](../account-sync.md). Kevin approved the sign-in part of this section as written on 2026-12-21.

[KEVIN: the words about sync are new. They are `account_about`, the `sync_*` lines, `delete_on_all_phones`, `delete_all_calls_on_all_phones`, `delete_account_about`, `delete_account_body`, `remember_calls_about`, `delete_my_data_account_stays`, and `my_data_deleted_account_stays_body`. The rule for the name at a sign-in is new too: the account's name now wins over the phone's.]

- An "Account" block (`account`) is the first block in Settings, above the Past calls block.
- Signed out, the block shows the `muted` line "Sign in to keep your cars, logbook and Otto's notes the same on all your phones. Past calls stay on this phone." (`account_about`), then the sign-in buttons, 10 dp apart.
  - Android shows one tonal button, "Continue with Google" (`account_google`), with Google's four-colour G mark, 20 dp, at the left of the words. Google's branding rules ask for the mark.
  - The iPhone shows "Sign in with Apple" first, then "Continue with Google". The Apple button is Apple's own `SignInWithAppleButton`, 52 dp high, with the pill radius, black in light and white in dark, as Apple's rules ask. The Google button is the tonal button with the G mark. App Store Guideline 4.8 asks for Apple sign-in beside Google sign-in.
  - While a sign-in runs, both buttons are off and the one pressed says "Signing in" (`account_signing_in`).
- Signed in, the block shows a row with the name in `heading`, or "Signed in" (`account_signed_in`) when there is no name, over "With Google" or "With Apple" (`account_with_google`, `account_with_apple`) in `small` and `muted`. Under the row sit the sync line, a tonal "Sign out" button (`sign_out`), then the `muted` line "Deletes your account, your name and your synced cars and notes from Otto's server, and signs out every phone that uses it. What this phone keeps stays." (`delete_account_about`), then a tonal "Delete my account" button (`delete_account`).
- The sync line is `small` and `muted`. It says how sync goes, and it changes in place, with no toast.

| Sync | Line |
| --- | --- |
| The first sync since the app started | "Syncing your cars and notes" (`sync_working`) |
| Everything is the same | "Your cars, logbook and Otto's notes are the same on all your phones." (`sync_in_step`) |
| The last try failed, such as with no signal | "Otto couldn't sync just now. It tries again by itself." (`sync_waiting`) |
| The account holds as much as it can | "Your account is full, so new cars and notes stay on this phone." (`sync_full`) |
| The server has no sync key secret | "Sync isn't set up yet. Your cars and notes stay on this phone." (`sync_not_set_up`) |
| The phone's data was synced with another account | "The cars and notes on this phone came from another account, so Otto doesn't sync them." (`sync_another_account`), then a tonal "Add them to this account" button (`sync_add_to_account`) |

- "Add them to this account" acts at once, with no sheet. The line then says that Otto syncs. Nothing goes to the account before that press.
- While the phone syncs, some sheets add a second paragraph under their body.
  - The sheets that delete a car, a logbook entry, or one call, and the sheet that forgets everything, add "You're signed in, so this happens on all your phones." (`delete_on_all_phones`).
  - The sheet that deletes all calls adds "You're signed in, so Otto forgets this on all your phones. The calls saved on your other phones stay." (`delete_all_calls_on_all_phones`), because calls do not sync but what Otto learned from them does.
  - They leave the paragraph out when the phone is signed out, when sync is not set up, and when the phone's data came from another account, because the delete then stays on this phone.
- Sign out acts at once, with no sheet, and shows the toast "Signed out" (`signed_out`). When the server cannot be reached, the app stays signed in and shows the failure toast "Otto couldn't sign you out. Try again." (`sign_out_failed`).
- "Delete my account" opens a sheet that works as the Delete my data sheet does. Title "Delete your account?" (`delete_account_title`). Body "Otto deletes your account, your name, your synced cars and notes, and what its server keeps about every phone signed in to it, including uploaded call transcripts. Cars, calls, and notes on this phone stay." (`delete_account_body`). Cancel, and a solid "Delete" (`delete`). While it deletes, both buttons are off and the solid one says "Deleting". When it works, the sheet says "Your account is deleted" (`account_deleted`) with Done, and Settings shows the signed-out block. When it fails, the sheet stays open, says "Nothing was deleted. Otto couldn't reach its server." (`account_not_deleted`) in `strong`, and the solid button says "Try again".
- A sign-in that fails shows a failure toast, and the block stays signed out. A sign-in that the user cancels shows nothing.
  - "Google sign-in isn't set up yet." (`sign_in_not_set_up`), or "Apple sign-in isn't set up yet." on the iPhone, when the build has no client id or the server answers `provider_not_configured`.
  - "Too many sign-in tries. Try again later." (`sign_in_too_many`) when the server answers `429`.
  - "Otto couldn't reach its server. Try again." (`sign_in_unreachable`) when the server cannot be reached or answers `provider_unavailable`.
  - "Otto couldn't sign you in. Try again." (`sign_in_failed`) for any other failure.
- On sign-in, the phone takes the account's name. An account that has no name takes the phone's. Apple gives the name only on the first sign-in, and the app sends it to the account when neither has one. After sign-in, a name that changes on one phone reaches the others.
- Delete my data signs this phone out too, and the account stays. Its signed-off lines do not change. When the phone's data was synced with an account that still holds it, its sheet adds "Your account keeps its copy of your cars and notes. Delete my account deletes that copy." (`delete_my_data_account_stays`). It does so signed in or signed out, and also when the data came from another account. When it works, the sheet then says "Otto deleted your data from this phone, and what its server kept about this phone. Your account keeps its copy of your cars and notes." (`my_data_deleted_account_stays_body`).

### Live data

Kevin asked on 2026-12-19 for live data screens like those of LEGION's head unit. This screen is prototype A of three. Drive history and the freeze frame screen are B and C. Live data opens from the Car screen without a call. While it is on screen and the app is in front, the app reads the car's live values once a second, as a call does, and keeps the last 5 minutes. Leaving the screen or the app ends the window, unless a call is up. `CarWatch.showLive` switches the live recorder on, and `LiveBoard` in `shared/garage` turns the recorder's window into what both apps draw. A call that starts or ends while the screen is open keeps the same window.

Live data shows these, top to bottom.

- A top bar with the back arrow, and the title "Live data" in `title`.
- A `small` line in `muted` under the title. While the car answers, it has an `ink` lamp and says "Reading N values from the car, once a second". When the adapter is plugged into a car other than the picked one, it says "from another car, Accord," with the car's name from the garage, or "from another car," for a car that is not in the garage. While Otto asks the car what it can read, the lamp is `muted` and the line says "Asking the car what it can read". With no adapter, a silent car, or a car that supports no live value, the line has no lamp and says "No adapter connected. Connect one to see live data.", "The car is not answering. Turn the ignition on.", or "This car shares none of the values Otto reads".
- The focus block, a block on `card`. It has the value's name as its head, in `label` and `muted`, then the newest value in `figure` with its unit in `subtitle` and `muted`, 4 dp apart. A value whose newest read failed, or is older than 5 s plus two of the adapter's latest sweeps, shows "Not read" in `muted`, in the unit's style. So does every value once the car stops answering or the adapter is gone, so that no old value reads as a live one. The chart and the stats stay. Then a 150 dp line chart of the last 5 minutes, 14 dp below the figure and 6 dp above its labels, drawn in `ink` at 2.5 dp with three 1 dp `quiet` rules at its top, middle, and bottom. The line scales to the value's own low and high in the window. A failed read breaks the line. A steady value draws a flat line across the middle. Under the chart, "5 min ago" at the left and "Now" at the right, in `small` and `muted`. Then, 14 dp below, the stats Low, High, and Average, drawn as the status block's stats.
- A tile for every other value, two to a row, 10 dp apart, as the Tile component. A tile has the name in `small` and `muted`, the newest value in `subtitle` with its unit in `small` and `muted`, 2 dp below, and a 34 dp sparkline in `ink` at 2 dp, 8 dp below. A lone last tile takes the whole row. Tapping a tile makes it the focus value. The focus starts on engine speed when the car supports it, and otherwise on the first value.
- A solid "Pause" button at the foot, 52 dp high. It freezes what is drawn, while the app keeps reading, and becomes "Resume". The screen has no button until it has a value to draw.

Values keep the names and units that the call uses, from `LivePid` and `LiveUnit`, with the first letter in capitals. A unit too long for a tile has a short form, `ShownUnit.short`, so timing advance reads "14.0 ° BTDC". Figures group thousands with a comma. The colour budget holds: the charts and the lamp are `ink` only, and the screen has no amber, because nothing on it is a fault.

The words on this screen and on its Car row are proposals that Kevin has not signed off. Android holds them as `live_*` strings, and the iPhone holds them in `LiveWords`.

### Drive history

Kevin picked prototype B of the live data study (`live-data-protos/B-history-*.png`), with the date as a button that opens a calendar, and days with no drives grayed out. Otto records the readings at the 10-second sweep that the drive alerts already run, so recording adds no wakeups. It records only a car in the garage. Each drive is one file in the `drives` folder, named from the car and the start time, and saved every 2 minutes and when the drive ends. A file is kept until the user deletes its car or uses Delete my data. The folder is left out of Android backup and transfer and out of iPhone backups, so a new phone starts with no drives. One hour of driving with all seven readings takes about 26 KB, so an hour a day takes about 10 MB a year.

The Car screen has a "Drive history" list row with a chevron under the Maintenance block. **Drive history** shows these.

- The title "Drive history" and the line "What Otto recorded on each drive".
- A date button in the car picker's style, with the day in `heading`, such as "Thursday 17 December", and the down chevron. Otto opens on the newest day with drives.
- The day's block, headed "Thursday, 3 drives". It holds a chip for each reading that has data that day, the picked one in `ink`. A chip uses the reading's short name from the Live data screen, such as "Long trim, bank 1", "Coolant", or "Voltage". `LivePid.shortLabelIn` holds the names for both screens. Under the chips, the day's average in `figure` with "°C average" in `subtitle` and `muted`, in the user's units. Then one chart of the reading across the day's drives. Each drive gets a share of the width by its length, with a small gap between drives, so that a day with drives hours apart is not mostly empty. The line is `ink`. A code that the car set during a drive is a `warning` dot with a `fault` rule down the chart, and the legend "Code set" sits under it. Three times sit under the chart: the first drive's start, the middle, and the last drive's end.
- A block with a row for each drive: the times in `heading`, such as "7:58 to 8:21", the length and distance in `small` and `muted`, such as "23 min, 14 km", and a line in `fault` for each code set, such as "P0171 set at 12:24". A row has no chevron yet.
- With no drives, the block says "No drives yet. Otto records readings while the adapter is connected on a drive."

The date button opens the **Pick a day** sheet. It shows a month, with arrows to earlier and later months that stop at the first month with drives and the current month. A day with drives is in `heading` and `ink`, and a tap picks it and closes the sheet. A day with no drives is in `body` and `line`, and cannot be tapped. The picked day is `onInk` on an `ink` circle. The foot holds a tonal "Close" button.

The normal-range line and the sentence about time out of range in prototype B wait for a table of normal ranges. A tap on a code marker does nothing yet. These words are proposals that Kevin has not signed off.

### Health history

Kevin picked option B, problems on a timeline, on 2026-12-22. The screen draws only what the garage already saves: the scans, the clears, the repairs, and their outcomes. `SavedCar.healthTimeline` in `shared/garage` works out everything that both apps show, except the words.

The chart covers the last 6 months, or the time since the first saved scan when that is shorter. Otto knows the car only at each scan, so a mark runs from the first scan that found a code to the last one.

The Car screen has a **Health history** block. The whole block opens the screen.

- The head "Health history" with a chevron.
- The headline in `subtitle`, such as "No codes since Nov 21" or "3 codes on, the first since Dec 8".
- Up to three code lanes, then the dates under them, and "And 2 more" when there are more lanes.

**Health history** shows these.

- The title "Health history", and a line with the car's name and the window, such as "Daily driver, last 6 months".
- The headline in `state`, and one `body` line about the last scan or clear.
- The chart. An Engine light lane comes first, when the light was on. Each code then has a lane with its meaning under it in `small`. A row of dots shows the scans, with their count. The dates come next, and a legend for the marks that the chart uses.
- A Repairs block. A row has the repair in `heading`, its date at the right, and whether it held.
- An Earlier block, for codes last seen before the window.
- The call pill at the foot, as on Car.

A lane is 20 dp high, with a 2 dp `segmentOff` line through it and 14 dp marks. A stored code and the engine light are `warning`, a pending code is `line`, and a repair is an `ink` ring. A mark for a single scan is a round dot. The right end of a lane says "On now", "Fixed Sep 5", or "Last seen Nov 20". It says "Fixed" only when scans proved the repair. A screen reader reads each lane as one sentence with its dates.

A repair has one of these lines.

| When | Line |
| --- | --- |
| Scans proved it | "Fixed it. P0171 stayed away." |
| A scan found the code again | "Didn't fix it. P0171 came back Aug 16.", in `fault` |
| Scans proved it, and a later scan found the code again | "It worked at first. P0171 came back Dec 8.", in `fault` |
| Only the user said how it went | "You said it worked." or "You said it didn't work." |
| Nothing has settled it | "Too soon to tell. Otto checks it with each scan." A repair for no code drops the second sentence, because a scan cannot check it. |

A repair with only a rough date says "About Sep", and its ring sits at the estimate. Dates before the window carry their year. When dates collide at a large text size, some are left out.

These words are proposals that Kevin has not signed off.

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

The switch row "Car alerts" (`car_alerts`) in the Notifications block of Settings, under Recall alerts, turns these notifications off. Its line is "A notification when the car sets a code or runs hot while you drive. Off means no warning, also for an overheating engine." (`car_alerts_about`). It starts on. What Otto says in a call stays the same.

[KEVIN: the switch's words above and every line below are proposals. Kevin has not signed off this copy.]

| Key | Text |
| --- | --- |
| `drive_alert_channel` | "Car alerts", the channel name in Android's settings |
| `drive_alert_channel_about` | "Tells you about a new trouble code, an engine running hot, a fuel trim swing, or a car that stops answering while Otto is connected to it." |
| `drive_alert_code` | "New code %1$s", the title for one new stored code. The text is the code's meaning for the selected car's make, with the same words as the Car screen: the generic title, `code_meaning_maker_listed`, `code_meaning_maker_specific`, or `code_meaning_unknown`. |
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

The call screen sits on `callPage`. The call bar is hidden on it. Text and icons on the page are `onCall`.

| Part | Spec |
| --- | --- |
| Top bar | Back arrow. "Otto" in `subtitle`. Under it a `small` line, the car's name, and "N of 6 details" while setup or the call-start check counts details. The call time at the right, in `subtitle`. |
| State block | The state word in `hero`, at the left, 24 dp from the side, announced as a status. The 24-segment meter sits 18 dp under it. A voice call shows no words from the call here. |
| Card stage | In a voice call with the chat closed, fills the space between the state block and the keys: one card, and under it a row of card dots, one for each card shown in this call. See Cards in the Focus layout. |
| Transcript | In Chat only, or when the user opens Chat during a voice call, fills the space between the state block and the keys. Anchored at the bottom. The newest line sits last. Each line is a chat line. See the Chat line component. A spoken line still in progress ends in the caret. A photo the user sent shows as a 168 x 112 dp image, and the line says "Photo sent to Otto". A voice call with the chat closed shows no transcript, but Past calls still saves it. |
| Message field | Shown in Chat only mode, while the chat is open during a voice call, and while the call is muted. A 56 dp field with the placeholder "Message Otto", 8 dp gap, and a 56 dp round send key with the Send icon. On `callPage` the field is `card` with no edge, and the send key is drawn as a call key that is on. |
| Keys | One row of five call keys, 16 dp from each side and spread evenly: Mute, Speaker, Chat, Photo, and App. Each key has its label 8 dp below. |
| Hang up | The Hang up pill, 18 dp under the key labels and 14 dp above the bottom of the screen. |
| Photo menu | Rows "Take a photo" and "Choose a photo". |

The call states in order for a normal call are Ringing, Recorded pickup (Talking, "Otto here." plays at once), Greeting (Talking, only if the model has it ready within 2.5 s), Listening, Thinking, and Answer (Talking). A photo is a Thinking step, and then an Answer follows.

While a phone call holds a spoken call (#195), the state word is "On hold", `call_on_hold`, and the meter is still. The call bar says "On hold" too. When another app took the audio for good, or Android refused it, a `small` line under the meter says "Tap Speaker to resume", `call_hold_tap_speaker`. A call in Chat only and an ended call never show either. Kevin signed off this copy on #195, on 2026-12-13.

When a voice vendor's account cannot serve calls, the call ends at once, the state word is "Call ended", and a banner in the notices says why. Its title is "Otto can't talk right now", `call_account_stopped`, and its line names the service and the fix. The iPhone shows the same banner under the meter. See [direct voice](../direct-voice.md#when-an-account-runs-out). [KEVIN: this copy is a proposal. Kevin has not signed it off.]

| Key | Line |
| --- | --- |
| `call_account_cartesia_credits` | "The voice service (Cartesia) is out of credits. Top up at play.cartesia.ai." |
| `call_account_bedrock_credits` | "The model service (Amazon Bedrock) is out of credits. Check billing in the AWS console." |
| `call_account_bedrock_quota` | "The model service (Amazon Bedrock) hit its usage limit. Check its quotas in the AWS console." |
| `call_account_bedrock_access` | "The model service (Amazon Bedrock) refused Otto's key. Check model access in the AWS console." |
| `call_account_app_unconfirmed` | "Otto couldn't confirm that this copy of the app is genuine. Check your connection, update Otto, and try again." It shows only when [the app check](../app-check.md) refuses the phone. |

#### Cards in the Focus layout (#318)

Kevin ruled on #318, on 2026-12-15, that the call screen uses direction A, Focus: one big card at a time under Otto's state, a row of card dots that steps back through this call's cards, and no live transcript on the call screen. The dots were squares in the Cluster build. Past calls still saves the transcript. Picture and diagram cards were parked until Kevin asked for the guided test and leak cards on 2026-12-20. Kevin has not signed off the prototype's card wording.

- **No caption.** Kevin ruled on 2026-12-17 that a voice call shows no caption either, because it lagged behind the speech and did not make sense. The caption under the meter from #318 is gone on both apps.
- **Card.** One card fills the stage, with 20 dp above it and 12 dp at the sides, and scrolls when it overflows. The card is a `card` block with `ink` content: 28 dp, 18 dp padding above, 22 dp at the sides, 24 dp below, 22 dp under the head row, and 8 dp between the other parts. The head row holds a `small` label in `muted` on the left and a `small` source in `muted` on the right. A swipe left or right moves to the next or the earlier card. A new card slides in to replace the shown card. Under reduced motion a new card or a tapped dot shows at once.
- **Card dots.** A centred row under the card, 12 dp below it. One 44 dp dot for each card shown in this call, in order, 8 dp apart, each inside a 48 dp touch target. When the dots do not fit, the row scrolls sideways and keeps the shown card's dot in view. A dot is a `callKey` disc with the card kind's glyph at 22 dp in `onCall`. The shown card's dot is an `onCall` disc with the glyph in `call`. A tap or a swipe shows that card until a new card arrives. TalkBack reads the dots as one group, with each card's label and its code or value name.
- **When a card shows.** Otto never picks a card, and the model has no card tool. A trouble code card shows when Otto's reply names a code from the latest scan of the car the call is about, the user's own car or a guest car. The code can be written, as "P0420" or "P0420s", or spelled out, as "P zero four two zero", "P zero four twenty", or "P-O-4-2-0". Digits never join across punctuation, so "P zero four twenty. One" is not P0421. A live gauge card shows when a live data tool result comes back in the turn, or when Otto answers from the live data without the tool while the car is being sampled. Each turn shows at most one gauge this way. A value's full name in the user's words wins first, so "long term fuel trim bank 2" shows bank 2. Otherwise it shows the value whose name the user's words fit best, whole or shortened, so "coolant temp" shows coolant temperature. The fit needs two words of the name, or one word that only that value has and that is not a general word such as "level", "speed", or "engine", so "oil level" shows no fuel level gauge. When the words fit no value, or fit two equally, no gauge shows. A code card counts only the words the user heard. When the user cuts Otto off, a code in words Otto had not said yet, or a code cut partway, shows no card. In Chat only, text on screen counts as heard. Every value on a card comes from the car facts, the live data, or the adapter picks, never from Otto's words. A card leaves out any row that no app data supplies. When the call moves to another car, to another guest car, or the user picks another car mid-call, the code cards go, and the adapter cards stay. They also go when the adapter reads a guest car a second time. When Otto names a code card that is already shown in this call, a card the user tapped or swiped to stays shown. A gauge shown again clears the tapped dot.
- **Trouble code card.** The engine glyph. Head "Trouble code" and "From the car". The engine icon at 32 dp in `fault`, or in `ink` for a code the car holds only as pending, as the neutral Pending chip, the code in `code` at 40 sp on a 44 sp line, and the code's meaning from the code table in `heading`. No chip, severity, keep-driving row, or longer text yet, because no tool result supplies them.
- **Live gauge card.** The `gauge` glyph, a tachometer ring open at the bottom with a needle. Kevin picked it, option A, on #318 on 2026-12-15. Head "Live" and "From the car, each second". The value's name in `heading`. Under it the newest value in `figure`, then its unit in `subtitle` and `muted`. A 12-segment bar, 10 dp high, lights the newest value's place between the lowest and highest values in the live window, and lights half the bar while those two are equal. Under it, "Low" at the left and "High" at the right with those values in `small`, in `muted`. It updates each second from the live data. It says "Not read" when no value was read, when the newest read failed or is older than 5 s plus two of the adapter's latest sweeps, so a slow adapter does not flash it between reads, or when the car stopped answering. After hang-up it says "Call ended", and the head says "From the car".
- **Adapter card.** The `link` glyph. Head "Adapter" and "Works with Otto". It shows when Otto's words name the brand of one of the adapter picks in `AdapterPicks.kt`, such as "OBDLink" or "Veepeak", in any case and with or without a space or hyphen inside it. Words that say "connected", or that say "your" before the brand, show none. The pick's name in `heading`, "About $80" in `subtitle`, the pick's note in `body` and `muted`, and a full-width tonal **View on Amazon** button that opens the pick's Amazon listing. A move to another car keeps it. Kevin asked for it on 2026-12-20. Its copy is proposed and not signed off.

- **Guided test card.** Kevin asked on 2026-12-20 for pictures of guided tests as call cards. The `check` glyph. Head "Guided test" and "From the live data". It shows when `code_playbook` returns a playbook with a live test, and the next look-up of the same code replaces it in place. The code in `code`, the test's name in `heading`, then one ruled row per step: a 48 dp pictogram, the step in `strong` with its target in `small` and `muted`, and "Done" in `muted` or "To do" in `ink` at the right. The pictograms are a thermometer for a warm-up, a road for a drive, a tachometer with the target rpm band lit for an idle or a parked hold, and a speedometer lit from the lowest speed for a cruise. Under the rows, the verdict line for each bank, or why the test cannot run yet. Proposal: Kevin has not signed off the copy or the pictograms.
- **Leak card.** Kevin asked on 2026-12-20 for a card that shows where to check for a vacuum leak, starting with BMW, Jeep, Ford, and Honda. The `engine` glyph. Head "Where to look" and "From repair sites". It shows with the guided test card when the code's playbook names a vacuum leak, and when the user's words name a vacuum, boost, or intake leak, a vacuum hose, or a hiss. The engine's name in `heading`, or "Any engine" when the car's engine has no list. A top view of the engine bay with the front of the car at the top: the engine as it sits in that car, lengthwise or crosswise, the air box and intake hose, or the charge pipe and the intercooler on a turbo, and a numbered `ink` pin on each spot. A hose, valve, cap, or brake booster is drawn only when the engine's list names it. Under it, in `small` and `muted`, "Simplified top view. Hoses can run differently on your car.", or "A typical engine from above, not a map of yours." when no source gives the engine's layout. Then the numbered spots, each with how to check it at home, and the sites the spots come from. The spots come from `docs/notes/vacuum-leak-spots.md`. Kevin approved the drawing in a mockup on 2026-12-21. He has not signed off the spots' copy.
- **Misfire card.** Kevin asked on 2026-12-21 for better diagrams, and approved this card in a mockup that day. The `engine` glyph. Head "Which cylinder" (`card_misfire_label`) and "From the car". It shows when `code_playbook` returns P0300 to P0312 and the code, the car's counts, or the scans name a cylinder. The guided test card stays in front while the test has steps left. The code in `code`, "Cylinder 2 is misfiring" in `heading`, then the engine from above with a numbered coil on each cylinder. The misfiring one sits on `warning`, and its count from the car is in a `warning` pill. The other counts are `muted`. Two `ink` arrows show the coil swap with the next cylinder back in the same bank. Under it, what the counts cover and "Cylinder 1 is at the belt end.", then the steps: swap the coils, clear the code and drive, scan again.
  - After a scan or the counts show the misfire on another cylinder, the same card says "The misfire moved from 2 to 3", with a dashed `warning` ring on the old cylinder. The app does not know if the user swapped the coils, so the line under it starts with "If you swapped those coils".
  - The layout and the numbers come from [the cylinder numbering note](../notes/cylinder-numbering.md). An engine with no source there gets the cylinders as discs in a numbered row and "Numbered in order, not a map of your engine."
  - An engine whose cylinders share ignition coils, such as the Jeep 4.0, shows plain numbered cylinders, no arrows, and the spark plug as the first step.
  - Nothing on the card moves.
- **Sketches.** `shared/voice` draws every sketch and pictogram as plain shapes in widths of the sketch: strokes, filled boxes, filled shapes, dots, words, and numbered pins, each with a tone. Both apps only paint them, so a position lives in one place. One engine drawing serves the leak and misfire cards. The guided test, leak, and misfire cards belong to the car, and go when the call moves to another car.

Kevin signed off the card copy on #318 on 2026-12-15: "Trouble code" (`card_code_label`), "From the car" (`card_from_the_car`), "Live" (`card_live_label`), "From the car, each second" (`card_each_second`), "Not read" (`card_not_read`), "Low %1$s" (`card_low`), and "High %1$s" (`card_high`).

Android and the iPhone both build the Focus layout and both card kinds. The iPhone's screenshots show fixed cards.

The prototype's scale row shows a normal range, but the app has no normal range for a live value yet, so the card shows the lowest and highest values seen instead. "Stored" and "Pending" chips, "Severity", and "Keep driving" are not built, because no tool result supplies them.

#### Mute and the Speaker key (#220)

Kevin ruled on #220, on 2026-12-13, that a Mute key turns the mic off, and that Otto keeps talking and hears nothing until the user unmutes. One Speaker key replaces the Speaker and Earpiece keys and toggles the speaker on and off, as a phone's call screen does. Off means the earpiece, or the car when Bluetooth is up. Chat only stays.

Kevin decided four of the items below on #220, on 2026-12-13: where Speaker starts, the loudspeaker fallback, a typed message while muted, and a mute in the middle of a question. Each is marked Decided. Every other item is a proposal for Kevin. The build follows all of them today.

- **Keys.** The row starts with Mute, Speaker, and Chat, in that order, as a phone's call screen puts Mute first. Mute takes the Earpiece key's place. The icons are the solid Punched `mute.svg` and `speaker.svg`. Each key is a toggle: on, it has the `onCall` disc and a `call` icon. Mute is on while the call is muted. Speaker is on while the phone's loudspeaker plays the call. Chat is on in Chat only and while the chat is open during a voice call.
- **Where Speaker routes.** Proposal: the table below holds the routes. Decided: a voice call starts with the speaker off when the car's Bluetooth is up, so the call plays in the car, as Kevin ruled on #195. With no car, it starts with the speaker on, as before. A car that connects mid-call takes the call, and the Speaker key turns off. A car that drops while the speaker is off hands the call to the loudspeaker, and the Speaker key turns on. A car that drops while the speaker is on changes nothing. "The car" means any Bluetooth call device, so a headset counts too.

  | Speaker key | Car's Bluetooth up | Car's Bluetooth down |
  | --- | --- | --- |
  | On | The phone's loudspeaker | The phone's loudspeaker |
  | Off | The car | The earpiece |

- **Chat.** Kevin decided this item on 2026-12-18. During a voice call, a tap on Chat opens the chat, with the transcript and the message field, and the call goes on. Otto keeps listening and talking, the audio route does not change, and the user can type and send photos. A second tap closes the chat. A call that started in Chat only has no voice yet, so a tap on Chat there turns Chat only off and returns to the route a new call would take: the car when it is up, else the loudspeaker. A tap on Speaker in Chat only turns the speaker on.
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
| Update required | Built | A `label` "Otto · your mechanic", the `state` headline "Update Otto to keep going", a `lead` line in `muted`, and the solid button "Update" at the foot. It replaces the whole app. These words are proposals that Kevin has not signed off. | The headline | Google Play's update on Android, and the store page on the iPhone. |
| Update ready | Built | A sheet over the current screen: "A new version of Otto is ready", one `body` line, "Not now" and "Update". | None. It is a sheet. | As above. Not now closes it. |
| First run | #93 | Home while the garage is empty. A `state` headline, a `lead` line, and the choices at the foot. See the First run list below. | The headline | Call Otto to Set up by call. Chat with Otto to Set up by chat. Open the garage to Garage. Settings icon to Settings. |
| Set up by chat | #93 | Top bar with a back arrow, title "Otto", a `label` "Setting up your first car", and a Call icon button. A chat transcript, quick replies, and a message field with the send key. Steps below. | The newest line from Otto | Back to Home. Call icon switches to Set up by call. The last reply "Open" and the car's name goes to Car. |
| Set up by call | #93 | The call screen. The sub line says "Setting up your first car" until the car exists, then the car's name and "N of 6 details". Steps below. | The state word | As Call. |
| Add car, found by scan | #93 | Car details form with the sub line "Found by scan", the found details, and the details still needed. See the Add car list below. | The headline | Back to the screen it came from. Text button to Add car, by hand. Add car to Car, with the toast "Car added". |
| Add car, by hand | #93 | Car details form with the sub line "Added by hand" and the `state` headline "Add a car". It shows a first field "VIN, optional", with 17 characters of capitals and digits, and then every detail field. The text button says "Read the VIN from the car". | The headline | As above. The text button goes to Add car, found by scan. |
| Car details form | Built | The car's details as fields. See the Car details form list below. | The headline | Back to the screen it came from. Save to Car, or to Recalls and complaints when that opened the form, with the toast "Details saved". |
| Missing details marker | #93 | See the component. It appears on Home, Garage, and Car. | None. It is a marker. | Car details form |
| Call-start check | #93 | The call screen. One ring, the recorded pickup, then a first question that begins "Before we start" in place of the greeting. One question each turn. Each answer is acknowledged and the next question follows. The last step says "That's all I need" and asks what is wrong with the car. The sub line counts "N of 6 details", except when only the old odometer is asked. | The state word | As Call. |

**First run** shows these.

- A top bar with the `label` "Otto · your mechanic" in `muted` at the left and a Settings icon button at the right.
- The `state` headline "Set up your first car".
- Under it, a `lead` line in `muted`: "Otto asks what he needs to know about your car and saves your answers."
- At the foot, top to bottom: a `label` "Do it with Otto", the call pill "Call Otto" with no second line, the transcript notice, the tonal button "Chat with Otto" at full width, and the text button "Open the garage".
- The transcript notice sits under "Call Otto", as one `small` line in `muted`: "Otto keeps a text transcript of your calls to get better. No audio. Turn it off in Settings." Kevin ruled this on 2026-12-12 in #93. Otto does not say it in the call.
- "Open the garage" goes to Garage, where the user can add a car by hand or scan one.

**Add car, found by scan** shows these.

- The title "New car", the sub line "Found by scan", the `state` headline "New car found", and a `body` line.
- A Found block that lists the VIN, "Read from the car", and the year, "From the VIN". The note in the block head says "Not asked".
- An "Otto still needs" block with a field for each detail the scan did not give.
- The optional name field.
- The text button "Not this car? Add one by hand".
- At the foot, the solid "Add car".

**Car details form** shows these.

- The title "Car details", the car's name as the sub line, and a `state` headline that says "N details missing", or "All details known".
- A block headed "Otto still needs", or "What you told Otto" when nothing is missing, with a field for each detail. The note in the block head says "Leave any empty".
- At the foot, the solid "Save". It stays off while a field holds something that Otto cannot read.

The form has no name or VIN field, because Rename and the VIN sheet on Car hold those. The odometer field shows only while the car has no reading or when Otto needs a newer one, because the Odometer sheet corrects the rest. The form opens with what Otto knows, wherever it came from. Only a field that the user changes counts as typed. A field that the user empties goes back to what the VIN says. `CarDetailsForm` in `shared/garage` holds these rules for both apps.

The form uses these detail fields.

| Field | Input | Help line |
| --- | --- | --- |
| VIN, optional (by hand only) | 17 capitals and digits | "17 characters, on the door jamb or under the windscreen. Otto fills in what the VIN gives." |
| Make | Text | "Who built it. For example, Subaru." |
| Model | Text | "For example, Outback." |
| Year | Number | "The model year." |
| Engine | Text | "For example, 2.5 L. It is on the engine cover or in the handbook." |
| Fuel type | Four-part choice, Gasoline, Diesel, Hybrid, Electric | none |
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
| Maintenance | CP3 | The summary, the odometer, the upcoming service checklist, and three rows. See the Maintenance list below. | The summary | Back to Car. Tick opens the Log sheet. Update and the banner open the Odometer sheet. Rows go to Logbook, Service intervals, and Share car history. |
| Log sheet | CP3 | A sheet with the date, the mileage, a receipt photo, and a note. See the Log sheet list below. | The item name | Save closes the sheet, ticks the item, adds a logbook entry, and shows "Saved to the logbook". |
| Odometer sheet | CP3 | A sheet. A `label` "Odometer". The title "What does the odometer show?" A `body` line that says why Otto asks. A large field in `figure`, the unit "mi", and the line "Last reading" with the miles and where it came from. The foot holds "Not now" and "Save". | The title | Save closes the sheet and shows "Odometer saved". |
| Logbook | CP3 | Title "Logbook" with the car's name. A line with the count and "newest first", and a Share button. A row for each entry with the date in `label`, the item in `heading`, and the mileage in `code` with its case kept. At the right a receipt thumbnail, or the `label` "No receipt". The empty line is "No entries yet. Tick a service item when it is done, and it lands here." | The title | Back to Maintenance. Share to Share car history. A row to Logbook entry. |
| Logbook entry | CP3 | Title is the item's name, with the car's name. Two tiles, Date and Mileage, with the values in `subtitle`. A Note block, or "No note." A Receipt block with the photo, or "No receipt photo." and a tonal button "Add a receipt photo". An "Edit entry" tonal button. | The title | Back to Logbook. |
| Service intervals | CP3 | Title "Service intervals" with the car's name. The line "An item comes due at the distance or the time, whichever comes first. Leave one empty to use only the other." A block for each item, headed with its name, and two fields, "Every" in miles and "Or every" in months. The foot holds the solid "Save intervals". | The title | Back to Maintenance. Save returns to Maintenance with "Intervals saved". |
| Share car history | Built | What the buyer sees, and a preview. See the Share car history list below. | The title | Back to the screen it came from, Maintenance, Logbook, or Health history. |
| Give to the new owner | Built | What moves with the car, what stays, and how far the link got. See the Give to the new owner list below. | The title | Back to Share car history. Deleting the car goes to Home. |
| A car for your garage | Built | The car that a link offers. See the A car for your garage list below. | The title | It covers the open screen. Adding the car opens Car. Not now, Close, and Back return to what was open. |
| Share scan | Built | What the mechanic sees, and a preview. See the Share scan list below. | The title | Back to the screen it came from, Car or Codes. |

**Maintenance** shows these.

- The title "Maintenance" in `title`, with the car's name under it in `small` and `muted`.
- A status block with the summary in `state`: "N overdue, N due", "Nothing due", or "No records yet". Under it a `body` line, "Next:" with the item and when it is due. The block is `alert` when an item is due or overdue, and `card` otherwise. It has no icon and no stats.
- An Odometer block with the reading in `title`, a `small` line in `muted` saying where it came from, and an Update tonal button at the right, or a banner when the reading is old.
- An "Upcoming service" block with the note "Tick when done" and a checklist row for each item.
- A block of three list rows: Logbook, Service intervals, and Share car history.

**Log sheet** shows these.

- A sheet titled with the item. It has a `label` "Log service" and a close icon button.
- A Date field that starts on today, with the help "Starts on today. Change it if the work was done earlier."
- A Mileage field with the unit "mi".
- An optional receipt photo with the buttons "Take a photo" and "Choose a photo", or a thumbnail and a Remove button.
- An optional note with the placeholder "Oil grade, parts, who did the work".
- At the foot, Cancel and "Save to logbook".

**Share car history** shows these. Maintenance's third row, "Share car history" with the line "A report for a buyer", Logbook's Share button, and the Share button on Health history open it. Back returns to the screen that opened it. It replaced Share logbook on 2026-12-22, when Kevin asked for one report of the maintenance and the health of a car for sale, made so that a change to it shows.

- The title "Share car history" with the car's name.
- The line "A report for a buyer. You choose what it shows."
- A "Show to the buyer" block with three switch rows. VIN is on, with the help "So a buyer can match the report to the car". Health history is on, with the help "Codes the car had, repairs, and whether they worked". Details is off, with the help "Cost, who did the work, and your note on each entry".
- A "What the buyer sees" block with the shared page. It holds the label "Car history report", the car's year, make, and model, or its name, the VIN and whether the car reported it, the last mileage that was read and where it came from, the number of saved scans, and the share date. A line names what the seller left out. Under them come the health sections, then up to three rows of "Maintenance and codes" and "and N more". With nothing to share it says "No scans or entries yet".
- The line "Otto seals the PDF, so a buyer can check that nobody changed it. The spreadsheet has no seal."
- At the foot, the solid "Make PDF", which says "Making it" while Otto works, and the second button "Make spreadsheet". Both open the system share sheet. A PDF that got no seal leaves a line above the buttons, "Otto couldn't seal this PDF. Make it again when you're online."

The PDF is US Letter. Each page ends with "Made with Otto · Page N of M". An entry that the owner logged says "Added by the owner", because Otto did not check it. The page carries no health score.

`SharedHistory` in `shared/garage` decides what the buyer sees, so a switch that is off drops its part before either app draws it, and `LeftOut` names it on the page. An estimated mileage is never shared. `SealedReports` adds the seal. See [report seals](../../backend/README.md#report-seals). The spreadsheet is a CSV file with the same rows and a Source column. The copy is a proposal for Kevin.

**Give to the new owner** shows these. The row "Give to the new owner" with the line "A link that puts this car in their Otto" opens it from Share car history. Kevin asked for the link on 2026-12-22, and picked the locked copy on our server for up to 7 days.

- The title "Give to the new owner" with the car's name.
- Before the link is made, a line that says what the screen is for. While it waits, a block "Waiting for the new owner" with the time the link stops. While the new owner's phone adds the car, a block "The new owner is adding it" that says to keep the copy. Once their phone has saved it, a block "The new owner has it".
- Until the car is taken, a block "What the new owner gets", a block "What stays with you", and two lines on who can use the link and what our server keeps.
- At the foot, "Make the link", then "Send the link" and "Cancel the link", then "Check again", then "Delete from my garage", which asks first. A call locks the delete, as it does in the garage.

**A car for your garage** opens over any screen but the call when the user opens a link.

- The car's year, make, and model, the VIN, the last mileage that was read, the saved scans, and the number of services and repairs. A line says when it was sent and whether the real Otto app sent it.
- When the garage already has that VIN, a line that names the car the history goes into.
- A line that asks the user to compare the VIN with the car, and says that Otto did not check what the seller typed.
- At the foot, "Add this car" or "Add the history", and "Not now". Nothing is saved before that tap, and a call locks it, because adding a car selects it.
- A link that ended, was taken, or cannot be read shows a block that says so. A lost connection adds "Try again". The seller's own link says so and stays unused.

A car with history from an earlier owner says so in About this car and in a shared report. `CarHandovers` and `HandoverDesk` in `shared/garage` hold the rules for both apps. See [car transfers](../../backend/README.md#car-transfers). The copy is a proposal for Kevin.

**Share scan** shows these. The row "Share scan" with the line "A PDF for a mechanic" opens it from Car and from Codes, once the car has a scan. Back returns to the screen that opened it. Kevin asked for it on 2026-12-22.

- The title "Share scan" with the car's name.
- The line "A PDF of the last scan. You choose what it shows."
- A "Show to the mechanic" block with two switch rows, both off at first: VIN, and "Otto's guess". The second row shows only when Otto ranked causes for a code that the last scan found.
- A "What the mechanic sees" block with the shared page. It holds the label "Vehicle scan report", the car, its engine, "VIN not shown" or the VIN, the mileage with where it came from and its date, and the time of the scan. Then come the codes with their meanings and kinds, the freeze frame, and the readiness monitors. A part that did not read says so.
- At the foot, the solid "Make PDF". It makes a US Letter PDF of the same page and opens the system share sheet.

The page keeps what the car reported apart from what Otto thinks. The freeze frame shows values with no High or Low, because those are Otto's reading of them. Otto's ranked causes print last, under "Otto's guess, not from the car". The page never shows a repair cost, because Kevin does not want a mechanic to see one. `SharedScan` in `shared/garage` decides what the mechanic sees. The copy is a proposal for Kevin.

A tick on a checklist row opens the Log sheet. It does not tick the box at once. The box ticks when the user saves.

A checklist row shows these chips. Overdue is `warning`. Due is `alert`. Soon is neutral. An item on track shows no chip.

Due lines. Overdue shows the miles over. Due shows a date and how many days away. Other lines show "In" the miles "or by" a date. An item with no record shows "No record yet" and the line "Tick it when it is next done".

#### The maintenance log slice (#154)

Issue #154 builds the first slice of this section: the log, Otto filling it on a call, and the Car screen showing it. The Maintenance screen, the Log sheet, intervals, and sharing are not built yet. Until intervals exist, the Car screen's Maintenance block lists the log entries, newest first, instead of the first three open items. Each row follows the Logbook row: the date in `label`, the item in `heading`, and the mileage in `code`. A row has no receipt column, because the slice keeps no receipts.

Issue #486 lets an entry hold the user's own words for the work, such as "Replaced the serpentine belt", as well as one of the three listed items. Only the listed items count toward the due rows. Otto saves such an entry on a call. By hand, the Maintenance block's tonal button "Add a logbook entry" opens a sheet with the `label` "Logbook" and the title "New entry". The sheet has the Log sheet's Date and Mileage fields, a "What was done" field with the placeholder "Oil change, new belt, who did the work", and the foot buttons Cancel and "Save to logbook". Save shows "Saved to the logbook".

Eval-set E5 links a repair to the open diagnosis it fixed. When the car has an open diagnosis, the New entry sheet adds a `label` "For which problem?" under "What was done", with a chip for each open diagnosis, named by its codes, and a chip "Not for a code", which starts picked. Picking a code adds a `label` "What fixed it?" with a chip for each repair kind the diagnosis ranked, in its order, then "Something else". Save stays off until a kind is picked. The chips wrap onto more lines and work like the Logbook filter chips: the picked one is the Selected chip, the rest are neutral, and each sits in a 48 dp target. A kind chip names the repair kind in words, such as "Front oxygen sensor". The sheet for a ticked service and the edit sheet have no picker. The Car screen has no place yet for the fix and whether it held, so it shows neither. The copy is a proposal for Kevin.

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

#### Otto's take on the Car screen

Kevin asked on 2026-12-20 for a short list of next steps on each car's Car screen, such as what to fix next and which service is coming up. The block sits under the Missing details marker and the repair card, above Codes, on both apps. `SavedCar.ottosTake` in `shared/garage` builds it from data the app already saves: the last scan's codes, the diagnoses that Otto saved after code calls, the service due rows, and the open issues that Otto remembers. It makes no model call. Open issues are left out while Remember between calls is off.

The block shows at most three steps, one `body` line each, split by rules, in this order. For each code, only its newest diagnosis counts.

| Step | When | Text |
| --- | --- | --- |
| Code came back | A logged fix failed, and the code is on in the last scan | "P0171 came back after the vacuum leak fix. Call Otto about what's next." |
| Fix first | An open diagnosis, and its code is on in the last scan | "For P0171, check the vacuum leak first, then the MAF sensor." |
| Service overdue | Each overdue item | "Oil change. Overdue by about 200 mi and 48 days." |
| Code with no diagnosis | The codes on in the last scan that no diagnosis step covers, in one line | "P0420 is on. Call Otto to find the cause." |
| Confirm the fix | A logged fix that no scan has judged yet, and that the repair card does not ask about | "Scan in about two weeks to check the vacuum leak fix cleared P0171." |
| Open issue | Each open issue Otto remembers about the car, newest first | "Still open: Shakes above 60 mph" |
| Next service | The most urgent item that is not overdue | "Tire rotation. Due in about 400 mi or 13 days." |

A fix logged as "something else" drops the fix's name, as in "P0171 came back after the fix." With no step, the block says "Nothing needs you right now." when the car is clear, "Nothing to fix so far. Otto can say more after your next scan." when it is [still checking itself](#a-car-that-is-still-checking-itself), and "Scan the car so Otto can weigh in." otherwise. These words are proposals that Kevin has not signed off.

Kevin asked on 2026-12-20 for a call button on each step. Each step row ends in a call key: a 44 dp `sunk` disc in a 48 dp target, with the 22 dp dial in `ink`. It stays off jade, because the colour budget keeps jade to the call surfaces. Its spoken label is "Call Otto about this". A tap selects the car and starts a call that opens with the step's ask in place of the greeting. The ask shows as the user's first line, and Otto answers it by voice. While the keys show, the head carries the note "Tap to call Otto about it". The keys and the note hide while a call is live, when the foot says "Return to call". The all clear and scan lines have no key. `TakeStep.callAsk` in `shared/cartools` picks the ask, and `CallAsk` in `shared/voice` holds its words.

| Step | Ask |
| --- | --- |
| Code came back | "P0171 came back after the vacuum leak fix. What now?" |
| Fix first | "Help me check the vacuum leak for P0171." |
| Service overdue, next service | "Help me with the oil change. Log it if I've done it." |
| Code with no diagnosis | "Help me find the cause of P0420." |
| Confirm the fix | "Did the vacuum leak fix clear P0171?" |
| Open issue | "Let's look at this: Shakes above 60 mph" |

The asks and the key's label are proposals that Kevin has not signed off.

#### The repair card on the Car screen

Kevin approved this card on 2026-12-21. Its words are proposals that he has not signed off. The card asks whether a repair worked, just above Otto's take, on both apps.

- The question is in `heading`: "Did the ignition coil fix it?" (`repair_tap_part`) for a new part, "Did fixing the vacuum leak take care of it?" (`repair_tap_fault`) for a fault that was fixed, and "Did the repair fix it?" (`repair_tap_unnamed`) for a repair logged as "something else". Under it, the codes or the problem, such as "P0301" or "A leak", in `small` and `muted`.
- Three tonal buttons, 48 dp high, that wrap when the text is large: "Yes" (`repair_tap_yes`), "No" (`repair_tap_no`), and "Not sure yet" (`repair_tap_not_sure`).
- A tap removes the card and shows one toast.

| Answer | Toast |
| --- | --- |
| Yes, with a code | "Thanks. Otto will check that no code comes back." |
| Yes, with no code | "Thanks. Otto noted that it worked." |
| No | "Sorry it didn't. Otto can look again on your next call." |
| Not sure yet | "Okay. Otto noted that you're not sure yet." |

It shows for one repair at a time, the newest that is 12 hours to 60 days old, that no scan has judged, and that the driver has not confirmed. After "Not sure yet" it stays away for 7 days. After Otto has asked twice on calls, it stays for 7 days more and then goes. Otto's take leaves that repair out while the card shows. `SavedCar.repairToTap` in `shared/garage` holds these rules for both apps.

#### Service due on the Car screen (#463)

Issue #463 works out when each item comes due, from one fixed table of intervals, whichever comes first: an oil change every 5,000 mi or 6 months, a tire rotation every 6,000 mi or 6 months, and a brake pad check every 12,000 mi or 12 months. An item is due soon within 500 mi or 30 days of its interval. Kevin picked the brake pad interval on 2026-12-21, from [the fact-check](../notes/fact-check-2026-12-21.md). The other two are a proposal for him. The Service intervals screen below lets a user change them for each car.

The Car screen's Maintenance block lists a due row for each item that has a log entry, above the log rows. A due row follows the checklist row with no tick box and no bar: the item in `heading`, the due line under it in `small`, and a chip at the right. The due line is `fault` for an overdue or due item, else `muted`. An overdue row has the chip "Overdue" in `warning`. A due row has the chip "Due" in `alert`. A row on track has no chip. An item with no log entry has no due row, because the quick check on a call asks for it.

| Key | Text |
| --- | --- |
| `service_brake_check` | "Brake pad check", the due row's name for brake pads |
| `service_overdue_by` | "Overdue by about %1$s", with the miles past, the time past, or both joined by `service_due_and`, such as "Overdue by about 200 mi and 48 days" |
| `service_due_in` | "Due in about %1$s", with the miles left if known and the time left, joined by `service_due_or`, such as "Due in about 400 mi or 5 months" |
| `service_due_and`, `service_due_or` | "%1$s and %2$s", "%1$s or %2$s" |
| `service_days`, `service_months` | "%1$d day" or "%1$d days" up to 59 days, then "%1$d month" or "%1$d months" |
| `service_chip_overdue`, `service_chip_due` | "Overdue", "Due" |

On a call, the facts gain one line, "- Service due:", with each overdue or due item, and Otto tells the user once, after the user's own question. With nothing overdue or due, the line is left out.

#### Maintenance, Logbook, and Logbook entry (#486)

Issue #486 builds the Maintenance screen, the Logbook screen, and the Logbook entry screen, with editing and deleting an entry. It leaves out the Odometer sheet, the tick on a checklist row and the Log sheet, receipt photos, and Share car history, so none of these screens shows a control for them. The Service intervals screen came later. See below. The words below are proposals that Kevin has not signed off.

The Car screen's Maintenance block lists up to three due rows, most urgent first, then the list row "Maintenance and logbook". The list row's second line is the odometer with where it came from, such as "93,342 mi, from the car" or "93,342 mi, you told Otto", or "Odometer not known yet". With no entry the block opens with the `maintenance_empty` line. The "Add a logbook entry" button moves to the Maintenance and Logbook screens.

**Maintenance** shows these, top to bottom.

- The title "Maintenance" in `title`, with the car's name under it in `small` and `muted`.
- The status block with no icon and no stats. The word is "N overdue, N due", with a zero part left out, or "Nothing due", or "No records yet" when no listed item has an entry. The `body` line is "Next:" with the most urgent logged item and its due line, such as "Next: Oil change. Due in about 400 mi or 5 months". It is left out with no records. The block is `alert` when an item is overdue or due, else `card`.
- An Odometer block headed "Odometer". The reading in `title`, and under it in `small` and `muted` "From the car" or "You told Otto", a comma, and the date. With no reading the block holds the line "Not known yet. Otto reads it at the next scan, or you can add it here." and the tonal "Add the odometer". When the last scan found that the car keeps its odometer to itself, the line is "This car does not report its odometer." instead. See the Odometer sheet below.
- An "Upcoming service" block with a due row for every service item. An item with no entry has the due line "No record yet" in `muted` and no chip. Under the rows sits the tonal "Add a logbook entry".
- A block with the list rows "Logbook", its second line "N entries" or "No entries yet", and "Service intervals", its second line "When each service comes due".

**Logbook** reads like a paper logbook: one table, newest first. Kevin picked the ledger prototype. It shows these, top to bottom.

- The title "Logbook". Its line is the car's name, then " · " and "N entries" or "1 entry". N counts service entries, not code rows. With no entry the line is the car's name alone.
- Filter chips All, Service, and Codes, 8 dp apart, each in a 48 dp target. The picked chip is `selected` and the others are neutral. Service shows service entries. Codes shows the code rows and the code clears. The chips are left out when the logbook is empty.
- A list block holding the table. The head row has Date, Mileage, and Description in `label` and `muted`, with Mileage right-aligned. Kevin asked for these formal names on 2026-12-19. A Cost head, right-aligned, joins only when a shown entry has a cost. A 1.5 dp `ink` rule sits under the head, and 1 dp `quiet` rules split the rows.
- A row for each entry, code row, and code clear. Date is 64 dp wide in `body` and `muted`: the month and day, or "About" and the month for an entry told as months ago. Miles is 72 dp wide and right-aligned, the number with no unit. What takes the rest and wraps. Cost, when shown, is the phone's currency format, with no cents for a whole amount. Miles and Cost use `code` at 15 sp on a 22 sp line.
- A service row shows what was done in `strong`. The whole row is 48 dp high at least and opens Logbook entry. It has no chevron.
- A code row shows the `alert` chip "Code", then the codes the scan found, in `code` at 15 sp. A clear row shows the neutral chip "Clear", then the cleared codes in `body`. A clear that came back adds "Some came back" in `small` and `muted`, and an unconfirmed clear adds "Not confirmed". Neither row opens anything or can be edited. When the codes do not fit beside the chip, they wrap under it.
- When the table reaches a year before this one, each year opens with its number in `label`, 20 dp above it, and the date column leaves the year out. A logbook that sits within this year has no year heads. The prototype's year chip is left out.
- Under the table, the solid "Add a logbook entry", then "Codes are written in by each scan. Tap an entry to open it." in `small` and `muted`.
- With no rows, the line "No entries yet. Add one here, or tell Otto on a call when a service is done." in place of the table. A filter with no rows shows "No service entries yet." or "No codes yet. Each scan writes in the codes it finds."

Each scan writes its codes in. A scan adds a code row when it found a code that the scan before it did not have, and the row lists only those new codes. A car's first scan with codes counts. A code that moves from pending to stored is not new. A scan that could not read a kind of code does not make the next scan write the same codes in again. The rows come from the saved scans, so nothing new is stored.

**Logbook entry** shows these.

- The title is what was done, with the car's name.
- Tiles for Date, Mileage, and Cost, two to a row, with the values in `subtitle`. A tile with no value is left out, so a lone tile takes the whole row.
- A block headed "Who did it", and a block headed "Note", each with its words in `body`, when the entry has them.
- The line "Added on a call" or "Added by you" in `small` and `muted`.
- The tonal buttons "Edit entry" and "Delete entry".

An entry can hold three optional details: the cost, who did the work, and a note. The cost is kept as whole cents in the phone's currency. It reads what the user types: a currency sign is dropped, and one or two digits after the last point or comma are cents, so "62.50", "62,50", and "$1,234" all read. Who did it holds up to 60 characters, and the note up to 500. The garage file stores the details as optional fields, so a file from before them still loads.

The entry sheet, for a new entry and for Edit entry, has the Date, "What was done", and Mileage fields. "What was done" has the placeholder "Oil change, new belt". Under them a text button "More details" opens three more fields: Cost, "Who did it" with the placeholder "A shop, or me", and Note with the placeholder "Oil grade, parts, anything to remember". The fields show open when the entry being edited has any detail. When the car has an open problem, both sheets also ask "For which problem?" with a chip for each problem and "Not for a code". A picked problem then asks "What fixed it?", and Save stays off until that has an answer.

Edit entry opens the entry sheet with the label "Logbook", the title "Edit entry", the fields filled in, the mileage as plain digits, the cost as a plain number, no date help line, and the solid "Save changes". A field the user leaves alone keeps its value, so an entry from a call keeps its item, its rough date, and its exact miles, and a cost keeps its cents. Saving shows the toast "Entry saved".

The table words and the details are proposals that Kevin has not signed off.

| Key | Text |
| --- | --- |
| `logbook_title_line` | "%1$s · %2$s", the car's name and the entry count |
| `logbook_filter_all`, `logbook_filter_service`, `logbook_filter_codes` | "All", "Service", "Codes" |
| `logbook_mileage_head`, `logbook_description`, `logbook_cost` | "Mileage", "Description", "Cost" |
| `logbook_tag_code`, `logbook_tag_clear` | "Code", "Clear" |
| `logbook_clear_came_back`, `logbook_clear_unconfirmed` | "Some came back", "Not confirmed" |
| `logbook_hint` | "Codes are written in by each scan. Tap an entry to open it." |
| `logbook_no_service`, `logbook_no_codes` | "No service entries yet.", "No codes yet. Each scan writes in the codes it finds." |
| `logbook_more_details` | "More details" |
| `logbook_done_by`, `logbook_done_by_hint` | "Who did it", "A shop, or me" |
| `logbook_note`, `logbook_note_hint` | "Note", "Oil grade, parts, anything to remember" |
| `logbook_cost_wrong` | "Type the cost as an amount, such as 62.50." |
| `logbook_done_by_wrong`, `logbook_note_wrong` | "Keep it to 60 characters.", "Keep it to 500 characters." |
| `logbook_work_hint` | "Oil change, new belt". It was "Oil change, new belt, who did the work". |

Delete entry opens a sheet with the label "Logbook", the title "Delete this entry?", the line "Otto stops counting it when it works out what is due.", and the buttons "Keep it" and the solid "Delete". Delete returns to Logbook and shows the toast "Entry deleted".

Back goes from Logbook entry to Logbook, from Logbook to Maintenance, and from Maintenance to Car.

#### Service intervals

The Service intervals screen lets a user set each car's own intervals. Maintenance opens it from its "Service intervals" list row, and Back returns to Maintenance. What is due, on the Car screen, on Maintenance, and in the call facts, uses the car's own intervals.

- The title "Service intervals", with the car's name under it.
- The line "An item comes due at the distance or the time, whichever comes first. Leave one empty to use only the other." in `body` and `muted`.
- A block for each item, headed with its due row name, such as "Brake pad check". The block holds two fields side by side: "Every" with the phone's distance unit, and "Or every" with the unit "months". Each field starts with the car's interval, as plain digits, or empty when the interval leaves that bound out.
- At the foot, the solid "Save intervals". It is off while any block does not read.

A distance is typed in the phone's unit, with or without commas, from 100 to 100,000 mi. Months run from 1 to 120. A field out of range or not a number gets an error line under it. A block with both fields empty gets the line "Fill in miles, months, or both." Save returns to Maintenance and shows the toast "Intervals saved".

The garage file keeps only the intervals that differ from the default table, as an optional `intervals` field of the maintenance log, so a file from before still loads. Saving the default value for an item drops its own interval. An interval with no bound, or out of range, fails to load like any other bad log record.

An item with a miles-only interval has no date bound, and an item with a months-only interval has no distance bound. When a miles-only item has no mileage on its newest entry, or the car has no odometer reading, the due row says "Not known yet. Needs the service mileage and the odometer." in `muted`, with no chip. The call facts leave such an item out.

The words that the spec does not give are proposals that Kevin has not signed off.

| Key | Text |
| --- | --- |
| `maintenance_intervals_line` | "When each service comes due" |
| `intervals_every_wrong` | "Type a distance from %1$s to %2$s.", such as "Type a distance from 100 mi to 100,000 mi." |
| `intervals_months_wrong` | "Type %1$d to %2$d months.", which reads "Type 1 to 120 months." |
| `intervals_empty` | "Fill in miles, months, or both." |
| `intervals_saved` | "Intervals saved" |
| `service_miles_not_known` | "Not known yet. Needs the service mileage and the odometer." |

#### Odometer sheet

The Odometer sheet lets a user type the car's current reading by hand, for a car that does not report its odometer, such as an OBD1 car, or between scans. Otto needs the reading to work out mileage-based due items. It saves a reading that the user told Otto, the same kind a call saves.

- The Maintenance Odometer block opens it. With a reading, the reading and its source line sit at the left and the tonal "Update" at the right. With a reading over 30 days old, the block holds a banner "Is N mi still right?" with the source line and the solid "Update". With no reading, the block holds the not-known line and the tonal "Add the odometer".
- The sheet has the `label` "Odometer", the title "What does the odometer show?", and the `body` line "Otto counts the distance since each service to work out what is due."
- The field is labelled "Odometer", uses `figure`, and has the phone's distance unit. It starts empty.
- Under the field, "Last reading:" with the reading and where it came from, such as "Last reading: 93,342 mi, from the car", when there is one.
- A reading that is not a whole number, or that is over 1,000,000 mi, shows "Type the reading as a whole number." and Save stays off.
- A reading far below the last one, or more than the car could drive since it, shows a help line and Save stays on, because the dash is the truth: "That is far below the last reading. Check it, then save." or "That is more than the car could drive since the last reading. Check it, then save."
- The foot holds the tonal "Not now" and the solid "Save". Save closes the sheet and shows the toast "Odometer saved".
- A service logged in the app or on a call moves the odometer to its mileage, so the user does not type the number twice. The service must be from the last 30 days, newer than the last reading, and at a higher mileage that the car could have driven. A service that adds nothing newer leaves the odometer alone. When the user corrects the mileage of the entry that moved the odometer, the odometer follows. Deleting the entry leaves the odometer as it is.

The words are proposals that Kevin has not signed off.

#### Trouble code screen

Tapping a code on the Car screen opens its Trouble code screen, on both apps. Back returns to the Car screen. It replaces the Freeze frame screen, and it adds what Otto would say about the code on a call. The freeze frame blocks come from screen C of the live data protos. The new words are proposals that Kevin has not signed off.

The screen shows these, top to bottom. A block with nothing to say is left out.

- The top bar holds only the back button. The screen title is "Trouble code".
- The code block is a status block. It is `alert` with `onAlert` content when the code is Stored or Permanent, else `card`. It holds the code at 40 sp on a 44 sp line, the code's chips at the right, the meaning in `strong`, and a `body` line that says whether the engine was idling or driving and when the scan read the frame. The car does not say when the code set, so the line names the scan, such as "Idling when the code set. Read by the scan on Dec 18, 2026, 4:22 AM." On the alert fill a Stored or Permanent chip swaps its colours, `onAlert` with `alert` text.
- "What usually causes it" (`code_causes`), a numbered list, most likely first.
- "The fix" (`code_fix`) in `body`, with "Usually $150 to $1,400 in the US" in `strong` under it, and "Also covers P0174, P2187" in `small` and `muted` when the notes cover more codes.
- "Test it yourself" (`code_test`), the guided test of the call card with its steps. Its last line says how far the test is.
  - "2 steps left" while the car still has to do something. The page reads the car again by itself while the adapter is connected.
  - "Engine at 40 °C. Warm it to 70 °C first." when the engine is cold.
  - The reason when the test cannot run, such as "The adapter is not connected."
  - One line for each bank when the test is done, with what Otto measured in `small` and `muted` under it.
- "Which cylinder" and "Where to look", the misfire and leak pictures of the call cards.
- "Repair bulletins" (`code_bulletins`) and "What owners report" (`code_owner_reports`), each finding in `body` with its source in `small` and `muted`.
- With no notes on the code, one block says "Otto has no repair notes for this code. Call him and he can look deeper."
- The block "At that moment" lists each value of the frame, fuel trims, coolant, engine speed, engine load, and mass air flow first. Each row has the name in `heading`, the figure in `subtitle` and the unit in `small` `muted` at the right, and a bar under them. A `small` `muted` line under the head says which normal range is shaded, for an idling engine, while driving, or whether idling or driving.
- The bar is an 8 dp `segmentOff` pill with the normal range shaded in `muted` at 45%, and a 16 dp dot with a 3 dp `card` ring. A value outside its range has a `fault` dot, a `fault` figure, and the word High or Low in `label` `fault` after its name. A value with no range has a dot and no shading. A value the car could not read says "Not read" and has no bar.
- A code with no saved frame shows one line in a block headed "When the code set": "The car saved no freeze frame for this code." When the newest scan did not read a frame, it says "No scan has read a freeze frame for this code yet."
- A block headed "Long trim, bank 1, over 3 weeks" shows one reading's daily average from the recorded drives over the last 21 days, as an `ink` line. The reading is the frame's first value out of its normal range that drives record, else the first value that drives record. A `fault` rule marks the day the code set, with "Code set" in `label` `fault` under it. That day comes from the drive that recorded the code setting, else the first scan that saw the code. The rule is left out when neither falls in the 3 weeks. The first day, such as "29 Nov", and "Today" sit under the chart in `small` `muted`, and either one hides when "Code set" would touch it. With fewer than 2 days of data for the reading, the block is left out. The prototype's "Back to normal since" sentence waits for a link to the logbook.

- The foot holds the call pill "Take a deeper look" over "Otto calls and digs into this code." It starts a call about this car that opens with the user's line "Take a deeper look at P0301 for me." `CallAsk.deeperLook` in `shared/voice` holds the line. The pill hides while a call is live.

The scales and normal ranges sit in one table, `shared/garage` `FrameRanges.kt`. Kevin picked two of them on 2026-12-21: the coolant range depends on the make, and voltage has no normal range. The rest are a proposal for Kevin. They cover what [the makers' own scan tool lists](../notes/fact-check-2026-12-21.md#freeze-frame-ranges) print. The ranges for engine speed, engine load, air flow, timing, and air-fuel ratio come from lists for a warm gasoline engine at idle. The screen leaves them out while driving, below 70 °C coolant, and for a diesel or a hybrid. The vehicle speed says whether the engine was idling or driving, and the engine speed decides when the speed was not read, idling below 1,100 rpm. With neither read, or with the engine speed at 0, the screen does not say which it was, and only the ranges that always hold are shaded.

#### Recalls and complaints

Otto can look up recalls and owner complaints on a call. This screen shows the same records. `RecallsPage` in `shared/cartools` decides what it shows, for both apps. The words are proposals that Kevin has not signed off. A tap on a recall alert opens this screen for the car.

- The title "Recalls and complaints", with the vehicle under it, such as "2017 Ford F-150".
- The first block has the count in `state`, such as "2 recalls for this model", then "Not every car of this model is included. Check your VIN to see if yours is. A dealer does the repair for free." and the tonal button "Check your VIN at NHTSA", which opens nhtsa.gov/recalls.
- A model with no recalls says "None listed for this model" and "That doesn't mean your car has none. A dealer can check your VIN to be sure." The screen never calls that good news.
- When NHTSA did not answer and Otto shows an older copy, the block adds "The agency didn't answer just now, so this is from Dec 3, 2026. A newer recall may be missing."
- A block for each recall, the ones that say to park the car first, then newest first. It has the part in `heading`, the park warning in `fault`, and then "What's wrong", "The risk", and "The fix", each with NHTSA's words. "Fixed by a software update over the air." follows when that is so. The last line is "Reported Mar 12, 2021 · Campaign 21V123000". When NHTSA files the model under more than one name, it also says "Filed under F-150 and F-150 Hybrid".
- An "Owner complaints" block. It says "Owners filed 1,412 complaints about this model. Nobody has checked them, and they don't say what's wrong with your car.", then has a row for each of the most named parts, with "140 complaints · 2 crashes · 1 fire". With none it says "Owners filed no complaints about this model."
- The last line is "From NHTSA, the US safety agency. Read Dec 22, 2026."

| State | Text | Button |
| --- | --- | --- |
| Looking | "Checking the safety agency's records." | none |
| A detail is missing | "Otto needs the make, model and year first.", with only the missing ones | "Edit details" |
| NHTSA does not know the model | "The agency lists no 2017 Ford F-150. It may use another name, or the car isn't sold in the US. This doesn't mean there are no recalls." | none |
| No answer | "Couldn't get the records just now. This doesn't mean there are no recalls." | "Try again" |

#### The car's own tests

The car tests its own parts as it drives, and it counts misfires. `TestResultsPage` in `shared/cartools` reads those results while the screen is open. The words are proposals that Kevin has not signed off.

- The title "The car's own tests", with the line "Checks the car runs on itself as you drive."
- A "Misfires" block with a row for each cylinder and a last row "All cylinders". Each has a line such as "12 this drive · 3 on average over the last ten", or "Not counted".
- A "System tests" block, failed tests first, then the ones close to the limit. A row has the test's name in `heading`, the system under it, the value, and the limit, such as "Limit 0.1 to 0.8", "Limit 0.01 or more", or "Limit 0.35 or less". The result at the right is "Failed" in `fault`, "Close to the limit", "Passed", or "Not run yet". A test that has not run shows no value.
- "Couldn't read:" and the systems that did not answer, when there are any.
- The foot holds the tonal "Read again".

While Otto reads, the screen says "Reading the car's tests." When there is nothing to show, it says "This car is too old to share its test results.", "This car doesn't share its test results.", or why Otto could not read, such as "The adapter is not connected."

#### Find a fluid leak

This is the fluid leak check that Otto does on a call. `leakCheck` in `shared/cartools` holds the fluids, their signs, the warnings, and the places for the car. The words are proposals that Kevin has not signed off.

1. The title "Find a fluid leak", with the line "Slide clean cardboard under the car overnight and look at the spots." A block headed "What does the drip look like?" has a row for each fluid, with its signs under the name.
2. A row opens the places. The title is the fluid, with the car's name under it. The warning for that fluid comes first, in `strong`. A block headed "Where to look on this car" lists the places as numbered rows, each with how to look. A place with a repair guide for the car has the text button "Open the repair guide". A fluid with no checked places says "Otto has no checked spots for this fluid on this car."

The warning is not amber, because it is advice and not a fault on this car.

## 5. Contrast and theme

### Contrast

The standard is WCAG 2.1 AA. Text needs 4.5 to 1. The edge or the icon that a control needs to be seen needs 3 to 1. Every text pair clears 4.5, so no pair leans on the large-text allowance. Ratios are cut to two decimals and never rounded up. `ContrastTest` in `androidApp` holds this table and fails when a colour and its ratio part.

| Pair | Used for | Needs | Light | Dark |
| --- | --- | --- | --- | --- |
| `ink` on `page` | Screen titles and text on the page | 4.5 | 15.88 | 17.24 |
| `ink` on `card` | Text in a block and on a sheet | 4.5 | 18.46 | 15.41 |
| `ink` on `sunk` | Tonal button, neutral chip, field text, the user's bubble | 4.5 | 15.14 | 13.08 |
| `muted` on `page` | Secondary text on the page | 4.5 | 6.65 | 8.37 |
| `muted` on `card` | Block heads and secondary text in a block | 4.5 | 7.74 | 7.48 |
| `muted` on `sunk` | Placeholder in a field, the speaker line of the user's bubble | 4.5 | 6.34 | 6.35 |
| `fault` on `page` | Fault text on the page | 4.5 | 5.84 | 10.57 |
| `fault` on `card` | Fault text, due lines, and the engine icon in a block | 4.5 | 6.80 | 9.44 |
| `fault` on `sunk` | Fault text on a tonal fill | 4.5 | 5.57 | 8.01 |
| `onAlert` on `alert` | A status block in trouble, and the Due, Stored, and Permanent chips | 4.5 | 12.74 | 10.61 |
| `onWarning` on `warning` | Overdue chip text | 4.5 | 9.23 | 9.23 |
| `onInk` on `ink` | Solid button, Selected chip, ticked box, menu, toast | 4.5 | 18.46 | 17.24 |
| `onCall` on `call` | The call block, the call pill, the call bar | 4.5 | 4.60 | 4.60 |
| `onCall` on `callPage` | Text and icons on the call screen | 4.5 | 4.60 | 4.60 |
| `onCall` on `callKey` | Icon on a call key and on a card dot | 4.5 | 5.99 | 5.99 |
| `hangUp` on `onCall` | The icon and the word of the Hang up pill | 4.5 | 5.45 | 5.45 |
| `onPaper` on `paper` | Shared logbook text | 4.5 | 18.77 | 18.77 |
| `paperMuted` on `paper` | Shared logbook secondary text | 4.5 | 8.84 | 8.84 |
| `line` on `page` | The edge of a field and of a switch that is off | 3.0 | 4.35 | 5.14 |
| `line` on `card` | The same edges in a block and on a sheet | 3.0 | 5.06 | 4.59 |
| `line` on `sunk` | The edge of a field against its own fill | 3.0 | 4.15 | 3.90 |
| `call` on `page` | The call block and the call pill against the page | 3.0 | 3.95 | 4.16 |
| `call` on `onCall` | The icon of a call key that is on | 3.0 | 4.60 | 4.60 |

These items are not held to 3 to 1.

- A fill that only groups content: `card` on `page`, `sunk` on `card`, and `alert` on `page`. The text inside carries the group.
- The `quiet` row rule.
- An unlit segment. A number or a word beside the bar carries the value. Under the call meter that is the state word.
- The disc of a call key, which is `callKey` on `callPage` at 1.30 to 1. Its icon and its label carry the key, and both pass.
- A tonal button's fill. Its text carries it.
- A disabled button. WCAG exempts it.
- The bright amber fill of the Overdue chip and of overdue segments. The chip's word and the due line carry it.
- The `warning` marks and the `segmentOff` line of a Health history lane. The words at the end of the lane carry the state, and the legend names the marks.
- The misfiring cylinder and its count on the misfire card, in `warning` and `onWarning`. The card's heading names the cylinder. Kevin approved it in the mockup on 2026-12-21.

### Theme setting

Settings has an Appearance block with three setting option rows. Exactly one is on.

| Option | Second line | Palette |
| --- | --- | --- |
| Follow system | "Uses the dark or light setting of your phone" | Dark when the phone is dark, light otherwise |
| Dark | "For night and the garage" | Dark |
| Light | "For daylight" | Light |

- A new install starts on Light. Kevin ruled on 2026-12-18 that light is the default. An install that never chose an appearance moves to Light too, because the app saves only a choice.
- The choice applies to every screen at once, including sheets and the call screen.
- Both palettes are fixed values. Section 2 lists them.
- Persist the choice.
- The second lines of Dark and Light are new with Switchboard. Cluster's lines named a backlit cluster and a printed gauge face, which Switchboard does not have. The prototype that Kevin picked showed the new lines.

## 6. Not decided

The prototype shows a value for each of these so the screens are complete. Each one is a proposal. Kevin owns each one. Do not treat any of them as settled, and ask him before you do. See [the open decisions](../open-decisions.md).

- The Next service tile on Home. The prototype shows it. The app works out what is due, from each car's intervals, but Home leaves the tile out until Kevin decides on it.
- When an item turns Soon. The sample data uses 1,000 mi or 30 days.
- The starting service intervals, and where they come from.
- Which share switches start on. The prototype starts with the VIN off, and receipts and notes on.
- Units. The prototype uses miles.
- First run, which choice sits first. The prototype puts Call Otto first in green, and Chat with Otto second as a tonal button.
- First run, whether Add a car by hand is offered there.
- Whether a detail found from the VIN can be corrected by hand. The prototype shows it read-only.
- The fuel type list. The prototype shows Petrol, Diesel, Hybrid, and Electric.
- What a car is called before it has a name or a make. The prototype says "New car".
- What the maintenance list says for a car with no service record. The prototype says "No records yet".

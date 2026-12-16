# v1 product requirements

Status: proposal. Kevin has not approved it. Every scope choice on this page is a proposal until he does.

This page narrows [the product brief](product-brief.md) to a first release. The brief stays the record of what Kevin asked for on 2026-12-10.

## Who v1 is for

v1 is for consumers who own a car and are not mechanics.

- They own an Android phone.
- They own an OBD2 adapter, or buy one. Otto works with Bluetooth Low Energy adapters only, of any brand (#336). A cheap ELM327 clone works too, if its listing says "Bluetooth 4.0" or "BLE", or "works with iPhone". A classic clone that pairs with a PIN like 1234 does not work.
- They want to know what a warning light means, whether the car is safe to drive, and what to tell a mechanic.

Fleets and iPhone users come after v1.

The team tests on the cars that Kevin can reach. Kevin lists them here, with make, model, year, fuel type, and the adapter used on each.

## What v1 does

1. **Keep a garage.** The user adds, names, and deletes cars, picks the current car, and adds a photo of each. The app reads the VIN over OBD, or the user types it. The app decodes the VIN with the NHTSA vPIC service and fills in the make, model, year, and engine.
2. **Connect an adapter.** The user pairs an OBDLink adapter or an ELM327 clone with a car in the garage.
3. **Read the car.** The app reads stored, pending, and permanent trouble codes, the check-engine light state, and the readiness monitors. It uses generic OBD-II only: services 01, 03, 07, 09, and 0A.
4. **Explain by voice.** The user talks to the agent like a phone call to a mechanic. The agent explains each code in plain words, says how urgent it is, and answers follow-up questions. The call screen is chat plus voice: it shows the conversation as text while the user talks. The user picks how to hear Otto: on the speaker, held to the ear like a phone call, or as chat only by typing. From the same screen the user can send Otto a photo of what they are working on, and Otto reads it together with the codes and the telemetry.
5. **Diagnose from a photo.** While working on the car, the user takes a photo of a dashboard light, a leak, a worn tire, or a part under the hood. The agent says what it sees, how sure it is, and what to do next.
6. **Check recalls.** The app looks up open recalls for the car with the NHTSA recalls service, and the agent reads them out.
7. **See each car as a dashboard.** The garage shows each car with a one-line health summary. Tapping a car opens a simple dashboard: a status header with the engine light, active codes, and readiness monitors, then short sections for current codes and code history, last scan readings, the maintenance log, telemetry trends, and Otto's insights. Each section stays short. The user taps through for detail.
8. **Plan maintenance.** Each car keeps a maintenance log and its service intervals, and the dashboard shows what is due next by distance or date. The app reads the odometer from the car when the car reports it, which newer cars do. When the car does not report it, or the last reading is old, the app asks the user now and then to type the odometer.
9. **Inspect a car before buying it.** At a viewing, the user starts buying mode and plugs the adapter into a car that is not in the garage. The app scans it, and the user calls the agent to ask what to check. The agent gives a checklist from the scan, the readiness monitors, the recalls, and the model's known problems.
10. **Share a build card.** Each car has a card with its photo, specs, and mods. The user shares it as an image on social media. The card leaves out the VIN and the plate.
11. **Keep a logbook.** Each car has its service intervals and a maintenance checklist. The user ticks an item when it is done, and the app records the date and the mileage. The history lists every entry, and the user can attach a photo of the receipt. When the user sells the car, they share the logbook with the buyer as a read-only link or a PDF, and they choose what it shows, such as the VIN. Kevin sees the logbook as a reason to choose Otto and to stay.
12. **Diagnose live, on the road.** The user calls Otto whenever something feels wrong, parked or driving. During the call the app reads live data from the car, such as speed, engine speed, coolant temperature, load, fuel trims, oxygen sensors, and misfire counts, together with the trouble codes. Otto explains what the live data and the codes show, how urgent it is, and when a mechanic should look further. The app does not limit the call when the car is moving.

## Look and feel

The app has two art styles, and the user picks one in settings. Each style applies to the whole app.

- **Standard.** A clean, modern look. v1 ships this one first.
- **Retro.** Cozy pixel art in the spirit of farming-sim games. It uses our own original art: an Otto sprite, icons, and a palette that we draw. It copies no game's assets. A pixel font is used for headings only, so body text stays readable.

The screens use theme tokens for colour, type, and shape from the start, so the retro style costs little to add. It comes as polish after the core checkpoints.

## Out of scope for v1

- Clearing trouble codes. The safety limits decision comes first.
- Manufacturer-specific codes, enhanced data, and module scans beyond generic OBD-II.
- Live gauges as a screen of their own, and logging outside a call. Live data is read during a call, for Otto (item 12).
- Fleets and sharing a car between people.
- iOS.
- Recall sources outside the US.

## How we know v1 works

Each target below is a proposal. A target without a baseline gets one from the first test week.

| Check | Target | How it is measured |
| --- | --- | --- |
| Codes read on the test cars | 19 of 20 reads succeed on each car, with an OBDLink adapter and with a cheap clone. | A scripted read, 20 times on each car and adapter, with the result logged on the phone. LEGION's voice code read failed 4 of 4 times, so prove this first. |
| A code read returns the right codes | Every code matches a reference scan tool. | Read each car with the app and with a second scanner on the same day. |
| Code meanings | Every generic code in the test set gets the SAE meaning. | A unit test over the CC0-licensed generic code list from obdex in `shared/obd/dtc/`. |
| Voice speed | The average turn takes about 1 s from the user's last word to the first word of Otto's real answer. Kevin set this on 2026-12-11. | CI gates the average of a scripted call at 1,000 ms. The phone logs a timing mark for each turn, as LEGION does. LEGION's baseline is 1.9 s for a chat turn and 2.5 s for all turns. |
| Photo diagnosis | 18 of 20 dashboard light photos are named correctly. | A fixed set of 20 photos from the test cars, with the right answer written down first. |
| Use | Each tester uses v1 without help at least once in the first two weeks. | Kevin asks them. |

## Checkpoints

v1 ships as checkpoint sprints, as [the team workflow](proposals/team-workflow.md) describes. Each checkpoint is a build that Kevin uses for a few days. The list after the first two is a guess, and Kevin plans each sprint when the one before it ends.

1. **Checkpoint 1: read my car.** The user adds and names cars in a simple garage with a health line for each, pairs an OBDLink adapter or a BLE clone, the app reads the VIN and the trouble codes, the car dashboard shows the status header, code history, and last scan readings, and the screen shows each code with its SAE meaning. No voice yet. This proves the code read that failed in LEGION. Done on Android, road tested in [#25](https://github.com/kevinmyo-code/carwiz/issues/25). The iPhone gets it with Bluetooth OBD in [#335](https://github.com/kevinmyo-code/carwiz/issues/335).
2. **Checkpoint 2: call Otto.** Calling Otto is the moment that sells the app. The user taps call, and Otto picks up at once with a recorded "Otto here!" while the voice pipeline warms up. His first line already uses the connected car's codes, and he follows up on an open issue from the last call, such as a vibration the user reported. Otto remembers a few short facts about the user and the open issues for each car. Users can see and delete what he remembers. The user asks about the codes, and Otto explains them and their urgency. Recalls for the car are read out. Otto's insights join the car dashboard, because they need the model. Kevin moved photo diagnosis into this checkpoint on 2026-12-11: the user sends Otto a photo from the call screen. Kevin added onboarding on 2026-12-15 ([#344](https://github.com/kevinmyo-code/carwiz/issues/344)). A new user gets an introduction from Otto that says what he can do and how to use him. The introduction is new. It joins three onboarding pieces that already exist: Otto asks for a car's missing setup in the call ([#93](https://github.com/kevinmyo-code/carwiz/issues/93)), guides a user who has no adapter ([#137](https://github.com/kevinmyo-code/carwiz/issues/137)), and offers the maintenance quick check ([#165](https://github.com/kevinmyo-code/carwiz/issues/165)).
3. **Checkpoint 3: Logbook.** Kevin renamed this checkpoint on 2026-12-15 ([#344](https://github.com/kevinmyo-code/carwiz/issues/344)). The maintenance log with service intervals, upcoming maintenance, and odometer prompts, telemetry history with trends on the car dashboard, and the logbook with receipt photos. Receipt photos add to the storage that sync needs. The service intervals screen is not designed yet. One idea from Kevin's review on 2026-12-11: upcoming service is a checklist, and ticking an item logs it with the date, the mileage, and a receipt.
4. **Checkpoint 4: buy with confidence.** Buying mode. It needs voice from Checkpoint 2 and not photos, so Kevin can run it before Checkpoint 3.
5. **Checkpoint 5: show off my car.** The shareable build card, once each car has history and photos to show.

## Accounts and sync

Users sign in with Google or Apple. On a new device they get back the garage, OBD history, maintenance, Otto's turns, and Otto's memory. The phone keeps the main copy and syncs in the background. "Delete my account" wipes everything. The proposed placement is Checkpoint 3, after calling Otto works.

## What v1 depends on

These rows in [the open decisions](open-decisions.md) must be settled before v1 is built:

- OBD adapter transport, because it sets the adapters that v1 supports.
- Where vendor API keys live, because voice and photo diagnosis call vendor models.
- Voice stack and safety limits, before the first feature.
- iOS strategy, because it sets the module layout, even though v1 has no iOS app.
- Privacy, before anyone outside the team uses the app. A VIN, a photo, and a recording are personal data.

## Which car Otto knows about

Otto is the voice agent. Kevin set these rules on 2026-12-11.

- **Otto is the only personality.** Every user gets the same Otto. Users cannot configure Otto or swap in another persona.

- **The selected car is the context.** Otto gets the selected car in full: its specs, trouble codes, live readings, and history. Otto reasons about this car.
- **The rest of the garage is one line each.** Every other car is one short line with its name, year, make, and model. Otto knows the other cars exist without loading their history into every turn, so each voice turn stays small and fast.
- **Otto switches cars by name.** When the user names another car, such as "how's the Civic?", Otto calls a small switch car tool. The tool selects that car and loads its full detail. Otto then says out loud which car he switched to.
- **A scan picks the car.** When the adapter connects, the app reads the VIN and selects the matching car in the garage. When no car matches, the app offers to add it.

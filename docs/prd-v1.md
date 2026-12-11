# v1 product requirements

Status: proposal. Kevin has not approved it. Every scope choice on this page is a proposal until he does.

This page narrows [the product brief](product-brief.md) to a first release. The brief stays the record of what Kevin asked for on 2026-12-10.

## Who v1 is for

v1 is for consumers who own a car and are not mechanics.

- They own an Android phone.
- They own an OBD2 adapter, or buy one. The app recommends OBDLink adapters. It also works with a cheap ELM327 clone from Amazon, and most of those now use Bluetooth Low Energy.
- They want to know what a warning light means, whether the car is safe to drive, and what to tell a mechanic.

Fleets and iPhone users come after v1.

The team tests on the cars that Kevin can reach. Kevin lists them here, with make, model, year, fuel type, and the adapter used on each.

## What v1 does

1. **Set up a car.** The user pairs an OBDLink adapter or an ELM327 clone and adds the car. The app reads the VIN over OBD, or the user types it. The app decodes the VIN with the NHTSA vPIC service.
2. **Read the car.** The app reads stored, pending, and permanent trouble codes, the check-engine light state, and the readiness monitors. It uses generic OBD-II only: services 01, 03, 07, 09, and 0A.
3. **Explain by voice.** The user talks to the agent like a phone call to a mechanic. The agent explains each code in plain words, says how urgent it is, and answers follow-up questions.
4. **Diagnose from a photo.** The user takes a photo of a dashboard light, a leak, a worn tire, or a part under the hood. The agent says what it sees, how sure it is, and what to do next.
5. **Check recalls.** The app looks up open recalls for the car with the NHTSA recalls service, and the agent reads them out.
6. **Keep a history.** Each car keeps its scans, photos, and the agent's answers, so the user can show a mechanic.
7. **Keep a logbook.** Each car has its service intervals and a maintenance checklist. The user ticks an item when it is done, and the app records the date and the mileage. The history lists every entry, and the user can attach a photo of the receipt. When the user sells the car, they share the logbook with the buyer as a read-only link or a PDF, and they choose what it shows, such as the VIN. Kevin sees the logbook as a reason to choose Otto and to stay.

## Look and feel

The app has two art styles, and the user picks one in settings. Each style applies to the whole app.

- **Standard.** A clean, modern look. v1 ships this one first.
- **Retro.** Cozy pixel art in the spirit of farming-sim games. It uses our own original art: an Otto sprite, icons, and a palette that we draw. It copies no game's assets. A pixel font is used for headings only, so body text stays readable.

The screens use theme tokens for colour, type, and shape from the start, so the retro style costs little to add. It comes as polish after the core checkpoints.

## Out of scope for v1

- Clearing trouble codes. The safety limits decision comes first.
- Manufacturer-specific codes, enhanced data, and module scans beyond generic OBD-II.
- Live gauges and continuous telemetry logging.
- The pre-purchase inspection checklist.
- Fleets and sharing a car between people.
- iOS.
- Recall sources outside the US.
- Talking to the agent while the car moves. v1 works when the car is parked, until the safety limits decision says more.

## How we know v1 works

Each target below is a proposal. A target without a baseline gets one from the first test week.

| Check | Target | How it is measured |
| --- | --- | --- |
| Codes read on the test cars | 19 of 20 reads succeed on each car, with an OBDLink adapter and with a cheap clone. | A scripted read, 20 times on each car and adapter, with the result logged on the phone. LEGION's voice code read failed 4 of 4 times, so prove this first. |
| A code read returns the right codes | Every code matches a reference scan tool. | Read each car with the app and with a second scanner on the same day. |
| Code meanings | Every generic code in the test set gets the SAE meaning. | A unit test over the CC0-licensed generic code list from obdex in `shared/obd/dtc/`. |
| Voice speed | The median time to first audio is 2.5 s or less on a chat turn. | The phone logs a timing mark for each turn, as LEGION does. LEGION's baseline is 1.9 s for a chat turn and 2.5 s for all turns. |
| Photo diagnosis | 18 of 20 dashboard light photos are named correctly. | A fixed set of 20 photos from the test cars, with the right answer written down first. |
| Use | Each tester uses v1 without help at least once in the first two weeks. | Kevin asks them. |

## Checkpoints

v1 ships as checkpoint sprints, as [the team workflow](proposals/team-workflow.md) describes. Each checkpoint is a build that Kevin uses for a few days. The list after the first two is a guess, and Kevin plans each sprint when the one before it ends.

1. **Checkpoint 1: read my car.** The user pairs an OBDLink adapter or a BLE clone, the app reads the VIN and the trouble codes, and the screen shows each code with its SAE meaning. No voice yet. This proves the code read that failed in LEGION.
2. **Checkpoint 2: call Otto.** Calling Otto is the moment that sells the app. The user taps call, and Otto picks up at once with a recorded "Otto here!" while the voice pipeline warms up. His first line already uses the connected car's codes, and he follows up on an open issue from the last call, such as a vibration the user reported. Otto remembers a few short facts about the user and the open issues for each car. Users can see and delete what he remembers. The user asks about the codes, and Otto explains them and their urgency. Recalls for the car are read out.
3. **Checkpoint 3: show my mechanic.** Photo diagnosis, the history for each car, and the logbook. Receipt photos add to the storage that sync needs.

## Accounts and sync

Users sign in with Google or Apple. On a new device they get back the garage, OBD history, maintenance, Otto's turns, and Otto's memory. The phone keeps the main copy and syncs in the background. "Delete my account" wipes everything. The proposed placement is Checkpoint 3, after calling Otto works.

## What v1 depends on

These rows in [the open decisions](open-decisions.md) must be settled before v1 is built:

- OBD adapter transport, because it sets the adapters that v1 supports.
- Where vendor API keys live, because voice and photo diagnosis call vendor models.
- Voice stack and safety limits, before the first feature.
- iOS strategy, because it sets the module layout, even though v1 has no iOS app.
- Privacy, before anyone outside the team uses the app. A VIN, a photo, and a recording are personal data.

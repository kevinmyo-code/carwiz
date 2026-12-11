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

## Out of scope for v1

- Clearing trouble codes. The safety limits decision comes first.
- Manufacturer-specific codes, enhanced data, and module scans beyond generic OBD-II.
- Live gauges and continuous telemetry logging.
- The pre-purchase inspection checklist.
- Fleets, accounts, and sharing a car between phones. Each phone keeps its own cars.
- iOS.
- Recall sources outside the US.
- Talking to the agent while the car moves. v1 works when the car is parked, until the safety limits decision says more.

## How we know v1 works

Each target below is a proposal. A target without a baseline gets one from the first test week.

| Check | Target | How it is measured |
| --- | --- | --- |
| Codes read on the test cars | 19 of 20 reads succeed on each car, with an OBDLink adapter and with a cheap clone. | A scripted read, 20 times on each car and adapter, with the result logged on the phone. LEGION's voice code read failed 4 of 4 times, so prove this first. |
| A code read returns the right codes | Every code matches a reference scan tool. | Read each car with the app and with a second scanner on the same day. |
| Code meanings | Every generic code in the test set gets the SAE meaning. | A unit test over the MIT-licensed generic code list that LEGION ships. |
| Voice speed | The median time to first audio is 2.5 s or less on a chat turn. | The phone logs a timing mark for each turn, as LEGION does. LEGION's baseline is 1.9 s for a chat turn and 2.5 s for all turns. |
| Photo diagnosis | 18 of 20 dashboard light photos are named correctly. | A fixed set of 20 photos from the test cars, with the right answer written down first. |
| Use | Each tester uses v1 without help at least once in the first two weeks. | Kevin asks them. |

## Checkpoints

v1 ships as checkpoint sprints, as [the team workflow](proposals/team-workflow.md) describes. Each checkpoint is a build that Kevin uses for a few days. The list after the first two is a guess, and Kevin plans each sprint when the one before it ends.

1. **Checkpoint 1: read my car.** The user pairs an OBDLink adapter or a BLE clone, the app reads the VIN and the trouble codes, and the screen shows each code with its SAE meaning. No voice yet. This proves the code read that failed in LEGION.
2. **Checkpoint 2: talk to my mechanic.** The user asks about the codes by voice, and the agent explains them and their urgency. Recalls for the car are read out.
3. **Checkpoint 3: show my mechanic.** Photo diagnosis and the history for each car.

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

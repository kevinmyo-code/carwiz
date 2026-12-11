# v1 product requirements

Status: proposal. Kevin has not approved it. Every scope choice on this page is a proposal until he does.

This page narrows [the product brief](product-brief.md) to a first release. The brief stays the record of what Kevin asked for on 2026-12-10.

## Who v1 is for

v1 is for Kevin's family and their own cars. They drive the cars every day and are not mechanics.

- They own an Android phone.
- They buy one OBD2 adapter for each car, from the list that the transport decision sets.
- They want to know what a warning light means, whether the car is safe to drive, and what to tell a mechanic.

A household outside the family, a fleet, and an iPhone user come after v1.

Kevin lists the family's cars here, with make, model, year, and fuel type. The test plan below runs on those cars.

## What v1 does

1. **Set up a car.** The user pairs an adapter and adds the car. The app reads the VIN over OBD, or the user types it. The app decodes the VIN with the NHTSA vPIC service.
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
| Codes read on the family's cars | 19 of 20 reads succeed on each car. | A scripted read, 20 times on each car, with the result logged on the phone. LEGION's voice code read failed 4 of 4 times, so prove this first. |
| A code read returns the right codes | Every code matches a reference scan tool. | Read each car with the app and with a second scanner on the same day. |
| Code meanings | Every generic code in the test set gets the SAE meaning. | A unit test over the MIT-licensed generic code list that LEGION ships. |
| Voice speed | The median time to first audio is 2.5 s or less on a chat turn. | The phone logs a timing mark for each turn, as LEGION does. LEGION's baseline is 1.9 s for a chat turn and 2.5 s for all turns. |
| Photo diagnosis | 18 of 20 dashboard light photos are named correctly. | A fixed set of 20 photos from the family's cars, with the right answer written down first. |
| Use | Each family driver uses v1 without help at least once in the first two weeks. | Kevin asks them. |

## What v1 depends on

These rows in [the open decisions](open-decisions.md) must be settled before v1 is built:

- OBD adapter transport, because it sets the adapters that v1 supports.
- Where vendor API keys live, because voice and photo diagnosis call vendor models.
- Voice stack and safety limits, before the first feature.
- iOS strategy, because it sets the module layout, even though v1 has no iOS app.
- Privacy, before anyone outside Kevin's household uses the app. A VIN, a photo, and a recording are personal data.

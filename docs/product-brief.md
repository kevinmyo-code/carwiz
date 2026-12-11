# Product brief

This page records what the owner asked for on 2026-12-10. It is the starting scope, not a specification.

## The product

carwiz is a consumer mobile app. It turns a phone and an OBD2 adapter into a mechanic you can talk to. Using it is meant to feel like a phone call to a mechanic.

The app ships on Android first. The iOS app follows.

## What a user can do

- Talk to a voice agent about the car, the way a person talks to a mechanic on the phone.
- Keep track of the cars in a household or in a fleet.
- Log telemetry from each car.
- Read trouble codes and hear a diagnosis in plain words.
- Look up recalls for a car.
- Decode a VIN.
- Inspect a car before buying it. The user plugs the adapter into the car, asks the agent about the car, and gets a checklist of what to check.

## The kind of project

carwiz is a product for the public, and the owner wants it run like a software-as-a-service project, not like a hobby project. The team workflow, the management style, and the method (agile, test-first, spec-driven, or a mix) are decided in the first working session in this repository. None of them is decided yet.

Cloud agents must be able to work on the repository while the owner's laptop is off.

The repository is private, and all rights are reserved. Otto is a paid commercial app.

## Where the head start comes from

The owner's earlier personal project, LEGION, has a working voice assistant and working OBD code on Android. LEGION is on hold. [The LEGION reuse notes](legion-reuse.md) list what can be reused and what was measured there.

## The first release

[The v1 product requirements](prd-v1.md) propose a narrow first release for Kevin to approve.

## What is not decided

[The open decisions](open-decisions.md) list every choice that this brief leaves open.

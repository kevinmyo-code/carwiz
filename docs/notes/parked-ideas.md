# Parked ideas

Ideas the owner wants kept for later. None of them is planned, ticketed, or approved for work. Each needs the owner's go-ahead before anyone starts it, and most also need an open decision settled first.

## An MCP server for Otto

Added 2026-12-12 at Kevin's request.

Otto gets its own MCP server, so Claude or any other MCP client can ask about a user's car. The server would answer from what Otto already holds:

- the car's logbook and maintenance history,
- its open issues and past scans,
- live OBD data, relayed through the phone app while the phone holds the adapter link.

Questions to answer before any work:

- How the user grants and revokes an MCP client's access to one car, and which data it may see.
- How live OBD data reaches the server when the phone app is in the background or the car is off.
- Whether the server runs in the Rails backend or on the phone.
- How it fits the consent and retention rules for transcripts and car data, which are still open.

## Diagnosing a noise with no trouble code

Added 2026-12-12 at Kevin's request.

A driver hears a rattle, a squeal, or a clunk, and no trouble code explains it. Otto asks the questions a mechanic asks: at what speed, under braking or acceleration, over bumps, when cold or warm, and from which corner. It may also listen to the noise through the phone's microphone. Otto answers from what it knows about the car, its live data, and the vehicle knowledge base in issue #111.

Questions to answer before any work:

- Whether recording the noise conflicts with the ruling that no audio is kept, or whether a clip used once in the call and then deleted is allowed.
- How reliable sound-based diagnosis is from a phone in a moving car.

## Power-user tooling

Parked on 2026-12-12 until after v1. The phased plan is in [the power-user tooling proposal](../proposals/power-user-tooling.md).

## A retro pixel-art theme

Parked on 2026-12-12. An optional theme the user can switch on, with original art only, designed after the regular Cluster style ships. See the rulings on issue #68.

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

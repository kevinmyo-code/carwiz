# Architecture

This page says which part of Otto runs where. Kevin set the main choices on 2026-12-11. They are recorded under "Decided" in [the open decisions](open-decisions.md). Where this page recommends something that is not decided, it says so.

## The phone owns Otto

The Android app holds everything that a voice turn needs:

- The voice cascade: streaming speech-to-text, a text model, and text-to-speech. It reuses LEGION's phone pipeline. Otto does not use a speech-to-speech model, the Gemini Live API, or LiveKit.
- Otto's turn logic, his tools, and his prompt.
- The garage, the scans, the codes, and the telemetry. OBD data stays on the phone first.
- The adapter link over Bluetooth Low Energy.

The phone calls each vendor directly, so a turn never waits on a hop through the backend.

## The backend holds keys and limits

The backend is a Rails app. Its first jobs are small:

- Hold the vendor keys. Give the phone a short-lived token where the vendor supports one. Forward the request with the key where it does not. No key ships in the app.
- Check that a request comes from a real install, with Play Integrity on Android.
- Count usage per install and enforce limits.
- Store voice turn transcripts. See the next section.
- Later: accounts and sync of the garage between phones.

Where the backend runs is open. The recommendation is Cloud Run with a free managed Postgres such as Neon. The phone fetches its token when the app opens, so a cold start of the Rails container is not felt during a call.

## Voice turn records

Kevin decided to keep voice turn data for training and audit, as transcripts only. No audio is recorded.

Each turn record holds:

- The transcript text of the user and of Otto.
- Otto's tool calls and their results.
- The time spent in each step of the turn.
- The model and the prompt version.
- The VIN as a hash. No location.

The phone writes each turn on the phone, then uploads the records in batches to Rails after the call, so the upload never slows a conversation. Rails stores them in Postgres.

Recommended, not yet decided:

- Audit and quality logging is on by default and is stated plainly in the privacy policy and the Play data safety form.
- Use for training is a separate opt-in.
- Records are deleted after a set retention period. Kevin sets the period.
- "Delete my data" removes every record of the user, on the phone and on the backend.
- A lawyer reviews the training consent before launch.

## Fast turns

Kevin wants Otto's turns faster than LEGION's. LEGION's median time to first audio was 1.9 s for a chat turn and 2.5 s over all turns. Otto is a car specialist so that the turn can stay small:

- One short, fixed system prompt and tool list, the same on every turn, so the model provider caches it.
- About five tools with tight inputs, so the model picks one fast and rarely needs a second call.
- When the adapter connects, the phone reads the codes and looks up their meanings before the user speaks. Otto answers from data already in hand.
- A small, fast text model, because the job is narrow.
- Short spoken answers. Text-to-speech starts on the first sentence, and Otto offers more instead of reading it all.
- A target for the time from the end of the user's speech to Otto's first word, measured in CI like LEGION's first-sound gate. Kevin sets the number.

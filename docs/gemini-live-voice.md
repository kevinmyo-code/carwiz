# Gemini Live voice

Status: a test voice. The cascade stays the default for every install. Nobody has made a real call on Gemini Live 1 yet.

Kevin asked for a Settings choice that runs Otto's call on Google's speech-to-speech model, `gemini-live-1`, so he can compare it with the cascade on his own phone. He asked for prompt caching and every other trick that makes Live cheaper and more accurate.

## What the choice does

Settings has a "Voice engine" block on Android and the iPhone. "Otto standard" is the cascade: Cartesia Ink-2, Claude Haiku 4.5 on Amazon Bedrock, and Cartesia Sonic. "Gemini Live (test)" runs the call on `gemini-live-1` over the `BidiGenerateContent` WebSocket. Android keeps the pick in `SavedVoicePick`, and the iPhone keeps it in `DefaultsVoicePick`, under the key `voice_pick`. A new install gets `VoicePick.NEW_INSTALL`, which is `Cascade`.

The pick takes effect only on the backend route. The call screen then shows a "Gemini Live" tag. The phone connects to Google itself, with a 10-minute token that `POST /voice_tokens` returns as `gemini_voice`. The backend locks that token to `models/gemini-live-1`.

## How the code is split

- `SpeechToSpeech` in `shared/voice` is the port. It opens a `LiveConnection` from a `LiveSetup`, which holds the brief, the call's facts, the `OttoTool` list, and the units. The connection emits `LiveEvent`s: reply audio, the user's words, Otto's words, a tool call, an interruption, a finished turn, and token usage.
- `GeminiLiveVoice` in `shared/gemini` is the adapter. `LiveVoiceWire` writes the setup and reads the server messages. `GeminiLiveConnection` holds the socket, the resume handle, and the reconnects.
- `LiveCallCoordinator` in `shared/voice` runs the call. `OttoCall` picks it when the vendors carry a `SpeechToSpeech`, and `CallCoordinator` otherwise. Both implement `CallCoordination`, so the call screens did not change.
- The Live call shares the microphone, `TurnDetector`, the speaker, the ring and pickup clips, `ToolAnswers`, `CallGuard`, the transcript lines, `TurnTimer`, and the past-call saving with the cascade.

## Cost and accuracy choices

Each value lives in one place. The wire values are constants in `LiveVoiceWire`.

| Choice | Where | Why |
| --- | --- | --- |
| Otto decides the turns | `automaticActivityDetection.disabled`, `LiveCallCoordinator` | Otto's own `TurnDetector` sends `activityStart` and `activityEnd`. The phone streams the microphone only during a user turn, with its pre-roll, through `LiveMic`. Silence and Otto's own echo never reach Google, so they are never billed and never join the context that each turn bills again. A backchannel such as "mm-hmm" goes through the cascade's barge-in gate, which the bench showed Google's detection lacks. |
| Stable prefix first | `LiveVoiceWire.setup` | The system instruction is the brief, then the call's facts. The full tool set is declared once at setup. Google caches a repeated prefix on its own, at 5% of the input price, and a changed prefix misses that cache. |
| Facts change by note | `LiveFacts.changed`, `LivePrompts.factsChanged` | When the car or the adapter changes mid-call, Otto sends the new facts as a user-role text note before the next turn, and in the next tool reply. The setup never changes, so the cached prefix holds. |
| Context compression | `COMPRESS_FROM_TOKENS` 16,000, `COMPRESS_TO_TOKENS` 8,000 | Live bills the whole context on every turn. The prefix is about 5,000 tokens, so 16,000 leaves room for about 30 turns before Google drops the oldest turns down to 8,000. That caps a turn's input in a long call. |
| Session resumption | `GeminiLiveConnection` | The connection keeps Google's latest resume handle. On `goAway`, or a drop after setup, it reconnects with the handle and keeps the context. |
| No tone tags | `BriefVoice.SpeechToSpeech`, `TagFilter` | The speech brief drops the tone and save-reply sections, because the model speaks with its own voice and the bench showed it reading `[tone: x]` aloud. `TagFilter` also drops any `[...]` from Otto's words in the transcript. |
| Tool lines | `BriefSections` `tool-lines`, `ToolReply.say` | A tool reply carries the exact words to say, such as a save confirmation or a clear-codes question. The brief tells the model to say them as given. |
| Blocking tools | `behavior: BLOCKING` | The model waits for the car's answer instead of guessing. |
| Both transcripts on | `inputAudioTranscription`, `outputAudioTranscription` | The transcript, the past calls, and Otto's memory read them. |
| Minimal thinking | no `thinkingConfig` | Minimal is the model's default and its fastest. Other levels bill thinking tokens. |
| Charon voice | `LiveVoiceWire.VOICE` | Kevin's earlier male Gemini voice. |
| Usage log | `live_usage in= cached= out=` | Each `usageMetadata` is logged with `cachedContentTokenCount`, so the call log shows the cache hit rate. |

## Cost estimate

These numbers are estimates, not measurements. Gemini Live 1 prices, per 1M tokens: text in $0.75, audio in $3.00, text out $4.50, audio out $12.00, cached text in $0.0375, cached audio in $0.15. Transcripts bill as text out. Audio is about 25 tokens a second.

The estimate assumes these figures:

- A prefix of about 5,000 tokens. The speech brief for a set-up, connected car measured 9,278 characters, and the tool declarations 9,000 characters of JSON.
- A turn in which the user speaks for 4 seconds, 100 audio tokens, and Otto for 10 seconds, 250 audio tokens.
- Both sides stay in the context as audio.

| | With cache hits | With no cache hits |
| --- | --- | --- |
| Turn 1 | about $0.0037 | about $0.0073 |
| Turn 10 | about $0.0042 | about $0.017 |
| A 10-turn call | about $0.04 | about $0.12 |

Otto's reply audio is $0.003 of every turn, so it dominates once the cache hits. Each tool call bills the context once more, so three tool calls add about $0.001 with cache hits and about $0.03 without.

Without Otto's own turn taking, the microphone would stream the whole call. A 3-minute call sends about 4,500 audio tokens instead of 1,000, and each extra token is billed again on every later turn. Manual turns save about $0.01 a call with cache hits, and about $0.06 without.

The cascade, for the same 10-turn call, is about $0.08 to $0.12. Sonic is most of it, $0.048 to $0.081 for about 1,250 characters, from [the running costs](recommendations/running-costs.md). Ink-2 is $0.005 to $0.008 for 40 seconds. Haiku 4.5 is about $0.03, at Anthropic's list prices of $1 in, $5 out, $1.25 for a cache write, and $0.10 for a cache read, per 1M tokens. Those Haiku prices were not read again for this change.

So Live costs about half as much as the cascade when Google's cache hits, and about the same or more when it misses. Google says implicit caching gives no guaranteed savings. The `live_usage` lines from a real call will show which column holds.

## What is not verified

- No real call has run. A test needs Kevin's phone, the deployed backend, and his paid keys. Before the first call, he approves its cost.
- The Swift side has not been compiled. Linux cannot build Swift, so the macOS CI builds it. The iOS Kotlin compiled.
- The Rails tests did not run, because the cloud session had no matching Ruby or Postgres. The Ruby files pass `ruby -c`.
- That `gemini-live-1` takes a text note before `activityStart`, and how often it sends `usageMetadata`.
- That the transcription messages are deltas, not the whole text so far.
- Whether Google's implicit cache hits the prefix on every turn.

## Known gaps

- Drive alerts and the Bluetooth notice are not spoken on a Live call.
- The fixed clips, such as the ring, "still there?", and the goodbyes, play in the Sonic voice, while Live replies in Charon.
- The intro clip does not play, and a consult has no "looking into it" line.
- The brief sections are fixed at the call's start. Changed facts arrive as notes.
- When the backend returns no `gemini_voice` token, the call ends. It does not fall back to the cascade.
- `FoundationLiveSocket` in `shared/ios` repeats most of `FoundationCartesiaSocket`.

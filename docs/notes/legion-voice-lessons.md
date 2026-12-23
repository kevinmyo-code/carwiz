# LEGION voice lessons for Otto

LEGION solved several voice speed problems before Otto existed. Otto has re-learned some of them, such as the 2026-12-18 finding that a warm connection cuts the model's first text from about 1 s to 250 ms to 500 ms. Read this page before you change the voice loop, and add to it when you find a lesson that LEGION or Otto paid for.

The sources are LEGION at `d5d0cd8` (`kevinmyo-code/legion`, branch `dev`), Otto `dev` at `fb01e6a`, and the direct voice in [PR 423](https://github.com/kevinmyo-code/carwiz/pull/423) at `3dcbe6e`. A LEGION path with no prefix is under `app/src/main/java/com/kevin/legion/service/`. An Otto path with no prefix is under `shared/voice/src/commonMain/kotlin/app/otto/voice/`. Every fact was traced by reading code and comments. Nothing was run. A number is the one that the named file's comment records.

Since 2026-12-20 the apps no longer call Gemini or the backend's Gemini relay. Every call uses [direct voice](../direct-voice.md). So the Otto column's relay and Gemini facts describe older builds.

## Side by side

"Direct voice" means PR 423: Gemma 4 on Bedrock and Cartesia for speech-to-text and text-to-speech, called from the phone.

### Keeping connections warm

| Area | LEGION | Otto today | Gap |
| --- | --- | --- | --- |
| Warm at the call's start | `cascade/GeminiPrewarm.kt` sends a keyless `HEAD` to the model host when a conversation opens. `cascade/EngineWarmCall.kt` wakes the server, because a cold server took 12 s. | `CallCoordinator.warmUp` warms speech-to-text, text-to-speech, and the model in parallel. The first turn waits for it in `TimeoutRecovery.answerOnceWarm`. Direct voice preconnects Bedrock and opens the Cartesia sockets. | None. |
| Warm again at each turn | `GeminiPrewarm` also fires at the start of each turn, at most once a minute, which is under OkHttp's 5 min idle limit. | Otto warms once per call. Nothing re-warms after a long pause. The relay's pool in `backend/app/gemini/gemini_upstream.rb` keeps a connection for 30 s only. | A turn after a pause can pay a new connection. The 2026-12-18 bench put cold at about 1.2 s and warm at 245 ms for Gemma. |
| Warm before the call | `cascade/CascadeWarmup.kt` builds the prompt and the context at app start, screen on, unlock, and the first sign of the wake word. It also opens the voice socket at that sign and closes it after 5 s if no call takes it. | `HomeWarmUp.kt` preconnects speech-to-text when Home shows, at most once in 30 s. It does not warm the model or text-to-speech. | Small. The ring and the greeting hide most of the call's own warm-up. |
| Two model calls at once on the relay | No relay. | A guess and the final request can run at the same time, and a cut guess closes its Gemini connection. The relay keeps one spare Gemini connection open, so neither has to open one, and logs `connect_ms` when one does. Postgres keeps its connections open between turns, because the first token check after a quiet spell took 300 to 450 ms on 2026-12-18. | The 2026-12-18 relay log put Gemini at 0.50 to 0.59 s on every call. The phone-to-relay trip took 0.14 to 0.44 s, and the slow trips were the turns where a guess ran. |
| Keep sockets for the call | The laptop voice kept one socket for the conversation. | Direct voice keeps one Cartesia text-to-speech socket for the call, and opens the next speech-to-text socket as each turn ends. | None. |

### Caching

| Area | LEGION | Otto today | Gap |
| --- | --- | --- | --- |
| Prompt cache | `cascade/ContextCacheStore.kt` keeps an explicit Gemini cache of the instruction and the tools. It hit 107 of 107 calls, and the implicit cache hit 0 of 9 new conversations. `PrefsCacheMemo.kt` keeps the cache name across app restarts. The comment prices a miss at about 0.1 s. The win was mostly cost. | Otto tested the implicit cache on 2026-12-17 and saw no speed change ([speech vendors](../recommendations/speech-vendors.md)). Direct voice reads Bedrock's `cached_tokens` but asks for no cache. | Not checked whether Bedrock caches Gemma prompts. |
| Prompt built ahead | `cascade/CascadePrep.kt` builds the prompt before the call, after phone logs showed 6.5 s of prompt build on the open path. `cascade/LiveContextKeep.kt` builds place and history ahead, after a first turn spent 2 s of 2.9 s on it. | `ModelAndTools.request` builds the brief at each turn from data already on the phone. | None seen. The turn marks would show a slow build. |
| Fixed lines as audio | `cascade/KeptLineAudio.kt` keeps rendered lines on disk, so the first "Yes?" after a restart is not a 0.75 s render. | Fixed clips ship rendered (`FixedClips.kt`, `tools/fixed_clips`). | None. |

### Streaming

| Area | LEGION | Otto today | Gap |
| --- | --- | --- | --- |
| Speech-to-text | `cascade/StreamingGeminiStt.kt` streams and shows partial words. `cascade/SttStreamBreaker.kt` turns streaming off for the process after repeated faults. `cascade/SttHedge.kt` asks a second time when a batch answer takes 1.5 s. | Streams with partials. Direct voice uses Cartesia Ink. | No hedge for a stalled final. Low value while Ink is streamed. |
| Answer before the turn ends | `cascade/Speculation.kt` asks the model on the streamed guess after 300 ms of quiet (`CLOUD_SILENCE_MS`), before the end of turn. It keeps the draft if the final words match. | `Speculation.kt` starts at the pause mark, asks again as the partial grows during the pause, and asks again on words that land after the end of turn. It keeps the newest guess if the final words match. Since 2026-12-20 the pause mark is 192 ms, and Otto sends Ink `finalize` there. The calls of 2026-12-20 showed why: Ink held back the last words until `finalize`, so the guess at the pause lost on 52 of 53 turns and saved a median of 14 ms. Since 2026-12-23 the pause mark comes after 64 ms when turn-1-mini scores 0.1 or more. | None in design. Not timed on a phone yet. |
| End of turn | Silero plus Smart Turn. A first verdict of 0.95 ends the turn at 300 ms. Since 2026-12-07, a verdict of 0.80 also ends it when the streamed words read finished (`turn/EndOfTurnPolicy.kt`, `EARLY_THRESHOLD_WORDS`). Any other verdict of 0.5 or more ends it at 500 ms of silence. | `EndOfTurnPolicy.kt` has the 0.80 rule (`EARLY_THRESHOLD_WORDS`). Since 2026-12-18, a clear verdict ends the turn at 200 ms (`EARLY_MS`), or when the verdict lands if that is later, and logs `reason=early` whenever it lands. Any other verdict of 0.5 or more ends the turn at 350 ms (`FINISHED_MS`), which the 32 ms windows round to 352 ms. It was LEGION's 500 ms until the Haiku call of 2026-12-18, where 5 of 9 turns waited for it and ended at 512 ms to 544 ms. 350 ms stays above the pause mark, so a guess still starts on the pause. A pause in the middle of a sentence is guarded mainly by Smart Turn, which scores it under 0.5 and holds the turn. A held turn asks Smart Turn again until a verdict of 0.5 or more ends it, logged `reason=extended` past 700 ms (`BASE_MS`). Since 2026-12-18 a hold ends at 1,200 ms of silence (`HOLD_CAP_MS`), logged `reason=cap`, which the windows round to 1,216 ms. It was LEGION's 2,500 ms until a Haiku call that day, where two turns ended `extended`, at 800 ms and 2,016 ms, against 320 ms to 480 ms for the rest. A start shorter than 600 ms with an unclear verdict still waits 1,800 ms (`SHORT_END_MS`). Since issue 398, the streamed words guard it too. When the newest partial heard after the last speech ends on an open word such as "and", "the", or "um" (`WordsSoFar`), a done verdict waits for the 700 ms base and logs `reason=open_words`, unless a newer partial ends closed first. The iPhone runs the same Silero and Smart Turn models since 2026-12-18. Since 2026-12-23 both phones also run turn-1-mini during the turn, and a done verdict counts only when turn-1-mini scores at least 0.08. | None. |
| Model output | Server-sent events. | Server-sent events on both routes. | None. |
| Text to speech | `cascade/SentenceSplitter.kt` speaks the first sentence, or the first 6 words up to a comma. Later sentences go 3 to a request, up to 400 characters. The laptop voice took text as it streamed, in whole words. | `SentenceSplitter.kt` has the same first-clause rule, and Gemini's voice still uses it, because it cannot take text in pieces. With Cartesia, the first sentence goes into one context as the words stream. Since 2026-12-18, its first piece is 4 whole words, or fewer that end in a mark, sent with no Cartesia buffer, and the later pieces keep the 200 ms buffer (see [direct voice](../direct-voice.md)). | On the Haiku call of 2026-12-18, Sonic's first audio came 447 ms to 618 ms after the model's first token, against about 130 ms to 220 ms for Sonic alone. The 200 ms buffer on the first piece is the likely cause of most of the gap, by inference from the code. Not yet timed on a phone with the unbuffered first piece. |

### Tools and turn shape

| Area | LEGION | Otto today | Gap |
| --- | --- | --- | --- |
| Tool count and prompt size | The phone logs put the model as the largest stage of a chat turn, with about 16,600 prompt tokens and 24 tools on every turn ([reuse notes](../legion-reuse.md#what-was-measured-in-legion)). `cascade/ToolGate.kt` sends only the end-call tool for a plain greeting or goodbye. | 15 tools in `OttoTool.kt` on every turn. A 2026-12-17 request held 5,240 prompt tokens. The 245 ms Gemma bench used a short prompt. | Gemma's first text with Otto's full prompt and tools is not measured. |
| Several tool calls | `cascade/RoundCalls.kt` runs reads together, then writes one at a time. | `ToolAnswers.kt` runs calls with `async`. | None. |
| Something to hear while waiting | `cascade/Backchannel.kt` plays a short "Mm." a fixed delay after the end of turn, before the words are known. Tool lines play while a tool runs. | PR 410 plays an acknowledgement when the final words arrive, about 650 ms after the last word. Check-ins play for slow tools. | The acknowledgement waits for the final words. It changes how fast Otto feels, not the answer's time. |

### Barge-in and playback

| Area | LEGION | Otto today | Gap |
| --- | --- | --- | --- |
| Talking over Otto | ADR 0064: 8 of 16 windows over the echo floor, 3 s of echo warm-up, and 544 ms of pre-roll. `cascade/BargeHold.kt` pauses on a cough and resumes. | `BargeInGate.kt` has the same gate, warm-up, and pre-roll. | Pause and resume on a false barge-in is missing. It does not affect speed. |
| Short clip start | `cascade/ShortClip.kt` sets the track's start threshold to one frame. A default track waits for its whole buffer, so a short clip went unheard. | `androidApp/.../AudioTrackSpeaker.kt` uses a small buffer and no start threshold. | Not checked on a phone for short clips. |

## Gaps ranked by expected win

The wins are estimates from the numbers above. None is measured on Otto.

PR 423 and PR 435 closed gaps 2, 3, 4, and 5 on 2026-12-18. Gap 4 is closed for the first sentence only. The later sentences still get one context each, because their text is whole before the earlier audio ends. [Where a reply's delay goes](reply-delay.md) has the times from Kevin's phone with all four in place, and ranks what is left.

1. Measure Gemma with Otto's real prompt. The 245 ms bench sent a short prompt, and LEGION found the prompt and the tools to be the largest model cost. If the full prompt is slow, send fewer tools on plain turns, as `ToolGate` did, and check whether Bedrock caches Gemma prompts.
2. Re-warm at each turn after a pause. Copy `GeminiPrewarm`'s rule: warm the model host at the start of a turn when the last call is more than a minute old. A cold call cost about 1 s more than a warm one in the 2026-12-18 bench.
3. Start the answer earlier. Ask the model on the streamed guess after 300 ms of quiet, as LEGION's `Speculation` does, and add the 0.80 end-of-turn rule. Done on 2026-12-18, with two changes past LEGION: the guess follows the partial during the pause and the words that land after the end of turn, and a clear verdict ends the turn at 200 ms. Phone logs from that day showed why the guess at the end of turn lost 10 times in 11: the partial lagged the final text by its last few words.
4. Stream text into Cartesia on one context for each reply instead of one context for each sentence. This saves the wait for the first clause, about 50 ms to 150 ms by guess, and joins the sentences more smoothly.
5. Warm the model and Cartesia when Home shows, not only speech-to-text. The ring hides most of this gap.

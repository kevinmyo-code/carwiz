# LEGION greetings and fillers

This note prepares the design session for #68 on 2026-12-12. It says how LEGION opens a conversation, how it fills a slow turn, and which carwiz ports each part maps to. It settles nothing. The questions at the end are Kevin's to answer.

The source is `kevinmyo-code/legion` at `d5d0cd8`, the commit that [the LEGION reuse notes](../legion-reuse.md) cite. Paths follow that page: a path with no prefix is under `app/src/main/java/com/kevin/legion/`. Nothing was run. Code facts are traced by reading. A number is "recorded in" the file whose comment or log states it. The phone logs and the reports that those comments cite were not found in the repository, so no number here was rechecked. `tools/tests/fixtures/filler_report_sample.txt` is a test fixture, not a real log.

## What LEGION does at the start of a conversation

LEGION opens a conversation in one of four ways. `service/cascade/OpeningRule.kt` picks the way.

| Opening | Trigger | What the user hears | Context it uses |
| --- | --- | --- | --- |
| `PICKUP` | The user presses Call. | Three rings, then a scripted line such as "Alfred here." | Time of day only. |
| `GREETING` | The wake word. | A one-sentence greeting that the model writes from a facts pack. A scripted line plays when the model is slow. | The facts pack, the place, and the greeting history. |
| `CHIME` | A tap. | A chime. The mic opens at once. | None. |
| `OPENER` | A proactive check-in or Brief me. | The line that the model was asked for. | Whatever the check-in carries. |

The call path is the one that matches Otto's call. It is scripted, and it is context-aware only through the time of day. The model-written greeting runs only after the wake word.

### The call pickup is scripted

`service/cascade/CallPickup.kt` holds 9 lines. Six lines fit any time, such as "{name} here" and "Hello. Go ahead". Three lines have a time window: "Morning. {name} here." (05:00 to 10:59), "Good evening. {name} here." (18:00 to 21:59), and "{name} here. Up late?" (22:00 to 23:59). The picker is `service/ListenCue.kt`. It says a time-window line at most once per window per day and never says the same line twice in a row. It keeps that state in a prefs file, so the state survives process death.

The lines are not bundled audio. The cloud voice renders a line the first time, keeps its audio, and plays it from memory after that. The pickup is picked during the rings, so the voice can render a new line before the last ring ends.

`RingbackRule` in `service/cascade/CallRingback.kt` rings 3 times at 1,600 ms on and 1,200 ms off. The constants give 7.2 s for the three rings, and the comment says about 8 s. If the voice is not ready by then, it rings up to 6 times. Kevin ruled for the rings on 2026-11-28.

After the pickup line, `speakPickup` in `service/cascade/CascadeSession.kt` calls `afterReply`, which returns to listening. In the phone app's Call path at `d5d0cd8`, no model line follows the pickup.

### The wake-word greeting is model-written

The greeting has three parts.

1. **The facts pack.** `greeting/GreetingFacts.kt` parses `GET /api/greeting/facts`. The engine builds the pack in `server/greeting/facts.py` from 5 sources: `ended_events`, `today_events`, `due_soon`, `body`, and `money`. The phone adds a sixth source, `place`. The pack has no car source.
2. **The lead picker.** `GreetingBlock.lead` in `greeting/GreetingBlock.kt` picks one topic. It tries the sources in an order that depends on the hour. Place always comes first. After place, the morning order tries `due_soon` and the evening order tries `ended_events`. Place leads only when the user has arrived somewhere new. Money leads only for a budget over its cap, at most once a day. No kind of topic leads twice in a row. With no topic, the plan is a short hello about nothing.
3. **The prompt.** `greeting/GreetingPrompt.kt` asks for one sentence of 15 words at most. It names the subject in a few words and marks its fact line `[LEAD]`. The model may mention nothing outside the pack.

`GreetingOpening.prepare` in `greeting/GreetingOpening.kt` turns these parts into a `GreetingPlan`: `Personal`, `Hello`, or `Scripted`. Before any of the line plays, `service/cascade/GreetingGate.kt` checks the whole line. If the user spoke while the line was held, the line is dropped. If the line was slow or not whole, the scripted line plays. If the line calls the user by a wrong name, the scripted line plays.

Each source in the pack has one of three states: `FACTS`, `EMPTY`, or `UNREADABLE`. The prompt tells the model that an unread source is never clear. The pack also lists the topics already raised, answered, or silenced, so the greeting never raises the same topic twice.

The greeting deadlines are in `GreetingBudget`, in `greeting/GreetingOpening.kt`.

| Constant | Value | What it bounds |
| --- | --- | --- |
| `PACK_MS` | 1,500 ms | The wait for the facts pack when no usable pack is kept. |
| `FIRST_OUTPUT_MS` | 2,500 ms | From the greeting request to its first text or audio. |
| `WHOLE_LINE_MS` | 3,000 ms | From the first text to the whole line. |

A second wake-word path exists. When the "answer on the engine" setting is on, the engine writes the greeting, and the phone sends only the place and the greeting history (`speakEngineGreeting` in `CascadeSession.kt`). `EngineBrainSettings.on` is false until the engine turns it on. This note did not read the engine side in `server/greeting/` or `server/agents/voice/`.

### The car-aware greeting is in the head unit app

`headunit/` holds LEGION's older head unit app. It likely came from Midnight AI, judging by its package name `com.kevin.midnightai` (inferred). Its `speakOpener` in `headunit/app/src/main/java/com/kevin/midnightai/service/AriaForegroundService.kt` greets the driver when the car starts, after a 1,500 ms delay (`OPENER_DELAY_MS`). The prompt carries the part of the day, the saved place, the weather, the trouble codes, and a low battery under 12.0 V. Now and then it also asks for an odometer reading. Its docstring says the opener uses the calendar, but the code reads no calendar. It reads the codes from the adapter at greeting time, through `ObdBluetoothManager.getDtcCodes()`, which sends mode `03`. carwiz's rule is that a voice turn never reads the adapter.

## How LEGION keeps context ready before the user speaks

LEGION prepares most of the context before the tap. The facts pack and today's snapshot refresh at app start, at screen on and unlock, at a wake word's onset, after each conversation, and on a timer while the screen is on. The live context refreshes on the same moments, except that the end of a conversation drops it. The prompt cache is created on demand during a turn.

| What | File | Kept for | Refresh rules |
| --- | --- | --- | --- |
| The greeting facts pack | `greeting/GreetingPackCache.kt` | 30 min and today only (`MAX_AGE_MS`) | The timer runs every 10 min (`TIMER_MS`). A prefetch skips a pack younger than 5 min. A refresh skips one younger than 30 s. Every tap starts a refresh for the next tap. Items whose time has passed are dropped at use. |
| The live context: place, the last chats, and the car notes | `service/cascade/LiveContextKeep.kt` | 5 min (`FRESH_MS`) | It is not used if the user moved more than 1,000 m or the adapter link changed. A kept copy speaks for one turn at most. |
| Today's snapshot: calendar, due work, and lists | `service/cascade/TodaySnapshot.kt`, `service/cascade/SnapshotBlock.kt` | 30 min and today only | A write drops the held copy, and the next read replaces it. |
| The cached prompt prefix: system text, tools, and tool config | `service/cascade/ContextCacheStore.kt` | The cache TTL | A turn never waits for the cache. |

The car enters only through the live context, in `buildLiveContext` in `ai/AriaBrain.kt`. While the adapter is connected, it states the stored codes from the last read. When the codes are empty, it says no codes were stored when the conversation opened.

The live context and the snapshot ride in the first user turn, after the cached prefix (`preamble` in `service/cascade/CascadeRules.kt`). ADR 0093 (`docs/adr/0093-voice-agenda-block-is-a-bounded-push-exception.md`) states the rule. Volatile facts never go in the system instruction or the tools, so the cache prefix does not change.

## How LEGION fills a slow turn

`service/cascade/FillerTiming.kt` holds every filler timing. Each time is measured from the phone's end-of-turn decision.

| Filler | Words | When | Files |
| --- | --- | --- | --- |
| Acknowledgement | 11 words, such as "Mm.", "Right.", and "Yeah." | At the end of the turn, on every turn | `service/cascade/Backchannel.kt`, `service/cascade/AckClips.kt` |
| Task line | Names the work, such as "Reading the car." | When a tool is still running after 300 ms | `service/cascade/ToolFillers.kt`, `service/cascade/WorkingLine.kt` |
| Wait line | 10 neutral lines, such as "Still on it." | 2,500 ms after the last filler ended | `service/cascade/WaitFillers.kt` |
| Long-wait line | 4 lines, such as "Taking a while." | A later wait line | `service/cascade/WaitLinePools.kt` |
| Time-of-day line | 9 lines, such as "Up late, then." | The first wait line, at most 1 waiting turn in 3 | `service/cascade/WaitLinePools.kt` |

These rules hold for every filler.

- A filler promises nothing and claims no result. An acknowledgement plays before the transcript exists, so "Got it." is not allowed. A task line names the work that started, never what came back.
- The acknowledgement, wait, long-wait, and time-of-day clips ship in the APK under `app/src/main/assets/fixed_clips/`. Each acknowledgement and each neutral wait line has two takes. `lines.json` there is the one list of their words. A clip plays from memory or not at all.
- A clip must pass a length gate. An acknowledgement must be 120 ms to 700 ms long, and a wait line 200 ms to 1,300 ms.
- One turn plays at most 4 fillers of all kinds (`MAX_PER_TURN`).
- No acknowledgement repeats within 6 turns, and no wait line within 5 wait lines.
- No acknowledgement or wait line plays during a phone call on the line, in Quiet mode, or on a turn that is not the user's. LEGION's own Call mode is not a phone call for this rule (`Backchannel.callOnLine`), so fillers play in an Alfred call. This is read from the code, not seen in a log.

### The dead-air rule uses a measured latency

`service/cascade/DeadAir.kt` is the one place where a filler decision reads a measured latency. The other filler timings are fixed delays from the end of the turn.

- After the answer's first audio is in hand, no wait line starts.
- After the answer's first clip is requested, a wait line starts only if it ends by the expected first audio plus 300 ms (`MAX_HOLD_MS`).
- The expected first audio is the session's last measured time from request to first audio, held between 300 ms and 2,500 ms. With no measure yet, it is 800 ms for the cloud voice (`CLOUD_FIRST_AUDIO_MS`) and 1,000 ms for the laptop voice.
- If the audio is 700 ms past its expected time (`STALE_MS`), wait lines may start again.
- When the answer's audio arrives, a playing wait line with at most 300 ms left finishes (`FINISH_MAX_MS`). A longer one is cut.

`CascadeSession.kt` updates that measure on each answer: `lastFirstAudioMs = now - asked`.

### Two filters guard the model's own text

- `service/cascade/LeadingFiller.kt` drops a first sentence that exactly matches a scripted filler line, such as "Checking". Spoken after a filler clip, it sounded like a stutter.
- `service/cascade/FillerTurn.kt` catches a tool turn that ends on a filler sentence only. The model gets one more round. A second filler-only end is the failure line.

## What LEGION measured

Each figure is recorded in the file named. Each came from a phone log or a drive that is not in the repository.

| Figure | Recorded in |
| --- | --- |
| A model-written greeting took a median 2.3 s to first audio on the 2026-11-19 drive. | `service/cascade/CallPickup.kt`, `service/cascade/OpeningRule.kt` |
| The engine answered the facts pack request in 1.6 s to 2.0 s, past the 1.5 s budget. On 2026-11-15 every open fell back to the scripted line. | `greeting/GreetingPackCache.kt` |
| Before the acknowledgement, the median first filler came 2.3 s after the last word. 58 of 111 turns on the 2026-11-19 drive had no tool, so no task line could play. | `service/cascade/Backchannel.kt` |
| On 2026-11-20, 15 turns had a median of 4.25 s, which the comment gives as the time to the answer (inferred from its wording). The old wait timing (3.5 s, then 4 s, at most 3) left 10 of 15 turns with a silence over 2 s. | `service/cascade/WaitFillers.kt` |
| The cloud voice took 0.78 s from request to first audio on a drive. One turn played "Mm." at 0.6 s, then 3.9 s of silence. | `service/cascade/DeadAir.kt` |
| The cloud voice padded each one-word clip with 80 ms to 520 ms of silence on each side, so no raw clip passed the length gate until it was trimmed. | `service/cascade/Backchannel.kt` |
| One first turn spent about 2 s of its 2.9 s wait on the live context, which led to building it ahead. | `service/cascade/LiveContextKeep.kt` |
| The explicit prompt cache hit 107 of 107 calls. The implicit cache hit 0 of 9 new conversations. | `service/cascade/ContextCacheStore.kt` |
| In the CI bench, the hand-off from the end-of-turn decision to the acknowledgement's first sample took 0 ms to 13 ms over 400 turns. The bench runs on CI machines, not a phone. | `tools/voice_eval/first_sound_baseline.json` |
| A cost audit modelled generated greetings as 13% of Gemini Live generations. This figure is a model, not a measure. | `docs/adr/0087-live-surface-diet-and-scripted-opening.md` |

## What worked and what failed

The dates come from the ADRs, the code comments, and `memory/library/decisions.md`.

- **2026-11-10.** ADR 0087 replaced the spoken greeting with scripted lines, mainly to cut the cost of Gemini Live.
- **2026-11-13.** ADR 0091 brought back a personal greeting built only from a facts pack, with the scripted line as the fallback.
- **2026-11-15.** Fetching the pack at the tap failed every time. The fix fetched the pack ahead of the tap and kept the last good one.
- **2026-11-16.** Tone checks found greetings that read like a report, with exact cents. Most greetings led with a budget. A place said twice came out as "again". Back-to-back hellos used about three phrasings in five. The fix named the subject in a few words, kept figures out of money leads, capped each topic kind, and passed the last hellos as wording not to reuse.
- **2026-11-17.** Kevin ruled that the web assistant, which runs on the engine, behaves like the phone, with a context-aware spoken greeting on open. This note did not read how the engine builds that greeting.
- **2026-11-19.** The model-written greeting measured a median 2.3 s. A tap became a chime, and the wake word kept the greeting. The same speed plan added the acknowledgement. By 2026-11-20 it played 600 ms after the end of the turn.
- **2026-11-20.** Kevin ruled that the acknowledgement plays on every turn, Bluetooth included. Wait lines chained at 1.8 s, then 2.5 s, up to 6 a turn.
- **2026-11-21.** Kevin asked for the first sound as soon as the turn ends. The acknowledgement moved from 600 ms to 0 ms. A test holds its start to 150 ms (`ACK_MAX_START_MS`). The dead-air rule closed the silence after the acknowledgement.
- **2026-11-24.** A call got the scripted pickup, because a model hello took two seconds.
- **2026-12-04.** The cap fell to 4 fillers a turn, because six sounded like a stutter. With five wait lines the rotation looped, so more lines and a hash spread were added. A task line was keyed on the tool name before. It now plays only for a call still running after 300 ms. Under the name-based rule, a time read of 3 ms to 6 ms got the line "Checking your day". In the same round of work, wait lines that guessed the subject from the user's words were dropped, because the guesses were wrong.
- **2026-12-07.** Kevin moved the first wait line to 2,500 ms after the acknowledgement ends, about 3 s after the end of the turn, so it plays only on a slow turn.

## How LEGION maps onto carwiz's voice ports

The carwiz ports are in `shared/voice/src/commonMain/kotlin/app/otto/voice/`. When this note was written, `SentenceSpeech` played a `Pickup` clip at call start and one `Filler` clip 1,500 ms after the reply started. It played an `Apology` clip when a vendor failed. The reply starts when the turn ends, so the filler played about 1.5 s after the end of the turn. [Fast turns](../architecture.md#fast-turns) says how the sounds before an answer work today.

| LEGION mechanism | carwiz port today | What is missing |
| --- | --- | --- |
| Scripted pickup with time windows (`CallPickup`, `ListenCue`) | `ClipPicker.next(ClipKind.Pickup)`, `ClipLibrary` | `Clip` has no time window or tag, and `next` takes no clock. The "last clip" state is in memory, so it resets when the process dies. |
| Ringback before the pickup (`RingbackRule`) | None | A ring sound and a rule for when it stops. |
| Model-written greeting (`GreetingOpening`, `GreetingBlock`, `GreetingPrompt`) | None. `OttoBrief.facts`, `Memory.recall()`, and `CarTools.car` hold the inputs. | A turn where Otto speaks first. `CallCoordinator` answers only user turns. Also missing: a greeting prompt, a lead picker, and a fallback rule. |
| Greeting gate: drop when the user speaks, fall back when slow (`GreetingGate`) | `TimeoutRecovery`, `VendorDeadline` | A rule for a user who talks over the opening line. Today a slow vendor gives an apology, not a fallback line. |
| Topic history: raised, answered, and silenced | `Recall.openIssues` is a `List<String>`. | An open, raised, or answered state per issue, which [the Midnight AI review](midnight-ai-review.md) also asks for. |
| Facts pack kept ahead of the tap (`GreetingPackCache`) | `CarTools.car()` reads the selected car from the saved garage each time it is asked. | `Memory.recall()` runs inside the warm-up after the pickup, not before the tap. `Recall` has no read time. |
| Three states per source: facts, empty, unreadable | `CarSnapshot`: `NoCar`, `NotScanned`, `Scanned` with `notRead` | `Recall` has no "could not be read" state. |
| Context that changes during a call (`LiveContextKeep`, `TodaySnapshot`) | `ModelAndTools` reads `tools.car.value` on every model round. | Whether the adapter is connected now. `Recall` is fixed at warm-up. |
| Fixed prefix, volatile facts in the first user turn | `OttoBrief.INSTRUCTIONS`, with `OttoBrief.facts` as the first user turn | An explicit prompt cache, which [the architecture](../architecture.md#voice-module-layout-checkpoint-2) plans. |
| Acknowledgement at the end of the turn (`Backchannel`, `AckClips`) | `ClipKind.Filler` | An acknowledgement clip kind and a timer that starts at 0 ms. |
| Chained wait lines with a cap (`WaitFillers`, `FillerTiming`) | One `Filler` at 1,500 ms | Wait and long-wait clip kinds, a cap per turn, and a rotation longer than one clip. |
| Task line while a tool runs (`ToolFillers`) | `ModelAndTools.run` times each tool. | A signal from a tool start to `SpeechOut`, and a clip kind per tool. |
| Dead-air rule (`DeadAir`) | `SentenceSpeech` stopped a played filler at the first answer audio. | A kept measure of text-to-speech first audio, and a length on `Clip`. Without a length, a rule cannot test whether a clip ends in time. |
| Filters on the model's text (`LeadingFiller`, `FillerTurn`) | `SentenceSplitter` | Both filters. |
| Timing lines (`TurnGap`, `TtsFirstAudio`, `greeting_pack`) | `TurnMark` has 10 marks, among them `Pickup`, `EndOfTurn`, `ModelFirstToken`, `ToolTime`, and `FirstAudio`. | Marks for a filler played, the first sound of any kind, the longest silence before the answer, text-to-speech first audio, and where the greeting's context came from. |

## Where #68 differs from LEGION

- #68 says the greeting depends on context, "as in LEGION". LEGION's call pickup was scripted, with only time windows. Its context-aware greeting ran on the wake word and drew on the user's day, not the car. Only the head unit greeting used the car, and it read the adapter at greeting time.
- [The v1 requirements](../prd-v1.md) say Otto picks up with a recorded "Otto here!" and that his first line already uses the car's codes and an open issue. The LEGION phone app at `d5d0cd8` never puts a model line after a pickup line in one opening.
- #68 says fillers play when a turn is slow. LEGION's acknowledgement plays on every turn, and only its wait lines depend on how slow the turn is.
- The 1 s target counts the first word of the real answer. LEGION's first-sound gate timed the acknowledgement.
- [The architecture](../architecture.md#fast-turns) says "Otto here!" plays the moment the user taps. LEGION's rings hold the pickup for at least 7.2 s.

## Questions for Kevin

1. What is the greeting? It could be the pickup clip alone, picked by context. It could be a scripted pickup and then a model-written first line, which the v1 requirements suggest. Or a model-written line could replace the pickup. LEGION's model-written greeting took a median 2.3 s. If Otto writes a line, how long may it take before a scripted line plays instead? LEGION allowed 2,500 ms to the first output and 3,000 ms more for the whole line. Does the 1 s target apply to that line?
2. What does "by measured turn latency" mean for fillers? It could be a fixed delay from the end of the turn, as LEGION's wait lines use. It could be the session's measured first audio, as `DeadAir` uses. Or it could be the turn kind, such as a tool that reads the car. Which threshold replaces carwiz's 1,500 ms?
3. Which contexts feed the greeting? The candidates are the time of day, the selected car, its codes and the last scan time, whether the adapter is connected now, Otto's open issues, the user facts, recalls, and the time since the last call.
4. Is an acknowledgement on every turn, such as "Mm.", a filler? With a 1 s target, it may often play just before the answer.
5. How many fillers may play in one turn, and should a long wait chain a second line? LEGION settled on at most 4, with 2,500 ms between holding lines.
6. Should a running tool name its work, such as "Reading the car."? carwiz plans about five tools, so that is about five more clip sets.
7. Should a call ring before Otto picks up? LEGION rang 3 times, at least 7.2 s.
8. Must every greeting and filler clip be recorded ahead? A line that names the car or an issue cannot be recorded ahead. LEGION rendered its pickup lines with the cloud voice and kept the audio. Its acknowledgement and wait clips ship in the APK.
9. Should Otto remember which issues it raised in a greeting, so it does not raise the same issue on every call? That needs a state per issue in `Recall`.

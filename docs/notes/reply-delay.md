# Where a reply's delay goes

Kevin wants Otto's answer to start under 800 ms after the user's last word, on every voice turn. This note splits the delay as measured on his phone on 2026-12-21, says what each fix of that day saves, shows his calls since then, says what the move to Claude Haiku 5.5, [smaller requests](#requests-that-make-the-trip-once), and [look-ups before the model asks](#look-ups-before-the-model-asks) change, shows how [the phone fell behind the microphone](#the-phone-fell-behind-the-microphone), and lists what was tried and dropped. Read it before you work on the speed of a call. [The LEGION voice lessons](legion-voice-lessons.md) cover the time before direct voice.

## The measured delay

The numbers come from the voice logs of Kevin's 4 newest spoken calls, all with [PR 539](https://github.com/kevinmyo-code/carwiz/pull/539). They hold 24 turns that reached the model: 18 plain ones, and 6 in which the model looked something up before it spoke. `tools/evals/reply_latency.py` prints the same split for any uploads. See [its readme](../../tools/evals/README.md#see-where-each-replys-delay-goes).

| Stage | Plain turn, median | What it covers |
| --- | --- | --- |
| `ask` | 364 ms | The last word to the model request that answered. The end of turn and Ink's last words are in here. |
| `model` | 590 ms | That request to the first chunk of Haiku, which was Claude Haiku 4.5 on Amazon Bedrock then. |
| `words` | 135 ms | Haiku's first chunk to the first text handed to Sonic. About 50 ms of it is the tone tag that opens each reply. |
| `voice` | 163 ms | That text to Sonic's first audio. |
| The whole answer | 1,380 ms | The best turn took 1,147 ms and the worst 2,155 ms. No turn was under 800 ms. |

The medians of the stages do not add up to the median of the whole.

- A turn with a look-up took a median 2,726 ms, because it needs two model requests.
- Code questions are half of the slow turns. In all 59 recorded calls, up to app version 0.1.93, 20 of 153 spoken turns waited for a look-up, and 10 of the 20 waited for a code's playbook. In 9 of those 10 the user asked about the codes or the light, which the app can tell from the words. Saving a car detail came next, with 5. The others came up once each.
- An acknowledgement clip played on 13 of the 24 turns. On 12 of them it came 473 to 756 ms after the last word. The other one had to wait for a late end of turn. With the clips, the first sound came under 800 ms on 11 of the 24 turns.
- Two plain turns were ready before the end of the turn was decided, and waited 456 and 871 ms for it. One reached the 1,200 ms cap on a hold, and one was a short start, which waits 1,800 ms.
- Three later calls, on app version 0.1.113 and still without the fixes below, gave plain turns of 1,383, 1,536, and 1,554 ms.
- The prompt cache hardly changes Haiku's first chunk. In 39 recorded calls, the 21 requests that found nothing cached took a median 566 ms, and the 169 that read the cache took the same. Set against the later cached requests of its own call, a first request with nothing cached was a median 23 ms slower, over 10 calls. A first request that read the cache was 24 ms faster, over 12 calls. So the cache saves money, and about 0.05 s.
- The length of the prompt hardly matters either. Inside a call, 1,000 more uncached tokens added about 10 ms, with a 95% interval of 4 to 15 ms, once the 3 slowest of the 190 requests are left out. With an adapter connected, the live values are most of the 600 or so uncached tokens in a turn.
- Haiku's speed varies by itself, about as much from one call to the next as inside a call. In the 22 calls with at least 3 requests, the median first chunk ranged from 426 to 828 ms. The pause before a request, its round, and its place in the call made no clear difference.

An earlier version of this note said that the cache saves 0.2 to 1.3 s and that 1,000 uncached tokens cost 130 ms. Those figures came from 3 and 21 requests. The 190 requests replace them.

### Inside the model stage

- **The phone's connection takes about 190 ms of each request.** Amazon CloudWatch counts by the minute, and 57 of its minutes held 150 of the recorded requests. The phone saw Haiku's first message a median 621 ms after it sent the request, and CloudWatch counted 434 ms to the first token. One call on a fast network lost only 28 to 39 ms this way. A request is about 26 KB, and nearly all of it is the brief and the tools. By TCP's rules, a connection that was quiet sends about 14 KB and then waits for the other side, so each request makes the trip twice. Compressed, it would be 8.5 KB, but Bedrock does not read a compressed request. Anthropic reads one, so [requests to Haiku 5.5](#requests-that-make-the-trip-once) are smaller now.
- **Haiku's first message holds no text.** In 97 turns it came a median 578 ms after the request. The tone tag was complete 148 ms after it, and the first text for the voice came 13 ms later. Haiku writes a token in about 9 ms, so the tag itself is about 50 ms of the 148.
- **Every request runs in Ohio.** CloudTrail shows all 198 recorded requests in `us-east-2`, so the cross-region profile sends none of them far away. The 14 slowest of 170 took 900 ms or more to the first message, and they reached AWS a mean 0.5 s late. So most of what made them slow happened before Bedrock had the request.

Each `bedrock_call` line now carries `first_text_ms` and `server_ms`, and `reply_latency.py` prints the connection's part of each turn.

## What the fixes save

The savings are estimates from the recorded turns, and the free tests prove only the order of events. [One call](#the-first-call-with-the-fixes) on 2026-12-22 and [three calls](#three-calls-on-2026-12-23) a day later timed them on a phone.

| Fix | Turns it helps | Saves |
| --- | --- | --- |
| The app looks up a code's playbook before it asks the model. See [code playbooks](../architecture.md#code-playbooks). | Questions about the car's codes, "what causes that?" right after Otto names one, and "done" after a live test | One model request, about 1.3 s |
| The call start fills the prompt cache while the greeting plays. See [warm connections](../direct-voice.md#warm-connections). | The first turn of a call with no call in the 5 minutes before it | About 0.05 s |
| A turn ends on the words that its last pause already flushed. See [how a call runs](../direct-voice.md#how-a-call-runs). | About 80% of turns then, and fewer once the flush came sooner. See [the second request](#the-second-request-for-the-last-words). | About 0.16 s on the acknowledgement. The answer itself gains only when its guess had to wait for the last words. |
| Voice keys renew behind the turn that needs them | One turn in each 5 minutes of a call | About 0.2 s |

The prompt cache fix may not be worth its code. If the first 10 calls on app version 0.1.116 or later show no faster first turn, take `ModelPrimer` out.

No recorded look-up was a "what causes that?" follow-up. That rule is there for the first question after the car is read, which the longer test calls of [PR 582](https://github.com/kevinmyo-code/carwiz/pull/582) ask.

A fifth fix came out again on 2026-12-23. From 2026-12-18 the voice started on the first 4 words of an answer. A check on the real service showed that Sonic then left 440 ms of silence in the middle of the first sentence. See [how a call runs](../direct-voice.md#how-a-call-runs). The voice now waits for the whole first sentence. By estimate that starts it about 0.07 s later at the median, and 0.2 s later on one reply in ten. The estimate comes from the text of 159 stand-in replies, at about 3 ms for each character that Haiku writes. On Kevin's phone the wait was [longer](#three-calls-on-2026-12-23).

Since the same day, the words before a look-up, such as "Let me check.", go out as soon as the model starts to write the tool call. Without that, whole sentences would have held them until the call was written, 0.3 to 0.8 s later by estimate.

A "done" after the misfire test also has to read the misfire counts from the car, which takes 11 requests. The app now starts that read when the turn starts, not when the model asks for it. One run on the simulated car, with a model as slow as on Kevin's calls, gave these times from the start of the turn to the answer's first word:

| Adapter's time for one request | Before | After |
| --- | --- | --- |
| 0 ms | 1.9 s | 0.6 s |
| 50 ms | 2.5 s | 2.0 s |
| 100 ms | 4.1 s | 2.0 s |
| 200 ms | 6.2 s | 4.0 s |
| 400 ms | 9.9 s | 8.2 s |

Together the fixes that stay in bring a plain turn to about 1.4 s, by estimate. The free changes that are left cannot reach 800 ms, because Ink's last words and Haiku 4.5's first chunk alone take about 950 ms.

## The first call with the fixes

Kevin's first call with the fixes came on 2026-12-22, on app version 0.1.146. It had 9 turns. None of them asked about a code, so the playbook fix is still untimed.

Without the first turn, the answers took a median 1,461 ms, against 1,380 ms before the fixes. The best took 1,203 ms. The median stages were 356 ms for `ask`, 638 ms for `model`, 112 ms for `words`, and 163 ms for `voice`. So this call shows no gain. One call cannot settle it, because `model` differs between calls by more than the 80 ms that the fixes should save on a plain turn.

The first answer took 2,462 ms, because the phone had no network when the call started. The warm-up failed after 35 ms with `UnknownHostException`, and nothing tried it again until the user spoke 6 s later. So the voice key and the sockets came during the turn, which cost about 1 s. Otto also apologised right after the ring, and skipped his opening question. The log does not show when the network came back. It is the only start that failed in 25 recorded calls on Kevin's phone.

A start that fails now tries again 0.5, 2.1, and 4.2 s after the first failure, and Otto apologises only when all four tries fail. He still asks his opening question if it can start within 2.5 s of the greeting. Android answers a failed host lookup from memory for 2 s, so the second and third retries wait that out.

## Three calls on 2026-12-23

Kevin made three calls on 2026-12-23, on app version 0.1.212. It has [the sound on nearly every turn](#a-sound-on-nearly-every-turn), [the model that hears the turn is over](#a-model-that-hears-the-turn-is-over), and the voice that waits for a whole sentence. Haiku 4.5 on Bedrock still gave every answer, because the server could not hand out keys for Haiku 5.5 yet. The calls hold 21 spoken turns: 16 plain ones, 1 with a look-up, 1 that the app answered with its own line, and 3 whose answer never started.

| Plain turn, median | 2026-12-21, 18 turns | 2026-12-22, 8 turns | 2026-12-23, 16 turns |
| --- | --- | --- | --- |
| `ask` | 364 ms | 356 ms | 278 ms |
| `model` | 590 ms | 638 ms | 593 ms |
| `words` | 135 ms | 112 ms | 203 ms |
| `voice` | 163 ms | 163 ms | 178 ms |
| The whole answer | 1,380 ms | 1,461 ms | 1,387 ms |

- **The first sound came much sooner.** It came a median 416 ms after the last word, against 757 ms on the calls before the new rules, and under 800 ms on 16 of the 21 turns. The other 5 are turns that Otto held open.
- **`ask` is about 80 ms shorter.** The listener asked Ink for the last words after 64 ms of quiet on 31 of 43 pauses. It took a median 14 ms for each check, and never more than 34 ms.
- **`words` is longer.** It now holds the wait for the whole first sentence. On the 12 turns that waited for no hold, it took a median 319 ms. Otto's wording changed on the same day, so longer first sentences may be part of it.
- **Held turns are the slow ones.** On 11 of the 16 plain turns, the turn ended within 0.42 s of the last word, and the answer took a median 1,357 ms. On the other 5 the turn ended after 0.7 to 1.2 s, and the answer took a median 1,798 ms. On 4 of those 5 the guess had begun its answer 173 to 519 ms before the final words came.
- **The phone's own work is small.** The quick sound came a median 38 ms after the final words. A guess's request left a median 10 ms after the guess began.

All these times stop when the phone hands the first audio to its speaker. The first word came about 0.1 s later still, because Sonic starts with silence.

## The silence before the first word

Sonic starts every take with near silence. In 71 raw takes of Otto's voice, a median 125 ms passed before the first sample over 100, where full scale is 32,767. The shortest time was 35 ms, and the longest 241 ms. The phone played it, so the user waited for it on every answer.

Since 2026-12-23 `LeadingSilence` in `shared/voice` leaves it out, on both apps.

- It cuts everything up to 10 ms before the first sample over 100. That was a median 115 ms in the 71 takes. The level is low so that a breath or a soft "s", "h", or "f" stays.
- It never cuts more than the time that nothing has played. So the pause behind a quick sound or an earlier sentence stays as long as Sonic meant it.
- The sound starts once 200 ms of it are in hand, or its sentence has ended. Until now the silence gave a slow network time to catch up. In three takes on the laptop, 200 ms of sound were in hand 5 to 13 ms after the first piece.
- A sentence with no sound at all plays whole, so it still counts as said.

The log line `silence_cut` gives the length of each cut, and `first_audio` is then the first word. Right behind a quick sound the cut is shorter or missing, and the silence that is left still plays before the word. To compare a call with an older one, add about 0.1 s to the older call. On [the first call with it](#the-first-call-on-haiku-55) it left out 111 and 130 ms. Nobody has heard it over a car's Bluetooth yet.

## A sound on nearly every turn

A quick recorded sound, such as "Hmm." or "Okay.", covers part of the wait for the answer. It comes much sooner than the answer, so it decides on most turns when the user first hears Otto. Until 2026-12-23 it skipped answers of one or two words and half of the turns after one that had a sound. On that day Kevin asked for it on more turns, and [fast turns](../architecture.md#fast-turns) says how it is picked now.

The new rules were run over 91 of Kevin's answered turns, from 22 calls between 2026-12-19 and 2026-12-22. The times are estimates. A turn that had no sound on the call gets one 15 ms after its final words, as the other turns did.

| | As recorded | With the new rules |
| --- | --- | --- |
| Turns with a sound | 58 | 85 |
| First sound, median | 757 ms | 553 ms |
| Turns whose first sound comes in under 800 ms | 46 | 69 |

Five of the 6 turns without a sound are a thank you or a goodbye, and one is a hello.

- The sound brings the answer no sooner. On 6 turns the answer would have to wait until the sound ends, for a median 257 ms and at most 394 ms.
- When no answer text has come 1 s after the sound, Otto says something like "One sec." That would happen on 8 turns, and it would hold back 6 of the answers by a median 230 ms.

On [Kevin's three calls](#three-calls-on-2026-12-23) with the new rules, all 21 turns had a sound, and he never heard a "One sec." Four of the 18 answers waited for the sound to end, for 194 to 281 ms. The `first_audio` line logs that wait as `behind_sound_ms`.

All 4 were held turns whose guess had begun its answer before the final words came. A guess hands its text over only after the final words, and the text reached the voice 52 to 110 ms after them. By then the sound had started. So since 2026-12-23 no sound plays when the guess holds a whole first sentence. See [fast turns](../architecture.md#fast-turns). By their timing, that was so on at least 3 of the 4. By estimate, the answer then starts about 0.2 s sooner, and the first sound comes about 0.2 s later.

### Which sounds fit

On 3 of Kevin's calls on 2026-12-23, 3 of 21 quick sounds did not fit what he had said. A sentence that no rule knew got one of nine sounds. Five of them, "Mm-hm.", "Uh huh.", "Yeah.", "Gotcha.", and "Alright.", agree with the user. After a problem or an objection they sound as if it did not matter. So each row of `AckChoice` now names its own sounds, and one row catches a problem that no other row knows.

The lists of sounds come from 960 made-up sentences, most of them hard ones, such as complaints, objections, and small talk after an answer. Four AI listeners, each with its own set and no view of the rules, marked the sounds that fit each sentence and the sounds that are wrong. The rules were written with two of the sets in view. For the other two, only the totals were read. Each share below is the chance that a sentence gets a sound that its listener marked as wrong, or as fitting.

| Set | Sentences | Wrong sound, before | Wrong sound, now | Fitting sound, before | Fitting sound, now |
| --- | --- | --- | --- | --- | --- |
| In view | 170 | 36% | 9% | 32% | 57% |
| In view | 370 | 20% | 5% | 20% | 39% |
| Held out | 170 | 37% | 16% | 31% | 55% |
| Held out | 250 | 18% | 9% | 23% | 39% |

The rest of the time, a sentence gets a sound that its listener marked as neither.

On Kevin's 21 turns, the sound fits on 19 with the new rules, up from 16. An AI session read those turns too, so no person has scored the sounds yet. Of the other two, one is doubtful. The other was a "no" with a question behind it, and it got its rule after that check.

Two more sets test the risk that a sound passes for a yes. In each, 100 made-up sentences plan to drive on, put a repair off, or play a problem down. "Okay.", "Got it.", "Right.", and every sound that agrees count as a yes. The share is the chance that such a sentence gets one.

| Set | A yes, before | A yes, now |
| --- | --- | --- |
| In view | 71% | 30% |
| Held out | 77% | 46% |

No list of words catches the rest, such as "If it dies it dies." So the answer after the sound has to say when the car is not safe to drive.

## The move to Claude Haiku 5.5

The model's first chunk is the largest stage, and no free change could shorten it. So on 2026-12-23 Kevin moved the calls to Claude Haiku 5.5, straight from Anthropic. With Otto's own request, sent from Kevin's laptop, its first sentence was ready about 0.15 s sooner than from Haiku 4.5 on Bedrock. It costs about an eighth as much. [Language models that might answer sooner](faster-models.md) holds the tests.

- The release of 2026-12-23, app version 0.1.215, is the first with it. The estimate was that it brings the first audio of a plain turn from 1.39 s to about 1.25 s. [The first call](#the-first-call-on-haiku-55) does not show that yet. `reply_latency.py` reads the `anthropic_call` lines of the new model as it reads `bedrock_call` lines.
- When Anthropic fails or stays silent, [the stand-in](../direct-voice.md#when-anthropic-is-away) answers that turn, up to 3 s later. `reply_latency.py` marks such a turn with `by=stand_in`.
- An answer that comes while [the quick sound](#a-sound-on-nearly-every-turn) plays waits for its end, and that happens more often when answers come sooner. It can use up part of the gain, and `behind_sound_ms` shows it.
- Anthropic sends no count of its own time, so an `anthropic_call` line says `server_ms=none`. The connection's part of these requests stays unknown.
- Haiku 5.5 on Bedrock is untimed. Kevin's account had a limit of 0 tokens a minute for it on 2026-12-21, and only an AWS support case can raise a limit of 0.

### The first call on Haiku 5.5

Kevin's first call with it came the same day, on app version 0.1.218, which also leaves out [the silence before the first word](#the-silence-before-the-first-word). It was short: two spoken turns, both plain. Haiku 5.5 gave both answers, and the stand-in none.

| | Turn 1 | Turn 2 | Haiku 4.5 that morning, median of 16 turns |
| --- | --- | --- | --- |
| `ask` | 308 ms | 297 ms | 278 ms |
| `model` | 592 ms | 798 ms | 593 ms |
| `words` | 143 ms | 120 ms | 203 ms |
| `voice` | 198 ms | 196 ms | 178 ms |
| The whole answer | 1,241 ms | 1,411 ms | 1,387 ms |
| Silence left out | 111 ms | 130 ms | none |

- **The first word came about 0.15 s sooner than that morning.** It came after 1.24 and 1.41 s, against about 1.49 s. Most of the gain is the silence that is gone.
- **Haiku 5.5 began no sooner than Haiku 4.5.** Its first words came about 0.72 and 0.90 s after the request. On Kevin's laptop they came after [a median 481 ms](faster-models.md#the-checks-before-the-switch). Two turns can be bad luck. But the phone also needed [a second trip](#requests-that-make-the-trip-once) for each request, and its trips are longer than the laptop's.

## Requests that make the trip once

Each request to the model carries the whole brief and all the tools, so it is about 40 KB. On Android, two things made it wait for a second trip to the server and back:

- **Its size.** By TCP's rules, a connection that was quiet sends about 14 KB and then waits for the other side.
- **Nagle's algorithm.** The phone holds the last small packet of a message until the other side has confirmed an earlier small one. OkHttp 4.12 never turns this off, so every socket of the Android app did it.

Since 2026-12-23 neither one holds up a request:

- Both apps send requests to Anthropic in gzip, at about 12 KB. The docs of [Claude Code](https://code.claude.com/docs/en/env-vars) say that it sends its own requests this way. The pages about the API do not mention it. If Anthropic turned such a request down, [the stand-in](../direct-voice.md#when-anthropic-is-away) would answer, and the log would hold `model_stand_in` with the status.
- Both apps ask Anthropic for the reply uncompressed, because the tests on the laptop read it that way. Nobody has measured whether that saves time.
- On Android, `NoDelaySockets` turns Nagle's algorithm off for every socket that `ottoHttpClient` opens. Those are the sockets to Anthropic, Bedrock, Cartesia, and the backend.

A free test in the cloud timed how long the first byte of the answer took over an imitated phone network. It used OkHttp, HTTP/2, encryption, and a request of Otto's size. The connection had been quiet for 3 s, and the server's own time is left out. The times are medians of 10 or 12 requests.

| Trip there and back | Upload speed | Before | Gzip only | Nagle off only | Both |
| --- | --- | --- | --- | --- | --- |
| 30 ms | 20 Mbit/s | 75 ms | 64 ms | 75 ms | 38 ms |
| 65 ms | 20 Mbit/s | 145 ms | 134 ms | 145 ms | 73 ms |
| 100 ms | 20 Mbit/s | 215 ms | 204 ms | 215 ms | 108 ms |
| 65 ms | 5 Mbit/s | 179 ms | 134 ms | 180 ms | 88 ms |
| 65 ms | 1 Mbit/s | 403 ms | 174 ms | 406 ms | 166 ms |

- **The two changes need each other.** With a good signal, neither one saves much alone, and together they save about one trip. With a weak signal, the smaller size does most of the work.
- **A request right after a dropped guess gains too.** Sent 0.18 s after one at 20 Mbit/s, it came 62 ms sooner with the 65 ms trip, and 35 ms sooner with the 100 ms trip.
- **Ink's last words should come about 0.03 s sooner on Android.** The phone sends sound on the same socket every 32 ms, so `finalize` had to wait too. In a second test, the answer to it came about 32 ms sooner with Nagle's algorithm off, for trips of 30, 65, and 100 ms. The quick sound waits for those words, so it should gain the same.
- **Nobody has timed any of this on a phone yet.** The phone's trip to Anthropic is unknown.
- **The iPhone gets only the smaller size for certain.** Its `NSURLSession` has no switch for Nagle's algorithm, and Apple's pages do not say whether it is on there.

## Look-ups before the model asks

An answer that needs a tool is the slowest kind, because the model is asked twice. Since version 0.1.116 the app looks a trouble code's playbook up by itself. On 2026-12-23 Kevin asked whether a decision model could speed up the other tools. A decision model is a small, fast model that only picks one of a few options, such as which tool to run.

Kevin's 34 calls since 2026-12-16 hold 116 spoken turns with a measured answer. In 17 of them the answer waited for a tool. Its first audio came a median 2,302 ms after the last word, against 1,411 ms for the other turns.

| Tool | Turns that waited for it | Can the app run it first? |
| --- | --- | --- |
| `code_playbook` | 7 | Yes, and it does since 0.1.116 |
| `save_car_details` | 5 | No. The model picks what to save. |
| `log_service` | 2 | No, for the same reason |
| `look_up_known_issues` | 1 | Yes |
| `repair_guide` | 1 | Yes |
| `read_freeze_frame` with `read_monitor_tests` | 1 | Yes |
| `read_drive_history` | 1 | Yes |

- **About 1 turn in 30 could gain.** From 0.1.116 on, 1 of 27 turns waited for a tool.
- **The model takes the time, not the tool.** In the last four rows the tool took 9 to 93 ms. Before it could run, the model spent 646 to 945 ms on a reply that only asked for it, and once 3.3 s. A look-up that the app runs first saves that whole reply.

| Way to decide | One decision, median | Price for 1M input tokens | Key |
| --- | --- | --- | --- |
| [Jev](https://flaviocopes.com/jev-api-key/) by TypeSafe AI | 83 to 325 ms | $0.042 | Must stay on a server |
| [OpenAI Decisions](https://systemonemodels.org/models/openai-decisions-api/) with `gpt-6-luna` | About 130 to 220 ms | $0.10 | Its docs show only a normal API key |
| Word rules on the phone | Under 1 ms | Free | None |

The times of the first two come from their makers and from other people's tests. Nobody has timed them for Otto.

- **A decision model needs a relay.** A phone must not hold such a key, and Kevin has ruled out a relay in a voice turn. An open model such as [Clef Flash](https://blog.cloudflare.com/clef-decision-models/) would need a server of Otto's own.
- **The driver's words would go to one more company.** The privacy policy and the agreement on the first call would have to name it.
- **Word rules cost no time and no money.** They miss about half of the unusual ways to ask. A miss costs the second request, as before.

So the app decides by word rules, in both apps. [The architecture](../architecture.md#look-ups-before-the-model-asks) lists the look-ups and how they run.

### How well the rules find a question

Two AI writers with no view of the rules made up 400 sentences that need one of eight look-ups, and 400 that only sound like it. They were told to vary how people talk, and to name the thing itself in only a few. A third wrote 400 ordinary turns that need no look-up. The rules were written with half of the sentences in view. For the other half, only the totals were read. There is one exception. An earlier version of the rules had 12 false alarms in that half, and those sentences were read and fixed.

| Sentences | In view | Held out |
| --- | --- | --- |
| Need a look-up, and get it | 131 of 200 | 91 of 200 |
| Only sound like it, and set one off | 0 of 200 | 1 of 200 |
| Ordinary turns that set one off | 0 of 200 | 0 of 200 |

### What the rules do on recorded calls

The rules also ran over the 124 spoken turns of Kevin's 34 calls, on his laptop. Only the counts left it. The test gave every turn a set-up car, with and without an adapter. So it shows what the words ask for, not what the app would have run in that call.

| | Count |
| --- | --- |
| Turns whose words set off a look-up | 10 |
| Of these, turns that did not ask for it | 0 |
| Of these, turns in which the model had called that tool too | 3 |
| Of these, turns that the model had answered without it | 7 |
| Turns in which the model had called one of these tools, and the words set nothing off | 4 |

An AI session read the 10 turns to judge whether the driver asked. No person has checked it.

- **The gain is real and rare.** Of the 4 turns that waited for one of these tools, the rules catch 2. The model's first reply took 646 and 774 ms there, and that wait is gone.
- **More answers rest on checked facts.** In the 7 turns that the model answered without the tool, its request would now hold the look-up.
- **The misses are vague.** Two turns asked how to do a job that only an earlier turn had named. One asked Otto to read the car, without saying what. One was half a sentence.
- The first run caught 8 turns. It missed 2 that asked for "the history", because the rules knew only "drive history" and "past drives". They know it now, so those 2 turns say nothing about new wording.

## The phone fell behind the microphone

Kevin made two more calls on the evening of 2026-12-23, still on app version 0.1.218. They hold 9 spoken turns, 8 plain ones and 1 with a look-up. Haiku 5.5 gave every answer.

By the log's count, a plain answer came a median 1,148 ms after the last word. It really came after 1,266 ms or more. The log counted only the quiet that the phone had heard, and the phone was late in hearing it. The other calls of that day were counted the same way, so their times above are too short as well.

The cause was turn-1-mini. It gave a score in every 32 ms window of quiet. Each score is one more run of the model, and at the pause it took 13 to 39 ms. In the first call one window then took 44 to 53 ms in all, so the phone fell further behind with each one. Over both calls the end of a turn came a median 153 ms late, and 423 ms late at worst. On 3 of the 9 turns the answer was ready and waited for that late end.

The fix is in both apps:

- turn-1-mini gives a score at only two moments. One is after 64 ms of quiet. The other is when Smart Turn is about to end a turn of 1.5 s of speech or more. The bars that the scores must reach are the same. In [the replay of recorded turns](#a-model-that-hears-the-turn-is-over), `finalize` then goes out after a mean 107 ms of quiet, against 104 ms with a score in every window.
- The log now counts from the real last word, and shows how far the phone was behind. `reply_latency.py` prints that as `behind`.

A free test ran the real models over 20 recorded lines of Otto's two voices. It ran on a server, and it stretched each model run to the time that a phone takes. The times are medians.

| Phone | Silero with its thread changes | One score | Smart Turn | End of the turn after the last word, before | After |
| --- | --- | --- | --- | --- | --- |
| Calm | 4 ms | 14 ms | 140 ms | 371 ms | 359 ms |
| As in the second call | 15 ms | 17 ms | 150 ms | 432 ms | 386 ms |
| As in the slowest turns of the first call | 16 ms | 31 ms | 330 ms | 994 ms | 592 ms |

- **56 of the 60 turns ended by the same rule as before.** In 2 of the other 4, Smart Turn heard a slightly different stretch of the line, and that was enough to change its verdict.
- **A busy phone now cuts in as often as a calm one.** The last 2 turns have a pause of about 0.4 s inside the line. A busy phone used to notice that pause too late to end the turn. Now it ends the turn there, as a calm phone did before.
- **Three of the 9 answers would have come sooner.** By estimate they gain 0.15 to 0.4 s, or 0.1 s on average over all 9. Of the other 6, 5 waited for the model, and one turn ran to the 1,200 ms cap on a hold. Nobody has timed the fix on a phone yet.

### The second request for the last words

A turn that ends more than 320 ms of audio after the pause's `finalize` sends a second one, and waits for its answer. All 9 turns did, for 117 to 162 ms. Over all 32 turns on app versions 0.1.212 and 0.1.218, 18 did. In 17 of those 18 the first answer was already there, and the second one never brought a new word.

It stays, because it costs the answer little and [more requests](#ask-ink-again-while-a-pause-goes-on) could harm the words. The answer waits for it only when the guess is ready first. With the fix above, that would be so on 4 of the 9 turns, for 9 to 137 ms, which is 0.035 s on average over all 9.

### From the pause to the model request

On the 9 turns, the request that was answered left a median 0.24 s after the phone had marked the pause. On a laptop, Ink's words come 0.10 to 0.16 s after `finalize`. The logs cannot say where the other 0.1 s goes, because it may be the phone's network, Ink, or the app. So each pause now logs `stt_flush sent` and `stt_flush answered`. Look there first on Kevin's next call.

## What is left, and needs a test first

The first three ideas were measured with Haiku 4.5 on Bedrock, so the numbers in them are for that model.

- **Speak a held answer before the turn ends.** On 4 of 16 plain turns, the guess had begun its answer while Otto still held the turn open. The voice could speak its first sentence into memory during that wait and play it when the final words match. By estimate, that saves about 0.2 s on the slowest turns. A guess that is dropped would then cost Cartesia credits too, so it needs Kevin's OK.
- **Drop the tone tag on plain replies.** It would save about 50 ms a turn, and less with Haiku 5.5, which writes faster. It changes the prompt, so it needs a paid run of the model gates. A shorter note of live values is not worth such a run, because it would save under 10 ms.
- **Ask Haiku twice and speak the first answer.** In the 20 recorded calls with at least 4 requests, 12% of the 162 requests took over 800 ms to the first chunk. Drawing two requests from the same call and keeping the faster one brings that to 5%. The median falls by about 30 ms, and the slowest tenth starts at 695 ms instead of 830 ms. That assumes that two requests sent together differ as much as two sent at different moments, which nobody has measured. It adds about $0.002 to each turn, which nearly doubles the model's price. With Haiku 5.5 it would add about an eighth of that. Sending the second request only after 500 to 800 ms would save nothing on the median or on the slowest tenth.
- **Run the turn detector off the main thread.** The models already run on worker threads. But the loop that starts them runs on the main thread, so a busy screen holds it up. If `behind` is often over 100 ms on Kevin's next calls, move the loop. `TurnTimer`, `RecentTurnMarks`, and `WordsSoFar` are not safe to use from two threads yet.
- **Ask Smart Turn at the early pause.** In [the replay of recorded turns](#a-model-that-hears-the-turn-is-over), it told finished turns from unfinished ones as well after 64 ms of quiet as after 192 ms. Asked there, it would end the clearest turns about 0.1 s sooner. Mostly the quick sound would gain, because the answer waits for Ink's words. Otto would also cut in a little more often.

## What was tried and dropped

- **Let a true claim go at once.** `ClaimHold` keeps a claim and all the words after it until the model's round ends, even when the claim is true. Only 4 of 216 recorded reply parts held a claim, and all 4 come from two calls on the first app version. The wait is too rare to matter.
- **Word rules for the end of turn.** Ink's partials lag the voice by 0.5 to 1 s, so the words cannot say in time that a sentence is open. See the bench in [direct voice](../direct-voice.md#time-it-before-the-first-call).
- **Cartesia's own turn detection.** It ends a turn about 0.7 to 0.8 s later than Otto does.
- **Guess on the partial at the pause.** The partial there was always stale. All 10 such guesses lost. The guess that wins is the one on Ink's answer to the flush.
- **Keep the cached prompt whole inside a call.** The first logbook entry, a switch to another car, or an adapter that connects changes the tools or the brief, so the next request finds nothing cached. That happened to 8 of 151 later requests. Each took a median 70 ms longer than the request before it, and in only 2 of the 8 was the user waiting for that answer.
- **End a held turn on a full stop.** Since PR 539, 5 of 38 turns had their answer ready 311 to 871 ms before the turn ended. Ending a hold at about 700 ms when Ink's words end in a full stop or a question mark would have saved 3 of them about 0.5 s. But Ink may put a full stop at up to half of the pauses inside a sentence, going by the sentences of [the pause test](#a-shorter-pause-before-the-flush). So the rule would make Otto cut people off.
- **Send fewer guesses, for speed.** A guess that was dropped does not slow the request after it. Over 134 requests, each dropped guess changed the next one by -4 ms, with a standard error of 8 ms.
- **More warming.** Requests already share one warm HTTP/2 connection.
- **Send most of a request before the last words.** Bedrock takes a request whose end comes late. On 2026-12-23, 16 requests that Bedrock had to refuse showed it from Kevin's laptop, and none was billed. A 26 KB request that went in one piece got its answer after 175 ms. When all but the end had gone ahead, the answer came 105 ms after the end. What it saves is the second trip, and [requests to Anthropic no longer make one](#requests-that-make-the-trip-once) on Android. The upload itself takes about 5 ms at 20 Mbit/s. It needs new request code in both apps. It would also save the price of dropped guesses, about $0.005 a call by estimate.
- **Compress the request to Bedrock.** Bedrock does not read a request body in gzip. The 16 refused requests above showed it.

### Ask Ink again while a pause goes on

Another `finalize` every 352 ms of a pause would have the last words in hand when a held turn ends. It was built, tested, and taken out on 2026-12-24.

A `finalize` inside a sentence can change the words that Ink hears. In [the paid test](#a-shorter-pause-before-the-flush) of shorter pauses, 18 to 28 more of them changed 7 of 426 words. In the replay of recorded turns, the pause's own `finalize` goes out within 64 ms of the user's next word 21 times in 100 turns, and the extra ones would add 10 more. Only another paid test can tell what that does to the words. The gain would be [0.035 s](#the-second-request-for-the-last-words) an answer.

### A shorter pause before the flush

The phone sends `finalize` at 192 ms of quiet (`EndOfTurnPolicy.QUIET_MS`), and the model request waits for the words that Ink sends back. A shorter pause would bring those words sooner, but it also flushes Ink inside more sentences. On 2026-12-21 an earlier version of `tools/bench/pause_flush/run.py` compared three pauses on 20 recorded sentences of people talking freely, 426 words in all. The phone's own voice detector marked their pauses. The run cost about $0.09 of Cartesia credits.

| Pause | Last word to Ink's words, median | Flushes while the speaker was still talking | Wrong words | Words that differ from the first run |
| --- | --- | --- | --- | --- |
| 192 ms | 341 ms | 24 | 25 | |
| 192 ms again | 344 ms | 24 | 25 | 0 |
| 128 ms | 278 ms | 42 | 27 | 7 |
| 96 ms | 252 ms | 52 | 26 | 7 |

The count of wrong words hardly moves, and 426 words are too few to read more into it. The words that differ are the problem. At 96 ms, "no" came back as "now" and "yeah" as "you know", both at the start of a sentence and just before a short pause. Otto asks many yes or no questions, and one misheard answer costs the user a whole turn, while the shorter pause saves 0.09 s.

The rule was set before the run: take a shorter pause only if its words match the first run as well as the second run at 192 ms does. Neither pause met it, so `QUIET_MS` stays at 192 ms. The run had no car noise and no answers of a single word. A flush that comes early only after a longer stretch of speech might keep a lone "no" whole, but that needs another paid run on other sentences.

### A model that hears the turn is over

Since 2026-12-23 turn-1-mini, a model of 7 MB on the phone, listens during each turn. It does two things. At first it gave a score in every window of quiet, and now it gives one or two in each pause. See [why](#the-phone-fell-behind-the-microphone).

- **It asks for the last words sooner.** The phone sends `finalize` after 64 ms of quiet (`EndOfTurnPolicy.EARLY_QUIET_MS`) when the score is 0.1 or more. Even a perfect detector saves at most 0.19 s, because the model request waits for Ink's last words.
- **It keeps Otto from cutting in.** Smart Turn ends a turn of 1.5 s of speech or more only when the score is at least 0.08.

A free replay of 1,198 recorded turns from callers to phone agents (`livekit/eot-bench-data`) gave these numbers. The thresholds were picked on one half of the turns, and the table shows the other half. These callers pause a lot, so Kevin's calls should have fewer cut-offs.

| | Silero and Smart Turn | With turn-1-mini |
| --- | --- | --- |
| Quiet before `finalize`, mean | 192 ms | 103 ms |
| Turns ended while the caller still had more to say, per 100 turns | 47 | 36 |
| Finished turns held for 700 ms or more | 26% | 31% |

turn-1-mini scores many lone answers, such as "no" or "yes", as unfinished. When its score counted on every turn, 15 of 31 such answers that Smart Turn called finished would have waited up to 1.2 s. So turns under 1.5 s of speech end on Smart Turn alone.

On 2026-12-23 `tools/bench/pause_flush/run.py` compared the early `finalize` with the 192 ms rule on the same 20 sentences and on 53 short answers. The run cost about $0.10.

| Clips | Rule | Last word to Ink's words, median | Wrong words | Words that differ from the first run |
| --- | --- | --- | --- | --- |
| 20 sentences, 426 words | 192 ms | 323 ms | 25 | |
| | 192 ms again | 325 ms | 25 | 0 |
| | turn-1-mini | 206 ms | 23 | 3 |
| 53 short answers, 82 words | 192 ms | 315 ms | 24 | |
| | 192 ms again | 318 ms | 24 | 0 |
| | turn-1-mini | 294 ms | 20 | 5 |

The rule was set before the run: the early `finalize` stays only if its words match the first run as well as the second run at 192 ms does. It did not meet the rule. Three words changed in two sentences. "You know" became "yeah", which is what the speaker said, and "and yeah" became "um, yeah" where the speaker said "then yeah". No "no" became "now". Kevin saw these numbers and ruled on 2026-12-23 to keep the early `finalize`.

The five words in the short answers are a fault of the test. In both clips, Otto's turn had ended before a later sound, so the turn-1-mini run sent no `finalize` for that sound. Its last `finalize` came in the same window as one of today's.

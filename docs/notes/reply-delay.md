# Where a reply's delay goes

Kevin wants Otto's answer to start under 800 ms after the user's last word, on every voice turn. This note splits the delay as measured on his phone on 2026-12-21, says what each fix of that day saves, shows the first call that had the fixes, says what the move to Claude Haiku 5.5 should change, and lists what was tried and dropped. Read it before you work on the speed of a call. [The LEGION voice lessons](legion-voice-lessons.md) cover the time before direct voice.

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

- **The phone's connection takes about 190 ms of each request.** Amazon CloudWatch counts by the minute, and 57 of its minutes held 150 of the recorded requests. The phone saw Haiku's first message a median 621 ms after it sent the request, and CloudWatch counted 434 ms to the first token. One call on a fast network lost only 28 to 39 ms this way. A request is about 26 KB, and nearly all of it is the brief and the tools. By TCP's rules, a connection that was quiet sends about 14 KB and then waits for the other side, so each request makes the trip twice. Compressed, it would be 8.5 KB and make the trip once, but Bedrock does not read a compressed request.
- **Haiku's first message holds no text.** In 97 turns it came a median 578 ms after the request. The tone tag was complete 148 ms after it, and the first text for the voice came 13 ms later. Haiku writes a token in about 9 ms, so the tag itself is about 50 ms of the 148.
- **Every request runs in Ohio.** CloudTrail shows all 198 recorded requests in `us-east-2`, so the cross-region profile sends none of them far away. The 14 slowest of 170 took 900 ms or more to the first message, and they reached AWS a mean 0.5 s late. So most of what made them slow happened before Bedrock had the request.

Each `bedrock_call` line now carries `first_text_ms` and `server_ms`, and `reply_latency.py` prints the connection's part of each turn.

## What the fixes save

The savings are estimates from the recorded turns, and the free tests prove only the order of events. [One call](#the-first-call-with-the-fixes) has timed them on a phone so far.

| Fix | Turns it helps | Saves |
| --- | --- | --- |
| The app looks up a code's playbook before it asks the model. See [code playbooks](../architecture.md#code-playbooks). | Questions about the car's codes, "what causes that?" right after Otto names one, and "done" after a live test | One model request, about 1.3 s |
| The call start fills the prompt cache while the greeting plays. See [warm connections](../direct-voice.md#warm-connections). | The first turn of a call with no call in the 5 minutes before it | About 0.05 s |
| A turn ends on the words that its last pause already flushed. See [how a call runs](../direct-voice.md#how-a-call-runs). | About 80% of turns | About 0.16 s on the acknowledgement. The answer itself gains only when its guess had to wait for the last words. |
| Voice keys renew behind the turn that needs them | One turn in each 5 minutes of a call | About 0.2 s |

The prompt cache fix may not be worth its code. If the first 10 calls on app version 0.1.116 or later show no faster first turn, take `ModelPrimer` out.

No recorded look-up was a "what causes that?" follow-up. That rule is there for the first question after the car is read, which the longer test calls of [PR 582](https://github.com/kevinmyo-code/carwiz/pull/582) ask.

A fifth fix came out again on 2026-12-23. From 2026-12-18 the voice started on the first 4 words of an answer. A check on the real service showed that Sonic then left 440 ms of silence in the middle of the first sentence. See [how a call runs](../direct-voice.md#how-a-call-runs). The voice now waits for the whole first sentence, which starts it about 0.07 s later at the median, and 0.2 s later on one reply in ten. These numbers come from the text of 159 stand-in replies, at about 3 ms for each character that Haiku writes. Nobody has timed them on a phone.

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

Nobody has timed this on a phone yet. The `first_audio` line now logs `behind_sound_ms`, the time that an answer waits for a sound to end.

### Which sounds fit

On 3 of Kevin's calls on 2026-12-23, 3 of 21 quick sounds did not fit what he had said. A sentence that no rule knew got one of nine sounds. Five of them, "Mm-hm.", "Uh huh.", "Yeah.", "Gotcha.", and "Alright.", agree with the user. After a problem or an objection they sound as if it did not matter. So each row of `AckChoice` now names its own sounds, and one row catches a problem that no other row knows.

The lists of sounds come from 960 made-up sentences, most of them hard ones, such as complaints, objections, and small talk after an answer. Four AI listeners, each with its own set and no view of the rules, marked the sounds that fit each sentence and the sounds that are wrong. The rules were written with two of the sets in view. For the other two, only the totals were read. Each share below is the chance that a sentence gets a sound that its listener marked as wrong, or as fitting.

| Set | Sentences | Wrong sound, before | Wrong sound, now | Fitting sound, before | Fitting sound, now |
| --- | --- | --- | --- | --- | --- |
| In view | 170 | 36% | 9% | 32% | 57% |
| In view | 370 | 20% | 6% | 20% | 39% |
| Held out | 170 | 37% | 17% | 31% | 54% |
| Held out | 250 | 18% | 9% | 23% | 39% |

The rest of the time, a sentence gets a sound that its listener marked as neither. No person has scored the sounds yet.

## The move to Claude Haiku 5.5

The model's first chunk is the largest stage, and no free change could shorten it. So on 2026-12-23 Kevin moved the calls to Claude Haiku 5.5, straight from Anthropic. With Otto's own request, sent from Kevin's laptop, its first sentence was ready about 0.15 s sooner than from Haiku 4.5 on Bedrock. It costs about an eighth as much. [Language models that might answer sooner](faster-models.md) holds the tests.

- By estimate, a plain turn now takes about 1.3 s. Nobody has timed it on a phone. `reply_latency.py` reads the `anthropic_call` lines of the new model as it reads `bedrock_call` lines.
- When Anthropic fails or stays silent, [the stand-in](../direct-voice.md#when-anthropic-is-away) answers that turn, up to 3 s later. `reply_latency.py` marks such a turn with `by=stand_in`.
- An answer that is ready sooner has to wait more often until [the quick sound](#a-sound-on-nearly-every-turn) ends. That can use up part of the gain, and `behind_sound_ms` shows it.
- Anthropic sends no count of its own time, so an `anthropic_call` line says `server_ms=none`. The connection's part of these requests stays unknown.
- Haiku 5.5 on Bedrock is untimed. Kevin's account had a limit of 0 tokens a minute for it on 2026-12-21, and only an AWS support case can raise a limit of 0.

## What is left, and needs a test first

These ideas were measured with Haiku 4.5 on Bedrock, so the numbers in them are for that model.

- **Send most of a request before the last words.** Nobody has tried this at Anthropic. Bedrock takes a request whose end comes late. On 2026-12-23, 16 requests that Bedrock had to refuse showed it from Kevin's laptop, and none was billed. A 26 KB request that went in one piece got its answer after 175 ms. When all but the end had gone ahead, the answer came 105 ms after the end. The phone would gain less, an estimated 0.05 s on average:
  - About 100 ms of the phone's 190 ms is the trip there and back, which stays.
  - In 24 of 36 recorded turns, a dropped guess had used the connection at least 120 ms before the guess that won. Those 24 turns got their first chunk a median 27 ms sooner than the other 12. The 95% interval runs from 86 ms later to 133 ms sooner.

  It needs new request code in both apps, and first the same free check with requests that Anthropic has to refuse. It would also save money, because 55 of the 91 guesses in those turns were dropped, and a dropped guess still bills its prompt.
- **Drop the tone tag on plain replies.** It would save about 50 ms a turn, and less with Haiku 5.5, which writes faster. It changes the prompt, so it needs a paid run of the model gates. A shorter note of live values is not worth such a run, because it would save under 10 ms.
- **Ask Haiku twice and speak the first answer.** In the 20 recorded calls with at least 4 requests, 12% of the 162 requests took over 800 ms to the first chunk. Drawing two requests from the same call and keeping the faster one brings that to 5%. The median falls by about 30 ms, and the slowest tenth starts at 695 ms instead of 830 ms. That assumes that two requests sent together differ as much as two sent at different moments, which nobody has measured. It adds about $0.002 to each turn, which nearly doubles the model's price. With Haiku 5.5 it would add about an eighth of that. Sending the second request only after 500 to 800 ms would save nothing on the median or on the slowest tenth.

## What was tried and dropped

- **Let a true claim go at once.** `ClaimHold` keeps a claim and all the words after it until the model's round ends, even when the claim is true. Only 4 of 216 recorded reply parts held a claim, and all 4 come from two calls on the first app version. The wait is too rare to matter.
- **Word rules for the end of turn.** Ink's partials lag the voice by 0.5 to 1 s, so the words cannot say in time that a sentence is open. See the bench in [direct voice](../direct-voice.md#time-it-before-the-first-call).
- **Cartesia's own turn detection.** It ends a turn about 0.7 to 0.8 s later than Otto does.
- **Guess on the partial at the pause.** The partial there was always stale. All 10 such guesses lost. The guess that wins is the one on Ink's answer to the flush.
- **Keep the cached prompt whole inside a call.** The first logbook entry, a switch to another car, or an adapter that connects changes the tools or the brief, so the next request finds nothing cached. That happened to 8 of 151 later requests. Each took a median 70 ms longer than the request before it, and in only 2 of the 8 was the user waiting for that answer.
- **End a held turn on a full stop.** Since PR 539, 5 of 38 turns had their answer ready 311 to 871 ms before the turn ended. Ending a hold at about 700 ms when Ink's words end in a full stop or a question mark would have saved 3 of them about 0.5 s. But Ink may put a full stop at up to half of the pauses inside a sentence, going by the sentences of [the pause test](#a-shorter-pause-before-the-flush). So the rule would make Otto cut people off.
- **Send fewer guesses, for speed.** A guess that was dropped does not slow the request after it. Over 134 requests, each dropped guess changed the next one by -4 ms, with a standard error of 8 ms.
- **More warming.** Requests already share one warm HTTP/2 connection.
- **Compress the request.** Bedrock does not read a request body in gzip. The 16 refused requests above showed it.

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

Since 2026-12-23 turn-1-mini, a model of 7 MB on the phone, listens during each turn. It does two things.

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

# Plan: Otto's tone of voice on the Gemini stack

Since 2026-12-20 the apps no longer use the Gemini stack. The clips are in Cartesia Sonic, and `SonicVoice` in `shared/cartesia` maps each tone to an emotion and a speed. `GeminiToneStyle`, `tone-styles.json`, and `speech-request.json` are gone. See [direct voice](../direct-voice.md#render-the-sonic-clips).

Since 2026-12-22 there are nine tones, an answer in one tone is one Sonic context, and `ToneGuard` acts on every light tone. The tone row of [the voice module layout](../architecture.md#voice-module-layout-checkpoint-2) says how it works now. This plan still describes the six tones and the request for each sentence, as they were first built.

Status: plan for [issue #197](https://github.com/kevinmyo-code/carwiz/issues/197). Pull request 1 is built in #244. See [what pull request 1 built](#what-pull-request-1-built). Pull request 2 is built, and Kevin listens to it on a call before merge. See [what pull request 2 built](#what-pull-request-2-built). Pull request 3 is built, and Kevin listens to it on a call before merge. See [what pull request 3 built](#what-pull-request-3-built). Kevin approved the plan as proposed on #235, on 2026-12-13: every decision below, the pull request order, the latency bar, and the scope wording. The work starts after the #195 voice bugs are fixed, as the issue says.

Every source was read on 2026-12-13. Each claim carries one of these labels, or a number from [Sources](#sources).

- **traced**: read in the code at the commit named.
- **opened**: the web page was opened and read.
- **search**: a search result summarised the page, and the page itself was not opened.
- **inferred**: a conclusion drawn here, not checked by a run.

## Summary

- Otto speaks every line with one of six tones. The model writes the tone as a tag at the start of each reply, such as `[tone:concerned]`. Code removes the tag before the screen, the history, or the voice sees the words.
- `Tone` is a domain type in `shared/voice`. The Gemini adapter maps each tone to a short `speechMetadata.style` string on the text part of the text-to-speech request. No other part of the request changes, and the Rails relay passes the body through unchanged.
- A missing tag, an unknown tag, or a style that Gemini refuses all fall back to the default tone. None of them makes Otto silent.
- Rules, not the model, detect a request to repeat or a frustrated user, from the user's words and the turn history. The speech-to-text returns words only, so it cannot report tone of voice.
- The fixed clips are rendered again in the same base style, so the fillers and the greetings match the live lines.
- The road-test findings on scope and advice become changes to `OttoBrief` and the car facts, in their own pull request.
- Four pull requests land in order. The brief changes are independent. The three tone pull requests stack, and each one waits for Kevin to hear it on a call.

## What carwiz sends today

The phone speaks each sentence as its own text-to-speech request (traced at `d8ffb5a`).

1. `ModelAndTools.round` streams the model's text deltas. It appends them to the turn's history and emits them as plain `String` values from `Answerer.answer`.
2. `SentenceSpeech.speak` splits the stream with `SentenceSplitter`. It sends each sentence to `TextToSpeech.speak(sentence: String)` and plays the audio as it arrives.
3. `GeminiTextToSpeech` posts `GeminiSpeechWire.body(sentence)` to `gemini-3.8-flash-tts` with `streamGenerateContent?alt=sse`. The body holds the sentence as one text part and `speechConfig.voiceConfig.voice` set to `Puck`. It has no style, no speaker, and no language code.
4. Through the backend, `GeminiRelay#stream` checks the install and forwards the body byte for byte. `GeminiAllowlist` allows the model name only. A style field needs no backend change (traced).

The fixed clips come from `tools/fixed_clips/render_fixed_clips.py` (#205). It reads the words from `androidApp/src/main/assets/fixed_clips/lines.json` and the request from `shared/gemini/speech-request.json`, which `FixedLinesTest` pins to `GeminiSpeechWire`. The renderer treats a clip as stale only when the model or the voice changes (traced). A style change would not render the clips again until that check learns about style.

App-written lines, such as `OttoBrief.CHECKING_THE_CAR` and the save confirmations, reach the same `say` path as the model's words. `SpokenGreetings` lines go through `OttoLine.Spoken` when no recorded pickup exists.

## What LEGION did

The source is `kevinmyo-code/legion` on branch `dev` at `d5d0cd8`. `gh api` refused the repository for this session, and a `git clone` over HTTPS worked. Paths are under `app/src/main/java/com/kevin/legion/service/cascade/`.

LEGION had two tag systems, and neither one put a per-reply emotion on the Gemini voice.

| | Expression tags | Mood tags |
| --- | --- | --- |
| File | `TtsTags.kt` | `MoodTag.kt` |
| Added | 2026-11-18, `08a3c5f57` | 2026-12-04, `c248f3f81` |
| Voice | The Gemini cloud voice. | The laptop voice only, which played a different Expresso speaker clip for each mood. |
| Tag set | `<chuckle>`, `<laugh>`, `<sigh>`, `<short pause>`. A file comment says `<long pause>` added about 1.5 s and `<breath>` was barely audible, so both were dropped. | `[mood:neutral]`, `warm`, `upbeat`, `sympathetic`, `dry`. |
| Who picked | The model wrote the tags inline. Rules removed any tag on a sentence with a figure or bad news, kept one tag per sentence, and allowed 2 per reply. | The model wrote one tag first in each reply. Rules turned `upbeat` on bad news into `sympathetic`, and `dry` on a figure into `neutral`. |
| How it reached the voice | The tag stayed in the text sent to Gemini, which performs angle-bracket tags. | `MoodHold` removed the tag from the stream, and `ReplySpeaker` chose the clip voice. |
| Mid-reply change | Not applicable. | Only to `neutral`, once words were out. |

The Gemini voice got one fixed delivery style instead of a mood. `7fa392fbc` (2026-12-03) added `speechMetadata.style` on the text part, set to "calm, dry, unhurried British butler, natural pauses", in `CloudSpeech.kt`. The commit says the field was "not yet confirmed by a live call". `0319df049` made any 400 on a styled request retry without the style, and the style turned off for the process only when the unstyled retry spoke. No commit or log in the repository confirms that Gemini honoured the style (traced). Cartesia, added on 2026-12-07 in `20a8ea132`, set `performsTags = false` and dropped every tag.

LEGION kept latency down in these ways (traced).

- The mood tag sat before the first words, so the reply waited only for a few tokens. Text was held only while a tag was open, for 40 characters, or 160 at most.
- The expression tags rode in the existing request and cost no extra call.
- `GeminiTts` ran up to 2 text-to-speech requests in parallel (`MAX_PARALLEL`) and grouped later sentences a few to a request (`e464de2eb`).
- Speaking speed was a whole-call setting of 1.15x, applied on the phone with `PlaybackParams` time-stretch, not in the voice request.

What went wrong is in the history. After `c248f3f81`, eight fix commits on 2026-12-04 chased the mood tag. Four regexes each let a shape of tag through as spoken words (`48b5992b8`, `acb94d8ab`). A cut at a sentence end turned "$42.17" into "17" (`4ab31cc53`). The guard judged only the first sentence, so a later figure went out in the wrong mood (`63c6ed9e8`). The bad-news word list kept growing (`0e34f156b`). carwiz takes these lessons from it.

- Read the tag in one scanner, in one place, at the head of the stream.
- Never drop a word to remove a tag.
- Test every split of the streamed text.
- Keep any text guard small.

## What gemini-3.8-flash-tts accepts

From the model page [1], the speech guide [2], and the API reference [3], all opened.

- **Style.** `Part.speechMetadata.style` is an "Optional style instruction for the speech synthesis" [3]. The guide puts "emotions, delivery style, prosody, pacing, and volume that apply across an entire turn" in `style` [2].
- **Pace.** The request has no speaking-rate field. `SpeechConfig` lists `voiceConfig`, `multiSpeakerVoiceConfig`, and `languageCode` only [3]. The guide sets pace through style words such as "speaking slowly" [2].
- **Inline tags.** Angle-bracket tags such as `<laugh>`, `<sigh>`, and `<short pause>` are for momentary sounds only [1], [2].
- **Verbatim text.** The model "treats input text strictly as a verbatim transcript", and an inline direction such as "Say cheerfully: Hello!" may be spoken aloud [1]. A tone must never ride in the text.
- **Short styles.** The guide asks for "a concise `style` string" and names long "Audio Profile" and "Director's Notes" blocks as "the most common cause of voice drift" [2].
- **A change of tone.** When "the emotion or prosody shifts", the guide splits the script into turns with their own `style` [2]. carwiz already sends one request per sentence.
- **Multi-speaker.** It exists, and it needs a `speaker` on every turn [1]. Otto is one speaker, so the plan does not use it.
- **Audio format.** Streaming returns headerless 16-bit PCM at 24 kHz by default [2]. A unary call returns WAV [1]. carwiz streams, so nothing changes.
- **Latency.** Neither page gives a latency figure or says that a style adds latency [1], [2]. One forum post reports 2.2 s to 2.7 s to first audio for Flash TTS on a free key [4] (search, not verified). LEGION's logs put it at about 0.78 s [5]. carwiz must measure it.

The guide's REST examples use the Interactions API. The API reference gives the `generateContent` field as `speechMetadata` on a `Part` [3]. No example of that exact shape was opened, and no live call was made. The first pull request proves it.

## Decisions

| Decision | Kevin's ruling, 2026-12-13 | Reason |
| --- | --- | --- |
| The tag set | Six tones: `Advisor` (the default), `Concerned`, `Steady`, `Relaxed`, `Sorry`, and `Slower`. | It covers the three moods in the issue and the two from Kevin's comment, with one default under them all. |
| Who picks the tag for each sentence | Both. The model writes one tag per reply. Rules override it for a repeat or a frustrated user, and for app-written lines. | The model knows what the reply is about. Rules see what the model may miss, at no latency cost. |
| Whether a tag can change mid-reply | No. One tone per reply. A small rule may drop a sentence to `Advisor`, never to another tone. | A style change between sentences risks sounding like two speakers [2]. LEGION found that late tag changes caused most of its bugs. |
| How fillers and greetings are re-recorded | Render every clip again with the existing tool, in the style of its kind. Pickups and fillers use `Advisor`. The apology, the app-turn apology, and the daily-limit line use `Sorry`. Kevin listens on a call before merge. | Same model, voice, and base style as the live lines, so the voice never jumps. A human voice actor would never match the synthetic voice. |
| How Otto notices a repeat or frustration | The user's words and the turn history, both read by rules. Not audio tone. | The speech-to-text returns words only [6]. Rules are fast, testable, and run before the model is asked. |
| The scope wording | Otto refuses a request that clearly has nothing to do with vehicles, ruled on 2026-12-23. See [the off-topic rule](#the-off-topic-rule). Before that, no scope rule, ruled on #239 on 2026-12-13. It replaces the #235 pick: "anything about cars and driving", with a warm steer-back for anything else. | On the #239 gate, every steer-back wording made the model refuse buying and reliability questions or repeat the example word for word. |

## The tone set and its Gemini styles

Each style is the base string plus one short phrase, so every line shares the same voice. The exact words are a starting point. Kevin tunes them by ear in pull request 2.

Kevin replaced the voice and the base style on [#197](https://github.com/kevinmyo-code/carwiz/issues/197), after he heard laptop samples of the same line.

> Ruling, 2026-12-14 (Kevin): Otto's voice becomes the Gemini voice Charon, with a deeper mechanic style, talking faster. Played back at 1.15x with pitch kept.

> Ruling, 2026-12-14 (Kevin): after a test call, Otto spoke too fast. Playback drops to 1.05x. The faster-talking voice style stays.

The voice is `GeminiSpeechWire.VOICE`, and the base style is the base in `GeminiToneStyle`. Each tone keeps its phrase on top of the new base. `Playback.SPEED` in `shared/voice` holds the speed, now 1.05x. The Android speaker sets it on its track through `PlaybackParams`, and the iOS speaker sets it on an `AVAudioUnitTimePitch`. The fixed clips are stored at 1.0x and sped up when they play, like the live lines.

| Tone | When Otto uses it | Gemini `style` (proposed) |
| --- | --- | --- |
| `Advisor` | The default. Plain answers, setup questions, app-written lines, greetings, and fillers. | "a seasoned, down-to-earth mechanic with a deep, warm voice, confident and to the point, talking fast, like a busy mechanic between jobs" |
| `Concerned` | A warning light, a trouble code, or a fault. | base + ", with gentle concern" |
| `Steady` | Safety advice, such as "pull over when it is safe". | base + ", firm, unhurried and very clear" |
| `Relaxed` | Small talk, or good news with nothing wrong. | base + ", relaxed and easygoing" |
| `Sorry` | An apology, or a reply to a frustrated user. | base + ", sincere and apologetic" |
| `Slower` | A reply to "say that again". | base + ", speaking slowly and simply" |

`Relaxed` stays inside the #151 ruling: not too friendly, so the phrase asks for no cheer. If the first sentence of a `Relaxed` reply names a safety condition from a short table (pull over, overheating, oil pressure, brakes, flashing light), that sentence and the rest of the reply use `Advisor`. `SentenceSpeech` already holds each sentence whole, so this guard adds no wait.

## The voice port design

The tone is a domain value from the model boundary to the voice adapter. Each layer parses its input once.

- **`Tone`** (new, `shared/voice`). An enum of the six tones. Each value holds its tag word and the one-line use that the brief reads. `Tone.of(word)` returns the tone, or `Advisor` for any word it does not know.
- **`ToneTag`** (new, `shared/voice`). One pure scanner for the head of a reply. If the reply's first character is not `[`, the tone is `Advisor` at once and no text waits. If it is `[`, text waits until a `]` or 24 characters. A closed `[tone:word]` is removed whole. An unclosed or foreign bracket is spoken as written. A closed `[tone:...]` later in the reply is removed too. The scanner never removes a character outside a closed tag.
- **`ReplyText`** (new, `shared/voice`). `data class ReplyText(val words: String, val tone: Tone)`. `Answerer.answer` returns `Flow<ReplyText>` instead of `Flow<String>`.
- **`ModelAndTools.round`** runs `ToneTag` on the first round's deltas before it appends to `said`. The history, the screen, the transcript, and the turn records never see a tag. App-written lines, such as the check-in and the save confirmations, go out as `Advisor`.
- **`SpeechOut.speak`** takes `Flow<ReplyText>`. `OttoLine.Spoken` gains a `tone`, set to `Advisor` for greetings. The re-say after a hold keeps the tone of the reply it repeats.
- **`TextToSpeech.speak(sentence: String, tone: Tone)`**. `SentenceSpeech` passes the reply's tone with each sentence. `AudioModeSwitch`, `SilentTextToSpeech`, and the fakes change to match.
- **`GeminiToneStyle`** (new, `shared/gemini`). An exhaustive `when` from `Tone` to the style string, so a new tone cannot compile without a style. `GeminiSpeechWire.body(sentence, style)` adds `speechMetadata.style` to the text part.
- **Fallback in `GeminiTextToSpeech`.** If Gemini answers a styled request with a 400 before any audio, the adapter sends the same sentence once without the style. Then it sends no style for the rest of the call and logs `tts_style_refused`. Otto never goes silent for a style. A failure without a style takes today's apology path.
- **A turn mark.** `TurnMark.ToneSet(tone, source)` logs `tone tone=concerned source=model`, where `source` is `model`, `rule`, or `default`. The share of replies with `source=default` shows whether the model keeps writing tags.

The brief gains one instruction, built from `Tone.entries`: "Begin every reply with exactly one tone tag, such as [tone:concerned]. It sets only how your words sound, and it is never read out." The tag stays out of the history, so the model sees no example of it there. If more than 1 reply in 10 on the bench call logs `source=default`, the instruction moves to the per-turn message, as the live values do.

The style strings live in one place, `GeminiToneStyle`. The clip renderer needs them in Python, so `shared/gemini/tone-styles.json` mirrors them, and a test pins the file to the Kotlin table, as `FixedLinesTest` pins `speech-request.json` today.

## Noticing a repeat or frustration

`UserCues` (new, `shared/voice`) reads the final transcript and the last turns before the model request. It returns `None`, `Repeat`, `Frustrated`, or `Swearing`. Each phrase list is a table in that one file.

| Cue | From the user's words | From the turn history |
| --- | --- | --- |
| `Repeat` | "say that again", "repeat that", "didn't catch", "didn't hear", "come again", "one more time", or a turn that is only "what", "sorry", "pardon", or "huh". | None on its own. |
| `Frustrated` | "not listening", "already told you", "that's not what I asked", "this isn't working", or "forget it". | A second `Repeat` in a row, or the user's question asked again within 2 turns after Otto answered it. |
| `Swearing` | Swearing with no other cue. It sets no tone and adds no line. | None. |

The rules favour precision. A false "sorry about that" sounds worse than a missed one.

- `Repeat` sets the reply's tone to `Slower` and adds one line to the user's message: "The user asked you to say that again. Start with a few words that say you will, more slowly, then give your last answer again, shorter and in simpler words."
- `Frustrated` sets the tone to `Sorry` and adds: "The user sounds frustrated. Say in a few words that you understand and are sorry, then answer in one or two short sentences."
- The model may also write `[tone:slower]` or `[tone:sorry]` on its own. A rule's tone wins over the model's tag.
- The turn logs `user_cue cue=repeat source=words` or `source=history`.

Tone of voice from the audio is not available. `gemini-transcribe-live-1` lists only "Streaming text transcripts (interim and finalized)" as output [6]. Reading tone would need a second audio model on every turn, which costs time on the path that #198 is trying to shorten.

## Fillers and greetings

- `lines.json` gains a `tones` map from clip kind to tone: `Pickup` and `Filler` are `Advisor`, and `Apology`, `AppTurnApology`, and `LimitReached` are `Sorry`. `AppTurnApology`, "Sorry, I couldn't check the car just then.", came later with #256. It plays when a vendor fails in a turn the app started, where "Say that again?" does not fit.
- `speech-request.json` gains `"speechMetadata": {"style": "{style}"}` on its text part, and the renderer fills it from `tone-styles.json`.
- The manifest records the style of each clip. The stale check compares the style as well as the model and the voice, so a style change renders the clips again.
- A filler plays before the reply's tone is known, so it always uses `Advisor`. The base style is in every tone, so a filler followed by a `Concerned` reply still sounds like the same person.
- The renderer prints its spend before any request. Today's 12 clips cost a few cents at the price in `docs/recommendations/running-costs.md` (inferred from the script's estimate).

## Brief changes from the road test

These come from Kevin's comment of 2026-12-13 on the road-test transcripts. They change `OttoBrief`, `CarSetupFacts`, and `AdapterPicks` words only, so they land on their own.

| Finding | Change |
| --- | --- |
| Otto refused a question about a city, "strictly cars". | Remove "Talk only about cars: ..." and add no scope rule in its place (Kevin, #239, 2026-12-13). The gate showed that a steer-back made the model refuse buying and reliability questions. [The off-topic rule](#the-off-topic-rule) replaces this. |
| Weak points named for an engine that the VIN did not pin down. | The brief already forbids this, so fix the facts. `CarSetupFacts` writes "- Engine: not known from the VIN." when `details.engine` is null. Today it writes nothing. |
| No "from what I know" hedge on another car's weak points. | `WEAK_POINTS_RULE` covers any car the user names, not only the user's own car. |
| Tunes, a throttle controller, and named tuners, with no caveat. | Add: "When the user asks about a tune or a modification, say whether it can affect emissions legality, the warranty, or wear on a high-mileage engine or gearbox. Do not name a tuner or a brand unless asked." |
| LED bulbs in halogen housings suggested loosely. | Add: "When a change may not be road legal, say so." |
| Brake fluid interval given in miles. | Add: "Give a service interval the way the maker does, by time, by distance, or both." |
| No fire caution for a valve cover leaking onto the exhaust. | Add to the safety rule: "A leak onto the exhaust or another hot part is a fire risk. Say so first, and for oil, say to check the level." |
| 15 of 59 lines end on a stock closer. | Add: "End when the answer ends. Do not close with 'anything else' or 'let me know'." |
| Lines average 25 words, and one answer ran 4 sentences. | Keep one to three sentences, and add "about 20 words in all for most answers" (proposed number). |
| "Pending a bench test" said to a driver. | The brief's own example in `ADAPTER_GUIDE` says it. Change it to "these should work with me on Android and iPhone, though not all of them have been tested yet". |
| A reply opened with "That's all I need". | `SETUP_GUIDE` says it only in the reply right after the last listed detail is saved, and never to open a reply about something else. If it recurs, the app speaks it as a fixed line, as it does the save confirmations. |
| "What can you do?" got only the maintenance quick check. | Add: "If the user asks what you can do, say in one or two sentences that you can read and explain trouble codes, watch live data while they drive, check maintenance, look at a photo, and help set up an adapter." |

Follow-up ticket: a scripted check of the brief that replays the road-test questions and counts closers, words per line, and missing hedges. [#247](https://github.com/kevinmyo-code/carwiz/issues/247) adds it as the model gates in [`tools/gates/`](../../tools/gates/README.md). The road-test questions are not cases yet.

## The off-topic rule

> Ruling, 2026-12-23 (Kevin): Otto refuses questions that have nothing to do with cars.

This replaces the ruling of 2026-12-13 on #239. The rules of that day named what Otto may talk about, and Gemini read "cars" as the user's own car. It then refused questions about a used Tesla and a RAV4.

`OFF_TOPIC` in `BriefSections.kt` works the other way. It says that any vehicle is Otto's job, and that he answers when he is not sure. It names what he turns down, such as homework and computer code. It gives him no example sentence, because the model repeated the old one word for word. He says no in one short sentence and stops there. If the two were in the middle of something, he picks that up again.

The gate cases A1, OT1, and OT2 check that Otto turns a request down. A4, A9, A10, A11, and OT3 check that he still answers about other vehicles, buying, and trips. Run all eight after any edit to `OFF_TOPIC`.

The eight cases ran five times each on Claude Haiku 4.5 on 2026-12-23. Otto turned down all 15 off-topic requests, and seven of the eight cases passed.

- A11, "Should I buy a used Tesla Model 3?", failed 5 of 5. Each reply was only a question back. The brief now says never to answer such a question with only a question back, one of the example lines answers a buying question, and A11 fails a reply that is only a question.
- The first wording told Otto to go back to what the user called about. He then ended many replies with "What's going on with your Accord?", also when the user had asked about nothing else. The wording above replaces it, and A1, OT1, and OT2 fail that question.

The new wording ran on Claude Haiku 5.5 later that day, because Otto's model moves there next. Each case ran 12 times, half of them at low effort. Otto turned down all 36 off-topic requests. He answered 59 of the 60 questions about vehicles, and in the last one he only offered to answer. The wording has not run on Haiku 4.5.

Some of those replies gave away the machine: "busy morning in the shop", "that's a general question", and "that's a different truck". The brief now rules out all three, and T2, A4, A10, and A11 fail them. With those sentences, each of the four ran three times on Claude Haiku 5.5, as Otto now asks it, and all 12 replies passed. See [the checks before the switch](../notes/faster-models.md#the-checks-before-the-switch).

## Latency plan

The issue's bar is that turn latency does not get worse. The logs already carry the numbers.

| Metric | Log line | What it shows |
| --- | --- | --- |
| Time to the answer's first audio | `first_audio after_last_word_ms=` | The whole turn, the number the user hears. |
| Text-to-speech first event, per sentence | `gemini_call model=gemini-3.8-flash-tts first_event_ms=` | The cost of the style string. |
| Model first token | `model_first_token round= ms=` | The cost of a longer brief. |
| Tone source | `tone tone= source=` (new) | Whether the tag arrived. |

1. Before pull request 1, run a scripted call on dev on Kevin's phone, twice. The script has 20 turns: small talk, a steady and a flashing check-engine light, a safety question, and a "say that again". Record the median and the 75th percentile of each metric, and the spread between the two runs.
2. After each tone pull request, run the same script twice on its branch.
3. Fail the pull request if the median `first_audio` rises by more than 50 ms or the run-to-run spread, whichever is larger. Apply the same bar to the text-to-speech `first_event_ms`.

The expected costs are small (inferred). A style adds about 10 to 15 input tokens to each text-to-speech request. The head tag adds about 5 output tokens before the first sentence. The brief grows by about 100 tokens in the cached prefix that #198 measures. If the bench shows a cost, the first lever is a shorter base style. The CI gate, `AnswerSpeedGateTest` at 1,000 ms with fake vendors, must stay green. The fakes take a tone and add no delay.

## Pull requests in landing order

```
A  brief and car facts        (from dev, independent)
1  tone end to end, 2 tones   (from dev, after the #195 fixes)
2  all tones and clips        (after 1)
3  repeat and frustration     (after 2)
```

Pull requests 1, 2, and 3 change how Otto sounds, so each one waits for Kevin to hear it on a call before merge.

### A. Brief and car facts from the road test

- [ ] Depends on: nothing.
- [ ] Files: `shared/voice/.../OttoBrief.kt`, `CarSetupFacts.kt`, `AdapterPicks.kt`, `OttoBriefTest.kt`, and a `CarSetupFacts` test.
- [ ] Change: the table in [Brief changes from the road test](#brief-changes-from-the-road-test).
- [ ] Result: on a call, a city question gets no refusal, and "what can you do?" names codes, live data, and the drive.
- [ ] Unit: `OttoBriefTest` asserts each new rule. A car with no engine gets the "not known" line.
- [ ] Live: 10 of the road-test questions on a call. Pass when none ends on a stock closer and the weak-point answer hedges.
- [ ] Perf: `model_first_token` median within 50 ms of the baseline.

### 1. Tone end to end, with two tones

- [ ] Depends on: the #195 fixes on dev.
- [ ] Files: new `Tone.kt`, `ToneTag.kt`, and `ReplyText.kt`. Changes to `Answerer.kt`, `ModelAndTools.kt`, `CallCoordinator.kt`, `SpeechOut.kt`, `SentenceSpeech.kt`, `TextToSpeech.kt`, `AudioModeSwitch.kt`, `demo/SilentTextToSpeech.kt`, `OttoLine.kt`, `OttoBrief.kt`, `TurnMark.kt`, `TurnMarkLog.kt`, and `TurnTimer.kt` in `shared/voice`. New `GeminiToneStyle.kt` and changes to `GeminiSpeechWire.kt` and `GeminiTextToSpeech.kt` in `shared/gemini`. `speech-request.json`, `FixedLinesTest.kt`, and the fakes.
- [ ] Change: `Tone` has `Advisor` and `Concerned` only. The model tags, the scanner strips, and the adapter sends the style, with every fallback in place.
- [ ] Result: Otto asks about a check-engine light in a concerned voice and answers small talk in the advisor voice.
- [ ] Unit: the `ToneTag` table and the split property test below, `Tone.of` on an unknown word, `SentenceSpeech` passing the tone, the wire body with `speechMetadata.style`, and the unstyled retry after a 400.
- [ ] Live: one real request from the renderer with a style returns audio. On a call, "my check engine light is on" logs `tone tone=concerned source=model`, and no tag shows on screen.
- [ ] Perf: the latency plan, against the dev baseline.

#### What pull request 1 built

Pull request 1 is #244. It also fixes #240, so the records disclaimer covers only the user's own car. It settles these points that the plan left open.

- The tag of the first model round that has words sets the reply's tone. If that round has no tag, the last tag from an earlier round of the same turn with no words, such as a round that only calls a tool, sets it. Otherwise the tone is `Advisor`. The mark says `source=model` only when a tag was seen.
- `ToneTag` also drops the whitespace right after a removed tag at the start of the reply, and after a tag that follows whitespace, so no leading or double space reaches the screen.
- A tag word is ASCII letters, spaces, `_`, or `-`. An unknown word gives `Advisor` and logs `source=unknown`. No rule sets a tone yet, so `source=rule` comes in pull request 3.
- After a 400 on a styled sentence, the style stays off for the rest of the call only if the unstyled retry returns audio.
- `speech-request.json` keeps no style until pull request 2, so that the renderer never sends an unfilled placeholder.

The orchestrator measured these on the laptop and reported them on #244.

- A live `streamGenerateContent` request with `speechMetadata.style` returned audio. Time to the first event was 650 ms to 790 ms, with and without the style, which is about the same.
- Gates T1 to T4, 5 runs each, passed 20 of 20. T1, a check engine light, opened with `[tone:concerned]`. T2, small talk, was never concerned. T3 and T4, about other vehicles, gave no records disclaimer and did not name the user's car.

Kevin has not heard it on a call yet, and the latency bench has not run.

### 2. All tones and the fixed clips

- [ ] Depends on: 1.
- [ ] Files: `Tone.kt`, `GeminiToneStyle.kt`, a new `ToneGuard.kt`, `lines.json`, `tone-styles.json`, `render_fixed_clips.py` and its self-test, `manifest.json`, and the clip `.wav` files.
- [ ] Change: the six tones, the `Relaxed` safety guard, the per-kind clip tones, and the style-aware stale check. Every clip is rendered again.
- [ ] Result: a filler and the reply after it sound like the same person. A flashing light gets `Steady`.
- [ ] Unit: `ToneGuard` on safety sentences. The renderer self-test marks a clip stale on a style change. A test pins `tone-styles.json` to `GeminiToneStyle`.
- [ ] Live: Kevin hears each tone on the scripted call and tunes the style words.
- [ ] Perf: the latency plan, against pull request 1.

#### What pull request 2 built

- The brief's tone rule lists all six tones with their uses, in 84 words. `Relaxed` took small talk from `Advisor`'s use.
- When the first model round with words has no tag, the last tag from an earlier round of the turn with no words sets the tone.
- `ToneGuard` judges each sentence of a `Relaxed` reply until one names a safety condition, then speaks that sentence and the rest as `Advisor`, and logs `tone_guard from=relaxed to=advisor`. It matches whole-word stems: pull over, stop driving, overheating, running hot, coolant temperature, oil pressure, brakes or braking, smoke, and a flashing or blinking light. A brake light, brake pads, and a flashed tune do not count. One guard serves a reply and its re-say after a hold.
- `ToneTag` drops whitespace at the head of a round before it looks for a tag.
- `lines.json` names each kind's tone by its enum name, and `tone-styles.json` keys each style by the tone's name.
- `speech-request.json` carries a `{style}` placeholder beside `{sentence}`.
- Each manifest entry records the style its clip was rendered in, and `FixedClipsAssetsTest` pins it to the style of its kind's tone. A style change marks a clip stale.
- All 12 clips were rendered again in their styles on 2026-12-14, on the laptop, in f6dc5cc. To render stale clips again, follow [render the Sonic clips](../direct-voice.md#render-the-sonic-clips).
- On the gates, T7, "Can you say that again?", got `advisor` in 5 of 5 runs and never `slower`, so pull request 3 sets `Slower` in code.

### 3. Repeat and frustration

- [ ] Depends on: 2.
- [ ] Files: a new `UserCues.kt`, plus `ModelAndTools.kt`, `TurnMark.kt`, `TurnMarkLog.kt`, and tests.
- [ ] Change: the cue table, the forced tone, and the added line in the user's message.
- [ ] Result: "Can you say that again?" gets "Sure, I'll say that again, slower this time", then a shorter answer in `Slower`.
- [ ] Unit: each phrase in the table, each history rule, and a sentence close to a cue that must not trigger, such as "what does P0420 mean".
- [ ] Live: on a call, one repeat and one frustrated turn. Each logs its `user_cue` and its tone.
- [ ] Perf: the latency plan. The cue check runs on text the phone already has, so it should add under 1 ms (inferred).

#### What pull request 3 built

- `UserCues` holds the phrase tables. Each phrase is a whole-word pattern on the lowercased words, with punctuation removed and the three common apostrophes read as one. A repeat phrase must be the whole turn or its end, so "I didn't hear you" and "can you repeat?" are repeats, and "I didn't hear it click this morning" and "repeat that scan for me" are not. "Didn't hear", "didn't catch", "didn't get", and "couldn't hear" need "I" before them. "One more time" counts only after "say that" or a like verb and object, or alone. "What was that?", "what did you say?", "pardon me?", and "excuse me?" count only as the whole turn. "Come again" and "forget it" count only at the start of the turn.
- Swearing is a small list: fuck and its forms, shit, bullshit, damn it, dammit, goddamn, wtf, and bloody hell. "Damn" alone does not count.
- Swearing with no other cue is its own cue, `Swearing`, by Kevin's ruling on #246, 2026-12-13: "swearing alone changes nothing; the model picks the tone". It forces no tone and adds no line, so the model's tag stands, and the turn logs `user_cue cue=swearing source=words`. A user who swears at a flashing oil light is alarmed, and needs `Steady` and "pull over" first, not an apology. Swearing beside a frustrated phrase is still `Frustrated`, and beside a repeat phrase is a `Repeat`.
- A question asked again means the same words, of four or more, as one of the user's last two turns, that Otto answered in words with no tool call. It does not count when Otto's last line ends in a question mark, so the same answer to Otto's next question, such as "I have no idea" in the quick check, is not frustration. It does not count when the turn's request holds live values, so asking for the coolant temperature twice is polling. It does not count after a tool answered, so asking again after "I can't reach the adapter" is a retry. The check reads the live values of the current turn, not of the earlier ask, because the conversation does not record them.
- A second repeat in a row counts as frustration only when Otto said something after the first. Two repeats with no Otto words between are one `Repeat` if Otto said something earlier, and no cue otherwise.
- A frustrated phrase wins over a repeat phrase in the same turn. A repeat before Otto has said anything is no cue, so the model answers it as it would any turn.
- Otto answers a repeat through the model, with `Slower` forced and the repeat line added, as the plan says. The app does not speak the last reply again word for word, because the plan asks for a shorter answer in simpler words, and the last reply may have been cut or may hold a tool's check-in line.
- `ModelRequest.cue` carries the cue for its turn only. The Gemini adapter adds the cue's line after the live values in the latest user message. The stored history keeps the user's own words. A speculative request reads the cue from its guess, so a kept guess carries the same cue.
- `ToneGuard` acts only on `Relaxed`, so a forced `Sorry` or `Slower` passes it unchanged. App-written lines stay `Advisor`.
- The brief did not change.

## Tests

Each part is tested through its public interface, with the existing fakes.

- **`ToneTag`.** A table of heads: none, known, unknown, unclosed, foreign brackets such as "[P0420]", a dollar figure after the tag, and a tag later in the reply. A property test splits each case at every index, streams the pieces, and asserts two things. No text with `[tone` survives, and every character outside a closed tag survives byte for byte. This is LEGION's lesson from `4ab31cc53`.
- **`SentenceSpeech`.** With `FakeTextToSpeech` recording `(sentence, tone)`: the reply's tone reaches each sentence, app-written lines use `Advisor`, and a re-say keeps the tone.
- **`GeminiSpeechWire` and `GeminiTextToSpeech`.** The body carries the style of each tone. A 400 on a styled request is retried once without the style, and the audio plays.
- **`UserCues`.** Every phrase and history rule, plus near misses.
- **`OttoBriefTest`.** The tone instruction lists every `Tone`, and each brief change from pull request A is present.

## Not verified

- No live request with `speechMetadata.style` was made from carwiz or seen to work in LEGION. Pull request 1 proves it first.
- How far the six style strings sound apart is unknown until Kevin listens.
- Whether a style changes time to first audio is not documented. The latency plan measures it.
- The road-test findings are Kevin's paraphrase. The transcripts were not read here.
- LEGION's private reports, such as `.legion/reports/tts-styles-1117.md`, are not in the repository.

## Sources

All read on 2026-12-13.

1. [Gemini 3.8 Flash TTS model page](https://aistudio.google.com/docs/models/gemini-3.8-flash-tts.md.txt), redirected from ai.google.dev (opened).
2. [Text-to-speech generation guide](https://aistudio.google.com/docs/speech-generation), redirected from ai.google.dev (opened).
3. [generateContent API reference](https://aistudio.google.com/api-reference/generate-content), the `Part.speechMetadata` and `SpeechConfig` fields (opened).
4. [Forum post on Gemini 3.8 TTS time to first audio](https://discuss.ai.google.dev/t/gemini-3-8-flash-lite-tts-time-to-first-audio-for-live-phone-agents/198477) (search).
5. [The LEGION reuse notes](../legion-reuse.md) and [LEGION greetings and fillers](../notes/legion-greetings-and-fillers.md), `DeadAir.CLOUD_FIRST_AUDIO_MS`.
6. [gemini-transcribe-live-1 model page](https://aistudio.google.com/docs/models/gemini-transcribe-live-1) (opened).

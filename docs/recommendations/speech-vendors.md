# Recommendation: speech vendors for Otto's voice

Status: reference only. On 2026-12-12 Kevin ruled to keep the whole voice cascade on Gemini, to keep the vendor count low (see #82). The recommendation below is not adopted. Speed work stays inside Gemini. The page keeps the vendor facts in case the choice comes back. Since 2026-12-20 the apps no longer call Gemini. Every call uses [direct voice](../direct-voice.md): Cartesia Ink and Sonic, and Claude Haiku 5.5 at Anthropic since 2026-12-23. Every figure was read on 2026-12-12 unless it says otherwise. Each number carries one of these labels:

- **measured**: Otto's own logs.
- **third-party measured**: a benchmark that the vendor did not run.
- **published**: the vendor's own figure.
- **estimate**: arithmetic on the figures above, with the method stated.

## Summary

- No speech vendor alone gets Otto to the 1,000 ms gate. Turn-end detection and the model's first token already take 900 ms to 1,160 ms (measured), and a speech vendor changes neither stage.
- Text-to-speech is the stage that a vendor shrinks most. Gemini takes 630 ms to 945 ms to the first audio bytes (measured). Cartesia Sonic 3.6 would take about 190 ms to 375 ms over the same relay, if Rails keeps a warm connection to Cartesia (estimate).
- Today's median from the last word to first audio is 2,365 ms (measured). Cartesia text-to-speech alone would bring it to about 1,795 ms to 1,925 ms. Cartesia for both speech steps gives the lowest estimate, about 1,545 ms to 1,800 ms (estimates).
- The costs are close. At 1,000 users a month, all Gemini costs $719 at the 2027 price, Cartesia for both steps costs $712, and Gemini speech-to-text with Cartesia text-to-speech costs $738 (estimates).
- The page recommended, before the ruling: try Cartesia Sonic 3.6 for text-to-speech first, and keep Gemini speech-to-text. Try Cartesia Ink-2 for speech-to-text only if the speech-to-text stage stays slow on real turns. Work on the model stage in parallel, because that is where the rest of the gap is.

## 2026-12-17: Flash-Lite TTS

Kevin's first-run call of 2026-12-16 took a median of 2,478 ms from the last word to first audio over 16 turns (measured). The stages were 320 ms to the end of turn, 330 ms of speech-to-text, 900 ms to the model's first token, and 770 ms to the first text-to-speech audio (measured, medians).

A bench from Kevin's laptop, straight to Gemini with no relay, timed 20 sentences on each model with the voice Charon (measured):

| Model | First audio, median | p90 |
| --- | --- | --- |
| `gemini-3.8-flash-tts` | 659 ms, 642 ms with the tone style | 721 ms |
| `gemini-3.8-flash-lite-tts` | 340 ms, 334 ms with the tone style | 371 ms |

Otto now speaks with `gemini-3.8-flash-lite-tts`. It takes the same voice, the tone style, and 24 kHz PCM. Its price was not found on Google's pricing page on 2026-12-17.

## 2026-12-17: the model's first token

On a phone run on 2026-12-17, the live-call model's first token took a median of 906 ms on the phone (measured). The relay's log split it: Gemini took 631 ms, the relay's own work 13 ms, and the trip between phone and relay about 190 ms. Two of seven turns spiked to 1,236 ms and 1,796 ms, and both spikes were Gemini's (measured).

Three levers were tried from Kevin's laptop with `tools/bench/turn_first_token.py`, a script deleted on 2026-12-20, and saved nothing (measured):

| Lever | Standard | With the lever |
| --- | --- | --- |
| Priority inference, `service_tier: priority` | 665 ms median | 706 ms. Gemini sent no `x-gemini-service-tier` header. |
| Warm implicit prompt cache | 616 ms, nothing cached | 597 ms, 2,013 of 5,240 tokens cached |
| Upload size to the relay, 1 KB against 44 KB | 53 ms | 66 ms |

A hedged second request for a slow model call was built and dropped. Kevin chose on 2026-12-17 to leave the model stage as it is.

## What Otto measures today

These numbers come from the phone and relay logs of 2026-12-12, over the Rails relay in `us-east-2`. They are per turn. The ranges were supplied with the task for this page and are not recorded in the repository. The [evidence on #91](https://github.com/kevinmyo-code/carwiz/pull/91) breaks down an earlier run of three turns on a Samsung A25.

| Stage | Time | Of which Gemini upstream | Label |
| --- | --- | --- | --- |
| Last word to end-of-turn mark | 320 ms to 480 ms | None. Otto's own turn rule. | measured |
| End of turn to model request, which is the speech-to-text final text | about 440 ms to 1,500 ms | Not split out | measured, from timestamps |
| Model request to first token | 580 ms to 680 ms | 330 ms to 490 ms | measured |
| Text-to-speech request to first bytes | 630 ms to 945 ms | 540 ms to 770 ms | measured |
| Last word to first audio | 2,209 ms to 2,768 ms, median 2,365 ms | | measured |

- The speech-to-text stage took 438 ms, 442 ms, and 504 ms on the three turns in #91. The 1,500 ms tail is not traced yet. Each turn now logs its steps from the end of turn to the model request (see [the architecture](../architecture.md)), so the next call shows whether the tail is the socket setup, Gemini's final text, or the wait in Otto's own code. A new vendor fixes the tail only if Gemini causes it.
- The relay and the phone add 90 ms to 175 ms to the text-to-speech call, beyond Gemini's own time (estimate: phone time minus upstream time).

## The floor that no speech vendor changes

Turn-end detection (320 ms to 480 ms) plus the model's first token (580 ms to 680 ms) is 900 ms to 1,160 ms. With instant speech-to-text and instant text-to-speech, a turn would still sit at the gate or above it.

The levers that reach the gate are not vendor choices:

- Start the model before the final transcript, from the partial text. LEGION did this in `service/cascade/Speculation.kt`. The #91 evidence comment names the same lever.
- Shorten turn-end detection. `EndOfTurnPolicy.EARLY_MS` is 300 ms.
- Cut the model's time to first token. The text call pays 190 ms to 250 ms over Gemini's own time (measured: 580 ms to 680 ms on the phone against 330 ms to 490 ms upstream).

## Speech-to-text compared

| | Gemini `gemini-3.5-transcribe-live` (until 2026-12-12) | Cartesia Ink-2 | ElevenLabs Scribe v2 Realtime | Deepgram Nova-3 |
| --- | --- | --- | --- | --- |
| Streaming | WebSocket (Live API) | WebSocket. `/stt/websocket` with a `finalize` command, or `/stt/turns/websocket` with turn detection. | WebSocket, `/v1/speech-to-text/realtime` | WebSocket, `/v1/listen`. The reference lists a `Finalize` message but does not describe what it does. |
| Latency to the final text | Part of the 440 ms to 1,500 ms above (measured) | 0.1 s from the end of speech to the final transcript (published, no test conditions given) | About 150 ms median to a committed transcript (published) | 150 ms to 300 ms transcription latency, 200 ms to 500 ms total at the client (published). Time to the final text after `Finalize` is not documented. |
| Third-party latency number | None found | None found | None found | None found |
| Price per minute | $0.009 ($0.005 in, $0.004 out) | 180 credits, which is $0.0068 to $0.0117 by plan | $0.0037 ($0.22 an hour) | $0.0048 promo, $0.0077 list, pay as you go |
| Accuracy | `gemini-transcribe-live-1` is the newer model | Cartesia says it ranks first for streaming word error rate on Artificial Analysis as of June 2026. Not checked on Artificial Analysis. | Succeeded by Scribe v3 Live, which ElevenLabs says has 44% lower semantic word error rate | Artificial Analysis measured 5.18% word error rate for Nova-3, non-streaming. Scribe v2 and Gemini Transcribe 1 measured 2.18%. |
| Languages | Many | English, French, Hindi, Japanese, and Spanish only | 90 or more | Several. Not checked for this page. |

- Cartesia sells credits. Ink-2 costs 3 credits a second. The per-minute range above runs from the Scale overage rate ($38 per 1M credits) to the Pro overage rate ($65 per 1M credits).
- Gemini's deprecations page names `gemini-transcribe-live-1` as the replacement for `gemini-3.5-transcribe-live`, with no shutdown date for either. `gemini-transcribe-live-1` costs $0.0064 a minute ($0.0038 in, $0.0026 out), read on 2026-12-11 for [the running costs](running-costs.md).

## Text-to-speech compared

| | Gemini `gemini-3.8-flash-tts` (today) | Cartesia Sonic 3.6 | ElevenLabs Flash v2.5 | Deepgram Aura-2 |
| --- | --- | --- | --- | --- |
| Streaming | `POST`, server-sent events | `POST /tts/sse`, server-sent events, or a WebSocket | HTTP streaming or a WebSocket | HTTP streaming or a WebSocket on `/v1/speak` |
| Time to first audio, published | None found | "Under 90ms", no conditions given | About 100 ms median, without application or network time | Under 200 ms first byte, without network time. Later Deepgram material says 90 ms "optimized". |
| Time to first audio, third-party measured | None found | 101 ms median over 50 WebSocket trials, network included, connection setup excluded (Vapi Humanness Index, 2026-10-26) | 197 ms median over 50 streaming trials, network included (Vapi Humanness Index, June 2026) | None found |
| Time to first audio for Otto | 630 ms to 945 ms over the relay (measured) | 190 ms to 375 ms (estimate) | 290 ms to 475 ms (estimate) | 240 ms to 475 ms (estimate) |
| Price per 1,000 characters | $0.018 now, $0.036 from 2027-01-01 (from the per-call cost in [the running costs](running-costs.md)) | 1,000 credits, which is $0.038 to $0.065 by plan | $0.04 on every plan | $0.030 pay as you go, $0.027 Growth |
| Voice quality | Not compared here. LEGION used it as the default voice. | Cartesia reports first place on both Artificial Analysis voice boards, Elo 1120 and 1285. Vapi gives it a humanness score of 71, provisional, with no votes yet. | Vapi humanness score 69, rank 26 of 32, from 1,079 blind votes. Text normalization is off by default, so a code such as P0420 may be read badly unless `apply_text_normalization` is on. | No third-party score found. Deepgram's newer Flux TTS costs $0.045 per 1,000 characters. |

- The Otto estimates keep the 90 ms to 175 ms of relay and phone time measured on today's text-to-speech call. They replace only Gemini's upstream time with the vendor's figure plus an allowance, because none of these figures was measured from `us-east-2`. The allowance is 100 ms to 200 ms upstream for Cartesia, 200 ms to 300 ms for ElevenLabs, and 150 ms to 300 ms for Deepgram.
- The estimates assume that Rails keeps a warm connection to the vendor. The 101 ms Cartesia figure excludes connection setup. A new TCP and TLS setup takes about 180 ms from Kevin's laptop to Lightsail, per the #91 comment. A setup of that size on each sentence would add to the text-to-speech stage.
- ElevenLabs prices conflict. The API pricing page lists Flash at $0.04 per 1,000 characters on every plan. ElevenLabs' price-cut post of 2026-05-07 gives $0.05 on Creator, and Vapi lists $50 per 1M characters pay as you go. This page uses $0.04.
- LEGION's Cartesia wire spoke ASCII text only (`CartesiaWire.speaks`, per [the Midnight AI review](../notes/midnight-ai-review.md)). Cartesia's `/tts/sse` reference states no such limit.

## Data terms

Otto keeps transcripts for training and quality checks. The consent rules are still open. A vendor that trains on Otto's audio by default needs an opt-out before any tester, or a line in the privacy policy.

| Vendor | Trains on API data by default | Opt-out | Zero retention |
| --- | --- | --- | --- |
| Gemini, paid tier | No. The pricing page marks paid use "Used to improve our products: No" (read 2026-12-11). | Not needed | Not checked |
| Cartesia | Yes. Terms section 5.3(c): "Inputs, Outputs, and user interactions with the Services may be used by Cartesia to train". The terms were last revised on 2024-06-14. | A form at `play.cartesia.ai/privacy/data-controls`. It covers future data only. | Enterprise only. Without it, Cartesia may keep content under the agreement, with no fixed period (DPA section 13.4). |
| ElevenLabs | Yes, for accounts that are not Enterprise. The privacy policy, updated 2026-12-04, section 3, names inputs and outputs. | The **Data use** menu under **Terms and privacy**. It covers future data only. | Zero Retention Mode, Enterprise only |
| Deepgram | Requests join the Model Improvement Partnership Program unless they send `mip_opt_out=true`. | `mip_opt_out=true` on each request | Opted-out data is kept only as long as the request needs. In June 2025 Deepgram staff said that opting out gives up a 50% discount. A later report says it no longer changes the price. The pricing page is silent. |

## Regions

None of the three vendors publishes the AWS or cloud region behind its default endpoint. Measure from the Lightsail container before trusting any latency figure above.

- **Cartesia.** `api.cartesia.ai` routes each request to the closest endpoint. Dedicated regions, including the US, are Enterprise only. The status page reports US uptime of 99.98% for both text-to-speech and speech-to-text, September to December 2026.
- **ElevenLabs.** `api.elevenlabs.io` routes globally across the USA, the Netherlands, and Singapore. `api.us.elevenlabs.io` pins requests to US servers. The `x-region` response header names the region that served a request.
- **Deepgram.** `api.deepgram.com` is the global endpoint, and `api.eu.deepgram.com` keeps processing in the EU. The status page lists Global, AU, EU, and IN endpoints.

## Relaying through Rails

Each vendor takes the key in a request header, so Rails can add it as it does for Gemini. Today the relay answers `404` to anything but the three Gemini calls, so each new vendor needs a new leg in `backend/app/gemini/` or a sibling.

| Vendor | Key header | Short-lived token for the phone |
| --- | --- | --- |
| Cartesia | `X-API-Key` on the speech-to-text WebSocket. A bearer key on `POST /tts/sse`. `Cartesia-Version: 2026-08-14` is required. | Yes, an access token passed as `access_token` or as a bearer token |
| ElevenLabs | `xi-api-key` | Yes, a single-use token for realtime speech-to-text from `POST /v1/single-use-token/realtime_scribe`. It expires after 15 minutes. |
| Deepgram | An `Authorization` header on `wss://api.deepgram.com/v1/listen`. The reference does not state the format. Search summaries give `Token <key>`. | Yes, a temporary token from the grant endpoint, 30 seconds by default |

There are two routes. This page does not settle either one.

1. **A relay leg per vendor.** Cartesia's `POST /tts/sse` has the same shape as today's `speech` leg, so its leg is the smallest change. The relay keeps the turn count and the daily limit as they are.
2. **The phone streams to the vendor with a short-lived token.** Kevin's 2026-12-12 relay ruling rested on Gemini, whose tokens work only with the Live API. All three vendors here offer tokens. The phone would skip one hop on each leg, which may save some of the 90 ms to 175 ms per leg (guess, not measured). Rails would then mint tokens instead of relaying, and it would have to count turns when it mints a token, because no vendor call would pass through it.

Concurrency limits apply to either route. Cartesia allows 3 text-to-speech requests at once on Pro, 5 on Startup, and 15 on Scale. Since 2026-12-22 Otto sends one request for all the sentences of an answer in one tone, so a call has one request open at a time. Whether the peak of all the calls together stays under the limit is not measured.

## First audio for each combination

Each figure is the time from the user's last word to the first audio of the answer on a typical turn (estimate). Two methods give two columns.

- **Stage sum.** Add the turn-end mark (320 ms to 480 ms), the speech-to-text stage, the model's first token (580 ms to 680 ms), the gap to the text-to-speech request (20 ms to 55 ms, inferred in #91), and the text-to-speech stage. For all Gemini, the stage sum is 1,990 ms to 2,660 ms, while the measured range is 2,209 ms to 2,768 ms. The stage sum misses about 110 ms to 220 ms a turn, so it reads low.
- **Median after saving.** Subtract each stage's saving from today's measured median of 2,365 ms. This column carries the time that the stage sum misses, so the summary uses it.

For speech-to-text, a typical Gemini turn takes 440 ms to 500 ms. A new vendor's stage is its published final-text time plus an allowance, plus the 90 ms to 175 ms of relay and phone time measured on the text-to-speech call. The allowance is 100 ms to 200 ms for Cartesia, 150 ms to 250 ms for ElevenLabs, and 150 ms to 300 ms for Deepgram. These figures rest on published numbers only.

| Combination | Speech-to-text | Text-to-speech | Stage sum | Median after saving |
| --- | --- | --- | --- | --- |
| All Gemini (today) | 440 ms to 500 ms | 630 ms to 945 ms | 1,990 ms to 2,660 ms | 2,365 ms (measured) |
| Gemini speech-to-text, Cartesia text-to-speech | 440 ms to 500 ms | 190 ms to 375 ms | 1,550 ms to 2,090 ms | 1,795 ms to 1,925 ms |
| Cartesia for both | 190 ms to 375 ms | 190 ms to 375 ms | 1,300 ms to 1,965 ms | 1,545 ms to 1,800 ms |
| ElevenLabs for both | 240 ms to 425 ms | 290 ms to 475 ms | 1,450 ms to 2,115 ms | 1,695 ms to 1,950 ms |
| Deepgram for both | 240 ms to 475 ms | 240 ms to 475 ms | 1,400 ms to 2,165 ms | 1,695 ms to 1,950 ms |
| Mixed: ElevenLabs Scribe v2 Realtime, Cartesia Sonic 3.6 | 240 ms to 425 ms | 190 ms to 375 ms | 1,350 ms to 2,015 ms | 1,595 ms to 1,850 ms |

- The mixed row pairs the cheapest speech-to-text with a published latency figure and the fastest measured text-to-speech. By these estimates it is cheaper than Cartesia for both, not faster.
- A turn that hits the 1,500 ms speech-to-text tail adds up to 1,000 ms to any Gemini speech-to-text row.

## Monthly cost

The assumptions are the ones in [the running costs](running-costs.md#assumptions):

- Each user makes 10 calls a month. Each call has 1.2 minutes of user audio for speech-to-text and 1,200 characters of text-to-speech.
- The text model stays on `gemini-3.5-flash-lite` at $0.018 a call: $1.79, $17.91, and $179.10 a month.
- Each vendor uses its cheapest plan for that size, plus overage. Gemini uses the 2027 text-to-speech price.

| Combination | 10 users | 100 users | 1,000 users | Voice cost a call at 1,000 users |
| --- | --- | --- | --- | --- |
| All Gemini, 2027 price | $7.19 | $71.91 | $719.10 | $0.072 |
| Gemini speech-to-text, Cartesia text-to-speech | $9.17 | $77.71 | $738.10 | $0.074 |
| Cartesia for both | $9.49 | $74.38 | $712.18 | $0.071 |
| ElevenLabs for both | $7.03 | $70.31 | $703.10 | $0.070 |
| Deepgram for both, Nova-3 promo price | $5.97 | $59.67 | $596.70 | $0.060 |
| Mixed: Scribe v2 Realtime and Sonic 3.6 | $8.53 | $71.31 | $674.10 | $0.067 |

How each row is built (estimate):

- **Gemini speech-to-text, Cartesia text-to-speech.** This row matches [the running costs](running-costs.md#voice-per-call). Cartesia text-to-speech needs 120,000, 1.2M, and 12M credits. That is Pro at $6.30, Startup at $49, and Scale at $451.
- **Cartesia for both.** A call uses 1,416 credits: 1,200 for text-to-speech and 216 for 72 seconds of speech-to-text. A month needs 141,600, 1.416M, and 14.16M credits. Pro costs $5 plus 41,600 credits at $65 per 1M, which is $7.70. Startup costs $49 plus 166,000 credits at $45 per 1M, which is $56.47. Scale costs $299 plus 6.16M credits at $38 per 1M, which is $533.08.
- **ElevenLabs for both.** A call costs $0.0044 for speech-to-text and $0.048 for text-to-speech, at the per-unit rates on the API pricing page. Plans are prepaid bundles, and the page lists no overage rate. Whether pay as you go allows commercial use at these rates is not checked.
- **Deepgram for both.** A call costs $0.0058 for speech-to-text and $0.036 for text-to-speech, pay as you go. At the Nova-3 list price of $0.0077 a minute, the row is $6.31, $63.15, and $631.50. The promo has no end date. Deepgram gives $200 of free credit. If opting out of model training costs the 50% discount, the row goes up.
- **Mixed.** Scribe v2 Realtime costs $0.44, $4.40, and $44 a month. Cartesia text-to-speech costs the same as in the Gemini and Cartesia row.
- Before 2027-01-01, Gemini text-to-speech costs half as much, and the all-Gemini row is $5, $50, and $503.

## Recommendation, not adopted

Kevin kept the whole cascade on Gemini on 2026-12-12. Items 2, 3 and 4 below go ahead inside Gemini. Items 1 and 3's Cartesia step do not.

1. Try Cartesia Sonic 3.6 for text-to-speech behind the existing `TextToSpeech` port, on the Pro plan at $5 a month. Keep Gemini for speech-to-text and the model. Relay it through a new Rails leg for `POST /tts/sse`, which has the same shape as today's `speech` leg. Keep the connection from Rails to Cartesia warm. Measure `first_audio` on a phone against today's 2,365 ms median.
2. Move Gemini speech-to-text to `gemini-transcribe-live-1`, the replacement that Google names. It costs less. Its latency is not measured. Done on 2026-12-12 in #106.
3. Trace the 1,500 ms speech-to-text tail. If the speech-to-text stage stays above about 400 ms on real turns, try Cartesia Ink-2 behind the `SpeechToText` port. Cartesia for both steps means one more vendor, not two.
4. Work on the model stage in parallel. Starting the model before the final transcript is the lever that can reach 1,000 ms.

Why Cartesia for text-to-speech:

- It has the lowest third-party measured first audio found, 101 ms against ElevenLabs' 197 ms. Deepgram has no third-party number.
- Text-to-speech runs on every turn. The estimated saving is 440 ms to 570 ms a turn, if Rails keeps the connection to Cartesia warm.
- The cost is about the same: $19 a month more than all Gemini at 1,000 users, at the 2027 Gemini price.
- LEGION already has `service/cascade/CartesiaTts.kt`, and Kevin's ruling already names Cartesia.

### Tradeoffs

- Cartesia trains on inputs and outputs by default. Submit the opt-out form before any tester, and name Cartesia in the privacy policy. Zero retention needs the Enterprise plan.
- A second vendor means a second key, a second bill, and a second outage path. Otto already apologises and keeps listening when a vendor fails.
- Cartesia Pro allows 3 text-to-speech requests at once. Startup, at $49, allows 5.
- Ink-2 speaks English, French, Hindi, Japanese, and Spanish only. Its latency figure is Cartesia's own.
- Deepgram is the cheapest, about $122 a month less than all Gemini at 1,000 users. It has no third-party text-to-speech latency number, and its training opt-out price is unclear.
- ElevenLabs measured slower on text-to-speech, trains by default, and needs text normalization on for trouble codes.

### If the choice comes back

- Whether to try Cartesia text-to-speech, under the "only if Gemini speech feels too slow" clause.
- Whether a new vendor goes through the Rails relay, or the phone streams to it with a short-lived token.
- Whether sending user audio to a vendor that trains on it by default is acceptable after the opt-out.

## News checked from June to December 2026

- **Gemini.** `gemini-3.8-flash-tts` doubles in price on 2027-01-01, from $9 to $18 per 1M audio output tokens (third-party reports, and Google's page as read for [the running costs](running-costs.md)). Google lists `gemini-transcribe-live-1` as the replacement for `gemini-3.5-transcribe-live`. Third-party reports date its launch to 2026-12-10. No shutdown date is announced for any model that Otto uses.
- **Cartesia.** No acquisition, shutdown, or price change found. Sonic 3.6 shipped on 2026-08-27. Ink-2's post is dated 2026-07-09, and the docs list it as stable from 2026-10-13. `ink-preview` came on 2026-11-17. Some reports say Cartesia raised about $100M in late 2025. That is not confirmed from a primary source.
- **ElevenLabs.** It cut API prices and added pay as you go on 2026-05-07, updated 2026-10-19. Flash on Creator went from $0.11 to $0.05 per 1,000 characters, and Scribe v2 Realtime went from $0.40 to $0.22. Turbo v2.5 is deprecated in favour of Flash v2.5, with no removal date. The privacy policy changed on 2026-12-04. The status page did not load for this review.
- **Deepgram.** It announced on 2026-10-29 that it is buying Daily, the maker of Pipecat. It raised $130M in January 2026. Nova-3 runs at a promo price with no end date. Flux TTS on `/v2/speak` costs $0.045 per 1,000 characters, with matched credits up to $500 through 2026-12-31. The status page shows rejected new API keys on 2026-12-04 and 2026-12-05, and slow connections on 2026-12-07.
- **AssemblyAI.** It launched AssemblyAI-TTS-1 on 2026-10-27, at $15 per 1M characters. That is the cheapest text-to-speech price found. It publishes no latency figure, and no third-party figure was found. Its streaming speech-to-text bills for the time the socket is open, not for the audio sent. It is not compared above because it is six weeks old.

## Not verified

- The region and network distance from Lightsail `us-east-2` to each vendor. Every Otto estimate above depends on it.
- Whether the 1,500 ms speech-to-text tail comes from Gemini or from the relay.
- LEGION's 0.27 s text-to-speech first audio in [the LEGION reuse notes](../legion-reuse.md#what-was-measured-in-legion). Cartesia was off by default in LEGION (`CloudTtsModel.kt`), so that figure is likely Gemini. The vendor behind each turn was not traced.
- Speech-to-text concurrency limits at Cartesia and ElevenLabs.
- The ElevenLabs text-to-speech endpoint paths, and Deepgram's text-to-speech WebSocket. These come from search summaries of the vendor docs, not from a page read in full.
- Whether Deepgram's `mip_opt_out` changes the price today.
- Deepgram's `Authorization` header format, and what its `Finalize` message does and how fast it returns the final text.
- Gemini's data retention for abuse monitoring.
- The 304 ms average first audio for Sonic 3.6 attributed to Artificial Analysis. It came from a secondary write-up and is left out of the tables.

## Sources

Read on 2026-12-12 unless marked. "Search summary" means the fact came from a search result, not a page read in full.

- Cartesia pricing: https://cartesia.ai/pricing
- Cartesia Sonic 3.6 model page: https://docs.cartesia.ai/build-with-cartesia/tts-models/latest
- Cartesia Sonic 3.6 post: https://cartesia.ai/blog/sonic-3.6/
- Cartesia Ink-2 post: https://www.cartesia.ai/blog/ink-2
- Cartesia speech-to-text models: https://docs.cartesia.ai/build-with-cartesia/stt-models/latest
- Cartesia speech-to-text WebSocket: https://docs.cartesia.ai/api-reference/stt/websocket.md
- Cartesia text-to-speech SSE: https://docs.cartesia.ai/api-reference/tts/sse.md
- Cartesia terms: https://www.cartesia.ai/legal/terms
- Cartesia DPA: https://www.cartesia.ai/legal/dpa
- Cartesia regional endpoints: https://docs.cartesia.ai/enterprise/regional-endpoints
- Cartesia status: https://status.cartesia.ai/
- Vapi Humanness Index, Sonic 3.6: https://humannessindex.vapi.ai/models/cartesia-sonic-3-6
- Vapi Humanness Index, Flash v2.5: https://humannessindex.vapi.ai/models/elevenlabs-flash-v2-5
- ElevenLabs API pricing: https://elevenlabs.io/pricing/api
- ElevenLabs price cut post: https://elevenlabs.io/blog/weve-lowered-api-agents-pricing-and-introduced-pay-as-you-go
- ElevenLabs models: https://elevenlabs.io/docs/overview/models
- ElevenLabs privacy policy: https://elevenlabs.io/privacy-policy
- ElevenLabs Zero Retention Mode: https://elevenlabs.io/docs/eleven-api/resources/zero-retention-mode
- ElevenLabs realtime speech-to-text and single-use tokens, search summary: https://elevenlabs.io/docs/api-reference/speech-to-text/v-1-speech-to-text-realtime
- ElevenLabs server location, search summary: https://elevenlabs.io/docs/overview/administration/data-residency
- Deepgram pricing: https://deepgram.com/pricing
- Deepgram streaming latency: https://developers.deepgram.com/docs/measuring-streaming-latency
- Deepgram Model Improvement Partnership Program: https://developers.deepgram.com/docs/the-deepgram-model-improvement-partnership-program
- Deepgram opt-out discount, search summary: https://github.com/orgs/deepgram/discussions/1292
- Deepgram token auth, search summary: https://developers.deepgram.com/docs/token-based-authentication
- Deepgram text-to-speech latency, search summary: https://developers.deepgram.com/docs/text-to-speech-latency
- Deepgram buys Daily: https://deepgram.com/blog/daily-pipecat-deepgram
- Deepgram status: https://status.deepgram.com/
- Gemini deprecations: https://aistudio.google.com/docs/deprecations
- Gemini pricing, read 2026-12-11: https://aistudio.google.com/docs/pricing
- Artificial Analysis speech-to-text, non-streaming: https://artificialanalysis.ai/speech-to-text/models/ink-2
- AssemblyAI pricing: https://www.assemblyai.com/pricing.md
- LEGION at `d5d0cd8`: `app/src/main/java/com/kevin/legion/service/cascade/CloudTtsModel.kt` and `VoiceEngineSettings.kt`

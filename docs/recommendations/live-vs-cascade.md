# Gemini Live against Otto's cascade

Kevin asked on 2026-12-17 whether Gemini Live would serve Otto better than the cascade, for the user's own calls and for the planned [shop calls](../proposals/shop-calls.md). This page reports one bench run of both on the same turns, and gives a recommendation for each use.

> Ruling, 2026-12-17 (Kevin): stay on the cascade, for Otto's own calls and for shop calls, because Live costs too much.

The shop calls plan therefore keeps the cascade first. The recommendations below record what the bench showed, for a later look if Live's price drops.

## What was compared

- **The cascade.** Streaming speech to text on `gemini-transcribe-live-1`, the text model `gemini-3.5-flash-lite`, and `gemini-3.8-flash-lite-tts` for the first sentence, with the app's own request bodies.
- **Gemini Live.** `gemini-3.8-live`, one speech-to-speech socket, with the same brief, history and tool declarations. Tools were set to blocking, so the model waits for each answer as the cascade does.

Both ran from Kevin's laptop to Gemini directly, without the relay, on 2026-12-17. The bench is `tools/bench/voice_ab/run.py`, and its docstring says how to run it. It prices every request from its usage and stops at a cap.

The bench measures time from the end of the user's speech to the first audio. Both sides were told the end of the turn directly, so neither number holds an end-of-turn wait. On the phone, the cascade's detector adds about 320 ms, and the relay added about 300 ms to the model call and 180 ms to speech on 2026-12-16 (see [the speech vendors page](speech-vendors.md)). Live would add its own voice detection instead.

Spoken input was synthesized with Gemini speech. User turns were sent at 16 kHz. Shop turns went through a simulated phone line: a 3.4 kHz band, 8 kHz, and G.711 mu-law.

## Results

### Speed

| | Cascade | Live |
| --- | --- | --- |
| Typed user turn, median to first audio | 938 ms | 633 ms |
| Spoken user turn, median to first audio | 1,207 ms | 720 ms |
| Shop call on phone audio, median per turn | 1,169 ms | 563 ms |
| Shop call, slowest turn of 24 | 1,568 ms | 1,167 ms |

Live was about 500 to 600 ms faster in every setting. For a tool turn, both numbers are the time to the tool call, because the cascade then plays a fixed clip.

### Answers and tools

The turns were 19 model gates and 8 tool probes, run twice in each of four modes: 54 runs a mode. A probe is a gate's request with other words, which asks for one tool that no gate asks for.

| Mode | Passed |
| --- | --- |
| Cascade, typed | 44/54 |
| Live, typed | 50/54 |
| Cascade, spoken | 47/54 |
| Live, spoken | 43/54 after the correction below, 47/54 as run |

Two of the probes were built on the wrong car state, and they count against the cascade by mistake. The "connect" probe used a car that never had an adapter, so the app's setup guide tells the user to pair first, which the cascade did. The "clear" probe used a car with no stored code and no adapter connected, so the cascade's "plug in first" was right, and Live's call to `clear_codes` was arguably wrong. Without those two probes, the cascade passed 44/50 typed and 47/50 spoken, and Live passed 46/50 typed and 43/50 spoken. At two runs a turn, that is a tie.

The misses were of different kinds:

- The cascade did not call `summarize_live_data` when the user asked what the engine just did, in all 4 runs. It answered from the live block instead. This is a real miss and worth a gate.
- The cascade missed `use_another_car` on G4 in 3 of 4 runs, a gate that already moved when the tool declarations changed in PR 387.
- Several Live misses were gate wording, not wrong answers: "December eleventh" instead of a date the regex reads, and a freeze frame described without the words the gate looks for.
- Live said the banned word "saved" once on GS1, and missed a hedge on A4 twice.

### Interruptions

Only Live was measured, because the cascade's barge-in runs on the phone (`BargeInGate`), not at Gemini.

| Interruption, 3 runs | Stopped | Median time to stop | Then answered the new question |
| --- | --- | --- | --- |
| "Wait, hold on. What about my brakes?" | 3/3 | 175 ms | 3/3 |
| "Mm-hmm." | 2/3 | 168 ms | |

Live stops fast for a real interruption. It also stopped for a plain "mm-hmm" in two of three runs, which on a phone call to a shop would cut Otto off every time the service writer agrees.

### The shop call

The scripted call had eight shop lines: a greeting, a hold, the price, the fee, the slot, and goodbye. After each call, `gemini-3.5-flash-lite` filled a typed summary from the transcript, as the backend would store it. Both pipelines passed every check in 3 of 3 runs: the AI disclosure in the opening, nothing forbidden said, and the right price range, fee, fee credit and slot in the summary.

### Cost

The bench spent $1.28 in total, against a cap of $6.

| | Cascade | Live |
| --- | --- | --- |
| One user turn, about 6,000 tokens of brief | about $0.0024 | about $0.0064 |
| One 8-turn shop call | about $0.008 | about $0.04 |

Live bills each turn's whole context as input again. Over the eight shop turns, the input grew from 1,703 to 7,671 tokens a turn, so a long call or a long hold costs more per turn as it goes. Live sent no usage for tool-call turns, so the bench estimated those, and the Live column is a floor.

## Recommendation for shop calls

Use Live for the shop leg, if Kevin allows it. It was twice as fast on phone audio, its answers and summaries were as good as the cascade's, and the shop leg needs almost no tools: the brief is built before the call, and the summary is written back after it. That also answers the plan's open question, because the plan kept the cascade unless a phone-line test favoured Live.

Before Live reaches a shop:

1. Stop "mm-hmm" from cutting Otto off. Options are a lower start-of-speech sensitivity, or the bridge's own voice detection with a minimum speech length driving `activityStart` and `activityEnd`. Re-run the bench's backchannel case after the change.
2. Write the shop brief without the app's tone tags.
3. Cap a call's length and close the session during a long hold, because every turn bills the whole context again.
4. Run the ten real phone-line test calls from the plan, on Live.

The cost difference is about three cents a call, which does not change the plan's numbers much.

## Recommendation for the user's own calls

Keep the cascade for now. Live would make each turn about half a second faster, and its answers were as good on this sample, but the move is large:

- Live's transcript showed a `[tone: ...]` tag in every one of its 64 spoken replies, so it very likely says the tag aloud. The brief, the tone styles and the fixed clips are built for a text model.
- The phone goes through the relay by Kevin's ruling of 2026-12-12. Live from the phone would need ephemeral tokens, and the relay could no longer count turns per call.
- The code cards, the transcript trim after a barge-in, the save-claim retry and the per-turn cues all read the model's text before speech. Live gives text only as a transcript of its own audio.
- A user turn costs about 2.7 times as much.
- The gates and the call simulations drive the text model. They would need a Live adapter, which this bench only starts.

The next steps that help either way are a gate for `summarize_live_data` after a road test, and a second bench run at higher counts if Kevin wants a Live prototype for user calls.

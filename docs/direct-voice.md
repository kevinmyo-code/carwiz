# Direct voice

Direct voice is how Otto hears, thinks, and speaks in every call. The phone calls each vendor itself, with keys that Otto's backend hands out, so no Rails relay sits in a voice turn. Kevin picked it as a test on 2026-12-18. Later that day he ruled that calls keep only Cartesia and Gemma, so the earlier stack picker, the Gemini stacks, and the Settings switch are gone. Then he switched the model from Gemma 4 to Claude Haiku 4.5 with prompt caching, on both apps. On 2026-12-23 he moved it to Claude Haiku 5.5, straight from Anthropic, which starts its first sentence about 0.15 s sooner and costs about an eighth as much. Haiku 4.5 on Amazon Bedrock is now the stand-in for the moments [when Anthropic is away](#when-anthropic-is-away). See [the tests behind the switch](notes/faster-models.md).

| Step | Vendor | Model | Code |
| --- | --- | --- | --- |
| Speech to text | Cartesia | Ink-2, on the `/stt/websocket` socket | `CartesiaSpeechToText` in `shared/cartesia` |
| Language model | Anthropic | Claude Haiku 5.5, `claude-haiku-5-5`, on the Messages API | `AnthropicLanguageModel` in `shared/anthropic` |
| Stand-in for the language model | Amazon Bedrock, `us-east-2` | Claude Haiku 4.5, through the `us.anthropic.claude-haiku-4-5-20251001-v1:0` inference profile, on the `bedrock-runtime` ConverseStream API | `BedrockLanguageModel` in `shared/bedrock` |
| Text to speech | Cartesia | Sonic 3.6, on the `/tts/websocket` socket | `CartesiaTextToSpeech` in `shared/cartesia` |

Every build with an `OTTO_BACKEND_URL` uses direct voice, on Android and on the iPhone. `DirectVoice` in `shared/graph` wires the three vendors, the stand-in, and the backend's consult and feedback, for both apps. Each app gives it its own HTTP and socket clients. A build with no `OTTO_BACKEND_URL` uses the demo vendors. Since 2026-12-20 no app build calls Gemini. See the call assembly row in [the architecture](architecture.md).

When the backend lacks a secret for Cartesia or Bedrock, it hands out no keys at all. The call then fails at its warm-up with `BackendRefused`, and Otto apologises. The voice log names the missing secrets in a `vendor_failed` line. Speech has no fallback. The backend removed the Gemini relay on 2026-12-21.

## How a call runs

1. At call start, the phone asks `POST /voice_tokens` for keys, with its install token. The backend answers with a Cartesia access token, a Bedrock short-term key with its region, and an Anthropic access token when Anthropic gave one. For an install that has not passed the [app check](app-check.md), the answer can also hold a challenge, which the phone answers in the background. A deploy that lacks the Cartesia key or the Bedrock secrets answers `503` and names them. All the keys last 10 minutes, so that the [talk limit](#limits) reaches a phone within minutes. See [direct voice keys](../backend/README.md#direct-voice-keys).
2. `BackendVoiceKeys` in `shared/backend` holds the keys. Every call and every turn uses the same keys while they have more than 5 minutes left. Under 5 minutes, the next request for a key starts a renewal and still gets the held keys, so no turn waits for the backend. Under 1 minute, the request waits for the new keys.
3. Speech to text opens one Cartesia socket for each turn and streams the microphone's 16 kHz PCM to it. The phone also sends `finalize` at each pause of 192 ms, or after 64 ms when the turn-1-mini model on the phone hears that the turn is likely over. So the words so far come back final while Otto still waits on the end of turn, and the model can start on them. A pause that the user talks past just adds more words. When the turn ends within 320 ms of audio after that `finalize`, and the user has not spoken since, the pause's `finalize` already covers every word. So the text is final when Cartesia answers its `flush_done`, and the phone sends no second one. Otherwise the phone sends `finalize` again at the end of the turn, and the text is final when Cartesia answers that one. It also sends a second one when the pause's answer held no words, or when a partial came after it. `InkTurn` holds the rule, and 320 ms is `WINDOWS_TOO_SHORT_FOR_A_WORD`. A fresh socket opens for the next turn as soon as the last one finishes.
4. The model request goes to `https://api.anthropic.com/v1/messages`, with the Anthropic token as a bearer token. `MessagesRequest` builds the body from the messages that `ChatMessages` in `shared/voice` makes of the call. The answer comes back as server-sent events, which `ServerSentEvents` puts together and `MessagesReply` turns into text and tool calls. `LoggedModelCall` in `shared/voice` writes one log line for each request. When Anthropic is away, `ModelWithStandIn` in `shared/voice` sends the same question to [the stand-in](#when-anthropic-is-away).

	The body turns thinking off and asks for low effort, because Otto must start talking at once. In [the checks of 2026-12-23](notes/faster-models.md#the-checks-before-the-switch), low effort passed as many questions as medium, which is the default. Haiku 5.5 refuses a request that sets a temperature, so the body has none.

	Haiku 5.5 gets the same brief and tools as the stand-in, and `HaikuLines.TEXT` after the brief. Those lines hold what only Haiku 5.5 needs to hear, such as to say "you" and never "the user". A change to them needs a paid run of [the model gates](../tools/gates/README.md) first, because the checks picked their wording.

	The body has three cache marks: after the last tool, after the last part of `system`, and after the last message before the user's newest words. Haiku 5.5 caches a prefix of 512 tokens or more, and Haiku 4.5 one of 4,096 or more. The stand-in's body has the same three marks.

	A round that may not use tools still declares them, so that it reads the same cached prefix as every other round. Such a round is the last of three rounds, a turn the app starts while the car drives, or a turn that tells a background tool's result. `ToolUse.Withheld` marks it. Bedrock has no tool choice that forbids a call. Anthropic has one, but a changed choice [drops the cached messages](https://platform.claude.com/docs/en/build-with-claude/prompt-caching#what-invalidates-the-cache). So both bodies carry one line after the tool answers that tells the model to answer in words, `ModelPrompt.ANSWER_WITHOUT_TOOLS`, and the phone never runs a tool the model calls anyway. On 2026-12-18, before that line existed, Haiku 4.5 called `connect_adapter` in such a round.

	When the model calls a tool in such a round and says nothing, `ModelAndTools` asks once more with `ToolUse.Undeclared`, a request that declares no tools. It tells the earlier tool rounds as text in the same roles: the call as assistant text, such as `(called read_freeze_frame)`, and the result as user text, such as `(read_freeze_frame returned) No freeze frame.` It misses the cache, because the tools come first in the cached prefix. When the model spoke before the call, its words stand and the call is dropped. Both cases log `model_tool_refused`. Until 2026-12-21 every such round declared no tools and missed the cache. The cache numbers of a withheld round have not been read on a live call yet.

	Each request that answers the user ends with one line that says how long the answer is. `ReplyLength` picks it from the conversation alone: `Short`, `Told` after a tool or the app answered or the user showed a photo, or `Full` when the user asked for more or said yes to Otto's offer to tell more. The app never cuts an answer short. Some answers get no such line, because the app has already told Otto what to say: a turn the app starts, a save that the app read back to the user, a tool that still runs in the background, and a claim that the app corrected.
5. Text to speech keeps one Cartesia socket for the call. An answer in one tone is one Cartesia context, so Sonic reads each sentence as the next part of the same speech. Until 2026-12-22 each sentence was its own context, and the voice started over at every full stop.

	- `ReplySentences` turns the reply into `SpeechRun`s. A run holds the sentences that share one tone. A sentence goes into its run when it is whole, so `ToneGuard` can read all of it for a danger before any of it is said. The start of a tool call ends a sentence too. So the user hears "Let me check." while the model still writes the call, which takes about 0.3 to 0.8 s by estimate.
	- `CartesiaTextToSpeech` sends each sentence with `continue: true` and a flush after it. An empty piece with `continue: false` closes the context. The first sentence goes with `max_buffer_delay_ms` of 0, `SonicWire.FIRST_PIECE_BUFFER_MS`, so Sonic starts on it at once. Each later sentence goes with 200 and a space in front of it, because Cartesia joins the pieces exactly as they are written.
	- Cartesia answers each flush with `flush_done` after that sentence's sound, so the phone knows which sentences the user has heard. A first sentence with no buffer brings a second `flush_done` right behind the first. So the phone counts the end of a sentence only when sound has come since the last end.
	- Never send part of a sentence. From 2026-12-18 to 2026-12-23 the first 4 words went ahead of the rest. A check on the real service on 2026-12-23 showed that Sonic speaks such words as an utterance of their own: it left 440 ms of silence in "Yeah, that's the gas" and "cap." The same sentence sent whole had no silence there. Waiting for the whole sentence starts the voice about 0.07 s later by estimate, and later than that on [Kevin's calls](notes/reply-delay.md#three-calls-on-2026-12-23).
	- A clause that makes a claim, such as "your adapter's connected", waits until the app backs it. See [live data in a call](architecture.md#live-data-in-a-call).
	- A run closes when the answer ends, when the tone changes, and when no new sentence comes for 500 ms, because Cartesia drops a context 1 second after its last audio. The rest of the answer opens a new run. A sentence that the model had only begun goes into that run whole.
	- An interruption cancels the context. A hold or a switch to chat only ends it at the next sentence end.

	Otto speaks in Cartesia's Wade voice at 1.5 times normal speed, the fastest that Sonic allows. Kevin picked Wade on 2026-12-18, after he found Carl too upbeat and Rashad too lazy, and raised him from 1.1 to 1.5 times the same day. On 2026-12-22 he heard nine samples and picked the livelier Wade: the same voice and speed, with an emotion that fits each answer, a short laugh now and then, and the odd "uh" or "oh, yeah".

	`SonicVoice` in `shared/cartesia` is the one table of the voice id and of each tone's emotion and speed. `Guessing` and `Slower` send no emotion, and `Slower` drops the speed to 1.0. An answer in the `Laughing` tone opens with Sonic's `[laughter]`. Only the Sonic request holds that mark, so it never reaches the screen or the history. See the tone row of [the voice module layout](architecture.md#voice-module-layout-checkpoint-2).

What stays the same:

- Consults and feedback still go through the backend.

What changes:

- The fixed clips, such as the pickup, the acknowledgements, and the fillers, are in Sonic's Wade voice, in `androidApp/src/main/assets/fixed_clips`, so the voice does not change between a clip and a reply. They say the lines in `fixed_clips/lines.json`. A kind with no rendered clip falls back: Otto speaks the pickup and the introduction through Sonic, and the other clips play placeholder tones. See [render the Sonic clips](#render-the-sonic-clips).

- The backend counts no voice turn on this path, because no turn passes through it. The [limits](#limits) below apply instead.

## When Anthropic is away

Each call has a stand-in for the times when Anthropic turns a request down, fails, or stays silent: Claude Haiku 4.5 on Amazon Bedrock, which answered every call until 2026-12-23. `ModelWithStandIn` in `shared/voice` holds the rule, and `AnthropicAway` in `shared/anthropic` says which failures count.

| What happened | `why` in the log | The stand-in answers |
| --- | --- | --- |
| The backend gave no Anthropic token. | `no_token` | The rest of the call |
| Anthropic turned the request down with HTTP 400 to 499, such as when the month's spend limit is used up. | `status_` and the number | The rest of the call |
| Anthropic sent no word and no tool call within 3 seconds. | `slow` | The rest of the call |
| Anthropic answered with another status, such as 500 or 529. | `status_` and the number | This reply |
| Anthropic sent an error before the reply began. | The error's type, such as `overloaded_error` | This reply |
| The model refused and said nothing. | `refusal` | This reply |
| The connection broke, or the answer could not be read, before the reply began. | `broken` | This reply |

- The stand-in gets the same question, brief, and tools, and the user hears the same voice. Only the wait is longer, by at most 3 seconds.
- The stand-in keeps the rest of the call only once it has worked itself. If it fails too, the next reply asks Anthropic again.
- Once Anthropic's reply has begun, nobody else is asked, because the user may have heard part of it. A failure then costs the turn, as with any vendor.
- The warm-up of a call follows the same table: Anthropic's host has 3 seconds to answer. They start when the phone holds its token, because a slow token says nothing about Anthropic. Without this limit, a network that drops the packets to Anthropic would hold up the whole call.
- [The cache primer](#warm-connections) asks the model that holds the call. When it fails, nobody else is asked, because that costs the call nothing.
- A refusal that is about the user, such as [the daily talk limit](#limits), is no failure of Anthropic, and it ends the call as before.
- Each reply that turns to the stand-in writes a `model_stand_in` line to [the call's log](#read-a-calls-log). The next call asks Anthropic first again.

## Otto's voices

Otto has a place for two voices. The standard voice is Wade. The Singaporean voice is Darren, which Kevin picked on 2026-12-22 at 1.5x speed. His fixed clips must be in the app before it ships, and `FixedClipsAssetsTest` fails until they are.

| Part | Where it lives |
| --- | --- |
| The voices, and the regions that start on each one | `OttoVoice` in `shared/voice` |
| The user's pick, and the voice to speak in | `VoiceSetting` in `shared/voice` |
| Each voice's Cartesia id and pace | `SonicSpeaker` in `shared/cartesia` |
| The standard voice's clips | `fixed_clips` |
| Another voice's clips, with their own `manifest.json` | `fixed_clips/<key>`, such as `fixed_clips/singaporean` |

- A voice is ready when its id in `SonicSpeaker` is not empty. Settings shows **Otto's voice** only when two voices are ready.
- The user's pick wins. With no pick, a phone in Singapore starts on the Singaporean voice, and every other phone starts on Wade. Android reads the region of the phone's locale and the country of its SIM, because many phones in Singapore are set to English (United States). The iPhone reads only its region setting.
- A pick or a region whose voice is not ready falls back to Wade. The saved pick stays.
- A change in a call is heard from the next piece of speech that Otto starts. Otto says one answer as one piece, unless its tone changes, and a piece keeps the voice that it started in. The clips follow when the new voice's set is decoded.
- Every tone but Slower uses the voice's own pace, because Kevin tuned the 1.5 for Wade. Slower stays at 1.0. The emotions come from the `SonicVoice` table for every voice.
- `lines.json` is the same for every voice.

### Fill the Singaporean slot

1. In `SonicSpeaker.kt`, set `SINGAPOREAN_VOICE` to the Cartesia voice id and `SINGAPOREAN_PACE` to its speed.
2. Plan the clips. The dry run spends nothing and prints the estimated cost.

	```sh
	python tools/fixed_clips/render_fixed_clips.py --voice singaporean --dry-run
	```

3. Get Kevin's approval of that cost, then render the clips.

	```sh
	python tools/fixed_clips/render_fixed_clips.py --voice singaporean --confirm-spend
	```

4. Add a sentence to `docs/play/whats-new/`, because users can now see the setting.
5. Commit the id, the pace, and the files in `fixed_clips/singaporean` in one pull request. `FixedClipsAssetsTest` fails while a ready voice lacks a clip, or has one at another pace.

## The memory distil

After a call, while no other call runs, `BedrockCallDistiller` in `shared/bedrock` sends the call's text to Claude Haiku 4.5 on Bedrock, the model of [the stand-in](#when-anthropic-is-away), with the same Bedrock key, to pick what Otto remembers. Kevin moved only the calls to Haiku 5.5. It sends one request to the non-streaming Converse API, `/model/<profile>/converse`, and forces the `remember_call` tool, so the answer comes back as that tool's input. `DistilRequest` holds the prompt and the 16,000-character transcript cap. `DistilAnswer` holds the answer's schema and its parser, so it is the one place that defines the answer.

- The distil asks `BackendVoiceKeys` for its key, as a call does, so right after a call it reuses the call's key. When the backend refuses a key, such as after the day's talk minutes, the distil returns `Retry`, and the call waits to be distilled.
- No server counts distils. The key is the guard. The backend hands one out only while the day's talk minutes last, and at most 48 times a day. Each key lasts 10 minutes and can call only Haiku 4.5.
- A distil is a request of about 1,500 to 8,000 input tokens and at most 800 output tokens, so it costs from about $0.003 to about $0.013, estimated at the prices in `tools/gates/prices.py`. It logs its tokens in a `distil answered` line.
- A build with no `OTTO_BACKEND_URL` has no Bedrock key, so its calls wait to be distilled.
- When Otto discussed a trouble code and named its likely causes, the answer also holds a `diagnosis`: the codes, and up to 5 `RepairKind` wire names in Otto's order. `DistilAnswer` drops an unknown kind and a code that is not a trouble code, and leaves the diagnosis out when no code or no kind is left. The prompt lists the wire names from `RepairKind` in `shared/model`. The diagnosis adds about 550 input tokens and 40 output tokens, so about $0.0008, to each distil. This is an estimate from the characters added.
- `DistillJob` saves the memory first. Then, for a call on a garage car, it hands the diagnosis to the `DiagnosisBook` port. `GarageDiagnosisBook` saves it on the car as an open `Diagnosis`, with the call's start time and the car's current odometer reading. A new diagnosis replaces the car's open one for the same codes, and a car keeps its newest 20. A failed save is logged as `diagnosis not saved from distil` and does not undo the memory.
- Each playbook cause in `shared/garage` names its `RepairKind`s. The tool answer that Otto reads prints only the cause's text, so the kinds do not change what the model sees in a call.

## Warm connections

The laptop bench on 2026-12-18 showed that a cold model request costs 380 to 670 ms before the first text, and a warm one costs 245 ms for Gemma. So the phone keeps the model's connection open and warm. The prompt cache is about cost more than speed: in 39 recorded calls, Haiku 4.5's first chunk took a median 566 ms both with the cached prompt and without it. See [where a reply's delay goes](notes/reply-delay.md).

- Each app has one HTTP client for every model request: `ottoHttpClient` on Android, which `VendorWiring` keeps and which uses OkHttp's shared pool and HTTP/2, and `FoundationHttp` on the iPhone, which keeps one `URLSession` for requests. OkHttp keeps an idle connection for 5 minutes.
- Requests to Anthropic go out in gzip, at about 12 KB instead of 40 KB, and ask for an uncompressed reply. Bedrock does not read gzip, so its requests stay plain. Each model's adapter picks this with `BodyPacking` in `shared/voice`. On Android, `ottoHttpClient` also sends small packets at once. See [requests that make the trip once](notes/reply-delay.md#requests-that-make-the-trip-once).
- When the Home screen shows, and at most once in 30 seconds, `HomeWarmUp` asks `GET /voice_tokens` whether the next keys will hold an Anthropic token, and sends a `HEAD` to Anthropic's host. When they will not, it sends one to the Bedrock host of the region that the answer names. It takes no key, because all installs share [500 keys a day](#limits). Until the user agrees to the AI services, it asks the backend but leaves both hosts alone. Both apps run this warm-up.
- At call start, the phone fetches its keys, which takes about 0.2 s. Then it warms the model again, opens the speech to text socket for the first turn, and opens the Sonic socket for the call. The 1.6 s ring and the recorded greeting play meanwhile. A call that opens with a typed question has neither, so its first answer waits for the keys.
- Then, while the greeting plays, `ModelPrimer` in `shared/voice` sends one request that fills the model's prompt cache, so the user's first turn reads it, about 0.05 s sooner with Haiku 4.5. The request holds the brief and the tools exactly as the first turn sends them, the message "Hi", and a limit of 1 token. The phone drops the answer. A failure costs the call nothing, and the first turn fills the cache itself, as before. A call that opens with a typed question skips it, because that question fills the cache. It adds about $0.0001 to a call, and about $0.0013 to a call in which the user says nothing. With the stand-in, those are $0.0008 and $0.0095. All four are estimates from the token counts and the prices in `tools/gates/prices.py`.
- When the user starts a turn 30 seconds or more after the last turn, `ModelRewarm` in `shared/voice` warms the model and text to speech again while the user talks. This covers a hold, a mute, or a long pause, after which the server may have closed the idle connection. For Cartesia, the warm-up opens a new Sonic socket if the old one closed. The log line is `model_rewarm quiet_ms=… ms=…`.
- Cartesia's sockets are WebSockets, so they do not share the HTTP connection. Speech to text opens the next turn's socket as soon as a turn ends. Android pings both sockets every 20 seconds.

## Limits

Kevin approved these limits on 2026-12-18 for the first testers of direct voice. They apply to every direct voice call. He picked the two limits for a call that is muted or in chat only on 2026-12-22.

| Limit | Default | Where it lives | How Kevin changes it |
| --- | --- | --- | --- |
| Talk minutes for each install each UTC day | 30 | `DAILY_TALK_MINUTES` on the backend | `gh variable set DAILY_TALK_MINUTES --repo kevinmyo-code/carwiz --body 45`, then run **Deploy backend**. Delete the variable to go back to 30. |
| Estimated spend for each install each UTC month | $3.00 | `MONTHLY_SPEND_CAP_CENTS` on the backend, in cents. See [the monthly spend cap](../backend/README.md#the-monthly-spend-cap). | `gh variable set MONTHLY_SPEND_CAP_CENTS --repo kevinmyo-code/carwiz --body 1000`, then run **Deploy backend**. Delete the variable to go back to 300. |
| Quiet before "Still there?" | 30 s | `CallLimits.STILL_THERE_AFTER` in `shared/voice` | A code change and a new build. |
| Quiet before Otto says goodbye and hangs up | 60 s in all | `CallLimits.HANG_UP_AFTER` | A code change and a new build. |
| Quiet before "Still there?", muted or in chat only | 4 min | `CallLimits.MIC_OFF_STILL_THERE_AFTER` | A code change and a new build. |
| Quiet before Otto says goodbye and hangs up, muted or in chat only | 5 min in all | `CallLimits.MIC_OFF_HANG_UP_AFTER` | A code change and a new build. |
| Longest call | 15 min | `CallLimits.LONGEST_CALL` | A code change and a new build. |
| Spoken driving alerts for each install each UTC day | 30 | `TurnCap::ALERT_DAILY_LIMIT` on the backend | A code change and a deploy. |
| Key requests for each install each UTC day | 48 | `TurnCap::VOICE_KEY_DAILY_LIMIT` on the backend | A code change and a deploy. It is a backstop for a phone that never reports its talk. |
| Key requests for all installs together each UTC day | 500 | `VoiceKeyDay::LIMIT` on the backend | A code change and a deploy. It is a backstop for installs signed up only to get more keys. Opening the app takes no key. Its count lives in `voice_key_days`, so deleting an install does not lower it, and a key counts only once it is minted. |
| Key requests from one address each hour | 120 | `VoiceTokensController::REQUESTS_PER_HOUR` on the backend | A code change and a deploy. IPv6 counts by its `/64`. A live call asks 12 an hour. |
| Sign-ups from one address each hour | 10 | `InstallsController::SIGN_UPS_PER_HOUR` on the backend | A code change and a deploy. IPv6 counts by its `/64`. |
| New installs that have not passed the [app check](app-check.md) | Not refused | `APP_CHECK_ENFORCED_FROM` on the backend | See [refuse phones that have not passed](app-check.md#refuse-phones-that-have-not-passed). |

### Talk minutes

- Talk is the time that the user or Otto speaks, not the time that the line is open. Every 32 ms, the phone counts the time since its last check when the user is in a turn or Otto's audio is playing. Otto's voice counts while the user is muted, too. The two never count twice.
- Otto's spoken driving alerts are not talk. They have their own cap of 30 alert turns a day, by Kevin's ruling in #53. See [alerts in a call](architecture.md#alerts-in-a-call).
- The phone posts the call's running total to `POST /voice_talk` every 30 seconds of talk and when the call ends. The backend keeps the largest total that it has seen for each call, so a lost report is made up by the next one and a repeated report counts once.
- Once the day's talk reaches the limit, `POST /voice_tokens` refuses new keys with `429`, `why: talk_limit`, and `resets_at`, the next midnight UTC. The phone uses its keys for 5 minutes before it asks again, and that request still gets the held keys. So a phone can talk for up to about 5 minutes past the limit, and the next request for a key after that ends the call.
- A refusal ends the call with two fixed clips: "Sorry, you've used today's testing minutes." and the reset time in the phone's own zone, such as "They reset at 4 PM." Midnight UTC is 4 PM in California in winter. The reset is always midnight UTC, so the phone needs 24 clips, one for each hour, and no vendor. Where midnight UTC is not on the hour, such as in India, the phone says only the first clip.
- An install that reaches [the monthly spend cap](../backend/README.md#the-monthly-spend-cap) gets `429` with `why: spend_limit`. The call ends with one fixed clip, "Sorry, you're out of talk time until next month. Call me back then." Otto names no hour, because the cap resets at the start of the next UTC month.

### Idle and long calls

- `CallGuard` checks the call every 32 ms on the call's own clock, so it also works while the microphone sends no audio. A call is quiet when the user is not in a turn and Otto is neither playing audio nor working on an answer. Silero decides when the user is in a turn, on both phones.
- After 30 seconds of quiet, Otto says "Still there?". The model hears that he asked. If the user speaks or types, the count starts again. After 30 more seconds of quiet, he says "I'll let you go. Call me back anytime." and hangs up.
- A call that is muted or in chat only gets more time, because the user may be reading an answer, typing, or checking something on the car. Otto asks after 4 minutes of quiet and hangs up after 5. In chat only, both lines are text. Until 2026-12-22 such a call never ended by itself.
- A call on hold never hangs up. The quiet count starts again when the user mutes, unmutes, or changes the audio mode to or from chat only, and when a hold ends.
- After 15 minutes, Otto waits for the first quiet moment that is not on hold, says "That's as long as a call can run for now, so I'll let you go. Call me back if you need more.", and hangs up.

### The new clips

The new lines are in `lines.json`: one each for `StillThere`, `IdleGoodbye`, `WrapUp`, and `OutOfMinutes`, and 24 `ResetTime` lines, one for each hour. They were rendered on 2026-12-18 for about $0.02.

Two more lines came on 2026-12-23: `OutOfMonth` for [the monthly cap](#talk-minutes), and `CannotTalk` for [an account that runs out](#when-an-account-runs-out). Kevin approved the words, and both were rendered in both voices on 2026-12-24 for about $0.02.

### Render the Sonic clips

The direct path's clips are in Cartesia's Wade voice, at the speed and emotion `SonicVoice` gives each tone. Render them on the laptop, with `CARTESIA_API_KEY` in the environment or in `local.properties`:

```sh
python tools/fixed_clips/render_fixed_clips.py --dry-run
python tools/fixed_clips/render_fixed_clips.py --confirm-spend
```

The set holds 76 clips in each voice. On 2026-12-23, 40 of Wade's were rendered again for about $0.04, because their words, their tones, or their number of takes had changed. The same day, 7 new quick sounds were rendered in both voices, two takes each, for $0.034. Every paid run needs Kevin's approval of its estimated cost first, and `--confirm-spend` records that he gave it.

A line in `lines.json` can have `leads_into`, such as "So," with "probably not." The script then sends the whole sentence and keeps the sound before the first pause, because a word spoken alone falls like the end of a sentence.

The dry run lists the stale clips and their cost, and the cost if every clip needs every retry. The default cap is $0.40. A change to the voice, the model, or a tone's speed or emotion in `shared/cartesia` makes the clips stale, and the next run renders them again. The script needs `ffmpeg` on the PATH, because it saves each clip as 64 kbps AAC-LC in an M4A, which both phones decode natively. It cuts the encoder's 1,024 samples of priming out of the clip's leading silence, so a decoder that keeps the priming plays the same lead-in as before. It decodes each file back once and refuses one that comes out short or garbled. Commit the M4A files and `manifest.json` in `fixed_clips`. `FixedClipsAssetsTest` fails if a clip is missing.

## When an account runs out

On 2026-12-18 the Cartesia account ran out of credits mid-call. Every turn failed, and Otto apologised on each one. Now a refusal that means the account itself cannot serve calls ends the call at once, with no apology. Otto says one fixed clip, "Sorry, I can't talk right now. Try me again in a little while." The clip plays from the phone's own files, so it needs no vendor. The call screen on both apps shows "Otto can't talk right now" with the screen line from the table. A user cannot fix a vendor's account, so neither the clip nor the screen names a vendor or its credits. The voice log names both.

Anthropic's row ends no call. When its account is out of credit, or its workspace is at the monthly limit, [the stand-in](#when-anthropic-is-away) takes the call, and the user notices nothing. The Bedrock rows end a call only while the stand-in answers.

| Vendor | Refusal | Stop | Screen line |
| --- | --- | --- | --- |
| Cartesia | HTTP 402, `quota_exceeded`, "ran out of credits", "credits limit reached", or "credits but you have" | `CartesiaCredits` | "Try again in a little while." |
| Bedrock | HTTP 402 | `BedrockCredits` | "Try again in a little while." |
| Bedrock | A service quota, or a daily token limit such as "Too many tokens per day" | `BedrockQuota` | "Try again in a little while." |
| Bedrock | HTTP 403 or `accessDeniedException` | `BedrockAccess` | "Try again in a little while." |
| Anthropic | HTTP 402, HTTP 400 with "credit balance is too low" or "API usage limits", or HTTP 429 with `enforced_spend_limit_reached` | `AnthropicCredits` | None, because the call goes on |
| Otto's backend | HTTP 403 with `why: app_check`, again after a new proof | `AppUnconfirmed` | "Otto couldn't confirm that this copy of the app is genuine. Check your connection, update Otto, and try again." |

`CartesiaAccount` in `shared/cartesia` and `BedrockAccount` in `shared/bedrock` read the refusal and throw `AccountRefused` with an `AccountStop` from `shared/voice`. A call part or a warm-up that fails this way ends the call, as `DailyLimitReached` does, and `OttoCall.stop` holds the reason for the screens. Any other failure, such as a timeout, a closed socket, or throttling that clears, still costs only its turn and an apology. `AppUnconfirmed` is not about a vendor's account. `BackendVoiceKeys` in `shared/backend` throws it when the backend refuses the phone's [app check](app-check.md), which it does only once Kevin turns that on. A check that a passing trouble cut short costs only its turn.

A Cartesia 401 or 403 stays a passing failure. The phone's Cartesia token comes from the backend, so a 401 there means the token, not the account. When the backend's own Cartesia key is refused, `POST /voice_tokens` fails, and the call fails at its warm-up with `BackendRefused`.

The voice log gets `call_stopped` with the account and the reason, such as `call_stopped account=cartesia reason=credits`, and then `goodbye why=cannot_talk`. For Anthropic it gets the `model_stand_in` line instead. Once the account has credits or access again, the same build works with no reinstall.

### How Kevin hears about it

Users see no vendor's name, so the phone tells the backend, and the backend opens a GitHub issue that says which account stopped and where to top it up. [The email](../backend/README.md#send-the-email) about each issue is off for now. Each kind of stop opens at most one issue a day, for all phones together. See [account stops](../backend/README.md#account-stops).

The phone reports a stop through the `AccountWatch` port of `shared/voice` in three cases:

- The account ends a call. `CallCoordinator` reports it before Otto says goodbye.
- Anthropic refuses because of money. `AnthropicAccount` in `shared/anthropic` reads the refusal, `ModelAway` carries the stop, and `ModelWithStandIn` reports it once in a call.
- Bedrock refuses [the notes after a call](#the-memory-distil) because of the account. The notes fail as before, and `BedrockCallDistiller` reports it.

`BackendAccountStops` in `shared/backend` posts the service and the reason to `POST /account_stops`, and nothing about the user, the car, or the call. `DirectVoice` builds one for both apps, on the scope that outlives calls, so hanging up does not lose a report. It never sends `AppUnconfirmed`, because that is no vendor's account. A report that fails leaves an `account_stop report failed` or `account_stop report refused` line in the app's log, and the next stop tries again.

## Set it up

Kevin does these steps once. Never put a key in the repository, in a chat, or in a log.

### Cartesia

1. Make a Cartesia account at <https://play.cartesia.ai>, on a plan with credits for Ink-2 and Sonic 3.6.
2. Make an API key at <https://play.cartesia.ai/keys>.
3. Save it as a GitHub secret. The command asks for the value.

	```sh
	gh secret set CARTESIA_API_KEY --repo kevinmyo-code/carwiz
	```

### Retire the Google Cloud setup

The backend stopped minting Vertex AI and Gemini Live tokens on 2026-12-21, because no app read them and each one could call Vertex AI on Kevin's project. The deploy no longer passes the Google secrets. Kevin can remove them and cut off the minter. These commands delete things, so run them only when nothing else uses the project.

```sh
gh secret delete GOOGLE_TOKEN_MINTER_KEY --repo kevinmyo-code/carwiz
gh variable delete VERTEX_PROJECT --repo kevinmyo-code/carwiz
gh variable delete VERTEX_CALLER_SERVICE_ACCOUNT --repo kevinmyo-code/carwiz
gh variable delete VERTEX_REGION --repo kevinmyo-code/carwiz
gcloud iam service-accounts keys list --iam-account=otto-token-minter@<project id>.iam.gserviceaccount.com
gcloud iam service-accounts keys disable <key id> --iam-account=otto-token-minter@<project id>.iam.gserviceaccount.com
```

A variable that was never set makes its delete fail, which is harmless.

### Amazon Bedrock

Every call needs this section, although Anthropic answers first, because the backend hands out no keys without [the stand-in's](#when-anthropic-is-away). Without the two Bedrock secrets, `POST /voice_tokens` answers `503`, and every call fails at its warm-up.

`infra/direct-voice.yaml` makes the IAM user `otto-voice-keys` with the least-privilege policy, its access key, kept in Secrets Manager as `otto/voice-keys`, and the budget `otto-bedrock-monthly`, $10 a month before credits, with email alerts at 50%, 80%, and 100%. AWS bills each Claude model as a service of its own, such as `Claude Haiku 4.5 (Amazon Bedrock Edition)`, so the budget's filter names every model that the template allows. `repo_check.py` fails when one is missing. The key that the backend makes carries this user's permissions, so a phone can call Claude Haiku 4.5 on Bedrock and nothing else there. The secret costs about $0.40 a month.

`BedrockShortTermKey` signs a call to the `bedrock` service, the way `aws-bedrock-token-generator` does, so the same key works on `bedrock-runtime` and on `bedrock-mantle`. The IAM policy decides what it may call.

1. In the Bedrock console, switch to **US East (Ohio)**, `us-east-2`. Open the model catalog and check that **Claude Haiku 4.5** is available. The account must have run an Anthropic model once, which Kevin's laptop did on 2026-12-18.
2. Deploy the template from the laptop. Use the email that should get the budget alerts, then open the confirmation link that AWS sends to it.

	```sh
	aws cloudformation deploy --profile carwiz --region us-east-2 \
	  --stack-name otto-direct-voice --template-file infra/direct-voice.yaml \
	  --capabilities CAPABILITY_NAMED_IAM \
	  --parameter-overrides AlertEmail=<your email>
	```

	Run the same command again after each change to the template. A day after a call, check that the budget's spend matches the Bedrock and Claude lines under **Bills** in the Billing console.

3. Copy the access key into GitHub secrets. The values go from AWS to GitHub through a pipe and are never shown.

	```sh
	secret=$(aws secretsmanager get-secret-value --profile carwiz --region us-east-2 --secret-id otto/voice-keys --query SecretString --output text)
	echo "$secret" | jq -r .BEDROCK_TOKEN_ACCESS_KEY_ID | gh secret set BEDROCK_TOKEN_ACCESS_KEY_ID --repo kevinmyo-code/carwiz
	echo "$secret" | jq -r .BEDROCK_TOKEN_SECRET_ACCESS_KEY | gh secret set BEDROCK_TOKEN_SECRET_ACCESS_KEY --repo kevinmyo-code/carwiz
	unset secret
	```

#### Move a stack that still allows Gemma

A stack deployed before the switch to Haiku lets the key call only Gemma on `bedrock-mantle`. Until you update the stack, every call fails with `403`. The new template replaces the policy `otto-voice-keys-gemma` with `otto-voice-keys-haiku`, which has these two statements, and drops the `ModelId` and `LimitToModel` parameters.

| Statement | Action | Resource | Condition |
| --- | --- | --- | --- |
| `UseShortTermKeys` | `bedrock:CallWithBearerToken` | `*` | `bedrock:bearerTokenType` equals `SHORT_TERM` |
| `RunHaiku` | `bedrock:InvokeModel`, `bedrock:InvokeModelWithResponseStream` | `arn:aws:bedrock:us-east-2:<account>:inference-profile/us.anthropic.claude-haiku-4-5-20251001-v1:0` and `arn:aws:bedrock:*::foundation-model/anthropic.claude-haiku-4-5-20251001-v1:0` | None |

The foundation model ARN names every region, because the `us.` profile sends a request to `us-east-1`, `us-east-2`, or `us-west-2`.

To update the stack in the console:

1. Open **CloudFormation** in `us-east-2`, and select the stack `otto-direct-voice`.
2. Choose **Update**, then **Replace existing template**, and upload `infra/direct-voice.yaml`.
3. Keep `AlertEmail` and `MonthlyBedrockBudgetUsd` as they are.
4. On the last page, tick the box that allows IAM resources with custom names, and choose **Submit**.

The update keeps the IAM user `otto-voice-keys` and its access key, so the GitHub secrets stay valid. To update from the laptop instead, run the `aws cloudformation deploy` command in step 2 again.

### Claude Haiku 5.5 on Anthropic

Kevin chose Claude Haiku 5.5, straight from Anthropic, as the call's model on 2026-12-23. Without this section, every call runs on [the stand-in](#when-anthropic-is-away). An app from before that day ignores the Anthropic token and stays on Haiku 4.5.

The phone calls Anthropic itself, so it needs a key that ends soon. The backend gets one through Anthropic's [Workload Identity Federation](https://platform.claude.com/docs/en/manage-claude/workload-identity-federation). The backend holds a private key, and Anthropic holds the public half. For each `POST /voice_tokens`, the backend signs a short note and trades it for a token that lasts 10 minutes. The token can make model requests in one workspace, and nothing else. When Anthropic refuses, the answer has no Anthropic token, and the call uses the stand-in.

You need the admin role in the Anthropic organization. Run the commands in Git Bash, at the root of the repository.

1. Open the [organization settings](https://platform.claude.com/settings/organization). An individual account must set up an organization there first. Copy the organization ID.
2. Make a [workspace](https://platform.claude.com/settings/workspaces) for the phones alone, such as `otto-phones`. Under [spend limits](https://platform.claude.com/spending/spend-limits), give it a monthly limit. At the limit, calls go on with Haiku 4.5.
3. Under [rate limits](https://platform.claude.com/spending/rate-limits), pick that workspace. Set every group of models except Claude Haiku 5.5 to 0, and batch requests and web search too. Each has its own **Edit** button. Then nobody can use a token from a phone on something that costs more.
4. Make the key. The command prints the values for steps 5 and 6.

	```sh
	python tools/setup/anthropic_sign_in.py make ../otto-phone.pem
	```

5. Open [workload identity](https://platform.claude.com/keys/workload-identity) and choose **Register issuer**. Enter the printed name and issuer URL. As the source of the keys, choose **Inline keys** and paste the printed key set, because `otto.kevinwin.dev` serves no keys. Leave single-use tokens on and the maximum lifetime at 1 hour.
6. Choose **Connect workload**, then **Registered issuer**, and pick `otto-server`. Enter the printed subject, and use it as the rule's name too. Let the rule work in the workspace of step 2 alone, because the backend names no workspace. Under **Advanced options**, enter the printed scope in place of `workspace:developer`, which the Console fills in and which can do more. Set the printed token lifetime, and leave the audience empty. Then make a new service account for the rule, such as `otto-phone`, and apply.
7. Copy the ID of the new rule, which starts with `fdrl_`, and save the key.

	```sh
	python tools/setup/anthropic_sign_in.py save ../otto-phone.pem --organization <organization id> --rule <rule id>
	```

	The command first signs in with the key and asks for the model, which costs nothing. Then it saves the GitHub secret `ANTHROPIC_PHONE_SIGN_IN` and deletes the key file. If Anthropic refuses, the [sign-in history](https://platform.claude.com/keys/workload-identity?tab=history) says why. One reason is that the new [service account](https://platform.claude.com/keys/service-accounts) is not in the workspace yet.

8. Run the **Deploy backend** workflow.

After the deploy, `GET /voice_tokens` answers with `anthropic.ready`. An `anthropic_token outcome=refused` line in the backend's log means that Anthropic gave no token, and its `why` says the reason.

To replace the key, run `make` again, put the new key set into the issuer `otto-server` in the Console, run `save` with the same IDs, and deploy. Until the deploy ends, calls use Haiku 4.5. To stop at once, archive the rule in the Console. The tokens that phones hold then end within 10 minutes.

### The deeper look on Anthropic

The backend runs [a deeper look](architecture.md#a-deeper-look-on-claude-opus) on Claude Opus 5.6 with an Anthropic API key that only the backend holds. A phone's Bedrock key cannot call Opus, so a phone cannot get around the backend's cap of 3 consults a day. Calls work without the Anthropic key, but every consult then fails, and Otto says so.

1. In the [Anthropic Console](https://platform.claude.com), make a workspace for the consult alone, and give it a monthly spend limit. The limit then stops the consult and nothing else.
2. Make an API key in that workspace.
3. Save it as a GitHub secret. The command asks for the value.

	```sh
	gh secret set ANTHROPIC_CONSULT_API_KEY --repo kevinmyo-code/carwiz
	```

4. Run the **Deploy backend** workflow.

After a consult, the backend's log holds an `anthropic_consult` line with `status=200`. A `consult` line with `outcome=failed` says in `failed` what went wrong. See [consults](../backend/README.md#consults).

#### Remove the old Gemini key

`gemini-4-neon` stood in for Claude until 2026-12-24. Nothing in the repository reads the key now. Once a release without it is live and a consult has answered, delete the secret, and delete the key itself in Google AI Studio if nothing else uses it.

```sh
gh secret delete GEMINI_API_KEY --repo kevinmyo-code/carwiz
```

#### Remove the old Bedrock consult key

The consult ran on Amazon Bedrock before, with an access key of its own. Nothing reads that key now. These commands delete the two GitHub secrets that held it.

```sh
gh secret delete BEDROCK_CONSULT_ACCESS_KEY_ID --repo kevinmyo-code/carwiz
gh secret delete BEDROCK_CONSULT_SECRET_ACCESS_KEY --repo kevinmyo-code/carwiz
```

A secret that was never set makes its delete fail, which is harmless. Then deploy the template again, with the command in step 2 of [Amazon Bedrock](#amazon-bedrock). The update deletes the IAM user `otto-consult`, its access key, and the AWS secret `otto/consult-key`, because the template no longer names them.

### Deploy it

1. Run the **Deploy backend** workflow. The direct voice secrets are optional for the deploy, so a deploy without them still works. `POST /voice_tokens` needs `CARTESIA_API_KEY`, `BEDROCK_TOKEN_ACCESS_KEY_ID`, and `BEDROCK_TOKEN_SECRET_ACCESS_KEY`. Without them, it answers `503` with the names of the missing ones. Without `ANTHROPIC_PHONE_SIGN_IN`, every call runs on the stand-in.
2. Install a build that has the change.
3. Make a call.

## Time it before the first call

`tools/bench/turn_end/run.py` compares Otto's end of turn with Cartesia's own turn detection, the `/stt/turns/websocket` socket, on the same Sonic-spoken clips. Some clips pause in the middle of the turn, so the report counts turns cut off before the last word as well as the time from the last word to the end of turn and to final text. Otto's side runs the app's Silero and Smart Turn in real time through `./gradlew :androidApp:replayTurnEnds`, fed with Ink's partials. `--profiles` picks Cartesia's turn settings: its defaults, its Responsive preset, or the highest thresholds it allows. Two rounds with one profile cost about $0.08 of Cartesia credits, each extra profile about $0.03, and the run needs Kevin's approval first.

```sh
pip install websockets
python tools/bench/turn_end/run.py --rounds 2 --profiles responsive fastest --confirm-spend
```

To check a change to Otto's turn detector for free, `--replay-only` replays Otto's side on the clips that the last paid run saved in `build/turn_end_bench`.

## Read a call's log

The voice log of a direct voice call starts with a line that names the vendors, the model's stand-in, and the [voice](#ottos-voices) that the call starts in:

```
voice vendors stt=ink-2 model=claude-haiku-5-5 model_route=anthropic stand_in=us.anthropic.claude-haiku-4-5-20251001-v1:0 stand_in_route=bedrock tts=sonic-3.6 route=direct voice=standard
```

These lines are new on this path:

| Line | Meaning |
| --- | --- |
| `anthropic_call model=… status=… first_chunk_ms=… first_text_ms=… total_ms=… server_ms=none prompt_tokens=… cached_tokens=… cache_write_tokens=… output_tokens=…` | One model request to Haiku 5.5 at Anthropic. The first message holds no text, so `first_text_ms` comes later than `first_chunk_ms`. `status` is `ok`, `cut` when the phone stopped the request, `failed`, or the HTTP status of a refusal. `prompt_tokens` counts every input token, cached or not. `cached_tokens` were read from the cache, and `cache_write_tokens` were written to it. |
| `bedrock_call model=… status=… … server_ms=… …` | One model request to the stand-in, Haiku 4.5 on Bedrock, with the same fields. `server_ms` is Bedrock's own count of the whole request, so `total_ms` minus `server_ms` is the time that the phone's connection took. Anthropic sends no such count. |
| `model_stand_in why=… for=<reply\|call>` | Anthropic was away, so the stand-in was asked for this reply or for the rest of the call. See [when Anthropic is away](#when-anthropic-is-away). |
| `model_prime ms=…`, `model_prime failed cause=…` | The call start filled the model's prompt cache, or could not. |
| `anthropic_prime model=… status=… cache_write_tokens=…`, `bedrock_prime …` | The request behind `model_prime`, with the same fields as `anthropic_call` or `bedrock_call`. The next call to that model should show its `cache_write_tokens` as `cached_tokens`. |
| `model_tool_refused tool=… round=…` | The model called a tool in a round that withheld tools. The phone did not run it. With no words in that round, the next model request is the same round asked again with no tools declared. |
| `model_rewarm quiet_ms=… ms=…`, `model_rewarm failed quiet_ms=… cause=…` | A turn started after 30 seconds or more of quiet, so the phone warmed the model's connection again. |
| `cartesia_open what=speech_to_text handshake_ms=…`, `cartesia_open what=text_to_speech handshake_ms=…` | A Cartesia socket opened. Android only. |
| `turn_over score=… silence_ms=… took_ms=…` | The user paused. `score` is how likely turn-1-mini thought it, from 0 to 1, that the turn was over, after 64 ms of quiet. `silence_ms` is the quiet before the pause was marked, and `took_ms` is how long the model took. No line means that turn-1-mini was not listening. |
| `turn_end_check score=… over_score=… took_ms=…` | Smart Turn said how likely it was that the turn was finished, as `score`. `over_score` is what turn-1-mini said to it. It is there only when turn-1-mini was asked, which takes a `score` of 0.5 or more and 1.5 s of speech. `took_ms` is the time from the question to Smart Turn's answer. |
| `end_of_turn reason=… after_last_word_ms=… silence_ms=…` | The turn ended. `silence_ms` is the quiet that the phone had heard by then, and `after_last_word_ms` is the time since the last word. The difference shows how far the phone was behind the microphone. Up to about 50 ms is normal, because the wait for the next window and turn-1-mini's last score are in it. In a log with no `silence_ms`, `after_last_word_ms` is only the quiet, so every time since the last word in that log is too short. |
| `stt_flush sent`, `stt_flush answered` | At a pause the phone asked Ink for the words so far, and Ink had sent them all. The time between the two belongs to Ink and the network. The guess on those words, `speculation start on_pause`, should come at about the same time as the answer. |
| `turn_listener_failed cause=…` | turn-1-mini failed, so the rest of the call runs on Silero and Smart Turn alone. |
| `still_there` | Otto asked "Still there?" after 30 seconds of quiet, or after 4 minutes when the call was muted or in chat only. |
| `barge_in off floor=…` | Two sounds over Otto were not the user, with less than 30 seconds of his talk between them. So speech over Otto no longer lowers or stops him. `floor` is how loud the microphone hears Otto, as a 16-bit peak. |
| `barge_in on floor=…` | Speech over Otto counts again. He talked for 30 seconds with no such sound. |
| `call_stopped account=<cartesia\|bedrock\|otto> reason=<credits\|quota\|access\|app_check>` | A vendor's account, or Otto's own app check, refused the call, so the call ended with the `cannot_talk` goodbye and no apology. See [when an account runs out](#when-an-account-runs-out). |
| `goodbye why=<idle\|long_call\|out_of_minutes\|daily_limit\|out_of_month\|cannot_talk> [reset_hour=<0-23\|none>]` | Otto ended the call with a goodbye. `reset_hour` comes only with `out_of_minutes`. It is the local hour that he named, or `none`. |
| `voice_talk report failed seconds=… why=…`, `voice_talk report refused seconds=… status=…` | A talk report did not reach the backend. The next report carries the call's whole total. |
| `alert_turn count failed why=…`, `alert_turn_limit reached, so alerts post as notifications until midnight UTC` | An alert turn's count did not reach the backend, or the day's alert cap is reached. See [alerts in a call](architecture.md#alerts-in-a-call). |
| `stt_warm replaced reason=closed` | The waiting speech to text socket had closed, so the turn opened a new one. |
| `tts_socket replaced reason=closed` | The text to speech socket had closed, so the next answer opened a new one. |
| `tts_context ended_early` | Cartesia ended an answer's context while the phone was still writing words into it, so the rest of the answer was not said. |
| `tts_first_text after_last_word_ms=…` | The reply's first text reached the text to speech, once per spoken turn. It is the whole first sentence. |
| `silence_cut ms=…` | The app left out the silence that Sonic started with, and `ms` is how long it would have played. The line comes just before that sound plays. No line means that nothing was cut, as behind a quick sound that still plays. |

The time from `end_of_turn` to `first_audio` is the reply delay. `stt_final` shows the speech to text part of it, and `model_request` and `model_first_token` show the model part. When a model round opens with a tool call, `model_first_token` marks the start of that call. A turn with no `stt_activity_end sent` line ended on the words that its last pause had already flushed. `tts_first_text` splits the rest. The time from `model_first_token` to `tts_first_text` is the wait for the first whole sentence, and the time from `tts_first_text` to `first_audio` is the voice's own. `first_audio` marks the first word when the `silence_cut` line right before it shows about 0.1 s. With a shorter cut or none, as right behind a quick sound, the rest of the silence still plays first. In a log from before that line existed, the first word came about 0.1 s after `first_audio`. `tools/evals/reply_latency.py` splits every turn of the uploaded calls this way. See [its readme](../tools/evals/README.md#see-where-each-replys-delay-goes).

# Direct voice

Direct voice is a test voice stack for faster replies. Kevin picked it on 2026-12-18. The phone calls each vendor itself, with keys that Otto's backend hands out, so no Rails relay sits in a voice turn.

| Step | Vendor | Model | Code |
| --- | --- | --- | --- |
| Speech to text | Cartesia | Ink-2, on the `/stt/websocket` socket | `CartesiaSpeechToText` in `shared/cartesia` |
| Language model | Amazon Bedrock, `us-east-2` | Gemma 4 31B, `google.gemma-4-31b`, on the `bedrock-mantle` chat completions route | `BedrockLanguageModel` in `shared/bedrock` |
| Text to speech | Cartesia | Sonic 3.6, on the `/tts/websocket` socket | `CartesiaTextToSpeech` in `shared/cartesia` |

The Gemini cascade stays the default. Direct voice runs only when the user turns on **Test voice: Bedrock Gemma + Cartesia** in Settings, on Android or the iPhone. The switch is off for a new install. It shows only in a build with an `OTTO_BACKEND_URL`. The app reads it when a call starts, so a change takes effect on the next call.

## How a call runs

1. At call start, the phone asks `POST /voice_tokens` for keys, with its install token. The backend answers with a Cartesia access token and a Bedrock short-term API key. Both last 10 minutes, so that the [talk limit](#limits) reaches a phone within minutes. See [direct voice keys](../backend/README.md#direct-voice-keys).
2. `BackendVoiceKeys` in `shared/backend` keeps the keys until 5 minutes before they expire. Every call and every turn in that time uses the same keys.
3. Speech to text opens one Cartesia socket for each turn and streams the microphone's 16 kHz PCM to it. When Otto decides the turn has ended, the phone sends `finalize`. The text is final when Cartesia answers `flush_done`. A fresh socket opens for the next turn as soon as the last one finishes.
4. The model request goes to `https://bedrock-mantle.us-east-2.api.aws/openai/v1/chat/completions` in the OpenAI chat format, with the key as a bearer token. It carries the same brief, car facts, conversation, tools, live values, and cue line as the Gemini request. `ModelPrompt` and `ToolSchema` in `shared/voice` build the parts that both requests share.
5. Text to speech keeps one Cartesia socket for the call. Each sentence is its own Cartesia context, so two sentences can be in flight at once. A cut-off sentence cancels its context. Otto's tone sets Sonic's `emotion` or `speed`. `SonicVoice` in `shared/cartesia` holds the table and the voice id.

What stays the same:

- The fixed clips, such as the pickup, the acknowledgements, and the fillers, are still in Otto's Gemini voice, Charon. On this path they sound like a different person from Sonic's voice.
- Consults and feedback still go through the backend.
- The Home screen still warms the Gemini relay, not the direct path.

What changes:

- The backend counts no voice turn on this path, because no turn passes through it. `DAILY_TURN_LIMIT` does not apply. The [limits](#limits) below apply instead.
- The iPhone still has no Smart Turn model, as on the Gemini path.

## Limits

Kevin approved these limits on 2026-12-18 for the first testers of direct voice. They apply only to a direct voice call. The Gemini path keeps `DAILY_TURN_LIMIT` and has no idle or length limit.

| Limit | Default | Where it lives | How Kevin changes it |
| --- | --- | --- | --- |
| Talk minutes for each install each UTC day | 30 | `DAILY_TALK_MINUTES` on the backend | `gh variable set DAILY_TALK_MINUTES --repo kevinmyo-code/carwiz --body 45`, then run **Deploy backend**. Delete the variable to go back to 30. |
| Quiet before "Still there?" | 30 s | `CallLimits.STILL_THERE_AFTER` in `shared/voice` | A code change and a new build. |
| Quiet before Otto says goodbye and hangs up | 60 s in all | `CallLimits.HANG_UP_AFTER` | A code change and a new build. |
| Longest call | 15 min | `CallLimits.LONGEST_CALL` | A code change and a new build. |
| Key requests for each install each UTC day | 48 | `TurnCap::VOICE_KEY_DAILY_LIMIT` on the backend | A code change and a deploy. It is a backstop for a phone that never reports its talk. |

### Talk minutes

- Talk is the time that the user or Otto speaks, not the time that the line is open. The phone counts each 32 ms microphone window in which the user is in a turn or Otto's audio is playing. The two never count twice.
- The phone posts the call's running total to `POST /voice_talk` every 30 seconds of talk and when the call ends. The backend keeps the largest total that it has seen for each call, so a lost report is made up by the next one and a repeated report counts once.
- Once the day's talk reaches the limit, `POST /voice_tokens` refuses new keys with `429`, `why: talk_limit`, and `resets_at`, the next midnight UTC. The phone keeps its keys for 5 minutes before it asks again, so a phone can talk for up to about 5 minutes past the limit before the refusal reaches it.
- A refusal ends the call with two fixed clips: "Sorry, you've used today's testing minutes." and the reset time in the phone's own zone, such as "They reset at 4 PM." Midnight UTC is 4 PM in California in winter. The reset is always midnight UTC, so the phone needs 24 clips, one for each hour, and no vendor. Where midnight UTC is not on the hour, such as in India, the phone says only the first clip.

### Idle and long calls

- The microphone's turn detection drives the idle limit: Silero on Android and loudness on the iPhone. A window is quiet when the user is not in a turn and Otto is neither playing audio nor working on an answer.
- After 30 seconds of quiet, Otto says "Still there?". The model hears that he asked. If the user speaks, the count starts again. After 30 more seconds of quiet, he says "I'll let you go. Call me back anytime." and hangs up.
- The checks run on microphone windows, so they pause while the call is on hold, muted, or in chat only, when the microphone sends none.
- After 15 minutes, Otto waits for the first quiet moment, says "That's as long as a call can run for now, so I'll let you go. Call me back if you need more.", and hangs up.

### The new clips

The new lines are in `lines.json`: one each for `StillThere`, `IdleGoodbye`, `WrapUp`, and `OutOfMinutes`, and 24 `ResetTime` lines, one for each hour. They are not rendered yet. Until they are, the first four play the placeholder tones and the call screen shows their words, and the reset time is left out. Render them on the laptop:

```sh
python tools/fixed_clips/render_fixed_clips.py
```

The dry run on 2026-12-18 planned 28 clips at about $0.03.

## Set it up

Kevin does these steps once. Never put a key in the repository, in a chat, or in a log.

### Cartesia

1. Make a Cartesia account at <https://play.cartesia.ai>, on a plan with credits for Ink-2 and Sonic 3.6.
2. Make an API key at <https://play.cartesia.ai/keys>.
3. Save it as a GitHub secret. The command asks for the value.

	```sh
	gh secret set CARTESIA_API_KEY --repo kevinmyo-code/carwiz
	```

### Amazon Bedrock

`infra/direct-voice.yaml` makes the IAM user `otto-voice-keys` with the least-privilege policy, its access key, kept in Secrets Manager as `otto/voice-keys`, and the budget `otto-bedrock-monthly`, $10 a month with email alerts at 50%, 80%, and 100%. The key that the backend makes carries this user's permissions, so a phone can call Gemma 4 31B and nothing else. The secret costs about $0.40 a month.

1. In the Bedrock console, switch to **US East (Ohio)**, `us-east-2`. Open the model catalog and check that **Gemma 4 31B** is available. Gemma 4 runs only on the `bedrock-mantle` endpoint.
2. Deploy the template from the laptop. Use the email that should get the budget alerts, then open the confirmation link that AWS sends to it.

	```sh
	aws cloudformation deploy --profile carwiz --region us-east-2 \
	  --stack-name otto-direct-voice --template-file infra/direct-voice.yaml \
	  --capabilities CAPABILITY_NAMED_IAM \
	  --parameter-overrides AlertEmail=<your email>
	```

3. Copy the access key into GitHub secrets. The values go from AWS to GitHub through a pipe and are never shown.

	```sh
	secret=$(aws secretsmanager get-secret-value --profile carwiz --region us-east-2 --secret-id otto/voice-keys --query SecretString --output text)
	echo "$secret" | jq -r .BEDROCK_TOKEN_ACCESS_KEY_ID | gh secret set BEDROCK_TOKEN_ACCESS_KEY_ID --repo kevinmyo-code/carwiz
	echo "$secret" | jq -r .BEDROCK_TOKEN_SECRET_ACCESS_KEY | gh secret set BEDROCK_TOKEN_SECRET_ACCESS_KEY --repo kevinmyo-code/carwiz
	unset secret
	```

AWS does not document the value format of the `bedrock-mantle:Model` condition. If the first call fails with `403` and names `bedrock-mantle:CreateInference`, deploy again with `LimitToModel=false` added to the parameter overrides.

### Deploy and turn it on

1. Run the **Deploy backend** workflow. The three secrets are optional, so a deploy without them still works, and `POST /voice_tokens` then answers `503` with the names of the missing secrets.
2. Install a build that has the change.
3. In Settings, turn on **Test voice: Bedrock Gemma + Cartesia**.
4. Make a call.

## Time it before the first call

`tools/bench/direct_voice/run.py` times Ink-2's final text, Gemma's first text and first clause, and Sonic's first audio, on open connections, from the laptop. Ten rounds cost under $0.10.

```sh
pip install websockets aws-bedrock-token-generator
AWS_PROFILE=carwiz python tools/bench/direct_voice/run.py --rounds 10
```

Put the Cartesia key on a `CARTESIA_API_KEY=` line in `local.properties`, which git ignores. The laptop's own AWS identity makes the Bedrock key, so this works before the backend is deployed. The raw numbers go to `build/direct_voice_bench.json`.

## Read a call's log

The voice log of a direct voice call starts with this line:

```
voice vendors stt=ink-2 model=google.gemma-4-31b tts=sonic-3.6 route=direct fixed_clips=gemini
```

These lines are new on this path:

| Line | Meaning |
| --- | --- |
| `bedrock_call model=… status=… first_chunk_ms=… total_ms=… prompt_tokens=… cached_tokens=… output_tokens=…` | One model request. `status` is `ok`, `cut` when the turn stopped reading it, `failed`, or the HTTP status that Bedrock refused with. `first_chunk_ms` is the time to the first streamed chunk. The token counts come from the last `usage` chunk, or `none`. |
| `cartesia_open what=speech_to_text handshake_ms=…`, `cartesia_open what=text_to_speech handshake_ms=…` | A Cartesia socket opened. Android only. |
| `still_there` | Otto asked "Still there?" after 30 seconds of quiet. |
| `goodbye why=<idle\|long_call\|out_of_minutes\|daily_limit> [reset_hour=<0-23\|none>]` | Otto ended the call with a goodbye. `reset_hour` is the local hour that he named, or `none`. |
| `voice_talk report failed seconds=… why=…`, `voice_talk report refused seconds=… status=…` | A talk report did not reach the backend. The next report carries the call's whole total. |
| `stt_warm replaced reason=closed` | The waiting speech to text socket had closed, so the turn opened a new one. |
| `tts_socket replaced reason=closed` | The text to speech socket had closed, so the next sentence opened a new one. |

Compare the turn marks with a Gemini call the same way as before. The time from `end_of_turn` to `first_audio` is the number that the test is for. `stt_final` shows the speech to text part of it, and `model_request` and `model_first_token` show the model part.

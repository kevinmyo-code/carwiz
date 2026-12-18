# Direct voice

Direct voice is a test voice stack for faster replies. Kevin picked it on 2026-12-18. The phone calls each vendor itself, with keys that Otto's backend hands out, so no Rails relay sits in a voice turn.

| Step | Vendor | Model | Code |
| --- | --- | --- | --- |
| Speech to text | Cartesia | Ink-2, on the `/stt/websocket` socket | `CartesiaSpeechToText` in `shared/cartesia` |
| Language model | Amazon Bedrock, `us-east-2` | Gemma 4 31B, `google.gemma-4-31b`, on the `bedrock-mantle` chat completions route | `BedrockLanguageModel` in `shared/bedrock` |
| Text to speech | Cartesia | Sonic 3.6, on the `/tts/websocket` socket | `CartesiaTextToSpeech` in `shared/cartesia` |

The Gemini cascade stays the default. Direct voice runs only when the user turns on **Test voice: Bedrock Gemma + Cartesia** in Settings, on Android or the iPhone. The switch is off for a new install. It shows only in a build with an `OTTO_BACKEND_URL`. The app reads it when a call starts, so a change takes effect on the next call.

## How a call runs

1. At call start, the phone asks `POST /voice_tokens` for keys, with its install token. The backend answers with a Cartesia access token and a Bedrock short-term API key. Both last 1 hour. See [direct voice keys](../backend/README.md#direct-voice-keys).
2. `BackendVoiceKeys` in `shared/backend` keeps the keys until 5 minutes before they expire. Every call and every turn in that time uses the same keys.
3. Speech to text opens one Cartesia socket for each turn and streams the microphone's 16 kHz PCM to it. When Otto decides the turn has ended, the phone sends `finalize`. The text is final when Cartesia answers `flush_done`. A fresh socket opens for the next turn as soon as the last one finishes.
4. The model request goes to `https://bedrock-mantle.us-east-2.api.aws/openai/v1/chat/completions` in the OpenAI chat format, with the key as a bearer token. It carries the same brief, car facts, conversation, tools, live values, and cue line as the Gemini request. `ModelPrompt` and `ToolSchema` in `shared/voice` build the parts that both requests share.
5. Text to speech keeps one Cartesia socket for the call. Each sentence is its own Cartesia context, so two sentences can be in flight at once. A cut-off sentence cancels its context. Otto's tone sets Sonic's `emotion` or `speed`. `SonicVoice` in `shared/cartesia` holds the table and the voice id.

What stays the same:

- The fixed clips, such as the pickup, the acknowledgements, and the fillers, are still in Otto's Gemini voice, Charon. On this path they sound like a different person from Sonic's voice.
- Consults and feedback still go through the backend.
- The Home screen still warms the Gemini relay, not the direct path.

What changes:

- The backend counts no voice turn on this path, because no turn passes through it. `DAILY_TURN_LIMIT` does not apply. The cap is 24 key requests for each install each UTC day. A refused key request ends the call with the daily limit apology.
- The iPhone still has no Smart Turn model, as on the Gemini path.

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

1. In the Bedrock console, switch to **US East (Ohio)**, `us-east-2`. Open the model catalog and check that **Gemma 4 31B** is available. Gemma 4 runs only on the `bedrock-mantle` endpoint.
2. In IAM, create a user named `otto-voice-keys` with no console access.
3. Attach this inline policy to the user. Replace `<account-id>` with the AWS account id.

	```json
	{
		"Version": "2012-10-17",
		"Statement": [
			{
				"Sid": "UseShortTermKeys",
				"Effect": "Allow",
				"Action": "bedrock-mantle:CallWithBearerToken",
				"Resource": "*",
				"Condition": { "StringEquals": { "bedrock-mantle:BearerTokenType": "SHORT_TERM" } }
			},
			{
				"Sid": "RunGemma",
				"Effect": "Allow",
				"Action": "bedrock-mantle:CreateInference",
				"Resource": "arn:aws:bedrock-mantle:us-east-2:<account-id>:project/*",
				"Condition": { "StringEquals": { "bedrock-mantle:Model": "google.gemma-4-31b" } }
			}
		]
	}
	```

	The key that the backend makes carries this user's permissions, so a phone can call Gemma and nothing else. AWS does not document the value format of `bedrock-mantle:Model`. If the first call fails with `403` and names `bedrock-mantle:CreateInference`, remove that statement's `Condition` and try again.
4. Create an access key for the user, for "Application running outside AWS".
5. Save both halves as GitHub secrets.

	```sh
	gh secret set BEDROCK_TOKEN_ACCESS_KEY_ID --repo kevinmyo-code/carwiz
	gh secret set BEDROCK_TOKEN_SECRET_ACCESS_KEY --repo kevinmyo-code/carwiz
	```

### Deploy and turn it on

1. Run the **Deploy backend** workflow. The three secrets are optional, so a deploy without them still works, and `POST /voice_tokens` then answers `503` with the names of the missing secrets.
2. Install a build that has the change.
3. In Settings, turn on **Test voice: Bedrock Gemma + Cartesia**.
4. Make a call.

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
| `stt_warm replaced reason=closed` | The waiting speech to text socket had closed, so the turn opened a new one. |
| `tts_socket replaced reason=closed` | The text to speech socket had closed, so the next sentence opened a new one. |

Compare the turn marks with a Gemini call the same way as before. The time from `end_of_turn` to `first_audio` is the number that the test is for. `stt_final` shows the speech to text part of it, and `model_request` and `model_first_token` show the model part.

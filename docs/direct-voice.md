# Direct voice

Direct voice is a test voice for faster replies. Kevin picked it on 2026-12-18. The phone calls each vendor itself, with keys that Otto's backend hands out, so no Rails relay sits in a voice turn. On 2026-12-18 Kevin also asked to keep Gemini as the language model on this path, called from the phone on Vertex AI, and to hear Gemini's own voice, Charon, rather than Cartesia's.

Direct voice has three stacks. `DirectStack` in `shared/voice` names them.

| Stack | Speech to text | Language model | Text to speech | Fixed clips |
| --- | --- | --- | --- | --- |
| **All Gemini**, the new-install pick | Gemini Live, `gemini-transcribe-live-1` | Gemini on Vertex AI | Gemini on Vertex AI, `gemini-3.8-flash-lite-tts` in Charon | Charon, the relay's set |
| **Gemini with Cartesia** | Cartesia Ink-2 | Gemini on Vertex AI | Cartesia Sonic 3.6 | Sonic |
| **Gemma with Cartesia** | Cartesia Ink-2 | Gemma 4 31B on Amazon Bedrock | Cartesia Sonic 3.6 | Sonic |

Each vendor runs as follows.

| Step | Vendor | Model | Code |
| --- | --- | --- | --- |
| Speech to text | Gemini API | `gemini-transcribe-live-1`, on the `BidiGenerateContentConstrained` socket with an ephemeral token | `GeminiSpeechToText` over `TokenLiveSockets` in `shared/gemini` |
| Speech to text | Cartesia | Ink-2, on the `/stt/websocket` socket | `CartesiaSpeechToText` in `shared/cartesia` |
| Language model | Google Vertex AI, `global` unless `VERTEX_REGION` names a region | `gemini-3.5-flash-lite`, the same model as the relay path, on `streamGenerateContent` | `GeminiLanguageModel` over `VertexRoute` in `shared/gemini` |
| Language model | Amazon Bedrock, `us-east-2` | Gemma 4 31B, on the `bedrock-mantle` chat completions endpoint | `BedrockLanguageModel` in `shared/bedrock` |
| Text to speech | Google Vertex AI, the `us` multi-region | `gemini-3.8-flash-lite-tts`, the same model and request as the relay path, on `streamGenerateContent` | `GeminiTextToSpeech` over `VertexRoute` in `shared/gemini` |
| Text to speech | Cartesia | Sonic 3.6, on the `/tts/websocket` socket | `CartesiaTextToSpeech` in `shared/cartesia` |

The Gemini cascade through the relay stays the default. Direct voice runs only when the user turns on **Test voice: straight from this phone** in Settings, on Android or the iPhone. The switch is off for a new install. It shows only in a build with an `OTTO_BACKEND_URL`. The app reads it when a call starts, so a change takes effect on the next call.

### Pick the stack

With the switch on, Settings shows the three stacks under it: **All Gemini**, **Gemini with Cartesia**, and **Gemma with Cartesia**. A new install picks All Gemini, because Kevin prefers the Charon voice (2026-12-18). Android keeps the pick in the `direct_voice_brain` preference, and the iPhone keeps it in the `direct_voice_brain` user default. The saved values are `gemini`, `vertex`, and `bedrock`. The last two are the values of the earlier brain choice, so a tester who picked a brain before All Gemini existed keeps the same Cartesia stack.

The backend sends a key for each vendor whose secrets its deploy has. When the picked stack has no key, the call fails at its warm-up with `BackendRefused`, and Otto apologises. The voice log names the missing secrets in a `vendor_failed` line. The phone never switches to another stack by itself.

## How a call runs

1. At call start, the phone asks `POST /voice_tokens` for keys, with its install token. The backend answers with a Cartesia access token, a Google access token for Vertex AI with the project and region, a Bedrock short-term key with its region, and a Gemini Live ephemeral token. A deploy that lacks one vendor's secrets leaves out that vendor's key. All the keys last 10 minutes, so that the [talk limit](#limits) reaches a phone within minutes. See [direct voice keys](../backend/README.md#direct-voice-keys).
2. `BackendVoiceKeys` in `shared/backend` keeps the keys until 5 minutes before they expire. Every call and every turn in that time uses the same keys.
3. For All Gemini, speech to text opens one Gemini Live socket for each turn, as on the relay path, with the same setup and turn messages. The socket goes to `wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContentConstrained`, with the ephemeral token in the `access_token` query parameter. The token works only on this method and only on `v1beta`. `TokenLiveSockets` fetches the token, then opens the socket, and sends the turn's queued messages in order. A refused token, such as the [talk limit](#limits), reaches the turn as its failure. For the Cartesia stacks, speech to text opens one Cartesia socket for each turn and streams the microphone's 16 kHz PCM to it. When Otto decides the turn has ended, the phone sends `finalize`. The text is final when Cartesia answers `flush_done`. A fresh socket opens for the next turn as soon as the last one finishes.
4. For Gemini, the model request goes to `https://aiplatform.googleapis.com/v1/projects/<project>/locations/global/publishers/google/models/gemini-3.5-flash-lite:streamGenerateContent?alt=sse`, with the Google token as a bearer token. A region other than `global` uses the host `<region>-aiplatform.googleapis.com`. The body is the same Gemini request that the relay path sends, built by `GeminiTextRequest`. Vertex needs a `role` on every content, and that request already sets one. For Gemma, the request goes to `https://bedrock-mantle.us-east-2.api.aws/openai/v1/chat/completions`, with the Bedrock key as a bearer token. `ChatRequest` builds the body.
5. For All Gemini, text to speech sends each sentence to `https://aiplatform.us.rep.googleapis.com/v1/projects/<project>/locations/us/publishers/google/models/gemini-3.8-flash-lite-tts:streamGenerateContent?alt=sse`, with the Google token as a bearer token. The body is the same one that the relay path sends, built by `GeminiSpeechWire`, with the Charon voice and the tone's style. The answer streams 16-bit PCM at 24 kHz. Google says that streaming starts sooner on the `us` multi-region host, so `GeminiSpeechWire.VERTEX_LOCATION` pins the voice there, whatever `VERTEX_REGION` says. The Vertex AI User role of the caller covers this model. For the Cartesia stacks, text to speech keeps one Cartesia socket for the call. Each sentence is its own Cartesia context, so two sentences can be in flight at once. A cut-off sentence cancels its context. The reply's first sentence is written into its context in whole words as the model streams them, with `continue: true` and `max_buffer_delay_ms` of 200, and an empty last piece with `continue: false` closes it. So the first audio can start before the model finishes the first sentence. The later sentences go whole, because their text is complete before the earlier audio ends. A first sentence in the relaxed tone goes whole, so that the tone guard can read it. If the model pauses for 500 ms mid-sentence, the written part closes and the rest goes whole, because Cartesia drops a context 1 second after its last audio. Otto speaks in Cartesia's Carl voice at 1.3 times normal speed, which Kevin picked on 2026-12-18. Otto's tone sets Sonic's `emotion`, and the Slower tone drops the speed to 1.0. `SonicVoice` in `shared/cartesia` holds the table and the voice id.

What stays the same:

- Consults and feedback still go through the backend.

What changes:

- On the Cartesia stacks, the fixed clips, such as the pickup, the acknowledgements, and the fillers, come from their own set in Sonic's Carl voice, `androidApp/src/main/assets/fixed_clips_sonic`, so the voice does not change between a clip and a reply. All Gemini and the relay path play the Gemini set in Charon. Both sets say the lines in `fixed_clips/lines.json`. Until the Sonic set is rendered, its manifest lists no clips, and a direct call falls back as for any unrendered kind: Otto speaks the pickup and the introduction through Sonic, and the other clips play placeholder tones. See [render the Sonic clips](#render-the-sonic-clips).

- The backend counts no voice turn on this path, because no turn passes through it. Google bills the Vertex calls to the Google Cloud project. It bills All Gemini's speech to text to the Gemini API key of the relay. `DAILY_TURN_LIMIT` does not apply. The [limits](#limits) below apply instead.
- The iPhone still has no Smart Turn model, as on the Gemini path.

## Warm connections

The laptop bench on 2026-12-18 showed that a cold model request costs 380 to 670 ms before the first text, and a warm one costs 245 ms for Gemma and 515 ms for Gemini on Vertex. So the phone keeps the model's connection open and warm.

- Each app has one HTTP client for every model request: `VendorWiring.http` on Android, which uses OkHttp's shared pool and HTTP/2, and `FoundationHttp` on the iPhone, which keeps one `URLSession` for requests. OkHttp keeps an idle connection for 5 minutes.
- When the Home screen shows, and at most once in 30 seconds, `HomeWarmUp` warms the call's route. With direct voice on, it fetches the voice keys and sends a `HEAD` to the picked brain's host. The keys hold the Cartesia token, so the next call starts without a key request. With direct voice off, it warms the Gemini relay. Both apps run this warm-up.
- At call start, the call warms the model again, opens the speech to text socket for the first turn, and opens the Sonic socket for the call.
- When the user starts a turn 30 seconds or more after the last turn, `ModelRewarm` in `shared/voice` warms the model and text to speech again while the user talks. This covers a hold, a mute, or a long pause, after which the server may have closed the idle connection. For Cartesia, the warm-up opens a new Sonic socket if the old one closed. The log line is `model_rewarm quiet_ms=… ms=…`.
- Cartesia's sockets are WebSockets, so they do not share the HTTP connection. Speech to text opens the next turn's socket as soon as a turn ends. Android pings both sockets every 20 seconds.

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

The new lines are in `lines.json`: one each for `StillThere`, `IdleGoodbye`, `WrapUp`, and `OutOfMinutes`, and 24 `ResetTime` lines, one for each hour. They were rendered on 2026-12-18 for about $0.02.

### Render the Sonic clips

The direct path's clips are in Cartesia's Carl voice, at the speed and emotion `SonicVoice` gives each tone. Render them on the laptop, with `CARTESIA_API_KEY` in the environment or in `local.properties`:

```sh
python tools/fixed_clips/render_fixed_clips.py --voice sonic --dry-run --cap-usd 0.40
python tools/fixed_clips/render_fixed_clips.py --voice sonic --cap-usd 0.40 --confirm-spend
```

The set of 57 clips was rendered on 2026-12-18 for about $0.09. Every paid run needs Kevin's approval of its estimated cost first, and `--confirm-spend` records that he gave it.

The dry run on 2026-12-18 planned 57 clips at about $0.08, and $0.32 if every clip needs every retry, so the default cap of $0.25 is too low. A change to the voice, the model, or a tone's speed or emotion in `shared/cartesia` makes the clips stale, and the next run renders them again. Commit the WAVs and `manifest.json` in `fixed_clips_sonic`. `SonicClipsAssetsTest` fails if a kind is only partly rendered.

## Set it up

Kevin does these steps once. Never put a key in the repository, in a chat, or in a log.

### Cartesia

1. Make a Cartesia account at <https://play.cartesia.ai>, on a plan with credits for Ink-2 and Sonic 3.6.
2. Make an API key at <https://play.cartesia.ai/keys>.
3. Save it as a GitHub secret. The command asks for the value.

	```sh
	gh secret set CARTESIA_API_KEY --repo kevinmyo-code/carwiz
	```

### Google Cloud and Vertex AI

The backend holds the key of one service account, the minter, and turns it into a 10-minute token for a second service account, the caller. The caller may only call Vertex AI models. The minter may only make tokens for the caller. So a leaked phone token lasts 10 minutes and reaches Vertex AI and nothing else.

Run these on the laptop with the [gcloud CLI](https://cloud.google.com/sdk/docs/install). Set the project id and the billing account first. `gcloud billing accounts list` shows the billing account.

```sh
gcloud auth login
PROJECT_ID=otto-voice-<pick a suffix>
BILLING_ACCOUNT=<XXXXXX-XXXXXX-XXXXXX>
CALLER=otto-vertex-caller@$PROJECT_ID.iam.gserviceaccount.com
MINTER=otto-token-minter@$PROJECT_ID.iam.gserviceaccount.com
```

1. Make the project, or skip this step and set `PROJECT_ID` to a project you have. Link it to billing.

	```sh
	gcloud projects create "$PROJECT_ID" --name="Otto voice"
	gcloud config set project "$PROJECT_ID"
	gcloud billing projects link "$PROJECT_ID" --billing-account="$BILLING_ACCOUNT"
	```

2. Turn on the Vertex AI, IAM Credentials, and budget APIs.

	```sh
	gcloud services enable aiplatform.googleapis.com iamcredentials.googleapis.com billingbudgets.googleapis.com
	```

3. Make the two service accounts. Give the caller the Vertex AI User role on the project. Give the minter the Service Account Token Creator role on the caller only, not on the project.

	```sh
	gcloud iam service-accounts create otto-vertex-caller --display-name="Otto Vertex caller"
	gcloud iam service-accounts create otto-token-minter --display-name="Otto token minter"
	gcloud projects add-iam-policy-binding "$PROJECT_ID" --member="serviceAccount:$CALLER" --role=roles/aiplatform.user --condition=None
	gcloud iam service-accounts add-iam-policy-binding "$CALLER" --member="serviceAccount:$MINTER" --role=roles/iam.serviceAccountTokenCreator
	```

4. Check that the model answers in the project. This uses your own sign-in, not the service accounts, and prints only the model's answer.

	```sh
	curl -sS -X POST -H "Authorization: Bearer $(gcloud auth print-access-token)" -H "Content-Type: application/json" \
	  "https://aiplatform.googleapis.com/v1/projects/$PROJECT_ID/locations/global/publishers/google/models/gemini-3.5-flash-lite:generateContent" \
	  -d '{"contents":[{"role":"user","parts":[{"text":"Say hi in three words."}]}]}'
	```

5. Make a key for the minter and put it in a GitHub secret. The key goes to a temporary file, then through a pipe to GitHub, and is never shown. `jq -c` puts it on one line. Then the file is deleted.

	```sh
	key=$(mktemp)
	gcloud iam service-accounts keys create "$key" --iam-account="$MINTER"
	jq -c . "$key" | gh secret set GOOGLE_TOKEN_MINTER_KEY --repo kevinmyo-code/carwiz
	rm "$key"
	unset key
	```

	If `keys create` fails with `constraints/iam.disableServiceAccountKeyCreation`, the project sits under a Google Cloud organization that forbids keys. An organization policy admin can turn the rule off for this project with `gcloud resource-manager org-policies disable-enforce iam.disableServiceAccountKeyCreation --project="$PROJECT_ID"`.

6. Name the project and the caller in GitHub variables. These are not secrets.

	```sh
	gh variable set VERTEX_PROJECT --repo kevinmyo-code/carwiz --body "$PROJECT_ID"
	gh variable set VERTEX_CALLER_SERVICE_ACCOUNT --repo kevinmyo-code/carwiz --body "$CALLER"
	```

	`VERTEX_REGION` is optional. Without it the calls go to `global`. To pin a region, such as `us-central1`, set the variable to it.

7. Make a budget of $10 a month on the project, with email alerts at 50%, 80%, and 100%. Google sends them to the billing account's admins. A budget only alerts. It does not stop the calls.

	```sh
	gcloud billing budgets create --billing-account="$BILLING_ACCOUNT" --display-name=otto-vertex-monthly \
	  --budget-amount=10USD --filter-projects="projects/$PROJECT_ID" \
	  --threshold-rule=percent=0.5 --threshold-rule=percent=0.8 --threshold-rule=percent=1.0
	```

To cut off every phone at once, disable the minter's key with `gcloud iam service-accounts keys disable <key id> --iam-account="$MINTER"`. `gcloud iam service-accounts keys list --iam-account="$MINTER"` shows the key id. Tokens already handed out stop within 10 minutes.

### Amazon Bedrock, optional

Do this section only for testers who pick **Gemma on Bedrock**. Without the two Bedrock secrets, `POST /voice_tokens` leaves out the Bedrock key, and a call with Gemma picked fails.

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

1. Run the **Deploy backend** workflow. The direct voice secrets are optional for the deploy, so a deploy without them still works. `POST /voice_tokens` needs `CARTESIA_API_KEY` and the secrets of at least one model. Without them, it answers `503` with the names of the missing ones. All Gemini needs `GEMINI_API_KEY` and the Vertex secrets, and the backend still asks for `CARTESIA_API_KEY` before it hands out any key. The relay already has `GEMINI_API_KEY`, so a deploy that has the Vertex secrets needs no new secret for All Gemini. Its only step is this deploy.
2. Install a build that has the change.
3. In Settings, turn on **Test voice: straight from this phone**, and pick a stack.
4. Make a call.

## Time it before the first call

`tools/bench/direct_voice/run.py` times every part of the phone-direct voice from the laptop, on open connections. The parts are Ink-2 and Gemini Live for speech to text, Gemma on Bedrock and Gemini on Vertex AI for the model, and Sonic and Gemini text to speech on Vertex AI for the voice. It then ranks all eight mixes by the sum of their medians. Twenty rounds cost about $0.50, and the run needs Kevin's approval first.

```sh
pip install websockets aws-bedrock-token-generator google-auth requests
AWS_PROFILE=carwiz GOOGLE_APPLICATION_CREDENTIALS=path/to/vertex-key.json python tools/bench/direct_voice/run.py --rounds 20 --confirm-spend
```

Put the Cartesia and Gemini keys on `CARTESIA_API_KEY=` and `GEMINI_API_KEY=` lines in `local.properties`, which git ignores. The laptop's own AWS identity makes the Bedrock key, and the Vertex service account key file signs the Vertex calls. The raw numbers go to `build/direct_voice_bench.json`.

## Read a call's log

The voice log of a direct voice call starts with a line that names the stack's vendors. `model_route` is `vertex` or `bedrock`. An All Gemini call starts with this line:

```
voice vendors stt=gemini-transcribe-live-1 model=gemini-3.5-flash-lite model_route=vertex tts=gemini-3.8-flash-lite-tts route=direct fixed_clips=gemini
```

A Gemini with Cartesia call starts with this line:

```
voice vendors stt=ink-2 model=gemini-3.5-flash-lite model_route=vertex tts=sonic-3.6 route=direct fixed_clips=sonic
```

These lines are new on this path:

| Line | Meaning |
| --- | --- |
| `gemini_call model=gemini-3.5-flash-lite status=…`, `gemini_call model=gemini-3.8-flash-lite-tts status=…` | One request to Vertex AI, for the model or for All Gemini's voice, in the same form as on the relay path. A `401` status means that Google refused the token. |
| `live_open handshake_ms=…` | An All Gemini speech to text socket opened. Android only. |
| `bedrock_call model=… status=… first_chunk_ms=… total_ms=…` | One model request to Gemma on Bedrock. |
| `model_rewarm quiet_ms=… ms=…`, `model_rewarm failed quiet_ms=… cause=…` | A turn started after 30 seconds or more of quiet, so the phone warmed the model's connection again. |
| `cartesia_open what=speech_to_text handshake_ms=…`, `cartesia_open what=text_to_speech handshake_ms=…` | A Cartesia socket opened. Android only. |
| `still_there` | Otto asked "Still there?" after 30 seconds of quiet. |
| `goodbye why=<idle\|long_call\|out_of_minutes\|daily_limit> [reset_hour=<0-23\|none>]` | Otto ended the call with a goodbye. `reset_hour` is the local hour that he named, or `none`. |
| `voice_talk report failed seconds=… why=…`, `voice_talk report refused seconds=… status=…` | A talk report did not reach the backend. The next report carries the call's whole total. |
| `stt_warm replaced reason=closed` | The waiting speech to text socket had closed, so the turn opened a new one. |
| `tts_socket replaced reason=closed` | The text to speech socket had closed, so the next sentence opened a new one. |

Compare the turn marks with a Gemini call the same way as before. The time from `end_of_turn` to `first_audio` is the number that the test is for. `stt_final` shows the speech to text part of it, and `model_request` and `model_first_token` show the model part.

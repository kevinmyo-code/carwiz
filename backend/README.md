# Otto backend

A Rails API app. It registers installs of the phone app, checks them, deletes them on request, limits voice turns per install, stores call transcripts with their voice logs, diagnosis outcomes, and user feedback, relays the voice cascade's Gemini calls with the Gemini key, runs consults on Claude Opus 5.5 on Amazon Bedrock, and serves each car's NHTSA recalls and complaint counts. See [the architecture](../docs/architecture.md#the-backend-holds-keys-and-limits).

## Endpoints

| Request | Answer |
| --- | --- |
| `POST /installs` | `201` with `install_id` and `token`. The token is shown once. The backend keeps only its SHA-256 digest. `429` after 10 sign-ups from one address in an hour, `InstallsController::SIGN_UPS_PER_HOUR`. |
| `GET /install` | `200` with `install_id`, `turns_today`, and `daily_turn_limit`. |
| `DELETE /install` | `204` after the install, its usage turns, its consults, its feedback, its call transcripts, and its diagnosis outcomes are deleted in one transaction. The token then stops working, so a repeat gets `401`. The server keeps no trace of a deleted token, so it cannot tell it from an unknown one. A phone that retries a delete and gets `401` can treat the install as gone. The phone calls it from **Delete my data** in Settings. |
| `POST /usage/turns` with `turn_id`, and `kind: alert` for an [alert turn](#alert-turns) | `201` when the turn is counted, or when a repeat past its limits is charged again, `200` when that `turn_id` was already counted and may repeat free, `429` when today's limit is reached. Each answer holds `turns_today` and `daily_turn_limit`, or the numbers of the cap a turn was first counted against, such as `alert_turns_today` and `daily_alert_turn_limit` for an alert. See [repeated turn ids](#repeated-turn-ids). |
| `GET /vehicle_knowledge?make=<make>&model=<model>&model_year=<year>` | `200` with the car's NHTSA recalls and complaint counts. `404` with `matched_as: none` when NHTSA lists no such model for that make and year. `503` with no copy cached: `status: loading` when NHTSA does not answer within 3 seconds, or another lookup of the car is fetching it, and `status: unavailable` when the fetch failed or could not start. `429` with `Retry-After` after 30 lookups by the install in this UTC hour. `400` when the make or model is empty or longer than 64 characters, or the year is not from 1950 to two years ahead. A lookup is not a voice turn. See [vehicle knowledge](#vehicle-knowledge). |
| `POST /consults` with `why`, `question`, `car`, `codes`, and `facts` | `201` with `answer`, `reused` false, `consults_today`, and `daily_consult_limit` after Claude Opus 5.5 answers. `200` with the same fields and `reused` true when the same car and codes were answered in the last 7 days. `409` with `in_progress` true, `consults_today`, and `daily_consult_limit` while a consult on the same car and codes is still running. `429` with `consults_today` and `daily_consult_limit` at the daily cap. `502` when the model gives no answer, `504` when Bedrock does not answer, and `400` for a body that is not valid or holds a VIN. See [consults](#consults). |
| `POST /feedback` with `type`, `summary`, `user_said`, `app_version`, `platform`, and for a problem `turn_marks` | `201` with no body when the feedback is stored. `400` with `error` for a body that is not valid or holds a VIN, and nothing is stored. `429` with `feedback_today` and `daily_feedback_limit` after 10 in a UTC day. See [feedback](#feedback). |
| `GET /feedback?since=<time>` with `X-Otto-Admin-Key` | `200` with `feedback` for the admin key. `404` without it. See [read the feedback](#read-the-feedback). |
| `POST /call_transcripts` with one call's transcript | `201` when it is stored, `200` when that `call_id` is already stored for the install, which keeps the first copy. `400` with `error` for a body that is not valid, and nothing is stored. `429` with `transcripts_today` and `daily_transcript_limit` after 50 new calls in a UTC day. See [call transcripts](#call-transcripts). |
| `DELETE /call_transcripts` | `204` after every transcript of the install is deleted. The install stays. The phone calls it from **Delete my uploaded transcripts** and **Delete all calls**. |
| `DELETE /call_transcripts/<call_id>` | `204` after that call's transcript is deleted, or when the install has none with that id. The phone calls it when the user deletes one call. |
| `GET /call_transcripts?since=<time>` and `GET /call_transcripts/<id>` with `X-Otto-Admin-Key` | `200` with a page of transcripts, or one transcript with its turns and its voice log, for the admin key. `404` without it. See [read the transcripts](#read-the-transcripts). |
| `POST /diagnosis_outcomes` with one diagnosis outcome | `201` when it is stored, `200` when that `outcome_id` is already stored for the install, which keeps the first copy. `400` with `error` for a body that is not valid or holds a VIN, and nothing is stored. `429` with `outcomes_today` and `daily_outcome_limit` after 20 new outcomes in a UTC day. See [diagnosis outcomes](#diagnosis-outcomes). |
| `GET /diagnosis_outcomes?since=<time>` with `X-Otto-Admin-Key` | `200` with a page of outcomes for the admin key. `404` without it. See [read the outcomes](#read-the-outcomes). |
| `POST /voice_tokens` | `201` with `expires_in`, a Cartesia access token in `cartesia.token`, a Google access token for Vertex AI in `vertex.token` with its `vertex.project` and `vertex.region` when the deploy has the Vertex secrets, a Bedrock short-term key in `bedrock.key` with its `bedrock.region` when the deploy has the Bedrock secrets, a Gemini Live ephemeral token in `gemini_live.token` when the deploy has `GEMINI_API_KEY` and the Vertex secrets, `voice_keys_today`, `daily_voice_key_limit`, `talk_seconds_today`, `daily_talk_minutes`, and `resets_at`. `429` with `why` and `resets_at` once this month's estimated spend reaches the cap (`spend_limit`), today's talk reaches the daily minutes (`talk_limit`), after 48 keys in a UTC day (`daily_limit`), or after 500 keys for all installs together in a UTC day (`all_installs_limit`). A minted answer also holds `spend_cents_this_month` and `monthly_spend_cap_cents`. `502` when Cartesia, Google, or Gemini refuses or does not answer. `503` naming the missing secrets when the deploy has no `CARTESIA_API_KEY`, or neither the Vertex nor the Bedrock secrets. See [direct voice keys](#direct-voice-keys). |
| `POST /voice_talk` with `call_id` and `seconds` | `200` with `talk_seconds_today`, `daily_talk_minutes`, and `resets_at`. The phone reports how long a direct voice call has talked so far. See [direct voice keys](#direct-voice-keys). |
| `HEAD /gemini/` | `204` after Rails opens its connection to Gemini, so the first turn of a call does not wait for it. The app sends it when the Home screen opens and again at call start. It counts no turn and claims no speech socket. |
| `POST /gemini/v1beta/models/<model>:streamGenerateContent?alt=sse` | Gemini's answer, relayed as it streams. See [the Gemini relay](#the-gemini-relay). |
| `GET /gemini/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent` | A WebSocket to Gemini's speech-to-text, relayed frame by frame. |
| `GET /admin/metrics` with `X-Otto-Admin-Key` | `200` with users, this month's calls and estimated spend, 30 days of daily counts, the heaviest users, feedback and diagnosis counts, and the caps. `404` without the key. See [the business dashboard](#the-business-dashboard). |
| `GET /admin/bills` with `X-Otto-Admin-Key` | `200` with this month's Cartesia credits and AWS costs, each `ok`, `not_set_up`, or `unavailable` with its reason. `404` without the key. See [the business dashboard](#the-business-dashboard). |
| `GET /admin` | `200` with the control center page. It holds no data until the admin key is typed in. |
| `GET /up` | `200` when the app boots. |

Every request except `POST /installs`, `GET /admin`, `GET /admin/metrics`, `GET /admin/bills`, `GET /feedback`, `GET /call_transcripts`, `GET /call_transcripts/<id>`, `GET /diagnosis_outcomes`, and `GET /up` sends `Authorization: Bearer <token>`. A missing or unknown token gets `401`. So does a request whose install is deleted after its token is checked and before it writes, such as a second `DELETE /install`, a `POST /usage/turns`, a relayed model or speech call, a speech-to-text socket, or a `POST /call_transcripts` that races a delete. It leaves no row behind. `DELETE /install` also closes every speech-to-text socket the install holds open, and Gemini's socket behind it. See [the Gemini relay](#the-gemini-relay). A request body over 4,000,000 bytes gets `413` before it is parsed, or over 20,000,000 bytes under `/gemini/`, because a model call carries the call's photos. A day is a UTC day.

## The Gemini relay

Kevin ruled on 2026-12-12 that the phone reaches Gemini through Rails. Rails adds the key, checks the install token, and counts turns. The call loop, the prompts, the tool calls, and the car's data stay on the phone. Rails forwards only these calls, and answers `404` to any other model or path.

| Leg | Model | Transport | Before Rails forwards it |
| --- | --- | --- | --- |
| `model` | `gemini-3.5-flash-lite` | `POST`, server-sent events | Counts the turn named in `X-Otto-Turn` by the `POST /usage/turns` rule, against the cap that `X-Otto-Turn-Kind` names. See [alert turns](#alert-turns) and [memory distils](#memory-distils). A turn already counted passes free within the [repeat rules](#repeated-turn-ids), so each tool round of a turn costs nothing. Over the limit: `429`. No `X-Otto-Turn`: `400`. |
| `speech` | `gemini-3.8-flash-lite-tts`, and `gemini-3.8-flash-tts` until every phone runs the new app | `POST`, server-sent events | A turn in `X-Otto-Turn` that was never counted is counted by the `POST /usage/turns` rule, against the cap that `X-Otto-Turn-Kind` names, so the greeting need not wait for the phone's count. Over the limit: `429`. A turn counted before must have been counted or repeated in the last 10 minutes, or `403`. No `X-Otto-Turn`: `400`. |
| `live` | `gemini-transcribe-live-1`, and `gemini-3.5-transcribe-live` until every phone runs the new app | WebSocket | Today's voice turns must be under the limit, or `429`. Alert turns and distils do not count. The install holds at most 2 sockets at once. A third socket closes the install's oldest one. The first frame must be a `setup` for one of these models, or Rails closes the socket with `1008`. |

- Rails reads a `POST` body whole, up to 20,000,000 bytes even when it is chunked, then streams Gemini's answer to the phone chunk by chunk. Puma corks the socket of a streamed answer on Linux, which holds a small chunk for up to 200 ms, so the relay uncorks it and each chunk leaves at once. A WebSocket is relayed frame by frame in both directions.
- Rails relays Gemini's status and body. A Gemini that does not answer gets `504`. A stream that Gemini cuts short is cut short to the phone too, so the phone sees an error and never a clean empty answer. A WebSocket that Gemini refuses gets `502`.
- Rails pings the phone's WebSocket every 5 seconds, so a quiet socket survives a proxy's idle timeout. A phone that has answered no ping for 15 seconds has left, perhaps without a close. At the next ping, within 20 seconds, Rails closes its socket and Gemini's. `config.x.speech_socket_ping_s` and `config.x.speech_socket_silent_s` set the two times. A socket that Rails closes this way logs `reclaimed=phone_silent`, and one closed by a newer socket logs `reclaimed=newer_socket`.
- `DELETE /install` closes each of the install's open WebSockets, to the phone and to Gemini, with `1008` and the reason `install deleted`, and the socket logs `reclaimed=install_deleted`. A WebSocket is claimed under the install's row lock, the same lock the delete takes, so a socket either is claimed before the delete and closed by it, or finds the install gone and gets `401`. `1008` means a policy refusal: the call ended because its install no longer may use the relay. `1000` would tell the phone the call ended normally, and `1011` that the server failed.
- The open WebSockets are tracked in memory, in `LiveSlots`. That works because Puma runs one process and the Lightsail service runs at scale 1. A second process or container would need a shared signal, or a delete would miss the sockets held elsewhere.
- The phone posts `POST /usage/turns` only for speech that comes before any model request of its turn: Otto's greeting and opening question at the start of a call. It sends the post alongside the greeting's speech request, not before it, so a cold connection does not delay the greeting. Whichever reaches Rails first counts the turn, and the other repeats it free. That speech rides on the turn id of the call's first question, so the first question's model requests then repeat it free, and a call costs no extra turn for its opening. A call that ends before the user asks anything still spends that one turn. The relay counts every other turn itself. A post with a `turn_id` that is already counted counts as a repeat.
- Each relayed call writes one log line, `gemini_relay`, with the leg, the status, and the milliseconds spent on each step: `admit` (token and count), `upstream` (until Gemini's headers or the socket opens), `first_byte`, and `total`. The response carries the same steps in `Server-Timing`. No line holds the key, the audio, or the words.

## Direct voice keys

`POST /voice_tokens` serves the keys for [direct voice](../docs/direct-voice.md), where the phone calls the speech and model vendors itself in every call. The backend holds the vendor secrets and hands out keys that last 10 minutes, `VoiceKeys::VALID_FOR`, so that a refusal reaches a phone within minutes.

- The answer carries a key for each vendor whose secrets the deploy has, so that the phone can use any direct stack. The phone fails the call with a clear error when the stack that the tester picked has no key.
- The Cartesia access token comes from `POST https://api.cartesia.ai/access-token` with `CARTESIA_API_KEY`, `Cartesia-Version: 2026-08-14`, and both the `tts` and `stt` grants. `CartesiaAccessToken`, in `app/voice_keys/`, asks for it.
- The Vertex token is a Google OAuth access token for the caller service account, `VERTEX_CALLER_SERVICE_ACCOUNT`, which holds only the Vertex AI User role. `VertexAccessToken`, in `app/voice_keys/`, signs in as the minter service account with its key, `GOOGLE_TOKEN_MINTER_KEY`, through a signed JWT sent to `https://oauth2.googleapis.com/token`. It then asks the IAM Credentials API's `generateAccessToken` for a token for the caller with the `cloud-platform` scope and a lifetime of 600 seconds. The minter holds only the Service Account Token Creator role on the caller. The answer also names `VERTEX_PROJECT` and `VERTEX_REGION`, `global` when unset, so that the phone builds the Vertex URL.
- The Gemini Live token is an ephemeral token for speech to text on `gemini-transcribe-live-1`. `GeminiLiveToken`, in `app/voice_keys/`, asks `POST https://generativelanguage.googleapis.com/v1beta/auth_tokens` for it with `GEMINI_API_KEY`. The token lasts 10 minutes, opens any number of sockets, and is locked to the transcribe model. Its `fieldMask` is `model`, so Gemini uses the token's model and the phone's own setup for the rest. The phone opens the speech socket at the `BidiGenerateContentConstrained` method with the token in `access_token`. The answer carries it only when the deploy also has the Vertex secrets, because the all Gemini stack calls Gemini on Vertex AI for the model and the voice.
- The Bedrock key is a short-term API key for `us-east-2`. `BedrockShortTermKey`, in `app/voice_keys/`, makes it on the server with no AWS call, the way `aws-bedrock-token-generator` 1.1.0 does: a SigV4 presigned `POST https://bedrock.amazonaws.com/?Action=CallWithBearerToken`, signed with the IAM user's access key, then base64 with the `bedrock-api-key-` prefix. Its test checks it against a key that the Python generator made from the same credentials and clock. The key carries the IAM user's permissions. Every call uses it for Claude Haiku 4.5 on `bedrock-runtime`.
- Each install gets `DAILY_TALK_MINUTES` of talk each UTC day, 30 when the variable is unset. Talk is the time that the user or Otto speaks, not the time that the line is open. The phone measures it and posts each call's running total to `POST /voice_talk`, which keeps the largest total that it has seen for each `call_id` in `voice_talks`. A repeated or late report therefore counts once. Talk past the last total is booked to the UTC day of the report, so a call that runs past midnight counts its later talk against the new day. Once the day's totals reach the limit, `POST /voice_tokens` answers `429` with `why: talk_limit` and `resets_at`, the next UTC midnight.
- Each key also counts as a `voice_key` usage turn, capped at 48 a day, `TurnCap::VOICE_KEY_DAILY_LIMIT`. An install that never reports its talk still holds keys for at most 8 hours of each day. A key does not count against `DAILY_TURN_LIMIT`. All installs together get at most 500 keys in a UTC day, `TurnCap::ALL_INSTALLS_VOICE_KEY_DAILY_LIMIT`, so new installs cannot multiply the per-install caps. Past it, `POST /voice_tokens` answers `429` with `why: all_installs_limit` and `resets_at`, the next UTC midnight.
- The phone's voice turns on this path do not pass through Rails, so Rails counts no voice turn for them.
- Each request logs `voice_keys outcome=minted status=201` or `voice_keys outcome=refused why=<no_secrets|talk_limit|daily_limit|vendor> status=<status>`. No key or token is logged.

## The monthly spend cap

Each install may spend `MONTHLY_SPEND_CAP_CENTS` of estimated vendor cost each UTC month, 300 cents when the variable is unset. Rails cannot read the vendors' bills per install, so it estimates the spend from what it counts. `SpendRates` holds the rates.

| Counted | Rate | Basis |
| --- | --- | --- |
| A talk minute, from `voice_talks` | 3.1 cents | Cartesia Pro at $5 for 100,000 credits and about 540 credits a talk minute, plus Claude Haiku 4.5 at about $0.02 for a 10-turn call. Measured on 2026-12-18. |
| A consult, from `consults` | 10 cents | Claude Opus 5.5 on Bedrock at $4.40 in and $22 out per million tokens, for about 6,000 tokens in and 3,000 out. |

- `POST /voice_tokens` checks the cap first. Once the month's estimate reaches it, the answer is `429` with `why: spend_limit`, `spend_cents_this_month`, `monthly_spend_cap_cents`, and `resets_at`, the first of the next UTC month. The phone already treats any `429` from `POST /voice_tokens` as out of minutes until `resets_at`, so the cap needs no new app.
- A consult runs only inside a call, and a call needs voice keys, so the voice keys are the only place the cap is checked. A key lasts 10 minutes, so an install can pass the cap by at most one key's worth of talk.
- A consult row older than 7 days keeps its install, `why`, and day, so it still counts toward the month. Its answer and `findings_hmac` are cleared at the install's next consult, so it is no longer reused.

## The business dashboard

`GET /admin` serves the [control center](../docs/control-center.md), one page that asks for the admin key, `FEEDBACK_READ_KEY`, keeps it in the browser's local storage, and reads `GET /admin/metrics` and `GET /admin/bills` every minute. It shows this month's vendor bills, installs, active installs, new and returning installs, calls, talk minutes, consults, estimated spend for the month and each of the last 30 days, the 10 installs with the most estimated spend this month, feedback by kind for 7 days, diagnosis outcomes by result for 30 days, and how many installs hit a cap.

- An install is active on a day when it counted a usage turn or reported talk that day. Returning installs were made more than 7 days ago and were active in the last 7 days.
- A call is one `call_id` in `voice_talks`, counted on the day of its first report.
- The per-install spend is the estimate in [the monthly spend cap](#the-monthly-spend-cap), not a bill.
- `GET /admin/bills` asks Cartesia's `GET /usage/credits` with `CARTESIA_ADMIN_API_KEY` and keeps the answer 10 minutes, and asks AWS Cost Explorer's `GetCostAndUsage` with the `otto-cost-reader` key, `AWS_COST_ACCESS_KEY_ID` and `AWS_COST_SECRET_ACCESS_KEY`, and keeps the answer 6 hours, because each Cost Explorer request costs $0.01. `VendorBills` holds the times. A failure is not kept, so the next read asks again.
- An install shows as the first 8 characters of its id. The page shows no token, transcript, or car.

## Vehicle knowledge

Kevin ruled on 2026-12-13, in #153, that Rails calls the NHTSA API for recalls and complaint counts and caches each car for 7 days. Maker bulletins come in a later slice. [The vehicle knowledge recommendation](../docs/recommendations/vehicle-knowledge-sources.md) holds the wider design.

### The limit

An install may look up 30 cars in each UTC hour, counted in `knowledge_lookup_hours`, one row for each install and hour. `KnowledgeLookupHour::PER_HOUR` holds the number. A lookup past it answers `429`, with `Retry-After` set to the seconds until the next hour. Every lookup counts, whether or not NHTSA is called, so the limit also bounds the lookups that miss the cache. A count drops its older hours, and `DELETE /install` deletes the counts with the install.

### The answer

| Field | Holds |
| --- | --- |
| `matched_as` | How the model name matched NHTSA's list: `exact`, `normalized`, `alias`, or `family`. See [name matching](#name-matching). |
| `make`, `model_year` | The car as NHTSA names it. |
| `nhtsa_models` | Every NHTSA model name whose records the answer holds. |
| `fetched_at`, `stale` | When Rails read NHTSA. `stale` is `true` when the copy is older than 7 days because NHTSA did not answer the refresh. |
| `recalls` | One entry per campaign: `campaign_number`, `component`, `summary`, `consequence`, `remedy`, `reported_on`, `park_it`, `park_outside`, `over_the_air`, `filed_under`, and `evidence: Recall`. `filed_under` lists each name in `nhtsa_models` that NHTSA filed the campaign under, such as `["CAMRY HYBRID"]`, so the phone can say which model a recall is for. Newest first. |
| `complaints` | `evidence: OwnerReports`, `total`, and `components`: for each component, `complaints`, `crashes`, `fires`, `injuries`, `deaths`, and `newest_filed_on`. Most complaints first. |
| `sources` | The two NHTSA endpoints, each with its evidence kind. |

A complaint that names several components counts once in each, so the component counts can add up to more than `total`. Rails stores no complaint text, VIN fragment, place, or name. It reads the complaint's id, components, filing date, crash and fire flags, and injury and death counts, and drops the rest as it parses. Requests to NHTSA carry the make, model, and year, the client name `otto-backend`, and nothing about the install.

### Name matching

Rails reads NHTSA's model list for the make and year from `https://api.nhtsa.gov/vehicles/models?make=<make>&modelYear=<year>`, 100 names a page. It adds the names that NHTSA's VIN decoder lists for the same make and year, from `https://vpic.nhtsa.dot.gov/api/vehicles/GetModelsForMakeYear/make/<make>/modelyear/<year>?format=json`, keeping only rows whose make is the make asked for. The decoder names model numbers, such as `330I` for 2004 BMW, that the model list leaves out but the recall API files recalls under. Rails tries each rule below in turn and stops at the first that finds a name.

| `matched_as` | Rule | Example |
| --- | --- | --- |
| `exact` | The name in upper case, with runs of spaces made one, is on the list. | `accord` for 2012 Honda: `ACCORD` |
| `normalized` | The name matches a listed name once both drop every character that is not a letter or a digit. | `CRV` for 2010 Honda: `CR-V` |
| `alias` | A row of `VehicleAliases::MODELS`, in `app/vehicle_knowledge/vehicle_aliases.rb`, maps the name to listed names. The spoken name is kept too, because NHTSA files recalls under it. | `330i` for a list without `330I`: `3 SERIES` and `330I` |
| `family` | Listed names start with the name's words. Their shared base name is kept too. | `F150` for a list without `F-150`: `F-150 REGULAR CAB`, `F-150 SUPER CREW`, `F-150 SUPERCAB`, and `F-150` |

Each name the first rule finds then widens once through the alias and family rules, and adds any listed name made of its leading words. So a listed series or base name never stops at a name that holds no recalls.

| Spoken name | `matched_as` | `nhtsa_models` |
| --- | --- | --- |
| `3 Series` or `3-Series` for 2004 BMW | `exact` or `normalized` | `3 SERIES`, and each 3 model number the decoder lists, such as `325I` and `330I` |
| `F-150 SuperCab` for 2013 Ford | `exact` | `F-150 SUPERCAB` and `F-150` |
| `F150` for 2013 Ford | `normalized` | `F-150` and each body under it |

| Make | Spoken name | Listed names |
| --- | --- | --- |
| BMW | A model number, such as `330i` or `335xi` | Its series, such as `3 SERIES` |
| BMW | A series, such as `3 Series` | Each model number in it, such as `328I` and `335I XDRIVE` |
| Mercedes-Benz | A model number, such as `C300` | Its class, such as `C-CLASS` |

`VehicleAliases::MAKES` maps `Chevy`, `VW`, `Mercedes`, and `Benz` to NHTSA's make names.

The rules exist because NHTSA files one car under different names. The recall API knows the 2013 F-150 as `F-150`, while the complaint API and the model list know it by its cab, such as `F-150 SUPERCAB`. The recall API knows the 2004 330i as `330I`, while its complaints sit under `3 SERIES`. Rails asks both APIs for every name in `nhtsa_models` and counts a recall or a complaint once, by its campaign number or its complaint id.

### The cache

- Rails keeps NHTSA's model list for each make and year in `nhtsa_model_lists`, and each answer in `vehicle_knowledge_packs`, `pack_recalls`, and `pack_complaint_counts`. A pack is keyed by make, year, and `nhtsa_models`.
- A make and year for which both lists are empty is not stored, so a make NHTSA does not know leaves no row. The lookup answers `404`.
- A copy younger than 7 days is served as it is. An older copy is fetched again. When the refresh fails, Rails serves the old copy with its `fetched_at` and `stale: true`. With no copy at all, it answers `503`, so a failure never reads as a car with no recalls.
- A lookup that has no fresh copy hands the fetch to a pool of 2 background threads, with room for 8 more fetches in a queue, and waits up to 3 seconds for it. The Puma threads also serve the voice relay, so a lookup never holds one longer than that. When the wait runs out, the lookup answers with the old copy, or `503` with `status: loading` with no copy, and the fetch goes on and fills the cache for the next lookup. All of one fetch's NHTSA calls share a budget of 30 seconds. Each call's timeouts shrink to what is left, and a call that would start after the budget ends is not made. `VehicleKnowledgeLookup::ANSWER_WAIT_S`, `VehicleKnowledgeLookup::FETCH_BUDGET_S`, and `NhtsaFetch::THREADS` hold the numbers.
- A fetch takes a Postgres advisory lock on the car with `pg_try_advisory_xact_lock`. A second lookup of the same car while one fetch runs does not wait for the lock. It answers at once with the old copy, or `503` with `status: loading` with no copy. The phone tells Otto the records are still loading, not that they cannot be checked. The lock is scoped to a transaction, which stays open during the NHTSA calls, so a fetch holds one database connection.
- NHTSA answers `400` with an empty result list and `Results returned successfully` when it has no records for a name. Rails reads that answer as no records. Any other failed answer is a failure.
- NHTSA writes recall dates day first and complaint dates month first. A complaint lists its components joined by a comma with no space, and a component name such as `SERVICE BRAKES, HYDRAULIC` holds a comma and a space.
- A first lookup reads the model list, one call a page plus one decoder call, then makes 2 calls for each name in `nhtsa_models`. Most cars match one name. A BMW series matches up to about 14. NHTSA took 4 to 5 seconds to send the 558 complaints for the 2004 `3 SERIES` on 2026-12-13, so a car with many complaints can miss the 3-second wait on its first lookup.

### The scorecard

`lib/vehicle_scorecard_cars.csv` lists about 60 popular US cars from model years 2004 to 2024. The scorecard runs each through the matcher and the live NHTSA API, and prints how each matched, its recall and complaint counts, its NHTSA names, and the match rate. It needs the network, so CI does not run it. It writes nothing to the database.

```
cd backend
bin/rails vehicle_knowledge:scorecard
```

### The test fixtures

The tests replay NHTSA answers from `test/fixtures/files/nhtsa/` and never call NHTSA. `bin/rails vehicle_knowledge:record_fixtures` records them again from the live API for the cars in `NhtsaFixtures::CARS`. It keeps the first 25 complaints of each answer and drops each complaint's `summary` and `vin`.

## Consults

Kevin ruled on 2026-12-13, in #158, that Otto may send a hard diagnosis to a stronger model, then `gemini-4-neon`. The consult now runs on Claude Opus 5.5 on Amazon Bedrock. The phone's gate decides whether a consult runs. Rails holds the Bedrock key, the daily cap, and the saved answers. See [a deeper look](../docs/architecture.md#a-deeper-look-on-claude-opus).

| Field | Type |
| --- | --- |
| `why` | Why the consult ran: `user_asked` for a direct ask, which runs with no offer, or the ground of the spoken offer that the user said yes to, `offer_after_codes` or `offer_after_pushback`. Rails trusts it and only logs it. The phone's other gate choices are marked [KEVIN] in [a deeper look](../docs/architecture.md#a-deeper-look-on-claude-opus). |
| `question` | String, up to 1,000 characters, may be empty. |
| `car` | The car's name as the user gave it, 1 to 100 characters. |
| `codes` | Up to 50 trouble codes, such as `P0301`. May be empty. |
| `facts` | The car's facts as text, 1 to 20,000 characters. |

- Rails sends the facts and the question to Claude Opus 5.5 with the Bedrock Converse API, at `POST /model/us.anthropic.claude-opus-5-5/converse` on `bedrock-runtime` in `us-east-2`. It asks for the low effort level, with `maxTokens` 8,192 and the instruction that the timing run in #158 used. It answers with the model's text, without its reasoning.
- Rails signs the request with SigV4 under the access key of the `otto-consult` IAM user, `BEDROCK_CONSULT_ACCESS_KEY_ID` and `BEDROCK_CONSULT_SECRET_ACCESS_KEY`. That user may call only Claude Opus 5.5, and the phones' Bedrock keys come from another user that cannot, so a phone cannot call Opus around the daily cap. See [direct voice](../docs/direct-voice.md#amazon-bedrock). Until AWS enables Opus 5.5 on the account, Bedrock refuses it. So when Bedrock answers with any error status, or the deploy has no consult secrets, Rails asks `gemini-4-neon` instead through `NeonConsult`, as it did before, and logs `consult_fallback model=gemini-4-neon why=<opus_refused|opus_unconfigured>`. A reply from Opus that holds no whole answer is a failure, not a fallback.
- Rails waits up to 5 s to connect and 50 s for the answer. A dropped connection or a timeout gets `504`.
- A stop reason other than `end_turn` is a failure, and so is a blank answer. A `max_tokens` stop with a cut off answer is a failure too, so a partial diagnosis is never spoken. A Bedrock error status and a reply that is not HTTP are failures as well. A failure gets `502` and gives the consult back. [KEVIN: any stop reason other than `end_turn` fails, not only `max_tokens`.]
- A consult that saves no answer gives its slot back in an `ensure`, so it does not count toward the cap. That covers a failure, a Bedrock error, a reply that is not a JSON object, and a save that raises. A process killed mid-consult leaves its row, but the cap stops counting that row once it is 100 s old.
- A hang-up on the phone cancels the request, but Rails does not notice. It may still finish the call to Bedrock and save the answer, which counts as one of the day's consults and is reused if the same car and codes come back within 7 days.
- Under the same lock, an unanswered consult on the same car and codes created in the last 100 s, `Consult::RUNS_FOR`, which outlasts Bedrock's 55 s and the fallback's 35 s together, answers `409` with `in_progress` true and uses no consult. So a redial after a hang-up does not pay for a second call. An older unanswered row is taken to be left by a dead process, and no longer blocks. [KEVIN: an unanswered consult counts as running for 100 s.]
- A consult row keeps the install, the `why`, the UTC day, the answer, and `findings_hmac`, an HMAC-SHA256 under `VIN_HASH_KEY` of the car's name and its sorted codes. The same car and codes reuse an answer saved in the last 7 days, and a reuse uses no consult. A consult with no codes has no `findings_hmac`, so it is never reused. [KEVIN: a consult with no codes is never reused.]
- Under the install's lock, a consult that is not a reuse counts today's answered consults and the unanswered ones still inside the 100 s running window. At 3 it gets `429`. The cap is `Consult::DAILY_LIMIT`. [KEVIN: the cap is a constant, not a setting like `DAILY_TURN_LIMIT`.] The call to Bedrock runs after the lock is released.
- Rows older than 7 days lose their answer and `findings_hmac` at the install's next consult, and keep the install, `why`, and day for [the monthly spend cap](#the-monthly-spend-cap). `DELETE /install` deletes them all. [KEVIN: an install that never consults again keeps its last answers until it is deleted.]
- A body that holds a VIN anywhere gets `400`. See [the VIN check](#the-vin-check).
- Each consult writes one log line, `consult`, with the `why`, the outcome (`reserved`, `reused`, `in_progress`, `refused`, or `failed`), and the status. The call to Bedrock also writes a `bedrock_consult` line with the model, the status, `total_ms`, and `input_tokens`, `output_tokens`, and `cache_read_tokens` from the reply's `usage`. A count missing from `usage` logs as 0, and a reply with no `usage` logs each count as `none`. A dropped connection logs `status=none` and the error's class in `failed`. The log filter hides the car, the question, the facts, the codes, and the answer, so no line holds them, the key, or the request's signature.

## Repeated turn ids

The phone sends one turn id for each question, and every model request of that question repeats it: a guess made before the user stops talking, the final request, and each tool round. A repeat is free within these limits:

- A turn id answers up to 8 model requests for one charge, the first included.
- A repeat must come within 10 minutes of the turn's last allowed request. An allowed repeat restarts those 10 minutes, and so does the speech leg's 10 minutes.

A repeat past either limit is charged as a new turn. It counts against today's limit, restarts the 8 requests and the 10 minutes, and is answered. At the daily limit it gets `429` and changes nothing. A fresh repeat with requests left still answers at the daily limit.

The phone can reuse an id for a real question. It sends its guess under the next id before the final transcript, and if speech to text then fails, the next question reuses that id, perhaps much later. Charging the repeat answers that question. An app that resends one id still spends a daily turn for every 8 requests or every 10 minutes.

A turn's row keeps the day of its latest charge and the number of charges on that day, and today's usage is the sum of today's charges. A charge on a new UTC day moves the row to that day. A free repeat does not, so a turn that starts just before midnight finishes its tool rounds after it.

## Alert turns

Kevin ruled on 2026-12-14, in #53, that the turns in which Otto speaks a driving alert have their own daily cap of 30 and do not count toward the user's voice turn limit.

- The phone sends `X-Otto-Turn-Kind: alert` on the model and speech requests of an alert turn. A voice turn sends no `X-Otto-Turn-Kind`. Any value other than exactly `alert`, a missing header included, is a voice turn. So the header moves a turn from one cap to the other and never past both.
- `TurnCap`, in `app/models/turn_cap.rb`, holds the two caps. `TurnCap::ALERT_DAILY_LIMIT` is the alert cap. It is a constant, not a setting like `DAILY_TURN_LIMIT`.
- Each row of `usage_turns` keeps the `kind` its turn was first counted as, `user` or `alert`. A repeat or a charge again stays with that kind, whatever kind the later request names.
- An alert turn past its cap gets `429` with `alert_turns_today` and `daily_alert_turn_limit`. That body does not hold `daily_turn_limit`, so the phone does not end the call with the limit line.
- `POST /usage/turns` counts a new turn as a voice turn, or as an alert turn when it sends `kind: alert`. Any other `kind` gets `400`. `GET /install` reports voice turns only. A `turn_id` already counted keeps its first kind, and the answer holds the numbers of that kind's cap.
- On [direct voice](../docs/direct-voice.md), no model request passes through Rails. The phone posts `POST /usage/turns` with `kind: alert` once for each alert turn, and stops speaking alerts for the rest of the UTC day once the count reaches the cap or gets `429`.

## Memory distils

Kevin ruled on 2026-12-15, on #290, that the memory distil after a call runs at most 20 times a day per install, and that a call beyond the cap that day is not remembered.

Since step E4a of [the eval set plan](../docs/proposals/eval-set.md#e4-save-a-ranked-diagnosis-on-the-car), the phone sends the distil straight to Claude Haiku 4.5 on Bedrock with its [direct voice key](#direct-voice-keys), so a new build never sends a distil here. The distil leg below stays for older builds, until no phone runs one.

- The phone sends `X-Otto-Turn-Kind: distil` and an `X-Otto-Turn` of `distil-` and the call's start in milliseconds on the model request of a distil. A distil has no speech, so the speech leg answers `400` to a request that names the distil kind.
- `TurnCap::DISTIL_DAILY_LIMIT`, 20, is the distil cap. A distil counts against it alone, never against the voice limit or the alert cap. Only the exact value `distil` names a distil.
- A distil tried again within 10 minutes is a free repeat, by the [repeat rules](#repeated-turn-ids). A later try is charged again.
- A distil past its cap gets `429` with `distils_today` and `daily_distil_limit`. The phone marks that call skipped, logs it, and never sends it again.

## The VIN check

`VinHash.in_text?`, in `lib/vin_hash.rb`, finds a VIN in text that the phone sends. It finds a VIN written as one code: a run of 17 VIN characters, `0` to `9` and `A` to `Z` without `I`, `O`, or `Q`, in either case, that holds at least one letter, follows no letter, digit, or dot, and is followed by no letter or digit. It also finds a VIN split by spaces or dashes, as [feedback](#feedback) describes. Numbers are not checked, so a long reading is never taken for a VIN. The phone must keep VINs out of the text it uploads. The log filter masks any request parameter whose value passes the check, whatever its name.

## Feedback

Kevin ruled on 2026-12-13, in #200, that a user can send a suggestion or report a problem by voice. The model calls `send_feedback` with a type and a summary. The app reads the summary back in a fixed line, "Got it: <summary>. Want me to send that to the team?", and posts it only when the user's next turn is a plain yes. Nobody replies to the user.

| Field | Type |
| --- | --- |
| `type` | `suggestion` or `problem`. |
| `summary` | The summary that was read back. String, 1 to 1,000 characters, not blank. |
| `user_said` | The text of the user's turn that led to the read-back. String, 1 to 2,000 characters, not blank. |
| `app_version` | The app's version name, 1 to 40 characters. |
| `platform` | `android` or `ios`. |
| `turn_marks` | A problem only, and required for one: the debug-log marks of the last 5 turns, as a list of up to 5 lists of up to 100 strings, each at most 300 characters. A suggestion that sends this field gets `400`. |

- A field outside this table gets `400`. So does a summary or `user_said` that holds a VIN, by [the VIN check](#the-vin-check), whether it is written as one code or split by spaces or dashes. A split VIN is adjacent chunks of VIN characters that join to 17, hold a letter, and end in 4 digits. A word of 4 or more letters is never a chunk, so years, mileage, trouble codes, and phone numbers are not joined into a VIN. No string may hold a null byte.
- An install may send 10 a UTC day, `Feedback::DAILY_LIMIT`. The 11th gets `429` with `feedback_today` and `daily_feedback_limit`, and nothing is stored. The count runs under the install's row lock, as consults do. The phone speaks "Sorry, I couldn't send that to the team just now" for a `429` as for any other failure.
- The row in `feedbacks` keeps the install id, `kind` (the `type`), the summary, `user_said`, the turn marks or null for a suggestion, the app version, the platform, and the time. The app adds no VIN, name, or place.
- Each stored feedback logs `feedback sent type=...`. The log filter hides the summary, `user_said`, and the marks.
- Feedback is kept 180 days, `Feedback::KEPT_FOR`. [The daily expiry](#the-daily-expiry) deletes older rows. `DELETE /install` deletes the install's feedback at once.

### Read the feedback

Kevin ruled on 2026-12-13, in #200, that feedback is read through a private route that only his admin key can call.

- `GET /feedback?since=<ISO 8601 time>` with the header `X-Otto-Admin-Key: <key>` answers `200` with `feedback`, up to 500 rows from that time on, oldest first, and `next`. Each row holds `id`, `created_at`, `install_id`, `kind`, `summary`, `user_said`, `turn_marks`, `app_version`, and `platform`. A full page sets `next` to `since` and `after_id`: send both back for the rows after the last one, in `created_at` and then `id` order. A last page sets `next` to null. A `since` that is missing or not an ISO 8601 time, or an `after_id` that is not a whole number, gets `400`.
- The key is `FEEDBACK_READ_KEY`, compared in constant time. The same key reads [the transcripts](#read-the-transcripts). The server refuses to boot with a key under 32 bytes. A missing or wrong key gets `404`, not `401`, so the route looks absent. With `FEEDBACK_READ_KEY` unset, every request gets `404`. The install token does not open it.

`tools/feedback/read_feedback.py` calls the route, reads every page, and prints each row. It reads `OTTO_BACKEND_URL` and `FEEDBACK_READ_KEY` from `local.properties` at the repository root, and never prints the key. It refuses a URL that is not `https://`, except one on this machine, follows no redirect, and reports a failure in one line. CI runs its self-test.

```
python tools/feedback/read_feedback.py              # the last 30 days
python tools/feedback/read_feedback.py --days 7
python tools/feedback/read_feedback.py --since 2026-12-01T00:00:00Z
```

## Call transcripts

Kevin ruled on 2026-12-11 and 2026-12-12 that the backend keeps the text of calls for training and audit, with no audio, for 1 year, and that training use is on by default behind the phone's **Help improve Otto** switch. On 2026-12-13, in #202, he ruled that the switch only stops future uploads, that a separate control deletes the uploaded transcripts, and that he reads them on the server.

The phone posts each finished call made while the switch was on, once, as a JSON object with exactly these fields.

| Field | Type |
| --- | --- |
| `call_id` | The phone's id for the call, 1 to 100 characters. The Android app sends the call's start time in epoch milliseconds. |
| `started_at` | When the call started, an ISO 8601 time with a zone, such as `Z` or `+02:00`, from 365 days ago to 1 day ahead. |
| `length_ms` | How long the call lasted, whole milliseconds from 0 to one day. |
| `app_version` | The app's version name, 1 to 40 characters. |
| `platform` | `android` or `ios`. |
| `tools` | The names of the tools that ran in the call, up to 200, each 1 to 100 characters. |
| `turns` | Up to 1,000 objects with exactly `who` (`user` or `otto`), `at_ms` (milliseconds into the call), `text` (at most 20,000 characters), and `photo` (`true` when the user sent a photo, with empty `text`). |
| `log` | Optional. The call's voice log: up to 5,000 objects with exactly `at_ms` (milliseconds into the call, from 0 to one day, as for a turn) and `line` (at most 500 characters). Each line is one line that the phone wrote to its own log during the call, such as a step's timing, the voice and brain route, a tool call with its arguments, or an error. |
| `car` | Optional. The car at the start of the call, or `null` for a call with no car. An object with exactly `year` (a whole number from 1886 to 2100), `make` and `model` (each at most 100 characters), `engine_liters` (a number from 0 to 20), `fuel` (one of `Gasoline`, `Diesel`, `Hybrid`, `PlugInHybrid`, `Electric`, `FlexFuel`, `NaturalGas`, `Propane`, or `Hydrogen`), and `codes` (up to 100 trouble codes from the latest scan, each 1 to 20 characters). Each may be `null` when it is not known. `codes` is `null` for a car that was never scanned and `[]` for a scan with no codes. |
| `tool_answers` | Optional. What each tool answered the model: up to 200 objects with exactly `at_ms` (as for a turn), `tool` (1 to 100 characters), and `answer` (at most 4,000 characters). |

- A field outside this table gets `400`, so an audio field is refused. No string may hold a null byte.
- An upload with no `log` comes from an app built before the field, and its row keeps an empty log. A `log` that is `null` gets `400`. The same holds for `tool_answers`. An upload with no `car` keeps `null`.
- The 4,000,000-byte body cap applies. A transcript at every limit at once, 1,000 turns of 20,000 characters and 5,000 log lines of 500 characters, holds over 22,000,000 bytes and gets `413`. The phone must keep a call's upload under the cap.
- A turn whose text holds a VIN, by [the VIN check](#the-vin-check), is withheld: the row keeps the other turns and counts the withheld ones in `turns_withheld`. A log line that holds a VIN is withheld in the same way and counted in `log_withheld`, and a tool answer in `tool_answers_withheld`. A VIN in `call_id`, `app_version`, a tool name, or the car's `make`, `model`, or `codes` refuses the upload. The phone sends no VIN, and the row keeps no VIN or VIN hash.
- The row in `call_transcripts` keeps the install id, the fields above, `turns_withheld`, `log_withheld`, `tool_answers_withheld`, and `uploaded_at`. `(install_id, call_id)` is unique, so a retried upload stores nothing new.
- Under the install's lock, a new call counts the install's transcripts uploaded today. At 50 it gets `429` and nothing is stored. A repeat of a stored call still answers `200`. The cap is `CallTranscript::DAILY_LIMIT`.
- Each upload logs `call_transcript stored`, `call_transcript repeated`, or `call_transcript refused`, and each delete logs `call_transcripts deleted=<count>`. The log filter hides the turns, the voice log, the car, and the tool answers.
- A transcript is kept until 1 year after it was uploaded or after its call started, whichever comes first, `CallTranscript::KEPT_FOR`. [The daily expiry](#the-daily-expiry) deletes it.

### Read the transcripts

- `GET /call_transcripts?since=<ISO 8601 time>` with `X-Otto-Admin-Key` answers `200` with `transcripts`, up to 200 rows uploaded from that time on, oldest first, and `next`, paged as [the feedback](#read-the-feedback) is, in `uploaded_at` and then `id` order. Each row holds `id`, `uploaded_at`, `install_id`, `call_id`, `started_at`, `length_ms`, `app_version`, `platform`, `tools`, `car`, `turns_withheld`, `turn_count`, `log_withheld`, `log_lines`, the number of log lines kept, `tool_answers_withheld`, and `tool_answer_count`, without the turns, the log, or the tool answers.
- `GET /call_transcripts/<id>` with the key answers `200` with the fields of a listed row except `turn_count`, `log_lines`, and `tool_answer_count`, and with `turns`, `log`, and `tool_answers`, or `404` for an id that is not there.
- The key is `FEEDBACK_READ_KEY`, with the same rules as for feedback. Without it, both routes answer `404`.

## Diagnosis outcomes

The [eval-set plan](../docs/proposals/eval-set.md#e6-upload-outcomes-and-score-them) scores how often Otto's ranked repair kinds matched the fix that a later scan confirmed. Kevin agreed on 2026-12-19 that the phone sends each outcome under **Help improve Otto**. The phone posts each outcome once, as a JSON object with exactly these fields.

| Field | Type |
| --- | --- |
| `outcome_id` | The phone's id for the outcome, a UUID such as `7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35`. |
| `car` | An object with exactly `year`, `make`, `model`, `engine_liters`, and `fuel`, by the rules of the transcript `car`. Each may be `null`. It has no codes and no VIN. |
| `codes` | The trouble codes of the diagnosis, 1 to 100, each 1 to 20 characters. |
| `ranked` | The repair kinds that Otto ranked, most likely first, 1 to 5 different kinds. |
| `fixed` | The repair kind of the logged fix. |
| `result` | `confirmed` when a later scan showed none of the codes, or `failed` when one came back. |
| `days_to_result` | Whole days from the fix to the scan that confirmed or failed it, from 0 to 3,650. |
| `app_version`, `platform` | As for a transcript. |

- A repair kind is snake case, such as `vacuum_leak`, at most 40 characters. The backend checks the form only, so it holds no copy of the phone's `RepairKind` table, and a kind added to the app needs no backend change.
- A field outside this table gets `400`. A VIN in the car's `make` or `model` or in `codes` gets `400`.
- The row in `diagnosis_outcomes` keeps the install id, the fields above, and `uploaded_at`. `(install_id, outcome_id)` is unique, so a retried upload stores nothing new.
- Under the install's lock, a new outcome counts the install's outcomes uploaded today. At 20 it gets `429` and nothing is stored. A repeat of a stored outcome still answers `200`. The cap is `DiagnosisOutcome::DAILY_LIMIT`.
- Each upload logs `diagnosis_outcome stored`, `diagnosis_outcome repeated`, or `diagnosis_outcome refused`. The log filter hides the car and the codes.
- An outcome is kept for 1 year after it was uploaded, `DiagnosisOutcome::KEPT_FOR`. [The daily expiry](#the-daily-expiry) deletes it, and `DELETE /install` deletes it with the install.

### Read the outcomes

`GET /diagnosis_outcomes?since=<ISO 8601 time>` with `X-Otto-Admin-Key` answers `200` with `outcomes`, up to 200 rows uploaded from that time on, oldest first, and `next`, paged as [the feedback](#read-the-feedback) is. Each row holds `id`, `uploaded_at`, and the fields above, without the install id. The key is `FEEDBACK_READ_KEY`. `tools/evals/score.py` reads them and prints the score.

## The daily expiry

`DailyExpiry`, in `app/jobs/daily_expiry.rb`, deletes expired feedback, expired call transcripts, and expired diagnosis outcomes when the Rails server boots and every 24 hours after, from a thread in the Puma process. `config/initializers/daily_expiry.rb` starts it in a server, not in a console, a test, or a migration. Each kind logs `feedback_expiry deleted=<count>`, `transcript_expiry deleted=<count>`, or `outcome_expiry deleted=<count>`. A failed kind logs `<kind> failed error=<class>`, the other kinds still run, and the next run tries again. Any error but a shutdown keeps the loop alive. One thread is enough because the Lightsail service runs one process at scale 1. A deploy restarts the server, which runs it at once. No cron or second container is needed.

## Configuration

| Variable | Use |
| --- | --- |
| `DATABASE_URL` | The Postgres database. Production reads it and nothing else, so the database host can change without a code change, and fails to boot without it. Development and test default to the local `backend_development` and `backend_test` databases. |
| `SECRET_KEY_BASE` | Rails' own secret. Production has no `credentials.yml.enc`. |
| `DAILY_TURN_LIMIT` | Voice turns per install per day, at least 1. Production fails to boot without it or below 1. Kevin set it to 100 for the first testers on 2026-12-12. |
| `VIN_HASH_KEY` | The key for VIN hashes, at least 64 characters, from `openssl rand -hex 32`. Production fails to boot without it. Keep it: a new key gives every car and its codes a new hash, so a consult after the change does not reuse an answer saved before it. Development and test use a fixed key that is not a secret. |
| `GEMINI_API_KEY` | The Gemini key that the relay adds. Production fails to boot without it. |
| `FEEDBACK_READ_KEY` | The admin key for `GET /feedback`, `GET /call_transcripts`, `GET /call_transcripts/<id>`, and `GET /diagnosis_outcomes`, from `openssl rand -hex 32`, at least 32 bytes. Optional. Without it, all four answer `404`. See [read the feedback](#read-the-feedback). |
| `CARTESIA_API_KEY`, `GOOGLE_TOKEN_MINTER_KEY`, `VERTEX_CALLER_SERVICE_ACCOUNT`, `VERTEX_PROJECT` | The direct voice settings: the Cartesia API key, the JSON key of the Google service account that mints Vertex tokens, the email of the service account that the tokens act as, and the Google Cloud project id. Optional. Without all four, `POST /voice_tokens` answers `503`. See [direct voice](../docs/direct-voice.md#set-it-up). |
| `VERTEX_REGION` | The Vertex AI location of the model calls. Optional, `global` when unset. |
| `BEDROCK_TOKEN_ACCESS_KEY_ID`, `BEDROCK_TOKEN_SECRET_ACCESS_KEY` | The access key of the IAM user that signs Bedrock keys. Optional. Without both, `POST /voice_tokens` leaves out `bedrock`. |
| `CARTESIA_ADMIN_API_KEY` | A Cartesia admin key, `sk_car_admin_...`, for this month's credits on the control center. Optional. See [the control center](../docs/control-center.md#set-it-up). |
| `AWS_COST_ACCESS_KEY_ID`, `AWS_COST_SECRET_ACCESS_KEY` | The `otto-cost-reader` access key from `infra/cost-reader.yaml`, for this month's AWS cost on the control center. Optional. |
| `MONTHLY_SPEND_CAP_CENTS` | The [monthly spend cap](#the-monthly-spend-cap) for each install, in cents. Optional, 300 when unset. A value below 1 refuses to boot. Set it with `gh variable set MONTHLY_SPEND_CAP_CENTS --repo kevinmyo-code/carwiz --body 1000` and run **Deploy backend**. |
| `DAILY_TALK_MINUTES` | The direct voice talk minutes for each install each UTC day. Optional, 30 when unset. A value below 1 refuses to boot. Set it with `gh variable set DAILY_TALK_MINUTES --repo kevinmyo-code/carwiz --body 45` and run **Deploy backend**. |
| `RAILS_MAX_THREADS` | Puma threads. The database gets 2 more connections, for the vehicle knowledge fetches. The deploy sets 16, because each relayed stream holds a Puma thread until it ends. |

Production logs at `info` and ignores `RAILS_LOG_LEVEL`. At `debug`, Rails would log SQL and the body of a request that does not parse.

## Request logs

Kevin ruled on 2026-12-13, in #186, that no log line holds an IP address.

- `RequestLogger`, in `lib/request_logger.rb`, replaces `Rails::Rack::Logger`. Its `Started` line keeps the method, the filtered path, and the time, and drops the client address. The request id is the tag on each line. The speech socket's upgrade request gets the same line.
- Nothing reads `request.remote_ip`, so Rails never raises its IP spoofing error, whose message names the addresses in `Client-IP` and `X-Forwarded-For`. Code that reads `remote_ip` must not log it.
- `config/puma.rb` prepends `PumaErrorTitle`, in `lib/puma_error_title.rb`, to Puma's error logger. A Puma error line keeps the time, the method, the path, and the error class. It drops the address and the error message, because a parse error's message repeats the request headers.
- With `PUMA_DEBUG` set, Puma also dumps each failed request's headers, `X-Forwarded-For` among them. Production does not set it.
- The path keeps its query string. `GET /vehicle_knowledge` puts the car's make, model, and year in it, which the log filter does not hide.
- `test/integration/request_log_privacy_test.rb` sends IPv4 and IPv6 addresses through a real Puma server and checks that no line holds them.

Lightsail keeps the container log for 3 to 4 days. See [how long the container log is kept](../docs/aws-setup.md#how-long-the-container-log-is-kept).

## Run the tests

Start Postgres on localhost, then run the commands below. Set `DATABASE_URL` when Postgres runs elsewhere.

```
cd backend
bundle install
RAILS_ENV=test bin/rails db:prepare test
```

The security checks need no database.

```
cd backend
bin/brakeman --quiet --no-pager --exit-on-warn --exit-on-error
bin/bundler-audit
```

Brakeman scans the app code. Bundler-audit checks `Gemfile.lock` against the advisory database. Both fail on any finding. A finding that does not apply goes in `config/brakeman.ignore` or `config/bundler-audit.yml` with the reason.

The `backend` job in `.github/workflows/checks.yml` runs both checks, then runs the same tests against a Postgres container, then builds the `Dockerfile` and checks that the container answers.

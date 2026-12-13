# Otto backend

A Rails API app. It registers installs of the phone app, checks them, deletes them on request, limits voice turns per install, stores voice turn records, relays the voice cascade's Gemini calls with the Gemini key, and runs consults on `gemini-4-neon`. See [the architecture](../docs/architecture.md#the-backend-holds-keys-and-limits).

## Endpoints

| Request | Answer |
| --- | --- |
| `POST /installs` | `201` with `install_id` and `token`. The token is shown once. The backend keeps only its SHA-256 digest. |
| `GET /install` | `200` with `install_id`, `turns_today`, and `daily_turn_limit`. |
| `DELETE /install` | `204` after the install, its usage turns, its turn records, and its consults are deleted in one transaction. The token then stops working, so a repeat gets `401`. The server keeps no trace of a deleted token, so it cannot tell it from an unknown one. A phone that retries a delete and gets `401` can treat the install as gone. The phone calls it from **Delete my data** in Settings. |
| `POST /usage/turns` with `turn_id` | `201` when the turn is counted, or when a repeat past its limits is charged again, `200` when that `turn_id` was already counted and may repeat free, `429` when today's limit is reached. Each answer holds `turns_today` and `daily_turn_limit`. See [repeated turn ids](#repeated-turn-ids). |
| `POST /turn_records` with `records` | `201` with `stored` and `repeated` counts. A `turn_id` already stored for the install is not stored again and counts as repeated. `400` with `error` refuses the whole batch, and nothing in it is stored. |
| `POST /consults` with `why`, `question`, `car`, `codes`, and `facts` | `201` with `answer`, `reused` false, `consults_today`, and `daily_consult_limit` after `gemini-4-neon` answers. `200` with the same fields and `reused` true when the same car and codes were answered in the last 7 days. `409` with `in_progress` true, `consults_today`, and `daily_consult_limit` while a consult on the same car and codes is still running. `429` with `consults_today` and `daily_consult_limit` at the daily cap. `502` when the model gives no answer, `504` when Gemini does not answer, and `400` for a body that is not valid or holds a VIN. See [consults](#consults). |
| `HEAD /gemini/` | `204` after Rails opens its connection to Gemini, so the first turn of a call does not wait for it. |
| `POST /gemini/v1beta/models/<model>:streamGenerateContent?alt=sse` | Gemini's answer, relayed as it streams. See [the Gemini relay](#the-gemini-relay). |
| `GET /gemini/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent` | A WebSocket to Gemini's speech-to-text, relayed frame by frame. |
| `GET /up` | `200` when the app boots. |

Every request except `POST /installs` and `GET /up` sends `Authorization: Bearer <token>`. A missing or unknown token gets `401`. So does a request whose install is deleted after its token is checked and before it writes, such as a second `DELETE /install`, a `POST /usage/turns`, a relayed model or speech call, a speech-to-text socket, or a `POST /turn_records` that races a delete. It leaves no row behind. A socket that opened before the delete stays open until it ends. A request body over 4,000,000 bytes gets `413` before it is parsed, or over 20,000,000 bytes under `/gemini/`, because a model call carries the call's photos. A day is a UTC day.

## The Gemini relay

Kevin ruled on 2026-12-12 that the phone reaches Gemini through Rails. Rails adds the key, checks the install token, and counts turns. The call loop, the prompts, the tool calls, and the car's data stay on the phone. Rails forwards only these calls, and answers `404` to any other model or path.

| Leg | Model | Transport | Before Rails forwards it |
| --- | --- | --- | --- |
| `model` | `gemini-3.5-flash-lite` | `POST`, server-sent events | Counts the turn named in `X-Otto-Turn` by the `POST /usage/turns` rule. A turn already counted passes free within the [repeat rules](#repeated-turn-ids), so each tool round of a turn costs nothing. Over the limit: `429`. No `X-Otto-Turn`: `400`. |
| `speech` | `gemini-3.8-flash-tts` | `POST`, server-sent events | A turn in `X-Otto-Turn` that was never counted is counted by the `POST /usage/turns` rule, so the greeting need not wait for the phone's count. Over the limit: `429`. A turn counted before must have been counted or repeated in the last 10 minutes, or `403`. No `X-Otto-Turn`: `400`. |
| `live` | `gemini-transcribe-live-1`, and `gemini-3.5-transcribe-live` until every phone runs the new app | WebSocket | Today's turns must be under the limit, or `429`. The install holds at most 2 sockets at once. A third socket closes the install's oldest one. The first frame must be a `setup` for one of these models, or Rails closes the socket with `1008`. |

- Rails reads a `POST` body whole, up to 20,000,000 bytes even when it is chunked, then streams Gemini's answer to the phone chunk by chunk. Puma corks the socket of a streamed answer on Linux, which holds a small chunk for up to 200 ms, so the relay uncorks it and each chunk leaves at once. A WebSocket is relayed frame by frame in both directions.
- Rails relays Gemini's status and body. A Gemini that does not answer gets `504`. A stream that Gemini cuts short is cut short to the phone too, so the phone sees an error and never a clean empty answer. A WebSocket that Gemini refuses gets `502`.
- Rails pings the phone's WebSocket every 5 seconds, so a quiet socket survives a proxy's idle timeout. A phone that has answered no ping for 15 seconds has left, perhaps without a close. At the next ping, within 20 seconds, Rails closes its socket and Gemini's. `config.x.speech_socket_ping_s` and `config.x.speech_socket_silent_s` set the two times. A socket that Rails closes this way logs `reclaimed=phone_silent`, and one closed by a newer socket logs `reclaimed=newer_socket`.
- The phone posts `POST /usage/turns` only for speech that comes before any model request of its turn: Otto's greeting and opening question at the start of a call. It sends the post alongside the greeting's speech request, not before it, so a cold connection does not delay the greeting. Whichever reaches Rails first counts the turn, and the other repeats it free. That speech rides on the turn id of the call's first question, so the first question's model requests then repeat it free, and a call costs no extra turn for its opening. A call that ends before the user asks anything still spends that one turn. The relay counts every other turn itself. A post with a `turn_id` that is already counted counts as a repeat.
- Each relayed call writes one log line, `gemini_relay`, with the leg, the status, and the milliseconds spent on each step: `admit` (token and count), `upstream` (until Gemini's headers or the socket opens), `first_byte`, and `total`. The response carries the same steps in `Server-Timing`. No line holds the key, the audio, or the words.

## Consults

Kevin ruled on 2026-12-13, in #158, that Otto may send a hard diagnosis to `gemini-4-neon`. The phone's gate decides whether a consult runs. Rails holds the key, the daily cap, and the saved answers. See [a deeper look](../docs/architecture.md#a-deeper-look-on-gemini-4-neon).

| Field | Type |
| --- | --- |
| `why` | The ground of the spoken offer that the user said yes to: `user_asked`, `offer_after_codes`, or `offer_after_pushback`. Rails trusts it and only logs it. The phone's other gate choices are marked [KEVIN] in [a deeper look](../docs/architecture.md#a-deeper-look-on-gemini-4-neon). |
| `question` | String, up to 1,000 characters, may be empty. |
| `car` | The car's name as the user gave it, 1 to 100 characters. |
| `codes` | Up to 50 trouble codes, such as `P0301`. May be empty. |
| `facts` | The car's facts as text, 1 to 20,000 characters. |

- Rails sends the facts and the question to `gemini-4-neon` with `generateContent`, at the low thinking level, with `maxOutputTokens` 8,192 and the instruction that the timing run in #158 used. It answers with the model's text, without its thoughts.
- A finish other than `STOP` is a failure, and so is a blank answer. A `MAX_TOKENS` finish with a cut off answer is a failure too, so a partial diagnosis is never spoken. A failure gets `502` and gives the consult back. [KEVIN: any finish other than `STOP` fails, not only `MAX_TOKENS`.]
- A consult that saves no answer gives its slot back in an `ensure`, so it does not count toward the cap. That covers a failure, a Gemini error, a reply that is not a JSON object, and a save that raises. A process killed mid-consult leaves its row, but the cap stops counting that row once it is 60 s old.
- A hang-up on the phone cancels the request, but Rails does not notice. It may still finish the call to Gemini and save the answer, which counts as one of the day's consults and is reused if the same car and codes come back within 7 days.
- Under the same lock, an unanswered consult on the same car and codes created in the last 60 s, `Consult::RUNS_FOR`, answers `409` with `in_progress` true and uses no consult. So a redial after a hang-up does not pay for a second call. An older unanswered row is taken to be left by a dead process, and no longer blocks. [KEVIN: an unanswered consult counts as running for 60 s.]
- A consult row keeps the install, the `why`, the UTC day, the answer, and `findings_hmac`, an HMAC-SHA256 under `VIN_HASH_KEY` of the car's name and its sorted codes. The same car and codes reuse an answer saved in the last 7 days, and a reuse uses no consult. A consult with no codes has no `findings_hmac`, so it is never reused. [KEVIN: a consult with no codes is never reused.]
- Under the install's lock, a consult that is not a reuse counts today's answered consults and the unanswered ones still inside the 60 s running window. At 3 it gets `429`. The cap is `Consult::DAILY_LIMIT`. [KEVIN: the cap is a constant, not a setting like `DAILY_TURN_LIMIT`.] The call to Gemini runs after the lock is released.
- Rows older than 7 days are deleted at the install's next consult. `DELETE /install` deletes them all. [KEVIN: an install that never consults again keeps its last answers until it is deleted.]
- A body that holds a VIN anywhere, by the turn records check, gets `400`.
- Each consult writes one log line, `consult`, with the `why`, the outcome (`reserved`, `reused`, `in_progress`, `refused`, or `failed`), and the status. The call to Gemini also writes a `gemini_relay` line with `leg=consult`. The log filter hides the car, the question, the facts, the codes, and the answer, so no line holds them or the key.

## Repeated turn ids

The phone sends one turn id for each question, and every model request of that question repeats it: a guess made before the user stops talking, the final request, and each tool round. A repeat is free within these limits:

- A turn id answers up to 8 model requests for one charge, the first included.
- A repeat must come within 10 minutes of the turn's last allowed request. An allowed repeat restarts those 10 minutes, and so does the speech leg's 10 minutes.

A repeat past either limit is charged as a new turn. It counts against today's limit, restarts the 8 requests and the 10 minutes, and is answered. At the daily limit it gets `429` and changes nothing. A fresh repeat with requests left still answers at the daily limit.

The phone can reuse an id for a real question. It sends its guess under the next id before the final transcript, and if speech to text then fails, the next question reuses that id, perhaps much later. Charging the repeat answers that question. An app that resends one id still spends a daily turn for every 8 requests or every 10 minutes.

A turn's row keeps the day of its latest charge and the number of charges on that day, and today's usage is the sum of today's charges. A charge on a new UTC day moves the row to that day. A free repeat does not, so a turn that starts just before midnight finishes its tool rounds after it.

## Turn records

A batch holds 1 to 50 records. Each record is a JSON object with exactly these fields, and its JSON is at most 64,000 bytes.

| Field | Type |
| --- | --- |
| `turn_id` | String, 1 to 100 characters. |
| `user_text`, `otto_text` | String, may be empty. |
| `tool_calls` | List of objects with `name` (string), `arguments` (object), and `result` (any JSON). |
| `step_ms` | Object from step name to whole milliseconds, 0 or more. |
| `model`, `prompt_version` | Non-empty string. |
| `vin` | The car's VIN: 17 characters from `0` to `9` and `A` to `Z` without `I`, `O`, or `Q`, in upper case. `null` or absent when no car is known. |

Rails stores the VIN only as `HMAC-SHA256(VIN_HASH_KEY, vin)`, in lowercase hex, in the `vin_hmac` column. It never stores or logs the raw VIN. A plain SHA-256 of a VIN can be brute-forced, so the key stays on the server and the phone sends the VIN over TLS. A `vin_sha256` or `vin_hmac` field from the phone is refused.

A record that holds a VIN anywhere outside the `vin` field is refused, so a VIN cannot reach the database inside a transcript or a tool result. The check looks in every string, key and value, for a run of 17 VIN characters in either case that holds at least one letter, follows no letter, digit, or dot, and is followed by no letter or digit. Numbers are not checked, so a long reading is never taken for a VIN. The phone must keep VINs out of the text it uploads. The log filter masks any request parameter whose value passes the same check, whatever its name.

No string may hold a null byte, because Postgres cannot store one. `DELETE /install` deletes an install's records with the install. Consent and retention are open decisions, so nothing else deletes records yet, and the endpoint must not reach testers before Kevin rules on them.

## Configuration

| Variable | Use |
| --- | --- |
| `DATABASE_URL` | The Postgres database. Production reads it and nothing else, so the database host can change without a code change, and fails to boot without it. Development and test default to the local `backend_development` and `backend_test` databases. |
| `SECRET_KEY_BASE` | Rails' own secret. Production has no `credentials.yml.enc`. |
| `DAILY_TURN_LIMIT` | Voice turns per install per day, at least 1. Production fails to boot without it or below 1. Kevin set it to 100 for the first testers on 2026-12-12. |
| `VIN_HASH_KEY` | The key for VIN hashes, at least 64 characters, from `openssl rand -hex 32`. Production fails to boot without it. Keep it: a new key gives every car a new hash, so records from before and after the change no longer match. Development and test use a fixed key that is not a secret. |
| `GEMINI_API_KEY` | The Gemini key that the relay adds. Production fails to boot without it. |
| `RAILS_MAX_THREADS` | Puma threads and database connections. The deploy sets 16, because each relayed stream holds a Puma thread until it ends. |

Production logs at `info` and ignores `RAILS_LOG_LEVEL`. At `debug`, Rails would log SQL and the body of a request that does not parse.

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

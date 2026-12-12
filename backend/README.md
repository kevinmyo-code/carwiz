# Otto backend

A Rails API app. It registers installs of the phone app, checks them, limits voice turns per install, and stores voice turn records. See [the architecture](../docs/architecture.md#the-backend-holds-keys-and-limits).

## Endpoints

| Request | Answer |
| --- | --- |
| `POST /installs` | `201` with `install_id` and `token`. The token is shown once. The backend keeps only its SHA-256 digest. |
| `GET /install` | `200` with `install_id`, `turns_today`, and `daily_turn_limit`. |
| `POST /usage/turns` with `turn_id` | `201` when the turn is counted, `200` when that `turn_id` was already counted, `429` when today's limit is reached. Each answer holds `turns_today` and `daily_turn_limit`. |
| `POST /turn_records` with `records` | `201` with `stored` and `repeated` counts. A `turn_id` already stored for the install is not stored again and counts as repeated. `400` with `error` refuses the whole batch, and nothing in it is stored. |
| `GET /up` | `200` when the app boots. |

Every request except `POST /installs` and `GET /up` sends `Authorization: Bearer <token>`. A missing or unknown token gets `401`. A request body over 4,000,000 bytes gets `413` before it is parsed. A day is a UTC day.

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

No string may hold a null byte, because Postgres cannot store one. Consent and retention are open decisions, so nothing deletes records yet, and the endpoint must not reach testers before Kevin rules on them.

## Configuration

| Variable | Use |
| --- | --- |
| `DATABASE_URL` | The Postgres database. Production reads it and nothing else, so the database host can change without a code change, and fails to boot without it. Development and test default to the local `backend_development` and `backend_test` databases. |
| `SECRET_KEY_BASE` | Rails' own secret. Production has no `credentials.yml.enc`. |
| `DAILY_TURN_LIMIT` | Voice turns per install per day, at least 1. Production fails to boot without it or below 1. Kevin set it to 100 for the first testers on 2026-12-12. |
| `VIN_HASH_KEY` | The key for VIN hashes, at least 64 characters, from `openssl rand -hex 32`. Production fails to boot without it. Keep it: a new key gives every car a new hash, so records from before and after the change no longer match. Development and test use a fixed key that is not a secret. |

Production logs at `info` and ignores `RAILS_LOG_LEVEL`. At `debug`, Rails would log SQL and the body of a request that does not parse.

## Run the tests

Start Postgres on localhost, then run the commands below. Set `DATABASE_URL` when Postgres runs elsewhere.

```
cd backend
bundle install
RAILS_ENV=test bin/rails db:prepare test
```

The `backend` job in `.github/workflows/checks.yml` runs the same tests against a Postgres container, then builds the `Dockerfile` and checks that the container answers.

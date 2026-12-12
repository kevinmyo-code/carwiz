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
| `vin_sha256` | Lowercase hex SHA-256 of the VIN, or `null` or absent when no car is known. A raw VIN, or a `vin` field, is refused. |

No string may hold a null byte, because Postgres cannot store one. Consent and retention are open decisions, so nothing deletes records yet, and the endpoint must not reach testers before Kevin rules on them.

## Configuration

| Variable | Use |
| --- | --- |
| `DATABASE_URL` | The Postgres database. Production reads it and nothing else, so the database host can change without a code change, and fails to boot without it. Development and test default to the local `backend_development` and `backend_test` databases. |
| `SECRET_KEY_BASE` | Rails' own secret. Production has no `credentials.yml.enc`. |
| `DAILY_TURN_LIMIT` | Voice turns per install per day, at least 1. Production fails to boot without it or below 1. Kevin sets the value. |

## Run the tests

Start Postgres on localhost, then run the commands below. Set `DATABASE_URL` when Postgres runs elsewhere.

```
cd backend
bundle install
RAILS_ENV=test bin/rails db:prepare test
```

The `backend` job in `.github/workflows/checks.yml` runs the same tests against a Postgres container, then builds the `Dockerfile` and checks that the container answers.

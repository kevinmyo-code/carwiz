# Otto backend

A Rails API app. It registers installs of the phone app, checks them, and limits voice turns per install. See [the architecture](../docs/architecture.md#the-backend-holds-keys-and-limits).

## Endpoints

| Request | Answer |
| --- | --- |
| `POST /installs` | `201` with `install_id` and `token`. The token is shown once. The backend keeps only its SHA-256 digest. |
| `GET /install` | `200` with `install_id`, `turns_today`, and `daily_turn_limit`. |
| `POST /usage/turns` with `turn_id` | `201` when the turn is counted, `200` when that `turn_id` was already counted, `429` when today's limit is reached. Each answer holds `turns_today` and `daily_turn_limit`. |
| `GET /up` | `200` when the app boots. |

Every request except `POST /installs` and `GET /up` sends `Authorization: Bearer <token>`. A missing or unknown token gets `401`. A day is a UTC day.

## Configuration

| Variable | Use |
| --- | --- |
| `DATABASE_URL` | The Postgres database. Production reads it and nothing else, so the database host can change without a code change. |
| `SECRET_KEY_BASE` | Rails' own secret. Production has no `credentials.yml.enc`. |
| `DAILY_TURN_LIMIT` | Voice turns per install per day. Production fails to boot without it. Kevin sets the value. |

## Run the tests

Start Postgres, then run:

```
cd backend
bundle install
DATABASE_URL=postgres://postgres@localhost:5432/backend_test bin/rails db:prepare test
```

The `backend` job in `.github/workflows/checks.yml` runs the same tests against a Postgres container, then builds the `Dockerfile` and checks that the container answers.

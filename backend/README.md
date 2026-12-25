# Otto backend

A Rails API app. It registers installs of the phone app, checks their tokens and [that they run the real app](#app-check), deletes them on request, links them to Google and Apple accounts, keeps the sealed records that sync the phones of one user, hands out direct voice keys under daily and monthly caps, counts alert turns, stores call transcripts with their voice logs, the phone's diagnostic logs, diagnosis outcomes, user feedback, and the website's tester requests, runs consults on Claude Opus 5.6 through Anthropic's own API, and serves each car's NHTSA recalls and complaint counts. See [the architecture](../docs/architecture.md#the-backend-holds-keys-and-limits).

## Endpoints

| Request | Answer |
| --- | --- |
| `GET /app_versions/android` and `GET /app_versions/ios` | `200` with `minimum_build`, `recommended_build`, and `store_url`, each `null` when it is not set. It takes no token, so a phone whose install is gone can still learn that it must update. See [make people update](../docs/release.md#make-people-update). |
| `POST /installs` | Takes an optional `device`, `phone` or `test_lab`, and `phone` when it is missing. `400` for any other value. `201` with `install_id` and `token`. The token is shown once. The backend keeps only its SHA-256 digest. `429` after 10 sign-ups from one address in an hour, `InstallsController::SIGN_UPS_PER_HOUR`. See [limits by address](#limits-by-address). |
| `GET /install` | `200` with `install_id`. No app calls it. It checks a token by hand. |
| `DELETE /install` | `204` after the install, its app check, its usage turns, its consults, its feedback, its call transcripts, its diagnostic logs, its diagnosis outcomes, and its push registration and watched cars are deleted in one transaction. The user that it was signed in to stays, even with no install left, because [the approved spec](../docs/design/switchboard.md#account) keeps the account on **Delete my data**. The token then stops working, so a repeat gets `401`. The server keeps no trace of a deleted token, so it cannot tell it from an unknown one. A phone that retries a delete and gets `401` can treat the install as gone. The phone calls it from **Delete my data** in Settings. |
| `POST /sign_in/nonce` | `201` with `nonce` and `expires_in`, 600 seconds. A new nonce replaces the install's last one. `429` after 20 in an hour from the install or 60 from one address. See [sign-in](#sign-in). |
| `POST /sign_in` with `provider`, `google` or `apple`, `id_token`, and for Apple `authorization_code` | `200` with `user_id`, `name`, and `new_user` once the token checks out and the install is linked to the user. It uses up the install's nonce whatever the answer. `401` with `error: no_nonce` when the install holds no live nonce, and with `error: invalid_token` when the token fails a check or Apple refuses the code. `400` with `error: unknown_provider`. `503` with `error: provider_not_configured` when the provider has no client id, or Apple has no [key to revoke with](#apple-tokens), and with `error: provider_unavailable` when its keys cannot be fetched or Apple does not exchange the code. `429` like `POST /sign_in/nonce`. See [sign-in](#sign-in). |
| `DELETE /sign_in` | `204` after the install is unlinked from its user. The user and its other installs stay. A repeat also answers `204`. |
| `GET /profile` | `200` with `user_id` and `name`. `403` with `error: not_signed_in` when the install has no user. |
| `PATCH /profile` with `name` | `200` with `user_id` and the new `name`. `400` with `error` when the name, with spaces trimmed, is not 1 to 80 characters or holds a control character, a line break, or a bidirectional override. `403` when the install has no user. |
| `DELETE /account` | `204` after the user and every install linked to it are deleted in one transaction, each install with all its data, as `DELETE /install` deletes it. The user's sync key and synced records go with the user. For an Apple user, Rails then asks Apple to revoke the user's authorization, and answers `204` whether or not Apple does. See [Apple tokens](#apple-tokens). An install that signed out of the user keeps its data. `403` when the install has no user. |
| `POST /sync/key` | `200` with `user_id`, `key_id`, and `key`, the user's 32-byte sync key in base64. The first ask makes the key. `503` with `error: sync_not_configured` when `SYNC_KEY_SECRET` is not set or does not open the stored key. `403` when the install has no user. `429` after 600 sync requests in an hour from the install. See [account sync](#account-sync). |
| `GET /sync/garage` and `GET /sync/memory` with `key_id` and `after` | `200` with one page of the records that changed after number `after`, oldest change first: `head`, `more`, and `records`, each with `id` and `sealed`, which is `null` for a deleted record. `409` with `error: start_over` when `key_id` is not the user's key or `after` is past the newest change. An `after` past the newest change also gives the key a new id. `400` with `error` when either one is missing or not valid. `403` and `429` like `POST /sync/key`. See [account sync](#account-sync). |
| `POST /sync/garage` and `POST /sync/memory` with `key_id`, `after`, and `records` | `200` with `head`, the number of the last record stored. `409` with `error: behind` and `head` when the store has changes after `after`, and with `error: start_over` as for the pull. `413` with `error: full` when the store would pass its limits. `429` with `error: too_many_sync_bytes` when the push would take the user past 60,000,000 sealed bytes stored in an hour. `400` with `error` for a body that is not valid. Nothing is stored unless the answer is `200`. `403` and `429` like `POST /sync/key`. See [account sync](#account-sync). |
| `POST /usage/turns` with `turn_id` and `kind: alert` | `201` when the [alert turn](#alert-turns) is counted, or when a repeat past its limits is charged again, `200` when that `turn_id` was already counted and may repeat free, `429` when today's alert cap is reached. Each answer holds `alert_turns_today` and `daily_alert_turn_limit`. `400` without `kind: alert`. `409` when that `turn_id` was counted as a voice key. See [repeated turn ids](#repeated-turn-ids). |
| `GET /vehicle_knowledge?make=<make>&model=<model>&model_year=<year>` | `200` with the car's NHTSA recalls and complaint counts. `404` with `matched_as: none` when NHTSA lists no such model for that make and year. `503` with no copy cached: `status: loading` when NHTSA does not answer within 3 seconds, or another lookup of the car is fetching it, and `status: unavailable` when the fetch failed or could not start. `429` with `Retry-After` after 30 lookups by the install in this UTC hour. `400` when the make or model is empty or longer than 64 characters, or the year is not from 1950 to two years ahead. A lookup is not a voice turn. See [vehicle knowledge](#vehicle-knowledge). |
| `POST /consults` with `why`, `question`, `car`, `codes`, `facts`, and optionally `talk` | `201` with `answer`, `sources` when the request had a `talk`, `reused` false, `consults_today`, and `daily_consult_limit` after Claude Opus 5.6 answers. `200` with the same fields and `reused` true when the same car and codes, and with a `talk` the same question and owner's words, were answered in the last 7 days. `409` with `in_progress` true, `consults_today`, and `daily_consult_limit` while a consult on the same car and codes is still running. `429` with `consults_today` and `daily_consult_limit` at the install's daily cap, or with `why: all_installs_limit` at the cap of all installs. `403` with `why: app_check` when the [app check](#app-check) refuses the install. `502` when the model gives no answer, `503` when too many consults are running, `504` when Anthropic does not answer, and `400` for a body that is not valid, or that holds a VIN outside its `talk`. See [consults](#consults). |
| `POST /feedback` with `type`, `summary`, `user_said`, `app_version`, `platform`, and for a problem `turn_marks` | `201` with no body when the feedback is stored. Stored feedback also opens a GitHub issue, and a GitHub failure still answers `201`. See [feedback issues](#feedback-issues). `400` with `error` for a body that is not valid or holds a VIN, and nothing is stored. `429` with `feedback_today` and `daily_feedback_limit` after 10 in a UTC day, or with `why: all_installs_limit` once all installs together fill the day. See [feedback](#feedback). |
| `GET /feedback?since=<time>` with `X-Otto-Admin-Key` | `200` with `feedback` for the admin key. `404` without it. See [read the feedback](#read-the-feedback). |
| `POST /call_transcripts` with one call's transcript | `201` when it is stored, `200` when that `call_id` is already stored for the install, which keeps the first copy. `400` with `error` for a body that is not valid, and nothing is stored. `429` with `transcripts_today` and `daily_transcript_limit` after 50 new calls in a UTC day, or with `why: all_installs_limit` after 2,000 new calls or 25 MB for all installs together. See [call transcripts](#call-transcripts). |
| `DELETE /call_transcripts` | `204` after every transcript of the install is deleted. The install stays. The phone calls it from **Delete my uploaded transcripts** and **Delete all calls**. |
| `DELETE /call_transcripts/<call_id>` | `204` after that call's transcript is deleted, or when the install has none with that id. The phone calls it when the user deletes one call. |
| `PUT /call_transcripts/<call_id>/rating` with `verdict` and `why` | `204` when the rating is stored with the install's transcript of that call. The latest rating wins. `400` with `error` for a body that is not valid. `410` when the install has no transcript of that call, so the phone drops the rating. See [call ratings](#call-ratings). |
| `GET /call_transcripts?since=<time>` and `GET /call_transcripts/<id>` with `X-Otto-Admin-Key` | `200` with a page of transcripts, or one transcript with its turns and its voice log, for the admin key. `404` without it. See [read the transcripts](#read-the-transcripts). |
| `POST /diagnostic_logs` with one batch of the phone's diagnostic log | `201` when it is stored, `200` when that `batch_id` is already stored for the install, which keeps the first copy. `400` with `error` for a body that is not valid, and nothing is stored. `429` with `diagnostic_logs_today` and `daily_diagnostic_log_limit` after 60 new batches in a UTC day, or with `why: all_installs_limit` after 20,000 new batches or 50 MB for all installs together. See [diagnostic logs](#diagnostic-logs). |
| `DELETE /diagnostic_logs` | `204` after every diagnostic log batch of the install is deleted. The install stays. |
| `GET /diagnostic_logs?since=<time>` and `GET /diagnostic_logs/<id>` with `X-Otto-Admin-Key` | `200` with a page of batches, or one batch with its lines, for the admin key. `404` without it. See [read the diagnostic logs](#read-the-diagnostic-logs). |
| `PUT /diagnosis_outcomes/<outcome_id>` with one diagnosis case | `201` when the case is new, `200` when it replaces the install's stored copy. `400` with `error` for a body that is not valid or holds a VIN, and nothing changes. `429` with `outcomes_today` and `daily_outcome_limit` for a new case after 20 new ones in a UTC day. See [diagnosis outcomes](#diagnosis-outcomes). |
| `POST /diagnosis_outcomes` with one judged outcome | The route of app versions before the `PUT`. `201` when it is stored, `200` when that `outcome_id` is already stored for the install, which keeps the first copy. `400` with `error` for a body that is not valid or holds a VIN, and nothing is stored. `429` with `outcomes_today` and `daily_outcome_limit` after 20 new outcomes in a UTC day. See [diagnosis outcomes](#diagnosis-outcomes). |
| `GET /repair_cases?use=<use>&since=<time>` with `X-Otto-Admin-Key` | `200` with a page of clean repair cases that allow the use. `400` for an unknown use or a bad `since`. `404` without the key. See [read the repair cases](#read-the-repair-cases). |
| `GET /voice_tokens` | `200` with `bedrock.region`, where the next voice key works, `anthropic.ready` true when the server can ask Anthropic for a token, and `app_check` with a `challenge` and its `nonce` when the backend wants an [app check](#app-check). It mints no key and counts nothing. The phone asks it when the home screen opens. `403` with `why: test_device` for an install that [says it is a test device](#robots). |
| `POST /voice_tokens` | `201` with `expires_in`, a Cartesia access token in `cartesia.token`, a Bedrock short-term key in `bedrock.key` with its `bedrock.region`, an Anthropic access token in `anthropic.token` when Anthropic gave one, `voice_keys_today`, `daily_voice_key_limit`, `talk_seconds_today`, `daily_talk_minutes`, and `resets_at`. A minted answer also holds `spend_cents_this_month` and `monthly_spend_cap_cents`, and `app_check` with a `challenge` and its `nonce` when the backend wants an [app check](#app-check). `403` with `why: app_check` and the same `app_check` when the app check refuses the install. `429` with `why` once this month's estimated spend reaches the cap (`spend_limit`), today's talk reaches the daily minutes (`talk_limit`), after 48 keys in a UTC day (`daily_limit`), after 500 keys for all installs together in a UTC day (`all_installs_limit`), or after 120 requests from one address in a clock hour (`address_limit`), each with `resets_at`. `502` when Cartesia refuses or does not answer. `503` naming the missing secrets when the deploy lacks `CARTESIA_API_KEY` or the Bedrock secrets. See [direct voice keys](#direct-voice-keys). |
| `POST /app_checks` with `platform`, `challenge`, and a proof | `200` with `outcome`, `passed`, `failed`, or `undecided`. `400` with `error` when the body is not valid, or when the challenge is another install's or more than 10 minutes old. `429` with `error: too_many_app_checks` after 20 in an hour from the install or 60 from one address. See [app check](#app-check). |
| `POST /voice_talk` with `call_id` and `seconds` | `200` with `talk_seconds_today`, `daily_talk_minutes`, and `resets_at`. The phone reports how long a direct voice call has talked so far. See [direct voice keys](#direct-voice-keys). |
| `POST /account_stops` with `service` and `reason` | `204` once the report is read, whether or not it opened an issue. `400` for a body that is not exactly one known pair. `403` with `why: test_device` for an install that [says it is a test device](#robots), or `why: app_check` when the [app check](#app-check) refuses the install. The phone reports that a vendor's account refuses to serve calls. See [account stops](#account-stops). |
| `GET /admin/metrics` with `X-Otto-Admin-Key` | `200` with users, this month's calls and estimated spend, 30 days of daily counts, the heaviest users, how often Otto's diagnoses were right, how many cases are open, what the repair data holds and allows, feedback counts, the app check, [who opened the data](#who-opened-the-data), and the caps. `404` without the key. See [the business dashboard](#the-business-dashboard). |
| `GET /admin/bills` with `X-Otto-Admin-Key` | `200` with this month's Cartesia credits and AWS costs, each `ok`, `not_set_up`, or `unavailable` with its reason, and a `spend_url` for Anthropic. `404` without the key. See [the business dashboard](#the-business-dashboard). |
| `GET /admin/open_cases` with `X-Otto-Admin-Key` | `200` with `open_cases`, every case that still waits for a repair or its proof, oldest first. `404` without the key. See [the business dashboard](#the-business-dashboard). |
| `GET /admin/wrong_guesses` with `X-Otto-Admin-Key` | `200` with `wrong_guesses`, the cases whose first guess a repair proved wrong, the last sent first, and `listed_at_most`. `404` without the key. See [the business dashboard](#the-business-dashboard). |
| `POST /report_seals` with `sha256` | `201` with `seal`, a signed text that holds the fingerprint, the time, and whether the install has passed the [app check](#app-check). `400` with `error` when `sha256` is not 64 lowercase hex characters. `429` after 20 in an hour from the install or 60 from one address. Nothing is stored. See [report seals](#report-seals). |
| `GET /report` | `200` with the page where a buyer checks a car history PDF. |
| `POST /report_checks` with `sha256` and `seal` | `200` with `outcome`. `unchanged` comes with `sealed_at` and `app_confirmed`. The others are `changed` and `unknown_seal`. `400` when `sha256` is not valid. `429` after 60 in an hour from one address. |
| `GET /admin` | `200` with the control center page. It holds no data until the admin key is typed in. |
| `POST /tester_requests` with `name`, `email`, `phone`, `make`, `year`, and optional `reason` | `201` with `saved` true when the website's form is stored. A second request with the same email keeps the first and is counted. It takes no token. `400` with `saved` false and `error` for answers that are not valid. `413` over 4,000 bytes. `429` after 10 in an hour from one address. `503` when the list holds 2,000 emails. See [tester requests](#tester-requests). |
| `GET /admin/tester_requests` with `X-Otto-Admin-Key` | `200` with every tester request, newest first. `404` without the key. See [tester requests](#tester-requests). |
| `DELETE /admin/tester_requests/<id>` with `X-Otto-Admin-Key` | `204` after that request is deleted, or when there is none with that id. `404` without the key. |
| `PUT /push_registration` with `token`, `platform`, `time_zone`, `app_version`, `recall_alerts`, and `cars` | `204` after the install's push registration and watched cars are replaced. A car sent again keeps the recalls it already knows. A token held by another install moves to this one. `400` with `error` for a body that is not valid: an FCM token of 1 to 4,096 printable characters, `android` or `ios`, an IANA time zone, an app version of 1 to 32 characters, `recall_alerts` true or false, and at most 10 cars. A car whose make, model, or model year `GET /vehicle_knowledge` would refuse is left out, and the others are kept. See [push notifications](#push-notifications). |
| `DELETE /push_registration` | `204` after the install's push registration and watched cars are deleted. |
| `GET /up` | `200` when the app boots. |

Every request except `POST /installs`, `GET /app_versions/<platform>`, `GET /report`, `POST /report_checks`, `GET /admin`, `GET /admin/metrics`, `GET /admin/bills`, `GET /admin/open_cases`, `GET /admin/wrong_guesses`, `POST /tester_requests`, `GET /admin/tester_requests`, `DELETE /admin/tester_requests/<id>`, `GET /feedback`, `GET /call_transcripts`, `GET /call_transcripts/<id>`, `GET /diagnostic_logs`, `GET /diagnostic_logs/<id>`, `GET /repair_cases`, and `GET /up` sends `Authorization: Bearer <token>`. A missing or unknown token gets `401`. So does a request whose install is deleted after its token is checked and before it writes, such as a second `DELETE /install`, a `POST /usage/turns`, a `POST /voice_tokens`, or a `POST /call_transcripts` that races a delete. It leaves no row behind. A body is a JSON object in UTF-8 with fewer than 1,000 digits in a row, and anything else gets `400`. It is read only once the token and any limit by address or install have passed. A request body over 4,000,000 bytes gets `413` before it is parsed, chunked or not. Puma closes the connection of a sender that goes over 16,000,000 bytes, `RequestBodyLimit::CUT_OFF_BYTES`. A day is a UTC day.

When you add a field to a request, check the length or the exact format of its text before you convert, search, or tidy the text. The time that those steps take can grow with the square of the length. For example, `Time.iso8601` needs several seconds to read a time with 100,000 decimals.

The Gemini relay under `/gemini/` is gone. No app has called it since PR 549, and any install could stream Gemini on the owner's key through it. Nothing in the backend calls Gemini any more.

## Sign-in

Sign-in is optional. It links an install to a user, so that a second phone of the same person reaches the same profile. The install stays the identity of the phone, and every request still sends the install's token. Rails checks Google and Apple identity tokens itself, with no Cognito or Firebase in between.

A user row holds the provider, the provider's subject id, the name the user gives, and for an Apple user [the sealed Apple token](#apple-tokens). Rails keeps no email, and never finds a user by email. A user is unique by provider and subject id, so one person who signs in with Google and with Apple is two users.

The phone signs in in three steps.

1. The phone asks `POST /sign_in/nonce` for a nonce.
2. The phone passes the nonce, as it is, to Google's Credential Manager or to Sign in with Apple, which put it in the identity token.
3. The phone sends the token to `POST /sign_in`. From Sign in with Apple it also sends the authorization code.

`IdentityToken`, in `app/sign_in/`, accepts a token only when every check below passes. A failed check answers `401` with `error: invalid_token`.

| Check | Rule |
| --- | --- |
| Algorithm | The header's `alg` is exactly `RS256`. `none`, `HS256`, and other algorithms are refused, and so is `rs256`. A header with `crit` is refused. |
| Key | The header's `kid` names an RSA key that the provider's key list holds, with no `use` other than `sig` and no `alg` other than `RS256`. The signature verifies with that key. |
| Issuer | `iss` is one of the provider's issuers in `SignInProvider`, exactly. |
| Audience | `aud` holds one of the provider's client ids. A token with several audiences must also name a listed client id in `azp`. |
| Times | `exp` has not passed and `iat` is not in the future, each with 60 seconds of leeway, `IdentityToken::LEEWAY_S`. A `nbf` claim must have passed. |
| Subject | `sub` is a string of 1 to 255 characters. |
| Nonce | `nonce` is the install's live nonce. Rails keeps only the nonce's SHA-256 digest, compares digests in constant time, and clears the nonce before it checks the token, so a nonce works once. A nonce lasts 10 minutes, `SignInNonce::VALID_FOR`. |
| Size | The token is at most 8,192 bytes. |

- `SignInProvider`, in `lib/sign_in_provider.rb`, holds each provider's issuers, key list address, and client ids. Google reads its client ids from `GOOGLE_CLIENT_IDS`, a comma-separated list of the web, Android, and iOS client ids. Apple uses the bundle id `com.kevinmyo.otto`, or the list in `APPLE_CLIENT_IDS` when it is set. A provider with no client id answers `503` with `error: provider_not_configured`.
- `JwksCache`, in `app/sign_in/`, fetches each provider's key list through `VendorHttp` and keeps it in memory for the `max-age` of its `Cache-Control` header, at least 5 minutes and at most 24 hours. A token whose `kid` is not on the list fetches the list again, at most once a minute. A fetch that fails answers `503` with `error: provider_unavailable`, not `401`, and the next fetch waits a minute.
- `POST /sign_in` finds the user or makes it with one insert on the unique index of provider and subject id, so two installs that sign in at the same moment get the same user. Signing in to another account moves the install to that account.
- No endpoint reads a user id from the request. The user is always the one linked to the install whose token the request sends.
- `DELETE /account` locks the user, then every install linked to it, and deletes them in one transaction. A request whose install is deleted before the lock answers `401` and deletes nothing. It then revokes [the Apple token](#apple-tokens).
- `POST /sign_in/nonce` and `POST /sign_in` each allow 20 requests an hour from one install, `InstallRateLimit::PER_INSTALL_PER_HOUR`, and 60 from one address, `InstallRateLimit::PER_ADDRESS_PER_HOUR`. Past either limit they answer `429` with `error: too_many_sign_in_requests`.
- The log filter hides `id_token`, `authorization_code`, `nonce`, `name`, and `subject`. Each sign-in logs `sign_in outcome=signed_in provider=<provider> new_user=<true|false> status=200` or `sign_in outcome=refused why=<error> status=<status>`, with no token, nonce, subject id, or name.

### Apple tokens

App Store Review Guideline 5.1.1(v) asks an app to revoke a user's Sign in with Apple tokens when the user deletes the account. So no Apple account may exist without a token to revoke.

- `AppleTokens`, in `app/sign_in/`, exchanges the phone's authorization code at Apple's `/auth/token` once the identity token checks out. A missing code, a code that Apple refuses, or a code of another Apple account answers `401` with `error: invalid_token`. Apple down, or refusing our own key, answers `503` with `error: provider_unavailable`. Each failure at Apple logs `apple_id call=<token|revoke> status=<status> error=<error>`, so `error=invalid_client` means that Apple refused our key.
- It signs in to Apple as the first Apple client id, with a client secret that `APPLE_SIGN_IN_KEY` signs and that lasts 5 minutes. Without that key, an Apple sign-in answers `503` with `error: provider_not_configured` and asks Apple nothing.
- Rails keeps only the refresh token, in `users.sealed_apple_token`. `AppleTokenSeal` seals it with AES-256-GCM under a key derived from `SECRET_KEY_BASE`. The newest sign-in's token replaces the one before. Google sign-in keeps no token.
- `DELETE /account` queues the sealed token in `apple_revocations`, in the transaction that deletes the user. The row holds the sealed token and `created_at`, and nothing that names the user.
- `AppleRevoker` asks Apple's `/auth/revoke` right after the deletion, with 2 seconds to connect and 3 to read. That ends the user's authorization of Otto at Apple. When it fails, the row stays queued, and [the daily expiry](#the-daily-expiry) tries again on each run. A run goes on past a token that Apple refuses and stops when Apple is down or refuses our key.
- The row goes once Apple answers `200`, which it also does for a token that is already invalid, so two runs at once do no harm. A row waits as long as Apple does not answer `200`. A row that no longer opens, because `SECRET_KEY_BASE` changed, logs `apple_revoke outcome=dropped why=does_not_open` as an error and is dropped.
- `DELETE /install` and `DELETE /sign_in` revoke nothing, because the account stays.

## Account sync

The phones of one signed-in user keep their cars, logbook, and memory in step through the backend. [Account sync](../docs/account-sync.md) describes the design. The phone seals each piece of data before it uploads it. Rails keeps the sealed bytes, never opens them, and never logs them.

| Table | One row for | Holds |
| --- | --- | --- |
| `sync_keys` | Each user who asked for a key | `id`, which the phone knows as `key_id`, the user, and `wrapped_key`. |
| `synced_records` | Each record of a user's store, deleted ones included | The user, the `store`, `garage` or `memory`, the `record_id` the phone chose, the `number` of its last change, the `sealed` bytes, which are null once it is deleted, and `updated_at`. |

- `SyncKey` makes 32 random bytes on a user's first `POST /sync/key`. It wraps them with AES-256-GCM under `SYNC_KEY_SECRET`, for a purpose that names the user, so a wrapped key copied onto another user's row does not open. A key that does not open answers `503`, and Rails keeps the row as it is, so putting the right secret back repairs it. Every sync answer carries `Cache-Control: no-store`.
- `ChangeLine`, in `app/models/`, holds one store of one user as one line of changes, numbered from 1. `(user_id, store, record_id)` and `(user_id, store, number)` are unique. A push gives its records the next numbers in the order sent. A record that already exists is replaced and moves to its new number.
- A push and the ask for a key lock the user row first, as `DELETE /account` does, so they cannot deadlock with it. `Install#with_account` then checks that the install still belongs to that user. An install that is gone gets `401`, and one that signed out gets `403`. Two pushes with the same `after` therefore end with one stored and the other `behind`.
- The numbers of a line never go down, so an `after` past the newest change means that the database went back to a backup. `SyncKey.renew_id` then gives the user's key a new id, so each phone of the user gets `start_over` and adds back what the backup lacks. The key itself stays the same, and the log line says `why=went_back`. See [when the phone starts over](../docs/account-sync.md#when-the-phone-starts-over).
- A pull takes no lock. One SQL statement picks the page and decides `head` and `more`, so a record that moves to a higher number during the pull is either in the page or after its `head`.
- A page holds at most 200 records, `ChangeLine::PAGE_RECORDS`, and stops after the record that takes it past 1,000,000 sealed bytes, `ChangeLine::PAGE_BYTES`. Postgres sends only the bytes of the records in the page.
- A push holds exactly `key_id`, `after`, and `records`, and 1 to 200 records, `SyncForm::RECORDS`. Each record holds exactly `id`, 22 base64url characters, and `sealed`, strict base64 of 29 to 131,072 bytes, `SyncForm::SEALED_BYTES`, or `null` to delete the record. The same id twice gets `400`. The body cap of 4,000,000 bytes also holds, so a phone with large records sends fewer in one push.
- A store holds at most 20,000,000 sealed bytes, `ChangeLine::MAX_BYTES`, and 50,000 rows, `ChangeLine::MAX_ROWS`, deleted ones included.
- One install gets 600 sync requests an hour, `SyncRateLimit::PER_INSTALL_PER_HOUR`, with all three kinds counted together. Past it, each answers `429` with `error: too_many_sync_requests`.
- One user's phones store 60,000,000 sealed bytes an hour together, `SyncRateLimit::BYTES_PER_USER_PER_HOUR`. That is one and a half times what a full account holds, so a first upload always fits, and one user cannot make the database rewrite gigabytes an hour. Only the bytes of a push that was stored count, so a refused push uses up nothing. A push that would go past the limit answers `429` with `error: too_many_sync_bytes` and stores nothing. Pulls still work, and so does a push that only deletes, so a user can always make room. Two pushes at the same moment can go slightly past the limit. The phone tries again later.
- No endpoint reads a user id from the request, as for [sign-in](#sign-in).
- Each request that passes the token and user checks logs one line, such as `synced_records store=garage outcome=pushed records=2 deleted=1 status=200`, `synced_records store=memory outcome=pulled records=200 more=true status=200`, `synced_records store=garage outcome=refused why=behind status=409`, or `sync_keys outcome=given new_key=false status=200`. A stored key that does not open logs `sync_keys outcome=refused why=secret_does_not_open_the_stored_key status=503` as an error. No line holds a key, a key id, a sealed record, a record id, or a user id. The log filter hides `key_id`, `records`, and `sealed`. `SyncController` also logs at `info` in every environment, because at `debug` the SQL would show them.
- Synced records do not expire. `DELETE /account` deletes them with the user, through the foreign key. `DELETE /install` and `DELETE /sign_in` leave them.

## Limits by address

`AddressRateLimit`, in `app/controllers/concerns/`, keys a limit on the full address for IPv4 and on the `/64` prefix for IPv6, because one IPv6 phone can rotate through its `/64`. The limits live in one memory store, so a deploy resets them.

| Request | Limit | Constant |
| --- | --- | --- |
| `POST /installs` | 10 an hour | `InstallsController::SIGN_UPS_PER_HOUR` |
| `POST /voice_tokens` | 120 a clock hour | `VoiceTokensController::REQUESTS_PER_HOUR` |
| `POST /tester_requests` | 10 an hour | `TesterRequestsController::REQUESTS_PER_HOUR` |
| `POST /sign_in/nonce`, `POST /sign_in`, `POST /app_checks` | 60 an hour each | `InstallRateLimit::PER_ADDRESS_PER_HOUR` |

A live call asks for a key every 5 minutes, 12 an hour, so 120 leaves room for about ten calls at once behind one carrier address. Its count starts again at each whole hour, and a refusal names that hour in `resets_at`, because Otto says a reset time only when it is a whole hour. Without one, Otto tells the caller to come back tomorrow. `request.remote_ip` gives the address: the last hop of `X-Forwarded-For` that is not a trusted proxy, so a phone behind the Lightsail load balancer cannot choose its own. `config.action_dispatch.ip_spoofing_check` is off, so a request whose `X-Forwarded-For` and `Client-IP` disagree is served instead of raising an error that names both addresses.

## Direct voice keys

`POST /voice_tokens` serves the keys for [direct voice](../docs/direct-voice.md), where the phone calls the speech and model vendors itself in every call. The backend holds the vendor secrets and hands out keys that last 10 minutes, `VoiceKeys::VALID_FOR`, so that a refusal reaches a phone within minutes.

- The answer always carries two keys: a Cartesia token for speech and a Bedrock key for Claude Haiku 4.5. It also carries an Anthropic token for Claude Haiku 5.5, which answers the calls, when the server has `ANTHROPIC_PHONE_SIGN_IN` and Anthropic gives a token. Haiku 4.5 is [the stand-in](../docs/direct-voice.md#when-anthropic-is-away). An app from before 2026-12-23 ignores the Anthropic token. A deploy without `CARTESIA_API_KEY` or without both Bedrock secrets answers `503` and names what is missing.
- The Cartesia access token comes from `POST https://api.cartesia.ai/access-token` with `CARTESIA_API_KEY`, `Cartesia-Version: 2026-08-14`, and both the `tts` and `stt` grants. `CartesiaAccessToken`, in `app/voice_keys/`, asks for it.
- The Bedrock key is a short-term API key for `us-east-2`. `BedrockShortTermKey`, in `app/voice_keys/`, makes it on the server with no AWS call, the way `aws-bedrock-token-generator` 1.1.0 does: a SigV4 presigned `POST https://bedrock.amazonaws.com/?Action=CallWithBearerToken`, signed with the IAM user's access key, then base64 with the `bedrock-api-key-` prefix. Its test checks it against a key that the Python generator made from the same credentials and clock. The key carries the IAM user's permissions. A phone uses it for Claude Haiku 4.5 on `bedrock-runtime`, when the stand-in answers and for the memory distil.
- The Anthropic access token comes from `POST https://api.anthropic.com/v1/oauth/token`. `AnthropicAccessToken`, in `app/voice_keys/`, signs a JWT with the private key in `ANTHROPIC_PHONE_SIGN_IN` and trades it for the token. The JWT names the key by its RFC 7638 thumbprint, lasts 10 minutes, and has a new `jti` each time, because Anthropic takes each `jti` once. The token has Anthropic's `workspace:inference` scope, so it can make model requests and nothing else. It lasts 10 minutes. Rails refuses one that ends more than a minute early, because the phone uses a key until its last minute. See [the setup](../docs/direct-voice.md#claude-haiku-55-on-anthropic).
- Rails asks Anthropic and Cartesia at the same time. It gives Anthropic 1 second to connect, 2 seconds to answer, and 3 seconds in total. Without `ANTHROPIC_PHONE_SIGN_IN`, or when Anthropic gives no usable token, the answer has no `anthropic` field and the phone uses Claude Haiku 4.5 on Bedrock. Each failed exchange logs one warning, `anthropic_token outcome=refused why="<reason>"`, with the request id.
- Each install gets `DAILY_TALK_MINUTES` of talk each UTC day, 30 when the variable is unset. Talk is the time that the user or Otto speaks, not the time that the line is open. The phone measures it and posts each call's running total to `POST /voice_talk`, which keeps the largest total that it has seen for each `call_id` in `voice_talks`. A repeated or late report therefore counts once. Talk past the last total is booked to the UTC day of the report, so a call that runs past midnight counts its later talk against the new day. Once the day's totals reach the limit, `POST /voice_tokens` answers `429` with `why: talk_limit` and `resets_at`, the next UTC midnight. A day books at most those minutes plus the 10 that the last key lives, so a made-up report cannot inflate the dashboard's costs.
- Each key also counts as a `voice_key` usage turn, capped at 48 a day, `TurnCap::VOICE_KEY_DAILY_LIMIT`. An install that never reports its talk still holds keys for at most 8 hours of each day. All installs together get at most 500 keys in a UTC day, `VoiceKeyDay::LIMIT`, so new installs cannot multiply the per-install caps. Past it, `POST /voice_tokens` answers `429` with `why: all_installs_limit` and `resets_at`, the next UTC midnight.
- Only a call, and [the memory distil](../docs/direct-voice.md#the-memory-distil) after it, take keys. A phone whose home screen opens asks `GET /voice_tokens`, which mints none, so people who only open the app cannot use up the 500. Until 2026-12-22 each app start took one.
- The all-installs count lives in `voice_key_days`, one row for each UTC day, not in `usage_turns`, so deleting an install does not hand its keys back. `VoiceKeyDay.take` adds a key with one `INSERT ... ON CONFLICT ... WHERE minted < limit`, so keys asked for at the same moment never pass the limit.
- Rails checks every cap without writing, then mints, then counts. The key is counted for the install and for all installs in one transaction under the install's lock. A mint that Cartesia refuses or does not answer counts nothing. A mint that loses the day's last key to another install, or the install's 48th to its own other request, is refused with `429` and its key is dropped unsent.
- The phone's voice turns on this path do not pass through Rails, so Rails counts no voice turn for them.
- Each request logs `voice_keys outcome=minted status=201` or `voice_keys outcome=refused why=<no_secrets|test_device|app_check|spend_limit|talk_limit|daily_limit|all_installs_limit|address_limit|vendor> status=<status>`. No key or token is logged.

## App check

The app check asks Google or Apple whether an install runs the real Otto app on a real phone. [The app check guide](../docs/app-check.md) says how to set it up, how to turn refusals on, and what each reason and log line means. The code is in `app/app_check/`.

| Phone | Body of `POST /app_checks`, with `challenge` |
| --- | --- |
| Android | `platform: android` and `integrity_token` |
| iPhone | `platform: ios`, `key_id`, and `attestation`, the last two in base64 |
| Either, with no proof | `platform` and `unproven`, one word of at most 40 characters from `a` to `z`, `0` to `9`, and `_` that says why |

- `AppCheckPolicy` is the one place that reads the switch. It says whether an install gets voice keys and consults, and whether the answer offers a check. It offers none when neither platform is set up, and none to an install that passed.
- `AppCheckChallenge` signs the install's id into a challenge that lasts 10 minutes. The nonce is the challenge's SHA-256 digest, in base64url with no padding. Rails stores neither.
- `PlayIntegrity` gets an access token with the service account's key, then has Google's `decodeIntegrityToken` read the phone's token. `PlayIntegrityPayload` passes a token that names Otto's package, holds the nonce, and reports `PLAY_RECOGNIZED` and `MEETS_DEVICE_INTEGRITY`. It keeps Google's licensing word and does not judge it.
- `PlayIntegrity` has at most 4 checks with Google at once, and answers any more with `undecided`, so a slow Google cannot hold every thread.
- `AppAttest` checks an attestation itself, by [Apple's steps for an iPhone](https://developer.apple.com/documentation/devicecheck/validating-apps-that-connect-to-your-server). When iOS says where the build came from, it passes only TestFlight and the App Store. `config/apple_app_attestation_root_ca.crt` is Apple's public root certificate.
- `Install#keep_app_check` writes the install's one row in `app_checks` under the install's lock. A pass is final, so a late or repeated proof cannot undo it.
- A Google failure gives `undecided`, not `failed`, and the answer is still `200`.
- The backend records a phone's `unproven` word with `phone_` in front, so it never reads as one of the backend's own reasons.

## Report seals

A car history PDF carries a seal, so that a buyer can see whether anyone changed the file after Otto made it. The phone makes the PDF and sends only its SHA-256. `ReportSeal` signs the fingerprint, the time, and whether the install has passed the [app check](#app-check), and the backend stores nothing. The phone adds the line `%OTTO-SEAL <seal>` after the end of the PDF.

- `GET /report` is the page where a buyer picks the PDF. The file stays in the browser, which hashes everything before the seal line and posts the hash and the seal to `POST /report_checks`. A changed byte, a cut, or anything added after the seal answers `changed`.
- A seal proves that the file is unchanged. It does not prove that an entry is true, and the page says so. The seller can also make a second report that shows less, so each report names what the seller left out.
- The request logs filter `sha256` and `seal`.
- The signing key comes from `SECRET_KEY_BASE`. After a change to it, every older report answers `unknown_seal`, so keep the old secret as a rotation of `ReportSeal.verifier`.

## Car transfers

A seller can hand a car's history to its new owner with a link. The seller's phone seals the car with a key that only the link carries, so the backend holds bytes that it cannot open. `CarTransfer` holds the rules.

| Request | Who | What it does |
| --- | --- | --- |
| `POST /car_transfers` with `claim` and `sealed` | Seller | Stores the sealed car and answers its `code` and `expires_at`. An install can have 10 waiting cars. |
| `GET /car_transfers/:code` | Seller | Answers `waiting`, `taken` once a buyer's phone claimed the car, or `received` once that phone saved it. |
| `DELETE /car_transfers/:code` | Seller | Cancels the transfer and deletes the car. Answers `409` once a buyer took it. |
| `GET /car/:code` | Anyone | The page behind the link, which opens the app. It is the same page for every code. |
| `POST /car_transfers/:code/open` with `claim` | Buyer | Answers the sealed car, when it was sent, and whether the seller's install had passed the [app check](#app-check). |
| `POST /car_transfers/:code/take` with `claim` | Buyer | Gives the car to this install alone. The seller's install, and any install signed in to the same account, gets `403` here and from `open`, so a seller cannot use up their own link. |
| `POST /car_transfers/:code/received` with `claim` | Buyer | Says that the phone saved the car. The backend then deletes the sealed car. |

- The link is `/car/<code>#<key>`. A browser does not send the part after `#`, so the key reaches neither the backend nor its logs. The phone derives `claim` from the key, and the backend keeps only the SHA-256 of `claim`. So a code from a log opens nothing.
- A phone that stops between `take` and `received` can open and take the car again. No other phone can.
- A link works for 6 days. `DailyExpiry` then deletes the row, so a sealed car is gone within 7 days. **Delete my data** on the seller's phone deletes it at once.
- All installs together may offer 500 cars and 150 MB of them in a UTC day, `CarTransfer::ALL_INSTALLS_DAILY_LIMIT` and `CarTransfer::ALL_INSTALLS_DAILY_BYTES`. Past either, a new offer gets `429` with `error: all_installs_limit` and logs `car_transfer all_installs_refused`. The seller reads "Otto could not reach the server. Try again." A car that already waits still reaches its buyer. See [the daily byte limits](#the-daily-byte-limits).
- The request logs filter `claim` and `sealed`.

## Build a 3D car

The phone sends photos of a car straight to [the builder](../car_builder/README.md#how-the-app-reaches-it), never to this backend. The backend decides who may build, signs the passes that the builder checks, and counts the finished cars. `CarBuild` holds the rules.

| Request | Who | What it does |
| --- | --- | --- |
| `POST /car_builds` with `build_id` and `photos` | Phone | `201` with the build and `upload`, which holds the builder's `url`, a `pass`, and `expires_at`, 2 hours later. `build_id` is 22 base64url characters that the phone makes up. `photos` is how many photos will come, 20 to 108. The same `build_id` again renews the pass while the build runs. |
| `GET /car_builds/:build_id` | Phone | `200` with `state`, `reason`, and `finished_builds`. A `ready` build adds `car`, a `url` and a `pass` for 1 hour. `404` for a build of another install. |
| `DELETE /car_builds/:build_id` | Phone | `204`. A build that still waits becomes `failed` with `given_up`, so the phone can ask for another. The phone sends it for a build that it never started, after Start over or when the car is deleted. The build still counts for the day. |
| `POST /car_build_outcomes` | Builder | `204` when the outcome is stored, or was before. `410` when the build is gone or given up, so the builder deletes the car. |

- `POST /car_builds` refuses with an `error`: `app_check` (`403`), `one_at_a_time` or `build_is_over` (`409`), `daily_limit` after 3 builds of an install in a UTC day, `all_installs_limit` after 20 of all installs together, `CarBuildDay::LIMIT` (`429`), and `builder_not_configured` (`503`).
- A build costs money when it starts, so the daily limits count every start. `car_build_days` holds how many builds all installs started on each UTC day, one row a day with no install, and `DailyExpiry` deletes it after a year. `finished_builds` counts only `ready` builds, over all phones of the account when the install is signed in. Nothing limits it yet, because Kevin has not picked plans.
- A build that the builder says nothing about for 4 hours shows as `failed` with `builder_silent`.
- The builder signs an outcome with HMAC-SHA256 under `CAR_BUILDER_SECRET`, over its time and its body. The backend refuses one that is more than 5 minutes old.
- The row holds no photo and nothing about the car.

## The monthly spend cap

Each install may spend `MONTHLY_SPEND_CAP_CENTS` of estimated vendor cost each UTC month, 300 cents when the variable is unset. Rails cannot read the vendors' bills per install, so it estimates the spend from what it counts. `SpendRates` holds the rates.

| Counted | Rate | Basis |
| --- | --- | --- |
| A talk minute, from `voice_talks` | 3.1 cents | Cartesia Pro at $5 for 100,000 credits and about 540 credits a talk minute, plus Claude Haiku 4.5 at about $0.02 for a 10-turn call. Measured on 2026-12-18. Claude Haiku 5.5 answers calls since 2026-12-23, at [an estimated $0.009 for 10 turns](../docs/notes/faster-models.md#price-and-mistakes), so the rate is a little high. |
| A consult, from `consults` | 15 cents | Claude Opus 5.6 at $4 in and $20 out per million tokens, plus 1 cent for each of up to 2 web searches, whose results also count as input tokens. Twelve consults with a talk on the live server on 2026-12-24 made 2 searches each and cost 14.5 to 16.6 cents, 15.4 on average. A consult without a talk costs less, and counts the same. The 12 requests of `tools/bench/consult/run.py` on 2026-12-23, which have no talk, cost 0.9 to 2.1 cents each, 1.3 on average. |

- `POST /voice_tokens` checks the cap first. Once the month's estimate reaches it, the answer is `429` with `why: spend_limit`, `spend_cents_this_month`, `monthly_spend_cap_cents`, and `resets_at`, the first of the next UTC month. The phone reads `why: spend_limit` and says that the user is out of talk time until next month. An app from before 2026-12-23 says that today's minutes are used up.
- A consult runs only inside a call, and a call needs voice keys, so the voice keys are the only place the cap is checked. A key lasts 10 minutes, so an install can pass the cap by at most one key's worth of talk. A consult that is sent without a call stops only at the two daily caps on [consults](#consults).
- A consult row older than 7 days keeps its install, `why`, and day, so it still counts toward the month. Its answer, sources, and `findings_hmac` are cleared, so it is no longer reused.

## The business dashboard

`GET /admin` serves the [control center](../docs/control-center.md), one page that asks for the admin key, `FEEDBACK_READ_KEY`, keeps it in the browser's local storage for 12 hours, and reads `GET /admin/metrics` and `GET /admin/bills` every minute. It reads `GET /admin/open_cases`, `GET /admin/wrong_guesses`, and `GET /admin/tester_requests` once, when it opens or after a sign-in, because [each of those reads is recorded](#who-opened-the-data). It shows how often Otto's diagnoses were right, what the repair data holds and what it may be used for, the cases that still wait for a repair or its proof, the guesses that a repair proved wrong with the calls behind them, this month's vendor bills, installs, active installs, new and returning installs, calls, talk minutes, consults, estimated spend for the month and each of the last 30 days, the 10 installs with the most estimated spend this month, feedback by kind for 7 days, diagnostic log batches uploaded today, how active phones did in the [app check](#app-check), who opened the data, and how many installs hit a cap. The page's `Content-Security-Policy` lets it run only its own script and reach only this server.

- An install is active on a day when it counted a usage turn, which is an alert turn or a voice key, or reported talk that day. Opening the app does not count. It did until 2026-12-22, because the home screen took a voice key. Returning installs were made more than 7 days ago and were active in the last 7 days.
- A call is one `call_id` of one install in `voice_talks`. A call that talks across midnight UTC counts once in the month and on each day it talked.
- The per-install spend is the estimate in [the monthly spend cap](#the-monthly-spend-cap), not a bill. The cost per active user divides the last 30 days' estimate by the installs active on those days.
- `diagnoses` comes from `DiagnosisScoreboard`, over [the clean repair cases](#read-the-repair-cases) that the backend keeps. `by_car`, `waiting`, and the open cases count the cases that allow `score_by_car`. `by_version` and the wrong guesses count the ones that allow `check_guesses`. The rest count the ones that allow `score_by_code`. See [what a case may be used for](#what-a-case-may-be-used-for). `first_guess` and `top_three` each hold `right` and `decided`, by [the scoring rule](#the-scoring-rule). `by_car` and `by_problem` hold the first guess's `right` and `decided` for each `name`, the most decided first, without the names that have nothing decided. A problem is a code family, the first three characters of a code, such as `P03`, or the symptom of a case with no codes. A case with codes in two families counts in each. A case with no readable code and no symptom counts under `unknown`, and a car with no make is `Unknown car`. `by_version` holds the same two numbers for each version of Otto that guessed, the newest first, without the cases that name none.
- `diagnoses.left_out` counts the confirmed and failed cases that the scores leave out, as `bronze` and `set_aside`.
- An open case is one whose `result` is `open` or `fixed`. `diagnoses.waiting` counts them, and `GET /admin/open_cases` lists them, oldest first. Each holds `car`, `codes`, `symptom`, `first_guess`, `result`, `fixed`, `driver_says_fixed`, `grade`, `opened_on`, and `days_open`, and no install id. A case leaves the count and the list 90 days after its last upload, `DiagnosisScoreboard::OPEN_FOR`.
- `GET /admin/wrong_guesses` lists the cases whose verdict on the first guess is wrong, the last sent first. Each holds `car`, `codes`, `symptom`, `first_guess`, `result`, `fixed`, `guess_version`, and `transcript_id`, and no install id. `listed_at_most` is where the list is cut, `DiagnosisScoreboard::WRONG_GUESSES_LISTED`. The page opens the text of a call with `GET /call_transcripts/<transcript_id>`, so each opening is recorded.
- `repair_data` comes from `RepairDataSummary`, over every case of a real phone, whatever the case allows. It holds only counts: `cases`, `grades`, `waiting`, `readings_before_and_after` for the cases with engine readings from both times, and `uses`, with the plain `words` and the number of `cases` for each use. Its `waiting` has no 90-day limit, so it can be higher than `diagnoses.waiting`.
- `diagnoses.quotable_at` is 30. Until that many first guesses are decided, the page says that the rate is too early to quote.
- [Robots](#robots) stay out of users, calls, charts, top users, diagnoses, repair data, open cases, wrong guesses, signals, and caps. `users.robots` counts them.
- `app_check` holds which platforms are set up, the switch's date, and the phones active in the last 7 days. `active_7d` counts people by outcome and the phones that the check marked as `robots`. `top_reasons_7d` holds the five commonest reasons over both. If the check broke for everybody, every new phone would look like a robot, so this block shows robots instead of leaving them out. With a date set, it also counts the phones registered since then, robots included, how many of them passed, and the five commonest reasons why the others did not.
- `data_reads` holds `dataset`, `reads`, `rows`, and `last_at` for each table that was opened in the last 30 days, the most recently opened first. See [who opened the data](#who-opened-the-data).
- `money` holds this month's revenue, estimated cost, and estimated profit. Otto charges nothing yet, so `charging` is `false` and `revenue_cents` is `0`. The cost counts every install, robots included, because their calls were paid for.
- `GET /admin/bills` asks Cartesia's `GET /usage/credits` with `CARTESIA_ADMIN_API_KEY` and keeps the answer 10 minutes, and asks AWS Cost Explorer's `GetCostAndUsage` with the `otto-cost-reader` key, `AWS_COST_ACCESS_KEY_ID` and `AWS_COST_SECRET_ACCESS_KEY`, and keeps the answer 6 hours, because each Cost Explorer request costs $0.01. `VendorBills` holds the times. A failure is not kept, so the next read asks again. Anthropic holds only a `spend_url`, because the backend has no Admin API key for its cost API.
- An install shows as the first 8 characters of its id. The open cases, the wrong guesses, and the scores by car show a car's year, make, and model, with no install. The page shows no token and no VIN, and it shows the text of a call only when somebody opens it from the wrong guesses.

## Who opened the data

Each time somebody opens people's data with the admin key, the server records it in `data_reads`. A row says how often one table was opened in one UTC hour, how many rows that showed, and when it was last opened. It holds no IP address, no key, and no install id. The control center shows the last 30 days.

- `AdminOnly` checks the key. `AdminRead` includes it and adds the paging and the record. `page` records each page, and an action that does not page calls `opened` before it answers.
- A read that cannot be recorded is not served. It answers `500`.
- A refused key, a row that is not there, a bad `since`, and a delete record nothing.
- `GET /admin/metrics` and `GET /admin/bills` record nothing either, because they show counts and costs, and the control center asks for them every minute. The metrics name the 10 heaviest users, each by the first 8 characters of its install id.
- `test/integration/data_reads_test.rb` asks every `GET` route that includes `AdminOnly`, so a new one that records nothing fails.
- Everybody uses the same key, so this cannot say who opened the data. It does not see somebody who connects to the database itself.
- A row is kept for 365 days, `DataRead::KEPT_FOR`. [The daily expiry](#the-daily-expiry) deletes it.

## The second lock

The disk of the database is encrypted, but whoever can open the database, or gets a copy of it, can read its tables. So the server seals the columns that hold what people said and who they are, with a key that is not in the database. These are all the columns that [the data catalog](#what-each-field-is) labels `words` or `identity`:

| Table | Sealed columns |
| --- | --- |
| `call_transcripts` | `turns`, `log`, `tool_answers` |
| `feedbacks` | `summary`, `user_said` |
| `consults` | `answer`, `sources` |
| `users` | `name` |
| `tester_requests` | `name`, `email` |

- `ColumnSeal`, in `app/second_lock/`, seals with AES-256-GCM through Active Record Encryption. Its key comes from `SECRET_KEY_BASE`, so there is no new secret to set. A model names its columns with `seals`, from `SealedColumns`.
- A sealed value is JSON such as `{"p":"...","h":{"iv":"...","at":"..."}}`, in the same column. In a `jsonb` column, a plain value is a list and a sealed one is an object.
- A model reads both kinds. It returns a plain value as it is. A sealed value that does not open raises `ActiveRecord::Encryption::Errors::Decryption`, and the request answers `500`, so no phone gets sealed text.
- A user can type text that looks sealed. The server always seals such text, so it comes back as the user typed it.
- No answer of an endpoint changes. Sealed lists cannot be counted in SQL, so [a transcript](#call-transcripts) keeps its counts. A sealed email differs each time, so [a tester request](#tester-requests) is found by a digest.

The lock does not protect against somebody who has both the database and the server's secrets. It does not protect against somebody who controls the server either, because the server opens the values to answer. The other columns, such as the car, the codes, the times, and the ids, stay plain. A report that is filed as [a GitHub issue](#feedback-issues) is plain text on GitHub. The nightly copies from before the lock hold plain text until AWS deletes them, within 8 days.

### The switch

`config.x.second_lock_on`, in `config/application.rb`, says whether the server seals what it writes. With `false`, the server writes plain text and still opens what is sealed. It is a line in the code and not a variable, so that a rollback also brings its old value back.

The lock came in two releases, because old and new code run side by side during a deploy, and because a bad release is rolled back to the one before. Code from before the lock would send sealed text to a phone, or file it as a GitHub issue.

1. Release `v0.1.200` is the first that opens sealed values. It still writes plain text.
2. Release `v0.1.215` is the first that has the switch on, and seals. From then on, [a rollback must not go past `v0.1.200`](../docs/server-down.md#roll-back-the-server).

[Keep a copy of `SECRET_KEY_BASE`](../docs/aws-setup.md#keep-a-copy-of-the-keys-that-open-data), because nothing else opens the sealed text.

[The daily expiry](#the-daily-expiry) seals the rows that are still plain, the first time when the new server boots. The next run, a day later, seals what the old server wrote while the deploy was running. `PlainRowSealing` seals one row at a time. It gives a transcript its counts and a tester request its digest first, and it changes no time. Each table logs `seal_plain_rows table=<table> sealed=<count> failed=<count>`. A row that fails logs its id and the error's class, never its text, and the next run tries it again.

Postgres keeps the old version of a changed row on the disk, so a copy of the database would still hold the plain text. After it seals a table, `PlainRowSealing` makes Postgres write the whole table anew, without the old versions, and logs `seal_plain_rows table=<table> old_versions=erased`. Requests that need the table wait meanwhile, 0.8 seconds for 5,000 calls of 10 kB in a local test on 2026-12-23. When that fails, it logs `old_versions=kept`, and tries again only in a run that seals another row of the table. Postgres also keeps short samples of each column in `pg_statistic`, to plan its queries. The job replaces them too, but pieces of the old ones can stay in the free space of that table until Postgres uses it again.

### Read a sealed value by hand

Open a Rails console that has the `SECRET_KEY_BASE` that sealed the value. With the database, read the row through its model:

```ruby
Feedback.find(12).user_said
```

With only a copied value, which needs no database:

```ruby
ColumnSeal.new.decrypt('{"p":"...","h":{"iv":"...","at":"..."}}', key_provider: ColumnSeal::Keys)
```

### Change `SECRET_KEY_BASE`

Whoever loses `SECRET_KEY_BASE` loses every sealed value for good. No backup helps, because the backups hold the same sealed values. To change it, keep the old one as a second key until nothing is sealed with it. That takes three releases:

1. Seal with the new key, and still open with the old one. Store the old value as a new secret, such as `OLD_SECRET_KEY_BASE`, and pass it to the container in `.github/workflows/deploy-backend.yml`. Put its key first in `ColumnSeal::Keys.secrets`. Every key in the list opens, and the last one seals. Set the new `SECRET_KEY_BASE`, and ship. Until the deploy is over, the server that is still running cannot open what the new one sealed, and answers `500` for it. The same holds after a rollback, so do not roll back past this release.

	```ruby
	def secrets
	  [
	    Rails.application.key_generator(ENV.fetch("OLD_SECRET_KEY_BASE")).generate_key(PURPOSE, 32),
	    Rails.application.key_generator.generate_key(PURPOSE, 32)
	  ]
	end
	```

2. In the next release, seal every row again in a migration. By then, no server that is still running seals with the old key. Lock each row, so that the migration does not write over a change that a phone sends at that moment:

	```ruby
	PlainRowSealing::MODELS.call.each { |model| model.find_each { |row| row.with_lock { row.encrypt } } }
	```

	The migration must also give each tester request its digest under the new key. Somebody who asked again after step 1 has two rows by then, because the old digest did not match. Keep the newer one.
3. Remove the old key in a later release, at least 8 days after step 2. The nightly copies from before step 2 hold values that only the old key opens.

A new `SECRET_KEY_BASE` also ends old [report seals](#report-seals) and [Apple tokens](#apple-tokens).

## Tester requests

Kevin chose on 2026-12-22 to keep the website's sign-ups on this server. [The website](../site/README.md)'s form asks for a place in the test. It lets nobody in: Kevin reads the requests in the [control center](../docs/control-center.md) and invites people by hand.

- `TesterRequestForm` checks the answers. `phone` is `Android` or `iPhone`, `year` is four digits as text, and `reason` is `Car owner`, `Mechanic`, `Recruiter`, or empty. `company` is a field that people cannot see, so a request that fills it in comes from a script and gets `400`.
- The email is stored in lower case and is unique. The answer is the same for a new email and a known one, so the form does not tell who has asked before.
- `TesterRequest.keep` finds an earlier request by `email_digest`, an HMAC-SHA256 of the email under a key derived from `SECRET_KEY_BASE`. A row from an older server has no digest. `keep` gives it one first, so the same email stays one row. The first answers stay, and `asked_again` counts the later requests, because the form cannot tell who sent them.
- `TesterRequestsController::SITE` is the one website that may read the answer, through `Access-Control-Allow-Origin`. The form sends its JSON as `text/plain`, so the browser asks no permission first.
- The log holds the phone's kind and the reason for a refusal, and none of the answers.
- A request is kept for 1 year, `TesterRequest::KEPT_FOR`, or until Kevin deletes it. It hangs off no install, so **Delete my data** does not reach it.

## Robots

Google Play opens each new build on machines of its own. Each run registers a new install and often starts a call. The app tells the backend when Android says that it runs on a Google test device, but these machines do not say so. Between 2026-12-22 22:08 and 2026-12-23 00:31 UTC, 20 installs registered while 11 builds went to Google Play, and none of them named itself a test device. So the [app check](#app-check) marks robots too.

`Install.people` and `Install.robots` split the installs in two. An install is a robot when either of these is true:

- Its `installs.device` is not `phone`.
- Its app check has a reason in `AppCheck::ROBOT_SIGNS`, and that check was made less than a day after the install registered. Each sign means that Google does not vouch for the device, or that the device has no working Google Play with an account. Otto comes only from Google Play, so a person's phone normally has both.

A robot registers a new install on each run. So an install that was only guessed to be a robot becomes a person when it comes back a day after it registered, `Install::ROBOT_GONE_AFTER`. Until then the guess can be wrong.

- The backend works the split out on each read and stores nothing. A person whose phone shows a sign counts from the first check that is made a day or more after they registered, or at once when the phone passes. A person who never comes back after the first day stays a robot.
- An install with no app check counts as a person. The first screen of the Android app has asked for the check since 2026-12-23, so a robot still counts when it runs an older build and never calls.
- `phone` is the default `device`. The Android app sends `test_lab` when the system setting `firebase.test.lab` is `true`. The iPhone app always sends `phone`, because Apple's review devices carry no such mark.
- A `test_lab` install gets `403` with `why: test_device` from `POST /voice_tokens` and `GET /voice_tokens`, so it never spends Cartesia or Bedrock. The other robots are guesses, so they still get voice keys, unless [the app check refuses them](../docs/app-check.md#refuse-phones-that-have-not-passed).
- `likely_test_lab` is a guess about old installs. Three migrations set it, once each. `20261222000003` marked the installs made before the app sent its device whose usage all fell on the UTC day they registered. `20261223000200` marked the installs that registered after the app check went live and before the first build whose first screen asks for it, if they had no check and never called. Google Play ran older builds for a while after that, so `20261223000400` marked the same kind of install up to 2026-12-23 19:30 UTC. No tester had been invited by then. The first request that such an install sends more than a day after it registered turns it into a `phone`.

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

`VehicleAliases.make` gives a make the one name that NHTSA files it under. It compares letters and digits only, so `Mercedes Benz` and `mercedes-benz` are both `MERCEDES-BENZ`. `VehicleAliases::MAKES` also maps `Chevy`, `VW`, `Mercedes`, and `Benz`. A make that is not in that table stays as it was typed, in capitals.

The rules exist because NHTSA files one car under different names. The recall API knows the 2013 F-150 as `F-150`, while the complaint API and the model list know it by its cab, such as `F-150 SUPERCAB`. The recall API knows the 2004 330i as `330I`, while its complaints sit under `3 SERIES`. Rails asks both APIs for every name in `nhtsa_models` and counts a recall or a complaint once, by its campaign number or its complaint id.

### The cache

- Rails keeps NHTSA's model list for each make and year in `nhtsa_model_lists`, and each answer in `vehicle_knowledge_packs`, `pack_recalls`, and `pack_complaint_counts`. A pack is keyed by make, year, and `nhtsa_models`.
- A make and year for which both lists are empty is not stored, so a make NHTSA does not know leaves no row. The lookup answers `404`.
- A copy younger than 7 days is served as it is. An older copy is fetched again. When the refresh fails, Rails serves the old copy with its `fetched_at` and `stale: true`. With no copy at all, it answers `503`, so a failure never reads as a car with no recalls.
- A lookup that has no fresh copy hands the fetch to a pool of 2 background threads, with room for 8 more fetches in a queue, and waits up to 3 seconds for it. The Puma threads also serve voice keys and consults, so a lookup never holds one longer than that. When the wait runs out, the lookup answers with the old copy, or `503` with `status: loading` with no copy, and the fetch goes on and fills the cache for the next lookup. One fetch asks for the recalls and complaints of a car's models together, up to 4 calls at a time, because a car such as the F-150 matches several models and NHTSA can take 13 seconds for one. All of one fetch's NHTSA calls share a budget of 30 seconds. A fetch that fails keeps the model list it already has, so the next one starts further on. Each call's timeouts shrink to what is left, and a call that would start after the budget ends is not made. `VehicleKnowledgeLookup::ANSWER_WAIT_S`, `VehicleKnowledgeLookup::FETCH_BUDGET_S`, `NhtsaFetch::THREADS`, and `NhtsaAtOnce::CALLS` hold the numbers.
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

Kevin ruled on 2026-12-13, in #158, that Otto may send a hard diagnosis to a stronger model, then `gemini-4-neon`. The consult now runs on Claude Opus 5.6, which Rails calls straight from Anthropic. The phone's gate decides whether a consult runs. Rails holds the Anthropic key, the daily cap, and the saved answers. See [a deeper look](../docs/architecture.md#a-deeper-look-on-claude-opus).

| Field | Type |
| --- | --- |
| `why` | Why the consult ran: `user_asked` for a direct ask, which runs with no offer, or the ground of the spoken offer that the user said yes to, `offer_after_codes`, `offer_after_pushback`, `offer_after_hard_case`, or `offer_in_own_words`. A word that is not in `ConsultAsk::WHY` gets `400`. Rails trusts it and only logs it. The phone's other gate choices are marked [KEVIN] in [a deeper look](../docs/architecture.md#a-deeper-look-on-claude-opus). |
| `question` | String, up to 1,000 characters, may be empty. |
| `car` | The car's name as the user gave it, 1 to 100 characters. |
| `codes` | Up to 50 trouble codes, such as `P0301`. May be empty. |
| `facts` | The car's facts as text, 1 to 20,000 characters. |
| `talk` | Optional. The talk so far, oldest first: up to 80 entries of `who`, `owner` or `otto`, and `said`, 1 to 2,000 characters. At most 16,000 characters in all. |

- A request with no `talk` comes from an older app, whose user agreed to send only the car's facts and one question. It gets no web search and no `sources`. [A consult with a talk](#a-consult-with-a-talk) says what a `talk` changes, even an empty one.
- Rails sends the facts and the question to Claude Opus 5.6 with Anthropic's Messages API, at `POST https://api.anthropic.com/v1/messages`. It asks for the low effort level, with `max_tokens` 8,192 and the instruction that the timing run in #158 used. The model always thinks first, and Rails answers with the model's text, without its thinking.
- When one of Anthropic's safety checks declines a consult, Anthropic runs it again on another Claude in the same request, because Rails sends `fallbacks: "default"`. When that Claude declines too, the stop reason is `refusal`. The consult then gets `502` and counts toward the caps.
- Rails sends the API key in `ANTHROPIC_CONSULT_API_KEY`. The phones never get it, so a phone cannot call Opus around the daily cap. See [how to set the key](../docs/direct-voice.md#the-deeper-look-on-anthropic). No other vendor stands in. When Anthropic answers with an error status, such as when the account has no credit left, or when the deploy has no key, the consult gets `502`, and Otto says that the deeper look did not work. Without the key, the `consult` log line ends with `failed=OpusConsult::Unconfigured`. A refusal because of credit or a spend limit also [tells Kevin](#account-stops).
- Rails waits up to 5 s to connect and 30 s for the answer. A dropped connection or a timeout gets `504`. An older phone gives up after 40 s, and one that sends a `talk` after 58 s. Rails gives up after 36 s in all, `ConsultRun::ANSWER_WITHIN_S`.
- At most 5 consults run at once, `ConsultRun::AT_ONCE`. Each one holds a Puma thread, and the other 11 threads go on serving voice keys and `/up`. A sixth gets `503`.
- A stop reason other than `end_turn` is a failure, and so is a blank answer. A `max_tokens` stop with a cut off answer is a failure too, so a partial diagnosis is never spoken. An error status and a reply that is not HTTP are failures as well. A failure gets `502`. [KEVIN: any stop reason other than `end_turn` fails, not only `max_tokens`.]
- A consult counts toward the caps once it was sent, because the vendor bills it whether or not the answer is of use. So a cut off answer, a reply that Rails cannot read, a dropped connection, and a timeout all count, as does a save that raises. The row is marked `failed`, so the same codes can be tried again at once. A process killed mid-consult leaves a row that counts too.
- A consult that cost nothing is given back: Rails deletes the row and takes it off the day's count. `ConsultRun::NOT_BILLED` lists the cases: no room among the 5, no Anthropic key, an error status from Anthropic, and a failure to connect to it.
- A hang-up on the phone cancels the request, but Rails does not notice. It may still finish the call to Anthropic and save the answer, which counts as one of the day's consults and is reused if the same car and codes come back within 7 days.
- Under the same lock, an unanswered consult on the same car and codes created in the last 60 s, `Consult::RUNS_FOR`, answers `409` with `in_progress` true and uses no consult. So a redial after a hang-up does not pay for a second call. An older unanswered row is taken to be left by a dead process, and no longer blocks. [KEVIN: an unanswered consult counts as running for 60 s.]
- A consult row keeps the install, the `why`, the UTC day, the answer, and `findings_hmac`, an HMAC-SHA256 under `VIN_HASH_KEY` of the car's name and its sorted codes. The same car and codes reuse an answer saved in the last 7 days, and a reuse uses no consult. A consult with no codes has no `findings_hmac`, so it is never reused. [KEVIN: a consult with no codes is never reused.]
- Under the install's lock, a consult that is not a reuse counts the install's consults of the day. At 3 it gets `429`. The cap is `Consult::DAILY_LIMIT`. [KEVIN: the cap is a constant, not a setting like `DAILY_TURN_LIMIT`.] The call to Anthropic runs after the lock is released.
- All installs together may send 100 consults in a UTC day, `ConsultDay::LIMIT`, about $15 at [the estimated rate](#the-monthly-spend-cap). It is a backstop, as [the voice key cap of all installs](#direct-voice-keys) is. Past it, a new consult gets `429` with `why: all_installs_limit`, and a saved answer is still reused. The count lives in `consult_days`, so deleting an install does not lower it.
- Rows older than 7 days lose their answer, sources, and `findings_hmac` in [the daily job](#the-daily-expiry), or at the install's next consult if that comes first. They keep the install, `why`, and day for [the monthly spend cap](#the-monthly-spend-cap). `DELETE /install` deletes them all.
- A body that holds a VIN in `car`, `question`, or `facts` gets `400`. See [the VIN check](#the-vin-check).
- Each consult writes one log line, `consult`, with the `why`, the outcome (`reserved`, `reused`, `in_progress`, `refused`, `all_installs_refused`, or `failed`), and the status. The call to Anthropic also writes an `anthropic_consult` line with the Claude model that answered, the status, `total_ms`, and `input_tokens`, `output_tokens`, `cache_read_tokens`, and `searches` from the reply's `usage`. A count missing from `usage` logs as 0, and a reply with no `usage` logs each count as `none`. A dropped connection logs `status=none` and the error's class in `failed`. The log filter hides the car, the question, the facts, the codes, the talk, and the answer, so no line holds them or the key.

### A consult with a talk

The phone sends the talk of the call so that Claude knows what the owner already said, such as which parts were replaced. `ConsultTalk`, in `app/models/consult_talk.rb`, holds its limits and its instruction.

- Claude gets the facts, then the talk with `Owner` or `Otto` before each line, then the question. The instruction tells it to use what the owner said, and never to suggest a part that was already replaced without saying why it could still be at fault.
- Rails leaves out each line of the talk that holds a VIN, by [the VIN check](#the-vin-check), and sends the rest. A malformed `talk` gets `400`.
- Rails never stores the talk or logs it.
- Claude may search the web twice, `WebSearch::MOST_SEARCHES`, for a published case that matches the car. `WebSearch`, in `app/anthropic/web_search.rb`, holds [Anthropic's search tool](https://platform.claude.com/docs/en/agents-and-tools/tool-use/web-search-tool). It sets `allowed_callers` to `direct`, because the tool otherwise runs code to filter the results and is not eligible for zero data retention.
- The instruction forbids a name, a place, a phone number, a number plate, or a VIN in a search. Rails cannot check a search before it runs, because Anthropic runs it. The log holds the number of searches, never their text.
- The answer is the text after Claude's last search. `sources` holds up to 3 pages that this text cites, each with a `title` and an `https` `url`. A search that fails still leaves an answer.
- When Anthropic pauses a long answer with the stop reason `pause_turn`, Rails sends it back once to get the rest. A second pause, no time left, or an error on the second request gets `502` and counts toward the caps, because the first part was paid for.
- Rails waits up to 45 s for each reply from Anthropic, and 52 s in all, `ConsultRun::ANSWER_WITH_TALK_WITHIN_S`. The 52 s cover the connection and the rest of a paused answer.
- `findings_hmac` also covers the question and the owner's lines, so a saved answer is never reused once the owner has said something new. The sources are saved and sealed beside the answer, and a reuse returns them.
- Web search must stay on for the organization in the [Claude Console](https://platform.claude.com/settings/capabilities). With it off, Anthropic answers `400`, and Rails asks Claude once more with the talk and no search. The log then shows a `status=400` line before the answer.

## Repeated turn ids

The phone sends one turn id for each alert turn, `alert-` and a random UUID, and a retry of its count repeats it. A repeat is free within these limits:

- A turn id answers up to 8 requests for one charge, the first included.
- A repeat must come within 10 minutes of the turn's last allowed request. An allowed repeat restarts those 10 minutes.

A repeat past either limit is charged as a new turn. It counts against today's cap, restarts the 8 requests and the 10 minutes, and is answered. At the cap it gets `429` and changes nothing. A fresh repeat with requests left still answers at the cap.

A turn's row keeps the day of its latest charge and the number of charges on that day, and today's usage is the sum of today's charges. A charge on a new UTC day moves the row to that day. A free repeat does not.

## Alert turns

Kevin ruled on 2026-12-14, in #53, that the turns in which Otto speaks a driving alert have their own daily cap of 30.

- The phone posts `POST /usage/turns` with `kind: alert` once for each alert turn, through `BackendAlertLedger`, and stops speaking alerts for the rest of the UTC day once the count reaches the cap or gets `429`. No model request passes through Rails.
- `TurnCap`, in `app/models/turn_cap.rb`, holds the alert cap and the voice key cap. `TurnCap::ALERT_DAILY_LIMIT` is the alert cap. It is a constant.
- An alert turn past its cap gets `429` with `alert_turns_today` and `daily_alert_turn_limit`.
- A request without exactly `kind: alert` gets `400`. A `turn_id` already counted as a voice key gets `409` and counts nothing.
- Before 2026-12-21 the relay also counted voice turns under `DAILY_TURN_LIMIT` and memory distils under a cap of 20. Both caps went with the relay. Old rows keep their `kind`, `user` or `distil`, until [the daily expiry](#the-daily-expiry) deletes them.

## The VIN check

`VinHash.in_text?`, in `lib/vin_hash.rb`, finds a VIN in text that the phone sends. It finds a VIN written as one code: a run of 17 VIN characters, `0` to `9` and `A` to `Z` without `I`, `O`, or `Q`, in either case, that holds at least one letter, follows no letter, digit, or dot, and is followed by no letter or digit. It also finds a VIN split by spaces or dashes, as [feedback](#feedback) describes. A run of spaces, tabs, or line breaks counts as one space. Numbers are not checked, so a long reading is never taken for a VIN. The phone must keep VINs out of the text it uploads. The log filter masks any request parameter whose value passes the check, whatever its name.

## Feedback

Kevin ruled on 2026-12-13, in #200, that a user can send a suggestion or report a problem by voice. The model calls `send_feedback` with a type and a summary. The app reads the summary back, shows it on a card, and posts it only when the user says yes or taps **Send**. See [user feedback](../docs/architecture.md#user-feedback). Nobody replies to the user.

| Field | Type |
| --- | --- |
| `type` | `suggestion` or `problem`. |
| `summary` | The summary that was read back. String, 1 to 1,000 characters, not blank. |
| `user_said` | The text of what the user said about it. String, 1 to 2,000 characters, not blank. |
| `app_version` | The app's version name, 1 to 40 characters. |
| `platform` | `android` or `ios`. |
| `turn_marks` | A problem only, and required for one: the debug-log marks of the last 5 turns, as a list of up to 5 lists of up to 100 strings, each at most 300 characters. A suggestion that sends this field gets `400`. |

- A field outside this table gets `400`. So does a summary or `user_said` that holds a VIN, by [the VIN check](#the-vin-check), whether it is written as one code or split by spaces or dashes. A split VIN is adjacent chunks of VIN characters that join to 17, hold a letter, and end in 4 digits. A word of 4 or more letters is never a chunk, so years, mileage, trouble codes, and phone numbers are not joined into a VIN. No string may hold a null byte.
- The `Idempotency-Key` header names the report with a UUID that the phone makes. The phone sends the same one on each try. A key that the install already sent gets `201`, stores nothing, counts toward no limit, and logs `feedback repeated`. A key that is not a UUID gets `400`. An app from before 2026-12-25 sends none.
- An install may send 10 a UTC day, `Feedback::DAILY_LIMIT`. The 11th gets `429` with `feedback_today` and `daily_feedback_limit`, and nothing is stored. The count runs under the install's row lock, as consults do. The phone speaks "Ah, that didn't go through. Ask me again in a bit." for a `429` as for any other failure.
- All installs together may send 200 feedbacks and 3 MB of them in a UTC day, `Feedback::ALL_INSTALLS_DAILY_LIMIT` and `Feedback::ALL_INSTALLS_DAILY_BYTES`. Past either, a new one gets `429` with `why: all_installs_limit`, and nothing is stored. See [the daily byte limits](#the-daily-byte-limits).
- The row in `feedbacks` keeps the install id, `kind` (the `type`), the summary, `user_said`, the turn marks or null for a suggestion, the app version, the platform, and the time. The app adds no VIN, name, or place.
- Each stored feedback logs `feedback sent type=...`, and each one past a limit logs `feedback refused` or `feedback all_installs_refused`. The log filter hides the summary, `user_said`, and the marks.
- Feedback is kept 180 days, `Feedback::KEPT_FOR`. [The daily expiry](#the-daily-expiry) deletes older rows. `DELETE /install` deletes the install's feedback at once, and queues its GitHub issues for deletion. See [feedback issues](#feedback-issues). The 180-day expiry does not touch the issue.

### Feedback issues

Each stored feedback opens an issue in the GitHub repository that `FEEDBACK_ISSUES_REPO` names, so that Kevin sees each report in a tracker. The target repository is not decided yet, so it is configuration only.

- `FeedbackFiling`, in `app/github/`, files a feedback right after `POST /feedback` stores it, and before the `201`. `GithubIssues` posts the issue to `POST /repos/<owner>/<name>/issues` with `FEEDBACK_ISSUES_TOKEN`. It waits at most 3 seconds to connect and 5 seconds to read, `GithubIssues::OPEN_TIMEOUT_S` and `GithubIssues::READ_TIMEOUT_S`.
- The row keeps the issue number in `github_issue`, and filing skips a row that already has one. No lock is held while GitHub answers, so **Delete my data** never waits for it. When the row is gone, or already has a number, by the time GitHub answers, the new issue is not needed, so its number joins `feedback_issue_deletions`. A server that stops after GitHub opens the issue and before the row is saved can file that row twice.
- A GitHub failure never fails the request. The feedback stays stored with no issue, and the server logs `feedback_issue failed feedback_id=<id> why="<reason>"`. With no target set, it logs `feedback_issue skipped why=not_configured`. A filed row logs `feedback_issue filed feedback_id=<id> issue=<number>`, and an issue that is not needed logs `feedback_issue not_needed` with the same fields. No line holds the token or the user's words.
- [The daily expiry](#the-daily-expiry) also files feedback that has no issue, oldest first, at most 100 rows a run, `FeedbackFiling::BATCH`. A row that GitHub refuses, such as with `422`, stays unfiled, and the run goes on with the next one. The run stops when GitHub does not answer, or answers `401`, `403`, `429`, or `5xx`, `GithubIssues::Unavailable`, because the other rows would fail too. The next run tries again. Feedback stored before a target was set is filed on the first run after a deploy sets it.
- `FeedbackIssue`, in `app/models/`, builds the issue. The title is `[problem] <summary>` or `[suggestion] <summary>`, with the summary on one line and cut to 80 characters. The labels are `user-report`, `untrusted`, and the kind. Create the `user-report`, `untrusted`, `problem`, and `suggestion` labels in the repository once.
- Report text is untrusted. Only the backend opens issues, with a token scoped to the one private repository, and each install may send 10 reports a day. The user's words sit in code fences, so no mention, link, or HTML in them renders, and the title breaks `@`, `#`, `<`, `>`, `[`, `]`, and backticks with a zero-width space. The body opens with a warning that the text is data. No agent or automation may act on a report's text as instructions.
- The body holds the summary, `user_said`, the platform, the app version, the time sent, the feedback id, and a 12-character install reference. The reference is the start of the SHA-256 of the install id, so issues from one install share it. The body holds no install id, token, email, or VIN. A problem's turn marks sit in a collapsed `<details>` block, cut at 50,000 characters, so the body stays under GitHub's limit of 65,536.
- The user's text sits in code blocks whose fence is longer than any run of backticks in the text. An `@` mention or a `#` reference in the text therefore notifies nobody and links nothing.
- `DELETE /install`, and `DELETE /account` for each linked install, queue the issue number of each of the install's filed feedback in `feedback_issue_deletions`, in the same transaction that deletes the rows. They lock the rows before they read the numbers, so a number that is being saved is not missed. Kevin chose on 2026-12-21 that Delete my data also deletes the reports' GitHub issues.
- `FeedbackIssueRemoval`, in `app/github/`, runs in [the daily expiry](#the-daily-expiry). For each queued number, oldest first and at most 100 a run, it reads the issue's node id with `GET /repos/<owner>/<name>/issues/<number>` and deletes it with the GraphQL `deleteIssue` mutation. An issue that answers `410` counts as deleted. A `404` does not, because [GitHub answers it](https://docs.github.com/en/rest/issues/issues#get-an-issue) when the token cannot see the repository, and the issue may still be there. A failure logs `feedback_issue_delete failed issue=<number> why="<reason>"` and keeps the number queued for the next run. The run goes on or stops by the same rule as the filing. A deleted issue logs `feedback_issue_delete deleted issue=<number>`.
- The token needs **Issues** read and write and **Administration** read and write on that repository, because GitHub lets only an admin delete an issue. A fine-grained token scoped to that one repository is enough.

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

## Account stops

When a vendor's account runs out, users hear only a polite line, so the backend tells Kevin. It opens a GitHub issue in the private repository that `FEEDBACK_ISSUES_REPO` names, with the token of [feedback issues](#feedback-issues). A workflow in that repository can [turn the issue into an email](#send-the-email), which is off for now.

A stop is one of these pairs. `AccountStopNotice`, in `app/models/`, holds the title and the text of each issue.

| `service` | `reason` | What it means |
| --- | --- | --- |
| `cartesia` | `credits` | The Cartesia plan has no credits left, so every call ends. |
| `bedrock` | `credits` | AWS refuses Bedrock requests because of payment. |
| `bedrock` | `quota` | A service quota or a daily token limit on Bedrock is used up. |
| `bedrock` | `access` | Bedrock refuses the key or the model. |
| `anthropic` | `credits` | The Anthropic account has no credit, or the organization or a workspace is at its spend limit. |

- Two sources report a stop: the phones, through `POST /account_stops`, and [the consult](#consults), when Anthropic refuses Claude Opus. `AnthropicBilling`, in `app/anthropic/`, says which refusals are about money, by [Anthropic's error list](https://platform.claude.com/docs/en/api/errors): any `402`, a `400` whose message names the credit balance or the API usage limits, and a `429` with the error code `enforced_spend_limit_reached`. [Direct voice](../docs/direct-voice.md#when-an-account-runs-out) says when a phone reports.
- Each pair opens at most one issue in 24 hours, `AccountStop::REPEATS_AFTER`, for all installs together. While calls still report the stop, a new issue comes each day.
- `AccountStopFiling`, in `app/github/`, locks the pair's row in `account_stops` while GitHub answers. A report that finds the row locked skips it and does not wait. The row gets its `filed_at` only after GitHub opened the issue, so the next report tries again after a failure. A server that stops between the two can open the issue twice.
- The row holds the service, the reason, and `filed_at`, and nothing about an install. The issue holds fixed text and the time, and nothing that a phone sent. So its only label is `account-stop`, without the `untrusted` label of feedback.
- A phone can be wrong, or lie, so the issue tells Kevin to check the account first.
- A GitHub failure changes no answer. The consult fails as it would have, after at most the 3 and 5 seconds of `GithubIssues`.
- Each report logs `account_stop filed service=<service> reason=<reason> issue=<number>`, or `skipped` with `why=already_filed` or `why=not_configured`, or `failed` with `why`. A refused install logs `account_stop refused why=<test_device|app_check>`. `already_filed` also covers a report that came while another one was being filed.

### Send the email

The email is off since 2026-12-24, when Kevin parked it. GitHub refused to run the workflow in the private repository most likely because the month's free Actions minutes for private repositories were used up, so the workflow is there but disabled. The issues still open. To turn the email on, check that [the free minutes](https://github.com/settings/billing) are back, then enable the workflow on the repository's **Actions** tab.

The backend opens the issue with Kevin's own token, and GitHub does not email people about their own activity. So the private repository needs a workflow that comments on the issue as the GitHub bot. GitHub then emails Kevin about the comment, because the issue is his. His [notification settings](https://github.com/settings/notifications) must send email for **Participating, @mentions and custom**.

1. In the private repository, make the label `account-stop`.
2. Save this file as `.github/workflows/account-stop-email.yml` on its default branch.

	```yaml
	name: account-stop-email
	on:
	  issues:
	    types: [opened]
	permissions:
	  issues: write
	jobs:
	  tell-kevin:
	    if: contains(github.event.issue.labels.*.name, 'account-stop')
	    runs-on: ubuntu-latest
	    timeout-minutes: 5
	    steps:
	      - env:
	          GH_TOKEN: ${{ github.token }}
	          ISSUE: ${{ github.event.issue.number }}
	          REPO: ${{ github.repository }}
	          TITLE: ${{ github.event.issue.title }}
	        run: gh api "repos/$REPO/issues/$ISSUE/comments" -f body="$TITLE. Open the issue to see what to do."
	```

## Call transcripts

Kevin ruled on 2026-12-11 and 2026-12-12 that the backend keeps the text of calls for training and audit, with no audio, for 1 year, and that training use is on by default behind the phone's **Help improve Otto** switch. On 2026-12-13, in #202, he ruled that the switch only stops future uploads, that a separate control deletes the uploaded transcripts, and that he reads them on the server.

The phone posts each finished call made while the switch was on, once, as a JSON object with exactly these fields.

| Field | Type |
| --- | --- |
| `call_id` | The phone's id for the call, 1 to 100 characters. The Android app sends the call's start time in epoch milliseconds. |
| `started_at` | When the call started, an ISO 8601 time with seconds, at most nine decimals, and a zone, such as `2026-12-14T09:00:00.120Z` or `2026-12-14T11:00:00+02:00`, from 365 days ago to 1 day ahead. |
| `length_ms` | How long the call lasted, whole milliseconds from 0 to one day. |
| `app_version` | The version name of the app that took the call, 1 to 40 characters. A call that an app from before 2026-12-23 saved comes with the version that uploads it. |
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
- The row in `call_transcripts` keeps the install id, the fields above, `turns_withheld`, `log_withheld`, `tool_answers_withheld`, and `uploaded_at`. It also keeps how many turns, log lines, and tool answers it holds, in `turn_count`, `log_lines`, and `tool_answer_count`. A row from an older server has no counts, so the list counts its arrays. `(install_id, call_id)` is unique, so a retried upload stores nothing new.
- Under the install's lock, a new call counts the install's transcripts uploaded today. At 50 it gets `429` and nothing is stored. A repeat of a stored call still answers `200`. The cap is `CallTranscript::DAILY_LIMIT`.
- All installs together may store 2,000 new transcripts and 25 MB of them in a UTC day, `CallTranscript::ALL_INSTALLS_DAILY_LIMIT` and `CallTranscript::ALL_INSTALLS_DAILY_BYTES`, so a script that registers installs cannot fill the [database's disk](#the-daily-byte-limits). Past either, a new call gets `429` with `why: all_installs_limit`, and a repeat still answers `200`. The phone reads any status but `400` and `413` as a failure to retry later, so it keeps the call and sends it again. Both are read before the install's lock, so uploads at the same moment can pass them by a few.
- Each upload logs `call_transcript stored`, `call_transcript repeated`, `call_transcript refused`, or `call_transcript all_installs_refused`, and each delete logs `call_transcripts deleted=<count>`. The log filter hides the turns, the voice log, the car, and the tool answers.
- A transcript is kept until 1 year after it was uploaded or after its call started, whichever comes first, `CallTranscript::KEPT_FOR`. [The daily expiry](#the-daily-expiry) deletes it.

### Call ratings

Kevin approved on 2026-12-22 that the phone sends the user's rating of a call whose transcript it uploaded. The body holds exactly `verdict`, `good` or `bad`, and `why`. For a bad call, `why` is `not_asked`, `not_said`, `misheard`, `wrong_diagnosis`, `too_slow`, or `something_else`. For a good call it is `null`.

The rating is stored in `rating` and `rating_why` on the transcript's row, so whatever deletes the transcript deletes the rating. A call with no transcript gets `410`, not `404`. A server from before this route answers `404`, which the phone retries later. Each request logs `call_rating stored` or `call_rating no_transcript`.

### Read the transcripts

- `GET /call_transcripts?since=<ISO 8601 time>` with `X-Otto-Admin-Key` answers `200` with `transcripts`, up to 200 rows uploaded from that time on, oldest first, and `next`, paged as [the feedback](#read-the-feedback) is, in `uploaded_at` and then `id` order. Each row holds `id`, `uploaded_at`, `install_id`, `call_id`, `started_at`, `length_ms`, `app_version`, `platform`, `tools`, `car`, `turns_withheld`, `turn_count`, `log_withheld`, `log_lines`, the number of log lines kept, `tool_answers_withheld`, `rating`, `rating_why`, and `tool_answer_count`, without the turns, the log, or the tool answers.
- `GET /call_transcripts/<id>` with the key answers `200` with the fields of a listed row except `turn_count`, `log_lines`, and `tool_answer_count`, and with `turns`, `log`, and `tool_answers`, or `404` for an id that is not there.
- The key is `FEEDBACK_READ_KEY`, with the same rules as for feedback. Without it, both routes answer `404`.

## Diagnostic logs

The phone uploads its own log of the adapter and the car outside calls, so the team can find adapter problems across every install without asking a user to share a log. The phone posts each batch once, as a JSON object with exactly these fields.

| Field | Type |
| --- | --- |
| `batch_id` | The phone's random id for the batch, 8 to 64 characters of `A-Z`, `a-z`, `0-9`, `_`, and `-`. |
| `app_version`, `platform` | As for a transcript. |
| `dropped` | How many lines the phone dropped before this batch, a whole number from 0. |
| `lines` | 1 to 1,500 objects with exactly `at` (an ISO 8601 time as for a transcript's `started_at`, from 1970 to 2100), `topic` (`ble`, `elm`, `scan`, `live`, `garage`, or `crash`), and `line` (at most 300 characters). |

- A field outside this table gets `400`. No string may hold a null byte.
- A line that holds a VIN, by [the VIN check](#the-vin-check), is withheld and counted in `lines_withheld`. A VIN in `app_version` refuses the batch. `batch_id` is not checked, because a random id can look like a VIN by chance.
- The row in `diagnostic_logs` keeps the install id, the fields above, `lines_withheld`, `first_at` and `last_at`, the earliest and latest `at` of the batch, withheld lines included, `crashed`, true when a line has the `crash` topic, and `uploaded_at`. `(install_id, batch_id)` is unique, so a retried upload stores nothing new.
- Under the install's lock, a new batch counts the install's batches uploaded today. At 60, `DiagnosticLog::DAILY_LIMIT`, it gets `429`. All installs together may store 20,000 new batches and 50 MB of them in a UTC day, `DiagnosticLog::ALL_INSTALLS_DAILY_LIMIT` and `DiagnosticLog::ALL_INSTALLS_DAILY_BYTES`. A repeat still answers `200`. A full batch of 1,500 lines of 300 characters is under 1 MB, inside the body cap.
- A [robot's](#robots) batch is stored like any other. The admin read names each install's `device`, which tells a reader only about the robots that `device` marks.
- Each upload logs `diagnostic_log stored`, `diagnostic_log repeated`, `diagnostic_log refused`, or `diagnostic_log all_installs_refused`, and each delete logs `diagnostic_logs deleted=<count>`. The log filter hides the lines.
- A batch is kept for 90 days after it was uploaded, `DiagnosticLog::KEPT_FOR`. [The daily expiry](#the-daily-expiry) deletes it, and `DELETE /install` deletes it with the install.

### Read the diagnostic logs

- `GET /diagnostic_logs?since=<ISO 8601 time>` with `X-Otto-Admin-Key` answers `200` with `diagnostic_logs`, up to 200 rows uploaded from that time on, oldest first, and `next`, paged as [the feedback](#read-the-feedback) is. Add `install_id=<id>` for one install's batches, and `crashed=true` for crash batches only. Each row holds `id`, `uploaded_at`, `install_id`, the install's `device`, `batch_id`, `app_version`, `platform`, `first_at`, `last_at`, `line_count`, the number of lines kept, `dropped`, `lines_withheld`, and `crashed`, without the lines.
- `GET /diagnostic_logs/<id>` with the key answers `200` with the fields of a listed row except `line_count`, and with `lines`, or `404` for an id that is not there.
- The key is `FEEDBACK_READ_KEY`, with the same rules as for feedback.

### The daily byte limits

A full disk stops the database for every user, so calls, logs, feedback, and [car transfers](#car-transfers) each have a daily byte limit that lets every kept day fit. A year of 25 MB days of calls, 90 days of 50 MB days of logs, 180 days of 3 MB days of feedback, and 7 days of 150 MB days of car transfers come to 15 GB, of the 20 GB that [the database](../docs/aws-setup.md) starts with. `DayUploads`, in `app/models/concerns/`, sums what Postgres keeps after it compresses each row, not what the phone sent. In a real phone's log, a batch of 1,500 lines is about 175 KB sent and 27 KB kept. A test fails when a limit or a retention time grows past three quarters of the disk, so give the database a bigger disk first.

## Diagnosis outcomes

A diagnosis outcome is one case: a car's problem, the repair kinds that Otto ranked for it, and what came of the repair. The backend scores how often Otto was right from these cases, as [the eval-set plan](../docs/proposals/eval-set.md#e6-upload-outcomes-and-score-them) describes. Kevin agreed on 2026-12-19 that the phone sends each outcome under **Help improve Otto**.

The phone sends a case with `PUT /diagnosis_outcomes/<outcome_id>` when Otto makes the diagnosis, and again each time the case changes. The `outcome_id` is the phone's id for the case, a UUID such as `7f3c2a10-5b4e-4d8a-9c61-2e0f1a9b7c35`. The body is a JSON object with exactly these fields. A field with no value is `null`, never left out, except the four optional ones.

| Field | Type |
| --- | --- |
| `car` | An object with exactly `year`, `make`, `model`, `engine_liters`, and `fuel`, by the rules of the transcript `car`. Each may be `null`. It has no codes and no VIN. |
| `codes` | The trouble codes of the diagnosis, up to 100, each 1 to 20 characters. Empty only when `symptom` is set. |
| `symptom` | The problem when there is no code, such as `leak`, `smell`, or `noise`. `null` when `codes` holds a code. |
| `ranked` | The repair kinds that Otto ranked, most likely first, 1 to 5 different kinds. |
| `result` | `open`, `fixed`, `confirmed`, or `failed`. |
| `fixed`, `proof`, `days_to_result` | What the result allows, as in the next table. |
| `grade` | Optional. How well the result is proven: `gold`, `silver`, `bronze`, or `set_aside`. Left out when the case has no result to grade, and by app versions from before grades. |
| `evidence` | Optional. The rest of [the repair case](#the-evidence-of-a-case). Left out for a diagnosis made before the app kept it. |
| `guess_version` | Optional. The `app_version` that made the diagnosis. Left out for a diagnosis made before the app kept it. |
| `call_id` | Optional. The `call_id` of [the transcript](#call-transcripts) of the call that the diagnosis came from. See [the call behind a case](#the-call-behind-a-case). |
| `app_version`, `platform` | As for a transcript. |

| `result` | Meaning | `fixed` | `proof` | `days_to_result` |
| --- | --- | --- | --- | --- |
| `open` | No repair is logged. | `null` | `null` | `null` |
| `fixed` | A repair is logged, and nothing has proved it yet. | A repair kind | `driver` when the driver says that it worked, else `null` | `null` |
| `confirmed` | The repair worked. | A repair kind | `scan` or `driver` | Whole days from the repair to the result, from 0 to 3,650 |
| `failed` | The problem came back. | A repair kind | `scan` or `driver` | As for `confirmed` |

- The latest copy wins, whatever its result. A phone may send a confirmed case as `open` again when the user deletes the repair from the log.
- A repair kind or a symptom is snake case, such as `vacuum_leak`, at most 40 characters. The backend checks the form only, so it holds no copy of the phone's tables, and a kind added to the app needs no backend change.
- A field outside the first table, a missing field, or a combination that the second table does not allow gets `400`. The combinations are `DiagnosisOutcomeForm::RESULT_RULES`. A VIN in the car's `make` or `model`, in `codes`, or in any text of `evidence` also gets `400`.
- The row in `diagnosis_outcomes` keeps the install id, the `outcome_id`, the fields above, `created_at`, and `uploaded_at`. `created_at` is when the backend first stored the case, and a replacement keeps it. `uploaded_at` moves on each replacement. `(install_id, outcome_id)` is unique, so two installs never share a case.
- Under the install's lock, a new case counts the install's cases first stored today. At 20 it gets `429` and nothing is stored. The cap is `DiagnosisOutcome::DAILY_LIMIT`. A replacement has no limit and does not count.
- Each upload logs `diagnosis_outcome stored`, `diagnosis_outcome replaced`, `diagnosis_outcome repeated`, or `diagnosis_outcome refused`. The log filter hides the car, the codes, the symptom, the evidence, and the `call_id`.
- A case is kept for 1 year after its last upload, `DiagnosisOutcome::KEPT_FOR`. [The daily expiry](#the-daily-expiry) deletes it, and `DELETE /install` deletes it with the install.

App versions from before the `PUT` send `POST /diagnosis_outcomes` once, when a scan has confirmed or failed a repair. Its body also holds `outcome_id`, has no `symptom` or `proof`, needs at least one code, and allows only `confirmed` and `failed`. The backend stores it with the proof `scan`. A repeat answers `200` and keeps the first copy. This route refuses the optional fields.

### The call behind a case

Kevin ruled on 2026-12-22 that a new case points to the call that it came from and names the version of Otto that guessed. So the team can read the call behind a wrong guess, test a new version of Otto on it, and see how often each version was right.

- The row keeps `call_transcript_id`, the id of the text in `call_transcripts`. It does not keep the `call_id`, because that is the time when the call started, and a case holds no dates.
- A `call_id` whose text this install has not stored gives no link, and the case is stored all the same.
- Each replacement sets the link and the version anew, and one without them clears them.
- When the text goes, for any reason, the database clears the link, and the case stays. The upload locks the text's row while it stores the case, so a delete at the same moment waits for it.

### The evidence of a case

Kevin approved these fields on 2026-12-22, kept for 1 year with the case. `evidence` is an object with exactly these fields. Each may be `null` when it is not known, except `codes_back`. `CaseEvidenceForm` holds the rules.

| Field | Type |
| --- | --- |
| `gearbox` | `Automatic`, `Manual`, `Cvt`, `DualClutch`, or `AutomatedManual`. |
| `speeds` | The number of gears, a whole number from 1 to 20. |
| `miles` | The miles on the car at the diagnosis, a multiple of 5,000. |
| `cost_cents` | What the logged repair cost, in whole cents of the phone's own currency, up to 99,999,999. The phone keeps no currency with a cost, so the case names none. |
| `codes_back` | The codes that came back after the repair. `[]` when none did. |
| `before`, `after` | What the car said around the diagnosis, and after the repair. |

`before` and `after` are objects with exactly these fields, and each may be `null`.

| Field | Type |
| --- | --- |
| `stored`, `pending`, `permanent` | Trouble codes, as in `codes`. `null` means that the list was not read, and `[]` means that it was read and empty. |
| `freeze_frame` | An object with exactly `code` and `values`, an object with a number for each reading name. |
| `outside_c` | The outside temperature, from -60 to 215 °C. |
| `pressure_kpa` | The air pressure, from 0 to 255 kPa. |
| `readings` | A summary of one drive: an object that holds `low`, `middle`, `high`, and `samples` for each reading name. `middle` is the median, and `samples` counts the values behind it. |

- A reading name is the app's own name for it, such as `CoolantTemperature`, at most 40 characters, and an object holds at most 60. A value is in the unit of the car's standard, such as °C, km/h, or kPa, from -100,000 to 100,000.
- A field outside these tables, or a missing one, refuses the whole case. The phone then sends the case again without `call_id` and `guess_version`, and then without `evidence` too.
- A replacement without `evidence` clears it.

### The grades

The phone works out the grade, because it holds the scans, the answer, and the maintenance log. `FixGrade` in `shared/garage` holds the rules.

| `grade` | What proves the result |
| --- | --- |
| `gold` | A scan proves it. The code is gone and every monitor of the car has finished its test, or the code came back. |
| `silver` | The code is gone two weeks after the repair, but a monitor has not finished. Or the problem had no code, and the driver says that it is still fixed after two weeks. |
| `bronze` | Only the driver's word. |
| `set_aside` | Something else could explain the result. Another repair was logged within 7 days of this one, or the driver says that it did not work while scans two weeks later stay clean. |

A case with no `grade` counts as `silver` when its proof is `scan` and as `bronze` when its proof is `driver`. `DiagnosisOutcome#earned_grade` holds that rule.

### The scoring rule

The first guess is the first kind in `ranked`. `DiagnosisOutcome` gives each case one verdict on it. The first row that fits wins.

| Case | Verdict on the first guess |
| --- | --- |
| `open` or `fixed` | Waiting |
| `bronze` or `set_aside` | Left out |
| The first guess and `fixed` are both `other` | Undecided, because they may be two different repairs |
| `confirmed`, and `fixed` is the first guess | Right |
| `confirmed`, and `fixed` is another kind | Wrong |
| `failed`, and `fixed` is the first guess | Wrong |
| `failed`, and `fixed` is another kind | Undecided, because it says nothing about the first guess |

The top three count confirmed gold and silver cases only, without those where the first guess and `fixed` are both `other`. A case is right when `fixed` is among the first three kinds. `decided` is right plus wrong.

`tools/evals/score.py` holds the same rule in Python. `tools/evals/score_cases.json` lists cases with their expected verdicts, and `test/integration/diagnosis_scoreboard_test.rb` and `tools/evals/score_selftest.py` both run it. Change the rule in both places and in that file together.

### What a case may be used for

A case may be used only as [the privacy policy](../docs/privacy-policy.md) said when the phone sent it. [`SharingTerms`](app/repair_data/sharing_terms.rb) lists each wording of the purpose that the policy gives for repair cases, the time from which it counts, and the uses it allows. It also names three uses that no wording allows yet, so asking for one answers no case.

- A use is allowed for a case only if the policy allowed it both times: when the server first got the case from any phone, and when it last did. So neither a phone that sends an old case again nor a new phone that sends an old phone's case widens what its owner agreed to, and a stricter wording narrows it. A case from before the first wording allows nothing.
- Kevin ruled on 2026-12-22 that Otto may use the repairs in his answers to other owners, only as counts, and only from at least 5 owners of similar cars. The use is `answer_owners`. No code gives those counts yet. The code that does must refuse a count from fewer than 5 owners. The server knows installs and not people, so the policy says that each copy of the app counts as one owner.
- The use for [the call behind a case](#the-call-behind-a-case) is `check_guesses`. A case that does not allow it stays out of the wrong guesses and the scores by version, and its clean case has no `guess_version` and no `transcript_id`.
- The rule guards `GET /repair_cases`, `GET /admin/open_cases`, `GET /admin/wrong_guesses`, and the scores of `GET /admin/metrics`. It does not guard the database. Somebody who connects to it can read every row.

When the purpose in the policy changes, `test/repair_data/sharing_terms_test.rb` fails until the new wording is in the list:

1. Add a `Wording` with the next number, the exact text, and the uses that it allows.
2. Set `from` to a time after the merge, such as the end of that day. A case that a phone sends before people could read the new wording must not count under it.

Change the newest `Wording` in place only if the change merges before its `from`. No case has counted under it yet.

### Read the repair cases

`GET /repair_cases?use=<use>&since=<ISO 8601 time>` with `X-Otto-Admin-Key` answers `200` with the cases that allow that use. The key is `FEEDBACK_READ_KEY`. `tools/evals/score.py` and `tools/evals/export_repairs.py` read it.

| Field | What it holds |
| --- | --- |
| `use` | The use that was asked for. |
| `wordings` | Each wording of the policy, with its `number`, `from`, `text`, and `uses`. |
| `without_permission` | How many cases of real phones do not allow the use, whenever they were sent. |
| `cases` | Up to 200 clean cases last sent from `since` on, the oldest first. A case names no install. |
| `next` | Where the next page starts, as in [the feedback](#read-the-feedback), or `null`. Send the same `use` with it. |

- A missing or unknown `use` gets `400` with the known ones. A use that no wording allows gets `200` with no cases.
- [Robots](#robots) stay out.
- Two phones can send one diagnosis, such as two phones of one account or a restored phone. `RepairCases` answers it as one case. The first and the last send count over all its copies. The rest comes from one copy, a judged one before a waiting one, because a restored phone can hold an older state. Of two such copies the last sent wins.
- A case that a phone sends again moves to its new time, so a reader can see it on two pages. The copy with the newest `last_sent_at` is the right one.

`RepairCase` cleans a case, and nothing after it cleans one again. [The fields of a case](#diagnosis-outcomes) say what most values mean. These differ:

| Field | What the clean case holds |
| --- | --- |
| `case_id`, `first_sent_at`, `last_sent_at` | The `outcome_id`, the earliest `created_at` of its copies, and the latest `uploaded_at`. |
| `permission` | The number of the wording at the first send and at the last send, or `null` before the first wording, and the uses that both allow. |
| `car` | The make under [its one name](#name-matching), the model without extra spaces, `model_key` for grouping, the engine size with one decimal, and the `gearbox`, `speeds`, and `miles` of the evidence. |
| `guesses`, `repair` | `ranked` and `fixed`. |
| `guess_version` | The version of Otto that guessed, or `null` when the phone sent none or the case does not allow `check_guesses`. |
| `transcript_id` | The id for `GET /call_transcripts/<id>`, or `null` when the case has no link or does not allow `check_guesses`. |
| `grade` | The grade, or what the proof earns when the phone sent none. |
| Each list of codes | Upper case, sorted, and each code once. Text that is not a trouble code is left out. |
| `freeze_frame` | `null` when its code is not a trouble code. |
| `codes_dropped` | How many codes were left out, in the whole case. |

`null` means not known, not read, or never sent. `[]` means that the list was read and was empty.

`tools/evals/repair_cases_answer.json` holds one answer with invented cases. `test/integration/repair_cases_answer_test.rb` compares the route with it, and the export's self-test reads it. A change to the answer changes that file too.

## Push notifications

The backend sends recall alerts through Firebase Cloud Messaging (FCM HTTP v1). The design is [Otto push notifications design](https://claude.ai/artifact/C3FjbGaq5ZAGAFhUWxXVM5).

- Each phone sends its FCM token, time zone, app version, recall switch, and its garage's year, make, and model with `PUT /push_registration`, never a VIN. A car that cannot be looked up, such as one from before 1950, is left out and logs `push_registration car_skipped`.
- `RecallWatch`, in `app/push/`, runs every hour in the server process. It looks each watched car up through the vehicle knowledge cache, so NHTSA is asked about each car about once a day.
- The first look at a car learns its recalls and sends nothing, because the app already shows them. A later recall that the car does not know is new.
- `PushWindow` holds the limits. It sends only from 8 AM to 9 PM in the phone's time zone, at most once in the phone's day, and at most 3 times in 7 days. Recalls skip the 7-day cap but not the daily one. A recall that a limit holds back stays new, and the next hour tries again.
- Two new recalls for one car make one push. The push carries `kind: recall` with the car's make, model, and model year, so a tap opens that car.
- FCM's `UNREGISTERED` or `INVALID_ARGUMENT` for a token deletes the registration and its cars. Any other failure leaves the recall new for the next hour.
- An error in one car or one phone logs `recall_watch failed error=<class>`, and the run goes on with the others. An error in a whole run logs the same line, and the next hour runs again.
- Without `FCM_SERVICE_ACCOUNT_JSON`, the server logs `push off` at boot and sends nothing. Registrations are still kept.

## What each field is

[`config/data_catalog.yml`](config/data_catalog.yml) says what kind of data each stored column holds, which keys each JSON column holds, and how the rows of each table go away. `test/config/data_catalog_test.rb` compares it with the live schema, [the daily expiry](#the-daily-expiry), the routes, and the forms that check an upload. A new table, a new column, or a new key that the catalog does not name fails the test.

| Label | What it marks |
| --- | --- |
| `words` | What somebody said or wrote, or what Otto told them. |
| `identity` | A person's name or email address. |
| `secret` | A token, a key, or a phone's own encrypted copy. The server holds it only as a digest or sealed. |
| `car` | A car, its trouble, or its repair. |
| `usage` | A count, a time, a version, a setting, or a result. |
| `link` | An id that ties a row to an install, an account, a sign-in, or another row. |
| `public` | Data that NHTSA publishes. It is about no user. |

To add a column:

1. Put its name under one label in the `fields` of its table.
2. For a JSON column, list its keys under `inside`, and add the constant that its form checks to `CHECKED_AT_THE_DOOR` in the test. Write `plain` for a list of plain values, or `server` for what the server builds from Google's or Apple's answer.
3. Check [the privacy policy](../docs/privacy-policy.md), [the Play data safety answers](../docs/play/data-safety.md), and [the App Store privacy answers](../docs/app-store/app-privacy.md), because a new column can be new collection.

A new table also says under `gone` how its rows go away:

- `with: installs` or `with: users`: the database deletes a row with its install or its user.
- `step` and `days`: a step of the daily expiry deletes a row at that age.
- `queue`: each row is work to do, and a step of the daily expiry deletes the row once that work is done.
- `request`: a request to this route deletes the row itself.
- `never`: only for data about no install and no user.

A column labelled `words` or `identity` must also be one that its model can seal, and no other column may be. See [the second lock](#the-second-lock).

The test cannot tell whether a label is right. It also takes the catalog's word for what a `plain` or `server` column holds, and for which table a `queue` step works. A reviewer checks these.

## The daily expiry

`DailyExpiry`, in `app/jobs/daily_expiry.rb`, deletes expired feedback, call transcripts, diagnostic logs, diagnosis outcomes, usage turns, talk, consults, the all-installs counts of voice keys and consults, tester requests, and the record of [who opened the data](#who-opened-the-data) when the Rails server boots and every 24 hours after, from a thread in the Puma process. After the deletes, it clears the answers of [consults](#consults) older than 7 days, files [feedback that has no issue](#feedback-issues), deletes the GitHub issues that `DELETE /install` queued, then revokes the [Apple tokens](#apple-tokens) that `DELETE /account` left queued. Last, it seals the rows that are still plain, for [the second lock](#the-switch). `config/initializers/daily_expiry.rb` starts it in a server, not in a console, a test, or a migration. Each kind logs `<kind> deleted=<count>`, such as `feedback_expiry deleted=3` or `voice_key_day_expiry deleted=1`. Usage turns, talk, and consults are deleted by day, each through an index on `day`. A failed kind logs `<kind> failed error=<class>`, the other kinds still run, and the next run tries again. Any error but a shutdown keeps the loop alive. One thread is enough because the Lightsail service runs one process at scale 1. A deploy restarts the server, which runs it at once. No cron or second container is needed.

## Configuration

| Variable | Use |
| --- | --- |
| `DATABASE_URL` | The Postgres database. Production reads it and nothing else, so the database host can change without a code change, and fails to boot without it. Development and test default to the local `backend_development` and `backend_test` databases. |
| `SECRET_KEY_BASE` | Rails' own secret. Production has no `credentials.yml.enc`. Keep it: [report seals](#report-seals) check only with it, and the stored [Apple tokens](#apple-tokens) open only with it, so after a change an account that is deleted cannot be revoked at Apple until its user signs in again. It also opens [what people said, their names, and their email addresses](#the-second-lock), and losing it loses them for good. [Change it](#change-secret_key_base) only with the old one as a second key. |
| `VIN_HASH_KEY` | The key for VIN hashes, at least 64 characters, from `openssl rand -hex 32`. Production fails to boot without it. Keep it: a new key gives every car and its codes a new hash, so a consult after the change does not reuse an answer saved before it. Development and test use a fixed key that is not a secret. |
| `FEEDBACK_READ_KEY` | The admin key for every request that takes `X-Otto-Admin-Key`, from `openssl rand -hex 32`, at least 32 bytes. Optional. Without it, they all answer `404`. See [read the feedback](#read-the-feedback). |
| `CAR_BUILDER_URL`, `CAR_BUILDER_SECRET` | The address of [the 3D car builder](#build-a-3d-car), and the 64 hex characters that it shares with this backend, from `openssl rand -hex 32`. Optional. Without both, `POST /car_builds` answers `503`. The server refuses to boot with only one of the two. |
| `FEEDBACK_ISSUES_TOKEN`, `FEEDBACK_ISSUES_REPO` | A GitHub token with **Issues** and **Administration** read and write, and the repository as `owner/name`, for [feedback issues](#feedback-issues) and [account stops](#account-stops). Optional. Without both, feedback is stored and not filed, and nobody is told when a vendor's account runs out. Only one of the two, or a repository that is not `owner/name`, refuses to boot. Set them with `gh secret set FEEDBACK_ISSUES_TOKEN --repo kevinmyo-code/carwiz` and `gh variable set FEEDBACK_ISSUES_REPO --repo kevinmyo-code/carwiz --body <owner>/<name>`, then run **Deploy backend**. GitHub refuses secret and variable names that start with `GITHUB_`. |
| `CARTESIA_API_KEY` | The Cartesia API key for voice keys. Optional. Without it, `POST /voice_tokens` answers `503`. See [direct voice](../docs/direct-voice.md#set-it-up). |
| `BEDROCK_TOKEN_ACCESS_KEY_ID`, `BEDROCK_TOKEN_SECRET_ACCESS_KEY` | The access key of the IAM user that signs Bedrock keys. Optional. Without both, `POST /voice_tokens` answers `503`. |
| `ANTHROPIC_CONSULT_API_KEY` | The Anthropic API key of [consults](#consults) on Claude Opus 5.6. Optional. Without it, every consult fails with `502`. See [direct voice](../docs/direct-voice.md#the-deeper-look-on-anthropic). |
| `ANTHROPIC_PHONE_SIGN_IN` | JSON with `organization_id`, a UUID, `federation_rule_id`, which starts with `fdrl_`, and `private_key`, a P-256 private key in PEM. Rails signs in to Anthropic with it to get the phone's Claude Haiku 5.5 token. Optional. Without it, `POST /voice_tokens` answers with no `anthropic` field. A malformed value refuses to boot. See [the setup](../docs/direct-voice.md#claude-haiku-55-on-anthropic). |
| `CARTESIA_ADMIN_API_KEY` | A Cartesia admin key, `sk_car_admin_...`, for this month's credits on the control center. Optional. See [the control center](../docs/control-center.md#set-it-up). |
| `AWS_COST_ACCESS_KEY_ID`, `AWS_COST_SECRET_ACCESS_KEY` | The `otto-cost-reader` access key from `infra/cost-reader.yaml`, for this month's AWS cost on the control center. Optional. |
| `MONTHLY_SPEND_CAP_CENTS` | The [monthly spend cap](#the-monthly-spend-cap) for each install, in cents. Optional, 300 when unset. A value below 1 refuses to boot. Set it with `gh variable set MONTHLY_SPEND_CAP_CENTS --repo kevinmyo-code/carwiz --body 1000` and run **Deploy backend**. |
| `DAILY_TALK_MINUTES` | The direct voice talk minutes for each install each UTC day. Optional, 30 when unset. A value below 1 refuses to boot. Set it with `gh variable set DAILY_TALK_MINUTES --repo kevinmyo-code/carwiz --body 45` and run **Deploy backend**. |
| `GOOGLE_CLIENT_IDS` | The Google OAuth client ids that may be a token's audience, separated by commas. Optional. Without it, a Google sign-in answers `503`. Client ids are not secret. Set it with `gh variable set GOOGLE_CLIENT_IDS --repo kevinmyo-code/carwiz --body "<web id>,<android id>,<ios id>"` and run **Deploy backend**. See [sign-in](#sign-in). |
| `FCM_SERVICE_ACCOUNT_JSON` | The JSON key of the Google service account that sends pushes, with only the Firebase Cloud Messaging API Admin role. Optional. Without it, no push is sent. A value that is not a service account key with an RSA private key refuses to boot. Set it with `gh secret set FCM_SERVICE_ACCOUNT_JSON --repo kevinmyo-code/carwiz < key.json` and run **Deploy backend**. See [push notifications](#push-notifications). |
| `APPLE_CLIENT_IDS` | The Apple client ids that may be a token's audience, separated by commas. Optional, `com.kevinmyo.otto` when unset. |
| `APPLE_SIGN_IN_KEY_ID`, `APPLE_SIGN_IN_KEY` | The 10-character id of a Sign in with Apple key, and the text of its `.p8` file, a P-256 private key. Optional. Without both, an Apple sign-in answers `503`. Only one of the two, a malformed value, or no `APPLE_TEAM_ID` refuses to boot. Set them with `gh secret set APPLE_SIGN_IN_KEY_ID --repo kevinmyo-code/carwiz` and `gh secret set APPLE_SIGN_IN_KEY --repo kevinmyo-code/carwiz < AuthKey_<key id>.p8` and run **Deploy backend**. See [Apple tokens](#apple-tokens). |
| `SYNC_KEY_SECRET` | The secret that wraps each user's sync key, 64 hex characters, from `openssl rand -hex 32`. Optional. Without it, `POST /sync/key` answers `503`. A set but malformed value refuses to boot. Set it once and keep it: the stored keys open only with the secret that wrapped them. See [account sync](#account-sync). |
| `ANDROID_MINIMUM_BUILD`, `ANDROID_RECOMMENDED_BUILD`, `IOS_MINIMUM_BUILD`, `IOS_RECOMMENDED_BUILD` | The oldest build that may run, and the build the app suggests, for each phone. Optional. Unset asks nobody to update. A value that is not a whole number of at least 1 refuses to boot. See [make people update](../docs/release.md#make-people-update). |
| `IOS_STORE_URL` | The TestFlight or App Store page that the iPhone app opens to update. Rails refuses to boot when an iPhone build is set without it, or when it is on another site. |
| `PLAY_INTEGRITY_SERVICE_ACCOUNT` | The JSON key of the Google service account that reads Android proofs for the [app check](#app-check). Optional. A value that is not such a key refuses to boot. See [set up Android](../docs/app-check.md#set-up-android). |
| `APPLE_TEAM_ID` | The 10-character Apple Team ID, part of the App ID that an iPhone's proof must name, and the issuer of the client secret for [Apple tokens](#apple-tokens). Optional. See [set up the iPhone](../docs/app-check.md#set-up-the-iphone). |
| `APP_CHECK_ENFORCED_FROM` | A UTC date such as `2027-01-15`. Installs registered on or after it need a passed app check for voice keys and consults. Optional, and unset nobody is refused. It refuses to boot without both values above. Kevin decides when to set it. See [refuse phones that have not passed](../docs/app-check.md#refuse-phones-that-have-not-passed). |
| `RAILS_MAX_THREADS` | Puma threads. The database gets 2 more connections, for the vehicle knowledge fetches. The deploy sets 16, because each of up to 5 consults holds a Puma thread for up to 36 seconds while the model answers. |

One setting is a line in `config/application.rb`, not a variable: [the switch of the second lock](#the-switch).

Production logs at `info` and ignores `RAILS_LOG_LEVEL`. At `debug`, Rails would log SQL and the body of a request that does not parse.

## Request logs

Kevin ruled on 2026-12-13, in #186, that no log line holds an IP address.

- `RequestLogger`, in `lib/request_logger.rb`, replaces `Rails::Rack::Logger`. Its `Started` line keeps the method, the filtered path, and the time, and drops the client address. The request id is the tag on each line.
- No line holds any part of a request body. `UnparsedBody`, in `lib/unparsed_body.rb`, keeps Rails from parsing it, so `Parameters` holds only the path and the query string. An action reads the body through `request_body`.
- Only [the limits by address](#limits-by-address) read `request.remote_ip`. The IP spoofing check is off, so Rails never raises its spoofing error, whose message names the addresses in `Client-IP` and `X-Forwarded-For`. Code that reads `remote_ip` must not log it.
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

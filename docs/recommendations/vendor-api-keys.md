# Recommendation: where vendor API keys live

Status: recommendation, not decided. Kevin settles it. On 2026-12-11 Kevin chose an on-phone cascade, not the Gemini Live API, and a Rails backend. The Gemini Live token parts below no longer apply. On 2026-12-12 Kevin ruled that Rails forwards the cascade's Gemini calls with the key, because Gemini ephemeral tokens work only with the Live API. See "Decided" in [the open decisions](../open-decisions.md) and [the architecture](../architecture.md). Since 2026-12-20 the apps no longer call Gemini. The phone streams to Cartesia, Anthropic, and Bedrock with 10-minute keys from the backend, as [direct voice](../direct-voice.md) describes.

## Recommendation

No vendor key ships in a store build. A small token broker holds the keys.

- The broker is one stateless HTTP function with one job. It checks that the caller is a genuine install of the app, then hands the phone a credential that expires in minutes.
- For a vendor that offers short-lived tokens, the broker mints one, and the phone streams to the vendor directly. Gemini Live and Cartesia both offer such tokens.
- For a vendor that offers no such token, the same function forwards the request and adds the key. The Claude API offers no token that an Android app can use.
- The broker accepts a request only with a valid Firebase App Check token. On Android, App Check uses Play Integrity. On iOS, it uses App Attest.
- Debug builds keep keys in `local.properties`, as LEGION does. A release build has no key field, and the release build fails if a key is set.

This choice does not settle the backend row. The broker has no database and no accounts, so it can move into whatever backend Kevin picks later, or stay on its own.

## The smallest thing to build first

1. Write one endpoint, `POST /voice-token`. It verifies the App Check token, then mints one Gemini Live ephemeral token with `uses: 1`, a 1-minute window to start the session, and the model and config locked.
2. Have the phone open the Live session with that token in place of a key.
3. Add a budget alert at each vendor before any tester gets a build.

Deploy it where the owner already has an account. LEGION runs on Cloud Run, and the App Check Admin SDK has Node.js, Python, Go, and Java versions. Supabase Edge Functions or Cloudflare Workers also fit. Whether the Admin SDK runs there is not checked. A plain JWT library can verify App Check tokens on any host.

## Why

- Any key inside an APK can be extracted. A leaked key bills the owner until someone rotates it.
- Voice speed is the product. In LEGION, a chat turn takes 1.9 s to first audio. A token lets the audio stream go phone to vendor with no extra hop. A proxy hop on every audio frame adds delay that was never measured. Not checked.
- The text model call is one request per turn, so one extra hop costs less there. LEGION's text model stage took 1.0 s. The cost of the extra hop is not checked.
- Gemini ephemeral tokens work only with the Live API. Any other Gemini call goes through the forwarding path.

## Options compared

| Option | Key exposure | Voice latency | Build now | Abuse control |
| --- | --- | --- | --- | --- |
| Keys in the app | Full. Anyone can extract and reuse them. | Lowest. | Nothing. | None. Rotation needs an app update. |
| Thin proxy for every call | None. | One extra hop on every audio frame and every request. | A WebSocket relay for audio plus a request proxy. | App Check at the proxy. |
| Token broker, forward only what has no token (recommended) | A token expires in minutes. A Gemini token is locked to one config. | Direct streaming for speech-to-text and text-to-speech. One hop for the text model. | One function. | App Check at the broker, single-use tokens. |
| Firebase AI Logic for Gemini | None. Google runs the proxy. | Direct to Google. | No server code. | App Check and per-user rate limits built in. Covers Gemini only. Live API support is in Preview. |

## Risks

- App Check stops some abuse, not all. Firebase's own page says it does not guarantee to remove all abuse.
- App Check proves the app is genuine. It does not identify the person. Per-install or per-user limits need an identity, such as Firebase Anonymous Auth. Its limits are not checked.
- Play Integrity has a default quota of 10,000 calls a day on the Standard tier. App Check caches its token on the phone, so one call covers many requests. The cache lifetime is not checked.
- Replay protection, which consumes each App Check token once, is in beta and adds a round trip. Use it only on the token endpoint.
- Gemini ephemeral tokens need the `v1beta` API.
- The Claude API App Attest path is iOS and macOS only, and its Swift package is in beta. It may let the iOS app skip the forwarding path later. It does not help Android.

## Sources

All read on 2026-12-11.

- Gemini ephemeral tokens: https://aistudio.google.com/docs/live-api/ephemeral-tokens
- Claude API authentication: https://platform.claude.com/docs/en/manage-claude/authentication
- Claude API App Attest: https://platform.claude.com/docs/en/manage-claude/app-attest
- Cartesia client authentication: https://docs.cartesia.ai/get-started/authenticate-your-client-applications
- Firebase App Check: https://firebase.google.com/docs/app-check
- App Check for a custom backend: https://firebase.google.com/docs/app-check/custom-resource-backend
- Firebase AI Logic: https://firebase.google.com/docs/ai-logic
- Firebase AI Logic Live API: https://firebase.google.com/docs/ai-logic/live-api

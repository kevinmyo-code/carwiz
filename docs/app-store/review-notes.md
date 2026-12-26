# App Review notes

This page holds what Otto tells Apple's reviewers: the App Review Information notes, the export compliance answer, and the age rating answers. TestFlight's first build for outside testers goes through a beta review that reads the same notes, so fill them in before the first external TestFlight build.

## App Review Information

| Field | Value |
| --- | --- |
| Sign-in required | No. Sign-in is optional, and every feature but sync between phones works without it. A reviewer signs in with their own Apple Account, so Otto needs no demo account. |
| Contact | Kevin's name, phone, and email, set in App Store Connect. Never in this repository. |
| Attachment | A screen recording of a call on an iPhone, with an adapter linked. Kevin records it once the first TestFlight build is on his phone. |

## Notes for the reviewer

Paste this into the Notes field. At most 4,000 characters.

> Otto is a voice assistant for car owners. The user plugs a Bluetooth LE OBD2 adapter into the car's diagnostic port, and Otto reads the car's trouble codes and live data while the user talks to him.
>
> How to review without a car:
> 1. Open Otto. First run shows "Set up your first car". Tap Call Otto.
> 2. Allow the microphone. Ask a general question, such as "What does code P0420 mean?" or "Is it safe to drive with the check-engine light on?". Otto answers by voice and shows the words when you tap Chat.
> 3. Without the microphone, tap Chat with Otto on the home screen to type instead.
> The garage, scan, live data, and freeze frame screens need an adapter in a running car. The attached video shows them with an adapter linked.
>
> Why Otto asks for each permission:
> • Microphone: Otto listens only while a call is on, to turn speech into text. Otto keeps no recordings.
> • Bluetooth: Otto finds and talks to the OBD2 adapter, a Bluetooth LE device that the user plugs into the car. Otto does not use Bluetooth for location and shows no beacons. iOS asks at the first scan.
> • Camera and photos: the user can send a photo of the car or a warning light during a call, or set a photo for a car in the garage.
> • Notifications: Otto shows a car alert, such as a new trouble code or an engine running hot. iOS asks when the user looks for an adapter.
>
> Background use: Otto declares two background modes. Audio keeps a spoken call going when the screen locks. Bluetooth central keeps the link to the car's OBD2 adapter during a drive, so Otto can alert the driver, and reconnects it when the user comes back to the car.
>
> Optional sign-in: Settings > Account offers Sign in with Apple and Google sign-in. It only keeps the user's cars and notes the same on all their phones. Settings > Account > Delete my account deletes the account and its data on our server, and revokes the Sign in with Apple token.
>
> Third-party services: during a call, the voice goes to Cartesia for speech-to-text and text-to-speech, and the words go to Anthropic's Claude to write Otto's answers, or to Claude on Amazon Bedrock when Anthropic does not answer. When the user says yes to a deeper look, our server passes the car's facts and the call's words to Claude, which may search the web. To make a 3D model of the user's car, the app sends the photos from the walk to Modal, a cloud company, after it asks. The privacy policy names all four. Otto has no ads, no tracking, and no in-app purchases.
>
> Otto gives general guidance, not a repair order. It tells users to ask a mechanic before a repair that affects safety, and not to take their eyes off the road.

## Export compliance

`ITSAppUsesNonExemptEncryption` is `false` in `iosApp/project.yml`, so App Store Connect asks no export questions for each build. Otto uses only the encryption built into iOS, for HTTPS and secure WebSockets, the iOS keychain, and account sync, which seals the user's data with Apple's CryptoKit before it uploads it. [Apple asks for no documents](https://developer.apple.com/help/app-store-connect/reference/app-information/export-compliance-documentation-for-encryption/) when an app uses only the encryption in its operating system. If a future change adds a crypto library of its own, the answer changes.

## Age rating

Answer the questionnaire in App Store Connect this way. Each content question gets **None** or **No**:

| Question | Answer | Why |
| --- | --- | --- |
| Violence, sexual content, profanity, horror, drugs, gambling, contests | None | Otto talks about cars. |
| Medical or treatment information | None | |
| Unrestricted web access | No | Otto shows no web pages itself. A link, such as a page that a deeper look cites, opens in the phone's browser. |
| User-generated content shared with other users | No | Nothing a user says on a call reaches another user. A car's new owner gets the repair names that the last owner typed, and only through [a link that the last owner makes](../privacy-policy.md#when-you-give-a-car-to-its-new-owner-through-our-server). Other owners get only [counts of repairs](../privacy-policy.md#repair-cases). |
| Messaging or chat with other people | No | The user talks only to Otto. |

The privacy policy says that Otto is for people 18 and over, as on Google Play. If the questionnaire offers an age floor, pick 18+. Kevin decides whether to keep that floor for the store.

## Likely review issues

These are the guidelines most likely to stop Otto in review, with what is done about each.

| Guideline | Risk | Status |
| --- | --- | --- |
| 5.1.2(i) data shared with third-party AI | Apple asks apps to get permission before they send personal data to a third-party AI service, and rejects apps that do not. Otto sends voice to Cartesia and the call's words to Anthropic, or to Amazon Bedrock as the backup. | Built, #518: both apps show a consent sheet before the first call or chat that names Cartesia, Anthropic, and Amazon Bedrock. Nothing is sent until the user agrees. Since 2026-12-24 the sheet also says that a deeper look sends what was said and may search the web, and everyone is asked again. Since 2026-12-26 it also says that Help improve Otto is on, what it sends to Otto's server, and where to turn it off, and everyone is asked again. |
| 5.1.1 privacy policy | The policy must match what the app sends. | Fixed, #519: the iPhone section lists photos, transcripts, recall lookups, and the home screen request. Both apps link the policy in Settings and on the consent sheet. |
| 5.1.1(v) account deletion | An app with accounts must let the user delete the account in the app, and must revoke the Sign in with Apple token. | Built. **Delete my account** is in Settings, and the backend revokes the token. It needs the key from [the accounts plan](../proposals/accounts.md#what-only-kevin-can-set-up). Nobody has tried it against Apple yet. |
| 2.1 app completeness | A reviewer without a car sees empty garage screens. | The notes explain a call without an adapter, and the video shows the rest. |
| 4.2 minimum functionality | A thin app can be refused. | Otto's call, garage, logbook, and live data are full features. |
| 2.5.4 background modes | Apple refuses background modes an app does not need. | Otto declares two. Audio is for a spoken call. Bluetooth central is for the OBD2 adapter during a drive, which reads the car and raises the alerts. |

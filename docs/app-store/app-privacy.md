# App Store privacy answers

This page holds the answers for the App Privacy section of App Store Connect, the label that the store shows as "App Privacy". They follow [the Google Play data safety answers](../play/data-safety.md), [the privacy policy](../privacy-policy.md), and the iPhone code on `dev` on 2026-12-19, with the app check of 2026-12-21 and the accounts of 2026-12-22. Sign-in is not switched on yet, but the answers cover it, so that the label is right on the day that it is. When the app changes what it sends off the phone, change this page, the Play page, and the policy together.

Apple's definitions decide each answer:

- Data is **collected** when it leaves the phone and Otto or a partner can keep it longer than the request needs. Cartesia may keep what it receives, and it does not say for how long, so audio and replies count as collected. Otto's Cartesia account has model training turned off since 2026-12-22.
- Data is **linked to the user** when it is tied to an identity, an account, or a device id. Otto's server ties call text and logs to the install id, so those are linked. Cartesia and Amazon Bedrock get no install id.
- **Tracking** means joining Otto's data with other companies' data for ads, or sharing it with a data broker. Otto does neither.

The answers cover the Android superset where the iPhone app is about to catch up, so the label does not need a change with each iPhone feature.

## Overview

| Question | Answer |
| --- | --- |
| Do you or your third-party partners collect data from this app? | Yes |
| Is data used to track the user? | No, for every type |
| Privacy policy URL | <https://github.com/kevinmyo-code/carwiz/blob/dev/docs/privacy-policy.md> |
| User privacy choices URL | <https://github.com/kevinmyo-code/carwiz/blob/dev/docs/privacy-policy.md#your-choices-and-rights> |

## Data types

| Apple data type | Linked to the user | Purposes | What it is in Otto |
| --- | --- | --- | --- |
| Contact Info: Name | Yes | App Functionality | The name the user asks Otto to use. It goes to the language model on Amazon Bedrock during a call. If the user signs in, Otto's server keeps it with the account. |
| User Content: Audio Data | No | App Functionality | The microphone during a call, sent to Cartesia for speech-to-text. Otto keeps no recording. |
| User Content: Photos or Videos | Yes | App Functionality | A photo the user sends in a call, sent to the language model. The photos of the user's car that Modal turns into [a 3D car](../privacy-policy.md#when-you-make-a-3d-car-from-your-phone-to-modal), deleted when the build ends. Otto's server keeps the build's id with the install id, so the answer is linked. |
| User Content: Customer Support | Yes | App Functionality | An issue report the user sends, in a call or typed, kept on Otto's server for 180 days. A copy goes to a private GitHub issue tracker. |
| User Content: Other User Content | Yes | App Functionality, Analytics | The call's words, sent to the language model during a call. With **Help improve Otto** on, the call's text, its tool calls, and the user's rating of the call go to Otto's server, which keeps them for 1 year. So does [a repair case](../privacy-policy.md#repair-cases) for each diagnosis: the car, with its transmission and mileage rounded to 5,000 miles, the codes, the freeze frame, the outside temperature and air pressure, a summary of the engine readings before the diagnosis and after the repair, what Otto thought was wrong, the repair, its cost, whether it worked, which version of Otto made the diagnosis, and which call it came from. The car's make, model, year, codes, freeze frame, monitors, live readings, and logbook go to the language model, and the VIN goes to NHTSA's VIN decoder. If the user signs in, Otto's server keeps [a synced copy](../privacy-policy.md#what-our-server-keeps-for-your-account) of the cars, with their VINs, scans, and logbook, of the diagnoses, and of Otto's notes from the calls. The iPhone encrypts the copy, but the server holds the key, so it counts as collected. |
| Identifiers: User ID | Yes | App Functionality | The random install id and the install token's fingerprint. The server uses them to check requests and to limit talk time each day. With them it keeps the result of [the app check](../app-check.md), in which Apple certifies that the app is real. If the user signs in, the account also holds Apple's or Google's id for the user and, for Apple, an encrypted token that the server uses to end the sign-in when the user deletes the account. |
| Identifiers: Device ID | Yes | App Functionality | With **Recall alerts** on, the Firebase Cloud Messaging push token, kept on Otto's server with the phone's time zone and each garage car's year, make, and model to send recall notifications. |
| Diagnostics: Crash Data | No | App Functionality | With **Help improve Otto** on, a report to Firebase Crashlytics when the app crashes: the stack trace, the app and iOS versions, the iPhone model, and two random ids that Firebase makes for the install. Crashlytics keeps it for 90 days. Otto adds no user data to it and does not link it to the install id. |
| Diagnostics: Performance Data | Yes | Analytics, App Functionality | With **Help improve Otto** on, how long each step of each turn took and which services answered. |
| Diagnostics: Other Diagnostic Data | Yes | Analytics, App Functionality | With **Help improve Otto** on, the errors from each call, and the diagnostic log: Bluetooth searches and connections, adapter commands and replies, scan, live reading, and drive watch events, errors, and crash stack traces. Otto's server keeps each log batch for 90 days. |

Otto collects no location, contacts, health, financial, browsing, search, purchase, or advertising data. Its only device id is the push token for recall alerts. Otto contains no third-party analytics or ad code. Its only third-party code is Firebase: Crashlytics for crash reports, and Cloud Messaging for recall notifications, with Firebase's automatic data collection off. The random ids that Firebase makes for the install count crashes, are not linked to the user, and are not used for tracking.

## The privacy manifest

`iosApp/Otto/PrivacyInfo.xcprivacy` is the app's privacy manifest. It says that Otto does not track, and it gives Apple's reason for each API that needs one: UserDefaults (CA92.1), file timestamps (C617.1), and system boot time (35F9.1). It also declares Crash Data, not linked and not tracking, for Firebase Crashlytics, and Device ID, linked and not tracking, for the recall alerts push token. Firebase ships its own privacy manifests for its SDKs. After the first upload, App Store Connect emails Kevin if any linked code, such as ONNX Runtime, calls an API that the manifest does not list. Add that API and its reason, then upload again.

## Open questions for Kevin

- Does the user's email address count as collected? The sign-in answer from Google, and sometimes from Apple, carries it to the server, which reads and keeps none of it. Apple counts data as collected only when it is kept longer than the request needs, so this page does not list **Contact Info: Email Address**. Kevin decides.
- Apple's guideline 5.1.2(i) asks an app to get the user's permission before it sends personal data to a third-party AI service. Otto sends the user's voice to Cartesia and the call's words to Claude on Amazon Bedrock. Otto asks no such permission today. See [the review notes](review-notes.md#likely-review-issues).
- [The privacy policy's iPhone section](../privacy-policy.md#the-iphone-app) says that the iPhone app sends no photos and no transcripts. The iPhone app now has the Photo key and **Help improve Otto**, so that section must be updated before submission.
- The diagnostic log names the user's adapter and the identifier iOS gives it. That identifier belongs to the adapter, not to the iPhone, so this page does not count it as a device id. Kevin decides.
- A repair case holds what a repair cost, if the user logged it. Does Apple count that as **Purchases** or **Financial Info**? This page counts it with the logbook, under **Other User Content**. Kevin decides.

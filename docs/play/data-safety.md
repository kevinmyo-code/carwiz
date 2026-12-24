# Google Play data safety answers

This page holds the answers that Otto gives in the Data safety form of Play Console. They follow [the privacy policy draft](../privacy-policy.md) and the code on `dev` on 2026-12-18, with the app check of 2026-12-21, the accounts of 2026-12-22, calls at Anthropic since 2026-12-23, and what a deeper look sends since 2026-12-24. Kevin reviews them before the closed test goes to review. When the app changes what it sends off the phone, change this page, the privacy policy, and the form together.

Google's definitions decide each answer:

- Data is **collected** when it leaves the phone, even when no server keeps it. Data that only goes to a service provider that works for Otto, such as Cartesia, Anthropic, Amazon Bedrock, or Gemini, is **not shared**.
- Data that no longer points to anybody is **not shared** either, by [Play's guide to the form](https://support.google.com/googleplay/android-developer/answer/10787469). So the counts that Otto may give other owners from [repair cases](../privacy-policy.md#repair-cases) change no answer.
- Data is **processed ephemerally** when it is kept only in memory and only for as long as one request needs it.

## Overview

| Question | Answer |
| --- | --- |
| Does the app collect or share any of the required user data types? | Yes |
| Is all user data encrypted in transit? | Yes. Every request uses HTTPS or WSS. |
| Which account creation methods does the app support? | OAuth: optional sign-in with Google. Otto has no username and password. |
| Delete account URL | <https://github.com/kevinmyo-code/carwiz/blob/dev/docs/privacy-policy.md#delete-my-account>. That section names Otto, gives the steps in the app, and gives an email address for a user who no longer has the app. |
| Can users ask for their data to be deleted? | Yes. **Delete my data** in Settings deletes what the server keeps about the install, then what the app keeps on the phone. **Delete my account** in Settings deletes the account, with its synced data, and what the server keeps about every install signed in to it. |

## Data types

| Play data type | Collected | Shared | Ephemeral | Required or optional | Purposes | What it is in Otto |
| --- | --- | --- | --- | --- | --- | --- |
| Personal info: Name | Yes | No | No | Optional | App functionality, Account management | The name the user asks Otto to use. It goes to the language model during a call. If the user signs in, Otto's server keeps it with the account until **Delete my account**. |
| Personal info: User IDs | Yes | No | No | Optional | App functionality, Account management | If the user signs in, Otto's server keeps Google's id for the user with the account until **Delete my account**. |
| Personal info: Email address | Yes | No | Yes | Optional | Account management | Google's sign-in answer carries it to Otto's server, which does not read it and keeps none of it. Play counts data that leaves the phone, even when no server keeps it. |
| Financial info: Purchase history | Yes | No | No | Optional | App functionality, Analytics | What a repair cost, if the user logged it. During a call it goes to the language model with the maintenance log, so that Otto can answer about it. When **Help improve Otto** is on, it goes to Otto's server with [the repair case](../privacy-policy.md#repair-cases), which keeps it for 1 year. |
| Messages: Other in-app messages | Yes | No | No | Optional | App functionality, Analytics | The call's words go to the language model during a call. When the user says yes to [a deeper look](../privacy-policy.md#a-deeper-look-through-our-server-to-anthropic), they also go through Otto's server to Anthropic, and the server does not keep them. When **Help improve Otto** is on, the call's text, with each tool call and its arguments, goes to Otto's server, which keeps it for 1 year. If the user rates the call, the rating is kept with it. An issue report that the user sends, in a call or typed, is kept for 180 days, and a copy goes to a private GitHub issue tracker. |
| Photos and videos: Photos | Yes | No | No | Optional | App functionality | A photo that the user sends in a call. The photos of the user's car that Modal, a service provider, turns into [a 3D car](../privacy-policy.md#when-you-make-a-3d-car-from-your-phone-to-modal). Modal keeps them until the build ends, at most about 1 day, and the finished car for at most 7 days, so this type is not ephemeral. |
| Audio: Voice or sound recordings | Yes | No | Yes | Required | App functionality | The microphone during a call, sent to speech-to-text. Otto keeps no recording. |
| App info and performance: Diagnostics | Yes | No | No | Required | Analytics, App functionality | The timing marks of the last 5 turns, sent with a problem report. When **Help improve Otto** is on, each call's log: how long each step of each turn took, which speech and language services answered, and errors. Kept with the call's text for 1 year. Kevin ruled on 2026-12-18 that phones send text turns and latency data, never audio. When **Help improve Otto** is on, the phone also sends its diagnostic log in batches: Bluetooth searches and connections, adapter commands and replies, scan, live reading, and drive watch events, errors, and crash stack traces, with VIN replies hidden. The server keeps each batch for 90 days. Google's ML Kit, which reads a VIN or a build sheet from a photo on the phone, sends Google its usage and performance data whatever that switch says, so this type is required. |
| App info and performance: Crash logs | Yes | No | No | Optional | App functionality, Analytics | When **Help improve Otto** is on, a report to Firebase Crashlytics when the app crashes: the stack trace, the app and Android versions, the phone model, free memory and storage, and whether the app was in front. Google processes it for Otto as a service provider, so it is not shared. Crashlytics keeps it for 90 days. |
| App activity: Other user-generated content | Yes | No | No | Required | App functionality, Analytics | The car's make, model, year, trouble codes, freeze frame, monitors, live readings, and maintenance log, sent to the language model during a call and to NHTSA for recalls. The VIN goes only to NHTSA's VIN decoder, from the phone. When **Recall alerts** is on, the server keeps each garage car's year, make, and model, at most 10, to send recall notifications, until the app sends a new list or the install is deleted. When **Help improve Otto** is on, the server keeps [a repair case](../privacy-policy.md#repair-cases) for each diagnosis for 1 year: the car, with its transmission and mileage rounded to 5,000 miles, the codes, the freeze frame, the outside temperature and air pressure, a summary of the engine readings before the diagnosis and after the repair, what Otto thought was wrong, the repair, its cost, whether it worked, which version of Otto made the diagnosis, and which call it came from. If the user signs in, the server keeps [a synced copy](../privacy-policy.md#what-our-server-keeps-for-your-account) of the cars, with their VINs, scans, and maintenance log, of the diagnoses, and of Otto's notes from the calls, until the user deletes them or the account. The phone encrypts the copy, but the server holds the key, so it is not end-to-end encrypted and counts as collected. |
| Device or other IDs | Yes | No | No | Required | App functionality, Analytics, Fraud prevention, security, and compliance | The random install id and the fingerprint of the install token, which the server uses to check requests and to enforce daily limits. [The app check](../app-check.md) also sends Google's Play Integrity service details of the app, the phone, and its Google Play license, as [the policy](../privacy-policy.md#checking-that-the-app-is-real-with-google-or-apple) lists. The server keeps only the result. When **Help improve Otto** is on, a crash report also carries the Crashlytics installation id and the Firebase installation id, random ids that Firebase makes for the install and uses to count how many installs a crash hits. When **Recall alerts** is on, the Firebase Cloud Messaging push token, kept with the phone's time zone to send recall notifications. Firebase is a service provider, so the token is not shared. ML Kit sends Google ids for the install or the device with its usage data. |

A car that the user [gives to its new owner](../privacy-policy.md#when-you-give-a-car-to-its-new-owner-through-our-server) adds no row. Only the two owners hold the key, so Otto's server cannot read it, and Play asks for no declaration of data that is end-to-end encrypted that way. See [Play's guide to the form](https://support.google.com/googleplay/android-developer/answer/10787469).

Otto collects no location, contacts, calendar, files, health, or web-browsing data, no financial data except what a repair cost, and no advertising ID.

On 2026-12-22 Kevin approved the answers for purchase history, crash logs, diagnostics, and kept car data, and the form went to Google for review that day. With the photo reader's answers, submitted later that day, it matches the table except for the accounts answers below. On 2026-12-23, at Kevin's request, purchase history also got the purpose App functionality, because a call sends logged costs to the language model. That change went to Google for review the same day. Before the release that first sends them, check in Play Console that Google published it.

## The 3D car's answers

The 3D car changes one answer. For **Photos**, "Is this data processed ephemerally?" goes from yes to no, because the photos wait on Modal's disk while the car is built. "Shared" stays no, because Modal works for Otto as a service provider. Kevin changes it in Play Console and submits it before the first release that has the 3D car.

## The photo reader's answers

Kevin picked Google's ML Kit as Android's photo reader on 2026-12-22. Its [data disclosure](https://developers.google.com/ml-kit/android-data-disclosure) changed two answers, which were saved in Play Console and submitted for Google's review that day:

1. **App info and performance: Diagnostics** is required, because ML Kit sends its usage data whatever the user picks.
2. **Device or other IDs** also has the purpose **Analytics**.

The photo reader does not change Photos, because the photo of a VIN or a build sheet never leaves the phone. Before the first release to testers that has the "Scan with camera" button, check in Play Console that Google published the change.

## Change the form before sign-in is switched on

Sign-in is not switched on as of 2026-12-22. Save these answers in Play Console before the release in which Android users can sign in, and not after it. [The accounts plan](../proposals/accounts.md#before-sign-in-is-switched-on) lists the other steps.

1. Set the account creation method to **OAuth**, and enter the **Delete account URL**.
2. Add **Personal info: User IDs** and **Personal info: Email address** as in the table.
3. Add **Account management** to the purposes of **Personal info: Name**, and change its answer to not processed ephemerally. The form calls the name ephemeral today, because no server keeps it without an account.
4. Check that the answers for **Other user-generated content** still match the table. The synced copy adds no new data type.

## Open questions for Kevin

- **Help improve Otto** is on for a new install. Play counts that call text as optional because the user can turn it off.
- The diagnostic log names the user's adapter and, on Android, its Bluetooth address. Does that address make **Device or other IDs** cover more than the install id? Play's definition names device identifiers of the phone itself, and the address belongs to the adapter, so this page leaves that row as it is. Kevin decides.

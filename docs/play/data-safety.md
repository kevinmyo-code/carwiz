# Google Play data safety answers

This page holds the answers that Otto gives in the Data safety form of Play Console. They follow [the privacy policy draft](../privacy-policy.md) and the code on `dev` on 2026-12-18, with the app check of 2026-12-21. Kevin reviews them before the closed test goes to review. When the app changes what it sends off the phone, change this page, the privacy policy, and the form together.

Google's definitions decide each answer:

- Data is **collected** when it leaves the phone, even when no server keeps it. Data that only goes to a service provider that works for Otto, such as Gemini, Cartesia, or Amazon Bedrock, is **not shared**.
- Data is **processed ephemerally** when it is kept only in memory and only for as long as one request needs it.

## Overview

| Question | Answer |
| --- | --- |
| Does the app collect or share any of the required user data types? | Yes |
| Is all user data encrypted in transit? | Yes. Every request uses HTTPS or WSS. |
| Which account creation methods does the app support? | OAuth: optional sign-in with Google. Otto has no username and password. **Delete my account** in Settings deletes the account. |
| Can users ask for their data to be deleted? | Yes. **Delete my data** in Settings deletes what the server keeps about the install, then what the app keeps on the phone. |

## Data types

| Play data type | Collected | Shared | Ephemeral | Required or optional | Purposes | What it is in Otto |
| --- | --- | --- | --- | --- | --- | --- |
| Personal info: Name | Yes | No | No | Optional | App functionality, Account management | The name the user asks Otto to use. It goes to the language model during a call. If the user signs in, Otto's server keeps it with the account until **Delete my account**. |
| Messages: Other in-app messages | Yes | No | No | Optional | App functionality, Analytics | The call's words go to the language model during a call. When **Help improve Otto** is on, the call's text, with each tool call and its arguments, goes to Otto's server, which keeps it for 1 year. If the user rates the call, the rating is kept with it. An issue report that the user sends, in a call or typed, is kept for 180 days, and a copy goes to a private GitHub issue tracker. |
| Photos and videos: Photos | Yes | No | Yes | Optional | App functionality | A photo that the user sends in a call. |
| Audio: Voice or sound recordings | Yes | No | Yes | Required | App functionality | The microphone during a call, sent to speech-to-text. Otto keeps no recording. |
| App info and performance: Diagnostics | Yes | No | No | Optional | Analytics, App functionality | The timing marks of the last 5 turns, sent with a problem report. When **Help improve Otto** is on, each call's log: how long each step of each turn took, which speech and language services answered, and errors. Kept with the call's text for 1 year. Kevin ruled on 2026-12-18 that phones send text turns and latency data, never audio. When **Help improve Otto** is on, the phone also sends its diagnostic log in batches: Bluetooth searches and connections, adapter commands and replies, scan, live reading, and drive watch events, errors, and crash stack traces, with VIN replies hidden. The server keeps each batch for 90 days. |
| App info and performance: Crash logs | Yes | No | No | Optional | App functionality, Analytics | When **Help improve Otto** is on, a report to Firebase Crashlytics when the app crashes: the stack trace, the app and Android versions, the phone model, free memory and storage, and whether the app was in front. Google processes it for Otto as a service provider, so it is not shared. Crashlytics keeps it for 90 days. |
| App activity: Other user-generated content | Yes | No | No | Required | App functionality, Analytics | The car's make, model, year, trouble codes, freeze frame, monitors, live readings, and maintenance log, sent to the language model during a call and to NHTSA for recalls. The VIN goes only to NHTSA's VIN decoder, from the phone. When **Recall alerts** is on, the server keeps each garage car's year, make, and model, at most 10, to send recall notifications, until the app sends a new list or the install is deleted. When **Help improve Otto** is on, the server keeps [a repair case](../privacy-policy.md#repair-cases) for each diagnosis for 1 year: the car, with its transmission and mileage rounded to 5,000 miles, the codes, the freeze frame, the outside temperature and air pressure, a summary of the engine readings before the diagnosis and after the repair, what Otto thought was wrong, the repair, its cost, and whether it worked. |
| Device or other IDs | Yes | No | No | Required | App functionality, Fraud prevention, security, and compliance | The random install id and the fingerprint of the install token, which the server uses to check requests and to enforce daily limits. If the user signs in, the account also holds Google's or Apple's id for the user. [The app check](../app-check.md) also sends Google's Play Integrity service details of the app, the phone, and its Google Play license, as [the policy](../privacy-policy.md#checking-that-the-app-is-real-with-google-or-apple) lists. The server keeps only the result. When **Help improve Otto** is on, a crash report also carries the Crashlytics installation id and the Firebase installation id, random ids that Firebase makes for the install and uses to count how many installs a crash hits. When **Recall alerts** is on, the Firebase Cloud Messaging push token, kept with the phone's time zone to send recall notifications. Firebase is a service provider, so the token is not shared. |

Otto collects no location, contacts, calendar, files, health, financial, or web-browsing data, and no advertising ID.

## Open questions for Kevin

- The privacy policy draft names Gemini as the only voice service. Every call sends audio to Cartesia and text to Amazon Bedrock. The policy needs both before it is published.
- **Help improve Otto** is on for a new install. Play counts that call text as optional because the user can turn it off.
- The diagnostic log names the user's adapter and, on Android, its Bluetooth address. Does that address make **Device or other IDs** cover more than the install id? Play's definition names device identifiers of the phone itself, and the address belongs to the adapter, so this page leaves that row as it is. Kevin decides.
- A repair case holds what a repair cost, if the user logged it. Does Play count that as **Financial info: Purchase history**? This page counts it with the maintenance log, under **Other user-generated content**. Kevin decides.

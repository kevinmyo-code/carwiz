# App check

The app check asks Google or Apple whether a request comes from the real Otto app on a real phone, so that a script cannot pose as a phone and spend the owner's Cartesia credit. Kevin approved it on 2026-12-21. It starts by recording what it finds, and it refuses nobody. Refusing is a switch that Kevin turns on later.

## How it works

1. The phone asks `GET /voice_tokens` when the home screen opens, and `POST /voice_tokens` for the voice keys of a call. When the install has not passed yet, either answer also holds `app_check`, a challenge with its nonce. So the check can finish before the first call. The first screen of a phone with no car asks too, on Android since 2026-12-23.
2. In the background, the phone gives the nonce to Play Integrity on Android or to App Attest on the iPhone. It sends the proof to `POST /app_checks`. No call waits for this.
3. The backend asks Google to read an Android proof. It checks an iPhone's proof itself, against Apple's root certificate in `backend/config/apple_app_attestation_root_ca.crt`.
4. The backend keeps the outcome and its reasons.

With neither platform set up, the backend asks no phone for a proof.

| Outcome | Meaning | When the phone is asked again |
| --- | --- | --- |
| `passed` | Google or Apple vouched for the app and the phone. | Never |
| `failed` | A proof came, and it did not check out. | With its next call or home screen, an hour later at the earliest |
| `undecided` | The phone had no proof to send, or the backend could not have it read. | With its next call or home screen, an hour later at the earliest |

Once [refusing](#refuse-phones-that-have-not-passed) is on, a phone that must pass and has not is asked each time it wants voice keys or opens the home screen.

Only voice keys and consults spend vendor credit, so only `POST /voice_tokens` and `POST /consults` can refuse a phone. The rest of Otto works for every phone.

An app from before the check ignores `app_check` and works as before while the switch is off.

## Set up Android

Kevin does these once. The button names come from [Google's guide](https://support.google.com/googleplay/android-developer/answer/11395166), read on 2026-12-21.

1. In Play Console, open Otto and choose **Protected with Play** in the left menu. Scroll to **Play Integrity API**.
2. Choose **Get started**, then **Link existing project**. Pick the Google Cloud project that already publishes Otto, and choose **Link cloud project**. This turns the API on in that project and accepts [Google's terms](https://developer.android.com/google/play/integrity/terms).
3. In the Google Cloud console, open the same project. Open **IAM & Admin**, choose **Service Accounts**, and choose **Create service account**. Name it `otto-play-integrity` and choose **Create and continue**. Under **Permissions**, choose the role **Service Usage Consumer**, then **Continue** and **Done**. Google's guide names no role, but [a developer without this one](https://stackoverflow.com/questions/75906280) got `You are not authorized to decode the requested integrity token`.
4. Open the new account. On **Keys**, choose **Add key**, **Create new key**, **JSON**, and **Create**. The browser downloads the key file.
5. Put the whole file in a repository secret, then delete the file:

	```sh
	gh secret set PLAY_INTEGRITY_SERVICE_ACCOUNT --repo kevinmyo-code/carwiz < <key file>
	rm <key file>
	```

	In the browser, open **Settings** on GitHub, choose **Secrets and variables**, choose **Actions**, and choose **New repository secret**.

6. [Start the deploy by hand](aws-setup.md#deploy-the-backend), so that the backend gets the secret. A release deploys the backend only when the backend changed, so do not wait for one.

## Set up the iPhone

This waits for the Apple Developer Program, because App Attest needs an App ID. With only Android set up, an iPhone's check is recorded as `undecided` with the reason `not_set_up`.

1. Set the secret `APPLE_TEAM_ID` to the 10-character Team ID. TestFlight needs the same secret. See [what Kevin does once](ios.md#what-kevin-does-once).
2. Start the deploy by hand, as for Android.

## Check that it records

1. Install Otto from Google Play or TestFlight, and start a call.
2. Open [the control center](control-center.md). Under **App check**, the platform reads "set up", and **Passed, active 7d** counts the phone.

**Robots, active 7d** counts the active phones that look like the machines on which Google Play tries each new build. A new phone counts there when its check has a reason in `AppCheck::ROBOT_SIGNS`. See [robots](../backend/README.md#robots). The passed, failed, undecided, and unchecked tiles leave robots out. If the check broke for everybody, new phones would land under Robots, so look there too when few people pass.

A line under the tiles gives the commonest reasons why active phones, robots included, did not pass. Look them up in [the reasons](#reasons). A build that did not come from a store does not pass. Android Studio's build fails with `app_not_recognized`, and Xcode's build fails with `development_build`.

## Refuse phones that have not passed

The repository variable `APP_CHECK_ENFORCED_FROM` is the switch. It holds a UTC date, such as `2027-01-15`. An install registered on or after that day gets voice keys and consults only once it has passed. Unset, nobody is refused.

A refused phone proves itself and asks for its keys once more. If it is refused again, the call ends and Otto says that it couldn't confirm that this copy of the app is genuine. A passing trouble, such as a lost connection or a busy Google, costs only that turn, and the next turn tries again.

Kevin decides when to set it. Before he does, all of these must be true:

- Every track serves a build that has the check: internal testing, the closed test, and TestFlight. An older build cannot prove itself, so a new install of it gets no calls.
- The control center shows both platforms as set up. The deploy refuses the date without both secrets, because every new phone of the missing kind would be locked out.
- Nearly every active phone that is not a robot has passed, and the reasons of the others are understood.
- Kevin accepts who else is refused: phones that Google does not certify, such as rooted ones and ones without Google Play, and the few iPhones where App Attest does not work.

Then set the date and deploy:

```sh
gh variable set APP_CHECK_ENFORCED_FROM --repo kevinmyo-code/carwiz --body 2027-01-15
gh workflow run deploy-backend.yml --repo kevinmyo-code/carwiz --ref master
```

The control center then also shows **Registered since switch** and **Of those, not passed**, with the commonest reasons in a line below. Both numbers count robots too, because a refused phone that looks like a robot can be a person's. Each new build brings robots, so the second number rises a little with each build. A larger rise means that real people may be locked out. A refused phone gets no voice keys, so it never counts as active. To turn the switch off, delete the variable and deploy again:

```sh
gh variable delete APP_CHECK_ENFORCED_FROM --repo kevinmyo-code/carwiz
gh workflow run deploy-backend.yml --repo kevinmyo-code/carwiz --ref master
```

## Limits

- One install may send 20 proofs an hour, and one address 60, `InstallRateLimit`. Past either, `POST /app_checks` answers `429` with `error: too_many_app_checks`. A refused phone sends one proof when the home screen opens and about two in each call it tries.
- The backend has Google read at most 4 proofs at once, `PlayIntegrity::CHECKS_AT_ONCE`, so that a slow Google cannot hold up the other requests. A proof past that is `undecided`.
- A challenge works for one install and lasts 10 minutes, `AppCheckChallenge::VALID_FOR`.
- Google allows 10,000 new proofs and 10,000 reads a day. Play Console shows the count under **Protected with Play**, and [Google's guide](https://support.google.com/googleplay/android-developer/answer/11395166) links the form to ask for more.

## Reasons

A `failed` check has one or more of these:

| Reason | Meaning |
| --- | --- |
| `app_not_recognized` | The app is not a build that Google Play knows. |
| `app_not_evaluated` | Google did not judge the app, often because the phone itself fell short. |
| `device_not_trusted` | Google does not vouch for the phone. It is an emulator, rooted, or not certified. |
| `wrong_package` | The proof is for another Android app. |
| `wrong_nonce` | The proof answers another challenge. |
| `token_unreadable` | Google could not read the Android proof. |
| `untrusted_certificate` | Apple did not sign the iPhone's certificate, or its dates have passed. |
| `wrong_app` | The proof is for another App ID. When every iPhone shows it, `APPLE_TEAM_ID` is wrong. |
| `wrong_key`, `wrong_credential` | The key in the proof is not the key that the phone named. |
| `counter_not_zero` | The key was used before. |
| `development_build` | The key is one of App Attest's test keys, so the app came from Xcode. |
| `not_a_store_build` | iOS says that the app came from neither TestFlight nor the App Store. |
| `attestation_unreadable` | The backend could not read the iPhone's proof. When every iPhone shows it, Apple changed the format. |

An `undecided` check has one of these when the backend could not decide:

| Reason | Meaning |
| --- | --- |
| `not_set_up` | The secret for that phone's platform is not set. |
| `google_refused` | Google refused the backend. The key, the account's role, the linked project, or the API is likely wrong. Read the `app_check_google` log line. |
| `google_busy` | The day's quota is used up. |
| `google_unreachable` | Google did not answer in time, or answered with an error of its own. |
| `backend_busy` | Google was already reading 4 other proofs. When it keeps coming back, Google is slow or something is flooding the check. |

Any other `undecided` reason is the phone's own word for why it has no proof. The backend puts `phone_` in front of it, so `phone_network_error` is `network_error` here:

| Reason | Meaning |
| --- | --- |
| `prover_threw`, `prover_timed_out` | The proof failed in a way that Otto does not know, or took over 60 seconds, all tries together. |
| `network_error`, `too_many_requests`, `google_server_unavailable`, `client_transient_error`, `internal_error` | A passing trouble on Android. The phone tried up to four times. |
| `api_not_available` | The Play Store app is too old, or the API is not on. When many phones show it, check step 2 of the Android set-up. |
| `cloud_project_number_is_invalid` | Google does not know the linked project. Check step 2 of the Android set-up. |
| `play_store_not_found`, `play_store_account_not_found`, `play_store_version_outdated`, `play_services_not_found`, `play_services_version_outdated`, `cannot_bind_to_service` | The phone lacks a current Google Play, or nobody is signed in to it. |
| `app_not_installed`, `app_uid_mismatch`, `nonce_too_short`, `nonce_too_long`, `nonce_is_not_base64` | A fault in Otto or in the phone. |
| `play_integrity_error_<number>` | An Android error that Otto has no word for. |
| `app_attest_unsupported`, `feature_unsupported` | App Attest does not work on this iPhone. |
| `server_unavailable` | Apple's server did not answer. The phone tried up to four times. |
| `invalid_input`, `invalid_key`, `unknown_system_failure`, `app_attest_no_answer`, `app_attest_error_<number>` | The iPhone could not make or certify a key. |

## Logs

No line holds a token, a proof, a challenge, or a key.

| Line | Written when |
| --- | --- |
| `app_check outcome=<passed\|failed\|undecided> platform=<android\|ios> reasons=<list> status=200` | The backend judged a proof. |
| `app_check outcome=refused why=<malformed\|challenge> status=400` | The body was not valid, or the challenge was old or not this install's. |
| `app_check_google call=<token\|decode> status=<status\|none> error=<word>` | Google refused a request or did not answer it. |
| `voice_keys outcome=refused why=app_check status=403` | The switch refused voice keys. |
| `consult why=<why> outcome=refused status=403 refused_for=app_check` | The switch refused a consult. |
| `app_check proven outcome=<outcome>`, `app_check unproven=<why> outcome=<outcome>` | On the phone: the backend answered a proof, or the word sent in its place. |
| `app_check proven refused reason=http_<status>`, `app_check proven not_sent reason=<error>` | On the phone: the backend refused the proof, or could not be reached. |
| `app_check prover_threw reason=<error>` | On the phone: getting the proof failed in a way that Otto does not know. |

## What the backend keeps

`app_checks` holds one row for each install: the platform, the outcome, the reasons, the time, and the evidence. On Android the evidence is Google's verdict words and the app's version code. On the iPhone it is whether the key is a production one, Apple's category for the build, and the app's version. The backend keeps no token, proof, or key id. A newer check replaces an older one, except that a pass stays. Deleting the install deletes its row.

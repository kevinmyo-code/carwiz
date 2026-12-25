# Accounts and the user profile

Kevin chose on 2026-12-16 to build Google and Apple sign-in now, instead of at Checkpoint 3, so that Otto has a user profile like other apps. This plan splits the work into pull requests that each ship on their own. Sync of the garage, the calls, and the memory stays as [the architecture](../architecture.md#accounts-and-sync) describes it, and comes after sign-in.

## What existed on 2026-12-16

- The backend knew each phone only as an anonymous install, with a token. The `installs` table held no name, email, or provider id.
- The phone keeps the user's name in the garage file, through `GarageNameBook`. The app asks for it in the opening of each call until the user answers, with a fixed line, while Remember between calls is on. The after-call notes step reads the answer from the transcript and saves it. The user can decline, and Otto then never asks again. **Delete my data** erases it with the garage.
- Otto's memory keeps short "About you" facts, which are separate from the name.

## The plan

The plan was rewritten on 2026-12-21, when the backend step was built. Each step is one or more pull requests that ship on their own.

| Step | What ships | Depends on |
| --- | --- | --- |
| 0 | The name on the phone, and Otto asks for it. Done on 2026-12-16. | Nothing. |
| 1 | Backend: the `users` table, `POST /sign_in/nonce`, `POST /sign_in`, `DELETE /sign_in`, `GET` and `PATCH /profile`, and `DELETE /account`. Rails checks the Google and Apple identity tokens itself. See [sign-in](../../backend/README.md#sign-in). Built on 2026-12-21. | Nothing. Google sign-in answers `503` until Kevin sets `GOOGLE_CLIENT_IDS`. |
| 2 | `shared/backend`: an `AccountClient` and an `Account` domain type behind the `Http` port. Android: Google sign-in with Credential Manager. iPhone: Sign in with Apple and Google sign-in. Both apps get an Account row in Settings with the name, sign out, and Delete my account, and ship together by the parity rule. The name the phone holds goes to the profile on first sign-in, and the profile's name comes back on a new phone. | Step 1, Kevin's client ids, and the Apple Developer Program. Built on 2026-12-21 to the Account section of [the Switchboard spec](../design/switchboard.md#account), which Kevin approved that day. See [what step 2 built](#what-step-2-built). |
| 3 | Sync of the garage, the logbook, Otto's memory, and the profile between the phones of one user. The apps seal the synced data before they upload it, and the backend holds the key. See [account sync](../account-sync.md). Built on 2026-12-21. See [what step 3 built](#what-step-3-built). | Step 2, and `SYNC_KEY_SECRET`, which Kevin sets. |
| 4 | The privacy policy names the account data and what Delete my account erases. Delete my account also revokes the user's Apple token with Apple's `/auth/revoke`, which App Store Review Guideline 5.1.1(v) asks for. This step ships before a build in which users can sign in. Built on 2026-12-22. See [what step 4 built](#what-step-4-built). | Steps 1 to 3, and Kevin's Sign in with Apple key. |

Sign-in stays optional. A user who never signs in keeps today's app, with the name only on the phone.

## No email is kept

Proposed on 2026-12-21. Kevin may change it.

The backend keeps the provider, the provider's subject id, and the name the user gives. It does not keep the email that Google or Apple puts in the token, and it never finds a user by email. Two reasons favor this.

- Otto needs no email. It sends no mail, and a user is found by provider and subject id.
- An email that the backend does not hold cannot leak, and the privacy policy has one less item to explain.

The cost is that one person who signs in with Google on one phone and with Apple on another is two users. A later step can let a signed-in user link a second provider.

## No Cognito or Firebase

Kevin decided on 2026-12-21 that the backend checks the Google and Apple tokens itself, over Amazon Cognito and Firebase Auth. Cognito takes Apple and Google sign-in only through its hosted web page, so each sign-in would open a browser sheet.

Rails checks each identity token against the provider's published keys with the `jwt` gem. A Cognito user pool or Firebase Auth would add a vendor, a second user id, and a second place to delete an account, and would still need the same install link in Rails. The checks are listed in [sign-in](../../backend/README.md#sign-in).

## Notes for steps 2 to 4

Step 2, the phone client:

- The install token stays the only bearer credential after sign-in, so whoever holds it acts as the user. Keep it in the Android Keystore and the iPhone Keychain, and check where each app keeps it today before step 2 ships.
- Sign-in is three requests: `POST /sign_in/nonce`, then the provider's sign-in with that nonce passed verbatim, then `POST /sign_in` with `provider` and `id_token`. A nonce lasts 10 minutes and works once, so ask for a fresh one on each try.
- `POST /sign_in` answers `401` with an `error` body for a refused token. A bare `401` with no body still means the install is gone. The client must tell the two apart and must not re-register on the first.
- Android asks Credential Manager for a Google ID token with the Web client id as the server client id. iPhone uses Sign in with Apple, and Google Sign-In with the iOS client id.
- Apple sends the user's name only on the first sign-in, to the phone and not in the token. The app sends it with `PATCH /profile` at once.
- **Delete my data** on a signed-in phone deletes only that install. **Delete my account** deletes the user and every linked install.

Step 3, sync:

- [Account sync](../account-sync.md) has the design. Kevin picked on 2026-12-21 that the backend holds the key.
- Past calls, drive recordings, and car photos do not sync yet.

Step 4 is built. See [what step 4 built](#what-step-4-built).

## What step 2 built

- `AccountLink` in `shared/backend` runs sign-in, sign-out, the profile refresh, and Delete my account for both apps. It asks `POST /sign_in/nonce` first, passes the nonce to the provider unchanged, and sends the provider's token to `POST /sign_in`.
- `BearerCalls` keeps the install token on a `401` whose body names an `error`, and drops it only on a bare `401`, so a refused provider token never costs the phone its install.
- Android gets the Google ID token from Credential Manager in `GoogleIdentityTokens`, with the Web client id from `OTTO_GOOGLE_WEB_CLIENT_ID`. The saved account is left out of backups, because a restored phone gets a new install.
- The iPhone gets Apple's token from `ASAuthorizationAppleIDButton` and Google's from GoogleSignIn-iOS, with the iOS client id from `OTTO_GOOGLE_IOS_CLIENT_ID`. It signs out of the Google SDK once it has the token, so no Google token stays on the phone.
- The install token stays in the Android Keystore and the iPhone Keychain, as before. The Keychain store now throws when a write or a clear fails, so the app never believes it saved a token it lost. A failed read still reads as no token, because Objective-C cannot throw from a method that returns an optional. The new install that follows cannot be saved either, so the old token stays in the Keychain for the next launch.
- A build with no Google client id hides the Account block while the user is signed out, on both apps.
- `AccountLink.agreeOnName` keeps the name in step, as [the spec](../design/switchboard.md#account) says. The phone remembers the name it last agreed on with the account. Before they first agree, the account's name wins. A phone whose name differs from that one sends its name up, so a name the user gives Otto later reaches the account. A phone whose name did not change takes a name that another phone gave the account. A user who declined to give Otto a name stays declined on that phone.

## What step 3 built

- `shared/sync` holds the rules: what changed on each side, what to do when two phones differ, how a part is sealed, and when to sync.
- The garage and the memory sync as small sealed parts, such as one logbook entry or one fact, so an edit sends only what changed.
- `PhoneSync` in `shared/graph` runs sync for both apps. It sends what still waits before a sign-out, and it says when the phone and the account should agree on the name.
- Settings shows one line about sync in the Account block, and asks before it adds a phone's cars to a second account.
- Each sheet that deletes synced data says what happens on the user's other phones.
- The backend keeps the sealed records and each user's wrapped key, and never opens a record.

## What step 4 built

- The iPhone sends Apple's authorization code with the identity token. The backend exchanges it for a refresh token and keeps that token sealed. **Delete my account** revokes it. When Apple does not answer, the backend tries again each day. See [Apple tokens](../../backend/README.md#apple-tokens).
- Without the Sign in with Apple key, the backend refuses each Apple sign-in, so no account exists whose token it cannot revoke.
- [The privacy policy](../privacy-policy.md#your-account-if-you-sign-in) has a section on accounts. It says that sign-in is not switched on yet.
- [The Play data safety answers](../play/data-safety.md) and [the App Store privacy answers](../app-store/app-privacy.md) cover the account and the synced copy.

The tests ran against a stand-in for Apple's server. Nobody has tried the exchange or the revocation against Apple.

## Before sign-in is switched on

Do these in order.

1. Set `SYNC_KEY_SECRET` and the Sign in with Apple key, as [the next section](#what-only-kevin-can-set-up) says. Make the Google client ids there too, but do not set them as variables yet.
2. Read the privacy policy's section on accounts. No lawyer has read it.
3. Save [the changed answers in Play Console](../play/data-safety.md#change-the-form-before-sign-in-is-switched-on).
4. Enter [the App Privacy answers](../app-store/app-privacy.md) in App Store Connect.
5. In the privacy policy, take out the two statements that sign-in is not switched on, in "The short version" and in "Your account, if you sign in". Change the effective date.
6. Set the Google client ids and merge the release, on the same day. That switches Google sign-in on.
7. On an iPhone, sign in with Apple and tap **Delete my account**. Then check that Otto is gone from **Settings > your name > Sign in with Apple** on that iPhone. The backend logs `apple_revoke outcome=revoked`.

## What only Kevin can set up

Account sync needs one secret. Set it once, before the first release with sync, and never again, because the stored keys open only with it.

```
openssl rand -hex 32 | gh secret set SYNC_KEY_SECRET --repo kevinmyo-code/carwiz
```

Google sign-in works once these steps are done.

1. In the Google Cloud console, open the Gemini key's project, or make a new project.
2. Under **APIs & Services**, set up the **OAuth consent screen**. Choose **External** and give the app name Otto. The default scopes are enough.
3. Under **Credentials**, create an OAuth client id of type **Web application**. The phones ask for tokens with this id as the audience.
4. Create an OAuth client id of type **Android**, with the package name `com.kevinmyo.otto` and the SHA-1 fingerprint of each signing key, debug and release. The Play Console shows the release key's fingerprint under **App integrity**.
5. Create an OAuth client id of type **iOS**, with the bundle id `com.kevinmyo.otto`.
6. Set the three ids as one repository variable. Client ids are not secret, so a variable is enough.

	```
	gh variable set GOOGLE_CLIENT_IDS --repo kevinmyo-code/carwiz --body "<web id>,<android id>,<ios id>"
	```

	The apps need two of them at build time too.

	```
	gh variable set GOOGLE_WEB_CLIENT_ID --repo kevinmyo-code/carwiz --body "<web id>"
	gh variable set GOOGLE_IOS_CLIENT_ID --repo kevinmyo-code/carwiz --body "<ios id>"
	```

7. Run **Deploy backend** on `master`, or merge a release. Until the variable is set, `POST /sign_in` with `provider: google` answers `503`.

Sign in with Apple needs a paid Apple Developer Program membership, and the **Sign in with Apple** capability ticked on the App ID `com.kevinmyo.otto` under **Certificates, Identifiers & Profiles**. The app's entitlement asks for it already. The membership costs US$99 a year, and is the "Store accounts" open decision. An iPhone app that offers Google sign-in must also offer Sign in with Apple, by App Store Review Guideline 4.8. The backend accepts Apple tokens for the bundle id `com.kevinmyo.otto`. Set `APPLE_CLIENT_IDS` only to accept another Apple client id, and keep the bundle id first, because the backend exchanges and revokes tokens as the first one.

Apple sign-in also needs a key, with which the backend revokes a user's token when the user deletes the account. Until it is set, `POST /sign_in` with `provider: apple` answers `503`.

1. Under **Certificates, Identifiers & Profiles**, open **Keys** and add a key. Tick **Sign in with Apple**, and configure it with the App ID `com.kevinmyo.otto` as the primary App ID.
2. Download the `.p8` file. Apple lets you download it once. It is not the App Store Connect API key that TestFlight uses.
3. Set the key and its 10-character Key ID as secrets. `APPLE_TEAM_ID` must be set too. See [the iPhone build](../ios.md#what-kevin-does-once).

	```
	gh secret set APPLE_SIGN_IN_KEY_ID --repo kevinmyo-code/carwiz
	gh secret set APPLE_SIGN_IN_KEY --repo kevinmyo-code/carwiz < AuthKey_<key id>.p8
	```

4. Run **Deploy backend** on `master`, or merge a release.

## Open questions for Kevin

- Should the app ask a new user to sign in on first launch, or only offer it in Settings?
- Is it right to keep no email, as [no email is kept](#no-email-is-kept) proposes?

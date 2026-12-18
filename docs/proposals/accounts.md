# Accounts and the user profile

Kevin chose on 2026-12-16 to build Google and Apple sign-in now, instead of at Checkpoint 3, so that Otto has a user profile like other apps. This plan splits the work into pull requests that each ship on their own. Sync of the garage, the calls, and the memory stays as [the architecture](../architecture.md#accounts-and-sync) describes it, and comes after sign-in.

## What exists on 2026-12-16

- The backend knows each phone only as an anonymous install, with a token. The `installs` table holds no name, email, or provider id.
- The phone keeps the user's name in the garage file, through `GarageNameBook`. The app asks for it in the opening of each call until the user answers, with a fixed line, while Remember between calls is on. The after-call notes step reads the answer from the transcript and saves it. The user can decline, and Otto then never asks again. **Delete my data** erases it with the garage.
- Otto's memory keeps short "About you" facts, which are separate from the name.

## The plan

| Step | Pull request | Depends on |
| --- | --- | --- |
| 1 | The name on the phone, and Otto asks for it. Done in this pull request. | Nothing. |
| 2 | Backend: a `users` table with the provider, the provider's subject id, the name, and the email when the provider gives one. `POST /v1/sign_in` checks a Google or Apple identity token, finds or makes the user, and links the install to it. `GET` and `PATCH /v1/profile` read and change the name. `DELETE /v1/account` erases the user and unlinks the installs. | Kevin's client ids. |
| 3 | `shared/backend`: an `AccountClient` and an `Account` domain type behind the `Http` port. The name the phone holds goes to the profile on first sign-in, and the profile's name comes back on a new phone. | Step 2. |
| 4 | Android: Google sign-in with Credential Manager, an Account row in Settings with the name, sign out, and Delete my account. | Step 3, and a UI spec in `design/switchboard.md` that Kevin approves. |
| 5 | iPhone: Sign in with Apple and Google sign-in, with the same Settings rows. Ships with step 4, by the parity rule. | Step 3, and the Apple Developer Program. |
| 6 | The privacy policy names the account data, and what Delete my account erases. | Steps 2 to 5. |

Sign-in stays optional. A user who never signs in keeps today's app, with the name only on the phone.

## What only Kevin can set up

- **Google Cloud.** In the Gemini key's Cloud project, or a new one, set up the OAuth consent screen. Then create three OAuth client ids: a Web client, whose id the backend checks as the token's audience; an Android client, with the package id and the SHA-1 of the debug and release signing keys; and an iOS client, with the bundle id. The package id is still the placeholder `app.otto`, so the Android client must be made again after the package id decision.
- **Apple.** Sign in with Apple needs a paid Apple Developer Program membership, which is US$99 a year. It is the "Store accounts" open decision. An iPhone app that offers Google sign-in must also offer Sign in with Apple, by App Store Review Guideline 4.8.
- **The backend.** Each client id goes in the backend's settings as a network secret or an environment variable, never in the repository.

## Open questions for Kevin

- Should the app ask a new user to sign in on first launch, or only offer it in Settings?
- Should the backend keep the email that Google or Apple gives, or only the provider's subject id and the name?

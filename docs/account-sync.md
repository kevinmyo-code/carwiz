# Account sync

Account sync keeps one signed-in user's cars, logbook, and memory the same on each of their phones. It is step 3 of [the accounts plan](proposals/accounts.md#the-plan). A user who never signs in keeps everything on one phone, as before.

The phone keeps the main copy. It saves locally first and syncs in the background, so Otto works offline. The phone seals each piece of data before it uploads it. Kevin picked on 2026-12-21 that Otto's backend holds the key, wrapped under a secret. See [the key](#the-key).

## Words used here

| Word | Meaning |
| --- | --- |
| Store | One of the two saved files that sync: `garage` and `memory`. |
| Part | One piece of a store with its own key, such as one logbook entry or one fact. |
| Record | A sealed part, as the backend keeps it. |
| Head | The number of the newest change to one store of one account. |
| Marks | What a phone last agreed on with the account. The phone keeps them inside the store's own file. |

## What syncs

| Store | Part key | Holds |
| --- | --- | --- |
| `garage` | `["introduced"]` | That Otto has introduced himself. |
| `garage` | `["car", id]` | The car's name and VIN. |
| `garage` | `["car", id, "details"]` | What the user told Otto about the car, and what they said they do not know. |
| `garage` | `["car", id, "odometer"]` | The told and the read odometer. |
| `garage` | `["car", id, "upkeep"]` | The service intervals, the services the user does not remember, and when the quick check was offered. |
| `garage` | `["car", id, "entry", text]` | One logbook entry. |
| `garage` | `["car", id, "scan", time]` | One scan, with its codes, readiness, and freeze frame. |
| `garage` | `["car", id, "clear", time]` | One code clear. |
| `garage` | `["car", id, "diagnosis", time]` | One diagnosis and the fix that closed it. |
| `memory` | `["fact", id]` | One fact about the user or a car, or one open issue. |
| `memory` | `["note", time]` | The note of one call. |
| `memory` | `["trait", slot]` | One field of the profile, such as the repair budget. |

The user's name is not a part. `users.name` on the backend owns it, and `AccountLink` reads and writes it through `/profile`.

These stay on each phone: past calls, drive recordings, car photos, paired adapters, the selected car, and the settings. The VIN decode also stays, because each phone decodes a VIN by itself. The upload state of a diagnosis outcome stays too, so that two phones do not both upload it.

## The key

Each user has one random 256-bit key. The backend makes it when a signed-in phone first asks, and hands it only to phones that are signed in to that user. The backend stores it wrapped with AES-256-GCM under `SYNC_KEY_SECRET`, a secret that is not in the database. The phone keeps the key in memory only, and asks again after each start.

| Someone who gets | Can they read the synced data? |
| --- | --- |
| The database, or a backup of it | No. The records are sealed, and the keys are wrapped. |
| The backend's request log | No. It holds no key and no record. |
| The database and `SYNC_KEY_SECRET` | Yes. |
| Control of the running backend | Yes. It can unwrap a key. |
| One phone's install token | Yes, for that user. The token sits in the Android Keystore or the iPhone Keychain. |

The other option was a key that only the user's phones hold. Not even the backend could then read the data, but a new phone would need the old phone or a recovery code, and a user who lost both would lose the synced copy. It can be added later, because only the source of the key changes.

What the backend can see without the key: how many records an account has, their sizes, and when each one changed.

### How a part is sealed

Both phones follow one format, version 1.

1. Two keys come from the user's key with HKDF-Expand on SHA-256, [RFC 5869](https://www.rfc-editor.org/rfc/rfc5869). The info `otto-sync/1/ids` gives the id key, and `otto-sync/1/seal` gives the seal key.
2. The record id is the first 16 bytes of HMAC-SHA256 under the id key, over the store's name, a line break, and the part key as JSON. It is written in base64url with no padding, so it has 22 characters. The backend learns no car id and no call time from it.
3. The plaintext is the JSON object `{"key": <part key>, "body": <part>}` in UTF-8.
4. The seal is AES-256-GCM under the seal key, with a random 12-byte nonce. The additional data is `otto-sync/1/<store>/<record id>`, so a record that is moved to another id or store does not open.
5. The record is one byte `0x01`, the nonce, the ciphertext, and the 16-byte tag.

Each app does the cryptography with its platform's own library, in `AesGcmCipher.kt` on Android and `SealedBytes.swift` on the iPhone. `tools/sync/vectors.json` was made without app code, and CI checks both phones against it.

## The order of changes

Each store of an account has one line of changes, numbered from 1. A push adds changes at the end of the line only when the phone has already seen every change before them. So two phones never write past each other, and the backend never has to merge data it cannot read.

- **Pull.** The phone sends the head it last saw and gets every record that changed since. A deleted record comes back with no content.
- **Push.** The phone sends its changed records with the head it last saw. The backend answers `behind` when another phone pushed first. The phone then pulls, settles any difference, and pushes again.

[The backend readme](../backend/README.md#account-sync) lists the requests, the answers, and the limits.

## The marks

The marks hold the account's user id, the key id, the build of the app that wrote them, the head, and one short digest for each part that the phone and the account agreed on.

They answer one question: what changed on this phone since the last sync? A part whose digest differs from its mark was edited. A part with no mark is new. A mark with no part was deleted. No screen and no call has to record its edits for sync.

The marks sit inside `garage.json` and `memory.json`, and each save writes them together with the data. A restored backup therefore brings back data and marks that match, and a missing part never reads as a delete by accident.

The phone drops a store's marks when it cannot trust them:

- The file was damaged, and the app recovered what it could.
- **Delete my data** erased the store.
- The backend answered `start_over`, because the key changed or its line of changes is shorter than the phone's.

A phone with no marks starts over. It pulls everything and adds it to what it has. Starting over never deletes anything on either side.

A digest is taken of the phone's own rendering of a part, not of the bytes that arrived. Android and the iPhone can write the same decimal number differently, and an older app leaves out a field it does not know. Neither one then looks like an edit. The digest is the first 16 bytes of HMAC-SHA256 under the id key, over the store's name, the part key, and the part, each on its own line.

## When two phones differ

`Mine` is the part on this phone, and `theirs` is the record that arrived.

| Theirs | Mine | What happens |
| --- | --- | --- |
| Changed | Unchanged since the last sync | Take theirs. |
| Changed | Not here, and no mark | Take theirs. |
| Changed | Deleted here | Stay deleted, and push the delete. |
| Changed | Edited here | Merge, with mine as the newer one. |
| Changed | Here, with no mark | Merge, with theirs as the newer one. |
| Deleted | Here, with a mark | Delete it, even when it was edited here. |
| Deleted | Here, with no mark | Keep mine, and push it. |

A delete wins over an edit, because a user who deletes a fact does not expect it back. Something new wins over an old delete.

A car owns its parts. When the car is deleted, its parts go with it, and a part that arrives for a car deleted here is deleted on the account too. A part for a car that this phone has never seen, or a part that this version of the app cannot read, is left alone on the account.

| Part | How two edits merge |
| --- | --- |
| Car | The newer name and VIN. A known VIN wins over none. |
| Details | The newer answer for each detail, and the older one where the newer has none. |
| Odometer | The latest reading from each source. |
| Upkeep | The newer interval for each service, and the latest time for each service the user does not remember. |
| Entry, scan, clear | They do not change after they are saved. An edited logbook entry is a new entry and a delete of the old one, so two different edits keep both. |
| Diagnosis | The one that got further: open, then fixed, then judged. |
| Fact | The wordings of every call, joined. The text and the state then come from the wordings, as on one phone. |
| Trait | The one learned later. |

### The same car on two phones

A user may add the same car on both phones before either one syncs. The two copies then have different ids. When a car arrives with the VIN of a car on this phone that has never synced, the two become one car. This phone keeps its own id for the car, so photos, drives, and memories stay attached, and `SavedCar.syncedAs` remembers the account's id for it.

Two cars with no VIN stay two cars. So do two cars that were each synced before they met. The user can delete one.

## Another account on the same phone

Signing out leaves the cars on the phone. When a different user then signs in, the marks name the first user. Sync stops, and the app asks whether to add the phone's cars and memory to the new account. Nothing uploads until the user agrees.

## When the phone syncs

The phone syncs the garage first and the memory second, because a fact can name a car.

- When the user signs in, and when the app comes to the screen.
- About 10 seconds after a change on this phone.
- Every 5 minutes while the app is on the screen, to pick up changes from other phones.
- Never during a call, so that sync does not slow down Otto's replies. A change made in a call goes up after it.

When the backend cannot be reached, the phone tries again after 15 seconds, and doubles the wait up to 30 minutes.

## Deleting

- **Delete my account** deletes the user, the key, and every record in one transaction. The phone that asked keeps its cars and drops its marks. Another phone finds out at its next sync.
- **Delete my data** erases one phone. The account keeps its synced copy, and signing in again brings it back. The confirmation says so.
- Deleting a car, a logbook entry, or a memory deletes it on every phone of the account.

## Rules for changing a part

Phones with different versions of the app share one account, so a part's format is a contract.

- A new field is optional, and the app leaves it out of the JSON while it holds its default. Otherwise every phone that updates sees an edit in every part.
- The fields that make up a logbook entry's key never change. They are the item, the description, the source, the day or the months ago with the time told, the miles, the cost, who did it, and the note.
- An older app leaves alone what it cannot read, such as a new kind of part or a new service item. After an update, the phone sees that another build wrote its marks and pulls everything once more, so it picks up what the older app left. No one has to raise a version number.

The tests in `shared/garage` and `shared/voice` hold the exact JSON of each part, so that a change to it fails a test.

## Set it up

The backend needs `SYNC_KEY_SECRET`, 64 hex characters. [The AWS setup](aws-setup.md) gives the command. Without it, `POST /sync/key` answers `503`, and the apps say that sync is not ready.

- Never change the secret once it is in use. The stored keys were wrapped with it, and a phone that is asked to sync with another secret gets `503` until the first one is back.
- After the database is restored from a backup, run `UPDATE sync_keys SET id = gen_random_uuid();`. Each phone then starts over and adds back what the backup lacks.

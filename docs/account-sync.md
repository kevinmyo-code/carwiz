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
| Round | One try to bring both stores in step with the account. |

## What syncs

| Store | Part key | Holds |
| --- | --- | --- |
| `garage` | `["introduced"]` | That Otto has introduced himself. |
| `garage` | `["car", id]` | The car's name and VIN. |
| `garage` | `["car", id, "details"]` | What the user told Otto about the car, and what they said they do not know. |
| `garage` | `["car", id, "odometer"]` | The told and the read odometer. |
| `garage` | `["car", id, "upkeep"]` | The service intervals, the services the user does not remember, and when the quick check was offered. |
| `garage` | `["car", id, "entry", text]` | One logbook entry. `text` is the entry's own fields, and a second entry with the same fields adds `#2`. |
| `garage` | `["car", id, "scan", time]` | One scan, with its codes, readiness, and freeze frame. |
| `garage` | `["car", id, "clear", time]` | One code clear. |
| `garage` | `["car", id, "diagnosis", time]` | One diagnosis and the fix that closed it. |
| `memory` | `["fact", id]` | One fact about the user or a car, or one open issue. |
| `memory` | `["note", time]` | The note of one call. |
| `memory` | `["trait", slot]` | One field of the profile, such as the repair budget. |

A car's `id` in a part is the account's id for the car. A phone can know the car under another id. See [the same car on two phones](#the-same-car-on-two-phones).

A time in a part is a whole number of milliseconds, because the files keep no more. `CurrentCall` starts each call at a whole millisecond for that reason, so a call and its synced note name the same time.

The user's name is not a part. `users.name` on the backend owns it, and `AccountLink` reads and writes it through `/profile`. `PhoneSync` asks for it again when the app comes to the screen and when the name on the phone changes, never during a call.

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

A seal proves that a record came from a phone with this user's key. It does not prove that the record is the newest one. Someone who can write to the database could put an older copy of a record back, and the phones would take it.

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

The marks hold the account's user id, the key id, the build of the app that wrote them, the head, and one mark for each part.

They answer one question: what changed on this phone since the last sync? No screen and no call has to record its edits for sync.

| Mark of a part | What it means | What happens next |
| --- | --- | --- |
| A digest | The phone and the account agreed on the part with this digest. | A part whose digest now differs was edited here, so it goes up. |
| Offered, an empty mark | The phone is about to send the part, or its delete, and has no answer yet. | The part goes up, or its delete does. |
| Held, `?` and then the mark it had | The account has a version of the part that this app cannot read. | The phone neither sends its own version nor changes it. |

A part with no mark is new, and a mark with no part was deleted here.

The phone writes the offered mark before it sends anything. Otherwise a push that reached the account, but whose answer got lost, would leave a record that the phone does not know it sent. If the user then deleted the part, the account would never hear of it. A delete is marked offered too, so a part that the user deletes and adds again counts as new.

The marks sit inside `garage.json` and `memory.json`, and each save writes them together with the data. A restored backup therefore brings back data and marks that match, and a missing part never reads as a delete by accident.

The phone drops a store's marks when it cannot trust them:

- The file was damaged, and the app recovered what it could.
- **Delete my data** erased the store.
- The backend answered `start_over`, because the key changed or its line of changes is shorter than the phone's.

A phone with no marks starts over. It pulls everything and adds it to what it has. Starting over never deletes anything on either side.

A digest is taken of the phone's own rendering of a part, with the fields of each JSON object in order, and not of the bytes that arrived. Android and the iPhone can write the same decimal number differently, and an older app leaves out a field it does not know. Neither one then looks like an edit. The digest is the first 16 bytes of HMAC-SHA256 under the id key, over the store's name, the part key, and the part, each on its own line.

## When two phones differ

`Mine` is the part on this phone, and `theirs` is the record that arrived.

| Theirs | Mine | What happens |
| --- | --- | --- |
| Changed | Unchanged since the last sync | Take theirs. |
| Changed | Not here, and no mark | Take theirs. |
| Changed | Deleted here since the last sync | Stay deleted, and push the delete. |
| Changed | Edited here | Merge, with mine as the newer one. |
| Changed | Here, and never agreed on | Merge, with theirs as the newer one. |
| Deleted | Here, and agreed on before | Delete it, even when it was edited here. |
| Deleted | Here, and never agreed on | Keep mine, and push it. |
| Changed, and this app cannot read it | Here | Keep mine, and hold it. |

A delete wins over an edit, because a user who deletes a fact does not expect it back. Something new wins over an old delete.

A car owns its parts. When the car is deleted, its parts go with it, and a part that arrives for a car deleted here is deleted on the account too. A part for a car that this phone has never seen, or a part that this version of the app cannot read, is left alone on the account. After an update, the phone pulls everything again and merges what it could not read before.

| Part | How two edits merge |
| --- | --- |
| Car | The newer name and VIN. A known VIN wins over none. |
| Details | The newer answer for each detail, and the older one where the newer has none. |
| Odometer | The latest reading from each source. |
| Upkeep | The newer interval for each service, and the latest time for each service the user does not remember. An interval set back to the default is left out of the part, so it can come back when another phone changes the car's upkeep at the same time. |
| Entry, scan, clear | They do not change after they are saved. An edited logbook entry is a new entry and a delete of the old one, so two different edits keep both. |
| Diagnosis | The one that got further: open, then fixed, then judged. |
| Fact | The wordings of every call, joined. The text and the state then come from the wordings, as on one phone. |
| Note | The newer one. |
| Trait | The one learned later. |

### The same car on two phones

A user may add the same car on both phones before either one syncs. The two copies then have different ids. When a car arrives with the VIN of a car on this phone that the account does not hold, the two become one car. This phone keeps its own id for the car, so photos, drives, and memories stay attached, and `SavedCar.syncedAs` remembers the account's id for it.

An arriving car can have the id of a different car on this phone, such as after a phone was restored from a backup. It then gets a free id here, the account's id with `-2` after it, and `syncedAs` holds the account's id.

Two cars with no VIN stay two cars. So do two cars that were each synced before they met. The user can delete one.

### Otto's memory

The memory has rules of its own for each phone: a note goes with its deleted call, old facts age out, and each car keeps a set number of facts. The phone applies them to what arrives too. What they remove goes up as a delete in the next round, like any other edit.

- A fact or a note names its car by the account's id. The phone files it under its own id for that car.
- A fact can arrive before its car. The phone keeps it under the account's id and files it when the car is here.
- **Forget everything** and **Delete all calls** empty the memory and keep the marks, so the account and the other phones lose the same facts and notes.
- A damaged memory file is set aside, and the account fills the new one.

## Another account on the same phone

Signing out leaves the cars on the phone. When a different user then signs in, the marks name the first user. Sync stops, and the app asks whether to add the phone's cars and memory to the new account. Nothing uploads until the user agrees.

## When the phone syncs

The phone syncs the garage first and the memory second, because a fact can name a car.

- When the user signs in, and when the app comes to the screen.
- About 10 seconds after a change on this phone.
- Every 5 minutes while the app is on the screen, to pick up changes from other phones.
- Never during a call, so that sync does not slow down Otto's replies. A change made in a call goes up after it.

When a round fails, the phone tries again after 15 seconds, and doubles the wait up to 30 minutes. While the app is on the screen, it tries at least every 5 minutes. While the app is away and nothing waits to go up, it does not try again.

`SyncState` says how the last round went, and Settings shows it in one line. [The Switchboard spec](design/switchboard.md#account) has the words.

| State | When | Does an edit reach the account? |
| --- | --- | --- |
| `Off` | Signed out. | No. |
| `Working` | Signed in, and the first round has not ended. | Yes. |
| `InStep` | The last round worked. | Yes. |
| `Waiting` | The last round failed. | Yes, later. |
| `Full` | The account holds as much as it can. | Deletes only, until they make room. |
| `AnotherAccount` | The phone's data came from another account. | No. |
| `NotSetUp` | The backend has no `SYNC_KEY_SECRET`. | No. |

## Deleting

- **Delete my account** deletes the user, the key, and every record in one transaction. The phone that asked keeps its cars and drops its marks. Another phone finds out at its next sync, keeps its cars, and shows as signed out.
- **Delete my data** erases one phone. It waits for a round that is running, so that no round writes the data back. The account keeps its synced copy, and signing in again brings it back. The confirmation says so.
- Deleting a car, a logbook entry, or a memory deletes it on every phone of the account.
- A phone that loses a car through sync also deletes its own drives and photo of that car, and Otto's notes about it. `CarLeftovers` does that.

## Rules for changing a part

Phones with different versions of the app share one account, so a part's format is a contract.

- A new field is optional, and the app leaves it out of the JSON while it holds its default. Otherwise every phone that updates sees an edit in every part.
- The fields that make up a logbook entry's key never change. They are the item, the description, the source, the day or the months ago with the time told, the miles, the cost, who did it, and the note.
- An older app leaves alone what it cannot read, such as a new kind of part or a new service item. After an update, the phone sees that another build wrote its marks and pulls everything once more, so it picks up what the older app left. No one has to raise a version number.

The tests in `shared/garage` and `shared/voice` hold the exact JSON of each part, so that a change to it fails a test.

## Where the code is

| Job | Code |
| --- | --- |
| When to sync, and what one round does | `AccountSync`, `AccountRound`, and `StoreRound` in `shared/sync` |
| What to do when two phones differ | `PullSettling` in `shared/sync`, `PartMerging.kt` in `shared/garage`, and `MemoryPartMerging.kt` in `shared/voice` |
| The seal | `RecordSeal` in `shared/sync`, over each app's `SyncCipher` |
| The garage and the memory as parts | `SyncedGarage` in `shared/garage` and `SyncedMemory` in `shared/voice` |
| The requests | `BackendSyncServer` in `shared/backend` |
| The two apps' shared wiring | `PhoneSync` in `shared/graph` |
| Each app's part | `OttoApplication.phoneSync` on Android, and `SyncedAccount` in `shared/ios` for the iPhone |
| The backend | `SyncKey`, `ChangeLine`, and `SyncForm` in `backend/app/models` |

## How it was checked

- `tools/sync/vectors.json` checks both phones' encryption against bytes that no app code made.
- `PhoneSyncTest` in `shared/graph` runs whole phones against an account in memory: a second phone that gets everything, one car on both phones, a deleted car, a new name, sign-out, another account, and Delete my account. The tests in `shared/sync` cover edits at the same time, lost answers, and records that do not open.
- On 2026-12-21, three phones ran Android's real encryption and requests against a local copy of the backend. Each made 45 random edits while the others synced. They agreed after one more round each, and no record in the database held readable text.
- On the same day, a new phone sent a garage of 4,010 parts in 4.4 seconds, and a second phone fetched it in 0.7 seconds. The network was the same computer, so a phone takes longer.

## Known limits

- Past calls, drives, and photos stay on each phone.
- A user cannot sign another phone out. A user who loses a phone can delete the account, which signs every phone out.
- A deleted record keeps an empty row, so that every phone hears of the delete. The rows count toward the account's limit of 50,000.
- A phone whose clock is far ahead ages out facts too early, and the other phones then lose them too.
- **Undo** does nothing for a fact whose car has not arrived yet.

## Set it up

The backend needs `SYNC_KEY_SECRET`, 64 hex characters. [The AWS setup](aws-setup.md) gives the command. Without it, `POST /sync/key` answers `503`, and the apps say that sync is not ready.

- Never change the secret once it is in use. The stored keys were wrapped with it, and a phone that is asked to sync with another secret gets `503` until the first one is back.
- After the database is restored from a backup, run `UPDATE sync_keys SET id = gen_random_uuid();`. Each phone then starts over and adds back what the backup lacks.

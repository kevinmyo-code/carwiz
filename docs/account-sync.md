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
| Receipt | A record in which a phone names the last push that it sent. |
| Round | One try to bring both stores in step with the account. |

## What syncs

| Store | Part key | Holds |
| --- | --- | --- |
| `garage` | `["introduced"]` | That Otto has introduced himself. |
| `garage` | `["car", id]` | That the car exists, and its VIN when it is known. |
| `garage` | `["car", id, "received"]` | When the car, or history for it, came from an earlier owner. |
| `garage` | `["car", id, "name"]` | The car's name, and whether Otto made it. |
| `garage` | `["car", id, "told", field]` | One thing that the user told Otto: the make, model, year, engine, fuel, or build. |
| `garage` | `["car", id, "notKnown", detail]` | When the user said that they do not know this detail. |
| `garage` | `["car", id, "odometer", "told"]` | The mileage that the user last told Otto or wrote in the logbook. When a service set it, also the reading from before, so that deleting the service on any phone brings it back. |
| `garage` | `["car", id, "odometer", "car"]` | The mileage that Otto last read from the car, and whether the user stands by the told one where the two do not fit. |
| `garage` | `["car", id, "interval", service]` | The interval that the user set for one service. |
| `garage` | `["car", id, "serviceNotKnown", service]` | When the user said that they do not know when this service was last done. |
| `garage` | `["car", id, "quickCheck"]` | When Otto offered the quick check. |
| `garage` | `["car", id, "entry", text]` | One logbook entry, and how many equal ones the car has. `text` is the entry's own fields. |
| `garage` | `["car", id, "scan", time]` | One scan, with its codes, readiness, freeze frame, and outside air. |
| `garage` | `["car", id, "clear", time]` | One code clear. |
| `garage` | `["car", id, "diagnosis", time]` | One diagnosis, the repair that closed it, when Otto asked whether it worked, the driver's answer, and the evidence from before and after the repair. |
| `garage` | `["car", id, "buildSheet"]` | The options from the build sheet that the user gave for the car, when they gave it, and the VIN that it is for, when it is known. |
| `memory` | `["fact", id]` | One fact about the user or a car, or one open issue. |
| `memory` | `["note", time]` | The note of one call. |
| `memory` | `["trait", slot]` | One field of the profile, such as the repair budget. |
| `memory` | `["deletedCall", time]` | That the user deleted this call. |
| `memory` | `["forgotten", kind, id]` | When the user told Otto to forget one fact, one note, or one field of the profile. |
| `memory` | `["forgotEverything"]` | When the user last emptied the memory. |
| `memory` | `["brought", time]` | The times of the calls whose words a phone brought along when it joined the account at this time. |

Each thing that a user can change by itself has its own part. So a new oil interval on one phone and a new name on another phone both stay.

A car's `id` in a part is the account's id for the car. A phone can know the car under another id. See [the same car on two phones](#the-same-car-on-two-phones).

A time in a part is a whole number of milliseconds, because the files keep no more. `CurrentCall` starts each call at a whole millisecond for that reason, so a call and its synced note name the same time.

The user's name is not a part. `users.name` on the backend owns it, and `AccountLink` reads and writes it through `/profile`. At a sign-in, the account's name wins over the phone's. An account with no name takes the phone's. After that, a name that changes on one phone reaches the others. `PhoneSync` compares the two names only once the phone's data is in step with the account, or the account is full, so a phone that holds another user's data never sends that user's name. It does so when the app comes to the screen and when the name on the phone changes, never during a call.

These stay on each phone: past calls, drive recordings, the moves of drives that are still to do, car photos, paired adapters, the selected car, and the settings. The VIN decode also stays, because each phone decodes a VIN by itself. So does the time when Otto told the owner how the car was built, so each phone tells it once. The upload state of a diagnosis stays too, and so does the version of Otto that made it. Only the phone whose call made a diagnosis tells the backend about it, also when another phone changes it later, so the backend never holds one case twice. That phone's **Help improve Otto** switch decides whether it goes up.

## The key

Each user has one random 256-bit key. The backend makes it when a signed-in phone first asks, and hands it only to phones that are signed in to that user. The backend stores it wrapped with AES-256-GCM under `SYNC_KEY_SECRET`, a secret that is not in the database. The phone keeps the key in memory only, and asks again after each start.

| Someone who gets | Can they read the synced data? |
| --- | --- |
| The database, or a backup of it | No. The records are sealed, and the keys are wrapped. |
| The backend's request log | No. It holds no key and no record. |
| The database and `SYNC_KEY_SECRET` | Yes. |
| Control of the running backend | Yes. It can unwrap a key. |
| One phone's install token | Yes, for that user. The token sits in the Android Keystore or the iPhone Keychain. |

A seal proves that a record came from a phone with this user's key. It does not prove that the record is the newest one, or that no record is missing. Someone who can write to the database could hide a change, put an older copy of a record back, or mark records as deleted, and the phones would follow. That person still could not read a record or write a new one without the key.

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
- **Push.** The phone sends its changed records with the head it last saw, in batches of up to 100. The backend answers `behind` when another phone pushed first. The phone then pulls, settles any difference, and pushes again.

[The backend readme](../backend/README.md#account-sync) lists the requests, the answers, and the limits.

## The marks

The marks answer one question: what changed on this phone since the last sync? No screen and no call has to record its edits for sync.

| Field | What it holds |
| --- | --- |
| `account`, `signedOut` | The user id of the account that the data belongs to, and whether the phone signed out since the last round. The id is empty after **Delete my account**, and when a damaged file no longer says whose data it holds. |
| `keyId`, `keyCheck` | The id of the user's key, and a check value made from the key itself. |
| `build` | The build of the app that wrote the marks. |
| `head` | The newest change that the phone has seen. |
| `seen` | One mark for each part. |
| `phone`, `unanswered` | The id of this phone's receipt, and the pushes that got no answer yet. |

| Mark of a part | What it means | What happens next |
| --- | --- | --- |
| A digest | The phone and the account agreed on the part with this digest. | A part whose digest now differs was edited here, so it goes up. |
| Held, `?` and then the digest it had | The account has a version of the part that this app cannot read. | The phone neither sends its own version nor changes it. |

A part with no mark is new, and a mark with no part was deleted here.

The marks sit inside `garage.json` and `memory.json`, and each save writes them together with the data. A restored backup therefore brings back data and marks that match, and a missing part never reads as a delete by accident.

A digest is taken of the phone's own rendering of a part, with the fields of each JSON object in order, and not of the bytes that arrived. Android and the iPhone can write the same decimal number differently, and an older app leaves out a field it does not know. Neither one then looks like an edit. The digest is the first 16 bytes of HMAC-SHA256 under the id key, over the store's name, the part key, and the part, each on its own line. The check value of the key is made the same way, over `otto-sync/1/key-check`.

### When an answer gets lost

A push can reach the account while its answer gets lost. The phone must learn whether its changes landed. Otherwise it would later take its own change for one that another phone made, and a part that the user deleted meanwhile could come back.

1. Before each push, the phone saves the push in its marks, as a random id and the digests that it is about to send.
2. The push also carries the phone's receipt. That is a sealed record with the part key `["phone", <receipt id>]`, and it holds the id of the push. Each push of the phone replaces it.
3. At the next pull, the phone looks for its receipt. When the receipt names a saved push, that push landed, and the phone marks its parts as agreed on.
4. When the line has moved on and the receipt names no saved push, none of them landed. None ever can, because the backend takes a push only from a phone that has seen the whole line.

A receipt is not a part, and the other phones ignore it. No part key may start with `phone`.

### When the phone starts over

The phone makes new marks for a store when it cannot use the old ones:

- The file was damaged, and the app recovered what it could.
- **Delete my data** erased the store.
- The backend answered `start_over`, because the key has a new id or its line of changes is shorter than the phone's.

A phone that starts over pulls everything and adds it to what it has. It takes nothing for deleted on either side.

A line only grows, so a line that is shorter than the phone's means that the database went back to a backup. The backend then gives the user's key a new id, so each phone of the user starts over and adds back what the backup lacks. If only that one phone started over, its push could take the line past the head of another phone. That phone would then never see the changes below its head.

A damaged file keeps the name of the account that its data belongs to. When even that cannot be read, the app treats the data as another account's, and asks before it uploads any of it. See [another account](#another-account-on-the-same-phone).

When the key that the backend hands out does not fit the check value, the phone neither sends nor changes anything, and it asks for the key again later.

## When two phones differ

`Mine` is the part on this phone, and `theirs` is the record that arrived.

| Theirs | Mine | What happens |
| --- | --- | --- |
| Changed | Unchanged since the last sync | Take theirs. |
| Changed | Not here, and no mark | Take theirs. |
| Changed | Deleted here since the last sync | Stay deleted, and push the delete. Where [an edit outlives a delete](#when-an-edit-outlives-a-delete), take theirs. |
| Changed | Edited here | Merge, with mine as the newer one. |
| Changed | Here, and never agreed on | Merge, with theirs as the newer one. |
| Unchanged since the last sync | Edited here | Push mine. |
| Deleted | Unchanged since the last sync | Delete it. |
| Deleted | Edited here | Delete it. Where an edit outlives a delete, keep mine, and push it. |
| Deleted | Here, and never agreed on | Keep mine, and push it. |
| Changed, and this app cannot read it | Here | Keep mine, and hold it. |

A delete wins over an edit, because a user who deletes a logbook entry does not expect it back. Something new wins over an old delete.

A car owns its parts. When the car is deleted, its parts go with it, and a part that arrives for a car deleted here is deleted on the account too. A part for a car that this phone has never seen, or a part that this version of the app cannot read, is left alone on the account. After an update, the phone pulls everything again and merges what it could not read before.

| Part | How two edits merge |
| --- | --- |
| Car | The newer VIN. A known VIN wins over none. |
| Name | The newer name. A name that the user typed wins over one that Otto made. |
| Told | The newer answer. An engine or a build keeps the older one's fields where the newer has none. |
| Not known, and the quick check | The latest time. |
| Told mileage | The latest reading. |
| Read mileage | The latest reading. When both sides hold the same one, the user stands by the told one when either side says so. |
| Interval | The newer one. Setting it back to the default is an edit too, not a delete. |
| Entry | The larger count of equal entries. An edited entry is a new entry and a delete of the old one, so two different edits keep both. |
| Scan and clear | They do not change after they are saved. |
| Diagnosis | The one that got further: open, then fixed, then judged. Of two fixed ones, the one with the later answer from the driver stands, and it keeps the times when Otto asked on either phone. Of two judgements the earlier one stands, as on one phone. When both say that the repair held, a scan with finished monitors on either phone counts. The evidence goes with the state that stands. |
| Build sheet | The whole sheet that the user gave later. |
| Fact | The wordings of every call, joined. The text and the state then come from the wordings, as on one phone. An open issue's question for the next call comes from the call that last reworded the issue. |
| Note | The newer one. |
| Trait | The one learned later. |
| Deleted call | It does not change after it is saved. |
| Forgotten, and forgot everything | The latest time. |
| Brought | The calls of both. |

Each phone's own rules hold for what arrives too. The phone runs them after every pull, and what they change goes up in the same round. For example:

- An answer about the model ends an earlier "I don't know" about it. A logged service ends one about that service.
- A new diagnosis replaces an open one that an earlier call made for the same codes or the same symptom.
- A car keeps its newest 20 diagnoses.
- A logged repair from an app version that did not save the moment it counts from gets that moment, and a scan's verdict that it failed is judged again from it.
- A build sheet goes when the car now has another VIN than the one that the sheet is for.
- A car that holds another car's VIN gives it back when that car is in the garage, with the scans that have it.

### When an edit outlives a delete

A diagnosis, an "I don't know", and everything in the memory go only by a rule of the app. For example, a fact goes a year after the user last mentioned it. A phone that lay in a drawer for a year would drop facts that the user talked about on another phone yesterday. So an edit of these parts wins over a delete.

What the user tells Otto to forget still goes, because it is a part of its own. See [what the user told Otto to forget](#what-the-user-told-otto-to-forget).

### The same car on two phones

A user may add the same car on both phones before either one syncs. The two copies then have different ids. When a car arrives with the VIN of a car on this phone that the account does not hold, the two become one car. This phone keeps its own id for the car, so photos, drives, and memories stay attached, and `SavedCar.syncedAs` remembers the account's id for it.

A car that [holds another car's VIN](architecture.md#which-car-the-adapter-is-in) does not become the arriving car. It stays a car of its own, and the arriving car takes the VIN and the scans that have it.

An arriving car can have the id of a different car on this phone, such as after a phone was restored from a backup. It then gets a free id here, the account's id with `-2` after it, and `syncedAs` holds the account's id.

Two cars with no VIN stay two cars. So do two cars that were each synced before they met. The user can delete one.

### Otto's memory

The memory's own rules drop old facts and notes, and keep a set number of facts about the user and about each car.

- A signed-in phone runs these rules on its saved memory only in a round, after it has pulled. So it hears what the user said on the other phones before it drops anything. The memory screen and the calls always show the memory as the rules would leave it now.
- The same fact can be learned on two phones before they sync. It then becomes one fact. Two facts are the same when they have the same kind, the same car, and the same words.
- A fact or a note names its car by the account's id. The phone files it under its own id for that car.
- A fact can arrive before its car. The phone keeps it under the account's id and files it when the car is here.
- A damaged memory file is set aside, and the account fills the new one.

### What the user told Otto to forget

Otto reads a call after it ends, and a phone with no network reads it hours later. By then the user may have told Otto on another phone to forget what that call says. So the memory keeps for a year what the user told Otto to forget.

| The user | The part | What goes on every phone |
| --- | --- | --- |
| Forgets a fact, a note, or a field of the profile | `forgotten` | What the calls up to that time said about it. |
| Taps **Forget everything** or **Delete all calls** | `forgotEverything` | What every call up to that time said. |
| Deletes one call | `deletedCall` | What that call said. |

- A fact stays when a later call spoke of it, with the words of that later call.
- **Undo** removes the `forgotten` part again.
- A phone that signs in keeps what its own calls said before, even when the user had emptied the account's memory earlier. The phone names those calls in a `brought` part. Nothing that the user forgot before the sign-in touches them, on any phone. What the user forgets after it covers them too.
- A time later than the phone's own clock counts as now, because it comes from a phone with a fast clock. Otherwise Otto would also forget what the user says next.
- A deleted car has no such part. Each phone forgets the facts and notes of the car when the car goes.

## Signing out

When the user signs out, the phone first sends what still waits, for at most 10 seconds. Then it signs out. What did not get out in that time counts as changed while signed out. The cars and the memory stay on the phone, and so do the marks.

When the same user signs in again, the phone pulls everything once more.

- Something edited while signed out goes up, and merges like any other edit.
- Something deleted while signed out comes back, because a user who clears a phone before giving it away does not mean to empty the account. What the user told Otto to forget comes back too. Only a deleted call stays deleted, and what it said goes on every phone.
- Something that another phone deleted meanwhile is deleted here too.

A push from before the sign-out can still be on its way. So the phone first adds one change of its own to the line, and the backend then refuses the old push.

## Another account on the same phone

When a different user signs in, the marks still name the first user. Sync stops, and the app asks whether to add the phone's cars and memory to the new account. Nothing uploads until the user agrees.

The app asks the same at the next sign-in after **Delete my account**, because the phone's data then belongs to no account.

## When the phone syncs

The phone syncs the garage first and the memory second, because a fact can name a car.

- When the user signs in, and when the app comes to the screen.
- About 10 seconds after a change on this phone.
- Every 5 minutes while the app is on the screen, to pick up changes from other phones.
- Once more when the user signs out, if something waits.
- Never during a call, so that sync does not slow down Otto's replies. A change made in a call goes up after it.
- Never while **Delete my data** runs.

When a round fails, the phone tries again after 15 seconds, and doubles the wait up to 30 minutes. While the app is on the screen, it tries at least every 5 minutes. While the app is away and nothing waits to go up, it does not try again.

A phone in a full account sends only deletes. It sends what the account refused once more when a part of it changes, when the account changes, or when the app starts again.

`SyncState` says how the last round went, and Settings shows it in one line. [The Switchboard spec](design/switchboard.md#account) has the words.

| State | When | Does an edit reach the account? |
| --- | --- | --- |
| `Off` | Signed out. | No. |
| `Working` | Signed in, and the first round has not ended. | Yes. |
| `InStep` | The last round worked. | Yes. |
| `Waiting` | The last round failed. | Yes, later. |
| `Full` | The account holds as much as it can. | Deletes only, until they make room. |
| `AnotherAccount` | The phone's data came from another account, or from a deleted one. | No. |
| `NotSetUp` | The backend has no `SYNC_KEY_SECRET`. | No. |

## Deleting

- **Delete my account** deletes the user, the key, and every record in one transaction. The phone that asked keeps its cars, and its marks then name no account. Another phone finds out at its next sync, keeps its cars, and shows as signed out.
- **Delete my data** erases one phone. It stops a round that is running and starts no other until the phone is erased, so that no round writes the data back. The account keeps its synced copy, and signing in again brings it back. The confirmation says so whenever the marks name an account, so a user who signed out reads it too.
- Deleting a car, a logbook entry, or a memory deletes it on every phone of the account.
- A phone that loses a car through sync also deletes its own drives and photo of that car, Otto's notes about it, and every PDF and spreadsheet that it made to share. `CarDeletion` in `shared/garage` does that. It also runs every delete of a car on the phone itself, by hand or by voice.

## Rules for changing a part

Phones with different versions of the app share one account, so a part's format is a contract.

- A new field is optional, and the app leaves it out of the JSON while it holds its default. Otherwise every phone that updates sees an edit in every part.
- The fields that make up a logbook entry's key never change. They are the item, the description, the source, the day or the months ago with the time told, the miles, the cost, who did it, and the note.
- No new kind of part may start its key with `phone`, because receipts use that name.
- An app deletes from the account what is over its own caps, such as 20 diagnoses for each car. When a new version raises a cap, [make people update](release.md#make-people-update) to it. Otherwise an older app on another phone keeps deleting what is over the old cap.
- An older app leaves alone what it cannot read, such as a new kind of part or a new service item. After an update, the phone sees that another build wrote its marks and pulls everything once more, so it picks up what the older app left. No one has to raise a version number.
- A build sheet part holds 1 to 150 options, each with a name of up to 100 characters. When a new version raises either limit, an older app cannot read a longer sheet and leaves it alone.

The tests in `shared/garage` and `shared/voice` hold the exact JSON of each part, so that a change to it fails a test.

## Where the code is

| Job | Code |
| --- | --- |
| When to sync, and what one round does | `AccountSync`, `AccountRound`, and `StoreRound` in `shared/sync` |
| What to do when two phones differ | `PullSettling` in `shared/sync`, `PartMerging.kt` in `shared/garage`, and `MemoryPartMerging.kt` in `shared/voice` |
| Each store's own rules | `GarageOwnRules.kt` in `shared/garage` and `MemoryOwnRules.kt` in `shared/voice` |
| What a forget covers, and what a phone brings | `BroughtCalls.kt` in `shared/voice` |
| The seal | `RecordSeal` in `shared/sync`, over each app's `SyncCipher` |
| The garage and the memory as parts | `SyncedGarage` in `shared/garage` and `SyncedMemory` in `shared/voice` |
| The requests | `BackendSyncServer` in `shared/backend` |
| The two apps' shared wiring | `PhoneSync` in `shared/graph` |
| Each app's part | `OttoApplication.phoneSync` on Android, and `SyncedAccount` in `shared/ios` for the iPhone |
| The backend | `SyncKey`, `ChangeLine`, and `SyncForm` in `backend/app/models` |

## How it was checked

These run in CI:

- `tools/sync/vectors.json` checks both phones' encryption against bytes that no app code made.
- `SyncSimulationTest` in `shared/sync` lets phones share an account through 1,000 random histories, with lost answers, pushes that land late, failed saves, sign-outs, restarts, and app updates. No edit may get lost, and nothing deleted may come back. On 2026-12-22 it passed 20,000 more.
- `GarageExchangeTest` and `MemoryExchangeTest` do the same with random edits of a real garage and a real memory.
- The tests of whole phones in `shared/graph` cover a second phone that gets everything, one car on both phones, a deleted car, names, sign-out, another account, and each kind of delete.

These ran once, by hand:

- On 2026-12-22, three phones ran Android's real encryption and requests against a local copy of the backend, through 240 random histories of 90 steps each. Requests and answers got lost, pushes landed late, and the phones signed out, restarted, and ran **Delete my data**. After each history, every phone held the same cars, logbook, memory, and name. No logbook entry got lost, and a deleted one came back only as [the known limits](#known-limits) say. No record in the database held readable text.
- On 2026-12-21, a new phone sent a garage of 4,010 parts in 4.4 seconds, and a second phone fetched it in 0.7 seconds. The network was the same computer, so a phone takes longer.

## Known limits

What stays on one phone:

- Past calls, drives, and photos do not sync.
- A logbook entry that the user added more than 100 times with the same fields syncs as 100.

What a user may notice:

- A user cannot sign another phone out. A user who loses a phone can delete the account, which signs every phone out.
- Something deleted right after a sign-in, before that phone's first round, comes back. So does something deleted seconds before **Delete my data**, when the delete had not gone up yet.
- A logbook entry that the user corrects while signed out stands there twice after the next sign-in, once as it was and once corrected. A correction is a new entry and a delete of the old one, and a delete from that time does not count.
- A diagnosis keeps the logbook entry that closed it, even when the user corrected or deleted that entry on another phone before the two synced.
- A name that the user gave in a call that Otto reads late replaces a newer name from another phone.
- When two phones learned the same fact and the user forgets or rewords it on one of them before both have synced, the other phone's copy can come back once. Forgetting it again removes it on every phone.
- When a phone deletes a car before it heard of another phone's newest call about that car, the notes from that call show up on it. They go when the other phone syncs.
- When both phones made the same part before they ever synced, such as a name for the same car, the phones cannot tell which one is newer. The one that is already on the account wins.
- The page for service intervals saves every interval that it shows. An interval that another phone changes while the page is open is overwritten.
- **Undo** does nothing for a fact whose car has not arrived yet.
- A phone whose clock is far ahead ages out facts too early, and the other phones then lose them too. When the user tells Otto on that phone to forget something, what they say about it until the next sync of another phone goes too.
- On a phone whose clock is behind, what the user tells Otto to forget covers less. What another phone heard in the last minutes or hours stays, by as much as the clock is off.
- Another phone of a deleted account learns only that it is signed out. Its **Delete my data** sheet goes on to say that the account keeps a copy.
- When the app is killed while it clears up after a car that sync removed, that car's photo and drives can stay on the phone.

What the account keeps:

- A deleted record keeps an empty row, so that every phone hears of the delete. The old receipt of a phone that signed out or started over stays too. Both count toward the account's limit of 50,000 rows in each store.

What the backend can do wrong:

- Someone who controls the backend or its database can hide, put back, or delete records. See [the key](#the-key).
- After the database went back to a backup, what the user deleted since that backup comes back.
- With a wrong `SYNC_KEY_SECRET`, the backend refuses each user who has a key, but it makes keys for new users. Those users get `503` once the right secret is back, until their rows in `sync_keys` are deleted.
- A phone notices a wrong key only when it has synced with the right one before.

## Set it up

The backend needs `SYNC_KEY_SECRET`, 64 hex characters. [The AWS setup](aws-setup.md) gives the command. Without it, `POST /sync/key` answers `503`, and the apps say that sync is not ready.

- Never change the secret once it is in use. The stored keys were wrapped with it, and a phone that is asked to sync with another secret gets `503` until the first one is back.
- After the database is restored from a backup, give every key a new id, as [the restore steps](server-down.md#restore-the-database) say. The backend does this for a user on its own as soon as one of their phones has seen more changes than the backup holds. It cannot tell when a phone that last synced before the backup comes first and makes the line longer than it was. See [when the phone starts over](#when-the-phone-starts-over).

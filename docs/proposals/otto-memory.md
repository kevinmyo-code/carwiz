# Plan: Otto's memory of past calls, telemetry history, and short facts

Status: plan for [issue #196](https://github.com/kevinmyo-code/carwiz/issues/196), approved by Kevin on 2026-12-14 on #199. He approved every pick and added a "Remember between calls" switch. Each "Decided, Kevin 2026-12-14:" line records one of his rulings. Slice 0 shipped in #208 and #211. Step 1 is built in #290. Step 2 is built in #327, and Kevin ruled on its prototype there on 2026-12-15. Of the later steps, only [account sync](../account-sync.md) is built, since 2026-12-21. It covers the memory and not the drive history.

Kevin's ruling of 2026-12-11 stands. Otto keeps short facts about the user and the open issues for each car, the user can see and delete them, and accounts and sync wait for Checkpoint 3. See [the open decisions](../open-decisions.md#decided) and [Otto's memory](../architecture.md#ottos-memory).

Each claim about LEGION cites a path in the public LEGION repository at commit `fa5ab36024bc83bb24dd704cc13430a54d6499bd` (2026-12-07), the commit of the clone read for this page. Paths that start with `app/` are under `app/src/main/java/com/kevin/legion/` unless they say otherwise. LEGION's issues were not readable from the session that wrote this page, so facts marked "per review" come from the review of this page, not from the issues.

## Summary

- Slice 0 shipped. Otto reads the scan history that the garage already keeps: when a code first appeared, when it stopped showing, when it came back, and how far the car went between scans.
- After the call, not during it, the phone sends the call's transcript once more to Claude Haiku 4.5 on Amazon Bedrock, [the stand-in](../direct-voice.md#when-anthropic-is-away) of the model that answers Otto's turns. The model proposes a few memories from the user's own words, and code checks each one before it is kept. Until step E4a of [the eval set plan](eval-set.md#e4-save-a-ranked-diagnosis-on-the-car), the distil went through the backend to the Gemini text model.
- A memory is a fact about the user, a fact about a car, or an open issue on a car. Each call also gets a one-line note. The user sees every memory and deletes any of them.
- A "Remember between calls" switch, on by default, turns memory off. Off means no distil and no recall.
- Memories live in one JSON file on the phone, owned by `shared/voice`. Drive history comes later, in a second file owned by `shared/garage`.
- Drive history keeps one summary per drive, not the raw samples. A trend compares the last three drives with the car's own earlier drives, and Otto says it with a hedge.

## What LEGION did

LEGION built memory twice. Midnight AI and early LEGION kept it on the phone. Memory v2 moved it to the "engine", LEGION's Django server (`docs/adr/0075-memory-lives-on-the-engine.md`). Memory v2 shipped. legion#493 closed as completed on 2026-12-01, in engine releases legion-00126 to legion-00128 (per review).

### What it stored

- Midnight AI kept `companion_memories` rows per car, with a category, an importance from 1 to 10, a last-access time, and an embedding column (`headunit/app/src/main/java/com/kevin/midnightai/data/local/CompanionMemory.kt`). [The Midnight AI review](../notes/midnight-ai-review.md) found that nothing read the embedding column and that no row had an open or resolved state.
- Memory v2 keeps `member_memories` rows per person: text of up to 500 characters, a kind of fact, preference, or event, an importance, a decay class of `durable` or `episodic`, a source, and `superseded_at` (`server/member_memory/models.py`).
- Memory v2 saves every turn and writes a summary of each chat, of up to 1,200 characters, when the chat ends (`server/member_memory/summaries.py`, `models.py` `SUMMARY_TEXT_MAX_CHARS`).

### How it chose what to remember

- An hourly job, `consolidate_memories`, reads each finished conversation once. It asks `gemini-3.5-flash-lite` for at most 5 memories (`server/member_memory/consolidate.py`, `MAX_ITEMS`).
- The model sees the person's own words, and the assistant's words only from turns that called no tool. The guarantee is the shape of the input, not a line in the prompt (`consolidate.py`, module doc).
- The model may name a known memory that a new one supersedes. Code skips an exact duplicate and refuses identity and bank numbers (`consolidate.py` `PROMPT`, `server/member_memory/sensitive.py`).
- A failed distil is retried at most `MAX_ATTEMPTS`, 3, then left (`models.py`).

### How it recalled past chats

- With RecentChats, legion#452, a new chat opens with the last 2 chat summaries from the past 7 days, and with the last 3 turns when the newest chat ended within 2 hours (`app/memory/RecentChats.kt`, `SUMMARY_COUNT`, `SUMMARY_LOOKBACK_MS`, `LAST_CHAT_TURNS`, `LAST_CHAT_WINDOW_MS`). The note is at most 1,600 characters and goes after the cached prefix.
- Past-chat search, legion#489, is a tool that searches the person's own summaries by topic words and a date range, at most 10 hits, and then opens one chat's saved lines, at most 4,000 characters (`server/member_memory/past_chats.py`, `SEARCH_LIMIT_MAX`, `OPEN_CHARS_MAX`).
- Each read had a bound: 1.2 s for the summaries (`RecentChats.WAIT_MS`) and 1.5 s for the top memories (`app/memory/MemoryController.kt`, `CONTINUITY_WAIT_MS`). The greeting needed none of it.

### What failed

- **The model chose what to save.** Issue #454 took the save tool away from the model after it saved things nobody asked for. Code now reads "remember that X" off the person's words (`app/memory/RememberAsk.kt`, class doc).
- **A second door bypassed the rule.** The `remember` tool could store mail content although the turn itself was dropped (`.scratch/google-account-integration/issues/21-remember-leak.md`).
- **Deleting the raw turns removed the evidence.** The phone's consolidator cleared each turn after it distilled it, so a figure the assistant made up left no trace (`.scratch/hands-and-senses/issues/20-it-said-142k.md`).
- **Decay ranks and never prunes.** The engine scores recency with 0.99 an hour for episodic memories and 0.999 an hour for durable ones, and calls the durable rate "an estimate, not a measurement" (`server/member_memory/scoring.py`, `DECAY_PER_HOUR`, `EPISODIC_DECAY_PER_HOUR`). Nothing deletes a memory for its score, so the store only grows.
- **Embeddings did not separate meaning.** Related pairs scored 0.662 to 0.830 and unrelated pairs 0.549 to 0.714. Embeddings stay off behind `LEGION_MEMORY_EMBEDDINGS` (`scoring.py`, `server/member_memory/embeddings.py`).
- **A failed read looked like an empty memory.** The session note turns a failed read into an empty list (`app/ai/AriaBrain.kt`, `getOrDefault(emptyList())`, and `RecentChats.kt`, `.orEmpty()`).
- **It grew large.** `server/member_memory/` holds 6,278 lines of Python, and `review.py` alone holds 1,461. The phone's `memory/` package holds 1,358 lines.

### Telemetry in LEGION

- `TelemetryRecorder` sampled a fixed set of values every 30 s while the engine ran, kept 365 days, and stored latitude and longitude with each sample (`app/vehicle/TelemetryRecorder.kt`, `TICK_MS`, `RETENTION_MS`).
- `get_trend` compared the first half of the raw samples in a window with the second half (`app/vehicle/CarToolbelt.kt`, `trendSummary`). The search found no per-drive comparison and no filter for the warm-up.
- A lost link once merged two drives into one 610-minute drive. LEGION fixed it. An engine off for `ENGINE_OFF_TICKS`, 2 sweeps, ends a drive, and a lost link ends one only after `LINK_LOST_TICKS`, 4 sweeps, which is 2 minutes (`TelemetryRecorder.kt`, class doc and constants).
- Fuel economy was switched off after a scale bug (`MpgTrust.SHOW_MPG`, cited in `CarToolbelt.kt`).

### Kept, changed, and dropped

| LEGION | carwiz | Why |
| --- | --- | --- |
| Distil after the conversation, at most 5 items, from the person's own words | Kept | It keeps memory work off the turn, and #454 came from saving during the turn. |
| The model names a known memory that a new one supersedes, and code checks each id | Kept, and extended to resolving an open issue | Corrections and "it's fixed now" need it. |
| A code filter for numbers that must never be stored | Kept | A prompt rule alone failed in #21. |
| Bounded retries for a failed distil | Kept, 3 attempts | A failure must not retry forever or lose the call. |
| Memory after the cached prefix, never inside it | Kept | Otto's facts already ride in the first user turn. |
| RecentChats: the last 2 summaries and the last 3 turns | Changed to the last 2 one-line call notes for the selected car, with no raw turns | A 140-character note costs less prompt than a 400-character summary and three turns. |
| Past-chat search | Not now, decided by Kevin on 2026-12-14 | It needs an eleventh tool and a store of summaries first. |
| Delete raw turns after distilling | Dropped | Past calls keep the transcript, and a memory names the call it came from. |
| The model saves during a call | Dropped | Issue #454. |
| Embeddings and decay-scored recall | Dropped | A store of 30 user facts and 20 per car fits in the summariser's prompt whole. Embeddings did not separate meaning, and decay never pruned. |
| A server store and its review job | Dropped until Checkpoint 3 | Kevin's 2026-12-11 ruling puts accounts and sync at Checkpoint 3. |
| Location with each sample | Dropped | Otto needs no location, and the privacy policy says Otto stores none. |
| Raw samples for a year, first half against second half | Changed to one summary per drive, compared with the car's earlier drives | A half-window average mixes warm-ups, weather, and short trips. |
| Drive end at 2 sweeps engine off, 4 sweeps link lost | Kept | It is LEGION's fix for the merged drive. |

## What carwiz already stores

- `SavedCar.scans` keeps every scan of each car: the codes, the readiness monitors, the odometer the car reported, and a freeze frame (`shared/garage/.../Garage.kt:17` and `:21`, `CarScan` in `shared/obd`, the frame since #267).
- `SavedCar.scanHistory()` turns the scans into a `ScanHistory`, a `shared/model` type: each code's first and last sighting, when it came back, and the odometer span (`CarScanHistory.kt`). `carSnapshot` passes it to Otto (`shared/cartools/.../CarSnapshots.kt:35`), and the brief lists at most 3 codes in 700 characters (`OttoBrief.kt:190`, `ScanHistoryFacts.kt:15-16`).
- `SavedCar.maintenance` is the maintenance log. Otto writes to it during a call with the `log_service` tool.
- `CallHistory` keeps each call's transcript for 1 year (`TRANSCRIPT_KEPT_FOR`). A call has no id. It is keyed by `PastCall.started`, as `CallHistory.delete(started)` shows.
- `PastCall.car` is the car's name, a `String?` (`shared/voice/.../PastCall.kt:7`), so a call cannot be tied to a car that was renamed.
- `CarId` is in `shared/model` (#208), but `CarSnapshot` still has no car id, only the name (`CarSnapshot.kt:16`). `Memory.recall()` takes no argument and returns `Recall(facts, openIssues)`, empty from `NothingRemembered`.
- Each Gemini call logs its token counts (`shared/gemini/.../TokenUsage.kt`, #213). Since 2026-12-20 the apps make no Gemini call, and each `bedrock_call` line logs the counts through `ModelUsage` in `shared/voice`.

## The data shape

Code sketches name types. They are not final signatures.

### Memories, in `shared/voice`

`shared/voice` owns the `Memory` port, so it owns the memory types and their store, as it owns `CallHistory`.

```kotlin
value class MemoryId(val value: String)

sealed interface Remembered {
	val id: MemoryId
	val text: String
	val learned: Instant
	val sources: Set<Instant>

	data class AboutUser(...) : Remembered
	data class AboutCar(..., val car: CarId) : Remembered
	data class OpenIssue(..., val car: CarId, val state: IssueState) : Remembered
}

sealed interface IssueState {
	data object Open : IssueState
	data class Resolved(val at: Instant) : IssueState
}

data class CallNote(val call: Instant, val car: CarId?, val text: String)

sealed interface Recall {
	data object Off : Recall
	data object Unreadable : Recall
	data class Known(val user: List<AboutUser>, val cars: Map<CarId, CarRecall>, val unread: List<Instant>) : Recall
}

data class CarRecall(val facts: List<AboutCar>, val issues: List<OpenIssue>, val lastCalls: List<CallNote>)
```

- A call is keyed by its `started` time, as `CallHistory.delete` keys it. `sources`, `CallNote.call`, and the distil ledger all use it. [#202](https://github.com/kevinmyo-code/carwiz/issues/202) asks for an upload that is idempotent per call id. If #202 adds a call id first, memory keys on that id, and both flows share one key.
- `sources` holds every call that learned, replaced or mentioned the memory. `Replace` and `Mentioned` add their call. `Mentioned` keeps the text, so an open issue the user brings up again stays open past 90 days. A memory is "learned only from" a call when that call is its only source. Deleting a call removes it from each memory's sources, and a memory with none left goes. Expiry follows the newest source, so a memory a later call replaced lives as long as that call.
- `PastCall` gains `carId: CarId?`. Calls saved before it, and calls with no car, have `null` and give no car memories. `car` stays as the name for the history screen.
- `CarSnapshot.NotScanned` and `CarSnapshot.Scanned` gain the car's `CarId`, so that `shared/voice` can key a car's memories without importing `shared/garage`.
- `Memory.recall()` keeps no argument, because a setup call starts as `NoCar` and gains a car during the call. `Known` holds every car's items. `OttoBrief.facts` picks `cars[id]` for `request.car` on each turn, so the car added mid-call gets its memories on the next turn, and other cars' memories are never sent.
- `Recall` replaces today's `Recall(facts, openIssues)`. A file that cannot be read is `Unreadable`, never an empty list, so Otto can say he cannot see his notes. This is the LEGION failure above. With "Remember between calls" off, `recall()` returns `Off` without reading the file, and the brief sends no memory lines.
- `MemoryBook` holds the memories, the call notes, and a ledger of calls, `Map<Instant, DistillState>`, where the state is `Pending(attempts)`, `Done`, `Skipped(reason)` for a call too short to read or deleted, or `GaveUp(reason)` after 3 failures. It reads and writes one file through a `MemoryFile` port, the same shape as `PastCallsFile`.
- `Known.unread` lists the calls that are `Pending` or `GaveUp`. A failed distil must not read as "nothing to remember". The brief then says the last call's notes are not ready, and the screen says Otto couldn't take notes from the call on that date.
- `MemoryRecall` implements `Memory` and replaces `NothingRemembered` in `VendorWiring.kt:137`. The iPhone build kept `NothingRemembered` in `OttoPhone.kt` until the iPhone memory slice wired `StoredCallMemory` there.

### The summariser, behind a port

```kotlin
fun interface CallDistiller {
	suspend fun distill(call: PastCall, known: List<Remembered>): Distilled
}

sealed interface Distilled {
	data class Changes(val note: String, val changes: List<MemoryChange>) : Distilled
	data class Retry(val reason: String) : Distilled
	data class Failed(val reason: String) : Distilled
}

sealed interface MemoryChange {
	data class Learn(val kind: Kind, val text: String) : MemoryChange
	data class Replace(val id: MemoryId, val text: String) : MemoryChange
	data class Resolve(val id: MemoryId) : MemoryChange
	data class Mentioned(val id: MemoryId) : MemoryChange
}
```

- `BedrockCallDistiller` in `shared/bedrock` sends one Converse request that forces the `remember_call` tool, and parses the tool's input into these types. `DistilRequest` holds the prompt and the transcript, and `DistilAnswer` holds the answer's schema and its parser. `Retry` is a distil with no key, or a request that never reached Bedrock. `Failed` is a refusal, a 20 s timeout, an answer cut off, or an answer that cannot be read. No Bedrock type crosses the port. Before E4a, `GeminiCallDistiller` in `shared/gemini` did this over the relay, and `Skipped` was a distil refused at the relay's daily cap.
- `MemoryGate` in `shared/voice` is a pure function that checks each change. It drops an id that was not sent, text over 140 characters, an exact duplicate, a number that looks like a card, an account, or a phone number, and a change past the 5-item limit.

### Drive history, in `shared/garage`, for later slices

```kotlin
data class DriveDigest(val car: CarId, val started: Instant, val length: Duration, val warm: Duration?, val values: Map<LivePid, ValueDigest>)

data class ValueDigest(val low: Double, val high: Double, val typical: Double, val samples: Int)
```

- `typical` is the median of the samples taken after the coolant first reaches 80 °C. A drive that never warms up has `warm = null`, and trends skip it.
- `driveTrends` is a pure function from a car's digests to `DriveTrend` values. `TrendRule` is a table with one row for each value: the reading, the margin, and Otto's words.

## Where it lives

Everything stays on the phone until Checkpoint 3.

| File | Owner | Holds | Android backup |
| --- | --- | --- | --- |
| `memory/otto-memory.json` | `MemoryBook`, `shared/voice` | Memories, call notes, and the ledger | Left out |
| `drive-history.json` | `DriveHistory`, `shared/garage` | One digest per drive per car | Backed up with the garage, in a later slice |

- Decided, Kevin 2026-12-14: memory stays out of Android backup and device transfer, like transcripts, because a memory the user deleted must never come back from a backup, the reason Kevin gave for transcripts on 2026-12-12. Both rule files need the exclusion: `full_backup_content.xml`, and the `cloud-backup` and `device-transfer` sections of `data_extraction_rules.xml`. `PrivateFilesBackupTest` gains the `memory` folder.
- That ruling has a cost. A new phone starts with no memory until Checkpoint 3 syncs it. The privacy policy says so.
- Decided, Kevin 2026-12-14: drive history backs up with the garage, because it is car data like the scans, which already back up. It is built in its own later slice.
- JSON files, not a database. Both stores are small and rewritten whole, as the garage and past calls are.
- A memory file that cannot be read is set aside and reported, by the `SetAside` and `UnreadableCopy` pattern. The set-aside copy is memory too. Forget everything, deleting all calls, and Delete my data remove it. Otherwise it goes after 30 days, so it can keep a deleted call's or car's notes until then, on the phone only. Kevin accepted this on 2026-12-15, on #327.

## How a call recalls it without slowing the pickup

Today `CallCoordinator.warmUp` runs `answerer.warmUp(memory.recall())` beside the speech warm-ups (`CallCoordinator.kt:338`), and `open()` plays the ring and the greeting without it. The first answer waits for the warm-up.

- The app starts reading the memory file when it starts, as it loads `CallHistory`. `recall()` awaits that read, bounded by 1 s. The model's warm-up starts only after `recall()` returns, so a slow or broken file delays the first answer by up to 1 s. The ring and the greeting never wait for it.
- Past the bound, `recall()` returns `Unreadable` and logs a timeout. A local read that slow is a fault, and a "loading" state would hide it.
- The recall is a snapshot at call start. Nothing written during the call changes it.

The store holds more than a call sees. The caps bound the file and the screen. The summariser sees the whole store for the user and that car, so it replaces a memory rather than adding a near copy. A call sees only the newest slice.

| Item | Kept, at most | Sent to a call |
| --- | --- | --- |
| Facts about the user | 30 | 8 newest |
| Facts about a car | 15 per car | 5 newest, selected car only |
| Open issues on a car | 5 per car | 3 newest, selected car only |
| Call notes | One per call in call history | The last 2 for the selected car, at most 14 days old |
| Scan history | All scans, already kept | At most 3 codes in 700 characters, already sent |
| Flagged drive trends | All digests | 2 |
| Other cars' memories, past call text | | Not sent |

- Decided, Kevin 2026-12-14: the caps are 30 user facts, and per car 15 facts and 5 open issues. At a cap, the oldest memory of that kind goes. A small store needs no scoring.
- Each line is at most 140 characters. The table sends at most 25 lines, so the block is at most 3,500 characters. A test fails when the block passes that cap. The memory block is not the whole cost: the facts turn already carries the known issues, the quick check, and the deeper look offer, and the saved freeze frame joins them. Step 1 measures the whole facts turn, with `prompt_tokens` from `TokenUsage` on the first turn of a call, with an empty store and with a full one.
- `OttoBrief` gains a short guide. These notes come from earlier calls, in the user's words, and may be out of date. Check an open issue against the fresh scan. Never say you remember something that is not listed.
- Decided, Kevin 2026-12-14: Otto asks about at most one open issue in a call, in his first answer, never in the fixed opening, and with no spoken follow-up line. He skips it when the user's question already covers it. Changed, Kevin 2026-12-21: he now opens the call with it, in a question that the distil wrote after the last call, so it still costs no model request at the opening. The rest of this item records the 2026-12-14 reasons. The opening is a fixed line that costs no model request, and a setup question already takes that place. **This changes [Otto's memory](../architecture.md#ottos-memory)**, which says Otto follows up "at the start of the next call". The step 1 pull request edits that line.
- Decided, Kevin 2026-12-14: the brief gets the last 2 call notes for the selected car, within 14 days. There is no past-call search tool for now. LEGION's #452 note answered "what did we talk about?", and its #489 search needs a tool and more prompt.
- With "Remember between calls" off, the brief gets no memory lines and no call notes.

## How memories are written

1. A call ends, and `CallHistory.keep` returns `Saved`. When "Remember between calls" is on, `MemoryBook` marks the call `Pending`.
2. When no call runs, the distil job reads the call, the user facts, and that car's facts and issues.
3. `CallDistiller` sends them straight from the phone to Claude Haiku 4.5 on Bedrock, with the [direct voice](../direct-voice.md) key that calls use. A distil is not talk, so it spends none of the user's talk minutes. Before E4a, the distil went to `gemini-3.5-flash-lite` on the relay's model leg as a distil turn, with its own daily cap of 20.
4. `MemoryGate` checks each change. `MemoryBook` applies them, keeps the note, marks the call `Done`, and writes the file.

Triggers and failures:

- The job runs after each saved call and when the app starts, for any call still `Pending`. It never runs during a call, as LEGION's consolidator checked `ConversationState.isBusy` (`headunit/app/src/main/java/com/kevin/midnightai/ai/MemoryConsolidator.kt:47`).
- Decided, Kevin 2026-12-15, on #196: a call is `Skipped` unless the user said at least one line of 4 or more words. A word is a run of characters between spaces that holds a letter or a digit. One real sentence, such as "the passenger side heat doesn't work", is enough. Pocket dials and a bare "hello?" are still skipped. This replaces the rule that skipped a call with fewer than 2 lines from the user.
- A call that touched a guest car is `Skipped`, so a friend's car never becomes a fact about the user. So is a call whose garage car changed between its start and its end, such as a car deleted mid-call or a switch to another garage car. A call that starts with no car and sets up the first car is about that car, so it is `Own` for the new car and is distilled, which saves the name the user gave in the first call. `PastCall.garageCar` holds `Own`, `NoCar`, `Guest`, or `Changed`, read at the start of the call and checked at its end.
- With the switch off, a saved call is never marked `Pending`, and no distil runs. Off deletes nothing. "Forget everything" does that.
- Decided, Kevin 2026-12-15, on #327: turning the switch off discards the calls still waiting. It stops a running distil and marks every `Pending` call `Skipped`, so a call saved before that is never distilled. If the memory file cannot be read, it marks nothing and sets nothing aside, so turning the switch off never replaces a damaged file.
- `Retry`, for a distil that never reached the server, leaves the call `Pending` and uses no attempt.
- Decided, Kevin 2026-12-15, on #290: the distil runs at most 20 times a day per install, and a call beyond the cap that day is not remembered. The relay enforced it with `429` and `daily_distil_limit`. Since E4a, the phone sends the distil to Bedrock itself, so no server counts distils. The key is the guard. The backend hands out a key only while the day's talk minutes last, and at most 48 keys a day. A distil with no key returns `Retry`, so the call waits for the next day's key. See [memory distils](../../backend/README.md#memory-distils) for the relay, which older builds still use.
- `Failed` uses one attempt. After 3, the call is `GaveUp` and logged by reason, with no words. It stays in `Known.unread`, so the user and Otto see the gap.
- A deleted call whose distil is `Pending` becomes `Skipped`, and the job never sends it.
- The ledger makes a second run of the same call do nothing. A killed app resumes the job on the next start.
- Decided, Kevin 2026-12-14: no backfill. Memory starts with the first call after the update. The user never agreed to send those calls a second time, and Otto suddenly knowing old calls would surprise them.

The size and cost of one distil:

- The transcript sent is capped at 16,000 characters. Past the cap, Otto's lines go first, then the user's oldest lines.
- The largest request is about 25,400 characters: about 2,000 for the prompt, about 400 for the car, 7,000 for the known memories (50 at 140 characters), and 16,000 for the transcript. At 4 characters a token, a rule of thumb that was not measured on Gemini's tokenizer, that is about 6,400 input tokens.
- A 5-minute call with an empty store is a guess of 1,000 words, about 6,000 characters. With the prompt and the car, that is about 8,400 characters, or about 2,100 input tokens. The answer is at most 5 changes and a note, about 1,000 characters of JSON, or about 250 output tokens.
- Cost per distil is estimated at Claude Haiku 4.5's Bedrock prices in `tools/gates/prices.py`, $1.10 a million input tokens and $5.50 a million output tokens. The tool adds about 600 input tokens. So the largest request costs about $0.008 for its input and $0.0014 for a 250-token answer, and a 5-minute call costs about $0.004 in all. The distil logs its tokens in a `distil answered` line, so a measured figure replaces this estimate.

What the summariser may keep:

- Only what the user said. Otto's lines go in as context, marked as Otto's. An eval set of about 20 written transcripts checks this on the real model before each prompt change. It builds on `tools/gates`: a distil case dumps its request body as the turn cases do, and `run_distils.py` runs it by hand, because CI does not call a paid model.
- Decided, Kevin 2026-12-14: Otto keeps car topics only, which are the user's car habits, the car's quirks, symptoms, and what to watch. He never keeps health, other people, or places, because Otto is a mechanic and the rest is not his to keep.
- A repair or a service is not a memory. The maintenance log holds it, and Otto writes it during the call with `log_service`. When a call says an issue is fixed, the summariser resolves the issue and adds nothing else. The log wins over any memory.
- Decided, Kevin 2026-12-14: all three kinds, because the issue asks for "what to watch", and a car's quirk is neither a user fact nor an open issue.
- Decided, Kevin 2026-12-14: only the summariser decides what to remember, after the call. No tool saves during a call, because LEGION's model saved what nobody asked for (#454).

Corrections and expiry:

- Decided, Kevin 2026-12-14: no editing of memories on the screen. The user deletes a memory, or tells Otto in a call, and the next distil replaces it. Editing adds a text field and a second way to write that bypasses the gate.
- Decided, Kevin 2026-12-14: an open issue closes when the user says it is fixed, or after 90 days with no mention. A closed issue shows as closed for 30 days, then goes.
- Decided, Kevin 2026-12-14: a memory expires with its source call at 1 year, when the call leaves call history, unless a later call replaced it. One retention rule covers calls and memory, and a fact nobody mentioned in a year may be stale.
- Deleting a car deletes its memories, its call notes, and its drive history. `GarageViewModel.delete` (`GarageViewModel.kt:39`) also calls `MemoryBook.forgetCar(id)`. A distil that finishes later asks the `KnownCars` port, which androidApp implements over the garage, whether the car still exists, and drops memories for a car that does not.

## The user profile

Decided, Kevin 2026-12-18: Otto keeps a profile of fixed fields, so that each call fits the user better than the last. Free-text facts about the user stay as they are. The profile adds typed fields that the brief can rely on.

| Field | Values |
| --- | --- |
| `hands_on` | new to working on cars, does basic jobs, does their own repairs, works as a mechanic |
| `tools` | only the code reader, basic hand tools, hand tools with a jack and stands, a full garage or a lift |
| `answer_style` | short and plain, step by step, technical detail |
| `fix_preference` | fixes things themselves, prefers a shop, decides by cost |
| `repair_budget` | roughly the most the user wants to spend on one repair, as a whole number in their own currency |
| `preferred_shop` | the shop the user trusts: its name, and its town or street if they said it |

- `ProfileChoice` in `shared/voice` is the one table of values for the first four fields. It holds each value's field, its wire id, and the words that the screen and the brief use.
- `RepairBudget` and `PreferredShop` hold the last two fields, for #463. They and `ProfileChoice` are each a `ProfileAnswer`, and `ProfileTrait` keeps one answer with the call that set it, so the store, the file, the undo, and the expiry treat all six fields the same way. A shop's name and place pass the same check as a memory's text, so a shop with a phone number is refused.
- The distil fills the profile. The request shows the known profile, and the answer's `profile` object sets a field only when the user said it plainly in this call, such as "I do my own brakes". The schema allows only each field's own values.
- `MemoryStore.profile` keeps one value for each field, with the call that set it. The newest call wins a field. An answer that gives two values for one field keeps neither, and `MemoryGate` logs the refusal.
- The brief adds one line, "- Profile: ...", right after the guide. An empty profile adds no line, so the brief stays as it was.
- The memory screen lists the profile first, under "Your profile", one row for each set field. Each row has a delete button with the same undo as the other rows.
- A field follows its call. Deleting that call forgets the field, and the field expires with the call at 1 year. Deleting a car keeps the profile, because the profile is about the user.

## Telemetry history, for later slices

Today `LiveRecorder` samples only while a call runs and keeps the last 5 minutes. Hanging up clears it. The scans, by contrast, are all kept, and slice 0 puts them to use. Kevin approved the picks below with the rest, and each is built in its own later slice, not in step 1 or step 2.

- Decided, Kevin 2026-12-14: sample outside calls, while the adapter link is up in the background and the engine runs, because "the last three drives" needs drives that had no call. Alerts, #53, need the same background reads, so both share one sampler.
- Decided, Kevin 2026-12-14: one sweep every 30 s, as LEGION used.
- Sampled values: coolant temperature, control module voltage, the long-term fuel trims for both banks, intake air temperature, engine load, engine speed, and vehicle speed. Fuel economy is left out, after LEGION's scale bug.
- A drive ends by LEGION's fix: 2 sweeps with the engine off, or 4 sweeps with the link lost. A drive shorter than 5 minutes is kept and never used for a trend.
- Decided, Kevin 2026-12-14: keep one digest per drive for 1 year, and no raw samples.
- The baseline is the median `typical` value of the car's last 20 warm drives before the three newest. A trend needs at least 5 baseline drives, and all three newest warm drives past the margin.
- Decided, Kevin 2026-12-14: trend margins wait for the safety limits decision. The placeholders for tests are 5 °C for coolant, 0.3 V for voltage, and 5 points for a fuel trim.
- Decided, Kevin 2026-12-14: Otto raises a trend only when the user asks about that part of the car, until the safety limits decision.
- Otto gives one hedge, then what to watch: "Your coolant ran about 6 degrees hotter than usual on your last three drives. Hot weather or a heavy load can do that, so it's worth keeping an eye on."

## Privacy and deletes

Decided, Kevin 2026-12-14: after each call, the transcript goes to Gemini once more to pick out memories, and the privacy policy says so. Today [the draft privacy policy](../privacy-policy.md) lists three flows that send the user's words off the phone: during a call and in a deeper look, through our server to Gemini, and feedback the user asks Otto to send. The distil is a fourth flow: the transcript, the car's name and details, and the known memories go once more through the backend to Gemini after the call, only while "Remember between calls" is on. The policy gains a subsection after "During a call" that says so and that the server keeps nothing. Distilling inside the call is the other way, and #454 argues against it.

- [#202](https://github.com/kevinmyo-code/carwiz/issues/202) plans another outbound flow for transcripts, an upload for training when "Help improve Otto" is on. The policy must list the two flows apart, because they have different purposes and switches.
- Decided, Kevin 2026-12-14: memory works when "Help improve Otto" is off, because memory serves the user's own calls and is not training.
- Decided, Kevin 2026-12-14: a "Remember between calls" switch, on by default. Off means no distil and no recall. Kevin changed the pick here, which had no memory switch.
- A distil never counts as a voice turn. It ran as a distil turn on the relay with its own daily cap of 20, as step 1 built it. This replaced the approved pick that counted each distil as one voice turn, because a pending distil at app start would spend the user's last turn. Since E4a, it goes from the phone to Bedrock and counts as no talk.
- Drive digests never leave the phone on their own. No location is sampled or stored.

The policy changes in step 2:

- Remove "It does not remember facts about you between calls."
- Under "What Otto keeps on your phone", add a row for Otto's memory and call notes.
- Under "What leaves your phone", add the distil subsection, which runs only while "Remember between calls" is on.
- Under "How long Otto keeps your data", add the caps, the 90-day close for an open issue, and the 1-year expiry.
- Under "Backup and a new phone", say that memory stays out of backup and device transfer, so a new phone starts with none until accounts exist.
- Under "Delete my data", add memory to step 2.

What each delete removes:

| Delete | Memories | Call notes | Profile fields | Set-aside memory copy | Ledger |
| --- | --- | --- | --- | --- | --- |
| One call | Those learned only from it | Its note | Those it set | | Its entry becomes `Skipped` |
| All calls | Every memory | Every note | Every field | Deleted | Every entry becomes `Skipped` |
| "Forget everything" on the memory screen | Every memory | Every note | Every field | Deleted | Kept |
| A car | That car's | That car's | Kept | | Kept |
| Delete my data | Every memory | Every note | Every field | Deleted | Deleted |

- Step 2 picks, which Kevin accepted on 2026-12-15, on #327: deleting all calls also deletes the set-aside copy, because that copy holds notes from those calls. "Forget everything" also marks each unread call, `Pending` or `GaveUp`, `Skipped`, so a distil that has not run yet cannot bring a memory back and the screen is empty after it.
- "Forget everything" keeps the ledger, which holds call times and states and no words, so the job does not distil the old calls again and bring the memories back.
- Delete my data cancels a running distil and waits for it to stop, as it already waits for a scan. `SavedPhoneData` gains a memory step that fails loudly, as the others do.
- Decided, Kevin 2026-12-14: deleting a call removes what was learned only from it, and deleting all calls removes all memory, because a user who deletes a call expects Otto to forget it.
- Decided, Kevin 2026-12-14: the "What Otto remembers" screen opens from Settings, beside Delete my data. The "Remember between calls" switch sits beside that entry. With it off, the screen still lists and deletes what is kept.

## Slices

### Slice 0: scan history, done

`CarId` moved to `shared/model` in #208. Otto reads each car's scan history since #211, and the privacy policy lists it among what goes to Gemini during a call.

### Step 1: memory in debug builds

Decided, Kevin 2026-12-15, on #290: memory runs in debug builds only until step 2 lands, and release builds stay on `NothingRemembered`, so step 1 needs no switch. The `REMEMBERS_CALLS` field in `androidApp/build.gradle.kts` decides it per build type, as `GEMINI_API_KEY` does for the direct route. A debug build gets `StoredCallMemory`: `OttoApplication.kt` keeps `memory/memory.json`, tracks each saved call, and runs the `GeminiCallDistiller` that `VendorWiring.kt` builds. A release build gets `NoCallMemory`: no store, no distil, and no after-call hook. `MemoryWiringTest` pins the debug wiring, and `ReleaseMemoryTest` in `testReleaseUnitTest` pins release. The iPhone build keeps `NothingRemembered`.

A debug build with no Gemini route, the demo build, also takes `NoCallMemory`, because it could never distil.

Step 2 replaced the `REMEMBERS_CALLS` field and removed the delete gap that step 1 left.

The step 1 pull request:

1. `PastCall` gains `carId`, and `CarSnapshot` gains the car's id. `Recall` becomes the sealed type above.
2. `MemoryBook`, `MemoryFile`, `MemoryGate`, and `MemoryRecall` in `shared/voice`, with learn, replace, and resolve, and the call notes.
3. `CallDistiller`, the distil job, `GeminiCallDistiller`, and the distil's own backend leg and daily cap.
4. Recall with every car's items, filtered to `request.car` on each turn. The brief gets the memory lines, the guide, and the unread-notes line.
5. The gates. `GateBody.kt:56` passes an empty `Recall` to every case. Each case JSON gains a `recall`. Four new cases check that Otto follows up on one open issue in his first answer only, checks an open issue against a fresh scan with no codes, never claims a memory that is not listed, and says he cannot see his notes on `Unreadable`.

A phone check proves it on a debug build, with turns injected over adb (#273). Say "My car shakes above 60 on the highway" and hang up. Within a minute, the log shows the distil `Done` and the open issue kept. In a second call, ask something else, and Otto asks how the shaking is.

### Step 2: the screen, the deletes, the policy, and the switch

Release builds wire `MemoryRecall` when these land:

1. The "What Otto remembers" screen, with the unread calls, and the "Remember between calls" switch. Both need an entry in [the UI spec](../design/switchboard.md) and a clickable prototype that Kevin signs off before any code.
2. The deletes, the `KnownCars` port, the backup rules in both XML files, and the policy changes.

As built:

- Every build with a Gemini route takes `StoredCallMemory`. Since E4a, only a build with `OTTO_BACKEND_URL` can distil, because the Bedrock key comes from the backend. A debug build with only a `GEMINI_API_KEY` keeps its calls `Pending`, and its log says why. Since 2026-12-20 no build has a Gemini route, so a build with `OTTO_BACKEND_URL` takes `StoredCallMemory`. `REMEMBERS_CALLS` is gone. The demo build keeps `NoCallMemory`. `SavedRemembers` keeps the switch in the app's settings, on for a new install.
- With the switch off, recall is `Off` without reading the file, no distil starts, and no call is tracked. Turning it off cancels a running distil and marks each `Pending` call `Skipped`, but only in a file that it can read. A file that failed to load is read again first. It never writes or sets aside a damaged file. It deletes no memory, as the switch ruling says. A call reads recall on each request to the model, so turning the switch off or forgetting a note mid-call reaches the next turn. A change that alters nothing writes no file. `MemorySwitchChecks` pins both switch states in `MemoryWiringTest` and in `ReleaseMemoryTest`.
- Source tracking. Since step 1, each memory's `sources` holds the start time of every call that learned, replaced, mentioned, or resolved it, kept as `sourcesMs`. Deleting a call removes that time from each memory, and a memory with no source left goes. `MemoryStepOneFileTest` reads a literal step-1 file and deletes through it.
- Decided, Kevin 2026-12-15, on #327: deleting a call undoes what that call changed. A memory it reworded goes back to the earlier wording, and an issue it resolved opens again. Each memory keeps a `CallWording` for each source call: the words and the issue state the memory had after that call, whether the call changed the words, and whether it changed the state. A call that learned the memory changed both. A rewording changed the words, and a resolve changed the state. A call that only mentioned it changed neither. The rule, in `MemoryHistory.kt`:
  1. The memory shows the words of the latest remaining call that changed the words, and the state of the latest remaining call that changed the state.
  2. If no remaining call changed the words, or the state, that part comes from the latest remaining call.
  3. It goes when its last source call is deleted.
- So, when call A learns a memory, B rewords it, and C rewords it again: deleting B shows C's words, deleting C shows B's words, and deleting A keeps C's words, because B and C still hold it. When B resolves an issue that A learned, deleting B opens it again, and deleting A keeps it resolved. When A learns an issue, B rewords it, and C resolves it, deleting B shows A's words and keeps it resolved. When A learns it, B resolves it, and C rewords it, deleting B opens it with C's words. `MemoryWordingTest` tests these chains.
- The ambiguous case, and the plain answer chosen: A learns, B rewords, and C only mentions it. Deleting B shows A's words, because C changed nothing. Deleting both A and B, in either order, shows B's words, because those were the words when C, the only call left, mentioned the memory.
- A memory from a file written before this change has no wordings. Each of its sources then counts as a call that set its current words, so a delete keeps today's words, as before. A later reword or resolve of it can be undone.
- A memory mentioned on every call would keep a wording for each call. Each write drops wordings from calls older than a year (`KEPT_FOR`), but keeps the wordings that set the shown words and, for an issue, the shown state. `MemoryWordingAgeTest` tests this.
- `KnownCars` is a port in `shared/voice` that `OttoApplication.kt` builds over the garage. `DistillJob` checks it before it sends a call, so a deleted car's calls never reach the model, and `MemoryBook` checks it again under its lock before it saves a distil, so a distil for a car deleted meanwhile saves nothing. Either way the call is marked `Skipped`. Deleting a car calls `CallMemory.forgetCar`.
- A memory file that does not parse is set aside through `UnreadableCopy` at the next write, as the call history does, and the copy is dropped after 30 days. A file that cannot be read is read again, never set aside.
- The screen is `MemoryScreen.kt`, opened from Settings. Its strings and picks are in [the UI spec](../design/switchboard.md).
- The prototype came after the code. Kevin reviewed it on 2026-12-15, on #327, approved the wording as shown, and accepted every pick. His rulings there:
  - Forgetting one item stays a single tap, with an Undo toast in place of a confirm. Undo puts the item back exactly, unless its call was deleted meanwhile. Undo also brings back nothing from a call the ledger no longer holds, or for a car deleted meanwhile, and leaving the screen ends the Undo.
  - Deleting a call undoes what that call changed. See the source tracking rule above.
  - The set-aside copy of a damaged memory file is kept for 30 days, on the phone only.
  - The server keeps the count of distil runs until the install is deleted.
  - Turning the switch off discards the calls still waiting to be distilled.
  - The privacy policy states how Google handles what the distil sends, from Google's paid Gemini API terms.
  - The line under Delete my data names the notes, and a car delete whose notes cannot be cleared says "Otto deleted the car but couldn't clear its notes."

### Later slices

1. Call-window digests. Each call's 5 minutes of samples become a digest at hang-up, so Otto can answer "what was the voltage last time we talked?" No background work.
2. The background sampler, with #53, then drive digests, `driveTrends`, and `read_drive_history`. That is an eleventh tool, so measure prompt tokens.
3. "Remember that" and "forget that" in a call, read off the user's words in code, as LEGION's `RememberAsk` does.
4. The iPhone app: done in the iPhone memory slice. `OttoPhone.kt` wires `StoredCallMemory` with file ports in `shared/ios`, and the SwiftUI app has the switch and the memory screen. The iPhone's Past calls forgets a deleted call's notes, as on Android. The car delete and Delete my data wait for the iPhone's garage and Delete my data. See [the iOS build](../ios.md#not-built-yet).
5. Checkpoint 3: sync memory and drive history. Deletes need tombstones then, which LEGION's hard delete did not have (ADR 0075, "Consequences").

## Risks

| Risk | What reduces it |
| --- | --- |
| Otto states a wrong memory as fact. | Only the user's words are kept, code gates each change, the user sees every item, and the guide calls the notes possibly out of date. |
| The facts turn slows every answer. | Hard caps, a size test, and prompt tokens for the whole facts turn against the 1,000 ms gate. |
| A broken memory file or a failed distil reads as "nothing remembered". | `Recall.Unreadable`, a set-aside copy, `Known.unread`, and an error on the screen. |
| The distil job writes after a delete. | Delete my data cancels and waits. A deleted call's distil is `Skipped`. Writes drop memories for unknown cars. |
| Old calls come back after "Forget everything". | The ledger survives it, and there is no backfill. |
| A distil spends the user's daily turns. | The distil's own turn kind and daily cap on the relay. A call over the cap is skipped. |
| Background sampling drains the battery or stalls the link. | One sweep every 30 s while the engine runs, one sampler shared with #53, and a phone check on a cheap clone. |
| A trend is a false alarm. | Five baseline drives, all three newest past the margin, warm drives only, and no unprompted mention. |
| Two people share one phone or car. | "About you" assumes one user per install. The account and vehicle model decision settles it. |

## Open decisions this touches

This page settles none of them.

- **Privacy** in [the open decisions](../open-decisions.md#decide-before-the-first-feature). The retention rule must cover memory and drive history.
- **Safety limits.** Trend margins, what Otto may say about a trend, and whether he raises one unprompted.
- **Account and vehicle model.** Whose memory "About you" holds in a household.
- **Accounts and sync at Checkpoint 3.** Where memory lives once there is a server copy, and how a new phone gets it.
- **Alerts, #53.** It shares the background sampler, and its own choices stay with it.

# Proposal: Otto's memory of past calls, telemetry history, and short facts

Status: proposal for [issue #196](https://github.com/kevinmyo-code/carwiz/issues/196), step 1. Kevin has not approved it. Nothing on this page is built. Each `[KEVIN]` marks a product choice, with the pick this page recommends and its reason.

Kevin's ruling of 2026-12-11 stands. Otto keeps short facts about the user and the open issues for each car, the user can see and delete them, and accounts and sync wait for Checkpoint 3. See [the open decisions](../open-decisions.md#decided) and [Otto's memory](../architecture.md#ottos-memory).

Each claim about LEGION cites a path in the public LEGION repository at commit `fa5ab36024bc83bb24dd704cc13430a54d6499bd` (2026-12-07). That is the commit of the clone read for this page. [The LEGION reuse notes](../legion-reuse.md) cite `d5d0cd8`, which the clone does not hold. Paths that start with `app/` are under `app/src/main/java/com/kevin/legion/` unless they say otherwise. "Not found" means a search of the clone found nothing.

## Summary

- Otto learns after the call, not during it. When a call ends and is saved, the phone sends its transcript once through the backend to the Gemini text model, which proposes a few memories from the user's own words. Code checks each proposal before it is kept.
- A memory is one of three kinds: a fact about the user, a fact about a car, or an open issue on a car. The user sees every memory and deletes any of them.
- Memories live in one JSON file on the phone, owned by `shared/voice`. Drive history lives in a second JSON file, owned by `shared/garage`.
- A call reads its memory from a copy already in memory, so recall costs no network and no file read at pickup. A bounded block of lines goes into `OttoBrief.facts`. Drive history that is not flagged stays behind a tool.
- Drive history keeps one summary per drive, not the raw samples. A trend is the last three drives against the car's own earlier drives, and Otto says it with a hedge.
- The first slice is user facts and open issues, the screen that lists and deletes them, and Delete my data. Telemetry history comes in later slices.

## What LEGION did

LEGION built memory twice. Midnight AI and early LEGION kept it on the phone. Memory v2 moved it to the "engine", LEGION's Django server (`docs/adr/0075-memory-lives-on-the-engine.md`).

### What it stored

- Midnight AI kept `companion_memories` rows per car, with a category of `car_anchored`, `driver`, or `relationship`, an importance from 1 to 10, a last-access time, and an embedding column (`headunit/app/src/main/java/com/kevin/midnightai/data/local/CompanionMemory.kt`). [The Midnight AI review](../notes/midnight-ai-review.md) found that nothing read the embedding column and that no row had an open or resolved state.
- Memory v2 keeps `member_memories` rows per person: text of up to 500 characters, a kind of fact, preference, or event, an importance, a decay class of `durable` or `episodic`, a source, and `superseded_at` (`server/member_memory/models.py`, `MemberMemory`).
- Memory v2 also saves every turn and writes a summary of each chat, of up to 1,200 characters, when the chat ends (`server/member_memory/summaries.py`, `models.py` `SUMMARY_TEXT_MAX_CHARS`).

### How it chose what to remember

- An hourly job, `consolidate_memories`, reads each finished conversation once. It asks `gemini-3.5-flash-lite` for at most 5 memories per conversation (`server/member_memory/consolidate.py`, `MAX_ITEMS`, and `server/ingest/statements.py`, `GEMINI_MODEL`).
- The model sees the person's own words, and the assistant's words only from turns that called no tool. A turn that read mail or the web is dropped whole. The guarantee is the shape of the input, not a line in the prompt (`consolidate.py`, module doc).
- The prompt asks for facts the person stated "never as your guess", and lets the model name a known memory that a new one supersedes. Code skips an exact duplicate and refuses identity and bank numbers (`consolidate.py` `PROMPT`, `server/member_memory/sensitive.py`).
- A failed call is retried, at most `MAX_ATTEMPTS`, 3, then left (`models.py`).

### How recall fit the latency budget

- Memory went into the first turn's "live context", after the cached prefix, never into the cached base instruction, because it changes with every chat (`app/memory/RecentChats.kt`, class doc).
- Each read had a bound: 1.2 s for the chat summaries (`RecentChats.WAIT_MS`), 1.5 s for the top memories (`app/memory/MemoryController.kt`, `CONTINUITY_WAIT_MS`), and the first turn waited up to 2 s for the live context (`app/service/cascade/CascadeTimings.kt`, `LIVE_CONTEXT_WAIT_MS`). The greeting needed none of it (`app/service/cascade/CascadeSession.kt`, `buildPrompt` doc).
- A session started with 3 memories (`MemoryController.kt`, `CONTINUITY_COUNT`) and a note on the last 2 chats, at most 1,600 characters (`RecentChats.kt`, `SUMMARY_COUNT`, `NOTE_MAX_CHARS`).
- Recall scored recency, importance, and word overlap, and took the top 6. Session start ranked the cached list on the phone and did not call recall, because recall would keep the same three memories on top for good (`server/member_memory/scoring.py`, `app/ai/AriaBrain.kt` near `continuity()`).

### What failed

- **The model chose what to save.** Kevin, 2026-11-25: Alfred "announced 'saved to memory' and saved things nobody asked him to." Issue #454 took the save tool away from the model. Code now reads "remember that X" off the person's words (`app/memory/RememberAsk.kt`, class doc).
- **A second door bypassed the rule.** The `remember` tool could store mail content although the turn itself was dropped (`.scratch/google-account-integration/issues/21-remember-leak.md`).
- **Deleting the raw turns removed the evidence.** The consolidator cleared each turn after it distilled it, so a figure the assistant made up left no trace (`.scratch/hands-and-senses/issues/20-it-said-142k.md`, the list under "there is no way to find out what happened").
- **Forgetting was designed, then not built.** The decay ticket found no decay function in the port (`.scratch/hands-and-senses/issues/20-memory-decay.md`). The later durable rate is "an estimate, not a measurement" (`scoring.py`).
- **Embeddings did not separate meaning.** Related pairs scored 0.662 to 0.830 and unrelated pairs 0.549 to 0.714, so no floor separates them. Embeddings stay off behind `LEGION_MEMORY_EMBEDDINGS` (`scoring.py`, `server/member_memory/embeddings.py`). The hybrid recall ticket is open (`.scratch/memory-and-vault/issues/07-hybrid-recall-embeddings.md`).
- **A failed read looked like an empty memory.** The session note turns a failed read into an empty list (`AriaBrain.kt`, `runCatching { memories.continuity() }.getOrDefault(emptyList())`, and `RecentChats.kt`, `.orEmpty()`).
- **It grew large and did not ship.** `server/member_memory/` holds 6,278 lines of Python, and `review.py` alone holds 1,461. The phone's `memory/` package holds 1,358 lines. Sprint 1 says none of the memory work "reaches Kevin until the engine is deployed" (`docs/process/sprints/sprint-01-memory.md`). The acceptance run is open (`.scratch/memory-and-vault/issues/14-acceptance-run.md`).

### Telemetry in LEGION

- `TelemetryRecorder` sampled a fixed set of values every 30 s while the engine ran, about 18 MB a year, kept 365 days, and stored latitude and longitude with each sample (`app/vehicle/TelemetryRecorder.kt`, `TICK_MS`, `RETENTION_MS`).
- `get_trend` compared the average of the first half of the raw samples in a window with the second half, once 5 samples existed (`app/vehicle/CarToolbelt.kt`, `trendSummary`, `formatTrend`). The search found no per-drive comparison and no filter for the warm-up.
- A drive ended at a 10-minute gap between samples (`app/vehicle/ObdHistory.kt`, `DRIVE_GAP_MS`). A lost link once merged two drives into one 610-minute drive (`TelemetryRecorder.kt`, class doc).
- Fuel economy was switched off after a scale bug (`MpgTrust.SHOW_MPG`, cited in `CarToolbelt.kt`).
- Open issues on a car: not found in LEGION. The closest thing is `open_loops`, commitments a person said they would do, deduplicated by their sorted content words, and tracked only after a yes (`server/open_loops/models.py`).

### Kept, changed, and dropped

| LEGION | carwiz | Why |
| --- | --- | --- |
| Distil after the conversation, at most 5 items, from the person's own words | Kept | It keeps memory work off the turn, and the #454 failure came from saving during the turn. |
| The model names a known memory that a new one supersedes, and code checks each id | Kept, and extended to resolving an open issue | Corrections and "it's fixed now" need it. |
| A code filter for numbers that must never be stored | Kept | A prompt rule alone failed in #21. |
| Bounded retries for a failed distil | Kept, 3 attempts | A failure must not retry forever or lose the call. |
| Memory after the cached prefix, never inside it | Kept | Otto's facts already ride in the first user turn. |
| A bounded wait for memory at session start | Changed to no wait | The file is read when the app starts, so a call reads a copy in memory. |
| Delete raw turns after distilling | Dropped | Past calls keep the transcript, and a memory names the call it came from. |
| The model saves during a call | Dropped | Issue #454. |
| Embeddings and scored recall with decay | Dropped | A store of about 30 items fits in the prompt whole. Embeddings did not separate meaning. |
| A server store and a nightly review | Dropped until Checkpoint 3 | It did not ship in LEGION, and accounts and sync wait for Checkpoint 3. |
| Location with each sample | Dropped | Otto needs no location, and the privacy policy says Otto stores none. |
| Raw samples kept for a year, first half against second half | Changed to one summary per drive, compared with the car's earlier drives | A half-window average mixes warm-ups, weather, and short trips. |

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
	val fromCall: Instant?

	data class AboutUser(...) : Remembered
	data class AboutCar(..., val car: CarId) : Remembered
	data class OpenIssue(..., val car: CarId, val state: IssueState) : Remembered
}

sealed interface IssueState {
	data object Open : IssueState
	data class Resolved(val at: Instant) : IssueState
}

sealed interface Recall {
	data object Loading : Recall
	data object Unreadable : Recall
	data class Known(val user: List<AboutUser>, val car: List<AboutCar>, val issues: List<OpenIssue>) : Recall
}
```

- `fromCall` is the `started` time of the `PastCall`, which already keys a call in `CallHistory.delete`. It is null for a memory that the user typed, if a later slice allows that.
- `Recall` replaces today's `Recall(facts, openIssues)`. A file that cannot be read is `Unreadable`, never an empty list, so Otto can say he cannot see his notes. This is the LEGION failure above, and the rule in [the code structure rule](../../.claude/rules/code-structure.md#do-and-do-not).
- `CarId` moves from `shared/garage` to `shared/model`, so that `shared/voice` can key a car's memories without importing `shared/garage`. `CarSnapshot` gains the car's id. The move is mechanical.
- `MemoryBook` holds the memories and a ledger of distilled calls, `Map<Instant, DistillState>`, where the state is `Pending(attempts)`, `Done`, or `Skipped`. It reads and writes one file through a `MemoryFile` port, the same shape as `PastCallsFile`. `FileText` in `androidApp` implements it.
- `MemoryRecall` implements `Memory`. It reads `MemoryBook`'s state and the selected car, and replaces `NothingRemembered` in `VendorWiring.kt`. The iPhone build keeps `NothingRemembered` in `OttoPhone.kt` until a slice wires it.

### The summariser, behind a port

```kotlin
fun interface CallDistiller {
	suspend fun distill(call: PastCall, car: CarId?, known: List<Remembered>): Distilled
}

sealed interface Distilled {
	data class Changes(val changes: List<MemoryChange>) : Distilled
	data class Failed(val reason: String) : Distilled
}

sealed interface MemoryChange {
	data class Learn(val kind: Kind, val text: String) : MemoryChange
	data class Replace(val id: MemoryId, val text: String) : MemoryChange
	data class Resolve(val id: MemoryId) : MemoryChange
}
```

- `GeminiCallDistiller` in `shared/gemini` is the adapter. It asks for JSON and parses the answer into `MemoryChange` values. No Gemini type crosses the port.
- `MemoryGate` in `shared/voice` is a pure function that checks each change before `MemoryBook` keeps it. It drops an id that was not sent, text over 140 characters, an exact duplicate, a number that looks like a card, an account, or a phone number, and anything past the caps. LEGION's review module calls this "Claude proposes, the engine decides" (`server/member_memory/review.py`, module doc).

### Drive history, in `shared/garage`

`shared/garage` owns the car's readings, and `shared/voice` reads the car only through `CarTools`.

```kotlin
data class DriveDigest(
	val car: CarId,
	val started: Instant,
	val length: Duration,
	val warm: Duration?,
	val values: Map<LivePid, ValueDigest>,
)

data class ValueDigest(val low: Double, val high: Double, val typical: Double, val samples: Int)
```

- `typical` is the median of the samples taken after the coolant first reaches 80 °C, so a cold start does not pull it down. A drive that never warms up has `warm = null`, and trends skip it.
- `DriveHistory` keeps the digests in one file through `TextFile`, as `GarageStore` does.
- `driveTrends` is a pure function from a car's digests to a list of `DriveTrend` values. `TrendRule` is a table with one row for each value: the reading, how far from the car's usual counts, and the words Otto uses. Adding a value is a new row, not a new branch.
- `GarageCarTools` maps `DriveTrend` and `DriveDigest` into types that `shared/voice` owns, as it maps the live window into `LiveWindow` today.

## Where it lives

Everything stays on the phone until Checkpoint 3.

| File | Owner | Holds | Android backup |
| --- | --- | --- | --- |
| `memory/otto-memory.json` | `MemoryBook`, `shared/voice` | Memories and the distil ledger | Left out [KEVIN] |
| `drive-history.json` | `DriveHistory`, `shared/garage` | One digest per drive per car | Backed up with the garage [KEVIN] |

- [KEVIN] Leave memories out of Android backup, as call transcripts are. Pick: leave them out, because a memory the user deleted must never come back from a backup, the reason Kevin gave for transcripts on 2026-12-12.
- [KEVIN] Back up drive history with the garage. Pick: back it up, because it is car data like the scans, which already back up.
- JSON files, not a database. A store of about 30 memories and a year of digests at about 400 bytes each fit in a file that is rewritten whole, as the garage and past calls are. A database would add a dependency for no measured need. The 2026-12-11 ruling keeps the garage as one JSON file, so drive history takes a second file and leaves the garage file as it is.
- A file that cannot be read is set aside and reported, by the same pattern as `UnreadableCallsCopy` and `SetAside`.

## How a call recalls it without slowing the pickup

Today `CallCoordinator.warmUp` calls `memory.recall()` beside the speech warm-ups, and `open()` plays the ring and the greeting without it. The first answer waits for the warm-up. So recall does not touch the pickup, but a slow recall would delay the first answer.

- The app loads `MemoryBook` when it starts, as it loads `CallHistory`. `recall()` reads a `StateFlow`, so it returns at once.
- A call that starts while the file still loads gets `Recall.Loading`. The facts say so, and the call goes on.
- The recall is a snapshot at call start. Nothing written during the call changes it.

What goes where:

| Item | Where | Bound |
| --- | --- | --- |
| Facts about the user | `OttoBrief.facts` | 8 newest |
| Facts about the selected car | `OttoBrief.facts` | 5 newest |
| The selected car's open issues | `OttoBrief.facts` | 3 newest |
| Flagged drive trends for the selected car | `OttoBrief.facts` | 2 |
| Past drives and past readings | A tool, `read_drive_history` | 10 drives an answer |
| Other cars' memories, past call text | Not sent | |

- Each line is at most 140 characters, so the memory block is at most about 2,500 characters. A test fails when the block passes that cap. The app does not log prompt tokens today. Gemini's answer reports a prompt token count (general knowledge, not checked here), so the first slice logs it on each `gemini_call` line, and a phone check compares turns before and after.
- `OttoBrief` gains a short guide. These notes come from earlier calls, in the user's words, and may be out of date. Check an open issue against the fresh scan. Ask about at most one open issue in a call. Never say you remember something that is not listed.
- [KEVIN] When Otto follows up on an open issue. Pick: in his first answer, when the user's question does not already cover it, and never in the fixed opening. The opening is a fixed line that costs no model request, and a setup question already takes that place.
- [KEVIN] A spoken follow-up line, written by the summariser after the call and spoken by the opening, such as "How's that vibration doing?" Pick: not now, try it in a later slice. It adds no time at pickup, but it competes with the setup question and `SpokenGreetings`.

## How memories are written

1. A call ends, and `CallHistory.keep` returns `Saved`. `MemoryBook` marks the call `Pending`.
2. When no call runs, the distil job reads the call, the car it was about, and the memories that the summariser needs. Those are the user facts and that car's facts and issues.
3. `CallDistiller` sends them through the backend relay to `gemini-3.5-flash-lite`, the model that answers Otto's turns. The answer comes back as changes.
4. `MemoryGate` checks each change. `MemoryBook` applies them, marks the call `Done`, and writes the file.

Triggers and limits:

- The job runs after each saved call and when the app starts, for any call still `Pending`. It never runs during a call, so it never competes with a turn, as LEGION's consolidator checked `ConversationState.isBusy`.
- A call with fewer than 2 lines from the user is `Skipped`.
- A failure, a timeout of 20 s, or an answer that cannot be read leaves the call `Pending`. After 3 attempts it is `Skipped` and logged by reason, with no words.
- The ledger keys on the call's `started` time, so a second run of the same call does nothing. A killed app resumes the job on the next start.

What the summariser may keep:

- Only what the user said. Otto's lines go in as context, marked as Otto's. The prompt says so, and an eval set of about 20 written transcripts checks it on the real model before each prompt change. The set lives in `tools/` and runs by hand, because CI does not call Gemini.
- Car topics only: the user's car habits, what was fixed or replaced, what to watch, and symptoms. Never health, other people, or places.
- [KEVIN] The three kinds: facts about the user, facts about a car, and open issues on a car. Pick: all three, because the issue asks for "what was fixed, what to watch", and the 2026-12-11 ruling names only user facts and open issues.
- [KEVIN] Who decides what to remember. Pick: only the summariser after the call, from the user's own words. No tool saves during a call, because LEGION's model saved what nobody asked for (#454).

Dedupe, expiry, and correction:

- The summariser sees the known memories with their ids, and replaces one rather than adding a near copy. Code drops an exact duplicate.
- [KEVIN] Caps on the store: 30 facts about the user, and 20 memories for each car. Pick these caps. At a cap, the oldest memory of that kind goes, because a small store needs no scoring.
- [KEVIN] When an open issue closes. Pick: when the user says it is fixed or gone, the summariser resolves it. An issue with no mention for 90 days also closes. A closed issue shows as closed for 30 days, then goes. This keeps the list short without the user tending it.
- The user corrects a memory by deleting it, or by telling Otto in a call. The next distil replaces it. Editing text on the screen is not in the plan.
- Deleting a car deletes its memories and its drive history. A memory for a car that no longer exists is dropped when it is written.

## Telemetry history

Today `LiveRecorder` samples only while a call runs and keeps the last 5 minutes. Hanging up clears it, so nothing about past drives survives.

- [KEVIN] Sample outside calls. Pick: yes, while the adapter link is up in the background and the engine runs, because "the last three drives" needs drives that had no call. Kevin ruled on 2026-12-11 that the link stays on in the background so Otto can alert the driver. The alerts, #53, need the same background reads, so both share one sampler.
- [KEVIN] The cadence. Pick: one sweep every 30 s, as LEGION used. That is enough for a drive summary, and it leaves the link to scans, calls, and alerts.
- Sampled values: coolant temperature, control module voltage, the long-term fuel trims for both banks, intake air temperature, engine load, engine speed, and vehicle speed. All are rows in `LivePid`. Fuel economy is left out, after LEGION's scale bug.
- A drive starts when the engine speed is above zero. It ends when the car stops answering for 2 minutes or the link has been lost for 2 minutes. That avoids LEGION's merged 610-minute drive. A drive shorter than 5 minutes is kept and never used for a trend.
- During a call, the call's 1-second samples feed the same digest.
- [KEVIN] Retention. Pick: keep one digest per drive for 1 year, and keep no raw samples. A year matches the call transcripts, and digests are enough for every question in the issue.

How a trend is computed:

- The baseline is the median `typical` value of the car's last 20 warm drives before the three newest. A trend needs at least 5 baseline drives.
- A trend is flagged when all three newest warm drives sit past the baseline by the rule's margin. The proposed margins are 5 °C for coolant, 0.3 V for voltage, and 5 points for a fuel trim.
- Each flag carries the intake air temperature of those drives against the baseline, so Otto can say when hot weather may explain it.

How Otto says it:

- One hedge, then what to watch. For example: "Your coolant ran about 6 degrees hotter than usual on your last three drives. Hot weather or a heavy load can do that, so it's worth keeping an eye on." The units follow the phone's region.
- Otto never says a trend proves a fault, and he gives a number only when it helps.
- [KEVIN] Whether Otto raises a trend on his own. Pick: only when the user asks about the car or the system that the trend concerns, until the safety limits decision says what Otto warns about. A flagged trend that Otto keeps raising would sound like an alarm.

## Privacy and Delete my data

What leaves the phone:

- After each call, the transcript of that call, the car's name and details, and the memories sent for dedupe go once more through the backend to Gemini. The backend logs no words, as it does for turns today. It keeps nothing.
- Drive digests never leave the phone on their own. A flagged trend or a tool answer reaches Gemini inside a call, like the car's other facts.
- No location is sampled or stored.

[KEVIN] Memory and "Help improve Otto". Pick: memory works when the switch is off, and Otto adds no memory switch. Memory serves the user's own calls and is not training. The product brief says "Defaults, not settings", and the user can still delete each memory.

[KEVIN] Summariser requests and the daily turn limit. Pick: in the first slice, each distil counts as one voice turn under its own `X-Otto-Turn`, the call id with `-memory`, so the backend needs no change. A later slice adds a relay leg with its own daily cap that does not count as a turn.

What [the draft privacy policy](../privacy-policy.md) must say before memory ships:

- Remove "It does not remember facts about you between calls."
- Under "What Otto keeps on your phone", add a row for Otto's memory and a row for drive history.
- Under "What leaves your phone", add the transcript that goes to Gemini after each call to write memories, and say that the server keeps nothing.
- Under "How long Otto keeps your data", add the caps, the 90-day close for an open issue, and 1 year for drive history.
- Under "Backup and a new phone", say that memory stays out of backup and drive history goes with the garage.
- Under "Delete my data", add memory and drive history to step 2.

Delete my data and the other deletes:

- `SavedPhoneData` gains two steps, "Otto's memory" and "drive history". Each step fails loudly, as the others do.
- Delete my data cancels a distil that is running and waits for it to stop, so the job cannot write memories back. It already waits for a scan for the same reason.
- [KEVIN] Deleting a call. Pick: deleting a call also deletes the memories learned only from that call, because a user who deletes a call expects Otto to forget it. "Delete all calls" deletes every memory that came from a call.
- The "What Otto remembers" screen lists the memories under "About you" and under each car, with a delete on each item and a "Forget everything" button that asks first. [KEVIN] Where it opens. Pick: from Settings, beside Delete my data, because Settings already holds "deleting history" in the product brief.

## The first slice

The slice runs end to end on Android, through a call, the summariser, the file, the next call, and the screen.

1. `Recall` becomes the sealed type above. `OttoBrief.facts` and the Gemini request read it. The tests keep the facts for `Recall.Known` with no items identical to today's output.
2. `CarId` moves to `shared/model`, and `CarSnapshot` carries it.
3. `MemoryBook`, `MemoryFile`, `MemoryGate`, and `MemoryRecall` in `shared/voice`, with facts about the user and open issues only. `FakeMemory` already exists in `commonTest`.
4. `CallDistiller` and the distil job, triggered by a saved call and by app start. `GeminiCallDistiller` in `shared/gemini`, through the existing relay leg.
5. `VendorWiring.kt` wires `MemoryRecall` in place of `NothingRemembered`. A demo build keeps the stand-in.
6. The "What Otto remembers" screen, with delete and "Forget everything".
7. The Delete my data step, the delete-car step, and the backup rule. `PastCallsBackupTest` gains the memory folder.
8. The privacy policy changes for memory.

A phone check proves it. Start a call, say "My car shakes above 60 on the highway", and hang up. Within a minute, "What Otto remembers" lists the open issue under that car. Start a second call and ask something else. Otto asks how the shaking is. Delete the issue, start a third call, and Otto does not mention it.

## Later slices

1. Facts about a car, resolving and replacing memories, and deleting a call's memories with the call.
2. Call-window digests. Each call's 5 minutes of samples become a digest at hang-up, so Otto can answer "what was the voltage last time we talked?" This needs no background work.
3. The background sampler, shared with #53, drive digests, `driveTrends`, the trend lines in the facts, and `read_drive_history`. This adds an eleventh tool, so measure prompt tokens.
4. "Remember that" and "forget that" in a call, read off the user's words in code, as LEGION's `RememberAsk` does. A tool never saves on the model's say.
5. A relay leg for the summariser that does not count as a turn.
6. The iPhone app. Wire `MemoryRecall` in `OttoPhone.kt`, and add a file port in `shared/ios`.
7. Checkpoint 3: sync memories and drive history with accounts. Deletes need tombstones then, which LEGION's hard delete did not have (ADR 0075, "Consequences").

## Risks

| Risk | What reduces it |
| --- | --- |
| Otto states a wrong memory as fact. | Only the user's words are kept, code gates each change, the user sees every item, and the guide calls the notes possibly out of date. The eval set catches a prompt change that keeps Otto's own words. |
| The facts block slows every turn. | Hard caps, a size test, and a phone check of prompt tokens per turn against the 1,000 ms gate. The CI speed check uses fakes and cannot see token growth. |
| A broken memory file reads as "nothing remembered". | `Recall.Unreadable`, a set-aside copy, and an error on the screen. |
| The distil job writes after a delete. | Delete my data cancels and waits. Writes drop memories for unknown cars. The ledger makes reruns do nothing. |
| A distil spends the user's daily turns. | One turn a call at most, and a later uncounted leg. |
| Background sampling drains the battery or stalls the link. | One sweep every 30 s only while the engine runs, one sampler shared with #53, and a phone check on a cheap clone. |
| A trend is a false alarm. | Five baseline drives, all three newest drives past the margin, warm drives only, intake air temperature as context, one hedge, and no unprompted mention. |
| Two people share one phone or car. | "About you" assumes one user per install. The account and vehicle model decision settles it. |

## Open decisions this touches

This page settles none of them.

- **Privacy** in [the open decisions](../open-decisions.md#decide-before-the-first-feature). The data retention rule must cover memory and drive history.
- **Safety limits.** What Otto may say about a trend, and whether he raises one unprompted.
- **Account and vehicle model.** Whose memory "About you" holds in a household.
- **Accounts and sync at Checkpoint 3.** Where memory lives once there is a server copy, and how deletes reach it.
- **Alerts, #53.** It shares the background sampler, and its own choices stay with it.

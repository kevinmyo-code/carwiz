# Eval cases from real calls

These tools turn the call transcripts that users upload under **Help improve Otto** into sim cases, and run the cases on one build or on two builds side by side. They are step E3 of [the eval set plan](../../docs/proposals/eval-set.md#e3-turn-uploads-into-private-cases-and-run-them). `score.py` prints Otto's diagnosis score from the repair cases that phones upload, step E6. `export_repairs.py` writes the same cases as a dataset.

The cases live in the private repository `kevinmyo-code/otto-evals`, in its `cases` folder. This repository is public, so never commit an upload, a draft, or a case here. `pull.py`, `draft_case.py`, and `export_repairs.py` refuse a folder inside this repository.

## Pull the uploads

Run `pull.py` on the laptop. It reads `OTTO_BACKEND_URL` and `FEEDBACK_READ_KEY` from `local.properties`, as `tools/feedback/read_feedback.py` does.

```
python tools/evals/pull.py                       # the last 30 days, to ../otto-evals-uploads
python tools/evals/pull.py --since 2026-12-01T00:00:00Z --out ~/otto-uploads
python tools/evals/pull.py --call 412            # only that call, whenever it was uploaded
```

It saves each upload as `<id>.json` and skips an id that the folder already holds. It prints each upload's id, upload time, and turn count. It never prints a turn, a tool answer, a log line, or the key, so its output is safe to paste.

The [privacy policy](../../docs/privacy-policy.md#call-transcripts-and-help-improve-otto) says that a copy of a call stays on the developer's computer for at most 7 days. Each run first deletes the uploads that it saved more than 7 days ago, and fetches again the ones that the server still keeps. So a call that its user deleted goes too. Run it again or delete the folder within 7 days.

## Draft a case

```
python tools/evals/draft_case.py ../otto-evals-uploads/412.json --name lean_at_idle --out ../otto-evals/cases
```

It writes `lean_at_idle.json`, a scenario in [the sims format](../sims/README.md#add-a-scenario), and `lean_at_idle.notes.md` beside it. The sims runner reads only `.json` files, so the notes file can stay in the cases folder. Without `--name`, the name comes from the car and its first code, such as `draft_ford_focus_p0171`.

- The upload's car becomes the saved car in `garage` and the simulated car in `car`, with the upload's codes stored. The adapter is `connected` when the car was scanned and `plugged_in` when it never was.
- Each typed or spoken user turn becomes a turn. Its `expect.tool_called` lists the tools that answered before the user spoke again. A photo turn is left out, and the notes say so.
- The rules in `REWRITES` rewrite every user turn and every tool answer. They replace a VIN, a phone number, an email, a street address with a capitalized street name, a ZIP code after a state, after "zip", or with four extra digits, and a date. A name that the user gave with "my name is", "this is", or "call me" is replaced everywhere it appears. The car, the codes, and the readings stay.
- No upload id, install id, call id, or call time reaches either file.
- An upload with no car was sent before the car snapshot, so it cannot be drafted.

### Start from a wrong guess

The best case is a call whose right answer is known. The [control center](../../docs/control-center.md) lists the guesses that a repair proved wrong, and **Read call 412** names the upload `412.json`.

1. Pull that call: `python tools/evals/pull.py --call 412`.
2. [Draft the case](#draft-a-case) from the file.
3. Add a `reply_matches` for the repair that worked. For a repair that did not work, add a `reply_not_matches` for it.

## Review the draft

Work through the notes file's to-do list before you commit a case.

1. Add `reply_matches` or `reply_not_matches` to each turn for what Otto should say.
2. Add `freeze_frame`, `live`, and `odometer_km` to `car` from the tool answers that the notes list.
3. Add `after` checks for what the garage should hold when the call ends.
4. Read each turn for a name, a place, or another personal detail that the rules missed, and reword it.
5. Commit the case to the `cases` folder of otto-evals.

## Run the cases

Every run below bills the owner's Anthropic key. Ask Kevin first, with the estimated cost. Never run them for each pull request. See [ask before any paid run](../../docs/cloud-agents.md#ask-before-any-paid-run).

| Run | Estimated cost |
| --- | --- |
| One 10-turn case, once | about $0.003 |
| 40 cases, once each | about $0.06 to $0.13 |
| An A/B over 40 cases at 3 runs a side | about $0.40 to $0.65 |

The costs are for Claude Haiku 5.5, at an eighth of what Claude Haiku 4.5 cost. A 10-turn case measured $0.02 there.

Run the cases once on this checkout with the sims task. A relative folder is read from the repository root.

```
./gradlew :androidApp:simulateCalls -Potto.confirmSpend -Potto.sims.dir=../otto-evals/cases
```

## Compare two builds

Check out the build to compare against in a second folder, such as a worktree of `dev`. Both checkouts need the `otto.sims.dir` property, so both must hold this change. A checkout from before 2026-12-23 runs Claude Haiku 4.5 on the Bedrock key, so an A/B against one compares two models, not only two builds.

```
git worktree add ../otto-old dev
python tools/evals/ab.py --old ../otto-old --new . --cases ../otto-evals/cases --confirm-spend
python tools/evals/ab.py --old ../otto-old --new . --cases ../otto-evals/cases --runs 5 --only lean_at_idle --confirm-spend
```

`ab.py` runs the sims task once in each checkout for each run, and swaps which checkout goes first on each run. After each Gradle run it reads every case's result from `build/sims/<case>-1.json` in that checkout. It prints each case's pass counts on both sides, their difference, and the z of the model gates' A/B. A z at or below -1.96 means the new build is clearly worse, and at or above 1.96 clearly better. It exits 1 when the new build is clearly worse on any case.

## Score the diagnoses

Under **Help improve Otto**, the phone uploads each of Otto's diagnoses as a case: the car without its VIN, the codes or the symptom, Otto's ranked repair kinds, the repair, and whether it worked. See [diagnosis outcomes](../../backend/README.md#diagnosis-outcomes). `score.py` reads the cases that allow `score_by_code`, from [`GET /repair_cases`](../../backend/README.md#read-the-repair-cases), with the same `local.properties` settings as `pull.py`. It spends nothing.

```
python tools/evals/score.py                       # the cases sent or changed in the last 30 days
python tools/evals/score.py --days 365            # every case that the backend keeps
python tools/evals/score.py --since 2026-12-01T00:00:00Z
python tools/evals/score.py --days 365 --save ../cases.json
python tools/evals/score.py --file ../cases.json  # a saved list of cases, with no request
```

`--save` writes the cases that it read as a JSON list, which `--file` reads back. It refuses a path inside this repository, because the repository is public. Delete the file within 7 days.

It prints one row for each problem, then `all`. A problem is a code family, the first three characters of a code, or the symptom of a case with no codes.

```
problem  first guess    top three
P01         1/5  20%     3/4  75%
P03         0/1   0%     1/1 100%
P04         1/1 100%     1/1 100%
leak        1/1 100%     1/1 100%
all         3/7  43%     5/6  83%
```

- Each cell shows right over decided, then the rate. [The scoring rule](../../backend/README.md#the-scoring-rule) says when a case is right, wrong, or undecided. The backend's `/admin` page uses the same rule on the same cases, so both show the same score over `--days 365`.
- Only `gold` and `silver` results count. See [the grades](../../backend/README.md#the-grades).
- Open and fixed cases are left out, because nothing has proved their repair yet. The heading counts them, and the `bronze` and `set_aside` results.
- A case whose codes span two families, such as P0301 and P0171, counts in both rows and once in `all`.
- [Robots](../../backend/README.md#robots) are left out, and a diagnosis that two phones sent counts once.
- The table above is the self-test's invented data. The friends beta logs few fixes, so expect months before a problem's counts mean anything.

`score_cases.json` lists invented cases with their expected verdicts. The self-test and the backend's tests both run it, so a change to the rule in one language fails the other.

## Export the repair cases

`export_repairs.py` writes the cases that allow one use as a dataset, for a spreadsheet or a script. It uses the same `local.properties` settings as `pull.py` and spends nothing.

```
python tools/evals/export_repairs.py                      # the cases that allow learn_repairs, to ../otto-repairs
python tools/evals/export_repairs.py --use score_by_car --out ~/otto-repairs
```

| File | What it holds |
| --- | --- |
| `repairs.csv` | One row for each case. |
| `readings.csv` | One row for each engine reading of a case, from before or after the repair, with its unit. |
| `fields.csv` | One row for each column of the two files: its type, its unit, what it means, and what a blank means. |
| `README.md` | What the files hold, how many cases were left out, the wordings of the privacy policy, the grades, and the limits. |

- A case is in the files only if [its owner agreed to that use](../../backend/README.md#what-a-case-may-be-used-for). A use that no wording of the policy allows gives files with only their headers.
- Each run rewrites all four files, so a case that somebody deleted is gone after the next run. Run it again or delete the folder within 7 days. `README.md` names the day.
- A run that fails while it reads leaves the old files as they were. A run that fails while it replaces them says so, and some of them may then be new. Close any program that has one open, such as Excel, and run it again.
- Never share the files or commit them. A rare car can point to one person.
- The units come from `LivePid.kt` in `shared/obd`. A reading that it does not list gets a blank unit and a warning.
- It prints counts and the folder, and never a case or the key, so its output is safe to paste.

`repair_cases_answer.json` holds one invented answer of the backend. The self-test exports it, and a backend test compares the real route with it, so a change on one side fails the other.

## See where each reply's delay goes

`reply_latency.py` splits every spoken turn of the uploads into the stages between the user's last word and the first audio of Otto's answer. It prints one line for each turn, then the medians. It spends nothing and sends no request.

```
python tools/evals/reply_latency.py ../otto-evals-uploads --since 2026-12-21T00:00:00Z
python tools/evals/reply_latency.py ../otto-evals-uploads/124.json --timeline
```

- The five stages add up to `audio`, the time until the user hears the first audio of the answer. When the answer waits for a quick sound to end, `voice` includes that wait. The script's help says what each stage covers.
- `ack` is the time to the short clip that plays while the answer is on its way. The summary counts the turns whose first sound came in under 800 ms, and separately the turns whose answer did.
- `behind` shows how far the phone was behind the microphone when it ended the turn. Up to about 50 ms is normal. `-` marks a call from before the app logged that. All times since the last word in such a call leave it out, so they are too short.
- `cached` shows the prompt tokens that the model read from its cache, and the whole prompt. `cached=0` means that the turn found no cached prompt, which costs more and takes about 0.05 s longer.
- `connection` is the part of the model request that the model's service did not count as its own, so the phone's connection took it. It shows `-` for a call whose app did not log `server_ms` yet.
- `silence_cut` is the silence that Otto's voice started with and that the app left out, so `audio` is the first word. Right behind a quick sound the app cuts less, and the rest of the silence still plays first. `-` means that nothing was cut. The first word then came about 0.1 s after `audio`, as in every call from before the app logged this.
- `by=stand_in` marks an answer from the stand-in, Claude Haiku 4.5 on Bedrock, because Claude Haiku 5.5 was away. The summary counts these answers. When the turn's first request got no answer, `model` counts from that request, so it holds the wait for the stand-in.
- `ahead` names the look-ups that the app ran before it asked the model. `tools` names the look-ups that the model asked for before Otto spoke, which cost a second model request.
- `let_go` marks a turn that nothing answered, such as a "yeah" that Otto talked through. `nod_waited` marks a "yeah" that he answered once his sentence was over, and gives the wait. A turn can show both. Neither counts in the medians, because its first audio is not a reply time. A question loses its reply time too when the user says "okay" before Otto answers it.
- `--timeline` prints every timing line of a call instead.

It prints the upload's id, numbers, and wire words. It never prints a turn, a tool argument, or an error's text, so its output is safe to paste.

## Replay a call's timing

`replay_fixture.py` turns one upload's voice log into a fixture that `CallReplayTest` in `shared/voice` replays through the real call coordinator on every pull request. It spends nothing. The test plays the recorded turn starts, barge-ins, pauses, turn ends, and the arrival of words, with a scripted model that writes each reply at its recorded pace and a scripted speaker. It fails on four anomalies: Otto's audio after a barge-in before the turn settles, a user turn with words that is never answered, two answers to one turn, and a call stuck thinking or speaking at its end.

```
python tools/evals/replay_fixture.py ../otto-evals-uploads/124.json --name barge_in_while_writing
```

It writes `shared/voice/src/commonTest/kotlin/app/otto/voice/BargeInWhileWritingCall.kt`. Add the new value to `CallReplayTest`. Only the line kinds and keys in its `KEPT` table reach the fixture, and a value survives only as a number or a lowercase wire word. So a fixture holds no words, tool arguments, ids, URLs, or call times, and it can live in this public repository. Name a fixture after what the call shows, never after its upload id.

The replay's text-to-speech writes audio at 12 ms per character. Kevin's calls of 2026-12-21 bound it between 7 and 15 ms: one reply of 644 characters was still being voiced 4.5 s after its first text, and one of 328 characters was done 5.1 s after. A playing speaker takes 65 ms per character.

## Test

The self-tests use invented uploads and outcomes, a fake backend on this machine, and a fake Gradle. They spend nothing and run in CI.

```
python tools/evals/pull_selftest.py
python tools/evals/draft_case_selftest.py
python tools/evals/replay_fixture_selftest.py
python tools/evals/reply_latency_selftest.py
python tools/evals/ab_selftest.py
python tools/evals/score_selftest.py
python tools/evals/export_repairs_selftest.py
```

# Eval cases from real calls

These tools turn the call transcripts that users upload under **Help improve Otto** into sim cases, and run the cases on one build or on two builds side by side. They are step E3 of [the eval set plan](../../docs/proposals/eval-set.md#e3-turn-uploads-into-private-cases-and-run-them).

The cases live in the private repository `kevinmyo-code/otto-evals`, in its `cases` folder. This repository is public, so never commit an upload, a draft, or a case here. `pull.py` and `draft_case.py` refuse a folder inside this repository.

## Pull the uploads

Run `pull.py` on the laptop. It reads `OTTO_BACKEND_URL` and `FEEDBACK_READ_KEY` from `local.properties`, as `tools/feedback/read_feedback.py` does.

```
python tools/evals/pull.py                       # the last 30 days, to ../otto-evals-uploads
python tools/evals/pull.py --since 2026-12-01T00:00:00Z --out ~/otto-uploads
```

It saves each upload as `<id>.json` and skips an id that the folder already holds. It prints each upload's id, upload time, and turn count. It never prints a turn, a tool answer, a log line, or the key, so its output is safe to paste.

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

## Review the draft

Work through the notes file's to-do list before you commit a case.

1. Add `reply_matches` or `reply_not_matches` to each turn for what Otto should say.
2. Add `freeze_frame`, `live`, and `odometer_km` to `car` from the tool answers that the notes list.
3. Add `after` checks for what the garage should hold when the call ends.
4. Read each turn for a name, a place, or another personal detail that the rules missed, and reword it.
5. Commit the case to the `cases` folder of otto-evals.

## Run the cases

Every run below bills the owner's Bedrock key. Ask Kevin first, with the estimated cost. Never run them for each pull request. See [ask before any paid run](../../docs/cloud-agents.md#ask-before-any-paid-run).

| Run | Estimated cost |
| --- | --- |
| One 10-turn case, once | about $0.02, measured |
| 40 cases, once each | about $0.50 to $1 |
| An A/B over 40 cases at 3 runs a side | about $3 to $5 |

Run the cases once on this checkout with the sims task. A relative folder is read from the repository root.

```
./gradlew :androidApp:simulateCalls -Potto.confirmSpend -Potto.sims.dir=../otto-evals/cases
```

## Compare two builds

Check out the build to compare against in a second folder, such as a worktree of `dev`. Both checkouts need the `otto.sims.dir` property, so both must hold this change.

```
git worktree add ../otto-old dev
python tools/evals/ab.py --old ../otto-old --new . --cases ../otto-evals/cases --confirm-spend
python tools/evals/ab.py --old ../otto-old --new . --cases ../otto-evals/cases --runs 5 --only lean_at_idle --confirm-spend
```

`ab.py` runs the sims task once in each checkout for each run, and swaps which checkout goes first on each run. After each Gradle run it reads every case's result from `build/sims/<case>-1.json` in that checkout. It prints each case's pass counts on both sides, their difference, and the z of the model gates' A/B. A z at or below -1.96 means the new build is clearly worse, and at or above 1.96 clearly better. It exits 1 when the new build is clearly worse on any case.

## Test

The self-tests use invented uploads, a fake backend on this machine, and a fake Gradle. They spend nothing and run in CI.

```
python tools/evals/pull_selftest.py
python tools/evals/draft_case_selftest.py
python tools/evals/ab_selftest.py
```

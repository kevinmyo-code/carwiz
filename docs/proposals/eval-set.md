# Proposal: Otto's own eval set and diagnosis scoring

Kevin agreed on 2026-12-19 to two ideas for Otto. The first idea keeps real call transcripts, with the user's consent, as Otto's own evaluation set, so that a change can be shown to make Otto better or worse. The second idea uses the logbook as an answer key: when a user logs the real fix, Otto scores how often his diagnosis guessed right. This page is the plan for both. Nothing here is built. On 2026-12-19 Kevin approved every recommendation in [the picks](#picks-for-kevin) and asked to start with E1 and E2.

## What changes

- Real calls become test cases that a laptop replays against Otto's real brain, Claude Haiku 4.5 on Bedrock, over the simulated car. A change to the brief, a tool, or the model runs on the same cases before and after, and the runner says whether the change is clearly better, clearly worse, or inside the noise.
- Each diagnosis that Otto gives is saved on the car as a ranked list of repair kinds. When the user logs a fix, Otto links the entry to the open diagnosis. A code that does not come back after the fix confirms it.
- The server counts how often Otto's top guess and his top three guesses matched the confirmed fix, by code family. That count is Otto's diagnosis score, and it is the data that would make fine-tuning worth it later.

## What exists today

- With **Help improve Otto** on, which is the default, each phone uploads the call's text turns, the names of the tools that ran, and a log with timings, tool arguments, and errors. The upload holds no tool answers and no car. The [privacy policy](../privacy-policy.md#call-transcripts-and-help-improve-otto) already lists "to check the quality of Otto's answers" as a use, and the server keeps each upload for 1 year. Only the laptop holds the read key.
- The [call simulations](../../tools/sims/README.md) run a typed call over a simulated car and the app's real garage and tools, and check replies, tool calls, and the saved garage. Their scenario format already fits an eval case. They run on Gemini, and so do the [model gates](../../tools/gates/README.md). Calls stopped using Gemini on 2026-12-18.
- The code playbooks rank causes as free text in `CodePlaybook.causes`.
- PR 487 adds free-text logbook entries. It is open.
- `CodeClearRecord` already saves the codes that came back after a clear.

## What is missing

1. A score from the sims or the gates measures Gemini, not the model that answers calls.
2. An upload cannot be replayed. It has no car, no codes, no freeze frame, no live values, and no tool answers.
3. Real calls cannot live in this repository, because it is public.
4. A diagnosis is not saved in a shape that can be graded. Causes and fixes are both free text, so "did Otto guess right" has no exact answer.

## Picks for Kevin

| Pick | Decision | Why |
| --- | --- | --- |
| Where real cases live | A new private repository, `kevinmyo-code/otto-evals` | It has history and review, and a cloud thread can read it after `add_repo`. An S3 bucket or a backend table needs new access for every thread. |
| What a case holds | A rewritten case, not a copy. The case author keeps the car, the codes, the readings, and what the user asked. It rewrites the user's words and drops the install id, the call id, names, and places. | A rewritten case holds no personal data, so **Delete my uploaded transcripts** does not need to chase it. |
| Car snapshot in uploads | Add the car's year, make, model, and engine, plus each tool's answer, to the upload. No VIN and no location. | Without it a call cannot be replayed on the right car. The privacy policy must name the new fields. |
| Consent | Keep **Help improve Otto** as the consent. Change its subtitle to say that calls help test Otto's answers. | The policy already names quality checks. An opt-in switch would leave the set nearly empty in the friends beta. |
| How a diagnosis is saved | A short Haiku extract after each call, which moves the Gemini memory distil to Haiku in the same step | No tool declaration changes, so the gates do not shift. The distil must leave Gemini anyway. |
| How a fix is linked | When a logbook entry arrives while a diagnosis is open, Otto asks one question, such as "Was that for the P0171?". The hand entry sheet gets a "For which problem" picker. | Matching free text to a cause by guesswork would make the score untrustworthy. |
| Outcome upload | Send the diagnosis, the fix, and whether the code came back, under **Help improve Otto** | The score needs every phone's outcomes in one place. |

## Pull requests in landing order

E1 and E2 branch from `dev` and do not depend on each other. E3 waits for E1 and E2. E4 branches from `dev`. E5 waits for E4 and PR 487. E6 waits for E5. E2, E4, E5, and E6 change both apps, so each ships with its iPhone partner in the same pull request or names it.

| PR | Change | Files | Waits for |
| --- | --- | --- | --- |
| E1 | Run the sims and the gates on Haiku on Bedrock | `androidApp/src/test/.../sims/SimulateCalls.kt`, `tools/gates/`, `tools/bench/voice_ab/prices.py` | none |
| E2 | Add the car snapshot to uploads | `backend/` form and migration, `shared/backend`, `shared/voice` upload, `docs/privacy-policy.md`, both apps' settings text | none |
| E3 | Turn uploads into private cases and run them | `tools/evals/`, `tools/sims/README.md`, sims runner flag for a case folder | E1, E2 |
| E4 | Save a ranked diagnosis on the car | `shared/model` `RepairKind` table, `shared/garage` diagnosis record, `shared/garage/.../playbook/` causes, `shared/bedrock` extract | none |
| E5 | Link a logged fix to the open diagnosis | `shared/voice` log answer, both apps' logbook sheet, `shared/garage` | E4, PR 487 |
| E6 | Upload outcomes and score them | `backend/` outcomes endpoint, `shared/backend`, `tools/evals/score.py`, `docs/privacy-policy.md` | E5 |

### E1: run the sims and the gates on Haiku

- [ ] Waits for nothing.
- [ ] Edits `SimulateCalls.kt` to build `BedrockLanguageModel` over the app's `OkHttpConverseStream`, with the key from `local.properties`. Edits the gate runner to send the dumped request to Bedrock ConverseStream.
- [ ] Result: `./gradlew :androidApp:simulateCalls -Potto.confirmSpend` talks to Haiku, and the report names the model.
- [ ] Unit: `SimWorldTest` still passes with the scripted model.
- [ ] Live: one approved run of the 34 scenarios at 3 runs. Pass when each scenario meets its `min_passes`, or when each failure has an issue.
- [ ] Cost: about $1 to $2. The basis is the measured ~$0.02 for a 10-turn call, and most scenarios have 1 to 3 turns.

### E2: add the car snapshot to uploads

- [ ] Waits for nothing.
- [ ] Adds `car` (year, make, model, engine liters, fuel) and, for each tool call in the log, its answer, capped like the log lines. `CallTranscriptForm` rejects a VIN in the new fields, as it does in turns.
- [ ] Result: an upload from a call with a code holds the code, the freeze frame, and the live values that Otto read.
- [ ] Unit: backend form tests for the new fields and the VIN check. A `shared/voice` test that the upload carries the tool answers.
- [ ] Live: one call on Kevin's phone. Pass when the laptop read of that call shows the car and the tool answers.
- [ ] The privacy policy names the new fields before the release that sends them.

### E3: turn uploads into private cases and run them

- [ ] Waits for E1 and E2.
- [ ] Adds `tools/evals/pull.py`, which runs on the laptop with the read key and writes uploads to a local folder outside the repository. It never prints turns, so it is safe near CI logs.
- [ ] Adds `tools/evals/draft_case.py`, which turns one upload into a draft scenario in the sims format, with the rewrite rules above. A person or an agent reviews each draft and adds the `expect` and `after` checks.
- [ ] Adds `-Potto.sims.dir=<folder>` so the sims runner reads cases from the private repository checkout.
- [ ] Adds an A/B mode that runs the same cases on two builds, alternating order, and reports the pass-rate gap with the same z test as the gates.
- [ ] Result: `simulateCalls -Potto.sims.dir=../otto-evals/cases` runs the real-call cases.
- [ ] Unit: self-tests for the rewrite rules, including a VIN, a phone number, and a street address in a user turn.
- [ ] Live: draft 10 cases from real uploads, run them once. Pass when every case runs to its end.
- [ ] Cost: about $3 to $5 for an A/B over 40 cases at 3 runs a side.

### E4: save a ranked diagnosis on the car

- [x] Waits for nothing.
- [x] Adds a `RepairKind` table, such as front oxygen sensor, vacuum leak, MAF sensor, spark plugs, ignition coil, thermostat, catalyst, and purge valve. Each playbook cause names its kind. The table is in `shared/model`, because `shared/voice`, `shared/bedrock`, and `shared/garage` all use it.
- [x] After each call with a code, a Haiku extract returns the codes Otto discussed and the kinds he ranked, in his order. The garage saves it as an open diagnosis with the call's date and mileage. The extract is the `diagnosis` field of the memory distil's answer, which PR 515 moved to Haiku, so it adds no request.
- [ ] Result: after a P0171 call, the Car screen data holds an open diagnosis with ranked kinds.
- [x] Unit: the extract parser against fixed answers. A garage test that a diagnosis saves and reloads.
- [ ] Live: two calls on Kevin's phone with a code. Pass when each saves a diagnosis that matches what Otto said.
- [ ] Cost: no extra request. The diagnosis adds about 550 input tokens to the distil's prompt and schema, and about 40 output tokens to its answer, so about $0.0008 a call. This is an estimate from the characters added, at the prices in `tools/gates/prices.py`.

### E5: link a logged fix to the open diagnosis

- [x] Waits for E4 and PR 487.
- [x] When `log_service` saves a described repair while a diagnosis is open, the tool answer tells Otto to ask in one short question whether the repair was for that code. If the user says yes, Otto calls `link_fix` with the code and the repair kind, and the garage saves the link on the diagnosis. The hand entry sheet on both apps asks "For which problem?" and "What fixed it?" when a diagnosis is open.
- [x] A later scan marks a fixed diagnosis failed when one of its codes is stored or pending again after it was gone, and confirmed when a scan at least 14 days after the fix, or after the last clear since the fix, shows none of its codes. A clear alone confirms nothing. Deleting the linked entry opens the diagnosis again.
- [ ] Result: the car shows "fixed: front oxygen sensor, confirmed". The garage holds the state, but `docs/design/switchboard.md` has no place for this line on the Car screen yet.
- [x] Unit: garage tests for link, confirm, fail, unlink, and reload. Voice tests for the ask and `link_fix`. Form tests for the picker.
- [ ] Live: the journey `tools/sims/journeys/fixed_then_clear.json` logs a new front oxygen sensor on a P0171 car and links it. It has not run, because it bills. One call on Kevin's phone is still to do.
- [ ] This changes the call's interaction, so it waits for Kevin's review before merge.

### E6: upload outcomes and score them

- [x] Waits for E5.
- [x] Adds `POST /diagnosis_outcomes`, sent under **Help improve Otto**, with the car's year, make, model, and engine, the codes, the ranked kinds, the fixed kind, and confirmed or failed. Each phone decides when it first sees the result: with the switch off, that outcome is never sent.
- [x] Adds `tools/evals/score.py`, which reads the outcomes on the laptop and prints top-1 and top-3 hit rates by code family, with counts.
- [x] Unit: backend form tests. Score self-tests over fixed outcomes. Garage tests for the upload queue, and client tests for the request.
- [x] The privacy policy names the outcome upload before the release that sends it.
- [x] Since 2026-12-21 the phone sends every stage of a diagnosis, not only the judged ones, and problems with no code count too. The control center shows the score and the open cases. See [the backend readme](../../backend/README.md#diagnosis-outcomes).
- [ ] A new case points to the call that it came from and names the version of Otto that guessed, so a guess that a repair proved wrong can become a case of E3. The server takes both since 2026-12-23. The phones do not send them yet. See [the call behind a case](../../backend/README.md#the-call-behind-a-case).
- [ ] Live: a fix that a scan confirms on Kevin's phone shows in `score.py`. A confirm needs a clean scan 14 days after the fix.

## What stays unproven

- A replayed case scripts the user's words. When Otto answers differently from the real call, the next scripted turn may no longer fit. Checks should sit on the turns that matter. A model that plays the user is a later step, at extra cost.
- The friends beta makes few calls and fewer logged fixes. The diagnosis score may need months before its counts mean anything.
- The extract in E4 may rank kinds that Otto did not say clearly. E4's live check measures how often it matches.

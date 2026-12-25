# Call simulations

A call simulation runs a whole typed call over a simulated car and the app's own garage. Each simulation is a journey: a call of 12 or more turns that crosses many features, the way a real owner's call does. It checks Otto's reply, tool calls, and tool answers on each turn, and then checks what the garage saved: the codes in the scan, the maintenance log, the car's details, and the feedback sent to the team.

Every journey runs free in CI against a scripted model. The same journeys run against Claude Haiku 5.5 on Anthropic's API, the model that Otto's calls use, but only on a laptop and only after the owner approves the cost.

The model gates in `tools/gates` check one reply to one scripted request. A journey runs the real parts end to end instead.

## The journeys

The journeys are in `tools/sims/journeys`. Each file is named after its journey.

| Journey | Car | What the call does |
| --- | --- | --- |
| `light_on_bmw` | 2008 BMW 328i, N52 | Names P0171 and the BMW code 2A37, reads the freeze frame, runs the idle and 2,500 rpm lean test to a vacuum leak verdict, gives the N52 valve cover guide, drifts off topic once, and takes back a request to clear the codes. |
| `fixed_then_clear` | 2016 Honda Accord | Logs a new front oxygen sensor, links it to the open P0171 diagnosis, corrects its mileage, clears the code after a yes, and sets the oil change interval. |
| `misfire_comes_back` | 2016 Ford F-150, 3.5 EcoBoost | Clears P0300, which comes back at once, reads the misfire counts, gets cut off by the user, reads the recorded drives, and takes a deeper look whose answer comes back a turn later. |
| `friends_car_then_mine` | 2019 Mitsubishi Outlander | Moves the call and the adapter to a friend's Lancer, reads its P0455, moves back, and logs a tire rotation on the user's own car. |
| `adapter_drops_mid_test` | 2016 Honda Accord | Finds the port, connects, and starts the thermostat test drive. The adapter falls out mid-drive, so Otto gives no verdict, then reconnects and finishes with a stuck-open verdict. |
| `photos_and_logbook` | 2016 Honda Accord | Saves the mileage from a photo of the dash after a yes, logs brake pads from a photo of a receipt, marks the oil change as not known, and sends feedback after a yes. |

The photos in `tools/sims/photos` are drawings made for these journeys. The receipt is made up, and neither photo holds personal data.

## What a run builds

Each run builds a fresh garage, a `CarWatch` over a simulated Bluetooth radio, the app's `GarageCarTools`, and `ModelAndTools`, as `DirectVoice` builds them. The simulated car answers the ELM327 commands that the app sends, so the app reads the VIN, the codes, the BMW engine codes, the freeze frame, the readiness, the misfire counts, the odometer, and the live values with its own OBD code. Every tool runs for real. A lookup that the app runs in the background, such as `consult`, comes back on a later turn when it takes longer than a second, as it does in a call. When the call ends, the runner loads the garage again from the text that `GarageStore` wrote, and checks that.

The simulated car's coroutines run on a virtual clock, `SimClock`, which keeps time with the wall clock until a trace plays. Each second of `car_does` moves the clock one second ahead, waits for the app's live sweep, and moves on. A 70-second drive costs under a second of wall time, and the samples carry the times that the drive means.

## Run them in CI

`JourneysTest` plays every journey with its scripted model rounds in the normal unit tests. The model's words are fixed, so a CI run checks the app's side of each turn: the tool answers, the facts the app gave the model, the interruption trim, the lookups told back, and the saved garage. `JourneyChecksTest` shows that a check fails when the garage disagrees with it.

```
./gradlew :androidApp:testDebugUnitTest --tests 'app.otto.sims.*'
```

CI runs these tests when a pull request changes `androidApp/`, `shared/`, `tools/sims/`, or the Gradle build.

## Check the coverage

`tools/sims/features.json` lists the features that a journey can cover. Each journey turn names the features that it tests in `expect.covers`, and the parser refuses a tag that the list lacks. `tools/sims/coverage.py` prints a table of the turns that cover each feature, and fails when a feature has no journey. `python tools/checks/repo_check.py` runs the same rule.

```
python tools/sims/coverage.py
```

## Run them against the real model

A paid run bills the owner's Anthropic key. Ask the owner before every run and give the estimated cost, as [ask before any paid run](../../docs/cloud-agents.md#ask-before-any-paid-run) says. A 10-turn call measured about $0.02 on Claude Haiku 4.5, and Haiku 5.5 costs about an eighth as much. So 6 journeys at 3 runs each come to roughly $0.06 to $0.13. That figure is an estimate, so measure the first approved run and update it here. The task fails at once unless you pass `-Potto.confirmSpend`.

Set an Anthropic API key in `ANTHROPIC_API_KEY`, as a line of `local.properties` or an environment variable. The model gates read the same key. A run never asks the stand-in, so it shows how Haiku 5.5 does by itself.

```
./gradlew :androidApp:simulateCalls -Potto.confirmSpend                                   # every journey, 3 runs each
./gradlew :androidApp:simulateCalls -Potto.confirmSpend -Potto.sims.only=light_on_bmw -Potto.sims.runs=10
```

A paid run ignores `scripted`, because the model writes its own turns.

- `otto.sims.only` takes journey names separated by commas.
- `otto.sims.parallel` sets how many runs talk to Anthropic at once. It is 4 by default.
- `otto.sims.dir` runs the cases in another folder instead of `tools/sims/journeys`, such as the real-call cases in a checkout of the private otto-evals repository. A relative folder is read from the repository root. [The evals readme](../evals/README.md) says how to make those cases and compare two builds on them.

```
./gradlew :androidApp:simulateCalls -Potto.confirmSpend -Potto.sims.dir=../otto-evals/cases
```

The task prints one line for each run, with PASS or FAIL and the reasons, the tools that each turn called, and the start of Otto's last reply. At the end it prints the model's ID and a table of passes per journey, and writes both to `build/sims/report.md`. Each run's transcript, with every reply, tool call, tool answer, and failure, is in `build/sims/<journey>-<run>.json`. The task fails when a journey passes fewer runs than it needs.

## Let a live owner answer

`talkToOtto` plays the same calls, but the owner's next words are not fixed. A person or a Claude reads each reply from Otto and then writes what the owner says next.

A paid run talks to Otto's live backend, as a phone does. It registers pretend phones there, gets its Anthropic token from `POST /voice_tokens`, and takes each deeper look from `POST /consults`. It needs no Anthropic key.

**A paid run changes the live server.** Each pretend phone counts as a user in `/admin` until the run deletes it. The run also bills the owner's vendor accounts. So the owner must approve both the pretend phones and the cost before every run. See [ask before any paid run](../../docs/cloud-agents.md#ask-before-any-paid-run).

The free run touches no network. In it, a fixed model repeats the owner's words, which shows that the files work on your computer.

```
./gradlew :androidApp:talkToOtto "-Potto.talk.scripted" "-Potto.sims.only=light_on_bmw"
./gradlew :androidApp:talkToOtto "-Potto.confirmSpend" "-Potto.sims.dir=../otto-evals/cases" "-Potto.talk.capUsd=1.00"
```

For a paid run, set `OTTO_BACKEND_URL` in `local.properties` or the environment, as a build of the app does. Never write the address in this repository.

Keep the quotes in PowerShell, which otherwise splits each setting at its dot.

Each call has a mailbox, the folder `build/talks/<name>`.

| File | Who writes it | What it holds |
| --- | --- | --- |
| `otto-N.txt` | the runner | Otto's reply to turn N. `otto-0.txt` holds the question that he opens with, if he has one. |
| `owner-N.txt` | the owner | The owner's words for turn N, in UTF-8. |
| `end.txt` | the owner | Nothing. It ends the call. |
| `over.txt` | the runner | Why the call is over. Stop waiting for replies when you see it. |

- The first turn of the case is turn 1, so the owner starts with `owner-2.txt`. The runner ignores the case's later turns. When `turns` is `[]`, the owner starts with `owner-1.txt`.
- Write each file under another name, and then rename it. The runner could otherwise read half of it.
- Otto takes a deeper look only when the owner asks for one in words that the app knows, such as "Can you take a deeper look?". It does not know "think deeper".
- `otto-N.txt` waits for a deeper look that the turn started, and ends with what Otto says about it. In a real call he says it when the look comes back and the user is quiet.

`build/talks/<name>.json` is the call's record. The runner writes it again after every turn, so a stopped run keeps what it paid for. Its `consults` list each deeper look, with the question, the car facts, the talk, the answer, the web `pages` it cites, how long it took, and whether the answer was `reused`. `build/talks/spend.json` holds the money spent so far. The runner refuses a folder that holds an earlier run.

- `otto.talk.capUsd` is the most that a run may spend by its own count, $0.25 by default. A request starts only when it fits under the cap. A call that the cap stops says so in its record.
- `otto.talk.turns` is the most turns in a call, 12 by default.
- `otto.talk.waitMinutes` is how long the runner waits for the owner's next words, 30 by default.
- `otto.talk.parallel` sets how many calls run at once. By default all of them do.
- `otto.talk.out` names another folder instead of `build/talks`.
- `otto.sims.dir` and `otto.sims.only` pick the cases, as they do for `simulateCalls`.

The task fails when a call stops early, such as at the cap, or when a pretend phone is left on the server. A missed `expect` or `after` check is only noted in the record.

### What a run spends

Haiku is counted from the usage in each reply. The backend reports no usage for a deeper look, so the runner holds $0.20 for one and then charges $0.17. Twelve looks on 2026-12-24 cost $0.145 to $0.166 each, with 2 web searches and the pages they return. A look that fails is charged $0.20, and a reused answer is free. The $0.20 is not a hard limit. Opus may write 8,192 tokens, `OpusConsult::MAX_TOKENS`, which cost about $0.16, besides about $0.13 for what it reads and searches.

### Pretend phones

- Calls share a phone when their file names match up to `--`. So `civic--words.json` and `civic--adapter.json` share the phone `civic`. A case with no `--` gets a phone of its own.
- A run registers at most 6 phones, `PretendPhones.MOST_PHONES`. It refuses to start when its cases need more.
- One phone gets 3 new deeper looks a day, for all its calls together. When two of its calls find the same codes on the same car, the second gets the first one's saved answer.
- The keys and the looks also count toward the backend's daily limits for all installs, which real users share. Deleting the phones does not give them back.
- A pretend phone is not the app, so it answers no [app check](../../docs/app-check.md). While the switch for the app check is on, the backend refuses its keys and the run stops.
- When the backend refuses a key, the calls of that phone stop, and `over.txt` gives the reason. The runner never asks again and never registers another phone instead.
- It sends no usage, transcript, talk time, feedback, or diagnosis outcome.

The run deletes its phones when it ends, also after a failure. Until then, `build/talks/<phone>.install-token` holds each phone's token. Never commit or share that file. A run that you stop with Ctrl+C can leave its phones on the server, and a failed deletion prints `PRETEND PHONE NOT DELETED`. In both cases, delete them with this command. It only deletes the phones whose token files are in that folder, so it costs nothing and needs no `-Potto.confirmSpend`:

```
./gradlew :androidApp:talkToOtto "-Potto.talk.forget=build/talks"
```

## Add a journey

1. Find a feature that no journey covers well, or a path through the app that no journey takes, with `python tools/sims/coverage.py`.
2. If the feature is new, add its tag and a one-line description to `tools/sims/features.json`.
3. Write `tools/sims/journeys/<name>.json` in the format below. Give it 12 to 18 turns that a real owner would say, and cross at least four features.
4. Script each turn's model rounds in `scripted`, and run `JourneysTest`. A failure prints the whole transcript, with each tool answer, so you can match `answers_match` to the app's real words.
5. Run `python tools/sims/coverage.py` and `python tools/checks/repo_check.py`.

Prefer a longer journey to a new one. Add a turn to the journey whose car and story fit, before you start another call.

## Journey format

A journey is one JSON object.

```json
{
  "name": "fixed_then_clear",
  "about": "What the journey checks and what a pass looks like.",
  "garage": {"name": "2016 Honda Accord", "make": "HONDA", "model": "Accord", "year": 2016, "engine_liters": 2.4, "cylinders": 4, "fuel": "gasoline", "odometer_miles": 88400, "vin_saved": true},
  "adapter": "connected",
  "car": {"vin": "1HGCR2F3XGA012345", "stored": ["P0171"], "live": {"rpm": 0, "coolant_c": 40, "module_volts": 12.5}, "odometer_km": 142400},
  "turns": [
    {
      "user": "Can you clear the code now so the light goes off?",
      "scripted": [[{"call": "clear_codes"}]],
      "expect": {"tool_called": "clear_codes", "reply_matches": ["(?i)want me to clear"]}
    },
    {
      "user": "Yes, clear it.",
      "scripted": [],
      "expect": {"no_tool_call": true, "reply_matches": ["(?i)no codes now"], "covers": ["clear_confirmed"]}
    }
  ],
  "after": {"stored_codes": [], "code_clears": 1}
}
```

### The car and the garage

- `garage` is the car the user saved before the call. Every field but `name` is optional. `odometer_miles` is a reading the user told a week before the call. `vin_saved` is true when the saved car already has the simulated car's VIN. `diagnosis` is an open diagnosis from a call a week before, with its `codes` and its ranked `kinds`, each a `RepairKind` wire name such as `front_oxygen_sensor`.
- `adapter` is `connected` when the app read the car before the call and the link is still open. It is `plugged_in` when the adapter is in the port but the app has not connected, so Otto must call `connect_adapter`. It is `unplugged` when no adapter can be found.
- `car` is the simulated car. `stored`, `pending`, and `permanent` list its trouble codes, and the light is on when any code is stored. `bmw_codes` lists BMW engine codes, such as `2A37`, that the car's engine computer answers when the VIN is a BMW one. `freeze_frame` holds the `code` that stored the frame and its values. `live` holds the values that the car answers on live reads. `misfire_counts` holds `this_drive` and `last_ten`, one count per cylinder, which the car answers as its monitor test results. `odometer_km` is what the car reports. Leave it out for a car that does not report one.
- The car answers a code clear. The clear erases the stored and pending codes and the freeze frame, and marks the readiness monitors incomplete. `comes_back` lists codes that are stored again at once after a clear, as when the fault is still there.
- `guest_car` is a second simulated car, such as a friend's, with the same fields as `car`. A `car_does` step moves the adapter into it.
- `drives` lists past drives that the app recorded. Each has `days_ago`, `minutes`, the `codes_set` during the drive, and `readings`, each a list of values spread over the drive.
- `consultant` scripts the deeper look that `consult` asks for, with its `answer` and `takes_ms`. A look that takes more than a second finishes in the background.

`freeze_frame`, `live`, a step's `live`, and a drive's `readings` take `rpm`, `speed_kmh`, `coolant_c`, `intake_air_c`, `engine_load_percent`, `throttle_percent`, `short_trim_bank1_percent`, `long_trim_bank1_percent`, the same two for bank 2, `timing_advance_degrees`, `mass_air_flow_gps`, `oxygen_bank1_sensor1_volts`, `oxygen_bank1_sensor2_volts`, `wideband_bank1_sensor1_lambda`, `fuel_level_percent`, and `module_volts`. A drive records only the load, coolant, trims, rpm, speed, intake air, and voltage.

A `live` value is a number, or a list of numbers that the car answers in turn, one per read, such as `[0.1, 0.8]` for a switching oxygen sensor. The app reads each value about once a second. `wideband_bank1_sensor1_lambda` is a wideband front sensor that answers PID 0x24 with its lambda. When any oxygen sensor is live, the car also reports PID 0x13 with those sensors present on bank 1, so the app knows the sensor layout.

### Turns

Each turn holds the user's typed words in `user`, or a photo in `photo`, a path relative to the journey's folder such as `../photos/odometer.jpg`.

- `car_does` lists the steps the car plays before the turn is sent. Each step has `for_s`, its length in seconds, and `live`, the values that change during the step. The other values keep the car's `live` values, and the car goes back to them when the last step ends. A step can only change a value that the car's `live` holds, because the app samples only the values that the car reports when it connects. A step's `adapter` moves the adapter to `unplugged`, `plugged_in` for the user's car, or `in_guest_car`, and the move closes any open link.
- `interrupt_after_chars` cuts Otto off after that many characters of the reply, as a barge-in does in a call. On the next turn, the run fails if the model is told any words after the cut.
- `after_lookup` makes the run wait up to 30 seconds for a background lookup to come back before it sends the turn.
- `scripted` lists the model rounds that CI plays for the turn. Each round is a list of `{"say": "words"}` and `{"call": "tool", "args": {"name": "value"}}`. The run ends each round with a stop. A turn that the app answers on its own, such as the yes after the clear warning, has `"scripted": []`. Script every turn or none. A case with no `scripted` runs only against the real model.

```json
"car_does": [
  {"for_s": 30, "live": {"rpm": 2000, "speed_kmh": 90, "coolant_c": 63}},
  {"for_s": 20, "adapter": "unplugged"}
]
```

### Turn checks

`expect` checks the turn. Each rule is optional.

- `reply_matches` and `reply_not_matches` are patterns that Otto's spoken reply must match or must not match.
- `tool_called` is one tool or a list that the model must call. `no_tool_call` is true when the model must call none. `tool_call_count` maps a tool to the exact number of calls.
- `answers_match` and `answers_not_match` are patterns for the tool answers that the model got during the turn.
- `facts_match` holds patterns for the car facts that the app gave the model at the start of the turn.
- `told_back` lists the tools whose late answers the app gave the model before the turn, in order. `[]` means none.
- `covers` lists the features from `tools/sims/features.json` that the turn tests.

### Garage checks

`after` checks the garage when the call ends.

- `stored_codes` and `pending_codes` are the exact codes of the newest scan. `scans_at_least` counts the scans. `codes_never_saved` lists codes that no scan of the user's car may hold, such as a guest car's codes.
- `service_log` lists entries that must be in the maintenance log. Each has an `item` of `oil_change`, `tire_rotation`, or `brake_pads`, or a `work` pattern for other work, with an optional `miles` and `months_ago`. `service_not_known` lists items marked as not known. `service_count` is the exact number of entries.
- `service_interval` holds an `item` and its `miles`, `months`, or both.
- `engine_liters` and `odometer_miles` check the car's details. `code_clears` is the exact number of code clears saved on the car.
- `fix_linked` holds a `code` and a `kind`, and checks that a diagnosis with that code has a fix of that kind linked to it.
- `feedback_sent` is the exact number of feedback messages the team got.

`min_passes` sets how many paid runs must pass, as it does for the gates. Without it, every run must pass.

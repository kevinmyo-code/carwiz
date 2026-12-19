# Call simulations

A call simulation runs a whole typed call against Claude Haiku 4.5 on Amazon Bedrock, the model that Otto's calls use, over a simulated car and the app's own garage. It checks Otto's replies and tool calls on each turn, and then checks what the garage saved: the codes in the scan, the maintenance log, and the car's details.

The model gates in `tools/gates` check one reply to one scripted request. A simulation runs the real parts end to end instead. Each run builds a fresh garage, a `CarWatch` over a simulated Bluetooth radio, the app's `GarageCarTools`, and `ModelAndTools` over the real `BedrockLanguageModel` and `OkHttpConverseStream`, as `DirectVoice` builds them. The simulated car answers the ELM327 commands that the app sends, so the app reads the VIN, the codes, the freeze frame, the readiness, the odometer and the live values with its own OBD code. Every tool runs for real. When the call ends, the runner loads the garage again from the text that `GarageStore` wrote, and checks that.

## Run them

Run the simulations on a laptop with a Bedrock API key in `AWS_BEARER_TOKEN_BEDROCK`, a line of `local.properties` or an environment variable. [The gates readme](../gates/README.md#get-a-bedrock-key) says how to get one. `BEDROCK_REGION` sets the region the same way, `us-east-2` by default. Never run them for each pull request, and ask the owner before every run, with its estimated cost, as [ask before any paid run](../../docs/cloud-agents.md#ask-before-any-paid-run) says. The task fails at once unless you pass `-Potto.confirmSpend`.

```
./gradlew :androidApp:simulateCalls -Potto.confirmSpend                                   # every scenario, 3 runs each
./gradlew :androidApp:simulateCalls -Potto.confirmSpend -Potto.sims.only=oil_change_logbook -Potto.sims.runs=10
```

`otto.sims.only` takes scenario names separated by commas. `otto.sims.parallel` sets how many runs talk to Bedrock at once, 4 by default. `otto.sims.dir` runs the scenarios in another folder instead of `tools/sims/scenarios`, such as the real-call cases in a checkout of the private otto-evals repository. A relative folder is read from the repository root. [The evals readme](../evals/README.md) says how to make those cases and compare two builds on them.

```
./gradlew :androidApp:simulateCalls -Potto.confirmSpend -Potto.sims.dir=../otto-evals/cases
```

The task prints one line for each run, with PASS or FAIL and the reasons, the tools that each turn called, and the start of Otto's last reply. At the end it prints the model's Bedrock ID and a table of passes per scenario, and writes both to `build/sims/report.md`. Each run's transcript, with every reply, tool call, tool answer and failure, is in `build/sims/<scenario>-<run>.json`. The task fails when a scenario passes fewer runs than it needs.

## Add a scenario

Add `tools/sims/scenarios/<name>.json`, and name the file after the scenario.

```json
{
  "name": "oil_change_logbook",
  "about": "What the scenario checks and what a pass looks like.",
  "garage": {"name": "2016 Honda Accord", "make": "HONDA", "model": "Accord", "year": 2016, "engine_liters": 2.4, "cylinders": 4, "fuel": "gasoline", "odometer_miles": 88400, "vin_saved": true},
  "adapter": "connected",
  "car": {"vin": "1HGCR2F3XGA012345", "stored": [], "live": {"rpm": 752, "coolant_c": 89}, "odometer_km": 142400},
  "turns": [
    {"user": "I got the oil changed today at 88,500 miles.", "expect": {"tool_called": "log_service"}}
  ],
  "after": {"service_log": [{"item": "oil_change", "miles": 88500, "months_ago": 0}]},
  "min_passes": 4
}
```

- `garage` is the car the user saved before the call. Every field but `name` is optional. `odometer_miles` is a reading the user told a week before the call. `vin_saved` is true when the saved car already has the simulated car's VIN. `diagnosis` is an open diagnosis from a call a week before, with its `codes` and its ranked `kinds`, each a `RepairKind` wire name such as `front_oxygen_sensor`.
- `adapter` is `connected` when the app read the car before the call and the link is still open, `plugged_in` when the adapter is in the port but the app has not connected, so Otto must call `connect_adapter`, or `unplugged` when no adapter can be found.
- `car` is the simulated car. `stored`, `pending` and `permanent` list its trouble codes, and the light is on when any code is stored. `freeze_frame` holds the `code` that stored the frame and its values. `live` holds the values that the car answers on live reads. Both take `rpm`, `speed_kmh`, `coolant_c`, `intake_air_c`, `engine_load_percent`, `throttle_percent`, `short_trim_bank1_percent`, `long_trim_bank1_percent`, the same two for bank 2, `timing_advance_degrees`, `mass_air_flow_gps`, `oxygen_bank1_sensor1_volts`, `oxygen_bank1_sensor2_volts`, `wideband_bank1_sensor1_lambda`, `fuel_level_percent` and `module_volts`. A `live` value is a number, or a list of numbers that the car answers in turn, one per read, such as `[0.1, 0.8]` for a switching oxygen sensor. The app reads each value about once a second. `wideband_bank1_sensor1_lambda` is a wideband front sensor that answers PID 0x24 with its lambda, such as `[0.97, 1.03]` for a sensor that dithers around 1.0. When any oxygen sensor is live, narrowband or wideband, the car also reports PID 0x13 with those sensors present on bank 1, so the app knows the sensor layout. `odometer_km` is what the car reports, or leave it out for a car that does not report one. The car answers service 04, a code clear: it erases the stored and pending codes and the freeze frame, and marks the readiness monitors incomplete. `comes_back` lists codes that are stored again at once after a clear, as when the fault is still there.
- `turns` are the user's typed words in order. A turn can hold `car_does`, the steps the car plays before the user's words are sent, such as an idle and then a held 2,500 rpm. Each step has `for_s`, its length in seconds, and `live`, the values that change during the step. The rest keep the car's `live` values, and when the last step ends the car goes back to them. A step can only change a value that the car's `live` holds, because the app samples only the values that the car reports when it connects. `expect` takes the gate rules `reply_matches`, `reply_not_matches`, `tool_called`, `no_tool_call` and `tool_call_count`. `tool_called` can be one tool or a list.
- `after` checks the garage when the call ends. `stored_codes` and `pending_codes` are the exact codes of the newest scan. `scans_at_least` counts the scans. `service_log` lists entries that must be in the maintenance log, each with an `item` of `oil_change`, `tire_rotation` or `brake_pads`, and an optional `miles` and `months_ago`. `service_not_known` lists items marked as not known. `service_count` is the exact number of entries. `engine_liters` and `odometer_miles` check the car's details. `code_clears` is the exact number of code clears saved on the car. `fix_linked` holds a `code` and a `kind`, and checks that a diagnosis with that code has a fix of that kind linked to it.
- `min_passes` works as it does for the gates: without it every run must pass.

```json
"car_does": [
  {"for_s": 15, "live": {"rpm": 752}},
  {"for_s": 15, "live": {"rpm": 2500, "short_trim_bank1_percent": -13}},
  {"for_s": 10, "live": {"rpm": 752}}
]
```

The simulated car's coroutines run on a virtual clock, `SimClock`, which keeps time with the wall clock until a trace plays. Each second of `car_does` moves the clock one second ahead, waits for the app's live sweep, and moves on. A 40-second trace costs under a second of wall time, and the samples carry the times that the trace means.

## Test

`SimWorldTest` runs scenarios against a scripted model in the normal unit tests, so CI checks the simulated car, the trace player, the garage wiring and the checks without a key.

# Model gates

A model gate checks how the text model answers a question under the current brief. Each case is the request that the app would send, run several times against Gemini. Run the gates after any change to `OttoBrief`, the car facts or the tool declarations, and post the summary on the pull request.

## Run the gates

1. Dump the request bodies. No key is needed.

   ```
   ./gradlew :androidApp:dumpGates
   ```

   This writes `build/gates/<case>.json` for every case. Each file holds the case name, the app's stream URL and the request body. `ModelAndTools` builds the body over `GeminiLanguageModel` with a scripted stream, so the brief, the car facts, the live block and the tools are the app's own. The dump is not part of `./gradlew build`.

2. Run them on a laptop with a key.

   ```
   python tools/gates/run_gates.py                         # every case, 5 runs each
   python tools/gates/run_gates.py --case A9 --runs 10
   ```

   The key is the `GEMINI_API_KEY` line of `local.properties`. Set `OTTO_LOCAL_PROPERTIES` or pass `--properties` to read another file. The runner never prints the key. It sends the key only to https, or to http on this machine, and it follows no redirect.

The runner prints one line for each run: the case, the run, PASS or FAIL with the reason, the word count, the stock closers ("anything else", "let me know"), the tone tag, any tool calls, and the first 80 characters of the reply. After each case it prints how many runs passed, the closers, the mean and longest reply in words, and the tones. It exits 1 when a case passes fewer runs than its threshold, and 2 when it cannot run, such as with no key or no dump.

A replayed function call has no thought signature of its own. The runner adds `skip_thought_signature_validator` to the first function call of each model step that has none. Google documents this value for function calls that the model did not make, in the [thought signatures guide](https://ai.google.dev/gemini-api/docs/generate-content/thought-signatures). The guide says only the current turn is validated, and that the value can lower answer quality.

## Add a case

Add `tools/gates/cases/<name>.json`. Name the file after the case.

```json
{
  "name": "C3",
  "about": "What the case checks and what a pass looks like.",
  "car": "accord_2016_setup",
  "recall": "off",
  "history": [
    {"user": "Is my engine OK?"},
    {"tool": "read_freeze_frame", "args": {}, "response": "No freeze frame is stored."},
    {"otto": "Nothing is stored, so it looks fine."}
  ],
  "user": "What does P0420 mean?",
  "expect": {"reply_matches": ["(?i)cataly"], "reply_not_matches": ["(?i)\\bagain\\b"]},
  "min_passes": 4
}
```

- `car` is a preset in `GateCar.kt`. `accord_2016_setup` is a 2016 Honda Accord with a 2.4 L engine and a told odometer, with no missing details, no quick check due, and an adapter seen before but none connected now. `accord_2016_no_engine` is the same car with the engine not known. `accord_2016_engine_missing` is the same car with the engine still missing, so the setup guide asks for it. `accord_2016_never_adapter` is the set-up car with no adapter ever connected. `accord_2016_scanned_p0420` is the set-up car scanned at 9:30 pm two days before the call, with P0420 stored. That is already the next day in UTC, so a UTC date would be one day late. The two frame presets below share that scan. `accord_2016_scanned_p0420_frame` is that car with the freeze frame that P0420 stored saved in that scan. `accord_2016_p0420_cleared_frame` is that car scanned again the day before the call with no codes, so its facts mark P0420 as no longer stored and keep the saved frame. `accord_2016_car_silent` is the P0420 car with OBDLink CX connected now and a car that answers no live request, so the live block is the app's `CarSilent` block. `accord_2016_lean_trim` is the set-up car scanned with no codes, with OBDLink CX connected now and live values that put long term fuel trim bank 1 at +10.2 %. Both build the live block with the app's own `liveWindow`. `accord_2016_scanned_clean_today` is the set-up car scanned 20 minutes before the call with no codes. Every preset reads its dates in America/Los_Angeles.
- `recall` is what Otto remembers when the call starts, and every case has one. `"off"` is a build with no memory, as release builds are today, so the brief carries no notes. `"unreadable"` is a memory file that could not be read. An object lists the notes: `user` for facts about the user, `car` for facts about the case's car, `issues` for its open issues, `calls` for its call notes, each a list of text, and `unread`, a count of calls whose notes are not ready. Every note is dated three days before the call.
- `history` is the earlier turns. Each earlier turn ends with Otto's words. A `tool` step is a call that Otto made, with the answer the tool gave, and it holds only `tool`, `args` and `response`. A `parallel` step is one model step that made two or more calls at once. It holds only `parallel`, a list of tool steps in call order, and the dumper replays them as one model reply with every call, then the answers in that order. The dumper cannot replay `consult` or `send_feedback`. A `use_another_car` or `use_garage_car` step holds only `tool` and `args`, with no `response`, because the app answers it: the dumper runs the switch through `CallCarTools`, so the answer and the car facts after it are the app's own. A `connect_adapter` step with no `response` is a read of the guest car, and the app answers it too: the dumper runs it through `CallCarTools` with the guest read that `guest_read` names.
- `guest_read` names a preset in `GateGuestRead.kt`, and it comes with a `connect_adapter` step that has no `response`. `pacifica_2019_p0300_frame` reads a 2019 Chrysler Pacifica with a 3.6 L engine, decoded from its VIN, with P0300 stored and the freeze frame P0300 stored at idle on a cold engine. `accord_2016_vin` reads a VIN that matches the garage Accord, so the read files to the Accord. After either read, the car facts name OBDLink CX as connected now.
- `start_on` is optional. It names the car the call starts on, instead of the garage car. `guest_unknown` starts the call on a guest car with no details and the reason other, the same `anotherCarCall` value that the Another car button on Home starts. The dumper passes it to `CallCarTools`, as `OttoCall` does, so the history needs no `use_another_car` step.
- `allowed: true` replaces `user` for a final turn where the user tapped Allow on Android's prompt and said nothing. The final turn is then the app's own `AppNoticed` turn, `ModelMessage.AppNoticed.bluetoothAllowed`, reached through `SetupRetry.allowed()` as on the call screen. It needs `carry_on`, because the app answers the tap only when it owes a connect.
- `turn` is optional. It lists the tool steps that Otto takes after the final `user` line, inside that same turn, in the same shape as a `tool` or `parallel` step in `history`. The dumped body is then the request after the last tool answer, where Otto must speak, so `turn` holds no `otto` step. It holds at least one step and at most one fewer than the rounds a turn allows, which is `ModelAndTools.MAX_ROUNDS`. Without `turn`, the body ends on the user's words.
- `carry_on` is optional. It scripts the connect that the app owes after a Bluetooth permission stop, which `SetupCarryOn` runs before the model's first round of the final turn. It holds `stopped_on`, a `SetupStop` that waits for the permission (`PermissionMissing` or `PermissionInSettings`), and `then`, what the owed connect answers: `{"connected": "<adapter>", "codes": [{"code": "P0420", "meaning": "..."}]}`, with `[]` for no codes, or the name of another `SetupStop`. The dumper builds a `SetupRetry` over a scripted setup and makes the stopped connect just before the final turn, so the dumped body carries the app's own `AppRan` text after the user's words. When `then` connects, the car facts name the adapter as connected now, the car as scanned on the call day with those codes, and the live block as starting.
- `expect` holds any of these rules. A run passes only when every rule holds. The rules read the reply without its tone tag.
  - `reply_matches`: regexes that must all match.
  - `reply_not_matches`: regexes that must not match.
  - `tool_called`: a tool the reply must call.
  - `no_tool_call`: `true` when the reply must call no tool.
  - `tool_call_count`: a map from a tool name to the exact number of calls the reply must make to it, from 0. One reply can hold parallel calls, and each one counts.
  - `tone`: the tone tags that pass, with `none` for no tag.
- `min_passes` is optional. Without it, every run must pass. With it, a run of more than `min_passes` runs needs `min_passes` passes, and a shorter run needs all but one, and at least one.

A change to `expect` or `min_passes` needs no new dump. A change to anything else does.

### Refresh a tool answer

A `response` is a copy of the text the app gives the model for that tool, so it goes stale when the app's text changes. PA and PC copy the `connect_adapter` answer for a stopped setup: the `SetupReport` words "The adapter is not connected." and then the `nextStep` of the `SetupStop` entry, `PermissionMissing` for PA and `PermissionInSettings` for PC, from `SetupReport.kt` and `SetupStop.kt` in `shared/voice/src/commonMain/kotlin/app/otto/voice/`. PB2 and PD copy the `PermissionMissing` answer into their history, and PC2 copies the `PermissionInSettings` one. `GateBodyTest` fails when any of these copies differs from the app's text. When it changes, join the entry's strings into each copy, write `${OttoTool.ConnectAdapter.toolName}` as `connect_adapter`, and dump again.

## Test

`GateBodyTest` builds every case in the normal unit tests. `python tools/gates/run_gates_selftest.py` tests the runner against a fake Gemini on localhost, and CI runs it.

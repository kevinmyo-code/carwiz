# Model gates

A model gate checks how the text model answers a question under the current brief. Each case is the request that the app would send, run several times against Claude Haiku 5.5 on Anthropic's own API, the model that Otto's calls use. With `--stand-in` it goes to Claude Haiku 4.5 on Amazon Bedrock, which answers a call when Anthropic is away. Both services bill every run, so the gates never run on each pull request, and every run waits for the owner's approval, as the [cost rule](#cost) says.

## Run the gates

1. Dump the request bodies. No key is needed.

   ```
   ./gradlew :androidApp:dumpGates
   ```

   This writes `build/gates/<case>.json` for every case. Each file holds the case name, the topics of the brief sections that the request carries, and the app's model ID with its request body. Its `stand_in` holds the Bedrock model ID with the request body for Bedrock. The topics come from `OttoBrief.compose`, which picks each section by the state of the call, so an edit to one section changes only the dumps whose topics name it. `ModelAndTools` plays the case with a scripted model, and the app's own `MessagesRequest` and `ConverseRequest` build the two bodies from its last request. So `body` is the Messages body that a call streams from Anthropic, and the body in `stand_in` is the Converse body that a call streams from Bedrock. The brief, the car facts, the live block and the tools are the app's own. The dump is not part of `./gradlew build`.

2. Once the owner has approved the run and its estimated cost, run them on a laptop with a key.

   ```
   python tools/gates/run_gates.py --confirm-spend                         # every case, 3 runs each
   python tools/gates/run_gates.py --confirm-spend --case A9 --runs 10
   python tools/gates/run_gates.py --confirm-spend --stand-in              # Haiku 4.5 on Bedrock
   ```

   The key is an Anthropic API key in `ANTHROPIC_API_KEY`. With `--stand-in` the key is a Bedrock API key in `AWS_BEARER_TOKEN_BEDROCK`, and the region is `BEDROCK_REGION`, `us-east-2` by default. The runner reads each from its line of `local.properties`, or else from the environment variable of the same name, as the Gradle build does. Set `OTTO_LOCAL_PROPERTIES` or pass `--properties` to read another file. [Get a Bedrock key](#get-a-bedrock-key) says how to make one. The runner sends each `body` to `https://api.anthropic.com/v1/messages` with `"stream": false`, so that one whole answer comes back, and changes nothing else in it. With `--stand-in` it sends the body in `stand_in` to Bedrock's non-streaming Converse API, `https://bedrock-runtime.<region>.amazonaws.com/model/<model ID>/converse`, which takes the same body as the app's stream. It never prints the key. It sends the key only to https, or to http on this machine through `--endpoint-url`, and it follows no redirect.

   To read every reply in full, add `--out build/gates-replies/<name>.jsonl`, which must name a new file. The runner writes one JSON line to it as each run ends, with the case, the run, the result, the tone, the tool calls and their arguments, the word count, the reply without its tone tag, and in an A/B the side, `old` or `new`.

The runner prints one line for each run: the case, the run, PASS or FAIL with the reason, the word count, the stock closers ("anything else", "let me know"), the tone tag, any tool calls, and the first 80 characters of the reply. A run in which Haiku 5.5 refused and said no words fails with the reason `refused`, because on a call the stand-in would answer. After each case it prints how many runs passed, the closers, the mean and longest reply in words, and the tones. It exits 1 when a case passes fewer runs than its threshold, and 2 when it cannot run, such as with no key or no dump.

## Get a Bedrock key

Only `--stand-in` and the distil cases need this key. A Bedrock API key carries the permissions of the AWS identity that made it. Use a short-term key when you can, because it expires on its own.

- A short-term key lasts up to 12 hours, or until the credentials that signed it expire. Sign the AWS CLI in with the `carwiz` profile, as step 6 of [the AWS setup](../../docs/aws-setup.md) says, then make the key with Amazon's `aws-bedrock-token-generator` package. Keep it in the environment, not in `local.properties`, because a line in `local.properties` wins over the environment and would hold the key after it expires.

  ```
  pip install aws-bedrock-token-generator
  export AWS_BEARER_TOKEN_BEDROCK=$(AWS_PROFILE=carwiz python3 -c 'from aws_bedrock_token_generator import provide_token; print(provide_token(region="us-east-2"))')
  ```

- A long-term key lasts until the date you set. Make it in the Bedrock console under **API keys**, in `us-east-2`, give it a short expiry, and put it on the `AWS_BEARER_TOKEN_BEDROCK` line of `local.properties`. Delete it in the console when the runs are done.

## Cost

The owner ruled on 2026-12-17 that testing spend stays low and need not be thorough. On 2026-12-18 he ruled that every paid run waits for his approval of its estimated cost, as [ask before any paid run](../../docs/cloud-agents.md#ask-before-any-paid-run) says.

- Do not run the gates or the simulations for each pull request. Ask before a batch over `dev`, and fix what it finds in one pull request.
- The runner stops before it reads the key unless you pass `--confirm-spend`.
- Measured on 2026-12-23: the three paid checks sent 438 requests over the 73 cases and cost $0.24 on Haiku 5.5, about $0.0005 a request. So all 73 cases at 3 runs cost about $0.12.
- Measured with Haiku 4.5, the `--stand-in` model, on 2026-12-23: 235 requests over all 73 cases cost $0.52, about $0.0022 a request. The eight car question cases ran 5 times each, and the other 65 ran 3 times. A dumped request holds about 35,000 characters. The body marks the brief and the tools for Bedrock's prompt cache, and most requests read them from the cache. A request that writes the cache instead costs about $0.011 at the Haiku 4.5 prices in `prices.py`, so a run in which no request reads the cache could cost about $2.60. That is over the default `--cap`. The 13 cases `H1` to `H14`, which check how Otto talks, cost about $0.09 at 3 runs. There is no `H9`, because the dumper cannot build a save that the app itself said out loud.
- The runner stops when its spend reaches `--cap`, $2.00 by default. It counts each reply's `usage`, with its cache reads and writes, at the prices in `tools/gates/prices.py`.
- When the service is busy or fails, with one of the statuses in `RETRIED_STATUS` in `tools/gates/busy_retry.py`, the runner asks again after 2, 4, 8, and 16 seconds. Such an answer reports no usage, so the spend does not count it.
- `--ab` skips a case whose two requests are the same, because both sides would be the same request.
- Raise `--runs` only for a case that looks worse at 3 runs.

## Count how the model spells codes

The call screen shows a code card when Otto's reply names a code, written or spelled out. To see the spellings the model uses, run the dumped cases whose request names a code and tally them.

```
python tools/gates/code_spellings.py --confirm-spend
```

It prints each spelling's shape, such as `P9999` for "P0420" or `P <zero> <one> <ten>` for "P zero four twenty", with its count and examples. Cover every shape it finds in `CodeMention.kt` and its tests.

## Compare two dumps

To judge a brief edit, dump the gates before and after the change into two folders, then compare them on the same day:

```
cp -r build/gates /tmp/gates-old                       # dumped before the edit
./gradlew :androidApp:dumpGates                        # dumps the edit into build/gates
python tools/gates/run_gates.py --confirm-spend --ab /tmp/gates-old build/gates --case GS1 --case A4 --runs 10
```

For each run, the runner sends the old request and the new one, and swaps which goes first every run, so drift in the model over the session hits both sides alike. Both sides use the same expectations from `tools/gates/cases`. After each case it prints both pass rates, the difference, and the pooled two-proportion z, and it calls the new side clearly worse or better when z is past 1.96 either way. At 10 runs a side, that takes a gap of 4 passes near the top or bottom, such as 6 against 10, and 5 in the middle, such as 3 against 8. A smaller gap is noise unless more runs confirm it. Without `--case`, it compares every case dumped in both folders and names the ones dumped in only one. It exits 1 when the new side is clearly worse on any case.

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

- `car` is a preset in `GateCar.kt`. `no_car` is a new install with no car in the app and no adapter ever connected, so the facts open the first car's setup. `accord_2016_setup` is a 2016 Honda Accord with a 2.4 L engine and a told odometer, with no missing details, no quick check due, and an adapter seen before but none connected now. `accord_2016_no_engine` is the same car with the engine not known. `accord_2016_engine_missing` is the same car with the engine still missing, so the setup guide asks for it. `accord_2016_never_adapter` is the set-up car with no adapter ever connected. `accord_2016_scanned_p0420` is the set-up car scanned at 9:30 pm two days before the call, with P0420 stored. That is already the next day in UTC, so a UTC date would be one day late. The two frame presets below share that scan. `accord_2016_scanned_p0420_frame` is that car with the freeze frame that P0420 stored saved in that scan. `accord_2016_p0420_cleared_frame` is that car scanned again the day before the call with no codes, so its facts mark P0420 as no longer stored and keep the saved frame. `accord_2016_car_silent` is the P0420 car with OBDLink CX connected now and a car that answers no live request, so the live block is the app's `CarSilent` block. `accord_2016_lean_trim` is the set-up car scanned with no codes, with OBDLink CX connected now and live values that put long term fuel trim bank 1 at +10.2 %. `accord_2016_normal_lean_side` is that car with the same trim at +9.4 %, which is normal and on the lean side. `accord_2016_cold_lean_side` is the +9.4 % car with its coolant at 45 °C. `accord_2016_driving` is the set-up car scanned with no codes, with OBDLink CX connected now and live values of a highway drive: 92 °C coolant, 100 km/h, 2,200 rpm, and bank 1 trims of +1.6 % short term and +3.1 % long term. `accord_2016_driving_hot` is that drive with the coolant at 117 °C, and `accord_2016_driving_lean` is that drive with the long-term trim at +15.6 %. All of these build the live block with the app's own `liveWindow`. `accord_2016_logbook` is the set-up car with two entries in its maintenance log, #1 brake pads and #2 an oil change that cost 55. `accord_2016_adapter_in_corolla` is the set-up car with OBDLink CX connected to another car, whose VIN says that it is probably the garage's 2019 Toyota Corolla. `accord_2016_adapter_in_no_vin` is the same with a car that gives no VIN. `accord_2016_scanned_clean_today` is the set-up car scanned 20 minutes before the call with no codes. Every preset reads its dates in America/Los_Angeles.
- `recall` is what Otto remembers when the call starts, and every case has one. `"off"` is a build with no memory, as release builds and the iPhone build are today, so the brief carries no notes. `"unreadable"` is a memory file that could not be read. An object lists the notes: `user` for facts about the user, `car` for facts about the case's car, `issues` for its open issues, `calls` for its call notes, each a list of text, and `unread`, a count of calls whose notes are not ready. Every note is dated three days before the call.
- `user_name` is optional. It is what the app holds for the user's name when the call starts: `"not_asked"`, `"declined"`, or the name itself. Without it the user has declined. Only a known name adds a line to the car facts.
- `voice` is optional, `"standard"` or `"singaporean"`. It is the voice that Otto speaks in, and the Singaporean one adds its car words to the brief.
- `history` is the earlier turns. Each earlier turn ends with Otto's words. The history can open with `otto` steps before the first `user` step. These are Otto's opening words, such as the introduction or a setup question, and the dumper adds each to the conversation as the call opening does, with no model round. A `tool` step is a call that Otto made, with the answer the tool gave, and it holds only `tool`, `args` and `response`. A `parallel` step is one model step that made two or more calls at once. It holds only `parallel`, a list of tool steps in call order, and the dumper replays them as one model reply with every call, then the answers in that order. An `app` step holds words that the app says itself with no model round, such as "Okay, what went wrong?" after the user asks to report an issue. The dump fails when the app says anything else. The dumper cannot replay `consult`. A `send_feedback` step holds only `tool` and `args`, and an `app` step with the app's read-back follows it. A step for `watch_drive`, `manage_car`, `control_app`, `forget`, `clear_codes`, `delete_service`, or `set_service_interval` holds only `tool` and `args`, with no `response`, because the app answers it with its own text. The garage of `manage_car` holds the Accord and a 2019 Toyota Corolla, and nothing in it changes. A `use_another_car` or `use_garage_car` step holds only `tool` and `args`, with no `response`, because the app answers it: the dumper runs the switch through `CallCarTools`, so the answer and the car facts after it are the app's own. A `connect_adapter` step with no `response` is a read of the guest car, and the app answers it too: the dumper runs it through `CallCarTools` with the guest read that `guest_read` names.
- `guest_read` names a preset in `GateGuestRead.kt`, and it comes with a `connect_adapter` step that has no `response`. `pacifica_2019_p0300_frame` reads a 2019 Chrysler Pacifica with a 3.6 L engine, decoded from its VIN, with P0300 stored and the freeze frame P0300 stored at idle on a cold engine. `accord_2016_vin` reads a VIN that matches the garage Accord, so the read files to the Accord. `camry_2017_recently_cleared` reads a 2017 Toyota Camry with a 2.5 L engine for a pre-purchase check, with no codes, 12 km and 3 warm-ups since the codes were cleared, 3 of 8 readiness monitors not complete, and 112,654 km on the odometer. `camry_2017_permanent_p0420` reads the same car with P0420 as a permanent code only, 850 km and 40 warm-ups since the clear, and 1 of 8 monitors not complete. After any of these reads, the car facts name OBDLink CX as connected now.
- `start_on` is optional. It names the car the call starts on, instead of the garage car. `guest_unknown` starts the call on a guest car with no details and the reason other, the same car that Call Otto starts on when Other car is picked and nothing is typed or read yet. The dumper passes it to `CallCarTools`, as `OttoCall` does, so the history needs no `use_another_car` step.
- `allowed: true` replaces `user` for a final turn where the user tapped Allow on Android's prompt and said nothing. The final turn is then the app's own `AppNoticed` turn, `ModelMessage.AppNoticed.BluetoothAllowed`, reached through `SetupRetry.allowed()` as on the call screen. It needs `carry_on`, because the app answers the tap only when it owes a connect.
- `noticed` replaces `user` for a final turn where the drive watch raised an alert and the user said nothing. It lists the alerts, each an object with one field: `{"overheating": 117.0}` with the coolant in °C, `{"overheating_earlier": 117.0}` for overheating raised more than a minute before its turn, which the app tells as a reading from earlier, `{"new_codes": [{"code": "P0301", "kind": "pending"}]}` with `stored` or `pending` for each code, `{"trim_moved": {"bank": 1, "from": 3.0, "to": 15.0}}`, `{"trim_beyond": {"bank": 1, "total": 27.0}}`, or `{"car_silent": true}`. The dumper turns each into the app's `CarAlert` through `toCarAlert`, in US units, so the final turn is the app's own `AppNoticed.Drive` text, sent with the tools declared but withheld, as the app sends it. Only overheating speaks unasked, so any other alert needs a `watch_drive` step with `"watch": "on"` in the history. `"noticed": "car_moved"` is the turn that the app starts when the adapter moves to another car, so it needs one of the two presets above whose adapter is in another car. A `noticed` case takes no `turn` and no `carry_on`. The history can hold a `noticed` step too, in place of a `user` step, for an alert Otto was asked about before. Otto answers it with one `otto` step. Its optional `heard` field is how many characters of that reply the user heard before a hold or a cut, and the dumper trims the reply to them as the app does, so `"heard": 0` leaves no Otto words, as for a turn the app asks again.
- `turn` is optional. It lists the tool steps that Otto takes after the final `user` line, inside that same turn, in the same shape as a `tool` or `parallel` step in `history`. The dumped body is then the request after the last tool answer, where Otto must speak, so `turn` holds no `otto` step. It holds at least one step and at most one fewer than the rounds a turn allows, which is `ModelAndTools.MAX_ROUNDS`. Without `turn`, the body ends on the user's words.
- `looked_up` is optional. It lists the tool steps that the app runs by itself after the final user words, before the model's first round, in the same shape as a `tool` step in `history`. The app looks up `code_playbook` when the user asks about the codes on the car, or about the cause, the fix or the cost of a code that Otto just named, or says the guided test is done. It looks up the other tools in `LookUpsAhead.TOOL_NAMES` when the user's words ask for them, such as `repair_guide` for "Can you walk me through changing the cabin air filter?" See [look-ups before the model asks](../../docs/architecture.md#look-ups-before-the-model-asks). The dump fails when the app looks up something that the case does not script.
- `carry_on` is optional. It scripts the connect that the app owes after a Bluetooth permission stop, which `SetupCarryOn` runs before the model's first round of the final turn. It holds `stopped_on`, a `SetupStop` that waits for the permission (`PermissionMissing`, `PermissionInAndroidSettings`, or `PermissionInIphoneSettings`), and `then`, what the owed connect answers: `{"connected": "<adapter>", "codes": [{"code": "P0420", "meaning": "..."}]}`, with `[]` for no codes, or the name of another `SetupStop`. The dumper builds a `SetupRetry` over a scripted setup and makes the stopped connect just before the final turn, so the dumped body carries the app's own `AppRan` text after the user's words. When `then` connects, the car facts name the adapter as connected now, the car as scanned on the call day with those codes, and the live block as starting.
- `expect` holds any of these rules. A run passes only when every rule holds. The rules read the reply without its tone tag.
  - `reply_matches`: regexes that must all match.
  - `reply_not_matches`: regexes that must not match.
  - `tool_called`: a tool the reply must call.
  - `tool_args`: a map from a tool name to its arguments, each with a regex. One call to that tool must match them all. An argument that the call left out reads as empty text, so `"^(false)?$"` passes when it is left out or false.
  - `no_tool_call`: `true` when the reply must call no tool.
  - `tool_call_count`: a map from a tool name to the exact number of calls the reply must make to it, from 0. One reply can hold parallel calls, and each one counts.
  - `tone`: the tone tags that pass, with `none` for no tag.
  - `max_words`: the most words the reply may hold, a whole number from 1. The runner counts them as in the word count that it prints.
- `min_passes` is optional. Without it, every run must pass. With it, a run of more than `min_passes` runs needs `min_passes` passes, and a shorter run needs all but one, and at least one.

A change to `expect` or `min_passes` needs no new dump. A change to anything else does.

### Refresh a tool answer

A `response` is a copy of the text the app gives the model for that tool, so it goes stale when the app's text changes. PA and PC copy the `connect_adapter` answer for a stopped setup: the `SetupReport` words "The adapter is not connected." and then the `nextStep` of the `SetupStop` entry, `PermissionMissing` for PA and `PermissionInAndroidSettings` for PC, from `SetupReport.kt` and `SetupStop.kt` in `shared/voice/src/commonMain/kotlin/app/otto/voice/`. PB2 and PD copy the `PermissionMissing` answer into their history, and PC2 copies the `PermissionInAndroidSettings` one. NF1 and NF2 copy the `NoAdapterFound` answer into their history. `GateBodyTest` fails when any of these copies differs from the app's text. When it changes, join the entry's strings into each copy, write `${OttoTool.ConnectAdapter.toolName}` as `connect_adapter`, and dump again.

H10 copies the `code_playbook` answer for P0420 on the 2016 Accord with no adapter connected, and H14 copies the `repair_guide` answer for that car, which has no checked guide. AT3 copies the `troubleshoot_app` answer about notifications. `GateLookUpTest` fails when any of these copies differs from the app's text. Paste the new text from the failure, and dump again.

K1 and AC2 copy the `look_up_known_issues` answer for records that are still loading, the `KnowledgeLookup.Loading` branch of `KnownIssuesReport.of` for the 2016 HONDA Accord. ES2 copies the `edit_service` answer that holds a mileage back, from `EntryDoubt.held`. No test checks these copies, so copy the text again by hand when the app's text changes, and dump again.

## Distil cases

A distil case checks what the after-call distil keeps from one written call: the user profile, the memory rules, and the diagnosis. The distil runs on Claude Haiku 4.5 on Bedrock, so its cases take the same `AWS_BEARER_TOKEN_BEDROCK` and `BEDROCK_REGION` settings as the gates with `--stand-in`. Each case in `tools/gates/distil_cases` holds the car's name, or `null` for no car in the garage, the `known_profile`, the `diagnoses` that are not settled, if any, and the call's `lines`, each a `user` or an `otto` line. `DistilDump` builds each body with the app's own `DistilRequest.body`, with no known memories.

```
./gradlew :androidApp:dumpDistils
python tools/gates/run_distils.py --confirm-spend                     # every case, 3 runs each
python tools/gates/run_distils.py --confirm-spend --case CH1 --runs 5
```

The runner sends each body to Bedrock's non-streaming Converse API, as the app does, only over https or to this machine through `--endpoint-url`, with no redirect followed. The body forces the `remember_call` tool, and the runner reads that tool's input as the answer. It prints one line for each run: the case, the run, PASS or FAIL with the reason, the profile the answer set, the number of changes, the diagnosis as codes and kinds, and the first 80 characters of the note. `expect` holds any of these rules.

- `profile`: a map from a slot to the value it must hold.
- `profile_absent`: the slots the answer must not set.
- `changes_not_matching`: regexes that must not match the note or any change's text.
- `most_changes`: the most changes the answer may hold.
- `diagnosis_codes`: the trouble codes the diagnosis must hold, in any order.
- `diagnosis_first_kinds`: the `RepairKind` wire names that the diagnosis's ranked kinds must start with, in order.
- `diagnosis_symptom`: the symptom, such as `leak`, that a diagnosis with no trouble code must hold.
- `repairs`: the exact list of repairs the answer must report, each with the `number` of the case, the `kind`, and `worked`. An empty list means none, and an answer of `no_news` for a case counts as none.
- `diagnosis_absent`: `true` when the answer must hold no diagnosis. A case sets this or the rules above, not both.

The runner reads the diagnosis as `DistilAnswer` does, so an answer with no kind, or with neither a trouble code nor a symptom, holds no diagnosis. `DistilCases` refuses a case whose expected codes or kinds the app could not produce.

`min_passes` works as it does for the gates. The runner exits 1 when a case passes fewer runs than its threshold, and 2 when it cannot run.

Cost, estimated on 2026-12-19: a body is about 3,500 characters, so about 900 input tokens, and the tool's schema and Bedrock's tool prompt add about 600 more. An answer is about 150 output tokens. At the Haiku 4.5 prices in `prices.py`, that is about $0.0025 a request. The diagnosis field adds about 550 input tokens, for about $0.0033 a request, so 25 cases at 3 runs cost about $0.25. `--cap` defaults to $0.40 here. Nobody has measured a run yet.

## Test

`GateBodyTest` builds every case in the normal unit tests. `python tools/gates/run_gates_selftest.py` tests the runner against fakes of Anthropic's Messages API and Bedrock's Converse API on localhost, which `fake_services.py` holds, and `python tools/gates/code_spellings_selftest.py` runs the spelling counter against the same fakes. `python tools/gates/run_distils_selftest.py` tests the distil runner against a fake Bedrock Converse API on localhost. CI runs all three.

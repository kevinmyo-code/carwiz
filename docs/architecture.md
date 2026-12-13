# Architecture

This page says which part of Otto runs where. Kevin set the main choices on 2026-12-11. They are recorded under "Decided" in [the open decisions](open-decisions.md). Where this page recommends something that is not decided, it says so.

## The phone owns Otto

The Android app holds everything that a voice turn needs:

- The voice cascade: streaming speech-to-text, a text model, and text-to-speech, all on Gemini with one API key. It reuses LEGION's phone pipeline. Otto does not use a speech-to-speech model, the Gemini Live API, or LiveKit.
- Otto's turn logic, his tools, and his prompt.
- The garage, the scans, the codes, and the telemetry. OBD data stays on the phone first.
- The adapter link over Bluetooth Low Energy.

The phone reaches Gemini through the backend, which holds the key and forwards each call. Kevin ruled this on 2026-12-12, because Gemini ephemeral tokens work only with the Live API. The added hop must be measured against the 1,000 ms turn gate once the backend is deployed. See #82.

## The backend holds keys and limits

The backend is a Rails app. Its first jobs are small:

- Hold the vendor keys and forward the phone's vendor calls with them. Kevin ruled on 2026-12-12 that Rails forwards the cascade's Gemini calls: speech-to-text, the text model, and text-to-speech. No key ships in the app. See #82.
- Check that a request comes from a real install, with Play Integrity on Android.
- Count usage per install and enforce limits.
- Store voice turn transcripts. See the next section.
- Accounts and sync. See the next section.
- Otto's memory, as part of the synced data.

Kevin decided on 2026-12-11 that the backend follows Simple AI's stack, so that he learns it: Rails on AWS, with Postgres, and S3 for files.

- Files are the logbook receipts, their photos, and the shareable logbook. The phone uploads each file straight to S3 with a short-lived presigned URL from Rails Active Storage, so files never pass through the Rails server.
- Kevin decided on 2026-12-11 that Postgres runs on AWS RDS, `db.t4g.micro`, Single-AZ, encrypted at rest. It costs less than the encrypted $30 Lightsail database plan. A Lightsail container reaches RDS privately through Lightsail VPC peering. No AWS page names container services, but [the private path test](aws-setup.md#test-the-private-path) passed on 2026-12-12, so the database has no public address.
- Kevin decided on 2026-12-11 that Rails runs on AWS Lightsail containers, to save cost while Otto has about 5 users. [The running costs](recommendations/running-costs.md) compare it with ECS on Fargate, which is not chosen.
- The phone calls Rails when the app opens, so a cold start of the Rails container is not felt during a call.

The backend lives in the same repository, in a `backend/` folder with its own build and its own CI job, next to `androidApp/` and `shared/`. Kevin started it on 2026-12-11. Today it registers installs, checks their token, counts voice turns against a daily limit, stores turn records, and relays the cascade's Gemini calls with the key. [The backend readme](../backend/README.md) lists the endpoints, and [the Gemini relay](../backend/README.md#the-gemini-relay) says what each relayed call checks and logs.

## Accounts and sync

Kevin decided on 2026-12-11 that users sign in with Google or Apple only. The app stores no passwords. A user who signs in on another device gets everything back: the garage, OBD history, maintenance, Otto's turns, and Otto's memory.

- The phone keeps the main copy. It saves locally first and syncs changes in the background, so Otto stays fast and works offline.
- Readings may sync at a coarser resolution than the phone keeps. Recommended, not decided.
- The backend encrypts the data at rest. "Delete my account" wipes everything on the backend and the phone.

## Otto's memory

Kevin decided that Otto has a memory. After each call, Otto saves:

- A few short facts about the user, such as "does their own oil changes".
- Open issues for each car, such as a vibration that the user reported.

At the start of the next call, Otto follows up on an open issue and checks it against a fresh scan. For example: "Hey, how did that vibration on the GTI go? Still vibrating? I don't see any codes." The memory stays small, so the prompt stays small and turns stay fast. Users can see and delete what Otto remembers.

## Voice turn records

Kevin decided to keep voice turn data for training and audit, as transcripts only. No audio is recorded.

Each turn record holds:

- The transcript text of the user and of Otto.
- Otto's tool calls and their results.
- The time spent in each step of the turn.
- The model and the prompt version.
- The VIN as a keyed hash. The phone sends the VIN over TLS, and Rails stores only its HMAC-SHA256 under a key that never leaves the server. A plain hash of a VIN can be brute-forced, and this one cannot without the key. Kevin ruled this on 2026-12-12.
- No location.

The phone writes each turn on the phone, then uploads the records in batches to Rails after the call, so the upload never slows a conversation. Rails stores them in Postgres. The backend side is `POST /turn_records`, described in [the backend readme](../backend/README.md#turn-records). It stores records and deletes none. It must not reach testers until Kevin rules on the open points below.

Kevin ruled on 2026-12-12 that training use is on by default, with a "Help improve Otto" switch to turn it off, that each transcript is deleted after 1 year, and that no audio is kept. The backend does not delete records after 1 year or read the switch yet, so the endpoint still must not reach testers.

Recommended, not yet decided:

- "Delete my data" removes every record of the user, on the phone and on the backend.
- A lawyer reviews the training consent before launch.

## Call history on the phone

Past calls and Transcript read `CallHistory` in `shared/voice`. It keeps every ended call in `past-calls/calls.json` in the app's files folder and reaches the file only through its `PastCallsFile` port, which `FileText` in `androidApp` implements. `PastCallsFolder` in `androidApp` names the `past-calls` folder, and every file the history writes stays inside it. Kevin ruled on 2026-12-12 that call history is stored on the phone first.

- `CurrentCall` saves a call when it ends, whether by Hang up on the call screen, Hang up in the notification, or a dropped call. The app then shows the toast "Call saved to Past calls", or "Otto could not save this call" when the write fails.
- A saved call holds its start time, the car's name at the start, its length, and its lines. Each line holds the speaker, the words, and the call time when the line started. A photo is kept only as "Photo sent to Otto". The image and the audio are not kept.
- Each load and each write drops calls that started 365 days ago or more (`TRANSCRIPT_KEPT_FOR`) and rewrites the file. The app loads the history when it starts, so a transcript older than a year stays on the phone only until the app next starts or saves a call.
- A file that cannot be read shows as an error on Home and Past calls, never as "No calls yet". The next saved call or delete sets the unreadable file aside through the `UnreadableCallsCopy` port, then starts a new history. If the copy cannot be written, the save fails and the unreadable file stays. Only one copy is kept: a later unreadable file replaces it. `UnreadableCallsFile` in `androidApp` implements the port.
- "Delete all calls" deletes the set-aside copy too. Each load deletes a copy set aside 30 days ago or more, because the copy exists only for short-term recovery. The calls inside a copy cannot be read, so their start times are unknown, and the 30-day limit keeps any of them from outliving the 1-year rule by more than 30 days.
- The user deletes one call from its Transcript or every call from Past calls. Each delete rewrites the file at once. When the write fails, the calls stay listed and the app shows the toast "Otto could not delete this call" or "Otto could not delete your calls".
- Android backup and device transfer leave the `past-calls` folder out, by Kevin's ruling of 2026-12-12. `res/xml/data_extraction_rules.xml` covers Android 12 and later, and `res/xml/full_backup_content.xml` covers older Android. The garage, the scans, and the settings still back up and restore. `PastCallsBackupTest` fails if the history writes a file outside the folder or if either rule file changes what it leaves out.
- `SavedHelpImprove` in `androidApp` keeps the "Help improve Otto" choice, on for a new install. Nothing uploads a transcript yet, so the choice is only stored.

Call history and the voice turn records hold the same words for different jobs. Call history is the user's copy on the phone, one entry per call, and the user can delete it. A turn record on the backend is one row per turn, for training and audit. The phone does not upload turn records yet. When it does, the upload must skip calls made while "Help improve Otto" is off, and deleting a call on the phone does not reach the backend, which deletes no records and has no call id to match them by.

## Fast turns

Kevin wants Otto's turns faster than LEGION's. LEGION's median time to first audio was 1.9 s for a chat turn and 2.5 s over all turns. On 2026-12-11 Kevin named where the savings come from, as in LEGION's speed work. The vendor is not the main lever: LEGION's drive logs reportedly put Gemini text-to-speech at about 0.78 s from request to first audio (`DeadAir.CLOUD_FIRST_AUDIO_MS`, not rechecked here).

Every voice ticket is measured against these four speed rules. The phone logs a timing mark at each step of each turn, as LEGION does, and CI gates the total.

| Rule | What it means for Otto | How it is measured |
| --- | --- | --- |
| Good end of turn | Detect the end of the user's speech early and start the model then. Barge-in stops Otto at once. | Time from the user's last word to the end-of-turn mark. Barge-in stop time. Both per turn. |
| Proper model routing | A small, fast model answers most turns. A turn goes to a larger model or a second call only when it needs one. | Share of turns that need a second model request. Model time to first token per turn. |
| Clean tools and data | About five tools with tight inputs. One short, fixed prompt and tool list that the provider caches. Tool calls read local data without slow queries. | Cache hit rate. Prompt tokens per turn. Time spent inside each tool call. |
| Preloaded facts | When the adapter connects, the phone reads the codes and looks up their meanings before the user speaks. The car's codes and data stay in the model context and update with each new scan, after the cached fixed prompt. Otto never fetches them mid-turn. | Share of turns answered with no adapter read or car-data fetch during the turn. |

Short spoken answers help every rule: text-to-speech starts on the first sentence, and Otto offers more instead of reading it all.

Kevin set the target on 2026-12-11: the average turn takes about 1 second, from the user's last word to the first word of Otto's real answer. Otto is lean and talks only about cars, so the turn can stay that short.

- The speed check in CI gates that average over a scripted call with fake vendors, at 1,000 ms. LEGION's gate timed a recorded acknowledgement clip instead.
- Each Gemini call goes through Rails, so every turn pays a hop that the fake vendors do not. Measure it on a real phone against the 1,000 ms gate once the backend is deployed. #82 holds the measurement plan.
- "Otto here!" is pre-recorded audio, with several variants picked at random so it does not sound canned. It plays the moment the user taps call. Until the clips are recorded, Otto speaks a fixed greeting through text-to-speech instead. See the opening row in [the voice module layout](#voice-module-layout-checkpoint-2).
- Where a filler is needed, it is also a pre-recorded clip with variants. A filler never counts as the first word of the answer.

## The adapter link stays open

Kevin ruled on 2026-12-11 that the app stays connected to the adapter after a scan, as LEGION does. `AdapterLink` in `shared/garage` holds one open link and one ELM327 session for the adapter the user picked.

- A scan reuses the open link and session. The adapter is set up once per connect. The car search runs again only after a scan that found no car.
- When the link drops, `AdapterLink` reconnects after 5 s and doubles the wait after each failed try, up to 2 min. It logs each try under `Otto/Ble`. A scan during the wait tries at once. The backoff comes from LEGION's `ObdBluetoothManager.reconnectDelayMs`.
- Reconnects stop when the user picks another adapter, picks Disconnect, or the link is `Lost`. Disconnect is on the garage's link line and in the background notification. It calls `AdapterLink.release()`, which closes the link and sets the state to `Idle`. A first connect that fails ends as `Lost`, and so does a device that turns out not to be an adapter. The app has no way to forget an adapter yet. When it gets one, forgetting calls `release()` too.
- While the link is connected, the app scans the car every 5 minutes, right after a reconnect, and right after a `Paused` link connects again. A refresh is filed only when it read the stored codes and found something new, so an engine-off read never replaces the last good scan. A refresh only uses a link that is already open. It never connects, cuts a reconnect wait short, or swaps the adapter the user picked.
- Otto's car context is `carSnapshot` in `androidApp`, built from the selected car's latest scan. It follows the garage, so a voice turn never reads the adapter.
- `CarWatch` saves the held adapter through `SavedHold`, in `held-adapter.json`, and clears it on Disconnect or `Lost`. When the process starts again with an adapter saved, `CarWatch` holds it again, unless the user has already picked an adapter or picked Disconnect. A restored link that cannot connect ends as `Lost`, like any first connect.
- The link talks to the adapter only while the app is on screen or `OttoService` is in the foreground with the `connectedDevice` type. `LinkGate` in `androidApp` tracks both. At any other time the link is `Paused`: it closes the BLE connection, stops the refresh, keeps the saved hold, and reconnects when the app opens or the service reaches the foreground. Only a held link pauses. A link that is `Idle` or `Lost` stays as it is when the app or the service comes and goes, and only a new scan or pick connects it again.
- `CarWatch` in `shared/garage` holds the link, the scanning, and the 5-minute refresh for as long as its scope lives. `OttoApplication` holds the one `CarWatch`, so the link stays open after the user leaves the app. The garage view model only observes it. See [Calls and the link in the background](#calls-and-the-link-in-the-background).

## What Otto knows about each car

Kevin ruled on 2026-12-12, in #93, that Otto needs a car's critical details before it can diagnose: the make, the model, the year, the engine, the fuel type, and the odometer. Engine and fuel type come from the VIN decode when the decode gives them. Otto asks for the odometer again when the last reading is more than 30 days or more than 1,000 miles old.

- `CarDetails`, `Engine`, `Fuel`, `OdometerReading`, and `criticalGaps` are in `shared/model`, so the call-start check in `shared/voice` can use them. `criticalGaps` lists each critical detail that is missing and marks the odometer stale when the newest reading, told or read from the car, is more than 30 days old. A reading exactly 30 days old still counts as fresh. See [The odometer from the car](#the-odometer-from-the-car) for what became of the 1,000-mile part.
- `VinDecoder` in `shared/garage` is the port for a VIN lookup. A lookup ends as `Decoded`, with null for each detail the service has no data for, as `UnknownVin`, or as `Failed` when the service cannot be reached or answers with something unreadable. The port takes a `Vin`, so a VIN that is not 17 valid characters never reaches it.
- `VinDecoding` in `shared/garage` watches the garage. It looks up each car that has a VIN and no `Decoded` or `UnknownVin` result, once per run. `OttoApplication` starts a new run each time the app comes on screen. A typed VIN, a VIN read by a scan, and a car saved before the lookup existed are all covered. A `Failed` lookup is saved and tried again on the next run. The result and the last odometer reading are saved on the car in the garage file.
- `VpicVinDecoder` in `androidApp` calls the NHTSA vPIC `DecodeVinValues` endpoint. vPIC needs no key and no registration. It sends only the VIN, and only to vPIC. vPIC answers HTTP 200 even for a VIN it cannot decode, and its error code 1 (a wrong check digit) still comes with full data. The adapter therefore judges the answer by its fields: no make, model, or year means `UnknownVin`. A blank or `Not Applicable` field stays unknown, so Otto asks for it. A wrong check digit is kept on the result and shown on the dashboard, because a typed VIN with a typo can decode as another car.
- vPIC gives the engine as `DisplacementL` and `EngineCylinders`, and the fuel as `FuelTypePrimary` and `ElectrificationLevel`. A battery or fuel cell car has an electric motor as its engine. A hybrid keeps its combustion engine, and its fuel type is hybrid or plug-in hybrid.
- vPIC has quotas and rate limits that NHTSA does not publish. vPIC decodes model years from 1981 on.
- `Vin.toString` prints only the last four characters, so a logged scan or result never holds the whole VIN. The raw ELM327 log under `Otto/Elm` hides the VIN reply too: it logs only that the reply was hidden and how long it was, late replies included.

### The odometer from the car

#93 left the 1,000-mile rule with no input. Otto now reads the odometer from the car when the car reports it, and stops asking for it while that reading is fresh.

Kevin ruled on 2026-12-12, in #149:

- In a conflict between a told reading and a reading from the car, Otto trusts the car's reading, keeps both, mentions the conflict once, and stops raising it once the user confirms one reading.
- The mileage re-ask is 30 days only for now. The 1,000-mile part waits for a distance source, so `criticalGaps` no longer takes `milesNow`. The signed-off spec, `design/cluster.md`, still states the 30-day or 1,000-mile rule, and the 1,000-mile part waits for that distance source.

How it works:

- `Car.odometer` in `shared/obd` reads service 01 PID A6: 4 bytes, A·2^24 + B·2^16 + C·2^8 + D, in tenths of a kilometre. It first asks the support bitmaps from PID 00 up to A0, with the same code as live data, and asks A6 only when the A0 bitmap says the car has it. The answer is `CarOdometer.Kilometres`, `CarOdometer.NotSupported` when a bitmap says no or the range is missing, or a failed `Reading` on NO DATA or a garbled reply. A failed read is never zero. Headers are off, so a reply from several control units names none of them, and the first answer counts. On CAN the engine unit, 7E8, wins arbitration and normally answers first. Most cars from before about 2019 do not report A6.
- Every scan reads it, as `CarScan.odometer`. A scan saved before this change reads back with no odometer, meaning it was not asked. A scan's reading becomes an `OdometerFromCar`, the same type as the call-start read, only when the scan also read the VIN, and it is saved only on the car with that VIN. A scan without a VIN, common on clones, is still filed under its target for its codes, but its odometer is dropped and the log names only the car's id. A refresh that finds no new codes files no scan but still saves the new reading.
- `FilingTarget` in `shared/garage` says why a scan may land on a car that its VIN does not match. `UserPicked` is a car the user chose in this exchange: a read the user asked for, a claim, or the selected car in a guided connect. [KEVIN: confirm that asking Otto to connect while a car is selected counts as picking that car.] `LastRead` is the car the link last read, which is all a refresh has. A VIN match always wins. Only `UserPicked` may give a VIN-less car the scan's VIN. `LastRead` takes only a scan with no VIN, so codes read from a VIN-less car still go to the last-read car, but it gets no VIN and no reading from them. A refresh whose VIN matches no car is dropped, and the log says so without the VIN. So an adapter moved to an unknown car never gives the last-read car that car's VIN, codes, or mileage. [KEVIN: before this change, a refresh whose VIN matched no car gave that VIN and the scan's codes to a VIN-less last-read car. Now it files nothing until the user asks for a scan, which files it on the car the user picked or offers it as a new car.]
- `CallOdometer` in `shared/garage` asks once when a call starts with the adapter connected, beside `CallReads`. It waits behind a scan the user asked for, as the freeze frame does. A failed read is not asked again in that call, so a car that claims A6 and never answers costs one bitmap chain and one A6 request per call. Only a link that drops during the read is asked again after the reconnect, because the car never answered. When the odometer reads, `CallOdometer` reads the VIN too, and saves an `OdometerFromCar`, which cannot exist without a VIN. `Garage.readOdometerFromCar` saves it on the car with that VIN, through the same match as a scan. A reading whose VIN was not read, or matches no car, is not saved. So an adapter moved to another car never puts that car's mileage on the first one. The log names the car's id, never the VIN. [KEVIN: a call-start reading with no VIN match is dropped.]
- `OdometerReading` holds its source, `Car` or `Told`, and its time. `OdometerReadings` in `shared/model` keeps the newest reading of each source side by side, so a car reading never overwrites what the user said. The garage file keeps the told reading under `odometer`, as before, the car's under `carOdometer`, and the confirmation mark under `odometerConflictConfirmed`. An old file reads as told.
- A car reading of 0 is not saved, so an all-zero reply never outranks a told reading. A car reading above 1,000,000 miles is not saved either. [KEVIN: drop car readings over 1,000,000 miles.]
- Two readings that fail `checkOdometer` against each other, the newer against the older, are an `OdometerConflict`. In a conflict the car's reading is the current one: the one Otto hears first, the one the dashboard shows, and the one a new telling is checked against. The car facts give both readings, say to go by the car's, and ask Otto to raise it once, because the cluster may have been replaced or miles and kilometres mixed up.
- A told reading that conflicts with the car's confirms the conflict, because `save_car_details` holds such a reading back until the user confirms it. A confirmed conflict gets one line that says what the user confirmed and tells Otto not to raise it again. A new car reading in line with the last one keeps the mark. A car reading that jumps clears it, so Otto raises the conflict again only when a reading changes, as Kevin's #68 ruling 9 asks.
- The re-ask goes by the newest reading of either source. In a conflict, a fresh told reading also stops the asking, because asking again cannot settle it.
- The car facts give the current reading in the phone's units, whether it was read from the car or told by the user, and its age in days, such as "41300 miles read from the car on 2026-12-11, today".
- The dashboard shows the current reading with no source label yet. [KEVIN: no source label on the dashboard yet. The CP3 design asks for a line saying where the reading came from.]

Checks on a car, which unit tests cannot cover:

- Scan a 2019 or newer car. `Otto/Elm` logs `> 01A6` and `read odometer: Read(value=Kilometres(...))`. Compare the value with the cluster.
- Scan an older car. The log shows the bitmap requests stopping before `01A6`, and `NotSupported`.
- Start a call with the adapter connected. `Otto/Scan` logs `odometer from the car filed for car` and the car's id. Ask Otto the mileage. He says it came from the car.

## Live data in a call

PRD item 12 has Otto diagnose from live data during a call, parked or driving. Kevin ruled on 2026-12-12, in #108, that road testing has no separate mode, toggle, or screen. It happens inside the normal call, and Otto can offer it by voice. Live values are sampled during every call while the adapter is connected. The app does not limit a call while the car moves.

- `LivePid` in `shared/obd` is the table of live values that Otto reads: engine load, coolant temperature, short and long term fuel trims for both banks, engine speed, vehicle speed, timing advance, intake air temperature, mass air flow, throttle position, the eight oxygen sensor voltages at PIDs 14 to 1B, fuel level, and control module voltage. Each row holds the service 01 PID, a label, a unit, and its SAE formula. Each value stays in the SAE unit, so vehicle speed is in km/h and temperatures are in degrees Celsius. `LiveUnit` says how a value is shown in the phone's units. See [Units](#units). An oxygen sensor's label depends on the car: PID 13 means two banks of four sensors, and PID 1D means four banks of two, so `OxygenSensorLayout` names PID 16 bank 1 sensor 3 or bank 2 sensor 1. A car that reports neither, or both, gets neutral labels such as oxygen sensor 3. `Car.supportedLive` asks the car which PIDs it supports, at PID 00 and then at 20 and 40 while the car says the next range exists, and joins the answers of every control unit. A range that the car claims and does not answer fails the whole answer. A value that the car does not answer stays a failed `Reading`, never zero.
- `LiveRecorder` in `shared/garage` samples while `CurrentCall.calling` is true and `AdapterLink.ready` holds the open adapter. It asks the car once per connect which values it supports, and asks again every 10 s while the car is silent. A scan the user asks for stops that search and runs at once. A car that supports none of the values is not sampled, and the tools say so plainly. Otherwise it reads each supported value in turn, once a second, or back to back when a sweep takes longer. It keeps the last 5 minutes of samples, each with a mark from the monotonic clock and a failed read kept as a failure. The cadence and the sample ages use that clock, so a change to the phone's wall clock does not skew them. A link drop keeps the window, and sampling resumes after the reconnect. Hanging up clears the window, and the next call starts an empty one. `CarWatch` holds the recorder beside the link, so the live reads share the open link and its ELM327 session with the 5-minute refresh.
- `OttoTool` in `shared/voice` is the table of Otto's tools: `read_live_data`, which gives the newest value of each with its age, and `summarize_live_data`, which gives the lowest, highest, and newest value of each over the last 10 to 300 seconds, with when each happened. Each answer names the values that the car does not support, says which reads failed, and says why live data is not available. The two live tools read only the recorded window, so they never wait on the adapter. `read_freeze_frame` and `read_monitor_tests` answer from reads made when the call starts, and wait for a read that is still running. See [Freeze frame and monitor tests](#freeze-frame-and-monitor-tests). `connect_adapter` and `find_obd_port` guide a user with no adapter. See [Setting up an adapter in a call](#setting-up-an-adapter-in-a-call).
- `GarageCarTools` in `androidApp` is the `CarTools` adapter, and the `CarReadings` port through which `OttoTool` reads the car. It builds the car snapshot from the saved garage each time `ModelAndTools` starts a round, so the round after a save sees the saved details. It maps the recorder's window into the `LiveWindow` that `shared/voice` owns. `GeminiTextRequest` declares the tools on every request and sends a tool call's thought signature back in the next round. `GeminiLanguageModel` keys each signature by the call's position in the conversation, so two identical calls keep their own signatures. `ModelAndTools` gives a turn at most three model rounds. The last round sends the tools' answers and allows no more tool calls, which `GeminiTextRequest` sends as function calling mode `NONE`. A model that still calls a tool in that round fails the turn as a vendor failure, so Otto apologises and the call goes on. When Otto said nothing in a round and its tools have not answered after 300 ms, `ModelAndTools` speaks "One moment, I'm checking the car." and keeps waiting, so a turn never sits silent on the adapter. It says the line at most once a turn. The line is spoken but not added to the conversation, so each tool call stays next to its answer. The calls of one round run side by side, and their answers follow all the calls, in call order.
- `OttoTool` also holds `save_car_details`, which saves the make, model, year, engine, fuel type, and odometer that the user tells Otto (#93). `shared/voice` reads the arguments into `CarDetails` and `Miles`, names each value it cannot read or that falls outside its range, and saves through its own `CarDetailsBook` port. The tool's answer tells Otto what was saved, so he can confirm it.
- The odometer parameter is in the phone's distance unit and says so in its name, such as `odometer_kilometres`. `shared/voice` converts it to miles once, and the garage stores miles. The tool's answer and the car facts give readings back in the phone's unit.
- `checkOdometer` in `shared/model` holds back a reading more than 500 miles below the car's last one, or more than 1,000 miles a day above it for the days since, counting at least one day. The answer asks Otto to check the number with the user, and `odometer_confirmed` saves it anyway, for a swapped odometer or a misread last reading.
- When the user does not know a critical detail, Otto sends it in `not_known`. The garage keeps the time on the car, and `criticalGaps` in `shared/model` leaves the detail out for 30 days, after which Otto asks again. The odometer follows its own 30-day rule. Telling the detail later ends the mark. The car facts list these details so Otto does not ask for them, and the brief tells him to help anyway and say when a missing detail limits the answer.
- `GarageDetailsBook` in `androidApp` writes to the selected car with `Garage.hear`, which stamps the odometer reading with the time it was heard. A detail the user tells wins over the VIN decode, so a correction changes the car. With no car in the garage, the first answer adds the first car as "New car". Once both its make and model are known, a car still called "New car" takes them as its name. A name the user gave is never replaced.
- `OttoBrief` tells Otto to give distances, speeds, and temperatures in the phone's units, to use the tools when the user describes how the car runs, to say what the values mean instead of reading numbers out, and that he may offer a short road test by voice. It tells him when to read the freeze frame and the monitor tests, that both are read when the call starts, and to say when a mechanic should look further, such as for misfires on one cylinder or a failed or borderline test. He never asks the driver to look at or touch the phone, and he mentions safety at most once.
- The recorder logs each sweep under `Otto/Live`, with how many values it read and how long the sweep took. Each live read also logs its raw request and reply under `Otto/Elm`.

Checks on a phone, which unit tests cannot cover:

- Start a call with the adapter connected and the engine running. `Otto/Live` logs `sampling N values`, then a `sweep` line about once a second. Note how long a sweep takes on a cheap clone and on an OBDLink.
- Ask Otto what the engine speed is. He calls `read_live_data` and answers with a plausible idle.
- Drive, ask Otto to watch a gentle acceleration, then ask what he saw. He calls `summarize_live_data` and talks about speed, engine speed, and load in a few words.
- Start a call with the ignition off. `Otto/Live` logs that the car did not say which values it supports. Start the engine. Sampling starts within about 10 s.
- On a car with a stored code, ask Otto what the engine was doing when the light came on. He calls `read_freeze_frame` and names the code and a few values. `Otto/Live` logs `freeze frame read for the call` soon after the call starts. Note how long it takes on a cheap clone.
- Ask Otto whether the engine misfires. He calls `read_monitor_tests` and names any cylinder with misfires. Note how many MIDs the car reports, how long the read takes, and how much slower the live sweeps run meanwhile. Ask straight after the call starts to hear the checking line.

### Freeze frame and monitor tests

Kevin ruled on 2026-12-12, in #131, that these two are read in the background when a call starts with the adapter connected, and that the tools answer from that result.

- `Car.freezeFrame` in `shared/obd` reads frame 0 with service 02. PID 02 names the code that stored the frame. A zero code means no frame is stored, which is its own result, `FreezeFrame.NoneStored`. Otherwise the service 02 support bitmaps say which `LivePid` values the frame holds, and each is decoded with the same `LivePid` formula as live data. A value the frame does not hold is never asked, and a value it does not answer stays a failed `Reading`.
- `Car.monitorTests` reads service 06 on a CAN car. The bitmaps at MIDs 00, 20, 40, and on say which monitors report. Each supported MID's reply is split into 9-byte records: MID, test ID, unit and scaling ID, then value, minimum, and maximum. `TestScale` decodes the unit and scaling IDs of SAE J1979 Appendix E, transcribed from [python-OBD's table](https://github.com/brendan-w/python-OBD/blob/master/obd/UnitsAndScaling.py) because the SAE text is paywalled. An unknown ID keeps the raw value and says its unit is unknown. A limit at the end of its scale counts as no limit. Each test gets a `TestVerdict` when it is decoded, in SAE units: not run yet when the raw value and both raw limits are zero, failed when the value lies outside a limit, passed with no limit, passed close to its limit (within 10 % of a non-zero limit), or passed with margin. `MonitorId` and `TestId` name the standard monitors and tests in plain words. Misfire MIDs A2 to AD give each cylinder's count for this drive cycle, test 0C, and its average over the last ten, test 0B. MID A1 gives the same two counts for all cylinders together, as `MisfireTotal`. No misfire MID gets a verdict. A car on an older protocol, where service 06 is maker-defined, gets `MonitorTests.OlderProtocol`, and a car that supports no monitor gets `NoneSupported`.
- `ReadyAdapter.freezeFrame` and `ReadyAdapter.monitorTests` wait behind the car search of a scan the user asked for, as the live reads do. They also wait before each request while a scan runs, so a scan waits at most for the one request already on the link. Between scans they share the link with the live recorder one request at a time, so the live sweeps slow down while they run but do not stop.
- `CallReads` in `shared/garage` runs beside the recorder in `CarWatch`, as `CarWatch.reads`. While `CurrentCall.calling` is true and `AdapterLink.ready` holds the open adapter, it marks both reads in progress, then reads the freeze frame and then the monitor tests once. A read that fails is asked again every 10 s while the call lasts. A read that worked survives a link drop, and a read still missing is marked in progress and runs again after the reconnect. Hanging up forgets both. A tool gets `CallRead.NoAdapter`, `LinkLost`, or `Done` with the reading at once. While a read runs, the tool waits for it up to a limit, and an unfinished read ends as `InProgress`. `GarageCarTools` sets the limit 2 s inside the 10 s tool deadline, so a slow car gives Otto a plain reason instead of failing the turn.
- `FreezeFrameReport` and `MonitorTestsReport` in `shared/voice` write the answers. The freeze frame gives each value in the phone's units, the values it does not hold, and that it is a snapshot read when the call started, not live data. The monitor tests say they were read when the call started, then give the misfire counts by cylinder, such as "cylinder 3 14, the others 0", and the total for all cylinders, then each other test with its verdict and its limits. A test that has not run yet is said to have reported all zeros, which often means it has not run since the codes were cleared. Kevin ruled on 2026-12-12, in #131, that service 06 values follow the phone's units. A unit and scaling ID in degrees Celsius, km/h, or km names its `LiveUnit`, and `MonitorTest.shownIn` converts the value and both limits. Other units stay as they are. Only the numbers are converted, so the verdict does not change with the phone's units.
- Each read logs its outcome under `Otto/Live`, and each request and reply under `Otto/Elm`.

## Setting up an adapter in a call

Kevin asked on 2026-12-12, in #137, that Otto guide a user with no adapter inside the call, with no new screen. [The adapter recommendation](recommendations/obd-adapters.md#what-was-built) gives the design and the choices still open.

- Each model request carries `AdapterSeen`: `Unknown` while the garage loads, `Never`, `Before`, or `ConnectedNow`. `adapterSeen` in `androidApp` builds it from `Garage.adapters` and `CarWatch.state`, and the car facts give it one line. Otto offers the guide only for `Never`.
- `connect_adapter` reaches the radio through the `AdapterSetup` port. `GarageAdapterSetup` in `androidApp` runs `CarWatch.guided`, a `GuidedConnect` in `shared/garage`. It runs the same `Scanning` search and read as the scan screen and uses the link `AdapterLink` already holds, so a call never opens a second link. `Scanning` runs one search at a time for the screen and the guide: a new search, a read, or a dismiss cuts the old one short, and only the running search writes the scan state. `Scanning` also runs one read at a time, and a read never replaces a new car scan that waits for the user to name its car: it returns that scan instead. The tool waits up to 8 s, then says the setup is still running, and the next call gets the same attempt's result. A read without the stored codes is never reported as a working first read. The tool then says the adapter is connected but the first read did not work, because the link stays open. A read from a car the garage does not know is reported as waiting for a name, with its codes or with the note that they could not be read, and the guide does not search while that sheet is open.
- `find_obd_port` reaches the port table through the `PortLocations` port. The table is `checkedPorts` in `shared/garage`, and it ships empty until the test cars are named.
- `AdapterPicks` in `shared/voice` is the one table of adapters that Otto names. `OttoBrief` reads it.

## Known issues in a call

Kevin ruled on 2026-12-13, in #153, that Otto cites recalls and owner complaint counts for the user's car from NHTSA, through the backend. The backend half is in #161 and its readme section on vehicle knowledge. The phone half works as follows.

- `VehicleKnowledge` in `shared/voice` is the port. It takes a `VehicleKey`, which holds only the make, the model, and the year, so nothing else about the car can leave the phone through it. A lookup ends as `Found` with a `KnowledgePack`, as `NotMatched` when NHTSA lists no such model, or as `Unavailable` with a reason. A failure never reads as a car with no recalls.
- A `KnowledgePack` holds the recalls as `RecallCampaign` values and the complaint counts per component as `OwnerReports`. It also holds how the model name matched NHTSA's, the model names NHTSA files the car under, when the backend read NHTSA, and whether that copy is stale. `Evidence` names each kind of finding: `Recall`, `OwnerReports`, and `GeneralKnowledge`, which is the model's own knowledge with no record behind it.
- `KnownIssues` holds one call's lookups. `OttoCall` looks the car up in the background when the call starts. `ModelAndTools` asks again after each tool call, so a make, model, and year that `save_car_details` fills during the call are looked up too. Each make, model, and year is looked up once per call, and a failed lookup is not tried again in that call.
- The packs stay in memory until the call ends. The phone stores none. How long the phone may keep a pack is an open decision for Kevin.
- `look_up_known_issues` in `OttoTool` answers from the call's lookup and never calls the backend inside a turn. If the lookup is still on its way, the tool waits up to 5 s, then says the records are still loading. Its answer marks each finding with its kind. It lists up to 10 recalls, newest first, each with its campaign number, part, defect, risk, and remedy, and whether the maker says to park the car. It gives the complaint total and the 5 most reported parts, each with its count, its newest filing date, and any crashes, fires, injuries, or deaths. It says when the copy is stale, when NHTSA files the car under several model names, and when the records are not available.
- `OttoBrief` holds one rule per `Evidence` kind, written in `KnownIssuesGuide`. Otto states a recall plainly, names the part and the fix, and tells the user to check the VIN, because not every car of a model is included. He gives the campaign number only when asked. He says owner reports are what owners commonly report for the model, with the count, and never a diagnosis of the user's car. He says when an answer comes from general knowledge.
- `BackendVehicleKnowledge` in `androidApp` is the adapter. It calls `GET /vehicle_knowledge` with the install token and parses the answer into the domain types. A `404` with `matched_as: none` is `NotMatched`. Any other `404`, a `401`, a `503`, any other status, an answer it cannot read, a recall not marked `Recall`, or a lost connection is `Unavailable` with its reason. `VendorWiring` picks it when the build has `OTTO_BACKEND_URL`. A build without it answers `Unavailable`, and so does the iPhone build, through `NoVehicleKnowledge` in `shared/ios`.

Checks on a phone, which unit tests cannot cover:

- Start a call about a car whose make, model, and year are saved, and ask about recalls. Otto calls `look_up_known_issues`, names a recall's part and fix, and tells you to check the VIN. Compare with the NHTSA recall site.
- Start a call for a new car, give its make, model, and year, then ask what owners report. Otto gives counts as what owners commonly report, not as a fault in your car.
- Save a model that NHTSA does not list, such as a model sold only outside the US, and ask about recalls. Otto says he has no record for it, not that it has no recalls.

## Units

Kevin ruled on 2026-12-12, in #118, that units follow the phone's region, with no unit setting. A phone set to the United States gets miles, mph, and degrees Fahrenheit. A phone set to the United Kingdom gets miles, mph, and degrees Celsius. Every other region gets kilometres, km/h, and degrees Celsius. Otto speaks and the app shows the same units.

- `Units` in `shared/model` is the table of the two choices, US customary and metric. Each distance, speed, and temperature unit holds its symbol, its spoken name, and its conversion from what is stored: the odometer in miles, speed in km/h, and temperature in degrees Celsius.
- `Units.ofRegion` maps a two-letter region to its units, and every other region to metric. `unitsFor` in `androidApp` reads the region of a `Locale`, and the iPhone app reads the region of the current `NSLocale`. Only the region counts, so `es-US` gets miles and `en-CA` gets kilometres. A locale with no region gets metric. `OttoApplication` chooses the units once, from `Locale.getDefault()`, when they are first needed.
- The units reach each consumer through its constructor or its parameters. `GarageCarTools` converts each live sample through `LiveUnit` as it builds the live window. `GeminiLanguageModel` passes them to `OttoBrief.instructions`. `CarDetailsSection` shows the odometer in the chosen distance unit.
- The garage file keeps the odometer in miles. The car reports it in kilometres, and `DistanceUnit.Kilometres.toMiles` converts it once, when the garage saves it.

## Calls and the link in the background

Kevin ruled on 2026-12-11 that a call keeps running when the user locks the screen or opens another app, like a phone call, and that the adapter link stays on in the background so Otto can alert the driver. See #52.

- `OttoApplication` owns the live call (`CurrentCall`) and the link (`CarWatch`). The call and garage view models only observe them, so leaving a screen ends neither. The call screen keeps the screen on while it is shown. Kevin ruled on 2026-12-11 that a call behaves like a phone call: Back on the call screen returns to the garage or the dashboard, and the call keeps running. While a call is on and its screen is hidden, the other screens show an "On a call with Otto, tap to return" bar. Only Hang up, on the call screen or in the notification, ends the call. Back on an ended call closes it.
- One foreground service, `OttoService`, keeps the process alive. `BackgroundWork` derives what it must do from the call and the link. It runs with type `microphone` while a call in Speaker or Earpiece is on, and adds `connectedDevice` while a link is held: connecting, connected, reconnecting, or paused. A chat-only call with no link runs no service, because it needs neither type.
- Its ongoing notification says "Call with Otto" with a Hang up action during a call, and "Otto is watching <car>" with a Disconnect action otherwise. The car is the selected car. With no car selected, it is the adapter's name, or its address when it has no name. Tapping it opens the app and shows the call screen when a call is on.
- Hang up in the notification ends the call and keeps its transcript on the call screen. Hang up on the call screen ends the call and closes the screen. Ending the call drops the `microphone` type. Releasing the link with no call on stops the service and removes the notification.
- The app starts the service only when background work begins, which is always a user action in the app, so Android 12 and later allow the start. A spoken call implies the microphone permission and a held link implies the Bluetooth permission, so the Android 14 type rules hold. A start or type that Android refuses is logged and tried once more. If Android refuses it again, the service stops, and every screen shows a notice that Otto may stop when the user leaves the app. The notice stays until a later start works or the background work ends.
- On Android 13 and later the app asks for `POST_NOTIFICATIONS` when the user starts a call or a scan. The service runs without it, and Android still lists it in the Task Manager. While notifications are off, the call screen and the held link say so and offer the app settings.
- The service logs under `Otto/Voice` during a call and `Otto/Ble` otherwise. The notification actions log the same way.
- The service returns `START_STICKY`, so Android restarts it after it kills the process. Android 12 and later may refuse the foreground start after such a restart. The link then stays `Paused`, and opening the app starts the service again and reconnects.
- The service creates its notification channel each time it is created, which is safe to repeat. The channel has low importance, so it makes no sound.

Checks on a phone, which unit tests cannot cover:

- Lock the screen and open Maps during a Speaker call on Android 11 or later. Otto keeps hearing and answering.
- Take a photo during a call. The camera opens, the call carries on, and the photo reaches Otto.
- Press Back during a call. The garage shows the call bar, Otto keeps listening, and tapping the bar returns to the call.
- Press Back during a call, then tap the notification. The call screen opens.
- Hang up and Disconnect from the notification, from the lock screen and from the shade.
- With the link held and no call, leave the app for 15 minutes. The 5-minute refresh still files scans.
- Deny notifications on Android 13 or later, then start a call and leave the app. The call carries on, and the Task Manager lists Otto.
- On Android 14 or later, check that the service starts with both types and that logcat shows no foreground service type error.
- Swipe Otto away from Recents during a call. The call and the notification stay.
- With the link held and no call, leave the app and kill its process on a debug build with `adb shell run-as app.otto kill $(adb shell pidof app.otto)`. The link comes back with its notification, or stays `Paused` with no BLE traffic until the app opens.
- Repeat a Speaker call, Back, the notification tap, Hang up and Disconnect on one phone with Android 8, 9 or 10. These versions route audio through `SpeakerphoneRouting`, and Android 8 and 9 start the service with no foreground service type.

## Screen design

Kevin signed off the app's look on 2026-12-12: the Cluster style, in dark and light. [The Cluster design spec](design/cluster.md) holds the rules, the colour, type, shape, and spacing tokens, the components, and every screen. A Compose change to the look or to a screen follows it. The theme code is in `androidApp/src/main/kotlin/app/otto/theme/`: `OttoColors.kt`, `OttoType.kt`, `OttoShapes.kt`, and `OttoSizes.kt` hold the tokens, and `OttoStyle.kt` bundles them. The user picks dark, light, or the phone's setting in Settings > Appearance, and `settings/SavedAppearance.kt` keeps the choice.

## Voice module layout (Checkpoint 2)

LEGION's voice loop runs through `service/cascade/CascadeSession.kt`, which has 5,803 lines and Android imports. It holds the mic, speech-to-text, turn rules, the model loop, speech out, fillers, and timing in one class. Otto does not port that file. Its jobs are split across a small call coordinator and the parts below, each with one job.

The call coordinator only routes audio, text, and events between the parts. It holds the call state, such as listening, thinking, or speaking. It does no audio math, calls no vendor, and holds no prompt text. A new behavior goes into a part, never into a branch in the coordinator.

Most parts live in `shared/voice`, a Kotlin Multiplatform module, behind interfaces that `shared/voice` owns. Only audio I/O and vendor SDK glue are platform code. The coordinator depends on the interfaces only.

| Part | Job | Platform code | LEGION source to adapt |
| --- | --- | --- | --- |
| Audio capture and playback | Mic frames in, reply audio out, audio routing. | All of it, behind `shared/voice` interfaces. | `CascadeMic.kt`, `ReplyPlayer.kt`, `turn/CallAudioMode.kt` |
| Speech-to-text | Streams the user's audio to the vendor and returns partial and final text. The 3 s limit on the final text starts once the vendor link is set up. The wait for that setup has its own 3 s limit from the end of the turn, and each turn logs it as `stt_set_up_wait`. A setup that runs past it closes the link, so the next turn opens a new one, and Otto apologises. Each step after the end of a turn logs its time since the end of turn: `stt_activity_end sent`, each `stt_interim`, each `stt_final_piece`, `stt_final`, and then `model_request start`. | The vendor adapter. | `StreamingGeminiStt.kt`, `LiveSttWire.kt` |
| Turn detection | Decides the end of a turn and a barge-in. Silero VAD v6.2 scores each 32 ms window for speech. Pipecat Smart Turn v3.2 scores whether the turn so far is finished, from the last 8 s of the turn and 200 ms before it started. | The two ONNX Runtime adapters in `voice/onnx/`, with Smart Turn's Whisper log-mel features. `TurnModels` loads both models from `assets/turn/` off the main thread when the first call starts, and keeps them for the process. | `turn/EndOfTurnPolicy.kt`, `turn/TurnTaker.kt`, `turn/BargeInGate.kt`, `turn/TurnModels.kt`, `turn/WhisperLogMel.kt` |
| Model and tools | Sends the fixed prompt and the turn, runs tool calls, and streams the reply text. | The vendor adapter. | `GeminiTextLoop.kt`, `GeminiStream.kt`, `ContextCacheStore.kt`, the rule in `RouterReads.kt` |
| Speculation (`Speculation`) | Starts the model's first round on the last interim text the moment a spoken turn ends, while speech-to-text finishes the final text. When the final text arrives, it keeps that round if the words match once case and punctuation are dropped and the car and the conversation have not changed. Otherwise it cancels the round and asks again on the final text. A lost round is never spoken, and its tool calls never run. It starts only once the call has warmed up. The speculative request and its final request share one `X-Otto-Turn`, the call id plus the number of user turns so far, so the backend counts the turn once. Each turn logs `speculation start`, then `speculation kept saved_ms=` or `speculation discarded reason=changed`, `failed`, or `unused`. `saved_ms` is the head start, capped at the model's wait for its first token, so it is the most the turn can gain. | None. | `Speculation.kt` |
| Speech out | Splits the reply into sentences and speaks each one as it arrives. | The vendor adapter. | `SentenceSplitter.kt`, `CartesiaTts.kt`, `CloudSpeech.kt` |
| Clips (`ClipPicker`) | Picks a recorded pickup, filler, or apology clip, and never the same one twice in a row, even across calls. `OttoApplication` holds the one picker. It also picks the greeting, an `OttoLine`: a recorded pickup clip when `ClipLibrary` has one, or else a line from `SpokenGreetings`, spoken through text-to-speech. `SpokenGreetings` is the one table of greeting lines, in the tone that [the product brief](product-brief.md#how-otto-sounds) sets. The call's `Opening` decides which lines fit. When Otto asks a setup question next, the greeting is a `Hello` that asks nothing, such as "Hi, this is Otto." Otherwise it is an `Offer`, such as "Hi, this is Otto. How can I help?", or, when the selected car has a name, a `CarOffer` that uses it, such as "Hi, Otto here. How's Moose doing?" Until real clips are recorded, the app has no pickup clip, so Otto speaks his greeting. Adding a pickup clip to `ClipLibrary` switches the greeting to it. | The recorded clips, behind `ClipLibrary`. | None. |
| Opening (`OpeningQuestion`) | Every call opens with the greeting the moment the call starts, with no wait for the user. Its text-to-speech request goes out before the warm-up. The `pickup` mark logs when its first audio reaches the speaker. When the car is missing, or a critical detail is missing or out of date, Otto asks for it right after the greeting. The first car gets "Let's set up your car. What do you drive?" Any other car gets one question that begins "Before we start", for its first gap. The question is a fixed line, so it costs no model request. It enters the transcript and the model's conversation as Otto's turn when its audio starts, or at once in chat only. If the user talks or types first, the opening stops and the rest of it is never said. If a vendor fails during the opening, Otto skips the rest of it, logs `opening_skipped`, and listens. `Answerer.opening()` returns the `Opening`: `OttoAsks` with the question, or `UserLeads` with the car's name, and the greeting is picked from it. | None. | None. |
| Vendor deadlines (`VendorWait`, `VendorDeadline`) | Holds each vendor wait's time limit, fails a wait that runs past it, and turns any error inside a wait into a `VendorFailure`. | None. | None. |
| Timeout recovery (`TimeoutRecovery`) | Apologises when a vendor wait runs late or the vendor fails, and retries a failed warm-up on the next turn. Only a mic or speaker failure ends the call as dropped. | None. | None. |
| Audio mode (`AudioModeSwitch`, `AudioRouting`) | Switches a call between speaker, earpiece, and chat only, and routes audio to match. A call whose first mode cannot be routed starts in chat only. | The routing, in `CallAudioRouting.kt`, `CommunicationDeviceRouting.kt` (API 31+) and `SpeakerphoneRouting.kt` (API 26 to 30). | `turn/CallAudioMode.kt` |
| Spoken question (`SpokenQuestion`) | Holds the parts of a question that the model has not been asked yet. When the user pauses and then keeps talking, the first part's final text still arrives, the model gets the whole question, and the transcript shows it on one line. A question the model was already asked is not carried, so barge-in starts a new one. | None. | None. |
| Transcript (`Transcript`) | Holds the user's words, the photos they send, and Otto's replies for the call screen, and takes typed turns in chat only. A photo starts a turn on its own in every audio mode, and the model gets it in the same request as the car facts. A photo stays in memory for the call only, and the camera's temp file is deleted once it is read. | Photo capture and shrinking, behind `PhotoReader`. | None. |
| Call assembly (`OttoCall`) | Builds one call from its ports. | `PhoneCall.kt` and `VendorWiring.kt`, the one file that picks the vendors. It wires the Gemini adapters in `shared/gemini` through a `GeminiRoute`, with the OkHttp transports in `androidApp`, package `app.otto.gemini`. A build with `OTTO_BACKEND_URL` reaches Gemini through [the backend relay](../backend/README.md#the-gemini-relay), with the install token from `POST /installs`, kept sealed by an Android Keystore key. A release build never holds the Gemini key. A debug build with no `OTTO_BACKEND_URL` calls Gemini directly with `GEMINI_API_KEY`, for testing before the backend is deployed, and logs `DIRECT GEMINI KEY` under `Otto/Voice`. A build with neither wires the demo fakes in `shared/voice`, package `app.otto.voice.demo`, logs that, and shows a "Demo voice" tag on the call screen. Every build takes voice activity and the turn-end model from `voice/onnx/`, and still takes the clips and memory from the stand-ins in that package. Any build that packages release with no `OTTO_BACKEND_URL` fails, whatever task asked for it, unless it is a whole `./gradlew build`. That build packages release too, so it still passes, in CI and in cloud sessions. An app bundle with no `OTTO_BACKEND_URL` always fails. | None. |
| Timing and metrics | Marks each stage of a turn for the voice turn record. | None. | `TurnTiming.kt`, `TurnMark.kt`, `CascadeTimings.kt`. Drop the Android `Context` that `TurnTimingMarks.kt` needs. |
| Memory | Loads facts and open issues at call start, and distills the call after it ends. | Storage, behind an interface. | `headunit/.../ai/MemoryConsolidator.kt`, which came from Midnight AI |

The LEGION paths are under `app/src/main/java/com/kevin/legion/service/cascade/` unless they start with `turn/` or `headunit/`. They come from `dev` at `d5d0cd8`. [The Midnight AI review](notes/midnight-ai-review.md) gives the verdict and the caveats for each one. Kevin chose Gemini for speech-to-text, the model, and speech out, on one key.

Each part has its own tests, and each interface has a fake in `commonTest`. The coordinator's tests run a whole turn on fakes, with no phone. LEGION's `service/cascade/` has 127 files for fillers, acknowledgement clips, and call rules. Otto starts with the parts above and adds a part only for a measured need.

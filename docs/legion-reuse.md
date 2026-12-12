# LEGION reuse notes

LEGION is the owner's earlier personal project. It is an Android voice assistant with OBD features, and it is on hold since 2026-12-10. Its repository is public at `github.com/kevinmyo-code/legion`.

Every path on this page is in that repository on branch `dev` at commit `d5d0cd88624362a5f477b20ce9f568bd6b8531d3`. Paths that start with `app/` are relative to the repository root. Paths without that prefix are relative to `app/src/main/java/com/kevin/legion/`.

The OBD protocol layer in `shared/obd` adapts LEGION's ELM327 exchange, reply parsing, VIN parsing, trouble code decoding, readiness decoding, and protocol re-init. Each commit names the LEGION files it adapted. carwiz does not use LEGION's generic trouble code list. See the next section and [the third-party notices](../THIRD_PARTY_NOTICES.md). Copy other code only after the decisions in [the open decisions](open-decisions.md) that shape it are made. LEGION code follows LEGION's rules, and some of those rules do not fit a store app.

## Known defect in LEGION's generic code list

LEGION's `app/src/main/assets/dtc_sae_generic.csv` gives many codes the title of the code before them. The upstream list, `obd-trouble-codes.csv` from github.com/mytrile/obd-trouble-codes at commit `24e3ca8`, has the same rows, so LEGION's filter did not cause the shift. LEGION showed these titles too. Kevin can fix LEGION by replacing the file with the obdex list that carwiz now uses.

A word-overlap script compared each of the 483 rows with the obdex titles. About 315 rows match the title of the previous code, and about 46 rows match their own code. The other rows use older wording that the script could not match. Treat these counts as estimates. Some examples follow.

| Code | Title in the LEGION list | Title in carwiz, from obdex |
| --- | --- | --- |
| P0171 | Fuel Trim Malfunction (Bank 1) | System Too Lean Bank 1 |
| P0300 | Cylinder 12 Contribution/Range Fault | Random/Multiple Cylinder Misfire Detected |
| P0301 | Random/Multiple Cylinder Misfire Detected | Cylinder 1 Misfire Detected |
| P0420 | Secondary Air Injection System Relay "B" Circuit Malfunction | Catalyst System Efficiency Below Threshold Bank 1 |
| P0700 | Fuel Level Output Circuit Malfunction | Transmission Control System (MIL Request) |

carwiz replaced the list on 2026-12-11. `SaeCodeMeaningsTest` now checks the titles that the code number fixes, such as the cylinder in P0301 to P0312 and the bank in P0420 and P0430. A list shifted by one row fails those checks.

## OBD and diagnostics

| What | Where |
| --- | --- |
| Adapter transport over Bluetooth | `vehicle/ObdTransport.kt`, `vehicle/ObdBluetoothManager.kt`, `vehicle/ObdDeviceRegistry.kt` |
| ELM327 commands and reply parsing | `vehicle/Elm327Io.kt`, `vehicle/ObdResponseParser.kt`, `vehicle/diag/ElmSetup.kt`, `vehicle/diag/ElmReply.kt` |
| Multi-frame messages and UDS | `vehicle/diag/IsoTp.kt`, `vehicle/diag/Uds.kt` |
| Module scan, read, and clear | `vehicle/diag/ModuleScanner.kt`, `vehicle/diag/ModuleReader.kt`, `vehicle/diag/ModuleClearer.kt`, `vehicle/diag/ClearPlanner.kt`, `vehicle/DtcClearController.kt` |
| Trouble code decoding and meanings | `vehicle/diag/DtcBytes.kt`, `vehicle/diag/DtcText.kt`, `vehicle/DtcDescriptions.kt`, `vehicle/DtcMeaning.kt` |
| Generic trouble code list, MIT licensed, with shifted titles | `app/src/main/assets/dtc_sae_generic.csv`, with its license at `app/src/main/assets/licenses/obd-trouble-codes-MIT.txt` |
| Scan reports and how a scan is spoken | `vehicle/diag/ScanReport.kt`, `vehicle/diag/ScanCompare.kt`, `vehicle/diag/ScanSay.kt`, `vehicle/diag/DiagVoice.kt` |
| Live gauges, history, and telemetry recording | `vehicle/ObdGauges.kt`, `vehicle/ObdHistory.kt`, `vehicle/TelemetryRecorder.kt`, `vehicle/OdometerReading.kt` |
| Recall check result | `vehicle/RecallCheckResult.kt` |

## Vehicles and fleet

| What | Where |
| --- | --- |
| Vehicle records on the phone | `data/local/Vehicle.kt`, `data/local/VehicleDao.kt`, `data/local/VehicleSpec.kt`, `data/local/VehicleCapability.kt` |
| Vehicle and garage logic | `vehicle/VehicleController.kt`, `vehicle/GarageController.kt`, `vehicle/ActiveVehicle.kt` |
| Sync with the server | `backend/FleetBackend.kt`, `backend/FleetSync.kt`, `backend/ObdSamplePull.kt` |
| Server side, a Django app | `server/garage/` |
| Screens | `ui/fleet/`, `ui/TelemetryScreen.kt`, `ui/DrivingModeScreen.kt` |

## Voice

| What | Where |
| --- | --- |
| The voice turn loop | `service/cascade/CascadeSession.kt`. The folder held 127 files at this commit. |
| Streaming speech-to-text | `service/cascade/StreamingGeminiStt.kt`, `service/cascade/LiveSttWire.kt` |
| Text-to-speech | `service/cascade/CartesiaTts.kt` |
| Draft answers that start before the transcript is final | `service/cascade/Speculation.kt` |
| Timing marks for each turn | `service/cascade/TurnTiming.kt` |
| Voice tools for the car | `service/VehicleCodesToolbox.kt`, `service/VehicleSensorToolbox.kt`, `service/VehicleHealthToolbox.kt`, `service/VehicleServiceToolbox.kt`, `service/VehicleRecordsToolbox.kt`, `service/tools/fleet/Declarations.kt` |
| Wake word | `service/OpenWakeWordDetector.kt`, `service/WakeTwoStageDetector.kt` |

[LEGION greetings and fillers](notes/legion-greetings-and-fillers.md) covers how LEGION opens a call and fills a slow turn, for #68.

## Research notes

These files are under `.scratch/` in the LEGION repository.

- `fleet-maintenance/research/obd-odometer.md` covers reading an odometer over OBD.
- `android-auto/research/05-obd-bluetooth-contention-while-projecting.md` covers Bluetooth contention between the adapter and Android Auto.
- `android-auto/issues/13-prove-the-obd-silent-stall.md` covers an adapter link that stalls without an error.
- `hands-and-senses/issues/01-clear-dtc.md` covers clearing trouble codes.
- `fleet-maintenance/issues/12-a-recall-button.md` covers a recall lookup.
- `backend-etl/issues/07-obd-rollup-and-retention.md` covers telemetry rollup and retention.

## Key handling

`app/build.gradle.kts` reads vendor keys from `local.properties` and bakes them into the build. The `-Pnokey` flag builds with an empty key. Do not carry this pattern into a store build. See the key decision in [the open decisions](open-decisions.md).

## What was measured in LEGION

The numbers below come from LEGION's phone logs for real voice turns from 2026-12-07 to 2026-12-10. The sample is 39 answered turns, and 30 of them are from one day. Treat each number as a rough baseline.

Each time runs from the moment the phone decides that the speaker has finished to the first audio of the answer. That decision itself comes about 0.5 s after the last speech.

| Turn kind | Turns | Median time to first audio |
| --- | --- | --- |
| Chat with no tool | 17 | 1.9 s |
| Tool that runs on the phone | 8 | 2.7 s |
| Tool that calls a network service | 9 | 3.75 s |
| Car or fleet tool | 3 | 11 s to 17 s |
| All turns | 39 | 2.5 s, and 3.6 s at the 75th percentile |

A chat turn splits into three stages. The final transcript takes 0.55 s. The text model's first words take 1.0 s. The first audio from text-to-speech takes 0.27 s.

Two findings matter most for carwiz.

- The voice tool that reads trouble codes, `read_codes`, failed in 4 of 4 calls after a wait of 6 s to 9 s. The cause was not traced. Reading codes by voice is the core of carwiz, so prove this path first.
- The text model is the largest stage of a chat turn. Its request carried about 16,600 prompt tokens and 24 tool declarations on every turn.

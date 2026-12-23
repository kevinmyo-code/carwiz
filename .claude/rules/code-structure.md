# Code structure

Kevin asked for this rule on 2026-12-11, so that carwiz never grows a file like LEGION's 5,803-line `CascadeSession.kt`. The line caps and the module table are proposed. Kevin may change them. `python tools/checks/repo_check.py` enforces the hard line cap, the catch-all names, the module imports and packages, and the comment rule, and each failure names the fix.

## Size

- Give each file one job, and name the file after that job.
- Soft cap, proposed: 400 lines per source file. Over it, split the file, or say in the pull request why it stays whole.
- Give each function one job. A function that needs a section label is two functions.
- Name a thing for what it means.

## Modules

| Module | Holds |
| --- | --- |
| `shared/model` | Domain types. |
| `shared/sync` | Account sync: the keys of the pieces that sync, the marks a phone keeps of what it last agreed on with the account, the rules for two phones that differ, the seal, and when to sync. It imports no other module. It reaches the data only through `SyncedStore`, which `shared/garage` and `shared/voice` implement, the backend only through `SyncServer`, which `shared/backend` implements, and encryption only through `SyncCipher`, which each app implements. See [account sync](../../docs/account-sync.md). |
| `shared/obd` | The OBD and ELM327 protocol. It reaches the adapter only through `ByteLink`. |
| `shared/garage` | The user's cars, their scans, what the scans say about each car's health, the name the user asked Otto to use, and giving a car to its new owner, which reaches the server only through `CarTransferServer`, which `shared/backend` implements. It imports `shared/obd`, because a scan holds the codes and readiness that `shared/obd` reads, and `shared/sync`, to offer the garage as a `SyncedStore`. |
| `shared/voice` | Calling Otto: the call coordinator and its one-job parts. See [the voice module layout](../../docs/architecture.md#voice-module-layout-checkpoint-2). It reaches the car's data only through its own ports: `CarTools`, `CarReadings`, `AdapterSetup`, `GuestReads`, `CarDetailsBook`, `MaintenanceBook`, `PortLocations`, `CodePlaybooks`, `RepairGuideBook`, `FluidLeakBook`, `DriveHistoryBook`, `CarChoice`, `IntroBook`, `NameBook`, `BuildFactsBook`, `DiagnosisBook`, `KnownCars`, `OwnCars`, and `AccountCars`. It reaches the app's screens and settings through `AppControl`, and removes notes and past calls through `ForgetDesk`. `voice/check` holds `CarChecker`, the check of a car that is not the user's, which Home and the call share. It reaches the phone's own state, such as the permissions and the app version, through its `PhoneSetup` port, which each app implements. It owns `ModelLink`, the one HTTP port to a language model, which each app implements and a model adapter such as `shared/bedrock` calls. It also holds what every model adapter shares: `ChatMessages`, the rules that turn a call into messages, `ToolCallPieces`, and `LoggedModelCall`. It imports `shared/sync`, to offer Otto's memory as a `SyncedStore`. |
| `shared/cartools` | The code that turns the garage into the car tools that `shared/voice` asks for, such as `GarageCarTools`, `GarageAdapterSetup`, and `GarageGuestReads`. It implements every car port of `shared/voice` except `KnownCars` and `AccountCars`, which `shared/graph` builds over the garage. It imports `shared/garage`, `shared/obd`, and `shared/voice`, because it implements the voice ports from the garage's types. |
| `shared/graph` | `OttoGraph`, the object graph that both apps share: the garage, the adapter link, the car tools, past calls, memory, the uploaders, and the current call. Each app builds it with its own files, radio, scopes, and call audio. It also holds `DirectVoice`, the one place that picks the call's vendors for both apps, `AppUpdates`, which decides when to ask for an app update, `PhoneSync`, which keeps a signed-in phone in step with its account, `ScreenDesk`, where the app's screen takes what the user asks Otto to open, and `OwnCarChecks`, which makes the page objects of `shared/cartools` for the car screens. It imports `shared/cartools`, `shared/garage`, `shared/obd`, `shared/sync`, and `shared/voice`, because it wires them together, and `shared/backend`, `shared/bedrock`, and `shared/cartesia`, because `DirectVoice` builds their clients. `DataDeletion` runs Delete my data for both apps, and each app adds only its own files as `OwnFiles`. |
| `shared/bedrock` | The call's language model: Claude Haiku 4.5 on Amazon Bedrock, behind the `LanguageModel` port of `shared/voice`, over the ConverseStream API and its AWS event-stream framing. It reaches the network only through the `ModelLink` port of `shared/voice`, which each app implements, and gets its key through `BedrockKeys`. See [direct voice](../../docs/direct-voice.md). |
| `shared/cartesia` | The call's speech-to-text and text-to-speech: Cartesia Ink and Sonic, behind the `SpeechToText` and `TextToSpeech` ports of `shared/voice`. It reaches the network only through `CartesiaSockets`, which each app implements, and gets its token through `CartesiaTokens`. |
| `shared/backend` | The clients for Otto's own backend: install registration and its token, voice keys, the [app check](../../docs/app-check.md), recalls, consults, feedback, call transcripts and their ratings, diagnosis outcomes, and the seals of shared car histories. It imports `shared/voice`, because it implements the voice ports, as `shared/bedrock` does. It imports `shared/garage`, because it implements the garage's `OutcomeUploads` port, which sends the outcome of a diagnosis that the garage judged, and its `ReportSealer` port. It reaches the network only through its own `Http` port, which each app implements, and keeps the token through its own `TokenStore` port. It proves the app through its own `AppProver` port: Android implements it with Play Integrity, and `AppAttestProver` implements it for the iPhone over the `AppAttestKeys` port, which `shared/ios` implements. |
| `shared/voicetest` | Test builders for `shared/voice` types, such as `askedAbout` and `scannedWithNothingMissing`, and fakes for its ports, such as `FakeModelLink`, that tests in more than one module share. Only test source sets depend on it. It imports `shared/voice`. |
| `shared/ios` | iOS platform glue and the `OttoShared` framework. iOS targets only. It may import `shared/model`, `shared/voice`, `shared/bedrock`, and `shared/cartesia`, to run a call, `shared/graph`, `shared/cartools`, `shared/garage`, and `shared/obd`, to reach the car, `shared/backend`, to reach Otto's backend, and `shared/sync`, to seal what syncs with the iPhone's own encryption and show how sync goes. |
| `androidApp` | UI and Android platform glue. No protocol or domain logic. It may import every shared module, because it wires them together in `OttoApplication` and `VendorWiring`. |

## Ports and adapters

- Reach Bluetooth, speech, the language model, and the backend only through an interface that shared code owns, as `shared/obd` does with `ByteLink`.
- Put the vendor or platform class behind that interface, in platform code or a thin adapter.
- Parse vendor data into domain types inside the adapter. No vendor type crosses the interface. See [Boundary Discipline](../skills/principle-boundary-discipline/SKILL.md).
- Change one vendor, touch one adapter. If a change in one module forces edits in an unrelated module, fix the boundary.

## Do and do not

- Code carries no comments. Names, types, and tests carry the meaning. A comment survives only when it records a constraint that the code cannot express and that the team cannot change, and it starts with `CONSTRAINT:`.
- Keep each piece of knowledge in one place: a code table, a timeout, a prompt, a command string. Do not copy it into a second file.
- Build a feature as a thin slice that runs end to end first, such as adapter to domain to screen. Then widen it. Do not finish one layer before the next layer exists.
- Fail loudly and early. A failed read returns an error value or throws. It never returns an empty result that reads as "no problems". Do not swallow an exception or return a default that hides a failure. See [Fix Root Causes](../skills/principle-fix-root-causes/SKILL.md) and [Type System Discipline](../skills/principle-type-system-discipline/SKILL.md).
- Leave no broken window. Fix a failing test, a warning, or a rule break in code you touch. If you cannot fix it in this pull request, open an issue and link it. Do not exempt a file from a check to get CI green.
- Test at the boundaries. Test each part through its public interface. Give each interface a fake in `commonTest`, and test the logic against the fake. See [Test Behavior, Not Implementation](../skills/principle-test-behavior-not-implementation/SKILL.md).
- Encode branching domain rules in a type or a table, not in scattered conditionals. See [Model the Domain](../skills/principle-model-the-domain/SKILL.md).
- When a rule here keeps getting broken, add it to `repo_check.py`. See [Encode Lessons in Structure](../skills/principle-encode-lessons-in-structure/SKILL.md).

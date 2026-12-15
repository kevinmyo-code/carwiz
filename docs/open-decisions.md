# Open decisions

Every row is a choice that the owner has not made. An agent can research a row and recommend an answer. Only the owner settles one.

When a decision is made, remove its row and record the decision where the team workflow says decisions go. Until that workflow exists, add a dated line under "Decided" at the bottom of this page.

The "What is known" column carries a label where the fact was not checked for this repository.

## Decide before any app code

| Decision | Why it comes first | What is known |
| --- | --- | --- |
| Where decisions are recorded | A cloud session keeps no memory, so a decision that is not in the repository is lost. | Not chosen. LEGION used numbered decision records under `docs/adr/`. [A recommendation](recommendations/decision-records.md) waits for Kevin. |

## Decide before the first feature

| Decision | What is known |
| --- | --- |
| Data sources | The app decodes VINs with the free NHTSA vPIC service, checked on 2026-12-12. See [what Otto knows about each car](architecture.md#what-otto-knows-about-each-car). From general knowledge, not checked: NHTSA also publishes a free recall lookup. carwiz ships the CC0-licensed obdex list of generic trouble codes. See [the third-party notices](../THIRD_PARTY_NOTICES.md). Manufacturer-specific codes and repair guidance need a licensed source. Markets outside the US need their own recall source. |
| Account and vehicle model | A household and a fleet both hold several cars and several people. The sharing rules are not designed. |
| Safety limits | The agent gives repair advice and can clear trouble codes. The product needs rules for what the agent refuses and what it warns about. The app does not limit a call while the car moves, decided on 2026-12-12. |
| Privacy | A VIN, a location, and telemetry are personal data. A privacy policy and a data retention rule are needed before any beta. Stored VIN hashes are keyed with a server secret, decided on 2026-12-12. A guest car is never saved, and the phone log holds no guest VIN, not even a hash, decided on 2026-12-14. Transcript consent and retention were decided on 2026-12-12: training use is on by default with an opt-out, transcripts are deleted after 1 year, and no audio is kept. |
| Container log retention | [KEVIN] The 2026-12-13 ruling keeps the container logs for 7 days. Amazon Lightsail keeps 3 to 4 days and cannot be set longer or send its log elsewhere, checked on 2026-12-13. That meets a 7-day ceiling. A full 7 days needs a copy in CloudWatch Logs, which [the AWS setup](aws-setup.md#how-long-the-container-log-is-kept) proposes. Raised in #186. |

## Decide before launch

| Decision | What is known |
| --- | --- |
| Package id and name check | The app is named Otto. Before the first public release, run a trademark search on the name. The Android application id and the iOS bundle id cannot change after the first store release. |
| Business model and price | Shape decided on 2026-12-12: a flat download price, plus about $3 a month for the AI mechanic. The download price, the exact subscription price, and a fair-use cap on voice wait until Otto ships and has test users on Android and iOS (Kevin, 2026-12-12). [The market research](recommendations/market-research.md#pricing-norms) lists what competitors charged on 2026-12-12. |
| Store accounts | A Google Play developer account and an Apple developer account are needed. iOS builds run on Codemagic, so no Mac is needed. See [the iOS build](ios.md). |

## Design proposals

| Decision | What is known |
| --- | --- |
| The Cluster design's open choices | Section 6 of [the Cluster design spec](design/cluster.md#6-not-decided) lists eleven choices the prototype shows but Kevin has not made, such as which appearance a new install starts on. The app starts on Follow system until Kevin chooses. The value is `SavedAppearance.NEW_INSTALL`. |
| A deeper look's open choices | Kevin ruled the gate in [#158](https://github.com/kevinmyo-code/carwiz/issues/158). The code follows a proposal on nine smaller choices until he rules: a consult with no codes is never reused, an ask runs a consult with any car, any finish other than `STOP` fails, the daily cap of 3 is a constant, a failed consult counts toward the 2 a call, the odometer goes in miles, the ask phrases, the word tables that tell a direct ask from a mention, the pushback phrases, and the yes set, offers may repeat, and the backend treats an unanswered consult as running for 60 s. [A deeper look](architecture.md#a-deeper-look-on-gemini-4-neon) gives each one. |
| Driving alerts' open choices | [KEVIN] Kevin ruled the triggers, the limits, and the pace in #53. The background alerts follow a proposal on these choices until he rules. The car going silent alerts only within 30 s of a speed read of 15 km/h or more, so switching the car off at the end of a drive raises nothing, a link that reconnects counts as silent, and one sweep with no answer is enough. An alert that the 2-minute pace holds back is raised at its trigger's next read after the 2 minutes, not dropped, and overheating counts as the line that starts the 2 minutes. A fuel trim that stays moved alerts again every 10 minutes. In the background, the trims are read every 10 s, so ±25 % for 10 s means two reads in a row. The notification copy is a proposal in [the Cluster design spec](design/cluster.md#alerts-while-driving-53). Whether Android ducks the music under the alert sound is not checked. See [alerts while driving](architecture.md#alerts-while-driving). |

## Cloud agent tooling

| Decision | What is known |
| --- | --- |
| Branch protection on `dev` and `master` | Today a ruleset blocks force-pushes and deletion on the default branch only. The decided [team workflow](proposals/team-workflow.md) requires a pull request and the `checks` workflow on both. The ruleset change is not made yet. |
| `@claude` in issues and pull requests | The Claude GitHub Action is not installed. It needs an API key or an OAuth token stored as a repository secret. |
| Android toolchain in cloud sessions | No setup script exists yet, because there is no Android project. The guide lists what the script must do. |

## Proposed: vehicle knowledge

These rows come from slice 1 of the vehicle knowledge base, #153. They are proposals for Kevin.

| Decision | What is known |
| --- | --- |
| How long the phone keeps a car's knowledge pack | Today the phone keeps each pack in memory for the call only and stores none, so each call looks the car up again. Proposed: keep it until the car is deleted from the garage, refreshed once a week. Rails caches each car for 7 days and serves an older copy, marked stale, when NHTSA fails. See [vehicle knowledge](../backend/README.md#vehicle-knowledge). |
| Whether a family match may pull sibling models into one car's lookup | [KEVIN] Accepted for now, and Kevin may narrow it. Family widening adds every listed name whose leading words are the matched name, so `Camry` gains `CAMRY SOLARA` and `CAMRY HYBRID`, `Civic` gains `CIVIC HYBRID` and `CIVIC SI`, and `335i` gains `335I XDRIVE`. Their recalls land in the one car's answer. Each recall carries `filed_under`, and when the car has several NHTSA names, the phone tells Otto which of them each recall was filed under. See [name matching](../backend/README.md#name-matching). |
| Who reviews Otto's answers from NHTSA data before testers hear them | Not proposed. The backend scorecard shows how each of about 60 test cars matched NHTSA's names and its recall and complaint counts. It does not check what Otto says. |

## Proposed: decide before any power-user work

These rows come from [the power-user tooling proposal](proposals/power-user-tooling.md). They are proposals. Kevin has not accepted them as open decisions, and no work depends on them.

| Decision | What is known |
| --- | --- |
| Whether Otto serves people who tune and log their cars | The proposal recommends a demand check with no code first: real logs, interviews, and answers built by hand. Three small web tools already review HP Tuners logs with AI, and none has voice (search, 2026-12-12). |
| A read-only rule | Proposed: Otto never writes a tune, flashes an ECU, or changes an ECU setting. Reading a log changes nothing on the car. |
| What Otto may say about a tune | Proposed as part of the safety limits row: Otto explains what a log shows, sends changes to the user's tuner, and refuses help with emissions deletes. |
| The same app or a separate tier | Not discussed. [The v1 requirements](prd-v1.md) say that Otto is the only personality. |
| A licence check before any live ECU link | The MegaSquirt serial protocol paper limits its use to MegaSquirt systems. Speeduino, rusEFI, and the known MoTeC log parser are GPL. No lawyer has looked at either point. |

## Decided

- 2026-12-14. The maintenance quick check ([#154](https://github.com/kevinmyo-code/carwiz/issues/154), [#165](https://github.com/kevinmyo-code/carwiz/issues/165)). Otto offers the check and does not force it: oil change, tire rotation and brake pads. A declined offer comes back after 30 days. Once one item is answered, Otto stops offering unless the user asks to finish. `log_service` reads back a service dated more than 5 years ago before saving it (`SURE_YEARS`). General service intervals are not built.
- 2026-12-14. Otto's memory follows [the Otto memory plan](proposals/otto-memory.md). Kevin approved every pick on #199 and added one switch. Step 1 builds memory for debug builds, and step 2 adds the screen, the deletes, the policy, and the switch before release builds get it.
  - After each call, the transcript goes to Gemini once more to pick out memories. The privacy policy says so.
  - A "Remember between calls" switch, on by default. Off means no distil and no recall.
  - Memory stays out of Android backup and device transfer, like transcripts.
  - Otto asks about at most one open issue per call, in his first answer, never in the fixed opening, and with no spoken follow-up line.
  - Otto keeps car topics only: habits, quirks, symptoms, and what to watch. Never health, other people, or places.
  - An open issue closes when the user says it is fixed, or after 90 days with no mention. It shows as closed for 30 days, then goes.
  - A memory expires with its source call at 1 year. The caps are 30 user facts, and per car 15 facts and 5 open issues.
  - Deleting a call removes what was learned only from it, and deleting all calls removes all memory. The user cannot edit a memory, and deletes it or tells Otto instead.
  - No backfill. Memory starts with the first call after the update.
  - The brief gets the last 2 call notes per car, within 14 days. There is no past-call search tool for now.
  - Drive history outside calls follows the plan's picks, and is built in its own later slice: a sweep every 30 s in the background while the engine runs, shared with #53, one summary per drive for 1 year, and backup with the garage. Trend margins, and whether Otto mentions a trend unprompted, wait for the safety limits decision.
- 2026-12-14. A guest car, such as a friend's car or a car the user might buy, is read for the call only. Nothing from it is saved, unless its VIN exactly matches a car in the garage, and then the scan is filed on that car as usual. The phone's debug log notes only whether the VIN was read: no VIN, no hash of it, and no make or model. The VIN goes only to NHTSA's vPIC service, to decode it. See #210 and [the privacy policy draft](privacy-policy.md#when-you-check-another-car).
- 2026-12-13. When the user asks directly for a deeper look, Otto consults at once, with no offer, because the ask is the consent. A decline is never an ask. A mention or a question about a deeper look, such as "Do I need a second opinion?", gets the spoken offer and consults only on a yes, as do the gate's own grounds, two or more codes or pushback. The caps, the 7-day reuse, and the logged reason are unchanged. Ruled in [#158](https://github.com/kevinmyo-code/carwiz/issues/158). See [a deeper look](architecture.md#a-deeper-look-on-gemini-4-neon).
- 2026-12-13. The server request logs hold no IP address, and the container logs are kept for 7 days. Ruled in #186. The backend drops the IP from the Rails request line and from Puma's error lines. See [the backend readme](../backend/README.md#request-logs). Lightsail keeps only 3 to 4 days, so a full 7 days stays open as "Container log retention".
- 2026-12-12. Otto works with the OBD2 adapter the user already owns and sells no hardware. It competes as the voice mechanic for that adapter, with a service interval tracker and logbook. Voice is the main feature, not a side panel: the user talks to Otto, and the app stays simple.
- 2026-12-12. Otto is first for the everyday driver who does not know what is wrong with their car. The driver keeps a cheap ELM327 adapter plugged in. When the check engine light comes on or something rattles, they call Otto first and ask what is wrong. Otto explains what it can and when a mechanic should look further. The call is the main screen. Advanced and power-user tools sit behind it, for those who want them.
- 2026-12-12. Price shape: a flat download price buys the features that need no AI, such as scans, the garage, and the logbook. The AI mechanic is an optional subscription of about $3 a month. Every user gets a limited free allowance of voice calls and chat with Otto, so they can try it before they subscribe. The size of the allowance is set with the prices.
- 2026-12-12. Power-user tooling waits until after v1. Otto does not run a paid head-to-head test of competitor apps.
- 2026-12-12. Talking to Otto while the car moves is in v1. The app does not detect motion or limit the call when the car moves, as other car apps do not. During a call, Otto reads live data and trouble codes to diagnose what the driver feels on the road. Otto's edge over other OBD apps with AI is a fast, natural voice, so voice speed stays a priority.
- 2026-12-12. Road testing has no separate mode, toggle, or screen. It happens inside the normal call. The driver can ask for it or describe what they feel, and Otto can offer it by voice, such as a gentle acceleration or a steady cruise while he watches the live data. Live data is sampled during every call while the adapter is connected. See #108 and [live data in a call](architecture.md#live-data-in-a-call).
- 2026-12-12. Units follow the phone's region, with no unit setting. A phone set to the United States gets miles, mph, and degrees Fahrenheit. A phone set to the United Kingdom gets miles, mph, and degrees Celsius, as UK dashboards read (ruled later on 2026-12-12). Every other region gets kilometres, km/h, and degrees Celsius. Otto speaks and the app shows the same units.
- 2026-12-12. iOS moves up and starts now, in parallel with Android. The iPhone app uses SwiftUI screens on the shared Kotlin Multiplatform core, on the way to a TestFlight build. Recorded in #127. Under this ruling, the agent chose Codemagic to build the iPhone app. Codemagic is a cloud macOS build service, so nobody buys a Mac. Its free plan may cover the builds. [The iOS build](ios.md#codemagic-minutes) says what that plan gives and what is not checked.
- 2026-12-10. The working name is carwiz. Android ships before iOS. The repository is public during setup.
- 2026-12-11. Agents work the pstack way, and code carries no comments. pstack is vendored so that cloud sessions have it.
- 2026-12-11. The team workflow is [the team workflow proposal](proposals/team-workflow.md), approved the same day. Kevin then changed the method to checkpoint sprints: each sprint ends at a build he lives with for a few days before he plans the next one. It sets the roles, the method, trunk-based branching, an independent QA round before every merge, the definition of done, and GitHub Issues as the tracker. Kevin merges every pull request. Later that day Kevin replaced trunk-based branching with `dev` and `master`.
- 2026-12-11. iOS strategy: a shared Kotlin Multiplatform core with Compose screens on Android. The iPhone app comes later, with SwiftUI screens. See [the iOS recommendation](recommendations/ios-strategy.md).
- 2026-12-11. OBD adapter transport: Bluetooth Low Energy is the main transport on both phones, and it supports cheap ELM327 BLE clones. Classic Bluetooth is an Android-only fallback. The app recommends OBDLink adapters. See [the transport recommendation](recommendations/obd-adapter-transport.md).
- 2026-12-11. The app and its voice agent are named Otto. The repository keeps the name carwiz. A trademark search on Otto is still needed before the public launch.
- 2026-12-11. Otto's voice is a cascade on the phone: streaming speech-to-text, a text model, then text-to-speech, reusing LEGION's phone pipeline. It is not speech-to-speech, the Gemini Live API, or LiveKit. This replaces the Gemini Live token part of [the API key recommendation](recommendations/vendor-api-keys.md). See [the architecture](architecture.md).
- 2026-12-11. The backend is a Rails app. It holds vendor keys, checks installs, limits usage, and stores voice turn transcripts.
- 2026-12-11. Voice turn data is kept for training and audit, as transcripts only. No audio is recorded. The 2026-12-12 entry settles consent and retention.
- 2026-12-12. Otto keeps the text transcript of each call and keeps no audio. Transcripts show in Past calls and are used to train and improve Otto. Training use is on by default: onboarding says so plainly, and a "Help improve Otto" switch in Settings turns it off. Each transcript is deleted after 1 year. The user can delete one call or all calls. The privacy policy and the Google Play Data safety form must say all of this before any beta.
- 2026-12-12. Call transcripts are left out of Android backup and device transfer, so a deleted or year-old call never comes back from a Google account or on a new phone. The garage, the scans, and the settings still back up and restore. See [call history on the phone](architecture.md#call-history-on-the-phone).
- 2026-12-11. Users sign in with Google or Apple only and get all their data on another device. Otto has a memory of short facts about the user and open issues for each car, which the user can see and delete. See [the architecture](architecture.md).
- 2026-12-11. The backend follows Simple AI's stack, so that Kevin learns it: Rails on AWS, with Postgres, and S3 for files such as logbook receipts. See [the architecture](architecture.md).
- 2026-12-11. Rails runs on AWS Lightsail containers, to save cost while Otto has about 5 users. See [the architecture](architecture.md) and [the running costs](recommendations/running-costs.md).
- 2026-12-11. Postgres runs on AWS RDS, `db.t4g.micro`, Single-AZ, encrypted at rest. It costs less than the encrypted $30 Lightsail database plan, and the Supabase free-tier egress is already used up. The private path from Lightsail to RDS should go through VPC peering. It is unverified until the test in [the AWS setup](aws-setup.md) passes. See [the architecture](architecture.md) and [the running costs](recommendations/running-costs.md).
- 2026-12-11. The lead developer merges a pull request into `dev` once CI passes at its head commit. Merges into `master` and releases stay with Kevin. This replaces "Kevin merges every pull request".
- 2026-12-11. A ticket keeps going after a failed QA round. The lead developer fixes it, a new QA session reviews it, and the lead developer merges it into `dev` once QA passes and CI is green. See [the team workflow](proposals/team-workflow.md).
- 2026-12-11. The repository is private, and Otto is a paid commercial app. All rights are reserved. Kevin stays on GitHub Free, so GitHub does not enforce the `dev` and `master` ruleset. The `direct-push` workflow flags any commit on `dev` or `master` that did not come through a merged pull request. The Play developer account comes later.
- 2026-12-11. Otto's voice cascade runs on Gemini only: speech-to-text, the text model, and text-to-speech, with one Gemini API key. Cartesia is a later option, only if Gemini speech feels too slow. Until Rails hands out short-lived tokens, the key reaches a build only from the `GEMINI_API_KEY` GitHub secret or from the git-ignored `local.properties`. A debug APK with the key built in is for Kevin's own testing only. See [the running costs](recommendations/running-costs.md).
- 2026-12-11. Otto's average turn takes about 1 second, from the user's last word to the first word of the real answer, and CI gates it at 1,000 ms. "Otto here!" and fillers are pre-recorded, with variants picked at random. The car's codes and data stay in context, so no turn fetches them. See [the architecture](architecture.md#fast-turns).
- 2026-12-11. When a voice service hangs or times out, Otto apologises and keeps listening. The call does not end.
- 2026-12-11. The garage stays one JSON file on the phone until the backend is up.
- 2026-12-11. The app stays connected to the adapter after a scan instead of disconnecting, and reconnects when the link drops, following LEGION's persistent link.
- 2026-12-11. A call keeps running in the background, like a phone call, under one foreground service with a "Call with Otto" notification. See #52.
- 2026-12-11. The adapter link stays on in the background, with or without a call, so Otto can alert the driver. It stops only when the user disconnects, forgets the adapter, or the link is lost. See #52.
- 2026-12-11. Otto alerts the driver to a new code or to any value outside its safe range. He watches every value the car exposes over OBD, not only coolant. The user chooses a spoken alert or a notification only. See #53.
- 2026-12-12. The phone reaches Gemini through the Rails backend. Rails holds the Gemini key and forwards the cascade's calls: speech-to-text, the text model, and text-to-speech. The reason is that Gemini ephemeral tokens work only with the Live API, per https://aistudio.google.com/docs/live-api/ephemeral-tokens, read on 2026-12-11. The added hop must be measured against the 1,000 ms turn gate once the backend is deployed. This replaces "until Rails hands out short-lived tokens" in the 2026-12-11 Gemini line. #82 builds the proxy.
- 2026-12-12. Stored VIN hashes are keyed with a server secret, HMAC-SHA256, not plain SHA-256, because a plain hash of a VIN can be brute-forced. The phone sends the VIN over TLS, and Rails hashes it with `VIN_HASH_KEY` and never stores or logs the raw VIN. See #83.
- 2026-12-12. `DAILY_TURN_LIMIT` is 100 for the first testers.
- 2026-12-12. carwiz's AWS resources live in `us-east-2`, Ohio. The account was made with AWS's 2026 sign-up experience inside a project whose home Region is `us-east-2`, and a service control policy on that project denies EC2 and RDS calls in `us-east-1`. Unlocking more Regions needs advanced features, which cannot be undone and end the Free plan. `us-east-1` was never a ruling. It came from the Virginia prices in #70. See [the project Region lock](aws-setup.md#the-project-region-lock).
- 2026-12-12. IAM Identity Center, step 3 of [the AWS setup](aws-setup.md), is skipped for now, so that the account stays on the Free plan and keeps its credits, which expire on 2027-06-12. The balance read $140 on 2026-12-12. Sign-in is `aws login` with a named CLI profile. The account moves to the Paid plan before the backend has real users, and step 3 is done then. Until the upgrade, RDS keeps automated backups for 1 day, because the Free plan refuses 7. They go to 7 days after the upgrade.
- 2026-12-12. The private path from Lightsail to RDS through VPC peering works. [The private path test](aws-setup.md#test-the-private-path) passed, so the database stays private with no public IPv4 address. This settles the open point in the 2026-12-11 Postgres line.
- 2026-12-13. A spoken call plays through the car's Bluetooth when the car is connected, and it takes audio focus so that music pauses, like a phone call. Kevin ruled on #195. With no Bluetooth, the call stays on the phone's speaker, as it did before the ruling. See [the call's audio route](architecture.md#the-calls-audio-route).
- 2026-12-13. When a real phone call or another app takes the audio during a spoken call, Otto holds: he stops speaking and listening, then resumes when the audio comes back, with no hang-up. A navigation prompt that ducks the audio does not hold. Typed messages still get text answers while held, with nothing spoken. A lasting loss of the audio also holds, and the call screen says "Tap Speaker to resume". The screen says "On hold". An Otto call started during a phone call starts held. A reply cut by the hold is said again after it, from the sentence Otto was on. Kevin ruled on #195. See [the call's audio route](architecture.md#the-calls-audio-route).
- 2026-12-13. A hold longer than 2 minutes drops the re-say. A second hold during a re-say pauses it, and the re-say goes on from the first sentence not heard when that hold ends. A call that starts during a phone call says its pickup when the phone call ends: the ring, then the pickup. A message typed during that hold takes the pickup's place. A hold during the ring also owes the opening. Kevin ruled on #195. See [the call's audio route](architecture.md#the-calls-audio-route).
- 2026-12-13. The call screen has a Mute key and one Speaker key that toggles the speaker on and off, in place of Speaker and Earpiece. Chat only stays. Mute turns the mic off, and Otto keeps talking. Kevin ruled on #220. Kevin also ruled on #220:
  - A typed message while muted is answered as usual and said aloud.
  - A voice call starts with the speaker off when the car's Bluetooth is connected, so it plays in the car, and with the speaker on when it is not.
  - Bluetooth that never connects falls back to the loudspeaker, not the earpiece, and the Speaker key turns on to match.
  - A mute in the middle of a question answers what was heard before the mute.

  See [mute and the Speaker key](design/cluster.md#mute-and-the-speaker-key-220).
- 2026-12-13. A clean save from `save_car_details` or `log_service` speaks a fixed confirmation at once, while the second model round runs beside it. The model is told the line was already spoken, and adds only safety advice or an answer to another question. When it adds words, Otto speaks them after the line and asks nothing more. When it adds none, Otto in setup asks the next missing detail, or closes with "That's all I need." and an open question when none is left, and outside setup he waits. Each line rotates among three wordings. Kevin ruled on #198, signed off the wording on #232, and confirmed on #198 that round 2 runs beside the line after the first version, which skipped it, failed the gate. See [fixed save confirmations](architecture.md#fixed-save-confirmations).
- 2026-12-13. Otto's echo tail stays at 640 ms: for that long after his playback ends, ordinary speech starts no turn, and a short answer that ends inside it is dropped. The tail is tuned later from the `turn_start` and `echo_tail_speech` marks on a bench call. Kevin ruled on #195. See [turn detection](architecture.md#voice-module-layout-checkpoint-2).
- 2026-12-13. Speech-to-text hears nothing before the user's first turn starts, so the echo of Otto's ring and greeting never reaches it. Words said over the greeting reach speech-to-text only through the first turn's pre-roll, 544 ms or more before the turn starts. Kevin ruled on #231. See [the voice module layout](architecture.md#voice-module-layout-checkpoint-2).
- 2026-12-13. Otto speaks every reply in one of six tones: Advisor (the default), Concerned, Steady, Relaxed, Sorry and Slower. The model tags each reply, and rules override the tag for a repeat request, a frustrated user and the app's own lines. One tone per reply. A missing or unknown tag falls back to Advisor. Otto talks about anything to do with cars and driving, with a warm steer-back for anything else. Kevin approved the plan on #235. See [Otto's tone](proposals/otto-tone.md).

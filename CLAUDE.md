# carwiz

carwiz is a consumer app that turns a phone and an OBD2 adapter into a mechanic you can talk to. Android comes first, then iOS.

The repository holds agent tooling, planning docs, and the Gradle scaffold for the Android app and the shared Kotlin Multiplatform core. Build and test with `./gradlew build`.

## Read these first

1. [The product brief](docs/product-brief.md) says what the product is.
2. [The open decisions](docs/open-decisions.md) list what is not decided. Never treat an open decision as settled.
3. [The LEGION reuse notes](docs/legion-reuse.md) list code and findings from the owner's earlier project.
4. [The cloud agents guide](docs/cloud-agents.md) says how a cloud session works on this repository.

## Rules

- The repository is public. The owner made it public on 2026-12-12, because Otto is a portfolio piece first and public repositories get free CI minutes. Commit no keys, tokens, personal data, device logs, or voice recordings. Keys go in `local.properties` on a laptop, or in a network secret in a cloud environment.
- Everything an agent needs must be in this repository or on GitHub. A cloud session cannot read the owner's laptop, and it keeps no memory between sessions. Write durable facts and decisions into `docs/`.
- Product direction and the open decisions belong to the owner. Ask before you settle one.
- Quote the owner only for a deliberate ruling.
- Never force-push `dev` or `master`, and never delete them.
- Run `python tools/checks/repo_check.py` before you push. CI runs the same check.

## How we build

The owner chose pstack on 2026-12-11. pstack is Lauren Tan's agent workflow, vendored under `.claude/`.

- Run every task through the `poteto-mode` skill. It picks the playbook, the principles, and the subagents. Read `.claude/docs/harness/claude-code.md` once per session, because pstack skills use Cursor names.
- Spawn subagents as `poteto-agent` with the model and effort from `.claude/rules/pstack-models.md`. Never spawn a subagent on Fable.
- Follow [the code structure rule](.claude/rules/code-structure.md): one job per file, the line caps, the module boundaries, and ports for every vendor.
- Code carries no comments. Names, types, and tests carry the meaning. A comment survives only when it records a constraint that the code cannot express and that the team cannot change. Start that comment with `CONSTRAINT:`. `repo_check.py` fails any other comment in Kotlin or Ruby.
- Run `/deslop` before you commit. Run `/no-comments` before review. It spawns the `comment-sicko` agent.
- Docs, commit messages, and pull request text follow the `technical-writing` and `unslop` skills.
- Keep pull request descriptions short. See `.claude/rules/pr-style.md`.

The team workflow is decided. Follow [the team workflow](docs/proposals/team-workflow.md): roles, method, branching, the QA round, and the definition of done. These two rules also hold.

- Work lands on `dev` by pull request. `master` takes only a pull request from `dev`. Push to neither directly. GitHub deletes a branch when its pull request merges. Delete your branch yourself when its pull request is abandoned. Never leave a finished branch on GitHub, and never hold more than 10 branches besides `dev` and `master`. If you cannot delete one, ask Kevin to.
- Make one logical change in each commit. Add files by path, not with `git add -A`.

## Where things are

| Path | What it holds |
| --- | --- |
| `docs/` | The product brief, the v1 requirements, the open decisions, the architecture, the reuse notes, the cloud guide, the QA review guide, the draft privacy policy, and the `design/`, `proposals/`, `recommendations/`, and `notes/` folders. `design/cluster.md` is the signed-off UI spec. |
| `.claude/skills/` | Vendored skills: pstack, Kotlin, Compose, Android testing, adb, and planning. `ATTRIBUTION.md` lists the sources. |
| `.claude/agents/` | The pstack agents `poteto-agent` and `comment-sicko`. |
| `.claude/docs/`, `.claude/README.md` | The pstack guide and the Claude Code adapter. |
| `.claude/rules/` | Rules that load in every session: reply style, pull request style, subagent models, and code structure. |
| `.claude/settings.json` | One hook, which blocks destructive commands. |
| `tools/checks/` | `repo_check.py`, its self-test, and the hook self-test. |
| `tools/hooks/` | The hook script. |
| `tools/fixed_clips/` | `render_fixed_clips.py`, which renders Otto's pickups, fillers and spoken failure lines in his Gemini voice from `androidApp/src/main/assets/fixed_clips/lines.json`, and its self-test. `shared/gemini/speech-request.json` is the phone's speech request, which the script sends and a test pins. |
| `tools/gates/` | The model gates: the cases, `run_gates.py`, which runs the dumped requests against Gemini on a laptop, and its self-test. `./gradlew :androidApp:dumpGates` writes the requests. See its readme. |
| `tools/vendor/` | `vendor_pstack.py`, which refreshes the vendored pstack, and `vendor_obdex_codes.py`, which refreshes the trouble code list. |
| `scripts/` | `setup-android-sdk.sh`, which installs the Android SDK in a cloud session. |
| `.github/workflows/` | `checks.yml`, the CI checks and debug APK. `direct-push.yml`, which flags commits on `dev` or `master` that skipped a pull request. `deploy-backend.yml`, which deploys the backend to Lightsail when started by hand. See [the AWS setup](docs/aws-setup.md#deploy-the-backend). `release-aab.yml`, which builds a signed bundle for Play internal testing when started by hand. See [the release guide](docs/release.md). |
| `androidApp/` | The Android app, in Jetpack Compose, with the OkHttp transports for the Gemini voice adapters under `voice/gemini/` and the background service under `background/`. The application id `app.otto` is a placeholder until the package id decision. |
| `shared/model/` | Kotlin Multiplatform domain types. |
| `shared/obd/` | Kotlin Multiplatform OBD and ELM327 code. It reaches the adapter only through `ByteLink`. |
| `shared/garage/` | Kotlin Multiplatform code for the user's cars, their scans, each car's health, and the saved profile of each adapter. It reads and writes the garage file through `TextFile`, keeps a copy of a bad garage file through `SetAside`, and reaches the radio through `AdapterRadio`. `AdapterLink` keeps the adapter link open and reconnects it, `CarWatch` holds the link and refreshes the car for the whole app, and `SavedHold` remembers the held adapter across a restart. |
| `shared/voice/` | Kotlin Multiplatform code for calling Otto: the call coordinator and its one-job parts. It reaches the mic, the speaker, the voice vendors, Otto's memory, and the car's data only through ports that it owns. |
| `shared/gemini/` | Kotlin Multiplatform Gemini adapters for the voice ports: speech-to-text, the text model, and speech out. Each app supplies the network through `GeminiStream` and `LiveSockets`. |
| `shared/ios/` | The `OttoShared` framework for the iPhone app: the iOS mic, speaker, audio routing, and backend transports, and `OttoPhone`, the one class Swift calls. iOS targets only. |
| `iosApp/` | The SwiftUI iPhone app. `project.yml` is the XcodeGen spec. See [the iOS build](docs/ios.md). |
| `codemagic.yaml` | The Codemagic workflow that builds the iPhone app for the simulator. |
| `backend/` | The Rails API app on Postgres: install registration, the install check, and the daily voice turn limit. Its readme lists the endpoints. The `backend` job in `checks.yml` tests it and builds its container. |
| `gradle/libs.versions.toml` | The version catalog. |
| `.scratch/` | Maps and tickets from `/wayfinder`. It does not exist until the first map. |

For Kotlin or Compose work, start at the `using-chrisbanes-skills` skill. It routes to the focused skills.

# carwiz

carwiz is a consumer app that turns a phone and an OBD2 adapter into a mechanic you can talk to. Android comes first, then iOS.

The repository holds agent tooling, planning docs, and the Gradle scaffold for the Android app and the shared Kotlin Multiplatform core. Build and test with `./gradlew build`.

## Read these first

1. [The product brief](docs/product-brief.md) says what the product is.
2. [The open decisions](docs/open-decisions.md) list what is not decided. Never treat an open decision as settled.
3. [The LEGION reuse notes](docs/legion-reuse.md) list code and findings from the owner's earlier project.
4. [The cloud agents guide](docs/cloud-agents.md) says how a cloud session works on this repository.
5. Before voice or latency work, read [the LEGION voice lessons](docs/notes/legion-voice-lessons.md). It compares how LEGION and Otto warm connections, cache, stream, and take turns, and ranks the gaps.

## Rules

- The repository is public, since the owner's ruling of 2026-12-12, because Otto is a portfolio piece first and public repositories get free CI minutes. Commit no keys, tokens, personal data, device logs, or voice recordings. Keys go in `local.properties` on a laptop, or in a network secret in a cloud environment.
- Everything an agent needs must be in this repository or on GitHub. A cloud session cannot read the owner's laptop, and it keeps no memory between sessions. Write durable facts and decisions into `docs/`.
- Product direction and the open decisions belong to the owner. Ask before you settle one.
- Quote the owner only for a deliberate ruling.
- Never force-push `dev` or `master`, and never delete them.
- Run `python tools/checks/repo_check.py` before you push. CI runs the same check.
- Never start a run that bills the owner's API keys, such as the model gates, the call simulations, a bench, or a clip render, until he approves it and its estimated cost. This holds for a batch over `dev` too. The owner ruled this on 2026-12-18. Each runner refuses to start without `--confirm-spend`. See [ask before any paid run](docs/cloud-agents.md#ask-before-any-paid-run).

## How we build

The owner chose pstack on 2026-12-11. pstack is Lauren Tan's agent workflow, vendored under `.claude/`.

- Before you build or change code, read `.claude/skills/poteto-mode/SKILL.md` in full and follow it. This holds for every session, thread, and subagent, so put the same instruction in each subagent's brief. The skill picks the playbook, the principles, and the subagents. The Skill tool cannot load it, because pstack skills set `disable-model-invocation`, so read the file. Do not edit the vendored frontmatter, because `tools/vendor/vendor_pstack.py` overwrites it.
- Read `.claude/docs/harness/claude-code.md` once per session, because pstack skills use Cursor names.
- Spawn subagents as `poteto-agent` with the model and effort from `.claude/rules/pstack-models.md`. Never spawn a subagent on Fable.
- Run `/deslop` before you commit. Run `/no-comments` before review. It spawns the `comment-sicko` agent.
- Docs, commit messages, and pull request text follow the `technical-writing` and `unslop` skills.

Follow [the team workflow](docs/proposals/team-workflow.md), which is decided. These rules also hold.

- Work lands on `dev` by pull request. Never push to `dev` or `master` directly.
- GitHub deletes a branch when its pull request merges, or when another merged pull request has all of its commits. See [branching](docs/proposals/team-workflow.md#branching). Delete your branch yourself when its pull request is abandoned. Never leave a finished branch on GitHub, and never hold more than 10 branches besides `dev` and `master`. If you cannot delete one, ask Kevin to.
- A pull request that changes something Android users can notice adds one plain sentence for them in `docs/play/whats-new/`, which becomes Google Play's "What's new". See [the release notes](docs/release.md#how-the-release-notes-are-made).
- Make one logical change in each commit. Add files by path, not with `git add -A`.
- Android and iPhone ship the same features at the same time. A user-facing feature lands on both apps before a release. A pull request for one app names its partner pull request or issue, and the release waits for both. See [parity](docs/proposals/team-workflow.md#android-and-iphone-parity).

## Where things are

| Path | What it holds |
| --- | --- |
| `docs/` | Product, planning, and runbook docs. `design/switchboard.md` is the UI spec. Kevin picked the Switchboard style on 2026-12-18. |
| `.claude/skills/`, `.claude/agents/`, `.claude/docs/` | Vendored skills and agents, the pstack guide, and the Claude Code adapter. `.claude/skills/ATTRIBUTION.md` lists the sources. |
| `.claude/rules/` | Rules that load in every session. |
| `tools/` | The repository check and its self-tests, the hook script, the server alarm, the fixed clip renderer, the model gates, the call simulations, the simulated car for filming, and the vendoring scripts. The gates, the simulations, and the filming car each have a readme, [gates](tools/gates/README.md), [simulations](tools/sims/README.md), and [filming](tools/promo/README.md). |
| `scripts/setup-android-sdk.sh` | Installs the Android SDK in a cloud session. |
| `.github/workflows/` | CI, the direct-push flag, the cleanup of merged branches, the Play bundle for internal testing, the release on each merge to `master` ([release guide](docs/release.md)), the backend deploy ([AWS setup](docs/aws-setup.md#deploy-the-backend)), the copy of every key that each release saves in AWS ([the copies](docs/aws-setup.md#every-key-has-a-copy-in-aws)), and the server alarm ([when the server is down](docs/server-down.md)). |
| `androidApp/` | The Android app, in Jetpack Compose. Its application id is `com.kevinmyo.otto`. The Kotlin packages stay under `app.otto`. |
| `shared/` | The Kotlin Multiplatform modules. The module table in `.claude/rules/code-structure.md` says what each holds. |
| `iosApp/`, `.github/workflows/ios.yml` | The SwiftUI iPhone app and its simulator build, on GitHub Actions. `codemagic.yaml` holds the same build for Codemagic. See [the iOS build](docs/ios.md). |
| `backend/` | The Rails API app on Postgres. Its readme lists the endpoints. |
| `car_builder/` | The Python package that turns the photos of a car into its 3D model on a server with a graphics card, and the part that runs it on Modal. The app does not reach it yet. See [its readme](car_builder/README.md). |
| `site/` | Otto's website, a static page. It is online at otto.kevinwin.dev, and a merge does not update it. See [its readme](site/README.md). |
| `infra/` | CloudFormation that Kevin applies from the laptop, such as the direct voice key user and budget, the server alarm, and the permission to save the copies of the keys. See [direct voice](docs/direct-voice.md#set-it-up) and [the alarms](docs/server-down.md#how-the-alarms-work). |
| `.scratch/` | Maps and tickets from `/wayfinder`. It does not exist until the first map. |

For Kotlin or Compose work, start at the `using-chrisbanes-skills` skill. It routes to the focused skills.

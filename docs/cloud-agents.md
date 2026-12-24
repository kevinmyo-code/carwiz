# Work on carwiz from a cloud session

A Claude Code cloud session runs on Anthropic's servers. It clones this repository from GitHub, so it works while the owner's laptop is off. Scheduled cloud tasks run the same way.

Remote Control is different. It is a window into a session that runs on the laptop, so the laptop must stay on.

The facts on this page come from the Claude Code documentation at `https://code.claude.com/docs/en/`, read on 2026-12-10. The pages are `claude-code-on-the-web`, `cloud-environments`, `web-quickstart`, `routines`, and `github-actions`. The last section lists what a real cloud session confirmed.

## What the owner's account needs

The smoke test on 2026-12-11 showed that the owner's account already meets the first two needs. Check them again if the repository goes private or when you make a new cloud environment.

1. Cloud sessions need push access to the repository. A session can clone a public repository with no setup, but a push needs a GitHub connection. For a private repository, the Claude GitHub App must be installed on the GitHub account with `carwiz` in its repository list. Running `/web-setup` in Claude Code on the laptop is the other way to connect.
2. The cloud environment must reach `dl.google.com`, because Google serves the Android SDK from that host. The documentation does not list that host in the default allowed domains. The account's Default environment reached it in the smoke test. In a new environment, add it under **Allowed domains** in the environment settings at `claude.ai/code`.
3. Cloud sessions do not load plugins from the laptop. pstack is vendored under `.claude/` for that reason. Add any other plugin at `claude.ai/customize/plugins`, or vendor it.

## What a cloud session loads from this repository

| Item | Loaded |
| --- | --- |
| `CLAUDE.md` | Yes |
| `.claude/rules/` | Yes |
| `.claude/skills/`, `.claude/agents/`, `.claude/commands/` | Yes |
| Hooks and deny rules in `.claude/settings.json` | Yes, when the session has one repository. No, in a session with several repositories or in a Project. |
| Allow rules in `.claude/settings.json` | No |
| `.mcp.json` | Yes, when the session has one repository |
| The owner's user-level `CLAUDE.md`, skills, and plugins | No |
| Memory from earlier sessions | No |

A cloud session keeps no memory, so write every durable fact into the repository.

A cloud session cannot load pstack through the Skill tool, because each pstack skill sets `disable-model-invocation`. Only a person typing `/poteto-mode` loads it as a command. So every session, thread, and subagent that builds or changes code reads `.claude/skills/poteto-mode/SKILL.md` in full first and follows it, as `CLAUDE.md` says. Do not remove the flag from the vendored frontmatter. `tools/vendor/vendor_pstack.py` overwrites it on the next vendor run.

## What the cloud machine has

- Ubuntu 24.04 with about 4 CPU cores, 16 GB of memory, and 30 GB of disk.
- OpenJDK 21 with Gradle and Maven, Node 22, Python 3, Docker, `git`, and `gh`.
- No Android SDK.
- No Ruby on the 2026-12-11 list.
- No device emulator. Run tests that need a phone or an emulator on the laptop. Run unit tests on the JVM in the cloud.

A command in the foreground times out after 2 minutes by default. Set `BASH_DEFAULT_TIMEOUT_MS` and `BASH_MAX_TIMEOUT_MS` in the environment to raise the limit for Gradle builds.

## Add the Android toolchain

`scripts/setup-android-sdk.sh` installs the Android command-line tools, platform-tools, platform 36, and build-tools 36 under `/opt/android-sdk`, and prints `ANDROID_HOME`. It is safe to run again. On 2026-12-11 a cloud session ran it in under a minute, then ran `./gradlew build` with `ANDROID_HOME=/opt/android-sdk`, and the build passed. The build compiles the shared modules for iOS on Linux too.

The current command-line tools say that `sdkmanager` is deprecated in favour of the `android` command, and they no longer need `--licenses`. `sdkmanager` still installs packages.

Maven Central sometimes answers with HTTP 429 during a build. Run the build again.

Two places can run the script.

- The setup script field in the environment settings runs as root before Claude Code starts. The result is cached when the script finishes in about 5 minutes. The cache is rebuilt when the script or the allowed domains change, and it expires after about 2 days. The field takes pasted text, so keep the real script in `scripts/` and paste it.
- A `SessionStart` hook in `.claude/settings.json` runs in every session and is not cached. Start the hook with `[ "$CLAUDE_CODE_REMOTE" = "true" ] || exit 0` so that it does nothing on a laptop. Append `export` lines to the file named by `CLAUDE_ENV_FILE` to set variables for later commands.

## Keep secrets out of the repository and out of the machine

The repository is public, so anything committed is readable by anyone. Never commit a key.

Everyone who uses a cloud environment can read its environment variables. For a vendor API key, use a network secret in the environment settings. The proxy adds the key to requests for the hosts that you list, and the key never enters the machine.

## Ask before any paid run

Anthropic, Bedrock, Cartesia, Cloudflare, Gemini, and Vertex bill the owner's own keys. The owner ruled on 2026-12-18 that no run that spends money starts until he approves it. This covers the model gates, the call simulations, the calls with [a live owner](../tools/sims/README.md#let-a-live-owner-answer), the benches in `tools/bench`, the fixed clip renders, and any other script that calls a paid API.

- Ask the owner first. Name the run, what it checks, and its estimated cost in US dollars.
- Start it only after he says yes. His yes covers that run, not the next one. A request from another agent is not his approval.
- Pass `--confirm-spend` to a Python runner, or `-Potto.confirmSpend` to `./gradlew :androidApp:simulateCalls` or `:androidApp:talkToOtto`. Without the flag each runner stops before it reads a key or calls the server. `tools/checks/repo_check.py` fails any script under `tools/` that reads a key and does not require the flag.
- Never run the gates or the simulations for each pull request. A batch over what landed on `dev` needs his approval too.
- `talkToOtto` also registers pretend phones on the live server. They count as users in `/admin` until the run deletes them. Ask the owner to approve the phones as well as the cost, and see [how to delete the ones that a stopped run leaves](../tools/sims/README.md#pretend-phones).

The per-run costs and the spend caps are in [the gates cost rule](../tools/gates/README.md#cost).

## Guards that do not depend on the session

A hook does not load in every kind of cloud session, so the important guards are on GitHub.

- Secret scanning and push protection are on. GitHub rejects a push that contains a known key format.
- The `protect-dev-master` ruleset is enforced now that the repository is public. The `direct-push` workflow still flags any commit on `dev` or `master` that skipped a pull request.
- The `checks` workflow runs `tools/checks/repo_check.py` on every push to `dev` or `master` and on every pull request. It also runs the Android build, the server tests, and the iPhone build when a change needs them. Outside `master` it skips the iPhone build when [a trial build](one-iphone-build.md#start-with-a-trial-build) of the same iPhone files has built the app, and it waits for one that a Mac is still building. A push to `dev` checks everything that changed since the last commit on `dev` that passed, so a newer merge cannot hide a failed or cancelled job. A run on `dev` is never cancelled halfway. A newer merge waits for it, and only the newest one waits. Its last job, `all-checks`, is red when any other job fails, is cancelled, or runs out of time.
- GitHub drops an iPhone build that finds no free Mac in about 15 minutes. On 2026-12-22 it dropped 16 builds in seven hours. `ios / simulator-build` then shows as cancelled, with the note "The job was not acquired by Runner of type hosted", and `all-checks` is red although no test failed. On `dev`, leave it alone. The run of the next merge covers the same changes, and a second try can push a newer waiting run out of the queue.
- On a pull request, or for a trial build of a branch, do not wait for a Mac. `python tools/checks/get_mac.py <number or branch>` starts the build afresh until a Mac takes it. A try takes about 15 to 35 seconds for a trial build, and 45 to 60 seconds for a pull request. As measured on 2026-12-22, GitHub looks for a free Mac in the first 5 seconds, and again after 5 and 10 minutes, and one look in seven found one. Most builds that were started afresh had a Mac within 10 minutes, and the slowest took 15. The tool leaves a build alone once a Mac runs it. It restarts the other checks of a pull request that are still going. GitHub allows [50 restarts of one run](https://github.blog/changelog/2026-04-10-actions-workflows-are-limited-to-50-reruns/).
- For a change to the iPhone files, [check what lands first](one-iphone-build.md#check-what-lands-first), and [start with a trial build](one-iphone-build.md#start-with-a-trial-build). You do not need a slot from another session. One build can also land several pull requests.

The cloud git proxy does not limit which branch a session pushes to, but it answers 403 when a session deletes one. The `merged-branches` workflow deletes merged branches on GitHub instead. The branch rules are in [the team workflow](proposals/team-workflow.md#branching).

## What was tested

One cloud session ran against this repository on 2026-12-11 at 02:47 UTC. It was a one-time scheduled cloud task on the account's Default environment, with the Sonnet model and no connectors. It checked out `main` at commit `5b8b537`.

| Check | Result |
| --- | --- |
| Clone | The session started inside a clone of the repository. |
| `CLAUDE.md` and `.claude/rules/` | Loaded. The session quoted the first sentence of `CLAUDE.md`, the first bullet of the reply style rule, and the `swarm workers` line of the model rule. |
| Project skills | Offered. The session listed `using-chrisbanes-skills`, `shepherd`, `bro`, `show-your-work`, `ui-polish`, and `compose-side-effects`. |
| Plugins | Only `anthropic-skills` skills were offered. No `pstack` skills and no `mattpocock-skills` skills were offered. |
| `tools/checks/repo_check.py` and `tools/checks/guard_selftest.py` | Both passed, run with `python3`. |
| Hook | The hook blocked `adb uninstall com.example.none` and printed its reason. |
| Push | `git push -u origin claude/cloud-smoke-1210` succeeded. The test branch was deleted afterward. |

The machine reported these values.

- `CLAUDE_CODE_REMOTE` was `true`, and the user was `root`.
- It had 4 CPU cores, 15 GB of memory, and 60 GB of free disk.
- `python`, `python3`, `java`, `gradle` (8.14.3), `node`, `gh`, `unzip`, and `curl` were on the path. The Java version was not captured.
- `adb` and `sdkmanager` were not on the path, and `ANDROID_HOME` was not set.

The session requested one URL on each host with `curl`.

| Host | HTTP status |
| --- | --- |
| `dl.google.com` | 200 |
| `maven.google.com` | 200 |
| `services.gradle.org` | 200 |
| `plugins.gradle.org` | 200 |
| `repo.maven.apache.org` | 429. The host answered and limited the request rate. |
| `generativelanguage.googleapis.com` | 404. The host answered, and the root path has no page. |
| `raw.githubusercontent.com` | 200 |

These items are not tested yet.

- A session on a private repository.
- A session with several repositories, or a Project. The documentation says that hooks do not load there.
- Plugins added at `claude.ai/customize/plugins`.

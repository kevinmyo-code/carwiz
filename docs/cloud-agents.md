# Work on carwiz from a cloud session

A Claude Code cloud session runs on Anthropic's servers. It clones this repository from GitHub, so it works while the owner's laptop is off. Scheduled cloud tasks run the same way.

Remote Control is different. It is a window into a session that runs on the laptop, so the laptop must stay on.

The facts on this page come from the Claude Code documentation at `https://code.claude.com/docs/en/`, read on 2026-12-10. The pages are `claude-code-on-the-web`, `cloud-environments`, `web-quickstart`, `routines`, and `github-actions`. The last section says which facts were also tested.

## Set up the owner's account once

Only the owner can do these three steps. No file in the repository can do them.

1. Give cloud sessions push access to the repository. A session can clone a public repository with no setup, but it cannot push. Install the Claude GitHub App on the GitHub account and include `carwiz` in its repository list, or run `/web-setup` in Claude Code on the laptop.
2. Open the environment settings from the environment selector at `claude.ai/code`. Keep network access on **Limited**, keep **Allow package managers** checked, and add `dl.google.com` to **Allowed domains**. Google serves the Android SDK from that host, and the default list does not include it.
3. Add the plugins that cloud sessions need at `claude.ai/customize/plugins`. A cloud session does not load plugins from the laptop, and it does not add the marketplaces that a repository lists in `.claude/settings.json`.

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

## What the cloud machine has

- Ubuntu 24.04 with about 4 CPU cores, 16 GB of memory, and 30 GB of disk.
- OpenJDK 21 with Gradle and Maven, Node 22, Python 3, Docker, `git`, and `gh`.
- No Android SDK.
- No device emulator. Run tests that need a phone or an emulator on the laptop. Run unit tests on the JVM in the cloud.

A command in the foreground times out after 2 minutes by default. Set `BASH_DEFAULT_TIMEOUT_MS` and `BASH_MAX_TIMEOUT_MS` in the environment to raise the limit for Gradle builds.

## Add the Android toolchain when the project exists

The repository has no Android project yet, so it has no SDK setup script yet. Write the script together with the Android scaffold, and test it in a cloud session.

The script must download the Android command-line tools from `dl.google.com`, accept the SDK licenses, and set `ANDROID_HOME`. The Android Gradle plugin then downloads the platform and the build tools that the project names.

Two places can run the script.

- The setup script field in the environment settings runs as root before Claude Code starts. The result is cached when the script finishes in about 5 minutes. The cache is rebuilt when the script or the allowed domains change, and it expires after about 2 days. The field takes pasted text, so keep the real script in `scripts/` and paste it.
- A `SessionStart` hook in `.claude/settings.json` runs in every session and is not cached. Start the hook with `[ "$CLAUDE_CODE_REMOTE" = "true" ] || exit 0` so that it does nothing on a laptop. Append `export` lines to the file named by `CLAUDE_ENV_FILE` to set variables for later commands.

## Keep secrets out of the repository and out of the machine

The repository is public. Never commit a key.

Everyone who uses a cloud environment can read its environment variables. For a vendor API key, use a network secret in the environment settings. The proxy adds the key to requests for the hosts that you list, and the key never enters the machine.

## Guards that do not depend on the session

A hook does not load in every kind of cloud session, so the important guards are on GitHub.

- Secret scanning and push protection are on. GitHub rejects a push that contains a known key format.
- A ruleset on `main` blocks force-pushes and deletion.
- The `checks` workflow runs `tools/checks/repo_check.py` on every push to `main` and on every pull request.

The cloud git proxy does not limit which branch a session pushes to. Whether `main` requires a pull request is in [the open decisions](open-decisions.md).

## What was tested

Nothing on this page was tested in a cloud session before the first commit. The results of the first smoke test go here.

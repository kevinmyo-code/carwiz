# Skill sources

The skills in this directory are copies of markdown files from other repositories. No package manager manages them. This file records where each one came from, its license, and what was changed.

All of them came through the owner's earlier project, LEGION (`github.com/kevinmyo-code/legion`, branch `dev`, commit `d5d0cd88624362a5f477b20ce9f568bd6b8531d3`), which had already vendored them. The upstream commits below are the ones LEGION recorded. The license texts in `LICENSES/` were fetched from each upstream repository at that commit on 2026-12-10.

To count the skills, run `ls -d .claude/skills/*/ | grep -v LICENSES | wc -l`. The count was 102 on 2026-12-14: 60 from pstack, 1 from cursor-team-kit, 38 from the other sources below, and 3 of the owner's own.

## Sources

| Source | Commit | License | Skills | State |
| --- | --- | --- | --- | --- |
| [chrisbanes/skills](https://github.com/chrisbanes/skills) | `484032a8` | Apache-2.0 | The 12 `compose-*` skills, the 5 `kotlin-*` skills, `shepherd`, and `using-chrisbanes-skills`. These are all 19 skills of that repository. | Verbatim |
| [skydoves/android-testing-skills](https://github.com/skydoves/android-testing-skills) | `8665ed59` | Apache-2.0, Copyright 2026 Jaewoong Eum | The 10 adb skills listed below | Verbatim |
| [rcosteira79/android-skills](https://github.com/rcosteira79/android-skills) | `80406d9a` | MIT, Copyright (c) 2026 Ricardo Costeira | `android-debugging`, `gradle-build-performance`, `android-gradle-logic`, `android-testing` | Edited by LEGION, as listed below |
| [android/skills](https://github.com/android/skills) | `6685cac2` | Apache-2.0, Google LLC | `testing-setup` with its `references/`, and `android-intent-security` | Verbatim |
| [google-gemini/gemini-skills](https://github.com/google-gemini/gemini-skills) | `87fb0173` | Apache-2.0, Google LLC | `gemini-live-api-dev` with its `LICENSE` and `references/` | Verbatim |
| [mattpocock/skills](https://github.com/mattpocock/skills) | `9603c1cc` | MIT, Copyright (c) 2026 Matt Pocock | `grilling`, `research`, `wayfinder` | `wayfinder` edited, as listed below |

The 10 adb skills are `connecting-to-devices`, `connecting-over-wifi`, `understanding-adb-architecture`, `installing-and-managing-apps`, `extracting-logs-with-logcat`, `capturing-screenshots-and-screenrecord`, `injecting-input-and-state`, `running-instrumented-tests-via-adb`, `extracting-test-artifacts`, and `scripting-adb-for-ci`. Upstream keeps them in category folders under `adb/`. Here each one sits in a folder named by its frontmatter `name`.

`using-chrisbanes-skills` is a router. It links to the other chrisbanes skills by relative path, so keep the folder names.

## Edits

- `android-debugging`. LEGION changed one pointer. It now names the vendored `compose-recomposition-performance` and `compose-stability-diagnostics` skills, because the upstream target was not vendored.
- `gradle-build-performance`. LEGION changed one link. It now names the vendored `android-gradle-logic` skill.
- `android-testing`. LEGION removed the "Test-first" section and changed two pointers to name the vendored `testing-setup` and `compose-focus-navigation` skills. Whether this repository works test-first is an open decision. If the answer is yes, restore the section from upstream.
- `wayfinder`. LEGION pointed the tracker sentence at `issue-tracker.md`. This repository changed the end of that sentence to name its tracker, GitHub Issues with maps in `.scratch/`.

`issue-tracker.md` is not a skill. It tells `wayfinder` where maps and tickets live. It started as `skills/engineering/setup-matt-pocock-skills/issue-tracker-local.md` from mattpocock/skills, and it was rewritten for this repository to use GitHub Issues.

## The owner's own skills

`bro`, `show-your-work`, and `ui-polish` are the owner's own skills. They live at user level on the owner's laptop, and a cloud session does not load user-level skills, so they are copied here.

- `ui-polish` is a verbatim copy of its three files.
- `bro` and `show-your-work` had references to the owner's laptop and to LEGION's rules. Those references were replaced with references to this repository.

The owner's `sitrep`, `recall`, and `why` skills read LEGION's board and logs. They were not copied.

## Not carried from LEGION

These exist in LEGION's `.claude/` and were left there on purpose.

| Item | Reason |
| --- | --- |
| `verify`, `verify-on-phone`, `maintain-screen-map` | They call LEGION scripts that do not exist here. |
| `to-spec`, `grillme`, `thermo-review` | They enforce LEGION's rule sections. Port them after this repository's workflow is decided. |
| `domain-modeling`, `prototype` | LEGION's copies are bound to LEGION's rules. The `mattpocock-skills` plugin provides the generic versions on the owner's laptop. `wayfinder` calls both skills, and a cloud session has neither until the plugin is added to the account or the two skills are vendored. |
| The agent definitions in `.claude/agents/` | The team shape is an open decision. They also name MCP servers that this repository does not have. |
| `.mcp.json` and `tools/mcp/` | No agent here calls an MCP server yet. |

## Plugins

pstack is vendored, because a cloud session does not load plugins from the laptop. `mattpocock-skills` and `cloudflare` are not vendored. See [the cloud agents guide](../../docs/cloud-agents.md).

### pstack

- Source: [cursor/plugins](https://github.com/cursor/plugins), folder `pstack`, version 0.15.51. Copied from a clone of cursor/plugins at 7ec1994 on 2026-12-14.
- License: MIT, Copyright (c) 2026 Lauren Tan. The text is in `LICENSES/pstack.txt`.
- Copied: every skill except `bro` into `.claude/skills/`, both agents into `.claude/agents/`, `docs/` into `.claude/docs/`, and `README.md` into `.claude/README.md`. Skills link to `../../docs/` and `../../README.md`, and those paths resolve under `.claude/`.
- Changed: `poteto-agent.md` has `model: opus` instead of a Cursor model slug, because Claude Code rejects that slug. Links into upstream `automations/` point at GitHub, because the automations are not copied. `bro` is skipped, because the owner's own `bro` is here.
- In a cloud session the skills have no `pstack:` prefix. Type `/poteto-mode`, not `/pstack:poteto-mode`.
- Refresh: run `python tools/vendor/vendor_pstack.py <pstack-dir> <deslop-dir>`. `<pstack-dir>` is the `pstack` folder of a newer clone of cursor/plugins.

### deslop

- Source: [cursor/plugins](https://github.com/cursor/plugins), `cursor-team-kit/skills/deslop`, commit `8b41f681`.
- License: MIT, Copyright (c) 2026 Cursor. The text is in `LICENSES/cursor-team-kit.txt`.
- Verbatim. `poteto-mode` calls it before every commit.

## Refresh a skill

1. Fetch the same path from the upstream repository at a newer commit.
2. For a verbatim skill, copy the file over the old one.
3. For an edited skill, compare the two files and merge by hand.
4. Update the commit in the table.
5. Run `python tools/checks/repo_check.py`.

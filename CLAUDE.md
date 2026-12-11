# carwiz

carwiz is a consumer app that turns a phone and an OBD2 adapter into a mechanic you can talk to. Android comes first, then iOS.

The repository is at the setup stage. It holds agent tooling and planning docs. It holds no app code yet.

## Read these first

1. [The product brief](docs/product-brief.md) says what the product is.
2. [The open decisions](docs/open-decisions.md) list what is not decided. Never treat an open decision as settled.
3. [The LEGION reuse notes](docs/legion-reuse.md) list code and findings from the owner's earlier project.
4. [The cloud agents guide](docs/cloud-agents.md) says how a cloud session works on this repository.

## Rules

- The repository is public. Commit no keys, tokens, personal data, device logs, or voice recordings. Keys go in `local.properties` on a laptop, or in a network secret in a cloud environment.
- Everything an agent needs must be in this repository or on GitHub. A cloud session cannot read the owner's laptop, and it keeps no memory between sessions. Write durable facts and decisions into `docs/`.
- Product direction and the open decisions belong to the owner. Ask before you settle one.
- Quote the owner only for a deliberate ruling.
- Never force-push `main`, and never delete it.
- Run `python tools/checks/repo_check.py` before you push. CI runs the same check.

## Interim workflow

The team workflow is an open decision. Until the owner decides it, follow these two rules.

- In a cloud session, push a branch and open a pull request. Do not push to `main`.
- Make one logical change in each commit. Add files by path, not with `git add -A`.

## Where things are

| Path | What it holds |
| --- | --- |
| `docs/` | The product brief, the open decisions, the reuse notes, and the cloud guide. |
| `.claude/skills/` | Vendored skills for Kotlin, Compose, Android testing, adb, and planning. `ATTRIBUTION.md` lists the sources. |
| `.claude/rules/` | Rules that load in every session: reply style and subagent models. |
| `.claude/settings.json` | One hook, which blocks destructive commands. |
| `tools/checks/` | `repo_check.py` and the hook self-test. |
| `tools/hooks/` | The hook script. |
| `.scratch/` | Maps and tickets from `/wayfinder`. It does not exist until the first map. |

For Kotlin or Compose work, start at the `using-chrisbanes-skills` skill. It routes to the focused skills.

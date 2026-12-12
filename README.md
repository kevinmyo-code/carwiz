# carwiz

carwiz is a consumer app that turns a phone and an OBD2 adapter into a mechanic you can talk to. You plug the adapter into the car, and you ask a voice agent what is wrong, what a trouble code means, or what to check before you buy a used car.

Android comes first, then iOS.

## Status

As of 2026-12-11 the repository holds planning docs, agent tooling, and the scaffold of the Android app and its shared Kotlin core.

## Start here

- [The product brief](docs/product-brief.md)
- [The open decisions](docs/open-decisions.md)
- [The LEGION reuse notes](docs/legion-reuse.md)
- [The cloud agents guide](docs/cloud-agents.md)

Agents read [CLAUDE.md](CLAUDE.md) first.

## Check the repository

	python tools/checks/repo_check.py
	python tools/checks/guard_selftest.py

The first command checks for tracked secrets and broken agent config. The second command tests the hook that blocks destructive commands. CI runs both on every push to `main` and on every pull request.

## License

The repository has no license file. All rights are reserved. The skills under `.claude/skills/` keep their own licenses, which are in `.claude/skills/LICENSES/`.

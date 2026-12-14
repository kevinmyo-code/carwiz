#!/usr/bin/env python3
"""Copy the pstack plugin into this repository, so cloud sessions get it.

	python tools/vendor/vendor_pstack.py <pstack-dir> [<cursor-team-kit-deslop-dir>]

<pstack-dir> holds `skills/`, `agents/`, `docs/`, and `LICENSE`. It is a local plugin cache, or
`pstack/` in a clone of https://github.com/cursor/plugins.
<cursor-team-kit-deslop-dir> is `cursor-team-kit/skills/deslop` from the same repository.

A cloud session does not load plugins from a laptop, so the skills go to `.claude/skills/`, the
agents to `.claude/agents/`, the docs to `.claude/docs/`, and the README to `.claude/README.md`.
Skills link to `../../docs/harness/claude-code.md` and `../../README.md`, which resolve under
`.claude/`.

Changes from upstream:
- `bro` is skipped. The repository has the owner's own `bro`.
- `poteto-agent` gets `model: opus`, because Claude Code rejects the Cursor model slug.
- Doc links into upstream `automations/` point at GitHub, because the automations are not copied.

Safe to rerun. It replaces what it copied before and touches nothing else.
"""

import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
UPSTREAM_AUTOMATIONS = "https://github.com/cursor/plugins/blob/main/pstack/automations/"
SKIP_SKILLS = {"bro"}


def replace_dir(src, dst):
	if dst.exists():
		shutil.rmtree(dst)
	shutil.copytree(src, dst)


def main():
	src = Path(sys.argv[1])
	claude = ROOT / ".claude"
	skills = sorted(p for p in (src / "skills").iterdir() if p.is_dir() and p.name not in SKIP_SKILLS)
	for skill in skills:
		replace_dir(skill, claude / "skills" / skill.name)
	replace_dir(src / "docs", claude / "docs")
	for doc in (claude / "docs").rglob("*.md"):
		text = doc.read_text(encoding="utf-8")
		if "../../automations/" in text:
			doc.write_text(text.replace("../../automations/", UPSTREAM_AUTOMATIONS), encoding="utf-8", newline="")
	readme = (src / "README.md").read_text(encoding="utf-8")
	(claude / "README.md").write_text(readme.replace("./automations/", UPSTREAM_AUTOMATIONS), encoding="utf-8", newline="")
	(claude / "agents").mkdir(exist_ok=True)
	for agent in (src / "agents").glob("*.md"):
		text = agent.read_text(encoding="utf-8")
		if agent.name == "poteto-agent.md":
			text, n = re.subn(r"^model: .+$", "model: opus", text, count=1, flags=re.MULTILINE)
			if n != 1:
				print("poteto-agent.md has no model line; upstream changed")
				return 1
		(claude / "agents" / agent.name).write_text(text, encoding="utf-8", newline="\n")
	licenses = claude / "skills" / "LICENSES"
	licenses.mkdir(exist_ok=True)
	shutil.copyfile(src / "LICENSE", licenses / "pstack.txt")
	count = len(skills)
	if len(sys.argv) > 2:
		replace_dir(Path(sys.argv[2]), claude / "skills" / "deslop")
		count += 1
	print(f"vendored {count} skills, {len(list((src / 'agents').glob('*.md')))} agents, and docs")
	return 0


if __name__ == "__main__":
	sys.exit(main())

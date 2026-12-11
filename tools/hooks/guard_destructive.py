#!/usr/bin/env python3
"""PreToolUse hook for Bash. It blocks a few commands that destroy data that git cannot restore.

Blocked everywhere:
- A forced `git push`. The repository is public, and a forced push rewrites history that other
  clones already hold. `--force-with-lease` is not blocked.
- `adb uninstall`, `pm uninstall`, and `pm clear`. Each one wipes the app's data on a real phone.

Blocked only outside a Claude Code cloud session, because a local checkout can hold another
agent's unsaved work and a cloud checkout is disposable:
- `git reset --hard`.
- `rm -rf` on a path that is not under a temp directory.

The hook reads the hook JSON on stdin and checks `tool_input.command`. On a match it prints the
reason to stderr and exits 2, which blocks the command. Every other outcome exits 0, and that
includes a bug in this hook.

The idea is from everything-claude-code, `scripts/hooks/gateguard-fact-force.js` (MIT,
Copyright (c) 2026 Affaan Mustafa). No upstream code is used.

Try it:
	echo '{"tool_input":{"command":"git push --force"}}' | python tools/hooks/guard_destructive.py
"""

import json
import os
import re
import shlex
import sys

WIPES_PHONE_DATA = (
	"This command deletes the app's data on the phone: its database, its saved keys, and its "
	"permissions. Use `adb install -r <apk>` to reinstall and keep the data. If a wipe is wanted, "
	"the owner runs it by hand."
)

EVERYWHERE = [
	(re.compile(r"\bpm\s+uninstall\b"), "pm uninstall", WIPES_PHONE_DATA),
	(re.compile(r"\badb\b[^;&|\n]*\buninstall\b"), "adb uninstall", WIPES_PHONE_DATA),
	(re.compile(r"\bpm\s+clear\b"), "pm clear", WIPES_PHONE_DATA),
]

LOCAL_ONLY = [
	(
		re.compile(r"\bgit\b[^;&|\n]*\breset\b[^;&|\n]*--hard\b"),
		"git reset --hard",
		"It discards every uncommitted change in the checkout, and another agent may be working in "
		"it. For one file, use `git checkout -- <file>`. To start clean, use a worktree.",
	),
]

TEMP_PARTS = ("tmp", "temp", ".tmp", "scratchpad")


def tokens(segment):
	try:
		return shlex.split(segment)
	except ValueError:
		return segment.split()


def is_forced_push(segment):
	toks = tokens(segment)
	if "git" not in toks:
		return False
	rest = toks[toks.index("git") + 1:]
	i = 0
	while i < len(rest) and rest[i].startswith("-"):
		i += 2 if rest[i] in ("-C", "-c") else 1
	if i >= len(rest) or rest[i] != "push":
		return False
	for tok in rest[i + 1:]:
		if tok == "--force" or tok.startswith("--force="):
			return True
		if tok.startswith("-") and not tok.startswith("--") and "f" in tok[1:]:
			return True
	return False


def rm_rf_targets_outside_temp(segment):
	toks = tokens(segment)
	if "rm" not in toks:
		return []
	after = toks[toks.index("rm") + 1:]
	flags = [t for t in after if t.startswith("-")]
	targets = [t for t in after if not t.startswith("-")]
	recursive = any(f == "--recursive" or (not f.startswith("--") and "r" in f.lower()) for f in flags)
	force = any(f == "--force" or (not f.startswith("--") and "f" in f) for f in flags)
	if not (recursive and force):
		return []
	bad = []
	for target in targets:
		low = target.replace("\\", "/").lower()
		parts = [p for p in low.split("/") if p]
		if any(p in TEMP_PARTS for p in parts) or low.startswith(("$tmpdir", "$temp", "$tmp")):
			continue
		bad.append(target)
	return bad


def block(name, why):
	sys.stderr.write(f"BLOCKED: `{name}` in this command.\nWhy: {why}\n")
	return 2


def main():
	try:
		payload = json.loads(sys.stdin.read() or "{}")
		command = (payload.get("tool_input") or {}).get("command") or ""
	except Exception as error:
		print(json.dumps({"systemMessage": f"guard_destructive: could not read input ({error})"}))
		return 0
	if not command:
		return 0
	in_cloud = os.environ.get("CLAUDE_CODE_REMOTE") == "true"

	rules = EVERYWHERE if in_cloud else EVERYWHERE + LOCAL_ONLY
	for pattern, name, why in rules:
		if pattern.search(command):
			return block(name, why)

	for segment in re.split(r"(?:&&|\|\||[;|\n])", command):
		if is_forced_push(segment):
			return block(
				"git push --force",
				"The repository is public, and a forced push rewrites history that other clones "
				"hold. Push a new commit. Use `--force-with-lease` only when the owner asked for a "
				"rewrite.",
			)
		if in_cloud:
			continue
		bad = rm_rf_targets_outside_temp(segment)
		if bad:
			return block(
				"rm -rf " + " ".join(bad),
				"The path is not under a temp directory, and untracked files do not come back from "
				"git. Delete single files with `rm <file>`, or use the build tool's clean task.",
			)
	return 0


if __name__ == "__main__":
	try:
		sys.exit(main())
	except Exception:
		sys.exit(0)

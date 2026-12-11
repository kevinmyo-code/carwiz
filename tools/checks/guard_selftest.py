#!/usr/bin/env python3
"""Run `tools/hooks/guard_destructive.py` against known commands and compare the exit codes.

	python tools/checks/guard_selftest.py

Exit code 2 from the hook means "blocked". Exit code 0 means "allowed".
Each case is (command, expected locally, expected in a cloud session).
"""

import json
import os
import subprocess
import sys
from pathlib import Path

HOOK = Path(__file__).resolve().parents[1] / "hooks" / "guard_destructive.py"

CASES = [
	("git push --force origin main", 2, 2),
	("git -C repo push -f", 2, 2),
	("git push --force-with-lease origin topic", 0, 0),
	("git push origin topic", 0, 0),
	("adb uninstall com.example.app", 2, 2),
	("adb shell pm clear com.example.app", 2, 2),
	("adb install -r app.apk", 0, 0),
	("git reset --hard HEAD~1", 2, 0),
	("rm -rf app/src", 2, 0),
	("rm -rf /tmp/work/out", 0, 0),
	("rm notes.txt", 0, 0),
	("echo hello && ls", 0, 0),
]


def run(command, cloud):
	env = dict(os.environ)
	env.pop("CLAUDE_CODE_REMOTE", None)
	if cloud:
		env["CLAUDE_CODE_REMOTE"] = "true"
	payload = json.dumps({"tool_input": {"command": command}})
	return subprocess.run(
		[sys.executable, str(HOOK)], input=payload, text=True, capture_output=True, env=env
	).returncode


def main():
	failures = []
	for command, local_code, cloud_code in CASES:
		for cloud, expected in ((False, local_code), (True, cloud_code)):
			actual = run(command, cloud)
			if actual != expected:
				where = "cloud" if cloud else "local"
				failures.append(f"{where}: `{command}` returned {actual}, expected {expected}")
	if failures:
		print(f"guard_selftest: {len(failures)} failure(s)")
		for line in failures:
			print("  " + line)
		return 1
	print(f"guard_selftest: ok, {len(CASES) * 2} runs")
	return 0


if __name__ == "__main__":
	sys.exit(main())

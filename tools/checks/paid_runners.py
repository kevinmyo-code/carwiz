"""Check that every tool that reads an API key asks for the spend flag before it runs.

A runner is a tracked Python file under `tools/` that runs as a script and names a vendor key, such as
`GEMINI_API_KEY` or the Bedrock key `AWS_BEARER_TOKEN_BEDROCK`, reads one with `read_key(`, or starts a paid Gradle
task with `-Potto.confirmSpend`. It must call `spend_approval.require`, so that it stops unless the owner approved
the run.
"""

import re

TOOLS = "tools/"
SELFTEST_SUFFIX = "_selftest.py"
READS_A_KEY = re.compile(r"\b(?:[A-Z]+_API_KEY|AWS_BEARER_TOKEN_BEDROCK|read_key\()|-Potto\.confirmSpend\b")
RUNS_AS_SCRIPT = '__name__ == "__main__"'
APPROVAL_CALL = "spend_approval.require("


def is_paid_runner(path, text):
	return (path.startswith(TOOLS) and path.endswith(".py") and not path.endswith(SELFTEST_SUFFIX)
			and RUNS_AS_SCRIPT in text and READS_A_KEY.search(text) is not None)


def check_paid_runners(files, read, fail):
	for path in files:
		text = read(path) or ""
		if is_paid_runner(path, text) and APPROVAL_CALL not in text:
			fail(path, 0, f"reads an API key but never calls `{APPROVAL_CALL}...)`. Add the flag with "
					f"`spend_approval.add_flag` and call `spend_approval.require` before the key is read.")

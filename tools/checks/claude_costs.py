"""Check that the budget in an `infra/` template counts every Claude model that the template lets a key call.

AWS bills each Claude model on Bedrock as a service of its own, such as `Claude Haiku 4.5 (Amazon Bedrock Edition)`.
A budget that filters on `Amazon Bedrock` alone counts none of them, so its alerts never come.
"""

import re

TEMPLATE = re.compile(r"^infra/.+\.yaml$")
CLAUDE_MODEL = re.compile(r"\bfoundation-model/anthropic\.claude-([a-z]+)-(\d+)(?:-(\d{1,2}))?(?!\d)")


def billed_as(family, major, minor):
	version = f"{major}.{minor}" if minor else major
	return f"Claude {family.capitalize()} {version} (Amazon Bedrock Edition)"


def check_claude_costs(files, read, fail):
	for path in filter(TEMPLATE.match, files):
		lines = (read(path) or "").splitlines()
		listed = {line.strip() for line in lines}
		for number, line in enumerate(lines, 1):
			for model in CLAUDE_MODEL.finditer(line):
				service = billed_as(*model.groups())
				if f"- {service}" not in listed:
					fail(path, number, f"allows a Claude model that no budget here counts. Add `{service}` to the budget's `Service` filter.")

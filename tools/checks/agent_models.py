"""Check that every subagent role in `.claude/rules/pstack-models.md` runs on a model the owner allows.

The owner ruled on 2026-12-03 that subagents run on opus or sonnet only, never fable, because of usage limits.
"""

MODELS_RULE = ".claude/rules/pstack-models.md"
ALLOWED_MODELS = {"opus", "sonnet", "inherit-parent", "auto"}


def role_models(line):
	role, _, values = line.partition(":")
	for value in values.split(","):
		words = value.split()
		if words:
			yield role.strip(), words[0].lower()


def check_agent_models(root, files, fail):
	if MODELS_RULE not in files:
		return
	text = (root / MODELS_RULE).read_text(encoding="utf-8")
	allowed = ", ".join(sorted(ALLOWED_MODELS))
	for number, line in enumerate(text.splitlines(), 1):
		if line.startswith("#") or ":" not in line:
			continue
		for role, model in role_models(line):
			if model not in ALLOWED_MODELS:
				fail(MODELS_RULE, number, f"role `{role}` runs on `{model}`. Subagents run only on {allowed}.")

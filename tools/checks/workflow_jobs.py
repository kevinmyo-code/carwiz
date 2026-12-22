"""Read the jobs of a GitHub workflow, and work out which of them GitHub starts.

GitHub's rules here were measured on its own runners on 2026-12-21. A job ends `cancelled` when a newer run takes
its place in a concurrency group, and also when it runs out of time. A job whose `if` calls no status check, such as
`always()`, starts only when every job before it ended in `success`, so one skipped job skips it too.
"""

import json
import re
import subprocess
from functools import cache
from pathlib import Path

WORKFLOWS = Path(__file__).resolve().parents[2] / ".github" / "workflows"
YAML_TO_JSON = "puts JSON.generate(YAML.load_file(ARGV[0], aliases: true))"
STATUS_CHECK = re.compile(r"\b(?:always|cancelled|failure|success)\(\)")
NEEDS = re.compile(r"needs\.([\w-]+)\.(?:outputs\.([\w-]+)|result)")
MEANINGS = (("always()", "True"), ("cancelled()", "False"), ("&&", " and "), ("||", " or "))


@cache
def read_jobs(workflow):
	command = ["ruby", "-ryaml", "-rjson", "-e", YAML_TO_JSON, str(WORKFLOWS / workflow)]
	return json.loads(subprocess.run(command, capture_output=True, text=True, check=True).stdout)["jobs"]


def needed(job):
	needs = job.get("needs", [])
	return [needs] if isinstance(needs, str) else needs


def jobs_before(jobs, name):
	direct = needed(jobs[name])
	return {*direct, *(earlier for job in direct for earlier in jobs_before(jobs, job))}


def holds(condition, ended):
	def value(found):
		job, output = found.groups()
		return repr(ended[job]["outputs"].get(output, "") if output else ended[job]["result"])

	python = NEEDS.sub(value, condition.strip().removeprefix("${{").removesuffix("}}"))
	for github, meaning in MEANINGS:
		python = python.replace(github, meaning)
	return bool(eval(re.sub(r"!(?!=)", " not ", python).strip()))


def starts(jobs, name, ended):
	condition = jobs[name].get("if", "")
	if not STATUS_CHECK.search(condition) and any(ended[job]["result"] != "success" for job in jobs_before(jobs, name)):
		return False
	return not condition or holds(condition, ended)


def finish(jobs, ended):
	for name in jobs:
		if name not in ended:
			ended[name] = {"result": "success" if starts(jobs, name, ended) else "skipped", "outputs": {}}
	return ended

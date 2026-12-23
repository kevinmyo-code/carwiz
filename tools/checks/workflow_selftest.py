import json
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

from ci_paths import decide
from workflow_jobs import WORKFLOWS, finish, holds, needed, read_jobs, read_workflow

SHIPS = {"android": "success", "tag": "success"}
HOLDS = {"android": "skipped", "tag": "skipped"}
STOPS_QUIETLY = {"exit code": 1, "server log shown": False}
SERVER_LOG = 'GET "/vehicle_knowledge?make=FORD&model=F-150&year=2021"'
AWS = f"""#!/bin/bash
case "$2" in
	create-container-service-deployment) echo 7 ;;
	get-container-service-deployments) echo "$DEPLOYMENT_STATE" ;;
	get-container-log) echo '{SERVER_LOG}' ;;
esac
"""
ON_EVERY_CHANGE = {"changes", "repo-check", "all-checks"}
PLAY_STEPS = {
	"internal testing": ("release-aab.yml", "bundle", "Release the bundle to internal testing on Google Play"),
	"the closed test": ("release.yml", "android", "Promote that build to the closed test on Google Play"),
}
PLAY_REASON = "Say what the app collects."
PLAY = f"""#!/bin/bash
[[ "$*" != *"--data @-"* ]] || cat > /dev/null
case "$*" in
	$REFUSED_CALL) printf '{{\n  "error": {{ "code": 403, "message": "{PLAY_REASON}" }}\n}}\n'; exit 22 ;;
	*) echo '{{"id": "7"}}' ;;
esac
"""
PLAY_CALLS = {"a new edit": "*/edits", "the track": "*/tracks/*", "the commit": "*:commit"}
RELEASED = {"released": True, "says why": False}
REFUSED = {"released": False, "says why": True}
VAULT = """#!/bin/bash
[ "$1 $2" = "ssm put-parameter" ] || exit 252
file=${4#file://}
if ! [ -f "$file" ]; then
	echo "An error occurred (ParamValidation): the real command reads its input twice, so it needs a file, not a pipe" >&2
	exit 252
fi
request=$(cat "$file")
if [[ "$(jq -r .Name <<< "$request")" == $REFUSED_ENTRY ]]; then
	echo "An error occurred (ValidationException) when calling the PutParameter operation: Not a valid value: $(jq -r .Value <<< "$request")" >&2
	exit 254
fi
echo "$request" >> "$VAULT_FILE"
"""
SAVE_KEYS = "Save a copy of every key in AWS Parameter Store"
KEYS = {"MODEL_KEY": "sk-invented", "STORE_KEY": "-----BEGIN-----\ninvented\n-----END-----\n", "LONGEST_WHOLE_KEY": "w" * 4096}
KEYSTORE = "first" * 1000 + "second" * 600


def ended(result, outputs=None):
	return {"result": result, "outputs": outputs or {}}


def run_step(job, name, env, commands=None):
	script = next(step["run"] for step in job["steps"] if step.get("name") == name)
	with tempfile.TemporaryDirectory() as folder:
		for command, body in (commands or {}).items():
			fake = Path(folder) / command
			fake.write_text(body)
			fake.chmod(0o755)
		env = {**os.environ, "PATH": f"{folder}{os.pathsep}{os.environ['PATH']}", "RUNNER_TEMP": folder, **env}
		return subprocess.run(["bash", "-eo", "pipefail", "-c", script], env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)


def release(plan, backend):
	jobs = finish(read_jobs("release.yml"), {"plan": ended(plan), "backend": ended(backend)})
	return {job: jobs[job]["result"] for job in SHIPS}


def deploy(state):
	job = read_jobs("deploy-backend.yml")["deploy"]
	ran = run_step(job, "Deploy and wait for ACTIVE", {"DEPLOYMENT_STATE": state, "LIGHTSAIL_SERVICE_NAME": "otto"}, {"aws": AWS})
	return {"exit code": ran.returncode, "server log shown": SERVER_LOG in ran.stdout}


def play_release(track, refused_call):
	workflow, job, step = PLAY_STEPS[track]
	env = {"REFUSED_CALL": refused_call, "PLAY_TOKEN": "token", "GITHUB_RUN_NUMBER": "7", "VERSION_CODE": "7"}
	ran = run_step(read_jobs(workflow)[job], step, env, {"curl": PLAY, "release-notes.txt": "- A note."})
	errors = [line for line in ran.stdout.splitlines() if line.startswith("::error::")]
	return {"released": ran.returncode == 0, "says why": any(PLAY_REASON in line for line in errors)}


def keys_not_saved():
	saved = next(step["env"] for step in read_jobs("save-keys.yml")["save"]["steps"] if step.get("name") == SAVE_KEYS)
	read = {name for workflow in WORKFLOWS.glob("*.yml") for name in re.findall(r"secrets\.(\w+)", workflow.read_text())}
	return {name for name in read if saved.get(f"KEY_{name}") != f"${{{{ secrets.{name} }}}}"}


def save_keys(keys, refused_entry=""):
	with tempfile.TemporaryDirectory() as folder:
		vault = Path(folder) / "vault"
		vault.touch()
		env = {"VAULT_FILE": str(vault), "REFUSED_ENTRY": refused_entry, **{f"KEY_{name}": key for name, key in keys.items()}}
		ran = run_step(read_jobs("save-keys.yml")["save"], SAVE_KEYS, env, {"aws": VAULT})
		return ran, [json.loads(line) for line in vault.read_text().splitlines()]


def saved_entries(keys):
	ran, entries = save_keys(keys)
	return {"green": ran.returncode == 0, "entries": {entry["Name"]: entry for entry in entries}}


def vault_entry(name, value):
	return {"Name": f"/otto/keys/{name}", "Value": value, "Type": "SecureString", "Tier": "Standard", "Overwrite": True}


def saved_in_parts(key):
	_, entries = save_keys({"KEYSTORE": key})
	return {
		"names": [entry["Name"] for entry in entries],
		"each fits": all(len(entry["Value"]) <= 4096 for entry in entries),
		"joined": "".join(entry["Value"] for entry in entries),
	}


def refused_key(name):
	ran, entries = save_keys(KEYS, f"/otto/keys/{name}")
	errors = [line for line in ran.stdout.splitlines() if line.startswith("::error::")]
	return {
		"green": ran.returncode == 0,
		"names it": any(f"/otto/keys/{name} (ValidationException)" in line for line in errors),
		"saved": {entry["Name"].removeprefix("/otto/keys/") for entry in entries},
	}


def shows_a_key(refused_entry):
	ran, _ = save_keys({**KEYS, "KEYSTORE": KEYSTORE}, refused_entry)
	return any(text in ran.stdout for text in ("invented", "wwww", "firstfirst", "secondsecond"))


def checks_for(changed):
	jobs = read_jobs("checks.yml")
	decided = {f"${{{{ steps.paths.outputs.{name} }}}}": str(run).lower() for name, run in decide("pull_request", "refs/pull/1/merge", [changed]).items()}
	outputs = {name: decided[source] for name, source in jobs["changes"]["outputs"].items()}
	return {name for name, job in finish(jobs, {"changes": ended("success", outputs)}).items() if job["result"] == "success"} - ON_EVERY_CHANGE


def iphone_build(trial):
	return finish(read_jobs("checks.yml"), {"changes": ended("success", {"ios": "true"}), "trial-build": trial})["ios"]["result"]


def cancels_the_older_run(event):
	rule = str(read_workflow("checks.yml")["concurrency"]["cancel-in-progress"])
	return holds(rule.replace("github.event_name", repr(event)), {})


def all_checks(job, result):
	jobs = read_jobs("checks.yml")
	jobs_ended = finish(jobs, {job: ended(result)})
	if jobs_ended["all-checks"]["result"] == "skipped":
		return "skipped"
	needs = {name: jobs_ended[name] for name in needed(jobs["all-checks"])}
	return "red" if run_step(jobs["all-checks"], "Fail unless each job passed or was not needed", {"NEEDS": json.dumps(needs)}).returncode else "green"


CHECKS = set(read_jobs("checks.yml")) - {"all-checks"}

CASES = [
	("the app ships after the server deploys", release("success", "success"), SHIPS),
	("the app ships when the server has nothing to deploy", release("success", "skipped"), SHIPS),
	("the app waits when the server deploy fails", release("success", "failure"), HOLDS),
	("the app waits when the server deploy is cancelled or runs out of time", release("success", "cancelled"), HOLDS),
	("nothing ships without a plan", release("failure", "skipped"), HOLDS),
	("a deployment that ends FAILED fails the public run without the server log", deploy("FAILED"), STOPS_QUIETLY),
	("a deployment that ends INACTIVE fails the public run without the server log", deploy("INACTIVE"), STOPS_QUIETLY),
	*((f"a build that Google Play takes reaches {track}", play_release(track, "nothing"), RELEASED) for track in PLAY_STEPS),
	*((f"a release to {track} says why Google Play refused {call}", play_release(track, pattern), REFUSED) for track in PLAY_STEPS for call, pattern in PLAY_CALLS.items()),
	("a release to internal testing says why Google Play refused the bundle", play_release("internal testing", "*/bundles[?]*"), REFUSED),
	("each release saves every key that a workflow reads", keys_not_saved(), set()),
	("each key that is set is saved under its own name, encrypted, in the free tier", saved_entries({**KEYS, "KEY_NOT_SET": ""}), {"green": True, "entries": {f"/otto/keys/{name}": vault_entry(name, key) for name, key in KEYS.items()}}),
	("a key too long for one entry is saved in parts that join to the key", saved_in_parts(KEYSTORE), {"names": [f"/otto/keys/KEYSTORE-part-{part}-of-3" for part in (1, 2, 3)], "each fits": True, "joined": KEYSTORE}),
	*((f"when the store refuses {name}, the run fails and names it, and the others are saved", refused_key(name), {"green": False, "names it": True, "saved": KEYS.keys() - {name}}) for name in KEYS),
	("the public run shows no key when all are saved", shows_a_key("nothing"), False),
	("the public run shows no key when AWS's error quotes it", shows_a_key("*"), False),
	("a change to the docs builds nothing", checks_for("docs/release.md"), set()),
	("a change to the server tests the server", checks_for("backend/app/models/install.rb"), {"backend"}),
	("a change to the Android app tests Android", checks_for("androidApp/src/main/AndroidManifest.xml"), {"gradle-build"}),
	("a change to the iPhone app tests the iPhone", checks_for("iosApp/Otto/HomeView.swift"), {"trial-build", "ios"}),
	("a change to shared code tests both apps", checks_for("shared/voice/src/x.kt"), {"gradle-build", "trial-build", "ios"}),
	("a trial that built the app stands in for the iPhone build", iphone_build(ended("success", {"built": "true"})), "skipped"),
	("without such a trial the iPhone build runs", iphone_build(ended("success", {"built": "false"})), "success"),
	("the iPhone build also runs when the look for a trial fails", iphone_build(ended("failure")), "success"),
	("a merge lets the run on dev before it finish", cancels_the_older_run("push"), False),
	("a push to a pull request cancels the older run", cancels_the_older_run("pull_request"), True),
	*((f"all-checks is red when {job} fails", all_checks(job, "failure"), "red") for job in CHECKS),
	*((f"all-checks is red when {job} is cancelled or runs out of time", all_checks(job, "cancelled"), "red") for job in CHECKS),
	*((f"all-checks is green when {job} passes", all_checks(job, "success"), "green") for job in CHECKS),
	("all-checks is green when a change needs no iPhone build", all_checks("ios", "skipped"), "green"),
]


def main():
	failures = [f"{name}: got {got}, want {want}" for name, got, want in CASES if got != want]
	for failure in failures:
		print(f"FAIL: {failure}")
	print(f"workflow self-test: {len(CASES) - len(failures)} passed, {len(failures)} failed")
	return 1 if failures else 0


if __name__ == "__main__":
	sys.exit(main())

import json
import os
import subprocess
import sys
import tempfile
from pathlib import Path

from ci_paths import decide
from workflow_jobs import finish, holds, needed, read_jobs, read_workflow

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
FIND_BUILD = "Wait for the internal testing build of that dev commit"
SIGNED_BUNDLE = "the signed bundle"
ZIP_BUNDLE = f"import sys, zipfile; zipfile.ZipFile(sys.argv[1], 'w').writestr('androidApp-release.aab', '{SIGNED_BUNDLE}')"
GITHUB = f"""#!/bin/bash
case "$*" in
	*/artifacts/9/zip) "{sys.executable}" -c "{ZIP_BUNDLE}" "$(sed 's/.* -o \\([^ ]*\\) .*/\\1/' <<< "$*")" ;;
	*/runs/5/artifacts*) echo "{{\\"artifacts\\": $KEPT}}" ;;
	*/runs*) echo "{{\\"workflow_runs\\": [{{\\"id\\": 5, \\"run_number\\": 7, \\"status\\": \\"completed\\", \\"conclusion\\": \\"$CONCLUSION\\"}}]}}" ;;
esac
"""
PLAY_REASON = "Say what the app collects."
REVIEW_CANCELLED = "Google's review starts over"
PLAY = f"""#!/bin/bash
[[ "$*" != *"--data @-"* ]] || cat > /dev/null
refuse() {{ printf '{{\n  "error": {{ "code": 403, "message": "{PLAY_REASON}" }}\n}}\n'; exit 22; }}
case "$*" in
	$REFUSED_CALL) refuse ;;
	*:commit*changesInReviewBehavior=ERROR_IF_IN_REVIEW*) [ -z "$IN_REVIEW" ] || refuse ;;
	*:commit*) [ -z "$IN_REVIEW" ] || echo "{REVIEW_CANCELLED}" >&2 ;;
	*/bundles[?]*) echo "Play gets $(cat "$(sed 's/.* --data-binary @\\([^ ]*\\) .*/\\1/' <<< "$*")")" >&2 ;;
	*/tracks/*) echo "Play gets ${{!#}}" >&2 ;;
esac
echo '{{"id": "7"}}'
"""
PLAY_CALLS = {"a new edit": "*/edits", "the track": "*/tracks/*", "the commit": "*:commit*"}
RELEASED = {"released": True, "says why": False, "review cancelled": False}
REFUSED = {"released": False, "says why": True, "review cancelled": False}


def ended(result, outputs=None):
	return {"result": result, "outputs": outputs or {}}


def run_step(job, name, env, commands=None):
	with tempfile.TemporaryDirectory() as folder:
		return run_step_in(folder, job, name, env, commands or {})


def run_step_in(folder, job, name, env, commands):
	script = next(step["run"] for step in job["steps"] if step.get("name") == name)
	for command, body in commands.items():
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


def play_release(track, refused_call="nothing", in_review=""):
	workflow, job, step = PLAY_STEPS[track]
	env = {"REFUSED_CALL": refused_call, "IN_REVIEW": in_review, "ON_PLAY": "true", "PLAY_TOKEN": "token", "GITHUB_RUN_NUMBER": "7", "VERSION_CODE": "7"}
	ran = run_step(read_jobs(workflow)[job], step, env, {"curl": PLAY, "release-notes.txt": "- A note."})
	errors = [line for line in ran.stdout.splitlines() if line.startswith("::error::")]
	return {"released": ran.returncode == 0, "says why": any(PLAY_REASON in line for line in errors), "review cancelled": REVIEW_CANCELLED in ran.stdout}


def ship(dev_build, kept='[{"id": 9}]'):
	android = read_jobs("release.yml")["android"]
	with tempfile.TemporaryDirectory() as folder:
		outputs = Path(folder) / "outputs"
		env = {"CONCLUSION": dev_build, "KEPT": kept, "GITHUB_TOKEN": "token", "DEV_SHA": "abc", "GITHUB_OUTPUT": str(outputs)}
		if run_step_in(folder, android, FIND_BUILD, env, {"curl": GITHUB}).returncode:
			return []
		build = dict(line.split("=", 1) for line in outputs.read_text().splitlines())
		env = {"VERSION_CODE": build["version_code"], "ON_PLAY": build["on_play"], "PLAY_TOKEN": "token", "REFUSED_CALL": "nothing", "IN_REVIEW": ""}
		ran = run_step_in(folder, android, PLAY_STEPS["the closed test"][2], env, {"curl": PLAY, "release-notes.txt": "- A note."})
	return [line.removeprefix("Play gets ").rsplit("/", 1)[-1] for line in ran.stdout.splitlines() if line.startswith("Play gets ")]


def checks_for(changed):
	jobs = read_jobs("checks.yml")
	decided = {f"${{{{ steps.paths.outputs.{name} }}}}": str(run).lower() for name, run in decide("pull_request", "refs/pull/1/merge", [changed]).items()}
	outputs = {name: decided[source] for name, source in jobs["changes"]["outputs"].items()}
	return {name for name, job in finish(jobs, {"changes": ended("success", outputs)}).items() if job["result"] == "success"} - ON_EVERY_CHANGE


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
	*((f"a build that Google Play takes reaches {track}", play_release(track), RELEASED) for track in PLAY_STEPS),
	*((f"a release to {track} says why Google Play refused {call}", play_release(track, pattern), REFUSED) for track in PLAY_STEPS for call, pattern in PLAY_CALLS.items()),
	("a release to internal testing says why Google Play refused the bundle", play_release("internal testing", "*/bundles[?]*"), REFUSED),
	("a build from dev waits while Google reviews something", play_release("internal testing", in_review="yes"), REFUSED),
	("a release to the closed test replaces what Google is reviewing", play_release("the closed test", in_review="yes"), {**RELEASED, "review cancelled": True}),
	("a build that Google Play took from dev only moves to the closed test", ship("success"), ["alpha"]),
	("a build that Google Play refused from dev still ships", ship("failure"), [SIGNED_BUNDLE, "internal", "alpha"]),
	("nothing ships when dev kept no signed bundle", ship("failure", kept="[]"), []),
	("a change to the docs builds nothing", checks_for("docs/release.md"), set()),
	("a change to the server tests the server", checks_for("backend/app/models/install.rb"), {"backend"}),
	("a change to the Android app tests Android", checks_for("androidApp/src/main/AndroidManifest.xml"), {"gradle-build"}),
	("a change to the iPhone app tests the iPhone", checks_for("iosApp/Otto/HomeView.swift"), {"ios"}),
	("a change to shared code tests both apps", checks_for("shared/voice/src/x.kt"), {"gradle-build", "ios"}),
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

import os
import subprocess
import sys
import tempfile
from pathlib import Path

from workflow_jobs import finish, read_jobs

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


def release(**results):
	ended = finish(read_jobs("release.yml"), {job: {"result": result, "outputs": {}} for job, result in results.items()})
	return {job: ended[job]["result"] for job in SHIPS}


def run_step(workflow, job, name, env, commands):
	script = next(step["run"] for step in read_jobs(workflow)[job]["steps"] if step.get("name") == name)
	with tempfile.TemporaryDirectory() as folder:
		for command, body in commands.items():
			fake = Path(folder) / command
			fake.write_text(body)
			fake.chmod(0o755)
		env = {**os.environ, "PATH": f"{folder}{os.pathsep}{os.environ['PATH']}", "RUNNER_TEMP": folder, **env}
		return subprocess.run(["bash", "-eo", "pipefail", "-c", script], env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)


def deploy(state):
	ran = run_step("deploy-backend.yml", "deploy", "Deploy and wait for ACTIVE", {"DEPLOYMENT_STATE": state, "LIGHTSAIL_SERVICE_NAME": "otto"}, {"aws": AWS})
	return {"exit code": ran.returncode, "server log shown": SERVER_LOG in ran.stdout}


CASES = [
	("the app ships after the server deploys", release(plan="success", backend="success"), SHIPS),
	("the app ships when the server has nothing to deploy", release(plan="success", backend="skipped"), SHIPS),
	("the app waits when the server deploy fails", release(plan="success", backend="failure"), HOLDS),
	("the app waits when the server deploy is cancelled or runs out of time", release(plan="success", backend="cancelled"), HOLDS),
	("nothing ships without a plan", release(plan="failure", backend="skipped"), HOLDS),
	("a deployment that ends FAILED fails the public run without the server log", deploy("FAILED"), STOPS_QUIETLY),
	("a deployment that ends INACTIVE fails the public run without the server log", deploy("INACTIVE"), STOPS_QUIETLY),
]


def main():
	failures = [f"{name}: got {got}, want {want}" for name, got, want in CASES if got != want]
	for failure in failures:
		print(f"FAIL: {failure}")
	print(f"workflow self-test: {len(CASES) - len(failures)} passed, {len(failures)} failed")
	return 1 if failures else 0


if __name__ == "__main__":
	sys.exit(main())

import sys

from workflow_jobs import finish, read_jobs

SHIPS = {"android": "success", "tag": "success"}
HOLDS = {"android": "skipped", "tag": "skipped"}


def release(**results):
	ended = finish(read_jobs("release.yml"), {job: {"result": result, "outputs": {}} for job, result in results.items()})
	return {job: ended[job]["result"] for job in SHIPS}


CASES = [
	("the app ships after the server deploys", release(plan="success", backend="success"), SHIPS),
	("the app ships when the server has nothing to deploy", release(plan="success", backend="skipped"), SHIPS),
	("the app waits when the server deploy fails", release(plan="success", backend="failure"), HOLDS),
	("the app waits when the server deploy is cancelled or runs out of time", release(plan="success", backend="cancelled"), HOLDS),
	("nothing ships without a plan", release(plan="failure", backend="skipped"), HOLDS),
]


def main():
	failures = [f"{name}: got {got}, want {want}" for name, got, want in CASES if got != want]
	for failure in failures:
		print(f"FAIL: {failure}")
	print(f"workflow self-test: {len(CASES) - len(failures)} passed, {len(failures)} failed")
	return 1 if failures else 0


if __name__ == "__main__":
	sys.exit(main())

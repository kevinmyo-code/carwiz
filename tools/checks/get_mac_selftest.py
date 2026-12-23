from __future__ import annotations

import contextlib
import io
import re
import sys

import get_mac

LINUX_JOB = {"name": "gradle-build", "status": "in_progress", "conclusion": None}


class FakeGitHub:
    def __init__(self, free_at_look: int | None = None, needs_iphone=True):
        self.free_at_look, self.needs_iphone = free_at_look, needs_iphone
        self.looks, self.clock, self.runs, self.stopped_on_a_mac = 0, 0.0, [], 0
        self.stopping_takes_s = 7
        self.commit, self.pushes_at = "first", float("inf")

    def pause(self, seconds: float):
        self.clock += seconds
        for run in self.runs:
            if self.clock >= run.get("stops_at", float("inf")):
                run["status"] = "completed"
        if self.clock >= self.pushes_at:
            self.commit, self.pushes_at = "second", float("inf")
            if self.runs[-1]["jobs"][1]["name"].startswith("ios / "):
                self.stop_the_others()
                self.add_run("ios / ")

    def stop_the_others(self):
        for run in self.runs:
            self.end(run, "cancelled")
            run["status"] = "completed"

    def now(self) -> float:
        return self.clock

    def queued_job(self) -> dict:
        self.looks += 1
        on_a_mac = self.looks == self.free_at_look
        return {
            "name": "simulator-build",
            "status": "in_progress" if on_a_mac else "queued",
            "conclusion": None,
            "started_at": f"look {self.looks}",
            "html_url": "https://github.com/job",
        }

    def add_run(self, prefix="") -> dict:
        job = self.queued_job() if self.needs_iphone else {"name": "ios", "status": "completed", "conclusion": "skipped", "html_url": "https://github.com/job"}
        job["name"] = prefix + job["name"]
        self.runs.append({"id": len(self.runs) + 1, "head_sha": self.commit, "run_attempt": 1, "status": "in_progress", "jobs": [LINUX_JOB, job]})
        return self.runs[-1]

    def end(self, run: dict, conclusion: str):
        self.stopped_on_a_mac += run["jobs"][1]["status"] == "in_progress"
        run["jobs"][1].update(status="completed", conclusion=conclusion)

    def read(self, path: str) -> dict:
        if path in ("pulls/7", "commits/claude/trial"):
            return {"head": {"sha": self.commit}, "sha": self.commit}
        if found := re.fullmatch(r"actions/runs/(\d+)/jobs\?per_page=100", path):
            return {"jobs": self.runs[int(found[1]) - 1]["jobs"]}
        commit = re.fullmatch(r"actions/workflows/(?:checks\.yml/runs\?event=pull_request|ios\.yml/runs\?event=workflow_dispatch)&head_sha=(\w+)", path)[1]
        return {"workflow_runs": [run for run in self.runs if run["head_sha"] == commit]}

    def start(self, path: str, **fields: str):
        if path == "actions/workflows/ios.yml/dispatches":
            assert fields == {"ref": "claude/trial"}
            self.stop_the_others()
            self.add_run()
            return
        number, action = re.fullmatch(r"actions/runs/(\d+)/(cancel|rerun-failed-jobs)", path).groups()
        run = self.runs[int(number) - 1]
        if action == "cancel":
            assert "stops_at" not in run, "one cancel is enough"
            self.end(run, "cancelled")
            run["stops_at"] = self.clock + self.stopping_takes_s
            return
        assert run["status"] == "completed", "GitHub refuses to restart a run that is still going"
        run.pop("stops_at", None)
        run.update(status="in_progress", run_attempt=run["run_attempt"] + 1, jobs=[LINUX_JOB, {**self.queued_job(), "name": "ios / simulator-build"}])


def run(hub: FakeGitHub, *argv: str) -> tuple[int | str | None, str]:
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        try:
            code = get_mac.main(list(argv), hub, hub.now, hub.pause)
        except SystemExit as stopped:
            code = stopped.code
    return code, out.getvalue()


def pull_request(**wants) -> FakeGitHub:
    hub = FakeGitHub(**wants)
    hub.add_run("" if not hub.needs_iphone else "ios / ")
    return hub


def main() -> int:
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    hub = FakeGitHub(free_at_look=4)
    code, out = run(hub, "claude/trial")
    check("a branch gets a Mac on the first try that finds one free", code == 0 and "look 4" in out and hub.looks == 4)
    check("it gives GitHub 10 to 15 seconds for each look", 30 <= hub.clock <= 45)

    hub = pull_request(free_at_look=4)
    code, out = run(hub, "7")
    check("a pull request gets one too, in the same run", code == 0 and "look 4" in out and len(hub.runs) == 1)

    hub = pull_request(free_at_look=1)
    code, _ = run(hub, "7")
    check("a build that has a Mac is left alone", (code, hub.looks, hub.stopped_on_a_mac) == (0, 1, 0))

    hub = pull_request(free_at_look=2)
    hub.end(hub.runs[0], "cancelled")
    hub.runs[0]["status"] = "completed"
    check("a build that GitHub dropped starts again", run(hub, "7")[0] == 0 and hub.looks == 2)

    for hub, build in ((pull_request(free_at_look=4), "7"), (FakeGitHub(free_at_look=4), "claude/trial")):
        hub.pushes_at = 1.5 * get_mac.LOOK_S
        code, _ = run(hub, build)
        check(f"after a push, {build} gets a Mac for the new commit", (code, hub.looks, hub.runs[-1]["head_sha"], hub.stopped_on_a_mac) == (0, 4, "second", 0))
        check(f"after a push, {build} leaves the old commit alone", hub.runs[0]["run_attempt"] <= 2)

    for conclusion, expected in (("failure", 1), ("timed_out", 1), ("success", 0)):
        hub = pull_request()
        hub.end(hub.runs[0], conclusion)
        code, out = run(hub, "7")
        check(f"a build that ended with {conclusion} does not start again", (code, hub.looks) == (expected, 1) and conclusion in out)

    code, out = run(pull_request(needs_iphone=False), "7")
    check("a pull request that needs no iPhone build says so at once", code == 0 and "skipped" in out)

    hub = FakeGitHub()
    code, _ = run(hub, "7", "--minutes", "1")
    check("a pull request whose checks have not started yet is not restarted", (code, hub.looks) == (1, 0))

    hub = pull_request()
    code, out = run(hub, "7", "--minutes", "3")
    check("it gives up in time and says how to go on", code == 1 and hub.clock <= 200 and "again" in out)

    hub = pull_request()
    hub.stopping_takes_s = float("inf")
    check("it also gives up in time when GitHub never stops the old run", run(hub, "7", "--minutes", "3")[0] == 1 and hub.clock <= 200)

    code, _ = run(pull_request(), "7", "--minutes", "60")
    check("it says so when GitHub allows no more restarts", "50 restarts" in str(code))

    for name in failures:
        print(f"FAIL: {name}")
    print("get_mac selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

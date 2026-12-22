from __future__ import annotations

import contextlib
import io
import re
import sys

import get_mac

COMMIT = "c0ffee"
LINUX_JOB = {"name": "gradle-build", "status": "in_progress", "conclusion": None}


class FakeGitHub:
    def __init__(self, free_at_look: int | None = None, needs_iphone=True):
        self.free_at_look, self.needs_iphone = free_at_look, needs_iphone
        self.looks, self.clock, self.runs, self.stopped_on_a_mac = 0, 0.0, [], 0

    def pause(self, seconds: float):
        self.clock += seconds
        for run in self.runs:
            if run["cancelling"]:
                run.update(cancelling=False, status="completed")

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
        self.runs.append({"id": len(self.runs) + 1, "status": "in_progress", "cancelling": False, "jobs": [LINUX_JOB, job]})
        return self.runs[-1]

    def end(self, run: dict, conclusion: str):
        self.stopped_on_a_mac += run["jobs"][1]["status"] == "in_progress"
        run["jobs"][1].update(status="completed", conclusion=conclusion)

    def read(self, path: str) -> dict:
        if path in ("pulls/7", "commits/claude/trial"):
            return {"head": {"sha": COMMIT}, "sha": COMMIT}
        if found := re.fullmatch(r"actions/runs/(\d+)/jobs\?per_page=100", path):
            return {"jobs": self.runs[int(found[1]) - 1]["jobs"]}
        assert path in (f"actions/workflows/{workflow}&head_sha={COMMIT}" for workflow in ("checks.yml/runs?event=pull_request", "ios.yml/runs?event=workflow_dispatch")), path
        return {"workflow_runs": self.runs}

    def start(self, path: str, **fields: str):
        if path == "actions/workflows/ios.yml/dispatches":
            assert fields == {"ref": "claude/trial"}
            for run in self.runs:
                self.end(run, "cancelled")
            self.add_run()
            return
        number, action = re.fullmatch(r"actions/runs/(\d+)/(cancel|rerun-failed-jobs)", path).groups()
        run = self.runs[int(number) - 1]
        if action == "cancel":
            self.end(run, "cancelled")
            run["cancelling"] = True
            return
        assert run["status"] == "completed", "GitHub refuses to restart a run that is still going"
        run.update(status="in_progress", jobs=[LINUX_JOB, {**self.queued_job(), "name": "ios / simulator-build"}])


def run(hub: FakeGitHub, *argv: str) -> tuple[int, str]:
    out = io.StringIO()
    with contextlib.redirect_stdout(out):
        code = get_mac.main(list(argv), hub, hub.now, hub.pause)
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
    check("it leaves about half a minute between two tries", 90 <= hub.clock <= 120)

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

    for conclusion, expected in (("failure", 1), ("success", 0)):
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

    for name in failures:
        print(f"FAIL: {name}")
    print("get_mac selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

"""Get a free Mac for an iPhone build on GitHub, by starting the build afresh until a Mac takes it.

    python tools/checks/get_mac.py 663             # the iPhone build of pull request 663
    python tools/checks/get_mac.py claude/my-work  # a trial build of a branch without a pull request
"""

from __future__ import annotations

import argparse
import json
import subprocess
import sys
import time

LOOK_S = 12
PAUSE_S = 3
MINUTES = 9
RESTARTS_THAT_GITHUB_ALLOWS = 50
IPHONE_JOBS = ("ios", "simulator-build")


class GitHub:
    def send(self, *args: str) -> str:
        return subprocess.run(["gh", "api", *args], check=True, stdout=subprocess.PIPE, text=True).stdout

    def read(self, path: str) -> dict:
        return json.loads(self.send(f"repos/{{owner}}/{{repo}}/{path}"))

    def start(self, path: str, **fields: str):
        self.send("--method", "POST", f"repos/{{owner}}/{{repo}}/{path}", *(f"--raw-field={name}={value}" for name, value in fields.items()))


class Build:
    workflow = event = ""

    def __init__(self, hub, name: str):
        self.hub, self.name = hub, name

    def run(self) -> dict | None:
        runs = self.hub.read(f"actions/workflows/{self.workflow}/runs?event={self.event}&head_sha={self.newest_commit()}")["workflow_runs"]
        return max(runs, key=lambda run: run["id"], default=None)

    def job(self) -> dict | None:
        run = self.run()
        jobs = self.hub.read(f"actions/runs/{run['id']}/jobs?per_page=100")["jobs"] if run else []
        return next((job for job in jobs if job["name"].startswith(IPHONE_JOBS)), None)


class PullRequestBuild(Build):
    workflow, event = "checks.yml", "pull_request"
    stopped_attempt = None

    def newest_commit(self) -> str:
        return self.hub.read(f"pulls/{self.name}")["head"]["sha"]

    def start_afresh(self, job: dict | None) -> bool:
        if job is None:
            return False
        run = self.run()
        if run["status"] == "completed":
            if run["run_attempt"] > RESTARTS_THAT_GITHUB_ALLOWS:
                sys.exit(f"GitHub allows {RESTARTS_THAT_GITHUB_ALLOWS} restarts of a run, and this one has had them all. Only a new commit starts a new run.")
            self.hub.start(f"actions/runs/{run['id']}/rerun-failed-jobs")
            return True
        if self.stopped_attempt != (run["id"], run["run_attempt"]):
            self.hub.start(f"actions/runs/{run['id']}/cancel")
            self.stopped_attempt = run["id"], run["run_attempt"]
        return False


class TrialBuild(Build):
    workflow, event = "ios.yml", "workflow_dispatch"

    def newest_commit(self) -> str:
        return self.hub.read(f"commits/{self.name}")["sha"]

    def start_afresh(self, job: dict | None) -> bool:
        self.hub.start(f"actions/workflows/{self.workflow}/dispatches", ref=self.name)
        return True


def get_mac(build: PullRequestBuild | TrialBuild, minutes: float, now, pause) -> int:
    end, started = now() + minutes * 60, float("-inf")
    while now() < end:
        job = build.job()
        if job and job["status"] == "in_progress":
            print(f"A Mac took the build at {job['started_at']}. {job['html_url']}")
            return 0
        if job and job["conclusion"] not in (None, "cancelled"):
            print(f"The build has ended: {job['conclusion']}. {job['html_url']}")
            return 0 if job["conclusion"] in ("success", "skipped") else 1
        if now() - started >= LOOK_S and build.start_afresh(job):
            started = now()
        pause(PAUSE_S)
    print(f"No Mac took the build in {minutes:g} minutes. Run this again to go on.")
    return 1


def main(argv: list[str], hub=None, now=time.monotonic, pause=time.sleep) -> int:
    parser = argparse.ArgumentParser(description="Start an iPhone build afresh until a Mac on GitHub takes it.")
    parser.add_argument("build", help="the number of a pull request, or a branch without one")
    parser.add_argument("--minutes", type=float, default=MINUTES, help=f"how long to go on, {MINUTES} by default")
    args = parser.parse_args(argv)
    kind = PullRequestBuild if args.build.isdigit() else TrialBuild
    return get_mac(kind(hub or GitHub(), args.build), args.minutes, now, pause)


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

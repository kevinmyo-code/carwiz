"""Say whether a trial iPhone build stands in for the iPhone build that this commit needs. Wait for one that is still building the app."""

import os
import subprocess
import sys
import time

from ci_paths import IOS_PATHS, MASTER, ask

JOB = "simulator-build"
STEP_FOR_ANOTHER_REF = "Use this workflow's build scripts on a branch made before it"
STEP_THAT_BUILDS_THE_APP = "Build the app for the simulator, unsigned, and check its clips"
LOOK_S = 20
MINUTES = 25


def git(*command):
    return subprocess.run(["git", *command], capture_output=True, text=True)


def has_the_iphone_files_of(commit):
    if git("cat-file", "-e", commit).returncode != 0:
        fetched = git("fetch", "--quiet", "origin", commit)
        if fetched.returncode != 0:
            print(f"Git could not fetch {commit}. {fetched.stderr}")
            return False
    return git("diff", "--quiet", commit, "HEAD", "--", *IOS_PATHS).returncode == 0


def trials_of_these_files():
    for status in ("success", "in_progress"):
        for run in ask(f"workflows/ios.yml/runs?event=workflow_dispatch&status={status}&per_page=20", ".workflow_runs[] | [.id, .head_sha] | @tsv"):
            trial, commit = run.split()
            if has_the_iphone_files_of(commit):
                yield trial, commit


def built_the_app(trial, pause):
    for _ in range(MINUTES * 60 // LOOK_S):
        ended = dict(line.split("\t") for line in ask(f"runs/{trial}/jobs", ".jobs[] | (., .steps[]) | select(.conclusion) | [.name, .conclusion] | @tsv"))
        if JOB in ended or STEP_THAT_BUILDS_THE_APP in ended:
            return ended.get(STEP_THAT_BUILDS_THE_APP) == "success" and ended[STEP_FOR_ANOTHER_REF] == "skipped"
        pause(LOOK_S)
    return False


def main(pause=time.sleep):
    trials = trials_of_these_files() if os.environ["REF"] != MASTER else ()
    built = next((commit for trial, commit in trials if built_the_app(trial, pause)), None)
    print(f"A trial built the iPhone app of {built}, and its iPhone files are the same as here." if built else "No trial build stands in for this one.")
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
        out.write(f"built={'true' if built else 'false'}\n")
    return 0


if __name__ == "__main__":
    sys.exit(main())

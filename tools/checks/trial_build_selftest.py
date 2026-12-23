import contextlib
import io
import json
import os
import subprocess
import sys
import tempfile
from itertools import repeat
from pathlib import Path
from unittest import mock

import trial_build
from trial_build import JOB, STEP_FOR_ANOTHER_REF, STEP_THAT_BUILDS_THE_APP
from workflow_jobs import read_jobs

STEPS = {step["name"]: step for step in read_jobs("ios.yml")[JOB]["steps"] if "name" in step}
GH = """#!/bin/bash
case "$2" in
  */ios.yml/runs?event=workflow_dispatch\\&status=success\\&*) answer=success ;;
  */ios.yml/runs?event=workflow_dispatch\\&status=in_progress\\&*) answer=in_progress ;;
  */actions/runs/7/jobs) answer=jobs ;;
esac
[[ -f "$GITHUB_ANSWERS/$answer" ]] || { echo '{"message": "Server Error"}'; exit 1; }
jq --raw-output "$4" "$GITHUB_ANSWERS/$answer"
"""
NO_ANSWER = None
PULL_REQUEST = "refs/pull/1/merge"
DEV = "refs/heads/dev"
MASTER = "refs/heads/master"


def job(app=None, other_ref="skipped", ended=None):
    steps = {STEP_FOR_ANOTHER_REF: other_ref, STEP_THAT_BUILDS_THE_APP: app, "Take screenshots in dark and light": None}
    return {"jobs": [{"name": JOB, "conclusion": ended, "steps": [{"name": name, "conclusion": conclusion} for name, conclusion in steps.items()]}]}


STARTING = {"jobs": [{"name": JOB, "conclusion": None, "steps": []}]}
BUILDING = job()
TAKING_PICTURES = job(app="success")
PASSED = job(app="success", ended="success")
FAILED = job(app="failure")
STOPPED = {"jobs": [{"name": JOB, "conclusion": "cancelled", "steps": []}]}


def commit_each(repo, paths):
    def git(*command):
        who = ["-c", "user.name=test", "-c", "user.email=test@example.com"]
        return subprocess.run(["git", "-C", repo, *who, *command], capture_output=True, text=True, check=True).stdout.strip()

    subprocess.run(["git", "init", "--quiet", repo], check=True)
    for number, path in enumerate(paths):
        (repo / path).parent.mkdir(parents=True, exist_ok=True)
        (repo / path).write_text(f"change {number}")
        git("add", path)
        git("commit", "--quiet", "--message", path)
        yield git("rev-parse", "HEAD")


def stands_in(changes, trial_of, looks, ref=PULL_REQUEST, unknown_commit=False):
    with tempfile.TemporaryDirectory() as folder:
        repo, out, gh, answers = (Path(folder) / name for name in ("repo", "out", "gh", "answers"))
        gh.write_text(GH)
        gh.chmod(0o755)
        answers.mkdir()
        commits = list(commit_each(repo, changes))
        looks, pauses = iter(looks), 0

        def look():
            seen = next(looks)
            (answers / "jobs").unlink(missing_ok=True)
            if seen is not NO_ANSWER:
                (answers / "jobs").write_text(json.dumps(seen))
            return seen

        def pause(_):
            nonlocal pauses
            pauses += 1
            look()

        first = look()
        if first is not NO_ANSWER:
            runs = [{"id": 7, "head_sha": "0" * 40 if unknown_commit else commits[trial_of]}]
            has_ended = first["jobs"][0]["conclusion"] == "success"
            for status, listed in (("success", runs if has_ended else []), ("in_progress", [] if has_ended else runs)):
                (answers / status).write_text(json.dumps({"workflow_runs": listed}))
        env = {
            "PATH": f"{folder}{os.pathsep}{os.environ['PATH']}",
            "GITHUB_ANSWERS": str(answers),
            "GITHUB_OUTPUT": str(out),
            "GITHUB_REPOSITORY": "someone/otto",
            "REF": ref,
        }
        with mock.patch.dict(os.environ, env), contextlib.chdir(repo), contextlib.redirect_stdout(io.StringIO()):
            trial_build.main(pause)
        return out.read_text() == "built=true\n", pauses


THEN_ANDROID = ("README.md", "iosApp/Otto/Home.swift", "androidApp/src/x.kt")
THEN_IPHONE = ("README.md", "iosApp/Otto/Home.swift", "iosApp/Otto/Home.swift")
THEN_A_CLIP = ("README.md", "iosApp/Otto/Home.swift", "androidApp/src/main/assets/fixed_clips/hello.ogg")
MOST_LOOKS = trial_build.MINUTES * 60 // trial_build.LOOK_S

CASES = [
    ("a passed trial of the same iPhone files stands in", stands_in(THEN_ANDROID, 1, [PASSED]), (True, 0)),
    ("it also does after the merge into dev", stands_in(THEN_ANDROID, 1, [PASSED], ref=DEV), (True, 0)),
    ("master builds the iPhone app itself", stands_in(THEN_ANDROID, 2, [PASSED], ref=MASTER), (False, 0)),
    ("a trial from before the last iPhone change does not stand in", stands_in(THEN_IPHONE, 1, [PASSED]), (False, 0)),
    ("a trial from before a new clip, which the iPhone app bundles, does not", stands_in(THEN_A_CLIP, 1, [PASSED]), (False, 0)),
    ("a trial that built another ref does not", stands_in(THEN_ANDROID, 1, [job("success", other_ref="success", ended="success")]), (False, 0)),
    ("a trial of a commit that git cannot find does not", stands_in(THEN_ANDROID, 1, [PASSED], unknown_commit=True), (False, 0)),
    ("without an answer from GitHub no trial stands in", stands_in(THEN_ANDROID, 1, [NO_ANSWER]), (False, 0)),
    ("the pictures of a trial hold nothing up", stands_in(THEN_ANDROID, 1, [TAKING_PICTURES]), (True, 0)),
    ("a trial that is still building the app is waited for", stands_in(THEN_ANDROID, 1, [STARTING, BUILDING, BUILDING, TAKING_PICTURES]), (True, 3)),
    ("one missed answer does not end the wait", stands_in(THEN_ANDROID, 1, [BUILDING, NO_ANSWER, TAKING_PICTURES]), (True, 2)),
    ("the wait ends when the app fails to build", stands_in(THEN_ANDROID, 1, [BUILDING, FAILED]), (False, 1)),
    ("the wait ends when the trial is stopped", stands_in(THEN_ANDROID, 1, [BUILDING, STOPPED]), (False, 1)),
    ("the wait ends when the trial never does", stands_in(THEN_ANDROID, 1, repeat(BUILDING)), (False, MOST_LOOKS)),
    ("a trial of other iPhone files is not waited for", stands_in(THEN_IPHONE, 1, [BUILDING]), (False, 0)),
    ("a trial of another ref is not waited for", stands_in(THEN_ANDROID, 1, [job(other_ref="success")]), (False, 0)),
    ("only a trial of another ref runs the step that gives it away", STEPS[STEP_FOR_ANOTHER_REF]["if"], "inputs.ref != ''"),
    ("the step that builds the app always runs, and its failure fails the job", STEPS[STEP_THAT_BUILDS_THE_APP].keys() & {"if", "continue-on-error"}, set()),
]


def main():
    failures = [f"{name}: got {got}, want {want}" for name, got, want in CASES if got != want]
    for failure in failures:
        print(f"FAIL: {failure}")
    print(f"trial_build self-test: {len(CASES) - len(failures)} passed, {len(failures)} failed")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

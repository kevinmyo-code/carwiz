import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

from ci_paths import IOS_PATHS, PATHS, STEP_FOR_ANOTHER_REF, decide

CI_PATHS = Path(__file__).with_name("ci_paths.py")
REPO = Path(__file__).parents[2]
IOS_WORKFLOW = (REPO / ".github/workflows/ios.yml").read_text()
BUNDLED_FROM_ANDROID = re.findall(r"path: \.\./(androidApp/\S+)", (REPO / "iosApp/project.yml").read_text())
GH = """#!/bin/bash
[[ -z "$GITHUB_FAILS" ]] || { echo '{"message": "Server Error"}'; exit 1; }
case "$*" in
  *"/checks.yml/runs?branch=dev&event=push&status=success"*) [[ -z "$LAST_PASSED" ]] || echo "$LAST_PASSED" ;;
  *"/ios.yml/runs?event=workflow_dispatch&status=success"*) [[ -z "$TRIAL" ]] || printf '7\\t%s\\n' "$TRIAL" ;;
  *"/actions/runs/7/jobs"*) echo "$STEP_FOR_ANOTHER_REF" ;;
esac
"""
PULL_REQUEST = ("pull_request", "refs/pull/1/merge")
DEV = ("push", "refs/heads/dev")
MASTER = ("push", "refs/heads/master")


def runs(event, ref, changed):
    return {job for job, run in decide(event, ref, changed).items() if run}


def runs_after(merges, passed, event="push", ref="refs/heads/dev", trial=None, trial_of_another_ref=False, github_fails=False):
    with tempfile.TemporaryDirectory() as folder:
        repo, out, gh = (Path(folder) / name for name in ("repo", "out", "gh"))
        gh.write_text(GH)
        gh.chmod(0o755)

        def git(*command):
            who = ["-c", "user.name=test", "-c", "user.email=test@example.com"]
            return subprocess.run(["git", "-C", repo, *who, *command], capture_output=True, text=True, check=True).stdout.strip()

        subprocess.run(["git", "init", "--quiet", repo], check=True)
        commits = []
        for path in merges:
            (repo / path).parent.mkdir(parents=True, exist_ok=True)
            (repo / path).write_text(f"change {len(commits)}")
            git("add", path)
            git("commit", "--quiet", "--message", path)
            commits.append(git("rev-parse", "HEAD"))
        env = {
            "PATH": f"{folder}{os.pathsep}{os.environ['PATH']}",
            "GITHUB_OUTPUT": str(out),
            "GITHUB_REPOSITORY": "someone/otto",
            "EVENT": event,
            "REF": ref,
            "PR_BASE": commits[0] if event == "pull_request" else "",
            **({} if passed is None else {"LAST_PASSED": commits[passed]}),
            **({} if trial is None else {"TRIAL": trial if isinstance(trial, str) else commits[trial]}),
            "STEP_FOR_ANOTHER_REF": "success" if trial_of_another_ref else "skipped",
            "GITHUB_FAILS": "yes" if github_fails else "",
        }
        subprocess.run([sys.executable, CI_PATHS], cwd=repo, env=env, capture_output=True, check=True)
        return {line.split("=")[0] for line in out.read_text().splitlines() if line.endswith("=true")}


SHARED_THEN_DOCS = ("README.md", "shared/voice/src/x.kt", "docs/release.md")
IPHONE_THEN_ANDROID = ("README.md", "iosApp/Otto/Home.swift", "androidApp/src/x.kt")
IPHONE_TWICE = ("README.md", "iosApp/Otto/Home.swift", "iosApp/Otto/Home.swift")
IPHONE_THEN_A_CLIP = ("README.md", "iosApp/Otto/Home.swift", "androidApp/src/main/assets/fixed_clips/hello.ogg")

CASES = [
    ("docs only runs nothing", runs(*PULL_REQUEST, ["docs/prd-v1.md"]), set()),
    ("backend only runs the backend", runs(*PULL_REQUEST, ["backend/app/models/install.rb"]), {"backend"}),
    ("the shared score cases run the backend", runs(*PULL_REQUEST, ["tools/evals/score_cases.json"]), {"backend"}),
    ("the shared answer of the repair cases runs the backend", runs(*PULL_REQUEST, ["tools/evals/repair_cases_answer.json"]), {"backend"}),
    ("the privacy policy runs the backend, which knows its wordings", runs(*PULL_REQUEST, ["docs/privacy-policy.md"]), {"backend"}),
    ("shared code runs gradle and the iPhone build", runs(*PULL_REQUEST, ["shared/voice/src/x.kt"]), {"gradle", "ios"}),
    ("the iPhone app runs only its own build", runs(*PULL_REQUEST, ["iosApp/Otto/HomeView.swift"]), {"ios"}),
    ("a sim journey runs gradle", runs(*PULL_REQUEST, ["tools/sims/journeys/light_on_bmw.json"]), {"gradle"}),
    ("a gate case runs gradle", runs(*PULL_REQUEST, ["tools/gates/cases/A9.json"]), {"gradle"}),
    ("the sync encryption's vectors run both phones' builds", runs(*PULL_REQUEST, ["tools/sync/vectors.json"]), {"gradle", "ios"}),
    ("the checks workflow runs both Linux jobs", runs(*DEV, [".github/workflows/checks.yml"]), {"gradle", "backend"}),
    ("the iPhone workflow runs the iPhone build", runs(*DEV, [".github/workflows/ios.yml"]), {"ios"}),
    ("master always runs everything", runs(*MASTER, ["docs/prd-v1.md"]), set(PATHS)),
    ("no base runs everything", runs(*DEV, None), set(PATHS)),
    ("a pull request runs what it changes", runs_after(SHARED_THEN_DOCS, None, *PULL_REQUEST), {"gradle", "ios"}),
    ("a docs merge also runs what the cancelled run before it left out", runs_after(SHARED_THEN_DOCS, passed=0), {"gradle", "ios"}),
    ("a docs merge runs nothing when the run before it passed", runs_after(SHARED_THEN_DOCS, passed=1), set()),
    ("a branch that never passed runs everything", runs_after(SHARED_THEN_DOCS, None), set(PATHS)),
    ("a passed trial of the same iPhone files stands in for the iPhone build", runs_after(IPHONE_THEN_ANDROID, None, *PULL_REQUEST, trial=1), {"gradle"}),
    ("a trial from before the last iPhone change does not", runs_after(IPHONE_TWICE, None, *PULL_REQUEST, trial=1), {"ios"}),
    ("a trial from before a new clip, which the iPhone app bundles, does not", runs_after(IPHONE_THEN_A_CLIP, None, *PULL_REQUEST, trial=1), {"gradle", "ios"}),
    ("a trial that built another ref does not", runs_after(IPHONE_THEN_ANDROID, None, *PULL_REQUEST, trial=1, trial_of_another_ref=True), {"gradle", "ios"}),
    ("a trial of a commit that git cannot find does not", runs_after(IPHONE_THEN_ANDROID, None, *PULL_REQUEST, trial="0" * 40), {"gradle", "ios"}),
    ("without an answer from GitHub the iPhone build runs", runs_after(IPHONE_THEN_ANDROID, None, *PULL_REQUEST, trial=1, github_fails=True), {"gradle", "ios"}),
    ("a trial also counts after the merge into dev", runs_after(IPHONE_THEN_ANDROID, passed=0, trial=1), {"gradle"}),
    ("master builds the iPhone app in spite of a trial", runs_after(IPHONE_THEN_ANDROID, None, *MASTER, trial=2), set(PATHS)),
    ("only a trial of another ref runs the step that gives it away", f"- name: {STEP_FOR_ANOTHER_REF}\n        if: inputs.ref != ''\n" in IOS_WORKFLOW, True),
    ("the iPhone app bundles files of the Android app", bool(BUNDLED_FROM_ANDROID), True),
    ("each of them needs an iPhone build", [path for path in BUNDLED_FROM_ANDROID if not f"{path}/".startswith(IOS_PATHS)], []),
]


def main():
    failures = [f"{name}: got {got}, want {want}" for name, got, want in CASES if got != want]
    for failure in failures:
        print(f"FAIL: {failure}")
    print(f"ci_paths self-test: {len(CASES) - len(failures)} passed, {len(failures)} failed")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

import os
import subprocess
import sys

GRADLE_PATHS = (
    "androidApp/",
    "shared/",
    "gradle/",
    "build.gradle.kts",
    "settings.gradle.kts",
    "gradle.properties",
    "gradlew",
    ".github/workflows/checks.yml",
    "tools/checks/ci_paths.py",
    "tools/gates/cases/",
    "tools/promo/",
    "tools/sims/",
    "tools/sync/",
)

BACKEND_PATHS = (
    "backend/",
    "docs/privacy-policy.md",
    "tools/evals/repair_cases_answer.json",
    "tools/evals/score_cases.json",
    ".github/workflows/checks.yml",
    "tools/checks/ci_paths.py",
)

IOS_PATHS = (
    "iosApp/",
    "shared/",
    "androidApp/src/main/assets/fixed_clips/",
    "androidApp/src/main/assets/fonts/",
    "androidApp/src/main/assets/turn/",
    "androidApp/src/main/res/font/",
    "gradle/",
    "build.gradle.kts",
    "settings.gradle.kts",
    "gradle.properties",
    "gradlew",
    "tools/sync/",
    ".github/workflows/ios.yml",
)

PATHS = {"gradle": GRADLE_PATHS, "backend": BACKEND_PATHS, "ios": IOS_PATHS}

MASTER = "refs/heads/master"

STEP_FOR_ANOTHER_REF = "Use this workflow's build scripts on a branch made before it"


def needs(changed, prefixes):
    return any(path.startswith(prefixes) for path in changed)


def ask(question, answer):
    actions = f"repos/{os.environ['GITHUB_REPOSITORY']}/actions"
    asked = subprocess.run(["gh", "api", f"{actions}/{question}", "--jq", answer], stdout=subprocess.PIPE, text=True)
    return asked.stdout.splitlines() if asked.returncode == 0 else []


def last_passed(branch):
    return next(iter(ask(f"workflows/checks.yml/runs?branch={branch}&event=push&status=success&per_page=1", ".workflow_runs[].head_sha")), None)


def has_the_iphone_files_of(commit):
    if subprocess.run(["git", "cat-file", "-e", commit], stderr=subprocess.DEVNULL).returncode != 0:
        subprocess.run(["git", "fetch", "--quiet", "origin", commit])
    return subprocess.run(["git", "diff", "--quiet", commit, "HEAD", "--", *IOS_PATHS]).returncode == 0


def built_its_own_commit(trial):
    return ask(f"runs/{trial}/jobs", f'.jobs[].steps[] | select(.name == "{STEP_FOR_ANOTHER_REF}") | .conclusion') == ["skipped"]


def passed_trial():
    trials = ask("workflows/ios.yml/runs?event=workflow_dispatch&status=success&per_page=20", ".workflow_runs[] | [.id, .head_sha] | @tsv")
    for trial, commit in map(str.split, trials):
        if has_the_iphone_files_of(commit) and built_its_own_commit(trial):
            return commit
    return None


def changed_files(base):
    result = subprocess.run(
        ["git", "diff", "--name-only", base, "HEAD"],
        capture_output=True,
        text=True,
        check=True,
    )
    return [line for line in result.stdout.splitlines() if line]


def decide(event, ref, changed):
    everything = ref == MASTER or changed is None
    return {job: everything or needs(changed, prefixes) for job, prefixes in PATHS.items()}


def main():
    event = os.environ["EVENT"]
    ref = os.environ["REF"]
    base = os.environ["PR_BASE"] if event == "pull_request" else last_passed(ref.removeprefix("refs/heads/"))
    print(f"This run checks what changed since {base}." if base else "No earlier commit is known to have passed, so every job runs.")
    changed = changed_files(base) if base else None
    jobs = decide(event, ref, changed)
    if jobs["ios"] and ref != MASTER and (trial := passed_trial()):
        jobs["ios"] = False
        print(f"A trial iPhone build of {trial} passed, and its iPhone files are the same as here.")
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
        for name, run in jobs.items():
            out.write(f"{name}={'true' if run else 'false'}\n")
            print(f"{name}: {'run' if run else 'skip'}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

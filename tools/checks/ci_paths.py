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
    "gradle/",
    "build.gradle.kts",
    "settings.gradle.kts",
    "tools/sync/",
    ".github/workflows/ios.yml",
)

PATHS = {"gradle": GRADLE_PATHS, "backend": BACKEND_PATHS, "ios": IOS_PATHS}


def needs(changed, prefixes):
    return any(path.startswith(prefixes) for path in changed)


def last_passed(branch):
    runs = f"repos/{os.environ['GITHUB_REPOSITORY']}/actions/workflows/checks.yml/runs"
    question = f"{runs}?branch={branch}&event=push&status=success&per_page=1"
    asked = subprocess.run(["gh", "api", question, "--jq", ".workflow_runs[].head_sha"], stdout=subprocess.PIPE, text=True)
    return asked.stdout.strip() if asked.returncode == 0 else None


def changed_files(base):
    result = subprocess.run(
        ["git", "diff", "--name-only", base, "HEAD"],
        capture_output=True,
        text=True,
        check=True,
    )
    return [line for line in result.stdout.splitlines() if line]


def decide(event, ref, changed):
    everything = ref == "refs/heads/master" or changed is None
    return {job: everything or needs(changed, prefixes) for job, prefixes in PATHS.items()}


def main():
    event = os.environ["EVENT"]
    ref = os.environ["REF"]
    base = os.environ["PR_BASE"] if event == "pull_request" else last_passed(ref.removeprefix("refs/heads/"))
    print(f"This run checks what changed since {base}." if base else "No earlier commit is known to have passed, so every job runs.")
    changed = changed_files(base) if base else None
    jobs = decide(event, ref, changed)
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
        for name, run in jobs.items():
            out.write(f"{name}={'true' if run else 'false'}\n")
            print(f"{name}: {'run' if run else 'skip'}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

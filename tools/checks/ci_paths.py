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
    "backend/app/anthropic/opus_consult.rb",
    "backend/app/models/consult_ask.rb",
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


def needs(changed, prefixes):
    return any(path.startswith(prefixes) for path in changed)


def ask(question, answer):
    actions = f"repos/{os.environ['GITHUB_REPOSITORY']}/actions"
    asked = subprocess.run(["gh", "api", f"{actions}/{question}", "--jq", answer], stdout=subprocess.PIPE, text=True)
    return asked.stdout.splitlines() if asked.returncode == 0 else []


def last_passed(branch):
    return next(iter(ask(f"workflows/checks.yml/runs?branch={branch}&event=push&status=success&per_page=1", ".workflow_runs[].head_sha")), None)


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
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
        for name, run in jobs.items():
            out.write(f"{name}={'true' if run else 'false'}\n")
            print(f"{name}: {'run' if run else 'skip'}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

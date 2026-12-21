import os
import subprocess
import sys

ZERO_SHA = "0" * 40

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
)

BACKEND_PATHS = (
    "backend/",
    "tools/evals/score_cases.json",
    ".github/workflows/checks.yml",
    "tools/checks/ci_paths.py",
)


def needs(changed, prefixes):
    return any(path.startswith(prefixes) for path in changed)


def base_commit(event, pr_base, push_before):
    if event == "pull_request":
        return pr_base
    if push_before and push_before != ZERO_SHA:
        return push_before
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
    if ref == "refs/heads/master" or changed is None:
        return {"gradle": True, "backend": True}
    return {
        "gradle": needs(changed, GRADLE_PATHS),
        "backend": needs(changed, BACKEND_PATHS),
    }


def main():
    event = os.environ.get("EVENT", "")
    ref = os.environ.get("REF", "")
    base = base_commit(event, os.environ.get("PR_BASE", ""), os.environ.get("PUSH_BEFORE", ""))
    changed = changed_files(base) if base else None
    jobs = decide(event, ref, changed)
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
        for name, run in jobs.items():
            out.write(f"{name}={'true' if run else 'false'}\n")
            print(f"{name}: {'run' if run else 'skip'}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

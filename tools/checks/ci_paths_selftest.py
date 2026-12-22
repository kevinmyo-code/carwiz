import sys

from ci_paths import PATHS, base_commit, decide

PULL_REQUEST = ("pull_request", "refs/pull/1/merge")
DEV = ("push", "refs/heads/dev")
MASTER = ("push", "refs/heads/master")


def runs(event, ref, changed):
    return {job for job, run in decide(event, ref, changed).items() if run}


CASES = [
    ("docs only runs nothing", runs(*PULL_REQUEST, ["docs/prd-v1.md"]), set()),
    ("backend only runs the backend", runs(*PULL_REQUEST, ["backend/app/models/install.rb"]), {"backend"}),
    ("shared code runs gradle and the iPhone build", runs(*PULL_REQUEST, ["shared/voice/src/x.kt"]), {"gradle", "ios"}),
    ("the iPhone app runs only its own build", runs(*PULL_REQUEST, ["iosApp/Otto/HomeView.swift"]), {"ios"}),
    ("a gate case runs gradle", runs(*PULL_REQUEST, ["tools/gates/cases/A9.json"]), {"gradle"}),
    ("the checks workflow runs both Linux jobs", runs(*DEV, [".github/workflows/checks.yml"]), {"gradle", "backend"}),
    ("the iPhone workflow runs the iPhone build", runs(*DEV, [".github/workflows/ios.yml"]), {"ios"}),
    ("master always runs everything", runs(*MASTER, ["docs/prd-v1.md"]), set(PATHS)),
    ("no base runs everything", runs(*DEV, None), set(PATHS)),
]

BASES = [
    ("a pull request diffs from its base", base_commit("pull_request", "abc", "def"), "abc"),
    ("a push diffs from the commit before", base_commit("push", "", "def"), "def"),
    ("a new branch has no base", base_commit("push", "", "0" * 40), None),
]


def main():
    failures = [name for name, got, want in CASES + BASES if got != want]
    for name in failures:
        print(f"FAIL: {name}")
    print(f"ci_paths self-test: {len(CASES) + len(BASES) - len(failures)} passed, {len(failures)} failed")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

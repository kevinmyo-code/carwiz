import sys

from ci_paths import base_commit, decide

CASES = [
    ("docs only skips both", decide("pull_request", "refs/pull/1/merge", ["docs/prd-v1.md"]), {"gradle": False, "backend": False}),
    ("backend only skips gradle", decide("pull_request", "refs/pull/1/merge", ["backend/app/models/install.rb"]), {"gradle": False, "backend": True}),
    ("the shared score cases run the backend", decide("pull_request", "refs/pull/1/merge", ["tools/evals/score_cases.json"]), {"gradle": False, "backend": True}),
    ("shared code runs gradle", decide("pull_request", "refs/pull/1/merge", ["shared/voice/src/x.kt"]), {"gradle": True, "backend": False}),
    ("a gate case runs gradle", decide("pull_request", "refs/pull/1/merge", ["tools/gates/cases/A9.json"]), {"gradle": True, "backend": False}),
    ("the workflow runs both", decide("push", "refs/heads/dev", [".github/workflows/checks.yml"]), {"gradle": True, "backend": True}),
    ("master always runs both", decide("push", "refs/heads/master", ["docs/prd-v1.md"]), {"gradle": True, "backend": True}),
    ("no base runs both", decide("push", "refs/heads/dev", None), {"gradle": True, "backend": True}),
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

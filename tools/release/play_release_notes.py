"""Print the "What's new" text for a Google Play release from the app changes merged to dev.

    python tools/release/play_release_notes.py --since <sha of the last released commit>
    python tools/release/play_release_notes.py

With --since, it lists the app changes since that commit. Without --since, or when that commit is not an ancestor
of HEAD, it lists the newest app changes that fit, because a tester who skipped builds sees only the newest notes.
"""

from __future__ import annotations

import argparse
import re
import subprocess
import sys

LIMIT = 500
RECENT = 30
APP_PATHS = ("androidApp", "shared")
NO_CHANGES = "No app changes in this build."
PULL_REQUEST_SUFFIX = re.compile(r"\s*\(#\d+\)$")


def release_notes(subjects: list[str], count_the_rest: bool = True) -> str:
    lines = [f"- {PULL_REQUEST_SUFFIX.sub('', subject.strip())}" for subject in subjects]
    if not lines:
        return NO_CHANGES
    kept = len(lines)
    text = "\n".join(lines)
    while len(text) > LIMIT:
        kept -= 1
        rest = [f"- and {len(lines) - kept} more"] if count_the_rest else []
        text = "\n".join(lines[:kept] + rest)
    return text


def git(*args: str) -> subprocess.CompletedProcess:
    return subprocess.run(["git", *args], capture_output=True, text=True)


def is_ancestor(since: str) -> bool:
    answer = git("merge-base", "--is-ancestor", since, "HEAD")
    if answer.returncode not in (0, 1):
        raise SystemExit(f"git merge-base failed for {since}: {answer.stderr.strip()}")
    return answer.returncode == 0


def app_subjects(revisions: list[str]) -> list[str]:
    answer = git("log", "--first-parent", "--format=%s", *revisions, "--", *APP_PATHS)
    if answer.returncode != 0:
        raise SystemExit(f"git log failed for {' '.join(revisions)}: {answer.stderr.strip()}")
    return answer.stdout.splitlines()


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--since", help="the commit of the last released build")
    args = parser.parse_args(argv)
    if args.since and is_ancestor(args.since):
        print(release_notes(app_subjects([f"{args.since}..HEAD"])))
    else:
        print(release_notes(app_subjects([f"--max-count={RECENT}", "HEAD"]), count_the_rest=False))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

"""Self-test for play_release_notes.py: the text rules, then the git range in a throwaway repository.

    python tools/release/play_release_notes_selftest.py
"""

from __future__ import annotations

import contextlib
import io
import os
import subprocess
import sys
import tempfile
from pathlib import Path

import play_release_notes
from play_release_notes import LIMIT, NO_CHANGES, release_notes

GIT_IDENTITY = {"GIT_AUTHOR_NAME": "t", "GIT_AUTHOR_EMAIL": "t@example.com", "GIT_COMMITTER_NAME": "t", "GIT_COMMITTER_EMAIL": "t@example.com"}


def commit(repo: Path, path: str, subject: str) -> str:
    file = repo / path
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(subject)
    env = {**os.environ, **GIT_IDENTITY}
    subprocess.run(["git", "add", path], cwd=repo, check=True, env=env)
    subprocess.run(["git", "commit", "-q", "-m", subject], cwd=repo, check=True, env=env)
    return subprocess.run(["git", "rev-parse", "HEAD"], cwd=repo, check=True, capture_output=True, text=True, env=env).stdout.strip()


def cli(repo: Path, argv: list[str]) -> tuple[int, str]:
    out = io.StringIO()
    here = Path.cwd()
    os.chdir(repo)
    try:
        with contextlib.redirect_stdout(out):
            code = play_release_notes.main(argv)
    finally:
        os.chdir(here)
    return code, out.getvalue().strip()


def main() -> int:
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    check("strips the pull request number", release_notes(["Add a live data screen outside calls (#502)"]) == "- Add a live data screen outside calls")
    check("keeps a number that is not a pull request", release_notes(["Read PID (#0x0C) faster"]) == "- Read PID (#0x0C) faster")
    check("one bullet per subject, in the given order", release_notes(["Newer (#2)", "Older (#1)"]) == "- Newer\n- Older")
    check("no subjects says so", release_notes([]) == NO_CHANGES)

    subjects = [f"Change number {n} to the app, with a subject about this long (#{n})" for n in range(20)]
    bullets = [f"- Change number {n} to the app, with a subject about this long" for n in range(20)]
    notes = release_notes(subjects)
    kept = len(notes.splitlines()) - 1
    check("overflow stays within the limit", len(notes) <= LIMIT)
    check("overflow keeps whole lines, newest first, then counts the rest", notes == "\n".join(bullets[:kept] + [f"- and {20 - kept} more"]))
    check("overflow keeps as many lines as fit", len("\n".join(bullets[:kept + 1] + [f"- and {19 - kept} more"])) > LIMIT)

    exact = ["x" * (LIMIT - 2)]
    check("a text of exactly the limit is kept whole", release_notes(exact) == "- " + exact[0])
    check("one subject over the limit becomes a count", release_notes(["x" * LIMIT]) == "- and 1 more")
    uncounted = release_notes(subjects, count_the_rest=False)
    check("an uncounted overflow keeps the newest whole lines with no count", uncounted == "\n".join(bullets[:len(uncounted.splitlines())]) and len(uncounted) <= LIMIT)

    with tempfile.TemporaryDirectory() as folder:
        repo = Path(folder)
        subprocess.run(["git", "init", "-q", "-b", "dev"], cwd=repo, check=True)
        released = commit(repo, "androidApp/a.kt", "First release (#1)")
        commit(repo, "docs/a.md", "Write a doc (#2)")
        commit(repo, "shared/b.kt", "Change shared code (#3)")
        commit(repo, "androidApp/c.kt", "Change the app (#4)")

        code, out = cli(repo, ["--since", released])
        check("lists app commits since the release, newest first", code == 0 and out == "- Change the app\n- Change shared code")
        code, out = cli(repo, [])
        check("no --since lists the newest app commits", code == 0 and out == "- Change the app\n- Change shared code\n- First release")

        subprocess.run(["git", "checkout", "-q", "-b", "side", released], cwd=repo, check=True)
        elsewhere = commit(repo, "androidApp/d.kt", "Off dev (#5)")
        subprocess.run(["git", "checkout", "-q", "dev"], cwd=repo, check=True)
        code, out = cli(repo, ["--since", elsewhere])
        check("a --since outside HEAD's history lists the newest app commits", code == 0 and out == "- Change the app\n- Change shared code\n- First release")

        commit(repo, "docs/b.md", "Write another doc (#6)")
        code, out = cli(repo, [])
        check("no --since and a HEAD outside the app still lists the newest app commits", code == 0 and out == "- Change the app\n- Change shared code\n- First release")
        code, out = cli(repo, ["--since", "HEAD~1"])
        check("a --since range with no app commits says no changes", code == 0 and out == NO_CHANGES)

        try:
            cli(repo, ["--since", "0" * 40])
            check("an unknown --since fails", False)
        except SystemExit as stop:
            check("an unknown --since fails", stop.code not in (0, None))

    for name in failures:
        print(f"FAIL: {name}")
    print("play_release_notes selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

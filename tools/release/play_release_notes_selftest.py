from __future__ import annotations

import contextlib
import io
import os
import subprocess
import sys
import tempfile
from pathlib import Path

import play_release_notes
from play_release_notes import LIMIT, MORE, NO_NOTES, NOTE_LIMIT, NOTES, problem, release_notes

GIT_IDENTITY = {"GIT_AUTHOR_NAME": "t", "GIT_AUTHOR_EMAIL": "t@example.com", "GIT_COMMITTER_NAME": "t", "GIT_COMMITTER_EMAIL": "t@example.com"}


def commit(repo: Path, path: str, text: str) -> str:
    file = repo / path
    file.parent.mkdir(parents=True, exist_ok=True)
    file.write_text(text)
    env = {**os.environ, **GIT_IDENTITY}
    subprocess.run(["git", "add", path], cwd=repo, check=True, env=env)
    subprocess.run(["git", "commit", "-q", "-m", "refactor: a commit title"], cwd=repo, check=True, env=env)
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

    check("one bullet per note, in the given order", release_notes(["Newer.", "Older."]) == "- Newer.\n- Older.")
    check("no notes gives the general line", release_notes([]) == NO_NOTES)

    many = [f"Change number {n} that a driver can see in the app." for n in range(20)]
    lines = release_notes(many).splitlines()
    kept = len(lines) - 1
    check("overflow stays within the limit", len("\n".join(lines)) <= LIMIT)
    check("overflow keeps the newest whole notes, then says there is more", lines == [f"- {note}" for note in many[:kept]] + [MORE])
    check("overflow keeps as many notes as fit", len("\n".join([f"- {note}" for note in many[:kept + 1]] + [MORE])) > LIMIT)
    check("a text of exactly the limit is kept whole", release_notes(["x" * (LIMIT - 2)]) == "- " + "x" * (LIMIT - 2))

    good = "2026-12-21-codes.txt"
    check("accepts a plain sentence", problem(good, "Scan and clear codes yourself.\n") is None)
    check("accepts a note of exactly the limit", problem(good, "x" * (NOTE_LIMIT - 1) + ".") is None)
    for name, text in {
        "codes.txt": "Scan and clear codes yourself.",
        good: "",
        "2026-12-21-b.txt": "One.\nTwo.",
        "2026-12-21-c.txt": "x" * NOTE_LIMIT + ".",
        "2026-12-21-d.txt": "No period",
        "2026-12-21-e.txt": "feat(car): add the Codes screen.",
        "2026-12-21-f.txt": "Add the Codes screen (#566).",
    }.items():
        check(f"rejects {name} with {text[:40]!r}", problem(name, text) is not None)

    with tempfile.TemporaryDirectory() as folder:
        repo = Path(folder)
        subprocess.run(["git", "init", "-q", "-b", "dev"], cwd=repo, check=True)
        released = commit(repo, f"{NOTES}/2026-12-01-first.txt", "First note.")
        commit(repo, f"{NOTES}/2026-12-03-newest.txt", "Newest note.")
        commit(repo, f"{NOTES}/2026-12-02-middle.txt", "Middle note.")
        head = commit(repo, "androidApp/a.kt", "code")
        everything = "- Newest note.\n- Middle note.\n- First note."

        check("--since lists the notes added after it, newest date first", cli(repo, ["--since", released]) == (0, "- Newest note.\n- Middle note."))
        check("no --since lists every note that fits, and no commit title", cli(repo, []) == (0, everything))
        check("a --since range with no notes gives the general line", cli(repo, ["--since", head]) == (0, NO_NOTES))

        subprocess.run(["git", "checkout", "-q", "-b", "side", released], cwd=repo, check=True)
        elsewhere = commit(repo, "androidApp/d.kt", "off dev")
        subprocess.run(["git", "checkout", "-q", "dev"], cwd=repo, check=True)
        check("a --since outside HEAD's history lists the newest notes", cli(repo, ["--since", elsewhere]) == (0, everything))

        def stops(argv: list[str]) -> bool:
            try:
                cli(repo, argv)
            except SystemExit as stop:
                return stop.code not in (0, None)
            return False

        check("an unknown --since fails", stops(["--since", "0" * 40]))
        commit(repo, f"{NOTES}/2026-12-04-bad.txt", "fix: a commit title.")
        check("a bad note fails", stops([]))

    for name in failures:
        print(f"FAIL: {name}")
    print("play_release_notes selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

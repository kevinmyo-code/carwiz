"""Print the "What's new" text for a Google Play release from the notes in docs/play/whats-new.

    python tools/release/play_release_notes.py --since <sha of the last released commit>
    python tools/release/play_release_notes.py
"""

from __future__ import annotations

import argparse
import re
import subprocess
import sys
from pathlib import Path

LIMIT = 500
NOTE_LIMIT = 120
NOTES = "docs/play/whats-new"
NO_NOTES = "Small fixes and improvements."
MORE = "- Plus other fixes and improvements."
FILE_NAME = re.compile(r"\d{4}-\d{2}-\d{2}-[a-z0-9-]+\.txt")
COMMIT_TITLE = re.compile(r"^[a-z]+(\([^)]*\))?:|#\d+|`")


def release_notes(notes: list[str]) -> str:
    if not notes:
        return NO_NOTES
    lines = [f"- {note}" for note in notes]
    text = "\n".join(lines)
    while len(text) > LIMIT:
        lines.pop()
        text = "\n".join([*lines, MORE])
    return text


def problem(name: str, text: str) -> str | None:
    note = text.strip()
    if not FILE_NAME.fullmatch(name):
        return "name the file <YYYY-MM-DD>-<words>.txt"
    if not note or "\n" in note:
        return "write exactly one line"
    if len(note) > NOTE_LIMIT:
        return f"keep it to {NOTE_LIMIT} characters, it has {len(note)}"
    if not note.endswith("."):
        return "end the sentence with a period"
    if COMMIT_TITLE.search(note):
        return "write it for the person using the app, not as a commit title"
    return None


def read_notes() -> dict[str, str]:
    notes = {}
    problems = []
    for file in sorted(Path(NOTES).iterdir(), reverse=True):
        text = file.read_text(encoding="utf-8")
        wrong = problem(file.name, text)
        if wrong:
            problems.append(f"{file.as_posix()}: {wrong}")
        notes[file.name] = text.strip()
    if problems:
        raise SystemExit("\n".join(problems))
    return notes


def git(*args: str) -> subprocess.CompletedProcess:
    return subprocess.run(["git", *args], capture_output=True, text=True)


def is_ancestor(since: str) -> bool:
    answer = git("merge-base", "--is-ancestor", since, "HEAD")
    if answer.returncode not in (0, 1):
        raise SystemExit(f"git merge-base failed for {since}: {answer.stderr.strip()}")
    return answer.returncode == 0


def names_added_since(since: str) -> set[str]:
    answer = git("diff", "--name-only", "--no-renames", "--diff-filter=A", since, "HEAD", "--", NOTES)
    if answer.returncode != 0:
        raise SystemExit(f"git diff failed for {since}: {answer.stderr.strip()}")
    return {Path(line).name for line in answer.stdout.splitlines()}


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--since", help="the commit of the last released build")
    args = parser.parse_args(argv)
    notes = read_notes()
    released_from_here = args.since and is_ancestor(args.since)
    if released_from_here:
        added = names_added_since(args.since)
        notes = {name: note for name, note in notes.items() if name in added}
    print(release_notes(list(notes.values())))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

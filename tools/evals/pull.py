"""Save the call transcripts that users uploaded, one <id>.json each, to a folder outside the repository.

    python tools/evals/pull.py                       # the last 30 days, to ../otto-evals-uploads
    python tools/evals/pull.py --days 7
    python tools/evals/pull.py --since 2026-12-01T00:00:00Z --out ~/otto-uploads

It reads OTTO_BACKEND_URL and FEEDBACK_READ_KEY from local.properties at the repository root, as
tools/feedback/read_feedback.py does, and talks to the backend the same way. It skips an upload that the folder
already holds, so a second run fetches only the new ones. It prints each upload's id, upload time and turn count,
and never a turn, a tool answer, a log line or the key, so its output is safe to paste. It refuses a folder inside
the repository, because the repository is public.
"""

from __future__ import annotations

import argparse
import json
import sys
import urllib.parse
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "feedback"))
import read_feedback

REPO = Path(__file__).resolve().parents[2]
DEFAULT_OUT = REPO.parent / "otto-evals-uploads"
ROUTE = "call_transcripts"


def inside_repo(folder: Path, repo: Path = REPO) -> bool:
    return folder.expanduser().resolve().is_relative_to(repo.resolve())


def listed(backend: str, key: str, since: str) -> list[dict]:
    rows, query = [], {"since": since}
    while query:
        answer = read_feedback.get(backend, key, f"{ROUTE}?{urllib.parse.urlencode(query)}")
        rows.extend(answer["transcripts"])
        query = answer.get("next")
    return rows


def upload_id(row: dict) -> int:
    found = row["id"]
    if not isinstance(found, int) or isinstance(found, bool):
        raise TypeError("an upload id is not a whole number")
    return found


def save(folder: Path, number: int, upload: dict) -> None:
    part = folder / f"{number}.json.part"
    part.write_text(json.dumps(upload, indent=2, ensure_ascii=False) + "\n")
    part.chmod(0o600)
    part.replace(folder / f"{number}.json")


def pull(backend: str, key: str, since: str, folder: Path) -> list[tuple[dict, str]]:
    folder.mkdir(mode=0o700, parents=True, exist_ok=True)
    done = []
    for row in listed(backend, key, since):
        number = upload_id(row)
        if (folder / f"{number}.json").exists():
            done.append((row, "already pulled"))
            continue
        save(folder, number, read_feedback.get(backend, key, f"{ROUTE}/{number}"))
        done.append((row, "pulled"))
    return done


def shown(row: dict, outcome: str) -> str:
    return f"{row['id']}  {row['uploaded_at']}  {row['turn_count']} turns  {outcome}"


def arguments(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Save the uploaded call transcripts to a folder outside the repository.")
    parser.add_argument("--since", help="an ISO 8601 time, such as 2026-12-01T00:00:00Z")
    parser.add_argument("--days", type=int, default=30, help="how many days back to read, when --since is not given")
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT, help=f"the folder for the uploads (default {DEFAULT_OUT})")
    args = parser.parse_args(argv)
    if inside_repo(args.out):
        parser.error(f"{args.out} is inside the repository, which is public. Pick a folder outside {REPO}.")
    return args


def main(argv: list[str], path: Path = read_feedback.PROPERTIES) -> int:
    args = arguments(argv)
    settings = read_feedback.properties(path)
    problem = read_feedback.setting_problem(settings, path)
    if problem:
        print(problem, file=sys.stderr)
        return 2
    since = read_feedback.since_of(args)
    try:
        done = pull(settings["OTTO_BACKEND_URL"], settings["FEEDBACK_READ_KEY"], since, args.out.expanduser())
    except read_feedback.READ_ERRORS as error:
        print(read_feedback.failure(error), file=sys.stderr)
        return 1
    for row, outcome in done:
        print(shown(row, outcome))
    pulled = sum(outcome == "pulled" for _, outcome in done)
    print(f"{len(done)} uploads since {since}; {pulled} pulled to {args.out}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

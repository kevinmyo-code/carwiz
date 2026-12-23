"""Export the repair cases that allow one use as a dataset, to a folder outside the repository.

    python tools/evals/export_repairs.py                      # the cases that allow learn_repairs, to ../otto-repairs
    python tools/evals/export_repairs.py --use score_by_car --out ~/otto-repairs

It reads OTTO_BACKEND_URL and FEEDBACK_READ_KEY from local.properties at the repository root, as
tools/feedback/read_feedback.py does, and reads every case that the backend keeps. It writes repairs.csv, readings.csv,
fields.csv, and README.md, and rewrites all four each time, so a case that a user deleted is gone after the next run. A
run that fails while it reads leaves the old files as they were. A run that fails while it replaces them says so, and
some of them may then be new. It prints counts and the folder, and never a case or the key, so its output is safe to
paste. It refuses a folder inside the repository, because the repository is public.
"""

from __future__ import annotations

import argparse
import sys
from datetime import datetime, timezone
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "feedback"))
import read_feedback

import repair_cases
from pull import REPO, inside_repo
from reading_units import reading_units
from repair_card import card, delete_by
from repair_tables import FIELDS, READINGS, REPAIRS, csv_bytes, field_rows, reading_rows

DEFAULT_OUT = REPO.parent / "otto-repairs"
DEFAULT_USE = "learn_repairs"
BEFORE_THE_FIRST_CASE = "2026-12-01T00:00:00Z"


def write_all(folder: Path, contents: dict[str, bytes]) -> None:
    folder.mkdir(mode=0o700, parents=True, exist_ok=True)
    parts: dict[Path, Path] = {}
    try:
        for name, content in contents.items():
            part = folder / f"{name}.part"
            part.unlink(missing_ok=True)
            part.touch(mode=0o600)
            parts[part] = folder / name
            part.write_bytes(content)
        for part, final in parts.items():
            part.replace(final)
    finally:
        for part in parts:
            part.unlink(missing_ok=True)


def arguments(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Export the repair cases that allow one use to a folder outside the repository.")
    parser.add_argument("--use", default=DEFAULT_USE, help=f"what the cases will be used for (default {DEFAULT_USE}). The backend names the known uses when it refuses one")
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT, help=f"the folder for the files (default {DEFAULT_OUT})")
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
    units = reading_units()
    exported = datetime.now(timezone.utc)
    try:
        read = repair_cases.read(settings, args.use, BEFORE_THE_FIRST_CASE)
        rows = list(reading_rows(read.cases, units))
        contents = {
            "repairs.csv": csv_bytes(REPAIRS, read.cases),
            "readings.csv": csv_bytes(READINGS, rows),
            "fields.csv": csv_bytes(FIELDS, field_rows()),
            "README.md": card(read, args.use, exported).encode("utf-8"),
        }
    except read_feedback.READ_ERRORS as error:
        print(read_feedback.failure(error), file=sys.stderr)
        return 1
    try:
        write_all(args.out.expanduser(), contents)
    except OSError as error:
        print(f"Could not write every file to {args.out}: {type(error).__name__}. Some files there may be old. Close any program that has one of them open, and run the export again.", file=sys.stderr)
        return 1
    unknown = sorted({row["reading"] for row in rows} - set(units))
    if unknown:
        print(f"LivePid.kt does not list these readings, so their unit is blank: {', '.join(unknown)}.", file=sys.stderr)
    print(f"{len(read.cases)} cases that allow {args.use}, with {len(rows)} readings. {read.without_permission} left out, because they do not allow it.")
    print(f"Wrote them to {args.out}. Run the export again or delete the folder by {delete_by(exported)}.")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

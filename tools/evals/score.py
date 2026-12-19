"""Print Otto's diagnosis score: how often his top guess and his top three guesses matched the confirmed fix.

    python tools/evals/score.py                      # the outcomes uploaded in the last 30 days
    python tools/evals/score.py --days 365
    python tools/evals/score.py --since 2026-12-01T00:00:00Z
    python tools/evals/score.py --file outcomes.json  # a saved list of outcomes, with no request

It reads OTTO_BACKEND_URL and FEEDBACK_READ_KEY from local.properties at the repository root, as
tools/feedback/read_feedback.py does. Each row is a code family, the first three characters of a code, such as P01
for the fuel and air codes, then "all". An outcome with codes in two families counts in each, and once in "all".
A hit counts only confirmed fixes: top-1 when the fixed kind was Otto's first guess, top-3 when it was in his first
three. Failed fixes are counted apart, because a failed fix says the fixed kind was wrong, not what was right.
"""

from __future__ import annotations

import argparse
import json
import sys
from dataclasses import dataclass
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "feedback"))
import read_feedback

ROUTE = "diagnosis_outcomes"
ALL = "all"
FAMILY_CHARS = 3
TOP = 3


@dataclass
class Tally:
    confirmed: int = 0
    top1: int = 0
    top3: int = 0
    failed: int = 0

    def add(self, outcome: dict) -> None:
        if outcome["result"] == "failed":
            self.failed += 1
            return
        self.confirmed += 1
        self.top1 += outcome["ranked"][:1] == [outcome["fixed"]]
        self.top3 += outcome["fixed"] in outcome["ranked"][:TOP]


def families(outcome: dict) -> list[str]:
    return sorted({code[:FAMILY_CHARS].upper() for code in outcome["codes"]})


def tallies(outcomes: list[dict]) -> dict[str, Tally]:
    found: dict[str, Tally] = {}
    for outcome in outcomes:
        for family in families(outcome):
            found.setdefault(family, Tally()).add(outcome)
    total = Tally()
    for outcome in outcomes:
        total.add(outcome)
    return dict(sorted(found.items())) | {ALL: total}


def rate(hits: int, of: int) -> str:
    return f"{hits}/{of}  -" if of == 0 else f"{hits}/{of} {round(100 * hits / of):3d}%"


def table(scores: dict[str, Tally]) -> str:
    lines = [f"{'family':<7} {'confirmed':>9}  {'top-1':>10}  {'top-3':>10}  {'failed':>6}"]
    for family, tally in scores.items():
        lines.append(f"{family:<7} {tally.confirmed:>9}  {rate(tally.top1, tally.confirmed):>10}  {rate(tally.top3, tally.confirmed):>10}  {tally.failed:>6}")
    return "\n".join(lines)


def from_file(path: Path) -> list[dict]:
    loaded = json.loads(path.read_text())
    return loaded["outcomes"] if isinstance(loaded, dict) else loaded


def arguments(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Print Otto's diagnosis score by code family.")
    parser.add_argument("--since", help="an ISO 8601 time, such as 2026-12-01T00:00:00Z")
    parser.add_argument("--days", type=int, default=30, help="how many days back to read, when --since is not given")
    parser.add_argument("--file", type=Path, help="a JSON list of outcomes, or a saved answer of GET /diagnosis_outcomes, read instead of the backend")
    return parser.parse_args(argv)


def main(argv: list[str], path: Path = read_feedback.PROPERTIES) -> int:
    args = arguments(argv)
    if args.file:
        try:
            outcomes = from_file(args.file)
            scores = tallies(outcomes)
        except read_feedback.READ_ERRORS as error:
            print(f"Could not read the outcomes in {args.file}: {type(error).__name__}.", file=sys.stderr)
            return 1
        source = str(args.file)
    else:
        settings = read_feedback.properties(path)
        problem = read_feedback.setting_problem(settings, path)
        if problem:
            print(problem, file=sys.stderr)
            return 2
        since = read_feedback.since_of(args)
        try:
            outcomes = read_feedback.pages(settings["OTTO_BACKEND_URL"], settings["FEEDBACK_READ_KEY"], ROUTE, "outcomes", since)
            scores = tallies(outcomes)
        except read_feedback.READ_ERRORS as error:
            print(read_feedback.failure(error), file=sys.stderr)
            return 1
        source = f"uploaded since {since}"
    print(f"Otto's diagnosis score over {len(outcomes)} outcomes, {source}")
    print(table(scores))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

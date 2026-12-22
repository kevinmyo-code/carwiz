"""Print Otto's diagnosis score: how often his first guess was right, and how often the fix was in his top three.

    python tools/evals/score.py                      # the cases sent in the last 30 days
    python tools/evals/score.py --days 365
    python tools/evals/score.py --since 2026-12-01T00:00:00Z
    python tools/evals/score.py --file cases.json    # a saved list of cases, with no request
    python tools/evals/score.py --save ../cases.json  # also keep the cases read, for --file

It reads OTTO_BACKEND_URL and FEEDBACK_READ_KEY from local.properties at the repository root, as
tools/feedback/read_feedback.py does, and asks for the clean repair cases that allow score_by_code. Each row is a problem, then "all". A problem is a code family, the first three
characters of a code, such as P01 for the fuel and air codes, or the symptom of a case with no codes, such as leak.
A case with codes in two families counts in each, and once in "all". An open or fixed case is left out, because
nothing has proved its repair yet. Only gold and silver results count, and the heading says how many bronze and
set-aside ones are left out. The rule is the one that the backend's /admin page uses, and
tools/evals/score_cases.json tests both.
"""

from __future__ import annotations

import argparse
import json
import sys
from dataclasses import dataclass, field
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "feedback"))
import read_feedback

import repair_cases
from pull import REPO, inside_repo

USE = "score_by_code"
ALL = "all"
UNKNOWN = "unknown"
OTHER = "other"
FAMILY_CHARS = 3
TOP = 3
RIGHT, WRONG, UNDECIDED, WAITING, LEFT_OUT = "right", "wrong", "undecided", "waiting", "left_out"
WAITING_RESULTS = ("open", "fixed")
COUNTED_GRADES = ("gold", "silver")
LEFT_OUT_GRADES = ("bronze", "set_aside")
UNGRADED = {"scan": "silver", "driver": "bronze"}
FIRST_GUESS_VERDICTS = {
    "confirmed": {True: RIGHT, False: WRONG},
    "failed": {True: WRONG, False: UNDECIDED},
}


@dataclass
class Score:
    right: int = 0
    wrong: int = 0

    def add(self, verdict: str) -> None:
        self.right += verdict == RIGHT
        self.wrong += verdict == WRONG

    @property
    def decided(self) -> int:
        return self.right + self.wrong


@dataclass
class Tally:
    first_guess: Score = field(default_factory=Score)
    top_three: Score = field(default_factory=Score)

    def add(self, outcome: dict) -> None:
        self.first_guess.add(first_guess_verdict(outcome))
        self.top_three.add(top_three_verdict(outcome))


def scorable(case: dict) -> dict:
    if "ranked" in case:
        return case
    return {**case, "ranked": case["guesses"], "fixed": case["repair"]}


def waiting(outcome: dict) -> bool:
    return outcome["result"] in WAITING_RESULTS


def earned_grade(outcome: dict) -> str | None:
    return outcome.get("grade") or UNGRADED.get(outcome["proof"])


def counted(outcome: dict) -> bool:
    return earned_grade(outcome) in COUNTED_GRADES


def unmatchable(outcome: dict) -> bool:
    return outcome["ranked"][0] == outcome["fixed"] == OTHER


def first_guess_verdict(outcome: dict) -> str:
    if waiting(outcome):
        return WAITING
    if not counted(outcome):
        return LEFT_OUT
    if unmatchable(outcome):
        return UNDECIDED
    return FIRST_GUESS_VERDICTS[outcome["result"]][outcome["fixed"] == outcome["ranked"][0]]


def top_three_verdict(outcome: dict) -> str:
    if waiting(outcome):
        return WAITING
    if not counted(outcome):
        return LEFT_OUT
    if unmatchable(outcome) or outcome["result"] != "confirmed":
        return UNDECIDED
    return RIGHT if outcome["fixed"] in outcome["ranked"][:TOP] else WRONG


def problems(outcome: dict) -> list[str]:
    return sorted({code[:FAMILY_CHARS].upper() for code in outcome["codes"]}) or [outcome["symptom"] or UNKNOWN]


def tallies(outcomes: list[dict]) -> dict[str, Tally]:
    found: dict[str, Tally] = {}
    total = Tally()
    for outcome in outcomes:
        if waiting(outcome) or not counted(outcome):
            continue
        total.add(outcome)
        for problem in problems(outcome):
            found.setdefault(problem, Tally()).add(outcome)
    return dict(sorted(found.items())) | {ALL: total}


def rate(score: Score) -> str:
    if score.decided == 0:
        return "0/0    -"
    return f"{score.right}/{score.decided} {round(100 * score.right / score.decided):3d}%"


def table(scores: dict[str, Tally]) -> str:
    width = max(len("problem"), *map(len, scores))
    lines = [f"{'problem':<{width}}  {'first guess':>11}  {'top three':>11}"]
    for problem, tally in scores.items():
        lines.append(f"{problem:<{width}}  {rate(tally.first_guess):>11}  {rate(tally.top_three):>11}")
    return "\n".join(lines)


def heading(outcomes: list[dict], source: str) -> str:
    judged = [earned_grade(outcome) for outcome in outcomes if not waiting(outcome)]
    bronze, set_aside = map(judged.count, LEFT_OUT_GRADES)
    scored = len(judged) - bronze - set_aside
    return (f"Otto's diagnosis score over {scored} gold and silver results, {source}. "
            f"Left out: {bronze} bronze, {set_aside} set aside, {len(outcomes) - len(judged)} open or fixed.")


def save(path: Path, cases: list[dict]) -> None:
    path.write_text(json.dumps(cases, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    path.chmod(0o600)


def from_file(path: Path) -> list[dict]:
    loaded = json.loads(path.read_text(encoding="utf-8"))
    if isinstance(loaded, dict):
        return loaded["cases" if "cases" in loaded else "outcomes"]
    return loaded


def arguments(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="Print Otto's diagnosis score by problem.")
    parser.add_argument("--since", help="an ISO 8601 time, such as 2026-12-01T00:00:00Z")
    parser.add_argument("--days", type=int, default=30, help="how many days back to read, when --since is not given")
    parser.add_argument("--file", type=Path, help="a JSON list of cases, or a saved answer of GET /repair_cases, read instead of the backend")
    parser.add_argument("--save", type=Path, help="write the cases read to this file, outside the repository, as a JSON list that --file reads")
    args = parser.parse_args(argv)
    if args.save and inside_repo(args.save):
        parser.error(f"{args.save} is inside the repository, which is public. Pick a file outside {REPO}.")
    return args


def main(argv: list[str], path: Path = read_feedback.PROPERTIES) -> int:
    args = arguments(argv)
    if args.file:
        try:
            cases = from_file(args.file)
            outcomes = [scorable(case) for case in cases]
            scores = tallies(outcomes)
        except read_feedback.READ_ERRORS as error:
            print(f"Could not read the cases in {args.file}: {type(error).__name__}.", file=sys.stderr)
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
            cases = repair_cases.read(settings, USE, since).cases
            outcomes = [scorable(case) for case in cases]
            scores = tallies(outcomes)
        except read_feedback.READ_ERRORS as error:
            print(read_feedback.failure(error), file=sys.stderr)
            return 1
        source = f"sent since {since}"
    if args.save:
        try:
            save(args.save.expanduser(), cases)
        except OSError as error:
            print(f"Could not save the cases to {args.save}: {type(error).__name__}.", file=sys.stderr)
            return 1
    print(heading(outcomes, source))
    print(table(scores))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

"""Run the same sims cases on two checkouts of Otto, and say for each case whether the new one passes clearly more or less often.

    python tools/evals/ab.py --old ../otto-old --new . --cases ../otto-evals/cases --confirm-spend
    python tools/evals/ab.py --old ../otto-old --new . --cases ../otto-evals/cases --runs 5 --only lean_at_idle,p0420_first_scan --confirm-spend

Each run calls `./gradlew :androidApp:simulateCalls -Potto.confirmSpend -Potto.sims.dir=<cases> -Potto.sims.runs=1`
in each checkout, and swaps which checkout goes first on each run, as the gates' A/B does. Both checkouts must
have the `otto.sims.dir` property. After each Gradle run it reads every case's `passed` from
`build/sims/<case>-1.json`. A case below its pass threshold makes Gradle fail, so the exit code is not read. At
the end it prints each case's old and new pass counts, their difference, and the gates' two-proportion z, and exits
1 when the new checkout is clearly worse on any case. Every run bills the owner's Anthropic API key, or his Bedrock key
for a checkout from before 2026-12-23, so it stops unless --confirm-spend is given. Ask him first, with the cost in
tools/evals/README.md.
"""

from __future__ import annotations

import argparse
import json
import shutil
import subprocess
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "gates"))
import run_gates
import spend_approval

SIDES = ("old", "new")
RECORDS = Path("build") / "sims"
DEFAULT_RUNS = 3


class ABError(Exception):
    pass


def simulate(checkout: Path, cases: Path, only: list[str]) -> None:
    command = ["./gradlew", ":androidApp:simulateCalls", "-Potto.confirmSpend", f"-Potto.sims.dir={cases}", "-Potto.sims.runs=1"]
    if only:
        command.append(f"-Potto.sims.only={','.join(only)}")
    subprocess.run(command, cwd=checkout, check=False)


def passed(checkout: Path, names: list[str]) -> dict[str, bool]:
    found = {}
    for name in names:
        record = checkout / RECORDS / f"{name}-1.json"
        if not record.exists():
            raise ABError(f"{record} is missing, so the Gradle run in {checkout} stopped before it ran {name}")
        found[name] = json.loads(record.read_text())["passed"] is True
    return found


def one_run(checkout: Path, cases: Path, names: list[str], only: list[str], gradle) -> dict[str, bool]:
    shutil.rmtree(checkout / RECORDS, ignore_errors=True)
    gradle(checkout, cases, only)
    return passed(checkout, names)


def compare(passes: dict[str, dict[str, int]], runs: int) -> list[str]:
    worse = []
    for name in sorted(passes["old"]):
        old, new = passes["old"][name], passes["new"][name]
        z = run_gates.two_proportion_z(old, new, runs)
        print(f"{name}: old {old}/{runs}, new {new}/{runs}, difference {(new - old) / runs:+.0%}, z {z:+.2f}, {run_gates.verdict(z)}")
        if z <= -run_gates.Z_CLEAR:
            worse.append(name)
    return worse


def ab(checkouts: dict[str, Path], cases: Path, names: list[str], only: list[str], runs: int, gradle) -> list[str]:
    passes = {side: dict.fromkeys(names, 0) for side in SIDES}
    for run in range(1, runs + 1):
        for side in (SIDES if run % 2 else reversed(SIDES)):
            results = one_run(checkouts[side], cases, names, only, gradle)
            for name, ok in results.items():
                passes[side][name] += ok
            print(f"run {run}/{runs} {side}: {sum(results.values())} of {len(names)} cases passed")
    return compare(passes, runs)


def case_names(cases: Path, only: list[str]) -> list[str]:
    found = sorted(path.stem for path in cases.glob("*.json"))
    if not found:
        raise ABError(f"{cases} holds no case")
    unknown = sorted(set(only) - set(found))
    if unknown:
        raise ABError(f"no case named {', '.join(unknown)} in {cases}")
    return only or found


def arguments(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("--old", type=Path, required=True, help="the checkout of the build to compare against")
    parser.add_argument("--new", type=Path, required=True, help="the checkout of the build with the change")
    parser.add_argument("--cases", type=Path, required=True, help="the folder of sims cases, such as ../otto-evals/cases")
    parser.add_argument("--runs", type=int, default=DEFAULT_RUNS, help=f"runs of each case on each side (default {DEFAULT_RUNS})")
    parser.add_argument("--only", default="", help="case names separated by commas; every case when left out")
    spend_approval.add_flag(parser)
    args = parser.parse_args(argv)
    spend_approval.require(parser, args)
    if args.runs < 1:
        parser.error("--runs must be at least 1")
    for side in SIDES:
        if not (getattr(args, side) / "gradlew").is_file():
            parser.error(f"--{side} {getattr(args, side)} is not an Otto checkout, because it has no gradlew")
    if args.old.resolve() == args.new.resolve():
        parser.error("--old and --new are the same checkout")
    return args


def main(argv: list[str], gradle=simulate) -> int:
    args = arguments(argv)
    only = [name for name in args.only.split(",") if name]
    checkouts = {side: getattr(args, side).resolve() for side in SIDES}
    cases = args.cases.expanduser().resolve()
    try:
        names = case_names(cases, only)
        print(f"{len(names)} cases, {args.runs} runs on each of old {checkouts['old']} and new {checkouts['new']}")
        worse = ab(checkouts, cases, names, only, args.runs, gradle)
    except (ABError, OSError, ValueError, KeyError) as stopped:
        print(f"stopped: {stopped}")
        return 2
    print(f"ab: {len(names)} cases compared" + (f"; new clearly worse on: {', '.join(worse)}" if worse else "; new is clearly worse on none"))
    return 1 if worse else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

"""Self-test for ab.py: a fake Gradle that writes sims records into temporary checkouts, no network and no key.

    python tools/evals/ab_selftest.py
"""

from __future__ import annotations

import contextlib
import io
import json
import sys
import tempfile
from pathlib import Path

import ab

RUNS = 10
PASSES = {
    "old": {"steady": 5, "regressed": 10, "improved": 2},
    "new": {"steady": 5, "regressed": 3, "improved": 9},
}


class FakeGradle:
    def __init__(self, sides: dict[Path, str], passes: dict[str, dict[str, int]]):
        self.sides = sides
        self.passes = passes
        self.calls: list[tuple[str, Path, list[str]]] = []

    def __call__(self, checkout: Path, cases: Path, only: list[str]) -> None:
        side = self.sides[checkout]
        self.calls.append((side, cases, only))
        run = sum(1 for called, _, _ in self.calls if called == side)
        records = checkout / ab.RECORDS
        records.mkdir(parents=True, exist_ok=True)
        for name, count in self.passes[side].items():
            if not only or name in only:
                (records / f"{name}-1.json").write_text(json.dumps({"passed": run <= count, "failures": []}))


def checkout(folder: Path, name: str) -> Path:
    path = folder / name
    path.mkdir()
    (path / "gradlew").write_text("#!/bin/sh\n")
    return path


def run(argv: list[str], gradle) -> tuple[int, str]:
    out = io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(io.StringIO()):
        try:
            code = ab.main(argv, gradle)
        except SystemExit as stopped:
            code = stopped.code
    return code, out.getvalue()


def main() -> int:
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    with tempfile.TemporaryDirectory() as temporary:
        folder = Path(temporary).resolve()
        old, new = checkout(folder, "old"), checkout(folder, "new")
        cases = folder / "cases"
        cases.mkdir()
        for name in PASSES["old"]:
            (cases / f"{name}.json").write_text("{}")
            (cases / f"{name}.notes.md").write_text("notes")
        sides = {old: "old", new: "new"}
        base = ["--old", str(old), "--new", str(new), "--cases", str(cases), "--runs", str(RUNS)]

        gradle = FakeGradle(sides, PASSES)
        code, _ = run(base, gradle)
        check("refuses to start without --confirm-spend", code == 2 and gradle.calls == [])

        gradle = FakeGradle(sides, PASSES)
        code, out = run(base + ["--confirm-spend"], gradle)
        order = [side for side, _, _ in gradle.calls]
        check("swaps which side goes first on each run", order[:6] == ["old", "new", "new", "old", "old", "new"])
        check("runs each side once per run", order.count("old") == RUNS and order.count("new") == RUNS)
        check("passes the cases folder to Gradle", all(passed_cases == cases for _, passed_cases, _ in gradle.calls))
        check("reads only the json cases, not the notes", "3 cases" in out)
        check("says when new is clearly worse", "regressed: old 10/10, new 3/10, difference -70%, z -3.28, new worse" in out.splitlines())
        check("says when new is clearly better", any(line.startswith("improved:") and line.endswith("new better") for line in out.splitlines()))
        check("says when the gap is inside the noise", any(line.startswith("steady:") and line.endswith("no clear difference") for line in out.splitlines()))
        check("exits 1 when new is clearly worse on a case", code == 1 and "new clearly worse on: regressed" in out)

        gradle = FakeGradle(sides, PASSES)
        code, out = run(base + ["--confirm-spend", "--only", "steady,improved"], gradle)
        check("--only runs just those cases", all(only == ["steady", "improved"] for _, _, only in gradle.calls) and "2 cases" in out)
        check("exits 0 when new is clearly worse on none", code == 0 and "clearly worse on none" in out)

        code, out = run(base + ["--confirm-spend", "--only", "missing_case"], FakeGradle(sides, PASSES))
        check("an unknown --only case stops the run", code == 2 and "missing_case" in out)

        broken = {"old": PASSES["old"], "new": {}}
        stale = new / ab.RECORDS
        stale.mkdir(parents=True, exist_ok=True)
        for name in PASSES["old"]:
            (stale / f"{name}-1.json").write_text(json.dumps({"passed": True}))
        code, out = run(base + ["--confirm-spend"], FakeGradle(sides, broken))
        check("a side that wrote no record stops the run, even with old records left over", code == 2 and "is missing" in out)

        code, _ = run(["--old", str(old), "--new", str(old), "--cases", str(cases), "--confirm-spend"], FakeGradle(sides, PASSES))
        check("refuses the same checkout on both sides", code == 2)

        code, _ = run(["--old", str(cases), "--new", str(new), "--cases", str(cases), "--confirm-spend"], FakeGradle(sides, PASSES))
        check("refuses a folder with no gradlew", code == 2)

    for name in failures:
        print(f"FAIL: {name}")
    print("ab selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

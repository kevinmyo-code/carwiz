"""Print which call simulation journeys cover each feature, and fail when a feature has none.

    python tools/sims/coverage.py

A journey turn names the features it tests in `expect.covers`. The features are listed in
`tools/sims/features.json`, and the journeys are the files in `tools/sims/journeys`.
The script prints a Markdown table with one row per feature and one column per journey, where a cell
lists the turns that cover the feature. It exits with 1 when a feature has no journey or a turn
names a feature that the list lacks.
"""

from __future__ import annotations

import json
import sys
from pathlib import Path

SIMS = Path(__file__).resolve().parent


def features(sims: Path) -> dict[str, str]:
    return json.loads((sims / "features.json").read_text(encoding="utf-8"))["features"]


def journeys(sims: Path) -> dict[str, dict[str, list[int]]]:
    covered = {}
    for path in sorted((sims / "journeys").glob("*.json")):
        turns = json.loads(path.read_text(encoding="utf-8"))["turns"]
        by_feature: dict[str, list[int]] = {}
        for number, turn in enumerate(turns, start=1):
            for tag in turn.get("expect", {}).get("covers", []):
                by_feature.setdefault(tag, []).append(number)
        covered[path.stem] = by_feature
    return covered


def problems(known: dict[str, str], covered: dict[str, dict[str, list[int]]]) -> list[str]:
    found = [f"feature {tag} has no journey; cover it in a turn's expect.covers" for tag in known if not any(tag in turns for turns in covered.values())]
    for name, by_feature in covered.items():
        found += [f"journey {name} covers {tag}, which tools/sims/features.json lacks" for tag in by_feature if tag not in known]
    return found


def table(known: dict[str, str], covered: dict[str, dict[str, list[int]]]) -> str:
    names = list(covered)
    lines = ["| Feature | " + " | ".join(names) + " |", "| --- |" + " --- |" * len(names)]
    for tag in known:
        cells = [", ".join(str(turn) for turn in covered[name].get(tag, [])) for name in names]
        lines.append(f"| {tag} | " + " | ".join(cells) + " |")
    return "\n".join(lines)


def main() -> int:
    known = features(SIMS)
    covered = journeys(SIMS)
    print(table(known, covered))
    found = problems(known, covered)
    for problem in found:
        print(f"coverage: {problem}", file=sys.stderr)
    return 1 if found else 0


if __name__ == "__main__":
    sys.exit(main())

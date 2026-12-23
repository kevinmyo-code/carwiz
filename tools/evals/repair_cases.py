"""Read the clean repair cases that allow one use, from the backend's admin read route.

score.py and export_repairs.py share it. A case that changes while the pages are read shows on two of them, so only
its newest copy is kept.
"""

from __future__ import annotations

import sys
from dataclasses import dataclass
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "feedback"))
import read_feedback

ROUTE = "repair_cases"


@dataclass
class RepairCases:
    cases: list[dict]
    wordings: list[dict]
    without_permission: int


def newest_copies(cases: list[dict]) -> list[dict]:
    newest: dict[str, dict] = {}
    for case in cases:
        seen = newest.get(case["case_id"])
        if seen is None or case["last_sent_at"] >= seen["last_sent_at"]:
            newest[case["case_id"]] = case
    return list(newest.values())


def read(settings: dict[str, str], use: str, since: str) -> RepairCases:
    answers = list(read_feedback.answers(settings["OTTO_BACKEND_URL"], settings["FEEDBACK_READ_KEY"], ROUTE, since, use=use))
    cases = [case for answer in answers for case in answer["cases"]]
    return RepairCases(newest_copies(cases), answers[-1]["wordings"], answers[-1]["without_permission"])

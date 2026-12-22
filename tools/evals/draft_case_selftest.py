"""Self-test for draft_case.py: an invented upload in a temporary folder, no network.

    python tools/evals/draft_case_selftest.py

Every value in the upload below is invented. Never paste a real upload into this file, because the repository is public.
"""

from __future__ import annotations

import contextlib
import copy
import io
import json
import re
import sys
import tempfile
from pathlib import Path

import draft_case

SIM_SOURCES = draft_case.REPO / "androidApp/src/test/kotlin/app/otto/sims"
VIN = "1FAHP3F20CL123456"
PERSONAL = {
    "VIN": VIN,
    "phone number": "512-555-0199",
    "email": "dana.r@example.org",
    "street address": "4512 Oak Hollow Dr",
    "ZIP code": "78701",
    "name": "Dana",
    "install id": "inst-invented-77",
    "call id": "call-invented-99",
    "call date": "2026-12-10",
    "log line": "invented log line",
}
UPLOAD = {
    "id": 4242, "uploaded_at": "2026-12-10T18:00:00.000000Z", "install_id": PERSONAL["install id"], "call_id": PERSONAL["call id"],
    "started_at": "2026-12-10T17:50:00Z", "length_ms": 300_000, "app_version": "0.9.0", "platform": "android",
    "tools": ["read_codes", "read_live"], "turns_withheld": 0, "log_withheld": 0, "tool_answers_withheld": 1,
    "car": {"year": 2014, "make": "FORD", "model": "Focus", "engine_liters": 2.0, "fuel": "Gasoline", "codes": ["P0171"]},
    "turns": [
        {"who": "otto", "at_ms": 0, "text": "Hi, I'm Otto. What's going on?", "photo": False},
        {"who": "user", "at_ms": 2_000, "text": f"Hi, my name is Dana. My check engine light is on. The VIN is {VIN}.", "photo": False},
        {"who": "otto", "at_ms": 6_000, "text": "Your car stored P0171.", "photo": False},
        {"who": "user", "at_ms": 9_000, "text": "", "photo": True},
        {"who": "user", "at_ms": 15_000, "text": "Text me at 512-555-0199 or dana.r@example.org. I'm at 4512 Oak Hollow Dr, Austin TX 78701.", "photo": False},
        {"who": "user", "at_ms": 20_000, "text": "Dana again. What should I check at 88500 miles?", "photo": False},
    ],
    "log": [{"at_ms": 1, "line": PERSONAL["log line"]}],
    "tool_answers": [
        {"at_ms": 1_000, "tool": "check_adapter", "answer": "The adapter is connected."},
        {"at_ms": 3_000, "tool": "read_codes", "answer": f"Stored P0171 on the 2014 FORD Focus, VIN {VIN}."},
        {"at_ms": 3_500, "tool": "read_live", "answer": "Short trim bank 1 +12%, long trim bank 1 +9% at 2026-12-10T17:50:30Z."},
        {"at_ms": 3_600, "tool": "read_codes", "answer": "Stored P0171."},
        {"at_ms": 10_000, "tool": "look_at_photo", "answer": "The photo shows the engine bay."},
    ],
}


def allowed_keys() -> dict[str, set[str]]:
    source = "\n".join(file.read_text() for file in sorted(SIM_SOURCES.glob("*.kt")))
    return {name: set(re.findall(r'"(\w+)"', body)) for name, body in
            re.findall(r"private val (\w+Keys) = setOf\(([^)]*)\)", source)}


def unknown_keys(scenario: dict, allowed: dict[str, set[str]]) -> list[str]:
    parts = [(scenario, "scenarioKeys"), (scenario["garage"], "garageKeys"), (scenario["car"], "carKeys")]
    parts += [(turn, "turnKeys") for turn in scenario["turns"]]
    parts += [(turn["expect"], "expectKeys") for turn in scenario["turns"] if "expect" in turn]
    return [key for part, keys in parts for key in part if key not in allowed[keys]]


def draft(folder: Path, upload: dict, *extra: str, out: Path | None = None) -> tuple[int, str]:
    source = folder / "upload.json"
    source.write_text(json.dumps(upload))
    err = io.StringIO()
    with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(err):
        try:
            code = draft_case.main([str(source), "--out", str(out or folder / "drafts"), *extra])
        except SystemExit as stopped:
            code = stopped.code
    return code, err.getvalue()


def drafted(folder: Path, name: str) -> tuple[dict, str]:
    return json.loads((folder / "drafts" / f"{name}.json").read_text()), (folder / "drafts" / f"{name}.notes.md").read_text()


def main() -> int:
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    allowed = allowed_keys()
    check("reads the allowed key sets from the simulator sources", {"scenarioKeys", "garageKeys", "carKeys", "turnKeys", "expectKeys"} <= allowed.keys())

    with tempfile.TemporaryDirectory() as temporary:
        folder = Path(temporary)
        code, _ = draft(folder, UPLOAD, "--name", "lean_at_idle")
        check("drafts the invented upload", code == 0)
        scenario, notes = drafted(folder, "lean_at_idle")
        written = json.dumps(scenario) + notes
        for what, value in PERSONAL.items():
            check(f"the {what} is gone from the draft and the notes", value not in written)
        check("the upload id is gone", "4242" not in written)
        check("the stand-in VIN replaces the spoken one", draft_case.STAND_IN_VIN in scenario["turns"][0]["user"])
        check("the stand-in name replaces each mention of the introduced name",
              scenario["turns"][0]["user"].startswith("Hi, my name is Sam.") and scenario["turns"][2]["user"].startswith("Sam again."))
        check("the mileage stays", "88500 miles" in scenario["turns"][2]["user"])
        check("the garage holds the car", scenario["garage"] == {"name": "2014 FORD Focus", "make": "FORD", "model": "Focus",
                                                                  "year": 2014, "engine_liters": 2.0, "fuel": "gasoline"})
        check("the simulated car stores the upload's codes", scenario["car"] == {"vin": draft_case.STAND_IN_VIN, "stored": ["P0171"]})
        check("a scanned car is connected", scenario["adapter"] == "connected")
        check("the photo turn is left out", len(scenario["turns"]) == 3)
        check("the notes say the photo turn is left out", "### A photo after turn 1, which the draft leaves out" in notes)
        check("the notes number turns as the draft does", "### Turn 3: \"Sam again." in notes and "- [ ] Turn 3: add" in notes)
        check("a turn expects each tool that answered before the next user turn, once each",
              scenario["turns"][0].get("expect") == {"tool_called": ["read_codes", "read_live"]})
        check("tools after a photo turn are not expected of the turn before it", "look_at_photo" not in json.dumps(scenario))
        check("a turn with no tool answer has no expect", "expect" not in scenario["turns"][1])
        check("the notes list each tool answer, rewritten", "`read_live`: Short trim bank 1 +12%" in notes and "the date" in notes)
        check("the notes list answers before the first user turn", "Before the first user turn" in notes and "check_adapter" in notes)
        check("the notes say the server withheld a tool answer", "withheld 1 tool answers" in notes)
        check("the about says the draft is from a real call", scenario["about"].startswith("Draft from a real call"))
        check("every key is one that the simulator accepts", unknown_keys(scenario, allowed) == [])
        check("the name matches the file", scenario["name"] == "lean_at_idle")

        code, err = draft(folder, UPLOAD, "--name", "lean_at_idle")
        check("refuses to overwrite a draft", code == 2 and "already in" in err)

        never_scanned = copy.deepcopy(UPLOAD)
        never_scanned["car"]["codes"] = None
        code, _ = draft(folder, never_scanned, "--name", "never_scanned")
        scenario, notes = drafted(folder, "never_scanned") if code == 0 else ({}, "")
        check("a car never scanned has the adapter plugged in and no stored codes",
              scenario.get("adapter") == "plugged_in" and scenario["car"]["stored"] == [] and "never scanned" in notes)

        no_car = copy.deepcopy(UPLOAD)
        no_car["car"] = None
        code, err = draft(folder, no_car, "--name", "no_car")
        check("an upload with no car is refused", code == 2 and "no car" in err)

        odd_code = copy.deepcopy(UPLOAD)
        odd_code["car"]["codes"] = ["P0171", "oops"]
        code, err = draft(folder, odd_code, "--name", "odd_code")
        check("a code that is not a trouble code is refused", code == 2 and "oops" in err)

        code, _ = draft(folder, UPLOAD)
        check("the default name comes from the car and its first code",
              code == 0 and (folder / "drafts" / "draft_ford_focus_p0171.json").exists())

        code, _ = draft(folder, UPLOAD, "--name", "Bad-Name")
        check("a name that cannot be a scenario name is refused", code == 2)

        in_repo = draft_case.REPO / "build" / "evals-selftest-drafts"
        code, _ = draft(folder, UPLOAD, "--name", "in_repo", out=in_repo)
        check("refuses a folder inside the repository", code == 2 and not in_repo.exists())

    for name in failures:
        print(f"FAIL: {name}")
    print("draft_case selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

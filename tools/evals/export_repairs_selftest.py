"""Self-test for export_repairs.py: the shared invented answer, a fake backend on localhost, no network.

    python tools/evals/export_repairs_selftest.py

repair_cases_answer.json holds invented cases. A backend test compares it with what GET /repair_cases really answers.
Never paste a real case into it, because the repository is public.
"""

from __future__ import annotations

import contextlib
import copy
import csv
import io
import json
import re
import stat
import sys
import tempfile
import threading
from datetime import datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

import export_repairs
from reading_units import LIVE_PID, UNITS, reading_units

ANSWER = json.loads((Path(__file__).resolve().parent / "repair_cases_answer.json").read_text(encoding="utf-8"))
KEY = "fake-admin-key-for-the-export-self-test"
NAMES = ["README.md", "fields.csv", "readings.csv", "repairs.csv"]
NEXT = {"since": "2026-12-22T19:00:00.000000Z", "after_id": 2}
UNKNOWN_USE = "use must be one of learn_repairs"
FULL, WITHOUT_EVIDENCE, SYMPTOM, WAITING = ("00000000-0000-4000-8000-00000000000" + number for number in "1234")


class Backend(BaseHTTPRequestHandler):
    pages: list = []
    seen: list = []

    def do_GET(self):
        url = urlparse(self.path)
        asked = parse_qs(url.query)
        Backend.seen.append(asked)
        if self.headers.get("X-Otto-Admin-Key") != KEY or url.path != "/repair_cases":
            return self.answer(404, {})
        if asked.get("use") != ["learn_repairs"]:
            return self.answer(400, {"error": UNKNOWN_USE})
        page = Backend.pages[1 if "after_id" in asked else 0]
        self.answer(500, {}) if page is None else self.answer(200, page)

    def answer(self, status, body):
        self.send_response(status)
        self.end_headers()
        self.wfile.write(json.dumps(body).encode())

    def log_message(self, *args):
        pass


def run(argv: list[str], properties: Path) -> tuple[int, str, str]:
    out, err = io.StringIO(), io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
        try:
            code = export_repairs.main(argv, properties)
        except SystemExit as stopped:
            code = stopped.code
    return code, out.getvalue(), err.getvalue()


def table(path: Path) -> list[dict]:
    with path.open(encoding="utf-8-sig", newline="") as file:
        return list(csv.DictReader(file))


def names_in(folder: Path) -> list[str]:
    return sorted(path.name for path in folder.iterdir())


def contents(folder: Path) -> dict[str, bytes]:
    return {path.name: path.read_bytes() for path in folder.iterdir() if path.is_file()}


def mode(path: Path) -> int:
    return stat.S_IMODE(path.stat().st_mode)


def answer_with(cases: list[dict], following: dict | None = None) -> dict:
    return ANSWER | {"cases": cases, "next": following}


def changed(case: dict, **fields: object) -> dict:
    return copy.deepcopy(case) | fields


def main() -> int:
    server = HTTPServer(("127.0.0.1", 0), Backend)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    source = LIVE_PID.read_text(encoding="utf-8")
    entries = re.findall(r"^    ([A-Z]\w+)\(", source.split("\n    ;\n")[0], re.MULTILINE)
    live_units = re.findall(r"^    ([A-Z]\w+)\(", LIVE_PID.with_name("LiveUnit.kt").read_text(encoding="utf-8").split("\n    ;\n")[0], re.MULTILINE)
    check("every reading of the app has its unit", len(entries) > 30 and list(reading_units()) == entries)
    check("every unit of the app is mapped, and no other", len(live_units) > 5 and sorted(live_units) == sorted(UNITS))

    with tempfile.TemporaryDirectory() as temporary:
        root = Path(temporary)
        good = root / "good.properties"
        good.write_text(f"OTTO_BACKEND_URL=http://127.0.0.1:{server.server_port}\nFEEDBACK_READ_KEY={KEY}\n")
        folder = root / "repairs"
        everything = ["--out", str(folder)]

        Backend.pages = [ANSWER]
        code, out, err = run(everything, good)
        check("the export succeeds and warns of nothing", code == 0 and err == "")
        check("it writes the four files and no other", names_in(folder) == NAMES)
        check("only the owner can open the folder and the files", mode(folder) == 0o700 and {mode(path) for path in folder.iterdir()} == {0o600})
        check("it prints counts and the folder", "4 cases that allow learn_repairs, with 5 readings. 1 left out" in out and str(folder) in out)
        check("it prints no case and no key", not any(told in out + err for told in (KEY, "330i", "P0301", "ignition_coil", FULL)))
        check("it reads every case that the backend keeps", Backend.seen[0]["since"][0] < min(wording["from"] for wording in ANSWER["wordings"]))

        repairs = {row["case_id"]: row for row in table(folder / "repairs.csv")}
        full = repairs[FULL]
        check("one row for each case", list(repairs) == [FULL, WITHOUT_EVIDENCE, SYMPTOM, WAITING])
        check("a full case fills its columns", [full[name] for name in (
            "first_sent_under", "last_sent_under", "allowed_uses", "year", "make", "model_key", "engine_liters", "miles", "codes", "guess_1", "guess_2", "guess_3", "repair", "grade",
            "cost_cents", "before_stored", "before_freeze_frame_code", "before_outside_c", "before_pressure_kpa", "after_permanent", "codes_dropped",
        )] == ["3", "3", "score_by_code score_by_car learn_repairs", "2006", "BMW", "330I", "3.0", "145000", "P0301", "ignition_coil", "spark_plugs", "", "ignition_coil", "gold",
               "18500", "P0301", "P0301", "-4.0", "99.0", "P0301", "1"])
        check("codes that were read and empty are not blank", [full["codes_back"], full["before_pending"], full["after_stored"]] == ["none"] * 3)
        check("a case names the version that guessed only when it allows check_guesses", [(row["guess_version"], "check_guesses" in row["allowed_uses"]) for row in (full, repairs[WAITING])] == [("", False), ("0.8.0", True)])
        check("codes that were not read are blank", full["before_permanent"] == "" and repairs[WITHOUT_EVIDENCE]["codes_back"] == "" and repairs[WITHOUT_EVIDENCE]["before_stored"] == "")
        check("a case with a symptom has no codes, five guesses, and no car", [repairs[SYMPTOM][name] for name in ("codes", "symptom", "guess_5", "make", "days_to_result")] == ["none", "leak", "drain_plug", "", "0"])
        check("a case that waits has no repair", [repairs[WAITING][name] for name in ("result", "repair", "proof", "grade", "days_to_result")] == ["open", "", "", "", ""])

        rows = [list(row.values())[1:] for row in table(folder / "readings.csv")]
        check("one row for each reading, with its unit", rows == [
            ["before", "freeze_frame", "CoolantTemperature", "°C", "88.0", "", "", "", ""],
            ["before", "freeze_frame", "EngineSpeed", "rpm", "780.0", "", "", "", ""],
            ["before", "drive", "CoolantTemperature", "°C", "", "71.0", "90.0", "97.0", "212"],
            ["before", "drive", "LongTermFuelTrimBank1", "%", "", "-3.1", "1.6", "4.7", "212"],
            ["after", "drive", "CoolantTemperature", "°C", "", "80.0", "91.0", "96.0", "340"],
        ])
        check("each csv file starts with a byte order mark", all((folder / name).read_bytes().startswith(b"\xef\xbb\xbf") for name in NAMES[1:]))

        fields = table(folder / "fields.csv")
        headers = [(name, column) for name in ("repairs.csv", "readings.csv") for column in csv.DictReader((folder / name).open(encoding="utf-8-sig")).fieldnames]
        check("fields.csv lists every column of both files, in their order", [(row["file"], row["name"]) for row in fields] == headers)
        check("fields.csv explains every column", all(row["type"] and row["meaning"] and row["blank"] for row in fields))

        card = (folder / "README.md").read_text(encoding="utf-8")
        week_later = f"{datetime.now(timezone.utc) + timedelta(days=7):%Y-%m-%d}"
        check("the card names the use, the counts, and the day to delete it by", all(said in card for said in ("`learn_repairs`, which are in these files: 4", "do not allow it: 1", f"by {week_later}")))
        check("the card counts each grade", all(f"| `{grade}` | {number} |" in card for grade, number in {"gold": 1, "silver": 1, "bronze": 1, "set_aside": 0}.items()) and "wait for a result: 1." in card)
        check("the card holds each wording with its time", all(wording["text"] in card and wording["from"] in card for wording in ANSWER["wordings"]))
        check("the card says how it grades a case that was sent without a grade", "sent no grade" in card)
        check("the card says its limits", all(said in card for said in ("one car", "currency", "5,000", "one person", "Claude")))

        first, second, *others = ANSWER["cases"]
        Backend.seen.clear()
        moved = changed(first, repair="spark_plugs", last_sent_at="2026-12-22T22:00:00Z")
        Backend.pages = [answer_with([first, second], NEXT), answer_with([*others, moved])]
        code, out, err = run(everything, good)
        repairs = {row["case_id"]: row for row in table(folder / "repairs.csv")}
        check("a case that shows on two pages is one row, with its newest copy", code == 0 and len(repairs) == 4 and repairs[FULL]["repair"] == "spark_plugs")
        check("each page is asked for the same use", [asked["use"] for asked in Backend.seen] == [["learn_repairs"]] * 2 and Backend.seen[1]["after_id"] == ["2"])

        Backend.pages = [answer_with([second])]
        run(everything, good)
        check("a case that was deleted is gone after the next run", all(FULL.encode() not in content for content in contents(folder).values()) and len(table(folder / "readings.csv")) == 0)

        planted = changed(first, app_version="-1+1", car=first["car"] | {"make": "+TAB", "model": '=HYPERLINK("http://x")'}, before=first["before"] | {"readings": {"Mystery": {"low": -2, "middle": 0, "high": 1, "samples": 3}}})
        Backend.pages = [answer_with([planted, changed(second, app_version="\tcmd"), changed(others[0], app_version="@SUM(A1)"), changed(others[1], app_version='a,"b"\nc')])]
        code, out, err = run(everything, good)
        repairs = [row for row in table(folder / "repairs.csv")]
        check("a text that a spreadsheet would run gets an apostrophe", [repairs[0]["model"], repairs[0]["make"], *[row["app_version"] for row in repairs]] == ["'=HYPERLINK(\"http://x\")", "'+TAB", "'-1+1", "'\tcmd", "'@SUM(A1)", 'a,"b"\nc'])
        check("a negative number stays a number", repairs[0]["before_outside_c"] == "-4.0")
        mystery = [row for row in table(folder / "readings.csv") if row["reading"] == "Mystery"]
        check("a reading that the app's table does not list has a blank unit and one line of warning", code == 0 and [row["unit"] for row in mystery] == [""] and err.count("\n") == 1 and "Mystery" in err)

        kept = contents(folder)
        Backend.pages = [answer_with([first], NEXT), None]
        code, out, err = run(everything, good)
        check("a read that fails half way leaves the old files whole", code == 1 and "500" in err and contents(folder) == kept and names_in(folder) == NAMES)
        renamed = {name: held for name, held in first["before"].items() if name != "readings"} | {"drive": first["before"]["readings"]}
        for shape, odd in {"no guesses": {"guesses": None}, "a guess with no column": {"guesses": list("abcdef")}, "readings under a new name": {"before": renamed}}.items():
            Backend.pages = [answer_with([first | odd])]
            code, out, err = run(everything, good)
            check(f"a case with {shape} fails and leaves the old files whole", code == 1 and contents(folder) == kept and names_in(folder) == NAMES)
        Backend.pages = [ANSWER]
        blocker = folder / "README.md.part"
        blocker.mkdir()
        code, out, err = run(everything, good)
        blocker.rmdir()
        check("a write that fails half way leaves the old files whole, and no part of the new ones", code == 1 and "Could not write" in err and contents(folder) == kept and names_in(folder) == NAMES)
        (folder / "repairs.csv.part").write_text("left by a run that was stopped")
        code, out, err = run(everything, good)
        check("a part that a stopped run left is gone after the next run", code == 0 and names_in(folder) == NAMES and mode(folder / "repairs.csv") == 0o600)

        Backend.pages = [answer_with([])]
        code, out, err = run(["--out", str(root / "empty")], good)
        check("no cases still makes the four files, with only their headers", code == 0 and names_in(root / "empty") == NAMES and table(root / "empty" / "repairs.csv") == [] and b"case_id" in (root / "empty" / "readings.csv").read_bytes())

        inside = Path(__file__).resolve().parent / "repairs"
        code, out, err = run(["--out", str(inside)], good)
        check("a folder inside the public repository is refused", code == 2 and "public" in err and not inside.exists())
        code, out, err = run(["--use", "sell", "--out", str(root / "none")], good)
        check("an unknown use fails with the known ones and writes nothing", code == 1 and UNKNOWN_USE in err and not (root / "none").exists())
        wrong = root / "wrong.properties"
        wrong.write_text(good.read_text().replace(KEY, "not-the-key"))
        code, out, err = run(everything, wrong)
        check("a 404 names a wrong key and an older server", code == 1 and "key is wrong" in err and "next deploy" in err and "not-the-key" not in out + err)
        code, out, err = run(everything, root / "absent.properties")
        check("missing settings fail before any request", code == 2 and "FEEDBACK_READ_KEY" in err)

    server.shutdown()
    for name in failures:
        print(f"FAIL: {name}")
    print("export_repairs selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

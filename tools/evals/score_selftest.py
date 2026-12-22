"""Self-test for score.py: invented outcomes, a fake backend on localhost, no network.

    python tools/evals/score_selftest.py

Every case below is invented. Never paste a real case into this file, because the repository is public.
"""

from __future__ import annotations

import contextlib
import io
import json
import sys
import tempfile
import threading
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
from urllib.parse import parse_qs, urlparse

import score

CASES = json.loads((Path(__file__).resolve().parent / "score_cases.json").read_text(encoding="utf-8"))
KEY = "fake-admin-key-for-the-score-self-test"


def outcome(codes: list[str], ranked: list[str], fixed: str | None, result: str = "confirmed", symptom: str | None = None, proof: str | None = "scan", **graded: str) -> dict:
    return {"codes": codes, "symptom": symptom, "ranked": ranked, "fixed": fixed, "result": result, "proof": proof, **graded, "car": {"year": 2014, "make": "Toyota"}}


OUTCOMES = [
    outcome(["P0171"], ["vacuum_leak", "maf_sensor", "front_oxygen_sensor"], "vacuum_leak"),
    outcome(["P0171", "P0174"], ["vacuum_leak", "maf_sensor", "front_oxygen_sensor"], "maf_sensor"),
    outcome(["P0172"], ["fuel_injector", "fuel_pressure", "front_oxygen_sensor", "purge_valve"], "purge_valve"),
    outcome(["P0171"], ["vacuum_leak"], "vacuum_leak", result="failed"),
    outcome(["P0301", "P0171"], ["spark_plugs", "ignition_coil", "vacuum_leak"], "ignition_coil"),
    outcome(["P0420"], ["catalyst", "rear_oxygen_sensor"], "catalyst"),
    outcome([], ["valve_cover_gasket"], "valve_cover_gasket", symptom="leak", proof="driver", grade="silver"),
    outcome([], ["valve_cover_gasket"], None, result="open", symptom="leak", proof=None),
    outcome(["P0420"], ["catalyst"], "catalyst", result="fixed", proof=None),
    outcome([], ["water_pump"], "water_pump", symptom="leak", proof="driver"),
    outcome(["P0420"], ["catalyst"], "catalyst", result="failed", proof="driver", grade="bronze"),
    outcome(["P0301"], ["ignition_coil"], "ignition_coil", grade="set_aside"),
]



def clean(number: int, scored: dict) -> dict:
    case = {field: value for field, value in scored.items() if field not in ("ranked", "fixed")}
    return {"case_id": f"case-{number}", "last_sent_at": "2026-12-23T09:00:00Z", **case, "grade": score.earned_grade(scored), "guesses": scored["ranked"], "repair": scored["fixed"]}


CLEAN = [clean(number, scored) for number, scored in enumerate(OUTCOMES)]
SENT_AGAIN = CLEAN[0] | {"last_sent_at": "2026-12-24T09:00:00Z"}
BEFORE_IT_WAS_SENT_AGAIN = CLEAN[0] | {"repair": "maf_sensor"}
NEXT = {"since": "2026-12-23T09:00:00.000000Z", "after_id": 3}

EXPECTED = """problem  first guess    top three
P01         1/5  20%     3/4  75%
P03         0/1   0%     1/1 100%
P04         1/1 100%     1/1 100%
leak        1/1 100%     1/1 100%
all         3/7  43%     5/6  83%"""


class Backend(BaseHTTPRequestHandler):
    seen: list = []

    def do_GET(self):
        url = urlparse(self.path)
        Backend.seen.append((url.path, parse_qs(url.query)))
        asked = parse_qs(url.query)
        refused = self.headers.get("X-Otto-Admin-Key") != KEY or url.path != "/repair_cases"
        if refused or asked.get("use") != ["score_by_code"]:
            self.send_response(404 if refused else 400)
            self.end_headers()
            return
        page = {"cases": [BEFORE_IT_WAS_SENT_AGAIN, *CLEAN[1:3]], "next": NEXT} if "after_id" not in asked else {"cases": [*CLEAN[3:], SENT_AGAIN], "next": None}
        body = {"use": "score_by_code", "wordings": [], "without_permission": 4, **page}
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps(body).encode())

    def log_message(self, *args):
        pass


def run(argv: list[str], properties: Path) -> tuple[int, str]:
    out, err = io.StringIO(), io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
        try:
            code = score.main(argv, properties)
        except SystemExit as stopped:
            code = stopped.code
    return code, out.getvalue() + err.getvalue()


def main() -> int:
    server = HTTPServer(("127.0.0.1", 0), Backend)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    for case in CASES:
        verdicts = (score.first_guess_verdict(case), score.top_three_verdict(case))
        check(f"{case['name']}: {verdicts}", verdicts == (case["first_guess"], case["top_three"]))
    check("each problem and all show right over decided, without the open and fixed cases", score.table(score.tallies(OUTCOMES)) == EXPECTED)
    check("a case with two codes of one family counts once in it", score.tallies(OUTCOMES[1:2])["P01"].first_guess.decided == 1)
    check("a problem with nothing decided shows no rate", "0/0    -" in score.table(score.tallies(OUTCOMES[3:4])))
    check("a case with no readable code and no symptom counts under unknown", "unknown" in score.tallies([outcome([], ["other"], "gas_cap")]))
    check("no outcomes still prints the all row", score.table(score.tallies([])).splitlines()[1].split() == ["all", "0/0", "-", "0/0", "-"])

    with tempfile.TemporaryDirectory() as temporary:
        folder = Path(temporary)
        saved = folder / "outcomes.json"
        saved.write_text(json.dumps(OUTCOMES))
        code, printed = run(["--file", str(saved)], folder / "absent.properties")
        check("a file that an older --save wrote is scored with no settings and no request", code == 0 and EXPECTED in printed and not Backend.seen)
        check("the heading says how many results it scored, and how many it left out by grade", "over 7 gold and silver results" in printed and "Left out: 2 bronze, 1 set aside, 2 open or fixed." in printed)

        page = folder / "page.json"
        for answer in ({"cases": CLEAN, "next": None}, {"outcomes": OUTCOMES, "next": None}):
            page.write_text(json.dumps(answer))
            code, printed = run(["--file", str(page)], folder / "absent.properties")
            check(f"a saved answer with {list(answer)[0]} is scored too", code == 0 and EXPECTED in printed)

        broken = folder / "broken.json"
        broken.write_text("[{\"codes\": [\"P0171\"]}]")
        code, printed = run(["--file", str(broken)], folder / "absent.properties")
        check("a case missing a field fails and names the file", code == 1 and str(broken) in printed)

        good = folder / "good.properties"
        good.write_text(f"OTTO_BACKEND_URL=http://127.0.0.1:{server.server_port}\nFEEDBACK_READ_KEY={KEY}\n")
        code, printed = run(["--since", "2026-12-01T00:00:00Z"], good)
        check("reads every page from the backend and scores each case once, by its newest copy", code == 0 and EXPECTED in printed)
        check("asks each page for the same use, and the next from where the last ended",
              Backend.seen == [("/repair_cases", {"use": ["score_by_code"], "since": ["2026-12-01T00:00:00Z"]}),
                               ("/repair_cases", {"use": ["score_by_code"], "since": [NEXT["since"]], "after_id": ["3"]})])
        check("never prints the key", KEY not in printed)

        kept = folder / "kept.json"
        code, printed = run(["--save", str(kept)], good)
        check("--save writes the cases read as a JSON list", code == 0 and json.loads(kept.read_text()) == [SENT_AGAIN, *CLEAN[1:]])
        code, printed = run(["--file", str(kept)], folder / "absent.properties")
        check("--file reads back what --save wrote", code == 0 and EXPECTED in printed)
        code, printed = run(["--save", str(folder / "absent" / "kept.json")], good)
        check("a save that fails says so", code == 1 and "Could not save" in printed)
        inside = Path(__file__).resolve().parent / "kept.json"
        code, printed = run(["--save", str(inside)], good)
        check("--save refuses a file inside the public repository", code == 2 and "public" in printed and not inside.exists())

        wrong = folder / "wrong.properties"
        wrong.write_text(f"OTTO_BACKEND_URL=http://127.0.0.1:{server.server_port}\nFEEDBACK_READ_KEY=not-the-key\n")
        code, printed = run([], wrong)
        check("a refused key fails and says why, without the key", code == 1 and "404" in printed and "not-the-key" not in printed)
        check("a 404 also names a server that does not have the route yet", "next deploy" in printed)

        code, printed = run([], folder / "absent.properties")
        check("missing settings fail before any request", code == 2 and "FEEDBACK_READ_KEY" in printed)

    server.shutdown()
    for name in failures:
        print(f"FAIL: {name}")
    print("score selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

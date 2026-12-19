"""Self-test for score.py: invented outcomes, a fake backend on localhost, no network.

    python tools/evals/score_selftest.py

Every outcome below is invented. Never paste a real outcome into this file, because the repository is public.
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

KEY = "fake-admin-key-for-the-score-self-test"


def outcome(codes: list[str], ranked: list[str], fixed: str, result: str = "confirmed") -> dict:
    return {"codes": codes, "ranked": ranked, "fixed": fixed, "result": result, "car": {"year": 2014, "make": "Toyota"}, "days_to_result": 15}


OUTCOMES = [
    outcome(["P0171"], ["vacuum_leak", "maf_sensor", "front_oxygen_sensor"], "vacuum_leak"),
    outcome(["P0171", "P0174"], ["vacuum_leak", "maf_sensor", "front_oxygen_sensor"], "maf_sensor"),
    outcome(["P0172"], ["fuel_injector", "fuel_pressure", "front_oxygen_sensor", "purge_valve"], "purge_valve"),
    outcome(["P0171"], ["vacuum_leak"], "vacuum_leak", result="failed"),
    outcome(["P0301", "P0171"], ["spark_plugs", "ignition_coil", "vacuum_leak"], "ignition_coil"),
    outcome(["P0420"], ["catalyst", "rear_oxygen_sensor"], "catalyst"),
]

EXPECTED = """family  confirmed       top-1       top-3  failed
P01             4    1/4  25%    3/4  75%       1
P03             1    0/1   0%    1/1 100%       0
P04             1    1/1 100%    1/1 100%       0
all             5    2/5  40%    4/5  80%       1"""


class Backend(BaseHTTPRequestHandler):
    seen: list = []

    def do_GET(self):
        url = urlparse(self.path)
        Backend.seen.append((url.path, parse_qs(url.query)))
        if self.headers.get("X-Otto-Admin-Key") != KEY or url.path != "/diagnosis_outcomes":
            self.send_response(404)
            self.end_headers()
            return
        after = parse_qs(url.query).get("after_id")
        body = ({"outcomes": OUTCOMES[:3], "next": {"since": "2026-12-02T09:00:00.000000Z", "after_id": 3}} if not after
                else {"outcomes": OUTCOMES[3:], "next": None})
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(json.dumps(body).encode())

    def log_message(self, *args):
        pass


def run(argv: list[str], properties: Path) -> tuple[int, str]:
    out, err = io.StringIO(), io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
        code = score.main(argv, properties)
    return code, out.getvalue() + err.getvalue()


def main() -> int:
    server = HTTPServer(("127.0.0.1", 0), Backend)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    failures = []

    def check(name, ok):
        if not ok:
            failures.append(name)

    check("a hit counts the first guess for top-1 and the first three for top-3, by family, with failed fixes apart",
          score.table(score.tallies(OUTCOMES)) == EXPECTED)
    check("an outcome with two codes of one family counts once in it", score.tallies(OUTCOMES[1:2])["P01"].confirmed == 1)
    check("a family with only failed fixes shows no rate", "0/0  -" in score.table(score.tallies(OUTCOMES[3:4])))
    check("no outcomes still prints the all row", score.table(score.tallies([])).splitlines()[1].split() == ["all", "0", "0/0", "-", "0/0", "-", "0"])

    with tempfile.TemporaryDirectory() as temporary:
        folder = Path(temporary)
        saved = folder / "outcomes.json"
        saved.write_text(json.dumps(OUTCOMES))
        code, printed = run(["--file", str(saved)], folder / "absent.properties")
        check("a file of outcomes is scored with no settings and no request", code == 0 and EXPECTED in printed and not Backend.seen)
        check("the heading says how many outcomes it scored", "over 6 outcomes" in printed)

        page = folder / "page.json"
        page.write_text(json.dumps({"outcomes": OUTCOMES, "next": None}))
        code, printed = run(["--file", str(page)], folder / "absent.properties")
        check("a saved answer of the outcomes route is scored too", code == 0 and EXPECTED in printed)

        broken = folder / "broken.json"
        broken.write_text("[{\"codes\": [\"P0171\"]}]")
        code, printed = run(["--file", str(broken)], folder / "absent.properties")
        check("an outcome missing a field fails and names the file", code == 1 and str(broken) in printed)

        good = folder / "good.properties"
        good.write_text(f"OTTO_BACKEND_URL=http://127.0.0.1:{server.server_port}\nFEEDBACK_READ_KEY={KEY}\n")
        code, printed = run(["--since", "2026-12-01T00:00:00Z"], good)
        check("reads every page from the backend and scores them all", code == 0 and EXPECTED in printed)
        check("asks for the next page from where the last ended",
              ("/diagnosis_outcomes", {"since": ["2026-12-02T09:00:00.000000Z"], "after_id": ["3"]}) in Backend.seen)
        check("never prints the key", KEY not in printed)

        wrong = folder / "wrong.properties"
        wrong.write_text(f"OTTO_BACKEND_URL=http://127.0.0.1:{server.server_port}\nFEEDBACK_READ_KEY=not-the-key\n")
        code, printed = run([], wrong)
        check("a refused key fails and says why, without the key", code == 1 and "404" in printed and "not-the-key" not in printed)

        code, printed = run([], folder / "absent.properties")
        check("missing settings fail before any request", code == 2 and "FEEDBACK_READ_KEY" in printed)

    server.shutdown()
    for name in failures:
        print(f"FAIL: {name}")
    print("score selftest: " + ("ok" if not failures else f"{len(failures)} failed"))
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

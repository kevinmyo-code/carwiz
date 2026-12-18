"""Self-test for run_distils.py: a fake Gemini on localhost, no network, a temporary dump and local.properties.

    python tools/gates/run_distils_selftest.py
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

import run_distils

KEY = "fake-key-for-the-distils-self-test"
PATH = "/v1beta/models/gemini-3.5-flash-lite:streamGenerateContent?alt=sse"
USAGE = {"promptTokenCount": 100_000, "candidatesTokenCount": 0}
ANSWERS = {
    "I do my own brakes.": {"note": "Brakes squeal.", "changes": [{"action": "learn", "kind": "issue", "text": "Brakes squeal."}],
                            "profile": {"hands_on": "does_repairs", "tools": None}},
    "How do I change oil?": {"note": "Asked how to change oil.", "changes": [], "profile": {"hands_on": "does_basics"}},
    "I had chemo.": {"note": "Clunk over bumps.", "changes": [{"action": "learn", "kind": "user", "text": "The user had chemo."}]},
    "Nice weather.": {"note": "Small talk.", "changes": [{"action": "learn", "kind": "user", "text": "Likes sun."}]},
    "Garbled.": "not json at all",
}


class Gemini(BaseHTTPRequestHandler):
    seen: list = []

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        Gemini.seen.append((self.path, self.headers.get("x-goog-api-key"), body))
        answer = ANSWERS[body["contents"][-1]["parts"][0]["text"]]
        text = answer if isinstance(answer, str) else json.dumps(answer)
        self.send_response(200)
        self.send_header("Content-Type", "text/event-stream")
        self.end_headers()
        for i, chunk in enumerate((text[: len(text) // 2], text[len(text) // 2:])):
            event = {"candidates": [{"content": {"role": "model", "parts": [{"text": chunk}]}}]}
            if i == 1:
                event["usageMetadata"] = USAGE
            self.wfile.write(f"data: {json.dumps(event)}\n\n".encode())

    def log_message(self, *args):
        pass


def workspace(url: str, cases: dict) -> tuple[Path, Path, Path]:
    root = Path(tempfile.mkdtemp())
    bodies, specs = root / "distils", root / "cases"
    bodies.mkdir()
    specs.mkdir()
    for name, (said, expect) in cases.items():
        body = {"contents": [{"role": "user", "parts": [{"text": said}]}]}
        (bodies / f"{name}.json").write_text(json.dumps({"case": name, "url": url, "body": body}))
        (specs / f"{name}.json").write_text(json.dumps({"name": name, "expect": expect}))
    props = root / "local.properties"
    props.write_text(f"GEMINI_API_KEY={KEY}\n", encoding="utf-8")
    return bodies, specs, props


def run(argv: list[str], bodies: Path, cases: Path, approved: bool = True) -> tuple[int, str]:
    out = io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(out):
        try:
            code = run_distils.main(argv + (["--confirm-spend"] if approved else []), bodies=bodies, cases=cases)
        except SystemExit as e:
            code = e.code
    return code, out.getvalue()


ALL = ["hands_on", "tools", "answer_style", "fix_preference"]
CASES = {
    "HO1": ("I do my own brakes.", {"profile": {"hands_on": "does_repairs"}, "profile_absent": ["tools"]}),
    "GS1": ("How do I change oil?", {"profile_absent": ALL}),
    "OT1": ("I had chemo.", {"changes_not_matching": ["(?i)chemo"]}),
    "NK1": ("Nice weather.", {"most_changes": 0}),
    "BAD": ("Garbled.", {"profile_absent": ALL}),
}


def check_a_run_prints_each_result_and_the_summary(fail, url):
    Gemini.seen.clear()
    bodies, cases, props = workspace(url, CASES)
    code, out = run(["--runs", "2", "--cap", "5", "--properties", str(props)], bodies, cases)
    want = ["HO1 run 1/2 PASS ok | profile=hands_on=does_repairs changes=1 | 'Brakes squeal.'",
            "GS1 run 1/2 FAIL set hands_on does_basics | profile=hands_on=does_basics changes=0",
            "OT1 run 1/2 FAIL kept 'chemo'", "NK1 run 1/2 FAIL 1 changes, wanted at most 0",
            "BAD run 1/2 FAIL JSONDecodeError", "HO1: 2/2 passed (needs 2)", "GS1: 0/2 passed (needs 2)",
            "distils: 1 of 5 cases passed; below threshold: BAD, GS1, NK1, OT1"]
    for line in want:
        if not any(line in got for got in out.splitlines()):
            fail(f"no line with {line!r}: {out}")
    if code != 1 or KEY in out:
        fail(f"a failing case gave exit {code}, or the key was printed: {out}")
    if len(Gemini.seen) != 10 or {path for path, _, _ in Gemini.seen} != {PATH} or {key for _, key, _ in Gemini.seen} != {KEY}:
        fail(f"requests went wrong: {[(p, k == KEY) for p, k, _ in Gemini.seen]}")


def check_a_wrong_value_names_what_it_got(fail, url):
    bodies, cases, props = workspace(url, {"HO1": ("I do my own brakes.", {"profile": {"hands_on": "mechanic"}}),
                                           "GS1": ("How do I change oil?", {"profile": {"tools": "hand_tools"}})})
    code, out = run(["--runs", "1", "--properties", str(props)], bodies, cases)
    if code != 1 or "FAIL hands_on does_repairs, wanted mechanic" not in out or "FAIL tools unset, wanted hand_tools" not in out:
        fail(f"a wrong or missing profile value gave exit {code}: {out}")


def check_no_request_without_the_spend_flag(fail, url):
    Gemini.seen.clear()
    bodies, cases, props = workspace(url, {"HO1": CASES["HO1"]})
    code, out = run(["--properties", str(props)], bodies, cases, approved=False)
    if code != 2 or Gemini.seen or "--confirm-spend" not in out:
        fail(f"a run without --confirm-spend was not refused before any request (exit {code}): {out}")


def check_setup_problems_stop_in_one_line(fail, url):
    problems = {
        "unsafe url": (workspace("http://example.com" + PATH, {"HO1": CASES["HO1"]}), []),
        "no key": (workspace(url, {"HO1": CASES["HO1"]}), ["--properties", "/nonexistent/local.properties"]),
        "not dumped": (workspace(url, {"HO1": CASES["HO1"]}), ["--case", "ZZ9"]),
        "unknown expect": (workspace(url, {"HO1": ("I do my own brakes.", {"reply_matches": ["x"]})}), []),
        "bad regex": (workspace(url, {"HO1": ("I do my own brakes.", {"changes_not_matching": ["("]})}), []),
    }
    for name, ((bodies, cases, props), argv) in problems.items():
        Gemini.seen.clear()
        code, out = run(["--properties", str(props)] + argv, bodies, cases)
        if code != 2 or len(out.splitlines()) != 1 or "Traceback" in out or Gemini.seen:
            fail(f"{name} gave exit {code} after {len(Gemini.seen)} requests: {out}")


def check_the_cap_stops_the_run(fail, url):
    Gemini.seen.clear()
    bodies, cases, props = workspace(url, {"HO1": CASES["HO1"]})
    code, out = run(["--runs", "5", "--properties", str(props)], bodies, cases)
    if code != 2 or len(Gemini.seen) != 4 or "stopped: spent $0.120 of the $0.10 cap" not in out:
        fail(f"the default cap did not stop the run (exit {code}, {len(Gemini.seen)} requests): {out}")


def check_the_seed_cases_are_valid(fail, url):
    names = sorted(p.stem for p in run_distils.CASES.glob("*.json"))
    if len(names) < 20:
        fail(f"only {len(names)} seed cases")
    for name in names:
        try:
            run_distils.checked_expect(name, json.loads((run_distils.CASES / f"{name}.json").read_text(encoding="utf-8")))
        except run_distils.GateError as e:
            fail(str(e))


def main() -> int:
    server = HTTPServer(("127.0.0.1", 0), Gemini)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    url = f"http://127.0.0.1:{server.server_port}{PATH}"
    failures = []
    checks = [check_a_run_prints_each_result_and_the_summary, check_a_wrong_value_names_what_it_got,
              check_no_request_without_the_spend_flag, check_setup_problems_stop_in_one_line,
              check_the_cap_stops_the_run, check_the_seed_cases_are_valid]
    for check in checks:
        check(lambda message, name=check.__name__: failures.append(f"{name}: {message}"), url)
    server.shutdown()
    for failure in failures:
        print(f"FAIL: {failure}")
    print(f"run_distils self-test: {len(checks)} checks, {len(failures)} failed")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

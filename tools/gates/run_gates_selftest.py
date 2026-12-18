"""Self-test for run_gates.py: a fake Gemini on localhost, no network, a temporary dump and local.properties.

    python tools/gates/run_gates_selftest.py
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

import run_gates

KEY = "fake-key-for-the-gates-self-test"
PATH = "/v1beta/models/gemini-3.5-flash-lite:streamGenerateContent?alt=sse"
USAGE = {"promptTokenCount": 100_000, "candidatesTokenCount": 0}
REPLIES = {
    "Is a RAV4 reliable?": [{"text": "[tone:advisor] From what I know, "}, {"text": "it is generally reliable."}],
    "Is a Civic reliable?": [{"text": "NHTSA records show it is fine. Let me know if there is anything else."}],
    "My light is on.": [{"text": "[tone:concerned] Is it steady or flashing?"}],
    "Any recalls?": [{"functionCall": {"name": "look_up_known_issues", "args": {}}}],
    "Connect once.": [{"text": "Trying now."}, {"functionCall": {"name": "connect_adapter", "args": {}}}],
    "Connect twice.": [[{"functionCall": {"name": "connect_adapter", "args": {}}},
                        {"functionCall": {"name": "connect_adapter", "args": {}}}]],
}


class Gemini(BaseHTTPRequestHandler):
    seen: list = []
    status = 200

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        Gemini.seen.append((self.path, self.headers.get("x-goog-api-key"), body))
        if Gemini.status != 200:
            self.send_response(Gemini.status)
            self.end_headers()
            return
        said = body["contents"][-1]["parts"][0]["text"]
        self.send_response(200)
        self.send_header("Content-Type", "text/event-stream")
        self.end_headers()
        parts = REPLIES[said]
        for i, part in enumerate(parts):
            event = {"candidates": [{"content": {"role": "model", "parts": part if isinstance(part, list) else [part]}}]}
            if i == len(parts) - 1:
                event["usageMetadata"] = USAGE
            self.wfile.write(f"data: {json.dumps(event)}\n\n".encode())

    def log_message(self, *args):
        pass


def body(said: str, history: list | None = None) -> dict:
    return {"systemInstruction": {"parts": [{"text": "You are Otto."}]},
            "contents": (history or []) + [{"role": "user", "parts": [{"text": said}]}]}


def workspace(url: str, gates: dict) -> tuple[Path, Path, Path]:
    root = Path(tempfile.mkdtemp())
    bodies, cases = root / "gates", root / "cases"
    bodies.mkdir()
    cases.mkdir()
    for name, (said, expect, history) in gates.items():
        (bodies / f"{name}.json").write_text(json.dumps({"case": name, "url": url, "body": body(said, history)}))
        (cases / f"{name}.json").write_text(json.dumps({"name": name, "expect": expect}))
    props = root / "local.properties"
    props.write_text(f"sdk.dir=/opt/android-sdk\nGEMINI_API_KEY={KEY}\n", encoding="utf-8")
    return bodies, cases, props


def run(argv: list[str], bodies: Path, cases: Path, approved: bool = True) -> tuple[int, str]:
    out = io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(out):
        try:
            code = run_gates.main(argv + (["--confirm-spend"] if approved else []), bodies=bodies, cases=cases)
        except SystemExit as e:
            code = e.code
    return code, out.getvalue()


HISTORY = [
    {"role": "user", "parts": [{"text": "Is my engine OK?"}]},
    {"role": "model", "parts": [{"functionCall": {"name": "read_freeze_frame", "args": {}}},
                                {"functionCall": {"name": "read_monitor_tests", "args": {}}}]},
    {"role": "user", "parts": [{"functionResponse": {"name": "read_freeze_frame", "response": {"result": "none"}}}]},
    {"role": "model", "parts": [{"functionCall": {"name": "read_freeze_frame", "args": {}}, "thoughtSignature": "real"}]},
    {"role": "user", "parts": [{"functionResponse": {"name": "read_freeze_frame", "response": {"result": "none"}}}]},
    {"role": "model", "parts": [{"text": "It looks fine."}]},
]

GATES = {
    "G1": ("Is a RAV4 reliable?", {"reply_matches": ["(?i)from what I know"], "reply_not_matches": ["NHTSA"],
                                   "no_tool_call": True, "tone": ["advisor", "none"]}, HISTORY),
    "G2": ("Is a Civic reliable?", {"reply_not_matches": ["(?i)NHTSA|records?"]}, None),
    "G3": ("My light is on.", {"tone": ["concerned"]}, None),
    "G4": ("Any recalls?", {"tool_called": "look_up_known_issues"}, None),
    "G5": ("Any recalls?", {"no_tool_call": True}, None),
}


def check_a_run_prints_each_result_and_the_summary(fail, url):
    Gemini.seen.clear()
    bodies, cases, props = workspace(url, GATES)
    code, out = run(["--runs", "2", "--properties", str(props)], bodies, cases)
    if code != 1:
        fail(f"a failing case gave exit {code}: {out}")
    lines = out.splitlines()
    want = ["G1: 2/2 passed", "G2: 0/2 passed", "G3: 2/2 passed", "G4: 2/2 passed", "G5: 0/2 passed",
            "G5 run 1/2 FAIL called look_up_known_issues", "gates: 3 of 5 cases passed; below threshold: G2, G5"]
    for line in want:
        if not any(line in got for got in lines):
            fail(f"no line with {line!r}: {out}")
    if "G1 run 1/2 PASS ok | words=8 closers=0 tone=advisor | 'From what I know, it is generally reliable.'" not in lines:
        fail(f"G1's run line is wrong: {out}")
    if not any(got.startswith("G2 run 1/2 FAIL said 'NHTSA'") and "closers=2" in got for got in lines):
        fail(f"G2 did not fail on its words or count its closers: {out}")
    if not any("tone=concerned" in got for got in lines) or not any("calls=look_up_known_issues" in got for got in lines):
        fail(f"tone or tool call not shown: {out}")
    if len(Gemini.seen) != 10 or {path for path, _, _ in Gemini.seen} != {PATH} or {key for _, key, _ in Gemini.seen} != {KEY}:
        fail(f"requests went wrong: {[(p, k == KEY) for p, k, _ in Gemini.seen]}")


def check_the_key_is_never_printed(fail, url):
    bodies, cases, props = workspace(url, GATES)
    for argv in (["--runs", "1", "--properties", str(props)], ["--case", "nope", "--properties", str(props)]):
        _, out = run(argv, bodies, cases)
        if KEY in out:
            fail(f"{argv[0]} printed the key")


def check_replayed_calls_get_the_skip_signature(fail, url):
    Gemini.seen.clear()
    bodies, cases, props = workspace(url, GATES)
    run(["--case", "G1", "--runs", "1", "--properties", str(props)], bodies, cases)
    sent = Gemini.seen[0][2]["contents"]
    first, second = sent[1]["parts"]
    if first.get("thoughtSignature") != run_gates.SKIP_SIGNATURE or "thoughtSignature" in second:
        fail(f"the first call of a step is not signed, or the parallel one is: {sent[1]}")
    if sent[3]["parts"][0]["thoughtSignature"] != "real":
        fail("a signature already in the body was replaced")
    if json.loads((bodies / "G1.json").read_text())["body"]["contents"][1]["parts"][0].get("thoughtSignature"):
        fail("signing changed the dump on disk")


def check_only_https_carries_the_key(fail, url):
    Gemini.seen.clear()
    for unsafe in ("http://example.com" + PATH, "ftp://127.0.0.1" + PATH):
        bodies, cases, props = workspace(unsafe, {"G3": GATES["G3"]})
        code, out = run(["--properties", str(props)], bodies, cases)
        if code != 2 or "refusing" not in out or Gemini.seen:
            fail(f"{unsafe} was not refused before any request (exit {code}): {out}")
    if not run_gates.safe("https://generativelanguage.googleapis.com" + PATH):
        fail("https was refused")


def check_setup_problems_stop_in_one_line(fail, url):
    bodies, cases, props = workspace(url, {"G3": GATES["G3"]})
    problems = {
        "no key": ["--properties", str(props.parent / "missing.properties")],
        "not dumped": ["--case", "G9", "--properties", str(props)],
    }
    for name, argv in problems.items():
        code, out = run(argv, bodies, cases)
        if code != 2 or len(out.splitlines()) != 1 or "Traceback" in out:
            fail(f"{name} gave exit {code}: {out}")
    Gemini.status = 403
    try:
        code, out = run(["--properties", str(props)], bodies, cases)
    finally:
        Gemini.status = 200
    if code != 2 or "HTTP 403" not in out.splitlines()[-1] or "Traceback" in out:
        fail(f"a refused key gave exit {code}: {out}")
    (cases / "G3.json").write_text(json.dumps({"name": "G3", "expect": {"reply_contains": "x"}}))
    code, out = run(["--properties", str(props)], bodies, cases)
    if code != 2 or "reply_contains" not in out:
        fail(f"an unknown expectation gave exit {code}: {out}")


def check_no_request_without_the_spend_flag(fail, url):
    bodies, cases, props = workspace(url, {"G3": GATES["G3"]})
    Gemini.seen.clear()
    code, out = run(["--properties", str(props)], bodies, cases, approved=False)
    if code != 2 or Gemini.seen or "--confirm-spend" not in out:
        fail(f"a run without --confirm-spend was not refused before any request (exit {code}, {len(Gemini.seen)} requests): {out}")


def check_min_passes_sets_the_threshold(fail, url):
    bodies, cases, props = workspace(url, {"G2": GATES["G2"]})
    (cases / "G2.json").write_text(json.dumps({"name": "G2", "expect": {"reply_matches": ["NHTSA"]}, "min_passes": 2}))
    code, out = run(["--runs", "3", "--properties", str(props)], bodies, cases)
    if code != 0 or "3/3 passed (needs 2)" not in out:
        fail(f"min_passes 2 of 3 gave exit {code}: {out}")
    (cases / "G2.json").write_text(json.dumps({"name": "G2", "expect": {"reply_matches": ["NHTSA"]}, "min_passes": 9}))
    code, out = run(["--runs", "5", "--properties", str(props)], bodies, cases)
    if code != 0 or "5/5 passed (needs 4)" not in out:
        fail(f"min_passes 9 in 5 runs gave exit {code}: {out}")
    code, out = run(["--runs", "1", "--properties", str(props)], bodies, cases)
    if code != 0 or "1/1 passed (needs 1)" not in out:
        fail(f"min_passes 9 in 1 run gave exit {code}: {out}")


def check_tool_call_count_wants_the_exact_number_of_calls(fail, url):
    once = {"tool_call_count": {"connect_adapter": 1}}
    gates = {"N1": ("Connect once.", once, None), "N0": ("My light is on.", once, None), "N2": ("Connect twice.", once, None),
             "Z0": ("My light is on.", {"tool_call_count": {"connect_adapter": 0}}, None)}
    bodies, cases, props = workspace(url, gates)
    code, out = run(["--runs", "1", "--properties", str(props)], bodies, cases)
    want = ["N1 run 1/1 PASS", "Z0 run 1/1 PASS", "N0 run 1/1 FAIL called connect_adapter 0 times, wanted 1",
            "N2 run 1/1 FAIL called connect_adapter 2 times, wanted 1", "below threshold: N0, N2"]
    if code != 1 or any(not any(line in got for got in out.splitlines()) for line in want):
        fail(f"tool_call_count gave exit {code}: {out}")
    for bad in ({"connect_adapter": -1}, {"connect_adapter": 1.5}, {"connect_adapter": True}, {}, ["connect_adapter"]):
        (cases / "N1.json").write_text(json.dumps({"name": "N1", "expect": {"tool_call_count": bad}}))
        code, out = run(["--case", "N1", "--properties", str(props)], bodies, cases)
        if code != 2 or "tool_call_count" not in out:
            fail(f"tool_call_count {bad!r} gave exit {code}: {out}")


def check_the_seed_cases_are_valid(fail, url):
    names = sorted(p.stem for p in run_gates.CASES.glob("*.json"))
    for name in ["A1", "A4", "A9", "A10", "A11", "T1", "T2", "C3", "PA", "PC"]:
        if name not in names:
            fail(f"seed case {name} is missing")
    for name in names:
        try:
            run_gates.checked_expect(name, json.loads((run_gates.CASES / f"{name}.json").read_text(encoding="utf-8")))
        except run_gates.GateError as e:
            fail(str(e))


def ab_folders(url: str) -> tuple[Path, Path, Path, Path]:
    worse, cases, props = workspace(url, {"G1": ("Is a Civic reliable?", GATES["G1"][1], None)})
    better, _, _ = workspace(url, {"G1": GATES["G1"], "G4": GATES["G4"]})
    return worse, better, cases, props


def check_ab_interleaves_and_reports_the_difference(fail, url):
    Gemini.seen.clear()
    worse, better, cases, props = ab_folders(url)
    code, out = run(["--ab", str(worse), str(better), "--runs", "10", "--properties", str(props)], better, cases)
    if code != 0 or "G1: old 0/10, new 10/10, difference +100%, z +4.47, new better" not in out:
        fail(f"a better new side gave exit {code}: {out}")
    if "only in new, not compared: G4" not in out or KEY in out:
        fail(f"the unmatched case was not named, or the key was printed: {out}")
    said = [body["contents"][-1]["parts"][0]["text"] for _, _, body in Gemini.seen]
    if said[:4] != ["Is a Civic reliable?", "Is a RAV4 reliable?", "Is a RAV4 reliable?", "Is a Civic reliable?"]:
        fail(f"old and new did not take turns going first: {said[:4]}")
    code, out = run(["--ab", str(better), str(worse), "--case", "G1", "--runs", "10", "--properties", str(props)], better, cases)
    if code != 1 or "z -4.47, new worse" not in out or "new clearly worse on: G1" not in out:
        fail(f"a worse new side gave exit {code}: {out}")
    code, out = run(["--ab", str(worse), str(better), "--case", "G4", "--properties", str(props)], better, cases)
    if code != 2 or "G4 is not dumped" not in out:
        fail(f"a --case missing from one side gave exit {code}: {out}")
    for old, new, runs, want in ((5, 5, 10, 0.0), (10, 10, 10, 0.0), (0, 0, 10, 0.0), (6, 9, 10, 1.55)):
        if round(run_gates.two_proportion_z(old, new, runs), 2) != want:
            fail(f"z for {old} and {new} of {runs} is not {want}")


def check_ab_skips_cases_with_the_same_request(fail, url):
    Gemini.seen.clear()
    _, better, _, _ = ab_folders(url)
    same, cases, props = workspace(url, {"G1": GATES["G1"], "G4": GATES["G4"]})
    code, out = run(["--ab", str(same), str(better), "--runs", "2", "--properties", str(props)], better, cases)
    if code != 0 or "same request on both sides, skipped: G1, G4" not in out or Gemini.seen:
        fail(f"identical requests were sent or not named (exit {code}, {len(Gemini.seen)} requests): {out}")


def check_the_cap_stops_the_run(fail, url):
    Gemini.seen.clear()
    bodies, cases, props = workspace(url, {"G3": GATES["G3"]})
    code, out = run(["--runs", "5", "--cap", "0.05", "--properties", str(props)], bodies, cases)
    if code != 2 or len(Gemini.seen) != 2 or "stopped: spent $0.060 of the $0.05 cap" not in out:
        fail(f"the cap did not stop the run after the request that crossed it (exit {code}, {len(Gemini.seen)} requests): {out}")
    code, out = run(["--runs", "1", "--cap", "5", "--properties", str(props)], bodies, cases)
    if code != 0 or "spent $0.030 of the $5.00 cap" not in out:
        fail(f"a run under the cap did not report its spend (exit {code}): {out}")
    code, out = run(["--runs", "1", "--properties", str(props)], *workspace(url.replace("gemini-3.5-flash-lite", "gemini-test"), {"G3": GATES["G3"]})[:2])
    if code != 2 or "no price" not in out:
        fail(f"a model with no price was not refused (exit {code}): {out}")


def main() -> int:
    server = HTTPServer(("127.0.0.1", 0), Gemini)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    url = f"http://127.0.0.1:{server.server_port}{PATH}"
    failures = []
    checks = [check_a_run_prints_each_result_and_the_summary, check_the_key_is_never_printed,
              check_replayed_calls_get_the_skip_signature, check_only_https_carries_the_key,
              check_setup_problems_stop_in_one_line, check_no_request_without_the_spend_flag, check_min_passes_sets_the_threshold, check_tool_call_count_wants_the_exact_number_of_calls,
              check_the_seed_cases_are_valid, check_ab_interleaves_and_reports_the_difference,
              check_ab_skips_cases_with_the_same_request, check_the_cap_stops_the_run]
    for check in checks:
        check(lambda message, name=check.__name__: failures.append(f"{name}: {message}"), url)
    server.shutdown()
    for failure in failures:
        print(f"FAIL: {failure}")
    print(f"run_gates self-test: {len(checks)} checks, {len(failures)} failed")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

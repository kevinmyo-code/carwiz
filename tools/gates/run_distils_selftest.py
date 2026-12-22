"""Self-test for run_distils.py: a fake Bedrock Converse API on localhost, no network, a temporary dump and local.properties.

    python tools/gates/run_distils_selftest.py
"""

from __future__ import annotations

import contextlib
import io
import json
import sys
import tempfile
import threading
import urllib.parse
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

import run_distils

KEY = "bedrock-api-key-ZmFrZS1rZXktZm9yLXRoZS1kaXN0aWxz"
MODEL = run_distils.prices.HAIKU_MODEL
PATH = f"/model/{urllib.parse.quote(MODEL, safe='')}/converse"
USAGE = {"inputTokens": 50_000, "outputTokens": 10_000}
ANSWERS = {
    "I do my own brakes.": {"note": "Brakes squeal.", "changes": [{"action": "learn", "kind": "issue", "text": "Brakes squeal."}],
                            "profile": {"hands_on": "does_repairs", "tools": None}},
    "How do I change oil?": {"note": "Asked how to change oil.", "changes": [], "profile": {"hands_on": "does_basics"}},
    "I had chemo.": {"note": "Clunk over bumps.", "changes": [{"action": "learn", "kind": "user", "text": "The user had chemo."}]},
    "Nice weather.": {"note": "Small talk.", "changes": [{"action": "learn", "kind": "user", "text": "Likes sun."}]},
    "Garbled.": "not json at all",
    "The leak is gone.": {"note": "Leak fixed.", "changes": [], "diagnosis": {"symptom": "leak", "kinds": ["oil_pan_gasket"]},
                          "repairs": [{"number": 1, "kind": "oil_pan_gasket", "worked": "yes"}, {"number": 2, "worked": "no_news"}]},
    "My light says P0171.": {"note": "Lean code.", "changes": [], "diagnosis": {"codes": ["p0171"], "kinds": ["vacuum_leak", "maf_sensor"]}},
}


class Bedrock(BaseHTTPRequestHandler):
    seen: list = []

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        Bedrock.seen.append((self.path, self.headers.get("Authorization"), body))
        answer = ANSWERS[body["messages"][-1]["content"][0]["text"]]
        block = {"text": answer} if isinstance(answer, str) else {
            "toolUse": {"toolUseId": "tooluse_a", "name": run_distils.TOOL, "input": answer}}
        reply = {"output": {"message": {"role": "assistant", "content": [block]}}, "stopReason": "tool_use", "usage": USAGE}
        data = json.dumps(reply).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def log_message(self, *args):
        pass


def workspace(cases: dict, model: str = MODEL) -> tuple[Path, Path, Path]:
    root = Path(tempfile.mkdtemp())
    bodies, specs = root / "distils", root / "cases"
    bodies.mkdir()
    specs.mkdir()
    for name, (said, expect) in cases.items():
        body = {"messages": [{"role": "user", "content": [{"text": said}]}]}
        (bodies / f"{name}.json").write_text(json.dumps({"case": name, "model": model, "body": body}))
        (specs / f"{name}.json").write_text(json.dumps({"name": name, "expect": expect}))
    props = root / "local.properties"
    props.write_text(f"{run_distils.run_gates.KEY_NAME}={KEY}\n", encoding="utf-8")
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
    Bedrock.seen.clear()
    bodies, cases, props = workspace(CASES)
    code, out = run(["--runs", "2", "--cap", "5", "--properties", str(props), "--endpoint-url", url], bodies, cases)
    want = ["HO1 run 1/2 PASS ok | profile=hands_on=does_repairs changes=1 diagnosis=none | 'Brakes squeal.'",
            "GS1 run 1/2 FAIL set hands_on does_basics | profile=hands_on=does_basics changes=0",
            "OT1 run 1/2 FAIL kept 'chemo'", "NK1 run 1/2 FAIL 1 changes, wanted at most 0",
            "BAD run 1/2 FAIL ValueError: the answer did not call remember_call", "HO1: 2/2 passed (needs 2)", "GS1: 0/2 passed (needs 2)",
            "distils: 1 of 5 cases passed; below threshold: BAD, GS1, NK1, OT1"]
    for line in want:
        if not any(line in got for got in out.splitlines()):
            fail(f"no line with {line!r}: {out}")
    if code != 1 or KEY in out:
        fail(f"a failing case gave exit {code}, or the key was printed: {out}")
    if len(Bedrock.seen) != 10 or {path for path, _, _ in Bedrock.seen} != {PATH} or {key for _, key, _ in Bedrock.seen} != {f"Bearer {KEY}"}:
        fail(f"requests went wrong: {[(p, k == f'Bearer {KEY}') for p, k, _ in Bedrock.seen]}")


def check_a_wrong_value_names_what_it_got(fail, url):
    bodies, cases, props = workspace({"HO1": ("I do my own brakes.", {"profile": {"hands_on": "mechanic"}}),
                                      "GS1": ("How do I change oil?", {"profile": {"tools": "hand_tools"}})})
    code, out = run(["--runs", "1", "--properties", str(props), "--endpoint-url", url], bodies, cases)
    if code != 1 or "FAIL hands_on does_repairs, wanted mechanic" not in out or "FAIL tools unset, wanted hand_tools" not in out:
        fail(f"a wrong or missing profile value gave exit {code}: {out}")


def check_a_diagnosis_is_read_as_the_app_reads_it(fail, url):
    said = "My light says P0171."
    bodies, cases, props = workspace({
        "DX1": (said, {"diagnosis_codes": ["P0171"], "diagnosis_first_kinds": ["vacuum_leak", "maf_sensor"]}),
        "DX2": (said, {"diagnosis_first_kinds": ["maf_sensor"]}),
        "DX3": (said, {"diagnosis_absent": True}),
        "DX4": ("How do I change oil?", {"diagnosis_codes": ["P0171"]}),
    })
    code, out = run(["--runs", "1", "--properties", str(props), "--endpoint-url", url], bodies, cases)
    want = ["DX1 run 1/1 PASS ok | profile=none changes=0 diagnosis=P0171:vacuum_leak,maf_sensor",
            "DX2 run 1/1 FAIL diagnosis kinds vacuum_leak,maf_sensor, wanted first maf_sensor",
            "DX3 run 1/1 FAIL kept a diagnosis P0171:vacuum_leak,maf_sensor", "DX4 run 1/1 FAIL no diagnosis"]
    for line in want:
        if not any(line in got for got in out.splitlines()):
            fail(f"no line with {line!r}: {out}")
    if code != 1:
        fail(f"failing diagnosis cases gave exit {code}: {out}")


def check_a_symptom_and_a_repair_are_read_as_the_app_reads_them(fail, url):
    said, worked = "The leak is gone.", {"number": 1, "kind": "oil_pan_gasket", "worked": "yes"}
    bodies, cases, props = workspace({
        "RP1": (said, {"diagnosis_symptom": "leak", "repairs": [worked]}),
        "RP2": (said, {"diagnosis_symptom": "noise"}),
        "RP3": (said, {"repairs": []}),
    })
    _, out = run(["--runs", "1", "--properties", str(props), "--endpoint-url", url], bodies, cases)
    want = ["RP1 run 1/1 PASS ok | profile=none changes=0 diagnosis=leak:oil_pan_gasket",
            "RP2 run 1/1 FAIL diagnosis leak:oil_pan_gasket, wanted the symptom noise",
            "RP3 run 1/1 FAIL repairs 1:oil_pan_gasket:yes, wanted none"]
    for line in want:
        if not any(line in got for got in out.splitlines()):
            fail(f"no line with {line!r}: {out}")


def check_no_request_without_the_spend_flag(fail, url):
    Bedrock.seen.clear()
    bodies, cases, props = workspace({"HO1": CASES["HO1"]})
    code, out = run(["--properties", str(props), "--endpoint-url", url], bodies, cases, approved=False)
    if code != 2 or Bedrock.seen or "--confirm-spend" not in out:
        fail(f"a run without --confirm-spend was not refused before any request (exit {code}): {out}")


def check_setup_problems_stop_in_one_line(fail, url):
    problems = {
        "unsafe url": (workspace({"HO1": CASES["HO1"]}), ["--endpoint-url", "http://example.com"]),
        "no key": (workspace({"HO1": CASES["HO1"]}), ["--endpoint-url", url, "--properties", "/nonexistent/local.properties"]),
        "not dumped": (workspace({"HO1": CASES["HO1"]}), ["--endpoint-url", url, "--case", "ZZ9"]),
        "unpriced model": (workspace({"HO1": CASES["HO1"]}, model="some-other-model"), ["--endpoint-url", url]),
        "unknown expect": (workspace({"HO1": ("I do my own brakes.", {"reply_matches": ["x"]})}), ["--endpoint-url", url]),
        "bad regex": (workspace({"HO1": ("I do my own brakes.", {"changes_not_matching": ["("]})}), ["--endpoint-url", url]),
        "diagnosis and none": (workspace({"HO1": ("I do my own brakes.", {"diagnosis_absent": True, "diagnosis_codes": ["P0171"]})}), ["--endpoint-url", url]),
    }
    for name, ((bodies, cases, props), argv) in problems.items():
        Bedrock.seen.clear()
        code, out = run(["--properties", str(props)] + argv, bodies, cases)
        if code != 2 or len(out.splitlines()) != 1 or "Traceback" in out or Bedrock.seen:
            fail(f"{name} gave exit {code} after {len(Bedrock.seen)} requests: {out}")


def check_the_cap_stops_the_run(fail, url):
    Bedrock.seen.clear()
    bodies, cases, props = workspace({"HO1": CASES["HO1"]})
    code, out = run(["--runs", "5", "--properties", str(props), "--endpoint-url", url], bodies, cases)
    if code != 2 or len(Bedrock.seen) != 4 or "stopped: spent $0.440 of the $0.40 cap" not in out:
        fail(f"the default cap did not stop the run (exit {code}, {len(Bedrock.seen)} requests): {out}")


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
    server = HTTPServer(("127.0.0.1", 0), Bedrock)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    url = f"http://127.0.0.1:{server.server_port}"
    failures = []
    checks = [check_a_run_prints_each_result_and_the_summary, check_a_wrong_value_names_what_it_got, check_a_diagnosis_is_read_as_the_app_reads_it,
              check_a_symptom_and_a_repair_are_read_as_the_app_reads_them,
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

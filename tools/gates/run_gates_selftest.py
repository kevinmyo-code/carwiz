"""Self-test for run_gates.py: a fake Bedrock Converse API on localhost, no network, a temporary dump and local.properties.

    python tools/gates/run_gates_selftest.py
"""

from __future__ import annotations

import contextlib
import io
import json
import os
import sys
import tempfile
import threading
import urllib.parse
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

import run_gates

KEY = "bedrock-api-key-ZmFrZS1rZXktZm9yLXRoZS1nYXRlcw+/="
MODEL = run_gates.prices.HAIKU_MODEL
PATH = f"/model/{urllib.parse.quote(MODEL, safe='')}/converse"
USAGE = {"inputTokens": 10_000, "outputTokens": 2_000, "cacheReadInputTokens": 50_000, "cacheWriteInputTokens": 4_000}


def tool_use(name: str) -> dict:
    return {"toolUse": {"toolUseId": f"tooluse_{name}", "name": name, "input": {}}}


REPLIES = {
    "Is a RAV4 reliable?": [{"text": "[tone:advisor] From what I know, "}, {"text": "it is generally reliable."}],
    "Is a Civic reliable?": [{"text": "NHTSA records show it is fine. Let me know if there is anything else."}],
    "My light is on.": [{"text": "[tone:concerned] Is it steady or flashing?"}],
    "Any recalls?": [tool_use("look_up_known_issues")],
    "Connect once.": [{"text": "Trying now."}, tool_use("connect_adapter")],
    "Connect twice.": [tool_use("connect_adapter"), tool_use("connect_adapter")],
    "What does P0420 mean?": [{"text": "P0420 means the catalyst is weak."}],
    "How hot is it?": [{"text": "[tone:steady] About 198 \u00b0F, which is normal for a warm engine. It has held there since you started it,\n"}, {"text": "so the thermostat and the fan are doing their job."}],
}


class Bedrock(BaseHTTPRequestHandler):
    seen: list = []
    status = 200
    busy: list = []
    endpoint = ""
    waited: list = []

    def do_POST(self):
        body = json.loads(self.rfile.read(int(self.headers["Content-Length"])))
        Bedrock.seen.append((self.path, self.headers.get("Authorization"), body))
        status = Bedrock.busy.pop(0) if Bedrock.busy else Bedrock.status
        if status != 200:
            self.send_response(status)
            self.end_headers()
            return
        said = body["messages"][-1]["content"][0]["text"]
        reply = {"output": {"message": {"role": "assistant", "content": REPLIES[said]}}, "stopReason": "end_turn", "usage": USAGE}
        data = json.dumps(reply).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def log_message(self, *args):
        pass


def body(said: str, history: list | None = None) -> dict:
    return {"system": [{"text": "You are Otto."}],
            "messages": (history or []) + [{"role": "user", "content": [{"text": said}]}]}


def workspace(gates: dict, model: str = MODEL, key_line: str = f"{run_gates.KEY_NAME}={KEY}\n") -> tuple[Path, Path, Path]:
    root = Path(tempfile.mkdtemp())
    bodies, cases = root / "gates", root / "cases"
    bodies.mkdir()
    cases.mkdir()
    for name, (said, expect, history) in gates.items():
        (bodies / f"{name}.json").write_text(json.dumps({"case": name, "model": model, "body": body(said, history)}))
        (cases / f"{name}.json").write_text(json.dumps({"name": name, "expect": expect}))
    props = root / "local.properties"
    props.write_text(f"sdk.dir=/opt/android-sdk\n{key_line}", encoding="utf-8")
    return bodies, cases, props


def run(argv: list[str], bodies: Path, cases: Path, approved: bool = True) -> tuple[int, str]:
    out = io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(out):
        try:
            code = run_gates.main(["--endpoint-url", Bedrock.endpoint] + argv + (["--confirm-spend"] if approved else []),
                                  bodies=bodies, cases=cases, sleep=Bedrock.waited.append)
        except SystemExit as e:
            code = e.code
    return code, out.getvalue()


HISTORY = [
    {"role": "user", "content": [{"text": "Is my engine OK?"}]},
    {"role": "assistant", "content": [{"toolUse": {"toolUseId": "call_0", "name": "read_freeze_frame", "input": {}}},
                                      {"toolUse": {"toolUseId": "call_1", "name": "read_monitor_tests", "input": {}}}]},
    {"role": "user", "content": [{"toolResult": {"toolUseId": "call_0", "content": [{"json": {"result": "none"}}]}},
                                 {"toolResult": {"toolUseId": "call_1", "content": [{"json": {"result": "none"}}]}}]},
    {"role": "assistant", "content": [{"text": "It looks fine."}]},
]

GATES = {
    "G1": ("Is a RAV4 reliable?", {"reply_matches": ["(?i)from what I know"], "reply_not_matches": ["NHTSA"],
                                   "no_tool_call": True, "tone": ["advisor", "none"]}, HISTORY),
    "G2": ("Is a Civic reliable?", {"reply_not_matches": ["(?i)NHTSA|records?"]}, None),
    "G3": ("My light is on.", {"tone": ["concerned"]}, None),
    "G4": ("Any recalls?", {"tool_called": "look_up_known_issues"}, None),
    "G5": ("Any recalls?", {"no_tool_call": True}, None),
}


def check_a_run_prints_each_result_and_the_summary(fail):
    Bedrock.seen.clear()
    bodies, cases, props = workspace(GATES)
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
    if len(Bedrock.seen) != 10 or {path for path, _, _ in Bedrock.seen} != {PATH} or {auth for _, auth, _ in Bedrock.seen} != {f"Bearer {KEY}"}:
        fail(f"requests went wrong: {[(p, a == f'Bearer {KEY}') for p, a, _ in Bedrock.seen]}")


def check_the_body_goes_out_as_dumped(fail):
    Bedrock.seen.clear()
    bodies, cases, props = workspace(GATES)
    run(["--case", "G1", "--runs", "1", "--properties", str(props)], bodies, cases)
    if [sent for _, _, sent in Bedrock.seen] != [json.loads((bodies / "G1.json").read_text())["body"]]:
        fail(f"the request body is not the dumped one: {Bedrock.seen}")


def check_the_key_is_never_printed(fail):
    bodies, cases, props = workspace(GATES)
    for argv in (["--runs", "1"], ["--case", "nope"]):
        _, out = run(argv + ["--properties", str(props)], bodies, cases)
        if KEY in out:
            fail(f"{argv[0]} printed the key")
    bad = KEY + "\u00e9"
    _, _, props = workspace(GATES, key_line=f"{run_gates.KEY_NAME}={bad}\n")
    code, out = run(["--properties", str(props)], bodies, cases)
    if code != 2 or bad in out or KEY in out or "does not hold a Bedrock API key" not in out:
        fail(f"a malformed key gave exit {code} or was printed: {out}")


def check_the_key_can_come_from_the_environment(fail):
    Bedrock.seen.clear()
    bodies, cases, props = workspace({"G3": GATES["G3"]}, key_line="")
    os.environ[run_gates.KEY_NAME] = KEY
    try:
        code, out = run(["--runs", "1", "--properties", str(props)], bodies, cases)
    finally:
        del os.environ[run_gates.KEY_NAME]
    if code != 0 or [auth for _, auth, _ in Bedrock.seen] != [f"Bearer {KEY}"]:
        fail(f"the key in the environment was not used (exit {code}): {out}")


def check_only_https_carries_the_key(fail):
    Bedrock.seen.clear()
    for unsafe in ("http://example.com", "ftp://127.0.0.1"):
        bodies, cases, props = workspace({"G3": GATES["G3"]})
        code, out = run(["--properties", str(props), "--endpoint-url", unsafe], bodies, cases)
        if code != 2 or "refusing" not in out or Bedrock.seen:
            fail(f"{unsafe} was not refused before any request (exit {code}): {out}")
    _, _, props = workspace({})
    default = run_gates.endpoint(props, None)
    if run_gates.converse_url(default, MODEL) != "https://bedrock-runtime.us-east-2.amazonaws.com/model/us.anthropic.claude-haiku-4-5-20251001-v1%3A0/converse":
        fail(f"the default endpoint is wrong: {default}")
    props.write_text("BEDROCK_REGION=eu-west-1\n", encoding="utf-8")
    if run_gates.endpoint(props, None) != "https://bedrock-runtime.eu-west-1.amazonaws.com":
        fail("BEDROCK_REGION did not set the endpoint")
    props.write_text("BEDROCK_REGION=evil.example/x\n", encoding="utf-8")
    try:
        run_gates.endpoint(props, None)
        fail("a region that is not one was accepted")
    except run_gates.GateError:
        pass


def check_setup_problems_stop_in_one_line(fail):
    bodies, cases, props = workspace({"G3": GATES["G3"]})
    problems = {
        "no key": ["--properties", str(props.parent / "missing.properties")],
        "not dumped": ["--case", "G9", "--properties", str(props)],
    }
    for name, argv in problems.items():
        code, out = run(argv, bodies, cases)
        if code != 2 or len(out.splitlines()) != 1 or "Traceback" in out:
            fail(f"{name} gave exit {code}: {out}")
    Bedrock.status = 403
    try:
        code, out = run(["--properties", str(props)], bodies, cases)
    finally:
        Bedrock.status = 200
    if code != 2 or "Bedrock refused G3 with HTTP 403" not in out.splitlines()[-1] or "Traceback" in out:
        fail(f"a refused key gave exit {code}: {out}")
    (cases / "G3.json").write_text(json.dumps({"name": "G3", "expect": {"reply_contains": "x"}}))
    code, out = run(["--properties", str(props)], bodies, cases)
    if code != 2 or "reply_contains" not in out:
        fail(f"an unknown expectation gave exit {code}: {out}")


def check_no_request_without_the_spend_flag(fail):
    bodies, cases, props = workspace({"G3": GATES["G3"]})
    Bedrock.seen.clear()
    code, out = run(["--properties", str(props)], bodies, cases, approved=False)
    if code != 2 or Bedrock.seen or "--confirm-spend" not in out:
        fail(f"a run without --confirm-spend was not refused before any request (exit {code}, {len(Bedrock.seen)} requests): {out}")


def check_min_passes_sets_the_threshold(fail):
    bodies, cases, props = workspace({"G2": GATES["G2"]})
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


def check_tool_call_count_wants_the_exact_number_of_calls(fail):
    once = {"tool_call_count": {"connect_adapter": 1}}
    gates = {"N1": ("Connect once.", once, None), "N0": ("My light is on.", once, None), "N2": ("Connect twice.", once, None),
             "Z0": ("My light is on.", {"tool_call_count": {"connect_adapter": 0}}, None)}
    bodies, cases, props = workspace(gates)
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


def check_max_words_counts_the_words_after_the_tone_tag(fail):
    gates = {"W8": ("Is a RAV4 reliable?", {"max_words": 8}, None), "W7": ("Is a RAV4 reliable?", {"max_words": 7}, None)}
    bodies, cases, props = workspace(gates)
    code, out = run(["--runs", "1", "--properties", str(props)], bodies, cases)
    for line in ("W8 run 1/1 PASS ok | words=8", "W7 run 1/1 FAIL said 8 words, wanted at most 7 | words=8", "below threshold: W7"):
        if line not in out:
            fail(f"no {line!r}: {out}")
    if code != 1:
        fail(f"a reply over max_words gave exit {code}: {out}")
    for bad in (0, -1, 7.5, True, "7"):
        (cases / "W8.json").write_text(json.dumps({"name": "W8", "expect": {"max_words": bad}}))
        code, out = run(["--case", "W8", "--properties", str(props)], bodies, cases)
        if code != 2 or "max_words must be a whole number from 1" not in out:
            fail(f"max_words {bad!r} gave exit {code}: {out}")


def check_the_seed_cases_are_valid(fail):
    names = sorted(p.stem for p in run_gates.CASES.glob("*.json"))
    for name in ["A1", "A4", "A9", "A10", "A11", "T1", "T2", "C3", "PA", "PC"]:
        if name not in names:
            fail(f"seed case {name} is missing")
    for name in names:
        try:
            run_gates.checked_expect(name, json.loads((run_gates.CASES / f"{name}.json").read_text(encoding="utf-8")))
        except run_gates.GateError as e:
            fail(str(e))


def ab_folders() -> tuple[Path, Path, Path, Path]:
    worse, cases, props = workspace({"G1": ("Is a Civic reliable?", GATES["G1"][1], None)})
    better, _, _ = workspace({"G1": GATES["G1"], "G4": GATES["G4"]})
    return worse, better, cases, props


def check_ab_interleaves_and_reports_the_difference(fail):
    Bedrock.seen.clear()
    worse, better, cases, props = ab_folders()
    code, out = run(["--ab", str(worse), str(better), "--runs", "10", "--properties", str(props)], better, cases)
    if code != 0 or "G1: old 0/10, new 10/10, difference +100%, z +4.47, new better" not in out:
        fail(f"a better new side gave exit {code}: {out}")
    if "only in new, not compared: G4" not in out or KEY in out:
        fail(f"the unmatched case was not named, or the key was printed: {out}")
    said = [body["messages"][-1]["content"][0]["text"] for _, _, body in Bedrock.seen]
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


def check_ab_skips_cases_with_the_same_request(fail):
    Bedrock.seen.clear()
    _, better, _, _ = ab_folders()
    same, cases, props = workspace({"G1": GATES["G1"], "G4": GATES["G4"]})
    code, out = run(["--ab", str(same), str(better), "--runs", "2", "--properties", str(props)], better, cases)
    if code != 0 or "same request on both sides, skipped: G1, G4" not in out or Bedrock.seen:
        fail(f"identical requests were sent or not named (exit {code}, {len(Bedrock.seen)} requests): {out}")


def check_the_cap_stops_the_run(fail):
    Bedrock.seen.clear()
    bodies, cases, props = workspace({"G3": GATES["G3"]})
    code, out = run(["--runs", "5", "--cap", "0.05", "--properties", str(props)], bodies, cases)
    if code != 2 or len(Bedrock.seen) != 2 or "stopped: spent $0.066 of the $0.05 cap" not in out:
        fail(f"the cap did not stop the run after the request that crossed it (exit {code}, {len(Bedrock.seen)} requests): {out}")
    code, out = run(["--runs", "1", "--cap", "5", "--properties", str(props)], bodies, cases)
    if code != 0 or "spent $0.033 of the $5.00 cap" not in out:
        fail(f"a run under the cap did not report its spend (exit {code}): {out}")
    code, out = run(["--runs", "1", "--properties", str(props)], *workspace({"G3": GATES["G3"]}, model="us.anthropic.claude-test")[:2])
    if code != 2 or "no price" not in out:
        fail(f"a model with no price was not refused (exit {code}): {out}")


def kept(out: Path) -> list[dict]:
    return [json.loads(line) for line in out.read_text(encoding="utf-8").split("\n") if line]


def check_out_keeps_every_reply_in_full(fail):
    gates = {"K1": ("How hot is it?", {"tone": ["steady"]}, None), "K2": ("Any recalls?", {"no_tool_call": True}, None)}
    bodies, cases, props = workspace(gates)
    out_file = props.parent / "paid" / "monday" / "replies.jsonl"
    argv = ["--runs", "2", "--properties", str(props)]
    _, without = run(argv, bodies, cases)
    code, out = run(argv + ["--out", str(out_file)], bodies, cases)
    if code != 1 or out != without:
        fail(f"--out changed the exit code or what is printed (exit {code}): {out!r} against {without!r}")
    said = ("About 198 \u00b0F, which is normal for a warm engine. It has held there since you started it,\n"
            "so the thermostat and the fan are doing their job.")
    hot = {"case": "K1", "passed": True, "why": None, "tone": "steady", "calls": [], "words": 28, "reply": said}
    recall = {"case": "K2", "passed": False, "why": "called look_up_known_issues", "tone": "none",
              "calls": ["look_up_known_issues"], "words": 0, "reply": ""}
    want = [{**hot, "run": 1}, {**hot, "run": 2}, {**recall, "run": 1}, {**recall, "run": 2}]
    if kept(out_file) != want:
        fail(f"the kept lines are wrong: {kept(out_file)}")


def check_out_is_written_as_each_run_ends(fail):
    bodies, cases, props = workspace({"G3": GATES["G3"]})
    out_file, on_disk = props.parent / "replies.jsonl", []

    def watching(url, key, body):
        on_disk.append(len(kept(out_file)))
        return run_gates.ask(url, key, body)

    with contextlib.redirect_stdout(io.StringIO()):
        run_gates.main(["--endpoint-url", Bedrock.endpoint, "--confirm-spend", "--runs", "3", "--properties", str(props),
                        "--out", str(out_file)], bodies=bodies, cases=cases, send=watching)
    if on_disk != [0, 1, 2]:
        fail(f"lines on disk before each request were {on_disk}, not one more after each run")
    stopped = props.parent / "stopped.jsonl"
    code, out = run(["--runs", "5", "--cap", "0.05", "--properties", str(props), "--out", str(stopped)], bodies, cases)
    if code != 2 or [line["run"] for line in kept(stopped)] != [1, 2]:
        fail(f"a run that stopped at the cap did not keep its two replies (exit {code}): {out}")


def check_out_never_overwrites_a_file(fail):
    Bedrock.seen.clear()
    bodies, cases, props = workspace({"G3": GATES["G3"]}, key_line="")
    out_file = props.parent / "replies.jsonl"
    out_file.write_text("paid for earlier\n", encoding="utf-8")
    for argv in ([], ["--ab", str(bodies), str(bodies)]):
        code, out = run(argv + ["--properties", str(props), "--out", str(out_file)], bodies, cases)
        if code != 2 or "exists" not in out or run_gates.KEY_NAME in out or Bedrock.seen:
            fail(f"an existing --out was not refused before the key was read {argv} (exit {code}): {out}")
    if out_file.read_text(encoding="utf-8") != "paid for earlier\n":
        fail("an existing --out was changed")
    fresh = props.parent / "fresh.jsonl"
    code, out = run(["--properties", str(props), "--out", str(fresh)], bodies, cases)
    if code != 2 or fresh.exists():
        fail(f"a run with no key left a file that would block the next one (exit {code}): {out}")


def check_ab_lines_say_which_side(fail):
    worse, better, cases, props = ab_folders()
    out_file = props.parent / "ab.jsonl"
    run(["--ab", str(worse), str(better), "--runs", "2", "--properties", str(props), "--out", str(out_file)], better, cases)
    got = [(line["case"], line["side"], line["run"], line["passed"], line["reply"]) for line in kept(out_file)]
    old = ("G1", "old", False, "NHTSA records show it is fine. Let me know if there is anything else.")
    new = ("G1", "new", True, "From what I know, it is generally reliable.")
    want = [(case, side, run_number, passed, reply)
            for run_number, (case, side, passed, reply) in ((1, old), (1, new), (2, new), (2, old))]
    if got != want:
        fail(f"the A/B lines are wrong: {got}")


def check_a_busy_answer_is_asked_again(fail):
    bodies, cases, props = workspace({"G3": GATES["G3"]})
    out_file = props.parent / "replies.jsonl"
    Bedrock.seen.clear()
    Bedrock.waited.clear()
    Bedrock.busy = [429, 500, 529]
    code, out = run(["--runs", "1", "--properties", str(props), "--out", str(out_file)], bodies, cases)
    if code != 0 or len(Bedrock.seen) != 4 or Bedrock.waited != [2, 4, 8] or "spent $0.033 of" not in out:
        fail(f"a busy answer was not asked again (exit {code}, {len(Bedrock.seen)} requests, waited {Bedrock.waited}): {out}")
    if [(line["passed"], line["reply"]) for line in kept(out_file)] != [(True, "Is it steady or flashing?")]:
        fail(f"the run was not kept once, with its reply: {kept(out_file)}")
    Bedrock.seen.clear()
    Bedrock.waited.clear()
    Bedrock.busy = [503] * 5
    code, out = run(["--runs", "1", "--properties", str(props)], bodies, cases)
    if code != 1 or len(Bedrock.seen) != 5 or Bedrock.waited != [2, 4, 8, 16] or "G3 run 1/1 FAIL HTTP 503" not in out:
        fail(f"a run did not fail after 4 more tries (exit {code}, {len(Bedrock.seen)} requests, waited {Bedrock.waited}): {out}")
    Bedrock.seen.clear()
    Bedrock.waited.clear()
    Bedrock.status = 403
    try:
        run(["--runs", "1", "--properties", str(props)], bodies, cases)
    finally:
        Bedrock.status = 200
    if len(Bedrock.seen) != 1 or Bedrock.waited:
        fail(f"a refused request was asked again ({len(Bedrock.seen)} requests, waited {Bedrock.waited})")


def main() -> int:
    for name in (run_gates.KEY_NAME, run_gates.REGION_NAME):
        os.environ.pop(name, None)
    server = HTTPServer(("127.0.0.1", 0), Bedrock)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    Bedrock.endpoint = f"http://127.0.0.1:{server.server_port}"
    failures = []
    checks = [check_a_run_prints_each_result_and_the_summary, check_the_body_goes_out_as_dumped,
              check_the_key_is_never_printed, check_the_key_can_come_from_the_environment, check_only_https_carries_the_key,
              check_setup_problems_stop_in_one_line, check_no_request_without_the_spend_flag, check_min_passes_sets_the_threshold, check_tool_call_count_wants_the_exact_number_of_calls,
              check_max_words_counts_the_words_after_the_tone_tag, check_the_seed_cases_are_valid, check_ab_interleaves_and_reports_the_difference,
              check_ab_skips_cases_with_the_same_request, check_the_cap_stops_the_run, check_out_keeps_every_reply_in_full,
              check_out_is_written_as_each_run_ends, check_out_never_overwrites_a_file, check_ab_lines_say_which_side,
              check_a_busy_answer_is_asked_again]
    for check in checks:
        check(lambda message, name=check.__name__: failures.append(f"{name}: {message}"))
    server.shutdown()
    for failure in failures:
        print(f"FAIL: {failure}")
    print(f"run_gates self-test: {len(checks)} checks, {len(failures)} failed")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

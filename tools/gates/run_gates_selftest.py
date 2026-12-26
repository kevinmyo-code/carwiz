"""Self-test for run_gates.py: both services as fakes on localhost, no network, a temporary dump and local.properties.

    python tools/gates/run_gates_selftest.py
"""

from __future__ import annotations

import contextlib
import io
import json
import os
import sys
from pathlib import Path

import run_gates
import services
from fake_services import BEDROCK_KEY, KEY, MODEL, STAND_IN_MODEL, STAND_IN_PATH, Services, started, workspace


def run(argv: list[str], bodies: Path, cases: Path, approved: bool = True) -> tuple[int, str]:
    out = io.StringIO()
    with contextlib.redirect_stdout(out), contextlib.redirect_stderr(out):
        try:
            code = run_gates.main(["--endpoint-url", Services.endpoint] + argv + (["--confirm-spend"] if approved else []),
                                  bodies=bodies, cases=cases, sleep=Services.waited.append)
        except SystemExit as e:
            code = e.code
    return code, out.getvalue()


HISTORY = [
    {"role": "user", "content": [{"type": "text", "text": "Is my engine OK?"}]},
    {"role": "assistant", "content": [{"type": "tool_use", "id": "call_0", "name": "read_freeze_frame", "input": {}},
                                      {"type": "tool_use", "id": "call_1", "name": "read_monitor_tests", "input": {}}]},
    {"role": "user", "content": [{"type": "tool_result", "tool_use_id": "call_0", "content": '{"result": "none"}'},
                                 {"type": "tool_result", "tool_use_id": "call_1", "content": '{"result": "none"}'}]},
    {"role": "assistant", "content": [{"type": "text", "text": "It looks fine."}]},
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
    Services.seen.clear()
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
    if len(Services.seen) != 10 or {(asked.path, asked.headers["x-api-key"], asked.headers["anthropic-version"]) for asked in Services.seen} != {("/v1/messages", KEY, "2026-10-21")}:
        fail(f"requests went wrong: {[(asked.path, asked.headers['x-api-key'] == KEY) for asked in Services.seen]}")


def dumped(bodies: Path, name: str) -> dict:
    return json.loads((bodies / f"{name}.json").read_text(encoding="utf-8"))


def check_the_body_goes_out_as_dumped_but_for_the_stream(fail):
    Services.seen.clear()
    bodies, cases, props = workspace(GATES)
    run(["--case", "G1", "--runs", "1", "--properties", str(props)], bodies, cases)
    if [asked.body for asked in Services.seen] != [{**dumped(bodies, "G1")["body"], "stream": False}]:
        fail(f"the request body is not the dumped one with no stream: {[asked.body for asked in Services.seen]}")


def check_stand_in_asks_bedrock_with_its_own_request(fail):
    Services.seen.clear()
    bodies, cases, props = workspace({"G1": GATES["G1"], "G4": GATES["G4"]}, key_lines=f"{services.BEDROCK.key_name}={BEDROCK_KEY}\n")
    code, out = run(["--stand-in", "--runs", "1", "--properties", str(props)], bodies, cases)
    if code != 0 or "G1: 1/1 passed" not in out or "calls=look_up_known_issues" not in out or "spent $0.066 of" not in out:
        fail(f"the stand-in gave exit {code}: {out}")
    got = [(asked.path, asked.headers["Authorization"], asked.body) for asked in Services.seen]
    if got != [(STAND_IN_PATH, f"Bearer {BEDROCK_KEY}", dumped(bodies, name)["stand_in"]["body"]) for name in ("G1", "G4")]:
        fail(f"the stand-in was not asked with its own request: {[(path, body) for path, _, body in got]}")
    worse, better, cases, _ = ab_folders()
    Services.seen.clear()
    code, out = run(["--stand-in", "--ab", str(worse), str(better), "--runs", "10", "--properties", str(props)], better, cases)
    if code != 0 or "old 0/10, new 10/10" not in out or {asked.path for asked in Services.seen} != {STAND_IN_PATH}:
        fail(f"--ab with --stand-in gave exit {code}: {out}")


def check_a_refusal_with_no_words_fails_and_is_paid_for(fail):
    bodies, cases, props = workspace({"R1": ("Refuse this.", {"no_tool_call": True}, None), "R2": ("Refuse this in words.", {"no_tool_call": True}, None)})
    code, out = run(["--runs", "1", "--properties", str(props)], bodies, cases)
    if code != 1 or "R1 run 1/1 FAIL refused |" not in out or "R2 run 1/1 PASS" not in out or "spent $0.060 of" not in out:
        fail(f"a refusal gave exit {code}: {out}")


def check_a_dump_from_before_the_move_is_not_sent(fail):
    Services.seen.clear()
    bodies, cases, props = workspace({"G3": GATES["G3"]})
    stand_in = dumped(bodies, "G3")["stand_in"]
    (bodies / "G3.json").write_text(json.dumps({"case": "G3", "topics": [], **stand_in}))
    for argv in ([], ["--stand-in"]):
        code, out = run(argv + ["--properties", str(props)], bodies, cases)
        if code != 2 or "dumpGates" not in out or Services.seen:
            fail(f"an old dump gave exit {code} with {argv}: {out}")


def check_the_key_is_never_printed(fail):
    bodies, cases, props = workspace(GATES)
    for argv in (["--runs", "1"], ["--stand-in", "--runs", "1"], ["--case", "nope"]):
        _, out = run(argv + ["--properties", str(props)], bodies, cases)
        if KEY in out or BEDROCK_KEY in out:
            fail(f"{argv[0]} printed the key")
    bad = KEY + "\u00e9"
    _, _, props = workspace(GATES, key_lines=f"{services.ANTHROPIC.key_name}={bad}\n")
    code, out = run(["--properties", str(props)], bodies, cases)
    if code != 2 or bad in out or KEY in out or "does not hold an API key for Anthropic" not in out:
        fail(f"a malformed key gave exit {code} or was printed: {out}")


def check_the_key_can_come_from_the_environment(fail):
    for service, argv, header, sent in ((services.ANTHROPIC, [], "x-api-key", KEY), (services.BEDROCK, ["--stand-in"], "Authorization", f"Bearer {KEY}")):
        Services.seen.clear()
        bodies, cases, props = workspace({"G3": GATES["G3"]}, key_lines="")
        os.environ[service.key_name] = KEY
        try:
            code, out = run(argv + ["--runs", "1", "--properties", str(props)], bodies, cases)
        finally:
            del os.environ[service.key_name]
        if code != 0 or [asked.headers[header] for asked in Services.seen] != [sent]:
            fail(f"the key for {service.name} in the environment was not used (exit {code}): {out}")


def check_only_https_carries_the_key(fail):
    Services.seen.clear()
    for unsafe in ("http://example.com", "ftp://127.0.0.1"):
        bodies, cases, props = workspace({"G3": GATES["G3"]})
        code, out = run(["--properties", str(props), "--endpoint-url", unsafe], bodies, cases)
        if code != 2 or "refusing" not in out or Services.seen:
            fail(f"{unsafe} was not refused before any request (exit {code}): {out}")
    _, _, props = workspace({})
    if services.ANTHROPIC.url(services.ANTHROPIC.endpoint(props, None), MODEL) != "https://api.anthropic.com/v1/messages":
        fail("Anthropic's default endpoint is wrong")
    default = services.BEDROCK.endpoint(props, None)
    if services.BEDROCK.url(default, STAND_IN_MODEL) != "https://bedrock-runtime.us-east-2.amazonaws.com/model/us.anthropic.claude-haiku-4-5-20251001-v1%3A0/converse":
        fail(f"Bedrock's default endpoint is wrong: {default}")
    props.write_text("BEDROCK_REGION=eu-west-1\n", encoding="utf-8")
    if services.BEDROCK.endpoint(props, None) != "https://bedrock-runtime.eu-west-1.amazonaws.com":
        fail("BEDROCK_REGION did not set the endpoint")
    props.write_text("BEDROCK_REGION=evil.example/x\n", encoding="utf-8")
    try:
        services.BEDROCK.endpoint(props, None)
        fail("a region that is not one was accepted")
    except services.GateError:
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
    Services.status = 403
    try:
        for name, argv in (("Anthropic", []), ("Bedrock", ["--stand-in"])):
            code, out = run(argv + ["--properties", str(props)], bodies, cases)
            if code != 2 or f"{name} refused G3 with HTTP 403" not in out.splitlines()[-1] or "Traceback" in out:
                fail(f"a key that {name} refused gave exit {code}: {out}")
    finally:
        Services.status = 200
    (cases / "G3.json").write_text(json.dumps({"name": "G3", "expect": {"reply_contains": "x"}}))
    code, out = run(["--properties", str(props)], bodies, cases)
    if code != 2 or "reply_contains" not in out:
        fail(f"an unknown expectation gave exit {code}: {out}")


def check_no_request_without_the_spend_flag(fail):
    bodies, cases, props = workspace({"G3": GATES["G3"]})
    Services.seen.clear()
    code, out = run(["--properties", str(props)], bodies, cases, approved=False)
    if code != 2 or Services.seen or "--confirm-spend" not in out:
        fail(f"a run without --confirm-spend was not refused before any request (exit {code}, {len(Services.seen)} requests): {out}")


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


def check_tool_args_reads_what_the_call_sent(fail):
    def asked(args):
        return "Switch to my F-150.", {"tool_args": args}, None
    gates = {"OK": asked({"manage_car": {"action": "^switch$", "car": "(?i)f-?150", "sure": "^true$", "name": "^$"}}),
             "WRONG": asked({"manage_car": {"action": "^delete$"}}), "LEFT_OUT": asked({"manage_car": {"vin": "."}}),
             "SENT": asked({"manage_car": {"car": "^$"}}), "NOT_CALLED": asked({"forget": {"what": "note"}})}
    bodies, cases, props = workspace(gates)
    for service in ([], ["--stand-in"]):
        code, out = run(["--runs", "1", "--properties", str(props), *service], bodies, cases)
        want = ["OK run 1/1 PASS", "WRONG run 1/1 FAIL called manage_car with", "LEFT_OUT run 1/1 FAIL called manage_car with",
                "SENT run 1/1 FAIL called manage_car with", "NOT_CALLED run 1/1 FAIL did not call forget"]
        if code != 1 or any(line not in out for line in want):
            fail(f"tool_args gave exit {code} with {service}: {out}")
    for bad in ({}, {"manage_car": {}}, ["manage_car"], {"manage_car": {"car": "("}}, {"manage_car": {"car": 150}}):
        (cases / "OK.json").write_text(json.dumps({"name": "OK", "expect": {"tool_args": bad}}))
        code, out = run(["--case", "OK", "--properties", str(props)], bodies, cases)
        if code != 2 or "tool_args" not in out:
            fail(f"tool_args {bad!r} gave exit {code}: {out}")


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
        except services.GateError as e:
            fail(str(e))


def ab_folders() -> tuple[Path, Path, Path, Path]:
    worse, cases, props = workspace({"G1": ("Is a Civic reliable?", GATES["G1"][1], None)})
    better, _, _ = workspace({"G1": GATES["G1"], "G4": GATES["G4"]})
    return worse, better, cases, props


def check_ab_interleaves_and_reports_the_difference(fail):
    Services.seen.clear()
    worse, better, cases, props = ab_folders()
    code, out = run(["--ab", str(worse), str(better), "--runs", "10", "--properties", str(props)], better, cases)
    if code != 0 or "G1: old 0/10, new 10/10, difference +100%, z +4.47, new better" not in out:
        fail(f"a better new side gave exit {code}: {out}")
    if "only in new, not compared: G4" not in out or KEY in out:
        fail(f"the unmatched case was not named, or the key was printed: {out}")
    said = [asked.said() for asked in Services.seen]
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
    Services.seen.clear()
    _, better, _, _ = ab_folders()
    same, cases, props = workspace({"G1": GATES["G1"], "G4": GATES["G4"]})
    code, out = run(["--ab", str(same), str(better), "--runs", "2", "--properties", str(props)], better, cases)
    if code != 0 or "same request on both sides, skipped: G1, G4" not in out or Services.seen:
        fail(f"identical requests were sent or not named (exit {code}, {len(Services.seen)} requests): {out}")


def check_the_cap_stops_the_run(fail):
    Services.seen.clear()
    bodies, cases, props = workspace({"G3": GATES["G3"]})
    code, out = run(["--runs", "5", "--cap", "0.05", "--properties", str(props)], bodies, cases)
    if code != 2 or len(Services.seen) != 2 or "stopped: spent $0.060 of the $0.05 cap" not in out:
        fail(f"the cap did not stop the run after the request that crossed it (exit {code}, {len(Services.seen)} requests): {out}")
    code, out = run(["--runs", "1", "--cap", "5", "--properties", str(props)], bodies, cases)
    if code != 0 or "spent $0.030 of the $5.00 cap" not in out:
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
    hot = {"case": "K1", "passed": True, "why": None, "tone": "steady", "calls": [], "args": [], "words": 28, "reply": said}
    recall = {"case": "K2", "passed": False, "why": "called look_up_known_issues", "tone": "none",
              "calls": ["look_up_known_issues"], "args": [{}], "words": 0, "reply": ""}
    want = [{**hot, "run": 1}, {**hot, "run": 2}, {**recall, "run": 1}, {**recall, "run": 2}]
    if kept(out_file) != want:
        fail(f"the kept lines are wrong: {kept(out_file)}")


def check_out_is_written_as_each_run_ends(fail):
    bodies, cases, props = workspace({"G3": GATES["G3"]})
    out_file, on_disk = props.parent / "replies.jsonl", []

    def watching(url, key, body):
        on_disk.append(len(kept(out_file)))
        return services.ANTHROPIC.ask(url, key, body)

    with contextlib.redirect_stdout(io.StringIO()):
        run_gates.main(["--endpoint-url", Services.endpoint, "--confirm-spend", "--runs", "3", "--properties", str(props),
                        "--out", str(out_file)], bodies=bodies, cases=cases, send=watching)
    if on_disk != [0, 1, 2]:
        fail(f"lines on disk before each request were {on_disk}, not one more after each run")
    stopped = props.parent / "stopped.jsonl"
    code, out = run(["--runs", "5", "--cap", "0.05", "--properties", str(props), "--out", str(stopped)], bodies, cases)
    if code != 2 or [line["run"] for line in kept(stopped)] != [1, 2]:
        fail(f"a run that stopped at the cap did not keep its two replies (exit {code}): {out}")


def check_out_never_overwrites_a_file(fail):
    Services.seen.clear()
    bodies, cases, props = workspace({"G3": GATES["G3"]}, key_lines="")
    out_file = props.parent / "replies.jsonl"
    out_file.write_text("paid for earlier\n", encoding="utf-8")
    for argv in ([], ["--ab", str(bodies), str(bodies)]):
        code, out = run(argv + ["--properties", str(props), "--out", str(out_file)], bodies, cases)
        if code != 2 or "exists" not in out or services.ANTHROPIC.key_name in out or Services.seen:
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
    Services.seen.clear()
    Services.waited.clear()
    Services.busy = [429, 500, 529]
    code, out = run(["--runs", "1", "--properties", str(props), "--out", str(out_file)], bodies, cases)
    if code != 0 or len(Services.seen) != 4 or Services.waited != [2, 4, 8] or "spent $0.030 of" not in out:
        fail(f"a busy answer was not asked again (exit {code}, {len(Services.seen)} requests, waited {Services.waited}): {out}")
    if [(line["passed"], line["reply"]) for line in kept(out_file)] != [(True, "Is it steady or flashing?")]:
        fail(f"the run was not kept once, with its reply: {kept(out_file)}")
    Services.seen.clear()
    Services.waited.clear()
    Services.busy = [503] * 5
    code, out = run(["--runs", "1", "--properties", str(props)], bodies, cases)
    if code != 1 or len(Services.seen) != 5 or Services.waited != [2, 4, 8, 16] or "G3 run 1/1 FAIL HTTP 503" not in out:
        fail(f"a run did not fail after 4 more tries (exit {code}, {len(Services.seen)} requests, waited {Services.waited}): {out}")
    Services.seen.clear()
    Services.waited.clear()
    Services.status = 403
    try:
        run(["--runs", "1", "--properties", str(props)], bodies, cases)
    finally:
        Services.status = 200
    if len(Services.seen) != 1 or Services.waited:
        fail(f"a refused request was asked again ({len(Services.seen)} requests, waited {Services.waited})")


def main() -> int:
    for name in (services.ANTHROPIC.key_name, services.BEDROCK.key_name, services.REGION_NAME):
        os.environ.pop(name, None)
    server = started()
    failures = []
    checks = [check_a_run_prints_each_result_and_the_summary, check_the_body_goes_out_as_dumped_but_for_the_stream,
              check_stand_in_asks_bedrock_with_its_own_request, check_a_refusal_with_no_words_fails_and_is_paid_for, check_a_dump_from_before_the_move_is_not_sent,
              check_the_key_is_never_printed, check_the_key_can_come_from_the_environment, check_only_https_carries_the_key,
              check_setup_problems_stop_in_one_line, check_no_request_without_the_spend_flag, check_min_passes_sets_the_threshold, check_tool_call_count_wants_the_exact_number_of_calls,
              check_tool_args_reads_what_the_call_sent, check_max_words_counts_the_words_after_the_tone_tag, check_the_seed_cases_are_valid, check_ab_interleaves_and_reports_the_difference,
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

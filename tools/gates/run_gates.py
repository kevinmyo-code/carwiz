"""Run the model gates: each case's request, several times, against Claude Haiku 5.5 on Anthropic's API, the app's model.

    ./gradlew :androidApp:dumpGates                        # writes build/gates/<case>.json from tools/gates/cases
    python tools/gates/run_gates.py --confirm-spend                        # every dumped case, 3 runs each
    python tools/gates/run_gates.py --confirm-spend --case A9 --case T1 --runs 10
    python tools/gates/run_gates.py --confirm-spend --stand-in             # Claude Haiku 4.5 on Bedrock instead
    python tools/gates/run_gates.py --confirm-spend --ab OLD_DIR NEW_DIR --case GS1 --runs 10   # two dumps, interleaved

The request bodies come from the dump, which builds them with the app's own brief, car facts and tools. Each dump holds
the Messages body that the app streams from Anthropic, and the Converse body that the app streams from the stand-in,
Claude Haiku 4.5 on Amazon Bedrock. The runner asks for one whole answer instead of a stream, and changes nothing else.
The expectations come from tools/gates/cases/<case>.json, so an edited expectation needs no new dump. The key is
ANTHROPIC_API_KEY. With --stand-in it is AWS_BEARER_TOKEN_BEDROCK, a Bedrock API key, and the region is BEDROCK_REGION,
us-east-2 by default. Each is a line of local.properties (OTTO_LOCAL_PROPERTIES or --properties) or else an environment
variable. The key is never printed, it goes only to https (or to http on this machine, through --endpoint-url), and no
redirect is followed. The run stops when the spend reaches --cap, counted from each reply's usage at the prices in
tools/gates/prices.py. An A/B skips any case whose two requests are the same, since running it would only pay
twice for noise. Without --confirm-spend the runner stops before it reads the key, because the owner approves each
paid run and its estimated cost first.
"""

from __future__ import annotations

import argparse
import json
import math
import os
import re
import sys
import time
import urllib.error
from collections import Counter
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import busy_retry
import prices
import services
import spend_approval
from services import Call, GateError, Service

REPO = Path(__file__).resolve().parents[2]
BODIES = REPO / "build" / "gates"
CASES = REPO / "tools" / "gates" / "cases"
PROPERTIES_ENV = "OTTO_LOCAL_PROPERTIES"
FATAL_STATUS = {400, 401, 403, 404}
SHOWN_CHARS = 80
Z_CLEAR = 1.96
DEFAULT_RUNS = 3
DEFAULT_CAP_USD = 2.00
SPEND_BUCKET = "gates"

TONE = re.compile(r"^\s*\[tone:\s*([A-Za-z _-]+?)\s*\]\s*")
CLOSERS = re.compile(r"(?i)\banything else\b|\blet me know\b")
EXPECTS = {"reply_matches", "reply_not_matches", "tool_called", "tool_args", "no_tool_call", "tool_call_count", "tone", "max_words"}


def checked_expect(name: str, case: dict) -> dict:
    expect = case.get("expect")
    if not isinstance(expect, dict) or not expect:
        raise GateError(f"case {name} has no expect")
    unknown = set(expect) - EXPECTS
    if unknown:
        raise GateError(f"case {name} expects {', '.join(sorted(unknown))}; known: {', '.join(sorted(EXPECTS))}")
    for rule in ("reply_matches", "reply_not_matches"):
        for pattern in expect.get(rule, []):
            try:
                re.compile(pattern)
            except re.error as e:
                raise GateError(f"case {name}: {rule} {pattern!r} is not a regex ({e})") from None
    checked_tool_args(name, expect.get("tool_args"))
    counts = expect.get("tool_call_count")
    if counts is not None and (not isinstance(counts, dict) or not counts
                               or not all(type(n) is int and n >= 0 for n in counts.values())):
        raise GateError(f"case {name}: tool_call_count maps each tool name to a whole number from 0")
    max_words = expect.get("max_words")
    if max_words is not None and (type(max_words) is not int or max_words < 1):
        raise GateError(f"case {name}: max_words must be a whole number from 1")
    min_passes = case.get("min_passes")
    if min_passes is not None and (not isinstance(min_passes, int) or min_passes < 1):
        raise GateError(f"case {name}: min_passes must be a whole number from 1")
    return expect


def checked_tool_args(name: str, wanted: object) -> None:
    if wanted is None:
        return
    if not isinstance(wanted, dict) or not wanted or not all(isinstance(args, dict) and args for args in wanted.values()):
        raise GateError(f"case {name}: tool_args maps each tool name to its arguments, each with a regex")
    for tool, args in wanted.items():
        for arg, pattern in args.items():
            try:
                re.compile(pattern)
            except (re.error, TypeError) as e:
                raise GateError(f"case {name}: tool_args {tool} {arg} {pattern!r} is not a regex ({e})") from None


def priced_model(name: str, model: str) -> str:
    if model not in prices.PER_MILLION:
        raise GateError(f"{name}: no price for {model}; add it to tools/gates/prices.py")
    return model


def request_to(service: Service, name: str, dump: dict) -> tuple[str, dict]:
    if "stand_in" not in dump:
        raise GateError(f"{name} was dumped before Otto moved to Anthropic; run ./gradlew :androidApp:dumpGates")
    picked = dump["stand_in"] if service is services.BEDROCK else dump
    return priced_model(name, picked["model"]), picked["body"]


def load(bodies: Path, cases: Path, wanted: list[str], service: Service, endpoint_url: str) -> list[dict]:
    """Every dumped case, or the --case ones, each with its URL, model and body for the service, and its expectations."""
    names = wanted or sorted(p.stem for p in bodies.glob("*.json"))
    if not names:
        raise GateError(f"no dumped case in {bodies}; run ./gradlew :androidApp:dumpGates")
    gates = []
    for name in names:
        dumped, case = bodies / f"{name}.json", cases / f"{name}.json"
        if not dumped.is_file():
            raise GateError(f"{name} is not dumped in {bodies}; run ./gradlew :androidApp:dumpGates")
        if not case.is_file():
            raise GateError(f"{name} is dumped but {case} is gone; dump again")
        dump, spec = json.loads(dumped.read_text(encoding="utf-8")), json.loads(case.read_text(encoding="utf-8"))
        model, body = request_to(service, name, dump)
        gates.append({"name": name, "service": service.name, "url": service.url(endpoint_url, model), "model": model,
                      "body": body, "expect": checked_expect(name, spec), "min_passes": spec.get("min_passes")})
    return gates


def tone_of(reply: str) -> tuple[str, str]:
    """The reply's tone tag, or "none", and the words after it."""
    found = TONE.match(reply)
    return (found.group(1).strip().lower(), reply[found.end():]) if found else ("none", reply.strip())


def word_count(words: str) -> int:
    return len(words.split())


def fits(call: Call, wanted: dict[str, str]) -> bool:
    """Whether each regex finds its argument in the call. An argument that the call left out reads as empty text."""
    said = {arg: value if isinstance(value, str) else json.dumps(value) for arg, value in call.args.items()}
    return all(re.search(pattern, said.get(arg, "")) for arg, pattern in wanted.items())


def failed(expect: dict, words: str, tone: str, called: list[Call]) -> str | None:
    """Why a run failed its expectations, or None when it passed."""
    calls = [call.tool for call in called]
    for pattern in expect.get("reply_matches", []):
        if not re.search(pattern, words):
            return f"missed /{pattern}/"
    for pattern in expect.get("reply_not_matches", []):
        hit = re.search(pattern, words)
        if hit:
            return f"said {hit.group(0)!r}"
    if "tool_called" in expect and expect["tool_called"] not in calls:
        return f"did not call {expect['tool_called']}"
    for tool, args in expect.get("tool_args", {}).items():
        sent = [call for call in called if call.tool == tool]
        if not sent:
            return f"did not call {tool}"
        if not any(fits(call, args) for call in sent):
            return f"called {tool} with {json.dumps([call.args for call in sent], ensure_ascii=False)}"
    if expect.get("no_tool_call") and calls:
        return f"called {', '.join(calls)}"
    for tool, wanted in expect.get("tool_call_count", {}).items():
        if calls.count(tool) != wanted:
            return f"called {tool} {calls.count(tool)} times, wanted {wanted}"
    if "tone" in expect and tone not in expect["tone"]:
        return f"tone {tone}, wanted {' or '.join(expect['tone'])}"
    if "max_words" in expect and word_count(words) > expect["max_words"]:
        return f"said {word_count(words)} words, wanted at most {expect['max_words']}"
    return None


def passes_needed(min_passes: int | None, runs: int) -> int:
    """Every run without min_passes; with it, min_passes, or all but one run when there are fewer runs."""
    if min_passes is None:
        return runs
    return min_passes if runs > min_passes else max(1, runs - 1)


def one_run(gate: dict, key: str, send, ledger: prices.Ledger) -> tuple[str | None, str, str, list[Call]]:
    """One run, refused once the ledger is at its cap: why it failed or None, the words, the tone and the tools."""
    ledger.check()
    try:
        reply, calls, converse_usage, refused_without_words = send(gate["url"], key, gate["body"])
        ledger.charge(SPEND_BUCKET, gate["model"], converse_usage)
    except urllib.error.HTTPError as e:
        if e.code in FATAL_STATUS:
            said = e.read().decode("utf-8", "replace")[:SHOWN_CHARS]
            raise GateError(f"{gate['service']} refused {gate['name']} with HTTP {e.code}: {said}") from None
        reply, calls, why = "", [], f"HTTP {e.code}"
    except (urllib.error.URLError, OSError, ValueError, KeyError) as e:
        reply, calls, why = "", [], f"{type(e).__name__}: {e}"[:SHOWN_CHARS]
    else:
        why = "refused" if refused_without_words else None
    tone, words = tone_of(reply)
    return why or failed(gate["expect"], words, tone, calls), words, tone, calls


def run_line(label: str, run: int, runs: int, why: str | None, words: str, tone: str, calls: list[Call]) -> str:
    called = f" calls={','.join(call.tool for call in calls)}" if calls else ""
    return (f"{label} run {run}/{runs} {'PASS' if why is None else 'FAIL'} {why or 'ok'} | words={word_count(words)} "
            f"closers={len(CLOSERS.findall(words))} tone={tone}{called} | {words[:SHOWN_CHARS]!r}")


def new_file(out: Path | None) -> None:
    if out:
        out.parent.mkdir(parents=True, exist_ok=True)
        out.open("x").close()


def keep(out: Path | None, case: dict, run: int, why: str | None, words: str, tone: str, calls: list[Call]) -> None:
    if out is None:
        return
    line = {**case, "run": run, "passed": why is None, "why": why, "tone": tone, "calls": [call.tool for call in calls], "args": [call.args for call in calls],
            "words": word_count(words), "reply": words}
    with out.open("a", encoding="utf-8") as kept:
        kept.write(json.dumps(line, ensure_ascii=False) + "\n")


def run_case(gate: dict, runs: int, key: str, send, ledger: prices.Ledger, out: Path | None) -> bool:
    passes, closers, lengths, tones = 0, 0, [], Counter()
    for run in range(1, runs + 1):
        why, words, tone, calls = one_run(gate, key, send, ledger)
        keep(out, {"case": gate["name"]}, run, why, words, tone, calls)
        passes += why is None
        closers += len(CLOSERS.findall(words))
        lengths.append(word_count(words))
        tones[tone] += 1
        print(run_line(gate["name"], run, runs, why, words, tone, calls))
    needed = passes_needed(gate["min_passes"], runs)
    shown_tones = ", ".join(f"{t} {n}" for t, n in sorted(tones.items()))
    print(f"{gate['name']}: {passes}/{runs} passed (needs {needed}); closers {closers}; "
          f"words mean {sum(lengths) / runs:.0f}, max {max(lengths)}; tones {shown_tones}")
    return passes >= needed


def two_proportion_z(old_passes: int, new_passes: int, runs: int) -> float:
    """The pooled two-proportion z of new against old over the same number of runs; 0 when both are all or none."""
    pooled = (old_passes + new_passes) / (2 * runs)
    spread = math.sqrt(pooled * (1 - pooled) * 2 / runs)
    return 0.0 if spread == 0 else (new_passes - old_passes) / runs / spread


def verdict(z: float) -> str:
    return "new worse" if z <= -Z_CLEAR else "new better" if z >= Z_CLEAR else "no clear difference"


def ab_case(old: dict, new: dict, runs: int, key: str, send, ledger: prices.Ledger, out: Path | None) -> float:
    """Runs old and new in turn, swapping which goes first each run, and prints both pass rates and their z."""
    passed = {"old": 0, "new": 0}
    for run in range(1, runs + 1):
        order = (("old", old), ("new", new)) if run % 2 else (("new", new), ("old", old))
        for label, gate in order:
            why, words, tone, calls = one_run(gate, key, send, ledger)
            keep(out, {"case": gate["name"], "side": label}, run, why, words, tone, calls)
            passed[label] += why is None
            print(run_line(f"{gate['name']} {label}", run, runs, why, words, tone, calls))
    z = two_proportion_z(passed["old"], passed["new"], runs)
    print(f"{old['name']}: old {passed['old']}/{runs}, new {passed['new']}/{runs}, "
          f"difference {(passed['new'] - passed['old']) / runs:+.0%}, z {z:+.2f}, {verdict(z)}")
    return z


def load_pair(old_dir: Path, new_dir: Path, cases: Path, wanted: list[str], service: Service, endpoint_url: str) -> list[tuple[dict, dict]]:
    """The cases dumped in both folders, or the --case ones, which must be in both, less those with the same request."""
    if wanted:
        names = wanted
    else:
        old_names, new_names = ({p.stem for p in d.glob("*.json")} for d in (old_dir, new_dir))
        for side, only in (("old", old_names - new_names), ("new", new_names - old_names)):
            if only:
                print(f"only in {side}, not compared: {', '.join(sorted(only))}")
        names = sorted(old_names & new_names)
        if not names:
            raise GateError(f"no case is dumped in both {old_dir} and {new_dir}")
    pairs = list(zip(*(load(folder, cases, names, service, endpoint_url) for folder in (old_dir, new_dir))))
    same = [old["name"] for old, new in pairs if old["body"] == new["body"]]
    if same:
        print(f"same request on both sides, skipped: {', '.join(same)}")
    return [(old, new) for old, new in pairs if old["body"] != new["body"]]


def arguments(argv: list[str]) -> argparse.Namespace:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--case", action="append", default=[], help="run only this case; repeat for more")
    ap.add_argument("--runs", type=int, default=DEFAULT_RUNS, help=f"runs per case (default {DEFAULT_RUNS})")
    ap.add_argument("--cap", type=float, default=DEFAULT_CAP_USD,
                    help=f"stop once this many US dollars are spent (default {DEFAULT_CAP_USD:.2f})")
    ap.add_argument("--ab", nargs=2, type=Path, metavar=("OLD_DIR", "NEW_DIR"),
                    help="run each case's request from both dump folders in turn and compare their pass rates")
    ap.add_argument("--stand-in", action="store_true", help="ask the stand-in, Claude Haiku 4.5 on Bedrock, instead of Claude Haiku 5.5 on Anthropic's API")
    ap.add_argument("--properties", type=Path, default=Path(os.environ.get(PROPERTIES_ENV, REPO / "local.properties")),
                    help=f"the local.properties that holds {services.ANTHROPIC.key_name}, or {services.BEDROCK.key_name} and {services.REGION_NAME} (default ${PROPERTIES_ENV} or the repository's)")
    ap.add_argument("--endpoint-url", help="send to this endpoint instead of the service's own; https, or http on this machine")
    ap.add_argument("--out", type=Path, metavar="FILE",
                    help="keep each run in this new file, one JSON object a line, with the whole reply")
    spend_approval.add_flag(ap)
    args = ap.parse_args(argv)
    spend_approval.require(ap, args)
    if args.runs < 1:
        ap.error("--runs must be at least 1")
    if args.cap <= 0:
        ap.error("--cap must be above 0")
    if args.out and args.out.exists():
        ap.error(f"--out {args.out} exists; name a new file")
    return args


def main_ab(args: argparse.Namespace, service: Service, cases: Path, send, ledger: prices.Ledger) -> int:
    pairs = load_pair(args.ab[0], args.ab[1], cases, args.case, service, service.endpoint(args.properties, args.endpoint_url))
    key = service.read_key(args.properties)
    new_file(args.out)
    print(f"{len(pairs)} cases, {args.runs} runs each of old {args.ab[0]} and new {args.ab[1]}; "
          f"key read from {args.properties}")
    worse = [old["name"] for old, new in pairs if ab_case(old, new, args.runs, key, send, ledger, args.out) <= -Z_CLEAR]
    print(f"ab: {len(pairs)} cases compared" + (f"; new clearly worse on: {', '.join(worse)}" if worse else
                                                "; new is clearly worse on none"))
    return 1 if worse else 0


def main(argv: list[str], bodies: Path = BODIES, cases: Path = CASES, send=None, sleep=time.sleep) -> int:
    args = arguments(argv)
    service = services.BEDROCK if args.stand_in else services.ANTHROPIC
    send = busy_retry.asking_again(send or service.ask, sleep)
    ledger = prices.Ledger(cap_usd=args.cap)
    try:
        if args.ab:
            code = main_ab(args, service, cases, send, ledger)
            print(spent(ledger))
            return code
        gates = load(bodies, cases, args.case, service, service.endpoint(args.properties, args.endpoint_url))
        key = service.read_key(args.properties)
        new_file(args.out)
        print(f"{len(gates)} cases, {args.runs} runs each; key read from {args.properties}")
        below = [gate["name"] for gate in gates if not run_case(gate, args.runs, key, send, ledger, args.out)]
    except prices.OverBudget as e:
        print(f"stopped: {e}")
        return 2
    except GateError as e:
        print(f"stopped: {e}")
        return 2
    except (OSError, ValueError, KeyError, TypeError) as e:
        print(f"stopped: {type(e).__name__}: {e}")
        return 2
    print(f"gates: {len(gates) - len(below)} of {len(gates)} cases passed" + (f"; below threshold: {', '.join(below)}" if below else ""))
    print(spent(ledger))
    return 1 if below else 0


def spent(ledger: prices.Ledger) -> str:
    return f"spent ${ledger.total():.3f} of the ${ledger.cap_usd:.2f} cap"


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

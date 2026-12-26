#!/usr/bin/env python3
"""Time language models on Otto's own request, against Claude Haiku 4.5 on Amazon Bedrock, the control.

    ./gradlew :androidApp:dumpGates
    python tools/bench/model_speed/run.py --confirm-spend
    python tools/bench/model_speed/run.py --confirm-spend --models haiku-5.5-anthropic --answers --cap 0.50
    python tools/bench/model_speed/run.py --confirm-spend --models haiku-5.5-anthropic --alone --answers --brief lines.txt

The first run asks every model the questions of questions.json, one after another, inside the same dumped call about a
made-up car. Each question goes to each model in turn, and another model goes first each time. Each service keeps one
connection open, as a call does. The run prints when the first word and the first whole sentence came. Otto's voice
starts on a whole sentence, so the first sentence is the time to compare. The second run sends the model gates once, and
checks each answer with the gate's own expectations. With --models, only the control and the ones named take part. The
third run tries a wording: it leaves the control out, and adds the lines of a file to the end of the brief.

The control was Otto's model until 2026-12-23 and is his stand-in now. It stays the control so that a new run compares
with the past ones. Every model gets the stand-in's request from the dump. The control signs in with the AWS CLI's login.
The other services need the settings that models.py names, each a line of --properties or an environment variable. A
model with no settings is left out. The questions cost about $0.12 for the six models. The gates cost about $0.21 on the
control when the prompt cache holds, and up to $0.71 when it does not. On Haiku 5.5 they cost about $0.02.
A run stops when its spend reaches --cap, and prints what it has.
"""

from __future__ import annotations

import argparse
import dataclasses
import json
import os
import random
import statistics
import sys
import uuid
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
sys.path[:0] = [str(REPO / "tools"), str(REPO / "tools" / "gates")]
import aws_login
import prices
import run_gates
import services
import spend_approval
from line import Line, Refused, Timed
from models import CONTROL, MODELS, Model
from services import Call

QUESTIONS = Path(__file__).with_name("questions.json")
CALL = "M3"
ASKED_IN_CALL = "How often should I rotate the tires?"
DEFAULT_CAP_USD = 0.20
SPEED, ANSWERS = "speed", "answers"
MOST_FAILED = 3
RESAMPLES = 10_000


def settings(properties: Path, profile: str) -> dict:
    """Every setting that is there. A file that Notepad saved may start with a byte order mark."""
    names = {name for model in MODELS.values() for name in model.needs} - {"AWS_LOGIN"}
    lines = properties.read_text(encoding="utf-8-sig").splitlines() if properties.is_file() else []
    written = {name.strip(): value.strip() for name, _, value in (line.partition("=") for line in lines)}
    found = {name: written.get(name) or os.environ.get(name, "").strip() for name in names}
    return {"AWS_LOGIN": aws_login.Login(profile), "SESSION": f"speed-{uuid.uuid4()}", **{name: value for name, value in found.items() if value}}


def asking(converse: dict, question: str) -> dict:
    """The dumped call with another last question. The app's live data stays under it."""
    *before, last = converse["messages"]
    text = last["content"][0]["text"]
    if ASKED_IN_CALL not in text:
        raise SystemExit(f"gate {CALL} no longer ends with {ASKED_IN_CALL!r}")
    return {**converse, "messages": [*before, {"role": "user", "content": [{"text": text.replace(ASKED_IN_CALL, question)}]}]}


def with_brief(converse: dict, lines: str) -> dict:
    """The same request with more lines at the end of the brief, inside the part that the prompt cache keeps."""
    *brief, mark = converse["system"]
    return {**converse, "system": [*brief, {"text": lines}, mark]}


def repeated(gates: list[dict], runs: int) -> list[dict]:
    return gates if runs == 1 else [{**gate, "name": f"{gate['name']} #{run}"} for run in range(1, runs + 1) for gate in gates]


def in_turn(lines: list[Line], number: int) -> list[Line]:
    first = number % len(lines)
    return lines[first:] + lines[:first]


class Bench:
    def __init__(self, lines: list[Line], ledger: prices.Ledger) -> None:
        self.lines, self.ledger = lines, ledger
        self.rows: list[dict] = []
        self.passed: dict[str, dict[str, bool]] = {line.model.name: {} for line in lines}
        self.has_control = CONTROL in self.passed

    def ask(self, line: Line, item: str, converse: dict) -> Timed:
        self.ledger.check()
        timed = line.ask(converse)
        usd = self.ledger.charge(line.model.name, line.model.id, timed.usage)
        self.rows.append({"model": line.model.name, "item": item, "usd": usd, **dataclasses.asdict(timed)})
        return timed

    def failed(self, line: Line, item: str, why: Exception) -> None:
        print(f"{line.model.name} failed on {item!r}: {why}", flush=True)
        self.rows.append({"model": line.model.name, "item": item, "failed": f"{type(why).__name__}: {why}"})
        given_up = isinstance(why, Refused) or sum("failed" in row for row in self.rows if row["model"] == line.model.name) >= MOST_FAILED
        if given_up:
            self.lines.remove(line)
            left = {other.model.name for other in self.lines}
            if not left or self.has_control and (CONTROL not in left or left == {CONTROL}):
                raise SystemExit("too few models answer, so there is nothing to compare")

    def questions(self, converse: dict, asked: list[str]) -> None:
        for line in list(self.lines):
            try:
                self.ask(line, "warm up", asking(converse, "Hi."))
            except (Refused, OSError) as e:
                self.failed(line, "warm up", e)
        for number, question in enumerate(asked):
            for line in in_turn(self.lines, number):
                try:
                    timed = self.ask(line, question, asking(converse, question))
                    print(f"{number + 1:>2} {line.model.name:<20} first word {timed.words_ms} ms, first sentence {timed.sentence_ms} ms, "
                          f"all {timed.total_ms} ms{' called ' + ', '.join(timed.calls) if timed.calls else ''}", flush=True)
                except (Refused, OSError) as e:
                    self.failed(line, question, e)

    def gates(self, gates: list[dict]) -> None:
        for number, gate in enumerate(gates):
            for line in in_turn(self.lines, number):
                try:
                    timed = self.ask(line, gate["name"], gate["body"])
                except (Refused, OSError) as e:
                    self.failed(line, gate["name"], e)
                    continue
                tone, words = run_gates.tone_of(timed.text)
                calls = [Call(name, {}) for name in timed.calls]
                why = run_gates.failed(gate["expect"], words, tone, calls)
                self.passed[line.model.name][gate["name"]] = why is None
                print(run_gates.run_line(f"{gate['name']} {line.model.name}", 1, 1, why, words, tone, calls), flush=True)


def middle(values: list[float]) -> str:
    return f"{statistics.median(values):.0f}" if values else "-"


def slow(values: list[float]) -> str:
    """The time that nine replies in ten beat."""
    return f"{sorted(values)[max(0, -(-len(values) * 9 // 10) - 1)]:.0f}" if values else "-"


def against_control(rows: list[dict], name: str) -> str:
    """How much later the model's first sentence came than the control's, over the items that both answered in words."""
    theirs, control = ({row["item"]: row["sentence_ms"] for row in rows if row["model"] == model and row.get("sentence_ms")} for model in (name, CONTROL))
    gaps = [theirs[item] - control[item] for item in sorted(theirs.keys() & control.keys())]
    if len(gaps) < 2:
        return f"{name}: too few replies to compare"
    chance = random.Random(0)
    medians = sorted(statistics.median(chance.choices(gaps, k=len(gaps))) for _ in range(RESAMPLES))
    low, high = medians[RESAMPLES // 40], medians[-RESAMPLES // 40]
    return f"{name}: first sentence against the control's {statistics.median(gaps):+.0f} ms (95% range {low:+.0f} to {high:+.0f}, {len(gaps)} pairs)"


def report(rows: list[dict], trips: dict[str, int], ledger: prices.Ledger) -> list[str]:
    timed = [row for row in rows if row["item"] != "warm up"]
    lines = [f"{'model':<20} {'replies':>7} {'failed':>6} {'tool':>4} {'trip':>5} {'word':>6} {'sentence':>9} {'slowest':>8} {'all':>6} {'in':>6} {'cached':>6} {'out':>4} {'usd':>7}"]
    for name, trip in trips.items():
        mine = [row for row in timed if row["model"] == name]
        said = [row for row in mine if "failed" not in row]
        sentences = [row["sentence_ms"] for row in said if row["sentence_ms"]]
        usage = [prices.converse_usage(row["usage"]) for row in said]
        lines.append(f"{name:<20} {len(said):>7} {len(mine) - len(said):>6} {sum(bool(row['calls']) for row in said):>4} {trip:>5} "
                     f"{middle([row['words_ms'] for row in said if row['words_ms']]):>6} {middle(sentences):>9} {slow(sentences):>8} "
                     f"{middle([row['total_ms'] for row in said]):>6} {middle([sum(each.values()) - each['output'] for each in usage]):>6} "
                     f"{middle([each['cache_read'] for each in usage]):>6} {middle([each['output'] for each in usage]):>4} {ledger.spent.get(name, 0):>7.4f}")
    served = [row["server_ms"] for row in timed if row.get("server_ms")]
    if CONTROL not in trips:
        return lines
    return [*lines, f"Amazon's own time for a whole reply: {middle(served)} ms", *(against_control(timed, name) for name in trips if name != CONTROL)]


def compared(passed: dict[str, dict[str, bool]]) -> list[str]:
    if CONTROL not in passed:
        return [f"{name}: {sum(cases.values())} of {len(cases)} cases passed. Failed: {', '.join(case for case, ok in cases.items() if not ok) or 'none'}"
                for name, cases in passed.items() if cases]
    control, lines = passed[CONTROL], []
    for name, theirs in passed.items():
        both = control.keys() & theirs.keys()
        if name == CONTROL or not both:
            continue
        old, new = sum(control[case] for case in both), sum(theirs[case] for case in both)
        lost, won = (sorted(case for case in both if had[case] and not has[case]) for had, has in ((control, theirs), (theirs, control)))
        lines.append(f"{name}: {new} of {len(both)} cases passed, the control {old}. {run_gates.verdict(run_gates.two_proportion_z(old, new, len(both)))}")
        lines.append(f"  only the control passed: {', '.join(lost) or 'none'}; only {name} passed: {', '.join(won) or 'none'}")
    return lines


def chosen(found: dict, named: list[str], alone: bool, models: dict[str, Model]) -> list[Model]:
    ready = []
    for model in models.values():
        missing = [name for name in model.needs if name not in found]
        if model.name == CONTROL and alone or model.name != CONTROL and named and model.name not in named:
            continue
        if missing:
            print(f"left out {model.name}: no {' and no '.join(missing)}")
        else:
            ready.append(model)
    if not ready or not alone and len(ready) < 2:
        raise SystemExit("no model to ask" if alone else "no other model to compare with")
    return ready


def main(argv: list[str], models: dict[str, Model] = MODELS) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--models", nargs="+", metavar="MODEL", default=[], choices=[name for name in models if name != CONTROL],
                        help=f"compare only these with {CONTROL}: {', '.join(name for name in models if name != CONTROL)}")
    parser.add_argument("--alone", action="store_true", help=f"leave {CONTROL} out")
    parser.add_argument("--answers", action="store_true", help="check the answers to the model gates instead of timing the questions")
    parser.add_argument("--case", action="append", default=[], help="with --answers, check only this gate; repeat for more")
    parser.add_argument("--runs", type=int, default=1, help="with --answers, how often each gate is asked (default 1)")
    parser.add_argument("--brief", type=Path, help="a text file whose lines are added to the end of the brief")
    parser.add_argument("--questions", type=Path, default=QUESTIONS, help="a JSON list of other questions to ask inside the same call")
    parser.add_argument("--cap", type=float, default=DEFAULT_CAP_USD, help=f"stop at this many US dollars (default {DEFAULT_CAP_USD:.2f})")
    parser.add_argument("--properties", type=Path, default=REPO / "local.properties")
    parser.add_argument("--aws-profile", default="carwiz")
    parser.add_argument("--out", type=Path, default=REPO / "build" / "model_speed")
    spend_approval.add_flag(parser)
    args = parser.parse_args(argv)
    spend_approval.require(parser, args)

    kind = ANSWERS if args.answers else SPEED
    gates = run_gates.load(run_gates.BODIES, run_gates.CASES, args.case if args.answers else [CALL], services.BEDROCK, "")
    if unread := [gate["name"] for gate in gates if "tool_args" in gate["expect"]]:
        print(f"skipped, because this bench reads no tool arguments: {', '.join(unread)}")
        gates = [gate for gate in gates if gate["name"] not in unread]
    if args.brief:
        lines = args.brief.read_text(encoding="utf-8-sig").strip()
        gates = [{**gate, "body": with_brief(gate["body"], lines)} for gate in gates]
    found = settings(args.properties, args.aws_profile)
    bench = Bench([Line(model, found) for model in chosen(found, args.models, args.alone, models)], prices.Ledger(cap_usd=args.cap))
    trips = {line.model.name: line.trip_ms() for line in bench.lines}
    try:
        if args.answers:
            bench.gates(repeated(gates, args.runs))
        else:
            bench.questions(gates[0]["body"], json.loads(args.questions.read_text(encoding="utf-8-sig")))
    except prices.OverBudget as e:
        print(f"stopped: {e}")
    finally:
        args.out.mkdir(parents=True, exist_ok=True)
        (args.out / f"{kind}.json").write_text(json.dumps(bench.rows, indent=1), encoding="utf-8")
    print(*report(bench.rows, trips, bench.ledger), *compared(bench.passed), *bench.ledger.lines(), sep="\n")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

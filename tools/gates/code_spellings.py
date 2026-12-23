"""Count how the text model spells trouble codes in its replies, so the call screen's code matcher can cover them.

    ./gradlew :androidApp:dumpGates                        # writes build/gates/<case>.json
    python tools/gates/code_spellings.py --confirm-spend   # every dumped case whose request names a code, 5 runs each
    python tools/gates/code_spellings.py --confirm-spend --case C3 --case GS1 --runs 40

Each reply is searched for code mentions: a capital P, B, C or U followed by digits, the letter O, or number
words, joined by spaces or hyphens. Each mention is reduced to a shape, with each digit as 9, "zero" and "oh" kept, and
each other number word as its kind (one, teen, ten), so "P0420" and "P0300" share the shape P9999. The tally lists each shape, its count and examples.
The request goes to Claude Haiku 5.5 on Anthropic's API, the model that Otto uses, with run_gates.py's own key handling.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from collections import Counter, defaultdict
from pathlib import Path

import run_gates
import services
from run_gates import spend_approval

ONES = "zero one two three four five six seven eight nine".split()
TEENS = "ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen".split()
TENS = "twenty thirty forty fifty sixty seventy eighty ninety".split()
BIG = ["hundred", "thousand"]
WORD_KIND = {**{w: "one" for w in ONES[1:]}, **{w: "teen" for w in TEENS}, **{w: "ten" for w in TENS},
             **{w: w for w in BIG + ["zero", "oh"]}}
PIECE = r"(?:\d+|(?:O|" + "|".join(sorted(WORD_KIND, key=len, reverse=True)) + r")(?![a-z]))"
MENTION = re.compile(r"\b[PBCU](?:\d+|[ -]" + PIECE + r")(?:[ -]?" + PIECE + r")*s?\b", re.IGNORECASE)
NAMED_CODE = re.compile(r"\b[PBCU][0-9A-F]{4}\b")
EXAMPLES = 3
DEFAULT_RUNS = 5


def mentions(reply: str) -> list[str]:
    """Each span that reads as a code: a system letter then at least two digit pieces, or a written code."""
    found = []
    for match in MENTION.finditer(reply):
        span = match.group(0)
        if not span[0].isupper():
            continue
        if len(re.findall(r"\d", span)) >= 4 or len(re.findall(r"[ -]", span)) >= 2:
            found.append(span)
    return found


def shape(span: str) -> str:
    """The span with each digit as 9, a letter O standing for zero as O, and each number word as its kind."""
    plural = span.endswith(("s", "S")) and span[-2].isdigit()
    body = span[1:-1] if plural else span[1:]

    def piece(match: re.Match) -> str:
        word = match.group(0)
        if word.isdigit():
            return "9" * len(word)
        return "O" if word in ("O", "o") else "<" + WORD_KIND[word.lower()] + ">"

    return span[0] + re.sub(PIECE, piece, body, flags=re.IGNORECASE) + ("s" if plural else "")


def names_a_code(gate: dict) -> bool:
    return bool(NAMED_CODE.search(json.dumps(gate["body"])))


def tally(gates: list[dict], runs: int, key: str, send) -> tuple[Counter, dict, int]:
    shapes, examples, replies = Counter(), defaultdict(list), 0
    for gate in gates:
        for _ in range(runs):
            try:
                words, *_ = send(gate["url"], key, gate["body"])
            except Exception as e:  # CONSTRAINT: one failed request must not end a long tally.
                print(f"{gate['name']}: request failed: {type(e).__name__}")
                continue
            replies += 1
            for span in mentions(words):
                kind = shape(span)
                shapes[kind] += 1
                if len(examples[kind]) < EXAMPLES and span not in examples[kind]:
                    examples[kind].append(span)
    return shapes, examples, replies


def main(argv: list[str], bodies: Path = run_gates.BODIES, cases: Path = run_gates.CASES, send=services.ANTHROPIC.ask) -> int:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("--case", action="append", default=[], help="run only this case; repeat for more")
    ap.add_argument("--runs", type=int, default=DEFAULT_RUNS, help=f"runs per case (default {DEFAULT_RUNS})")
    ap.add_argument("--properties", type=Path, default=run_gates.REPO / "local.properties")
    ap.add_argument("--endpoint-url", help="send to this endpoint instead of Anthropic's; https, or http on this machine")
    spend_approval.add_flag(ap)
    args = ap.parse_args(argv)
    spend_approval.require(ap, args)
    try:
        endpoint = services.ANTHROPIC.endpoint(args.properties, args.endpoint_url)
        gates = [g for g in run_gates.load(bodies, cases, args.case, services.ANTHROPIC, endpoint) if args.case or names_a_code(g)]
        key = services.ANTHROPIC.read_key(args.properties)
    except (services.GateError, OSError) as e:
        print(f"stopped: {e}")
        return 2
    print(f"{len(gates)} cases ({', '.join(g['name'] for g in gates)}), {args.runs} runs each")
    shapes, examples, replies = tally(gates, args.runs, key, send)
    print(f"{replies} replies, {sum(shapes.values())} code mentions")
    for kind, count in shapes.most_common():
        print(f"{count:5}  {kind:24}  {' | '.join(examples[kind])}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

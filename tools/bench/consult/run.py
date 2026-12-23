#!/usr/bin/env python3
"""Time the deeper look on Claude Opus 5.6 and price each answer.

    python tools/bench/consult/run.py --confirm-spend --properties keys.txt --out consults.json

It sends each case of cases.json at each effort level, --runs times. The instruction comes from ConsultAsk in the
backend. The model, the headers, and the request shape are copied from backend/app/anthropic/opus_consult.rb. The key
is the ANTHROPIC_API_KEY line of --properties, or the environment variable. The default 12 requests cost $0.15 on
2026-12-23. A run stops when one more request could pass --cap.
"""

from __future__ import annotations

import argparse
import json
import os
import re
import statistics
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
sys.path.insert(0, str(REPO / "tools"))
import spend_approval

CASES = Path(__file__).with_name("cases.json")
CONSULT_ASK = REPO / "backend/app/models/consult_ask.rb"
URL = "https://api.anthropic.com/v1/messages"
MODEL = "claude-opus-5-6"
HEADERS = {"content-type": "application/json", "anthropic-version": "2026-10-21", "anthropic-beta": "server-side-fallback-2026-07-01"}
MAX_TOKENS = 8_192
USD_PER_MILLION = {"input_tokens": 4.00, "output_tokens": 20.00, "cache_creation_input_tokens": 5.00, "cache_read_input_tokens": 0.20}
MOST_USD_A_REQUEST = 0.20
TIMEOUT_S = 90


def instruction() -> str:
    written = re.search(r'INSTRUCTION = ((?:"[^"]*"[\s\\]*)+)', CONSULT_ASK.read_text(encoding="utf-8")).group(1)
    return "".join(re.findall(r'"([^"]*)"', written))


def key_of(properties: Path | None) -> str:
    lines = properties.read_text(encoding="utf-8-sig").splitlines() if properties else []
    settings = {name.strip(): value.strip() for name, _, value in (line.partition("=") for line in lines)}
    key = settings.get("ANTHROPIC_API_KEY") or os.environ.get("ANTHROPIC_API_KEY", "").strip()
    return key or sys.exit("no ANTHROPIC_API_KEY in --properties or the environment")


def request_body(system: str, case: dict, effort: str) -> bytes:
    prompt = "\n".join(case["facts"]) + f"\n\nOwner asks: {case['question']}"
    return json.dumps({
        "model": MODEL, "max_tokens": MAX_TOKENS, "system": system, "messages": [{"role": "user", "content": prompt}],
        "output_config": {"effort": effort}, "fallbacks": "default",
    }).encode()


def ask(key: str, body: bytes) -> tuple[int, dict]:
    started = time.monotonic()
    request = urllib.request.Request(URL, body, {**HEADERS, "x-api-key": key})
    try:
        with urllib.request.urlopen(request, timeout=TIMEOUT_S) as response:
            reply = json.load(response)
    except urllib.error.HTTPError as e:
        sys.exit(f"Anthropic answered {e.code}: {e.read().decode(errors='replace')[:500]}")
    return round((time.monotonic() - started) * 1000), reply


def cost(usage: dict) -> float:
    return sum(rate * (usage.get(name) or 0) for name, rate in USD_PER_MILLION.items()) / 1_000_000


def main() -> None:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--properties", type=Path, help="a file with an ANTHROPIC_API_KEY=... line")
    ap.add_argument("--efforts", nargs="+", default=["low", "medium"])
    ap.add_argument("--runs", type=int, default=2)
    ap.add_argument("--cap", type=float, default=1.00, help="US dollars")
    ap.add_argument("--out", type=Path, required=True)
    spend_approval.add_flag(ap)
    args = ap.parse_args()
    spend_approval.require(ap, args)

    key, system, rows, spent = key_of(args.properties), instruction(), [], 0.0
    asked = [(case, effort) for _ in range(args.runs) for case in json.loads(CASES.read_text(encoding="utf-8")) for effort in args.efforts]
    for case, effort in asked:
        if spent + MOST_USD_A_REQUEST > args.cap:
            print(f"stopped: another request could pass the ${args.cap:.2f} cap")
            break
        ms, reply = ask(key, request_body(system, case, effort))
        usd = cost(reply["usage"])
        spent += usd
        answer = "".join(block["text"] for block in reply["content"] if block["type"] == "text")
        rows.append({"case": case["name"], "effort": effort, "ms": ms, "usd": usd, "model": reply["model"], "stop": reply["stop_reason"], "usage": reply["usage"], "answer": answer})
        args.out.write_text(json.dumps(rows, indent=2, ensure_ascii=False), encoding="utf-8")
        print(f"{case['name']} {effort}: {ms} ms, {reply['usage']['input_tokens']} in, {reply['usage']['output_tokens']} out, ${usd:.4f}, {reply['stop_reason']}, {len(answer.split())} words", flush=True)

    for effort in args.efforts:
        mine = [row for row in rows if row["effort"] == effort]
        if mine:
            print(f"{effort}: median {statistics.median(row['ms'] for row in mine):.0f} ms, slowest {max(row['ms'] for row in mine)} ms, mean ${statistics.mean(row['usd'] for row in mine):.4f}")
    print(f"total ${spent:.4f} of the ${args.cap:.2f} cap")


if __name__ == "__main__":
    main()

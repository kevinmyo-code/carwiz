#!/usr/bin/env python3
"""Time the live-call model's first token on the app's own requests, standard against priority.

Replays the request bodies that `./gradlew :androidApp:dumpGates` writes to build/gates, straight to
Gemini. Each round sends every variant once per case, in a rotating order, so drift over the session
hits every variant alike. Prints the median and p90 of the time to the first event and of the whole
answer, the service tier Gemini reports, and the cached prompt tokens.

The key is the GEMINI_API_KEY line of local.properties (OTTO_LOCAL_PROPERTIES or --properties). It is
never printed.

    python tools/bench/turn_first_token.py --confirm-spend                       # 8 cases, 5 rounds
    python tools/bench/turn_first_token.py --confirm-spend --case GS1 --rounds 10
"""

import argparse
import json
import os
import statistics
import time
import sys
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import spend_approval

REPO = Path(__file__).resolve().parents[2]
GATES = REPO / "build" / "gates"
DEFAULT_CASES = ["A1", "A4", "B1", "C3", "G1", "GS1", "M1", "PP1"]
TIMEOUT_S = 60
VARIANTS = {
    "standard": {},
    "priority": {"service_tier": "priority"},
}


def key(properties: Path) -> str:
    for line in properties.read_text().splitlines():
        if line.startswith("GEMINI_API_KEY="):
            return line.split("=", 1)[1].strip()
    raise SystemExit(f"no GEMINI_API_KEY line in {properties}")


def once(url: str, body: dict, api_key: str) -> dict:
    request = urllib.request.Request(url, data=json.dumps(body).encode(), headers={"content-type": "application/json", "x-goog-api-key": api_key})
    started = time.monotonic()
    first = None
    usage = {}
    with urllib.request.urlopen(request, timeout=TIMEOUT_S) as response:
        tier = response.headers.get("x-gemini-service-tier", "none")
        for raw in response:
            line = raw.decode().strip()
            if not line.startswith("data:"):
                continue
            first = first if first is not None else time.monotonic() - started
            usage = json.loads(line[5:]).get("usageMetadata", usage)
    return {"first": first * 1000, "total": (time.monotonic() - started) * 1000, "tier": tier, "cached": usage.get("cachedContentTokenCount", 0)}


def p90(values: list[float]) -> float:
    ordered = sorted(values)
    return ordered[int(len(ordered) * 0.9)]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--case", action="append")
    parser.add_argument("--rounds", type=int, default=5)
    parser.add_argument("--properties", type=Path, default=Path(os.environ.get("OTTO_LOCAL_PROPERTIES", REPO / "local.properties")))
    spend_approval.add_flag(parser)
    args = parser.parse_args()
    spend_approval.require(parser, args)
    api_key = key(args.properties)
    cases = [json.loads((GATES / f"{name}.json").read_text()) for name in args.case or DEFAULT_CASES]
    results = {name: [] for name in VARIANTS}
    names = list(VARIANTS)
    for round_index in range(args.rounds):
        for case in cases:
            for name in names[round_index % len(names):] + names[:round_index % len(names)]:
                results[name].append(once(case["url"], {**case["body"], **VARIANTS[name]}, api_key))
    for name, runs in results.items():
        firsts = [run["first"] for run in runs]
        totals = [run["total"] for run in runs]
        tiers = sorted({run["tier"] for run in runs})
        print(f"{name}: n={len(runs)} first_ms median={statistics.median(firsts):.0f} p90={p90(firsts):.0f} max={max(firsts):.0f} "
              f"total_ms median={statistics.median(totals):.0f} tiers={','.join(tiers)} cached_median={statistics.median(run['cached'] for run in runs):.0f}")


if __name__ == "__main__":
    main()

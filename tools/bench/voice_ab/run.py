"""Otto's cascade against Gemini Live on the same turns, with a hard spending cap.

    pip install websockets
    ./gradlew :androidApp:dumpGates
    python tools/bench/voice_ab/run.py turns --confirm-spend --runs 2          # gates and tool probes, typed and spoken, both pipelines
    python tools/bench/voice_ab/run.py barge --confirm-spend --runs 3          # interrupting Live mid-reply
    python tools/bench/voice_ab/run.py shop --confirm-spend --runs 3           # a scripted shop call on 8 kHz phone audio
    python tools/bench/voice_ab/run.py all --confirm-spend --budget 6

The key is the GEMINI_API_KEY line of local.properties (OTTO_LOCAL_PROPERTIES or --properties); it is never printed.
Every request is priced from its usageMetadata, and the run stops before the next request once the cap is spent.
Results go to build/voice_ab/: one JSON line per run, and summary.json.
"""

from __future__ import annotations

import argparse
import asyncio
import json
import os
import statistics
import sys
import time
from dataclasses import asdict
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
import barge_in
import cascade
import clips
import gate_turns
import live_turn
import shop_call
from phone_line import LIVE_IN_RATE
from prices import LIVE_MODEL, STT_MODEL, TEXT_MODEL, TTS_MODEL, Ledger, OverBudget, estimated_usage
import spend_approval

REPO = Path(__file__).resolve().parents[3]
OUT = REPO / "build" / "voice_ab"
MODES = ["cascade-text", "live-text", "cascade-voice", "live-voice"]


def median(values: list) -> float | None:
    values = [v for v in values if v is not None]
    return round(statistics.median(values)) if values else None


def record(name: str, row: dict) -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    with (OUT / f"{name}.jsonl").open("a", encoding="utf-8") as out:
        out.write(json.dumps(row) + "\n")


async def one_cascade(key: str, turn: gate_turns.OneTurn, speech: bytes | None, ledger: Ledger) -> dict:
    result = cascade.CascadeTurn()
    body = turn.body
    if speech is not None:
        result.heard, result.stt_ms, usage = await cascade.transcribe(key, speech)
        ledger.charge("turns cascade stt", STT_MODEL, usage)
        body = turn.with_words(result.heard)
    await asyncio.to_thread(cascade.think, turn.url, key, body, result)
    ledger.charge("turns cascade model", TEXT_MODEL, result.usage)
    if result.reply.strip() and not result.calls:
        result.tts_first_audio_ms, usage = await asyncio.to_thread(cascade.speak_first, key, cascade.first_sentence(result.reply))
        ledger.charge("turns cascade tts", TTS_MODEL, usage)
    calls = [c["name"] for c in result.calls]
    return {"why": gate_turns.verdict(turn, result.reply, calls), "reply": result.reply, "calls": calls,
            "heard": result.heard, "first_audio_ms": result.first_audio_ms(), "tool_call_ms": result.tool_call_ms,
            "stages": {"stt": result.stt_ms, "first_token": result.first_token_ms,
                       "first_sentence": result.first_sentence_ms, "tts": result.tts_first_audio_ms}}


async def one_live(key: str, turn: gate_turns.OneTurn, speech: bytes | None, ledger: Ledger) -> dict:
    heard, setup_ms, flat = await live_turn.live_turn(key, LIVE_MODEL, turn, speech)
    if heard.usage:
        ledger.charge("turns live", LIVE_MODEL, heard.usage[-1])
    else:
        sent = json.dumps([turn.system(), turn.body["contents"], turn.body.get("tools")])
        ledger.charge("turns live (estimated)", LIVE_MODEL,
                      estimated_usage(len(sent), len(speech) / 2 / LIVE_IN_RATE if speech else 0.0))
    calls = [c["name"] for c in heard.tool_calls]
    reply = heard.reply()
    first = heard.first_audio if heard.first_audio is not None else heard.tool_call_at
    return {"why": gate_turns.verdict(turn, reply, calls), "reply": reply, "calls": calls,
            "heard": "".join(heard.heard_user), "first_audio_ms": first and first * 1000,
            "tool_call_ms": heard.tool_call_at and heard.tool_call_at * 1000, "setup_ms": setup_ms,
            "history_as_text": flat, "speech_s": round(heard.speech_seconds(), 1), "usage": heard.usage}


async def run_turns(key: str, args, ledger: Ledger) -> dict:
    turns = gate_turns.load(args.gate or gate_turns.DEFAULT_GATES, not args.no_probes)
    tally = {m: {"pass": 0, "runs": 0, "first_audio": [], "tool_first": [], "text_first": []} for m in args.modes}
    for turn in turns:
        speech = clips.driver_line(key, turn.words, ledger) if any(m.endswith("voice") for m in args.modes) else None
        for run in range(args.runs):
            order = args.modes[run % len(args.modes):] + args.modes[:run % len(args.modes)]
            for mode in order:
                ledger.check()
                spoken = speech if mode.endswith("voice") else None
                try:
                    row = await (one_live if mode.startswith("live") else one_cascade)(key, turn, spoken, ledger)
                except OverBudget:
                    raise
                except Exception as e:
                    row = {"why": f"error {type(e).__name__}: {str(e)[:160]}", "reply": "", "calls": [], "first_audio_ms": None}
                row.update({"turn": turn.name, "mode": mode, "run": run + 1})
                record("turns", row)
                t = tally[mode]
                t["runs"] += 1
                t["pass"] += row["why"] is None
                t["first_audio"].append(row.get("first_audio_ms"))
                (t["tool_first"] if row["calls"] else t["text_first"]).append(row.get("first_audio_ms"))
                print(f"{turn.name} {mode} run {run + 1}: {'PASS' if row['why'] is None else 'FAIL ' + row['why']} "
                      f"| first audio {row.get('first_audio_ms') and round(row['first_audio_ms'])} ms "
                      f"| calls {','.join(row['calls']) or '-'} | {row['reply'][:70]!r} | ${ledger.total():.3f}", flush=True)
    return {m: {"passed": f"{t['pass']}/{t['runs']}", "median_first_audio_ms": median(t["first_audio"]),
                "median_first_audio_spoken_reply_ms": median(t["text_first"]),
                "median_first_audio_tool_turn_ms": median(t["tool_first"])} for m, t in tally.items()}


async def run_barge(key: str, args, ledger: Ledger) -> dict:
    base = gate_turns.gate("C3")
    question = clips.driver_line(key, barge_in.QUESTION, ledger)
    out = {}
    for name, (words, _) in barge_in.CUTS.items():
        cut = clips.driver_line(key, words, ledger)
        rows = []
        for run in range(args.runs):
            ledger.check()
            result = await barge_in.barge(key, LIVE_MODEL, base, question, name, cut)
            for usage in result.usage:
                ledger.charge("barge live", LIVE_MODEL, usage)
            row = asdict(result) | {"run": run + 1}
            record("barge", row)
            rows.append(row)
            print(f"barge {name} run {run + 1}: stopped {row['stopped_ms'] and round(row['stopped_ms'])} ms "
                  f"| on topic {row['on_topic']} | {row['reply_after'][:70]!r} | ${ledger.total():.3f}", flush=True)
        out[name] = {"stopped": f"{sum(r['stopped_ms'] is not None for r in rows)}/{len(rows)}",
                     "median_stop_ms": median([r["stopped_ms"] for r in rows]),
                     "on_topic": f"{sum(bool(r['on_topic']) for r in rows)}/{len(rows)}"}
    return out


async def run_shop(key: str, args, ledger: Ledger) -> dict:
    lines = [clips.shop_line(key, words, ledger) for words in shop_call.SCRIPT["shop"]]
    out = {}
    for pipeline, call_with in (("cascade", shop_call.by_cascade), ("live", shop_call.by_live)):
        reports = []
        for run in range(args.runs):
            ledger.check()
            call = await call_with(key, lines, ledger)
            report = call.report() | {"run": run + 1}
            record("shop", report)
            reports.append(report)
            print(f"shop {pipeline} run {run + 1}: median first audio {report['median_first_audio_ms'] and round(report['median_first_audio_ms'])} ms "
                  f"| {json.dumps(report['checks'])} | ${ledger.total():.3f}", flush=True)
        checks = [r["checks"] for r in reports]
        out[pipeline] = {"median_first_audio_ms": median([r["median_first_audio_ms"] for r in reports]),
                         "worst_turn_ms": max((r["max_first_audio_ms"] or 0) for r in reports)} | {
            k: f"{sum(bool(c[k]) for c in checks)}/{len(checks)}" for k in checks[0] if k != "replies"}
    return out


def arguments(argv: list[str]) -> argparse.Namespace:
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("what", choices=["turns", "barge", "shop", "all"])
    ap.add_argument("--runs", type=int, default=2)
    ap.add_argument("--gate", action="append", default=[], help="a gate case; repeat for more (default: a fixed set of 20)")
    ap.add_argument("--no-probes", action="store_true")
    ap.add_argument("--modes", default=",".join(MODES))
    ap.add_argument("--budget", type=float, default=6.0, help="stop once this many US dollars are spent (default 6)")
    ap.add_argument("--properties", type=Path, default=Path(os.environ.get("OTTO_LOCAL_PROPERTIES", REPO / "local.properties")))
    spend_approval.add_flag(ap)
    args = ap.parse_args(argv)
    spend_approval.require(ap, args)
    args.modes = [m for m in args.modes.split(",") if m]
    if set(args.modes) - set(MODES):
        ap.error(f"modes are {', '.join(MODES)}")
    return args


async def main(argv: list[str]) -> int:
    args = arguments(argv)
    key = cascade.gemini_speech.read_key(args.properties)
    ledger = Ledger(args.budget)
    summary = {"started": time.strftime("%Y-%m-%d %H:%M:%S"), "live_model": LIVE_MODEL, "text_model": TEXT_MODEL}
    jobs = {"turns": run_turns, "barge": run_barge, "shop": run_shop}
    try:
        for name, job in jobs.items():
            if args.what in (name, "all"):
                summary[name] = await job(key, args, ledger)
    except OverBudget as e:
        summary["stopped"] = str(e)
        print(f"stopped: {e}")
    summary["spend_usd"] = ledger.spent | {"total": round(ledger.total(), 4)}
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / f"summary-{args.what}.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
    print(json.dumps(summary, indent=2))
    print("\n".join(ledger.lines()))
    return 0


if __name__ == "__main__":
    sys.exit(asyncio.run(main(sys.argv[1:])))

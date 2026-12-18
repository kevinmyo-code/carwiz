#!/usr/bin/env python3
"""Time a car consult on Gemini models, to pick the thinking level for #158.

Reads GEMINI_API_KEY from the environment only. Prints timings, token counts
and the size of each answer. Never prints the key, request headers, or the
answers themselves, unless --answers-to names a local file for judging quality.

    python tools/bench/consult_latency.py --confirm-spend   # the full matrix, 3 runs
    python tools/bench/consult_latency.py --dry-run         # build requests, call nothing
"""

import argparse
import json
import os
import statistics
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import spend_approval

ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/{model}:streamGenerateContent?alt=sse"
TIMEOUT_SECONDS = 180

TARGETS = [
    ("gemini-4-neon", "low"),
    ("gemini-4-neon", "medium"),
    ("gemini-4-neon", "high"),
    ("gemini-4-neon", "xhigh"),
    ("gemini-4-hydrogen", None),
    ("gemini-3.5-flash-lite", None),
]

INSTRUCTION = (
    "You are a master automotive technician advising a car owner through a voice assistant. "
    "You get the car's facts as read from its OBD2 port. Reason over all of them together. "
    "Answer in at most five short spoken sentences: the most likely cause, how sure you are, "
    "what to check first and what it costs roughly, and whether it is safe to keep driving. "
    "No lists, no markdown."
)

CONSULTS = {
    "civic_misfire_lean": {
        "car": "2016 Honda Civic EX-T, 1.5 L turbo, 78,400 mi, VIN not shown",
        "codes": ["P0301 cylinder 1 misfire (confirmed)", "P0171 system too lean bank 1 (confirmed)"],
        "freeze_frame": "P0301 set at 2,150 rpm, 38 mph, coolant 194 F, load 41%, STFT +9%, LTFT +17%",
        "monitor_tests": "Misfire cyl 1: 47 counts over last 10 drive cycles, limit 30. Cyl 2-4: 0 to 2.",
        "live_data": "Idle 720 rpm steady, STFT +6%, LTFT +16%, MAF 3.1 g/s at idle, intake temp 81 F",
        "recalls": "None open for this VIN range",
        "question": "The check engine light is flashing sometimes on the highway. What is wrong?",
    },
    "f150_lean_both_banks": {
        "car": "2012 Ford F-150 XLT, 5.0 L V8, 141,900 mi, VIN not shown",
        "codes": ["P0171 system too lean bank 1 (confirmed)", "P0174 system too lean bank 2 (confirmed)"],
        "freeze_frame": "P0174 set at 780 rpm idle, 0 mph, coolant 201 F, load 22%, LTFT B1 +21%, LTFT B2 +23%",
        "monitor_tests": "Catalyst and O2 monitors complete and passing. EVAP incomplete.",
        "live_data": "At 2,500 rpm LTFT drops to +8% and +9%. MAF 2.4 g/s at idle. Fuel rail 55 psi.",
        "recalls": "None open for this VIN range",
        "question": "Two lean codes came back a week after I cleared them. My mechanic says new injectors. Are you sure that is it?",
    },
    "camry_catalyst": {
        "car": "2018 Toyota Camry LE, 2.5 L, 112,300 mi, VIN not shown",
        "codes": ["P0420 catalyst efficiency below threshold bank 1 (confirmed)", "P0138 O2 sensor high voltage bank 1 sensor 2 (pending)"],
        "freeze_frame": "P0420 set at 2,050 rpm, 61 mph, coolant 196 F, load 33%",
        "monitor_tests": "Catalyst B1: test value 0.62, minimum 0.75 (fail). O2 B1S2 max voltage 1.12 V, limit 1.10 V.",
        "live_data": "Downstream O2 switching 0.1 to 0.9 V in step with upstream at cruise. STFT +1%, LTFT -2%.",
        "recalls": "None open for this VIN range",
        "question": "Do I need a new catalytic converter? The shop quoted me 1,800 dollars.",
    },
}


def consult_text(facts):
    lines = [f"{label}: {facts[key]}" for key, label in (
        ("car", "Car"),
        ("freeze_frame", "Freeze frame"),
        ("monitor_tests", "Mode 06 monitor tests"),
        ("live_data", "Live data summary"),
        ("recalls", "Recalls"),
    )]
    lines.insert(1, "Trouble codes: " + "; ".join(facts["codes"]))
    return "\n".join(lines) + "\n\nOwner asks: " + facts["question"]


def request_body(facts, level):
    config = {"maxOutputTokens": 8192}
    if level is not None:
        config["thinkingConfig"] = {"thinkingLevel": level}
    return {
        "systemInstruction": {"parts": [{"text": INSTRUCTION}]},
        "contents": [{"role": "user", "parts": [{"text": consult_text(facts)}]}],
        "generationConfig": config,
    }


def answer_text_in(event):
    texts = []
    for candidate in event.get("candidates", []):
        for part in candidate.get("content", {}).get("parts", []):
            if "text" in part and not part.get("thought"):
                texts.append(part["text"])
    return "".join(texts)


def server_error(error):
    try:
        detail = json.loads(error.read().decode("utf-8")).get("error", {})
        return f"HTTP {error.code} {detail.get('status', '')}: {str(detail.get('message', ''))[:160]}"
    except (ValueError, AttributeError):
        return f"HTTP {error.code}"


def timed_run(key, model, level, facts):
    request = urllib.request.Request(
        ENDPOINT.format(model=model),
        data=json.dumps(request_body(facts, level)).encode("utf-8"),
        headers={"Content-Type": "application/json", "x-goog-api-key": key},
        method="POST",
    )
    started = time.perf_counter()
    first_token = None
    usage = {}
    answer = []
    finish = None
    with urllib.request.urlopen(request, timeout=TIMEOUT_SECONDS) as response:
        for raw in response:
            line = raw.decode("utf-8").strip()
            if not line.startswith("data:"):
                continue
            event = json.loads(line[len("data:"):])
            text = answer_text_in(event)
            if text and first_token is None:
                first_token = time.perf_counter() - started
            answer.append(text)
            usage = event.get("usageMetadata", usage)
            for candidate in event.get("candidates", []):
                finish = candidate.get("finishReason", finish)
    return {
        "first_token_s": first_token,
        "total_s": time.perf_counter() - started,
        "input_tokens": usage.get("promptTokenCount"),
        "thinking_tokens": usage.get("thoughtsTokenCount", 0),
        "output_tokens": usage.get("candidatesTokenCount"),
        "answer_chars": len("".join(answer)),
        "answer": "".join(answer),
        "finish": finish,
    }


def seconds(value):
    return "-" if value is None else f"{value:.2f}"


def print_run(model, level, consult, run, result):
    print(
        f"{model:<22} {level or 'default':<8} {consult:<22} run {run}  "
        f"first {seconds(result['first_token_s']):>6}s  total {seconds(result['total_s']):>6}s  "
        f"in {result['input_tokens']}  think {result['thinking_tokens']}  out {result['output_tokens']}  "
        f"chars {result['answer_chars']}  {result['finish']}",
        flush=True,
    )


def print_summary(results):
    print("\nMedians per model and level, over every consult and run:")
    print(f"{'model':<22} {'level':<8} {'runs':>4} {'first s':>8} {'total s':>8} {'think':>7} {'out':>6}")
    for (model, level), runs in results.items():
        if not runs:
            print(f"{model:<22} {level or 'default':<8} {0:>4}  all runs failed")
            continue
        firsts = [r["first_token_s"] for r in runs if r["first_token_s"] is not None]
        print(
            f"{model:<22} {level or 'default':<8} {len(runs):>4} "
            f"{seconds(statistics.median(firsts) if firsts else None):>8} "
            f"{seconds(statistics.median(r['total_s'] for r in runs)):>8} "
            f"{statistics.median(r['thinking_tokens'] or 0 for r in runs):>7.0f} "
            f"{statistics.median(r['output_tokens'] or 0 for r in runs):>6.0f}"
        )


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--runs", type=int, default=3)
    parser.add_argument("--answers-to", help="write each answer to this local file as JSON lines, to judge quality")
    parser.add_argument("--dry-run", action="store_true", help="build every request and print its size, call nothing")
    spend_approval.add_flag(parser)
    args = parser.parse_args()
    if not args.dry_run:
        spend_approval.require(parser, args)

    if args.dry_run:
        for model, level in TARGETS:
            for name, facts in CONSULTS.items():
                body = json.dumps(request_body(facts, level))
                print(f"{model:<22} {level or 'default':<8} {name:<22} {len(body)} bytes")
        return 0

    key = os.environ.get("GEMINI_API_KEY")
    if not key:
        print("GEMINI_API_KEY is not set in the environment.", file=sys.stderr)
        return 2

    results = {target: [] for target in TARGETS}
    for model, level in TARGETS:
        for name, facts in CONSULTS.items():
            for run in range(1, args.runs + 1):
                try:
                    result = timed_run(key, model, level, facts)
                except urllib.error.HTTPError as error:
                    print(f"{model:<22} {level or 'default':<8} {name:<22} run {run}  failed: {server_error(error)}", flush=True)
                    continue
                except (urllib.error.URLError, TimeoutError, ValueError) as error:
                    print(f"{model:<22} {level or 'default':<8} {name:<22} run {run}  failed: {type(error).__name__}", flush=True)
                    continue
                results[(model, level)].append(result)
                print_run(model, level, name, run, result)
                if args.answers_to:
                    with open(args.answers_to, "a", encoding="utf-8") as answers:
                        answers.write(json.dumps({"model": model, "level": level, "consult": name, "run": run, "answer": result["answer"]}) + "\n")
    print_summary(results)
    return 0


if __name__ == "__main__":
    sys.exit(main())

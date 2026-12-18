#!/usr/bin/env python3
"""Time each stage of the direct voice stack from this machine: Ink-2, Gemma 4 on Bedrock, Sonic.

Each round times three things on connections that are already open, as a call would:
  ink_final_ms     from sending `finalize` after a spoken question to Ink-2's final text
  gemma_first_ms   from sending the chat request to Gemma's first text
  gemma_clause_ms  from sending it to the first `.`, `?`, `!` or `,` in Gemma's text
  sonic_first_ms   from sending a sentence to Sonic's first audio chunk

The spoken question is made once by Sonic at 16 kHz and streamed to Ink-2 in real time, 32 ms at a time.
Model ids, the voice and the Cartesia version are read from the Kotlin sources, so they match the app.

Needs: pip install websockets aws-bedrock-token-generator
Keys: CARTESIA_API_KEY in the environment or in local.properties. Bedrock uses the AWS profile in
AWS_PROFILE (for example carwiz), which needs bedrock-mantle:CreateInference and CallWithBearerToken.
Nothing is printed of either key.

    AWS_PROFILE=carwiz python tools/bench/direct_voice/run.py --rounds 10
    AWS_PROFILE=carwiz python tools/bench/direct_voice/run.py --rounds 10 --gemini --region us-west-2

--gemini also times the app's Gemini text model on the same brief and question (GEMINI_API_KEY, as above).

Cost for 10 rounds is under $0.10: about 10 x 60 Sonic characters, 10 x 4 s of Ink-2, 10 short Gemma calls.
"""

import argparse
import asyncio
import base64
import json
import os
import re
import statistics
import sys
import time
import urllib.request
import uuid
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
import spend_approval

REPO = Path(__file__).resolve().parents[3]
KOTLIN = REPO / "shared"
QUESTION = "My check engine light came on this morning. Is it safe to drive to work?"
SPOKEN_REPLY = "It's probably fine for a short drive, but let's read the code first."
BRIEF = "You are Otto, a calm mechanic on a phone call. Answer in one or two short spoken sentences."
WINDOW_BYTES = 1_024
INK_RATE = 16_000
SONIC_RATE = 24_000
TIMEOUT_S = 30


def constant(path: str, name: str) -> str:
    text = (KOTLIN / path).read_text()
    found = re.search(rf'const val {name} = "([^"]+)"', text)
    if not found:
        raise SystemExit(f"no {name} in {path}")
    return found.group(1)


CARTESIA_VERSION = constant("cartesia/src/commonMain/kotlin/app/otto/cartesia/CartesiaWire.kt", "VERSION")
INK_MODEL = constant("cartesia/src/commonMain/kotlin/app/otto/cartesia/InkWire.kt", "MODEL")
SONIC_MODEL = constant("cartesia/src/commonMain/kotlin/app/otto/cartesia/SonicWire.kt", "MODEL")
SONIC_VOICE = constant("cartesia/src/commonMain/kotlin/app/otto/cartesia/SonicVoice.kt", "VOICE")
GEMMA_MODEL = constant("bedrock/src/commonMain/kotlin/app/otto/bedrock/ChatRequest.kt", "MODEL")
GEMINI_MODEL = constant("gemini/src/commonMain/kotlin/app/otto/gemini/GeminiTextRequest.kt", "MODEL")
GEMINI_THINKING = constant("gemini/src/commonMain/kotlin/app/otto/gemini/GeminiTextRequest.kt", "THINKING_LEVEL")


def secret(name: str, properties: Path) -> str:
    if os.environ.get(name):
        return os.environ[name]
    if properties.is_file():
        for line in properties.read_text().splitlines():
            if line.startswith(f"{name}="):
                return line.split("=", 1)[1].strip()
    raise SystemExit(f"set {name} or add a {name} line to local.properties")


def cartesia_url(path: str, key: str, extra: str = "") -> str:
    return f"wss://api.cartesia.ai/{path}?cartesia_version={CARTESIA_VERSION}&api_key={key}{extra}"


def sonic_request(text: str, rate: int) -> str:
    return json.dumps({
        "model_id": SONIC_MODEL,
        "transcript": text,
        "voice": {"id": SONIC_VOICE},
        "output_format": {"container": "raw", "encoding": "pcm_s16le", "sample_rate": rate},
        "language": "en",
        "context_id": str(uuid.uuid4()),
        "continue": False,
    })


async def sonic(socket, text: str, rate: int) -> tuple[float, bytes]:
    sent = time.perf_counter()
    await socket.send(sonic_request(text, rate))
    first = None
    audio = bytearray()
    while True:
        message = json.loads(await asyncio.wait_for(socket.recv(), TIMEOUT_S))
        if message.get("type") == "chunk":
            first = first or time.perf_counter()
            audio += base64.b64decode(message["data"])
        elif message.get("type") == "done":
            return (first - sent) * 1000, bytes(audio)
        elif message.get("type") == "error":
            raise SystemExit(f"sonic refused: {message.get('message') or message}")


async def ink(key: str, speech: bytes) -> float:
    import websockets

    url = cartesia_url("stt/websocket", key, f"&model={INK_MODEL}&encoding=pcm_s16le&sample_rate={INK_RATE}")
    async with websockets.connect(url) as socket:
        for at in range(0, len(speech), WINDOW_BYTES):
            await socket.send(speech[at:at + WINDOW_BYTES])
            await asyncio.sleep(WINDOW_BYTES / 2 / INK_RATE)
        sent = time.perf_counter()
        await socket.send("finalize")
        while True:
            message = json.loads(await asyncio.wait_for(socket.recv(), TIMEOUT_S))
            if message.get("type") == "flush_done":
                return (time.perf_counter() - sent) * 1000
            if message.get("type") == "error":
                raise SystemExit(f"ink refused: {message.get('message') or message}")


def gemma(region: str) -> tuple[float, float]:
    from aws_bedrock_token_generator import provide_token

    body = json.dumps({
        "model": GEMMA_MODEL,
        "stream": True,
        "max_tokens": 120,
        "messages": [{"role": "system", "content": BRIEF}, {"role": "user", "content": QUESTION}],
    }).encode()
    request = urllib.request.Request(
        f"https://bedrock-mantle.{region}.api.aws/openai/v1/chat/completions",
        data=body,
        headers={"Authorization": f"Bearer {provide_token(region=region)}", "Content-Type": "application/json", "Accept": "text/event-stream"},
    )
    sent = time.perf_counter()
    first = clause = None
    text = ""
    with urllib.request.urlopen(request, timeout=TIMEOUT_S) as reply:
        for raw in reply:
            line = raw.decode().strip()
            if not line.startswith("data:") or line == "data: [DONE]":
                continue
            choices = json.loads(line[5:]).get("choices") or [{}]
            delta = choices[0].get("delta", {}).get("content") or ""
            if delta:
                first = first or time.perf_counter()
                text += delta
                if clause is None and re.search(r"[.?!,]", text):
                    clause = time.perf_counter()
    if first is None:
        raise SystemExit("gemma sent no text")
    return (first - sent) * 1000, ((clause or time.perf_counter()) - sent) * 1000


def gemini(key: str) -> tuple[float, float]:
    """The same question to the app's Gemini text model, streamed as the app streams it: first text and first clause."""
    body = json.dumps({
        "systemInstruction": {"parts": [{"text": BRIEF}]},
        "contents": [{"role": "user", "parts": [{"text": QUESTION}]}],
        "generationConfig": {"maxOutputTokens": 120, "thinkingConfig": {"thinkingLevel": GEMINI_THINKING}},
    }).encode()
    request = urllib.request.Request(
        f"https://generativelanguage.googleapis.com/v1beta/models/{GEMINI_MODEL}:streamGenerateContent?alt=sse",
        data=body,
        headers={"x-goog-api-key": key, "Content-Type": "application/json"},
    )
    sent = time.perf_counter()
    first = clause = None
    text = ""
    with urllib.request.urlopen(request, timeout=TIMEOUT_S) as reply:
        for raw in reply:
            line = raw.decode().strip()
            if not line.startswith("data:"):
                continue
            parts = ((json.loads(line[5:]).get("candidates") or [{}])[0].get("content") or {}).get("parts") or []
            delta = "".join(part.get("text", "") for part in parts if not part.get("thought"))
            if delta:
                first = first or time.perf_counter()
                text += delta
                if clause is None and re.search(r"[.?!,]", text):
                    clause = time.perf_counter()
    if first is None:
        raise SystemExit("gemini sent no text")
    return (first - sent) * 1000, ((clause or time.perf_counter()) - sent) * 1000


def summary(name: str, values: list[float]) -> str:
    ordered = sorted(values)
    p90 = ordered[min(len(ordered) - 1, round(0.9 * (len(ordered) - 1)))]
    return f"{name:16} median {statistics.median(ordered):7.0f} ms   p90 {p90:7.0f} ms   n={len(ordered)}"


async def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--rounds", type=int, default=10)
    ap.add_argument("--region", default="us-east-2")
    ap.add_argument("--properties", type=Path, default=Path(os.environ.get("OTTO_LOCAL_PROPERTIES", REPO / "local.properties")))
    ap.add_argument("--gemini", action="store_true", help="also time the app's Gemini text model on the same question, like for like")
    spend_approval.add_flag(ap)
    args = ap.parse_args()
    spend_approval.require(ap, args)

    import websockets

    key = secret("CARTESIA_API_KEY", args.properties)
    gemini_key = secret("GEMINI_API_KEY", args.properties) if args.gemini else None
    results = {"ink_final_ms": [], "gemma_first_ms": [], "gemma_clause_ms": [], "sonic_first_ms": []}
    if gemini_key:
        results |= {"gemini_first_ms": [], "gemini_clause_ms": []}
    async with websockets.connect(cartesia_url("tts/websocket", key)) as tts:
        _, speech = await sonic(tts, QUESTION, INK_RATE)
        for round_number in range(1, args.rounds + 1):
            results["ink_final_ms"].append(await ink(key, speech))
            first, clause = await asyncio.to_thread(gemma, args.region)
            results["gemma_first_ms"].append(first)
            results["gemma_clause_ms"].append(clause)
            if gemini_key:
                first, clause = await asyncio.to_thread(gemini, gemini_key)
                results["gemini_first_ms"].append(first)
                results["gemini_clause_ms"].append(clause)
            spoken, _ = await sonic(tts, SPOKEN_REPLY, SONIC_RATE)
            results["sonic_first_ms"].append(spoken)
            print(f"round {round_number}: " + "  ".join(f"{name}={values[-1]:.0f}" for name, values in results.items()))

    print()
    for name, values in results.items():
        print(summary(name, values))
    budget = statistics.median(results["gemma_clause_ms"]) + statistics.median(results["sonic_first_ms"])
    print(f"\nmodel clause + sonic first audio, medians: {budget:.0f} ms. Add end of turn (Smart Turn, about 300 ms) for last word to first audio.")
    print("Ink's final text is not on the critical path when the model starts early on the last partial words.")
    out = REPO / "build" / "direct_voice_bench.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps({"region": args.region, "results": results}, indent=2))
    print(f"raw numbers: {out.relative_to(REPO)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(asyncio.run(main()))

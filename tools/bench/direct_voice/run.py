#!/usr/bin/env python3
"""Time each part of Otto's phone-direct voice from this machine, so every mix of parts can be ranked.

Each round times every part on connections that are already open, as a call would:
  ink_final_ms           Cartesia Ink-2: from `finalize` after a spoken question to the final text
  live_final_ms          Gemini Live transcribe: from activityEnd after the same question to the final text
  gemma_first_ms         Gemma 4 on Bedrock: from sending the chat request to the first text
  gemma_clause_ms        ... to the first `.`, `?`, `!` or `,`
  vertex_first_ms        Gemini text on Vertex, at the app's location: first text
  vertex_clause_ms       ... first clause
  sonic_first_ms         Cartesia Sonic: from sending a sentence to the first audio
  gemini_voice_first_ms  Gemini text to speech on Vertex, the app's voice and location: first audio

The spoken question is made once by Sonic at 16 kHz and streamed in real time, 32 ms at a time.
Model ids, voices, locations and the Cartesia version are read from the Kotlin sources, so they match the app.
Each part keeps one connection open for the run, and a warm-up round is not counted.

Needs: pip install websockets aws-bedrock-token-generator google-auth requests
Keys, of which nothing is printed:
  CARTESIA_API_KEY and GEMINI_API_KEY in the environment or in local.properties.
  Bedrock uses the AWS profile in AWS_PROFILE (for example carwiz).
  Vertex uses the service account key file in GOOGLE_APPLICATION_CREDENTIALS.

    AWS_PROFILE=carwiz GOOGLE_APPLICATION_CREDENTIALS=path/to/key.json \\
      python tools/bench/direct_voice/run.py --rounds 20 --confirm-spend

Cost for 20 rounds is about $0.50: 20 x 4 s of Ink-2 and of Live, 20 short Gemma and Gemini calls,
and 20 x 70 characters of Sonic and of Gemini text to speech.
"""

import argparse
import asyncio
import base64
import http.client
import json
import os
import re
import statistics
import sys
import time
import uuid
from pathlib import Path
from urllib.parse import quote

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
import spend_approval

REPO = Path(__file__).resolve().parents[3]
KOTLIN = REPO / "shared"
QUESTION = "My check engine light came on this morning. Is it safe to drive to work?"
SPOKEN_REPLY = "It's probably fine for a short drive, but let's read the code first."
BRIEF = "You are Otto, a calm mechanic on a phone call. Answer in one or two short spoken sentences."
WINDOW_BYTES = 1_024
SPEECH_RATE = 16_000
SONIC_RATE = 24_000
TIMEOUT_S = 30
MAX_TOKENS = 120
CLAUSE = re.compile(r"[.?!,]")
VERTEX_SCOPE = "https://www.googleapis.com/auth/cloud-platform"


def constant(path: str, name: str) -> str:
    text = (KOTLIN / path).read_text()
    found = re.search(rf'const val {name} = "([^"]+)"', text)
    if not found:
        raise SystemExit(f"no {name} in {path}")
    return found.group(1)


GEMINI_DIR = "gemini/src/commonMain/kotlin/app/otto/gemini"
CARTESIA_VERSION = constant("cartesia/src/commonMain/kotlin/app/otto/cartesia/CartesiaWire.kt", "VERSION")
INK_MODEL = constant("cartesia/src/commonMain/kotlin/app/otto/cartesia/InkWire.kt", "MODEL")
SONIC_MODEL = constant("cartesia/src/commonMain/kotlin/app/otto/cartesia/SonicWire.kt", "MODEL")
SONIC_VOICE = constant("cartesia/src/commonMain/kotlin/app/otto/cartesia/SonicVoice.kt", "VOICE")
GEMMA_MODEL = constant("bedrock/src/commonMain/kotlin/app/otto/bedrock/ChatRequest.kt", "MODEL")
GEMINI_MODEL = constant(f"{GEMINI_DIR}/GeminiTextRequest.kt", "MODEL")
GEMINI_THINKING = constant(f"{GEMINI_DIR}/GeminiTextRequest.kt", "THINKING_LEVEL")
VOICE_MODEL = constant(f"{GEMINI_DIR}/GeminiSpeechWire.kt", "MODEL")
VOICE_NAME = constant(f"{GEMINI_DIR}/GeminiSpeechWire.kt", "VOICE")
VOICE_LOCATION = constant(f"{GEMINI_DIR}/GeminiSpeechWire.kt", "VERTEX_LOCATION")
LIVE_MODEL = constant(f"{GEMINI_DIR}/LiveTranscribeWire.kt", "MODEL")
LIVE_HOST = constant(f"{GEMINI_DIR}/LiveTranscribeWire.kt", "HOST")
LIVE_PATH = constant(f"{GEMINI_DIR}/LiveTranscribeWire.kt", "PATH")


def secret(name: str, properties: Path) -> str:
    if os.environ.get(name):
        return os.environ[name]
    if properties.is_file():
        for line in properties.read_text().splitlines():
            if line.startswith(f"{name}="):
                return line.split("=", 1)[1].strip()
    raise SystemExit(f"set {name} or add a {name} line to local.properties")


def vertex_host(location: str) -> str:
    if location == "global":
        return "aiplatform.googleapis.com"
    if location in ("us", "eu"):
        return f"aiplatform.{location}.rep.googleapis.com"
    return f"{location}-aiplatform.googleapis.com"


class Warm:
    """One HTTPS connection to one host, kept open across requests, as the app's connection pool does."""

    def __init__(self, host: str):
        self.host = host
        self.connection = http.client.HTTPSConnection(host, timeout=TIMEOUT_S)

    def stream(self, path: str, body: dict, headers: dict):
        """Posts the body and yields (seconds since sent, SSE data line) for each event."""
        payload = json.dumps(body).encode()
        headers = {"Content-Type": "application/json", "Accept": "text/event-stream", **headers}
        for attempt in (1, 2):
            sent = time.perf_counter()
            try:
                self.connection.request("POST", path, payload, headers)
                reply = self.connection.getresponse()
                break
            except (http.client.HTTPException, OSError):
                self.connection.close()
                self.connection = http.client.HTTPSConnection(self.host, timeout=TIMEOUT_S)
                if attempt == 2:
                    raise
        if reply.status != 200:
            raise SystemExit(f"{self.host} answered {reply.status}: {reply.read()[:300]!r}")
        while True:
            raw = reply.readline()
            if not raw:
                return
            line = raw.decode().strip()
            if line.startswith("data:") and line != "data: [DONE]":
                yield time.perf_counter() - sent, line[5:].strip()


def first_and_clause(events, text_of) -> tuple[float, float]:
    first = clause = None
    text = ""
    for since, data in events:
        delta = text_of(json.loads(data))
        if delta:
            first = first or since
            text += delta
            if clause is None and CLAUSE.search(text):
                clause = since
    if first is None:
        raise SystemExit("the model sent no text")
    return first * 1000, (clause or first) * 1000


def gemini_text(event: dict) -> str:
    parts = ((event.get("candidates") or [{}])[0].get("content") or {}).get("parts") or []
    return "".join(part.get("text", "") for part in parts if not part.get("thought"))


class Gemma:
    def __init__(self, region: str):
        from aws_bedrock_token_generator import provide_token

        self.token = provide_token(region=region)
        self.warm = Warm(f"bedrock-mantle.{region}.api.aws")

    def ask(self) -> tuple[float, float]:
        body = {
            "model": GEMMA_MODEL,
            "stream": True,
            "max_tokens": MAX_TOKENS,
            "messages": [{"role": "system", "content": BRIEF}, {"role": "user", "content": QUESTION}],
        }
        events = self.warm.stream("/openai/v1/chat/completions", body, {"Authorization": f"Bearer {self.token}"})
        return first_and_clause(events, lambda event: ((event.get("choices") or [{}])[0].get("delta") or {}).get("content") or "")


class Vertex:
    def __init__(self):
        from google.auth.transport.requests import Request
        from google.oauth2 import service_account

        path = os.environ.get("GOOGLE_APPLICATION_CREDENTIALS")
        if not path:
            raise SystemExit("set GOOGLE_APPLICATION_CREDENTIALS to the Vertex service account key file")
        credentials = service_account.Credentials.from_service_account_file(path, scopes=[VERTEX_SCOPE])
        credentials.refresh(Request())
        self.token = credentials.token
        self.project = credentials.project_id
        self.text_location = "global"
        self.text = Warm(vertex_host(self.text_location))
        self.voice = Warm(vertex_host(VOICE_LOCATION))

    def path(self, location: str, model: str) -> str:
        return f"/v1/projects/{self.project}/locations/{location}/publishers/google/models/{model}:streamGenerateContent?alt=sse"

    def ask(self) -> tuple[float, float]:
        body = {
            "systemInstruction": {"parts": [{"text": BRIEF}]},
            "contents": [{"role": "user", "parts": [{"text": QUESTION}]}],
            "generationConfig": {"maxOutputTokens": MAX_TOKENS, "thinkingConfig": {"thinkingLevel": GEMINI_THINKING}},
        }
        events = self.text.stream(self.path(self.text_location, GEMINI_MODEL), body, {"Authorization": f"Bearer {self.token}"})
        return first_and_clause(events, gemini_text)

    def speak(self) -> float:
        body = {
            "contents": [{"role": "user", "parts": [{"text": SPOKEN_REPLY}]}],
            "generationConfig": {"responseModalities": ["AUDIO"], "speechConfig": {"voiceConfig": {"voice": VOICE_NAME}}},
        }
        first = None
        for since, data in self.voice.stream(self.path(VOICE_LOCATION, VOICE_MODEL), body, {"Authorization": f"Bearer {self.token}"}):
            parts = ((json.loads(data).get("candidates") or [{}])[0].get("content") or {}).get("parts") or []
            if first is None and any("inlineData" in part for part in parts):
                first = since
        if first is None:
            raise SystemExit("gemini text to speech sent no audio")
        return first * 1000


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


async def speak_in_real_time(socket, speech: bytes, frame) -> None:
    for at in range(0, len(speech), WINDOW_BYTES):
        await socket.send(frame(speech[at:at + WINDOW_BYTES]))
        await asyncio.sleep(WINDOW_BYTES / 2 / SPEECH_RATE)


async def ink(key: str, speech: bytes) -> float:
    import websockets

    url = cartesia_url("stt/websocket", key, f"&model={INK_MODEL}&encoding=pcm_s16le&sample_rate={SPEECH_RATE}")
    async with websockets.connect(url) as socket:
        await speak_in_real_time(socket, speech, lambda pcm: pcm)
        sent = time.perf_counter()
        await socket.send("finalize")
        while True:
            message = json.loads(await asyncio.wait_for(socket.recv(), TIMEOUT_S))
            if message.get("type") == "flush_done":
                return (time.perf_counter() - sent) * 1000
            if message.get("type") == "error":
                raise SystemExit(f"ink refused: {message.get('message') or message}")


def realtime(name: str, body: dict) -> str:
    return json.dumps({"realtimeInput": {name: body}})


async def live(key: str, speech: bytes) -> float:
    import websockets

    setup = {"setup": {
        "model": f"models/{LIVE_MODEL}",
        "generationConfig": {"responseModalities": ["TEXT"]},
        "realtimeInputConfig": {"automaticActivityDetection": {"disabled": True}},
        "inputAudioTranscription": {"languageCodes": ["en-US"]},
    }}
    async with websockets.connect(f"{LIVE_HOST}{LIVE_PATH}?key={quote(key)}") as socket:
        await socket.send(json.dumps(setup))
        while "setupComplete" not in json.loads(await asyncio.wait_for(socket.recv(), TIMEOUT_S)):
            pass
        await socket.send(realtime("activityStart", {}))
        audio = {"mimeType": f"audio/pcm;rate={SPEECH_RATE}"}
        await speak_in_real_time(socket, speech, lambda pcm: realtime("audio", {**audio, "data": base64.b64encode(pcm).decode()}))
        sent = time.perf_counter()
        await socket.send(realtime("activityEnd", {}))
        while True:
            message = json.loads(await asyncio.wait_for(socket.recv(), TIMEOUT_S))
            if "error" in message:
                raise SystemExit(f"live refused: {message['error']}")
            content = message.get("serverContent") or {}
            if (content.get("inputTranscription") or {}).get("text") or content.get("turnComplete"):
                return (time.perf_counter() - sent) * 1000


def summary(name: str, values: list[float]) -> str:
    ordered = sorted(values)
    p90 = ordered[min(len(ordered) - 1, round(0.9 * (len(ordered) - 1)))]
    return f"{name:22} median {statistics.median(ordered):7.0f} ms   p90 {p90:7.0f} ms   n={len(ordered)}"


def ranking(results: dict[str, list[float]]) -> list[tuple[float, str]]:
    """Every mix of speech to text, brain and voice, by the sum of the medians that sit on a turn's critical path."""
    median = {name: statistics.median(values) for name, values in results.items()}
    ears = {"Cartesia ears": median["ink_final_ms"], "Gemini ears": median["live_final_ms"]}
    brains = {"Gemma on Bedrock": median["gemma_clause_ms"], "Gemini on Vertex": median["vertex_clause_ms"]}
    voices = {"Cartesia voice": median["sonic_first_ms"], "Gemini voice": median["gemini_voice_first_ms"]}
    return sorted(
        (ear + brain + voice, f"{ear_name} + {brain_name} + {voice_name}")
        for ear_name, ear in ears.items()
        for brain_name, brain in brains.items()
        for voice_name, voice in voices.items()
    )


async def main() -> int:
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--rounds", type=int, default=20)
    ap.add_argument("--region", default="us-east-2")
    ap.add_argument("--properties", type=Path, default=Path(os.environ.get("OTTO_LOCAL_PROPERTIES", REPO / "local.properties")))
    spend_approval.add_flag(ap)
    args = ap.parse_args()
    spend_approval.require(ap, args)

    import websockets

    cartesia_key = secret("CARTESIA_API_KEY", args.properties)
    gemini_key = secret("GEMINI_API_KEY", args.properties)
    gemma = Gemma(args.region)
    vertex = Vertex()
    names = ["ink_final_ms", "live_final_ms", "gemma_first_ms", "gemma_clause_ms", "vertex_first_ms",
             "vertex_clause_ms", "sonic_first_ms", "gemini_voice_first_ms"]
    results: dict[str, list[float]] = {name: [] for name in names}
    async with websockets.connect(cartesia_url("tts/websocket", cartesia_key)) as tts:
        _, speech = await sonic(tts, QUESTION, SPEECH_RATE)
        for round_number in range(args.rounds + 1):
            row = {
                "ink_final_ms": await ink(cartesia_key, speech),
                "live_final_ms": await live(gemini_key, speech),
            }
            row["gemma_first_ms"], row["gemma_clause_ms"] = await asyncio.to_thread(gemma.ask)
            row["vertex_first_ms"], row["vertex_clause_ms"] = await asyncio.to_thread(vertex.ask)
            row["sonic_first_ms"], _ = await sonic(tts, SPOKEN_REPLY, SONIC_RATE)
            row["gemini_voice_first_ms"] = await asyncio.to_thread(vertex.speak)
            label = "warm-up" if round_number == 0 else f"round {round_number}"
            print(f"{label}: " + "  ".join(f"{name}={value:.0f}" for name, value in row.items()))
            if round_number:
                for name, value in row.items():
                    results[name].append(value)

    print()
    for name, values in results.items():
        print(summary(name, values))
    print("\nEvery mix, by speech to text final + model first clause + first audio (medians, ms):")
    for total, mix in ranking(results):
        print(f"  {total:6.0f}  {mix}")
    print("Add end of turn (200 ms early end, 300 ms otherwise) for last word to first audio.")
    print("The brief here is short. The app's full prompt added about 60 ms to Gemini and 210 ms to Gemma on 2026-12-18.")
    out = REPO / "build" / "direct_voice_bench.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps({"region": args.region, "results": results}, indent=2))
    print(f"raw numbers: {out.relative_to(REPO)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(asyncio.run(main()))

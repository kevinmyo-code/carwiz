"""Otto's cascade from Python, timed per stage: streaming speech to text, the text model, speech for the first sentence."""

from __future__ import annotations

import asyncio
import base64
import json
import re
import sys
import time
import urllib.request
from dataclasses import dataclass, field
from pathlib import Path

import websockets

from live_session import ADDRESS
from phone_line import LIVE_IN_RATE, chunks
from prices import STT_MODEL, TTS_MODEL, estimated_usage

TOOLS = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(TOOLS / "gates"))
sys.path.insert(0, str(TOOLS / "fixed_clips"))
import gemini_speech
import run_gates

SPEECH_REQUEST = TOOLS.parent / "shared" / "gemini" / "speech-request.json"
SEND_MS = 100
TIMEOUT_S = 60
SENTENCE_END = re.compile(r"[.!?](\s|$)")
TONE_STYLE = "a seasoned, down-to-earth mechanic with a deep, warm voice, confident and to the point, talking fast"


@dataclass
class CascadeTurn:
    heard: str = ""
    stt_ms: float = 0.0
    first_token_ms: float | None = None
    first_sentence_ms: float | None = None
    tool_call_ms: float | None = None
    tts_first_audio_ms: float | None = None
    reply: str = ""
    calls: list = field(default_factory=list)
    usage: dict = field(default_factory=dict)

    def first_audio_ms(self) -> float | None:
        """Last word to Otto's first sound, without the app's end-of-turn wait. A tool turn plays a fixed clip."""
        if self.first_sentence_ms is not None and self.tts_first_audio_ms is not None:
            return self.stt_ms + self.first_sentence_ms + self.tts_first_audio_ms
        if self.tool_call_ms is not None:
            return self.stt_ms + self.tool_call_ms
        return None


async def transcribe(key: str, pcm16k: bytes, paced: bool = True) -> tuple[str, float, dict]:
    """The app's speech to text wire (LiveTranscribeWire): manual turns, 100 ms frames, then activityEnd."""
    url = f"{ADDRESS}?key={key}"
    setup = {"setup": {"model": f"models/{STT_MODEL}", "generationConfig": {"responseModalities": ["TEXT"]},
                       "realtimeInputConfig": {"automaticActivityDetection": {"disabled": True}},
                       "inputAudioTranscription": {"languageCodes": ["en-US"]}}}
    words, usage = [], {}
    async with websockets.connect(url, max_size=None) as socket:
        await socket.send(json.dumps(setup))
        json.loads(await asyncio.wait_for(socket.recv(), TIMEOUT_S))
        await socket.send(json.dumps({"realtimeInput": {"activityStart": {}}}))
        for frame in chunks(pcm16k, SEND_MS):
            data = base64.b64encode(frame).decode()
            await socket.send(json.dumps({"realtimeInput": {"audio": {"mimeType": f"audio/pcm;rate={LIVE_IN_RATE}", "data": data}}}))
            if paced:
                await asyncio.sleep(SEND_MS / 1000)
        await socket.send(json.dumps({"realtimeInput": {"activityEnd": {}}}))
        ended = time.monotonic()
        while True:
            message = json.loads(await asyncio.wait_for(socket.recv(), TIMEOUT_S))
            usage = message.get("usageMetadata", usage)
            content = message.get("serverContent") or {}
            if content.get("inputTranscription", {}).get("text"):
                words.append(content["inputTranscription"]["text"])
            if content.get("turnComplete") or content.get("generationComplete"):
                break
    return "".join(words).strip(), (time.monotonic() - ended) * 1000, usage or estimated_usage(audio_in_s=len(pcm16k) / 2 / LIVE_IN_RATE)


def think(url: str, key: str, body: dict, turn: CascadeTurn) -> None:
    """One streamed text-model request, as run_gates sends it, with the stage times the app logs."""
    request = urllib.request.Request(url, data=json.dumps(run_gates.signed(body)).encode(), method="POST",
                                     headers={"Content-Type": "application/json", run_gates.KEY_HEADER: key})
    started = time.monotonic()
    text = []
    with run_gates.OPENER.open(request, timeout=TIMEOUT_S) as answer:
        for raw in answer:
            line = raw.decode().strip()
            if not line.startswith("data:"):
                continue
            event = json.loads(line[5:].strip())
            if "error" in event:
                raise ValueError(f"model refused: {event['error'].get('status', 'error')}")
            turn.usage = event.get("usageMetadata", turn.usage)
            now = (time.monotonic() - started) * 1000
            for part in ((event.get("candidates") or [{}])[0].get("content") or {}).get("parts", []):
                if "functionCall" in part:
                    turn.calls.append(part["functionCall"])
                    turn.tool_call_ms = turn.tool_call_ms if turn.tool_call_ms is not None else now
                elif "text" in part and not part.get("thought"):
                    turn.first_token_ms = turn.first_token_ms if turn.first_token_ms is not None else now
                    text.append(part["text"])
                    spoken = run_gates.tone_of("".join(text))[1]
                    if turn.first_sentence_ms is None and SENTENCE_END.search(spoken):
                        turn.first_sentence_ms = now
    turn.reply = "".join(text)
    if turn.reply and turn.first_sentence_ms is None:
        turn.first_sentence_ms = (time.monotonic() - started) * 1000


def first_sentence(reply: str) -> str:
    spoken = run_gates.tone_of(reply)[1]
    found = SENTENCE_END.search(spoken)
    return spoken[:found.end()].strip() if found else spoken.strip()


def speak_first(key: str, sentence: str) -> tuple[float, dict]:
    """Time to the first audio chunk of the app's speech request for one sentence."""
    request_spec = gemini_speech.load_request(SPEECH_REQUEST)
    body = gemini_speech.body(request_spec, sentence, TONE_STYLE)
    request = urllib.request.Request(gemini_speech.API.format(model=TTS_MODEL), data=json.dumps(body).encode(),
                                     headers={"Content-Type": "application/json", "x-goog-api-key": key}, method="POST")
    started, first, usage = time.monotonic(), None, {}
    with urllib.request.urlopen(request, timeout=TIMEOUT_S) as answer:
        for raw in answer:
            line = raw.decode().strip()
            if not line.startswith("data:"):
                continue
            event = json.loads(line[5:].strip())
            usage = event.get("usageMetadata", usage)
            if first is None and gemini_speech.audio_of(event, request_spec["rate"]):
                first = (time.monotonic() - started) * 1000
    return first if first is not None else (time.monotonic() - started) * 1000, usage

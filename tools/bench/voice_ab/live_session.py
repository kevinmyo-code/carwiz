"""One Gemini Live socket: sends the wire messages and timestamps what comes back."""

from __future__ import annotations

import asyncio
import base64
import json
import time
import urllib.parse
from dataclasses import dataclass, field

import websockets

from phone_line import LIVE_IN_RATE

ADDRESS = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"
OUT_RATE = 24_000
SETUP_TIMEOUT_S = 20


class LiveRefused(Exception):
    """The socket closed or answered with an error before the turn finished."""


@dataclass
class Heard:
    """What the server sent during one turn, with times in seconds from `since`."""
    since: float
    first_audio: float | None = None
    audio_bytes: int = 0
    words: list = field(default_factory=list)
    heard_user: list = field(default_factory=list)
    tool_calls: list = field(default_factory=list)
    tool_call_at: float | None = None
    interrupted_at: float | None = None
    complete_at: float | None = None
    usage: list = field(default_factory=list)

    def reply(self) -> str:
        return "".join(self.words).strip()

    def speech_seconds(self) -> float:
        return self.audio_bytes / 2 / OUT_RATE


def setup_message(model: str, system: dict | None, tools: list | None, manual_turns: bool, voice: str) -> dict:
    setup = {
        "model": f"models/{model}",
        "generationConfig": {
            "responseModalities": ["AUDIO"],
            "speechConfig": {"voiceConfig": {"prebuiltVoiceConfig": {"voiceName": voice}}},
        },
        "inputAudioTranscription": {},
        "outputAudioTranscription": {},
    }
    if system:
        setup["systemInstruction"] = system
    if tools:
        setup["tools"] = tools
    if manual_turns:
        setup["realtimeInputConfig"] = {"automaticActivityDetection": {"disabled": True}}
    return {"setup": setup}


class LiveSession:
    def __init__(self, key: str, model: str):
        self.url = f"{ADDRESS}?key={urllib.parse.quote(key, safe='')}"
        self.model = model
        self.socket = None
        self.inbox: asyncio.Queue = asyncio.Queue()
        self.reader = None
        self.all_usage: list = []

    async def open(self, system: dict | None, tools: list | None, manual_turns: bool, voice: str = "Charon") -> None:
        self.socket = await websockets.connect(self.url, max_size=None, open_timeout=SETUP_TIMEOUT_S)
        await self.send(setup_message(self.model, system, tools, manual_turns, voice))
        self.reader = asyncio.create_task(self._read())
        message = await asyncio.wait_for(self.inbox.get(), SETUP_TIMEOUT_S)
        if "setupComplete" not in message[1]:
            raise LiveRefused(f"setup answered {json.dumps(message[1])[:300]}")

    async def close(self) -> None:
        if self.reader:
            self.reader.cancel()
        if self.socket:
            await self.socket.close()

    async def _read(self) -> None:
        try:
            async for raw in self.socket:
                message = json.loads(raw)
                if "usageMetadata" in message:
                    self.all_usage.append(message["usageMetadata"])
                await self.inbox.put((time.monotonic(), message))
        except websockets.ConnectionClosed as closed:
            await self.inbox.put((time.monotonic(), {"closed": {"code": closed.code, "reason": str(closed.reason)[:300]}}))

    async def send(self, message: dict) -> None:
        await self.socket.send(json.dumps(message))

    async def history(self, turns: list, complete: bool = False) -> None:
        if turns:
            await self.send({"clientContent": {"turns": turns, "turnComplete": complete}})

    async def say_text_content(self, content: dict) -> float:
        await self.send({"clientContent": {"turns": [content], "turnComplete": True}})
        return time.monotonic()

    async def audio(self, pcm: bytes) -> None:
        data = base64.b64encode(pcm).decode()
        await self.send({"realtimeInput": {"audio": {"mimeType": f"audio/pcm;rate={LIVE_IN_RATE}", "data": data}}})

    async def activity(self, name: str) -> float:
        await self.send({"realtimeInput": {name: {}}})
        return time.monotonic()

    async def answer_tools(self, calls: list, answer) -> None:
        responses = [{"id": c.get("id"), "name": c["name"], "response": answer(c)} for c in calls]
        await self.send({"toolResponse": {"functionResponses": responses}})

    def drain(self, heard: Heard) -> None:
        while not self.inbox.empty():
            self.note(heard, *self.inbox.get_nowait())

    def note(self, heard: Heard, at: float, message: dict) -> None:
        t = at - heard.since
        if "closed" in message or "error" in message:
            raise LiveRefused(json.dumps(message)[:300])
        if "usageMetadata" in message:
            heard.usage.append(message["usageMetadata"])
        if "toolCall" in message:
            heard.tool_calls += message["toolCall"].get("functionCalls", [])
            heard.tool_call_at = heard.tool_call_at if heard.tool_call_at is not None else t
        content = message.get("serverContent") or {}
        for part in (content.get("modelTurn") or {}).get("parts", []):
            data = (part.get("inlineData") or {}).get("data")
            if data:
                heard.first_audio = heard.first_audio if heard.first_audio is not None else t
                heard.audio_bytes += len(base64.b64decode(data))
        if content.get("outputTranscription", {}).get("text"):
            heard.words.append(content["outputTranscription"]["text"])
        if content.get("inputTranscription", {}).get("text"):
            heard.heard_user.append(content["inputTranscription"]["text"])
        if content.get("interrupted"):
            heard.interrupted_at = heard.interrupted_at if heard.interrupted_at is not None else t
        if content.get("turnComplete"):
            heard.complete_at = t

    async def listen(self, heard: Heard, until, timeout_s: float) -> Heard:
        """Notes messages into `heard` until `until(heard)` is true or the timeout passes."""
        deadline = time.monotonic() + timeout_s
        while not until(heard):
            left = deadline - time.monotonic()
            if left <= 0:
                break
            try:
                at, message = await asyncio.wait_for(self.inbox.get(), left)
            except asyncio.TimeoutError:
                break
            self.note(heard, at, message)
        return heard

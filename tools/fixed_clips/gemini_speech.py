"""Ask Gemini for one line of speech, exactly as the phone asks (shared/gemini/speech-request.json)."""

from __future__ import annotations

import base64
import copy
import json
import re
import urllib.request
from pathlib import Path

API = "https://generativelanguage.googleapis.com/v1beta/models/{model}:streamGenerateContent?alt=sse"
KEY_NAME = "GEMINI_API_KEY"
KEY_SHAPE = re.compile(r"[A-Za-z0-9._-]+")
RATE = re.compile(r"rate=(\d+)")
TIMEOUT_S = 60


class SpeechRefused(Exception):
    """A refusal that a retry cannot fix, such as a bad key or a bad request."""


def read_key(properties: Path) -> str:
    """The GEMINI_API_KEY line of local.properties. The key is never printed: errors name the file only."""
    if not properties.is_file():
        raise SpeechRefused(f"{properties} does not exist; set OTTO_LOCAL_PROPERTIES or pass --properties")
    for line in properties.read_text(encoding="utf-8").splitlines():
        name, sep, value = line.partition("=")
        if sep and name.strip() == KEY_NAME:
            key = value.strip()
            if not KEY_SHAPE.fullmatch(key):
                raise SpeechRefused(f"the {KEY_NAME} line of {properties} does not hold a key")
            return key
    raise SpeechRefused(f"{properties} has no {KEY_NAME} line")


def load_request(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def voice(request: dict) -> str:
    return request["body"]["generationConfig"]["speechConfig"]["voiceConfig"]["voice"]


def body(request: dict, words: str, style: str) -> dict:
    """The phone's request body (GeminiSpeechWire.body) with the line's words and style in their places."""
    values = {request["sentence"]: words, request["style"]: style}

    def fill(node):
        if isinstance(node, dict):
            return {k: fill(v) for k, v in node.items()}
        if isinstance(node, list):
            return [fill(v) for v in node]
        return values.get(node, node) if isinstance(node, str) else node
    return fill(copy.deepcopy(request["body"]))


def audio_of(event: dict, rate: int) -> bytes:
    """GeminiSpeechWire.audioOf: the event's inline audio, refused on an error, a block or another rate."""
    if "error" in event:
        raise SpeechRefused(f"text to speech refused: {event['error'].get('status', 'error')}")
    block = (event.get("promptFeedback") or {}).get("blockReason")
    if block:
        raise SpeechRefused(f"text to speech blocked: {block}")
    out = bytearray()
    for part in ((event.get("candidates") or [{}])[0].get("content") or {}).get("parts", []):
        inline = part.get("inlineData") or {}
        if not inline.get("data"):
            continue
        found = RATE.search(inline.get("mimeType", ""))
        got = int(found.group(1)) if found else rate
        if got != rate:
            raise ValueError(f"text to speech sent {got} Hz audio, the speaker plays {rate} Hz")
        out += base64.b64decode(inline["data"])
    return bytes(out)


def speak(key: str, request: dict, words: str, style: str) -> tuple[bytes, dict]:
    """One streamed request: the line's PCM16 and the last usageMetadata."""
    req = urllib.request.Request(
        API.format(model=request["model"]),
        data=json.dumps(body(request, words, style)).encode("utf-8"),
        headers={"Content-Type": "application/json", "x-goog-api-key": key},
        method="POST",
    )
    pcm, usage = bytearray(), {}
    with urllib.request.urlopen(req, timeout=TIMEOUT_S) as resp:
        for raw in resp:
            line = raw.decode("utf-8").strip()
            if line.startswith("data:"):
                event = json.loads(line[5:].strip())
                usage = event.get("usageMetadata", usage)
                pcm += audio_of(event, request["rate"])
    if pcm[:4] == b"RIFF":
        raise ValueError("text to speech sent a WAV header, which the phone would play as noise")
    if len(pcm) % 2:
        raise ValueError("text to speech audio ended mid-sample")
    return bytes(pcm), usage

"""Ask Cartesia Sonic for one line of speech, in the voice, model and tone settings the phone's direct voice uses.

The voice, the model, the API version and each tone's emotion and speed are read from the Kotlin sources
(SonicVoice.kt, SonicWire.kt, CartesiaWire.kt), so they live in one place. A tone's style is the JSON of the
generation_config the phone sends for it, so a speed or emotion change marks its clips stale.

The price is the higher Cartesia plan in docs/recommendations/running-costs.md: $0.078 for a 1.6-minute call,
at the renderer's 750 characters a minute. Cartesia bills Sonic by the character.
"""

from __future__ import annotations

import json
import os
import re
import urllib.request
from pathlib import Path

CARTESIA = Path(__file__).resolve().parents[2] / "shared" / "cartesia" / "src" / "commonMain" / "kotlin" / "app" / "otto" / "cartesia"
API = "https://api.cartesia.ai/tts/bytes"
KEY_NAME = "CARTESIA_API_KEY"
TIMEOUT_S = 60
USD_PER_CHAR = 0.078 / (1.6 * 750)
ENTRY = re.compile(r"^\s*\w+\(Tone\.(\w+), (null|\"[^\"]*\"), ([\w.]+)(?:, \"[^\"]*\")?\),?$", re.MULTILINE)
NAMED = re.compile(r"\bTone\.(\w+)")


class SpeechRefused(Exception):
    """A refusal that a retry cannot fix, such as a missing key."""


def constant(path: Path, name: str) -> str:
    found = re.search(rf"const val {name} = \"?([^\"\n]+)\"?", path.read_text(encoding="utf-8"))
    if not found:
        raise ValueError(f"no {name} in {path}")
    return found.group(1).strip()


def tone_settings(path: Path) -> dict[str, dict]:
    """Each tone's generation_config, from the SonicVoice table: emotion when it has one, then speed. A row it cannot read fails."""
    text = path.read_text(encoding="utf-8")
    settings = {}
    for tone, emotion, speed in ENTRY.findall(text):
        pace = float(speed) if re.fullmatch(r"[\d.]+", speed) else float(constant(path, speed))
        settings[tone] = {**({"emotion": json.loads(emotion)} if emotion != "null" else {}), "speed": pace}
    if not settings:
        raise ValueError(f"no tone in {path}")
    unread = sorted(set(NAMED.findall(text)) - set(settings))
    if unread:
        raise ValueError(f"cannot read the row of {', '.join(unread)} in {path}")
    return settings


def usd(words: str) -> float:
    return len(words) * USD_PER_CHAR


def style(setting: dict) -> str:
    return json.dumps(setting, separators=(",", ":"))


def read_key(properties: Path, environ=os.environ) -> str:
    """CARTESIA_API_KEY from the environment, else from local.properties. The key is never printed."""
    if environ.get(KEY_NAME):
        return environ[KEY_NAME].strip()
    if not properties.is_file():
        raise SpeechRefused(f"{KEY_NAME} is not set and {properties} does not exist")
    for line in properties.read_text(encoding="utf-8").splitlines():
        name, sep, value = line.partition("=")
        if sep and name.strip() == KEY_NAME and value.strip():
            return value.strip()
    raise SpeechRefused(f"{KEY_NAME} is not set and {properties} has no {KEY_NAME} line")


def body(model: str, voice: str, rate: int, words: str, style_json: str) -> dict:
    """SonicWire.generation's fields for one line, without the socket's context."""
    return {
        "model_id": model,
        "transcript": words,
        "voice": {"id": voice},
        "output_format": {"container": "raw", "encoding": "pcm_s16le", "sample_rate": rate},
        "language": "en",
        "generation_config": json.loads(style_json),
    }


def speak(key: str, version: str, request: dict) -> bytes:
    """One request: the line's raw PCM16."""
    req = urllib.request.Request(
        API,
        data=json.dumps(request).encode("utf-8"),
        headers={"Content-Type": "application/json", "Cartesia-Version": version, "Authorization": f"Bearer {key}"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=TIMEOUT_S) as resp:
        pcm = resp.read()
    if pcm[:4] == b"RIFF":
        raise ValueError("text to speech sent a WAV header, which the phone would play as noise")
    if len(pcm) % 2:
        raise ValueError("text to speech audio ended mid-sample")
    return pcm

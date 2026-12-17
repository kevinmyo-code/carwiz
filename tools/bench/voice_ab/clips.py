"""Spoken input for the bench: each line said once by Gemini speech, kept on disk so reruns cost nothing."""

from __future__ import annotations

import hashlib
import sys
from pathlib import Path

from phone_line import phone_line, wideband
from prices import TTS_MODEL, Ledger

TOOLS = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(TOOLS / "fixed_clips"))
import gemini_speech

CACHE = TOOLS.parent / "build" / "voice_ab" / "clips"
SPEECH_REQUEST = TOOLS.parent / "shared" / "gemini" / "speech-request.json"
SPEAKERS = {
    "driver": ("Kore", "a driver talking to a mechanic on the phone, casual, normal pace"),
    "shop": ("Puck", "a busy auto shop service writer answering the phone, quick and a little distracted"),
}
SOURCE_RATE = 24_000


def raw(key: str, words: str, speaker: str, ledger: Ledger) -> bytes:
    voice, style = SPEAKERS[speaker]
    name = hashlib.sha256(f"{voice}|{style}|{words}".encode()).hexdigest()[:16]
    path = CACHE / f"{speaker}-{name}.pcm"
    if path.is_file():
        return path.read_bytes()
    request = gemini_speech.load_request(SPEECH_REQUEST)
    request["body"]["generationConfig"]["speechConfig"]["voiceConfig"]["voice"] = voice
    ledger.check()
    pcm, usage = gemini_speech.speak(key, request, words, style)
    ledger.charge("input clips (tts)", TTS_MODEL, usage)
    CACHE.mkdir(parents=True, exist_ok=True)
    path.write_bytes(pcm)
    return pcm


def driver_line(key: str, words: str, ledger: Ledger) -> bytes:
    """A driver's words as the phone's microphone hands them on, 16 kHz."""
    return wideband(raw(key, words, "driver", ledger), SOURCE_RATE)


def shop_line(key: str, words: str, ledger: Ledger) -> bytes:
    """A shop's words as a phone line delivers them: 8 kHz mu-law, back at 16 kHz."""
    return phone_line(raw(key, words, "shop", ledger), SOURCE_RATE)

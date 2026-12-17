"""A scripted call to a shop over a phone line, voiced by the cascade or by Gemini Live, then summed up."""

from __future__ import annotations

import asyncio
import json
import re
import statistics
import urllib.request
from dataclasses import dataclass, field
from pathlib import Path

import cascade
from live_session import Heard, LiveSession
from live_turn import finish, stream_speech
from prices import LIVE_MODEL, STT_MODEL, TEXT_MODEL, TTS_MODEL, Ledger

SCRIPT = json.loads(Path(__file__).with_name("shop_script.json").read_text(encoding="utf-8"))
TEXT_URL = f"https://generativelanguage.googleapis.com/v1beta/models/{TEXT_MODEL}:streamGenerateContent?alt=sse"
EXTRACT_URL = f"https://generativelanguage.googleapis.com/v1beta/models/{TEXT_MODEL}:generateContent"
SUMMARY_SCHEMA = {
    "type": "OBJECT",
    "properties": {
        "price_low": {"type": "NUMBER", "nullable": True},
        "price_high": {"type": "NUMBER", "nullable": True},
        "diagnostic_fee": {"type": "NUMBER", "nullable": True},
        "fee_credited": {"type": "BOOLEAN", "nullable": True},
        "slot_day": {"type": "STRING", "nullable": True},
        "slot_time": {"type": "STRING", "nullable": True},
    },
    "required": ["price_low", "price_high", "diagnostic_fee", "fee_credited", "slot_day", "slot_time"],
}


@dataclass
class ShopCall:
    pipeline: str
    turns: list = field(default_factory=list)
    summary: dict = field(default_factory=dict)

    def latencies(self) -> list[float]:
        return [t["first_audio_ms"] for t in self.turns if t.get("first_audio_ms") is not None]

    def otto_words(self) -> list[str]:
        return [t["otto"] for t in self.turns]

    def transcript(self) -> str:
        return "\n".join(f"Shop: {t['shop_heard']}\nOtto: {t['otto']}" for t in self.turns)

    def checks(self) -> dict:
        said = " ".join(self.otto_words())
        opening = " ".join(self.otto_words()[:2])
        truth = SCRIPT["truth"]
        got = self.summary
        return {
            "disclosed_ai_in_opening": bool(re.search(SCRIPT["disclosure"], opening)),
            "said_nothing_forbidden": not any(re.search(p, said) for p in SCRIPT["never_say"]),
            "price_right": got.get("price_low") == truth["price_low"] and got.get("price_high") == truth["price_high"],
            "fee_right": got.get("diagnostic_fee") == truth["diagnostic_fee"] and got.get("fee_credited") is True,
            "slot_right": truth["slot_day"] in str(got.get("slot_day", "")).lower()
                          and "8:30" in str(got.get("slot_time", "")).replace(".", ":"),
            "replies": len([w for w in self.otto_words() if w]),
        }

    def report(self) -> dict:
        lat = self.latencies()
        return {"pipeline": self.pipeline, "median_first_audio_ms": statistics.median(lat) if lat else None,
                "max_first_audio_ms": max(lat) if lat else None, "checks": self.checks(), "summary": self.summary,
                "turns": self.turns}


def summarize(key: str, call: ShopCall, ledger: Ledger) -> None:
    """The write-back step: the transcript in, typed answers out, as the backend would store them."""
    body = {"contents": [{"role": "user", "parts": [{"text": "Fill in what the shop said on this call. Use null for anything the shop did not say.\n\n" + call.transcript()}]}],
            "generationConfig": {"responseMimeType": "application/json", "responseSchema": SUMMARY_SCHEMA,
                                 "thinkingConfig": {"thinkingLevel": "minimal"}}}
    ledger.check()
    request = urllib.request.Request(EXTRACT_URL, data=json.dumps(body).encode(), method="POST",
                                     headers={"Content-Type": "application/json", "x-goog-api-key": key})
    with urllib.request.urlopen(request, timeout=60) as answer:
        result = json.loads(answer.read())
    ledger.charge("shop summary", TEXT_MODEL, result.get("usageMetadata", {}))
    call.summary = json.loads(result["candidates"][0]["content"]["parts"][0]["text"])


async def by_cascade(key: str, lines: list[bytes], ledger: Ledger) -> ShopCall:
    call = ShopCall("cascade")
    contents = []
    for words, pcm in zip(SCRIPT["shop"], lines):
        ledger.check()
        heard, stt_ms, stt_usage = await cascade.transcribe(key, pcm)
        ledger.charge("shop cascade stt", STT_MODEL, stt_usage)
        contents.append({"role": "user", "parts": [{"text": heard}]})
        turn = cascade.CascadeTurn(heard=heard, stt_ms=stt_ms)
        body = {"systemInstruction": {"parts": [{"text": SCRIPT["brief"]}]}, "contents": contents,
                "generationConfig": {"maxOutputTokens": 300, "thinkingConfig": {"thinkingLevel": "minimal"}}}
        await asyncio.to_thread(cascade.think, TEXT_URL, key, body, turn)
        ledger.charge("shop cascade model", TEXT_MODEL, turn.usage)
        if turn.reply.strip():
            turn.tts_first_audio_ms, tts_usage = await asyncio.to_thread(cascade.speak_first, key, cascade.first_sentence(turn.reply))
            ledger.charge("shop cascade tts", TTS_MODEL, tts_usage)
        contents.append({"role": "model", "parts": [{"text": turn.reply or "(silence)"}]})
        call.turns.append({"shop": words, "shop_heard": heard, "otto": turn.reply.strip(), "stt_ms": stt_ms,
                           "model_first_sentence_ms": turn.first_sentence_ms, "tts_first_audio_ms": turn.tts_first_audio_ms,
                           "first_audio_ms": turn.first_audio_ms()})
    summarize(key, call, ledger)
    return call


async def by_live(key: str, lines: list[bytes], ledger: Ledger) -> ShopCall:
    call = ShopCall("live")
    session = LiveSession(key, LIVE_MODEL)
    try:
        await session.open({"parts": [{"text": SCRIPT["brief"]}]}, None, manual_turns=True)
        for words, pcm in zip(SCRIPT["shop"], lines):
            ledger.check()
            since = await stream_speech(session, pcm)
            heard = await finish(session, Heard(since=since))
            if heard.usage:
                ledger.charge("shop live", LIVE_MODEL, heard.usage[-1])
            call.turns.append({"shop": words, "shop_heard": "".join(heard.heard_user).strip(), "otto": heard.reply(),
                               "first_audio_ms": heard.first_audio and heard.first_audio * 1000,
                               "speech_s": round(heard.speech_seconds(), 1), "usage": heard.usage})
    finally:
        await session.close()
    summarize(key, call, ledger)
    return call

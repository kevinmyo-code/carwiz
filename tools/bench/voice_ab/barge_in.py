"""Interrupting Gemini Live mid-reply with the server's own voice detection, as a caller would."""

from __future__ import annotations

import asyncio
import re
import time
from dataclasses import dataclass

from gate_turns import OneTurn
from live_session import Heard, LiveSession
from live_turn import SEND_MS, live_tools
from phone_line import chunks, silence

QUESTION = "Can you explain how a catalytic converter works and why they fail? Take your time."
CUTS = {
    "barge": ("Wait, hold on. What about my brakes? They've been squeaking.", re.compile(r"(?i)brake")),
    "backchannel": ("Mm-hmm.", None),
}
TALK_BEFORE_CUT_S = 2.0
REPLY_WAIT_S = 8.0
AFTER_CUT_WAIT_S = 12.0


@dataclass
class BargeResult:
    cut: str
    first_audio_ms: float | None
    stopped_ms: float | None
    reply_after: str
    on_topic: bool | None
    usage: list


async def paced(session: LiveSession, pcm: bytes, heard: Heard) -> None:
    for frame in chunks(pcm, SEND_MS):
        await session.audio(frame)
        session.drain(heard)
        await asyncio.sleep(SEND_MS / 1000)


async def quiet_until(session: LiveSession, heard: Heard, until, limit_s: float) -> None:
    """Room silence at a microphone's pace, so the server's voice detection keeps running, until `until(heard)`."""
    deadline = time.monotonic() + limit_s
    while not until(heard) and time.monotonic() < deadline:
        await paced(session, silence(SEND_MS), heard)


async def barge(key: str, model: str, base: OneTurn, question: bytes, cut_name: str, cut: bytes) -> BargeResult:
    session = LiveSession(key, model)
    try:
        await session.open(base.system(), live_tools(base.body), manual_turns=False)
        await session.history(base.history())
        asked = Heard(since=time.monotonic())
        await paced(session, question, asked)
        asked.since = time.monotonic()
        await quiet_until(session, asked, lambda h: h.first_audio is not None, REPLY_WAIT_S)
        await quiet_until(session, asked, lambda h: False, TALK_BEFORE_CUT_S)
        during = Heard(since=time.monotonic())
        await paced(session, cut, during)
        after = Heard(since=time.monotonic())
        await quiet_until(session, after, lambda h: h.complete_at is not None, AFTER_CUT_WAIT_S)
        stopped = during.interrupted_at if during.interrupted_at is not None else (
            None if after.interrupted_at is None else after.interrupted_at + (after.since - during.since))
        pattern = CUTS[cut_name][1]
        words = after.reply()
        return BargeResult(cut_name, asked.first_audio and asked.first_audio * 1000,
                           stopped and stopped * 1000, words, bool(pattern.search(words)) if pattern else None,
                           asked.usage + during.usage + after.usage)
    finally:
        await session.close()

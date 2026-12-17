"""One turn of a gate or probe answered by Gemini Live, from typed words or from speech."""

from __future__ import annotations

import asyncio
import copy
import json
import time

from gate_turns import OneTurn
from live_session import Heard, LiveRefused, LiveSession
from phone_line import chunks

SEND_MS = 100
TURN_TIMEOUT_S = 30
USAGE_WAIT_S = 1.5


def live_tools(body: dict) -> list:
    """The app's tool declarations, made blocking so the model waits for each answer as the cascade does."""
    tools = copy.deepcopy(body.get("tools") or [])
    for tool in tools:
        for declaration in tool.get("functionDeclarations", []):
            declaration["behavior"] = "BLOCKING"
    return tools


def flattened(contents: list) -> list:
    """History with tool calls and answers written as text, for a socket that refuses them as parts."""
    out = []
    for content in contents:
        parts = []
        for part in content["parts"]:
            if "functionCall" in part:
                call = part["functionCall"]
                parts.append({"text": f"(Otto called {call['name']} with {json.dumps(call.get('args', {}))})"})
            elif "functionResponse" in part:
                answer = part["functionResponse"]
                parts.append({"text": f"(The app answered {answer['name']}: {json.dumps(answer.get('response', {}))})"})
            else:
                parts.append({k: v for k, v in part.items() if k == "text"})
        out.append({"role": content["role"], "parts": parts})
    return out


def has_tool_parts(contents: list) -> bool:
    return any("functionCall" in p or "functionResponse" in p for c in contents for p in c["parts"])


def done(heard: Heard) -> bool:
    return heard.complete_at is not None or bool(heard.tool_calls)


async def stream_speech(session: LiveSession, pcm: bytes) -> float:
    """The words at the pace a microphone gives them, then the end of the user's activity."""
    await session.activity("activityStart")
    for frame in chunks(pcm, SEND_MS):
        await session.audio(frame)
        await asyncio.sleep(SEND_MS / 1000)
    return await session.activity("activityEnd")


async def finish(session: LiveSession, heard: Heard) -> Heard:
    await session.listen(heard, done, TURN_TIMEOUT_S)
    await session.listen(heard, lambda h: bool(h.usage), USAGE_WAIT_S)
    return heard


async def answer(key: str, model: str, turn: OneTurn, speech: bytes | None, flat: bool) -> tuple[Heard, float]:
    """Times are from the end of the user's input: the typed turn's send, or activityEnd after the speech."""
    history = flattened(turn.history()) if flat else turn.history()
    session = LiveSession(key, model)
    opened = time.monotonic()
    try:
        await session.open(turn.system(), live_tools(turn.body), manual_turns=True)
        setup_ms = (time.monotonic() - opened) * 1000
        if speech is None:
            await session.history(history)
            last = flattened([turn.last()])[0] if flat else turn.last()
            since = await session.say_text_content(last)
        else:
            context = [{"role": "user", "parts": turn.added_context()}] if turn.added_context() else []
            await session.history(history + context)
            since = await stream_speech(session, speech)
        return await finish(session, Heard(since=since)), setup_ms
    finally:
        await session.close()


async def live_turn(key: str, model: str, turn: OneTurn, speech: bytes | None) -> tuple[Heard, float, bool]:
    """Sends the history as the app holds it; if Live refuses tool parts there, sends it again written as text."""
    try:
        heard, setup_ms = await answer(key, model, turn, speech, flat=False)
        return heard, setup_ms, False
    except LiveRefused:
        if not has_tool_parts(turn.body["contents"]):
            raise
    heard, setup_ms = await answer(key, model, turn, speech, flat=True)
    return heard, setup_ms, True

"""Anthropic's Messages API and Bedrock's Converse API on localhost, with invented answers, and a dump to ask them with."""

from __future__ import annotations

import json
import tempfile
import threading
import urllib.parse
from dataclasses import dataclass, field
from email.message import Message
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path

import services

KEY = "anthropic-api-key-ZmFrZS1rZXktZm9yLXRoZS1nYXRlcw"
BEDROCK_KEY = "bedrock-api-key-ZmFrZS1rZXktZm9yLXRoZS1nYXRlcw+/="
MODEL = "claude-haiku-5-5"
STAND_IN_MODEL = "us.anthropic.claude-haiku-4-5-20251001-v1:0"
STAND_IN_PATH = f"/model/{urllib.parse.quote(STAND_IN_MODEL, safe='')}/converse"
KEY_LINES = f"{services.ANTHROPIC.key_name}={KEY}\n{services.BEDROCK.key_name}={BEDROCK_KEY}\n"
USAGE = {"input_tokens": 100_000, "output_tokens": 20_000, "cache_creation_input_tokens": 40_000, "cache_read_input_tokens": 500_000}
STAND_IN_USAGE = {"inputTokens": 10_000, "outputTokens": 2_000, "cacheReadInputTokens": 50_000, "cacheWriteInputTokens": 4_000}


@dataclass(frozen=True)
class Tool:
    name: str
    args: dict = field(default_factory=dict)


REPLIES = {
    "Is a RAV4 reliable?": ["[tone:advisor] From what I know, ", "it is generally reliable."],
    "Is a Civic reliable?": ["NHTSA records show it is fine. Let me know if there is anything else."],
    "My light is on.": ["[tone:concerned] Is it steady or flashing?"],
    "Any recalls?": [Tool("look_up_known_issues")],
    "Connect once.": ["Trying now.", Tool("connect_adapter")],
    "Connect twice.": [Tool("connect_adapter"), Tool("connect_adapter")],
    "Switch to my F-150.": [Tool("manage_car", {"action": "switch", "car": "F-150", "sure": True})],
    "What does P0420 mean?": ["P0420 means the catalyst is weak."],
    "How hot is it?": ["[tone:steady] About 198 \u00b0F, which is normal for a warm engine. It has held there since you started it,\n",
                       "so the thermostat and the fan are doing their job."],
    "Refuse this.": [],
    "Refuse this in words.": ["I can't help with that."],
}


def messages_reply(said: str) -> dict:
    content = [{"type": "tool_use", "id": f"toolu_{part.name}", "name": part.name, "input": part.args} if isinstance(part, Tool)
               else {"type": "text", "text": part} for part in REPLIES[said]]
    return {"type": "message", "role": "assistant", "content": content, "usage": USAGE,
            "stop_reason": "refusal" if said.startswith("Refuse") else "end_turn"}


def converse_reply(said: str) -> dict:
    content = [{"toolUse": {"toolUseId": f"tooluse_{part.name}", "name": part.name, "input": part.args}} if isinstance(part, Tool)
               else {"text": part} for part in REPLIES[said]]
    return {"output": {"message": {"role": "assistant", "content": content}}, "stopReason": "end_turn", "usage": STAND_IN_USAGE}


@dataclass(frozen=True)
class Asked:
    path: str
    headers: Message
    body: dict

    def said(self) -> str:
        return self.body["messages"][-1]["content"][0]["text"]


class Services(BaseHTTPRequestHandler):
    seen: list[Asked] = []
    status = 200
    busy: list[int] = []
    endpoint = ""
    waited: list[int] = []

    def do_POST(self):
        asked = Asked(self.path, self.headers, json.loads(self.rfile.read(int(self.headers["Content-Length"]))))
        Services.seen.append(asked)
        status = Services.busy.pop(0) if Services.busy else Services.status
        if status != 200:
            self.send_response(status)
            self.end_headers()
            return
        reply = messages_reply if self.path == "/v1/messages" else converse_reply
        data = json.dumps(reply(asked.said())).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def log_message(self, *args):
        pass


def started() -> HTTPServer:
    server = HTTPServer(("127.0.0.1", 0), Services)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    Services.endpoint = f"http://127.0.0.1:{server.server_port}"
    return server


def messages_body(said: str, history: list | None) -> dict:
    return {"model": MODEL, "max_tokens": 800, "system": [{"type": "text", "text": "You are Otto."}], "stream": True,
            "messages": (history or []) + [{"role": "user", "content": [{"type": "text", "text": said}]}]}


def converse_body(said: str) -> dict:
    return {"system": [{"text": "You are Otto."}], "messages": [{"role": "user", "content": [{"text": said}]}]}


def workspace(gates: dict, model: str = MODEL, key_lines: str = KEY_LINES) -> tuple[Path, Path, Path]:
    """A dump of the gates, their cases, and a local.properties, in a new temporary folder."""
    root = Path(tempfile.mkdtemp())
    bodies, cases = root / "gates", root / "cases"
    bodies.mkdir()
    cases.mkdir()
    for name, (said, expect, history) in gates.items():
        dump = {"case": name, "topics": [], "model": model, "body": messages_body(said, history),
                "stand_in": {"model": STAND_IN_MODEL, "body": converse_body(said)}}
        (bodies / f"{name}.json").write_text(json.dumps(dump))
        (cases / f"{name}.json").write_text(json.dumps({"name": name, "expect": expect}))
    props = root / "local.properties"
    props.write_text(f"sdk.dir=/opt/android-sdk\n{key_lines}", encoding="utf-8")
    return bodies, cases, props

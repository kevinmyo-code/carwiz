"""The language models that the speed bench times: the request each one takes, and the events it streams back.

The app's request is a Bedrock Converse body. Each model here gets the same brief, tools and messages in the shape that
its own service takes, with the same marks for the prompt cache where the service has them.
"""

from __future__ import annotations

import json
import urllib.parse
from collections.abc import Callable, Iterator
from dataclasses import dataclass

import aws_login
import prices

REGION = "us-east-2"
ANTHROPIC_VERSION = "2026-10-21"
CACHED = {"cache_control": {"type": "ephemeral"}}
NO_THINKING = {"thinking": {"type": "disabled"}}


@dataclass(frozen=True)
class Words:
    text: str


@dataclass(frozen=True)
class Called:
    tool: str


@dataclass(frozen=True)
class Spent:
    """What the reply cost, in the token counts of a Converse usage, and the service's own time for it."""
    usage: dict
    server_ms: int | None = None


class Broken(OSError):
    """The service ended the reply with an error."""


@dataclass(frozen=True)
class Post:
    path: str
    headers: dict[str, str]
    body: bytes


@dataclass(frozen=True)
class Model:
    name: str
    endpoint: str
    id: str
    needs: tuple[str, ...]
    post: Callable[[str, dict, dict], Post]
    events: Callable[[Iterator[bytes]], Iterator[Words | Called | Spent]]


def blocks(converse: list[dict], block: Callable[[dict], dict]) -> list[dict]:
    """The converted blocks, where a cache point marks the block before it."""
    out: list[dict] = []
    for each in converse:
        if "cachePoint" in each:
            out[-1] = {**out[-1], **CACHED}
        else:
            out.append(block(each))
    return out


def result_text(result: dict) -> str:
    return "\n".join(part["text"] if "text" in part else json.dumps(part["json"]) for part in result["content"])


def anthropic_block(block: dict) -> dict:
    if "text" in block:
        return {"type": "text", "text": block["text"]}
    if "toolUse" in block:
        use = block["toolUse"]
        return {"type": "tool_use", "id": use["toolUseId"], "name": use["name"], "input": use["input"]}
    result = block["toolResult"]
    return {"type": "tool_result", "tool_use_id": result["toolUseId"], "content": result_text(result)}


def anthropic_tool(tool: dict) -> dict:
    spec = tool["toolSpec"]
    return {"name": spec["name"], "description": spec["description"], "input_schema": spec["inputSchema"]["json"]}


def anthropic_post(extra: dict) -> Callable[[str, dict, dict], Post]:
    def post(model: str, converse: dict, settings: dict) -> Post:
        body = {
            "model": model,
            "max_tokens": converse["inferenceConfig"]["maxTokens"],
            "system": blocks(converse["system"], anthropic_block),
            "tools": blocks(converse["toolConfig"]["tools"], anthropic_tool),
            "messages": [{"role": said["role"], "content": blocks(said["content"], anthropic_block)} for said in converse["messages"]],
            "stream": True,
            **extra,
        }
        headers = {"x-api-key": settings["ANTHROPIC_API_KEY"], "anthropic-version": ANTHROPIC_VERSION}
        return Post("/v1/messages", headers, json.dumps(body).encode())

    return post


def chat_messages(converse: list[dict]) -> Iterator[dict]:
    for said in converse:
        text = "\n".join(block["text"] for block in said["content"] if "text" in block)
        for block in said["content"]:
            if "toolResult" in block:
                yield {"role": "tool", "tool_call_id": block["toolResult"]["toolUseId"], "content": result_text(block["toolResult"])}
        calls = [{"id": use["toolUseId"], "type": "function", "function": {"name": use["name"], "arguments": json.dumps(use["input"])}}
                 for use in (block["toolUse"] for block in said["content"] if "toolUse" in block)]
        if calls:
            yield {"role": said["role"], "content": text or None, "tool_calls": calls}
        elif text:
            yield {"role": said["role"], "content": text}


def chat_tool(tool: dict) -> dict:
    spec = tool["toolSpec"]
    return {"type": "function", "function": {"name": spec["name"], "description": spec["description"], "parameters": spec["inputSchema"]["json"]}}


def cloudflare_post(model: str, converse: dict, settings: dict) -> Post:
    brief = "\n".join(block["text"] for block in converse["system"] if "text" in block)
    body = {
        "model": model,
        "max_tokens": converse["inferenceConfig"]["maxTokens"],
        "messages": [{"role": "system", "content": brief}, *chat_messages(converse["messages"])],
        "tools": [chat_tool(tool) for tool in converse["toolConfig"]["tools"] if "toolSpec" in tool],
        "temperature": 0,
        "chat_template_kwargs": {"enable_thinking": False},
        "stream": True,
        "stream_options": {"include_usage": True},
    }
    headers = {"authorization": f"Bearer {settings['CLOUDFLARE_API_TOKEN']}", "x-session-affinity": settings["SESSION"]}
    return Post(f"/client/v4/accounts/{settings['CLOUDFLARE_ACCOUNT_ID']}/ai/v1/chat/completions", headers, json.dumps(body).encode())


def bedrock_post(model: str, converse: dict, settings: dict) -> Post:
    path, body = f"/model/{urllib.parse.quote(model, safe='')}/converse-stream", json.dumps(converse).encode()
    host = f"bedrock-runtime.{REGION}.amazonaws.com"
    return Post(path, aws_login.signed(settings["AWS_LOGIN"].fresh(), REGION, host, path, body), body)


def server_sent(chunks: Iterator[bytes]) -> Iterator[dict]:
    held = b""
    for chunk in chunks:
        *lines, held = (held + chunk).split(b"\n")
        for line in lines:
            data = line.removeprefix(b"data:").strip()
            if line.startswith(b"data:") and data != b"[DONE]":
                yield json.loads(data)


def converse_usage(fresh: int, written: int, read: int, output: int) -> dict:
    return {"inputTokens": fresh, "cacheWriteInputTokens": written, "cacheReadInputTokens": read, "outputTokens": output}


def anthropic_events(chunks: Iterator[bytes]) -> Iterator[Words | Called | Spent]:
    asked, output = {}, 0
    for event in server_sent(chunks):
        match event["type"]:
            case "message_start":
                asked = event["message"]["usage"]
            case "content_block_start" if event["content_block"]["type"] == "tool_use":
                yield Called(event["content_block"]["name"])
            case "content_block_delta" if event["delta"]["type"] == "text_delta":
                yield Words(event["delta"]["text"])
            case "message_delta" if event["delta"].get("stop_reason") == "refusal":
                raise Broken("the model refused")
            case "message_delta":
                output = event["usage"]["output_tokens"]
            case "error":
                raise Broken(event["error"]["type"])
    yield Spent(converse_usage(asked["input_tokens"], asked.get("cache_creation_input_tokens") or 0, asked.get("cache_read_input_tokens") or 0, output))


def chat_events(chunks: Iterator[bytes]) -> Iterator[Words | Called | Spent]:
    usage = {}
    for event in server_sent(chunks):
        if event.get("error"):
            raise Broken(str(event["error"])[:80])
        usage = event.get("usage") or usage
        for choice in event.get("choices") or []:
            delta = choice.get("delta") or {}
            if delta.get("content"):
                yield Words(delta["content"])
            for call in delta.get("tool_calls") or []:
                if (call.get("function") or {}).get("name"):
                    yield Called(call["function"]["name"])
    cached = (usage.get("prompt_tokens_details") or {}).get("cached_tokens") or 0
    yield Spent(converse_usage(usage["prompt_tokens"] - cached, 0, cached, usage["completion_tokens"]))


def aws_frames(chunks: Iterator[bytes]) -> Iterator[tuple[dict[str, str], dict]]:
    """The headers and the JSON of each frame of an AWS event stream, whose headers here are all strings."""
    held = b""
    for chunk in chunks:
        held += chunk
        while len(held) >= 4 and len(held) >= int.from_bytes(held[:4], "big"):
            size, end = int.from_bytes(held[:4], "big"), 12 + int.from_bytes(held[4:8], "big")
            frame, held = held[:size], held[size:]
            headers, at = {}, 12
            while at < end:
                value_at = at + 1 + frame[at] + 3
                value_end = value_at + int.from_bytes(frame[value_at - 2:value_at], "big")
                headers[frame[at + 1:value_at - 3].decode()] = frame[value_at:value_end].decode()
                at = value_end
            yield headers, json.loads(frame[end:-4])


def bedrock_events(chunks: Iterator[bytes]) -> Iterator[Words | Called | Spent]:
    for headers, event in aws_frames(chunks):
        if headers[":message-type"] != "event":
            raise Broken(headers.get(":exception-type", headers[":message-type"]))
        match headers[":event-type"]:
            case "contentBlockStart" if "toolUse" in event["start"]:
                yield Called(event["start"]["toolUse"]["name"])
            case "contentBlockDelta" if "text" in event["delta"]:
                yield Words(event["delta"]["text"])
            case "metadata":
                yield Spent(event["usage"], event["metrics"]["latencyMs"])


TODAY = "haiku-4.5-amazon"
ANTHROPIC = "https://api.anthropic.com"
MODELS = {model.name: model for model in (
    Model(TODAY, f"https://bedrock-runtime.{REGION}.amazonaws.com", prices.HAIKU_MODEL, ("AWS_LOGIN",), bedrock_post, bedrock_events),
    Model("haiku-4.5-anthropic", ANTHROPIC, "claude-haiku-4-5", ("ANTHROPIC_API_KEY",), anthropic_post({}), anthropic_events),
    Model("haiku-5.5-anthropic", ANTHROPIC, "claude-haiku-5-5", ("ANTHROPIC_API_KEY",), anthropic_post(NO_THINKING), anthropic_events),
    *(Model(f"haiku-5.5-{effort}", ANTHROPIC, "claude-haiku-5-5", ("ANTHROPIC_API_KEY",),
            anthropic_post({**NO_THINKING, "output_config": {"effort": effort}}), anthropic_events) for effort in ("low", "high")),
    Model("phonellm-mini", "https://api.cloudflare.com", "@cf/daily-co/phonellm-mini-alpha-2", ("CLOUDFLARE_ACCOUNT_ID", "CLOUDFLARE_API_TOKEN"), cloudflare_post, chat_events),
)}

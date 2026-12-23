"""The two services that answer for Otto: Claude Haiku 5.5 on Anthropic's own API, and the stand-in on Amazon Bedrock.

Each service reads its key from local.properties, or else from the environment. The key is never printed, it goes only
to https (or to http on this machine), and no redirect is followed.
"""

from __future__ import annotations

import json
import os
import re
import urllib.parse
import urllib.request
from collections.abc import Callable
from dataclasses import dataclass
from pathlib import Path
from typing import NamedTuple

import prices

KEY_SHAPE = re.compile(r"[A-Za-z0-9+/=._-]+")
ANTHROPIC_HOST = "https://api.anthropic.com"
ANTHROPIC_VERSION = "2026-10-21"
REGION_NAME = "BEDROCK_REGION"
REGION_SHAPE = re.compile(r"[a-z]{2}(-[a-z]+)+-[0-9]+")
DEFAULT_REGION = "us-east-2"
TIMEOUT_S = 60
LOOPBACK = {"127.0.0.1", "localhost", "::1"}


class GateError(Exception):
    """A problem that stops the whole run: no key, no dump, an unsafe endpoint or a refused request."""


class Reply(NamedTuple):
    """The reply's words, the tools it called, its token counts as a Converse usage, and if the model refused to answer."""
    words: str
    calls: list[str]
    usage: dict
    refused: bool = False


class NoRedirects(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *args, **kwargs):
        return None


OPENER = urllib.request.build_opener(NoRedirects)


def safe(url: str) -> bool:
    parts = urllib.parse.urlparse(url)
    return parts.scheme == "https" or (parts.scheme == "http" and parts.hostname in LOOPBACK)


def setting(properties: Path, name: str) -> str:
    """The name's line of local.properties, or else its environment variable, as androidApp/build.gradle.kts reads it."""
    if properties.is_file():
        for line in properties.read_text(encoding="utf-8").splitlines():
            key, sep, value = line.partition("=")
            if sep and key.strip() == name:
                return value.strip()
    return os.environ.get(name, "").strip()


@dataclass(frozen=True)
class Service:
    name: str
    key_name: str
    host: Callable[[Path], str]
    url: Callable[[str, str], str]
    ask: Callable[[str, str, dict], Reply]

    def read_key(self, properties: Path) -> str:
        """The API key. The key is never printed: errors name the setting and the file only."""
        key = setting(properties, self.key_name)
        if not key:
            raise GateError(f"no {self.key_name} line in {properties} and no {self.key_name} in the environment")
        if not KEY_SHAPE.fullmatch(key):
            raise GateError(f"{self.key_name} does not hold an API key for {self.name}")
        return key

    def endpoint(self, properties: Path, endpoint_url: str | None) -> str:
        """The service's own endpoint, or --endpoint-url, which must be https or this machine."""
        if endpoint_url is None:
            return self.host(properties)
        if not safe(endpoint_url):
            raise GateError(f"refusing {endpoint_url}; the key goes only to https")
        return endpoint_url.rstrip("/")


def post(url: str, headers: dict[str, str], body: dict) -> dict:
    request = urllib.request.Request(url, data=json.dumps(body).encode("utf-8"), method="POST",
                                     headers={"Content-Type": "application/json", **headers})
    with OPENER.open(request, timeout=TIMEOUT_S) as answer:
        return json.load(answer)


def bedrock_host(properties: Path) -> str:
    region = setting(properties, REGION_NAME) or DEFAULT_REGION
    if not REGION_SHAPE.fullmatch(region):
        raise GateError(f"{REGION_NAME} must be an AWS region such as {DEFAULT_REGION}, got {region}")
    return f"https://bedrock-runtime.{region}.amazonaws.com"


def converse_url(endpoint_url: str, model: str) -> str:
    return f"{endpoint_url}/model/{urllib.parse.quote(model, safe='')}/converse"


def converse(url: str, key: str, body: dict) -> dict:
    return post(url, {"Authorization": f"Bearer {key}"}, body)


def ask_bedrock(url: str, key: str, body: dict) -> Reply:
    """One Converse request with the body that the app streams."""
    reply = converse(url, key, body)
    content = reply["output"]["message"]["content"]
    words = "".join(block["text"] for block in content if "text" in block)
    return Reply(words, [block["toolUse"]["name"] for block in content if "toolUse" in block], reply["usage"])


def ask_anthropic(url: str, key: str, body: dict) -> Reply:
    """One Messages request with the body that the app streams, but answered in one piece."""
    reply = post(url, {"x-api-key": key, "anthropic-version": ANTHROPIC_VERSION}, {**body, "stream": False})
    words = "".join(block["text"] for block in reply["content"] if block["type"] == "text")
    calls = [block["name"] for block in reply["content"] if block["type"] == "tool_use"]
    refused = reply["stop_reason"] == "refusal" and not words.strip()
    return Reply(words, calls, prices.anthropic_usage(reply["usage"]), refused)


ANTHROPIC = Service("Anthropic", "ANTHROPIC_API_KEY", lambda properties: ANTHROPIC_HOST,
                    lambda endpoint_url, model: f"{endpoint_url}/v1/messages", ask_anthropic)
BEDROCK = Service("Bedrock", "AWS_BEARER_TOKEN_BEDROCK", bedrock_host, converse_url, ask_bedrock)

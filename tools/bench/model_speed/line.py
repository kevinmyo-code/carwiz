"""Asks a model over a connection that stays open, as a call does, and times the reply up to its first whole sentence."""

from __future__ import annotations

import http.client
import re
import socket
import time
import urllib.parse
from collections.abc import Iterator
from dataclasses import dataclass

import run_gates
from models import Called, Model, Spent, Words

TIMEOUT_S = 60
BUSY = {429, 500, 502, 503, 504, 529}
WAITS_S = (5, 20)
MOST_WAIT_S = 60
TRIPS = 3
SHOWN_CHARS = 200
SENTENCE = re.compile(r"[.!?][\"')\]”’]*\s|\n")


class Refused(Exception):
    """The service turned the request down, so every other request to this model would fail too."""


class Busy(ConnectionError):
    def __init__(self, status: int, retry_after: str) -> None:
        super().__init__(f"HTTP {status}")
        self.wait_s = min(int(retry_after), MOST_WAIT_S) if retry_after.isdigit() else None


@dataclass(frozen=True)
class Timed:
    """One reply. Each time is in ms from the moment the request started to leave."""
    text: str
    calls: list[str]
    usage: dict
    words_ms: int | None
    sentence_ms: int | None
    total_ms: int
    server_ms: int | None


def spoken(text: str) -> str:
    """The words that Otto would say so far: none while the tone tag is still open."""
    tag = run_gates.TONE.match(text)
    said = text[tag.end():] if tag else text.lstrip()
    return "" if said.startswith("[") else said


def pieces(answer: http.client.HTTPResponse) -> Iterator[bytes]:
    while piece := answer.read1(65_536):
        yield piece


class Line:
    def __init__(self, model: Model, settings: dict) -> None:
        self.model, self.settings = model, settings
        self.where = urllib.parse.urlparse(model.endpoint)
        self.open()

    def open(self) -> None:
        kind = http.client.HTTPSConnection if self.where.scheme == "https" else http.client.HTTPConnection
        self.connection = kind(self.where.hostname, self.where.port, timeout=TIMEOUT_S)
        self.connection.connect()

    def trip_ms(self) -> int:
        """The shortest round trip to the service, from the time that a new connection takes to open."""
        took = []
        for _ in range(TRIPS):
            began = time.perf_counter()
            socket.create_connection((self.where.hostname, self.where.port or 443), timeout=TIMEOUT_S).close()
            took.append((time.perf_counter() - began) * 1_000)
        return round(min(took))

    def ask(self, converse: dict) -> Timed:
        for wait_s in WAITS_S:
            try:
                return self.once(converse)
            except Busy as busy:
                time.sleep(wait_s if busy.wait_s is None else busy.wait_s)
            except ConnectionError:
                continue
        return self.once(converse)

    def once(self, converse: dict) -> Timed:
        post = self.model.post(self.model.id, converse, self.settings)
        try:
            began = time.perf_counter()
            self.connection.request("POST", post.path, post.body, {"content-type": "application/json", **post.headers})
            answer = self.connection.getresponse()
            if answer.status == 200:
                return self.heard(answer, began)
            said = self.masked(answer.read().decode("utf-8", "replace"))
        except http.client.IncompleteRead as e:
            self.open()
            raise ConnectionError("the reply stopped half way") from e
        except Exception:
            self.open()
            raise
        if answer.status in BUSY:
            raise Busy(answer.status, answer.headers.get("retry-after", ""))
        raise Refused(f"HTTP {answer.status}: {said[:SHOWN_CHARS]}")

    def masked(self, said: str) -> str:
        for name in self.model.needs:
            if isinstance(self.settings[name], str):
                said = said.replace(self.settings[name], f"<{name}>")
        return said

    def heard(self, answer: http.client.HTTPResponse, began: float) -> Timed:
        text, calls, spent, words_ms, sentence_ms = "", [], Spent({}), None, None
        for event in self.model.events(pieces(answer)):
            at = round((time.perf_counter() - began) * 1_000)
            match event:
                case Words(more):
                    text += more
                    said = spoken(text)
                    words_ms = at if words_ms is None and said else words_ms
                    sentence_ms = at if sentence_ms is None and SENTENCE.search(said) else sentence_ms
                case Called(tool):
                    calls.append(tool)
                case Spent():
                    spent = event
        total_ms = round((time.perf_counter() - began) * 1_000)
        if sentence_ms is None and spoken(text):
            sentence_ms = total_ms
        return Timed(text, calls, spent.usage, words_ms, sentence_ms, total_ms, spent.server_ms)

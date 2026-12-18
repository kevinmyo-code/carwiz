"""Gate cases and tool probes as single turns that either pipeline can answer, with the gate checks."""

from __future__ import annotations

import copy
import json
import sys
from dataclasses import dataclass
from pathlib import Path

TOOLS = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(TOOLS / "gates"))
import run_gates

DUMPS = TOOLS.parent / "build" / "gates"
CASES = TOOLS / "gates" / "cases"
PROBES = Path(__file__).with_name("probes.json")
DEFAULT_GATES = ["A1", "A4", "B1", "C3", "D2", "F1", "G1", "G2", "G4", "GS1", "I1", "K1", "L1", "M2", "P2", "S1", "T1", "T2", "UN4", "UN5"]


@dataclass
class OneTurn:
    name: str
    url: str
    body: dict
    words: str
    expect: dict

    def system(self) -> dict:
        return self.body["systemInstruction"]

    def history(self) -> list:
        return self.body["contents"][:-1]

    def last(self) -> dict:
        return self.body["contents"][-1]

    def added_context(self) -> list:
        """The final user turn's parts that the app adds beside the spoken words, such as the live block."""
        return [p for p in self.last()["parts"] if p.get("text") != self.words]

    def with_words(self, words: str) -> dict:
        """The cascade's request body with the spoken words replaced by what speech to text heard."""
        body = copy.deepcopy(self.body)
        for part in body["contents"][-1]["parts"]:
            if part.get("text") == self.words:
                part["text"] = words
        return body


def ends_on_words(body: dict, words: str) -> bool:
    last = body["contents"][-1]
    return last["role"] == "user" and any(p.get("text") == words for p in last["parts"])


def gate(name: str) -> OneTurn | None:
    """A dumped gate whose request ends on the user's words; None for a case that ends on a tool answer or an app turn."""
    dump = json.loads((DUMPS / f"{name}.json").read_text(encoding="utf-8"))
    spec = json.loads((CASES / f"{name}.json").read_text(encoding="utf-8"))
    words = spec.get("user")
    if not words or "turn" in spec or not ends_on_words(dump["body"], words):
        return None
    expect = {k: v for k, v in spec["expect"].items() if k != "tone"}
    return OneTurn(name, dump["url"], dump["body"], words, expect)


def probe(spec: dict) -> OneTurn:
    """A probe: a base gate's request with other words, to check one tool that no gate asks for."""
    base = gate(spec["base"])
    body = base.with_words(spec["user"])
    return OneTurn(f"probe:{spec['name']}", base.url, body, spec["user"], spec["expect"])


def load(gates: list[str], with_probes: bool) -> list[OneTurn]:
    turns = [t for t in (gate(n) for n in gates) if t is not None]
    if with_probes:
        turns += [probe(p) for p in json.loads(PROBES.read_text(encoding="utf-8"))]
    return turns


def verdict(turn: OneTurn, reply: str, calls: list[str]) -> str | None:
    """Why the answer fails the turn's expectations, or None. Tone is not checked: Live has no tone tag to read."""
    tone, words = run_gates.tone_of(reply)
    return run_gates.failed(turn.expect, words, tone, calls)

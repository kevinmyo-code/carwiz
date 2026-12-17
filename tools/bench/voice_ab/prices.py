"""Gemini paid-tier prices per 1M tokens, read from ai.google.dev/pricing on 2026-12-17, and a spend ledger with a cap."""

from __future__ import annotations

from dataclasses import dataclass, field

LIVE_MODEL = "gemini-3.8-live"
TEXT_MODEL = "gemini-3.5-flash-lite"
TTS_MODEL = "gemini-3.8-flash-lite-tts"
STT_MODEL = "gemini-transcribe-live-1"

PER_MILLION = {
    LIVE_MODEL: {"text_in": 0.75, "audio_in": 3.00, "text_out": 4.50, "audio_out": 12.00},
    TEXT_MODEL: {"text_in": 0.30, "audio_in": 0.30, "text_out": 2.50, "audio_out": 2.50},
    TTS_MODEL: {"text_in": 0.50, "audio_in": 0.50, "text_out": 6.00, "audio_out": 6.00},
    STT_MODEL: {"text_in": 3.50, "audio_in": 3.50, "text_out": 21.00, "audio_out": 21.00},
}


AUDIO_TOKENS_PER_S = 32
CHARS_PER_TOKEN = 4


def estimated_usage(text_in_chars: int = 0, audio_in_s: float = 0.0) -> dict:
    """A usageMetadata-shaped guess for a request the server answered without one, so the cap still counts it."""
    return {"promptTokensDetails": [{"modality": "TEXT", "tokenCount": text_in_chars // CHARS_PER_TOKEN},
                                    {"modality": "AUDIO", "tokenCount": round(audio_in_s * AUDIO_TOKENS_PER_S)}]}


class OverBudget(Exception):
    """The ledger reached its cap; the run stops before the next request."""


def split_usage(usage: dict) -> dict:
    """Token counts by direction and modality from a usageMetadata, REST or Live."""
    counts = {"text_in": 0, "audio_in": 0, "text_out": 0, "audio_out": 0}
    for key, side in (("promptTokensDetails", "in"), ("responseTokensDetails", "out"), ("candidatesTokensDetails", "out")):
        for row in usage.get(key) or []:
            kind = "audio" if row.get("modality") == "AUDIO" else "text"
            counts[f"{kind}_{side}"] += row.get("tokenCount", 0)
    if not any(counts[k] for k in ("text_in", "audio_in")):
        counts["text_in"] = usage.get("promptTokenCount", 0)
    if not any(counts[k] for k in ("text_out", "audio_out")):
        counts["text_out"] = usage.get("candidatesTokenCount", usage.get("responseTokenCount", 0))
    counts["text_out"] += usage.get("thoughtsTokenCount", 0)
    return counts


def cost_of(model: str, usage: dict) -> float:
    rates = PER_MILLION[model]
    return sum(rates[k] * n for k, n in split_usage(usage).items()) / 1_000_000


@dataclass
class Ledger:
    cap_usd: float
    spent: dict = field(default_factory=dict)

    def total(self) -> float:
        return sum(self.spent.values())

    def charge(self, bucket: str, model: str, usage: dict) -> float:
        usd = cost_of(model, usage)
        self.spent[bucket] = self.spent.get(bucket, 0.0) + usd
        return usd

    def check(self) -> None:
        if self.total() >= self.cap_usd:
            raise OverBudget(f"spent ${self.total():.3f} of the ${self.cap_usd:.2f} cap")

    def lines(self) -> list[str]:
        rows = [f"  {bucket}: ${usd:.4f}" for bucket, usd in sorted(self.spent.items())]
        return rows + [f"  total: ${self.total():.4f} of ${self.cap_usd:.2f} cap"]

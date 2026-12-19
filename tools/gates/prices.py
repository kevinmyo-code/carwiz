"""Model prices per 1M tokens in US dollars, and a spend ledger with a cap.

The Gemini prices are the paid tier, read from ai.google.dev/pricing on 2026-12-17. The Haiku price is Claude
Haiku 4.5 on Amazon Bedrock through the `us.` cross-region inference profile, written on 2026-12-19: Anthropic's
base price of $1 input and $5 output, plus the 10% premium on regional endpoints, with a cache write at 1.25 times
the input price and a cache read at 0.1 times.
"""

from __future__ import annotations

from dataclasses import dataclass, field

TEXT_MODEL = "gemini-3.5-flash-lite"
HAIKU_MODEL = "us.anthropic.claude-haiku-4-5-20251001-v1:0"

PER_MILLION = {
    TEXT_MODEL: {"text_in": 0.30, "audio_in": 0.30, "text_out": 2.50, "audio_out": 2.50},
    HAIKU_MODEL: {"input": 1.10, "output": 5.50, "cache_write": 1.375, "cache_read": 0.11},
}
CONVERSE_MODELS = {HAIKU_MODEL}


class OverBudget(Exception):
    """The ledger reached its cap; the run stops before the next request."""


def split_usage(usage: dict) -> dict:
    """Token counts by direction and modality from a Gemini usageMetadata."""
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


def converse_usage(usage: dict) -> dict:
    """Token counts from a Bedrock Converse usage, whose inputTokens leave out the cached tokens."""
    return {"input": usage.get("inputTokens", 0), "output": usage.get("outputTokens", 0),
            "cache_write": usage.get("cacheWriteInputTokens", 0), "cache_read": usage.get("cacheReadInputTokens", 0)}


def cost_of(model: str, usage: dict) -> float:
    rates = PER_MILLION[model]
    counts = converse_usage(usage) if model in CONVERSE_MODELS else split_usage(usage)
    return sum(rates[k] * n for k, n in counts.items()) / 1_000_000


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

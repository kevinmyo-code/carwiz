"""Model prices per 1M tokens in US dollars, and a spend ledger with a cap.

The Haiku price is Claude Haiku 4.5 on Amazon Bedrock through the `us.` cross-region inference profile, written on
2026-12-19: Anthropic's base price of $1 input and $5 output, plus the 10% premium on regional endpoints, with a
cache write at 1.25 times the input price and a cache read at 0.1 times.

The other models are at the prices of 2026-12-23: Claude on Anthropic's own API, where Haiku 5.5 answers Otto's calls,
and PhoneLLM Mini on Cloudflare, which tools/bench/model_speed times. Cloudflare lists no price for cached input, so a
cached token counts in full.
"""

from __future__ import annotations

from dataclasses import dataclass, field

HAIKU_MODEL = "us.anthropic.claude-haiku-4-5-20251001-v1:0"

PER_MILLION = {
    HAIKU_MODEL: {"input": 1.10, "output": 5.50, "cache_write": 1.375, "cache_read": 0.11},
    "claude-haiku-4-5": {"input": 1.00, "output": 5.00, "cache_write": 1.25, "cache_read": 0.10},
    "claude-haiku-5-5": {"input": 0.10, "output": 0.50, "cache_write": 0.125, "cache_read": 0.01},
    "@cf/daily-co/phonellm-mini-alpha-2": {"input": 0.06, "output": 0.24, "cache_write": 0.06, "cache_read": 0.06},
}


class OverBudget(Exception):
    """The ledger reached its cap; the run stops before the next request."""


def converse_usage(usage: dict) -> dict:
    """Token counts from a Bedrock Converse usage, whose inputTokens leave out the cached tokens."""
    return {"input": usage.get("inputTokens", 0), "output": usage.get("outputTokens", 0),
            "cache_write": usage.get("cacheWriteInputTokens", 0), "cache_read": usage.get("cacheReadInputTokens", 0)}


def as_converse_usage(usage: dict) -> dict:
    """An Anthropic Messages usage, written as a Converse usage. Its input_tokens leave out the cached tokens too."""
    return {"inputTokens": usage["input_tokens"], "outputTokens": usage["output_tokens"],
            "cacheWriteInputTokens": usage.get("cache_creation_input_tokens") or 0,
            "cacheReadInputTokens": usage.get("cache_read_input_tokens") or 0}


def cost_of(model: str, usage: dict) -> float:
    rates = PER_MILLION[model]
    return sum(rates[k] * n for k, n in converse_usage(usage).items()) / 1_000_000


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

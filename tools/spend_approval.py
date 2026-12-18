"""The flag that every runner which bills the owner's API keys requires before it reads a key.

The owner ruled on 2026-12-18 that no paid run starts until he has approved its estimated cost. A runner
adds the flag with add_flag and calls require on its parsed arguments, so a run without the flag stops with
exit code 2 and spends nothing. See docs/cloud-agents.md#ask-before-any-paid-run.
"""

from __future__ import annotations

import argparse

FLAG = "--confirm-spend"


def add_flag(parser: argparse.ArgumentParser) -> None:
    parser.add_argument(FLAG, action="store_true",
                        help="the owner approved this run's estimated cost; without it the run stops before it reads a key")


def require(parser: argparse.ArgumentParser, args: argparse.Namespace) -> None:
    if not args.confirm_spend:
        parser.error(f"this run bills the owner's API key. Ask him first, with the estimated cost, "
                     f"then pass {FLAG}. See docs/cloud-agents.md#ask-before-any-paid-run")

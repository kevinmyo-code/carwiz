"""Turn one uploaded call's voice log into a replay fixture that holds only turn timing.

    python tools/evals/replay_fixture.py ../otto-evals-uploads/124.json --name barge_in_while_writing

It writes shared/voice/src/commonTest/kotlin/app/otto/voice/<Name>Call.kt, which CallReplayTest replays through the
call coordinator for free on every pull request. Only the log lines in KEPT reach the fixture, with only the keys
that KEPT lists, and a value survives only when it is a number or a lowercase wire word. So the fixture holds no
words, tool arguments, ids, URLs, or call times, and it is safe in this public repository. Name the fixture after
what the call shows, never after its upload id.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
FIXTURES = REPO / "shared/voice/src/commonTest/kotlin/app/otto/voice"
NAME = re.compile(r"[a-z][a-z0-9]*(?:_[a-z0-9]+)*")
WIRE_VALUE = re.compile(r"-?\d+|[a-z][a-z_]*")

KEPT: dict[str, tuple[str, ...]] = {
    "greeting_heard": ("after_call_start_ms",),
    "mic on": (),
    "mic off": (),
    "speaker on": (),
    "speaker off": (),
    "playback_end": (),
    "barge_in_stop": ("ms",),
    "turn_start": ("state", "via", "quiet_ms"),
    "speculation start": ("on_pause", "ms", "after_last_word_ms", "chars"),
    "speculation discarded": ("reason",),
    "end_of_turn": ("reason", "after_last_word_ms"),
    "stt_final_piece": ("ms", "chars"),
    "stt_final": ("ms", "chars"),
    "heard_no_words": ("ms",),
    "turn_let_go": ("why",),
    "nod_waited": ("ms",),
    "turn_dropped": ("why", "wait", "missing"),
    "model_first_token": ("round", "ms"),
    **dict.fromkeys(("anthropic_call", "bedrock_call"), ("status", "first_chunk_ms", "total_ms", "output_tokens")),
    "tts_first_text": ("after_last_word_ms",),
    "first_audio": ("after_last_word_ms",),
    "reply_cut": ("reason", "shown_chars", "spoken_chars"),
    "greeting_cut": ("reason", "shown_chars", "spoken_chars"),
    "resume_resay": ("dropped", "chars", "held_ms"),
}


def kept_line(line: str) -> str | None:
    kind = next((k for k in sorted(KEPT, key=len, reverse=True) if line == k or line.startswith(k + " ")), None)
    if kind is None:
        return None
    parts = [kind]
    for token in line[len(kind):].split():
        key, _, value = token.partition("=")
        if key not in KEPT[kind]:
            continue
        if not value:
            parts.append(key)
        elif WIRE_VALUE.fullmatch(value):
            parts.append(f"{key}={value}")
    return " ".join(parts)


def timing(upload: dict) -> list[str]:
    lines = []
    for entry in upload.get("log") or []:
        at_ms, line = entry["at_ms"], entry["line"]
        if not isinstance(at_ms, int) or isinstance(at_ms, bool) or not isinstance(line, str):
            raise TypeError("a log entry needs a whole at_ms and a line")
        kept = kept_line(line)
        if kept is not None:
            lines.append(f"{at_ms} {kept}")
    if not any(" turn_start " in f" {line} " for line in lines):
        raise ValueError("the upload's log has no turn_start, so there is nothing to replay")
    return lines


def camel(name: str, upper: bool) -> str:
    words = name.split("_")
    head = words[0].capitalize() if upper else words[0]
    return head + "".join(word.capitalize() for word in words[1:])


def kotlin(name: str, lines: list[str]) -> str:
    body = "\n".join(f"        |{line}" for line in lines)
    return (
        "package app.otto.voice\n\n"
        f'internal val {camel(name, upper=False)}Call = RecordedCall(\n'
        f'    "{name}",\n'
        '    """\n'
        f"{body}\n"
        '    """.trimMargin(),\n'
        ")\n"
    )


def arguments(argv: list[str]) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("upload", type=Path)
    parser.add_argument("--name", required=True, help="what the call shows, in snake case, such as barge_in_while_writing")
    parser.add_argument("--out", type=Path, default=FIXTURES)
    return parser.parse_args(argv)


def main(argv: list[str]) -> int:
    args = arguments(argv)
    if not NAME.fullmatch(args.name):
        print(f"--name must be snake case, such as barge_in_while_writing, not {args.name!r}", file=sys.stderr)
        return 2
    upload = json.loads(args.upload.expanduser().read_text(encoding="utf-8"))
    lines = timing(upload)
    out = args.out / f"{camel(args.name, upper=True)}Call.kt"
    out.write_text(kotlin(args.name, lines), encoding="utf-8")
    print(f"wrote {out} with {len(lines)} timing lines")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

"""Show where the time goes between a user's last word and Otto's first audio, from the voice logs of uploaded calls.

    python tools/evals/reply_latency.py ../otto-evals-uploads
    python tools/evals/reply_latency.py ../otto-evals-uploads --since 2026-12-20T17:31:00Z
    python tools/evals/reply_latency.py ../otto-evals-uploads/124.json --timeline

Pull the uploads first with pull.py. Each spoken turn prints on one line, then the medians of each stage. The stages
of a turn add up to its first audio:

    ask     last word to the model request that answered the turn
    model   that request to the model's first chunk
    held    the answer was ready, but the end of turn or the last words were not
    words   the model's first chunk, or the last words, to the first text handed to the voice
    voice   the first text to the first audio

It prints only numbers and the wire words in TIMING, never a turn, a tool argument or another log line, so its output
is safe to paste. It spends nothing and sends no request.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from dataclasses import dataclass, field
from datetime import datetime
from pathlib import Path
from statistics import median

TARGET_MS = 800
STAGES = ("ask", "model", "held", "words", "voice")
SAFE_VALUE = re.compile(r"-?\d+|[A-Za-z][A-Za-z_]*")
TIMING = frozenset({
    "ack_played", "apology_played", "barge_in_stop", "bedrock_call", "cartesia_open", "end_of_turn", "filler_played",
    "filler_skipped", "first_audio", "greeting_cut", "greeting_heard", "heard_no_words", "mic off", "mic on",
    "model_first_token", "model_request start", "model_rewarm", "model_rewarm failed", "model_round_empty",
    "model_tool_refused", "opening_skipped", "pickup", "playback_end", "reply_cut", "resume_resay",
    "resume_resay dropped", "route", "speaker off", "speaker on", "speculation discarded", "speculation kept",
    "speculation start", "speculation start on_pause", "still_there", "stt_activity_end sent", "stt_final",
    "stt_final_from_interim", "stt_final_piece", "stt_interim", "stt_set_up_wait", "stt_warm replaced", "timed_out",
    "tone", "tone_guard", "tool", "tool_answer", "tts_first_text", "tts_socket replaced", "turn_dropped",
    "turn_end_check_failed", "turn_let_go", "turn_start", "typed_turn", "user_cue", "vendor_failed",
})


@dataclass(frozen=True)
class Line:
    at: int
    kind: str
    values: dict[str, str]

    def ms(self, key: str) -> int | None:
        value = self.values.get(key, "")
        return int(value) if value.lstrip("-").isdigit() else None


@dataclass(frozen=True)
class Asked:
    at: int
    first_chunk: int
    prompt: int | None
    cached: int | None


@dataclass
class Turn:
    reason: str
    last_word: int
    end: int
    final: int | None = None
    text: int | None = None
    audio: int | None = None
    saved: int | None = None
    guesses: int = 0
    tools: list[str] = field(default_factory=list)
    asked: Asked | None = None

    def stages(self) -> dict[str, int] | None:
        if self.asked is None or None in (self.final, self.text, self.audio):
            return None
        first_chunk = self.asked.at + self.asked.first_chunk
        ready = max(first_chunk, self.final)
        return {
            "ask": self.asked.at - self.last_word,
            "model": self.asked.first_chunk,
            "held": ready - first_chunk,
            "words": self.text - ready,
            "voice": self.audio - self.text,
        }


def parsed(entry: dict) -> Line:
    words = entry["line"].split()
    kind = []
    while words and "=" not in words[0]:
        kind.append(words.pop(0))
    pairs = (word.partition("=") for word in words)
    return Line(entry["at_ms"], " ".join(kind), {key: value for key, _, value in pairs})


def answers(lines: list[Line]) -> list[Asked]:
    found = []
    for line in lines:
        took, first = line.ms("total_ms"), line.ms("first_chunk_ms")
        if line.kind == "bedrock_call" and line.values.get("status") == "ok" and took is not None and first is not None:
            found.append(Asked(line.at - took, first, line.ms("prompt_tokens"), line.ms("cached_tokens")))
    return sorted(found, key=lambda asked: asked.at)


def turns(lines: list[Line]) -> list[Turn]:
    found: list[Turn] = []
    guesses = 0
    for line in lines:
        turn = found[-1] if found else None
        if line.kind == "turn_start":
            guesses = 0
        elif line.kind.startswith("speculation start"):
            guesses += 1
            if turn and line.kind == "speculation start":
                turn.guesses = guesses
        elif line.kind == "end_of_turn":
            found.append(Turn(line.values["reason"], line.at - line.ms("after_last_word_ms"), line.at, guesses=guesses))
        elif turn is None:
            continue
        elif line.kind == "stt_final" and turn.final is None:
            turn.final = line.at
        elif line.kind == "speculation kept":
            turn.saved = line.ms("saved_ms")
        elif line.kind == "tool" and turn.text is None:
            turn.tools.append(line.values.get("name", ""))
        elif line.kind == "tts_first_text" and turn.text is None:
            turn.text = turn.last_word + line.ms("after_last_word_ms")
        elif line.kind == "first_audio" and turn.audio is None:
            turn.audio = turn.last_word + line.ms("after_last_word_ms")
    for asked in reversed(answers(lines)):
        owner = next((turn for turn in reversed(found) if turn.last_word <= asked.at), None)
        if owner:
            owner.asked = asked
    return found


def shown(name: str, number: int, turn: Turn) -> str:
    stages = turn.stages()
    spent = " ".join(f"{stage}={'-' if stages is None else stages[stage]}" for stage in STAGES)
    audio = "-" if turn.audio is None else turn.audio - turn.last_word
    final = "-" if turn.final is None else turn.final - turn.last_word
    cached = "-" if turn.asked is None else f"{turn.asked.cached}/{turn.asked.prompt}"
    tools = f" tools={'+'.join(turn.tools)}" if turn.tools else ""
    return (
        f"{name} turn={number} audio={audio} {spent} end={turn.end - turn.last_word}/{turn.reason} last_words={final} "
        f"guesses={turn.guesses} saved={'-' if turn.saved is None else turn.saved} cached={cached}{tools}"
    )


def summary(label: str, found: list[Turn]) -> str:
    measured = [(turn.audio - turn.last_word, stages) for turn in found if (stages := turn.stages())]
    if not measured:
        return f"{label}: no measured turns"
    audio = [ms for ms, _ in measured]
    middle = " ".join(f"{stage}={median(stages[stage] for _, stages in measured):.0f}" for stage in STAGES)
    fast = sum(ms < TARGET_MS for ms in audio)
    return f"{label}: {len(audio)} turns, audio median={median(audio):.0f} best={min(audio)} worst={max(audio)}, {fast} under {TARGET_MS} ms, medians {middle}"


def timeline(lines: list[Line]) -> list[str]:
    return [
        " ".join([str(line.at), line.kind, *(f"{key}={value}" for key, value in line.values.items() if SAFE_VALUE.fullmatch(value))])
        for line in lines
        if line.kind in TIMING
    ]


def moment(text: str) -> datetime:
    return datetime.fromisoformat(text.replace("Z", "+00:00"))


def uploads(paths: list[Path], since: datetime | None) -> list[tuple[str, list[Line]]]:
    files = [file for path in paths for file in (path.glob("*.json") if path.is_dir() else [path])]
    found = []
    for file in sorted(files, key=lambda file: (len(file.stem), file.stem)):
        upload = json.loads(file.read_text(encoding="utf-8"))
        if since is None or moment(upload["uploaded_at"]) >= since:
            found.append((file.stem, [parsed(entry) for entry in upload.get("log") or []]))
    return found


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("uploads", type=Path, nargs="+", help="upload files, or folders that hold them")
    parser.add_argument("--since", type=moment, help="skip uploads from before this ISO 8601 time")
    parser.add_argument("--timeline", action="store_true", help="print every timing line of each call instead")
    args = parser.parse_args(argv)
    every: list[Turn] = []
    for name, lines in uploads(args.uploads, args.since):
        if args.timeline:
            print(f"== {name}", *timeline(lines), sep="\n")
            continue
        found = turns(lines)
        every += found
        for number, turn in enumerate(found, start=1):
            print(shown(name, number, turn))
    if not args.timeline:
        print(summary("no tool first", [turn for turn in every if not turn.tools]))
        print(summary("tool first", [turn for turn in every if turn.tools]))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))

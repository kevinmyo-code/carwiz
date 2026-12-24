"""Show where the time goes between a user's last word and Otto's first audio, from the voice logs of uploaded calls.

    python tools/evals/reply_latency.py ../otto-evals-uploads
    python tools/evals/reply_latency.py ../otto-evals-uploads --since 2026-12-20T17:31:00Z
    python tools/evals/reply_latency.py ../otto-evals-uploads/124.json --timeline

Pull the uploads first with pull.py. Each spoken turn prints on one line, then the medians of each stage. The stages
of a turn add up to its first audio:

    ask     last word to the turn's first model request that was not thrown away
    model   that request to the model's first chunk
    held    the answer was ready, but the end of turn or the last words were not
    words   the model's first chunk, or the last words, to the first text handed to the voice
    voice   the first text to the first audio, with the wait behind a sound that still plays

The first audio is when the user hears it. The answer waits behind an ack or a filler that still plays, and the log line
gives that wait as behind_sound_ms. Older logs lack the field, and their audio counts from when it reached the speaker.

silence_cut is the silence that the voice started with and that the app left out, as the time it would have played. The
first audio is then the first word. Right behind an ack the app leaves out less, and the rest of the silence still plays
first. It shows - when nothing was left out. The first word then came about 0.1 s after the first audio, as in all logs
from before this line existed.

behind shows how far the app was behind the microphone when it ended the turn: the time since the last word, less the
quiet that the app had heard by then. Up to about 50 ms is normal, because the wait for the next piece of sound is in it.
It shows - in logs from before the app wrote both times. Those logs count only the quiet, so all their times since the
last word are too short by as much as the app was behind.

A turn also shows its ack, the short clip that plays while the answer is on its way. The first sound is the ack or the
answer, whichever came first. connection is the part of the model request that the model's service did not count as its
own, so the phone's connection took it. tools lists the look-ups that the model asked for before Otto spoke, and ahead
lists the ones that the app ran before it asked the model. by=stand_in marks an answer that the stand-in model gave,
because the first model was away. When the first model kept the turn's first request waiting, model holds that wait too.

A turn that nothing answered (let_go=), or whose answer waited until Otto had finished his sentence (nod_waited=), is
left out of the medians, because its first audio is not a reply time.

It prints only numbers and wire words from the log lines in TIMING. An error prints as the name of its type. So the
output holds no turn, tool argument or error text, and is safe to paste. It spends nothing and sends no request.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from dataclasses import dataclass, field, replace
from datetime import datetime
from pathlib import Path
from statistics import median

TARGET_MS = 800
STAGES = ("ask", "model", "held", "words", "voice")
NOT_SPOKEN = ("typed_turn", "app_turn")
WIRE_WORD = re.compile(r"-?\d+(?:\.\d+)?|status_\d+|[A-Za-z][A-Za-z_]*")
STAND_IN_CALL = "bedrock_call"
MODEL_CALLS = ("anthropic_call", STAND_IN_CALL)
TIMING = frozenset({
    "ack_played", "anthropic_call", "anthropic_prime", "apology_played", "barge_in_stop", "bedrock_call",
    "bedrock_prime", "cartesia_open", "end_of_turn", "filler_played", "filler_skipped", "first_audio", "greeting_cut",
    "greeting_heard", "heard_no_words", "mic off", "mic on", "model_first_token", "model_prime", "model_prime failed",
    "model_request start", "model_rewarm", "model_rewarm failed", "model_round_empty", "model_stand_in",
    "model_tool_refused", "nod_waited", "opening_skipped", "pickup", "playback_end", "reply_cut", "resume_resay",
    "resume_resay dropped", "route", "silence_cut", "speaker off", "speaker on", "speculation discarded",
    "speculation kept", "speculation start", "speculation start on_pause", "still_there", "stt_activity_end sent",
    "stt_final", "stt_final_from_interim", "stt_final_piece", "stt_flush answered", "stt_flush sent", "stt_interim",
    "stt_set_up_wait", "stt_warm replaced", "timed_out", "tone", "tone_guard", "tool", "tool_answer", "tts_first_text",
    "tts_socket replaced", "turn_dropped", "turn_end_check", "turn_end_check_failed", "turn_let_go",
    "turn_listener_failed", "turn_over", "turn_start", "typed_turn", "user_cue", "vendor_failed",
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
    first_chunk: int | None
    prompt: int | None
    cached: int | None
    connection: int | None
    finished: bool
    stand_in: bool


@dataclass
class Turn:
    reason: str
    last_word: int
    end: int
    behind: int | None = None
    final: int | None = None
    ack: int | None = None
    text: int | None = None
    audio: int | None = None
    silence_cut: int | None = None
    saved: int | None = None
    guesses: int = 0
    model_answered: bool = False
    ahead: list[str] = field(default_factory=list)
    tools: list[str] = field(default_factory=list)
    asked_at: int | None = None
    asked: Asked | None = None
    by_stand_in: bool = False
    let_go: str | None = None
    nod_waited: int | None = None

    def first_sound(self) -> int:
        return min(at for at in (self.ack, self.audio) if at is not None) - self.last_word

    def stages(self) -> dict[str, int] | None:
        if self.let_go is not None or self.nod_waited is not None:
            return None
        if self.asked is None or None in (self.asked.first_chunk, self.final, self.text, self.audio):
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
    wire, _, cause = entry["line"].partition(" cause=")
    words = wire.split()
    kind = []
    while words and "=" not in words[0]:
        kind.append(words.pop(0))
    pairs = [word.partition("=")[::2] for word in words] + [("cause", cause.partition(":")[0])]
    return Line(entry["at_ms"], " ".join(kind), {key: value for key, value in pairs if WIRE_WORD.fullmatch(key) and WIRE_WORD.fullmatch(value)})


def requests(lines: list[Line]) -> list[Asked]:
    turned_at = next((line.at for line in lines if line.kind == "model_stand_in"), None)
    found = []
    for line in lines:
        if line.kind not in MODEL_CALLS or line.ms("total_ms") is None:
            continue
        at = line.at - line.ms("total_ms")
        found.append(Asked(
            at, line.ms("first_chunk_ms"), line.ms("prompt_tokens"), line.ms("cached_tokens"), on_the_connection(line),
            finished=line.values.get("status") == "ok",
            stand_in=line.kind == STAND_IN_CALL and turned_at is not None and at >= turned_at,
        ))
    return sorted(found, key=lambda asked: asked.at)


def on_the_connection(call: Line) -> int | None:
    server = call.ms("server_ms")
    return None if server is None else call.ms("total_ms") - server


def relieved(first: Asked, by: Asked) -> Asked:
    return replace(by, at=first.at, first_chunk=by.at + by.first_chunk - first.at)


def first_request(turn: Turn, asked: list[Asked]) -> Asked | None:
    match asked:
        case [first, relief, *_] if not first.finished and relief.stand_in and came_before_the_words(relief, turn):
            return relieved(first, relief)
        case [first, *_]:
            return first
    return None


def came_before_the_words(asked: Asked, turn: Turn) -> bool:
    return asked.first_chunk is not None and turn.text is not None and asked.at <= turn.text


def behind_the_microphone(end: Line) -> int | None:
    heard = end.ms("silence_ms")
    return None if heard is None else end.ms("after_last_word_ms") - heard


def turns(lines: list[Line]) -> list[Turn]:
    found: list[Turn] = []
    turn: Turn | None = None
    guesses = 0
    guessed_at = None
    for line in lines:
        if line.kind == "turn_start":
            guesses = 0
        elif line.kind.startswith("speculation start"):
            guesses += 1
            guessed_at = line.at
            if turn and line.kind == "speculation start":
                turn.guesses = guesses
        elif line.kind == "end_of_turn":
            last_word = line.at - line.ms("after_last_word_ms")
            turn = Turn(line.values["reason"], last_word, line.at, behind_the_microphone(line), guesses=guesses)
            found.append(turn)
        elif line.kind in NOT_SPOKEN:
            turn = None
        elif turn is None:
            continue
        elif line.kind == "stt_final" and turn.final is None:
            turn.final = line.at
        elif line.kind == "turn_let_go":
            turn.let_go = line.values["why"]
        elif line.kind == "nod_waited":
            turn.nod_waited = line.ms("ms")
        elif line.kind == "speculation kept":
            turn.saved = line.ms("saved_ms")
            turn.asked_at = guessed_at
        elif line.kind == "model_request start":
            turn.asked_at = line.at
        elif line.kind == "ack_played" and turn.ack is None:
            turn.ack = turn.last_word + line.ms("after_last_word_ms")
        elif line.kind == "model_first_token":
            turn.model_answered = True
        elif line.kind == "tool" and turn.text is None:
            (turn.tools if turn.model_answered else turn.ahead).append(line.values.get("name", ""))
        elif line.kind == "tts_first_text" and turn.text is None:
            turn.text = turn.last_word + line.ms("after_last_word_ms")
        elif line.kind == "silence_cut" and turn.text is not None and turn.audio is None:
            turn.silence_cut = line.ms("ms")
        elif line.kind == "first_audio" and turn.audio is None:
            turn.audio = turn.last_word + line.ms("after_last_word_ms") + (line.ms("behind_sound_ms") or 0)
    sent = requests(lines)
    for turn in found:
        if turn.asked_at is not None:
            asked = [each for each in sent if each.at >= turn.asked_at]
            turn.asked = first_request(turn, asked)
            before_the_words = [each for each in asked if came_before_the_words(each, turn)]
            turn.by_stand_in = bool(before_the_words) and before_the_words[-1].stand_in
    return found


def shown(name: str, number: int, turn: Turn) -> str:
    stages = turn.stages()
    spent = " ".join(f"{stage}={'-' if stages is None else stages[stage]}" for stage in STAGES)
    audio, ack, final = ("-" if at is None else at - turn.last_word for at in (turn.audio, turn.ack, turn.final))
    cached = "-" if stages is None else f"{turn.asked.cached}/{turn.asked.prompt}"
    connection = "-" if turn.asked is None or turn.asked.connection is None else turn.asked.connection
    looked_up = "".join(f" {when}={'+'.join(names)}" for when, names in (("ahead", turn.ahead), ("tools", turn.tools)) if names)
    return (
        f"{name} turn={number} audio={audio} ack={ack} {spent} end={turn.end - turn.last_word}/{turn.reason} "
        f"behind={'-' if turn.behind is None else turn.behind} last_words={final} guesses={turn.guesses} "
        f"saved={'-' if turn.saved is None else turn.saved} cached={cached} connection={connection} "
        f"silence_cut={'-' if turn.silence_cut is None else turn.silence_cut}{looked_up}"
        f"{' by=stand_in' if turn.by_stand_in else ''}"
        f"{'' if turn.let_go is None else f' let_go={turn.let_go}'}"
        f"{'' if turn.nod_waited is None else f' nod_waited={turn.nod_waited}'}"
    )


def summary(label: str, found: list[Turn]) -> str:
    measured = [(turn, stages) for turn in found if (stages := turn.stages())]
    if not measured:
        return f"{label}: no measured turns"
    audio = [turn.audio - turn.last_word for turn, _ in measured]
    sound = [turn.first_sound() for turn, _ in measured]
    middle = " ".join(f"{stage}={median(stages[stage] for _, stages in measured):.0f}" for stage in STAGES)
    connections = [turn.asked.connection for turn, _ in measured if turn.asked.connection is not None]
    connection = f"{median(connections):.0f}" if connections else "-"
    return (
        f"{label}: {len(audio)} turns, {sum(turn.by_stand_in for turn, _ in measured)} by the stand-in, "
        f"audio median={median(audio):.0f} best={min(audio)} worst={max(audio)}, {under_target(audio)}, "
        f"first sound median={median(sound):.0f}, {under_target(sound)}, medians {middle} connection={connection}"
    )


def under_target(times: list[int]) -> str:
    return f"{sum(ms < TARGET_MS for ms in times)} under {TARGET_MS} ms"


def timeline(lines: list[Line]) -> list[str]:
    return [
        " ".join([str(line.at), line.kind, *(f"{key}={value}" for key, value in line.values.items())])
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

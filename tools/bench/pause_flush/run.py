#!/usr/bin/env python3
"""Check whether Otto can ask Ink for the user's words sooner without Ink losing words, on real speech.

Otto sends Ink `finalize` once the user has been quiet for EndOfTurnPolicy.QUIET_MS, or sooner when turn-1-mini hears
that the turn is likely over. This streams the clips of sentences.json to Ink in real time, once for each rule, and
sends `finalize` where the app marks a pause under that rule. The 192 ms rule runs twice, to show how much Ink differs
from itself. It reports the long sentences and the short answers, such as a lone "no", apart. For each run:

    flushes   how often `finalize` was sent, and how often the user was still talking
    wrong     words that differ from the transcript
    changed   words that differ from the first run
    answer    ms from the end of the last word to Ink's answer, when the model can be asked

    python tools/bench/pause_flush/run.py --confirm-spend

Needs: pip install websockets. CARTESIA_API_KEY in the environment or in local.properties. It takes about 12 minutes and
2,100 Cartesia credits, $0.10 on the $5 Pro plan, at 3 credits for a second of audio. A run that stops half way
goes on from the clips that --out already holds.

The clips are headset recordings of people talking freely, from the AMI meeting corpus (CC BY 4.0), read from Hugging
Face. The `quiet` marks come from the phone's own Silero voice detector, and the `listener` marks from the app's own
TurnDetector with turn-1-mini, both run over the same recordings.
"""

from __future__ import annotations

import argparse
import asyncio
import json
import re
import statistics
import struct
import sys
import time
import urllib.parse
import urllib.request
from dataclasses import dataclass
from pathlib import Path

REPO = Path(__file__).resolve().parents[3]
sys.path[:0] = [str(REPO / "tools"), str(REPO / "tools" / "fixed_clips")]
import spend_approval
from sonic_speech import CARTESIA, SpeechRefused, constant, read_key

SENTENCES = Path(__file__).with_name("sentences.json")
ROWS = "https://datasets-server.huggingface.co/rows?"
RATE = 16_000
WINDOW = 512
WINDOW_MS = 32
LEAD_WINDOWS = 13
TAIL_WINDOWS = 40
RUNS = ("quiet", "listener", "quiet")
QUIET_WINDOWS = 6
CREDITS_A_SECOND = 3
TIMEOUT_S = 30
SPELLED = {"1": "one", "10": "ten"}


@dataclass(frozen=True)
class Heard:
    text: str
    answer_ms: int


def samples(wav: bytes) -> list[float]:
    """The samples of a mono 32-bit float WAV file, which is what the dataset serves."""
    at = 12
    while at < len(wav):
        name, size = wav[at:at + 4], struct.unpack("<I", wav[at + 4:at + 8])[0]
        if name == b"fmt ":
            kind, channels, rate = struct.unpack("<HHI", wav[at + 8:at + 16])
            if (kind, channels, rate) != (3, 1, RATE):
                raise ValueError(f"expected mono float audio at {RATE} Hz, got format {kind}, {channels} channels, {rate} Hz")
        if name == b"data":
            return list(struct.unpack(f"<{size // 4}f", wav[at + 8:at + 8 + size // 4 * 4]))
        at += 8 + size + size % 2
    raise ValueError("the file holds no audio")


def windows(wav: bytes) -> list[bytes]:
    pcm = [0] * (LEAD_WINDOWS * WINDOW) + [round(max(-1.0, min(1.0, sample)) * 32_767) for sample in samples(wav)]
    pcm += [0] * (-len(pcm) % WINDOW + TAIL_WINDOWS * WINDOW)
    return [struct.pack(f"<{WINDOW}h", *pcm[at:at + WINDOW]) for at in range(0, len(pcm), WINDOW)]


def fetched(row: int, name: str) -> bytes:
    query = urllib.parse.urlencode({"dataset": "edinburghcstr/ami", "config": "ihm", "split": "test", "offset": row, "length": 1})
    with urllib.request.urlopen(ROWS + query, timeout=TIMEOUT_S) as answer:
        found = json.load(answer)["rows"][0]["row"]
    if found["audio_id"] != name:
        raise SystemExit(f"row {row} of the dataset is {found['audio_id']}, not {name}")
    with urllib.request.urlopen(found["audio"][0]["src"], timeout=TIMEOUT_S) as answer:
        return answer.read()


async def talk(socket, audio: list[bytes], marks: set[int], started: float) -> None:
    for number, window in enumerate(audio):
        await asyncio.sleep(max(0.0, started + (number + 1) * WINDOW_MS / 1_000 - time.perf_counter()))
        await socket.send(window)
        if number in marks:
            await socket.send("finalize")


async def hear(url: str, audio: list[bytes], marks: list[int], last_word_ms: int) -> Heard:
    import websockets

    finals, flushes = "", 0
    async with websockets.connect(url) as socket:
        started = time.perf_counter()
        talking = asyncio.create_task(talk(socket, audio, set(marks), started))
        try:
            while flushes < len(marks):
                message = json.loads(await asyncio.wait_for(socket.recv(), TIMEOUT_S))
                if message.get("type") == "error":
                    raise SystemExit(f"ink refused: {message.get('message') or message}")
                if message.get("type") == "flush_done":
                    flushes += 1
                elif message.get("type") == "transcript" and message.get("is_final"):
                    finals += message.get("text") or ""
        finally:
            talking.cancel()
        return Heard(finals, round((time.perf_counter() - started) * 1_000) - last_word_ms)


def last_word_ms(sentence: dict) -> int:
    return (sentence["marks"]["quiet"][-1] + 1 - QUIET_WINDOWS) * WINDOW_MS


def words(text: str) -> list[str]:
    return [SPELLED.get(word, word) for word in re.findall(r"[a-z0-9']+", text.lower().replace("-", " "))]


def different(before: list[str], after: list[str]) -> int:
    row = list(range(len(after) + 1))
    for i, old in enumerate(before, 1):
        diagonal, row[0] = row[0], i
        for j, new in enumerate(after, 1):
            diagonal, row[j] = row[j], min(row[j] + 1, row[j - 1] + 1, diagonal + (old != new))
    return row[-1]


def credits(sentences: list[dict]) -> int:
    return round(sum((sentence["marks"][rule][-1] + 8) * WINDOW_MS / 1_000 for sentence in sentences for rule in RUNS) * CREDITS_A_SECOND)


def report(sentences: list[dict], heard: list[list[Heard]]) -> list[str]:
    lines = []
    for kind in ("sentence", "answer"):
        of_kind = [(sentence, runs) for sentence, runs in zip(sentences, heard) if sentence["kind"] == kind]
        if of_kind:
            lines += table(kind, *zip(*of_kind))
    return lines + [f"{sentence['text']!r}: {' | '.join(run.text.strip() for run in runs)}" for sentence, runs in zip(sentences, heard) if different(words(runs[0].text), words(runs[1].text))]


def table(kind: str, sentences: tuple[dict, ...], heard: tuple[list[Heard], ...]) -> list[str]:
    spoken = [words(sentence["text"]) for sentence in sentences]
    lines = [f"{len(sentences)} clips of kind {kind}, {sum(map(len, spoken))} words", f"{'rule':>8} {'flushes':>8} {'extra':>6} {'wrong':>6} {'changed':>8} {'answer ms':>10}"]
    for at, rule in enumerate(RUNS):
        flushes = sum(len(sentence["marks"][rule]) for sentence in sentences)
        texts = [words(runs[at].text) for runs in heard]
        wrong = sum(map(different, spoken, texts))
        changed = sum(different(words(runs[0].text), text) for runs, text in zip(heard, texts))
        answer = statistics.median(runs[at].answer_ms for runs in heard)
        lines.append(f"{rule:>8} {flushes:>8} {flushes - len(sentences):>6} {wrong:>6} {changed:>8} {answer:>10.0f}")
    return lines


async def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--properties", type=Path, default=REPO / "local.properties")
    parser.add_argument("--out", type=Path, default=REPO / "build" / "pause_flush" / "heard.json")
    spend_approval.add_flag(parser)
    args = parser.parse_args(argv)
    spend_approval.require(parser, args)
    try:
        key = read_key(args.properties)
    except SpeechRefused as refused:
        raise SystemExit(str(refused)) from None
    sentences = json.loads(SENTENCES.read_text(encoding="utf-8"))
    heard = [[Heard(**run) for run in runs] for runs in json.loads(args.out.read_text(encoding="utf-8"))] if args.out.exists() else []
    print(f"{len(heard)} of {len(sentences)} sentences done before, about {credits(sentences[len(heard):])} Cartesia credits to go")
    version, model = constant(CARTESIA / "CartesiaWire.kt", "VERSION"), constant(CARTESIA / "InkWire.kt", "MODEL")
    url = f"wss://api.cartesia.ai/stt/websocket?cartesia_version={version}&api_key={key}&model={model}&encoding=pcm_s16le&sample_rate={RATE}"
    args.out.parent.mkdir(parents=True, exist_ok=True)
    for sentence in sentences[len(heard):]:
        audio = windows(fetched(sentence["row"], sentence["id"]))
        heard.append([await hear(url, audio, sentence["marks"][rule], last_word_ms(sentence)) for rule in RUNS])
        args.out.write_text(json.dumps([[vars(run) for run in runs] for runs in heard], indent=1), encoding="utf-8")
        print(f"{len(heard)} of {len(sentences)}", flush=True)
    print(*report(sentences, heard), sep="\n")
    return 0


if __name__ == "__main__":
    raise SystemExit(asyncio.run(main(sys.argv[1:])))
